package com.squamed.core.findepth.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.findepth.api.FinDepthApInvoiceDto
import com.squamed.core.findepth.api.FinDepthApInvoiceRequest
import com.squamed.core.findepth.api.FinDepthApInvoiceStatusRequest
import com.squamed.core.findepth.api.FinDepthArInvoiceDto
import com.squamed.core.findepth.api.FinDepthArInvoiceRequest
import com.squamed.core.findepth.api.FinDepthArInvoiceStatusRequest
import com.squamed.core.findepth.api.FinDepthBankReconDto
import com.squamed.core.findepth.api.FinDepthBankReconRequest
import com.squamed.core.findepth.api.FinDepthBankReconStatusRequest
import com.squamed.core.findepth.api.FinDepthBudgetLineDto
import com.squamed.core.findepth.api.FinDepthBudgetLineRequest
import com.squamed.core.findepth.api.FinDepthBudgetLineStatusRequest
import com.squamed.core.findepth.api.FinDepthFixedAssetDto
import com.squamed.core.findepth.api.FinDepthFixedAssetRequest
import com.squamed.core.findepth.api.FinDepthFixedAssetStatusRequest
import com.squamed.core.findepth.api.FinDepthGlAccountDto
import com.squamed.core.findepth.api.FinDepthGlAccountRequest
import com.squamed.core.findepth.api.FinDepthGlAccountStatusRequest
import com.squamed.core.findepth.api.FinDepthGlJournalDto
import com.squamed.core.findepth.api.FinDepthGlJournalRequest
import com.squamed.core.findepth.api.FinDepthGlJournalStatusRequest
import com.squamed.core.findepth.api.FinDepthMisReportDto
import com.squamed.core.findepth.api.FinDepthMisReportRequest
import com.squamed.core.findepth.api.FinDepthMisReportStatusRequest
import com.squamed.core.findepth.api.FinDepthPeriodCloseDto
import com.squamed.core.findepth.api.FinDepthPeriodCloseRequest
import com.squamed.core.findepth.api.FinDepthPeriodCloseStatusRequest
import com.squamed.core.findepth.domain.FinDepthApInvoice
import com.squamed.core.findepth.domain.FinDepthArInvoice
import com.squamed.core.findepth.domain.FinDepthBankReconciliation
import com.squamed.core.findepth.domain.FinDepthBudgetLine
import com.squamed.core.findepth.domain.FinDepthFixedAsset
import com.squamed.core.findepth.domain.FinDepthGlAccount
import com.squamed.core.findepth.domain.FinDepthGlJournal
import com.squamed.core.findepth.domain.FinDepthMisReport
import com.squamed.core.findepth.domain.FinDepthPeriodClose
import com.squamed.core.findepth.repository.FinDepthApInvoiceRepository
import com.squamed.core.findepth.repository.FinDepthArInvoiceRepository
import com.squamed.core.findepth.repository.FinDepthBankReconciliationRepository
import com.squamed.core.findepth.repository.FinDepthBudgetLineRepository
import com.squamed.core.findepth.repository.FinDepthFixedAssetRepository
import com.squamed.core.findepth.repository.FinDepthGlAccountRepository
import com.squamed.core.findepth.repository.FinDepthGlJournalRepository
import com.squamed.core.findepth.repository.FinDepthMisReportRepository
import com.squamed.core.findepth.repository.FinDepthPeriodCloseRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class FinDepthService(
  private val glAccountRepository: FinDepthGlAccountRepository,
  private val glJournalRepository: FinDepthGlJournalRepository,
  private val apInvoiceRepository: FinDepthApInvoiceRepository,
  private val arInvoiceRepository: FinDepthArInvoiceRepository,
  private val budgetLineRepository: FinDepthBudgetLineRepository,
  private val fixedAssetRepository: FinDepthFixedAssetRepository,
  private val bankReconRepository: FinDepthBankReconciliationRepository,
  private val periodCloseRepository: FinDepthPeriodCloseRepository,
  private val misReportRepository: FinDepthMisReportRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ACCOUNT_TYPES = setOf("ASSET", "LIABILITY", "INCOME", "EXPENSE", "EQUITY")
    val ACCOUNT_STATUSES = setOf("ACTIVE", "INACTIVE")
    val JOURNAL_STATUSES = setOf("DRAFT", "POSTED", "REVERSED")
    val AP_STATUSES = setOf("OPEN", "PAID", "DISPUTED")
    val AR_STATUSES = setOf("OPEN", "RECEIVED", "WRITTEN_OFF")
    val BUDGET_STATUSES = setOf("ACTIVE", "CLOSED")
    val ASSET_STATUSES = setOf("ACTIVE", "DISPOSED", "IMPAIRED")
    val BANK_RECON_STATUSES = setOf("OPEN", "RECONCILED", "VARIANCE")
    val PERIOD_STATUSES = setOf("OPEN", "CLOSED")
    val MIS_STATUSES = setOf("DRAFT", "PUBLISHED")
  }

  // --- GL accounts ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun glAccounts(
    hospitalId: UUID,
    status: String?,
  ): List<FinDepthGlAccountDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ACCOUNT_STATUSES) { "FINDEPTH_GL_ACCOUNT_STATUS_INVALID" }
    return glAccountRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FinDepthGlAccountDto.from(it) }
  }

  @Transactional
  fun createGlAccount(
    hospitalId: UUID,
    req: FinDepthGlAccountRequest,
  ): FinDepthGlAccountDto {
    val code = req.accountCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 40) { "FINDEPTH_GL_ACCOUNT_CODE_INVALID" }
    val name = req.accountName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "FINDEPTH_GL_ACCOUNT_NAME_INVALID" }
    val type =
      req.accountType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in ACCOUNT_TYPES) { "FINDEPTH_GL_ACCOUNT_TYPE_INVALID" }
    val saved = glAccountRepository.save(FinDepthGlAccount(hospitalId = hospitalId, accountCode = code, accountName = name, accountType = type))
    return FinDepthGlAccountDto.from(saved)
  }

  @Transactional
  fun updateGlAccountStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinDepthGlAccountStatusRequest,
  ): FinDepthGlAccountDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ACCOUNT_STATUSES) { "FINDEPTH_GL_ACCOUNT_STATUS_INVALID" }
    val account = glAccountRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FINDEPTH_GL_ACCOUNT_NOT_FOUND")
    account.status = status
    return FinDepthGlAccountDto.from(glAccountRepository.save(account))
  }

  // --- Journals ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun journals(
    hospitalId: UUID,
    status: String?,
  ): List<FinDepthGlJournalDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in JOURNAL_STATUSES) { "FINDEPTH_JOURNAL_STATUS_INVALID" }
    return glJournalRepository
      .findByHospitalIdOrderByJournalDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FinDepthGlJournalDto.from(it) }
  }

  @Transactional
  fun createJournal(
    hospitalId: UUID,
    req: FinDepthGlJournalRequest,
  ): FinDepthGlJournalDto {
    val no = req.journalNo?.trim().orEmpty()
    require(no.isNotEmpty() && no.length <= 60) { "FINDEPTH_JOURNAL_NO_INVALID" }
    val date = req.journalDate ?: throw IllegalArgumentException("FINDEPTH_JOURNAL_DATE_REQUIRED")
    val debit = req.totalDebitInr ?: throw IllegalArgumentException("FINDEPTH_JOURNAL_DEBIT_REQUIRED")
    val credit = req.totalCreditInr ?: throw IllegalArgumentException("FINDEPTH_JOURNAL_CREDIT_REQUIRED")
    require(debit >= BigDecimal.ZERO && credit >= BigDecimal.ZERO) { "FINDEPTH_JOURNAL_AMOUNT_INVALID" }
    val saved =
      glJournalRepository.save(
        FinDepthGlJournal(
          hospitalId = hospitalId,
          journalNo = no,
          journalDate = date,
          narration = req.narration?.trim()?.ifEmpty { null },
          totalDebitInr = debit,
          totalCreditInr = credit,
        ),
      )
    return FinDepthGlJournalDto.from(saved)
  }

  @Transactional
  fun updateJournalStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinDepthGlJournalStatusRequest,
  ): FinDepthGlJournalDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in JOURNAL_STATUSES) { "FINDEPTH_JOURNAL_STATUS_INVALID" }
    val journal = glJournalRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FINDEPTH_JOURNAL_NOT_FOUND")
    if (status == "POSTED") {
      val postedBy = req.postedBy ?: throw IllegalArgumentException("FINDEPTH_JOURNAL_POSTED_BY_REQUIRED")
      journal.postedBy = postedBy
      journal.postedAt = Instant.now()
    }
    val wasPosted = journal.status == "POSTED"
    journal.status = status
    val saved = glJournalRepository.save(journal)
    if (status == "POSTED" && !wasPosted) {
      publish(
        eventType = "findepth.journal_posted",
        entityType = "gl_journal",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "journalId" to saved.id,
            "journalNo" to saved.journalNo,
            "journalDate" to saved.journalDate.toString(),
            "totalDebitInr" to saved.totalDebitInr,
            "totalCreditInr" to saved.totalCreditInr,
            "postedBy" to saved.postedBy,
            "status" to saved.status,
          ),
      )
    }
    return FinDepthGlJournalDto.from(saved)
  }

  // --- AP invoices ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun apInvoices(
    hospitalId: UUID,
    status: String?,
  ): List<FinDepthApInvoiceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in AP_STATUSES) { "FINDEPTH_AP_STATUS_INVALID" }
    return apInvoiceRepository
      .findByHospitalIdOrderByInvoiceDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FinDepthApInvoiceDto.from(it) }
  }

  @Transactional
  fun createApInvoice(
    hospitalId: UUID,
    req: FinDepthApInvoiceRequest,
  ): FinDepthApInvoiceDto {
    val vendor = req.vendorName?.trim().orEmpty()
    require(vendor.isNotEmpty() && vendor.length <= 160) { "FINDEPTH_AP_VENDOR_INVALID" }
    val no = req.invoiceNo?.trim().orEmpty()
    require(no.isNotEmpty() && no.length <= 60) { "FINDEPTH_AP_INVOICE_NO_INVALID" }
    val date = req.invoiceDate ?: throw IllegalArgumentException("FINDEPTH_AP_INVOICE_DATE_REQUIRED")
    val amount = req.amountInr ?: throw IllegalArgumentException("FINDEPTH_AP_AMOUNT_REQUIRED")
    require(amount >= BigDecimal.ZERO) { "FINDEPTH_AP_AMOUNT_INVALID" }
    val gst = req.gstInr ?: BigDecimal.ZERO
    require(gst >= BigDecimal.ZERO) { "FINDEPTH_AP_GST_INVALID" }
    val saved =
      apInvoiceRepository.save(
        FinDepthApInvoice(
          hospitalId = hospitalId,
          vendorName = vendor,
          invoiceNo = no,
          invoiceDate = date,
          amountInr = amount,
          gstInr = gst,
        ),
      )
    return FinDepthApInvoiceDto.from(saved)
  }

  @Transactional
  fun updateApInvoiceStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinDepthApInvoiceStatusRequest,
  ): FinDepthApInvoiceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in AP_STATUSES) { "FINDEPTH_AP_STATUS_INVALID" }
    val invoice = apInvoiceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FINDEPTH_AP_INVOICE_NOT_FOUND")
    invoice.status = status
    invoice.paidAt = if (status == "PAID") req.paidAt ?: Instant.now() else req.paidAt
    return FinDepthApInvoiceDto.from(apInvoiceRepository.save(invoice))
  }

  // --- AR invoices ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun arInvoices(
    hospitalId: UUID,
    status: String?,
  ): List<FinDepthArInvoiceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in AR_STATUSES) { "FINDEPTH_AR_STATUS_INVALID" }
    return arInvoiceRepository
      .findByHospitalIdOrderByInvoiceDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FinDepthArInvoiceDto.from(it) }
  }

  @Transactional
  fun createArInvoice(
    hospitalId: UUID,
    req: FinDepthArInvoiceRequest,
  ): FinDepthArInvoiceDto {
    val customer = req.customerName?.trim().orEmpty()
    require(customer.isNotEmpty() && customer.length <= 160) { "FINDEPTH_AR_CUSTOMER_INVALID" }
    val no = req.invoiceNo?.trim().orEmpty()
    require(no.isNotEmpty() && no.length <= 60) { "FINDEPTH_AR_INVOICE_NO_INVALID" }
    val date = req.invoiceDate ?: throw IllegalArgumentException("FINDEPTH_AR_INVOICE_DATE_REQUIRED")
    val amount = req.amountInr ?: throw IllegalArgumentException("FINDEPTH_AR_AMOUNT_REQUIRED")
    require(amount >= BigDecimal.ZERO) { "FINDEPTH_AR_AMOUNT_INVALID" }
    val saved =
      arInvoiceRepository.save(
        FinDepthArInvoice(
          hospitalId = hospitalId,
          customerName = customer,
          invoiceNo = no,
          invoiceDate = date,
          amountInr = amount,
        ),
      )
    return FinDepthArInvoiceDto.from(saved)
  }

  @Transactional
  fun updateArInvoiceStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinDepthArInvoiceStatusRequest,
  ): FinDepthArInvoiceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in AR_STATUSES) { "FINDEPTH_AR_STATUS_INVALID" }
    val invoice = arInvoiceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FINDEPTH_AR_INVOICE_NOT_FOUND")
    invoice.status = status
    invoice.receivedAt = if (status == "RECEIVED") req.receivedAt ?: Instant.now() else req.receivedAt
    return FinDepthArInvoiceDto.from(arInvoiceRepository.save(invoice))
  }

  // --- Budgets -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun budgets(
    hospitalId: UUID,
    status: String?,
    period: String?,
  ): List<FinDepthBudgetLineDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BUDGET_STATUSES) { "FINDEPTH_BUDGET_STATUS_INVALID" }
    val p = period?.trim()?.ifEmpty { null }
    return budgetLineRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { p == null || it.period == p }
      .map { FinDepthBudgetLineDto.from(it) }
  }

  @Transactional
  fun createBudget(
    hospitalId: UUID,
    req: FinDepthBudgetLineRequest,
  ): FinDepthBudgetLineDto {
    val center = req.costCenter?.trim().orEmpty()
    require(center.isNotEmpty() && center.length <= 120) { "FINDEPTH_BUDGET_COST_CENTER_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 20) { "FINDEPTH_BUDGET_PERIOD_INVALID" }
    val budget = req.budgetInr ?: throw IllegalArgumentException("FINDEPTH_BUDGET_AMOUNT_REQUIRED")
    val actual = req.actualInr ?: BigDecimal.ZERO
    require(budget >= BigDecimal.ZERO && actual >= BigDecimal.ZERO) { "FINDEPTH_BUDGET_AMOUNT_INVALID" }
    val saved =
      budgetLineRepository.save(
        FinDepthBudgetLine(
          hospitalId = hospitalId,
          costCenter = center,
          period = period,
          budgetInr = budget,
          actualInr = actual,
        ),
      )
    return FinDepthBudgetLineDto.from(saved)
  }

  @Transactional
  fun updateBudgetStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinDepthBudgetLineStatusRequest,
  ): FinDepthBudgetLineDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BUDGET_STATUSES) { "FINDEPTH_BUDGET_STATUS_INVALID" }
    val line = budgetLineRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FINDEPTH_BUDGET_NOT_FOUND")
    line.status = status
    return FinDepthBudgetLineDto.from(budgetLineRepository.save(line))
  }

  // --- Fixed assets --------------------------------------------------------
  @Transactional(readOnly = true)
  fun fixedAssets(
    hospitalId: UUID,
    status: String?,
  ): List<FinDepthFixedAssetDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ASSET_STATUSES) { "FINDEPTH_ASSET_STATUS_INVALID" }
    return fixedAssetRepository
      .findByHospitalIdOrderByPurchaseDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FinDepthFixedAssetDto.from(it) }
  }

  @Transactional
  fun createFixedAsset(
    hospitalId: UUID,
    req: FinDepthFixedAssetRequest,
  ): FinDepthFixedAssetDto {
    val code = req.assetCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "FINDEPTH_ASSET_CODE_INVALID" }
    val name = req.assetName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "FINDEPTH_ASSET_NAME_INVALID" }
    val date = req.purchaseDate ?: throw IllegalArgumentException("FINDEPTH_ASSET_PURCHASE_DATE_REQUIRED")
    val cost = req.costInr ?: throw IllegalArgumentException("FINDEPTH_ASSET_COST_REQUIRED")
    val dep = req.depreciationInr ?: BigDecimal.ZERO
    require(cost >= BigDecimal.ZERO && dep >= BigDecimal.ZERO) { "FINDEPTH_ASSET_AMOUNT_INVALID" }
    val saved =
      fixedAssetRepository.save(
        FinDepthFixedAsset(
          hospitalId = hospitalId,
          assetCode = code,
          assetName = name,
          category =
            req.category
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          purchaseDate = date,
          costInr = cost,
          depreciationInr = dep,
        ),
      )
    return FinDepthFixedAssetDto.from(saved)
  }

  @Transactional
  fun updateFixedAssetStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinDepthFixedAssetStatusRequest,
  ): FinDepthFixedAssetDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ASSET_STATUSES) { "FINDEPTH_ASSET_STATUS_INVALID" }
    val asset = fixedAssetRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FINDEPTH_ASSET_NOT_FOUND")
    asset.status = status
    return FinDepthFixedAssetDto.from(fixedAssetRepository.save(asset))
  }

  // --- Bank reconciliation -------------------------------------------------
  @Transactional(readOnly = true)
  fun bankRecons(
    hospitalId: UUID,
    status: String?,
    period: String?,
  ): List<FinDepthBankReconDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BANK_RECON_STATUSES) { "FINDEPTH_BANK_RECON_STATUS_INVALID" }
    val p = period?.trim()?.ifEmpty { null }
    return bankReconRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { p == null || it.period == p }
      .map { FinDepthBankReconDto.from(it) }
  }

  @Transactional
  fun createBankRecon(
    hospitalId: UUID,
    req: FinDepthBankReconRequest,
  ): FinDepthBankReconDto {
    val account = req.bankAccount?.trim().orEmpty()
    require(account.isNotEmpty() && account.length <= 120) { "FINDEPTH_BANK_ACCOUNT_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 20) { "FINDEPTH_BANK_PERIOD_INVALID" }
    val bankBalance = req.bankBalanceInr ?: throw IllegalArgumentException("FINDEPTH_BANK_BALANCE_REQUIRED")
    val bookBalance = req.bookBalanceInr ?: throw IllegalArgumentException("FINDEPTH_BOOK_BALANCE_REQUIRED")
    val saved =
      bankReconRepository.save(
        FinDepthBankReconciliation(
          hospitalId = hospitalId,
          bankAccount = account,
          period = period,
          bankBalanceInr = bankBalance,
          bookBalanceInr = bookBalance,
          varianceInr = bankBalance.subtract(bookBalance),
        ),
      )
    return FinDepthBankReconDto.from(saved)
  }

  @Transactional
  fun updateBankReconStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinDepthBankReconStatusRequest,
  ): FinDepthBankReconDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BANK_RECON_STATUSES) { "FINDEPTH_BANK_RECON_STATUS_INVALID" }
    val recon = bankReconRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FINDEPTH_BANK_RECON_NOT_FOUND")
    val wasVariance = recon.status == "VARIANCE"
    recon.status = status
    if (status == "RECONCILED" || status == "VARIANCE") {
      req.reconciledBy?.let { recon.reconciledBy = it }
      recon.reconciledAt = Instant.now()
    }
    val saved = bankReconRepository.save(recon)
    if (status == "VARIANCE" && !wasVariance) {
      publish(
        eventType = "findepth.bank_variance",
        entityType = "bank_reconciliation",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "bankReconciliationId" to saved.id,
            "bankAccount" to saved.bankAccount,
            "period" to saved.period,
            "bankBalanceInr" to saved.bankBalanceInr,
            "bookBalanceInr" to saved.bookBalanceInr,
            "varianceInr" to saved.varianceInr,
            "status" to saved.status,
          ),
      )
    }
    return FinDepthBankReconDto.from(saved)
  }

  // --- Period close --------------------------------------------------------
  @Transactional(readOnly = true)
  fun periodCloses(
    hospitalId: UUID,
    status: String?,
    period: String?,
  ): List<FinDepthPeriodCloseDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PERIOD_STATUSES) { "FINDEPTH_PERIOD_STATUS_INVALID" }
    val p = period?.trim()?.ifEmpty { null }
    return periodCloseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { p == null || it.period == p }
      .map { FinDepthPeriodCloseDto.from(it) }
  }

  @Transactional
  fun createPeriodClose(
    hospitalId: UUID,
    req: FinDepthPeriodCloseRequest,
  ): FinDepthPeriodCloseDto {
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 20) { "FINDEPTH_PERIOD_INVALID" }
    val saved = periodCloseRepository.save(FinDepthPeriodClose(hospitalId = hospitalId, period = period))
    return FinDepthPeriodCloseDto.from(saved)
  }

  @Transactional
  fun updatePeriodCloseStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinDepthPeriodCloseStatusRequest,
  ): FinDepthPeriodCloseDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PERIOD_STATUSES) { "FINDEPTH_PERIOD_STATUS_INVALID" }
    val period = periodCloseRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FINDEPTH_PERIOD_NOT_FOUND")
    val wasClosed = period.status == "CLOSED"
    period.status = status
    if (status == "CLOSED") {
      req.closedBy?.let { period.closedBy = it }
      period.closedAt = Instant.now()
    }
    val saved = periodCloseRepository.save(period)
    if (status == "CLOSED" && !wasClosed) {
      publish(
        eventType = "findepth.period_closed",
        entityType = "period_close",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "periodCloseId" to saved.id,
            "period" to saved.period,
            "closedBy" to saved.closedBy,
            "status" to saved.status,
          ),
      )
    }
    return FinDepthPeriodCloseDto.from(saved)
  }

  // --- MIS reports ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun misReports(
    hospitalId: UUID,
    status: String?,
    period: String?,
  ): List<FinDepthMisReportDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MIS_STATUSES) { "FINDEPTH_MIS_STATUS_INVALID" }
    val p = period?.trim()?.ifEmpty { null }
    return misReportRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { p == null || it.period == p }
      .map { FinDepthMisReportDto.from(it) }
  }

  @Transactional
  fun createMisReport(
    hospitalId: UUID,
    req: FinDepthMisReportRequest,
  ): FinDepthMisReportDto {
    val code = req.reportCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "FINDEPTH_MIS_REPORT_CODE_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 20) { "FINDEPTH_MIS_PERIOD_INVALID" }
    val saved =
      misReportRepository.save(
        FinDepthMisReport(
          hospitalId = hospitalId,
          reportCode = code,
          period = period,
          payload = req.payload?.trim()?.ifEmpty { null },
        ),
      )
    return FinDepthMisReportDto.from(saved)
  }

  @Transactional
  fun updateMisReportStatus(
    id: UUID,
    hospitalId: UUID,
    req: FinDepthMisReportStatusRequest,
  ): FinDepthMisReportDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in MIS_STATUSES) { "FINDEPTH_MIS_STATUS_INVALID" }
    val report = misReportRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("FINDEPTH_MIS_REPORT_NOT_FOUND")
    report.status = status
    report.publishedAt = if (status == "PUBLISHED") req.publishedAt ?: Instant.now() else req.publishedAt
    return FinDepthMisReportDto.from(misReportRepository.save(report))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val accounts = glAccountRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val journals = glJournalRepository.findByHospitalIdOrderByJournalDateDesc(hospitalId)
    val apInvoices = apInvoiceRepository.findByHospitalIdOrderByInvoiceDateDesc(hospitalId)
    val arInvoices = arInvoiceRepository.findByHospitalIdOrderByInvoiceDateDesc(hospitalId)
    val budgets = budgetLineRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val assets = fixedAssetRepository.findByHospitalIdOrderByPurchaseDateDesc(hospitalId)
    val recons = bankReconRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val periods = periodCloseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val reports = misReportRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeGlAccounts" to accounts.count { it.status == "ACTIVE" },
      "draftJournals" to journals.count { it.status == "DRAFT" },
      "postedJournals" to journals.count { it.status == "POSTED" },
      "openApInvoices" to apInvoices.count { it.status == "OPEN" },
      "openApInr" to apInvoices.filter { it.status == "OPEN" }.fold(BigDecimal.ZERO) { acc, inv -> acc.add(inv.amountInr) },
      "openArInvoices" to arInvoices.count { it.status == "OPEN" },
      "openArInr" to arInvoices.filter { it.status == "OPEN" }.fold(BigDecimal.ZERO) { acc, inv -> acc.add(inv.amountInr) },
      "activeBudgets" to budgets.count { it.status == "ACTIVE" },
      "activeAssets" to assets.count { it.status == "ACTIVE" },
      "openBankRecons" to recons.count { it.status == "OPEN" },
      "bankVariances" to recons.count { it.status == "VARIANCE" },
      "openPeriods" to periods.count { it.status == "OPEN" },
      "draftMisReports" to reports.count { it.status == "DRAFT" },
    )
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
        source = "findepth",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "FINANCE_DEPTH"),
      ),
    )
  }
}
