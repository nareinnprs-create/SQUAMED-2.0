package com.squamed.core.pharmacy.repository

import com.squamed.core.pharmacy.domain.DistributorCreditTerm
import com.squamed.core.pharmacy.domain.DrugLicence
import com.squamed.core.pharmacy.domain.DrugRecall
import com.squamed.core.pharmacy.domain.OpdCounterShift
import com.squamed.core.pharmacy.domain.OpdSale
import com.squamed.core.pharmacy.domain.OpdSaleLine
import com.squamed.core.pharmacy.domain.OpdSaleReturn
import com.squamed.core.pharmacy.domain.SubstitutionApproval
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DrugLicenceRepository : JpaRepository<DrugLicence, UUID> {
  fun findByHospitalIdOrderByValidToDesc(hospitalId: UUID): List<DrugLicence>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DrugLicence?
}

interface DrugRecallRepository : JpaRepository<DrugRecall, UUID> {
  fun findByHospitalIdOrderByInitiatedAtDesc(hospitalId: UUID): List<DrugRecall>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DrugRecall?
}

interface DistributorCreditTermRepository : JpaRepository<DistributorCreditTerm, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DistributorCreditTerm>

  fun findByHospitalIdAndVendorId(
    hospitalId: UUID,
    vendorId: UUID,
  ): DistributorCreditTerm?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DistributorCreditTerm?
}

interface SubstitutionApprovalRepository : JpaRepository<SubstitutionApproval, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SubstitutionApproval>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SubstitutionApproval?
}

interface OpdSaleRepository : JpaRepository<OpdSale, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OpdSale>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpdSale?

  fun findByHospitalIdAndPrescriptionNumberIgnoreCase(
    hospitalId: UUID,
    prescriptionNumber: String,
  ): List<OpdSale>

  fun findByHospitalIdAndPrescriptionId(
    hospitalId: UUID,
    prescriptionId: UUID,
  ): List<OpdSale>
}

interface OpdSaleLineRepository : JpaRepository<OpdSaleLine, UUID> {
  fun findBySaleId(saleId: UUID): List<OpdSaleLine>
}

interface OpdSaleReturnRepository : JpaRepository<OpdSaleReturn, UUID> {
  fun findByHospitalIdOrderByProcessedAtDesc(hospitalId: UUID): List<OpdSaleReturn>

  fun findBySaleIdOrderByProcessedAtDesc(saleId: UUID): List<OpdSaleReturn>
}

interface OpdCounterShiftRepository : JpaRepository<OpdCounterShift, UUID> {
  fun findByHospitalIdOrderByOpenedAtDesc(hospitalId: UUID): List<OpdCounterShift>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpdCounterShift?

  fun findByHospitalIdAndCounterNameAndStatus(
    hospitalId: UUID,
    counterName: String,
    status: String,
  ): OpdCounterShift?
}
