package com.squamed.core.publichealth.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.publichealth.api.CaseSummaryView
import com.squamed.core.publichealth.api.CloseOutbreakDto
import com.squamed.core.publichealth.api.CreateNotifiableCaseDto
import com.squamed.core.publichealth.api.CreateOutbreakDto
import com.squamed.core.publichealth.api.DiseaseMasterView
import com.squamed.core.publichealth.api.EnrollProgramDto
import com.squamed.core.publichealth.api.NotifiableCaseView
import com.squamed.core.publichealth.api.NotifyCaseDto
import com.squamed.core.publichealth.api.OutbreakAlertView
import com.squamed.core.publichealth.api.ProgramEnrollmentView
import com.squamed.core.publichealth.api.ProgramMasterView
import com.squamed.core.publichealth.api.UpdateCaseStatusDto
import com.squamed.core.publichealth.api.UpdateEnrollmentStatusDto
import com.squamed.core.publichealth.domain.NotifiableCase
import com.squamed.core.publichealth.domain.OutbreakAlert
import com.squamed.core.publichealth.domain.ProgramEnrollment
import com.squamed.core.publichealth.repository.NationalProgramMasterRepository
import com.squamed.core.publichealth.repository.NotifiableCaseRepository
import com.squamed.core.publichealth.repository.NotifiableDiseaseMasterRepository
import com.squamed.core.publichealth.repository.OutbreakAlertRepository
import com.squamed.core.publichealth.repository.ProgramEnrollmentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class PublicHealthService(
  private val diseaseMasterRepository: NotifiableDiseaseMasterRepository,
  private val caseRepository: NotifiableCaseRepository,
  private val outbreakRepository: OutbreakAlertRepository,
  private val programMasterRepository: NationalProgramMasterRepository,
  private val enrollmentRepository: ProgramEnrollmentRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  private val caseStatuses = setOf("REPORTED", "NOTIFIED", "CONFIRMED", "DISCARDED", "CLOSED")
  private val enrollmentStatuses = setOf("ACTIVE", "ON_HOLD", "COMPLETED", "DISCONTINUED")

  @Transactional(readOnly = true)
  fun listDiseases(): List<DiseaseMasterView> = diseaseMasterRepository.findByIsActiveTrueOrderBySortOrderAscNameAsc().map { DiseaseMasterView.from(it) }

  @Transactional(readOnly = true)
  fun listCases(
    hospitalId: UUID,
    status: String?,
    diseaseCode: String?,
    patientId: UUID?,
  ): List<NotifiableCaseView> {
    var rows = caseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    if (!status.isNullOrBlank()) {
      val wanted = status.trim().uppercase()
      rows = rows.filter { it.status.equals(wanted, ignoreCase = true) }
    }
    if (!diseaseCode.isNullOrBlank()) {
      val wanted = diseaseCode.trim().uppercase()
      rows = rows.filter { it.diseaseCode.equals(wanted, ignoreCase = true) }
    }
    if (patientId != null) {
      rows = rows.filter { it.patientId == patientId }
    }
    return rows.map { NotifiableCaseView.from(it) }
  }

  @Transactional
  fun createCase(
    hospitalId: UUID,
    dto: CreateNotifiableCaseDto,
    actorId: UUID?,
  ): NotifiableCaseView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("CASE_PATIENT_REQUIRED")
    val diseaseCode =
      dto.diseaseCode
        ?.trim()
        ?.ifEmpty { null }
        ?.uppercase()
        ?: throw IllegalArgumentException("CASE_DISEASE_REQUIRED")
    val disease =
      diseaseMasterRepository
        .findById(diseaseCode)
        .filter { it.isActive }
        .orElseThrow { IllegalArgumentException("DISEASE_CODE_INVALID") }
    val saved =
      caseRepository.save(
        NotifiableCase(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = dto.encounterId,
          diseaseCode = disease.code,
          diseaseName = disease.name,
          severity =
            dto.severity
              ?.trim()
              ?.ifEmpty { null }
              ?.uppercase(),
          status = "REPORTED",
          notificationStatus = "PENDING",
          authority = disease.authority,
          notes = dto.notes?.trim()?.ifEmpty { null },
          reportedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "publichealth.case_reported",
        occurredAt = Instant.now(),
        source = "public-health-service",
        entityType = "notifiable_case",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "patientId" to saved.patientId,
            "diseaseCode" to saved.diseaseCode,
            "diseaseName" to saved.diseaseName,
            "severity" to saved.severity,
            "location" to "PUBLIC_HEALTH",
          ),
      ),
    )
    return NotifiableCaseView.from(saved)
  }

  @Transactional
  fun notifyCase(
    id: UUID,
    hospitalId: UUID,
    dto: NotifyCaseDto,
    actorId: UUID?,
  ): NotifiableCaseView {
    val record =
      caseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("NOTIFIABLE_CASE_NOT_FOUND")
    if (record.status == "CLOSED" || record.status == "DISCARDED") {
      throw IllegalStateException("CASE_NOT_NOTIFIABLE")
    }
    dto.idspReference
      ?.trim()
      ?.ifEmpty { null }
      ?.let { record.idspReference = it }
    dto.ihihpReference
      ?.trim()
      ?.ifEmpty { null }
      ?.let { record.ihihpReference = it }
    dto.authority
      ?.trim()
      ?.ifEmpty { null }
      ?.let { record.authority = it }
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { record.notes = it }
    record.notificationStatus = "NOTIFIED"
    record.notifiedAt = Instant.now()
    record.status = "NOTIFIED"
    record.updatedBy = actorId
    val saved = caseRepository.save(record)
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "publichealth.case_notified",
        occurredAt = Instant.now(),
        source = "public-health-service",
        entityType = "notifiable_case",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "patientId" to saved.patientId,
            "diseaseCode" to saved.diseaseCode,
            "authority" to saved.authority,
            "idspReference" to saved.idspReference,
            "ihihpReference" to saved.ihihpReference,
            "location" to "PUBLIC_HEALTH",
          ),
      ),
    )
    return NotifiableCaseView.from(saved)
  }

  @Transactional
  fun updateCaseStatus(
    id: UUID,
    hospitalId: UUID,
    dto: UpdateCaseStatusDto,
    actorId: UUID?,
  ): NotifiableCaseView {
    val status =
      dto.status
        ?.trim()
        ?.ifEmpty { null }
        ?.uppercase()
        ?: throw IllegalArgumentException("CASE_STATUS_REQUIRED")
    if (status !in caseStatuses) throw IllegalArgumentException("CASE_STATUS_INVALID")
    val record =
      caseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("NOTIFIABLE_CASE_NOT_FOUND")
    record.status = status
    dto.outcome
      ?.trim()
      ?.ifEmpty { null }
      ?.let { record.outcome = it }
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { record.notes = it }
    record.updatedBy = actorId
    return NotifiableCaseView.from(caseRepository.save(record))
  }

  @Transactional(readOnly = true)
  fun caseSummary(hospitalId: UUID): CaseSummaryView {
    val rows = caseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return CaseSummaryView(
      total = rows.size,
      byDiseaseCode = rows.groupingBy { it.diseaseCode }.eachCount(),
      byStatus = rows.groupingBy { it.status }.eachCount(),
      byNotificationStatus = rows.groupingBy { it.notificationStatus }.eachCount(),
    )
  }

  @Transactional(readOnly = true)
  fun listOutbreaks(
    hospitalId: UUID,
    status: String?,
  ): List<OutbreakAlertView> {
    var rows = outbreakRepository.findByHospitalIdOrderByDetectedAtDesc(hospitalId)
    if (!status.isNullOrBlank()) {
      val wanted = status.trim().uppercase()
      rows = rows.filter { it.status.equals(wanted, ignoreCase = true) }
    }
    return rows.map { OutbreakAlertView.from(it) }
  }

  @Transactional
  fun createOutbreak(
    hospitalId: UUID,
    dto: CreateOutbreakDto,
    actorId: UUID?,
  ): OutbreakAlertView {
    val diseaseCode =
      dto.diseaseCode
        ?.trim()
        ?.ifEmpty { null }
        ?.uppercase()
        ?: throw IllegalArgumentException("OUTBREAK_DISEASE_REQUIRED")
    if (diseaseMasterRepository.findById(diseaseCode).isEmpty) {
      throw IllegalArgumentException("DISEASE_CODE_INVALID")
    }
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("OUTBREAK_TITLE_REQUIRED")
    val casesCount = dto.casesCount ?: 0
    if (casesCount < 0) throw IllegalArgumentException("OUTBREAK_CASES_COUNT_INVALID")
    val saved =
      outbreakRepository.save(
        OutbreakAlert(
          hospitalId = hospitalId,
          diseaseCode = diseaseCode,
          title = title,
          area = dto.area?.trim()?.ifEmpty { null },
          casesCount = casesCount,
          status = "OPEN",
          detectedAt = Instant.now(),
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "publichealth.outbreak_detected",
        occurredAt = Instant.now(),
        source = "public-health-service",
        entityType = "outbreak_alert",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "diseaseCode" to saved.diseaseCode,
            "title" to saved.title,
            "area" to saved.area,
            "casesCount" to saved.casesCount,
            "location" to "PUBLIC_HEALTH",
          ),
      ),
    )
    return OutbreakAlertView.from(saved)
  }

  @Transactional
  fun closeOutbreak(
    id: UUID,
    hospitalId: UUID,
    dto: CloseOutbreakDto?,
    actorId: UUID?,
  ): OutbreakAlertView {
    val record =
      outbreakRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OUTBREAK_NOT_FOUND")
    if (record.status == "CLOSED") throw IllegalStateException("OUTBREAK_ALREADY_CLOSED")
    record.status = "CLOSED"
    record.closedAt = Instant.now()
    dto
      ?.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { record.notes = it }
    record.updatedBy = actorId
    return OutbreakAlertView.from(outbreakRepository.save(record))
  }

  @Transactional(readOnly = true)
  fun listPrograms(): List<ProgramMasterView> = programMasterRepository.findByIsActiveTrueOrderBySortOrderAscNameAsc().map { ProgramMasterView.from(it) }

  @Transactional(readOnly = true)
  fun listEnrollments(
    hospitalId: UUID,
    programCode: String?,
    patientId: UUID?,
    status: String?,
  ): List<ProgramEnrollmentView> {
    var rows = enrollmentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    if (!programCode.isNullOrBlank()) {
      val wanted = programCode.trim().uppercase()
      rows = rows.filter { it.programCode.equals(wanted, ignoreCase = true) }
    }
    if (patientId != null) {
      rows = rows.filter { it.patientId == patientId }
    }
    if (!status.isNullOrBlank()) {
      val wanted = status.trim().uppercase()
      rows = rows.filter { it.status.equals(wanted, ignoreCase = true) }
    }
    return rows.map { ProgramEnrollmentView.from(it) }
  }

  @Transactional
  fun enroll(
    hospitalId: UUID,
    dto: EnrollProgramDto,
    actorId: UUID?,
  ): ProgramEnrollmentView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("ENROLLMENT_PATIENT_REQUIRED")
    val programCode =
      dto.programCode
        ?.trim()
        ?.ifEmpty { null }
        ?.uppercase()
        ?: throw IllegalArgumentException("ENROLLMENT_PROGRAM_REQUIRED")
    val program =
      programMasterRepository
        .findById(programCode)
        .filter { it.isActive }
        .orElseThrow { IllegalArgumentException("PROGRAM_CODE_INVALID") }
    val saved =
      enrollmentRepository.save(
        ProgramEnrollment(
          hospitalId = hospitalId,
          patientId = patientId,
          programCode = program.code,
          programName = program.name,
          enrollmentNumber = dto.enrollmentNumber?.trim()?.ifEmpty { null },
          status = "ACTIVE",
          startDate = dto.startDate ?: LocalDate.now(),
          nextReviewDate = dto.nextReviewDate,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ProgramEnrollmentView.from(saved)
  }

  @Transactional
  fun updateEnrollmentStatus(
    id: UUID,
    hospitalId: UUID,
    dto: UpdateEnrollmentStatusDto,
    actorId: UUID?,
  ): ProgramEnrollmentView {
    val status =
      dto.status
        ?.trim()
        ?.ifEmpty { null }
        ?.uppercase()
        ?: throw IllegalArgumentException("ENROLLMENT_STATUS_REQUIRED")
    if (status !in enrollmentStatuses) throw IllegalArgumentException("ENROLLMENT_STATUS_INVALID")
    val record =
      enrollmentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENROLLMENT_NOT_FOUND")
    record.status = status
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { record.notes = it }
    dto.nextReviewDate?.let { record.nextReviewDate = it }
    record.updatedBy = actorId
    return ProgramEnrollmentView.from(enrollmentRepository.save(record))
  }
}
