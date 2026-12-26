package com.squamed.core.supplyplus.repository

import com.squamed.core.supplyplus.domain.SupplyPlusColdChainLog
import com.squamed.core.supplyplus.domain.SupplyPlusGrnRecord
import com.squamed.core.supplyplus.domain.SupplyPlusImplantConsignment
import com.squamed.core.supplyplus.domain.SupplyPlusItcReconciliation
import com.squamed.core.supplyplus.domain.SupplyPlusPurchaseReturn
import com.squamed.core.supplyplus.domain.SupplyPlusRateContract
import com.squamed.core.supplyplus.domain.SupplyPlusTenderRecord
import com.squamed.core.supplyplus.domain.SupplyPlusVendorQualification
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SupplyPlusVendorQualificationRepository : JpaRepository<SupplyPlusVendorQualification, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SupplyPlusVendorQualification>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SupplyPlusVendorQualification?
}

interface SupplyPlusTenderRecordRepository : JpaRepository<SupplyPlusTenderRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SupplyPlusTenderRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SupplyPlusTenderRecord?
}

interface SupplyPlusRateContractRepository : JpaRepository<SupplyPlusRateContract, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SupplyPlusRateContract>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SupplyPlusRateContract?
}

interface SupplyPlusGrnRecordRepository : JpaRepository<SupplyPlusGrnRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SupplyPlusGrnRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SupplyPlusGrnRecord?
}

interface SupplyPlusPurchaseReturnRepository : JpaRepository<SupplyPlusPurchaseReturn, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SupplyPlusPurchaseReturn>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SupplyPlusPurchaseReturn?
}

interface SupplyPlusColdChainLogRepository : JpaRepository<SupplyPlusColdChainLog, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<SupplyPlusColdChainLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SupplyPlusColdChainLog?
}

interface SupplyPlusImplantConsignmentRepository : JpaRepository<SupplyPlusImplantConsignment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SupplyPlusImplantConsignment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SupplyPlusImplantConsignment?
}

interface SupplyPlusItcReconciliationRepository : JpaRepository<SupplyPlusItcReconciliation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SupplyPlusItcReconciliation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SupplyPlusItcReconciliation?
}
