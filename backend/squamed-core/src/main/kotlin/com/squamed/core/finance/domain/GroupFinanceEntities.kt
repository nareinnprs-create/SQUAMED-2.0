package com.squamed.core.finance.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

// 08.06: one rate per pair per day. A missing rate is an error, never an assumed 1:1.
@Entity
@Table(name = "fx_rate", schema = "finance")
class FxRate(
  @Column(name = "base_currency", nullable = false, length = 10)
  var baseCurrency: String,
  @Column(name = "quote_currency", nullable = false, length = 10)
  var quoteCurrency: String,
  @Column(name = "rate", nullable = false, precision = 18, scale = 8)
  var rate: BigDecimal,
  @Column(name = "as_of", nullable = false)
  var asOf: LocalDate,
  @Column(name = "source", length = 60)
  var source: String? = null,
) : BaseEntity()

@Entity
@Table(name = "intercompany_transaction", schema = "finance")
class IntercompanyTransaction(
  @Column(name = "group_id", nullable = false)
  var groupId: UUID,
  @Column(name = "from_hospital_id", nullable = false)
  var fromHospitalId: UUID,
  @Column(name = "to_hospital_id", nullable = false)
  var toHospitalId: UUID,
  @Column(name = "amount", nullable = false, precision = 14, scale = 2)
  var amount: BigDecimal,
  @Column(name = "currency", nullable = false, length = 10)
  var currency: String,
  @Column(name = "description", length = 300)
  var description: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "POSTED",
  // 08.06: the counterparty's own booked amount, in the transaction currency. Until it is confirmed
  // the transaction is eliminated in full (today's behaviour); once confirmed, only the agreed amount
  // is eliminated and any difference stays visible in the consolidated figures.
  @Column(name = "counterparty_amount", precision = 14, scale = 2)
  var counterpartyAmount: BigDecimal? = null,
  @Column(name = "counterparty_confirmed_at")
  var counterpartyConfirmedAt: java.time.Instant? = null,
  @Column(name = "counterparty_confirmed_by")
  var counterpartyConfirmedBy: UUID? = null,
) : BaseEntity()

// 08.06: a forward contract. The notional is in `baseCurrency`; `contractedRate` is quote-per-base.
@Entity
@Table(name = "fx_forward", schema = "finance")
class FxForward(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "counterparty", nullable = false, length = 200)
  var counterparty: String,
  @Column(name = "base_currency", nullable = false, length = 10)
  var baseCurrency: String,
  @Column(name = "quote_currency", nullable = false, length = 10)
  var quoteCurrency: String,
  @Column(name = "notional", nullable = false, precision = 18, scale = 2)
  var notional: BigDecimal,
  @Column(name = "contracted_rate", nullable = false, precision = 18, scale = 8)
  var contractedRate: BigDecimal,
  @Column(name = "maturity", nullable = false)
  var maturity: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "settled_at")
  var settledAt: java.time.Instant? = null,
) : BaseEntity()
