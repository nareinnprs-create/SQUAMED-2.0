package com.squamed.core.billing.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.billing.api.ApplyPriceListRequest
import com.squamed.core.billing.api.CashierHandoverAckRequest
import com.squamed.core.billing.api.CashierHandoverRequest
import com.squamed.core.billing.api.DepositRefundRequest
import com.squamed.core.billing.api.DoctorPayoutGenerateRequest
import com.squamed.core.billing.api.DoctorPayoutPaymentRequest
import com.squamed.core.billing.api.DoctorPayoutRequest
import com.squamed.core.billing.api.DoctorShareRuleRequest
import com.squamed.core.billing.api.EWayBillCancelRequest
import com.squamed.core.billing.api.EWayBillRequest
import com.squamed.core.billing.api.FinalAuditApproveRequest
import com.squamed.core.billing.api.HsnSacRequest
import com.squamed.core.billing.api.PriceListItemRequest
import com.squamed.core.billing.api.PriceListRequest
import com.squamed.core.billing.api.ReconResolveRequest
import com.squamed.core.billing.api.RefundApprovalRuleRequest
import com.squamed.core.billing.api.SplitBillRequest
import com.squamed.core.billing.domain.BillingPriceList
import com.squamed.core.billing.domain.BillingPriceListItem
import com.squamed.core.billing.domain.CashierHandover
import com.squamed.core.billing.domain.DoctorPayout
import com.squamed.core.billing.domain.DoctorPayoutPayment
import com.squamed.core.billing.domain.DoctorShareRule
import com.squamed.core.billing.domain.EWayBill
import com.squamed.core.billing.domain.FinalBillAudit
import com.squamed.core.billing.domain.HsnSacCode
import com.squamed.core.billing.domain.RefundApprovalRule
import com.squamed.core.billing.domain.SplitBillAllocation
import com.squamed.core.billing.repository.BillingPriceListItemRepository
import com.squamed.core.billing.repository.BillingPriceListRepository
import com.squamed.core.billing.repository.CashierHandoverRepository
import com.squamed.core.billing.repository.ChargeRepository
import com.squamed.core.billing.repository.DepositRepository
import com.squamed.core.billing.repository.DoctorPayoutRepository
import com.squamed.core.billing.repository.DoctorShareRuleRepository
import com.squamed.core.billing.repository.EInvoiceSubmissionRepository
import com.squamed.core.billing.repository.EWayBillRepository
import com.squamed.core.billing.repository.FinalBillAuditRepository
import com.squamed.core.billing.repository.HospitalTaxProfileRepository
import com.squamed.core.billing.repository.HsnSacCodeRepository
import com.squamed.core.billing.repository.InvoiceLineRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.PaymentRepository
import com.squamed.core.billing.repository.ReconStatementRepository
import com.squamed.core.billing.repository.RefundApprovalRuleRepository
import com.squamed.core.billing.repository.RefundRepository
import com.squamed.core.billing.repository.ShiftCashupRepository
import com.squamed.core.billing.repository.SplitBillAllocationRepository
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.finance.domain.TdsRecord
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

data class PriceListView(
  val id: UUID?,
  val hospitalId: UUID,
  val payerId: UUID?,
  val payerClass: String?,
  val scheme: String?,
  val name: String,
  val effectiveFrom: LocalDate?,
  val effectiveTo: LocalDate?,
  val isActive: Boolean,
) {
  companion object {
    fun from(entity: BillingPriceList) =
      PriceListView(
        entity.id,
        entity.hospitalId,
        entity.payerId,
        entity.payerClass,
        entity.scheme,
        entity.name,
        entity.effectiveFrom,
        entity.effectiveTo,
        entity.isActive,
      )
  }
}

data class PriceListItemView(
  val id: UUID?,
  val priceListId: UUID,
  val code: String,
  val name: String,
  val category: String?,
  val procedureCode: String?,
  val packageId: UUID?,
  val priceInr: BigDecimal,
  val hsnSac: String?,
  val taxCategory: String,
  val isActive: Boolean,
) {
  companion object {
    fun from(entity: BillingPriceListItem) =
      PriceListItemView(
        entity.id,
        entity.priceListId,
        entity.code,
        entity.name,
        entity.category,
        entity.procedureCode,
        entity.packageId,
        entity.priceInr,
        entity.hsnSac,
        entity.taxCategory,
        entity.isActive,
      )
  }
}

data class PriceListDetailView(
  val list: PriceListView,
  val items: List<PriceListItemView>,
)

data class PriceResolutionView(
  val priceListId: UUID?,
  val priceListName: String,
  val code: String,
  val name: String,
  val priceInr: BigDecimal,
  val hsnSac: String?,
  val taxCategory: String,
  val procedureCode: String?,
)

data class DoctorShareRuleView(
  val id: UUID?,
  val hospitalId: UUID,
  val doctorId: UUID,
  val doctorName: String?,
  val serviceCode: String?,
  val category: String?,
  val sharePct: BigDecimal,
  val tdsPct: BigDecimal,
  val consultantGstin: String? = null,
  val gstRatePct: BigDecimal = BigDecimal.ZERO,
  val gstApplicable: Boolean = false,
  val isActive: Boolean,
) {
  companion object {
    fun from(entity: DoctorShareRule) =
      DoctorShareRuleView(
        entity.id,
        entity.hospitalId,
        entity.doctorId,
        entity.doctorName,
        entity.serviceCode,
        entity.category,
        entity.sharePct,
        entity.tdsPct,
        entity.consultantGstin,
        entity.gstRatePct,
        entity.gstApplicable,
        entity.isActive,
      )
  }
}

data class DoctorPayoutView(
  val id: UUID?,
  val hospitalId: UUID,
  val doctorId: UUID,
  val doctorName: String,
  val period: String?,
  val invoiceId: UUID?,
  val chargeId: UUID?,
  val grossAmountInr: BigDecimal,
  val sharePct: BigDecimal,
  val shareAmountInr: BigDecimal,
  val tdsPct: BigDecimal,
  val tdsAmountInr: BigDecimal,
  val netPayoutInr: BigDecimal,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val paidAt: Instant?,
  val note: String?,
  val sourceType: String = "MANUAL",
  val sourceId: UUID? = null,
  val consultationId: UUID? = null,
  val tdsSection: String = "194J",
  val consultantGstin: String? = null,
  val gstRatePct: BigDecimal = BigDecimal.ZERO,
  val gstAmountInr: BigDecimal = BigDecimal.ZERO,
  val tdsRecordId: UUID? = null,
) {
  companion object {
    fun from(entity: DoctorPayout) =
      DoctorPayoutView(
        entity.id,
        entity.hospitalId,
        entity.doctorId,
        entity.doctorName,
        entity.period,
        entity.invoiceId,
        entity.chargeId,
        entity.grossAmountInr,
        entity.sharePct,
        entity.shareAmountInr,
        entity.tdsPct,
        entity.tdsAmountInr,
        entity.netPayoutInr,
        entity.status,
        entity.approvedBy,
        entity.approvedAt,
        entity.paidAt,
        entity.note,
        entity.sourceType,
        entity.sourceId,
        entity.consultationId,
        entity.tdsSection,
        entity.consultantGstin,
        entity.gstRatePct,
        entity.gstAmountInr,
        entity.tdsRecordId,
      )
  }
}

data class DoctorPayoutPaymentView(
  val id: UUID?,
  val payoutId: UUID,
  val hospitalId: UUID,
  val amountInr: BigDecimal,
  val method: String,
  val reference: String?,
  val paidOn: LocalDate,
  val note: String?,
  val paidBy: UUID?,
) {
  companion object {
    fun from(entity: com.squamed.core.billing.domain.DoctorPayoutPayment) =
      DoctorPayoutPaymentView(
        entity.id,
        entity.payoutId,
        entity.hospitalId,
        entity.amountInr,
        entity.method,
        entity.reference,
        entity.paidOn,
        entity.note,
        entity.paidBy,
      )
  }
}

data class SplitBillAllocationView(
  val id: UUID?,
  val invoiceId: UUID,
  val payerType: String,
  val payerName: String?,
  val payerId: UUID?,
  val amountInr: BigDecimal,
  val percentage: BigDecimal?,
  val status: String,
  val note: String?,
) {
  companion object {
    fun from(entity: SplitBillAllocation) =
      SplitBillAllocationView(
        entity.id,
        entity.invoiceId,
        entity.payerType,
        entity.payerName,
        entity.payerId,
        entity.amountInr,
        entity.percentage,
        entity.status,
        entity.note,
      )
  }
}

data class FinalBillAuditView(
  val id: UUID?,
  val invoiceId: UUID,
  val status: String,
  val score: Int,
  val findings: JsonNode,
  val checklist: JsonNode,
  val auditedBy: UUID?,
  val auditedAt: Instant,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val note: String?,
) {
  companion object {
    fun from(entity: FinalBillAudit) =
      FinalBillAuditView(
        entity.id,
        entity.invoiceId,
        entity.status,
        entity.score,
        entity.findings,
        entity.checklist,
        entity.auditedBy,
        entity.auditedAt,
        entity.approvedBy,
        entity.approvedAt,
        entity.note,
      )
  }
}

data class RefundApprovalRuleView(
  val id: UUID?,
  val hospitalId: UUID,
  val minAmountInr: BigDecimal,
  val maxAmountInr: BigDecimal?,
  val requiredPermission: String,
  val level: Int,
  val isActive: Boolean,
) {
  companion object {
    fun from(entity: RefundApprovalRule) =
      RefundApprovalRuleView(
        entity.id,
        entity.hospitalId,
        entity.minAmountInr,
        entity.maxAmountInr,
        entity.requiredPermission,
        entity.level,
        entity.isActive,
      )
  }
}

data class CashierHandoverView(
  val id: UUID?,
  val hospitalId: UUID,
  val cashupId: UUID?,
  val fromCashierId: UUID,
  val toCashierId: UUID,
  val cashHandedInr: BigDecimal,
  val denominations: JsonNode?,
  val status: String,
  val handedAt: Instant,
  val acknowledgedAt: Instant?,
  val note: String?,
) {
  companion object {
    fun from(entity: CashierHandover) =
      CashierHandoverView(
        entity.id,
        entity.hospitalId,
        entity.cashupId,
        entity.fromCashierId,
        entity.toCashierId,
        entity.cashHandedInr,
        entity.denominations,
        entity.status,
        entity.handedAt,
        entity.acknowledgedAt,
        entity.note,
      )
  }
}

