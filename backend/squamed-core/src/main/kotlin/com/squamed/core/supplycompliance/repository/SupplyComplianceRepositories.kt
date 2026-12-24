package com.squamed.core.supplycompliance.repository

import com.squamed.core.supplycompliance.domain.ColdChainExcursion
import com.squamed.core.supplycompliance.domain.ConsignmentImplant
import com.squamed.core.supplycompliance.domain.GemTender
import com.squamed.core.supplycompliance.domain.TenderBid
import com.squamed.core.supplycompliance.domain.VendorLicence
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface VendorLicenceRepository : JpaRepository<VendorLicence, UUID> {
  fun findByHospitalIdOrderByValidUntilAsc(hospitalId: UUID): List<VendorLicence>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorLicence?
}

interface GemTenderRepository : JpaRepository<GemTender, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<GemTender>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): GemTender?
}

interface SupplyComplianceTenderBidRepository : JpaRepository<TenderBid, UUID> {
  fun findByHospitalIdAndTenderIdOrderByBidAmountInrAsc(
    hospitalId: UUID,
    tenderId: UUID,
  ): List<TenderBid>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TenderBid?
}

interface ColdChainExcursionRepository : JpaRepository<ColdChainExcursion, UUID> {
  fun findByHospitalIdOrderByStartedAtDesc(hospitalId: UUID): List<ColdChainExcursion>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ColdChainExcursion?
}

interface ConsignmentImplantRepository : JpaRepository<ConsignmentImplant, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConsignmentImplant>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsignmentImplant?
}
