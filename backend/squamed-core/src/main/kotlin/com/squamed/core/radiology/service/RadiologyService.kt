package com.squamed.core.radiology.service

import com.squamed.core.billing.service.ChargeCaptureService
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.identity.security.JwtService
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.identity.service.DepartmentScopeService
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.radiology.api.CriticalAckDto
import com.squamed.core.radiology.api.CriticalFindingAckView
import com.squamed.core.radiology.api.CriticalFindingRequestDto
import com.squamed.core.radiology.api.CriticalFindingView
import com.squamed.core.radiology.api.ImagingSummaryView
import com.squamed.core.radiology.api.MwlRowView
import com.squamed.core.radiology.api.RadOrderRequestDto
import com.squamed.core.radiology.api.RadOrderStatusDto
import com.squamed.core.radiology.api.RadOrderView
import com.squamed.core.radiology.api.RadiologyReportDto
import com.squamed.core.radiology.api.RadiologyReportView
import com.squamed.core.radiology.api.ReportAmendmentDto
import com.squamed.core.radiology.api.ReportTemplateDto
import com.squamed.core.radiology.api.ReportTemplateView
import com.squamed.core.radiology.api.StudyCompleteDto
import com.squamed.core.radiology.api.StudyLinkView
import com.squamed.core.radiology.api.StudyViewerTokenView
import com.squamed.core.radiology.domain.CriticalFindingCommunication
import com.squamed.core.radiology.domain.RadOrder
import com.squamed.core.radiology.domain.RadiologyCriticalFinding
import com.squamed.core.radiology.domain.RadiologyCriticalFindingAck
import com.squamed.core.radiology.domain.RadiologyReport
import com.squamed.core.radiology.domain.RadiologyReportTemplate
import com.squamed.core.radiology.domain.RadiologyStudy
import com.squamed.core.radiology.repository.CriticalFindingCommunicationRepository
import com.squamed.core.radiology.repository.RadOrderRepository
import com.squamed.core.radiology.repository.RadiologyCriticalFindingAckRepository
import com.squamed.core.radiology.repository.RadiologyCriticalFindingRepository
import com.squamed.core.radiology.repository.RadiologyReportRepository
import com.squamed.core.radiology.repository.RadiologyReportTemplateRepository
import com.squamed.core.radiology.repository.RadiologyStudyRepository
import jakarta.persistence.EntityManager
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

