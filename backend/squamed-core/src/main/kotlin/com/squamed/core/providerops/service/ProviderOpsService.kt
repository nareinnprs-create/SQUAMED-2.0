package com.squamed.core.providerops.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.providerops.api.AbhaOauthSessionDto
import com.squamed.core.providerops.api.AbhaOauthSessionRequest
import com.squamed.core.providerops.api.AbhaOauthSessionStatusRequest
import com.squamed.core.providerops.api.IvrCallRequestCreate
import com.squamed.core.providerops.api.IvrCallRequestDto
import com.squamed.core.providerops.api.IvrCallStatusRequest
import com.squamed.core.providerops.api.ProviderAccountDto
import com.squamed.core.providerops.api.ProviderAccountRequest
import com.squamed.core.providerops.api.ProviderAccountStatusRequest
import com.squamed.core.providerops.api.ProviderCallbackDto
import com.squamed.core.providerops.api.ProviderCallbackRequest
import com.squamed.core.providerops.api.ProviderCallbackStatusRequest
import com.squamed.core.providerops.api.ProviderMessageDto
import com.squamed.core.providerops.api.ProviderMessageRequest
import com.squamed.core.providerops.api.ProviderMessageStatusRequest
import com.squamed.core.providerops.api.SendAttemptDto
import com.squamed.core.providerops.api.SendAttemptRequest
import com.squamed.core.providerops.api.SendAttemptStatusRequest
import com.squamed.core.providerops.api.UpiQrDto
import com.squamed.core.providerops.api.UpiQrRequest
import com.squamed.core.providerops.api.UpiQrStatusRequest
import com.squamed.core.providerops.domain.AbhaOauthSession
import com.squamed.core.providerops.domain.IvrCallRequest
import com.squamed.core.providerops.domain.ProviderAccount
import com.squamed.core.providerops.domain.ProviderCallback
import com.squamed.core.providerops.domain.ProviderMessage
import com.squamed.core.providerops.domain.SendAttempt
import com.squamed.core.providerops.domain.UpiQr
import com.squamed.core.providerops.repository.AbhaOauthSessionRepository
import com.squamed.core.providerops.repository.IvrCallRequestRepository
import com.squamed.core.providerops.repository.ProviderAccountRepository
import com.squamed.core.providerops.repository.ProviderCallbackRepository
import com.squamed.core.providerops.repository.ProviderMessageRepository
import com.squamed.core.providerops.repository.SendAttemptRepository
import com.squamed.core.providerops.repository.UpiQrRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class ProviderOpsService(
  private val accountRepository: ProviderAccountRepository,
  private val messageRepository: ProviderMessageRepository,
  private val attemptRepository: SendAttemptRepository,
  private val callbackRepository: ProviderCallbackRepository,
  private val upiQrRepository: UpiQrRepository,
  private val abhaSessionRepository: AbhaOauthSessionRepository,
  private val ivrRepository: IvrCallRequestRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
  private val objectMapper: ObjectMapper,
  private val configDocumentRepository: com.squamed.core.hospitalconfig.repository.ConfigDocumentRepository,
  private val hospitalRepository: com.squamed.core.hospitalconfig.repository.HospitalRepository,
) {
  companion object {
    val PROVIDER_TYPES = setOf("WHATSAPP", "DLT", "UPI", "ABHA", "IVR", "SMS", "PAYMENT")
    val ACCOUNT_STATUSES = setOf("ACTIVE", "INACTIVE")
    val MESSAGE_STATUSES = setOf("QUEUED", "SENT", "DELIVERED", "FAILED")
    val ATTEMPT_STATUSES = setOf("PENDING", "SUCCESS", "FAILED")
    val CALLBACK_STATUSES = setOf("RECEIVED", "PROCESSED", "FAILED")
    val UPI_STATUSES = setOf("GENERATED", "PAID", "EXPIRED")
    val ABHA_STATUSES = setOf("INITIATED", "LINKED", "FAILED")
    val IVR_STATUSES = setOf("QUEUED", "CALLED", "COMPLETED", "FAILED")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
    private val HTTP: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
  }

  // --- Accounts ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun accounts(
    hospitalId: UUID,
    providerType: String?,
    status: String?,
  ): List<ProviderAccountDto> {
    val pt = providerType?.trim()?.uppercase()?.ifEmpty { null }
    if (pt != null) require(pt in PROVIDER_TYPES) { "PROVIDEROPS_PROVIDER_TYPE_INVALID" }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ACCOUNT_STATUSES) { "PROVIDEROPS_ACCOUNT_STATUS_INVALID" }
    return accountRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { pt == null || it.providerType == pt }
      .filter { st == null || it.status == st }
      .map { ProviderAccountDto.from(it) }
  }

  @Transactional
  fun createAccount(
    hospitalId: UUID,
    req: ProviderAccountRequest,
  ): ProviderAccountDto {
    val providerType =
      req.providerType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(providerType in PROVIDER_TYPES) { "PROVIDEROPS_PROVIDER_TYPE_INVALID" }
    val name = req.providerName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "PROVIDEROPS_PROVIDER_NAME_INVALID" }
    val endpointUrl =
      req.endpointUrl
        ?.trim()
        ?.take(500)
        ?.ifEmpty { null }
    if (endpointUrl != null) {
      val uri = runCatching { URI(endpointUrl) }.getOrNull()
      require(uri != null && (uri.scheme == "http" || uri.scheme == "https") && !uri.host.isNullOrBlank()) {
        "PROVIDEROPS_ENDPOINT_URL_INVALID"
      }
    }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in ACCOUNT_STATUSES) { "PROVIDEROPS_ACCOUNT_STATUS_INVALID" }
    val saved =
      accountRepository.save(
        ProviderAccount(
          hospitalId = hospitalId,
          providerType = providerType,
          providerName = name,
          endpointUrl = endpointUrl,
          credentialRef =
            req.credentialRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return ProviderAccountDto.from(saved)
  }

  @Transactional
  fun updateAccountStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProviderAccountStatusRequest,
  ): ProviderAccountDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ACCOUNT_STATUSES) { "PROVIDEROPS_ACCOUNT_STATUS_INVALID" }
    val account =
      accountRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PROVIDEROPS_ACCOUNT_NOT_FOUND")
    account.status = status
    return ProviderAccountDto.from(accountRepository.save(account))
  }

  // --- Messages ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun messages(
    hospitalId: UUID,
    status: String?,
    channel: String?,
    patientId: UUID?,
  ): List<ProviderMessageDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MESSAGE_STATUSES) { "PROVIDEROPS_MESSAGE_STATUS_INVALID" }
    val ch = channel?.trim()?.uppercase()?.ifEmpty { null }
    return messageRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { ch == null || it.channel == ch }
      .filter { patientId == null || it.patientId == patientId }
      .map { ProviderMessageDto.from(it) }
  }

  @Transactional
  fun createMessage(
    hospitalId: UUID,
    req: ProviderMessageRequest,
  ): ProviderMessageDto {
    val accountId = req.providerAccountId
    if (accountId != null) {
      accountRepository.findByIdAndHospitalId(accountId, hospitalId)
        ?: throw IllegalArgumentException("PROVIDEROPS_ACCOUNT_NOT_FOUND")
    }
    req.patientId?.let { findPatient(hospitalId, it) }
    val channel =
      req.channel
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(channel.isNotEmpty() && channel.length <= 20) { "PROVIDEROPS_MESSAGE_CHANNEL_INVALID" }
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "PROVIDEROPS_LANGUAGE_INVALID" }
    val saved =
      messageRepository.save(
        ProviderMessage(
          hospitalId = hospitalId,
          providerAccountId = accountId,
          patientId = req.patientId,
          channel = channel,
          templateCode =
            req.templateCode
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          languageCode = language,
          recipient =
            req.recipient
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          body = req.body?.trim()?.ifEmpty { null },
          status = "QUEUED",
        ),
      )
    return ProviderMessageDto.from(saved)
  }

  @Transactional
  fun updateMessageStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProviderMessageStatusRequest,
  ): ProviderMessageDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in MESSAGE_STATUSES) { "PROVIDEROPS_MESSAGE_STATUS_INVALID" }
    val message =
      messageRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PROVIDEROPS_MESSAGE_NOT_FOUND")
    val wasSent = message.status == "SENT" || message.status == "DELIVERED"
    message.status = status
    if (status == "SENT") {
      val now = Instant.now()
      message.sentAt = now
      val account = message.providerAccountId?.let { accountRepository.findByIdAndHospitalId(it, hospitalId) }
      val (ok, response) = dispatch(account, message)
      val attemptNo = attemptRepository.countByHospitalIdAndMessageId(hospitalId, message.id!!).toInt() + 1
      attemptRepository.save(
        SendAttempt(
          hospitalId = hospitalId,
          messageId = message.id,
          attemptNo = attemptNo,
          responseJson = response,
          status = if (ok) "SUCCESS" else "FAILED",
          attemptedAt = now,
        ),
      )
      if (!ok) message.status = "FAILED"
      val saved = messageRepository.save(message)
      if (ok && !wasSent) publishMessageSent(saved)
      return ProviderMessageDto.from(saved)
    }
    return ProviderMessageDto.from(messageRepository.save(message))
  }

  private fun dispatch(
    account: ProviderAccount?,
    message: ProviderMessage,
  ): Pair<Boolean, String> {
    val url = account?.endpointUrl?.takeIf { it.isNotBlank() }
    val httpEnabled = System.getenv("SQUAMED_PROVIDER_HTTP_ENABLED")?.equals("true", ignoreCase = true) == true
    if (url == null || !httpEnabled) {
      val body =
        objectMapper.writeValueAsString(
          mapOf(
            "mode" to "LOCAL_FALLBACK",
            "status" to "SUCCESS",
            "channel" to message.channel,
          ),
        )
      return true to body
    }
    return try {
      val payload =
        mapOf(
          "messageId" to message.id,
          "channel" to message.channel,
          "templateCode" to message.templateCode,
          "languageCode" to message.languageCode,
          "recipient" to message.recipient,
          "body" to message.body,
        )
      val request =
        HttpRequest
          .newBuilder()
          .uri(URI.create(url))
          .timeout(Duration.ofSeconds(10))
          .header("Content-Type", "application/json")
          .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
          .build()
      val response = HTTP.send(request, HttpResponse.BodyHandlers.ofString())
      val ok = response.statusCode() in 200..299
      val body =
        objectMapper.writeValueAsString(
          mapOf(
            "mode" to "HTTP",
            "statusCode" to response.statusCode(),
            "response" to response.body().orEmpty().take(4000),
          ),
        )
      ok to body
    } catch (e: Exception) {
      val body =
        objectMapper.writeValueAsString(
          mapOf(
            "mode" to "HTTP",
            "error" to (e.message ?: e.javaClass.simpleName),
          ),
        )
      false to body
    }
  }

  private fun publishMessageSent(message: ProviderMessage) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "providerops.message_sent",
        occurredAt = Instant.now(),
        source = "providerops",
        entityType = "provider_message",
        entityId = message.id,
        hospitalId = message.hospitalId,
        payload =
          mapOf(
            "messageId" to message.id,
            "providerAccountId" to message.providerAccountId,
            "patientId" to message.patientId,
            "channel" to message.channel,
            "templateCode" to message.templateCode,
            "recipient" to message.recipient,
            "status" to message.status,
            "location" to "PROVIDER_OPS",
          ),
      ),
    )
  }

  // --- Attempts ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun attempts(
    hospitalId: UUID,
    status: String?,
    messageId: UUID?,
  ): List<SendAttemptDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ATTEMPT_STATUSES) { "PROVIDEROPS_ATTEMPT_STATUS_INVALID" }
    return attemptRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { messageId == null || it.messageId == messageId }
      .map { SendAttemptDto.from(it) }
  }

  @Transactional
  fun createAttempt(
    hospitalId: UUID,
    req: SendAttemptRequest,
  ): SendAttemptDto {
    req.messageId?.let {
      messageRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("PROVIDEROPS_MESSAGE_NOT_FOUND")
    }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in ATTEMPT_STATUSES) { "PROVIDEROPS_ATTEMPT_STATUS_INVALID" }
    val attemptNo =
      req.attemptNo ?: (
        req.messageId?.let { attemptRepository.countByHospitalIdAndMessageId(hospitalId, it).toInt() } ?: 0
      ) + 1
    require(attemptNo >= 1) { "PROVIDEROPS_ATTEMPT_NO_INVALID" }
    val saved =
      attemptRepository.save(
        SendAttempt(
          hospitalId = hospitalId,
          messageId = req.messageId,
          attemptNo = attemptNo,
          responseJson = req.responseJson?.trim()?.ifEmpty { null },
          status = status,
          attemptedAt = req.attemptedAt ?: Instant.now(),
        ),
      )
    return SendAttemptDto.from(saved)
  }

  @Transactional
  fun updateAttemptStatus(
    id: UUID,
    hospitalId: UUID,
    req: SendAttemptStatusRequest,
  ): SendAttemptDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ATTEMPT_STATUSES) { "PROVIDEROPS_ATTEMPT_STATUS_INVALID" }
    val attempt =
      attemptRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PROVIDEROPS_ATTEMPT_NOT_FOUND")
    attempt.status = status
    req.responseJson?.let { attempt.responseJson = it.trim().ifEmpty { null } }
    return SendAttemptDto.from(attemptRepository.save(attempt))
  }

  // --- Callbacks -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun callbacks(
    hospitalId: UUID,
    status: String?,
    providerType: String?,
  ): List<ProviderCallbackDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CALLBACK_STATUSES) { "PROVIDEROPS_CALLBACK_STATUS_INVALID" }
    val pt = providerType?.trim()?.uppercase()?.ifEmpty { null }
    if (pt != null) require(pt in PROVIDER_TYPES) { "PROVIDEROPS_PROVIDER_TYPE_INVALID" }
    return callbackRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { pt == null || it.providerType == pt }
      .map { ProviderCallbackDto.from(it) }
  }

  @Transactional
  fun createCallback(
    hospitalId: UUID,
    req: ProviderCallbackRequest,
  ): ProviderCallbackDto {
    val providerType =
      req.providerType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(providerType in PROVIDER_TYPES) { "PROVIDEROPS_PROVIDER_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "RECEIVED"
    require(status in CALLBACK_STATUSES) { "PROVIDEROPS_CALLBACK_STATUS_INVALID" }
    val saved =
      callbackRepository.save(
        ProviderCallback(
          hospitalId = hospitalId,
          providerType = providerType,
          callbackRef =
            req.callbackRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          payload = req.payload?.trim()?.ifEmpty { null },
          status = status,
          receivedAt = Instant.now(),
        ),
      )
    return ProviderCallbackDto.from(saved)
  }

  @Transactional
  fun updateCallbackStatus(
    id: UUID,
    hospitalId: UUID,
    req: ProviderCallbackStatusRequest,
  ): ProviderCallbackDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CALLBACK_STATUSES) { "PROVIDEROPS_CALLBACK_STATUS_INVALID" }
    val callback =
      callbackRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PROVIDEROPS_CALLBACK_NOT_FOUND")
    callback.status = status
    return ProviderCallbackDto.from(callbackRepository.save(callback))
  }

  // --- UPI QR --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun upiQrs(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<UpiQrDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in UPI_STATUSES) { "PROVIDEROPS_UPI_STATUS_INVALID" }
    return upiQrRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .map { UpiQrDto.from(it) }
  }

  @Transactional
  fun createUpiQr(
    hospitalId: UUID,
    req: UpiQrRequest,
  ): UpiQrDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val amount = req.amountInr ?: throw IllegalArgumentException("PROVIDEROPS_UPI_AMOUNT_REQUIRED")
    require(amount >= BigDecimal.ZERO) { "PROVIDEROPS_UPI_AMOUNT_INVALID" }
    val invoice =
      req.invoiceRef
        ?.trim()
        ?.take(120)
        ?.ifEmpty { null }
    val hospital = hospitalRepository.findById(hospitalId).orElse(null)
    val paymentConfig =
      listOf("upi", "payments")
        .mapNotNull { type -> configDocumentRepository.findFirstByHospitalIdAndTypeOrderByDocumentVersionDesc(hospitalId, type)?.content }
        .firstOrNull()
    val configVpa =
      listOf("upiId", "upiVpa", "vpa")
        .firstNotNullOfOrNull { key ->
          paymentConfig
            ?.get(key)
            ?.takeIf { !it.isNull }
            ?.asText()
            ?.trim()
            ?.ifEmpty { null }
        }
    val vpa =
      req.upiId
        ?.trim()
        ?.ifEmpty { null }
        ?: configVpa
        ?: System.getProperty("squamed.upi.id")?.trim()?.ifEmpty { null }
        ?: System.getenv("SQUAMED_UPI_ID")?.trim()?.ifEmpty { null }
        ?: UpiIntentBuilder.SANDBOX_VPA
    val payeeName =
      req.payeeName
        ?.trim()
        ?.ifEmpty { null }
        ?: paymentConfig
          ?.get("payeeName")
          ?.takeIf { !it.isNull }
          ?.asText()
          ?.trim()
          ?.ifEmpty { null }
        ?: hospital?.name
        ?: "Squamed Hospital"
    val upiUri = UpiIntentBuilder.build(vpa = vpa, payeeName = payeeName, amountInr = amount, note = invoice, ref = invoice)
    val saved =
      upiQrRepository.save(
        UpiQr(
          hospitalId = hospitalId,
          patientId = req.patientId,
          invoiceRef = invoice,
          amountInr = amount,
          upiUri = upiUri,
          status = "GENERATED",
        ),
      )
    return UpiQrDto.from(saved)
  }

  @Transactional
  fun updateUpiQrStatus(
    id: UUID,
    hospitalId: UUID,
    req: UpiQrStatusRequest,
  ): UpiQrDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in UPI_STATUSES) { "PROVIDEROPS_UPI_STATUS_INVALID" }
    val qr =
      upiQrRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PROVIDEROPS_UPI_NOT_FOUND")
    val wasPaid = qr.status == "PAID"
    qr.status = status
    if (status == "PAID") {
      qr.paidAt = req.paidAt ?: qr.paidAt ?: Instant.now()
    } else if (req.paidAt != null) {
      qr.paidAt = req.paidAt
    }
    val saved = upiQrRepository.save(qr)
    if (status == "PAID" && !wasPaid) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "providerops.upi_paid",
          occurredAt = Instant.now(),
          source = "providerops",
          entityType = "upi_qr",
          entityId = saved.id,
          hospitalId = saved.hospitalId,
          payload =
            mapOf(
              "upiQrId" to saved.id,
              "patientId" to saved.patientId,
              "invoiceRef" to saved.invoiceRef,
              "amountInr" to saved.amountInr,
              "status" to saved.status,
              "location" to "PROVIDER_OPS",
            ),
        ),
      )
    }
    return UpiQrDto.from(saved)
  }

  // --- ABHA OAuth sessions -------------------------------------------------
  @Transactional(readOnly = true)
  fun abhaSessions(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<AbhaOauthSessionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ABHA_STATUSES) { "PROVIDEROPS_ABHA_STATUS_INVALID" }
    return abhaSessionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .map { AbhaOauthSessionDto.from(it) }
  }

  @Transactional
  fun createAbhaSession(
    hospitalId: UUID,
    req: AbhaOauthSessionRequest,
  ): AbhaOauthSessionDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val stateToken =
      req.stateToken
        ?.trim()
        ?.take(160)
        ?.ifEmpty { null }
        ?: UUID.randomUUID().toString().replace("-", "")
    val saved =
      abhaSessionRepository.save(
        AbhaOauthSession(
          hospitalId = hospitalId,
          patientId = req.patientId,
          abhaAddress =
            req.abhaAddress
              ?.trim()
              ?.take(100)
              ?.ifEmpty { null },
          stateToken = stateToken,
          status = "INITIATED",
        ),
      )
    return AbhaOauthSessionDto.from(saved)
  }

  @Transactional
  fun updateAbhaSessionStatus(
    id: UUID,
    hospitalId: UUID,
    req: AbhaOauthSessionStatusRequest,
  ): AbhaOauthSessionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ABHA_STATUSES) { "PROVIDEROPS_ABHA_STATUS_INVALID" }
    val session =
      abhaSessionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PROVIDEROPS_ABHA_SESSION_NOT_FOUND")
    req.abhaAddress?.let { session.abhaAddress = it.trim().take(100).ifEmpty { null } }
    if (status == "LINKED") {
      require(!session.abhaAddress.isNullOrBlank()) { "PROVIDEROPS_ABHA_ADDRESS_REQUIRED" }
    }
    val wasLinked = session.status == "LINKED"
    session.status = status
    if (status == "LINKED") {
      session.completedAt = session.completedAt ?: Instant.now()
    } else if (status == "FAILED") {
      session.completedAt = session.completedAt ?: Instant.now()
    }
    val saved = abhaSessionRepository.save(session)
    if (status == "LINKED" && !wasLinked) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "providerops.abha_linked",
          occurredAt = Instant.now(),
          source = "providerops",
          entityType = "abha_oauth_session",
          entityId = saved.id,
          hospitalId = saved.hospitalId,
          payload =
            mapOf(
              "abhaSessionId" to saved.id,
              "patientId" to saved.patientId,
              "abhaAddress" to saved.abhaAddress,
              "stateToken" to saved.stateToken,
              "status" to saved.status,
              "location" to "PROVIDER_OPS",
            ),
        ),
      )
    }
    return AbhaOauthSessionDto.from(saved)
  }

  // --- IVR calls -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun ivrCalls(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<IvrCallRequestDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in IVR_STATUSES) { "PROVIDEROPS_IVR_STATUS_INVALID" }
    return ivrRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .map { IvrCallRequestDto.from(it) }
  }

  @Transactional
  fun createIvrCall(
    hospitalId: UUID,
    req: IvrCallRequestCreate,
  ): IvrCallRequestDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val phone = req.phone?.trim().orEmpty()
    require(phone.isNotEmpty() && phone.length <= 20) { "PROVIDEROPS_IVR_PHONE_INVALID" }
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "PROVIDEROPS_LANGUAGE_INVALID" }
    val saved =
      ivrRepository.save(
        IvrCallRequest(
          hospitalId = hospitalId,
          patientId = req.patientId,
          phone = phone,
          languageCode = language,
          purpose =
            req.purpose
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = "QUEUED",
        ),
      )
    return IvrCallRequestDto.from(saved)
  }

  @Transactional
  fun updateIvrCallStatus(
    id: UUID,
    hospitalId: UUID,
    req: IvrCallStatusRequest,
  ): IvrCallRequestDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in IVR_STATUSES) { "PROVIDEROPS_IVR_STATUS_INVALID" }
    val call =
      ivrRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PROVIDEROPS_IVR_NOT_FOUND")
    call.status = status
    if (status == "CALLED" || status == "COMPLETED") {
      if (call.calledAt == null) call.calledAt = Instant.now()
    }
    return IvrCallRequestDto.from(ivrRepository.save(call))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val accounts = accountRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val messages = messageRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val callbacks = callbackRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val upi = upiQrRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val abha = abhaSessionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val ivr = ivrRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeAccounts" to accounts.count { it.status == "ACTIVE" },
      "queuedMessages" to messages.count { it.status == "QUEUED" },
      "sentMessages" to messages.count { it.status == "SENT" || it.status == "DELIVERED" },
      "pendingCallbacks" to callbacks.count { it.status == "RECEIVED" },
      "paidUpi" to upi.count { it.status == "PAID" },
      "linkedAbha" to abha.count { it.status == "LINKED" },
      "queuedIvr" to ivr.count { it.status == "QUEUED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("PROVIDEROPS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "PROVIDEROPS_PATIENT_NOT_FOUND" }
    return patient
  }
}
