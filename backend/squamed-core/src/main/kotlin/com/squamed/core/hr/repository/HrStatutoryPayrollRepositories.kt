package com.squamed.core.hr.repository

import com.squamed.core.hr.domain.StatutoryPayrollRun
import com.squamed.core.hr.domain.StatutoryReturn
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface StatutoryPayrollRunRepository : JpaRepository<StatutoryPayrollRun, UUID> {
  fun findByHospitalIdOrderByPeriodYearDescPeriodMonthDescCreatedAtDesc(hospitalId: UUID): List<StatutoryPayrollRun>

  fun findByHospitalIdAndPeriodMonthAndPeriodYearOrderByCreatedAtAsc(
    hospitalId: UUID,
    periodMonth: Int,
    periodYear: Int,
  ): List<StatutoryPayrollRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StatutoryPayrollRun?
}

interface StatutoryReturnRepository : JpaRepository<StatutoryReturn, UUID> {
  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<StatutoryReturn>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StatutoryReturn?
}
