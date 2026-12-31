package com.squamed.core.dpdp.service

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.consent.repository.ConsentRepository
import com.squamed.core.dpdp.repository.CareTransitionRepository
import com.squamed.core.dpdp.repository.DpdpRequestRepository
import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.util.UUID

data class DpdpRequestCreateDto(
  val patientId: UUID? = null,
  /** ACCESS | ERASURE | CORRECTION | WITHDRAWAL | GRIEVANCE */
  val requestType: String? = null,
  val note: String? = null,
  /** For CORRECTION: fields to update (phone, email, addressLine1, addressLine2, firstName, lastName). */
  val details: JsonNode? = null,
  /** STAFF | PORTAL */
  val channel: String? = null,
)

data class DpdpRequestView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val requestType: String,
  val status: String,
  val note: String?,
  val fulfilledAt: Instant?,
  val createdAt: Instant?,
  val dueAt: Instant? = null,
  val resolutionNote: String? = null,
  val details: JsonNode? = null,
  val responsePayload: JsonNode? = null,
  val channel: String? = "STAFF",
) {
  companion object {
    fun from(e: DpdpRequest) =
      DpdpRequestView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.requestType,
        e.status,
        e.note,
        e.fulfilledAt,
        e.createdAt,
        e.dueAt,
        e.resolutionNote,
        e.details,
        e.responsePayload,
        e.channel,
      )
  }
}

data class DpdpFulfilResult(
  val request: DpdpRequestView,
  /** For ACCESS: the principal's own data. For ERASURE: what was anonymised. */
  val data: Map<String, Any?>,
)

data class CareTransitionCreateDto(
  val patientId: UUID? = null,
  val fromFlow: String? = null,
  val toFlow: String? = null,
  val reason: String? = null,
)

data class CareTransitionView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val fromFlow: String,
  val toFlow: String,
  val reason: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: CareTransition) = CareTransitionView(e.id, e.hospitalId, e.patientId, e.fromFlow, e.toFlow, e.reason, e.createdAt)
  }
}

/**
 * H3.7: the data principal's rights under the DPDP Act. ACCESS returns what the hospital holds about
 * them; ERASURE anonymises the person while the clinical record stays (a hospital may not delete care).
 * The care-transition log records the flow handoffs F-G so nothing moves without a trail.
 */
