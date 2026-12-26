package com.squamed.core.findepth.repository

import com.squamed.core.findepth.domain.FinDepthApInvoice
import com.squamed.core.findepth.domain.FinDepthArInvoice
import com.squamed.core.findepth.domain.FinDepthBankReconciliation
import com.squamed.core.findepth.domain.FinDepthBudgetLine
import com.squamed.core.findepth.domain.FinDepthFixedAsset
import com.squamed.core.findepth.domain.FinDepthGlAccount
import com.squamed.core.findepth.domain.FinDepthGlJournal
import com.squamed.core.findepth.domain.FinDepthMisReport
import com.squamed.core.findepth.domain.FinDepthPeriodClose
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface FinDepthGlAccountRepository : JpaRepository<FinDepthGlAccount, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FinDepthGlAccount>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinDepthGlAccount?
}

interface FinDepthGlJournalRepository : JpaRepository<FinDepthGlJournal, UUID> {
  fun findByHospitalIdOrderByJournalDateDesc(hospitalId: UUID): List<FinDepthGlJournal>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinDepthGlJournal?
}

interface FinDepthApInvoiceRepository : JpaRepository<FinDepthApInvoice, UUID> {
  fun findByHospitalIdOrderByInvoiceDateDesc(hospitalId: UUID): List<FinDepthApInvoice>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinDepthApInvoice?
}

interface FinDepthArInvoiceRepository : JpaRepository<FinDepthArInvoice, UUID> {
  fun findByHospitalIdOrderByInvoiceDateDesc(hospitalId: UUID): List<FinDepthArInvoice>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinDepthArInvoice?
}

interface FinDepthBudgetLineRepository : JpaRepository<FinDepthBudgetLine, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FinDepthBudgetLine>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinDepthBudgetLine?
}

interface FinDepthFixedAssetRepository : JpaRepository<FinDepthFixedAsset, UUID> {
  fun findByHospitalIdOrderByPurchaseDateDesc(hospitalId: UUID): List<FinDepthFixedAsset>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinDepthFixedAsset?
}

interface FinDepthBankReconciliationRepository : JpaRepository<FinDepthBankReconciliation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FinDepthBankReconciliation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinDepthBankReconciliation?
}

interface FinDepthPeriodCloseRepository : JpaRepository<FinDepthPeriodClose, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FinDepthPeriodClose>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinDepthPeriodClose?
}

interface FinDepthMisReportRepository : JpaRepository<FinDepthMisReport, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FinDepthMisReport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FinDepthMisReport?
}
