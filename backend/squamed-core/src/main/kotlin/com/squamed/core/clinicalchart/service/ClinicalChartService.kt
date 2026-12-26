package com.squamed.core.clinicalchart.service

import com.squamed.core.clinicalchart.api.ClinChartAlertDto
import com.squamed.core.clinicalchart.api.ClinChartAlertRequest
import com.squamed.core.clinicalchart.api.ClinChartAlertStatusRequest
import com.squamed.core.clinicalchart.api.ClinChartCareTeamDto
import com.squamed.core.clinicalchart.api.ClinChartCareTeamRequest
import com.squamed.core.clinicalchart.api.ClinChartCareTeamStatusRequest
import com.squamed.core.clinicalchart.api.ClinChartDischargeChecklistDto
import com.squamed.core.clinicalchart.api.ClinChartDischargeChecklistRequest
import com.squamed.core.clinicalchart.api.ClinChartDischargeChecklistStatusRequest
import com.squamed.core.clinicalchart.api.ClinChartDocumentDto
import com.squamed.core.clinicalchart.api.ClinChartDocumentRequest
import com.squamed.core.clinicalchart.api.ClinChartDocumentStatusRequest
import com.squamed.core.clinicalchart.api.ClinChartNoteDto
import com.squamed.core.clinicalchart.api.ClinChartNoteRequest
import com.squamed.core.clinicalchart.api.ClinChartNoteStatusRequest
import com.squamed.core.clinicalchart.api.ClinChartOrderDto
import com.squamed.core.clinicalchart.api.ClinChartOrderRequest
import com.squamed.core.clinicalchart.api.ClinChartOrderStatusRequest
import com.squamed.core.clinicalchart.api.ClinChartReferralLetterDto
import com.squamed.core.clinicalchart.api.ClinChartReferralLetterRequest
import com.squamed.core.clinicalchart.api.ClinChartReferralLetterStatusRequest
import com.squamed.core.clinicalchart.api.ClinChartTimelineItemDto
import com.squamed.core.clinicalchart.domain.ClinChartAlert
import com.squamed.core.clinicalchart.domain.ClinChartCareTeamMember
import com.squamed.core.clinicalchart.domain.ClinChartDischargeChecklist
import com.squamed.core.clinicalchart.domain.ClinChartDocument
import com.squamed.core.clinicalchart.domain.ClinChartNote
import com.squamed.core.clinicalchart.domain.ClinChartOrder
import com.squamed.core.clinicalchart.domain.ClinChartReferralLetter
import com.squamed.core.clinicalchart.repository.ClinChartAlertRepository
import com.squamed.core.clinicalchart.repository.ClinChartCareTeamMemberRepository
import com.squamed.core.clinicalchart.repository.ClinChartDischargeChecklistRepository
import com.squamed.core.clinicalchart.repository.ClinChartDocumentRepository
import com.squamed.core.clinicalchart.repository.ClinChartNoteRepository
import com.squamed.core.clinicalchart.repository.ClinChartOrderRepository
import com.squamed.core.clinicalchart.repository.ClinChartReferralLetterRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class ClinChartService(
  private val noteRepository: ClinChartNoteRepository,
  private val orderRepository: ClinChartOrderRepository,
  private val alertRepository: ClinChartAlertRepository,
  private val careTeamRepository: ClinChartCareTeamMemberRepository,
  private val documentRepository: ClinChartDocumentRepository,
  private val dischargeChecklistRepository: ClinChartDischargeChecklistRepository,
  private val referralLetterRepository: ClinChartReferralLetterRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val NOTE_TYPES = setOf("PROGRESS", "CONSULT", "DISCHARGE", "REFERRAL", "DEATH")
    val NOTE_STATUSES = setOf("DRAFT", "SIGNED", "AMENDED")
    val ORDER_TYPES = setOf("DRUG", "LAB", "RADIOLOGY", "PROCEDURE", "DIET", "REFERRAL")
    val ORDER_PRIORITIES = setOf("STAT", "URGENT", "ROUTINE")
    val ORDER_STATUSES = setOf("ORDERED", "ACKNOWLEDGED", "COMPLETED", "CANCELLED")
    val ALERT_TYPES = setOf("ALLERGY", "ISOLATION", "FALL_RISK", "DNR", "CRITICAL")
    val ALERT_STATUSES = setOf("ACTIVE", "RESOLVED")
    val CARE_TEAM_STATUSES = setOf("ACTIVE", "INACTIVE")
    val DOCUMENT_STATUSES = setOf("AVAILABLE", "REQUESTED", "DELIVERED")
    val CHECKLIST_STATUSES = setOf("PENDING", "COMPLETED")
    val REFERRAL_STATUSES = setOf("DRAFT", "APPROVED", "SENT")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- Notes ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun notes(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    noteType: String?,
  ): List<ClinChartNoteDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in NOTE_STATUSES) { "CLINCHART_NOTE_STATUS_INVALID" }
    val type = noteType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in NOTE_TYPES) { "CLINCHART_NOTE_TYPE_INVALID" }
    return noteRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { type == null || it.noteType == type }
      .map { ClinChartNoteDto.from(it) }
  }

  @Transactional
  fun createNote(
    hospitalId: UUID,
    req: ClinChartNoteRequest,
  ): ClinChartNoteDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("CLINCHART_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val type =
      req.noteType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in NOTE_TYPES) { "CLINCHART_NOTE_TYPE_INVALID" }
    val language = normalizeLanguage(req.languageCode)
    val saved =
      noteRepository.save(
        ClinChartNote(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = req.encounterId,
          noteType = type,
          specialty =
            req.specialty
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          content = req.content?.trim()?.ifEmpty { null },
          languageCode = language,
          status = "DRAFT",
          authoredAt = Instant.now(),
        ),
      )
    return ClinChartNoteDto.from(saved)
  }

  @Transactional
  fun updateNoteStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinChartNoteStatusRequest,
  ): ClinChartNoteDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in NOTE_STATUSES) { "CLINCHART_NOTE_STATUS_INVALID" }
    val note =
      noteRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCHART_NOTE_NOT_FOUND")
    if (status == "SIGNED") {
      val signer = req.signedBy ?: note.signedBy ?: throw IllegalArgumentException("CLINCHART_NOTE_SIGNER_REQUIRED")
      note.signedBy = signer
      note.signedAt = note.signedAt ?: Instant.now()
      val wasSigned = note.status == "SIGNED"
      note.status = "SIGNED"
      val saved = noteRepository.save(note)
      if (!wasSigned) publishNoteSigned(saved)
      return ClinChartNoteDto.from(saved)
    }
    req.content?.let { note.content = it.trim().ifEmpty { null } }
    note.status = status
    return ClinChartNoteDto.from(noteRepository.save(note))
  }

  private fun publishNoteSigned(note: ClinChartNote) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "clinicalchart.note_signed",
        occurredAt = Instant.now(),
        source = "clinicalchart",
        entityType = "chart_note",
        entityId = note.id,
        hospitalId = note.hospitalId,
        payload =
          mapOf(
            "noteId" to note.id,
            "patientId" to note.patientId,
            "noteType" to note.noteType,
            "signedBy" to note.signedBy,
            "status" to note.status,
            "location" to "CLINICAL_CHART",
          ),
      ),
    )
  }

  // --- Orders --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun orders(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    orderType: String?,
  ): List<ClinChartOrderDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ORDER_STATUSES) { "CLINCHART_ORDER_STATUS_INVALID" }
    val type = orderType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in ORDER_TYPES) { "CLINCHART_ORDER_TYPE_INVALID" }
    return orderRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { type == null || it.orderType == type }
      .map { ClinChartOrderDto.from(it) }
  }

  @Transactional
  fun createOrder(
    hospitalId: UUID,
    req: ClinChartOrderRequest,
  ): ClinChartOrderDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("CLINCHART_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val type =
      req.orderType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in ORDER_TYPES) { "CLINCHART_ORDER_TYPE_INVALID" }
    val itemName = req.itemName?.trim().orEmpty()
    require(itemName.isNotEmpty() && itemName.length <= 200) { "CLINCHART_ORDER_ITEM_INVALID" }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ROUTINE"
    require(priority in ORDER_PRIORITIES) { "CLINCHART_ORDER_PRIORITY_INVALID" }
    val saved =
      orderRepository.save(
        ClinChartOrder(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = req.encounterId,
          orderType = type,
          itemName = itemName,
          details = req.details?.trim()?.ifEmpty { null },
          priority = priority,
          status = "ORDERED",
          orderedBy = req.orderedBy,
          orderedAt = Instant.now(),
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "clinicalchart.order_created",
        occurredAt = Instant.now(),
        source = "clinicalchart",
        entityType = "clinical_order",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "orderId" to saved.id,
            "patientId" to saved.patientId,
            "orderType" to saved.orderType,
            "itemName" to saved.itemName,
            "priority" to saved.priority,
            "status" to saved.status,
            "location" to "CLINICAL_CHART",
          ),
      ),
    )
    return ClinChartOrderDto.from(saved)
  }

  @Transactional
  fun updateOrderStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinChartOrderStatusRequest,
  ): ClinChartOrderDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ORDER_STATUSES) { "CLINCHART_ORDER_STATUS_INVALID" }
    val order =
      orderRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCHART_ORDER_NOT_FOUND")
    order.status = status
    return ClinChartOrderDto.from(orderRepository.save(order))
  }

  // --- Alerts --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun alerts(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ClinChartAlertDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ALERT_STATUSES) { "CLINCHART_ALERT_STATUS_INVALID" }
    return alertRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ClinChartAlertDto.from(it) }
  }

  @Transactional
  fun createAlert(
    hospitalId: UUID,
    req: ClinChartAlertRequest,
  ): ClinChartAlertDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("CLINCHART_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val type =
      req.alertType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in ALERT_TYPES) { "CLINCHART_ALERT_TYPE_INVALID" }
    val severity =
      req.severity
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(severity.isNotEmpty() && severity.length <= 20) { "CLINCHART_ALERT_SEVERITY_INVALID" }
    val saved =
      alertRepository.save(
        ClinChartAlert(
          hospitalId = hospitalId,
          patientId = patientId,
          alertType = type,
          severity = severity,
          description = req.description?.trim()?.ifEmpty { null },
          status = "ACTIVE",
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "clinicalchart.alert_raised",
        occurredAt = Instant.now(),
        source = "clinicalchart",
        entityType = "patient_alert",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "alertId" to saved.id,
            "patientId" to saved.patientId,
            "alertType" to saved.alertType,
            "severity" to saved.severity,
            "status" to saved.status,
            "location" to "CLINICAL_CHART",
          ),
      ),
    )
    return ClinChartAlertDto.from(saved)
  }

  @Transactional
  fun updateAlertStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinChartAlertStatusRequest,
  ): ClinChartAlertDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ALERT_STATUSES) { "CLINCHART_ALERT_STATUS_INVALID" }
    val alert =
      alertRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCHART_ALERT_NOT_FOUND")
    alert.status = status
    return ClinChartAlertDto.from(alertRepository.save(alert))
  }

  // --- Care team -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun careTeam(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ClinChartCareTeamDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CARE_TEAM_STATUSES) { "CLINCHART_CARE_TEAM_STATUS_INVALID" }
    return careTeamRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ClinChartCareTeamDto.from(it) }
  }

  @Transactional
  fun createCareTeamMember(
    hospitalId: UUID,
    req: ClinChartCareTeamRequest,
  ): ClinChartCareTeamDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("CLINCHART_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val staffName = req.staffName?.trim().orEmpty()
    require(staffName.isNotEmpty() && staffName.length <= 160) { "CLINCHART_CARE_TEAM_NAME_INVALID" }
    val roleCode =
      req.roleCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(roleCode.isNotEmpty() && roleCode.length <= 40) { "CLINCHART_CARE_TEAM_ROLE_INVALID" }
    val saved =
      careTeamRepository.save(
        ClinChartCareTeamMember(
          hospitalId = hospitalId,
          patientId = patientId,
          staffId = req.staffId,
          staffName = staffName,
          roleCode = roleCode,
          specialty =
            req.specialty
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "ACTIVE",
        ),
      )
    return ClinChartCareTeamDto.from(saved)
  }

  @Transactional
  fun updateCareTeamStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinChartCareTeamStatusRequest,
  ): ClinChartCareTeamDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CARE_TEAM_STATUSES) { "CLINCHART_CARE_TEAM_STATUS_INVALID" }
    val member =
      careTeamRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCHART_CARE_TEAM_NOT_FOUND")
    member.status = status
    return ClinChartCareTeamDto.from(careTeamRepository.save(member))
  }

  // --- Documents -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun documents(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ClinChartDocumentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DOCUMENT_STATUSES) { "CLINCHART_DOCUMENT_STATUS_INVALID" }
    return documentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ClinChartDocumentDto.from(it) }
  }

  @Transactional
  fun createDocument(
    hospitalId: UUID,
    req: ClinChartDocumentRequest,
  ): ClinChartDocumentDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("CLINCHART_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val type =
      req.documentType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type.isNotEmpty() && type.length <= 40) { "CLINCHART_DOCUMENT_TYPE_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "CLINCHART_DOCUMENT_TITLE_INVALID" }
    val saved =
      documentRepository.save(
        ClinChartDocument(
          hospitalId = hospitalId,
          patientId = patientId,
          documentType = type,
          title = title,
          referenceRef =
            req.referenceRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          languageCode = normalizeLanguage(req.languageCode),
          status = "AVAILABLE",
        ),
      )
    return ClinChartDocumentDto.from(saved)
  }

  @Transactional
  fun updateDocumentStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinChartDocumentStatusRequest,
  ): ClinChartDocumentDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DOCUMENT_STATUSES) { "CLINCHART_DOCUMENT_STATUS_INVALID" }
    val document =
      documentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCHART_DOCUMENT_NOT_FOUND")
    document.status = status
    return ClinChartDocumentDto.from(documentRepository.save(document))
  }

  // --- Discharge checklist -------------------------------------------------
  @Transactional(readOnly = true)
  fun dischargeChecklist(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ClinChartDischargeChecklistDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CHECKLIST_STATUSES) { "CLINCHART_CHECKLIST_STATUS_INVALID" }
    return dischargeChecklistRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ClinChartDischargeChecklistDto.from(it) }
  }

  @Transactional
  fun createChecklistItem(
    hospitalId: UUID,
    req: ClinChartDischargeChecklistRequest,
  ): ClinChartDischargeChecklistDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("CLINCHART_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val itemName = req.itemName?.trim().orEmpty()
    require(itemName.isNotEmpty() && itemName.length <= 200) { "CLINCHART_CHECKLIST_ITEM_INVALID" }
    val saved =
      dischargeChecklistRepository.save(
        ClinChartDischargeChecklist(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = req.admissionId,
          itemName = itemName,
          completed = false,
          status = "PENDING",
        ),
      )
    return ClinChartDischargeChecklistDto.from(saved)
  }

  @Transactional
  fun updateChecklistStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinChartDischargeChecklistStatusRequest,
  ): ClinChartDischargeChecklistDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CHECKLIST_STATUSES) { "CLINCHART_CHECKLIST_STATUS_INVALID" }
    val item =
      dischargeChecklistRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCHART_CHECKLIST_NOT_FOUND")
    item.status = status
    item.completed = status == "COMPLETED"
    item.completedAt = if (item.completed) item.completedAt ?: Instant.now() else null
    return ClinChartDischargeChecklistDto.from(dischargeChecklistRepository.save(item))
  }

  // --- Referral letters ----------------------------------------------------
  @Transactional(readOnly = true)
  fun referralLetters(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ClinChartReferralLetterDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in REFERRAL_STATUSES) { "CLINCHART_REFERRAL_STATUS_INVALID" }
    return referralLetterRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ClinChartReferralLetterDto.from(it) }
  }

  @Transactional
  fun createReferralLetter(
    hospitalId: UUID,
    req: ClinChartReferralLetterRequest,
  ): ClinChartReferralLetterDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("CLINCHART_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val referredTo = req.referredTo?.trim().orEmpty()
    require(referredTo.isNotEmpty() && referredTo.length <= 200) { "CLINCHART_REFERRAL_TARGET_INVALID" }
    val saved =
      referralLetterRepository.save(
        ClinChartReferralLetter(
          hospitalId = hospitalId,
          patientId = patientId,
          referredTo = referredTo,
          reason = req.reason?.trim()?.ifEmpty { null },
          languageCode = normalizeLanguage(req.languageCode),
          status = "DRAFT",
        ),
      )
    return ClinChartReferralLetterDto.from(saved)
  }

  @Transactional
  fun updateReferralStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinChartReferralLetterStatusRequest,
  ): ClinChartReferralLetterDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in REFERRAL_STATUSES) { "CLINCHART_REFERRAL_STATUS_INVALID" }
    val letter =
      referralLetterRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCHART_REFERRAL_NOT_FOUND")
    if (status == "APPROVED") {
      letter.approvedBy = req.approvedBy ?: letter.approvedBy
      letter.approvedAt = letter.approvedAt ?: Instant.now()
    }
    letter.status = status
    return ClinChartReferralLetterDto.from(referralLetterRepository.save(letter))
  }

  // --- Timeline ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun timeline(
    hospitalId: UUID,
    patientId: UUID,
  ): List<ClinChartTimelineItemDto> {
    findPatient(hospitalId, patientId)
    val items =
      notes(hospitalId, patientId, null, null).map {
        ClinChartTimelineItemDto(
          kind = "NOTE",
          id = it.id,
          patientId = it.patientId,
          title = "${it.noteType} note",
          detail = it.content,
          status = it.status,
          createdAt = it.createdAt,
        )
      } +
        orders(hospitalId, patientId, null, null).map {
          ClinChartTimelineItemDto(
            kind = "ORDER",
            id = it.id,
            patientId = it.patientId,
            title = "${it.orderType}: ${it.itemName}",
            detail = it.details,
            status = it.status,
            createdAt = it.createdAt,
          )
        } +
        alerts(hospitalId, patientId, null).map {
          ClinChartTimelineItemDto(
            kind = "ALERT",
            id = it.id,
            patientId = it.patientId,
            title = "${it.alertType} alert (${it.severity})",
            detail = it.description,
            status = it.status,
            createdAt = it.createdAt,
          )
        } +
        documents(hospitalId, patientId, null).map {
          ClinChartTimelineItemDto(
            kind = "DOCUMENT",
            id = it.id,
            patientId = it.patientId,
            title = "${it.documentType}: ${it.title}",
            detail = it.referenceRef,
            status = it.status,
            createdAt = it.createdAt,
          )
        } +
        dischargeChecklist(hospitalId, patientId, null).map {
          ClinChartTimelineItemDto(
            kind = "CHECKLIST",
            id = it.id,
            patientId = it.patientId,
            title = "Checklist: ${it.itemName}",
            detail = null,
            status = it.status,
            createdAt = it.createdAt,
          )
        } +
        referralLetters(hospitalId, patientId, null).map {
          ClinChartTimelineItemDto(
            kind = "REFERRAL",
            id = it.id,
            patientId = it.patientId,
            title = "Referral to ${it.referredTo}",
            detail = it.reason,
            status = it.status,
            createdAt = it.createdAt,
          )
        }
    return items.sortedByDescending { it.createdAt ?: Instant.MIN }
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val notes = noteRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val orders = orderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val alerts = alertRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val careTeam = careTeamRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val documents = documentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val checklist = dischargeChecklistRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val referrals = referralLetterRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "draftNotes" to notes.count { it.status == "DRAFT" },
      "signedNotes" to notes.count { it.status == "SIGNED" || it.status == "AMENDED" },
      "openOrders" to orders.count { it.status == "ORDERED" || it.status == "ACKNOWLEDGED" },
      "activeAlerts" to alerts.count { it.status == "ACTIVE" },
      "activeCareTeam" to careTeam.count { it.status == "ACTIVE" },
      "availableDocuments" to documents.count { it.status == "AVAILABLE" || it.status == "DELIVERED" },
      "pendingChecklist" to checklist.count { it.status == "PENDING" },
      "pendingReferrals" to referrals.count { it.status == "DRAFT" || it.status == "APPROVED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalizeLanguage(raw: String?): String {
    val language = raw?.trim()?.lowercase()?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "CLINCHART_LANGUAGE_INVALID" }
    return language
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("CLINCHART_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "CLINCHART_PATIENT_NOT_FOUND" }
    return patient
  }
}
