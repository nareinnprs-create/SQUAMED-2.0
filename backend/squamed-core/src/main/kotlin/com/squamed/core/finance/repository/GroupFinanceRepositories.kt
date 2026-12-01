package com.squamed.core.finance.repository

import com.squamed.core.finance.domain.FxForward
import com.squamed.core.finance.domain.FxRate
import com.squamed.core.finance.domain.IntercompanyTransaction
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDate
import java.util.UUID

interface FxRateRepository : JpaRepository<FxRate, UUID> {
  fun findFirstByBaseCurrencyAndQuoteCurrencyAndAsOfLessThanEqualOrderByAsOfDesc(
    baseCurrency: String,
    quoteCurrency: String,
    asOf: LocalDate,
  ): FxRate?

  fun findByBaseCurrencyAndQuoteCurrencyAndAsOf(
    baseCurrency: String,
    quoteCurrency: String,
    asOf: LocalDate,
  ): FxRate?

  fun findAllByOrderByAsOfDesc(): List<FxRate>

  fun findByBaseCurrencyAndQuoteCurrencyAndAsOfBetween(
    baseCurrency: String,
    quoteCurrency: String,
    start: LocalDate,
    end: LocalDate,
  ): List<FxRate>
}

interface IntercompanyTransactionRepository : JpaRepository<IntercompanyTransaction, UUID> {
  fun findByGroupIdOrderByCreatedAtDesc(groupId: UUID): List<IntercompanyTransaction>

  fun findByGroupIdAndStatus(
    groupId: UUID,
    status: String,
  ): List<IntercompanyTransaction>
}

interface FxForwardRepository : JpaRepository<FxForward, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FxForward?

  fun findByHospitalIdOrderByMaturityAsc(hospitalId: UUID): List<FxForward>
}
