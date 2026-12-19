package com.squamed.core.abdm.service

import com.squamed.core.abdm.api.ConsentArtefactView
import com.squamed.core.abdm.api.ConsentDecisionDto
import com.squamed.core.abdm.api.ConsentRequestDto
import com.squamed.core.abdm.domain.ConsentArtefact
import com.squamed.core.abdm.repository.ConsentArtefactRepository
import com.squamed.core.interop.fhir.FhirService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

/**
 * H3.3: the HIP side of the ABDM consent lifecycle. A requester asks for named data types over a
 * window; the hospital grants, denies or revokes; only a granted, unexpired artefact yields a
 * care-context bundle. The gateway (callback signing, HIU delivery) is external and not claimed here.
 */
@Service
class AbdmService(
  private val consentRepository: ConsentArtefactRepository,
  private val fhirService: FhirService,
  private val exchangeService: AbdmExchangeService,
) {
  @Transactional
  fun request(
    hospitalId: UUID,
    dto: ConsentRequestDto,
    actorId: UUID?,
  ): ConsentArtefactView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("ABDM_PATIENT_REQUIRED")
    val purpose = (dto.purpose ?: throw IllegalArgumentException("ABDM_PURPOSE_REQUIRED")).uppercase()
    if (purpose !in PURPOSES) throw IllegalArgumentException("ABDM_PURPOSE_INVALID")
    val hiTypes =
      (dto.hiTypes ?: "")
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    if (hiTypes.isEmpty()) throw IllegalArgumentException("ABDM_HI_TYPES_REQUIRED")
    if (hiTypes.any { it !in HI_TYPES }) throw IllegalArgumentException("ABDM_HI_TYPE_INVALID")
    val from = dto.dateFrom ?: Instant.now().minusSeconds(365L * 24 * 3600)
    val to = dto.dateTo ?: Instant.now()
    if (from.isAfter(to)) throw IllegalArgumentException("ABDM_DATE_RANGE_INVALID")
    val saved =
      consentRepository.save(
        ConsentArtefact(
          hospitalId = hospitalId,
          patientId = patientId,
          requestId =
            dto.requestId?.trim()?.ifEmpty { null } ?: "REQ-" +
              UUID
                .randomUUID()
                .toString()
                .take(8)
                .uppercase(),
          requester = dto.requester?.trim()?.ifEmpty { null } ?: "unknown requester",
          purpose = purpose,
          hiTypes = hiTypes.joinToString(","),
          dateFrom = from,
          dateTo = to,
          requesterUrl = dto.requesterUrl?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    exchangeService.dispatch(
      hospitalId = hospitalId,
      artefactId = saved.id,
      direction = "INBOUND",
      action = "CONSENT_REQUEST",
      payload =
        mapOf(
          "requestId" to saved.requestId,
          "patientId" to saved.patientId.toString(),
          "requester" to saved.requester,
          "purpose" to saved.purpose,
          "hiTypes" to saved.hiTypes,
          "dateFrom" to saved.dateFrom.toString(),
          "dateTo" to saved.dateTo.toString(),
          "requesterUrl" to saved.requesterUrl,
        ),
      targetPath = "/consent/request",
      actorId = actorId,
    )
    return ConsentArtefactView.from(saved)
  }

  @Transactional(readOnly = true)
  fun list(hospitalId: UUID?): List<ConsentArtefactView> = consentRepository.findAllForHospital(hospitalId).map(ConsentArtefactView::from)

  @Transactional
  fun decide(
    hospitalId: UUID,
    id: UUID,
    grant: Boolean,
    dto: ConsentDecisionDto,
    actorId: UUID?,
  ): ConsentArtefactView {
    val artefact =
      consentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ABDM_CONSENT_NOT_FOUND")
    if (artefact.status != "REQUESTED") throw IllegalStateException("ABDM_CONSENT_NOT_REQUESTED")
    artefact.status = if (grant) "GRANTED" else "DENIED"
    artefact.decidedAt = Instant.now()
    artefact.decisionNote = dto.note
    artefact.expiresAt = if (grant) (dto.expiresAt ?: Instant.now().plusSeconds(30L * 24 * 3600)) else null
    artefact.updatedBy = actorId
    val saved = consentRepository.save(artefact)
    exchangeService.dispatch(
      hospitalId = hospitalId,
      artefactId = saved.id,
      direction = "OUTBOUND",
      action = if (grant) "CONSENT_GRANT" else "CONSENT_DENY",
      payload =
        mapOf(
          "requestId" to saved.requestId,
          "consentArtefactId" to saved.consentArtefactId,
          "status" to saved.status,
          "decisionNote" to saved.decisionNote,
          "expiresAt" to saved.expiresAt?.toString(),
        ),
      targetPath = "/consent/notify",
      actorId = actorId,
    )
    return ConsentArtefactView.from(saved)
  }

  @Transactional
  fun revoke(
    hospitalId: UUID,
    id: UUID,
    actorId: UUID?,
  ): ConsentArtefactView {
    val artefact =
      consentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ABDM_CONSENT_NOT_FOUND")
    if (artefact.status != "GRANTED") throw IllegalStateException("ABDM_CONSENT_NOT_GRANTED")
    artefact.status = "REVOKED"
    artefact.decidedAt = Instant.now()
    artefact.updatedBy = actorId
    val saved = consentRepository.save(artefact)
    exchangeService.dispatch(
      hospitalId = hospitalId,
      artefactId = saved.id,
      direction = "OUTBOUND",
      action = "CONSENT_REVOKE",
      payload = mapOf("requestId" to saved.requestId, "consentArtefactId" to saved.consentArtefactId, "status" to saved.status),
      targetPath = "/consent/notify",
      actorId = actorId,
    )
    return ConsentArtefactView.from(saved)
  }

  /**
   * The bundle a HIP would hand to an HIU: only the granted types, only inside the window. A
   * withheld or expired artefact is refused outright rather than silently returning less.
   */
  @Transactional(readOnly = true)
  fun careContext(
    hospitalId: UUID,
    id: UUID,
  ): Map<String, Any?> {
    val artefact =
      consentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ABDM_CONSENT_NOT_FOUND")
    if (artefact.status != "GRANTED") throw IllegalStateException("ABDM_CONSENT_NOT_GRANTED")
    val expiry = artefact.expiresAt
    if (expiry != null && expiry.isBefore(Instant.now())) throw IllegalStateException("ABDM_CONSENT_EXPIRED")
    val types =
      artefact.hiTypes
        .split(",")
        .map { it.trim() }
        .toSet()
    val patientId = artefact.patientId

    val resources =
      buildList {
        add(fhirService.patient(patientId))
        if ("Encounter" in types) addAll(fhirService.encountersByPatient(patientId))
        if ("Condition" in types) addAll(fhirService.conditionsByPatient(patientId))
        if ("Observation" in types) addAll(fhirService.observationsByPatient(patientId))
        if ("MedicationRequest" in types) addAll(fhirService.medicationRequestsByPatient(patientId))
        if ("DiagnosticReport" in types) addAll(fhirService.diagnosticReportsByPatient(patientId))
      }
    return fhirService.bundle(resources)
  }

  companion object {
    private val PURPOSES = setOf("CAREMGT", "BREAKGLASS", "PUBHLTH", "HPAYMT", "DSRCH", "PATRQT", "PATRMED")
    private val HI_TYPES = setOf("Encounter", "Condition", "Observation", "MedicationRequest", "DiagnosticReport")
  }
}
