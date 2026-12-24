package com.squamed.core.hr.api

import com.squamed.core.hr.domain.StatutoryPayrollRun
import com.squamed.core.hr.domain.StatutoryReturn
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class StatutoryPayrollCalculateDto(
  val periodMonth: Int,
  val periodYear: Int,
  val employeeId: UUID? = null,
  val employeeName: String? = null,
  val basicInr: BigDecimal,
  val daInr: BigDecimal? = null,
  val hraInr: BigDecimal? = null,
  val allowancesInr: BigDecimal? = null,
  val overtimeInr: BigDecimal? = null,
  val bonusInr: BigDecimal? = null,
  val pfApplicable: Boolean? = null,
  val esiApplicable: Boolean? = null,
  val ptState: String? = null,
  val regime: String? = null,
)

data class StatutoryPayrollRunView(
  val id: UUID?,
  val hospitalId: UUID,
  val periodMonth: Int,
  val periodYear: Int,
  val employeeId: UUID?,
  val employeeName: String?,
  val grossInr: BigDecimal,
  val pfWagesInr: BigDecimal,
  val pfEmployeeInr: BigDecimal,
  val pfEmployerInr: BigDecimal,
  val esiEmployeeInr: BigDecimal,
  val esiEmployerInr: BigDecimal,
  val ptInr: BigDecimal,
  val tdsInr: BigDecimal,
  val gratuityProvisionInr: BigDecimal,
  val bonusInr: BigDecimal,
  val netPayInr: BigDecimal,
  val status: String,
  val computedAt: Instant,
  val notes: String?,
) {
  companion object {
    fun from(e: StatutoryPayrollRun) =
      StatutoryPayrollRunView(
        id = e.id,
        hospitalId = e.hospitalId,
        periodMonth = e.periodMonth,
        periodYear = e.periodYear,
        employeeId = e.employeeId,
        employeeName = e.employeeName,
        grossInr = e.grossInr,
        pfWagesInr = e.pfWagesInr,
        pfEmployeeInr = e.pfEmployeeInr,
        pfEmployerInr = e.pfEmployerInr,
        esiEmployeeInr = e.esiEmployeeInr,
        esiEmployerInr = e.esiEmployerInr,
        ptInr = e.ptInr,
        tdsInr = e.tdsInr,
        gratuityProvisionInr = e.gratuityProvisionInr,
        bonusInr = e.bonusInr,
        netPayInr = e.netPayInr,
        status = e.status,
        computedAt = e.computedAt,
        notes = e.notes,
      )
  }
}

data class StatutoryReturnGenerateDto(
  val returnType: String,
  val periodMonth: Int,
  val periodYear: Int,
)

data class StatutoryReturnFileDto(
  val fileReference: String? = null,
)

data class StatutoryReturnView(
  val id: UUID?,
  val hospitalId: UUID,
  val returnType: String,
  val periodMonth: Int,
  val periodYear: Int,
  val employeeCount: Int,
  val totalEmployeeInr: BigDecimal,
  val totalEmployerInr: BigDecimal,
  val totalTaxInr: BigDecimal,
  val status: String,
  val fileReference: String?,
  val payload: String?,
  val generatedAt: Instant,
  val filedAt: Instant?,
) {
  companion object {
    fun from(e: StatutoryReturn) =
      StatutoryReturnView(
        id = e.id,
        hospitalId = e.hospitalId,
        returnType = e.returnType,
        periodMonth = e.periodMonth,
        periodYear = e.periodYear,
        employeeCount = e.employeeCount,
        totalEmployeeInr = e.totalEmployeeInr,
        totalEmployerInr = e.totalEmployerInr,
        totalTaxInr = e.totalTaxInr,
        status = e.status,
        fileReference = e.fileReference,
        payload = e.payload,
        generatedAt = e.generatedAt,
        filedAt = e.filedAt,
      )
  }
}
