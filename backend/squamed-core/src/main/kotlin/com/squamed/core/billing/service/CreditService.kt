package com.squamed.core.billing.service

import com.squamed.core.billing.api.CollectionReminderRequest
import com.squamed.core.billing.api.CreditAdjustmentRequest
import com.squamed.core.billing.api.CreditFollowUpActivityRequest
import com.squamed.core.billing.api.CreditFollowUpRequest
import com.squamed.core.billing.api.GenerateRemindersRequest
import com.squamed.core.billing.domain.CollectionReminder
import com.squamed.core.billing.domain.CreditFollowUp
import com.squamed.core.billing.domain.PatientCreditEntry
import com.squamed.core.billing.repository.CollectionReminderRepository
import com.squamed.core.billing.repository.CreditFollowUpRepository
import com.squamed.core.billing.repository.CreditNoteRepository
import com.squamed.core.billing.repository.DepositRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.PatientCreditEntryRepository
import com.squamed.core.billing.repository.PaymentRepository
import com.squamed.core.billing.repository.RefundRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID

data class CreditLedgerEntryView(
  val occurredAt: Instant?,
  val entryType: String,
  val sourceType: String,
  val sourceId: UUID?,
  val invoiceId: UUID?,
  val invoiceNumber: String?,
  val amountInr: BigDecimal,
  val description: String,
  val runningBalanceInr: BigDecimal,
)

data class CreditLedgerView(
  val hospitalId: UUID,
  val patientId: UUID,
  val patientName: String?,
  val mrn: String?,
  val entries: List<CreditLedgerEntryView>,
  val totalDebitedInr: BigDecimal,
  val totalCreditedInr: BigDecimal,
  val outstandingInr: BigDecimal,
  val advanceInr: BigDecimal,
)

data class CreditAgingRowView(
  val invoiceId: UUID?,
  val invoiceNumber: String,
  val patientId: UUID,
  val patientName: String?,
  val mrn: String?,
  val issuedAt: Instant?,
  val totalInr: BigDecimal,
  val amountDueInr: BigDecimal,
  val daysOverdue: Long,
  val bucket: String,
)

data class CreditFollowUpView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val invoiceId: UUID?,
  val ownerId: UUID?,
  val status: String,
  val promisedAmountInr: BigDecimal?,
  val promisedDate: LocalDate?,
  val nextFollowUpDate: LocalDate?,
  val lastContactAt: Instant?,
  val notes: String?,
  val resolutionNote: String?,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: CreditFollowUp) =
      CreditFollowUpView(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.invoiceId,
        entity.ownerId,
        entity.status,
        entity.promisedAmountInr,
        entity.promisedDate,
        entity.nextFollowUpDate,
        entity.lastContactAt,
        entity.notes,
        entity.resolutionNote,
        entity.resolvedAt,
        entity.createdAt,
      )
  }
}

data class CollectionReminderView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val invoiceId: UUID?,
  val channel: String,
  val status: String,
  val dueDate: LocalDate?,
  val amountDueInr: BigDecimal?,
  val message: String,
  val sentAt: Instant?,
  val sentBy: UUID?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: CollectionReminder) =
      CollectionReminderView(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.invoiceId,
        entity.channel,
        entity.status,
        entity.dueDate,
        entity.amountDueInr,
        entity.message,
        entity.sentAt,
        entity.sentBy,
        entity.createdAt,
      )
  }
}

private data class LedgerRaw(
  val at: Instant?,
  val type: String,
  val sourceType: String,
  val sourceId: UUID?,
  val invoiceId: UUID?,
  val invoiceNumber: String?,
  val amount: BigDecimal,
  val description: String,
)

