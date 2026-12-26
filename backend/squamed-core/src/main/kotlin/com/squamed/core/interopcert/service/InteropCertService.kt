package com.squamed.core.interopcert.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.interopcert.api.InteropCertCertificationDto
import com.squamed.core.interopcert.api.InteropCertCertificationRequest
import com.squamed.core.interopcert.api.InteropCertCertificationStatusRequest
import com.squamed.core.interopcert.api.InteropCertChecklistDto
import com.squamed.core.interopcert.api.InteropCertChecklistRequest
import com.squamed.core.interopcert.api.InteropCertChecklistStatusRequest
import com.squamed.core.interopcert.api.InteropCertCredentialDto
import com.squamed.core.interopcert.api.InteropCertCredentialRequest
import com.squamed.core.interopcert.api.InteropCertCredentialStatusRequest
import com.squamed.core.interopcert.api.InteropCertInterfaceDto
import com.squamed.core.interopcert.api.InteropCertInterfaceRequest
import com.squamed.core.interopcert.api.InteropCertInterfaceStatusRequest
import com.squamed.core.interopcert.api.InteropCertRateLimitDto
import com.squamed.core.interopcert.api.InteropCertRateLimitRequest
import com.squamed.core.interopcert.api.InteropCertRateLimitStatusRequest
import com.squamed.core.interopcert.api.InteropCertReconciliationDto
import com.squamed.core.interopcert.api.InteropCertReconciliationRequest
import com.squamed.core.interopcert.api.InteropCertReconciliationStatusRequest
import com.squamed.core.interopcert.api.InteropCertReplayDto
import com.squamed.core.interopcert.api.InteropCertReplayRequest
import com.squamed.core.interopcert.api.InteropCertReplayStatusRequest
import com.squamed.core.interopcert.api.InteropCertTestDto
import com.squamed.core.interopcert.api.InteropCertTestRequest
import com.squamed.core.interopcert.api.InteropCertTestStatusRequest
import com.squamed.core.interopcert.domain.InteropCertAdapterCertification
import com.squamed.core.interopcert.domain.InteropCertCertificationTest
import com.squamed.core.interopcert.domain.InteropCertChecklistItem
import com.squamed.core.interopcert.domain.InteropCertCredentialReference
import com.squamed.core.interopcert.domain.InteropCertInterface
import com.squamed.core.interopcert.domain.InteropCertMessageReplay
import com.squamed.core.interopcert.domain.InteropCertRateLimitPolicy
import com.squamed.core.interopcert.domain.InteropCertReconciliationRecord
import com.squamed.core.interopcert.repository.InteropCertAdapterCertificationRepository
import com.squamed.core.interopcert.repository.InteropCertCertificationTestRepository
import com.squamed.core.interopcert.repository.InteropCertChecklistItemRepository
import com.squamed.core.interopcert.repository.InteropCertCredentialReferenceRepository
import com.squamed.core.interopcert.repository.InteropCertInterfaceRepository
import com.squamed.core.interopcert.repository.InteropCertMessageReplayRepository
import com.squamed.core.interopcert.repository.InteropCertRateLimitPolicyRepository
import com.squamed.core.interopcert.repository.InteropCertReconciliationRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class InteropCertService(
  private val interfaceRepository: InteropCertInterfaceRepository,
  private val credentialRepository: InteropCertCredentialReferenceRepository,
  private val checklistRepository: InteropCertChecklistItemRepository,
  private val testRepository: InteropCertCertificationTestRepository,
  private val certificationRepository: InteropCertAdapterCertificationRepository,
  private val replayRepository: InteropCertMessageReplayRepository,
  private val reconciliationRepository: InteropCertReconciliationRecordRepository,
  private val rateLimitRepository: InteropCertRateLimitPolicyRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val INTERFACE_STATUSES = setOf("PLANNED", "ACTIVE", "INACTIVE")
    val PROTOCOLS = setOf("FHIR", "HL7V2", "DICOM", "API", "SFTP")
    val DIRECTIONS = setOf("INBOUND", "OUTBOUND", "BIDIRECTIONAL")
    val CREDENTIAL_TYPES = setOf("API_KEY", "OAUTH", "SFTP", "CLIENT_CERT")
    val CREDENTIAL_STATUSES = setOf("ACTIVE", "EXPIRING", "EXPIRED", "REVOKED")
    val CHECKLIST_STATUSES = setOf("PENDING", "VERIFIED", "FAILED")
    val TEST_ENVIRONMENTS = setOf("SANDBOX", "UAT", "PROD")
    val TEST_RESULTS = setOf("PASS", "FAIL")
    val TEST_STATUSES = setOf("COMPLETED", "FAILED")
    val CERTIFICATION_STATUSES = setOf("PENDING", "CERTIFIED", "EXPIRED")
    val REPLAY_STATUSES = setOf("QUEUED", "RUNNING", "COMPLETED", "FAILED")
    val RECONCILIATION_STATUSES = setOf("PENDING", "MATCHED", "MISMATCH", "RECONCILED")
    val RATE_LIMIT_STATUSES = setOf("ACTIVE", "INACTIVE")
  }

  // --- Interfaces ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun interfaces(
    hospitalId: UUID,
    status: String?,
    protocol: String?,
  ): List<InteropCertInterfaceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in INTERFACE_STATUSES) { "INTEROPCERT_INTERFACE_STATUS_INVALID" }
    val proto = protocol?.trim()?.uppercase()?.ifEmpty { null }
    if (proto != null) require(proto in PROTOCOLS) { "INTEROPCERT_PROTOCOL_INVALID" }
    return interfaceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { proto == null || it.protocol == proto }
      .map { InteropCertInterfaceDto.from(it) }
  }

  @Transactional
  fun createInterface(
    hospitalId: UUID,
    req: InteropCertInterfaceRequest,
  ): InteropCertInterfaceDto {
    val code = req.interfaceCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "INTEROPCERT_INTERFACE_CODE_INVALID" }
    val existing = interfaceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    require(existing.none { it.interfaceCode == code }) { "INTEROPCERT_INTERFACE_CODE_DUPLICATE" }
    val name = req.interfaceName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "INTEROPCERT_INTERFACE_NAME_INVALID" }
    val protocol =
      req.protocol
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(protocol in PROTOCOLS) { "INTEROPCERT_PROTOCOL_INVALID" }
    val direction =
      req.direction
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(direction in DIRECTIONS) { "INTEROPCERT_DIRECTION_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PLANNED"
    require(status in INTERFACE_STATUSES) { "INTEROPCERT_INTERFACE_STATUS_INVALID" }
    val saved =
      interfaceRepository.save(
        InteropCertInterface(
          hospitalId = hospitalId,
          interfaceCode = code,
          interfaceName = name,
          protocol = protocol,
          direction = direction,
          owner =
            req.owner
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return InteropCertInterfaceDto.from(saved)
  }

  @Transactional
  fun updateInterfaceStatus(
    id: UUID,
    hospitalId: UUID,
    req: InteropCertInterfaceStatusRequest,
  ): InteropCertInterfaceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in INTERFACE_STATUSES) { "INTEROPCERT_INTERFACE_STATUS_INVALID" }
    val entity =
      interfaceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INTEROPCERT_INTERFACE_NOT_FOUND")
    entity.status = status
    return InteropCertInterfaceDto.from(interfaceRepository.save(entity))
  }

  // --- Credentials ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun credentials(
    hospitalId: UUID,
    interfaceId: UUID?,
    status: String?,
    credentialType: String?,
  ): List<InteropCertCredentialDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CREDENTIAL_STATUSES) { "INTEROPCERT_CREDENTIAL_STATUS_INVALID" }
    val type = credentialType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in CREDENTIAL_TYPES) { "INTEROPCERT_CREDENTIAL_TYPE_INVALID" }
    return credentialRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { interfaceId == null || it.interfaceId == interfaceId }
      .filter { st == null || it.status == st }
      .filter { type == null || it.credentialType == type }
      .map { InteropCertCredentialDto.from(it) }
  }

  @Transactional
  fun createCredential(
    hospitalId: UUID,
    req: InteropCertCredentialRequest,
  ): InteropCertCredentialDto {
    req.interfaceId?.let { requireInterface(hospitalId, it) }
    val type =
      req.credentialType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in CREDENTIAL_TYPES) { "INTEROPCERT_CREDENTIAL_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in CREDENTIAL_STATUSES) { "INTEROPCERT_CREDENTIAL_STATUS_INVALID" }
    val saved =
      credentialRepository.save(
        InteropCertCredentialReference(
          hospitalId = hospitalId,
          interfaceId = req.interfaceId,
          credentialType = type,
          vaultRef =
            req.vaultRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          expiresAt = req.expiresAt,
          status = status,
        ),
      )
    return InteropCertCredentialDto.from(saved)
  }

  @Transactional
  fun updateCredentialStatus(
    id: UUID,
    hospitalId: UUID,
    req: InteropCertCredentialStatusRequest,
  ): InteropCertCredentialDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CREDENTIAL_STATUSES) { "INTEROPCERT_CREDENTIAL_STATUS_INVALID" }
    val entity =
      credentialRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INTEROPCERT_CREDENTIAL_NOT_FOUND")
    entity.status = status
    req.expiresAt?.let { entity.expiresAt = it }
    return InteropCertCredentialDto.from(credentialRepository.save(entity))
  }

  // --- Checklists ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun checklists(
    hospitalId: UUID,
    interfaceId: UUID?,
    status: String?,
  ): List<InteropCertChecklistDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CHECKLIST_STATUSES) { "INTEROPCERT_CHECKLIST_STATUS_INVALID" }
    return checklistRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { interfaceId == null || it.interfaceId == interfaceId }
      .filter { st == null || it.status == st }
      .map { InteropCertChecklistDto.from(it) }
  }

  @Transactional
  fun createChecklist(
    hospitalId: UUID,
    req: InteropCertChecklistRequest,
  ): InteropCertChecklistDto {
    req.interfaceId?.let { requireInterface(hospitalId, it) }
    val item = req.checklistItem?.trim().orEmpty()
    require(item.isNotEmpty() && item.length <= 240) { "INTEROPCERT_CHECKLIST_ITEM_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in CHECKLIST_STATUSES) { "INTEROPCERT_CHECKLIST_STATUS_INVALID" }
    val saved =
      checklistRepository.save(
        InteropCertChecklistItem(
          hospitalId = hospitalId,
          interfaceId = req.interfaceId,
          checklistItem = item,
          status = status,
          verifiedAt = if (status == "VERIFIED") Instant.now() else null,
        ),
      )
    return InteropCertChecklistDto.from(saved)
  }

  @Transactional
  fun updateChecklistStatus(
    id: UUID,
    hospitalId: UUID,
    req: InteropCertChecklistStatusRequest,
  ): InteropCertChecklistDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CHECKLIST_STATUSES) { "INTEROPCERT_CHECKLIST_STATUS_INVALID" }
    val entity =
      checklistRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INTEROPCERT_CHECKLIST_NOT_FOUND")
    entity.status = status
    req.verifiedBy?.let { entity.verifiedBy = it }
    entity.verifiedAt = if (status == "VERIFIED") (entity.verifiedAt ?: Instant.now()) else null
    return InteropCertChecklistDto.from(checklistRepository.save(entity))
  }

  // --- Tests ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun tests(
    hospitalId: UUID,
    interfaceId: UUID?,
    environment: String?,
    result: String?,
    status: String?,
  ): List<InteropCertTestDto> {
    val env = environment?.trim()?.uppercase()?.ifEmpty { null }
    if (env != null) require(env in TEST_ENVIRONMENTS) { "INTEROPCERT_TEST_ENVIRONMENT_INVALID" }
    val res = result?.trim()?.uppercase()?.ifEmpty { null }
    if (res != null) require(res in TEST_RESULTS) { "INTEROPCERT_TEST_RESULT_INVALID" }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TEST_STATUSES) { "INTEROPCERT_TEST_STATUS_INVALID" }
    return testRepository
      .findByHospitalIdOrderByExecutedAtDesc(hospitalId)
      .filter { interfaceId == null || it.interfaceId == interfaceId }
      .filter { env == null || it.environment == env }
      .filter { res == null || it.result == res }
      .filter { st == null || it.status == st }
      .map { InteropCertTestDto.from(it) }
  }

  @Transactional
  fun createTest(
    hospitalId: UUID,
    req: InteropCertTestRequest,
  ): InteropCertTestDto {
    req.interfaceId?.let { requireInterface(hospitalId, it) }
    val name = req.testName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "INTEROPCERT_TEST_NAME_INVALID" }
    val environment =
      req.environment
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(environment in TEST_ENVIRONMENTS) { "INTEROPCERT_TEST_ENVIRONMENT_INVALID" }
    val result =
      req.result
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(result in TEST_RESULTS) { "INTEROPCERT_TEST_RESULT_INVALID" }
    val saved =
      testRepository.save(
        InteropCertCertificationTest(
          hospitalId = hospitalId,
          interfaceId = req.interfaceId,
          testName = name,
          environment = environment,
          result = result,
          status = if (result == "FAIL") "FAILED" else "COMPLETED",
          executedAt = req.executedAt ?: Instant.now(),
          evidenceRef =
            req.evidenceRef
              ?.trim()
              ?.take(240)
              ?.ifEmpty { null },
        ),
      )
    if (result == "FAIL") publishTestFailed(saved)
    return InteropCertTestDto.from(saved)
  }

  @Transactional
  fun updateTestStatus(
    id: UUID,
    hospitalId: UUID,
    req: InteropCertTestStatusRequest,
  ): InteropCertTestDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TEST_STATUSES) { "INTEROPCERT_TEST_STATUS_INVALID" }
    val entity =
      testRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INTEROPCERT_TEST_NOT_FOUND")
    val previousStatus = entity.status
    entity.status = status
    req.result?.let {
      val result = it.trim().uppercase()
      require(result in TEST_RESULTS) { "INTEROPCERT_TEST_RESULT_INVALID" }
      entity.result = result
    }
    if (status == "FAILED") entity.result = "FAIL"
    req.evidenceRef?.let { entity.evidenceRef = it.trim().take(240).ifEmpty { null } }
    val saved = testRepository.save(entity)
    if (status == "FAILED" && previousStatus != "FAILED") publishTestFailed(saved)
    return InteropCertTestDto.from(saved)
  }

  private fun publishTestFailed(test: InteropCertCertificationTest) {
    publish(
      eventType = "interopcert.test_failed",
      entityType = "certification_test",
      entityId = test.id,
      hospitalId = test.hospitalId,
      payload =
        mapOf(
          "testId" to test.id,
          "interfaceId" to test.interfaceId,
          "testName" to test.testName,
          "environment" to test.environment,
          "result" to test.result,
          "status" to test.status,
        ),
    )
  }

  // --- Certifications ------------------------------------------------------
  @Transactional(readOnly = true)
  fun certifications(
    hospitalId: UUID,
    interfaceCode: String?,
    status: String?,
  ): List<InteropCertCertificationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CERTIFICATION_STATUSES) { "INTEROPCERT_CERTIFICATION_STATUS_INVALID" }
    val code = interfaceCode?.trim()?.ifEmpty { null }
    return certificationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { code == null || it.interfaceCode == code }
      .filter { st == null || it.status == st }
      .map { InteropCertCertificationDto.from(it) }
  }

  @Transactional
  fun createCertification(
    hospitalId: UUID,
    req: InteropCertCertificationRequest,
  ): InteropCertCertificationDto {
    val code = req.interfaceCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "INTEROPCERT_INTERFACE_CODE_INVALID" }
    val type = req.certificationType?.trim().orEmpty()
    require(type.isNotEmpty() && type.length <= 80) { "INTEROPCERT_CERTIFICATION_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in CERTIFICATION_STATUSES) { "INTEROPCERT_CERTIFICATION_STATUS_INVALID" }
    val saved =
      certificationRepository.save(
        InteropCertAdapterCertification(
          hospitalId = hospitalId,
          interfaceCode = code,
          certificationType = type,
          certificateRef =
            req.certificateRef
              ?.trim()
              ?.take(240)
              ?.ifEmpty { null },
          validUntil = req.validUntil,
          status = status,
          certifiedAt = if (status == "CERTIFIED") Instant.now() else null,
        ),
      )
    if (status == "CERTIFIED") publishCertified(saved)
    return InteropCertCertificationDto.from(saved)
  }

  @Transactional
  fun updateCertificationStatus(
    id: UUID,
    hospitalId: UUID,
    req: InteropCertCertificationStatusRequest,
  ): InteropCertCertificationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CERTIFICATION_STATUSES) { "INTEROPCERT_CERTIFICATION_STATUS_INVALID" }
    val entity =
      certificationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INTEROPCERT_CERTIFICATION_NOT_FOUND")
    val previousStatus = entity.status
    entity.status = status
    req.certificateRef?.let { entity.certificateRef = it.trim().take(240).ifEmpty { null } }
    req.validUntil?.let { entity.validUntil = it }
    entity.certifiedAt =
      when (status) {
        "CERTIFIED" -> entity.certifiedAt ?: Instant.now()
        "PENDING" -> null
        else -> entity.certifiedAt
      }
    val saved = certificationRepository.save(entity)
    if (status == "CERTIFIED" && previousStatus != "CERTIFIED") publishCertified(saved)
    return InteropCertCertificationDto.from(saved)
  }

  private fun publishCertified(cert: InteropCertAdapterCertification) {
    publish(
      eventType = "interopcert.certified",
      entityType = "adapter_certification",
      entityId = cert.id,
      hospitalId = cert.hospitalId,
      payload =
        mapOf(
          "certificationId" to cert.id,
          "interfaceCode" to cert.interfaceCode,
          "certificationType" to cert.certificationType,
          "certificateRef" to cert.certificateRef,
          "validUntil" to cert.validUntil,
          "status" to cert.status,
        ),
    )
  }

  // --- Replays -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun replays(
    hospitalId: UUID,
    interfaceCode: String?,
    status: String?,
  ): List<InteropCertReplayDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in REPLAY_STATUSES) { "INTEROPCERT_REPLAY_STATUS_INVALID" }
    val code = interfaceCode?.trim()?.ifEmpty { null }
    return replayRepository
      .findByHospitalIdOrderByRequestedAtDesc(hospitalId)
      .filter { code == null || it.interfaceCode == code }
      .filter { st == null || it.status == st }
      .map { InteropCertReplayDto.from(it) }
  }

  @Transactional
  fun createReplay(
    hospitalId: UUID,
    req: InteropCertReplayRequest,
  ): InteropCertReplayDto {
    val code = req.interfaceCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "INTEROPCERT_INTERFACE_CODE_INVALID" }
    val messageRef = req.messageRef?.trim().orEmpty()
    require(messageRef.isNotEmpty() && messageRef.length <= 200) { "INTEROPCERT_REPLAY_MESSAGE_REF_INVALID" }
    val saved =
      replayRepository.save(
        InteropCertMessageReplay(
          hospitalId = hospitalId,
          interfaceCode = code,
          messageRef = messageRef,
          status = "QUEUED",
          requestedAt = Instant.now(),
          notes = req.notes?.trim()?.ifEmpty { null },
        ),
      )
    return InteropCertReplayDto.from(saved)
  }

  @Transactional
  fun updateReplayStatus(
    id: UUID,
    hospitalId: UUID,
    req: InteropCertReplayStatusRequest,
  ): InteropCertReplayDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in REPLAY_STATUSES) { "INTEROPCERT_REPLAY_STATUS_INVALID" }
    val entity =
      replayRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INTEROPCERT_REPLAY_NOT_FOUND")
    entity.status = status
    entity.completedAt =
      if (status == "COMPLETED" || status == "FAILED") (entity.completedAt ?: Instant.now()) else null
    req.notes?.let { entity.notes = it.trim().ifEmpty { null } }
    return InteropCertReplayDto.from(replayRepository.save(entity))
  }

  // --- Reconciliations -----------------------------------------------------
  @Transactional(readOnly = true)
  fun reconciliations(
    hospitalId: UUID,
    interfaceCode: String?,
    status: String?,
  ): List<InteropCertReconciliationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RECONCILIATION_STATUSES) { "INTEROPCERT_RECONCILIATION_STATUS_INVALID" }
    val code = interfaceCode?.trim()?.ifEmpty { null }
    return reconciliationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { code == null || it.interfaceCode == code }
      .filter { st == null || it.status == st }
      .map { InteropCertReconciliationDto.from(it) }
  }

  @Transactional
  fun createReconciliation(
    hospitalId: UUID,
    req: InteropCertReconciliationRequest,
  ): InteropCertReconciliationDto {
    val code = req.interfaceCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "INTEROPCERT_INTERFACE_CODE_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 40) { "INTEROPCERT_RECONCILIATION_PERIOD_INVALID" }
    val sent = req.sentCount ?: 0
    val received = req.receivedCount ?: 0
    val mismatch = req.mismatchCount ?: 0
    require(sent >= 0 && received >= 0 && mismatch >= 0) { "INTEROPCERT_RECONCILIATION_COUNT_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in RECONCILIATION_STATUSES) { "INTEROPCERT_RECONCILIATION_STATUS_INVALID" }
    val saved =
      reconciliationRepository.save(
        InteropCertReconciliationRecord(
          hospitalId = hospitalId,
          interfaceCode = code,
          period = period,
          sentCount = sent,
          receivedCount = received,
          mismatchCount = mismatch,
          status = status,
          reconciledAt = if (status == "RECONCILED") Instant.now() else null,
        ),
      )
    if (saved.status == "MISMATCH" || saved.mismatchCount > 0) publishReconciliationMismatch(saved)
    return InteropCertReconciliationDto.from(saved)
  }

  @Transactional
  fun updateReconciliationStatus(
    id: UUID,
    hospitalId: UUID,
    req: InteropCertReconciliationStatusRequest,
  ): InteropCertReconciliationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RECONCILIATION_STATUSES) { "INTEROPCERT_RECONCILIATION_STATUS_INVALID" }
    val entity =
      reconciliationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INTEROPCERT_RECONCILIATION_NOT_FOUND")
    val previousStatus = entity.status
    entity.status = status
    req.sentCount?.let {
      require(it >= 0) { "INTEROPCERT_RECONCILIATION_COUNT_INVALID" }
      entity.sentCount = it
    }
    req.receivedCount?.let {
      require(it >= 0) { "INTEROPCERT_RECONCILIATION_COUNT_INVALID" }
      entity.receivedCount = it
    }
    req.mismatchCount?.let {
      require(it >= 0) { "INTEROPCERT_RECONCILIATION_COUNT_INVALID" }
      entity.mismatchCount = it
    }
    entity.reconciledAt =
      when (status) {
        "RECONCILED" -> entity.reconciledAt ?: Instant.now()
        "PENDING" -> null
        else -> entity.reconciledAt
      }
    val saved = reconciliationRepository.save(entity)
    if ((saved.status == "MISMATCH" || saved.mismatchCount > 0) && previousStatus != "MISMATCH") {
      publishReconciliationMismatch(saved)
    }
    return InteropCertReconciliationDto.from(saved)
  }

  private fun publishReconciliationMismatch(rec: InteropCertReconciliationRecord) {
    publish(
      eventType = "interopcert.reconciliation_mismatch",
      entityType = "reconciliation_record",
      entityId = rec.id,
      hospitalId = rec.hospitalId,
      payload =
        mapOf(
          "reconciliationId" to rec.id,
          "interfaceCode" to rec.interfaceCode,
          "period" to rec.period,
          "sentCount" to rec.sentCount,
          "receivedCount" to rec.receivedCount,
          "mismatchCount" to rec.mismatchCount,
          "status" to rec.status,
        ),
    )
  }

  // --- Rate limits ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun rateLimits(
    hospitalId: UUID,
    interfaceCode: String?,
    status: String?,
  ): List<InteropCertRateLimitDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RATE_LIMIT_STATUSES) { "INTEROPCERT_RATE_LIMIT_STATUS_INVALID" }
    val code = interfaceCode?.trim()?.ifEmpty { null }
    return rateLimitRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { code == null || it.interfaceCode == code }
      .filter { st == null || it.status == st }
      .map { InteropCertRateLimitDto.from(it) }
  }

  @Transactional
  fun createRateLimit(
    hospitalId: UUID,
    req: InteropCertRateLimitRequest,
  ): InteropCertRateLimitDto {
    val code = req.interfaceCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "INTEROPCERT_INTERFACE_CODE_INVALID" }
    val limit = req.limitPerMinute ?: throw IllegalArgumentException("INTEROPCERT_RATE_LIMIT_REQUIRED")
    require(limit > 0) { "INTEROPCERT_RATE_LIMIT_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in RATE_LIMIT_STATUSES) { "INTEROPCERT_RATE_LIMIT_STATUS_INVALID" }
    val saved =
      rateLimitRepository.save(
        InteropCertRateLimitPolicy(
          hospitalId = hospitalId,
          interfaceCode = code,
          limitPerMinute = limit,
          status = status,
        ),
      )
    return InteropCertRateLimitDto.from(saved)
  }

  @Transactional
  fun updateRateLimitStatus(
    id: UUID,
    hospitalId: UUID,
    req: InteropCertRateLimitStatusRequest,
  ): InteropCertRateLimitDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RATE_LIMIT_STATUSES) { "INTEROPCERT_RATE_LIMIT_STATUS_INVALID" }
    val entity =
      rateLimitRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INTEROPCERT_RATE_LIMIT_NOT_FOUND")
    entity.status = status
    req.limitPerMinute?.let {
      require(it > 0) { "INTEROPCERT_RATE_LIMIT_INVALID" }
      entity.limitPerMinute = it
    }
    return InteropCertRateLimitDto.from(rateLimitRepository.save(entity))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val interfaces = interfaceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val credentials = credentialRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val checklists = checklistRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val tests = testRepository.findByHospitalIdOrderByExecutedAtDesc(hospitalId)
    val certifications = certificationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val replays = replayRepository.findByHospitalIdOrderByRequestedAtDesc(hospitalId)
    val reconciliations = reconciliationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rateLimits = rateLimitRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "totalInterfaces" to interfaces.size,
      "activeInterfaces" to interfaces.count { it.status == "ACTIVE" },
      "activeCredentials" to credentials.count { it.status == "ACTIVE" },
      "pendingChecklists" to checklists.count { it.status == "PENDING" },
      "failedTests" to tests.count { it.status == "FAILED" || it.result == "FAIL" },
      "certifiedAdapters" to certifications.count { it.status == "CERTIFIED" },
      "queuedReplays" to replays.count { it.status == "QUEUED" || it.status == "RUNNING" },
      "reconciliationMismatches" to reconciliations.count { it.status == "MISMATCH" },
      "activeRateLimits" to rateLimits.count { it.status == "ACTIVE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun requireInterface(
    hospitalId: UUID,
    interfaceId: UUID,
  ): InteropCertInterface =
    interfaceRepository.findByIdAndHospitalId(interfaceId, hospitalId)
      ?: throw IllegalArgumentException("INTEROPCERT_INTERFACE_NOT_FOUND")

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
        source = "interopcert",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "INTEROP_CERT"),
      ),
    )
  }
}
