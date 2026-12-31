package com.squamed.core.statutory.repository

import com.squamed.core.statutory.domain.ClinicalEstablishmentRegister
import com.squamed.core.statutory.domain.FireSafetyRegister
import com.squamed.core.statutory.domain.NdpsRegister
import com.squamed.core.statutory.domain.OrganDonationRegister
import com.squamed.core.statutory.domain.PcpndtRegister
import com.squamed.core.statutory.domain.RadiationRegister
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PcpndtRegisterRepository : JpaRepository<PcpndtRegister, UUID> {
  fun findByHospitalIdOrderByPerformedAtDesc(hospitalId: UUID): List<PcpndtRegister>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PcpndtRegister?

  fun findByHospitalIdAndRadiologyOrderIdOrderByPerformedAtDesc(
    hospitalId: UUID,
    radiologyOrderId: UUID,
  ): List<PcpndtRegister>
}

interface RadiationRegisterRepository : JpaRepository<RadiationRegister, UUID> {
  fun findByHospitalIdOrderByExposureDateDesc(hospitalId: UUID): List<RadiationRegister>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RadiationRegister?
}

interface ClinicalEstablishmentRegisterRepository : JpaRepository<ClinicalEstablishmentRegister, UUID> {
  fun findByHospitalIdOrderByEntryDateDesc(hospitalId: UUID): List<ClinicalEstablishmentRegister>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinicalEstablishmentRegister?
}

interface StatutoryNdpsRegisterRepository : JpaRepository<NdpsRegister, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<NdpsRegister>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): NdpsRegister?
}

interface FireSafetyRegisterRepository : JpaRepository<FireSafetyRegister, UUID> {
  fun findByHospitalIdOrderByPerformedOnDesc(hospitalId: UUID): List<FireSafetyRegister>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FireSafetyRegister?
}

interface OrganDonationRegisterRepository : JpaRepository<OrganDonationRegister, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<OrganDonationRegister>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OrganDonationRegister?
}
