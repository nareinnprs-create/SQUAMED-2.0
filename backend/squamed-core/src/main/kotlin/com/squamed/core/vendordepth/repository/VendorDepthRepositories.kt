package com.squamed.core.vendordepth.repository

import com.squamed.core.vendordepth.domain.VendorDepthColdChainExcursion
import com.squamed.core.vendordepth.domain.VendorDepthExpiryAlert
import com.squamed.core.vendordepth.domain.VendorDepthGemTender
import com.squamed.core.vendordepth.domain.VendorDepthGoodsReceiptNote
import com.squamed.core.vendordepth.domain.VendorDepthItcClaim
import com.squamed.core.vendordepth.domain.VendorDepthPurchaseOrder
import com.squamed.core.vendordepth.domain.VendorDepthPurchaseReturnNote
import com.squamed.core.vendordepth.domain.VendorDepthStockForecast
import com.squamed.core.vendordepth.domain.VendorDepthVendorPortalAccount
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface VendorDepthVendorPortalAccountRepository : JpaRepository<VendorDepthVendorPortalAccount, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<VendorDepthVendorPortalAccount>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorDepthVendorPortalAccount?
}

interface VendorDepthGemTenderRepository : JpaRepository<VendorDepthGemTender, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<VendorDepthGemTender>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorDepthGemTender?
}

interface VendorDepthPurchaseOrderRepository : JpaRepository<VendorDepthPurchaseOrder, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<VendorDepthPurchaseOrder>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorDepthPurchaseOrder?
}

interface VendorDepthGoodsReceiptNoteRepository : JpaRepository<VendorDepthGoodsReceiptNote, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<VendorDepthGoodsReceiptNote>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorDepthGoodsReceiptNote?
}

interface VendorDepthPurchaseReturnNoteRepository : JpaRepository<VendorDepthPurchaseReturnNote, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<VendorDepthPurchaseReturnNote>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorDepthPurchaseReturnNote?
}

interface VendorDepthItcClaimRepository : JpaRepository<VendorDepthItcClaim, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<VendorDepthItcClaim>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorDepthItcClaim?
}

interface VendorDepthExpiryAlertRepository : JpaRepository<VendorDepthExpiryAlert, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<VendorDepthExpiryAlert>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorDepthExpiryAlert?
}

interface VendorDepthStockForecastRepository : JpaRepository<VendorDepthStockForecast, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<VendorDepthStockForecast>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorDepthStockForecast?
}

interface VendorDepthColdChainExcursionRepository : JpaRepository<VendorDepthColdChainExcursion, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<VendorDepthColdChainExcursion>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorDepthColdChainExcursion?
}
