package com.squamed.core.dialysisplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "pmndp_claim", schema = "dialysisplus")
class DialysisPlusPmndpClaim(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "session_date", nullable = false)
  var sessionDate: LocalDate,
  @Column(name = "package_code", length = 80)
  var packageCode: String? = null,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "settled_at")
  var settledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "dialyzer_reuse", schema = "dialysisplus")
class DialysisPlusDialyzerReuse(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "dialyzer_code", nullable = false, length = 80)
  var dialyzerCode: String,
  @Column(name = "reuse_no", nullable = false)
  var reuseNo: Int,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IN_USE",
  @Column(name = "last_used_at")
  var lastUsedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "water_quality_log", schema = "dialysisplus")
class DialysisPlusWaterQualityLog(
  hospitalId: UUID,
  @Column(name = "location", nullable = false, length = 120)
  var location: String,
  @Column(name = "test_type", nullable = false, length = 20)
  var testType: String,
  @Column(name = "result", length = 120)
  var result: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PASS",
  @Column(name = "tested_at", nullable = false)
  var testedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "hepatitis_isolation", schema = "dialysisplus")
class DialysisPlusHepatitisIsolation(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "machine_code", nullable = false, length = 60)
  var machineCode: String,
  @Column(name = "isolation_type", nullable = false, length = 20)
  var isolationType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "vascular_access", schema = "dialysisplus")
class DialysisPlusVascularAccess(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "access_type", nullable = false, length = 20)
  var accessType: String,
  @Column(name = "site", length = 120)
  var site: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "FUNCTIONAL",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "anemia_protocol", schema = "dialysisplus")
class DialysisPlusAnemiaProtocol(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "hemoglobin_gdl", nullable = false, precision = 4, scale = 1)
  var hemoglobinGdl: BigDecimal,
  @Column(name = "esa_dose", length = 120)
  var esaDose: String? = null,
  @Column(name = "iron_status", length = 60)
  var ironStatus: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "peritoneal_dialysis", schema = "dialysisplus")
class DialysisPlusPeritonealDialysis(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "exchange_type", nullable = false, length = 20)
  var exchangeType: String,
  @Column(name = "cycles_per_day", nullable = false)
  var cyclesPerDay: Int,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "home_dialysis_visit", schema = "dialysisplus")
class DialysisPlusHomeDialysisVisit(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "visit_date", nullable = false)
  var visitDate: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)
