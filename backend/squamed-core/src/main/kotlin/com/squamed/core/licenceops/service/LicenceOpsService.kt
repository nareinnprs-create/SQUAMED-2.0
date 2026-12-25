package com.squamed.core.licenceops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.licenceops.api.ActionCreateDto
import com.squamed.core.licenceops.api.ActionStatusDto
import com.squamed.core.licenceops.api.ActionView
import com.squamed.core.licenceops.api.EvidenceCreateDto
import com.squamed.core.licenceops.api.EvidenceStatusDto
import com.squamed.core.licenceops.api.EvidenceView
import com.squamed.core.licenceops.api.InspectionCreateDto
import com.squamed.core.licenceops.api.InspectionStatusDto
import com.squamed.core.licenceops.api.InspectionView
import com.squamed.core.licenceops.api.LicenceCreateDto
import com.squamed.core.licenceops.api.LicenceOpsSummaryView
import com.squamed.core.licenceops.api.LicenceStatusDto
import com.squamed.core.licenceops.api.LicenceView
import com.squamed.core.licenceops.domain.ComplianceEvidence
import com.squamed.core.licenceops.domain.HospitalLicence
import com.squamed.core.licenceops.domain.InspectionAction
import com.squamed.core.licenceops.domain.InspectionRecord
import com.squamed.core.licenceops.repository.ComplianceEvidenceRepository
import com.squamed.core.licenceops.repository.HospitalLicenceRepository
import com.squamed.core.licenceops.repository.InspectionActionRepository
import com.squamed.core.licenceops.repository.InspectionRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class LicenceOpsService(
  private val licenceRepository: HospitalLicenceRepository,
  private val inspectionRepository: InspectionRecordRepository,
  private val actionRepository: InspectionActionRepository,
  private val evidenceRepository: ComplianceEvidenceRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  private val licenceTypes =
    setOf("CLINICAL_ESTABLISHMENT", "DRUG_LICENCE", "BLOOD_BANK", "AERB", "FIRE", "POLLUTION", "BIOMEDICAL", "NDPS", "OTHER")
  private val licenceStatuses = setOf("VALID", "EXPIRING", "EXPIRED", "SUSPENDED", "CANCELLED")
  private val inspectionTypes = setOf("NABH", "STATE", "DRUGS", "FIRE", "BMW", "AERB", "INTERNAL")
  private val inspectionStatuses = setOf("SCHEDULED", "COMPLETED", "FOLLOW_UP", "CLOSED")
  private val actionSeverities = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
  private val actionStatuses = setOf("OPEN", "IN_PROGRESS", "CLOSED")
  private val evidenceStatuses = setOf("VALID", "EXPIRED", "PENDING")

  private fun String?.trimOrNull(): String? = this?.trim()?.ifEmpty { null }

  private fun computedLicenceStatus(
    validUntil: LocalDate?,
    today: LocalDate = LocalDate.now(),
  ): String =
    when {
      validUntil == null -> "VALID"
      validUntil.isBefore(today) -> "EXPIRED"
      ChronoUnit.DAYS.between(today, validUntil) <= 30 -> "EXPIRING"
      else -> "VALID"
    }

  private fun computedEvidenceStatus(
    validUntil: LocalDate?,
    today: LocalDate = LocalDate.now(),
  ): String =
    when {
      validUntil == null -> "PENDING"
      validUntil.isBefore(today) -> "EXPIRED"
      else -> "VALID"
    }

  private fun publishLicenceEvent(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID?,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "licence-ops-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "COMPLIANCE"),
      ),
    )
  }

  // --- licences --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun listLicences(
    hospitalId: UUID?,
    status: String?,
    licenceType: String?,
  ): List<LicenceView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedType = licenceType.trimOrNull()?.uppercase()
    val rows =
      if (hospitalId != null) licenceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else licenceRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedType == null || it.licenceType.equals(wantedType, ignoreCase = true) }
      .map(LicenceView::from)
  }

  @Transactional
  fun createLicence(
    hospitalId: UUID,
    dto: LicenceCreateDto,
    actorId: UUID?,
  ): LicenceView {
    val type = dto.licenceType.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("LICENCE_TYPE_REQUIRED")
    if (type !in licenceTypes) throw IllegalArgumentException("LICENCE_TYPE_INVALID")
    val number = dto.licenceNumber.trimOrNull() ?: throw IllegalArgumentException("LICENCE_NUMBER_REQUIRED")
    if (dto.validFrom != null && dto.validUntil != null && dto.validUntil.isBefore(dto.validFrom)) {
      throw IllegalArgumentException("LICENCE_DATES_INVALID")
    }
    val saved =
      licenceRepository.save(
        HospitalLicence(
          hospitalId = hospitalId,
          licenceType = type,
          licenceNumber = number,
          issuingAuthority = dto.issuingAuthority.trimOrNull(),
          validFrom = dto.validFrom,
          validUntil = dto.validUntil,
          status = computedLicenceStatus(dto.validUntil),
          documentReference = dto.documentReference.trimOrNull(),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return LicenceView.from(saved)
  }

  @Transactional
  fun verifyLicence(
    hospitalId: UUID?,
    id: UUID,
    actorId: UUID?,
  ): LicenceView {
    val licence =
      licenceRepository.findById(id).orElseThrow { IllegalArgumentException("LICENCE_NOT_FOUND") }
    if (hospitalId != null && licence.hospitalId != hospitalId) throw IllegalArgumentException("LICENCE_NOT_FOUND")
    licence.status = computedLicenceStatus(licence.validUntil)
    licence.verifiedBy = actorId
    licence.verifiedAt = Instant.now()
    licence.updatedBy = actorId
    val saved = licenceRepository.save(licence)
    publishLicenceEvent(
      eventType = "licenceops.licence_verified",
      entityType = "hospital_licence",
      entityId = saved.id,
      hospitalId = saved.hospitalId,
      payload =
        mapOf(
          "licenceId" to saved.id,
          "licenceType" to saved.licenceType,
          "licenceNumber" to saved.licenceNumber,
          "status" to saved.status,
          "validUntil" to saved.validUntil,
          "verifiedBy" to saved.verifiedBy,
        ),
    )
    return LicenceView.from(saved)
  }

  @Transactional
  fun updateLicenceStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: LicenceStatusDto,
    actorId: UUID?,
  ): LicenceView {
    val licence =
      licenceRepository.findById(id).orElseThrow { IllegalArgumentException("LICENCE_NOT_FOUND") }
    if (hospitalId != null && licence.hospitalId != hospitalId) throw IllegalArgumentException("LICENCE_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("LICENCE_STATUS_REQUIRED")
    if (next !in licenceStatuses) throw IllegalArgumentException("LICENCE_STATUS_INVALID")
    licence.status = next
    dto.notes.trimOrNull()?.let { licence.notes = it }
    licence.updatedBy = actorId
    return LicenceView.from(licenceRepository.save(licence))
  }

  // --- inspections -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun listInspections(
    hospitalId: UUID?,
    status: String?,
    inspectionType: String?,
  ): List<InspectionView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedType = inspectionType.trimOrNull()?.uppercase()
    val rows =
      if (hospitalId != null) inspectionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else inspectionRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedType == null || it.inspectionType.equals(wantedType, ignoreCase = true) }
      .map(InspectionView::from)
  }

  @Transactional
  fun createInspection(
    hospitalId: UUID,
    dto: InspectionCreateDto,
    actorId: UUID?,
  ): InspectionView {
    val type = dto.inspectionType.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("INSPECTION_TYPE_REQUIRED")
    if (type !in inspectionTypes) throw IllegalArgumentException("INSPECTION_TYPE_INVALID")
    val status = dto.status.trimOrNull()?.uppercase() ?: "SCHEDULED"
    if (status !in inspectionStatuses) throw IllegalArgumentException("INSPECTION_STATUS_INVALID")
    val saved =
      inspectionRepository.save(
        InspectionRecord(
          hospitalId = hospitalId,
          inspectionType = type,
          scheduledDate = dto.scheduledDate,
          conductedDate = dto.conductedDate,
          inspectorName = dto.inspectorName.trimOrNull(),
          status = status,
          score = dto.score,
          findings = dto.findings.trimOrNull(),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return InspectionView.from(saved)
  }

  @Transactional
  fun updateInspectionStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: InspectionStatusDto,
    actorId: UUID?,
  ): InspectionView {
    val inspection =
      inspectionRepository.findById(id).orElseThrow { IllegalArgumentException("INSPECTION_NOT_FOUND") }
    if (hospitalId != null && inspection.hospitalId != hospitalId) throw IllegalArgumentException("INSPECTION_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("INSPECTION_STATUS_REQUIRED")
    if (next !in inspectionStatuses) throw IllegalArgumentException("INSPECTION_STATUS_INVALID")
    inspection.status = next
    dto.conductedDate?.let { inspection.conductedDate = it }
    if (next == "COMPLETED" && inspection.conductedDate == null) inspection.conductedDate = LocalDate.now()
    dto.score?.let { inspection.score = it }
    dto.findings.trimOrNull()?.let { inspection.findings = it }
    dto.notes.trimOrNull()?.let { inspection.notes = it }
    inspection.updatedBy = actorId
    val saved = inspectionRepository.save(inspection)
    if (next == "COMPLETED") {
      publishLicenceEvent(
        eventType = "licenceops.inspection_completed",
        entityType = "inspection_record",
        entityId = saved.id,
        hospitalId = saved.hospitalId,
        payload =
          mapOf(
            "inspectionId" to saved.id,
            "inspectionType" to saved.inspectionType,
            "status" to saved.status,
            "conductedDate" to saved.conductedDate,
            "score" to saved.score,
            "inspectorName" to saved.inspectorName,
          ),
      )
    }
    return InspectionView.from(saved)
  }

  // --- corrective actions ----------------------------------------------------
  @Transactional(readOnly = true)
  fun listActions(
    hospitalId: UUID?,
    status: String?,
    severity: String?,
    inspectionId: UUID?,
  ): List<ActionView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedSeverity = severity.trimOrNull()?.uppercase()
    val rows =
      if (hospitalId != null) actionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else actionRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedSeverity == null || it.severity.equals(wantedSeverity, ignoreCase = true) }
      .filter { inspectionId == null || it.inspectionId == inspectionId }
      .map(ActionView::from)
  }

  @Transactional
  fun createAction(
    hospitalId: UUID,
    dto: ActionCreateDto,
    actorId: UUID?,
  ): ActionView {
    val inspectionId = dto.inspectionId ?: throw IllegalArgumentException("ACTION_INSPECTION_REQUIRED")
    val inspection =
      inspectionRepository.findById(inspectionId).orElseThrow { IllegalArgumentException("INSPECTION_NOT_FOUND") }
    if (inspection.hospitalId != hospitalId) throw IllegalArgumentException("INSPECTION_NOT_FOUND")
    val finding = dto.finding.trimOrNull() ?: throw IllegalArgumentException("ACTION_FINDING_REQUIRED")
    val severity = dto.severity.trimOrNull()?.uppercase() ?: "MEDIUM"
    if (severity !in actionSeverities) throw IllegalArgumentException("ACTION_SEVERITY_INVALID")
    val saved =
      actionRepository.save(
        InspectionAction(
          hospitalId = hospitalId,
          inspectionId = inspectionId,
          finding = finding,
          severity = severity,
          correctiveAction = dto.correctiveAction.trimOrNull(),
          dueDate = dto.dueDate,
          status = "OPEN",
          evidenceReference = dto.evidenceReference.trimOrNull(),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return ActionView.from(saved)
  }

  @Transactional
  fun updateActionStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: ActionStatusDto,
    actorId: UUID?,
  ): ActionView {
    val action =
      actionRepository.findById(id).orElseThrow { IllegalArgumentException("ACTION_NOT_FOUND") }
    if (hospitalId != null && action.hospitalId != hospitalId) throw IllegalArgumentException("ACTION_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("ACTION_STATUS_REQUIRED")
    if (next !in actionStatuses) throw IllegalArgumentException("ACTION_STATUS_INVALID")
    action.status = next
    if (next == "CLOSED") {
      action.closedAt = dto.closedAt ?: action.closedAt ?: Instant.now()
    } else {
      dto.closedAt?.let { action.closedAt = it }
    }
    dto.evidenceReference.trimOrNull()?.let { action.evidenceReference = it }
    dto.notes.trimOrNull()?.let { action.notes = it }
    action.updatedBy = actorId
    val saved = actionRepository.save(action)
    if (next == "CLOSED") {
      publishLicenceEvent(
        eventType = "licenceops.action_closed",
        entityType = "inspection_action",
        entityId = saved.id,
        hospitalId = saved.hospitalId,
        payload =
          mapOf(
            "actionId" to saved.id,
            "inspectionId" to saved.inspectionId,
            "severity" to saved.severity,
            "status" to saved.status,
            "closedAt" to saved.closedAt,
            "evidenceReference" to saved.evidenceReference,
          ),
      )
    }
    return ActionView.from(saved)
  }

  // --- compliance evidence ---------------------------------------------------
  @Transactional(readOnly = true)
  fun listEvidence(
    hospitalId: UUID?,
    status: String?,
    licenceId: UUID?,
    inspectionId: UUID?,
  ): List<EvidenceView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val rows =
      if (hospitalId != null) evidenceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else evidenceRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { licenceId == null || it.licenceId == licenceId }
      .filter { inspectionId == null || it.inspectionId == inspectionId }
      .map(EvidenceView::from)
  }

  @Transactional
  fun createEvidence(
    hospitalId: UUID,
    dto: EvidenceCreateDto,
    actorId: UUID?,
  ): EvidenceView {
    val evidenceType = dto.evidenceType.trimOrNull() ?: throw IllegalArgumentException("EVIDENCE_TYPE_REQUIRED")
    val title = dto.title.trimOrNull() ?: throw IllegalArgumentException("EVIDENCE_TITLE_REQUIRED")
    val saved =
      evidenceRepository.save(
        ComplianceEvidence(
          hospitalId = hospitalId,
          licenceId = dto.licenceId,
          inspectionId = dto.inspectionId,
          evidenceType = evidenceType,
          title = title,
          fileReference = dto.fileReference.trimOrNull(),
          validUntil = dto.validUntil,
          status = computedEvidenceStatus(dto.validUntil),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return EvidenceView.from(saved)
  }

  @Transactional
  fun updateEvidenceStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: EvidenceStatusDto,
    actorId: UUID?,
  ): EvidenceView {
    val evidence =
      evidenceRepository.findById(id).orElseThrow { IllegalArgumentException("EVIDENCE_NOT_FOUND") }
    if (hospitalId != null && evidence.hospitalId != hospitalId) throw IllegalArgumentException("EVIDENCE_NOT_FOUND")
    val requested = dto.status.trimOrNull()?.uppercase()
    if (requested != null && requested !in evidenceStatuses) throw IllegalArgumentException("EVIDENCE_STATUS_INVALID")
    dto.validUntil?.let { evidence.validUntil = it }
    dto.notes.trimOrNull()?.let { evidence.notes = it }
    evidence.status =
      when {
        requested == "PENDING" -> "PENDING"
        evidence.validUntil != null -> computedEvidenceStatus(evidence.validUntil)
        requested != null -> requested
        else -> evidence.status
      }
    evidence.updatedBy = actorId
    return EvidenceView.from(evidenceRepository.save(evidence))
  }

  // --- summary ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): LicenceOpsSummaryView {
    val licences =
      if (hospitalId != null) licenceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else licenceRepository.findAll()
    val inspections =
      if (hospitalId != null) inspectionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else inspectionRepository.findAll()
    val actions =
      if (hospitalId != null) actionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else actionRepository.findAll()
    val evidence =
      if (hospitalId != null) evidenceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else evidenceRepository.findAll()
    val openActions = actions.filter { it.status != "CLOSED" }
    return LicenceOpsSummaryView(
      validLicences = licences.count { it.status == "VALID" }.toLong(),
      expiringLicences = licences.count { it.status == "EXPIRING" }.toLong(),
      expiredLicences = licences.count { it.status == "EXPIRED" }.toLong(),
      openInspections = inspections.count { it.status != "CLOSED" }.toLong(),
      openActionsLow = openActions.count { it.severity == "LOW" }.toLong(),
      openActionsMedium = openActions.count { it.severity == "MEDIUM" }.toLong(),
      openActionsHigh = openActions.count { it.severity == "HIGH" }.toLong(),
      openActionsCritical = openActions.count { it.severity == "CRITICAL" }.toLong(),
      expiredEvidence = evidence.count { it.status == "EXPIRED" }.toLong(),
    )
  }
}
