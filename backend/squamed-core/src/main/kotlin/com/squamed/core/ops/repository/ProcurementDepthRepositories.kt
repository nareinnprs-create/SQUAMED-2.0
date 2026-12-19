package com.squamed.core.ops.repository

import com.squamed.core.ops.domain.RateContract
import com.squamed.core.ops.domain.StockTag
import com.squamed.core.ops.domain.StockTransfer
import com.squamed.core.ops.domain.StockTransferLine
import com.squamed.core.ops.domain.Tender
import com.squamed.core.ops.domain.TenderBid
import com.squamed.core.ops.domain.VendorInvoice
import com.squamed.core.ops.domain.VendorScorecard
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface VendorInvoiceRepository : JpaRepository<VendorInvoice, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<VendorInvoice>

  fun findByHospitalIdAndMatchStatusOrderByCreatedAtDesc(
    hospitalId: UUID,
    status: String,
  ): List<VendorInvoice>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorInvoice?
}

interface VendorScorecardRepository : JpaRepository<VendorScorecard, UUID> {
  fun findByHospitalIdOrderByPeriodEndDesc(hospitalId: UUID): List<VendorScorecard>

  fun findByHospitalIdAndVendorIdOrderByPeriodEndDesc(
    hospitalId: UUID,
    vendorId: UUID,
  ): List<VendorScorecard>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorScorecard?
}

interface RateContractRepository : JpaRepository<RateContract, UUID> {
  fun findByHospitalIdOrderByValidToDesc(hospitalId: UUID): List<RateContract>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RateContract?

  fun findByHospitalIdAndVendorId(
    hospitalId: UUID,
    vendorId: UUID,
  ): List<RateContract>
}

interface TenderRepository : JpaRepository<Tender, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Tender>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Tender?
}

interface TenderBidRepository : JpaRepository<TenderBid, UUID> {
  fun findByTenderIdOrderByBidAmountAsc(tenderId: UUID): List<TenderBid>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TenderBid?

  fun findByTenderIdAndVendorId(
    tenderId: UUID,
    vendorId: UUID,
  ): TenderBid?
}

interface StockTransferRepository : JpaRepository<StockTransfer, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<StockTransfer>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StockTransfer?
}

interface StockTransferLineRepository : JpaRepository<StockTransferLine, UUID> {
  fun findByTransferId(transferId: UUID): List<StockTransferLine>
}

interface StockTagRepository : JpaRepository<StockTag, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<StockTag>

  fun findByHospitalIdAndTagValue(
    hospitalId: UUID,
    tagValue: String,
  ): StockTag?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StockTag?
}
