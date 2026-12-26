package com.squamed.core.patengplus.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patengplus.api.PatEngPlusAbhaSessionDto
import com.squamed.core.patengplus.api.PatEngPlusAbhaSessionRequest
import com.squamed.core.patengplus.api.PatEngPlusAbhaStatusRequest
import com.squamed.core.patengplus.api.PatEngPlusEducationContentDto
import com.squamed.core.patengplus.api.PatEngPlusEducationContentRequest
import com.squamed.core.patengplus.api.PatEngPlusEducationContentStatusRequest
import com.squamed.core.patengplus.api.PatEngPlusEducationDeliveryDto
import com.squamed.core.patengplus.api.PatEngPlusEducationDeliveryRequest
import com.squamed.core.patengplus.api.PatEngPlusEducationDeliveryStatusRequest
import com.squamed.core.patengplus.api.PatEngPlusFeedbackDto
import com.squamed.core.patengplus.api.PatEngPlusFeedbackRequest
import com.squamed.core.patengplus.api.PatEngPlusFeedbackStatusRequest
import com.squamed.core.patengplus.api.PatEngPlusGateScanDto
import com.squamed.core.patengplus.api.PatEngPlusGateScanRequest
import com.squamed.core.patengplus.api.PatEngPlusGateStatusRequest
import com.squamed.core.patengplus.api.PatEngPlusHomeCareDto
import com.squamed.core.patengplus.api.PatEngPlusHomeCareRequest
import com.squamed.core.patengplus.api.PatEngPlusHomeCareStatusRequest
import com.squamed.core.patengplus.api.PatEngPlusIvrDto
import com.squamed.core.patengplus.api.PatEngPlusIvrRequest
import com.squamed.core.patengplus.api.PatEngPlusIvrStatusRequest
import com.squamed.core.patengplus.api.PatEngPlusQueueWaitDto
import com.squamed.core.patengplus.api.PatEngPlusQueueWaitRequest
import com.squamed.core.patengplus.api.PatEngPlusQueueWaitStatusRequest
import com.squamed.core.patengplus.api.PatEngPlusUpiLinkDto
import com.squamed.core.patengplus.api.PatEngPlusUpiLinkRequest
import com.squamed.core.patengplus.api.PatEngPlusUpiStatusRequest
import com.squamed.core.patengplus.api.PatEngPlusWhatsappDto
import com.squamed.core.patengplus.api.PatEngPlusWhatsappRequest
import com.squamed.core.patengplus.api.PatEngPlusWhatsappStatusRequest
import com.squamed.core.patengplus.domain.PatEngPlusAbhaSession
import com.squamed.core.patengplus.domain.PatEngPlusEducationContent
import com.squamed.core.patengplus.domain.PatEngPlusEducationDelivery
import com.squamed.core.patengplus.domain.PatEngPlusFeedbackEntry
import com.squamed.core.patengplus.domain.PatEngPlusHomeCareOrder
import com.squamed.core.patengplus.domain.PatEngPlusIvrCall
import com.squamed.core.patengplus.domain.PatEngPlusPassGateScan
import com.squamed.core.patengplus.domain.PatEngPlusQueueWaitUpdate
import com.squamed.core.patengplus.domain.PatEngPlusUpiPaymentLink
import com.squamed.core.patengplus.domain.PatEngPlusWhatsappMessage
import com.squamed.core.patengplus.repository.PatEngPlusAbhaSessionRepository
import com.squamed.core.patengplus.repository.PatEngPlusEducationContentRepository
import com.squamed.core.patengplus.repository.PatEngPlusEducationDeliveryRepository
import com.squamed.core.patengplus.repository.PatEngPlusFeedbackEntryRepository
import com.squamed.core.patengplus.repository.PatEngPlusHomeCareOrderRepository
import com.squamed.core.patengplus.repository.PatEngPlusIvrCallRepository
import com.squamed.core.patengplus.repository.PatEngPlusPassGateScanRepository
import com.squamed.core.patengplus.repository.PatEngPlusQueueWaitUpdateRepository
import com.squamed.core.patengplus.repository.PatEngPlusUpiPaymentLinkRepository
import com.squamed.core.patengplus.repository.PatEngPlusWhatsappMessageRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class PatEngPlusService(
  private val abhaSessionRepository: PatEngPlusAbhaSessionRepository,
  private val whatsappRepository: PatEngPlusWhatsappMessageRepository,
  private val ivrRepository: PatEngPlusIvrCallRepository,
  private val upiLinkRepository: PatEngPlusUpiPaymentLinkRepository,
  private val gateScanRepository: PatEngPlusPassGateScanRepository,
  private val educationContentRepository: PatEngPlusEducationContentRepository,
  private val educationDeliveryRepository: PatEngPlusEducationDeliveryRepository,
  private val queueWaitRepository: PatEngPlusQueueWaitUpdateRepository,
  private val feedbackRepository: PatEngPlusFeedbackEntryRepository,
  private val homeCareRepository: PatEngPlusHomeCareOrderRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ABHA_SESSION_TYPES = setOf("LOGIN", "LINK", "CONSENT")
    val ABHA_STATUSES = setOf("INITIATED", "LINKED", "FAILED")
    val WHATSAPP_STATUSES = setOf("QUEUED", "SENT", "DELIVERED", "FAILED")
    val IVR_CALL_TYPES = setOf("APPOINTMENT", "REMINDER", "RESULT")
    val IVR_STATUSES = setOf("QUEUED", "CALLED", "COMPLETED")
    val UPI_STATUSES = setOf("CREATED", "PAID", "EXPIRED")
    val GATE_RESULTS = setOf("ALLOWED", "DENIED")
    val CONTENT_STATUSES = setOf("DRAFT", "PUBLISHED")
    val DELIVERY_STATUSES = setOf("SENT", "DELIVERED", "FAILED")
    val QUEUE_STATUSES = setOf("QUEUED", "NOTIFIED", "CALLED", "COMPLETED")
    val FEEDBACK_STATUSES = setOf("OPEN", "RESOLVED")
    val HOME_CARE_STATUSES = setOf("REQUESTED", "ASSIGNED", "COMPLETED", "CANCELLED")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- ABHA sessions -------------------------------------------------------
  @Transactional(readOnly = true)
  fun abhaSessions(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatEngPlusAbhaSessionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ABHA_STATUSES) { "PATENGPLUS_ABHA_STATUS_INVALID" }
    return abhaSessionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatEngPlusAbhaSessionDto.from(it) }
  }

  @Transactional
  fun createAbhaSession(
    hospitalId: UUID,
    req: PatEngPlusAbhaSessionRequest,
  ): PatEngPlusAbhaSessionDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val type =
      req.sessionType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in ABHA_SESSION_TYPES) { "PATENGPLUS_ABHA_SESSION_TYPE_INVALID" }
    val saved =
      abhaSessionRepository.save(
        PatEngPlusAbhaSession(
          hospitalId = hospitalId,
          patientId = req.patientId,
          abhaAddress =
            req.abhaAddress
              ?.trim()
              ?.take(100)
              ?.ifEmpty { null },
          sessionType = type,
          status = "INITIATED",
        ),
      )
    return PatEngPlusAbhaSessionDto.from(saved)
  }

  @Transactional
  fun updateAbhaStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatEngPlusAbhaStatusRequest,
  ): PatEngPlusAbhaSessionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ABHA_STATUSES) { "PATENGPLUS_ABHA_STATUS_INVALID" }
    val session =
      abhaSessionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATENGPLUS_ABHA_NOT_FOUND")
    req.abhaAddress?.let { session.abhaAddress = it.trim().take(100).ifEmpty { null } }
    val wasLinked = session.status == "LINKED"
    session.status = status
    session.completedAt = if (status == "LINKED" || status == "FAILED") session.completedAt ?: Instant.now() else null
    val saved = abhaSessionRepository.save(session)
    if (status == "LINKED" && !wasLinked) publishAbhaLinked(saved)
    return PatEngPlusAbhaSessionDto.from(saved)
  }

  private fun publishAbhaLinked(session: PatEngPlusAbhaSession) {
    publish(
      "patengplus.abha_linked",
      "abha_session",
      session.id,
      session.hospitalId,
      mapOf(
        "abhaSessionId" to session.id,
        "patientId" to session.patientId,
        "abhaAddress" to session.abhaAddress,
        "sessionType" to session.sessionType,
        "status" to session.status,
        "location" to "PATIENT_ENGAGEMENT_PLUS",
      ),
    )
  }

  // --- WhatsApp ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun whatsappMessages(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatEngPlusWhatsappDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in WHATSAPP_STATUSES) { "PATENGPLUS_WHATSAPP_STATUS_INVALID" }
    return whatsappRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatEngPlusWhatsappDto.from(it) }
  }

  @Transactional
  fun createWhatsapp(
    hospitalId: UUID,
    req: PatEngPlusWhatsappRequest,
  ): PatEngPlusWhatsappDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val phone = req.phone?.trim().orEmpty()
    require(phone.isNotEmpty() && phone.length <= 20) { "PATENGPLUS_WHATSAPP_PHONE_INVALID" }
    val language = normalizeLanguage(req.languageCode)
    val saved =
      whatsappRepository.save(
        PatEngPlusWhatsappMessage(
          hospitalId = hospitalId,
          patientId = req.patientId,
          phone = phone,
          templateCode =
            req.templateCode
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          languageCode = language,
          body = req.body?.trim()?.ifEmpty { null },
          status = "QUEUED",
        ),
      )
    return PatEngPlusWhatsappDto.from(saved)
  }

  @Transactional
  fun updateWhatsappStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatEngPlusWhatsappStatusRequest,
  ): PatEngPlusWhatsappDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in WHATSAPP_STATUSES) { "PATENGPLUS_WHATSAPP_STATUS_INVALID" }
    val message =
      whatsappRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATENGPLUS_WHATSAPP_NOT_FOUND")
    message.status = status
    if ((status == "SENT" || status == "DELIVERED") && message.sentAt == null) message.sentAt = Instant.now()
    return PatEngPlusWhatsappDto.from(whatsappRepository.save(message))
  }

  // --- IVR -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun ivrCalls(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatEngPlusIvrDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in IVR_STATUSES) { "PATENGPLUS_IVR_STATUS_INVALID" }
    return ivrRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatEngPlusIvrDto.from(it) }
  }

  @Transactional
  fun createIvr(
    hospitalId: UUID,
    req: PatEngPlusIvrRequest,
  ): PatEngPlusIvrDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val phone = req.phone?.trim().orEmpty()
    require(phone.isNotEmpty() && phone.length <= 20) { "PATENGPLUS_IVR_PHONE_INVALID" }
    val type =
      req.callType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in IVR_CALL_TYPES) { "PATENGPLUS_IVR_CALL_TYPE_INVALID" }
    val saved =
      ivrRepository.save(
        PatEngPlusIvrCall(
          hospitalId = hospitalId,
          patientId = req.patientId,
          phone = phone,
          callType = type,
          languageCode = normalizeLanguage(req.languageCode),
          status = "QUEUED",
        ),
      )
    return PatEngPlusIvrDto.from(saved)
  }

  @Transactional
  fun updateIvrStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatEngPlusIvrStatusRequest,
  ): PatEngPlusIvrDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in IVR_STATUSES) { "PATENGPLUS_IVR_STATUS_INVALID" }
    val call =
      ivrRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATENGPLUS_IVR_NOT_FOUND")
    call.status = status
    if ((status == "CALLED" || status == "COMPLETED") && call.calledAt == null) call.calledAt = Instant.now()
    return PatEngPlusIvrDto.from(ivrRepository.save(call))
  }

  // --- UPI links -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun upiLinks(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatEngPlusUpiLinkDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in UPI_STATUSES) { "PATENGPLUS_UPI_STATUS_INVALID" }
    return upiLinkRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatEngPlusUpiLinkDto.from(it) }
  }

  @Transactional
  fun createUpiLink(
    hospitalId: UUID,
    req: PatEngPlusUpiLinkRequest,
  ): PatEngPlusUpiLinkDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val amount = req.amountInr ?: throw IllegalArgumentException("PATENGPLUS_UPI_AMOUNT_REQUIRED")
    require(amount >= BigDecimal.ZERO) { "PATENGPLUS_UPI_AMOUNT_INVALID" }
    val saved =
      upiLinkRepository.save(
        PatEngPlusUpiPaymentLink(
          hospitalId = hospitalId,
          patientId = req.patientId,
          invoiceRef =
            req.invoiceRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          amountInr = amount,
          linkRef =
            req.linkRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null } ?: "UPI-${UUID.randomUUID()}",
          status = "CREATED",
        ),
      )
    return PatEngPlusUpiLinkDto.from(saved)
  }

  @Transactional
  fun updateUpiStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatEngPlusUpiStatusRequest,
  ): PatEngPlusUpiLinkDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in UPI_STATUSES) { "PATENGPLUS_UPI_STATUS_INVALID" }
    val link =
      upiLinkRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATENGPLUS_UPI_NOT_FOUND")
    val wasPaid = link.status == "PAID"
    link.status = status
    link.paidAt = if (status == "PAID") req.paidAt ?: link.paidAt ?: Instant.now() else req.paidAt
    val saved = upiLinkRepository.save(link)
    if (status == "PAID" && !wasPaid) {
      publish(
        "patengplus.upi_paid",
        "upi_payment_link",
        saved.id,
        saved.hospitalId,
        mapOf(
          "upiLinkId" to saved.id,
          "patientId" to saved.patientId,
          "invoiceRef" to saved.invoiceRef,
          "linkRef" to saved.linkRef,
          "amountInr" to saved.amountInr,
          "status" to saved.status,
          "location" to "PATIENT_ENGAGEMENT_PLUS",
        ),
      )
    }
    return PatEngPlusUpiLinkDto.from(saved)
  }

  // --- Pass gate scans -----------------------------------------------------
  @Transactional(readOnly = true)
  fun gateScans(
    hospitalId: UUID,
    result: String?,
  ): List<PatEngPlusGateScanDto> {
    val res = result?.trim()?.uppercase()?.ifEmpty { null }
    if (res != null) require(res in GATE_RESULTS) { "PATENGPLUS_GATE_RESULT_INVALID" }
    return gateScanRepository
      .findByHospitalIdOrderByScannedAtDesc(hospitalId)
      .filter { res == null || it.scanResult == res }
      .map { PatEngPlusGateScanDto.from(it) }
  }

  @Transactional
  fun createGateScan(
    hospitalId: UUID,
    req: PatEngPlusGateScanRequest,
  ): PatEngPlusGateScanDto {
    val passCode = req.passCode?.trim().orEmpty()
    require(passCode.isNotEmpty() && passCode.length <= 80) { "PATENGPLUS_GATE_PASS_CODE_INVALID" }
    val gate = req.gate?.trim().orEmpty()
    require(gate.isNotEmpty() && gate.length <= 80) { "PATENGPLUS_GATE_INVALID" }
    val result =
      req.scanResult
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ALLOWED"
    require(result in GATE_RESULTS) { "PATENGPLUS_GATE_RESULT_INVALID" }
    val saved =
      gateScanRepository.save(
        PatEngPlusPassGateScan(
          hospitalId = hospitalId,
          passCode = passCode,
          gate = gate,
          scanResult = result,
          status = "SCANNED",
        ),
      )
    if (result == "DENIED") publishGateDenied(saved)
    return PatEngPlusGateScanDto.from(saved)
  }

  @Transactional
  fun updateGateStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatEngPlusGateStatusRequest,
  ): PatEngPlusGateScanDto {
    val result = (req.scanResult ?: req.status)?.trim()?.uppercase().orEmpty()
    require(result in GATE_RESULTS) { "PATENGPLUS_GATE_RESULT_INVALID" }
    val scan =
      gateScanRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATENGPLUS_GATE_NOT_FOUND")
    val wasDenied = scan.scanResult == "DENIED"
    scan.scanResult = result
    scan.status = "SCANNED"
    scan.scannedAt = Instant.now()
    val saved = gateScanRepository.save(scan)
    if (result == "DENIED" && !wasDenied) publishGateDenied(saved)
    return PatEngPlusGateScanDto.from(saved)
  }

  private fun publishGateDenied(scan: PatEngPlusPassGateScan) {
    publish(
      "patengplus.gate_denied",
      "pass_gate_scan",
      scan.id,
      scan.hospitalId,
      mapOf(
        "gateScanId" to scan.id,
        "passCode" to scan.passCode,
        "gate" to scan.gate,
        "scanResult" to scan.scanResult,
        "status" to scan.status,
        "location" to "PATIENT_ENGAGEMENT_PLUS",
      ),
    )
  }

  // --- Education content ---------------------------------------------------
  @Transactional(readOnly = true)
  fun educationContent(
    hospitalId: UUID,
    status: String?,
  ): List<PatEngPlusEducationContentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CONTENT_STATUSES) { "PATENGPLUS_CONTENT_STATUS_INVALID" }
    return educationContentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { PatEngPlusEducationContentDto.from(it) }
  }

  @Transactional
  fun createEducationContent(
    hospitalId: UUID,
    req: PatEngPlusEducationContentRequest,
  ): PatEngPlusEducationContentDto {
    val topic = req.topic?.trim().orEmpty()
    require(topic.isNotEmpty() && topic.length <= 200) { "PATENGPLUS_CONTENT_TOPIC_INVALID" }
    val saved =
      educationContentRepository.save(
        PatEngPlusEducationContent(
          hospitalId = hospitalId,
          topic = topic,
          languageCode = normalizeLanguage(req.languageCode),
          content = req.content?.trim()?.ifEmpty { null },
          status = "DRAFT",
        ),
      )
    return PatEngPlusEducationContentDto.from(saved)
  }

  @Transactional
  fun updateEducationContentStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatEngPlusEducationContentStatusRequest,
  ): PatEngPlusEducationContentDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CONTENT_STATUSES) { "PATENGPLUS_CONTENT_STATUS_INVALID" }
    val content =
      educationContentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATENGPLUS_CONTENT_NOT_FOUND")
    content.status = status
    if (status == "PUBLISHED" && content.publishedAt == null) content.publishedAt = Instant.now()
    if (status == "DRAFT") content.publishedAt = null
    return PatEngPlusEducationContentDto.from(educationContentRepository.save(content))
  }

  // --- Education delivery --------------------------------------------------
  @Transactional(readOnly = true)
  fun educationDeliveries(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatEngPlusEducationDeliveryDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DELIVERY_STATUSES) { "PATENGPLUS_DELIVERY_STATUS_INVALID" }
    return educationDeliveryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatEngPlusEducationDeliveryDto.from(it) }
  }

  @Transactional
  fun createEducationDelivery(
    hospitalId: UUID,
    req: PatEngPlusEducationDeliveryRequest,
  ): PatEngPlusEducationDeliveryDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    req.contentId?.let {
      educationContentRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("PATENGPLUS_CONTENT_NOT_FOUND")
    }
    val channel =
      req.channel
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(channel.isNotEmpty() && channel.length <= 20) { "PATENGPLUS_DELIVERY_CHANNEL_INVALID" }
    val saved =
      educationDeliveryRepository.save(
        PatEngPlusEducationDelivery(
          hospitalId = hospitalId,
          contentId = req.contentId,
          patientId = req.patientId,
          channel = channel,
          status = "SENT",
        ),
      )
    return PatEngPlusEducationDeliveryDto.from(saved)
  }

  @Transactional
  fun updateEducationDeliveryStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatEngPlusEducationDeliveryStatusRequest,
  ): PatEngPlusEducationDeliveryDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DELIVERY_STATUSES) { "PATENGPLUS_DELIVERY_STATUS_INVALID" }
    val delivery =
      educationDeliveryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATENGPLUS_DELIVERY_NOT_FOUND")
    delivery.status = status
    if (status == "DELIVERED" && delivery.deliveredAt == null) delivery.deliveredAt = Instant.now()
    if (status != "DELIVERED") delivery.deliveredAt = null
    return PatEngPlusEducationDeliveryDto.from(educationDeliveryRepository.save(delivery))
  }

  // --- Queue wait ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun queueWait(
    hospitalId: UUID,
    department: String?,
    status: String?,
  ): List<PatEngPlusQueueWaitDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in QUEUE_STATUSES) { "PATENGPLUS_QUEUE_STATUS_INVALID" }
    val dept = department?.trim()?.ifEmpty { null }
    return queueWaitRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { dept == null || it.department.equals(dept, ignoreCase = true) }
      .filter { st == null || it.status == st }
      .map { PatEngPlusQueueWaitDto.from(it) }
  }

  @Transactional
  fun createQueueWait(
    hospitalId: UUID,
    req: PatEngPlusQueueWaitRequest,
  ): PatEngPlusQueueWaitDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val department = req.department?.trim().orEmpty()
    require(department.isNotEmpty() && department.length <= 120) { "PATENGPLUS_QUEUE_DEPARTMENT_INVALID" }
    val wait = req.estimatedWaitMinutes ?: throw IllegalArgumentException("PATENGPLUS_QUEUE_WAIT_REQUIRED")
    require(wait >= 0) { "PATENGPLUS_QUEUE_WAIT_INVALID" }
    val saved =
      queueWaitRepository.save(
        PatEngPlusQueueWaitUpdate(
          hospitalId = hospitalId,
          patientId = req.patientId,
          tokenNo =
            req.tokenNo
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          department = department,
          estimatedWaitMinutes = wait,
          channel =
            req.channel
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "DISPLAY",
          status = "QUEUED",
        ),
      )
    return PatEngPlusQueueWaitDto.from(saved)
  }

  @Transactional
  fun updateQueueWaitStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatEngPlusQueueWaitStatusRequest,
  ): PatEngPlusQueueWaitDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in QUEUE_STATUSES) { "PATENGPLUS_QUEUE_STATUS_INVALID" }
    val entry =
      queueWaitRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATENGPLUS_QUEUE_NOT_FOUND")
    entry.status = status
    if ((status == "NOTIFIED" || status == "CALLED") && entry.notifiedAt == null) entry.notifiedAt = Instant.now()
    return PatEngPlusQueueWaitDto.from(queueWaitRepository.save(entry))
  }

  // --- Feedback ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun feedback(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatEngPlusFeedbackDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in FEEDBACK_STATUSES) { "PATENGPLUS_FEEDBACK_STATUS_INVALID" }
    return feedbackRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatEngPlusFeedbackDto.from(it) }
  }

  @Transactional
  fun createFeedback(
    hospitalId: UUID,
    req: PatEngPlusFeedbackRequest,
  ): PatEngPlusFeedbackDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val rating = req.rating ?: throw IllegalArgumentException("PATENGPLUS_FEEDBACK_RATING_REQUIRED")
    require(rating in 1..5) { "PATENGPLUS_FEEDBACK_RATING_INVALID" }
    val saved =
      feedbackRepository.save(
        PatEngPlusFeedbackEntry(
          hospitalId = hospitalId,
          patientId = req.patientId,
          rating = rating,
          comments = req.comments?.trim()?.ifEmpty { null },
          status = "OPEN",
        ),
      )
    return PatEngPlusFeedbackDto.from(saved)
  }

  @Transactional
  fun updateFeedbackStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatEngPlusFeedbackStatusRequest,
  ): PatEngPlusFeedbackDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in FEEDBACK_STATUSES) { "PATENGPLUS_FEEDBACK_STATUS_INVALID" }
    val entry =
      feedbackRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATENGPLUS_FEEDBACK_NOT_FOUND")
    entry.status = status
    entry.resolvedAt = if (status == "RESOLVED") entry.resolvedAt ?: Instant.now() else null
    return PatEngPlusFeedbackDto.from(feedbackRepository.save(entry))
  }

  // --- Home care -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun homeCare(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatEngPlusHomeCareDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in HOME_CARE_STATUSES) { "PATENGPLUS_HOME_CARE_STATUS_INVALID" }
    return homeCareRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatEngPlusHomeCareDto.from(it) }
  }

  @Transactional
  fun createHomeCare(
    hospitalId: UUID,
    req: PatEngPlusHomeCareRequest,
  ): PatEngPlusHomeCareDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATENGPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val serviceType = req.serviceType?.trim().orEmpty()
    require(serviceType.isNotEmpty() && serviceType.length <= 120) { "PATENGPLUS_HOME_CARE_SERVICE_INVALID" }
    val saved =
      homeCareRepository.save(
        PatEngPlusHomeCareOrder(
          hospitalId = hospitalId,
          patientId = patientId,
          serviceType = serviceType,
          address = req.address?.trim()?.ifEmpty { null },
          status = "REQUESTED",
        ),
      )
    return PatEngPlusHomeCareDto.from(saved)
  }

  @Transactional
  fun updateHomeCareStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatEngPlusHomeCareStatusRequest,
  ): PatEngPlusHomeCareDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in HOME_CARE_STATUSES) { "PATENGPLUS_HOME_CARE_STATUS_INVALID" }
    val order =
      homeCareRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATENGPLUS_HOME_CARE_NOT_FOUND")
    order.status = status
    req.assignedTo?.let { order.assignedTo = it }
    order.completedAt = if (status == "COMPLETED") order.completedAt ?: Instant.now() else null
    return PatEngPlusHomeCareDto.from(homeCareRepository.save(order))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val abha = abhaSessionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val whatsapp = whatsappRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val ivr = ivrRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val upi = upiLinkRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val gate = gateScanRepository.findByHospitalIdOrderByScannedAtDesc(hospitalId)
    val content = educationContentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val deliveries = educationDeliveryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val queue = queueWaitRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val feedback = feedbackRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val homeCare = homeCareRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "linkedAbha" to abha.count { it.status == "LINKED" },
      "whatsappQueued" to whatsapp.count { it.status == "QUEUED" },
      "whatsappDelivered" to whatsapp.count { it.status == "DELIVERED" },
      "ivrQueued" to ivr.count { it.status == "QUEUED" },
      "paidUpiLinks" to upi.count { it.status == "PAID" },
      "openUpiLinks" to upi.count { it.status == "CREATED" },
      "deniedGateScans" to gate.count { it.scanResult == "DENIED" },
      "publishedContent" to content.count { it.status == "PUBLISHED" },
      "educationDeliveries" to deliveries.count { it.status == "DELIVERED" },
      "queueWaiting" to queue.count { it.status == "QUEUED" || it.status == "NOTIFIED" },
      "openFeedback" to feedback.count { it.status == "OPEN" },
      "activeHomeCare" to homeCare.count { it.status == "REQUESTED" || it.status == "ASSIGNED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalizeLanguage(raw: String?): String {
    val language = raw?.trim()?.lowercase()?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "PATENGPLUS_LANGUAGE_INVALID" }
    return language
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("PATENGPLUS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "PATENGPLUS_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "patengplus",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