data class EWayBillView(
  val id: UUID?,
  val hospitalId: UUID,
  val invoiceId: UUID,
  val ewayBillNo: String?,
  val transporterName: String?,
  val transporterGstin: String?,
  val vehicleNo: String?,
  val distanceKm: Int?,
  val supplyType: String,
  val documentNo: String,
  val documentDate: LocalDate,
  val taxableValueInr: BigDecimal,
  val totalValueInr: BigDecimal,
  val status: String,
  val validUntil: Instant?,
  val payload: JsonNode?,
  val generatedAt: Instant,
  val cancelledAt: Instant?,
  val cancelReason: String?,
) {
  companion object {
    fun from(entity: EWayBill) =
      EWayBillView(
        entity.id,
        entity.hospitalId,
        entity.invoiceId,
        entity.ewayBillNo,
        entity.transporterName,
        entity.transporterGstin,
        entity.vehicleNo,
        entity.distanceKm,
        entity.supplyType,
        entity.documentNo,
        entity.documentDate,
        entity.taxableValueInr,
        entity.totalValueInr,
        entity.status,
        entity.validUntil,
        entity.payload,
        entity.generatedAt,
        entity.cancelledAt,
        entity.cancelReason,
      )
  }
}

data class HsnSacView(
  val id: UUID?,
  val code: String,
  val description: String,
  val codeType: String,
  val gstRatePct: BigDecimal,
  val isExempt: Boolean,
  val isActive: Boolean,
) {
  companion object {
    fun from(entity: HsnSacCode) =
      HsnSacView(
        entity.id,
        entity.code,
        entity.description,
        entity.codeType,
        entity.gstRatePct,
        entity.isExempt,
        entity.isActive,
      )
  }
}

