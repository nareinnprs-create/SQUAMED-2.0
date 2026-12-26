package com.squamed.core.pharmacyplus.repository

import com.squamed.core.pharmacyplus.domain.PharmacyPlusClinicalMedRec
import com.squamed.core.pharmacyplus.domain.PharmacyPlusCompoundingOrder
import com.squamed.core.pharmacyplus.domain.PharmacyPlusDrugInteractionCheck
import com.squamed.core.pharmacyplus.domain.PharmacyPlusNdpsRegister
import com.squamed.core.pharmacyplus.domain.PharmacyPlusReturn
import com.squamed.core.pharmacyplus.domain.PharmacyPlusScheduleHRegister
import com.squamed.core.pharmacyplus.domain.PharmacyPlusUnitDoseCart
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PharmacyPlusCompoundingOrderRepository : JpaRepository<PharmacyPlusCompoundingOrder, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PharmacyPlusCompoundingOrder>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyPlusCompoundingOrder?
}

interface PharmacyPlusUnitDoseCartRepository : JpaRepository<PharmacyPlusUnitDoseCart, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PharmacyPlusUnitDoseCart>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyPlusUnitDoseCart?
}

interface PharmacyPlusNdpsRegisterRepository : JpaRepository<PharmacyPlusNdpsRegister, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<PharmacyPlusNdpsRegister>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyPlusNdpsRegister?
}

interface PharmacyPlusScheduleHRegisterRepository : JpaRepository<PharmacyPlusScheduleHRegister, UUID> {
  fun findByHospitalIdOrderByDispensedAtDesc(hospitalId: UUID): List<PharmacyPlusScheduleHRegister>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyPlusScheduleHRegister?
}

interface PharmacyPlusClinicalMedRecRepository : JpaRepository<PharmacyPlusClinicalMedRec, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PharmacyPlusClinicalMedRec>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyPlusClinicalMedRec?
}

interface PharmacyPlusDrugInteractionCheckRepository : JpaRepository<PharmacyPlusDrugInteractionCheck, UUID> {
  fun findByHospitalIdOrderByCheckedAtDesc(hospitalId: UUID): List<PharmacyPlusDrugInteractionCheck>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyPlusDrugInteractionCheck?
}

interface PharmacyPlusReturnRepository : JpaRepository<PharmacyPlusReturn, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PharmacyPlusReturn>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyPlusReturn?
}