@Service
class DpdpService(
  private val requestRepository: DpdpRequestRepository,
  private val transitionRepository: CareTransitionRepository,
  private val patientRepository: PatientRecordRepository,
  private val encounterRepository: EncounterRepository,
  private val admissionRepository: AdmissionRepository,
  private val consentRepository: ConsentRepository,
  private val objectMapper: com.fasterxml.jackson.databind.ObjectMapper,
  private val patientIdentifierRepository: com.squamed.core.patient.repository.PatientIdentifierRepository,
  private val addressRepository: com.squamed.core.patient.repository.AddressRepository,
  private val contactPointRepository: com.squamed.core.patient.repository.ContactPointRepository,
  private val abhaLinkRepository: com.squamed.core.abdm.repository.AbhaLinkRepository,
) {
  @Transactional
  fun raise(
    hospitalId: UUID,
    dto: DpdpRequestCreateDto,
    actorId: UUID?,
  ): DpdpRequestView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("DPDP_PATIENT_REQUIRED")
    val type = (dto.requestType ?: throw IllegalArgumentException("DPDP_TYPE_REQUIRED")).uppercase()
    if (type !in TYPES) throw IllegalArgumentException("DPDP_TYPE_INVALID")
    val saved =
      DpdpRequest(
        hospitalId = hospitalId,
        patientId = patientId,
        requestType = type,
        note = dto.note,
        dueAt = Instant.now().plus(Duration.ofDays(30)),
        details = dto.details,
        channel =
          dto.channel
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "STAFF",
      ).also { it.createdBy = actorId }
    return DpdpRequestView.from(requestRepository.save(saved))
  }

  @Transactional(readOnly = true)
  fun requests(hospitalId: UUID?): List<DpdpRequestView> = requestRepository.findAllForHospital(hospitalId).map(DpdpRequestView::from)

  @Transactional
  fun fulfil(
    hospitalId: UUID,
    id: UUID,
    actorId: UUID?,
  ): DpdpFulfilResult {
    val request =
      requestRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DPDP_REQUEST_NOT_FOUND")
    if (request.status != "RECEIVED") throw IllegalStateException("DPDP_REQUEST_CLOSED")
    val patient =
      patientRepository.findById(request.patientId).orElseThrow {
        IllegalArgumentException("DPDP_PATIENT_NOT_FOUND")
      }
    val data: Map<String, Any?> =
      when (request.requestType) {
        "ACCESS" -> {
          mapOf(
            "patient" to
              mapOf(
                "mrn" to patient.mrn,
                "name" to listOfNotNull(patient.firstName, patient.middleName, patient.lastName).joinToString(" "),
                "gender" to patient.gender,
                "dateOfBirth" to patient.dateOfBirth.toString(),
                "phone" to patient.phone,
                "email" to patient.email,
              ),
            "encounters" to encounterRepository.findByPatientId(request.patientId).size,
            "admissions" to admissionRepository.findByPatientId(request.patientId, hospitalId).size,
            "consents" to consentRepository.findByPatientId(request.patientId).map { it.purpose to it.status },
          )
        }

        "ERASURE" -> {
          val anonymised = DpdpErasure.applyTo(patient)
          patient.updatedBy = actorId
          patientRepository.save(patient)
          val identifiers = patientIdentifierRepository.findByPatientId(request.patientId)
          if (identifiers.isNotEmpty()) patientIdentifierRepository.deleteAll(identifiers)
          val addresses = addressRepository.findByPatientId(request.patientId)
          if (addresses.isNotEmpty()) addressRepository.deleteAll(addresses)
          val contacts = contactPointRepository.findByPatientId(request.patientId)
          if (contacts.isNotEmpty()) contactPointRepository.deleteAll(contacts)
          val abhaLinks = abhaLinkRepository.findAllForHospital(null, request.patientId)
          abhaLinks.forEach { link ->
            link.abhaNumber = null
            link.abhaAddress = null
            link.displayName = null
            link.status = "UNLINKED"
            link.updatedBy = actorId
          }
          if (abhaLinks.isNotEmpty()) abhaLinkRepository.saveAll(abhaLinks)
          mapOf(
            "anonymised" to anonymised,
            "deleted" to
              mapOf(
                "identifiers" to identifiers.size,
                "addresses" to addresses.size,
                "contactPoints" to contacts.size,
              ),
            "abhaLinksUnlinked" to abhaLinks.size,
            "kept" to listOf("mrn", "gender", "birthYear", "clinical records"),
          )
        }

        "CORRECTION" -> {
          val updated = mutableListOf<String>()
          val details = request.details
          details?.get("phone")?.takeIf { !it.isNull() }?.asText()?.let {
            patient.phone = it
            updated.add("phone")
          }
          details?.get("email")?.takeIf { !it.isNull() }?.asText()?.let {
            patient.email = it
            updated.add("email")
          }
          details?.get("addressLine1")?.takeIf { !it.isNull() }?.asText()?.let {
            patient.addressLine1 = it
            updated.add("addressLine1")
          }
          details?.get("addressLine2")?.takeIf { !it.isNull() }?.asText()?.let {
            patient.addressLine2 = it
            updated.add("addressLine2")
          }
          details?.get("firstName")?.takeIf { !it.isNull() }?.asText()?.let {
            patient.firstName = it
            updated.add("firstName")
          }
          details?.get("lastName")?.takeIf { !it.isNull() }?.asText()?.let {
            patient.lastName = it
            updated.add("lastName")
          }
          patient.updatedBy = actorId
          patientRepository.save(patient)
          mapOf("corrected" to updated)
        }

        "WITHDRAWAL" -> {
          val active =
            consentRepository.findByPatient(request.patientId, hospitalId).filter {
              com.squamed.core.consent.domain.Consent
                .effectiveStatus(it.status, it.expiresAt, it.withdrawnAt, Instant.now(), it.revokedAt) == "granted"
            }
          active.forEach {
            it.status = "withdrawn"
            it.withdrawnAt = Instant.now()
            it.withdrawnBy = actorId
            it.updatedBy = actorId
            consentRepository.save(it)
          }
          mapOf("withdrawnConsents" to active.size)
        }

        else -> {
          mapOf("note" to request.note)
        }
      }
    request.status = "FULFILLED"
    request.fulfilledAt = Instant.now()
    request.resolutionNote = request.note
    request.responsePayload = objectMapper.valueToTree(data)
    request.updatedBy = actorId
    return DpdpFulfilResult(DpdpRequestView.from(requestRepository.save(request)), data)
  }

  @Transactional
  fun transition(
    hospitalId: UUID,
    dto: CareTransitionCreateDto,
    actorId: UUID?,
  ): CareTransitionView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("TRANSITION_PATIENT_REQUIRED")
    val from = (dto.fromFlow ?: "").uppercase()
    val to = (dto.toFlow ?: "").uppercase()
    if (from !in FLOWS) throw IllegalArgumentException("TRANSITION_FROM_INVALID")
    if (to !in FLOWS) throw IllegalArgumentException("TRANSITION_TO_INVALID")
    if (from == to) throw IllegalArgumentException("TRANSITION_SAME_FLOW")
    val saved =
      CareTransition(
        hospitalId = hospitalId,
        patientId = patientId,
        fromFlow = from,
        toFlow = to,
        reason = dto.reason,
      ).also { it.createdBy = actorId }
    return CareTransitionView.from(transitionRepository.save(saved))
  }

  @Transactional(readOnly = true)
  fun transitions(hospitalId: UUID?): List<CareTransitionView> = transitionRepository.findAllForHospital(hospitalId).map(CareTransitionView::from)

  companion object {
    private val TYPES = setOf("ACCESS", "ERASURE", "CORRECTION", "WITHDRAWAL", "GRIEVANCE")
    private val FLOWS = setOf("OPD", "ED", "IPD", "DAYCARE", "TELE", "HOMECARE", "DISCHARGE", "PHARMACY", "LAB")
  }
}
