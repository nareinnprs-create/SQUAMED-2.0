package com.squamed.core.finext.repository

import com.squamed.core.finext.domain.FinExtBankStatementLine
import com.squamed.core.finext.domain.FinExtBudgetVariance
import com.squamed.core.finext.domain.FinExtCostCenter
import com.squamed.core.finext.domain.FinExtDepreciationEntry
import com.squamed.core.finext.domain.FinExtGlLine
import com.squamed.core.finext.domain.FinExtMisPack
import com.squamed.core.finext.domain.FinExtTaxFiling
import com.squamed.core.finext.domain.FinExtTdsReturn
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface FinExtGlLineRepository : JpaRepository<FinExtGlLine, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FinExtGlLine>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinExtGlLine?
}

interface FinExtCostCenterRepository : JpaRepository<FinExtCostCenter, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FinExtCostCenter>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinExtCostCenter?
}

interface FinExtBudgetVarianceRepository : JpaRepository<FinExtBudgetVariance, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FinExtBudgetVariance>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinExtBudgetVariance?
}

interface FinExtDepreciationEntryRepository : JpaRepository<FinExtDepreciationEntry, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FinExtDepreciationEntry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinExtDepreciationEntry?
}

interface FinExtBankStatementLineRepository : JpaRepository<FinExtBankStatementLine, UUID> {
  fun findByHospitalIdOrderByTxnDateDesc(hospitalId: UUID): List<FinExtBankStatementLine>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinExtBankStatementLine?
}

interface FinExtTaxFilingRepository : JpaRepository<FinExtTaxFiling, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FinExtTaxFiling>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinExtTaxFiling?
}

interface FinExtTdsReturnRepository : JpaRepository<FinExtTdsReturn, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FinExtTdsReturn>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinExtTdsReturn?
}

interface FinExtMisPackRepository : JpaRepository<FinExtMisPack, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FinExtMisPack>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinExtMisPack?
}
