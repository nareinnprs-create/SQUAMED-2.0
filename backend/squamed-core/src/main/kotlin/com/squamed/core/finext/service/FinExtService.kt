package com.squamed.core.finext.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.finext.api.FinExtBankLineDto
import com.squamed.core.finext.api.FinExtBankLineRequest
import com.squamed.core.finext.api.FinExtBankLineStatusRequest
import com.squamed.core.finext.api.FinExtBudgetVarianceDto
import com.squamed.core.finext.api.FinExtBudgetVarianceRequest
import com.squamed.core.finext.api.FinExtBudgetVarianceStatusRequest
import com.squamed.core.finext.api.FinExtCostCenterDto
import com.squamed.core.finext.api.FinExtCostCenterRequest
import com.squamed.core.finext.api.FinExtCostCenterStatusRequest
import com.squamed.core.finext.api.FinExtDepreciationDto
import com.squamed.core.finext.api.FinExtDepreciationRequest
import com.squamed.core.finext.api.FinExtDepreciationStatusRequest
import com.squamed.core.finext.api.FinExtGlLineDto
import com.squamed.core.finext.api.FinExtGlLineRequest
import com.squamed.core.finext.api.FinExtGlLineStatusRequest
import com.squamed.core.finext.api.FinExtMisPackDto
import com.squamed.core.finext.api.FinExtMisPackRequest
import com.squamed.core.finext.api.FinExtMisPackStatusRequest
import com.squamed.core.finext.api.FinExtTaxFilingDto
import com.squamed.core.finext.api.FinExtTaxFilingRequest
import com.squamed.core.finext.api.FinExtTaxFilingStatusRequest
import com.squamed.core.finext.api.FinExtTdsReturnDto
import com.squamed.core.finext.api.FinExtTdsReturnRequest
import com.squamed.core.finext.api.FinExtTdsReturnStatusRequest
import com.squamed.core.finext.domain.FinExtBankStatementLine
import com.squamed.core.finext.domain.FinExtBudgetVariance
import com.squamed.core.finext.domain.FinExtCostCenter
import com.squamed.core.finext.domain.FinExtDepreciationEntry
import com.squamed.core.finext.domain.FinExtGlLine
import com.squamed.core.finext.domain.FinExtMisPack
import com.squamed.core.finext.domain.FinExtTaxFiling
import com.squamed.core.finext.domain.FinExtTdsReturn
import com.squamed.core.finext.repository.FinExtBankStatementLineRepository
import com.squamed.core.finext.repository.FinExtBudgetVarianceRepository
import com.squamed.core.finext.repository.FinExtCostCenterRepository
import com.squamed.core.finext.repository.FinExtDepreciationEntryRepository
import com.squamed.core.finext.repository.FinExtGlLineRepository
import com.squamed.core.finext.repository.FinExtMisPackRepository
import com.squamed.core.finext.repository.FinExtTaxFilingRepository
import com.squamed.core.finext.repository.FinExtTdsReturnRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class FinExtService(
  private val glLineRepository: FinExtGlLineRepository,
  private val costCenterRepository: FinExtCostCenterRepository,
  private val budgetVarianceRepository: FinExtBudgetVarianceRepository,
  private val depreciationRepository: FinExtDepreciationEntryRepository,
  private val bankLineRepository: FinExtBankStatementLineRepository,
  private val taxFilingRepository: FinExtTaxFilingRepository,
  private val tdsReturnRepository: FinExtTdsReturnRepository,
  private val misPackRepository: FinExtMisPackRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val GL_LINE_STATUSES = setOf("POSTED", "REVERSED")
    val COST_CENTER_STATUSES = setOf("ACTIVE", "INACTIVE")
    val BUDGET_VARIANCE_STATUSES = setOf("OPEN", "REVIEWED", "ACCEPTED")
    val DEPRECIATION_STATUSES = setOf("DRAFT", "POSTED")
    val BANK_LINE_STATUSES = setOf("UNMATCHED", "MATCHED")
    val TAX_FILING_TYPES = setOf("GST", "TDS", "TCS")
    val TAX_FILING_STATUSES = setOf("PENDING", "FILED", "FAILED")
    val TDS_RETURN_STATUSES = setOf("PENDING", "FILED", "REVISED")
    val MIS_PACK_STATUSES = setOf("DRAFT", "PUBLISHED")
  }

  // --- GL lines ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun glLines(
    hospitalId: UUID,
    status: String?,
    accountCode: String?,
  ): List<FinExtGlLineDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in GL_LINE_STATUSES) { "FINEXT_GL_STATUS_INVALID" }
    val code = accountCode?.trim()?.ifEmpty { null }
    return glLineRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { code == null || it.accountCode == code }
      .map { FinExtGlLineDto.from(it) }
  }

  @Transactional
  fun createGlLine(
    hospitalId: UUID,
    req: FinExtGlLineRequest,
    actorId: UUID? = null,
  ): FinExtGlLineDto {
    val accountCode = req.accountCode?.trim().orEmpty()
    require(accountCode.isNotEmpty() && accountCode.length <= 40) { "FINEXT_GL_ACCOUNT_INVALID" }
    val debit = req.debitInr ?: BigDecimal.ZERO
    val credit = req.creditInr ?: BigDecimal.ZERO
    require(debit >= BigDecimal.ZERO && credit >= BigDecimal.ZERO) { "FINEXT_GL_AMOUNT_INVALID" }
    require(debit > BigDecimal.ZERO || credit > BigDecimal.ZERO) { "FINEXT_GL_AMOUNT_REQUIRED" }
    val now = Instant.now()
    val saved =
      glLineRepository.save(
        FinExtGlLine(
          hospitalId = hospitalId,
          journalId = req.journalId,
          accountCode = accountCode,
          debitInr = debit,
          creditInr = credit,
          narration = req.narration?.trim()?.ifEmpty { null },
          status = "POSTED",
          postedAt = now,
        ),
      )
    publishGlPosted(saved)
    return FinExtGlLineDto.from(saved)
  }

  @Transactional
  fun updateGlLineStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinExtGlLineStatusRequest,
  ): FinExtGlLineDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in GL_LINE_STATUSES) { "FINEXT_GL_STATUS_INVALID" }
    val line =
      glLineRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FINEXT_GL_NOT_FOUND")
    val wasPosted = line.status == "POSTED"
    line.status = status
    if (status == "POSTED" && line.postedAt == null) line.postedAt = Instant.now()
    val saved = glLineRepository.save(line)
    if (status == "POSTED" && !wasPosted) publishGlPosted(saved)
    return FinExtGlLineDto.from(saved)
  }

  private fun publishGlPosted(line: FinExtGlLine) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "finext.gl_posted",
        occurredAt = Instant.now(),
        source = "finext",
        entityType = "gl_line",
        entityId = line.id,
        hospitalId = line.hospitalId,
        payload =
          mapOf(
            "glLineId" to line.id,
            "journalId" to line.journalId,
            "accountCode" to line.accountCode,
            "debitInr" to line.debitInr,
            "creditInr" to line.creditInr,
            "status" to line.status,
            "location" to "FINANCE_EXT",
          ),
      ),
    )
  }

  // --- Cost centers --------------------------------------------------------
  @Transactional(readOnly = true)
  fun costCenters(
    hospitalId: UUID,
    status: String?,
  ): List<FinExtCostCenterDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in COST_CENTER_STATUSES) { "FINEXT_COST_CENTER_STATUS_INVALID" }
    return costCenterRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FinExtCostCenterDto.from(it) }
  }

  @Transactional
  fun createCostCenter(
    hospitalId: UUID,
    req: FinExtCostCenterRequest,
  ): FinExtCostCenterDto {
    val code = req.costCenterCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "FINEXT_COST_CENTER_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "FINEXT_COST_CENTER_NAME_INVALID" }
    val saved =
      costCenterRepository.save(
        FinExtCostCenter(
          hospitalId = hospitalId,
          costCenterCode = code,
          name = name,
          department =
            req.department
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "ACTIVE",
        ),
      )
    return FinExtCostCenterDto.from(saved)
  }

  @Transactional
  fun updateCostCenterStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinExtCostCenterStatusRequest,
  ): FinExtCostCenterDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in COST_CENTER_STATUSES) { "FINEXT_COST_CENTER_STATUS_INVALID" }
    val center =
      costCenterRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FINEXT_COST_CENTER_NOT_FOUND")
    center.status = status
    return FinExtCostCenterDto.from(costCenterRepository.save(center))
  }

  // --- Budget variance -----------------------------------------------------
  @Transactional(readOnly = true)
  fun budgetVariances(
    hospitalId: UUID,
    status: String?,
    period: String?,
  ): List<FinExtBudgetVarianceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BUDGET_VARIANCE_STATUSES) { "FINEXT_VARIANCE_STATUS_INVALID" }
    val per = period?.trim()?.ifEmpty { null }
    return budgetVarianceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { per == null || it.period == per }
      .map { FinExtBudgetVarianceDto.from(it) }
  }

  @Transactional
  fun createBudgetVariance(
    hospitalId: UUID,
    req: FinExtBudgetVarianceRequest,
  ): FinExtBudgetVarianceDto {
    val code = req.costCenterCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "FINEXT_VARIANCE_COST_CENTER_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 20) { "FINEXT_VARIANCE_PERIOD_INVALID" }
    val budget = req.budgetInr ?: throw IllegalArgumentException("FINEXT_VARIANCE_BUDGET_REQUIRED")
    val actual = req.actualInr ?: BigDecimal.ZERO
    require(budget >= BigDecimal.ZERO && actual >= BigDecimal.ZERO) { "FINEXT_VARIANCE_AMOUNT_INVALID" }
    val saved =
      budgetVarianceRepository.save(
        FinExtBudgetVariance(
          hospitalId = hospitalId,
          costCenterCode = code,
          period = period,
          budgetInr = budget,
          actualInr = actual,
          varianceInr = budget.subtract(actual),
          status = "OPEN",
        ),
      )
    return FinExtBudgetVarianceDto.from(saved)
  }

  @Transactional
  fun updateBudgetVarianceStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinExtBudgetVarianceStatusRequest,
    actorId: UUID? = null,
  ): FinExtBudgetVarianceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BUDGET_VARIANCE_STATUSES) { "FINEXT_VARIANCE_STATUS_INVALID" }
    val variance =
      budgetVarianceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FINEXT_VARIANCE_NOT_FOUND")
    variance.status = status
    if (status == "OPEN") {
      variance.reviewedBy = null
      variance.reviewedAt = null
    } else {
      variance.reviewedBy = actorId
      variance.reviewedAt = variance.reviewedAt ?: Instant.now()
    }
    return FinExtBudgetVarianceDto.from(budgetVarianceRepository.save(variance))
  }

  // --- Depreciation --------------------------------------------------------
  @Transactional(readOnly = true)
  fun depreciation(
    hospitalId: UUID,
    status: String?,
    period: String?,
  ): List<FinExtDepreciationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DEPRECIATION_STATUSES) { "FINEXT_DEPRECIATION_STATUS_INVALID" }
    val per = period?.trim()?.ifEmpty { null }
    return depreciationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { per == null || it.period == per }
      .map { FinExtDepreciationDto.from(it) }
  }

  @Transactional
  fun createDepreciation(
    hospitalId: UUID,
    req: FinExtDepreciationRequest,
  ): FinExtDepreciationDto {
    val assetCode = req.assetCode?.trim().orEmpty()
    require(assetCode.isNotEmpty() && assetCode.length <= 60) { "FINEXT_DEPRECIATION_ASSET_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 20) { "FINEXT_DEPRECIATION_PERIOD_INVALID" }
    val opening = req.openingInr ?: throw IllegalArgumentException("FINEXT_DEPRECIATION_OPENING_REQUIRED")
    val dep = req.depreciationInr ?: throw IllegalArgumentException("FINEXT_DEPRECIATION_AMOUNT_REQUIRED")
    require(opening >= BigDecimal.ZERO && dep >= BigDecimal.ZERO) { "FINEXT_DEPRECIATION_AMOUNT_INVALID" }
    val closing = req.closingInr ?: opening.subtract(dep)
    require(closing >= BigDecimal.ZERO) { "FINEXT_DEPRECIATION_CLOSING_INVALID" }
    val saved =
      depreciationRepository.save(
        FinExtDepreciationEntry(
          hospitalId = hospitalId,
          assetCode = assetCode,
          period = period,
          openingInr = opening,
          depreciationInr = dep,
          closingInr = closing,
          status = "DRAFT",
        ),
      )
    return FinExtDepreciationDto.from(saved)
  }

  @Transactional
  fun updateDepreciationStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinExtDepreciationStatusRequest,
    actorId: UUID? = null,
  ): FinExtDepreciationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DEPRECIATION_STATUSES) { "FINEXT_DEPRECIATION_STATUS_INVALID" }
    val entry =
      depreciationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FINEXT_DEPRECIATION_NOT_FOUND")
    entry.status = status
    if (status == "POSTED") {
      entry.postedBy = actorId
      entry.postedAt = entry.postedAt ?: Instant.now()
    } else {
      entry.postedBy = null
      entry.postedAt = null
    }
    return FinExtDepreciationDto.from(depreciationRepository.save(entry))
  }

  // --- Bank statement lines ------------------------------------------------
  @Transactional(readOnly = true)
  fun bankLines(
    hospitalId: UUID,
    status: String?,
  ): List<FinExtBankLineDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BANK_LINE_STATUSES) { "FINEXT_BANK_LINE_STATUS_INVALID" }
    return bankLineRepository
      .findByHospitalIdOrderByTxnDateDesc(hospitalId)
      .filter { st == null || it.matchStatus == st }
      .map { FinExtBankLineDto.from(it) }
  }

  @Transactional
  fun createBankLine(
    hospitalId: UUID,
    req: FinExtBankLineRequest,
  ): FinExtBankLineDto {
    val bankAccount = req.bankAccount?.trim().orEmpty()
    require(bankAccount.isNotEmpty() && bankAccount.length <= 120) { "FINEXT_BANK_ACCOUNT_INVALID" }
    val txnDate = req.txnDate ?: throw IllegalArgumentException("FINEXT_BANK_DATE_REQUIRED")
    val amount = req.amountInr ?: throw IllegalArgumentException("FINEXT_BANK_AMOUNT_REQUIRED")
    val saved =
      bankLineRepository.save(
        FinExtBankStatementLine(
          hospitalId = hospitalId,
          bankAccount = bankAccount,
          txnDate = txnDate,
          amountInr = amount,
          referenceRef =
            req.referenceRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          matchStatus = "UNMATCHED",
        ),
      )
    return FinExtBankLineDto.from(saved)
  }

  @Transactional
  fun updateBankLineStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinExtBankLineStatusRequest,
    actorId: UUID? = null,
  ): FinExtBankLineDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BANK_LINE_STATUSES) { "FINEXT_BANK_LINE_STATUS_INVALID" }
    val line =
      bankLineRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FINEXT_BANK_LINE_NOT_FOUND")
    line.matchStatus = status
    if (status == "MATCHED") {
      line.matchedBy = actorId
      line.matchedAt = line.matchedAt ?: Instant.now()
    } else {
      line.matchedBy = null
      line.matchedAt = null
    }
    return FinExtBankLineDto.from(bankLineRepository.save(line))
  }

  // --- Tax filings ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun taxFilings(
    hospitalId: UUID,
    status: String?,
    filingType: String?,
  ): List<FinExtTaxFilingDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TAX_FILING_STATUSES) { "FINEXT_TAX_STATUS_INVALID" }
    val type = filingType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in TAX_FILING_TYPES) { "FINEXT_TAX_TYPE_INVALID" }
    return taxFilingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.filingType == type }
      .map { FinExtTaxFilingDto.from(it) }
  }

  @Transactional
  fun createTaxFiling(
    hospitalId: UUID,
    req: FinExtTaxFilingRequest,
  ): FinExtTaxFilingDto {
    val type =
      req.filingType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in TAX_FILING_TYPES) { "FINEXT_TAX_TYPE_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 20) { "FINEXT_TAX_PERIOD_INVALID" }
    val tax = req.taxInr ?: throw IllegalArgumentException("FINEXT_TAX_AMOUNT_REQUIRED")
    require(tax >= BigDecimal.ZERO) { "FINEXT_TAX_AMOUNT_INVALID" }
    val saved =
      taxFilingRepository.save(
        FinExtTaxFiling(
          hospitalId = hospitalId,
          filingType = type,
          period = period,
          taxInr = tax,
          status = "PENDING",
        ),
      )
    return FinExtTaxFilingDto.from(saved)
  }

  @Transactional
  fun updateTaxFilingStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinExtTaxFilingStatusRequest,
  ): FinExtTaxFilingDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TAX_FILING_STATUSES) { "FINEXT_TAX_STATUS_INVALID" }
    val filing =
      taxFilingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FINEXT_TAX_NOT_FOUND")
    val wasFiled = filing.status == "FILED"
    filing.status = status
    req.referenceNo?.let { filing.referenceNo = it.trim().take(120).ifEmpty { null } }
    if (status == "FILED") {
      filing.filedAt = filing.filedAt ?: Instant.now()
    } else if (status == "PENDING") {
      filing.filedAt = null
    }
    val saved = taxFilingRepository.save(filing)
    if (status == "FILED" && !wasFiled) publishTaxFiled(saved)
    return FinExtTaxFilingDto.from(saved)
  }

  private fun publishTaxFiled(filing: FinExtTaxFiling) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "finext.tax_filed",
        occurredAt = Instant.now(),
        source = "finext",
        entityType = "tax_filing",
        entityId = filing.id,
        hospitalId = filing.hospitalId,
        payload =
          mapOf(
            "taxFilingId" to filing.id,
            "filingType" to filing.filingType,
            "period" to filing.period,
            "taxInr" to filing.taxInr,
            "referenceNo" to filing.referenceNo,
            "status" to filing.status,
            "location" to "FINANCE_EXT",
          ),
      ),
    )
  }

  // --- TDS returns ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun tdsReturns(
    hospitalId: UUID,
    status: String?,
  ): List<FinExtTdsReturnDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TDS_RETURN_STATUSES) { "FINEXT_TDS_STATUS_INVALID" }
    return tdsReturnRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FinExtTdsReturnDto.from(it) }
  }

  @Transactional
  fun createTdsReturn(
    hospitalId: UUID,
    req: FinExtTdsReturnRequest,
  ): FinExtTdsReturnDto {
    val quarter = req.quarter?.trim().orEmpty()
    require(quarter.isNotEmpty() && quarter.length <= 20) { "FINEXT_TDS_QUARTER_INVALID" }
    val count = req.deducteeCount ?: 0
    require(count >= 0) { "FINEXT_TDS_COUNT_INVALID" }
    val tds = req.tdsInr ?: throw IllegalArgumentException("FINEXT_TDS_AMOUNT_REQUIRED")
    require(tds >= BigDecimal.ZERO) { "FINEXT_TDS_AMOUNT_INVALID" }
    val saved =
      tdsReturnRepository.save(
        FinExtTdsReturn(
          hospitalId = hospitalId,
          quarter = quarter,
          deducteeCount = count,
          tdsInr = tds,
          status = "PENDING",
        ),
      )
    return FinExtTdsReturnDto.from(saved)
  }

  @Transactional
  fun updateTdsReturnStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinExtTdsReturnStatusRequest,
  ): FinExtTdsReturnDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TDS_RETURN_STATUSES) { "FINEXT_TDS_STATUS_INVALID" }
    val ret =
      tdsReturnRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FINEXT_TDS_NOT_FOUND")
    ret.status = status
    if (status == "FILED") {
      ret.filedAt = ret.filedAt ?: Instant.now()
    } else if (status == "PENDING") {
      ret.filedAt = null
    }
    return FinExtTdsReturnDto.from(tdsReturnRepository.save(ret))
  }

  // --- MIS packs -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun misPacks(
    hospitalId: UUID,
    status: String?,
    period: String?,
  ): List<FinExtMisPackDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MIS_PACK_STATUSES) { "FINEXT_MIS_STATUS_INVALID" }
    val per = period?.trim()?.ifEmpty { null }
    return misPackRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { per == null || it.period == per }
      .map { FinExtMisPackDto.from(it) }
  }

  @Transactional
  fun createMisPack(
    hospitalId: UUID,
    req: FinExtMisPackRequest,
  ): FinExtMisPackDto {
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 20) { "FINEXT_MIS_PERIOD_INVALID" }
    val saved =
      misPackRepository.save(
        FinExtMisPack(
          hospitalId = hospitalId,
          period = period,
          packJson = req.packJson?.trim()?.ifEmpty { null },
          status = "DRAFT",
        ),
      )
    return FinExtMisPackDto.from(saved)
  }

  @Transactional
  fun updateMisPackStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinExtMisPackStatusRequest,
    actorId: UUID? = null,
  ): FinExtMisPackDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in MIS_PACK_STATUSES) { "FINEXT_MIS_STATUS_INVALID" }
    val pack =
      misPackRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FINEXT_MIS_NOT_FOUND")
    val wasPublished = pack.status == "PUBLISHED"
    pack.status = status
    req.packJson?.let { pack.packJson = it.trim().ifEmpty { null } }
    if (status == "PUBLISHED") {
      pack.publishedBy = actorId
      pack.publishedAt = pack.publishedAt ?: Instant.now()
    } else {
      pack.publishedBy = null
      pack.publishedAt = null
    }
    val saved = misPackRepository.save(pack)
    if (status == "PUBLISHED" && !wasPublished) publishMisPublished(saved)
    return FinExtMisPackDto.from(saved)
  }

  private fun publishMisPublished(pack: FinExtMisPack) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "finext.mis_published",
        occurredAt = Instant.now(),
        source = "finext",
        entityType = "mis_pack",
        entityId = pack.id,
        hospitalId = pack.hospitalId,
        payload =
          mapOf(
            "misPackId" to pack.id,
            "period" to pack.period,
            "status" to pack.status,
            "location" to "FINANCE_EXT",
          ),
      ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val glLines = glLineRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val costCenters = costCenterRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val variances = budgetVarianceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val depreciation = depreciationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val bankLines = bankLineRepository.findByHospitalIdOrderByTxnDateDesc(hospitalId)
    val taxFilings = taxFilingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val tdsReturns = tdsReturnRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val misPacks = misPackRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "postedGlLines" to glLines.count { it.status == "POSTED" },
      "activeCostCenters" to costCenters.count { it.status == "ACTIVE" },
      "openBudgetVariances" to variances.count { it.status == "OPEN" },
      "draftDepreciation" to depreciation.count { it.status == "DRAFT" },
      "unmatchedBankLines" to bankLines.count { it.matchStatus == "UNMATCHED" },
      "pendingTaxFilings" to taxFilings.count { it.status == "PENDING" },
      "pendingTdsReturns" to tdsReturns.count { it.status == "PENDING" },
      "publishedMisPacks" to misPacks.count { it.status == "PUBLISHED" },
    )
  }
}
