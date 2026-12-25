package com.squamed.core.mrdops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.mrdops.api.CertificateCancelDto
import com.squamed.core.mrdops.api.CertificateCreateDto
import com.squamed.core.mrdops.api.CertificateView
import com.squamed.core.mrdops.api.ChartCreateDto
import com.squamed.core.mrdops.api.ChartStatusDto
import com.squamed.core.mrdops.api.ChartView
import com.squamed.core.mrdops.api.ConsentCreateDto
import com.squamed.core.mrdops.api.ConsentRecordView
import com.squamed.core.mrdops.api.ConsentSignDto
import com.squamed.core.mrdops.api.ConsentWithdrawDto
import com.squamed.core.mrdops.api.CourtSummonsCreateDto
import com.squamed.core.mrdops.api.CourtSummonsStatusDto
import com.squamed.core.mrdops.api.CourtSummonsView
import com.squamed.core.mrdops.api.MrdOpsSummaryView
import com.squamed.core.mrdops.api.ReleaseCreateDto
import com.squamed.core.mrdops.api.ReleaseStatusDto
import com.squamed.core.mrdops.api.ReleaseView
import com.squamed.core.mrdops.domain.ConsentRecord
import com.squamed.core.mrdops.domain.CourtSummons
import com.squamed.core.mrdops.domain.MedicalCertificate
import com.squamed.core.mrdops.domain.MedicalRecordChart
import com.squamed.core.mrdops.domain.RecordRelease
import com.squamed.core.mrdops.repository.ConsentRecordRepository
import com.squamed.core.mrdops.repository.CourtSummonsRepository
import com.squamed.core.mrdops.repository.MedicalCertificateRepository
import com.squamed.core.mrdops.repository.MedicalRecordChartRepository
import com.squamed.core.mrdops.repository.RecordReleaseRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.util.UUID

