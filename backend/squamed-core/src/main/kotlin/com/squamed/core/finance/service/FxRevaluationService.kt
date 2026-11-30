package com.squamed.core.finance.service

import com.squamed.core.finance.repository.IntercompanyTransactionRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

data class RevaluationLine(
  val documentRef: String,
  val currency: String,
  val outstanding: BigDecimal,
  val originalBase: BigDecimal,
  val revaluedBase: BigDecimal,
  val delta: BigDecimal,
)

data class RevaluationResult(
  val hospitalId: UUID,
  val asOf: LocalDate,
  val baseCurrency: String,
  val lines: List<RevaluationLine>,
  val netDelta: BigDecimal,
  val journalId: UUID?,
)

/**
 * 08.06: closing-rate revaluation of open foreign-currency balances. In this platform the balances
 * that are genuinely in another currency are the **intercompany** ones: an invoice is always issued
 * in its hospital's own currency, but a group company can be billed in a different one.
 *
 * Idempotent by (hospital, asOf): `postJournal` refuses a duplicate (sourceType, sourceId), so
 * re-running the same closing date cannot double-book the revaluation.
 */
@Service
class FxRevaluationService(
  private val hospitalRepository: HospitalRepository,
  private val intercompanyRepository: IntercompanyTransactionRepository,
  private val groupFinanceService: GroupFinanceService,
  private val financeService: FinanceService,
) {
  companion object {
    private const val AR_CONTROL = "1100"
    private const val FX_GAIN_LOSS = "4900"
    private const val SOURCE_TYPE = "FX_REVALUATION"
  }

  @Transactional
  fun revalue(
    hospitalId: UUID,
    asOf: LocalDate,
    actorId: UUID?,
  ): RevaluationResult {
    val hospital = hospitalRepository.findById(hospitalId).orElseThrow { IllegalArgumentException("HOSPITAL_NOT_FOUND") }
    val base = hospital.currency
    val lines = mutableListOf<RevaluationLine>()

    // Only transactions this hospital is a party to, and only those in another currency.
    intercompanyRepository
      .findAll()
      .asSequence()
      .filter { (it.fromHospitalId == hospitalId || it.toHospitalId == hospitalId) && it.status == "POSTED" }
      .filter { !it.currency.equals(base, ignoreCase = true) }
      .forEach { tx ->
        val bookedOn = tx.createdAt?.atZone(java.time.ZoneOffset.UTC)?.toLocalDate() ?: asOf
        val original = groupFinanceService.convert(tx.amount, tx.currency, base, bookedOn)
        val revalued = groupFinanceService.convert(tx.amount, tx.currency, base, asOf)
        // Sign by side: the receiving hospital holds a receivable, the paying one a payable, so the
        // same rate move is a gain to one and a loss to the other.
        val sign = if (tx.toHospitalId == hospitalId) BigDecimal.ONE else BigDecimal.ONE.negate()
        lines +=
          RevaluationLine(
            documentRef = tx.id.toString().take(8),
            currency = tx.currency,
            outstanding = tx.amount,
            originalBase = original,
            revaluedBase = revalued,
            delta = (revalued - original).multiply(sign),
          )
      }

    val net = lines.fold(BigDecimal.ZERO) { acc, line -> acc + line.delta }
    if (net.signum() == 0) {
      return RevaluationResult(hospitalId, asOf, base, lines, BigDecimal.ZERO, null)
    }
    val debit = if (net.signum() > 0) AR_CONTROL else FX_GAIN_LOSS
    val credit = if (net.signum() > 0) FX_GAIN_LOSS else AR_CONTROL
    val entry =
      financeService.postJournal(
        hospitalId = hospitalId,
        entryDate = asOf,
        sourceType = SOURCE_TYPE,
        sourceId = UUID.nameUUIDFromBytes("$hospitalId|$asOf".toByteArray()),
        description = "FX revaluation at $asOf",
        lines =
          listOf(
            JournalLineInput(debit, net.abs(), BigDecimal.ZERO),
            JournalLineInput(credit, BigDecimal.ZERO, net.abs()),
          ),
        actorId = actorId,
      )
    return RevaluationResult(hospitalId, asOf, base, lines, net, entry?.id)
  }
}
