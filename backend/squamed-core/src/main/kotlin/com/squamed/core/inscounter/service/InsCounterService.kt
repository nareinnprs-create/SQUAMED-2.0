package com.squamed.core.inscounter.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.inscounter.api.InsCounterCaseDto
import com.squamed.core.inscounter.api.InsCounterCaseRequest
import com.squamed.core.inscounter.api.InsCounterCaseStatusRequest
import com.squamed.core.inscounter.api.InsCounterChecklistDto
import com.squamed.core.inscounter.api.InsCounterChecklistRequest
import com.squamed.core.inscounter.api.InsCounterChecklistStatusRequest
import com.squamed.core.inscounter.api.InsCounterClaimDto
import com.squamed.core.inscounter.api.InsCounterClaimRequest
import com.squamed.core.inscounter.api.InsCounterClaimStatusRequest
import com.squamed.core.inscounter.api.InsCounterDenialDto
import com.squamed.core.inscounter.api.InsCounterDenialRequest
import com.squamed.core.inscounter.api.InsCounterDenialStatusRequest
import com.squamed.core.inscounter.api.InsCounterPreauthDto
import com.squamed.core.inscounter.api.InsCounterPreauthRequest
import com.squamed.core.inscounter.api.InsCounterPreauthStatusRequest
import com.squamed.core.inscounter.api.InsCounterSettlementDto
import com.squamed.core.inscounter.api.InsCounterSettlementRequest
import com.squamed.core.inscounter.api.InsCounterSettlementStatusRequest
import com.squamed.core.inscounter.domain.InsCounterChecklistItem
import com.squamed.core.inscounter.domain.InsCounterClaim
import com.squamed.core.inscounter.domain.InsCounterDenial
import com.squamed.core.inscounter.domain.InsCounterPreauth
import com.squamed.core.inscounter.domain.InsCounterSchemeCase
import com.squamed.core.inscounter.domain.InsCounterSettlement
import com.squamed.core.inscounter.repository.InsCounterChecklistRepository
import com.squamed.core.inscounter.repository.InsCounterClaimRepository
import com.squamed.core.inscounter.repository.InsCounterDenialRepository
import com.squamed.core.inscounter.repository.InsCounterPreauthRepository
import com.squamed.core.inscounter.repository.InsCounterSchemeCaseRepository
import com.squamed.core.inscounter.repository.InsCounterSettlementRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class InsCounterService(
  private val caseRepository: InsCounterSchemeCaseRepository,
  private val checklistRepository: InsCounterChecklistRepository,
  private val preauthRepository: InsCounterPreauthRepository,
  private val claimRepository: InsCounterClaimRepository,
  private val denialRepository: InsCounterDenialRepository,
  private val settlementRepository: InsCounterSettlementRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val CASE_STATUSES = setOf("OPEN", "SUBMITTED", "APPROVED", "CLOSED")
    val CHECKLIST_STATUSES = setOf("PENDING", "VERIFIED", "REJECTED")
    val PREAUTH_STATUSES = setOf("DRAFT", "SUBMITTED", "APPROVED", "PARTIAL", "REJECTED")
    val CLAIM_STATUSES = setOf("DRAFT", "SUBMITTED", "QUERY", "APPROVED", "SETTLED", "REJECTED")
    val DENIAL_STATUSES = setOf("OPEN", "APPEALED", "RESOLVED", "UPHELD")
    val SETTLEMENT_STATUSES = setOf("PENDING", "PARTIAL", "SETTLED")
  }

  // --- Cases ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun cases(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<InsCounterCaseDto> {
    val st = normalizeStatus(status, CASE_STATUSES, "INSCOUNTER_CASE_STATUS_INVALID")
    return caseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { InsCounterCaseDto.from(it) }
  }

  @Transactional
  fun createCase(
    hospitalId: UUID,
    req: InsCounterCaseRequest,
  ): InsCounterCaseDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("INSCOUNTER_PATIENT_REQUIRED")
    val payerCode = req.payerCode?.trim().orEmpty()
    require(payerCode.isNotEmpty() && payerCode.length <= 60) { "INSCOUNTER_PAYER_CODE_INVALID" }
    val estimated = req.estimatedAmountInr ?: BigDecimal.ZERO
    require(estimated >= BigDecimal.ZERO) { "INSCOUNTER_ESTIMATED_AMOUNT_INVALID" }
    val saved =
      caseRepository.save(
        InsCounterSchemeCase(
          hospitalId = hospitalId,
          patientId = patientId,
          payerCode = payerCode,
          schemePackage =
            req.schemePackage
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          estimatedAmountInr = estimated,
          status = "OPEN",
          openedBy = req.openedBy,
          openedAt = Instant.now(),
        ),
      )
    return InsCounterCaseDto.from(saved)
  }

  @Transactional
  fun updateCaseStatus(
    id: UUID,
    hospitalId: UUID,
    req: InsCounterCaseStatusRequest,
  ): InsCounterCaseDto {
    val status =
      normalizeStatus(req.status, CASE_STATUSES, "INSCOUNTER_CASE_STATUS_INVALID")
        ?: throw IllegalArgumentException("INSCOUNTER_CASE_STATUS_REQUIRED")
    val entity =
      caseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INSCOUNTER_CASE_NOT_FOUND")
    entity.status = status
    req.schemePackage?.let { entity.schemePackage = it.trim().take(160).ifEmpty { null } }
    req.payerCode?.let {
      val payer = it.trim()
      require(payer.isNotEmpty() && payer.length <= 60) { "INSCOUNTER_PAYER_CODE_INVALID" }
      entity.payerCode = payer
    }
    return InsCounterCaseDto.from(caseRepository.save(entity))
  }

  // --- Document checklist --------------------------------------------------
  @Transactional(readOnly = true)
  fun checklists(
    hospitalId: UUID,
    caseId: UUID?,
    status: String?,
  ): List<InsCounterChecklistDto> {
    val st = normalizeStatus(status, CHECKLIST_STATUSES, "INSCOUNTER_CHECKLIST_STATUS_INVALID")
    return checklistRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { caseId == null || it.caseId == caseId }
      .filter { st == null || it.status == st }
      .map { InsCounterChecklistDto.from(it) }
  }

  @Transactional
  fun createChecklistItem(
    hospitalId: UUID,
    req: InsCounterChecklistRequest,
  ): InsCounterChecklistDto {
    val documentName = req.documentName?.trim().orEmpty()
    require(documentName.isNotEmpty() && documentName.length <= 200) { "INSCOUNTER_DOCUMENT_NAME_INVALID" }
    val saved =
      checklistRepository.save(
        InsCounterChecklistItem(
          hospitalId = hospitalId,
          caseId = req.caseId,
          documentName = documentName,
          mandatory = req.mandatory ?: true,
          status = "PENDING",
        ),
      )
    return InsCounterChecklistDto.from(saved)
  }

  @Transactional
  fun updateChecklistStatus(
    id: UUID,
    hospitalId: UUID,
    req: InsCounterChecklistStatusRequest,
  ): InsCounterChecklistDto {
    val status =
      normalizeStatus(req.status, CHECKLIST_STATUSES, "INSCOUNTER_CHECKLIST_STATUS_INVALID")
        ?: throw IllegalArgumentException("INSCOUNTER_CHECKLIST_STATUS_REQUIRED")
    val entity =
      checklistRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INSCOUNTER_CHECKLIST_NOT_FOUND")
    entity.status = status
    if (status == "VERIFIED" || status == "REJECTED") {
      entity.verifiedBy = req.verifiedBy
      entity.verifiedAt = Instant.now()
    } else {
      entity.verifiedBy = null
      entity.verifiedAt = null
    }
    return InsCounterChecklistDto.from(checklistRepository.save(entity))
  }

  // --- Preauth -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun preauths(
    hospitalId: UUID,
    caseId: UUID?,
    status: String?,
  ): List<InsCounterPreauthDto> {
    val st = normalizeStatus(status, PREAUTH_STATUSES, "INSCOUNTER_PREAUTH_STATUS_INVALID")
    return preauthRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { caseId == null || it.caseId == caseId }
      .filter { st == null || it.status == st }
      .map { InsCounterPreauthDto.from(it) }
  }

  @Transactional
  fun createPreauth(
    hospitalId: UUID,
    req: InsCounterPreauthRequest,
  ): InsCounterPreauthDto {
    val requested = req.requestedAmountInr ?: throw IllegalArgumentException("INSCOUNTER_PREAUTH_AMOUNT_REQUIRED")
    require(requested >= BigDecimal.ZERO) { "INSCOUNTER_PREAUTH_AMOUNT_INVALID" }
    req.approvedAmountInr?.let { require(it >= BigDecimal.ZERO) { "INSCOUNTER_PREAUTH_APPROVED_AMOUNT_INVALID" } }
    val status = normalizeStatus(req.status, PREAUTH_STATUSES, "INSCOUNTER_PREAUTH_STATUS_INVALID") ?: "DRAFT"
    val now = Instant.now()
    val saved =
      preauthRepository.save(
        InsCounterPreauth(
          hospitalId = hospitalId,
          caseId = req.caseId,
          patientId = req.patientId,
          referenceNo =
            req.referenceNo
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          requestedAmountInr = requested,
          approvedAmountInr = req.approvedAmountInr,
          status = status,
          submittedAt = if (status != "DRAFT") now else null,
          decidedAt = if (status in setOf("APPROVED", "PARTIAL", "REJECTED")) now else null,
        ),
      )
    if (status == "APPROVED") publishPreauthApproved(saved)
    return InsCounterPreauthDto.from(saved)
  }

  @Transactional
  fun updatePreauthStatus(
    id: UUID,
    hospitalId: UUID,
    req: InsCounterPreauthStatusRequest,
  ): InsCounterPreauthDto {
    val status =
      normalizeStatus(req.status, PREAUTH_STATUSES, "INSCOUNTER_PREAUTH_STATUS_INVALID")
        ?: throw IllegalArgumentException("INSCOUNTER_PREAUTH_STATUS_REQUIRED")
    val entity =
      preauthRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INSCOUNTER_PREAUTH_NOT_FOUND")
    val wasApproved = entity.status == "APPROVED"
    req.approvedAmountInr?.let {
      require(it >= BigDecimal.ZERO) { "INSCOUNTER_PREAUTH_APPROVED_AMOUNT_INVALID" }
      entity.approvedAmountInr = it
    }
    val now = Instant.now()
    entity.status = status
    if (status != "DRAFT" && entity.submittedAt == null) entity.submittedAt = now
    if (status in setOf("APPROVED", "PARTIAL", "REJECTED")) entity.decidedAt = now
    val saved = preauthRepository.save(entity)
    if (status == "APPROVED" && !wasApproved) publishPreauthApproved(saved)
    return InsCounterPreauthDto.from(saved)
  }

  private fun publishPreauthApproved(preauth: InsCounterPreauth) {
    publish(
      eventType = "inscounter.preauth_approved",
      entityType = "preauth_workflow",
      entityId = preauth.id,
      hospitalId = preauth.hospitalId,
      payload =
        mapOf(
          "preauthId" to preauth.id,
          "caseId" to preauth.caseId,
          "patientId" to preauth.patientId,
          "referenceNo" to preauth.referenceNo,
          "requestedAmountInr" to preauth.requestedAmountInr,
          "approvedAmountInr" to preauth.approvedAmountInr,
          "status" to preauth.status,
        ),
    )
  }

  // --- Claims --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun claims(
    hospitalId: UUID,
    caseId: UUID?,
    status: String?,
  ): List<InsCounterClaimDto> {
    val st = normalizeStatus(status, CLAIM_STATUSES, "INSCOUNTER_CLAIM_STATUS_INVALID")
    return claimRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { caseId == null || it.caseId == caseId }
      .filter { st == null || it.status == st }
      .map { InsCounterClaimDto.from(it) }
  }

  @Transactional
  fun createClaim(
    hospitalId: UUID,
    req: InsCounterClaimRequest,
  ): InsCounterClaimDto {
    val claimed = req.claimedInr ?: throw IllegalArgumentException("INSCOUNTER_CLAIM_AMOUNT_REQUIRED")
    require(claimed >= BigDecimal.ZERO) { "INSCOUNTER_CLAIM_AMOUNT_INVALID" }
    req.settledInr?.let { require(it >= BigDecimal.ZERO) { "INSCOUNTER_CLAIM_SETTLED_AMOUNT_INVALID" } }
    val status = normalizeStatus(req.status, CLAIM_STATUSES, "INSCOUNTER_CLAIM_STATUS_INVALID") ?: "DRAFT"
    val now = Instant.now()
    val saved =
      claimRepository.save(
        InsCounterClaim(
          hospitalId = hospitalId,
          caseId = req.caseId,
          preauthId = req.preauthId,
          claimNo =
            req.claimNo
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          claimedInr = claimed,
          settledInr = req.settledInr,
          status = status,
          submittedAt = if (status != "DRAFT") now else null,
          settledAt = if (status == "SETTLED") now else null,
        ),
      )
    if (status == "SETTLED") publishClaimSettled(saved)
    return InsCounterClaimDto.from(saved)
  }

  @Transactional
  fun updateClaimStatus(
    id: UUID,
    hospitalId: UUID,
    req: InsCounterClaimStatusRequest,
  ): InsCounterClaimDto {
    val status =
      normalizeStatus(req.status, CLAIM_STATUSES, "INSCOUNTER_CLAIM_STATUS_INVALID")
        ?: throw IllegalArgumentException("INSCOUNTER_CLAIM_STATUS_REQUIRED")
    val entity =
      claimRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INSCOUNTER_CLAIM_NOT_FOUND")
    val wasSettled = entity.status == "SETTLED"
    req.settledInr?.let {
      require(it >= BigDecimal.ZERO) { "INSCOUNTER_CLAIM_SETTLED_AMOUNT_INVALID" }
      entity.settledInr = it
    }
    val now = Instant.now()
    entity.status = status
    if (status != "DRAFT" && entity.submittedAt == null) entity.submittedAt = now
    if (status == "SETTLED") entity.settledAt = now
    val saved = claimRepository.save(entity)
    if (status == "SETTLED" && !wasSettled) publishClaimSettled(saved)
    return InsCounterClaimDto.from(saved)
  }

  private fun publishClaimSettled(claim: InsCounterClaim) {
    publish(
      eventType = "inscounter.claim_settled",
      entityType = "claim_workflow",
      entityId = claim.id,
      hospitalId = claim.hospitalId,
      payload =
        mapOf(
          "claimId" to claim.id,
          "caseId" to claim.caseId,
          "preauthId" to claim.preauthId,
          "claimNo" to claim.claimNo,
          "claimedInr" to claim.claimedInr,
          "settledInr" to claim.settledInr,
          "status" to claim.status,
        ),
    )
  }

  // --- Denials -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun denials(
    hospitalId: UUID,
    claimId: UUID?,
    status: String?,
  ): List<InsCounterDenialDto> {
    val st = normalizeStatus(status, DENIAL_STATUSES, "INSCOUNTER_DENIAL_STATUS_INVALID")
    return denialRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { claimId == null || it.claimId == claimId }
      .filter { st == null || it.status == st }
      .map { InsCounterDenialDto.from(it) }
  }

  @Transactional
  fun createDenial(
    hospitalId: UUID,
    req: InsCounterDenialRequest,
  ): InsCounterDenialDto {
    val status = normalizeStatus(req.status, DENIAL_STATUSES, "INSCOUNTER_DENIAL_STATUS_INVALID") ?: "OPEN"
    val saved =
      denialRepository.save(
        InsCounterDenial(
          hospitalId = hospitalId,
          claimId = req.claimId,
          denialCode =
            req.denialCode
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          reason = req.reason?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    if (status == "OPEN") publishDenialOpened(saved)
    return InsCounterDenialDto.from(saved)
  }

  @Transactional
  fun updateDenialStatus(
    id: UUID,
    hospitalId: UUID,
    req: InsCounterDenialStatusRequest,
  ): InsCounterDenialDto {
    val status =
      normalizeStatus(req.status, DENIAL_STATUSES, "INSCOUNTER_DENIAL_STATUS_INVALID")
        ?: throw IllegalArgumentException("INSCOUNTER_DENIAL_STATUS_REQUIRED")
    val entity =
      denialRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INSCOUNTER_DENIAL_NOT_FOUND")
    val wasOpen = entity.status == "OPEN"
    entity.status = status
    req.appealNotes?.let { entity.appealNotes = it.trim().ifEmpty { null } }
    if (status == "RESOLVED" || status == "UPHELD") entity.resolvedAt = Instant.now()
    val saved = denialRepository.save(entity)
    if (status == "OPEN" && !wasOpen) publishDenialOpened(saved)
    return InsCounterDenialDto.from(saved)
  }

  private fun publishDenialOpened(denial: InsCounterDenial) {
    publish(
      eventType = "inscounter.denial_opened",
      entityType = "denial_query",
      entityId = denial.id,
      hospitalId = denial.hospitalId,
      payload =
        mapOf(
          "denialId" to denial.id,
          "claimId" to denial.claimId,
          "denialCode" to denial.denialCode,
          "reason" to denial.reason,
          "status" to denial.status,
        ),
    )
  }

  // --- Settlements ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun settlements(
    hospitalId: UUID,
    claimId: UUID?,
    status: String?,
  ): List<InsCounterSettlementDto> {
    val st = normalizeStatus(status, SETTLEMENT_STATUSES, "INSCOUNTER_SETTLEMENT_STATUS_INVALID")
    return settlementRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { claimId == null || it.claimId == claimId }
      .filter { st == null || it.status == st }
      .map { InsCounterSettlementDto.from(it) }
  }

  @Transactional
  fun createSettlement(
    hospitalId: UUID,
    req: InsCounterSettlementRequest,
  ): InsCounterSettlementDto {
    val settled = req.settledInr ?: throw IllegalArgumentException("INSCOUNTER_SETTLEMENT_AMOUNT_REQUIRED")
    require(settled >= BigDecimal.ZERO) { "INSCOUNTER_SETTLEMENT_AMOUNT_INVALID" }
    val tds = req.tdsInr ?: BigDecimal.ZERO
    require(tds >= BigDecimal.ZERO) { "INSCOUNTER_SETTLEMENT_TDS_INVALID" }
    val status = normalizeStatus(req.status, SETTLEMENT_STATUSES, "INSCOUNTER_SETTLEMENT_STATUS_INVALID") ?: "PENDING"
    val saved =
      settlementRepository.save(
        InsCounterSettlement(
          hospitalId = hospitalId,
          claimId = req.claimId,
          settlementRef =
            req.settlementRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          settledInr = settled,
          tdsInr = tds,
          status = status,
          reconciledAt = if (status == "SETTLED") Instant.now() else null,
        ),
      )
    return InsCounterSettlementDto.from(saved)
  }

  @Transactional
  fun updateSettlementStatus(
    id: UUID,
    hospitalId: UUID,
    req: InsCounterSettlementStatusRequest,
  ): InsCounterSettlementDto {
    val status =
      normalizeStatus(req.status, SETTLEMENT_STATUSES, "INSCOUNTER_SETTLEMENT_STATUS_INVALID")
        ?: throw IllegalArgumentException("INSCOUNTER_SETTLEMENT_STATUS_REQUIRED")
    val entity =
      settlementRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INSCOUNTER_SETTLEMENT_NOT_FOUND")
    req.tdsInr?.let {
      require(it >= BigDecimal.ZERO) { "INSCOUNTER_SETTLEMENT_TDS_INVALID" }
      entity.tdsInr = it
    }
    entity.status = status
    if (status == "SETTLED") entity.reconciledAt = Instant.now()
    return InsCounterSettlementDto.from(settlementRepository.save(entity))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val cases = caseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val checklists = checklistRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val preauths = preauthRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val claims = claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val denials = denialRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val settlements = settlementRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "openCases" to cases.count { it.status == "OPEN" || it.status == "SUBMITTED" },
      "pendingChecklists" to checklists.count { it.status == "PENDING" },
      "pendingPreauths" to preauths.count { it.status == "DRAFT" || it.status == "SUBMITTED" },
      "openClaims" to claims.count { it.status in setOf("SUBMITTED", "QUERY", "APPROVED") },
      "openDenials" to denials.count { it.status == "OPEN" || it.status == "APPEALED" },
      "pendingSettlements" to settlements.count { it.status == "PENDING" || it.status == "PARTIAL" },
      "estimatedAmountInr" to cases.filter { it.status != "CLOSED" }.fold(BigDecimal.ZERO) { acc, c -> acc + c.estimatedAmountInr },
    )
  }

  private fun normalizeStatus(
    raw: String?,
    allowed: Set<String>,
    code: String,
  ): String? {
    val value = raw?.trim()?.uppercase()?.ifEmpty { null } ?: return null
    require(value in allowed) { code }
    return value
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
        source = "inscounter",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