@Service
class MrdOpsService(
  private val chartRepository: MedicalRecordChartRepository,
  private val releaseRepository: RecordReleaseRepository,
  private val certificateRepository: MedicalCertificateRepository,
  private val courtSummonsRepository: CourtSummonsRepository,
  private val consentRepository: ConsentRecordRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  // --- Medical record charts -------------------------------------------------

  @Transactional(readOnly = true)
  fun listCharts(
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<ChartView> {
    val normalizedStatus = normalizeEnum(status)
    if (normalizedStatus != null && normalizedStatus !in CHART_STATUSES) {
      throw IllegalArgumentException("MRDOPS_INVALID_CHART_STATUS")
    }
    return chartRepository.search(hospitalId, patientId, normalizedStatus).map { ChartView.from(it) }
  }

  @Transactional
  fun createChart(
    dto: ChartCreateDto,
    actorId: UUID,
    hospitalId: UUID,
  ): ChartView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("MRDOPS_PATIENT_REQUIRED")
    val mrNumber =
      dto.mrNumber
        ?.trim()
        ?.take(80)
        ?.ifEmpty { null } ?: throw IllegalArgumentException("MRDOPS_MR_NUMBER_REQUIRED")
    val row =
      chartRepository.save(
        MedicalRecordChart(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = dto.encounterId,
          admissionId = dto.admissionId,
          mrNumber = mrNumber,
          status = "ACTIVE",
          location =
            dto.location
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          receivedAt = dto.receivedAt ?: Instant.now(),
          notes =
            dto.notes
              ?.trim()
              ?.take(2000)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ChartView.from(row)
  }

  @Transactional
  fun updateChartStatus(
    id: UUID,
    dto: ChartStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ChartView {
    val row = chartRepository.findById(id).orElseThrow { IllegalArgumentException("MRDOPS_CHART_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = normalizeEnum(dto.status) ?: throw IllegalArgumentException("MRDOPS_STATUS_REQUIRED")
    if (status !in CHART_STATUSES) throw IllegalArgumentException("MRDOPS_INVALID_CHART_STATUS")
    row.status = status
    row.archivedAt =
      when (status) {
        "ARCHIVED" -> row.archivedAt ?: Instant.now()
        "ACTIVE" -> null
        else -> row.archivedAt
      }
    row.updatedBy = actorId
    return ChartView.from(chartRepository.save(row))
  }

  // --- Record release --------------------------------------------------------

  @Transactional(readOnly = true)
  fun listReleases(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<ReleaseView> {
    val normalizedStatus = normalizeEnum(status)
    if (normalizedStatus != null && normalizedStatus !in RELEASE_STATUSES) {
      throw IllegalArgumentException("MRDOPS_INVALID_RELEASE_STATUS")
    }
    return releaseRepository.search(hospitalId, patientId, normalizedStatus).map { ReleaseView.from(it) }
  }

  @Transactional
  fun createRelease(
    dto: ReleaseCreateDto,
    actorId: UUID,
    hospitalId: UUID,
  ): ReleaseView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("MRDOPS_PATIENT_REQUIRED")
    val requesterName =
      dto.requesterName
        ?.trim()
        ?.take(200)
        ?.ifEmpty { null } ?: throw IllegalArgumentException("MRDOPS_REQUESTER_REQUIRED")
    dto.copies?.also { if (it !in 1..100) throw IllegalArgumentException("MRDOPS_INVALID_COPIES") }
    dto.feeInr?.also { if (it.signum() < 0) throw IllegalArgumentException("MRDOPS_INVALID_FEE") }
    val row =
      releaseRepository.save(
        RecordRelease(
          hospitalId = hospitalId,
          patientId = patientId,
          chartId = dto.chartId,
          requesterName = requesterName,
          requesterRelation =
            dto.requesterRelation
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          purpose =
            dto.purpose
              ?.trim()
              ?.take(2000)
              ?.ifEmpty { null },
          status = "REQUESTED",
          requestedAt = Instant.now(),
          copies = dto.copies,
          feeInr = dto.feeInr,
          notes =
            dto.notes
              ?.trim()
              ?.take(2000)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ReleaseView.from(row)
  }

  @Transactional
  fun updateReleaseStatus(
    id: UUID,
    dto: ReleaseStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ReleaseView {
    val row = releaseRepository.findById(id).orElseThrow { IllegalArgumentException("MRDOPS_RELEASE_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = normalizeEnum(dto.status) ?: throw IllegalArgumentException("MRDOPS_STATUS_REQUIRED")
    if (status !in RELEASE_TRANSITIONS) throw IllegalArgumentException("MRDOPS_INVALID_RELEASE_STATUS")
    if (row.status == "RELEASED") throw IllegalArgumentException("MRDOPS_RELEASE_ALREADY_RELEASED")
    if (row.status == "REJECTED") throw IllegalArgumentException("MRDOPS_RELEASE_ALREADY_REJECTED")
    val now = Instant.now()
    row.status = status
    if (status == "APPROVED" || status == "RELEASED") row.approvedBy = row.approvedBy ?: actorId
    if (status == "RELEASED") row.releasedAt = row.releasedAt ?: now
    dto.notes
      ?.trim()
      ?.take(2000)
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    val saved = releaseRepository.save(row)
    if (status == "RELEASED") {
      publish(
        eventType = "mrdops.record_released",
        entityType = "record_release",
        entityId = saved.id,
        hospitalId = saved.hospitalId,
        actorId = actorId,
        payload =
          mapOf(
            "releaseId" to saved.id,
            "patientId" to saved.patientId,
            "chartId" to saved.chartId,
            "copies" to saved.copies,
          ),
      )
    }
    return ReleaseView.from(saved)
  }

  // --- Medical certificates --------------------------------------------------

  @Transactional(readOnly = true)
  fun listCertificates(
    patientId: UUID?,
    certificateType: String?,
    hospitalId: UUID?,
  ): List<CertificateView> {
    val normalizedType = normalizeEnum(certificateType)
    if (normalizedType != null && normalizedType !in CERTIFICATE_TYPES) {
      throw IllegalArgumentException("MRDOPS_INVALID_CERTIFICATE_TYPE")
    }
    return certificateRepository.search(hospitalId, patientId, normalizedType).map { CertificateView.from(it) }
  }

  @Transactional
  fun createCertificate(
    dto: CertificateCreateDto,
    actorId: UUID,
    hospitalId: UUID,
  ): CertificateView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("MRDOPS_PATIENT_REQUIRED")
    val certificateType = normalizeEnum(dto.certificateType) ?: throw IllegalArgumentException("MRDOPS_CERTIFICATE_TYPE_REQUIRED")
    if (certificateType !in CERTIFICATE_TYPES) throw IllegalArgumentException("MRDOPS_INVALID_CERTIFICATE_TYPE")
    if (dto.validFrom != null && dto.validTo != null && dto.validTo.isBefore(dto.validFrom)) {
      throw IllegalArgumentException("MRDOPS_INVALID_VALIDITY")
    }
    val certificateNumber =
      dto.certificateNumber
        ?.trim()
        ?.take(80)
        ?.ifEmpty { null } ?: nextCertificateNumber(hospitalId)
    val row =
      certificateRepository.save(
        MedicalCertificate(
          hospitalId = hospitalId,
          patientId = patientId,
          certificateType = certificateType,
          certificateNumber = certificateNumber,
          issuedAt = dto.issuedAt ?: Instant.now(),
          issuedBy = dto.issuedBy ?: actorId,
          validFrom = dto.validFrom,
          validTo = dto.validTo,
          content =
            dto.content
              ?.trim()
              ?.take(8000)
              ?.ifEmpty { null },
          status = "ISSUED",
          notes =
            dto.notes
              ?.trim()
              ?.take(2000)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    publish(
      eventType = "mrdops.certificate_issued",
      entityType = "medical_certificate",
      entityId = row.id,
      hospitalId = hospitalId,
      actorId = actorId,
      payload =
        mapOf(
          "certificateId" to row.id,
          "patientId" to patientId,
          "certificateType" to certificateType,
          "certificateNumber" to certificateNumber,
        ),
    )
    return CertificateView.from(row)
  }

  @Transactional
  fun cancelCertificate(
    id: UUID,
    dto: CertificateCancelDto?,
    actorId: UUID,
    hospitalId: UUID?,
  ): CertificateView {
    val row = certificateRepository.findById(id).orElseThrow { IllegalArgumentException("MRDOPS_CERTIFICATE_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.status == "CANCELLED") throw IllegalArgumentException("MRDOPS_CERTIFICATE_ALREADY_CANCELLED")
    row.status = "CANCELLED"
    dto
      ?.notes
      ?.trim()
      ?.take(2000)
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return CertificateView.from(certificateRepository.save(row))
  }

  private fun nextCertificateNumber(hospitalId: UUID): String {
    val prefix = "CERT-${Year.now().value}-"
    var seq = certificateRepository.countByHospitalId(hospitalId) + 1
    while (certificateRepository.existsByHospitalIdAndCertificateNumber(hospitalId, prefix + seq.toString().padStart(4, '0'))) seq++
    return prefix + seq.toString().padStart(4, '0')
  }

  // --- Court summons ---------------------------------------------------------

  @Transactional(readOnly = true)
  fun listCourtSummons(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<CourtSummonsView> {
    val normalizedStatus = normalizeEnum(status)
    if (normalizedStatus != null && normalizedStatus !in COURT_STATUSES) {
      throw IllegalArgumentException("MRDOPS_INVALID_COURT_STATUS")
    }
    return courtSummonsRepository.search(hospitalId, patientId, normalizedStatus).map { CourtSummonsView.from(it) }
  }

  @Transactional
  fun createCourtSummons(
    dto: CourtSummonsCreateDto,
    actorId: UUID,
    hospitalId: UUID,
  ): CourtSummonsView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("MRDOPS_PATIENT_REQUIRED")
    val caseNumber =
      dto.caseNumber
        ?.trim()
        ?.take(120)
        ?.ifEmpty { null } ?: throw IllegalArgumentException("MRDOPS_CASE_NUMBER_REQUIRED")
    val courtName =
      dto.courtName
        ?.trim()
        ?.take(200)
        ?.ifEmpty { null } ?: throw IllegalArgumentException("MRDOPS_COURT_NAME_REQUIRED")
    val receivedDate = dto.receivedDate ?: LocalDate.now()
    if (dto.dueDate != null && dto.dueDate.isBefore(receivedDate)) throw IllegalArgumentException("MRDOPS_INVALID_DUE_DATE")
    val row =
      courtSummonsRepository.save(
        CourtSummons(
          hospitalId = hospitalId,
          patientId = patientId,
          chartId = dto.chartId,
          caseNumber = caseNumber,
          courtName = courtName,
          receivedDate = receivedDate,
          dueDate = dto.dueDate,
          status = "RECEIVED",
          notes =
            dto.notes
              ?.trim()
              ?.take(2000)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return CourtSummonsView.from(row)
  }

  @Transactional
  fun updateCourtSummonsStatus(
    id: UUID,
    dto: CourtSummonsStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): CourtSummonsView {
    val row = courtSummonsRepository.findById(id).orElseThrow { IllegalArgumentException("MRDOPS_COURT_SUMMONS_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = normalizeEnum(dto.status) ?: throw IllegalArgumentException("MRDOPS_STATUS_REQUIRED")
    if (status !in COURT_TRANSITIONS) throw IllegalArgumentException("MRDOPS_INVALID_COURT_STATUS")
    if (row.status == "CLOSED") throw IllegalArgumentException("MRDOPS_COURT_SUMMONS_ALREADY_CLOSED")
    row.status = status
    if (status == "SUBMITTED") row.submittedAt = row.submittedAt ?: Instant.now()
    dto.notes
      ?.trim()
      ?.take(2000)
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return CourtSummonsView.from(courtSummonsRepository.save(row))
  }

  // --- Consent records -------------------------------------------------------

  @Transactional(readOnly = true)
  fun listConsents(
    patientId: UUID?,
    consentType: String?,
    status: String?,
    hospitalId: UUID?,
  ): List<ConsentRecordView> {
    val normalizedType = normalizeEnum(consentType)
    if (normalizedType != null && normalizedType !in CONSENT_TYPES) {
      throw IllegalArgumentException("MRDOPS_INVALID_CONSENT_TYPE")
    }
    val normalizedStatus = normalizeEnum(status)
    if (normalizedStatus != null && normalizedStatus !in CONSENT_STATUSES) {
      throw IllegalArgumentException("MRDOPS_INVALID_CONSENT_STATUS")
    }
    return consentRepository.search(hospitalId, patientId, normalizedType, normalizedStatus).map { ConsentRecordView.from(it) }
  }

  @Transactional
  fun createConsent(
    dto: ConsentCreateDto,
    actorId: UUID,
    hospitalId: UUID,
  ): ConsentRecordView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("MRDOPS_PATIENT_REQUIRED")
    val consentType = normalizeEnum(dto.consentType) ?: throw IllegalArgumentException("MRDOPS_CONSENT_TYPE_REQUIRED")
    if (consentType !in CONSENT_TYPES) throw IllegalArgumentException("MRDOPS_INVALID_CONSENT_TYPE")
    val languageCode =
      dto.languageCode
        ?.trim()
        ?.lowercase()
        ?.take(10)
        ?.ifEmpty { null } ?: "en"
    val row =
      consentRepository.save(
        ConsentRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = dto.encounterId,
          consentType = consentType,
          languageCode = languageCode,
          status = "PENDING",
          consentedBy =
            dto.consentedBy
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          witnessName =
            dto.witnessName
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          surrogateRelation =
            dto.surrogateRelation
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          expiresAt = dto.expiresAt,
          notes =
            dto.notes
              ?.trim()
              ?.take(2000)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ConsentRecordView.from(row)
  }

  @Transactional
  fun signConsent(
    id: UUID,
    dto: ConsentSignDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ConsentRecordView {
    val row = consentRepository.findById(id).orElseThrow { IllegalArgumentException("MRDOPS_CONSENT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.status == "WITHDRAWN") throw IllegalArgumentException("MRDOPS_CONSENT_WITHDRAWN")
    if (row.status == "SIGNED") throw IllegalArgumentException("MRDOPS_CONSENT_ALREADY_SIGNED")
    if (row.status != "PENDING") throw IllegalArgumentException("MRDOPS_CONSENT_NOT_PENDING")
    val evidenceType = normalizeEnum(dto.evidenceType)
    if (evidenceType != null && evidenceType !in EVIDENCE_TYPES) {
      throw IllegalArgumentException("MRDOPS_INVALID_EVIDENCE_TYPE")
    }
    dto.consentedBy
      ?.trim()
      ?.take(200)
      ?.ifEmpty { null }
      ?.let { row.consentedBy = it }
    dto.witnessName
      ?.trim()
      ?.take(200)
      ?.ifEmpty { null }
      ?.let { row.witnessName = it }
    dto.surrogateRelation
      ?.trim()
      ?.take(120)
      ?.ifEmpty { null }
      ?.let { row.surrogateRelation = it }
    if (evidenceType != null) row.evidenceType = evidenceType
    dto.evidenceReference
      ?.trim()
      ?.take(400)
      ?.ifEmpty { null }
      ?.let { row.evidenceReference = it }
    row.status = "SIGNED"
    row.signedAt = Instant.now()
    row.updatedBy = actorId
    val saved = consentRepository.save(row)
    publish(
      eventType = "mrdops.consent_signed",
      entityType = "consent_record",
      entityId = saved.id,
      hospitalId = saved.hospitalId,
      actorId = actorId,
      payload =
        mapOf(
          "consentId" to saved.id,
          "patientId" to saved.patientId,
          "consentType" to saved.consentType,
          "languageCode" to saved.languageCode,
          "evidenceType" to saved.evidenceType,
        ),
    )
    return ConsentRecordView.from(saved)
  }

  @Transactional
  fun withdrawConsent(
    id: UUID,
    dto: ConsentWithdrawDto?,
    actorId: UUID,
    hospitalId: UUID?,
  ): ConsentRecordView {
    val row = consentRepository.findById(id).orElseThrow { IllegalArgumentException("MRDOPS_CONSENT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.status == "WITHDRAWN") throw IllegalArgumentException("MRDOPS_CONSENT_ALREADY_WITHDRAWN")
    row.status = "WITHDRAWN"
    dto
      ?.notes
      ?.trim()
      ?.take(2000)
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return ConsentRecordView.from(consentRepository.save(row))
  }

  // --- Summary ---------------------------------------------------------------

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): MrdOpsSummaryView =
    MrdOpsSummaryView(
      activeCharts = chartRepository.countByStatus(hospitalId, "ACTIVE"),
      pendingReleases = releaseRepository.countByStatus(hospitalId, "REQUESTED"),
      certificatesIssued = certificateRepository.countByStatus(hospitalId, "ISSUED"),
      openCourtSummons = courtSummonsRepository.countOpen(hospitalId),
      signedConsents = consentRepository.countByStatus(hospitalId, "SIGNED"),
      pendingConsents = consentRepository.countByStatus(hospitalId, "PENDING"),
    )

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    actorId: UUID,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "mrdops-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + mapOf("location" to "MRD", "actorId" to actorId),
      ),
    )
  }

  private fun normalizeEnum(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  companion object {
    private val CHART_STATUSES = setOf("ACTIVE", "ARCHIVED", "RELEASED")
    private val RELEASE_STATUSES = setOf("REQUESTED", "APPROVED", "RELEASED", "REJECTED")
    private val RELEASE_TRANSITIONS = setOf("APPROVED", "RELEASED", "REJECTED")
    private val CERTIFICATE_TYPES = setOf("FITNESS", "SICK_LEAVE", "DISABILITY", "BIRTH", "DEATH", "MEDICAL")
    private val COURT_STATUSES = setOf("RECEIVED", "SUBMITTED", "CLOSED")
    private val COURT_TRANSITIONS = setOf("SUBMITTED", "CLOSED")
    private val CONSENT_TYPES = setOf("GENERAL", "PROCEDURE", "ANESTHESIA", "BLOOD_TRANSFUSION", "TELEMEDICINE", "DPDP")
    private val CONSENT_STATUSES = setOf("PENDING", "SIGNED", "REFUSED", "WITHDRAWN")
    private val EVIDENCE_TYPES = setOf("SIGNATURE", "OTP", "AUDIO_VIDEO")
  }
}
