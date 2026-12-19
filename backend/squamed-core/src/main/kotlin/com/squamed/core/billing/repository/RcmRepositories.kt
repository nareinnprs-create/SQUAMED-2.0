package com.squamed.core.billing.repository

import com.squamed.core.billing.domain.BillingPriceList
import com.squamed.core.billing.domain.BillingPriceListItem
import com.squamed.core.billing.domain.CashierHandover
import com.squamed.core.billing.domain.DoctorPayout
import com.squamed.core.billing.domain.DoctorShareRule
import com.squamed.core.billing.domain.EWayBill
import com.squamed.core.billing.domain.FinalBillAudit
import com.squamed.core.billing.domain.HsnSacCode
import com.squamed.core.billing.domain.RefundApprovalRule
import com.squamed.core.billing.domain.SplitBillAllocation
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface BillingPriceListRepository : JpaRepository<BillingPriceList, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BillingPriceList?

  fun findByHospitalIdOrderByNameAsc(hospitalId: UUID): List<BillingPriceList>

  fun findByHospitalIdAndName(
    hospitalId: UUID,
    name: String,
  ): BillingPriceList?
}

interface BillingPriceListItemRepository : JpaRepository<BillingPriceListItem, UUID> {
  fun findByPriceListIdOrderByCodeAsc(priceListId: UUID): List<BillingPriceListItem>

  fun findByPriceListIdAndCode(
    priceListId: UUID,
    code: String,
  ): BillingPriceListItem?

  fun findByIdAndPriceListId(
    id: UUID,
    priceListId: UUID,
  ): BillingPriceListItem?
}

interface DoctorShareRuleRepository : JpaRepository<DoctorShareRule, UUID> {
  fun findByHospitalIdOrderByDoctorNameAsc(hospitalId: UUID): List<DoctorShareRule>

  fun findByHospitalIdAndDoctorIdAndIsActiveTrue(
    hospitalId: UUID,
    doctorId: UUID,
  ): List<DoctorShareRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DoctorShareRule?
}

interface DoctorPayoutRepository : JpaRepository<DoctorPayout, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DoctorPayout?

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DoctorPayout>

  fun findByHospitalIdAndPeriodOrderByDoctorNameAsc(
    hospitalId: UUID,
    period: String,
  ): List<DoctorPayout>

  fun findByHospitalIdAndSourceTypeAndSourceIdAndDoctorId(
    hospitalId: UUID,
    sourceType: String,
    sourceId: UUID,
    doctorId: UUID,
  ): DoctorPayout?

  fun findByHospitalIdAndChargeIdAndDoctorId(
    hospitalId: UUID,
    chargeId: UUID,
    doctorId: UUID,
  ): List<DoctorPayout>

  fun findByHospitalIdAndDoctorIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    doctorId: UUID,
  ): List<DoctorPayout>
}

interface SplitBillAllocationRepository : JpaRepository<SplitBillAllocation, UUID> {
  fun findByInvoiceIdOrderByCreatedAtAsc(invoiceId: UUID): List<SplitBillAllocation>

  fun findByInvoiceIdAndHospitalIdOrderByCreatedAtAsc(
    invoiceId: UUID,
    hospitalId: UUID,
  ): List<SplitBillAllocation>
}

interface FinalBillAuditRepository : JpaRepository<FinalBillAudit, UUID> {
  fun findByInvoiceIdOrderByAuditedAtDesc(invoiceId: UUID): List<FinalBillAudit>

  fun findFirstByInvoiceIdOrderByAuditedAtDesc(invoiceId: UUID): FinalBillAudit?
}

interface RefundApprovalRuleRepository : JpaRepository<RefundApprovalRule, UUID> {
  fun findByHospitalIdAndIsActiveTrueOrderByMinAmountInrAsc(hospitalId: UUID): List<RefundApprovalRule>

  fun findByHospitalIdOrderByMinAmountInrAsc(hospitalId: UUID): List<RefundApprovalRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RefundApprovalRule?
}

interface CashierHandoverRepository : JpaRepository<CashierHandover, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CashierHandover?

  fun findByHospitalIdOrderByHandedAtDesc(hospitalId: UUID): List<CashierHandover>
}

interface EWayBillRepository : JpaRepository<EWayBill, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EWayBill?

  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<EWayBill>

  fun findByInvoiceIdOrderByGeneratedAtDesc(invoiceId: UUID): List<EWayBill>
}

interface HsnSacCodeRepository : JpaRepository<HsnSacCode, UUID> {
  fun findByCode(code: String): HsnSacCode?

  fun findByIsActiveTrueOrderByCodeAsc(): List<HsnSacCode>

  @Query(
    "select h from HsnSacCode h where h.isActive = true and " +
      "(lower(h.code) like lower(concat('%', :q, '%')) or lower(h.description) like lower(concat('%', :q, '%'))) order by h.code",
  )
  fun search(
    @Param("q") query: String,
  ): List<HsnSacCode>
}
