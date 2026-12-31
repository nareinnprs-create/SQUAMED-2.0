package com.squamed.core.billing.service

import com.squamed.core.billing.api.CashupCloseDto
import com.squamed.core.billing.api.CashupOpenDto
import com.squamed.core.billing.api.CashupView
import com.squamed.core.billing.api.ChargeView
import com.squamed.core.billing.api.CreditNoteRequestDto
import com.squamed.core.billing.api.CreditNoteView
import com.squamed.core.billing.api.DepositRefundDto
import com.squamed.core.billing.api.DepositRequestDto
import com.squamed.core.billing.api.DepositView
import com.squamed.core.billing.api.EstimateRequestDto
import com.squamed.core.billing.api.EstimateView
import com.squamed.core.billing.api.InvoiceDetailView
import com.squamed.core.billing.api.InvoiceView
import com.squamed.core.billing.api.JournalExportView
import com.squamed.core.billing.api.JournalLineView
import com.squamed.core.billing.api.PackageDto
import com.squamed.core.billing.api.PackageVersionDto
import com.squamed.core.billing.api.PackageVersionRequestDto
import com.squamed.core.billing.api.PaymentCreateDto
import com.squamed.core.billing.api.PaymentView
import com.squamed.core.billing.api.PostChargeDto
import com.squamed.core.billing.api.RateCardDto
import com.squamed.core.billing.api.ReconRequestDto
import com.squamed.core.billing.api.ReconView
import com.squamed.core.billing.api.RefundRequestDto
import com.squamed.core.billing.api.RefundView
import com.squamed.core.billing.api.TariffDto
import com.squamed.core.billing.api.TaxProfileDto
import com.squamed.core.billing.domain.BillingPackage
import com.squamed.core.billing.domain.Charge
import com.squamed.core.billing.domain.CreditNote
import com.squamed.core.billing.domain.Deposit
import com.squamed.core.billing.domain.Estimate
import com.squamed.core.billing.domain.HospitalTaxProfile
import com.squamed.core.billing.domain.Invoice
import com.squamed.core.billing.domain.InvoiceLine
import com.squamed.core.billing.domain.PackageVersion
import com.squamed.core.billing.domain.Payment
import com.squamed.core.billing.domain.RateCard
import com.squamed.core.billing.domain.ReconStatement
import com.squamed.core.billing.domain.Refund
import com.squamed.core.billing.domain.RefundApprovalRule
import com.squamed.core.billing.domain.ShiftCashup
import com.squamed.core.billing.domain.TariffItem
import com.squamed.core.billing.domain.TaxLine
import com.squamed.core.billing.repository.BillingPackageRepository
import com.squamed.core.billing.repository.ChargeRepository
import com.squamed.core.billing.repository.CreditNoteRepository
import com.squamed.core.billing.repository.DepositRepository
import com.squamed.core.billing.repository.EstimateRepository
import com.squamed.core.billing.repository.HospitalTaxProfileRepository
import com.squamed.core.billing.repository.InvoiceLineRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.PackageVersionRepository
import com.squamed.core.billing.repository.PaymentRepository
import com.squamed.core.billing.repository.RateCardRepository
import com.squamed.core.billing.repository.ReconStatementRepository
import com.squamed.core.billing.repository.RefundRepository
import com.squamed.core.billing.repository.ShiftCashupRepository
import com.squamed.core.billing.repository.TariffItemRepository
import com.squamed.core.billing.repository.TaxLineRepository
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.identity.security.SquamedPermissionEvaluator
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.task.api.TaskCreateDto
import com.squamed.core.task.service.TaskService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.Year
import java.util.UUID

