package com.squamed.core.finance.service

import com.squamed.core.finance.domain.FxForward
import com.squamed.core.finance.repository.FxForwardRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.UUID

data class FxForwardView(
  val id: UUID?,
  val hospitalId: UUID,
  val counterparty: String,
  val baseCurrency: String,
  val quoteCurrency: String,
  val notional: BigDecimal,
  val contractedRate: BigDecimal,
  val maturity: LocalDate,
  val status: String,
  val settledAt: java.time.Instant?,
  /** Closing rate at the valuation date, when one exists. */
  val closingRate: BigDecimal?,
  /** Notional × (closing − contracted): positive means the contract is in the money. */
  val markToMarket: BigDecimal?,
)

data class FxExposureLine(
  val baseCurrency: String,
  val quoteCurrency: String,
  val contracts: Int,
  val notional: BigDecimal,
  val markToMarket: BigDecimal,
)

data class FxExposureView(
  val hospitalId: UUID,
  val asOf: LocalDate,
  val lines: List<FxExposureLine>,
  val totalMarkToMarket: BigDecimal,
)

/**
 * 08.06: the international desk. Recording a forward and marking it to the closing rate is arithmetic;
 * deciding to hedge is not, so nothing here chooses a rate or a counterparty for anyone.
 *
 * Mark-to-market is not posted to the ledger: an open forward is a commitment, and booking an unrealised
 * gain on it every close is a policy the hospital's accountants must choose, not one this service makes.
 */
@Service
class FxForwardService(
  private val forwardRepository: FxForwardRepository,
  private val fxRateRepository: com.squamed.core.finance.repository.FxRateRepository,
) {
  @Transactional
  fun record(
    hospitalId: UUID,
    counterparty: String,
    baseCurrency: String,
    quoteCurrency: String,
    notional: BigDecimal,
    contractedRate: BigDecimal,
    maturity: LocalDate,
    actorId: UUID?,
  ): FxForwardView {
    require(counterparty.isNotBlank()) { "FX_FORWARD_COUNTERPARTY_REQUIRED" }
    require(notional.signum() > 0) { "FX_FORWARD_NOTIONAL_INVALID" }
    require(contractedRate.signum() > 0) { "FX_FORWARD_RATE_INVALID" }
    require(baseCurrency.uppercase() != quoteCurrency.uppercase()) { "FX_FORWARD_PAIR_INVALID" }
    require(!maturity.isBefore(LocalDate.now())) { "FX_FORWARD_MATURITY_IN_PAST" }
    val forward =
      forwardRepository.save(
        FxForward(
          hospitalId = hospitalId,
          counterparty = counterparty.trim(),
          baseCurrency = baseCurrency.uppercase(),
          quoteCurrency = quoteCurrency.uppercase(),
          notional = notional,
          contractedRate = contractedRate,
          maturity = maturity,
        ).also { it.createdBy = actorId },
      )
    return view(forward, LocalDate.now())
  }

  @Transactional
  fun settle(
    hospitalId: UUID,
    forwardId: UUID,
    actorId: UUID?,
  ): FxForwardView {
    val forward =
      forwardRepository.findByIdAndHospitalId(forwardId, hospitalId)
        ?: throw IllegalArgumentException("FX_FORWARD_NOT_FOUND")
    require(forward.status == "OPEN") { "FX_FORWARD_NOT_OPEN" }
    forward.status = "SETTLED"
    forward.settledAt = java.time.Instant.now()
    forward.updatedBy = actorId
    return view(forwardRepository.save(forward), LocalDate.now())
  }

  @Transactional(readOnly = true)
  fun list(
    hospitalId: UUID,
    asOf: LocalDate,
  ): List<FxForwardView> = forwardRepository.findByHospitalIdOrderByMaturityAsc(hospitalId).map { view(it, asOf) }

  @Transactional(readOnly = true)
  fun exposure(
    hospitalId: UUID,
    asOf: LocalDate,
  ): FxExposureView {
    val open = forwardRepository.findByHospitalIdOrderByMaturityAsc(hospitalId).filter { it.status == "OPEN" }
    val lines =
      open
        .groupBy { it.baseCurrency to it.quoteCurrency }
        .map { (pair, contracts) ->
          FxExposureLine(
            baseCurrency = pair.first,
            quoteCurrency = pair.second,
            contracts = contracts.size,
            notional = contracts.fold(BigDecimal.ZERO) { acc, forward -> acc + forward.notional },
            markToMarket =
              contracts
                .mapNotNull { markToMarket(it, asOf) }
                .fold(BigDecimal.ZERO) { acc, value -> acc + value },
          )
        }.sortedByDescending { it.notional }
    return FxExposureView(
      hospitalId = hospitalId,
      asOf = asOf,
      lines = lines,
      totalMarkToMarket = lines.fold(BigDecimal.ZERO) { acc, line -> acc + line.markToMarket },
    )
  }

  private fun view(
    forward: FxForward,
    asOf: LocalDate,
  ): FxForwardView {
    val closing = closingRate(forward, asOf)
    return FxForwardView(
      id = forward.id,
      hospitalId = forward.hospitalId,
      counterparty = forward.counterparty,
      baseCurrency = forward.baseCurrency,
      quoteCurrency = forward.quoteCurrency,
      notional = forward.notional,
      contractedRate = forward.contractedRate,
      maturity = forward.maturity,
      status = forward.status,
      settledAt = forward.settledAt,
      closingRate = closing,
      markToMarket = closing?.let { (it - forward.contractedRate).multiply(forward.notional).setScale(2, RoundingMode.HALF_UP) },
    )
  }

  /**
   * A missing rate is reported as absent, never assumed 1:1 - the same rule consolidation follows.
   * Read from the rate table directly: `convert` rounds to two decimals, which turns 0.026 into 0.03.
   */
  private fun closingRate(
    forward: FxForward,
    asOf: LocalDate,
  ): BigDecimal? {
    val direct =
      fxRateRepository.findFirstByBaseCurrencyAndQuoteCurrencyAndAsOfLessThanEqualOrderByAsOfDesc(
        forward.baseCurrency,
        forward.quoteCurrency,
        asOf,
      )
    if (direct != null) return direct.rate
    val inverse =
      fxRateRepository.findFirstByBaseCurrencyAndQuoteCurrencyAndAsOfLessThanEqualOrderByAsOfDesc(
        forward.quoteCurrency,
        forward.baseCurrency,
        asOf,
      )
    return inverse?.let { BigDecimal.ONE.divide(it.rate, 8, RoundingMode.HALF_UP) }
  }

  private fun markToMarket(
    forward: FxForward,
    asOf: LocalDate,
  ): BigDecimal? =
    closingRate(forward, asOf)?.let {
      (it - forward.contractedRate).multiply(forward.notional).setScale(2, RoundingMode.HALF_UP)
    }
}
