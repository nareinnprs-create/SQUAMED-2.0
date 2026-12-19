package com.squamed.core.ops.repository

import com.squamed.core.ops.domain.BinStock
import com.squamed.core.ops.domain.GstItcEntry
import com.squamed.core.ops.domain.TenderItem
import com.squamed.core.ops.domain.VendorInvoiceLine
import com.squamed.core.ops.domain.VendorPortalAccess
import com.squamed.core.ops.domain.VendorPortalSubmission
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface VendorInvoiceLineRepository : JpaRepository<VendorInvoiceLine, UUID> {
  fun findByInvoiceId(invoiceId: UUID): List<VendorInvoiceLine>
}

interface GstItcEntryRepository : JpaRepository<GstItcEntry, UUID> {
  fun findByHospitalIdOrderByInvoiceDateDesc(hospitalId: UUID): List<GstItcEntry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): GstItcEntry?

  fun findByHospitalIdAndVendorInvoiceId(
    hospitalId: UUID,
    vendorInvoiceId: UUID,
  ): GstItcEntry?
}

interface TenderItemRepository : JpaRepository<TenderItem, UUID> {
  fun findByTenderIdOrderByIdAsc(tenderId: UUID): List<TenderItem>
}

interface VendorPortalAccessRepository : JpaRepository<VendorPortalAccess, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<VendorPortalAccess>

  fun findByPortalToken(portalToken: String): VendorPortalAccess?

  fun findByHospitalIdAndVendorId(
    hospitalId: UUID,
    vendorId: UUID,
  ): VendorPortalAccess?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorPortalAccess?
}

interface VendorPortalSubmissionRepository : JpaRepository<VendorPortalSubmission, UUID> {
  fun findByHospitalIdAndVendorIdOrderBySubmittedAtDesc(
    hospitalId: UUID,
    vendorId: UUID,
  ): List<VendorPortalSubmission>
}

interface BinStockRepository : JpaRepository<BinStock, UUID> {
  fun findByHospitalIdOrderByLocationAscItemNameAsc(hospitalId: UUID): List<BinStock>

  fun findByHospitalIdAndLocationAndItemCodeAndBatchNumber(
    hospitalId: UUID,
    location: String,
    itemCode: String,
    batchNumber: String?,
  ): BinStock?
}