@Service
class BillingService(
  private val tariffItemRepository: TariffItemRepository,
  private val chargeRepository: ChargeRepository,
  private val invoiceRepository: InvoiceRepository,
  private val hospitalRepository: com.squamed.core.hospitalconfig.repository.HospitalRepository,
  private val invoiceLineRepository: InvoiceLineRepository,
  private val paymentRepository: PaymentRepository,
  private val rateCardRepository: RateCardRepository,
  private val billingPackageRepository: BillingPackageRepository,
  private val packageVersionRepository: PackageVersionRepository,
  private val estimateRepository: EstimateRepository,
  private val depositRepository: DepositRepository,
  private val hospitalTaxProfileRepository: HospitalTaxProfileRepository,
  private val taxLineRepository: TaxLineRepository,
  private val creditNoteRepository: CreditNoteRepository,
  private val shiftCashupRepository: ShiftCashupRepository,
  private val reconStatementRepository: ReconStatementRepository,
  private val refundRepository: RefundRepository,
  private val refundApprovalRuleRepository: com.squamed.core.billing.repository.RefundApprovalRuleRepository,
  private val taskService: TaskService,
  private val permissionEvaluator: SquamedPermissionEvaluator,
  private val notificationEventService: com.squamed.core.notification.service.NotificationEventService,
  private val objectMapper: com.fasterxml.jackson.databind.ObjectMapper,
  private val admissionBillingLinkRepository: com.squamed.core.admissionrcm.repository.AdmissionBillingLinkRepository,
  private val admissionPackageRepository: com.squamed.core.admissionrcm.repository.AdmissionPackageRepository,
) {
  private val payerClasses = setOf("general", "cghs", "esic", "tpa", "corporate", "pmjay", "state_scheme")
  private val discountApprovalThresholdPct = BigDecimal("10")

  // India payment rails: UPI/RuPay/NACH/wallet/cheque/DD/credit sit alongside cash/card/transfer.
  private val paymentMethods =
    setOf("cash", "card", "upi", "rupay", "nach", "neft", "rtgs", "wallet", "cheque", "dd", "credit", "insurance", "transfer")

  private fun normalizeMethod(raw: String?): String {
    val method = raw?.trim()?.lowercase() ?: throw IllegalArgumentException("PAYMENT_METHOD_REQUIRED")
    if (method !in paymentMethods) throw IllegalArgumentException("PAYMENT_METHOD_INVALID")
    return method
  }

  private data class PricedCharge(
    val charge: Charge,
    val unitPrice: BigDecimal,
    val rateCard: RateCard?,
    val lineTotal: BigDecimal,
    val taxCategory: String,
    val hsnCode: String,
  )

  @Transactional
  fun createTariff(dto: TariffDto): TariffDto {
    val tariffItem =
      tariffItemRepository.save(
        TariffItem(
          hospitalId = dto.hospitalId,
          code = dto.code ?: throw IllegalArgumentException("TARIFF_CODE_REQUIRED"),
          name = dto.name ?: throw IllegalArgumentException("TARIFF_NAME_REQUIRED"),
          category = dto.category,
          priceInr = dto.priceInr ?: BigDecimal.ZERO,
          insuranceApplicable = dto.insuranceApplicable ?: true,
          isActive = dto.isActive ?: true,
          hsnCode = dto.hsnCode?.trim()?.ifBlank { null },
        ),
      )
    return TariffDto.from(tariffItem)
  }

  @Transactional(readOnly = true)
  fun listTariffs(
    search: String?,
    activeOnly: Boolean?,
    hospitalId: UUID?,
  ): List<TariffDto> {
    val tariffs =
      when {
        search != null -> tariffItemRepository.findByCode(hospitalId, search) + tariffItemRepository.findByNameContainingIgnoreCase(hospitalId, search)
        activeOnly == true -> tariffItemRepository.findByIsActiveTrue(hospitalId)
        else -> tariffItemRepository.findAllForHospital(hospitalId)
      }
    return tariffs
      .filter { activeOnly != true || it.isActive }
      .distinctBy { it.id }
      .map { TariffDto.from(it) }
  }

  @Transactional
  fun updateTariff(
    id: UUID,
    dto: TariffDto,
  ): TariffDto {
    val tariffItem =
      tariffItemRepository
        .findById(id)
        .orElseThrow { IllegalArgumentException("TARIFF_NOT_FOUND") }
    tariffItem.hospitalId = dto.hospitalId ?: tariffItem.hospitalId
    tariffItem.code = dto.code ?: tariffItem.code
    tariffItem.name = dto.name ?: tariffItem.name
    tariffItem.category = dto.category ?: tariffItem.category
    tariffItem.priceInr = dto.priceInr ?: tariffItem.priceInr
    tariffItem.insuranceApplicable = dto.insuranceApplicable ?: tariffItem.insuranceApplicable
    tariffItem.isActive = dto.isActive ?: tariffItem.isActive
    tariffItem.hsnCode = dto.hsnCode?.trim()?.ifBlank { null } ?: tariffItem.hsnCode
    tariffItemRepository.save(tariffItem)
    return TariffDto.from(tariffItem)
  }

  @Transactional
  fun postCharge(
    dto: PostChargeDto,
    postedBy: UUID? = null,
    hospitalId: UUID,
  ): ChargeView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("PATIENT_ID_REQUIRED")
    // 03.01: manual ledger entries are audited and must carry a reason.
    val reason = dto.reason?.trim()
    if (reason.isNullOrEmpty()) throw IllegalArgumentException("CHARGE_REASON_REQUIRED")
    // 03.02: a package code pins the active version at capture time.
    var unitPrice = dto.unitPriceInr ?: BigDecimal.ZERO
    var packageVersionId: UUID? = null
    if (dto.packageCode != null) {
      val pkg = billingPackageRepository.findByCode(dto.packageCode) ?: throw IllegalArgumentException("PACKAGE_NOT_FOUND")
      val version =
        packageVersionRepository
          .findByPackageIdOrderByPackageVersionDesc(pkg.id!!)
          .firstOrNull { it.isActive }
          ?: throw IllegalArgumentException("PACKAGE_VERSION_NOT_FOUND")
      unitPrice = version.priceInr
      packageVersionId = version.id
    }
    val quantity = dto.quantity ?: 1
    if (quantity <= 0) throw IllegalArgumentException("CHARGE_QUANTITY_INVALID")
    if (unitPrice.compareTo(BigDecimal.ZERO) < 0) throw IllegalArgumentException("CHARGE_UNIT_PRICE_INVALID")
    val tariff = dto.chargeCode?.let { code -> tariffItemRepository.findByCode(hospitalId, code).firstOrNull() }
    val effectiveCategory = dto.category ?: tariff?.category
    val taxCategory = GstRules.normalizeTaxCategory(dto.taxCategory, effectiveCategory, unitPrice)
    val charge =
      chargeRepository.save(
        Charge(
          hospitalId = hospitalId,
          patientId = patientId,
          visitId = dto.visitId,
          encounterId = dto.encounterId,
          admissionId = dto.admissionId,
          chargeCode = dto.chargeCode,
          chargeName = dto.chargeName ?: throw IllegalArgumentException("CHARGE_NAME_REQUIRED"),
          category = effectiveCategory,
          quantity = quantity,
          unitPriceInr = unitPrice,
          totalInr = unitPrice.multiply(BigDecimal.valueOf(quantity.toLong())),
          status = "posted",
          sourceEventId = dto.sourceEventId,
          insuranceClaimable = dto.insuranceClaimable ?: true,
          postedBy = postedBy,
          postedAt = Instant.now(),
          entryMode = "MANUAL",
          entryReason = reason,
          packageVersionId = packageVersionId,
          taxCategory = taxCategory,
          hsnCode = dto.hsnCode?.trim()?.ifBlank { null } ?: GstRules.hsnFor(taxCategory, effectiveCategory, tariff?.hsnCode, dto.chargeCode),
        ),
      )
    return ChargeView.from(charge)
  }

  @Transactional(readOnly = true)
  fun listCharges(
    patientId: UUID?,
    visitId: UUID?,
    hospitalId: UUID?,
  ): List<ChargeView> {
    val charges =
      when {
        patientId != null -> chargeRepository.findByPatientIdOrderByPostedAtDesc(hospitalId, patientId)
        visitId != null -> chargeRepository.findByVisitIdOrderByPostedAtDesc(hospitalId, visitId)
        else -> chargeRepository.findAllForHospital(hospitalId).sortedByDescending { it.postedAt }
      }
    return charges.map { ChargeView.from(it) }
  }

  @Transactional
  fun issueInvoice(
    patientId: UUID,
    visitId: UUID?,
    invoiceType: String? = null,
    discountInr: BigDecimal?,
    payerClass: String?,
    discountReason: String?,
    principal: SquamedPrincipal,
    hospitalId: UUID?,
    encounterId: UUID? = null,
    chargeIds: List<UUID>? = null,
  ): InvoiceDetailView {
    // Block any live invoice for the visit (unpaid, partial or paid), not just unpaid ones.
    if (visitId != null && invoiceRepository.findByVisitId(hospitalId, visitId).any { it.status != "cancelled" }) {
      throw IllegalArgumentException("INVOICE_ALREADY_EXISTS")
    }
    val charges =
      when {
        !chargeIds.isNullOrEmpty() -> {
          chargeIds.distinct().map { chargeId ->
            val charge = chargeRepository.findById(chargeId).orElseThrow { IllegalArgumentException("CHARGE_NOT_FOUND") }
            if (charge.patientId != patientId) throw IllegalArgumentException("CHARGE_PATIENT_MISMATCH")
            if (hospitalId != null && charge.hospitalId != null && charge.hospitalId != hospitalId) {
              throw IllegalArgumentException("CHARGE_NOT_FOUND")
            }
            if (visitId != null && charge.visitId != null && charge.visitId != visitId) {
              throw IllegalArgumentException("CHARGE_SCOPE_MISMATCH")
            }
            if (encounterId != null && charge.encounterId != null && charge.encounterId != encounterId) {
              throw IllegalArgumentException("CHARGE_SCOPE_MISMATCH")
            }
            if (charge.status != "posted") throw IllegalArgumentException("CHARGE_NOT_BILLABLE")
            charge
          }
        }

        visitId != null -> {
          chargeRepository.findByVisitId(hospitalId, visitId).filter {
            it.patientId == patientId && it.status == "posted" && (encounterId == null || it.encounterId == encounterId)
          }
        }

        encounterId != null -> {
          chargeRepository.findByEncounterIdOrderByPostedAtDesc(hospitalId, encounterId).filter {
            it.patientId == patientId && it.status == "posted"
          }
        }

        else -> {
          chargeRepository.findByPatientId(hospitalId, patientId).filter {
            it.status == "posted" && it.visitId == null && it.encounterId == null
          }
        }
      }
    if (charges.isEmpty()) {
      throw IllegalArgumentException("NO_CHARGES_TO_INVOICE")
    }
    // Package rules: included charges net to zero, excluded charges stay off the invoice, and an
    // unapproved deviation from the package inclusions/exclusions is blocked.
    val billableCharges =
      charges.filter { charge ->
        val link = charge.id?.let { admissionBillingLinkRepository.findByChargeId(it).firstOrNull() } ?: return@filter true
        val pkg =
          admissionPackageRepository.findFirstByAdmissionIdAndStatusOrderBySelectedAtDesc(link.admissionId, "ACTIVE")
            ?: return@filter true
        val disposition =
          PackageBillingRules.classify(
            chargeName = charge.chargeName,
            chargeCode = charge.chargeCode,
            category = charge.category,
            inclusions = pkg.inclusions,
            exclusions = pkg.exclusions,
            deviationApproved = link.deviation,
            deviationAllowed = pkg.deviationAllowed,
          )
        when (disposition) {
          PackageBillingRules.Disposition.INCLUDED -> {
            charge.status = "included"
            chargeRepository.save(charge)
            false
          }

          PackageBillingRules.Disposition.EXCLUDED -> {
            charge.status = "excluded"
            chargeRepository.save(charge)
            false
          }

          PackageBillingRules.Disposition.DEVIATION -> {
            throw IllegalArgumentException("PACKAGE_DEVIATION_BLOCKED")
          }

          PackageBillingRules.Disposition.ALLOWED -> {
            val hasRules =
              PackageBillingRules.normalizeList(pkg.inclusions).isNotEmpty() ||
                PackageBillingRules.normalizeList(pkg.exclusions).isNotEmpty()
            val packageHeader =
              charge.category?.trim()?.lowercase() == "package" ||
                charge.chargeCode
                  .orEmpty()
                  .uppercase()
                  .startsWith("PACKAGE-")
            if (hasRules && !packageHeader && !link.deviation) {
              link.deviation = true
              link.updatedBy = principal.userId
              admissionBillingLinkRepository.save(link)
            }
            true
          }
        }
      }
    if (billableCharges.isEmpty()) {
      throw IllegalArgumentException("NO_CHARGES_TO_INVOICE")
    }
    val payer = (payerClass ?: "general").lowercase()
    if (payer !in payerClasses) throw IllegalArgumentException("PAYER_CLASS_INVALID")
    val hid = billableCharges.firstNotNullOfOrNull { it.hospitalId } ?: hospitalId
    // 03.02: rate cards reprice each line for the payer class; the captured base price is kept.
    val priced =
      billableCharges.map { charge ->
        val card =
          charge.chargeCode
            ?.let { code -> hid?.let { h -> rateCardRepository.findActive(h, payer, code).firstOrNull() } }
        val unit = card?.priceInr ?: charge.unitPriceInr
        val lineTotal = unit.multiply(BigDecimal.valueOf(charge.quantity.toLong())).setScale(2, RoundingMode.HALF_UP)
        val taxCategory = GstRules.effectiveTaxCategoryForCharge(charge.taxCategory, charge.category, unit, charge.chargeCode)
        val hsnCode = GstRules.hsnFor(taxCategory, charge.category, charge.hsnCode, charge.chargeCode)
        PricedCharge(charge, unit, card, lineTotal, taxCategory, hsnCode)
      }
    val now = Instant.now()
    val subtotal = priced.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.lineTotal) }.setScale(2, RoundingMode.HALF_UP)
    val discount = (discountInr ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    if (discount.compareTo(BigDecimal.ZERO) < 0) throw IllegalArgumentException("DISCOUNT_INVALID")
    if (discount > subtotal) throw IllegalArgumentException("DISCOUNT_EXCEEDS_SUBTOTAL")
    val reason = discountReason?.trim()
    if (discount.compareTo(BigDecimal.ZERO) > 0) {
      if (reason.isNullOrEmpty()) throw IllegalArgumentException("DISCOUNT_REASON_REQUIRED")
      val pct =
        if (subtotal.compareTo(BigDecimal.ZERO) == 0) {
          BigDecimal.ZERO
        } else {
          discount.multiply(BigDecimal("100")).divide(subtotal, 2, RoundingMode.HALF_UP)
        }
      if (pct > discountApprovalThresholdPct && !permissionEvaluator.check(principal, "billing:approve:discount")) {
        throw IllegalArgumentException("DISCOUNT_APPROVAL_REQUIRED")
      }
    }
    // 03.03: allocate discount across lines, then GST per HSN/category group on the discounted value.
    val math =
      InvoiceMath.calculate(
        priced.map { InvoiceMath.TaxableLine(it.lineTotal, it.taxCategory, it.hsnCode) },
        discount,
      )
    val profile = hid?.let { hospitalTaxProfileRepository.findByHospitalId(it) }
    val eInvoice = profile?.eInvoiceThresholdInr?.let { math.totalInr.compareTo(it) >= 0 } ?: false
    val invoice =
      invoiceRepository.save(
        Invoice(
          hospitalId = hid,
          visitId = visitId,
          invoiceType = (invoiceType ?: "OP").uppercase(),
          patientId = patientId,
          invoiceNumber = nextInvoiceNumber(),
          subtotalInr = math.subtotalInr,
          discountInr = math.discountInr,
          taxInr = math.taxInr,
          totalInr = math.totalInr,
          amountPaidInr = BigDecimal.ZERO,
          amountDueInr = math.totalInr,
          status = "unpaid",
          currency = hid?.let { hospitalRepository.findById(it).map { h -> h.currency }.orElse("INR") } ?: "INR",
          payerClass = payer,
          discountReason = reason,
          eInvoiceRequired = eInvoice,
          issuedAt = now,
        ),
      )
    val invoiceId = invoice.id ?: throw IllegalStateException("INVOICE_ID_MISSING")
    math.taxLines.forEach { line ->
      taxLineRepository.save(
        TaxLine(
          invoiceId = invoiceId,
          hsnCode = line.hsnCode,
          taxCategory = line.taxCategory,
          taxableInr = line.taxableInr,
          ratePct = line.ratePct,
          taxInr = line.taxInr,
          isExempt = line.isExempt,
        ),
      )
    }
    priced.forEachIndexed { index, line ->
      val charge = line.charge
      invoiceLineRepository.save(
        InvoiceLine(
          invoiceId = invoiceId,
          chargeId = charge.id,
          description = charge.chargeName,
          quantity = charge.quantity,
          unitPriceInr = line.unitPrice,
          totalInr = line.lineTotal,
          discountInr = math.lineDiscounts[index],
          basePriceInr = charge.unitPriceInr,
          rateCardId = line.rateCard?.id,
          hsnCode = line.hsnCode,
        ),
      )
      charge.status = "invoiced"
      chargeRepository.save(charge)
    }
    return getInvoice(invoiceId, hospitalId)
  }

  @Transactional(readOnly = true)
  fun getInvoice(
    id: UUID,
    hospitalId: UUID?,
  ): InvoiceDetailView {
    val invoice = findInvoice(id, hospitalId)
    return InvoiceDetailView.from(
      invoice = invoice,
      lines = invoiceLineRepository.findByInvoiceId(id),
      payments = paymentRepository.findByInvoiceId(id),
      taxLines = taxLineRepository.findByInvoiceId(id),
      creditNotes = creditNoteRepository.findByInvoiceId(id),
    )
  }

  @Transactional(readOnly = true)
  fun listInvoices(
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<InvoiceView> {
    val invoices =
      when {
        patientId != null -> invoiceRepository.findByPatientId(hospitalId, patientId)
        status != null -> invoiceRepository.findByStatus(hospitalId, status)
        else -> invoiceRepository.findAllForHospital(hospitalId)
      }
    return invoices
      .sortedByDescending { it.issuedAt }
      .map { InvoiceView.from(it) }
  }

  @Transactional
  fun recordPayment(
    invoiceId: UUID,
    dto: PaymentCreateDto,
    receivedBy: UUID? = null,
    hospitalId: UUID?,
  ): PaymentView {
    // Row lock prevents two concurrent payments from both passing the due check.
    val invoice =
      invoiceRepository.findByIdForUpdate(invoiceId).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
    requireSameHospital(hospitalId, invoice.hospitalId)
    if (invoice.status == "cancelled") throw IllegalArgumentException("INVOICE_CANCELLED")
    val method = normalizeMethod(dto.method)
    val amount = dto.amountInr ?: throw IllegalArgumentException("PAYMENT_AMOUNT_REQUIRED")
    if (amount.compareTo(BigDecimal.ZERO) <= 0) {
      throw IllegalArgumentException("INVALID_PAYMENT_AMOUNT")
    }
    if (amount.compareTo(invoice.amountDueInr) > 0) throw IllegalArgumentException("PAYMENT_EXCEEDS_DUE")
    val openShift =
      receivedBy?.let { cashierId ->
        shiftCashupRepository.findOpenForCashier(invoice.hospitalId ?: hospitalId, cashierId).firstOrNull()
      }
    val counterCode = dto.counterCode?.trim()?.ifBlank { null } ?: openShift?.counterCode
    val counterName = dto.counterName?.trim()?.ifBlank { null } ?: openShift?.counterName
    val payment =
      paymentRepository.save(
        Payment(
          invoiceId = invoiceId,
          patientId = invoice.patientId,
          amountInr = amount,
          method = method,
          reference = dto.reference,
          status = "completed",
          receivedBy = receivedBy,
          receivedAt = Instant.now(),
          counterCode = counterCode,
          counterName = counterName,
        ),
      )
    val amountPaid = invoice.amountPaidInr.add(amount)
    val amountDue = invoice.totalInr.subtract(amountPaid).coerceAtLeast(BigDecimal.ZERO)
    invoice.amountPaidInr = amountPaid
    invoice.amountDueInr = amountDue
    invoice.status =
      when {
        amountDue.compareTo(BigDecimal.ZERO) <= 0 -> "paid"
        amountPaid.compareTo(BigDecimal.ZERO) > 0 -> "partial"
        else -> invoice.status
      }
    invoiceRepository.save(invoice)
    if (invoice.status == "paid") {
      notificationEventService.notifyPatient(
        patientId = invoice.patientId,
        hospitalId = invoice.hospitalId,
        templateCode = "payment_receipt",
        variables =
          mapOf(
            "invoiceNumber" to invoice.invoiceNumber,
            "amountPaid" to invoice.amountPaidInr.toPlainString(),
            "amountDue" to invoice.amountDueInr.toPlainString(),
            "total" to invoice.totalInr.toPlainString(),
          ),
        actorId = receivedBy,
      )
    }
    return PaymentView.from(payment)
  }

  @Transactional
  fun cancelInvoice(
    invoiceId: UUID,
    reason: String?,
    hospitalId: UUID?,
  ): InvoiceDetailView {
    val invoice = findInvoice(invoiceId, hospitalId)
    if (invoice.amountPaidInr.compareTo(BigDecimal.ZERO) != 0) {
      throw IllegalArgumentException("INVOICE_HAS_PAYMENTS")
    }
    invoice.status = "cancelled"
    invoiceRepository.save(invoice)
    invoiceLineRepository
      .findByInvoiceId(invoiceId)
      .mapNotNull { it.chargeId }
      .forEach { chargeId ->
        chargeRepository.findById(chargeId).ifPresent { charge ->
          if (charge.status == "invoiced") {
            charge.status = "posted"
            chargeRepository.save(charge)
          }
        }
      }
    return getInvoice(invoiceId, hospitalId)
  }

  private fun findInvoice(
    id: UUID,
    hospitalId: UUID?,
  ): Invoice {
    val invoice = invoiceRepository.findById(id).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
    requireSameHospital(hospitalId, invoice.hospitalId) // 00.04 tenant sweep
    return invoice
  }

  // -- 03.02 rate cards: one active price per (hospital, payer class, code); re-posting updates it. --

  @Transactional
  fun upsertRateCard(
    dto: RateCardDto,
    hospitalId: UUID,
  ): RateCardDto {
    val payer = dto.payerClass.lowercase()
    if (payer !in payerClasses) throw IllegalArgumentException("PAYER_CLASS_INVALID")
    if (dto.code.isBlank()) throw IllegalArgumentException("RATE_CARD_CODE_REQUIRED")
    if (dto.priceInr.compareTo(BigDecimal.ZERO) < 0) throw IllegalArgumentException("RATE_CARD_PRICE_INVALID")
    val existing = rateCardRepository.findActive(hospitalId, payer, dto.code.trim()).firstOrNull()
    val card =
      existing ?: RateCard(hospitalId = hospitalId, payerClass = payer, code = dto.code.trim())
    card.priceInr = dto.priceInr
    card.isActive = dto.isActive
    return RateCardDto.from(rateCardRepository.save(card))
  }

  @Transactional(readOnly = true)
  fun listRateCards(hospitalId: UUID?): List<RateCardDto> = rateCardRepository.findAllForHospital(hospitalId).map { RateCardDto.from(it) }

  // -- 03.02 packages: header + immutable versions; capture pins the version. --

  @Transactional
  fun createPackage(
    dto: PackageDto,
    hospitalId: UUID?,
  ): PackageDto {
    if (dto.code.isBlank()) throw IllegalArgumentException("PACKAGE_CODE_REQUIRED")
    if (dto.name.isBlank()) throw IllegalArgumentException("PACKAGE_NAME_REQUIRED")
    if (billingPackageRepository.findByCode(dto.code.trim()) != null) throw IllegalArgumentException("PACKAGE_CODE_EXISTS")
    val saved =
      billingPackageRepository.save(
        BillingPackage(
          hospitalId = hospitalId,
          code = dto.code.trim(),
          name = dto.name.trim(),
          scheme =
            dto.scheme
              ?.trim()
              ?.uppercase()
              ?.ifBlank { null },
          isActive = dto.isActive,
          description = dto.description?.trim()?.ifBlank { null },
          inclusions = dto.inclusions?.trim()?.ifBlank { null },
          exclusions = dto.exclusions?.trim()?.ifBlank { null },
          packageType =
            dto.packageType
              ?.trim()
              ?.uppercase()
              ?.ifBlank { null } ?: "GENERAL",
        ),
      )
    return PackageDto.from(saved, emptyList())
  }

  @Transactional
  fun updatePackage(
    id: UUID,
    dto: PackageDto,
    hospitalId: UUID?,
  ): PackageDto {
    val pkg = billingPackageRepository.findById(id).orElseThrow { IllegalArgumentException("PACKAGE_NOT_FOUND") }
    requireSameHospital(hospitalId, pkg.hospitalId)
    if (dto.name.isNotBlank()) pkg.name = dto.name.trim()
    pkg.scheme = dto.scheme
      ?.trim()
      ?.uppercase()
      ?.ifBlank { null } ?: pkg.scheme
    pkg.isActive = dto.isActive
    pkg.description = dto.description?.trim()?.ifBlank { null } ?: pkg.description
    pkg.inclusions = dto.inclusions?.trim()?.ifBlank { null } ?: pkg.inclusions
    pkg.exclusions = dto.exclusions?.trim()?.ifBlank { null } ?: pkg.exclusions
    pkg.packageType = dto.packageType
      ?.trim()
      ?.uppercase()
      ?.ifBlank { null } ?: pkg.packageType
    val saved = billingPackageRepository.save(pkg)
    return PackageDto.from(saved, packageVersionRepository.findByPackageIdOrderByPackageVersionDesc(id))
  }

  @Transactional
  fun addPackageVersion(
    packageId: UUID,
    dto: PackageVersionRequestDto,
  ): PackageVersionDto {
    val pkg = billingPackageRepository.findById(packageId).orElseThrow { IllegalArgumentException("PACKAGE_NOT_FOUND") }
    val price = dto.priceInr ?: throw IllegalArgumentException("PACKAGE_PRICE_REQUIRED")
    if (price.compareTo(BigDecimal.ZERO) < 0) throw IllegalArgumentException("PACKAGE_PRICE_INVALID")
    val versions = packageVersionRepository.findByPackageIdOrderByPackageVersionDesc(pkg.id!!)
    val nextVersion = dto.packageVersion ?: ((versions.firstOrNull()?.packageVersion ?: 0) + 1)
    if (versions.any { it.packageVersion == nextVersion }) throw IllegalArgumentException("PACKAGE_VERSION_EXISTS")
    val saved =
      packageVersionRepository.save(
        PackageVersion(
          packageId = pkg.id!!,
          packageVersion = nextVersion,
          priceInr = price,
          effectiveFrom = dto.effectiveFrom,
        ),
      )
    return PackageVersionDto.from(saved)
  }

  @Transactional(readOnly = true)
  fun listPackages(scheme: String? = null): List<PackageDto> =
    billingPackageRepository
      .findAllByIsActiveTrue()
      .filter { scheme == null || it.scheme.equals(scheme, ignoreCase = true) }
      .map { pkg ->
        PackageDto.from(pkg, packageVersionRepository.findByPackageIdOrderByPackageVersionDesc(pkg.id!!))
      }

  // -- 03.02 estimates: quoted before service. --

  @Transactional
  fun createEstimate(
    dto: EstimateRequestDto,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): EstimateView {
    if (dto.items.isEmpty()) throw IllegalArgumentException("ESTIMATE_ITEMS_REQUIRED")
    val total =
      dto.items.fold(BigDecimal.ZERO) { acc, item ->
        if (item.quantity <= 0) throw IllegalArgumentException("ESTIMATE_QUANTITY_INVALID")
        acc.add(item.unitPriceInr.multiply(BigDecimal.valueOf(item.quantity.toLong())))
      }
    val saved =
      estimateRepository.save(
        Estimate(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          encounterId = dto.encounterId,
          estimateNumber = nextEstimateNumber(),
          itemsJson =
            com.fasterxml.jackson.databind
              .ObjectMapper()
              .writeValueAsString(dto.items),
          totalInr = total,
          expiresAt = dto.expiresInDays?.let { Instant.now().plusSeconds(it.toLong() * 86_400) },
        ),
      )
    return EstimateView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listEstimates(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<EstimateView> {
    val rows =
      if (patientId != null) estimateRepository.findByPatient(hospitalId, patientId) else estimateRepository.findAllForHospital(hospitalId)
    return rows.map { EstimateView.from(it) }
  }

  // -- 03.02 deposits: held money applied to one invoice. --

  @Transactional
  fun takeDeposit(
    dto: DepositRequestDto,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): DepositView {
    if (dto.amountInr.compareTo(BigDecimal.ZERO) <= 0) throw IllegalArgumentException("DEPOSIT_AMOUNT_INVALID")
    if (dto.method.isBlank()) throw IllegalArgumentException("DEPOSIT_METHOD_REQUIRED")
    val method = normalizeMethod(dto.method)
    val saved =
      depositRepository.save(
        Deposit(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          amountInr = dto.amountInr,
          method = method,
          reference = dto.reference,
          receivedBy = principal.userId,
          receivedAt = Instant.now(),
        ),
      )
    return DepositView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listDeposits(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<DepositView> {
    val rows =
      if (patientId != null) depositRepository.findByPatient(hospitalId, patientId) else depositRepository.findAllForHospital(hospitalId)
    return rows.map { DepositView.from(it) }
  }

  @Transactional
  fun applyDeposit(
    depositId: UUID,
    invoiceId: UUID,
    hospitalId: UUID?,
  ): DepositView {
    val deposit = depositRepository.findById(depositId).orElseThrow { IllegalArgumentException("DEPOSIT_NOT_FOUND") }
    requireSameHospital(hospitalId, deposit.hospitalId)
    if (deposit.status != "held") throw IllegalArgumentException("DEPOSIT_NOT_HELD")
    val invoice =
      invoiceRepository.findByIdForUpdate(invoiceId).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
    requireSameHospital(hospitalId, invoice.hospitalId)
    if (invoice.patientId != deposit.patientId) throw IllegalArgumentException("DEPOSIT_PATIENT_MISMATCH")
    if (invoice.status == "cancelled") throw IllegalArgumentException("INVOICE_CANCELLED")
    if (invoice.amountDueInr.signum() <= 0) throw IllegalArgumentException("INVOICE_NOTHING_DUE")
    val application =
      DepositMath.apply(
        amountInr = deposit.amountInr,
        alreadyAppliedInr = deposit.appliedAmountInr,
        refundedInr = deposit.refundedAmountInr,
        invoiceDueInr = invoice.amountDueInr,
      )
    if (application.appliedInr.signum() <= 0) throw IllegalArgumentException("DEPOSIT_NOTHING_TO_APPLY")
    val applied = application.appliedInr
    val amountPaid = invoice.amountPaidInr.add(applied)
    val amountDue = invoice.totalInr.subtract(amountPaid).coerceAtLeast(BigDecimal.ZERO)
    invoice.amountPaidInr = amountPaid
    invoice.amountDueInr = amountDue
    invoice.status =
      when {
        amountDue.compareTo(BigDecimal.ZERO) <= 0 -> "paid"
        amountPaid.compareTo(BigDecimal.ZERO) > 0 -> "partial"
        else -> invoice.status
      }
    invoiceRepository.save(invoice)
    deposit.appliedAmountInr = deposit.appliedAmountInr.add(applied)
    deposit.status = application.status
    deposit.appliedInvoiceId = invoiceId
    deposit.appliedAt = Instant.now()
    return DepositView.from(depositRepository.save(deposit))
  }

  @Transactional
  fun refundDeposit(
    depositId: UUID,
    dto: DepositRefundDto,
    hospitalId: UUID?,
  ): DepositView {
    val deposit = depositRepository.findById(depositId).orElseThrow { IllegalArgumentException("DEPOSIT_NOT_FOUND") }
    requireSameHospital(hospitalId, deposit.hospitalId)
    if (deposit.status == "refunded") throw IllegalArgumentException("DEPOSIT_ALREADY_REFUNDED")
    val reason = dto.reason.trim()
    if (reason.isEmpty()) throw IllegalArgumentException("REFUND_REASON_REQUIRED")
    val available =
      DepositMath.available(deposit.amountInr, deposit.appliedAmountInr, deposit.refundedAmountInr)
    DepositMath.validateRefund(dto.amountInr, available)
    deposit.refundedAmountInr = deposit.refundedAmountInr.add(dto.amountInr)
    val remaining = DepositMath.available(deposit.amountInr, deposit.appliedAmountInr, deposit.refundedAmountInr)
    deposit.status =
      when {
        remaining.signum() > 0 -> deposit.status
        deposit.appliedAmountInr.signum() > 0 -> "applied"
        else -> "refunded"
      }
    return DepositView.from(depositRepository.save(deposit))
  }

  private fun nextEstimateNumber(): String {
    val year = Year.now().value
    val count = estimateRepository.count()
    return String.format("EST-%d-%05d", year, count + 1)
  }

  // -- 03.03 tax profile + credit notes. --

  @Transactional
  fun upsertTaxProfile(
    dto: TaxProfileDto,
    hospitalId: UUID,
  ): TaxProfileDto {
    val profile = hospitalTaxProfileRepository.findByHospitalId(hospitalId) ?: HospitalTaxProfile(hospitalId = hospitalId)
    profile.gstin = dto.gstin
    profile.stateCode = dto.stateCode
    profile.isGstRegistered = dto.isGstRegistered
    profile.eInvoiceThresholdInr = dto.eInvoiceThresholdInr
    return TaxProfileDto.from(hospitalTaxProfileRepository.save(profile))
  }

  @Transactional(readOnly = true)
  fun getTaxProfile(hospitalId: UUID): TaxProfileDto? = hospitalTaxProfileRepository.findByHospitalId(hospitalId)?.let { TaxProfileDto.from(it) }

  @Transactional
  fun issueCreditNote(
    invoiceId: UUID,
    dto: CreditNoteRequestDto,
    principal: SquamedPrincipal,
    hospitalId: UUID?,
  ): CreditNoteView {
    val invoice = findInvoice(invoiceId, hospitalId)
    if (invoice.status == "cancelled") throw IllegalArgumentException("INVOICE_CANCELLED")
    if (dto.amountInr.compareTo(BigDecimal.ZERO) <= 0) throw IllegalArgumentException("CREDIT_NOTE_AMOUNT_INVALID")
    if (dto.amountInr.compareTo(invoice.totalInr) > 0) throw IllegalArgumentException("CREDIT_NOTE_EXCEEDS_INVOICE")
    val reason = dto.reason.trim()
    if (reason.isEmpty()) throw IllegalArgumentException("CREDIT_NOTE_REASON_REQUIRED")
    val note =
      creditNoteRepository.save(
        CreditNote(
          hospitalId = invoice.hospitalId ?: hospitalId ?: throw IllegalArgumentException("HOSPITAL_REQUIRED"),
          invoiceId = invoiceId,
          noteNumber = nextCreditNoteNumber(),
          amountInr = dto.amountInr,
          reason = reason,
          issuedBy = principal.userId,
          issuedAt = Instant.now(),
        ),
      )
    // A credit note reduces the billable total; corrections never edit finalized lines.
    invoice.totalInr = invoice.totalInr.subtract(dto.amountInr).coerceAtLeast(BigDecimal.ZERO)
    invoice.amountDueInr = invoice.totalInr.subtract(invoice.amountPaidInr).coerceAtLeast(BigDecimal.ZERO)
    invoice.status =
      when {
        invoice.amountDueInr.compareTo(BigDecimal.ZERO) <= 0 && invoice.amountPaidInr.compareTo(BigDecimal.ZERO) > 0 -> "paid"
        invoice.amountPaidInr.compareTo(BigDecimal.ZERO) > 0 -> "partial"
        else -> invoice.status
      }
    invoiceRepository.save(invoice)
    return CreditNoteView.from(note)
  }

  private fun nextCreditNoteNumber(): String {
    val year = Year.now().value
    val count = creditNoteRepository.count()
    return String.format("CN-%d-%05d", year, count + 1)
  }

  // -- 03.06 collections: shift cash-up, reconciliation, refunds, GL export. --

  @Transactional
  fun openCashup(
    dto: CashupOpenDto,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): CashupView {
    if (dto.openingFloatInr.compareTo(BigDecimal.ZERO) < 0) throw IllegalArgumentException("CASHUP_FLOAT_INVALID")
    if (shiftCashupRepository.findOpenForCashier(hospitalId, principal.userId).isNotEmpty()) {
      throw IllegalArgumentException("CASHUP_ALREADY_OPEN")
    }
    val saved =
      shiftCashupRepository.save(
        ShiftCashup(
          hospitalId = hospitalId,
          cashierId = principal.userId,
          openedAt = Instant.now(),
          openingFloatInr = dto.openingFloatInr,
          counterCode =
            dto.counterCode
              ?.trim()
              ?.uppercase()
              ?.ifBlank { null }
              ?.take(30),
          counterName =
            dto.counterName
              ?.trim()
              ?.ifBlank { null }
              ?.take(80),
        ),
      )
    return CashupView.from(saved)
  }

  @Transactional
  fun closeCashup(
    id: UUID,
    dto: CashupCloseDto,
    principal: SquamedPrincipal,
    hospitalId: UUID?,
  ): CashupView {
    val cashup = shiftCashupRepository.findById(id).orElseThrow { IllegalArgumentException("CASHUP_NOT_FOUND") }
    requireSameHospital(hospitalId, cashup.hospitalId)
    if (cashup.status != "OPEN") throw IllegalArgumentException("CASHUP_NOT_OPEN")
    if (dto.countedCashInr.compareTo(BigDecimal.ZERO) < 0) throw IllegalArgumentException("CASHUP_COUNT_INVALID")
    val now = Instant.now()
    val shiftPayments = paymentRepository.findByCashierForHospital(cashup.hospitalId, cashup.cashierId, cashup.openedAt, now)
    val methodTotals =
      shiftPayments
        .filter { it.status != "failed" }
        .groupBy { it.method }
        .mapValues { (_, rows) -> rows.fold(BigDecimal.ZERO) { acc, p -> acc + p.amountInr }.setScale(2, RoundingMode.HALF_UP) }
        .toSortedMap()
    val collected = methodTotals["cash"] ?: BigDecimal.ZERO
    val totalCollected = methodTotals.values.fold(BigDecimal.ZERO) { acc, value -> acc + value }.setScale(2, RoundingMode.HALF_UP)
    val expected = cashup.openingFloatInr.add(collected)
    val variance = dto.countedCashInr.subtract(expected)
    cashup.cashCollectedInr = collected
    cashup.totalCollectedInr = totalCollected
    cashup.countedCashInr = dto.countedCashInr
    cashup.varianceInr = variance
    cashup.status = "CLOSED"
    cashup.closedAt = now
    cashup.note = dto.note
    cashup.methodBreakdown =
      objectMapper.valueToTree<com.fasterxml.jackson.databind.JsonNode>(
        mapOf(
          "methods" to methodTotals,
          "totalCollectedInr" to totalCollected,
          "cashCollectedInr" to collected,
          "paymentCount" to shiftPayments.size,
        ),
      )
    val saved = shiftCashupRepository.save(cashup)
    // Drawer variance beyond the tolerance raises a task for the supervisor.
    if (variance.abs() > BigDecimal("50")) {
      taskService.createTask(
        TaskCreateDto(
          hospitalId = cashup.hospitalId,
          title = "Cash drawer variance $variance",
          description = "Cash-up ${cashup.id} closed with variance $variance (expected $expected, counted ${dto.countedCashInr})",
          priority = "high",
          relatedType = "CASHUP",
          relatedId = cashup.id,
        ),
        principal.userId,
      )
    }
    return CashupView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listCashups(hospitalId: UUID?): List<CashupView> = shiftCashupRepository.findAllForHospital(hospitalId).map { CashupView.from(it) }

  @Transactional(readOnly = true)
  fun dailyCollectionSplit(
    hospitalId: UUID,
    date: java.time.LocalDate,
    counterCode: String?,
  ): Map<String, Any?> {
    val zone = java.time.ZoneId.systemDefault()
    val from = date.atStartOfDay(zone).toInstant()
    val to = date.plusDays(1).atStartOfDay(zone).toInstant()
    val filterCounter = counterCode?.trim()?.uppercase()?.ifBlank { null }
    val payments =
      paymentRepository.findAllForPeriod(hospitalId, from, to).filter { payment ->
        payment.status != "failed" && (filterCounter == null || payment.counterCode.equals(filterCounter, ignoreCase = true))
      }
    val byCounter =
      payments
        .groupBy { it.counterCode?.uppercase() ?: "UNASSIGNED" }
        .map { (code, rows) ->
          val methodTotals =
            rows
              .groupBy { it.method }
              .mapValues { (_, list) -> list.fold(BigDecimal.ZERO) { acc, p -> acc + p.amountInr }.setScale(2, RoundingMode.HALF_UP) }
              .toSortedMap()
          mapOf(
            "counterCode" to code,
            "counterName" to (rows.firstOrNull()?.counterName ?: code),
            "paymentCount" to rows.size,
            "totalInr" to methodTotals.values.fold(BigDecimal.ZERO) { acc, v -> acc + v }.setScale(2, RoundingMode.HALF_UP),
            "methods" to methodTotals,
          )
        }.sortedBy { it["counterCode"].toString() }
    val methodTotals =
      payments
        .groupBy { it.method }
        .mapValues { (_, rows) -> rows.fold(BigDecimal.ZERO) { acc, p -> acc + p.amountInr }.setScale(2, RoundingMode.HALF_UP) }
        .toSortedMap()
    val grandTotal = methodTotals.values.fold(BigDecimal.ZERO) { acc, v -> acc + v }.setScale(2, RoundingMode.HALF_UP)
    val shifts =
      shiftCashupRepository
        .findAllForHospital(hospitalId)
        .filter { cashup ->
          val opened = cashup.openedAt.atZone(zone).toLocalDate()
          opened == date && (filterCounter == null || cashup.counterCode.equals(filterCounter, ignoreCase = true))
        }.map { CashupView.from(it) }
    return mapOf(
      "date" to date.toString(),
      "counterCode" to filterCounter,
      "counters" to byCounter,
      "methodTotals" to methodTotals,
      "paymentCount" to payments.size,
      "grandTotalInr" to grandTotal,
      "shifts" to shifts,
    )
  }

  @Transactional
  fun reconcile(
    dto: ReconRequestDto,
    hospitalId: UUID,
  ): ReconView {
    if (dto.method.isBlank()) throw IllegalArgumentException("RECON_METHOD_REQUIRED")
    val method = normalizeMethod(dto.method)
    if (!dto.periodEnd.isAfter(dto.periodStart)) throw IllegalArgumentException("RECON_PERIOD_INVALID")
    val recorded =
      paymentRepository
        .findForPeriod(hospitalId, method, dto.periodStart, dto.periodEnd)
        .fold(BigDecimal.ZERO) { acc, payment -> acc.add(payment.amountInr) }
    val variance = dto.statementTotalInr.subtract(recorded)
    val saved =
      reconStatementRepository.save(
        ReconStatement(
          hospitalId = hospitalId,
          method = method,
          periodStart = dto.periodStart,
          periodEnd = dto.periodEnd,
          statementTotalInr = dto.statementTotalInr,
          recordedTotalInr = recorded,
          varianceInr = variance,
          status = if (variance.compareTo(BigDecimal.ZERO) == 0) "MATCHED" else "VARIANCE",
        ),
      )
    return ReconView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listRecon(hospitalId: UUID?): List<ReconView> = reconStatementRepository.findAllForHospital(hospitalId).map { ReconView.from(it) }

  @Transactional
  fun refundPayment(
    paymentId: UUID,
    dto: RefundRequestDto,
    principal: SquamedPrincipal,
    hospitalId: UUID?,
  ): RefundView {
    val payment = paymentRepository.findById(paymentId).orElseThrow { IllegalArgumentException("PAYMENT_NOT_FOUND") }
    if (payment.status != "completed" && payment.status != "partially_refunded") {
      throw IllegalArgumentException("PAYMENT_NOT_REFUNDABLE")
    }
    if (dto.amountInr.compareTo(BigDecimal.ZERO) <= 0) throw IllegalArgumentException("REFUND_AMOUNT_INVALID")
    val alreadyRefunded =
      refundRepository
        .findByPaymentIdOrderByIssuedAtDesc(payment.id!!)
        .fold(BigDecimal.ZERO) { acc, refund -> acc.add(refund.amountInr) }
    val remaining = payment.amountInr.subtract(alreadyRefunded)
    if (dto.amountInr.compareTo(remaining) > 0) throw IllegalArgumentException("REFUND_EXCEEDS_PAYMENT")
    val reason = dto.reason.trim()
    if (reason.isEmpty()) throw IllegalArgumentException("REFUND_REASON_REQUIRED")
    val invoice = findInvoice(payment.invoiceId, hospitalId)
    // M18: the approval matrix decides which permission a refund of this size needs.
    val refundHospital = invoice.hospitalId ?: hospitalId ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")
    var refundRules = refundApprovalRuleRepository.findByHospitalIdAndIsActiveTrueOrderByMinAmountInrAsc(refundHospital)
    if (refundRules.isEmpty()) {
      refundRules =
        refundApprovalRuleRepository.saveAll(
          listOf(
            RefundApprovalRule(
              hospitalId = refundHospital,
              minAmountInr = BigDecimal.ZERO,
              maxAmountInr = BigDecimal("10000.00"),
              requiredPermission = "billing:approve:creditnote",
              level = 1,
            ),
            RefundApprovalRule(
              hospitalId = refundHospital,
              minAmountInr = BigDecimal("10000.01"),
              maxAmountInr = BigDecimal("50000.00"),
              requiredPermission = "billing:approve:discount",
              level = 2,
            ),
            RefundApprovalRule(
              hospitalId = refundHospital,
              minAmountInr = BigDecimal("50000.01"),
              requiredPermission = "finance:close:finance",
              level = 3,
            ),
          ),
        )
    }
    val requiredPermission =
      refundRules
        .firstOrNull { rule ->
          dto.amountInr >= rule.minAmountInr && (rule.maxAmountInr == null || dto.amountInr <= rule.maxAmountInr)
        }?.requiredPermission ?: "billing:approve:creditnote"
    if (!permissionEvaluator.check(principal, requiredPermission)) {
      throw IllegalArgumentException("REFUND_APPROVAL_REQUIRED")
    }
    val refund =
      refundRepository.save(
        Refund(
          hospitalId = invoice.hospitalId ?: hospitalId ?: throw IllegalArgumentException("HOSPITAL_REQUIRED"),
          paymentId = payment.id!!,
          invoiceId = payment.invoiceId,
          amountInr = dto.amountInr,
          reason = reason,
          issuedBy = principal.userId,
          issuedAt = Instant.now(),
        ),
      )
    payment.status = if (alreadyRefunded.add(dto.amountInr).compareTo(payment.amountInr) >= 0) "refunded" else "partially_refunded"
    paymentRepository.save(payment)
    invoice.amountPaidInr = invoice.amountPaidInr.subtract(dto.amountInr).coerceAtLeast(BigDecimal.ZERO)
    invoice.amountDueInr = invoice.totalInr.subtract(invoice.amountPaidInr).coerceAtLeast(BigDecimal.ZERO)
    invoice.status =
      when {
        invoice.amountDueInr.compareTo(BigDecimal.ZERO) <= 0 && invoice.amountPaidInr.compareTo(BigDecimal.ZERO) > 0 -> "paid"
        invoice.amountPaidInr.compareTo(BigDecimal.ZERO) > 0 -> "partial"
        invoice.status == "paid" -> "unpaid"
        else -> invoice.status
      }
    invoiceRepository.save(invoice)
    return RefundView.from(refund)
  }

  @Transactional(readOnly = true)
  fun listRefunds(hospitalId: UUID?): List<RefundView> = refundRepository.findAllForHospital(hospitalId).map { RefundView.from(it) }

  // Summarized double-entry export per day (payments in, invoices earned, refunds out).
  @Transactional(readOnly = true)
  fun journalExport(
    from: Instant,
    to: Instant,
    hospitalId: UUID?,
  ): JournalExportView {
    if (!to.isAfter(from)) throw IllegalArgumentException("JOURNAL_PERIOD_INVALID")
    val lines = mutableListOf<JournalLineView>()

    fun add(
      at: Instant,
      account: String,
      debit: BigDecimal,
      credit: BigDecimal,
    ) {
      if (debit.compareTo(BigDecimal.ZERO) == 0 && credit.compareTo(BigDecimal.ZERO) == 0) return
      lines += JournalLineView(at.toString().take(10), account, debit, credit)
    }

    paymentMethods.forEach { method ->
      val account = "CASH_" + method.uppercase() + "_IN"
      paymentRepository.findForPeriod(hospitalId, method, from, to).forEach { payment ->
        add(payment.receivedAt, account, payment.amountInr, BigDecimal.ZERO)
        add(payment.receivedAt, "RECEIVABLE", BigDecimal.ZERO, payment.amountInr)
      }
    }

    invoiceRepository
      .findAllForHospital(hospitalId)
      .filter { !it.issuedAt.isBefore(from) && it.issuedAt.isBefore(to) && it.status != "cancelled" }
      .forEach { invoice ->
        add(invoice.issuedAt, "RECEIVABLE", invoice.totalInr, BigDecimal.ZERO)
        add(invoice.issuedAt, "REVENUE", BigDecimal.ZERO, invoice.totalInr.subtract(invoice.taxInr))
        add(invoice.issuedAt, "TAX_PAYABLE", BigDecimal.ZERO, invoice.taxInr)
      }

    refundRepository.findAllForHospital(hospitalId).filter { !it.issuedAt.isBefore(from) && it.issuedAt.isBefore(to) }.forEach { refund ->
      val method =
        paymentRepository
          .findById(refund.paymentId)
          .orElse(null)
          ?.method
          ?.uppercase() ?: "CASH"
      add(refund.issuedAt, "REVENUE_REFUND", refund.amountInr, BigDecimal.ZERO)
      add(refund.issuedAt, "CASH_${method}_IN", BigDecimal.ZERO, refund.amountInr)
    }

    return JournalExportView(
      from = from,
      to = to,
      lines = lines,
      totalDebitInr = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.debitInr) },
      totalCreditInr = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.creditInr) },
    )
  }

  private fun nextInvoiceNumber(): String {
    val year = Year.now().value
    val prefix = "INV-$year-"
    val latest = invoiceRepository.findTopByInvoiceNumberStartingWithOrderByInvoiceNumberDesc(prefix)
    val sequence =
      latest
        ?.invoiceNumber
        ?.removePrefix(prefix)
        ?.toIntOrNull() ?: 0
    return String.format("%s%04d", prefix, sequence + 1)
  }
}
