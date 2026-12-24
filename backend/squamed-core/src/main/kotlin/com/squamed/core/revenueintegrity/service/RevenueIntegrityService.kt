package com.squamed.core.revenueintegrity.service

import com.squamed.core.billing.repository.ChargeRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.PaymentRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.pharmacy.repository.DispensationRepository
import com.squamed.core.revenueintegrity.api.CloseReconciliationRequest
import com.squamed.core.revenueintegrity.api.DailyReconciliationView
import com.squamed.core.revenueintegrity.api.LeakageAlertView
import com.squamed.core.revenueintegrity.api.LeakageScanResultView
import com.squamed.core.revenueintegrity.api.LeakageStatusRequest
import com.squamed.core.revenueintegrity.api.OpenReconciliationRequest
import com.squamed.core.revenueintegrity.api.RevenueIntegritySummaryView
import com.squamed.core.revenueintegrity.api.SchemeDeductionAdjustRequest
import com.squamed.core.revenueintegrity.api.SchemeDeductionCreateRequest
import com.squamed.core.revenueintegrity.api.SchemeDeductionView
import com.squamed.core.revenueintegrity.api.WaiverCreateRequest
import com.squamed.core.revenueintegrity.api.WaiverDecisionRequest
import com.squamed.core.revenueintegrity.api.WaiverRequestView
import com.squamed.core.revenueintegrity.domain.DailyReconciliation
import com.squamed.core.revenueintegrity.domain.LeakageAlert
import com.squamed.core.revenueintegrity.domain.SchemeDeduction
import com.squamed.core.revenueintegrity.domain.WaiverRequest
import com.squamed.core.revenueintegrity.repository.DailyReconciliationRepository
import com.squamed.core.revenueintegrity.repository.LeakageAlertRepository
import com.squamed.core.revenueintegrity.repository.SchemeDeductionRepository
import com.squamed.core.revenueintegrity.repository.WaiverRequestRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@Service
class RevenueIntegrityService(
  private val reconciliationRepository: DailyReconciliationRepository,
  private val waiverRepository: WaiverRequestRepository,
  private val leakageAlertRepository: LeakageAlertRepository,
  private val deductionRepository: SchemeDeductionRepository,
  private val invoiceRepository: InvoiceRepository,
  private val paymentRepository: PaymentRepository,
  private val chargeRepository: ChargeRepository,
  private val dispensationRepository: DispensationRepository,
  private val jdbcTemplate: JdbcTemplate,
  private val eventPublisher: DomainEventPublisher,
) {
  companion object {
    private val IST: ZoneId = ZoneId.of("Asia/Kolkata")
    private val ZERO = BigDecimal.ZERO.setScale(2)
    private val EPSILON = BigDecimal("0.01")

    val WAIVER_CATEGORIES: Set<String> = setOf("CHARITY", "INDIGENT", "SCHEME", "GOODWILL", "OTHER")
    val DEDUCTION_TYPES: Set<String> = setOf("TPA_DEDUCTION", "SCHEME_CEILING", "PACKAGE_EXCESS", "DISALLOWANCE")
    val LEAKAGE_STATUSES: Set<String> = setOf("OPEN", "ACKNOWLEDGED", "RESOLVED", "IGNORED")
    val SEVERITIES: Set<String> = setOf("LOW", "MEDIUM", "HIGH")

    private val NON_COLLECTED_PAYMENT_STATUSES = setOf("failed", "reversed", "cancelled", "pending")
  }

  private data class ComputedTotals(
    val billedTotalInr: BigDecimal,
    val collectedTotalInr: BigDecimal,
    val stockConsumedValueInr: BigDecimal,
    val varianceInr: BigDecimal,
    val stockBillVarianceInr: BigDecimal,
    val cashVarianceInr: BigDecimal,
  )

  private data class AlertCandidate(
    val alertType: String,
    val severity: String,
    val referenceType: String,
    val referenceId: UUID,
    val patientId: UUID?,
    val amountInr: BigDecimal,
    val detail: String,
  )

  private fun scale(value: BigDecimal): BigDecimal = value.setScale(2, RoundingMode.HALF_UP)

  private fun today(): LocalDate = LocalDate.now(IST)

  private fun dayWindow(date: LocalDate): Pair<Instant, Instant> {
    val from = date.atStartOfDay(IST).toInstant()
    val to = date.plusDays(1).atStartOfDay(IST).toInstant()
    return from to to
  }

  private fun uuidOf(value: Any?): UUID? =
    when (value) {
      null -> null
      is UUID -> value
      else -> runCatching { UUID.fromString(value.toString()) }.getOrNull()
    }

  private fun decimalOf(value: Any?): BigDecimal =
    when (value) {
      null -> ZERO
      is BigDecimal -> value
      is Number -> BigDecimal.valueOf(value.toDouble())
      else -> value.toString().toBigDecimalOrNull() ?: ZERO
    }

  private fun computeTotals(
    hospitalId: UUID,
    businessDate: LocalDate,
  ): ComputedTotals {
    val (from, to) = dayWindow(businessDate)
    val invoices =
      invoiceRepository.findAllForHospital(hospitalId).filter {
        val issued = it.issuedAt
        !issued.isBefore(from) && issued.isBefore(to) && !it.status.equals("cancelled", ignoreCase = true)
      }
    val billedTotal = scale(invoices.fold(ZERO) { acc, inv -> acc.add(inv.totalInr) })

    val payments = paymentRepository.findAllForPeriod(hospitalId, from, to)
    val collectedPayments =
      payments.filter { it.status.lowercase() !in NON_COLLECTED_PAYMENT_STATUSES }
    val collectedTotal = scale(collectedPayments.fold(ZERO) { acc, p -> acc.add(p.amountInr) })
    // Cash variance: cash tenders recorded but not in a collected state (pending/failed/reversed/cancelled).
    val cashVariance =
      scale(
        payments
          .filter { it.method.equals("cash", ignoreCase = true) && it.status.lowercase() in NON_COLLECTED_PAYMENT_STATUSES }
          .fold(ZERO) { acc, p -> acc.add(p.amountInr) },
      )

    val stockConsumed =
      scale(
        dispensationRepository
          .findAllForHospital(hospitalId)
          .filter {
            val at = it.dispensedAt
            at != null && !at.isBefore(from) && at.isBefore(to) &&
              it.status.lowercase() in setOf("dispensed", "verified")
          }.fold(ZERO) { acc, d -> acc.add(d.totalPrice) },
      )

    val billedStock =
      scale(
        chargeRepository
          .findAllForHospital(hospitalId)
          .filter { c ->
            val at = c.postedAt
            val inWindow = !at.isBefore(from) && at.isBefore(to)
            val ref = c.referenceType?.lowercase().orEmpty()
            val cat = c.category?.lowercase().orEmpty()
            inWindow &&
              (
                ref.contains("dispens") || ref.contains("pharm") || ref.contains("medication") ||
                  cat.contains("pharm") || cat.contains("drug")
              )
          }.fold(ZERO) { acc, c -> acc.add(c.totalInr) },
      )

    return ComputedTotals(
      billedTotalInr = billedTotal,
      collectedTotalInr = collectedTotal,
      stockConsumedValueInr = stockConsumed,
      varianceInr = scale(billedTotal.subtract(collectedTotal)),
      stockBillVarianceInr = scale(stockConsumed.subtract(billedStock)),
      cashVarianceInr = cashVariance,
    )
  }

  private fun applyTotals(
    entity: DailyReconciliation,
    totals: ComputedTotals,
  ) {
    entity.billedTotalInr = totals.billedTotalInr
    entity.collectedTotalInr = totals.collectedTotalInr
    entity.stockConsumedValueInr = totals.stockConsumedValueInr
    entity.varianceInr = totals.varianceInr
    entity.stockBillVarianceInr = totals.stockBillVarianceInr
    entity.cashVarianceInr = totals.cashVarianceInr
  }

  private fun draftView(
    hospitalId: UUID,
    businessDate: LocalDate,
    totals: ComputedTotals,
  ): DailyReconciliationView =
    DailyReconciliationView(
      id = null,
      hospitalId = hospitalId,
      businessDate = businessDate,
      status = "DRAFT",
      billedTotalInr = totals.billedTotalInr,
      collectedTotalInr = totals.collectedTotalInr,
      stockConsumedValueInr = totals.stockConsumedValueInr,
      varianceInr = totals.varianceInr,
      stockBillVarianceInr = totals.stockBillVarianceInr,
      cashVarianceInr = totals.cashVarianceInr,
      openedBy = null,
      openedAt = null,
      closedBy = null,
      closedAt = null,
      notes = null,
      computed = true,
    )

  @Transactional(readOnly = true)
  fun getReconciliation(
    hospitalId: UUID,
    businessDate: LocalDate?,
  ): DailyReconciliationView {
    val date = businessDate ?: today()
    val existing = reconciliationRepository.findByHospitalIdAndBusinessDate(hospitalId, date)
    if (existing != null) return DailyReconciliationView.from(existing)
    return draftView(hospitalId, date, computeTotals(hospitalId, date))
  }

  @Transactional
  fun openReconciliation(
    hospitalId: UUID,
    req: OpenReconciliationRequest,
    actorId: UUID?,
  ): DailyReconciliationView {
    val date = req.businessDate ?: today()
    val existing = reconciliationRepository.findByHospitalIdAndBusinessDate(hospitalId, date)
    if (existing != null) return DailyReconciliationView.from(existing)
    val totals = computeTotals(hospitalId, date)
    val entity =
      DailyReconciliation(
        hospitalId = hospitalId,
        businessDate = date,
        status = "OPEN",
        openedBy = actorId,
        openedAt = Instant.now(),
      ).also { applyTotals(it, totals) }
    val saved = reconciliationRepository.save(entity)
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "revenue.reconciliation_opened",
        occurredAt = Instant.now(),
        source = "revenue-integrity",
        entityType = "daily_reconciliation",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "reconciliationId" to saved.id,
            "businessDate" to date.toString(),
            "billedTotalInr" to totals.billedTotalInr,
            "collectedTotalInr" to totals.collectedTotalInr,
            "stockConsumedValueInr" to totals.stockConsumedValueInr,
          ),
      ),
    )
    return DailyReconciliationView.from(saved)
  }

  @Transactional
  fun closeReconciliation(
    id: UUID,
    hospitalId: UUID,
    req: CloseReconciliationRequest?,
    actorId: UUID?,
  ): DailyReconciliationView {
    val entity =
      reconciliationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REVENUE_RECONCILIATION_NOT_FOUND")
    require(entity.status == "OPEN") { "REVENUE_RECONCILIATION_ALREADY_CLOSED" }
    val totals = computeTotals(hospitalId, entity.businessDate)
    applyTotals(entity, totals)
    val hasVariance =
      totals.varianceInr.abs() > EPSILON ||
        totals.stockBillVarianceInr.abs() > EPSILON ||
        totals.cashVarianceInr.abs() > EPSILON
    entity.status = if (hasVariance) "CLOSED_WITH_VARIANCE" else "CLOSED"
    entity.closedBy = actorId
    entity.closedAt = Instant.now()
    req
      ?.notes
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
      ?.let { entity.notes = it }
    val saved = reconciliationRepository.save(entity)
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "revenue.reconciliation_closed",
        occurredAt = Instant.now(),
        source = "revenue-integrity",
        entityType = "daily_reconciliation",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "reconciliationId" to saved.id,
            "businessDate" to saved.businessDate.toString(),
            "status" to saved.status,
            "billedTotalInr" to saved.billedTotalInr,
            "collectedTotalInr" to saved.collectedTotalInr,
            "stockConsumedValueInr" to saved.stockConsumedValueInr,
            "varianceInr" to saved.varianceInr,
            "stockBillVarianceInr" to saved.stockBillVarianceInr,
            "cashVarianceInr" to saved.cashVarianceInr,
          ),
      ),
    )
    return DailyReconciliationView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listWaivers(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<WaiverRequestView> {
    val statusFilter = status?.trim()?.takeIf { it.isNotEmpty() }?.uppercase()
    val rows =
      when {
        patientId != null -> waiverRepository.findByHospitalIdAndPatientIdOrderByRequestedAtDesc(hospitalId, patientId)
        statusFilter != null -> waiverRepository.findByHospitalIdAndStatusOrderByRequestedAtDesc(hospitalId, statusFilter)
        else -> waiverRepository.findByHospitalIdOrderByRequestedAtDesc(hospitalId)
      }
    return rows
      .filter { statusFilter == null || it.status == statusFilter }
      .filter { patientId == null || it.patientId == patientId }
      .map(WaiverRequestView::from)
  }

  @Transactional
  fun createWaiver(
    hospitalId: UUID,
    req: WaiverCreateRequest,
    actorId: UUID?,
  ): WaiverRequestView {
    val patientId = req.patientId ?: throw IllegalArgumentException("REVENUE_WAIVER_PATIENT_REQUIRED")
    val amount = req.amountInr ?: throw IllegalArgumentException("REVENUE_WAIVER_AMOUNT_REQUIRED")
    require(amount > BigDecimal.ZERO) { "REVENUE_WAIVER_AMOUNT_INVALID" }
    val category =
      req.reasonCategory
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(category in WAIVER_CATEGORIES) { "REVENUE_WAIVER_CATEGORY_INVALID" }
    val reason = req.reason?.trim().orEmpty()
    require(reason.isNotEmpty()) { "REVENUE_WAIVER_REASON_REQUIRED" }
    req.invoiceId?.let { invoiceId ->
      val invoice =
        invoiceRepository.findByIdAndHospitalId(invoiceId, hospitalId)
          ?: throw IllegalArgumentException("REVENUE_WAIVER_INVOICE_NOT_FOUND")
      require(invoice.patientId == patientId) { "REVENUE_WAIVER_INVOICE_PATIENT_MISMATCH" }
    }
    val saved =
      waiverRepository.save(
        WaiverRequest(
          hospitalId = hospitalId,
          patientId = patientId,
          invoiceId = req.invoiceId,
          amountInr = scale(amount),
          reasonCategory = category,
          reason = reason,
          status = "PENDING",
          requestedBy = actorId,
          requestedAt = Instant.now(),
        ),
      )
    return WaiverRequestView.from(saved)
  }

  @Transactional
  fun decideWaiver(
    id: UUID,
    hospitalId: UUID,
    approve: Boolean,
    req: WaiverDecisionRequest?,
    actorId: UUID?,
  ): WaiverRequestView {
    val entity =
      waiverRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REVENUE_WAIVER_NOT_FOUND")
    require(entity.status == "PENDING") { "REVENUE_WAIVER_ALREADY_DECIDED" }
    entity.status = if (approve) "APPROVED" else "REJECTED"
    entity.approvedBy = actorId
    entity.approvedAt = Instant.now()
    req
      ?.approvalNotes
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
      ?.let { entity.approvalNotes = it }
    return WaiverRequestView.from(waiverRepository.save(entity))
  }

  @Transactional(readOnly = true)
  fun listLeakage(
    hospitalId: UUID,
    status: String?,
    severity: String?,
  ): List<LeakageAlertView> {
    val statusFilter = status?.trim()?.takeIf { it.isNotEmpty() }?.uppercase()
    val severityFilter = severity?.trim()?.takeIf { it.isNotEmpty() }?.uppercase()
    if (statusFilter != null) require(statusFilter in LEAKAGE_STATUSES) { "REVENUE_LEAKAGE_STATUS_INVALID" }
    if (severityFilter != null) require(severityFilter in SEVERITIES) { "REVENUE_LEAKAGE_SEVERITY_INVALID" }
    val rows =
      if (statusFilter != null) {
        leakageAlertRepository.findByHospitalIdAndStatusOrderByDetectedAtDesc(hospitalId, statusFilter)
      } else {
        leakageAlertRepository.findByHospitalIdOrderByDetectedAtDesc(hospitalId)
      }
    return rows
      .filter { severityFilter == null || it.severity == severityFilter }
      .map(LeakageAlertView::from)
  }

  private fun severityFor(amount: BigDecimal): String =
    when {
      amount.abs() >= BigDecimal("5000") -> "HIGH"
      amount.abs() >= BigDecimal("1000") -> "MEDIUM"
      else -> "LOW"
    }

  private fun collectCandidates(
    hospitalId: UUID,
    notes: MutableList<String>,
  ): List<AlertCandidate> {
    val candidates = mutableListOf<AlertCandidate>()

    runCatching {
      val rows =
        jdbcTemplate.queryForList(
          """
          SELECT d.id, d.patient_id, d.drug_name, d.total_price,
                 (SELECT c.status FROM billing.charge c
                   WHERE c.reference_id = d.id OR c.source_event_id = d.id
                   ORDER BY c.posted_at DESC LIMIT 1) AS charge_status
          FROM pharmacy.dispensation d
          WHERE d.hospital_id = ? AND d.status IN ('dispensed', 'verified')
          ORDER BY d.dispensed_at DESC NULLS LAST
          LIMIT 500
          """.trimIndent(),
          hospitalId,
        )
      rows.forEach { row ->
        val chargeStatus = row["charge_status"]?.toString()?.lowercase()
        if (chargeStatus == null || chargeStatus != "invoiced") {
          val id = uuidOf(row["id"]) ?: return@forEach
          val amount = scale(decimalOf(row["total_price"]))
          val drugName = row["drug_name"]?.toString().orEmpty()
          candidates.add(
            AlertCandidate(
              alertType = "UNCHARGED_DISPENSE",
              severity = severityFor(amount),
              referenceType = "DISPENSATION",
              referenceId = id,
              patientId = uuidOf(row["patient_id"]),
              amountInr = amount,
              detail =
                if (chargeStatus == null) {
                  "Dispensed '$drugName' has no billing charge"
                } else {
                  "Dispensed '$drugName' charge status is '$chargeStatus' (not invoiced)"
                },
            ),
          )
        }
      }
    }.onFailure { notes.add("UNCHARGED_DISPENSE scan skipped: ${it.message ?: it.javaClass.simpleName}") }

    runCatching {
      val rows =
        jdbcTemplate.queryForList(
          """
          SELECT d.id, d.patient_id, d.total_price, c.id AS charge_id, c.total_qar AS charge_total, c.charge_name
          FROM pharmacy.dispensation d
          JOIN billing.charge c ON (c.reference_id = d.id OR c.source_event_id = d.id)
          WHERE d.hospital_id = ? AND d.status IN ('dispensed', 'verified')
            AND ABS(c.total_qar - d.total_price) > 0.01
          ORDER BY d.dispensed_at DESC NULLS LAST
          LIMIT 500
          """.trimIndent(),
          hospitalId,
        )
      rows
        .distinctBy { row -> row["id"]?.toString() }
        .forEach { row ->
          val id = uuidOf(row["id"]) ?: return@forEach
          val dispensedTotal = decimalOf(row["total_price"])
          val chargedTotal = decimalOf(row["charge_total"])
          val diff = scale(chargedTotal.subtract(dispensedTotal).abs())
          val chargeName = row["charge_name"]?.toString().orEmpty()
          candidates.add(
            AlertCandidate(
              alertType = "STOCK_BILL_MISMATCH",
              severity = severityFor(diff),
              referenceType = "DISPENSATION",
              referenceId = id,
              patientId = uuidOf(row["patient_id"]),
              amountInr = diff,
              detail =
                "Dispensed value ${scale(dispensedTotal)} vs billed '$chargeName' ${scale(chargedTotal)} (charge ${row["charge_id"]})",
            ),
          )
        }
    }.onFailure { notes.add("STOCK_BILL_MISMATCH scan skipped: ${it.message ?: it.javaClass.simpleName}") }

    runCatching {
      val rows =
        jdbcTemplate.queryForList(
          """
          SELECT l.id, l.patient_id_fallback, l.reference_id, l.note
          FROM (
            SELECT l.id, d.patient_id AS patient_id_fallback, l.reference_id, l.note
            FROM pharmacy.stock_ledger l
            LEFT JOIN pharmacy.dispensation d ON d.id = l.reference_id
            WHERE l.hospital_id = ? AND l.movement = 'DISPENSE' AND l.reference_id IS NOT NULL
              AND d.id IS NULL
              AND NOT EXISTS (
                SELECT 1 FROM billing.charge c
                WHERE c.reference_id = l.reference_id OR c.source_event_id = l.reference_id
              )
            ORDER BY l.occurred_at DESC
            LIMIT 500
          ) l
          """.trimIndent(),
          hospitalId,
        )
      rows.forEach { row ->
        val id = uuidOf(row["id"]) ?: return@forEach
        val referenceId = uuidOf(row["reference_id"]) ?: return@forEach
        candidates.add(
          AlertCandidate(
            alertType = "UNBILLED_CONSUMABLE",
            severity = "MEDIUM",
            referenceType = "STOCK_LEDGER",
            referenceId = id,
            patientId = uuidOf(row["patient_id_fallback"]),
            amountInr = ZERO,
            detail = "Stock dispense ledger $referenceId (${row["note"] ?: "no note"}) has no billing charge",
          ),
        )
      }
    }.onFailure { notes.add("UNBILLED_CONSUMABLE scan skipped: ${it.message ?: it.javaClass.simpleName}") }

    runCatching {
      val rows =
        jdbcTemplate.queryForList(
          """
          SELECT patient_id, reference_id, charge_code, MIN(id::text) AS keep_id,
                 COUNT(*) AS dup_count, SUM(total_qar) AS total, MIN(total_qar) AS min_total
          FROM billing.charge
          WHERE hospital_id = ? AND reference_id IS NOT NULL
          GROUP BY patient_id, reference_id, charge_code
          HAVING COUNT(*) > 1
          LIMIT 200
          """.trimIndent(),
          hospitalId,
        )
      rows.forEach { row ->
        val referenceId = uuidOf(row["reference_id"]) ?: return@forEach
        val total = decimalOf(row["total"])
        val minTotal = decimalOf(row["min_total"])
        val duplicateAmount = scale(total.subtract(minTotal).coerceAtLeast(BigDecimal.ZERO))
        candidates.add(
          AlertCandidate(
            alertType = "DUPLICATE_CHARGE",
            severity = "HIGH",
            referenceType = "CHARGE_REF",
            referenceId = referenceId,
            patientId = uuidOf(row["patient_id"]),
            amountInr = duplicateAmount,
            detail =
              "Charge '${row["charge_code"] ?: "n/a"}' posted ${row["dup_count"]} times for reference $referenceId (first charge ${row["keep_id"]})",
          ),
        )
      }
    }.onFailure { notes.add("DUPLICATE_CHARGE scan skipped: ${it.message ?: it.javaClass.simpleName}") }

    runCatching {
      val rows =
        jdbcTemplate.queryForList(
          """
          SELECT p.id, p.patient_id, p.amount_qar, p.invoice_id
          FROM billing.payment p
          LEFT JOIN billing.invoice i ON i.id = p.invoice_id
          WHERE p.status = 'completed'
            AND (i.id IS NULL OR p.amount_qar <= 0 OR p.patient_id <> i.patient_id)
          ORDER BY p.received_at DESC
          LIMIT 500
          """.trimIndent(),
          hospitalId,
        )
      rows.forEach { row ->
        val id = uuidOf(row["id"]) ?: return@forEach
        val amount = decimalOf(row["amount_qar"])
        candidates.add(
          AlertCandidate(
            alertType = "PAYMENT_MISMATCH",
            severity = "HIGH",
            referenceType = "PAYMENT",
            referenceId = id,
            patientId = uuidOf(row["patient_id"]),
            amountInr = scale(amount.abs()),
            detail = "Completed payment for invoice ${row["invoice_id"]} has amount ${scale(amount)} or mismatched invoice/patient",
          ),
        )
      }
    }.onFailure { notes.add("PAYMENT_MISMATCH scan skipped: ${it.message ?: it.javaClass.simpleName}") }

    return candidates
  }

  // No outer transaction: each candidate SQL probe is best-effort; a failed probe must not abort
  // the alert writes for the probes that succeeded.
  fun scanLeakage(
    hospitalId: UUID,
    actorId: UUID?,
  ): LeakageScanResultView {
    val notes = mutableListOf<String>()
    val candidates = collectCandidates(hospitalId, notes)
    var created = 0
    var updated = 0
    var skipped = 0
    val touched = mutableListOf<LeakageAlert>()
    candidates.forEach { candidate ->
      val existing =
        leakageAlertRepository.findFirstByHospitalIdAndAlertTypeAndReferenceTypeAndReferenceIdOrderByDetectedAtDesc(
          hospitalId,
          candidate.alertType,
          candidate.referenceType,
          candidate.referenceId,
        )
      if (existing == null) {
        val saved =
          leakageAlertRepository.save(
            LeakageAlert(
              hospitalId = hospitalId,
              alertType = candidate.alertType,
              severity = candidate.severity,
              referenceType = candidate.referenceType,
              referenceId = candidate.referenceId,
              patientId = candidate.patientId,
              amountInr = candidate.amountInr,
              status = "OPEN",
              detail = candidate.detail,
              detectedAt = Instant.now(),
            ),
          )
        created++
        touched.add(saved)
      } else if (existing.status == "OPEN" || existing.status == "ACKNOWLEDGED") {
        val changed =
          existing.amountInr.compareTo(candidate.amountInr) != 0 ||
            existing.detail != candidate.detail ||
            existing.severity != candidate.severity ||
            existing.patientId != candidate.patientId
        if (changed) {
          existing.amountInr = candidate.amountInr
          existing.detail = candidate.detail
          existing.severity = candidate.severity
          existing.patientId = candidate.patientId
          updated++
          touched.add(leakageAlertRepository.save(existing))
        }
      } else {
        skipped++
      }
    }
    return LeakageScanResultView(
      createdCount = created,
      updatedCount = updated,
      skippedCount = skipped,
      alerts = touched.map(LeakageAlertView::from),
      notes = notes,
    )
  }

  @Transactional
  fun updateLeakageStatus(
    id: UUID,
    hospitalId: UUID,
    req: LeakageStatusRequest,
    actorId: UUID?,
  ): LeakageAlertView {
    val entity =
      leakageAlertRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REVENUE_LEAKAGE_ALERT_NOT_FOUND")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in LEAKAGE_STATUSES) { "REVENUE_LEAKAGE_STATUS_INVALID" }
    entity.status = status
    if (status == "RESOLVED" || status == "IGNORED") {
      entity.resolvedBy = actorId
      entity.resolvedAt = Instant.now()
    } else {
      entity.resolvedBy = null
      entity.resolvedAt = null
    }
    req.notes
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
      ?.let { entity.notes = it }
    return LeakageAlertView.from(leakageAlertRepository.save(entity))
  }

  @Transactional(readOnly = true)
  fun listDeductions(
    hospitalId: UUID,
    invoiceId: UUID?,
  ): List<SchemeDeductionView> =
    (
      if (invoiceId != null) {
        deductionRepository.findByHospitalIdAndInvoiceIdOrderByRecordedAtDesc(hospitalId, invoiceId)
      } else {
        deductionRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      }
    ).map(SchemeDeductionView::from)

  @Transactional
  fun createDeduction(
    hospitalId: UUID,
    req: SchemeDeductionCreateRequest,
    actorId: UUID?,
  ): SchemeDeductionView {
    val invoiceId = req.invoiceId ?: throw IllegalArgumentException("REVENUE_DEDUCTION_INVOICE_REQUIRED")
    invoiceRepository.findByIdAndHospitalId(invoiceId, hospitalId)
      ?: throw IllegalArgumentException("REVENUE_DEDUCTION_INVOICE_NOT_FOUND")
    val schemeCode = req.schemeCode?.trim().orEmpty()
    require(schemeCode.isNotEmpty()) { "REVENUE_DEDUCTION_SCHEME_REQUIRED" }
    val type =
      req.deductionType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in DEDUCTION_TYPES) { "REVENUE_DEDUCTION_TYPE_INVALID" }
    val amount = req.amountInr ?: throw IllegalArgumentException("REVENUE_DEDUCTION_AMOUNT_REQUIRED")
    require(amount > BigDecimal.ZERO) { "REVENUE_DEDUCTION_AMOUNT_INVALID" }
    val saved =
      deductionRepository.save(
        SchemeDeduction(
          hospitalId = hospitalId,
          invoiceId = invoiceId,
          schemeCode = schemeCode,
          deductionType = type,
          amountInr = scale(amount),
          reason = req.reason?.trim()?.takeIf { it.isNotEmpty() },
          status = "RECORDED",
          recordedBy = actorId,
          recordedAt = Instant.now(),
          notes = req.notes?.trim()?.takeIf { it.isNotEmpty() },
        ),
      )
    return SchemeDeductionView.from(saved)
  }

  @Transactional
  fun adjustDeduction(
    id: UUID,
    hospitalId: UUID,
    req: SchemeDeductionAdjustRequest?,
    actorId: UUID?,
  ): SchemeDeductionView {
    val entity =
      deductionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REVENUE_DEDUCTION_NOT_FOUND")
    require(entity.status == "RECORDED") { "REVENUE_DEDUCTION_ALREADY_ADJUSTED" }
    entity.status = "ADJUSTED"
    req
      ?.notes
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
      ?.let { entity.notes = it }
    return SchemeDeductionView.from(deductionRepository.save(entity))
  }

  @Transactional(readOnly = true)
  fun summary(
    hospitalId: UUID,
    businessDate: LocalDate?,
  ): RevenueIntegritySummaryView {
    val date = businessDate ?: today()
    val reconciliation = reconciliationRepository.findByHospitalIdAndBusinessDate(hospitalId, date)
    val totals = computeTotals(hospitalId, date)
    val billed = reconciliation?.billedTotalInr ?: totals.billedTotalInr
    val collected = reconciliation?.collectedTotalInr ?: totals.collectedTotalInr
    val stock = reconciliation?.stockConsumedValueInr ?: totals.stockConsumedValueInr
    val variance = reconciliation?.varianceInr ?: totals.varianceInr
    val stockVariance = reconciliation?.stockBillVarianceInr ?: totals.stockBillVarianceInr
    val cashVariance = reconciliation?.cashVarianceInr ?: totals.cashVarianceInr

    val openWaivers = waiverRepository.findByHospitalIdAndStatus(hospitalId, "PENDING")
    val openAlerts =
      leakageAlertRepository.findByHospitalId(hospitalId).filter { it.status == "OPEN" || it.status == "ACKNOWLEDGED" }
    val deductions = deductionRepository.findByHospitalId(hospitalId)

    return RevenueIntegritySummaryView(
      businessDate = date,
      reconciliationStatus = reconciliation?.status ?: "DRAFT",
      billedTotalInr = billed,
      collectedTotalInr = collected,
      stockConsumedValueInr = stock,
      varianceInr = variance,
      stockBillVarianceInr = stockVariance,
      cashVarianceInr = cashVariance,
      openWaiverCount = openWaivers.size.toLong(),
      openWaiverAmountInr = scale(openWaivers.fold(ZERO) { acc, w -> acc.add(w.amountInr) }),
      openLeakageCount = openAlerts.size.toLong(),
      openLeakageBySeverity =
        SEVERITIES.associateWith { sev -> openAlerts.count { it.severity == sev }.toLong() },
      openLeakageAmountInr = scale(openAlerts.fold(ZERO) { acc, a -> acc.add(a.amountInr) }),
      schemeDeductionTotalInr = scale(deductions.fold(ZERO) { acc, d -> acc.add(d.amountInr) }),
    )
  }
}