@Service
class CreditService(
  private val invoiceRepository: InvoiceRepository,
  private val paymentRepository: PaymentRepository,
  private val refundRepository: RefundRepository,
  private val creditNoteRepository: CreditNoteRepository,
  private val depositRepository: DepositRepository,
  private val creditEntryRepository: PatientCreditEntryRepository,
  private val followUpRepository: CreditFollowUpRepository,
  private val reminderRepository: CollectionReminderRepository,
  private val jdbcTemplate: JdbcTemplate,
) {
  private val money = BigDecimal("0.01")
  private val followUpStatuses = setOf("OPEN", "CONTACTED", "PROMISED", "ESCALATED", "RESOLVED")
  private val reminderChannels = setOf("SMS", "WHATSAPP", "CALL", "EMAIL", "LETTER")

  private fun requirePatient(
    hospitalId: UUID,
    patientId: UUID,
  ): Map<String, Any?> {
    val row =
      jdbcTemplate
        .queryForList(
          "select id, mrn, hospital_id, trim(coalesce(first_name, '') || ' ' || coalesce(last_name, '')) as name " +
            "from patient.patient_record where id = ? limit 1",
          patientId,
        ).firstOrNull() ?: throw IllegalArgumentException("PATIENT_NOT_FOUND")
    val rowHospital = row["hospital_id"] as? UUID
    if (rowHospital != null && rowHospital != hospitalId) throw IllegalArgumentException("PATIENT_NOT_FOUND")
    return row
  }

  private fun patientName(
    patientId: UUID,
    cache: MutableMap<UUID, Pair<String?, String?>>,
  ): Pair<String?, String?> =
    cache.getOrPut(patientId) {
      val row =
        jdbcTemplate
          .queryForList(
            "select mrn, trim(coalesce(first_name, '') || ' ' || coalesce(last_name, '')) as name from patient.patient_record where id = ? limit 1",
            patientId,
          ).firstOrNull()
      (
        row
          ?.get("name")
          ?.toString()
          ?.trim()
          ?.ifBlank { null }
      ) to row?.get("mrn")?.toString()
    }

  @Transactional(readOnly = true)
  fun ledger(
    hospitalId: UUID,
    patientId: UUID,
  ): CreditLedgerView {
    val patient = requirePatient(hospitalId, patientId)
    val raw = mutableListOf<LedgerRaw>()
    val invoices = invoiceRepository.findByPatientId(hospitalId, patientId).filter { it.status != "cancelled" }
    invoices.forEach { invoice ->
      val notes = creditNoteRepository.findByInvoiceId(invoice.id!!)
      val noteTotal = notes.fold(BigDecimal.ZERO) { acc, note -> acc + note.amountInr }
      raw +=
        LedgerRaw(
          at = invoice.issuedAt,
          type = "DEBIT",
          sourceType = "INVOICE",
          sourceId = invoice.id,
          invoiceId = invoice.id,
          invoiceNumber = invoice.invoiceNumber,
          amount = invoice.totalInr.add(noteTotal).setScale(2, RoundingMode.HALF_UP),
          description = "Invoice ${invoice.invoiceNumber}",
        )
      notes.forEach { note ->
        raw +=
          LedgerRaw(
            at = note.issuedAt,
            type = "CREDIT",
            sourceType = "CREDIT_NOTE",
            sourceId = note.id,
            invoiceId = invoice.id,
            invoiceNumber = invoice.invoiceNumber,
            amount = note.amountInr.setScale(2, RoundingMode.HALF_UP),
            description = "Credit note ${note.noteNumber}: ${note.reason}",
          )
      }
      paymentRepository.findByInvoiceId(invoice.id!!).filter { it.status != "failed" }.forEach { payment ->
        raw +=
          LedgerRaw(
            at = payment.receivedAt,
            type = "CREDIT",
            sourceType = "PAYMENT",
            sourceId = payment.id,
            invoiceId = invoice.id,
            invoiceNumber = invoice.invoiceNumber,
            amount = payment.amountInr.setScale(2, RoundingMode.HALF_UP),
            description = "Payment ${payment.method}${payment.reference?.let { " ($it)" } ?: ""}",
          )
      }
      refundRepository.findByInvoiceId(invoice.id!!).filter { it.status == "issued" }.forEach { refund ->
        raw +=
          LedgerRaw(
            at = refund.issuedAt,
            type = "DEBIT",
            sourceType = "REFUND",
            sourceId = refund.id,
            invoiceId = invoice.id,
            invoiceNumber = invoice.invoiceNumber,
            amount = refund.amountInr.setScale(2, RoundingMode.HALF_UP),
            description = "Refund: ${refund.reason}",
          )
      }
    }
    depositRepository.findByPatient(hospitalId, patientId).filter { it.status != "refunded" }.forEach { deposit ->
      raw +=
        LedgerRaw(
          at = deposit.receivedAt,
          type = "CREDIT",
          sourceType = "DEPOSIT",
          sourceId = deposit.id,
          invoiceId = deposit.appliedInvoiceId,
          invoiceNumber = null,
          amount = deposit.amountInr.setScale(2, RoundingMode.HALF_UP),
          description = "Deposit/advance ${deposit.method}${deposit.reference?.let { " ($it)" } ?: ""}",
        )
    }
    creditEntryRepository.findByHospitalIdAndPatientIdOrderByOccurredAtDesc(hospitalId, patientId).forEach { entry ->
      val type = if (entry.entryType == "DEBIT") "DEBIT" else "CREDIT"
      raw +=
        LedgerRaw(
          at = entry.occurredAt,
          type = type,
          sourceType = entry.sourceType,
          sourceId = entry.id,
          invoiceId = entry.invoiceId,
          invoiceNumber = null,
          amount = entry.amountInr.setScale(2, RoundingMode.HALF_UP),
          description = entry.reason,
        )
    }
    val sorted = raw.sortedWith(compareBy<LedgerRaw> { it.at ?: Instant.MAX }.thenBy { it.sourceType })
    var balance = BigDecimal.ZERO
    val entries =
      sorted.map { row ->
        balance =
          if (row.type == "DEBIT") {
            balance.add(row.amount)
          } else {
            balance.subtract(row.amount)
          }
        CreditLedgerEntryView(
          occurredAt = row.at,
          entryType = row.type,
          sourceType = row.sourceType,
          sourceId = row.sourceId,
          invoiceId = row.invoiceId,
          invoiceNumber = row.invoiceNumber,
          amountInr = row.amount,
          description = row.description,
          runningBalanceInr = balance.setScale(2, RoundingMode.HALF_UP),
        )
      }
    val debited = sorted.filter { it.type == "DEBIT" }.fold(BigDecimal.ZERO) { acc, row -> acc + row.amount }.setScale(2, RoundingMode.HALF_UP)
    val credited = sorted.filter { it.type == "CREDIT" }.fold(BigDecimal.ZERO) { acc, row -> acc + row.amount }.setScale(2, RoundingMode.HALF_UP)
    return CreditLedgerView(
      hospitalId = hospitalId,
      patientId = patientId,
      patientName = patient["name"]?.toString()?.trim()?.ifBlank { null },
      mrn = patient["mrn"]?.toString(),
      entries = entries,
      totalDebitedInr = debited,
      totalCreditedInr = credited,
      outstandingInr = balance.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
      advanceInr = balance.min(BigDecimal.ZERO).abs().setScale(2, RoundingMode.HALF_UP),
    )
  }

  @Transactional(readOnly = true)
  fun aging(
    hospitalId: UUID,
    asOf: LocalDate?,
    patientId: UUID? = null,
  ): Map<String, Any?> {
    val day = asOf ?: LocalDate.now()
    val zone = ZoneId.systemDefault()
    val names = mutableMapOf<UUID, Pair<String?, String?>>()
    val rows =
      invoiceRepository
        .findAllForHospital(hospitalId)
        .filter { it.status != "cancelled" && it.amountDueInr.signum() > 0 && (patientId == null || it.patientId == patientId) }
        .map { invoice ->
          val issued = invoice.issuedAt.atZone(zone).toLocalDate()
          val days = ChronoUnit.DAYS.between(issued, day).coerceAtLeast(0)
          val bucket =
            when {
              days <= 0 -> "CURRENT"
              days <= 30 -> "DAYS_1_30"
              days <= 60 -> "DAYS_31_60"
              days <= 90 -> "DAYS_61_90"
              else -> "DAYS_90_PLUS"
            }
          val (name, mrn) = patientName(invoice.patientId, names)
          CreditAgingRowView(
            invoiceId = invoice.id,
            invoiceNumber = invoice.invoiceNumber,
            patientId = invoice.patientId,
            patientName = name,
            mrn = mrn,
            issuedAt = invoice.issuedAt,
            totalInr = invoice.totalInr.setScale(2, RoundingMode.HALF_UP),
            amountDueInr = invoice.amountDueInr.setScale(2, RoundingMode.HALF_UP),
            daysOverdue = days,
            bucket = bucket,
          )
        }.sortedByDescending { it.daysOverdue }
    val bucketKeys = listOf("CURRENT", "DAYS_1_30", "DAYS_31_60", "DAYS_61_90", "DAYS_90_PLUS")
    val buckets =
      bucketKeys.associateWith { key ->
        val bucketRows = rows.filter { it.bucket == key }
        mapOf(
          "count" to bucketRows.size,
          "amountInr" to bucketRows.fold(BigDecimal.ZERO) { acc, row -> acc + row.amountDueInr }.setScale(2, RoundingMode.HALF_UP),
        )
      }
    val total = rows.fold(BigDecimal.ZERO) { acc, row -> acc + row.amountDueInr }.setScale(2, RoundingMode.HALF_UP)
    val byPatient =
      rows
        .groupBy { it.patientId }
        .map { (pid, list) ->
          mapOf(
            "patientId" to pid,
            "patientName" to list.first().patientName,
            "mrn" to list.first().mrn,
            "invoiceCount" to list.size,
            "outstandingInr" to list.fold(BigDecimal.ZERO) { acc, row -> acc + row.amountDueInr }.setScale(2, RoundingMode.HALF_UP),
            "oldestDaysOverdue" to list.maxOf { it.daysOverdue },
          )
        }.sortedByDescending { it["outstandingInr"] as BigDecimal }
    return mapOf(
      "asOf" to day.toString(),
      "rows" to rows,
      "buckets" to buckets,
      "byPatient" to byPatient,
      "totalOutstandingInr" to total,
      "openInvoices" to rows.size,
      "patientCount" to byPatient.size,
    )
  }

  @Transactional
  fun createAdjustment(
    hospitalId: UUID,
    request: CreditAdjustmentRequest,
    actorId: UUID?,
  ): Map<String, Any?> {
    requirePatient(hospitalId, request.patientId)
    val type = request.entryType.trim().uppercase()
    if (type !in setOf("CREDIT", "DEBIT", "ADJUSTMENT")) throw IllegalArgumentException("CREDIT_ENTRY_TYPE_INVALID")
    val amount = request.amountInr.setScale(2, RoundingMode.HALF_UP)
    if (amount.signum() <= 0) throw IllegalArgumentException("CREDIT_AMOUNT_INVALID")
    val reason = request.reason.trim()
    if (reason.isEmpty()) throw IllegalArgumentException("CREDIT_REASON_REQUIRED")
    request.invoiceId?.let { invoiceId ->
      val invoice = invoiceRepository.findById(invoiceId).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
      if (invoice.hospitalId != hospitalId || invoice.patientId != request.patientId) throw IllegalArgumentException("INVOICE_NOT_FOUND")
    }
    val saved =
      creditEntryRepository.save(
        PatientCreditEntry(
          hospitalId = hospitalId,
          patientId = request.patientId,
          entryType = if (type == "DEBIT") "DEBIT" else "CREDIT",
          sourceType = "MANUAL",
          invoiceId = request.invoiceId,
          amountInr = amount,
          reason = reason.take(400),
          occurredAt = request.occurredAt ?: Instant.now(),
        ).also { it.createdBy = actorId },
      )
    return mapOf(
      "id" to saved.id,
      "patientId" to saved.patientId,
      "entryType" to saved.entryType,
      "amountInr" to saved.amountInr,
      "reason" to saved.reason,
      "occurredAt" to saved.occurredAt,
    )
  }

  @Transactional(readOnly = true)
  fun listFollowUps(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<CreditFollowUpView> {
    val filter = status?.trim()?.uppercase()?.ifBlank { null }
    val rows =
      if (patientId != null) {
        followUpRepository.findByHospitalIdAndPatientIdOrderByCreatedAtDesc(hospitalId, patientId)
      } else {
        followUpRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      }
    return rows.filter { filter == null || it.status == filter }.map { CreditFollowUpView.from(it) }
  }

  @Transactional
  fun createFollowUp(
    hospitalId: UUID,
    request: CreditFollowUpRequest,
    actorId: UUID?,
  ): CreditFollowUpView {
    var patientId = request.patientId
    val followUpInvoiceId = request.invoiceId
    if (followUpInvoiceId != null) {
      val invoice = invoiceRepository.findById(followUpInvoiceId).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
      if (invoice.hospitalId != hospitalId) throw IllegalArgumentException("INVOICE_NOT_FOUND")
      if (patientId != null && patientId != invoice.patientId) throw IllegalArgumentException("CREDIT_FOLLOWUP_PATIENT_MISMATCH")
      patientId = invoice.patientId
    }
    val resolvedPatientId = patientId ?: throw IllegalArgumentException("CREDIT_FOLLOWUP_PATIENT_REQUIRED")
    requirePatient(hospitalId, resolvedPatientId)
    val promised = request.promisedAmountInr?.setScale(2, RoundingMode.HALF_UP)
    if (promised != null && promised.signum() < 0) throw IllegalArgumentException("CREDIT_PROMISED_AMOUNT_INVALID")
    val saved =
      followUpRepository.save(
        CreditFollowUp(
          hospitalId = hospitalId,
          patientId = resolvedPatientId,
          invoiceId = followUpInvoiceId,
          ownerId = request.ownerId ?: actorId,
          status = "OPEN",
          promisedAmountInr = promised,
          promisedDate = request.promisedDate,
          nextFollowUpDate = request.nextFollowUpDate ?: LocalDate.now().plusDays(7),
          notes =
            request.notes
              ?.trim()
              ?.ifBlank { null }
              ?.take(400),
        ).also { it.createdBy = actorId },
      )
    return CreditFollowUpView.from(saved)
  }

  @Transactional
  fun recordFollowUpActivity(
    hospitalId: UUID,
    id: UUID,
    request: CreditFollowUpActivityRequest,
    actorId: UUID?,
  ): CreditFollowUpView {
    val row =
      followUpRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CREDIT_FOLLOWUP_NOT_FOUND")
    val status = request.status.trim().uppercase()
    if (status !in followUpStatuses) throw IllegalArgumentException("CREDIT_FOLLOWUP_STATUS_INVALID")
    if (request.promisedAmountInr != null && request.promisedAmountInr.signum() < 0) {
      throw IllegalArgumentException("CREDIT_PROMISED_AMOUNT_INVALID")
    }
    row.status = status
    row.lastContactAt = Instant.now()
    if (request.note != null) {
      row.notes =
        request.note
          .trim()
          .ifBlank { null }
          ?.take(400)
    }
    if (request.nextFollowUpDate != null) row.nextFollowUpDate = request.nextFollowUpDate
    if (request.promisedAmountInr != null) row.promisedAmountInr = request.promisedAmountInr.setScale(2, RoundingMode.HALF_UP)
    if (request.promisedDate != null) row.promisedDate = request.promisedDate
    if (request.ownerId != null) row.ownerId = request.ownerId
    if (status == "RESOLVED") {
      row.resolvedAt = Instant.now()
      row.resolutionNote = request.note
        ?.trim()
        ?.ifBlank { null }
        ?.take(400) ?: "Resolved"
    }
    row.updatedBy = actorId
    return CreditFollowUpView.from(followUpRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun listReminders(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<CollectionReminderView> {
    val filter = status?.trim()?.uppercase()?.ifBlank { null }
    val rows =
      if (patientId != null) {
        reminderRepository.findByHospitalIdAndPatientIdOrderByCreatedAtDesc(hospitalId, patientId)
      } else {
        reminderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      }
    return rows.filter { filter == null || it.status == filter }.map { CollectionReminderView.from(it) }
  }

  @Transactional
  fun createReminder(
    hospitalId: UUID,
    request: CollectionReminderRequest,
    actorId: UUID?,
  ): CollectionReminderView {
    var patientId = request.patientId
    var amountDue = request.amountDueInr
    var invoiceNumber: String? = null
    val reminderInvoiceId = request.invoiceId
    if (reminderInvoiceId != null) {
      val invoice = invoiceRepository.findById(reminderInvoiceId).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
      if (invoice.hospitalId != hospitalId) throw IllegalArgumentException("INVOICE_NOT_FOUND")
      if (patientId != null && patientId != invoice.patientId) throw IllegalArgumentException("REMINDER_PATIENT_MISMATCH")
      patientId = invoice.patientId
      invoiceNumber = invoice.invoiceNumber
      if (amountDue == null) amountDue = invoice.amountDueInr
    }
    val resolvedPatientId = patientId ?: throw IllegalArgumentException("REMINDER_PATIENT_REQUIRED")
    requirePatient(hospitalId, resolvedPatientId)
    val channel = request.channel.trim().uppercase()
    if (channel !in reminderChannels) throw IllegalArgumentException("REMINDER_CHANNEL_INVALID")
    val due = amountDue?.setScale(2, RoundingMode.HALF_UP)
    if (due != null && due.signum() < 0) throw IllegalArgumentException("REMINDER_AMOUNT_INVALID")
    val message =
      request.message
        ?.trim()
        ?.ifBlank { null }
        ?.take(500)
        ?: "Outstanding ${due ?: BigDecimal.ZERO} on invoice ${invoiceNumber ?: "your account"}. Please clear at the billing counter.".take(500)
    val saved =
      reminderRepository.save(
        CollectionReminder(
          hospitalId = hospitalId,
          patientId = resolvedPatientId,
          invoiceId = reminderInvoiceId,
          channel = channel,
          status = "PENDING",
          dueDate = request.dueDate ?: LocalDate.now(),
          amountDueInr = due,
          message = message,
        ).also { it.createdBy = actorId },
      )
    return CollectionReminderView.from(saved)
  }

  @Transactional
  fun markReminderSent(
    hospitalId: UUID,
    id: UUID,
    actorId: UUID?,
  ): CollectionReminderView {
    val row =
      reminderRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REMINDER_NOT_FOUND")
    if (row.status == "CANCELLED") throw IllegalStateException("REMINDER_CANCELLED")
    row.status = "SENT"
    row.sentAt = Instant.now()
    row.sentBy = actorId
    row.updatedBy = actorId
    return CollectionReminderView.from(reminderRepository.save(row))
  }

  @Transactional
  fun generateReminders(
    hospitalId: UUID,
    request: GenerateRemindersRequest,
    actorId: UUID?,
  ): Map<String, Any?> {
    val channel = request.channel.trim().uppercase()
    if (channel !in reminderChannels) throw IllegalArgumentException("REMINDER_CHANNEL_INVALID")
    val aging = aging(hospitalId, request.asOf)
    val rows = aging["rows"] as List<*>
    var created = 0
    var skipped = 0
    rows.filterIsInstance<CreditAgingRowView>().forEach { row ->
      if (row.daysOverdue < request.minDaysOverdue) return@forEach
      val invoiceId = row.invoiceId ?: return@forEach
      val existing =
        reminderRepository.findByHospitalIdAndInvoiceIdAndChannelAndStatus(hospitalId, invoiceId, channel, "PENDING")
      if (existing.isNotEmpty()) {
        skipped++
        return@forEach
      }
      reminderRepository.save(
        CollectionReminder(
          hospitalId = hospitalId,
          patientId = row.patientId,
          invoiceId = invoiceId,
          channel = channel,
          status = "PENDING",
          dueDate = LocalDate.now(),
          amountDueInr = row.amountDueInr,
          message =
            "Invoice ${row.invoiceNumber} has outstanding ${row.amountDueInr} (${row.daysOverdue} days). Please clear at the billing counter.".take(
              500,
            ),
        ).also { it.createdBy = actorId },
      )
      created++
    }
    return mapOf(
      "channel" to channel,
      "createdCount" to created,
      "skippedCount" to skipped,
      "minDaysOverdue" to request.minDaysOverdue,
      "outstandingInr" to aging["totalOutstandingInr"],
    )
  }

  @Transactional(readOnly = true)
  fun statementRows(
    hospitalId: UUID,
    patientId: UUID,
    from: Instant?,
    to: Instant?,
  ): CreditLedgerView {
    val ledger = ledger(hospitalId, patientId)
    if (from == null && to == null) return ledger
    val filtered =
      ledger.entries.filter { entry ->
        val at = entry.occurredAt ?: return@filter false
        (from == null || !at.isBefore(from)) && (to == null || !at.isAfter(to))
      }
    return ledger.copy(
      entries = filtered,
      totalDebitedInr = filtered.filter { it.entryType == "DEBIT" }.fold(BigDecimal.ZERO) { acc, e -> acc + e.amountInr }.setScale(2, RoundingMode.HALF_UP),
      totalCreditedInr = filtered.filter { it.entryType == "CREDIT" }.fold(BigDecimal.ZERO) { acc, e -> acc + e.amountInr }.setScale(2, RoundingMode.HALF_UP),
    )
  }
}
