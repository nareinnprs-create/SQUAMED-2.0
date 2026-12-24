package com.squamed.core.hr.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "statutory_payroll_run", schema = "hr")
class StatutoryPayrollRun(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "period_month", nullable = false)
  var periodMonth: Int,
  @Column(name = "period_year", nullable = false)
  var periodYear: Int,
  @Column(name = "employee_id")
  var employeeId: UUID? = null,
  @Column(name = "employee_name", length = 200)
  var employeeName: String? = null,
  @Column(name = "gross_inr", nullable = false, precision = 12, scale = 2)
  var grossInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "pf_wages_inr", nullable = false, precision = 12, scale = 2)
  var pfWagesInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "pf_employee_inr", nullable = false, precision = 12, scale = 2)
  var pfEmployeeInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "pf_employer_inr", nullable = false, precision = 12, scale = 2)
  var pfEmployerInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "esi_employee_inr", nullable = false, precision = 12, scale = 2)
  var esiEmployeeInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "esi_employer_inr", nullable = false, precision = 12, scale = 2)
  var esiEmployerInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "pt_inr", nullable = false, precision = 12, scale = 2)
  var ptInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "tds_inr", nullable = false, precision = 12, scale = 2)
  var tdsInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "gratuity_provision_inr", nullable = false, precision = 12, scale = 2)
  var gratuityProvisionInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "bonus_inr", nullable = false, precision = 12, scale = 2)
  var bonusInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "net_pay_inr", nullable = false, precision = 12, scale = 2)
  var netPayInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "computed_at", nullable = false)
  var computedAt: Instant = Instant.now(),
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "statutory_return", schema = "hr")
class StatutoryReturn(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "return_type", nullable = false, length = 20)
  var returnType: String,
  @Column(name = "period_month", nullable = false)
  var periodMonth: Int,
  @Column(name = "period_year", nullable = false)
  var periodYear: Int,
  @Column(name = "employee_count", nullable = false)
  var employeeCount: Int = 0,
  @Column(name = "total_employee_inr", nullable = false, precision = 14, scale = 2)
  var totalEmployeeInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_employer_inr", nullable = false, precision = 14, scale = 2)
  var totalEmployerInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_tax_inr", nullable = false, precision = 14, scale = 2)
  var totalTaxInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "GENERATED",
  @Column(name = "file_reference", length = 200)
  var fileReference: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload", columnDefinition = "jsonb")
  var payload: String? = null,
  @Column(name = "generated_at", nullable = false)
  var generatedAt: Instant = Instant.now(),
  @Column(name = "filed_at")
  var filedAt: Instant? = null,
) : BaseEntity()