@Service
class RcmService(
  private val priceListRepository: BillingPriceListRepository,
  private val priceListItemRepository: BillingPriceListItemRepository,
  private val doctorShareRuleRepository: DoctorShareRuleRepository,
  private val doctorPayoutRepository: DoctorPayoutRepository,
  private val splitBillAllocationRepository: SplitBillAllocationRepository,
  private val finalBillAuditRepository: FinalBillAuditRepository,
  private val refundApprovalRuleRepository: RefundApprovalRuleRepository,
  private val cashierHandoverRepository: CashierHandoverRepository,
  private val ewayBillRepository: EWayBillRepository,
  private val hsnSacCodeRepository: HsnSacCodeRepository,
  private val invoiceRepository: InvoiceRepository,
  private val invoiceLineRepository: InvoiceLineRepository,
  private val chargeRepository: ChargeRepository,
  private val paymentRepository: PaymentRepository,
  private val refundRepository: RefundRepository,
  private val hospitalTaxProfileRepository: HospitalTaxProfileRepository,
  private val eInvoiceSubmissionRepository: EInvoiceSubmissionRepository,
  private val depositRepository: DepositRepository,
  private val reconStatementRepository: ReconStatementRepository,
  private val shiftCashupRepository: ShiftCashupRepository,
  private val doctorPayoutPaymentRepository: com.squamed.core.billing.repository.DoctorPayoutPaymentRepository,
  private val tdsRecordRepository: com.squamed.core.finance.repository.TdsRecordRepository,
  private val jdbcTemplate: org.springframework.jdbc.core.JdbcTemplate,
  private val objectMapper: ObjectMapper,
) {
  private val money = BigDecimal("0.01")
  private val periodRegex = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
  private val payerTypes = setOf("PATIENT", "INSURANCE", "SCHEME", "CORPORATE", "TPA", "GOVERNMENT", "OTHER")
  private val taxCategories = setOf("EXEMPT_SERVICE", "GOODS_GST_5", "GOODS_GST_12")

  private fun invoice(
    id: UUID,
    hospitalId: UUID?,
  ): com.squamed.core.billing.domain.Invoice {
    val inv = invoiceRepository.findById(id).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
    requireSameHospital(hospitalId, inv.hospitalId)
    return inv
  }

  // -- M16 price lists -------------------------------------------------------

  @Transactional
  fun createPriceList(
    request: PriceListRequest,
    hospitalId: UUID,
  ): PriceListView {
    val name = request.name.trim()
    if (name.isEmpty()) throw IllegalArgumentException("PRICE_LIST_NAME_REQUIRED")
    if (priceListRepository.findByHospitalIdAndName(hospitalId, name) != null) {
      throw IllegalArgumentException("PRICE_LIST_EXISTS")
    }
    if (request.effectiveFrom != null && request.effectiveTo != null && request.effectiveTo.isBefore(request.effectiveFrom)) {
      throw IllegalArgumentException("PRICE_LIST_DATES_INVALID")
    }
    val saved =
      priceListRepository.save(
        BillingPriceList(
          hospitalId = hospitalId,
          payerId = request.payerId,
          payerClass =
            request.payerClass
              ?.trim()
              ?.lowercase()
              ?.ifBlank { null },
          scheme =
            request.scheme
              ?.trim()
              ?.uppercase()
              ?.ifBlank { null },
          name = name,
          effectiveFrom = request.effectiveFrom,
          effectiveTo = request.effectiveTo,
          isActive = request.isActive,
        ),
      )
    return PriceListView.from(saved)
  }

  @Transactional
  fun updatePriceList(
    id: UUID,
    request: PriceListRequest,
    hospitalId: UUID,
  ): PriceListView {
    val list =
      priceListRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PRICE_LIST_NOT_FOUND")
    val name = request.name.trim()
    if (name.isEmpty()) throw IllegalArgumentException("PRICE_LIST_NAME_REQUIRED")
    val duplicate = priceListRepository.findByHospitalIdAndName(hospitalId, name)
    if (duplicate != null && duplicate.id != id) throw IllegalArgumentException("PRICE_LIST_EXISTS")
    if (request.effectiveFrom != null && request.effectiveTo != null && request.effectiveTo.isBefore(request.effectiveFrom)) {
      throw IllegalArgumentException("PRICE_LIST_DATES_INVALID")
    }
    list.name = name
    list.payerId = request.payerId
    list.payerClass =
      request.payerClass
        ?.trim()
        ?.lowercase()
        ?.ifBlank { null }
    list.scheme =
      request.scheme
        ?.trim()
        ?.uppercase()
        ?.ifBlank { null }
    list.effectiveFrom = request.effectiveFrom
    list.effectiveTo = request.effectiveTo
    list.isActive = request.isActive
    return PriceListView.from(priceListRepository.save(list))
  }

  @Transactional
  fun updatePriceListItem(
    priceListId: UUID,
    itemId: UUID,
    request: PriceListItemRequest,
    hospitalId: UUID,
  ): PriceListItemView {
    priceListRepository.findByIdAndHospitalId(priceListId, hospitalId)
      ?: throw IllegalArgumentException("PRICE_LIST_NOT_FOUND")
    val item =
      priceListItemRepository.findByIdAndPriceListId(itemId, priceListId)
        ?: throw IllegalArgumentException("PRICE_LIST_ITEM_NOT_FOUND")
    val code = request.code.trim()
    if (code.isEmpty() || request.name.isBlank()) throw IllegalArgumentException("PRICE_LIST_ITEM_INCOMPLETE")
    if (request.priceInr.signum() < 0) throw IllegalArgumentException("PRICE_LIST_PRICE_INVALID")
    val duplicate = priceListItemRepository.findByPriceListIdAndCode(priceListId, code)
    if (duplicate != null && duplicate.id != itemId) throw IllegalArgumentException("PRICE_LIST_ITEM_EXISTS")
    val taxCategory = (request.taxCategory ?: "EXEMPT_SERVICE").trim().uppercase()
    if (taxCategory !in taxCategories) throw IllegalArgumentException("TAX_CATEGORY_INVALID")
    item.code = code
    item.name = request.name.trim()
    item.category = request.category?.trim()?.ifBlank { null }
    item.procedureCode = request.procedureCode?.trim()?.ifBlank { null }
    item.packageId = request.packageId
    item.priceInr = request.priceInr.setScale(2, RoundingMode.HALF_UP)
    item.hsnSac = request.hsnSac?.trim()?.ifBlank { null }
    item.taxCategory = taxCategory
    item.isActive = request.isActive
    return PriceListItemView.from(priceListItemRepository.save(item))
  }

  @Transactional
  fun deletePriceListItem(
    priceListId: UUID,
    itemId: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> {
    priceListRepository.findByIdAndHospitalId(priceListId, hospitalId)
      ?: throw IllegalArgumentException("PRICE_LIST_NOT_FOUND")
    val item =
      priceListItemRepository.findByIdAndPriceListId(itemId, priceListId)
        ?: throw IllegalArgumentException("PRICE_LIST_ITEM_NOT_FOUND")
    priceListItemRepository.delete(item)
    return mapOf("deleted" to true, "id" to itemId)
  }

  @Transactional
  fun applyPriceList(
    invoiceId: UUID,
    request: ApplyPriceListRequest,
    hospitalId: UUID,
  ): Map<String, Any?> {
    val inv = invoice(invoiceId, hospitalId)
    if (inv.status == "cancelled") throw IllegalArgumentException("INVOICE_CANCELLED")
    val hid = inv.hospitalId ?: hospitalId
    val list =
      if (request.priceListId != null) {
        priceListRepository.findByIdAndHospitalId(request.priceListId, hid)
          ?: throw IllegalArgumentException("PRICE_LIST_NOT_FOUND")
      } else {
        val today = LocalDate.now()
        priceListRepository
          .findByHospitalIdOrderByNameAsc(hid)
          .filter { candidate ->
            candidate.isActive &&
              (request.payerId == null || candidate.payerId == null || candidate.payerId == request.payerId) &&
              (request.payerClass == null || candidate.payerClass == null || candidate.payerClass.equals(request.payerClass, ignoreCase = true)) &&
              (request.scheme == null || candidate.scheme == null || candidate.scheme.equals(request.scheme, ignoreCase = true)) &&
              (candidate.effectiveFrom == null || !today.isBefore(candidate.effectiveFrom)) &&
              (candidate.effectiveTo == null || !today.isAfter(candidate.effectiveTo))
          }.sortedByDescending { candidate ->
            var score = 0
            if (request.payerId != null && candidate.payerId == request.payerId) score += 4
            if (!request.payerClass.isNullOrBlank() && candidate.payerClass.equals(request.payerClass, ignoreCase = true)) score += 2
            if (!request.scheme.isNullOrBlank() && candidate.scheme.equals(request.scheme, ignoreCase = true)) score += 2
            score
          }.firstOrNull()
          ?: throw IllegalArgumentException("PRICE_LIST_NOT_FOUND")
      }
    if (!list.isActive) throw IllegalArgumentException("PRICE_LIST_INACTIVE")
    val items = priceListItemRepository.findByPriceListIdOrderByCodeAsc(list.id!!).filter { it.isActive }
    if (items.isEmpty()) throw IllegalArgumentException("PRICE_LIST_EMPTY")
    val lines = invoiceLineRepository.findByInvoiceId(invoiceId)
    var changed = 0
    var newSubtotal = BigDecimal.ZERO
    lines.forEach { line ->
      val charge = line.chargeId?.let { chargeRepository.findById(it).orElse(null) }
      val chargeCode = charge?.chargeCode?.trim()
      val match =
        items.firstOrNull { item ->
          (chargeCode != null && (item.code.equals(chargeCode, ignoreCase = true) || item.procedureCode?.equals(chargeCode, ignoreCase = true) == true)) ||
            item.name.equals(line.description, ignoreCase = true) ||
            item.code.equals(line.description, ignoreCase = true)
        }
      if (match != null && line.unitPriceInr.compareTo(match.priceInr) != 0) {
        line.unitPriceInr = match.priceInr
        line.totalInr = match.priceInr.multiply(BigDecimal.valueOf(line.quantity.toLong())).setScale(2, RoundingMode.HALF_UP)
        if (match.hsnSac != null) line.hsnCode = match.hsnSac
        invoiceLineRepository.save(line)
        changed++
      }
      newSubtotal = newSubtotal.add(line.totalInr)
    }
    val newTotal =
      newSubtotal
        .subtract(inv.discountInr)
        .add(inv.taxInr)
        .coerceAtLeast(BigDecimal.ZERO)
        .setScale(2, RoundingMode.HALF_UP)
    inv.subtotalInr = newSubtotal.setScale(2, RoundingMode.HALF_UP)
    inv.totalInr = newTotal
    inv.amountDueInr = newTotal.subtract(inv.amountPaidInr).coerceAtLeast(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    inv.status =
      when {
        inv.amountDueInr.signum() <= 0 && inv.amountPaidInr.signum() > 0 -> "paid"
        inv.amountPaidInr.signum() > 0 -> "partial"
        inv.status == "paid" -> "unpaid"
        else -> inv.status
      }
    invoiceRepository.save(inv)
    return mapOf(
      "invoiceId" to invoiceId,
      "priceListId" to list.id,
      "priceListName" to list.name,
      "linesChanged" to changed,
      "subtotalInr" to inv.subtotalInr,
      "totalInr" to inv.totalInr,
      "amountDueInr" to inv.amountDueInr,
    )
  }

  @Transactional(readOnly = true)
  fun validatePackage(
    hospitalId: UUID,
    packageCode: String,
    schemeCode: String?,
    stateCode: String?,
    amountInr: BigDecimal?,
  ): Map<String, Any?> {
    val code = packageCode.trim()
    if (code.isEmpty()) throw IllegalArgumentException("PACKAGE_CODE_REQUIRED")
    val scheme = schemeCode?.trim()?.uppercase()?.ifBlank { null }
    val state = stateCode?.trim()?.uppercase()?.ifBlank { null }
    val pkg =
      jdbcTemplate
        .queryForList(
          "select id, code, name, scheme, inclusions, exclusions, is_active from billing.billing_package " +
            "where upper(code) = upper(?) and (hospital_id = ? or hospital_id is null) order by hospital_id nulls last limit 1",
          code,
          hospitalId,
        ).firstOrNull()
        ?: return mapOf("packageCode" to code, "valid" to false, "issues" to listOf("PACKAGE_NOT_FOUND"))
    val packageId = pkg["id"] as UUID
    val versionPrice =
      jdbcTemplate
        .queryForList(
          "select price_qar from billing.package_version where package_id = ? and is_active = true order by package_version desc limit 1",
          packageId,
        ).firstOrNull()
        ?.get("price_qar")
        ?.let { (it as? BigDecimal) ?: BigDecimal(it.toString()) }
    val price = (amountInr ?: versionPrice ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    val rule =
      if (scheme == null) {
        null
      } else {
        val stateFilter = if (state != null) "and (state_code is null or upper(state_code) = upper(?)) " else "and state_code is null "
        val ruleParams = mutableListOf<Any>()
        ruleParams += hospitalId
        ruleParams += scheme
        ruleParams += code
        if (state != null) ruleParams += state
        jdbcTemplate
          .queryForList(
            "select id, rate_ceiling_qar, state_code, package_code from insurance.scheme_rule " +
              "where hospital_id = ? and scheme_code = ? and is_active = true " +
              "and (package_code is null or upper(package_code) = upper(?)) " +
              stateFilter +
              "order by (case when package_code is not null then 4 else 0 end) + (case when state_code is not null then 2 else 0 end) desc limit 1",
            *ruleParams.toTypedArray(),
          ).firstOrNull()
      }
    val ceiling = rule?.get("rate_ceiling_qar")?.let { (it as? BigDecimal) ?: BigDecimal(it.toString()) }
    val within = ceiling == null || price <= ceiling
    val inclusions = pkg["inclusions"]?.toString()?.trim().orEmpty()
    val exclusions = pkg["exclusions"]?.toString()?.trim().orEmpty()
    val packageScheme = pkg["scheme"]?.toString()?.trim().orEmpty()
    val issues = mutableListOf<String>()
    if (pkg["is_active"] != true) issues += "PACKAGE_INACTIVE"
    if (inclusions.isEmpty()) issues += "INCLUSIONS_MISSING"
    if (exclusions.isEmpty()) issues += "EXCLUSIONS_MISSING"
    if (!within) issues += "EXCEEDS_SCHEME_CEILING"
    if (scheme != null && packageScheme.isNotEmpty() && !packageScheme.equals(scheme, ignoreCase = true)) {
      issues += "PACKAGE_SCHEME_MISMATCH"
    }
    return mapOf(
      "packageId" to packageId,
      "packageCode" to pkg["code"],
      "packageName" to pkg["name"],
      "packageScheme" to pkg["scheme"],
      "schemeCode" to scheme,
      "stateCode" to state,
      "packagePriceInr" to versionPrice?.setScale(2, RoundingMode.HALF_UP),
      "effectivePriceInr" to price,
      "rateCeilingInr" to ceiling?.setScale(2, RoundingMode.HALF_UP),
      "withinCeiling" to within,
      "hasInclusions" to inclusions.isNotEmpty(),
      "hasExclusions" to exclusions.isNotEmpty(),
      "valid" to issues.isEmpty(),
      "issues" to issues,
    )
  }

  @Transactional(readOnly = true)
  fun listPriceLists(hospitalId: UUID): List<PriceListDetailView> =
    priceListRepository.findByHospitalIdOrderByNameAsc(hospitalId).map { list ->
      PriceListDetailView(
        PriceListView.from(list),
        priceListItemRepository.findByPriceListIdOrderByCodeAsc(list.id!!).map { PriceListItemView.from(it) },
      )
    }

  @Transactional
  fun addPriceListItem(
    priceListId: UUID,
    request: PriceListItemRequest,
    hospitalId: UUID,
  ): PriceListItemView {
    val list =
      priceListRepository.findByIdAndHospitalId(priceListId, hospitalId)
        ?: throw IllegalArgumentException("PRICE_LIST_NOT_FOUND")
    val code = request.code.trim()
    if (code.isEmpty() || request.name.isBlank()) throw IllegalArgumentException("PRICE_LIST_ITEM_INCOMPLETE")
    if (request.priceInr.signum() < 0) throw IllegalArgumentException("PRICE_LIST_PRICE_INVALID")
    val taxCategory = (request.taxCategory ?: "EXEMPT_SERVICE").trim().uppercase()
    if (taxCategory !in taxCategories) throw IllegalArgumentException("TAX_CATEGORY_INVALID")
    val existing = priceListItemRepository.findByPriceListIdAndCode(list.id!!, code)
    val item = existing ?: BillingPriceListItem(priceListId = list.id!!, code = code, name = request.name.trim())
    item.name = request.name.trim()
    item.category = request.category?.trim()?.ifBlank { null }
    item.procedureCode = request.procedureCode?.trim()?.ifBlank { null }
    item.packageId = request.packageId
    item.priceInr = request.priceInr.setScale(2, RoundingMode.HALF_UP)
    item.hsnSac = request.hsnSac?.trim()?.ifBlank { null }
    item.taxCategory = taxCategory
    item.isActive = request.isActive
    return PriceListItemView.from(priceListItemRepository.save(item))
  }

  @Transactional(readOnly = true)
  fun resolvePrice(
    hospitalId: UUID,
    payerId: UUID?,
    payerClass: String?,
    scheme: String?,
    code: String,
  ): PriceResolutionView? {
    val normalizedCode = code.trim()
    if (normalizedCode.isEmpty()) throw IllegalArgumentException("PRICE_LOOKUP_CODE_REQUIRED")
    val today = LocalDate.now()
    val lists =
      priceListRepository
        .findByHospitalIdOrderByNameAsc(hospitalId)
        .filter { list ->
          list.isActive &&
            (payerId == null || list.payerId == null || list.payerId == payerId) &&
            (payerClass == null || list.payerClass == null || list.payerClass.equals(payerClass, ignoreCase = true)) &&
            (scheme == null || list.scheme == null || list.scheme.equals(scheme, ignoreCase = true)) &&
            (list.effectiveFrom == null || !today.isBefore(list.effectiveFrom)) &&
            (list.effectiveTo == null || !today.isAfter(list.effectiveTo))
        }.sortedByDescending { list ->
          var score = 0
          if (payerId != null && list.payerId == payerId) score += 4
          if (!payerClass.isNullOrBlank() && list.payerClass.equals(payerClass, ignoreCase = true)) score += 2
          if (!scheme.isNullOrBlank() && list.scheme.equals(scheme, ignoreCase = true)) score += 2
          if (list.payerId == null && list.payerClass == null && list.scheme == null) score += 1
          score
        }
    for (list in lists) {
      val item = priceListItemRepository.findByPriceListIdAndCode(list.id!!, normalizedCode)
      if (item != null && item.isActive) {
        return PriceResolutionView(
          priceListId = list.id,
          priceListName = list.name,
          code = item.code,
          name = item.name,
          priceInr = item.priceInr,
          hsnSac = item.hsnSac,
          taxCategory = item.taxCategory,
          procedureCode = item.procedureCode,
        )
      }
    }
    return null
  }

  // -- M18 doctor share rules + payouts -------------------------------------

  @Transactional
  fun createDoctorShareRule(
    request: DoctorShareRuleRequest,
    hospitalId: UUID,
  ): DoctorShareRuleView {
    if (request.sharePct.signum() < 0 || request.sharePct > BigDecimal("100")) {
      throw IllegalArgumentException("PAYOUT_SHARE_PCT_INVALID")
    }
    if (request.tdsPct.signum() < 0 || request.tdsPct > BigDecimal("100")) {
      throw IllegalArgumentException("PAYOUT_TDS_PCT_INVALID")
    }
    if (request.gstRatePct.signum() < 0 || request.gstRatePct > BigDecimal("100")) {
      throw IllegalArgumentException("PAYOUT_GST_RATE_INVALID")
    }
    val gstin =
      request.consultantGstin
        ?.trim()
        ?.uppercase()
        ?.ifBlank { null }
    if (gstin != null && !Regex("^[0-9A-Z]{15}$").matches(gstin)) throw IllegalArgumentException("PAYOUT_GSTIN_INVALID")
    val saved =
      doctorShareRuleRepository.save(
        DoctorShareRule(
          hospitalId = hospitalId,
          doctorId = request.doctorId,
          doctorName = request.doctorName?.trim()?.ifBlank { null },
          serviceCode = request.serviceCode?.trim()?.ifBlank { null },
          category = request.category?.trim()?.ifBlank { null },
          sharePct = request.sharePct,
          tdsPct = request.tdsPct,
          consultantGstin = gstin,
          gstRatePct = request.gstRatePct.setScale(2, RoundingMode.HALF_UP),
          gstApplicable = request.gstApplicable,
          isActive = request.isActive,
        ),
      )
    return DoctorShareRuleView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listDoctorShareRules(hospitalId: UUID): List<DoctorShareRuleView> =
    doctorShareRuleRepository.findByHospitalIdOrderByDoctorNameAsc(hospitalId).map { DoctorShareRuleView.from(it) }

  private fun computePayoutAmounts(
    grossInput: BigDecimal,
    sharePct: BigDecimal,
    tdsPct: BigDecimal,
    gstPct: BigDecimal,
    gstApplicable: Boolean,
  ): Triple<BigDecimal, BigDecimal, BigDecimal> {
    val gross = grossInput.setScale(2, RoundingMode.HALF_UP)
    val shareAmount = gross.multiply(sharePct).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
    val tdsAmount = shareAmount.multiply(tdsPct).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
    val gstAmount =
      if (gstApplicable && gstPct.signum() > 0) {
        shareAmount.multiply(gstPct).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
      } else {
        BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
      }
    return Triple(shareAmount, tdsAmount, gstAmount)
  }

  @Transactional
  fun createDoctorPayout(
    request: DoctorPayoutRequest,
    hospitalId: UUID,
  ): DoctorPayoutView {
    if (request.grossAmountInr.signum() < 0) throw IllegalArgumentException("PAYOUT_GROSS_INVALID")
    if (!request.period.isNullOrBlank() && !periodRegex.matches(request.period)) {
      throw IllegalArgumentException("PAYOUT_PERIOD_INVALID")
    }
    request.invoiceId?.let { invoice(it, hospitalId) }
    request.chargeId?.let { chargeId ->
      val charge = chargeRepository.findById(chargeId).orElseThrow { IllegalArgumentException("CHARGE_NOT_FOUND") }
      requireSameHospital(hospitalId, charge.hospitalId)
    }
    val rule =
      if (request.sharePct == null) {
        val rules = doctorShareRuleRepository.findByHospitalIdAndDoctorIdAndIsActiveTrue(hospitalId, request.doctorId)
        rules.firstOrNull { request.serviceCode != null && it.serviceCode.equals(request.serviceCode, ignoreCase = true) }
          ?: rules.firstOrNull { request.category != null && it.category.equals(request.category, ignoreCase = true) }
          ?: rules.firstOrNull { it.serviceCode == null && it.category == null }
          ?: rules.firstOrNull()
          ?: throw IllegalArgumentException("PAYOUT_RULE_REQUIRED")
      } else {
        null
      }
    val sharePct = (request.sharePct ?: rule!!.sharePct).setScale(2, RoundingMode.HALF_UP)
    val tdsPct = (request.tdsPct ?: rule?.tdsPct ?: BigDecimal("10")).setScale(2, RoundingMode.HALF_UP)
    val gstApplicable = request.gstApplicable ?: rule?.gstApplicable ?: false
    val gstPct = (request.gstRatePct ?: rule?.gstRatePct ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    val gstin =
      request.consultantGstin
        ?.trim()
        ?.uppercase()
        ?.ifBlank { null } ?: rule?.consultantGstin
    if (sharePct.signum() < 0 || sharePct > BigDecimal("100")) throw IllegalArgumentException("PAYOUT_SHARE_PCT_INVALID")
    if (tdsPct.signum() < 0 || tdsPct > BigDecimal("100")) throw IllegalArgumentException("PAYOUT_TDS_PCT_INVALID")
    if (gstPct.signum() < 0 || gstPct > BigDecimal("100")) throw IllegalArgumentException("PAYOUT_GST_RATE_INVALID")
    val section = (request.tdsSection ?: "194J").trim().uppercase().ifBlank { "194J" }
    if (section != "194J") throw IllegalArgumentException("PAYOUT_TDS_SECTION_UNSUPPORTED")
    val (shareAmount, tdsAmount, gstAmount) = computePayoutAmounts(request.grossAmountInr, sharePct, tdsPct, gstPct, gstApplicable)
    val net = shareAmount.subtract(tdsAmount).add(gstAmount).coerceAtLeast(BigDecimal.ZERO)
    val doctorName = request.doctorName?.trim()?.ifBlank { null } ?: rule?.doctorName ?: "Doctor"
    val saved =
      doctorPayoutRepository.save(
        DoctorPayout(
          hospitalId = hospitalId,
          doctorId = request.doctorId,
          doctorName = doctorName,
          period = request.period?.trim()?.ifBlank { null },
          invoiceId = request.invoiceId,
          chargeId = request.chargeId,
          consultationId = request.consultationId,
          grossAmountInr = request.grossAmountInr.setScale(2, RoundingMode.HALF_UP),
          sharePct = sharePct,
          shareAmountInr = shareAmount,
          tdsPct = tdsPct,
          tdsAmountInr = tdsAmount,
          netPayoutInr = net,
          sourceType = "MANUAL",
          tdsSection = section,
          consultantGstin = gstin,
          gstRatePct = gstPct,
          gstAmountInr = gstAmount,
          note = request.note?.trim()?.ifBlank { null },
        ),
      )
    return DoctorPayoutView.from(saved)
  }

  // Automatic payout drafts from invoices, paid amounts or consultation charges; idempotent per charge/source.
  @Transactional
  fun generateDoctorPayouts(
    request: DoctorPayoutGenerateRequest,
    hospitalId: UUID,
  ): Map<String, Any?> {
    val basis =
      request.basis
        .trim()
        .uppercase()
        .ifBlank { "INVOICE" }
    if (basis !in setOf("INVOICE", "PAYMENT", "CONSULTATION")) throw IllegalArgumentException("PAYOUT_BASIS_INVALID")
    val today = LocalDate.now()
    val period = request.period?.trim()?.ifBlank { null }
    val from: LocalDate
    val to: LocalDate
    if (request.from != null || request.to != null) {
      from = request.from ?: request.to!!
      to = request.to ?: request.from!!
      if (to.isBefore(from)) throw IllegalArgumentException("PAYOUT_PERIOD_INVALID")
    } else if (period != null) {
      if (!periodRegex.matches(period)) throw IllegalArgumentException("PAYOUT_PERIOD_INVALID")
      val start = LocalDate.parse("$period-01")
      from = start
      to = start.plusMonths(1).minusDays(1)
    } else {
      val start = today.withDayOfMonth(1)
      from = start
      to = start.plusMonths(1).minusDays(1)
    }
    val resolvedPeriod = period ?: String.format("%04d-%02d", from.year, from.monthValue)
    val generated = mutableListOf<DoctorPayoutView>()
    val skipped = mutableListOf<Map<String, Any?>>()
    var duplicateCount = 0

    fun processRow(
      sourceType: String,
      sourceId: UUID,
      invoiceId: UUID?,
      chargeId: UUID?,
      consultationId: UUID?,
      doctorId: UUID,
      serviceCode: String?,
      category: String?,
      gross: BigDecimal,
    ) {
      if (gross.signum() <= 0) return
      if (request.doctorId != null && doctorId != request.doctorId) return
      val existingBySource =
        doctorPayoutRepository.findByHospitalIdAndSourceTypeAndSourceIdAndDoctorId(hospitalId, sourceType, sourceId, doctorId)
      if (existingBySource != null) {
        duplicateCount++
        return
      }
      if (chargeId != null && doctorPayoutRepository.findByHospitalIdAndChargeIdAndDoctorId(hospitalId, chargeId, doctorId).isNotEmpty()) {
        duplicateCount++
        return
      }
      val rules = doctorShareRuleRepository.findByHospitalIdAndDoctorIdAndIsActiveTrue(hospitalId, doctorId)
      val rule =
        rules.firstOrNull { serviceCode != null && it.serviceCode?.equals(serviceCode, ignoreCase = true) == true }
          ?: rules.firstOrNull { category != null && it.category?.equals(category, ignoreCase = true) == true }
          ?: rules.firstOrNull { it.serviceCode == null && it.category == null }
          ?: rules.firstOrNull()
      if (rule == null) {
        skipped += mapOf("doctorId" to doctorId, "reason" to "PAYOUT_RULE_MISSING", "sourceId" to sourceId, "grossAmountInr" to gross)
        return
      }
      val sharePct = rule.sharePct.setScale(2, RoundingMode.HALF_UP)
      val tdsPct = rule.tdsPct.setScale(2, RoundingMode.HALF_UP)
      val gstPct = rule.gstRatePct.setScale(2, RoundingMode.HALF_UP)
      val (shareAmount, tdsAmount, gstAmount) = computePayoutAmounts(gross, sharePct, tdsPct, gstPct, rule.gstApplicable)
      val net = shareAmount.subtract(tdsAmount).add(gstAmount).coerceAtLeast(BigDecimal.ZERO)
      val saved =
        doctorPayoutRepository.save(
          DoctorPayout(
            hospitalId = hospitalId,
            doctorId = doctorId,
            doctorName = rule.doctorName ?: doctorName(doctorId) ?: "Doctor",
            period = resolvedPeriod,
            invoiceId = invoiceId,
            chargeId = chargeId,
            consultationId = consultationId,
            grossAmountInr = gross.setScale(2, RoundingMode.HALF_UP),
            sharePct = sharePct,
            shareAmountInr = shareAmount,
            tdsPct = tdsPct,
            tdsAmountInr = tdsAmount,
            netPayoutInr = net,
            sourceType = sourceType,
            sourceId = sourceId,
            tdsSection = "194J",
            consultantGstin = rule.consultantGstin,
            gstRatePct = gstPct,
            gstAmountInr = gstAmount,
            note = "Auto-generated from $sourceType $sourceId",
          ),
        )
      generated += DoctorPayoutView.from(saved)
    }

    if (basis == "INVOICE" || basis == "PAYMENT") {
      val periodFilter =
        if (basis == "PAYMENT") {
          "and exists (select 1 from billing.payment p where p.invoice_id = i.id and cast(p.received_at as date) between ? and ?) "
        } else {
          "and cast(i.issued_at as date) between ? and ? "
        }
      val invoiceFilter = if (request.invoiceId != null) "and i.id = ? " else ""
      val sql =
        "select il.id as line_id, il.charge_id, i.id as invoice_id, i.amount_paid_qar, i.total_qar, " +
          "il.total_qar as line_total, il.description, c.charge_code, c.category, c.encounter_id, " +
          "coalesce(e.doctor_id, case when upper(coalesce(c.reference_type, '')) in ('DOCTOR', 'CONSULTATION') then c.reference_id end) as doctor_id " +
          "from billing.invoice_line il " +
          "join billing.invoice i on i.id = il.invoice_id " +
          "join billing.charge c on c.id = il.charge_id " +
          "left join clinical.encounter e on e.id = c.encounter_id " +
          "where i.hospital_id = ? and i.status <> 'cancelled' " +
          periodFilter +
          invoiceFilter
      val params = mutableListOf<Any>()
      params += hospitalId
      params += java.sql.Date.valueOf(from)
      params += java.sql.Date.valueOf(to)
      if (request.invoiceId != null) params += request.invoiceId
      val rows = jdbcTemplate.queryForList(sql, *params.toTypedArray())
      rows.forEach { row ->
        val doctorId = row["doctor_id"] as? UUID ?: return@forEach
        val lineTotal = toDecimal(row["line_total"])
        val amountPaid = toDecimal(row["amount_paid_qar"])
        val total = toDecimal(row["total_qar"])
        val gross =
          if (basis == "PAYMENT") {
            if (amountPaid.signum() <= 0 || total.signum() <= 0) return@forEach
            lineTotal.multiply(amountPaid).divide(total, 2, RoundingMode.HALF_UP).min(lineTotal)
          } else {
            lineTotal
          }
        processRow(
          sourceType = basis,
          sourceId = row["line_id"] as UUID,
          invoiceId = row["invoice_id"] as? UUID,
          chargeId = row["charge_id"] as? UUID,
          consultationId = row["encounter_id"] as? UUID,
          doctorId = doctorId,
          serviceCode = row["charge_code"]?.toString(),
          category = row["category"]?.toString(),
          gross = gross,
        )
      }
    } else {
      val doctorFilter = if (request.doctorId != null) "and e.doctor_id = ? " else ""
      val consultParams = mutableListOf<Any>()
      consultParams += hospitalId
      consultParams += java.sql.Date.valueOf(from)
      consultParams += java.sql.Date.valueOf(to)
      if (request.doctorId != null) consultParams += request.doctorId
      val rows =
        jdbcTemplate.queryForList(
          "select c.id as charge_id, c.charge_code, c.category, c.total_qar, c.encounter_id, e.doctor_id " +
            "from billing.charge c join clinical.encounter e on e.id = c.encounter_id " +
            "where c.hospital_id = ? and c.status = 'posted' and e.doctor_id is not null " +
            "and cast(c.posted_at as date) between ? and ? " +
            "and not exists (select 1 from billing.invoice_line il where il.charge_id = c.id) " +
            doctorFilter,
          *consultParams.toTypedArray(),
        )
      rows.forEach { row ->
        val doctorId = row["doctor_id"] as? UUID ?: return@forEach
        processRow(
          sourceType = "CONSULTATION",
          sourceId = row["charge_id"] as UUID,
          invoiceId = null,
          chargeId = row["charge_id"] as? UUID,
          consultationId = row["encounter_id"] as? UUID,
          doctorId = doctorId,
          serviceCode = row["charge_code"]?.toString(),
          category = row["category"]?.toString(),
          gross = toDecimal(row["total_qar"]),
        )
      }
    }
    val totalGross = generated.fold(BigDecimal.ZERO) { acc, row -> acc + row.grossAmountInr }
    val totalNet = generated.fold(BigDecimal.ZERO) { acc, row -> acc + row.netPayoutInr }
    return mapOf(
      "period" to resolvedPeriod,
      "from" to from.toString(),
      "to" to to.toString(),
      "basis" to basis,
      "generatedCount" to generated.size,
      "duplicateCount" to duplicateCount,
      "skippedCount" to skipped.size,
      "skipped" to skipped,
      "totalGrossInr" to totalGross.setScale(2, RoundingMode.HALF_UP),
      "totalNetPayoutInr" to totalNet.setScale(2, RoundingMode.HALF_UP),
      "payouts" to generated,
    )
  }

  private fun toDecimal(value: Any?): BigDecimal =
    when (value) {
      null -> BigDecimal.ZERO
      is BigDecimal -> value
      is Number -> BigDecimal(value.toString())
      else -> BigDecimal(value.toString())
    }

  private fun doctorName(doctorId: UUID): String? =
    jdbcTemplate
      .queryForList(
        "select coalesce(nullif(p.display_name, ''), trim(coalesce(p.first_name, '') || ' ' || coalesce(p.last_name, '')), u.email) as name " +
          "from identity.user u left join identity.user_profile p on p.user_id = u.id where u.id = ? limit 1",
        doctorId,
      ).firstOrNull()
      ?.get("name")
      ?.toString()
      ?.ifBlank { null }

  @Transactional(readOnly = true)
  fun listDoctorPayoutPayments(
    payoutId: UUID,
    hospitalId: UUID,
  ): List<DoctorPayoutPaymentView> {
    doctorPayoutRepository.findByIdAndHospitalId(payoutId, hospitalId)
      ?: throw IllegalArgumentException("PAYOUT_NOT_FOUND")
    return doctorPayoutPaymentRepository.findByHospitalIdAndPayoutIdOrderByPaidOnDesc(hospitalId, payoutId).map { DoctorPayoutPaymentView.from(it) }
  }

  @Transactional(readOnly = true)
  fun listDoctorPayouts(
    hospitalId: UUID,
    period: String?,
  ): List<DoctorPayoutView> {
    val rows =
      if (!period.isNullOrBlank()) {
        if (!periodRegex.matches(period)) throw IllegalArgumentException("PAYOUT_PERIOD_INVALID")
        doctorPayoutRepository.findByHospitalIdAndPeriodOrderByDoctorNameAsc(hospitalId, period)
      } else {
        doctorPayoutRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      }
    return rows.map { DoctorPayoutView.from(it) }
  }

  @Transactional
  fun approveDoctorPayout(
    id: UUID,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): DoctorPayoutView {
    val payout =
      doctorPayoutRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAYOUT_NOT_FOUND")
    if (payout.status != "DRAFT") throw IllegalStateException("PAYOUT_NOT_DRAFT")
    payout.status = "APPROVED"
    payout.approvedBy = principal.userId
    payout.approvedAt = Instant.now()
    payout.updatedBy = principal.userId
    return DoctorPayoutView.from(doctorPayoutRepository.save(payout))
  }

  @Transactional
  fun markDoctorPayoutPaid(
    id: UUID,
    request: DoctorPayoutPaymentRequest?,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): DoctorPayoutView {
    val payout =
      doctorPayoutRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAYOUT_NOT_FOUND")
    if (payout.status != "APPROVED") throw IllegalStateException("PAYOUT_NOT_APPROVED")
    val existingPayments = doctorPayoutPaymentRepository.findByHospitalIdAndPayoutIdOrderByPaidOnDesc(hospitalId, id)
    val alreadyPaid = existingPayments.fold(BigDecimal.ZERO) { acc, row -> acc + row.amountInr }
    val remaining = payout.netPayoutInr.subtract(alreadyPaid).setScale(2, RoundingMode.HALF_UP)
    if (remaining.signum() <= 0) throw IllegalStateException("PAYOUT_ALREADY_PAID")
    val amount = (request?.amountInr ?: remaining).setScale(2, RoundingMode.HALF_UP)
    if (amount.signum() <= 0) throw IllegalArgumentException("PAYOUT_PAYMENT_AMOUNT_INVALID")
    if (amount > remaining) throw IllegalArgumentException("PAYOUT_OVERPAY")
    val method =
      request
        ?.method
        ?.trim()
        ?.lowercase()
        ?.ifBlank { "bank" } ?: "bank"
    if (method !in setOf("bank", "neft", "rtgs", "upi", "cheque", "dd", "cash", "transfer")) {
      throw IllegalArgumentException("PAYOUT_PAYMENT_METHOD_INVALID")
    }
    val now = Instant.now()
    doctorPayoutPaymentRepository.save(
      DoctorPayoutPayment(
        hospitalId = hospitalId,
        payoutId = id,
        amountInr = amount,
        method = method,
        reference =
          request
            ?.reference
            ?.trim()
            ?.ifBlank { null }
            ?.take(120),
        paidOn = request?.paidOn ?: LocalDate.now(),
        note =
          request
            ?.note
            ?.trim()
            ?.ifBlank { null }
            ?.take(400),
        paidBy = principal.userId,
      ).also { it.createdBy = principal.userId },
    )
    if (payout.tdsAmountInr.signum() > 0 && payout.tdsRecordId == null) {
      val tdsPeriod = payout.period?.takeIf { periodRegex.matches(it) } ?: String.format("%04d-%02d", LocalDate.now().year, LocalDate.now().monthValue)
      val tdsRecord =
        tdsRecordRepository.save(
          TdsRecord(
            hospitalId = hospitalId,
            section = payout.tdsSection.ifBlank { "194J" },
            deducteeName = payout.doctorName,
            deducteePan = null,
            deducteeType = "DOCTOR",
            grossAmountInr = payout.shareAmountInr.setScale(2, RoundingMode.HALF_UP),
            ratePct = payout.tdsPct.setScale(2, RoundingMode.HALF_UP),
            tdsAmountInr = payout.tdsAmountInr.setScale(2, RoundingMode.HALF_UP),
            period = tdsPeriod,
            status = "RECORDED",
            notes = "Consultant payout ${payout.id} (${payout.tdsSection})".take(400),
          ).also { it.createdBy = principal.userId },
        )
      payout.tdsRecordId = tdsRecord.id
    }
    val totalPaid = alreadyPaid.add(amount)
    if (totalPaid >= payout.netPayoutInr) {
      payout.status = "PAID"
      payout.paidAt = now
    }
    payout.updatedBy = principal.userId
    return DoctorPayoutView.from(doctorPayoutRepository.save(payout))
  }

  // -- M18 split billing -----------------------------------------------------

  @Transactional
  fun createSplitBill(
    invoiceId: UUID,
    request: SplitBillRequest,
    hospitalId: UUID,
  ): List<SplitBillAllocationView> {
    val inv = invoice(invoiceId, hospitalId)
    if (inv.status == "cancelled") throw IllegalArgumentException("INVOICE_CANCELLED")
    if (request.allocations.isEmpty()) throw IllegalArgumentException("SPLIT_ALLOCATIONS_REQUIRED")
    val existing = splitBillAllocationRepository.findByInvoiceIdOrderByCreatedAtAsc(invoiceId)
    if (existing.isNotEmpty() && !request.replace) throw IllegalArgumentException("SPLIT_ALREADY_EXISTS")
    val resolved =
      request.allocations.map { allocation ->
        val payerType = allocation.payerType.trim().uppercase()
        if (payerType !in payerTypes) throw IllegalArgumentException("SPLIT_PAYER_TYPE_INVALID")
        val amount =
          allocation.amountInr?.setScale(2, RoundingMode.HALF_UP)
            ?: allocation.percentage?.let { pct ->
              if (pct.signum() <= 0 || pct > BigDecimal("100")) throw IllegalArgumentException("SPLIT_PERCENTAGE_INVALID")
              inv.totalInr.multiply(pct).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
            }
            ?: throw IllegalArgumentException("SPLIT_AMOUNT_REQUIRED")
        if (amount.signum() <= 0) throw IllegalArgumentException("SPLIT_AMOUNT_INVALID")
        Triple(allocation, payerType, amount)
      }
    val total = resolved.fold(BigDecimal.ZERO) { acc, row -> acc + row.third }
    if (total.subtract(inv.totalInr).abs() > money) throw IllegalArgumentException("SPLIT_TOTAL_MISMATCH")
    if (existing.isNotEmpty()) splitBillAllocationRepository.deleteAll(existing)
    val hid = inv.hospitalId ?: hospitalId
    val saved =
      resolved.map { (allocation, payerType, amount) ->
        splitBillAllocationRepository.save(
          SplitBillAllocation(
            hospitalId = hid,
            invoiceId = invoiceId,
            payerType = payerType,
            payerName = allocation.payerName?.trim()?.ifBlank { null },
            payerId = allocation.payerId,
            amountInr = amount,
            percentage = allocation.percentage?.setScale(2, RoundingMode.HALF_UP),
            note = allocation.note?.trim()?.ifBlank { null },
          ),
        )
      }
    return saved.map { SplitBillAllocationView.from(it) }
  }

  @Transactional(readOnly = true)
  fun listSplitBills(
    invoiceId: UUID,
    hospitalId: UUID?,
  ): List<SplitBillAllocationView> {
    invoice(invoiceId, hospitalId)
    return splitBillAllocationRepository.findByInvoiceIdOrderByCreatedAtAsc(invoiceId).map { SplitBillAllocationView.from(it) }
  }

  // -- M18 final bill audit --------------------------------------------------

  @Transactional
  fun runFinalBillAudit(
    invoiceId: UUID,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): FinalBillAuditView {
    val inv = invoice(invoiceId, hospitalId)
    val lines = invoiceLineRepository.findByInvoiceId(invoiceId)
    val payments = paymentRepository.findByInvoiceId(invoiceId)
    val refunds = refundRepository.findByInvoiceId(invoiceId)
    val findings = mutableListOf<Map<String, Any?>>()
    val checklist = mutableListOf<Map<String, Any?>>()

    fun finding(
      code: String,
      severity: String,
      message: String,
    ) {
      findings += mapOf("code" to code, "severity" to severity, "message" to message)
    }

    fun check(
      item: String,
      passed: Boolean,
      detail: String,
    ) {
      checklist += mapOf("item" to item, "passed" to passed, "detail" to detail)
    }

    if (inv.status == "cancelled") finding("INVOICE_CANCELLED", "HIGH", "Invoice is cancelled")
    check("Invoice not cancelled", inv.status != "cancelled", inv.status)
    val hasLines = lines.isNotEmpty()
    if (!hasLines) finding("NO_LINES", "HIGH", "Invoice has no lines")
    check("Invoice has lines", hasLines, "${lines.size} line(s)")

    val expectedTotal =
      inv.subtotalInr
        .subtract(inv.discountInr)
        .add(inv.taxInr)
        .setScale(2, RoundingMode.HALF_UP)
    val totalOk = expectedTotal.subtract(inv.totalInr).abs() <= money
    if (!totalOk) finding("TOTAL_MISMATCH", "HIGH", "Subtotal - discount + tax does not match total")
    check("Total arithmetic", totalOk, "expected $expectedTotal, actual ${inv.totalInr}")

    val expectedDue =
      inv.totalInr
        .subtract(inv.amountPaidInr)
        .coerceAtLeast(BigDecimal.ZERO)
        .setScale(2, RoundingMode.HALF_UP)
    val dueOk = expectedDue.subtract(inv.amountDueInr).abs() <= money
    if (!dueOk) finding("DUE_MISMATCH", "HIGH", "Amount due does not match total minus paid")
    check("Amount due arithmetic", dueOk, "expected $expectedDue, actual ${inv.amountDueInr}")

    if (inv.discountInr.signum() > 0 && inv.discountReason.isNullOrBlank()) {
      finding("DISCOUNT_REASON_MISSING", "HIGH", "Discount has no reason")
    }
    check("Discount reason", inv.discountInr.signum() == 0 || !inv.discountReason.isNullOrBlank(), inv.discountReason ?: "-")

    val missingHsn = lines.filter { it.hsnCode.isNullOrBlank() }
    if (missingHsn.isNotEmpty()) finding("HSN_MISSING", "MEDIUM", "${missingHsn.size} line(s) have no HSN/SAC")
    check("HSN/SAC on lines", missingHsn.isEmpty(), "${lines.size - missingHsn.size}/${lines.size}")

    val linkedChargeIds = lines.mapNotNull { it.chargeId }.toSet()
    val visitId = inv.visitId
    if (visitId != null) {
      val posted = chargeRepository.findByVisitId(inv.hospitalId ?: hospitalId, visitId).filter { it.status == "posted" && it.id !in linkedChargeIds }
      if (posted.isNotEmpty()) finding("UNBILLED_CHARGES", "HIGH", "${posted.size} posted charge(s) for this visit are not on the invoice")
      check("No unbilled visit charges", posted.isEmpty(), "${posted.size} unbilled")
    } else {
      check("No unbilled visit charges", true, "no visit linked")
    }

    val duplicateLines = lines.groupBy { Triple(it.description, it.quantity, it.unitPriceInr) }.filter { it.value.size > 1 }
    if (duplicateLines.isNotEmpty()) finding("DUPLICATE_LINES", "LOW", "${duplicateLines.size} duplicate line group(s)")
    check("No duplicate lines", duplicateLines.isEmpty(), "${duplicateLines.size} duplicate group(s)")

    val paymentTotal = payments.filter { it.status != "failed" }.fold(BigDecimal.ZERO) { acc, p -> acc + p.amountInr }
    val refundTotal = refunds.fold(BigDecimal.ZERO) { acc, r -> acc + r.amountInr }
    val netPaid = paymentTotal.subtract(refundTotal)
    val paidOk = netPaid.subtract(inv.amountPaidInr).abs() <= money
    if (!paidOk) finding("PAYMENT_MISMATCH", "MEDIUM", "Recorded payments/refunds do not match amount paid")
    check("Payments match amount paid", paidOk, "net $netPaid vs ${inv.amountPaidInr}")

    if (inv.eInvoiceRequired) {
      val submissions = eInvoiceSubmissionRepository.findByInvoiceIdOrderBySubmittedAtDesc(invoiceId)
      val acknowledged =
        submissions.any {
          it.status in setOf("SANDBOX_ACKNOWLEDGED", "ACKNOWLEDGED", "SUBMITTED")
        }
      if (!acknowledged) finding("EINVOICE_PENDING", "MEDIUM", "E-invoice required but not acknowledged")
      check("E-invoice acknowledged", acknowledged, if (acknowledged) "acknowledged" else "pending")
    }

    val deduction =
      findings.fold(0) { acc, row ->
        acc +
          when (row["severity"]) {
            "HIGH" -> 30
            "MEDIUM" -> 15
            else -> 5
          }
      }
    val score = (100 - deduction).coerceIn(0, 100)
    val hasHigh = findings.any { it["severity"] == "HIGH" }
    val status = if (hasHigh || score < 70) "FLAGGED" else "PASSED"
    val saved =
      finalBillAuditRepository.save(
        FinalBillAudit(
          hospitalId = inv.hospitalId ?: hospitalId,
          invoiceId = invoiceId,
          status = status,
          score = score,
          findings = objectMapper.valueToTree<JsonNode>(findings),
          checklist = objectMapper.valueToTree<JsonNode>(checklist),
          auditedBy = principal.userId,
          auditedAt = Instant.now(),
        ),
      )
    return FinalBillAuditView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listFinalBillAudits(
    invoiceId: UUID,
    hospitalId: UUID?,
  ): List<FinalBillAuditView> {
    invoice(invoiceId, hospitalId)
    return finalBillAuditRepository.findByInvoiceIdOrderByAuditedAtDesc(invoiceId).map { FinalBillAuditView.from(it) }
  }

  @Transactional
  fun approveFinalBillAudit(
    invoiceId: UUID,
    request: FinalAuditApproveRequest,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): FinalBillAuditView {
    invoice(invoiceId, hospitalId)
    val audit =
      finalBillAuditRepository.findFirstByInvoiceIdOrderByAuditedAtDesc(invoiceId)
        ?: throw IllegalArgumentException("FINAL_AUDIT_NOT_FOUND")
    if (audit.status == "APPROVED") throw IllegalStateException("FINAL_AUDIT_ALREADY_APPROVED")
    audit.status = "APPROVED"
    audit.approvedBy = principal.userId
    audit.approvedAt = Instant.now()
    audit.note = request.note?.trim()?.ifBlank { null }
    audit.updatedBy = principal.userId
    return FinalBillAuditView.from(finalBillAuditRepository.save(audit))
  }

  // -- M18 refund approval matrix -------------------------------------------

  @Transactional
  fun listRefundApprovalRules(hospitalId: UUID): List<RefundApprovalRuleView> {
    var rows = refundApprovalRuleRepository.findByHospitalIdOrderByMinAmountInrAsc(hospitalId)
    if (rows.isEmpty()) {
      rows =
        refundApprovalRuleRepository.saveAll(
          listOf(
            RefundApprovalRule(
              hospitalId = hospitalId,
              minAmountInr = BigDecimal.ZERO,
              maxAmountInr = BigDecimal("10000.00"),
              requiredPermission = "billing:approve:creditnote",
              level = 1,
            ),
            RefundApprovalRule(
              hospitalId = hospitalId,
              minAmountInr = BigDecimal("10000.01"),
              maxAmountInr = BigDecimal("50000.00"),
              requiredPermission = "billing:approve:discount",
              level = 2,
            ),
            RefundApprovalRule(
              hospitalId = hospitalId,
              minAmountInr = BigDecimal("50000.01"),
              requiredPermission = "finance:close:finance",
              level = 3,
            ),
          ),
        )
    }
    return rows.map { RefundApprovalRuleView.from(it) }
  }

  @Transactional
  fun upsertRefundApprovalRule(
    request: RefundApprovalRuleRequest,
    hospitalId: UUID,
  ): RefundApprovalRuleView {
    if (request.minAmountInr.signum() < 0) throw IllegalArgumentException("REFUND_RULE_MIN_INVALID")
    val maxAmount = request.maxAmountInr
    if (maxAmount != null && maxAmount < request.minAmountInr) {
      throw IllegalArgumentException("REFUND_RULE_RANGE_INVALID")
    }
    val permission = request.requiredPermission.trim()
    if (permission.isEmpty()) throw IllegalArgumentException("REFUND_RULE_PERMISSION_REQUIRED")
    val existing = request.id?.let { refundApprovalRuleRepository.findByIdAndHospitalId(it, hospitalId) }
    val rule = existing ?: RefundApprovalRule(hospitalId = hospitalId, minAmountInr = request.minAmountInr, requiredPermission = permission)
    rule.minAmountInr = request.minAmountInr.setScale(2, RoundingMode.HALF_UP)
    rule.maxAmountInr = maxAmount?.setScale(2, RoundingMode.HALF_UP)
    rule.requiredPermission = permission
    rule.level = request.level.coerceAtLeast(1)
    rule.isActive = request.isActive
    return RefundApprovalRuleView.from(refundApprovalRuleRepository.save(rule))
  }

  // -- M19 cashier handover --------------------------------------------------

  @Transactional
  fun createCashierHandover(
    request: CashierHandoverRequest,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): CashierHandoverView {
    if (request.toCashierId == principal.userId) throw IllegalArgumentException("HANDOVER_SAME_CASHIER")
    if (request.cashHandedInr.signum() < 0) throw IllegalArgumentException("HANDOVER_AMOUNT_INVALID")
    request.cashupId?.let { cashupId ->
      val cashup =
        shiftCashupRepository.findById(cashupId).orElseThrow { IllegalArgumentException("CASHUP_NOT_FOUND") }
      requireSameHospital(hospitalId, cashup.hospitalId)
      if (cashup.status != "CLOSED") throw IllegalStateException("CASHUP_NOT_CLOSED")
    }
    val saved =
      cashierHandoverRepository.save(
        CashierHandover(
          hospitalId = hospitalId,
          cashupId = request.cashupId,
          fromCashierId = principal.userId,
          toCashierId = request.toCashierId,
          cashHandedInr = request.cashHandedInr.setScale(2, RoundingMode.HALF_UP),
          denominations = request.denominations?.let { objectMapper.valueToTree<JsonNode>(it) },
          note = request.note?.trim()?.ifBlank { null },
        ),
      )
    return CashierHandoverView.from(saved)
  }

  @Transactional
  fun acknowledgeCashierHandover(
    id: UUID,
    request: CashierHandoverAckRequest,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): CashierHandoverView {
    val handover =
      cashierHandoverRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HANDOVER_NOT_FOUND")
    if (handover.status != "PENDING") throw IllegalStateException("HANDOVER_ALREADY_CLOSED")
    if (principal.hospitalId != null && handover.toCashierId != principal.userId) {
      throw IllegalArgumentException("HANDOVER_NOT_RECIPIENT")
    }
    val status = request.status.trim().uppercase()
    if (status !in setOf("ACKNOWLEDGED", "DISPUTED")) throw IllegalArgumentException("HANDOVER_STATUS_INVALID")
    handover.status = status
    handover.acknowledgedAt = Instant.now()
    handover.note = request.note?.trim()?.ifBlank { null } ?: handover.note
    handover.updatedBy = principal.userId
    return CashierHandoverView.from(cashierHandoverRepository.save(handover))
  }

  @Transactional(readOnly = true)
  fun listCashierHandovers(hospitalId: UUID): List<CashierHandoverView> =
    cashierHandoverRepository.findByHospitalIdOrderByHandedAtDesc(hospitalId).map { CashierHandoverView.from(it) }

  @Transactional(readOnly = true)
  fun doctors(
    query: String?,
    hospitalId: UUID,
  ): List<Map<String, Any?>> {
    val needle = query?.trim()?.lowercase()?.ifBlank { null }
    val rows =
      jdbcTemplate.queryForList(
        "select u.id, u.email, " +
          "coalesce(nullif(p.display_name, ''), trim(coalesce(p.first_name, '') || ' ' || coalesce(p.last_name, '')), u.email) as display_name, " +
          "coalesce((select string_agg(r.name, ',') from identity.user_role ur " +
          "join identity.role r on r.id = ur.role_id where ur.user_id = u.id), '') as roles " +
          "from identity.user u left join identity.user_profile p on p.user_id = u.id " +
          "where u.status = 'active' and exists (" +
          "select 1 from identity.user_role ur join identity.role r on r.id = ur.role_id where ur.user_id = u.id " +
          "and r.name in ('DOCTOR', 'SURGEON', 'ANAESTHESIOLOGIST', 'CONSULTANT', 'THERAPIST', 'RADIOLOGIST', 'PATHOLOGIST') " +
          "and (ur.hospital_id = ? or ur.hospital_id is null)" +
          ") order by display_name limit 200",
        hospitalId,
      )
    return rows
      .map { row ->
        val roleList =
          row["roles"]
            ?.toString()
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() } ?: emptyList()
        mapOf(
          "id" to row["id"],
          "displayName" to row["display_name"],
          "email" to row["email"],
          "roles" to roleList,
        )
      }.filter { row ->
        needle == null || row["displayName"].toString().lowercase().contains(needle) || row["email"].toString().lowercase().contains(needle)
      }
  }

  @Transactional(readOnly = true)
  fun counterStaff(
    query: String?,
    hospitalId: UUID,
  ): List<Map<String, Any?>> {
    val needle = query?.trim()?.lowercase()?.ifBlank { null }
    val rows =
      jdbcTemplate.queryForList(
        "select u.id, u.email, " +
          "coalesce(nullif(p.display_name, ''), trim(coalesce(p.first_name, '') || ' ' || coalesce(p.last_name, '')), u.email) as display_name, " +
          "coalesce((select string_agg(r.name, ',') from identity.user_role ur " +
          "join identity.role r on r.id = ur.role_id where ur.user_id = u.id), '') as roles " +
          "from identity.user u left join identity.user_profile p on p.user_id = u.id " +
          "where u.status = 'active' and exists (" +
          "select 1 from identity.user_role ur where ur.user_id = u.id and (ur.hospital_id = ? or ur.hospital_id is null)" +
          ") order by display_name limit 200",
        hospitalId,
      )
    return rows
      .map { row ->
        val roleList =
          row["roles"]
            ?.toString()
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() } ?: emptyList()
        mapOf(
          "id" to row["id"],
          "displayName" to row["display_name"],
          "email" to row["email"],
          "roles" to roleList,
        )
      }.filter { row ->
        needle == null || row["displayName"].toString().lowercase().contains(needle) || row["email"].toString().lowercase().contains(needle)
      }
  }

  // -- H4 e-way bills --------------------------------------------------------

  @Transactional
  fun createEWayBill(
    request: EWayBillRequest,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): EWayBillView {
    val inv = invoice(request.invoiceId, hospitalId)
    if (inv.status == "cancelled") throw IllegalArgumentException("INVOICE_CANCELLED")
    val vehicleNo = request.vehicleNo?.trim()?.ifBlank { null } ?: throw IllegalArgumentException("EWAY_VEHICLE_REQUIRED")
    val distance = request.distanceKm
    if (distance != null && distance <= 0) throw IllegalArgumentException("EWAY_DISTANCE_INVALID")
    val now = Instant.now()
    val docDate = request.documentDate ?: inv.issuedAt.atZone(ZoneOffset.UTC).toLocalDate()
    val taxable = inv.totalInr.subtract(inv.taxInr).setScale(2, RoundingMode.HALF_UP)
    val total = inv.totalInr.setScale(2, RoundingMode.HALF_UP)
    val validDays = ((distance ?: 100) / 200 + 1).coerceAtLeast(1)
    val billNo =
      request.ewayBillNo?.trim()?.ifBlank { null } ?: (
        "EWB-" +
          UUID
            .randomUUID()
            .toString()
            .take(8)
            .uppercase()
      )
    val profile = hospitalTaxProfileRepository.findByHospitalId(inv.hospitalId ?: hospitalId)
    val payload =
      mapOf(
        "version" to "1.0",
        "supplyType" to (request.supplyType ?: "OUTWARD").trim().uppercase(),
        "documentNo" to inv.invoiceNumber,
        "documentDate" to docDate.toString(),
        "ewayBillNo" to billNo,
        "fromGstin" to profile?.gstin,
        "fromStateCode" to profile?.stateCode,
        "transporterName" to request.transporterName?.trim()?.ifBlank { null },
        "transporterGstin" to request.transporterGstin?.trim()?.ifBlank { null },
        "vehicleNo" to vehicleNo,
        "distanceKm" to distance,
        "taxableValue" to taxable,
        "totalValue" to total,
      )
    val saved =
      ewayBillRepository.save(
        EWayBill(
          hospitalId = inv.hospitalId ?: hospitalId,
          invoiceId = inv.id!!,
          ewayBillNo = billNo,
          transporterName = request.transporterName?.trim()?.ifBlank { null },
          transporterGstin = request.transporterGstin?.trim()?.ifBlank { null },
          vehicleNo = vehicleNo,
          distanceKm = distance,
          supplyType = (request.supplyType ?: "OUTWARD").trim().uppercase(),
          documentNo = inv.invoiceNumber,
          documentDate = docDate,
          taxableValueInr = taxable,
          totalValueInr = total,
          status = "GENERATED",
          validUntil = now.plusSeconds(validDays.toLong() * 86_400L),
          payload = objectMapper.valueToTree<JsonNode>(payload),
          generatedBy = principal.userId,
          generatedAt = now,
        ),
      )
    return EWayBillView.from(saved)
  }

  @Transactional
  fun cancelEWayBill(
    id: UUID,
    request: EWayBillCancelRequest,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): EWayBillView {
    val bill =
      ewayBillRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EWAY_BILL_NOT_FOUND")
    if (bill.status != "GENERATED") throw IllegalStateException("EWAY_BILL_NOT_CANCELLABLE")
    val reason = request.reason.trim()
    if (reason.isEmpty()) throw IllegalArgumentException("EWAY_CANCEL_REASON_REQUIRED")
    bill.status = "CANCELLED"
    bill.cancelledAt = Instant.now()
    bill.cancelReason = reason.take(400)
    bill.updatedBy = principal.userId
    return EWayBillView.from(ewayBillRepository.save(bill))
  }

  @Transactional(readOnly = true)
  fun getEWayBill(
    id: UUID,
    hospitalId: UUID,
  ): EWayBillView =
    EWayBillView.from(
      ewayBillRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EWAY_BILL_NOT_FOUND"),
    )

  @Transactional(readOnly = true)
  fun listEWayBills(
    hospitalId: UUID,
    invoiceId: UUID?,
  ): List<EWayBillView> {
    val rows =
      if (invoiceId != null) {
        ewayBillRepository.findByInvoiceIdOrderByGeneratedAtDesc(invoiceId)
      } else {
        ewayBillRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId)
      }
    return rows.map { EWayBillView.from(it) }
  }

  // -- H4 HSN/SAC validation -------------------------------------------------

  @Transactional(readOnly = true)
  fun listHsnSac(query: String?): List<HsnSacView> {
    val rows = if (query.isNullOrBlank()) hsnSacCodeRepository.findByIsActiveTrueOrderByCodeAsc() else hsnSacCodeRepository.search(query.trim())
    return rows.map { HsnSacView.from(it) }
  }

  @Transactional(readOnly = true)
  fun validateHsnSac(
    code: String,
    taxCategory: String?,
  ): Map<String, Any?> {
    val normalized = code.trim()
    if (normalized.isEmpty()) throw IllegalArgumentException("HSN_SAC_CODE_REQUIRED")
    val row = hsnSacCodeRepository.findByCode(normalized)
    if (row == null) {
      return mapOf("code" to normalized, "valid" to false, "reason" to "NOT_FOUND")
    }
    val category = taxCategory?.trim()?.uppercase()?.ifBlank { null }
    val categoryRate =
      when (category) {
        "GOODS_GST_5" -> BigDecimal("5")
        "GOODS_GST_12" -> BigDecimal("12")
        "EXEMPT_SERVICE" -> BigDecimal.ZERO
        else -> null
      }
    val categoryValid = categoryRate == null || row.gstRatePct.compareTo(categoryRate) == 0
    return mapOf(
      "code" to row.code,
      "description" to row.description,
      "codeType" to row.codeType,
      "gstRatePct" to row.gstRatePct,
      "isExempt" to row.isExempt,
      "valid" to (row.isActive && categoryValid),
      "categoryValid" to categoryValid,
      "reason" to
        if (!row.isActive) {
          "INACTIVE"
        } else if (!categoryValid) {
          "RATE_MISMATCH"
        } else {
          "OK"
        },
    )
  }

  @Transactional
  fun upsertHsnSac(request: HsnSacRequest): HsnSacView {
    val code = request.code.trim()
    if (code.isEmpty() || request.description.isBlank()) throw IllegalArgumentException("HSN_SAC_FIELDS_REQUIRED")
    val type = request.codeType.trim().uppercase()
    if (type !in setOf("HSN", "SAC")) throw IllegalArgumentException("HSN_SAC_TYPE_INVALID")
    if (request.gstRatePct.signum() < 0) throw IllegalArgumentException("HSN_SAC_RATE_INVALID")
    val row = hsnSacCodeRepository.findByCode(code) ?: HsnSacCode(code = code, description = request.description.trim(), codeType = type)
    row.description = request.description.trim()
    row.codeType = type
    row.gstRatePct = request.gstRatePct.setScale(2, RoundingMode.HALF_UP)
    row.isExempt = request.isExempt
    row.isActive = true
    return HsnSacView.from(hsnSacCodeRepository.save(row))
  }

  // -- M17 payment recon resolve + summary ----------------------------------

  @Transactional
  fun resolveReconStatement(
    id: UUID,
    request: ReconResolveRequest,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): com.squamed.core.billing.api.ReconView {
    val statement =
      reconStatementRepository.findById(id).orElseThrow { IllegalArgumentException("RECON_NOT_FOUND") }
    requireSameHospital(hospitalId, statement.hospitalId)
    val note = request.resolutionNote.trim()
    if (note.isEmpty()) throw IllegalArgumentException("RECON_RESOLUTION_NOTE_REQUIRED")
    statement.resolutionNote = note.take(400)
    statement.resolvedAt = Instant.now()
    statement.resolvedBy = principal.userId
    statement.updatedBy = principal.userId
    return com.squamed.core.billing.api.ReconView
      .from(reconStatementRepository.save(statement))
  }

  @Transactional(readOnly = true)
  fun paymentReconSummary(
    hospitalId: UUID?,
    from: Instant,
    to: Instant,
  ): Map<String, Any?> {
    if (!to.isAfter(from)) throw IllegalArgumentException("RECON_PERIOD_INVALID")
    val payments = paymentRepository.findAllForPeriod(hospitalId, from, to)
    val methods =
      payments
        .groupBy { it.method }
        .toSortedMap()
        .map { (method, rows) ->
          mapOf(
            "method" to method,
            "count" to rows.size,
            "recordedTotalInr" to rows.fold(BigDecimal.ZERO) { acc, p -> acc + p.amountInr }.setScale(2, RoundingMode.HALF_UP),
          )
        }
    val total = payments.fold(BigDecimal.ZERO) { acc, p -> acc + p.amountInr }.setScale(2, RoundingMode.HALF_UP)
    return mapOf(
      "from" to from.toString(),
      "to" to to.toString(),
      "methods" to methods,
      "totalRecordedInr" to total,
    )
  }

  // -- M18 deposit refund ----------------------------------------------------

  @Transactional
  fun refundDeposit(
    id: UUID,
    request: DepositRefundRequest,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): com.squamed.core.billing.api.DepositView {
    val deposit = depositRepository.findById(id).orElseThrow { IllegalArgumentException("DEPOSIT_NOT_FOUND") }
    requireSameHospital(hospitalId, deposit.hospitalId)
    if (deposit.status != "held") throw IllegalStateException("DEPOSIT_NOT_HELD")
    deposit.status = "refunded"
    deposit.updatedBy = principal.userId
    return com.squamed.core.billing.api.DepositView
      .from(depositRepository.save(deposit))
  }
}