// 02.05 RIS-lite: orders -> modality worklist feed -> study completion (Orthanc refs) ->
// radiologist worklist -> structured report (ICD/SNOMED) -> sign/amend -> critical findings.
@Service
class RadiologyService(
  private val radOrderRepository: RadOrderRepository,
  private val studyRepository: RadiologyStudyRepository,
  private val reportRepository: RadiologyReportRepository,
  private val criticalFindingRepository: RadiologyCriticalFindingRepository,
  private val criticalFindingAckRepository: RadiologyCriticalFindingAckRepository,
  private val reportTemplateRepository: RadiologyReportTemplateRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val tenantResolver: TenantResolver,
  private val eventPublisher: DomainEventPublisher,
  private val jwtService: JwtService,
  private val entityManager: EntityManager,
  private val radiologyIndiaService: RadiologyIndiaService,
  private val criticalFindingCommunicationRepository: CriticalFindingCommunicationRepository,
  private val notificationEventService: com.squamed.core.notification.service.NotificationEventService,
  @Value("\${squamed.radiology.ohif-url:}") private val ohifUrl: String,
  private val handoffService: com.squamed.core.handoff.service.HandoffService,
  private val chargeCaptureService: ChargeCaptureService,
  private val departmentScopeService: DepartmentScopeService,
  private val encounterRepository: EncounterRepository,
) {
  private val accessionDate = DateTimeFormatter.ofPattern("yyyyMMdd")

  // Concurrency-safe accession (DB sequence), e.g. RAD-20261120-0007.
  private fun nextAccession(): String {
    val seq = (entityManager.createNativeQuery("select nextval('radiology.accession_seq')").singleResult as Number).toLong()
    return "RAD-${LocalDate.now().format(accessionDate)}-%04d".format(seq % 10000)
  }

  @Transactional
  fun createOrder(
    dto: RadOrderRequestDto,
    principal: SquamedPrincipal,
  ): RadOrderView {
    val modality = dto.modality.trim().uppercase()
    if (modality.isEmpty()) throw IllegalArgumentException("RADIOLOGY_MODALITY_REQUIRED")
    if (dto.bodyPart.isBlank()) throw IllegalArgumentException("RADIOLOGY_BODY_PART_REQUIRED")
    dto.encounterId?.let { encounterId ->
      encounterRepository.findById(encounterId).ifPresent { encounter ->
        departmentScopeService.requireDepartmentAccess(principal.userId, encounter.departmentId, encounter.hospitalId)
      }
    }
    val saved =
      radOrderRepository.save(
        RadOrder(
          hospitalId = tenantResolver.pinOrDefault(principal, dto.hospitalId),
          patientId = dto.patientId,
          encounterId = dto.encounterId,
          accession = nextAccession(),
          modality = modality,
          bodyPart = dto.bodyPart.trim(),
          priority = dto.priority ?: "routine",
          clinicalNote = dto.clinicalNote,
          orderedBy = principal.userId,
          contrastRequired = dto.contrastRequired,
          contrastAgent =
            dto.contrastAgent
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
        ),
      )
    // OP radiology orders hand off to the radiology worklist.
    val orderId = saved.id ?: throw IllegalStateException("RAD_ORDER_SAVE_FAILED")
    handoffService.create(
      com.squamed.core.handoff.api.HandoffCreateDto(
        patientId = saved.patientId,
        encounterId = saved.encounterId,
        sourceDepartment = "OPD",
        targetDepartment = "RADIOLOGY",
        sourceType = "OP",
        targetType = "DIAGNOSTICS",
        title = "Radiology order handoff",
        summary = "${saved.modality} ${saved.bodyPart}".trim(),
        priority =
          when (saved.priority.lowercase()) {
            "emergency", "stat" -> "STAT"
            "urgent" -> "URGENT"
            else -> "ROUTINE"
          },
        payload =
          mapOf(
            "orderId" to orderId,
            "orderType" to "RADIOLOGY",
            "priority" to saved.priority,
            "patientId" to saved.patientId,
            "encounterId" to saved.encounterId,
            "accession" to saved.accession,
            "modality" to saved.modality,
            "dedupeKey" to "radiology-order:$orderId",
          ),
      ),
      saved.hospitalId,
      principal.userId,
    )
    return RadOrderView.from(saved)
  }

  // Modality worklist feed: Orthanc's MWL channel consumes scheduled/ordered rows for a modality.
  @Transactional(readOnly = true)
  fun mwl(
    hospitalId: UUID?,
    modality: String,
    actorId: UUID? = null,
  ): List<MwlRowView> {
    val allowed = actorId?.let { departmentScopeService.allowedDepartmentIds(it, hospitalId) }
    return radOrderRepository
      .findMwlRows(hospitalId, modality.trim().uppercase())
      .filter { it.status == "ordered" || it.status == "scheduled" || it.status == "in_progress" }
      .filter { order -> allowed == null || orderDepartmentId(order)?.let { it in allowed } ?: true }
      .map { order ->
        val patient = patientRecordRepository.findById(order.patientId).orElse(null)
        MwlRowView(
          accession = order.accession,
          modality = order.modality,
          bodyPart = order.bodyPart,
          priority = order.priority,
          patientId = order.patientId,
          patientName = listOfNotNull(patient?.firstName, patient?.lastName).joinToString(" ").ifBlank { "Unknown" },
          status = order.status,
          patientMrn = patient?.mrn,
          patientSex = patient?.gender,
          patientDob = patient?.dateOfBirth?.toString(),
          scheduledAt = order.scheduledAt,
          clinicalNote = order.clinicalNote,
          orderedAt = order.orderedAt,
        )
      }
  }

  // Radiologist worklist: every order with its study + report state.
  @Transactional(readOnly = true)
  fun worklist(
    hospitalId: UUID?,
    status: String?,
    actorId: UUID? = null,
  ): List<RadOrderView> {
    val allowed = actorId?.let { departmentScopeService.allowedDepartmentIds(it, hospitalId) }
    return radOrderRepository
      .findAllForHospital(hospitalId, status)
      .filter { order -> allowed == null || orderDepartmentId(order)?.let { it in allowed } ?: true }
      .sortedByDescending { it.orderedAt }
      .map { order ->
        RadOrderView.from(
          order,
          studyRepository.findByOrderId(order.id!!),
          reportRepository.findByOrderIdOrderByReportVersionDesc(order.id!!),
        )
      }
  }

  private fun orderDepartmentId(order: RadOrder): UUID? = order.encounterId?.let { encounterRepository.findById(it).orElse(null)?.departmentId }

  private fun requireOrderAccess(
    order: RadOrder,
    principal: SquamedPrincipal,
  ) {
    requireSameHospital(principal.hospitalId, order.hospitalId)
    departmentScopeService.requireDepartmentAccess(principal.userId, orderDepartmentId(order), order.hospitalId)
  }

  private fun requireReportOrderAccess(
    orderId: UUID,
    principal: SquamedPrincipal,
  ) {
    val order = radOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
    requireOrderAccess(order, principal)
  }

  /** 08.07: what a StudyInstanceUID points at, for a connector that holds only the UID. */
  @Transactional
  fun studyByUid(studyInstanceUid: String): StudyLinkView {
    val uid = studyInstanceUid.trim()
    require(uid.isNotBlank()) { "STUDY_UID_REQUIRED" }
    val study = studyRepository.findByStudyInstanceUid(uid) ?: throw IllegalArgumentException("STUDY_UID_NOT_FOUND")
    return StudyLinkView(study.studyInstanceUid, study.orderId, study.hospitalId, study.completedAt)
  }

  @Transactional
  fun completeStudy(
    orderId: UUID,
    dto: StudyCompleteDto,
    principal: SquamedPrincipal,
  ): RadOrderView {
    val order = radOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
    requireOrderAccess(order, principal)
    if (order.status == "completed" || order.status == "reported" || order.status == "signed") {
      throw IllegalArgumentException("RAD_ORDER_ALREADY_COMPLETED")
    }
    if (dto.studyInstanceUid.isBlank()) throw IllegalArgumentException("STUDY_UID_REQUIRED")
    // India audit gates: contrast consent for contrast orders and AERB licence/equipment registration.
    radiologyIndiaService.requireContrastConsentIfNeeded(order.id!!, order.contrastRequired)
    radiologyIndiaService.requireAerbCompliance(order.hospitalId, order.modality)
    val uid = dto.studyInstanceUid.trim()
    // 08.07: one UID is one study. Two orders claiming it means the worklists disagree, and guessing
    // which one is right would attach images to the wrong patient.
    require(studyRepository.findByStudyInstanceUid(uid) == null) { "STUDY_UID_ALREADY_LINKED" }
    require(studyRepository.findByOrderId(order.id!!) == null) { "RAD_ORDER_ALREADY_HAS_STUDY" }
    val now = Instant.now()
    val pacsUrl =
      dto.pacsUrl
        ?.trim()
        ?.ifEmpty { null }
        ?.take(500)
    val study =
      studyRepository.save(
        RadiologyStudy(
          orderId = order.id!!,
          hospitalId = order.hospitalId,
          studyInstanceUid = uid,
          orthancStudyId = dto.orthancStudyId,
          seriesCount = dto.seriesCount,
          completedAt = now,
          completedBy = principal.userId,
          pacsUrl = pacsUrl,
        ),
      )
    order.status = "completed"
    val saved = radOrderRepository.save(order)
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "radiology.study_completed",
        occurredAt = now,
        source = "radiology-service",
        entityType = "radiology-study",
        entityId = study.id,
        hospitalId = order.hospitalId,
        payload =
          mapOf(
            "orderId" to order.id.toString(),
            "accession" to order.accession,
            "modality" to order.modality,
            "studyInstanceUid" to study.studyInstanceUid,
          ),
        recipientIds = emptyList(),
      ),
    )
    // 02.08 hook: a completed study is a performed billable service (imaging leg). Capture
    // synchronously and keep the Kafka event; both dedupe on radiology-study/studyId.
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "billing.chargeable_performed",
        occurredAt = now,
        source = "radiology-service",
        entityType = "radiology-study",
        entityId = study.id,
        hospitalId = order.hospitalId,
        payload =
          mapOf(
            "orderNumber" to order.accession,
            "patientId" to order.patientId.toString(),
            "encounterId" to order.encounterId?.toString(),
            "postedBy" to principal.userId.toString(),
            "chargeCategory" to "IMAGING",
            "tests" to listOf(mapOf("testCode" to order.modality, "testName" to order.bodyPart, "quantity" to 1)),
          ),
        recipientIds = emptyList(),
      ),
    )
    study.id?.let { studyId ->
      chargeCaptureService.captureForEntity(
        hospitalId = order.hospitalId,
        patientId = order.patientId,
        encounterId = order.encounterId,
        category = "IMAGING",
        code = order.modality,
        name = order.bodyPart,
        quantity = 1,
        referenceType = "radiology-study",
        referenceId = studyId,
        postedBy = principal.userId,
      )
    }
    return RadOrderView.from(saved, study)
  }

  @Transactional
  fun draftReport(
    orderId: UUID,
    dto: RadiologyReportDto,
    principal: SquamedPrincipal,
  ): RadiologyReportView {
    val order = radOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
    requireOrderAccess(order, principal)
    val study = studyRepository.findByOrderId(orderId) ?: throw IllegalArgumentException("RAD_STUDY_NOT_COMPLETED")
    if (reportRepository.findByOrderIdOrderByReportVersionDesc(orderId).any { it.status == "draft" }) {
      throw IllegalArgumentException("RAD_REPORT_DRAFT_EXISTS")
    }
    if (dto.findings.isBlank()) throw IllegalArgumentException("REPORT_FINDINGS_REQUIRED")
    if (dto.impression.isBlank()) throw IllegalArgumentException("REPORT_IMPRESSION_REQUIRED")
    val report =
      reportRepository.save(
        RadiologyReport(
          studyId = study.id!!,
          orderId = orderId,
          hospitalId = order.hospitalId,
          templateCode = dto.templateCode,
          findings = dto.findings.trim(),
          impression = dto.impression.trim(),
          icdCodes = dto.icdCodes.joinToString(",").ifEmpty { null },
          snomedCodes = dto.snomedCodes.joinToString(",").ifEmpty { null },
        ),
      )
    order.status = "reported"
    radOrderRepository.save(order)
    return RadiologyReportView.from(report)
  }

  @Transactional
  fun updateDraft(
    reportId: UUID,
    dto: RadiologyReportDto,
    principal: SquamedPrincipal,
  ): RadiologyReportView {
    val report = reportRepository.findById(reportId).orElseThrow { IllegalArgumentException("RAD_REPORT_NOT_FOUND") }
    requireReportOrderAccess(report.orderId, principal)
    if (report.status != "draft") throw IllegalArgumentException("RAD_REPORT_ALREADY_SIGNED")
    if (dto.findings.isBlank()) throw IllegalArgumentException("REPORT_FINDINGS_REQUIRED")
    if (dto.impression.isBlank()) throw IllegalArgumentException("REPORT_IMPRESSION_REQUIRED")
    report.templateCode = dto.templateCode
    report.findings = dto.findings.trim()
    report.impression = dto.impression.trim()
    report.icdCodes = dto.icdCodes.joinToString(",").ifEmpty { null }
    report.snomedCodes = dto.snomedCodes.joinToString(",").ifEmpty { null }
    return RadiologyReportView.from(reportRepository.save(report))
  }

  @Transactional
  fun signReport(
    reportId: UUID,
    principal: SquamedPrincipal,
  ): RadiologyReportView {
    val report = reportRepository.findById(reportId).orElseThrow { IllegalArgumentException("RAD_REPORT_NOT_FOUND") }
    requireReportOrderAccess(report.orderId, principal)
    if (report.status != "draft") throw IllegalArgumentException("RAD_REPORT_ALREADY_SIGNED")
    val now = Instant.now()
    report.status = "signed"
    report.signedBy = principal.userId
    report.signedAt = now
    val saved = reportRepository.save(report)
    radOrderRepository.findById(report.orderId).ifPresent {
      it.status = "signed"
      radOrderRepository.save(it)
    }
    publishSigned(saved, now)
    return RadiologyReportView.from(saved)
  }

  // Amendments are new signed versions pointing at the original; reason is mandatory.
  @Transactional
  fun amendReport(
    reportId: UUID,
    dto: ReportAmendmentDto,
    principal: SquamedPrincipal,
  ): RadiologyReportView {
    val original = reportRepository.findById(reportId).orElseThrow { IllegalArgumentException("RAD_REPORT_NOT_FOUND") }
    requireReportOrderAccess(original.orderId, principal)
    if (original.status != "signed") throw IllegalArgumentException("RAD_REPORT_NOT_SIGNED")
    if (dto.reason.isBlank()) throw IllegalArgumentException("AMENDMENT_REASON_REQUIRED")
    if (dto.findings.isBlank()) throw IllegalArgumentException("REPORT_FINDINGS_REQUIRED")
    if (dto.impression.isBlank()) throw IllegalArgumentException("REPORT_IMPRESSION_REQUIRED")
    val latestVersion = reportRepository.findByOrderIdOrderByReportVersionDesc(original.orderId).maxOf { it.reportVersion }
    val now = Instant.now()
    val amended =
      reportRepository.save(
        RadiologyReport(
          studyId = original.studyId,
          orderId = original.orderId,
          hospitalId = original.hospitalId,
          reportVersion = latestVersion + 1,
          templateCode = original.templateCode,
          findings = dto.findings.trim(),
          impression = dto.impression.trim(),
          icdCodes = dto.icdCodes.joinToString(",").ifEmpty { original.icdCodes },
          snomedCodes = dto.snomedCodes.joinToString(",").ifEmpty { original.snomedCodes },
          status = "signed",
          signedBy = principal.userId,
          signedAt = now,
          amendsReportId = original.id,
          amendmentReason = dto.reason.trim(),
        ),
      )
    publishSigned(amended, now)
    return RadiologyReportView.from(amended)
  }

  private fun publishSigned(
    report: RadiologyReport,
    now: Instant,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "radiology.report_signed",
        occurredAt = now,
        source = "radiology-service",
        entityType = "radiology-report",
        entityId = report.id,
        hospitalId = report.hospitalId,
        payload =
          mapOf(
            "orderId" to report.orderId.toString(),
            "reportVersion" to report.reportVersion.toString(),
            "signedBy" to report.signedBy?.toString(),
            "amendsReportId" to report.amendsReportId?.toString(),
          ),
        recipientIds = emptyList(),
      ),
    )
  }

  @Transactional
  fun updateOrderStatus(
    orderId: UUID,
    dto: RadOrderStatusDto,
    principal: SquamedPrincipal,
  ): RadOrderView {
    val order = radOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
    requireOrderAccess(order, principal)
    val next = dto.status.trim().lowercase()
    if (next !in setOf("ordered", "scheduled", "in_progress")) throw IllegalArgumentException("RAD_ORDER_STATUS_INVALID")
    if (order.status in setOf("completed", "reported", "signed")) throw IllegalArgumentException("RAD_ORDER_ALREADY_COMPLETED")
    order.status = next
    if (next == "scheduled") order.scheduledAt = dto.scheduledAt ?: Instant.now()
    order.updatedBy = principal.userId
    val saved = radOrderRepository.save(order)
    return RadOrderView.from(
      saved,
      studyRepository.findByOrderId(orderId),
      reportRepository.findByOrderIdOrderByReportVersionDesc(orderId),
    )
  }

  @Transactional
  fun raiseCriticalFinding(
    reportId: UUID,
    dto: CriticalFindingRequestDto,
    principal: SquamedPrincipal,
  ): CriticalFindingView {
    val report = reportRepository.findById(reportId).orElseThrow { IllegalArgumentException("RAD_REPORT_NOT_FOUND") }
    requireReportOrderAccess(report.orderId, principal)
    if (report.status != "signed") throw IllegalArgumentException("RAD_REPORT_NOT_SIGNED")
    if (dto.severity !in setOf("critical", "urgent")) throw IllegalArgumentException("CRITICAL_SEVERITY_INVALID")
    if (dto.finding.isBlank()) throw IllegalArgumentException("CRITICAL_FINDING_REQUIRED")
    val order = radOrderRepository.findById(report.orderId).orElse(null)
    val now = Instant.now()
    val saved =
      criticalFindingRepository.save(
        RadiologyCriticalFinding(
          reportId = report.id!!,
          hospitalId = report.hospitalId,
          severity = dto.severity,
          finding = dto.finding.trim(),
          slaMinutes = dto.slaMinutes ?: 60,
          raisedBy = principal.userId,
          raisedAt = now,
          treatingConsultantId = order?.orderedBy,
          consultantNotifiedAt = order?.orderedBy?.let { now },
        ),
      )
    val findingId = saved.id!!
    if (order?.orderedBy != null) {
      criticalFindingCommunicationRepository.save(
        CriticalFindingCommunication(
          hospitalId = report.hospitalId,
          criticalFindingId = findingId,
          recipientType = "CONSULTANT",
          recipientId = order.orderedBy,
          channel = "IN_APP",
          status = "NOTIFIED",
          message = "Critical imaging finding (${dto.severity}): ${dto.finding.trim().take(400)}",
          attemptedBy = principal.userId,
          attemptedAt = now,
        ).also { it.createdBy = principal.userId },
      )
    }
    val patientId = order?.patientId
    if (patientId != null) {
      val patientNotification =
        notificationEventService.notifyPatient(
          patientId = patientId,
          hospitalId = report.hospitalId,
          templateCode = "radiology_critical_alert",
          variables = mapOf("finding" to dto.finding.trim().take(200)),
          actorId = principal.userId,
        )
      criticalFindingCommunicationRepository.save(
        CriticalFindingCommunication(
          hospitalId = report.hospitalId,
          criticalFindingId = findingId,
          recipientType = "PATIENT",
          recipientId = patientId,
          channel = "SMS",
          status = if (patientNotification != null) "NOTIFIED" else "FAILED",
          message = "Critical imaging finding: ${dto.finding.trim().take(400)}",
          attemptedBy = principal.userId,
          attemptedAt = now,
          notes = if (patientNotification == null) "No patient contact channel configured" else "Notification ${patientNotification.id}",
        ).also { it.createdBy = principal.userId },
      )
      if (patientNotification != null) {
        saved.patientInformedAt = now
        criticalFindingRepository.save(saved)
      }
    }
    return CriticalFindingView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listCriticalFindings(
    hospitalId: UUID?,
    status: String?,
  ): List<CriticalFindingView> = criticalFindingRepository.findAllForHospital(hospitalId, status).map { CriticalFindingView.from(it) }

  @Transactional
  fun acknowledgeCriticalFinding(
    id: UUID,
    dto: CriticalAckDto,
    principal: SquamedPrincipal,
  ): CriticalFindingView {
    val finding = criticalFindingRepository.findById(id).orElseThrow { IllegalArgumentException("CRITICAL_FINDING_NOT_FOUND") }
    requireSameHospital(principal.hospitalId, finding.hospitalId)
    if (finding.status != "OPEN") throw IllegalArgumentException("CRITICAL_FINDING_ALREADY_ACKNOWLEDGED")
    val now = Instant.now()
    finding.status = "ACKNOWLEDGED"
    finding.acknowledgedBy = principal.userId
    finding.acknowledgedAt = now
    finding.ackNote = dto.note
    val saved = criticalFindingRepository.save(finding)
    criticalFindingAckRepository.save(
      RadiologyCriticalFindingAck(
        criticalFindingId = saved.id!!,
        actorId = principal.userId,
        note = dto.note?.take(400),
        occurredAt = now,
      ),
    )
    return CriticalFindingView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listCriticalFindingAcks(
    id: UUID,
    hospitalId: UUID?,
  ): List<CriticalFindingAckView> {
    val finding = criticalFindingRepository.findById(id).orElseThrow { IllegalArgumentException("CRITICAL_FINDING_NOT_FOUND") }
    requireSameHospital(hospitalId, finding.hospitalId)
    return criticalFindingAckRepository.findByCriticalFindingIdOrderByOccurredAtAsc(id).map { CriticalFindingAckView.from(it) }
  }

  @Transactional(readOnly = true)
  fun listReportTemplates(hospitalId: UUID?): List<ReportTemplateView> =
    reportTemplateRepository.findActiveForHospital(hospitalId).map { ReportTemplateView.from(it) }

  @Transactional
  fun createReportTemplate(
    dto: ReportTemplateDto,
    principal: SquamedPrincipal,
  ): ReportTemplateView {
    val code = dto.code.trim().uppercase()
    if (code.isEmpty() || dto.name.isBlank()) throw IllegalArgumentException("TEMPLATE_CODE_NAME_REQUIRED")
    val hospitalId = tenantResolver.pinOrDefault(principal, dto.hospitalId)
    if (reportTemplateRepository.findByHospitalIdAndCode(hospitalId, code) != null) {
      throw IllegalArgumentException("TEMPLATE_CODE_EXISTS")
    }
    val template =
      reportTemplateRepository.save(
        RadiologyReportTemplate(
          hospitalId = hospitalId,
          code = code,
          name = dto.name.trim(),
          modality =
            dto.modality
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null },
          bodyPart = dto.bodyPart?.trim()?.ifEmpty { null },
          findingsTemplate = dto.findingsTemplate,
          impressionTemplate = dto.impressionTemplate,
          defaultIcdCodes = dto.defaultIcdCodes.joinToString(",").ifEmpty { null },
          defaultSnomedCodes = dto.defaultSnomedCodes.joinToString(",").ifEmpty { null },
          isActive = dto.isActive,
        ).also { it.createdBy = principal.userId },
      )
    return ReportTemplateView.from(template)
  }

  @Transactional
  fun updateReportTemplate(
    id: UUID,
    dto: ReportTemplateDto,
    principal: SquamedPrincipal,
  ): ReportTemplateView {
    val template = reportTemplateRepository.findById(id).orElseThrow { IllegalArgumentException("TEMPLATE_NOT_FOUND") }
    requireSameHospital(principal.hospitalId, template.hospitalId)
    if (template.hospitalId == null && principal.hospitalId != null) {
      throw IllegalArgumentException("TEMPLATE_READ_ONLY")
    }
    val code = dto.code.trim().uppercase()
    if (code.isNotEmpty() && code != template.code) {
      if (template.hospitalId != null && reportTemplateRepository.findByHospitalIdAndCode(template.hospitalId!!, code) != null) {
        throw IllegalArgumentException("TEMPLATE_CODE_EXISTS")
      }
      template.code = code
    }
    if (dto.name.isNotBlank()) template.name = dto.name.trim()
    template.modality = dto.modality
      ?.trim()
      ?.uppercase()
      ?.ifEmpty { null } ?: template.modality
    template.bodyPart = dto.bodyPart?.trim()?.ifEmpty { null } ?: template.bodyPart
    template.findingsTemplate = dto.findingsTemplate
    template.impressionTemplate = dto.impressionTemplate
    template.defaultIcdCodes = dto.defaultIcdCodes.joinToString(",").ifEmpty { null }
    template.defaultSnomedCodes = dto.defaultSnomedCodes.joinToString(",").ifEmpty { null }
    template.isActive = dto.isActive
    template.updatedBy = principal.userId
    return ReportTemplateView.from(reportTemplateRepository.save(template))
  }

  // OHIF embedding: short-lived token scoped to one study (typ=viewer, rejected by the API guard).
  @Transactional(readOnly = true)
  fun viewerToken(
    studyId: UUID,
    principal: SquamedPrincipal,
  ): StudyViewerTokenView {
    val study = studyRepository.findById(studyId).orElseThrow { IllegalArgumentException("RAD_STUDY_NOT_FOUND") }
    requireReportOrderAccess(study.orderId, principal)
    return StudyViewerTokenView(
      token = jwtService.generateStudyViewerToken(study.id!!, study.studyInstanceUid, principal.userId, study.hospitalId),
      expiresInSeconds = 300,
      viewerUrl = ohifUrl.ifBlank { null },
      pacsUrl = study.pacsUrl,
    )
  }

  // Patient 360 attach: imaging history with the latest signed report summary.
  @Transactional(readOnly = true)
  fun imagingForPatient(patientId: UUID): List<ImagingSummaryView> =
    radOrderRepository
      .findByPatientId(patientId)
      .sortedByDescending { it.orderedAt }
      .take(20)
      .map { order ->
        val study = studyRepository.findByOrderId(order.id!!)
        val signed = reportRepository.findByOrderIdOrderByReportVersionDesc(order.id!!).firstOrNull { it.status == "signed" }
        ImagingSummaryView(
          orderId = order.id,
          accession = order.accession,
          modality = order.modality,
          bodyPart = order.bodyPart,
          status = order.status,
          studyInstanceUid = study?.studyInstanceUid,
          signedReportVersion = signed?.reportVersion,
          impression = signed?.impression,
          orderedAt = order.orderedAt,
        )
      }
}
