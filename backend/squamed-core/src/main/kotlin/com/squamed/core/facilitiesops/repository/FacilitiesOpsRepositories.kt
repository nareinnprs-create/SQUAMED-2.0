package com.squamed.core.facilitiesops.repository

import com.squamed.core.facilitiesops.domain.FacilitiesCallCentreLog
import com.squamed.core.facilitiesops.domain.FacilitiesEngineeringWorkOrder
import com.squamed.core.facilitiesops.domain.FacilitiesFireSafetyDrill
import com.squamed.core.facilitiesops.domain.FacilitiesGatePass
import com.squamed.core.facilitiesops.domain.FacilitiesHelpdeskTicket
import com.squamed.core.facilitiesops.domain.FacilitiesLaundryBatch
import com.squamed.core.facilitiesops.domain.FacilitiesMedicalGasCheck
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface FacilitiesLaundryBatchRepository : JpaRepository<FacilitiesLaundryBatch, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FacilitiesLaundryBatch>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FacilitiesLaundryBatch?
}

interface FacilitiesEngineeringWorkOrderRepository : JpaRepository<FacilitiesEngineeringWorkOrder, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FacilitiesEngineeringWorkOrder>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FacilitiesEngineeringWorkOrder?
}

interface FacilitiesMedicalGasCheckRepository : JpaRepository<FacilitiesMedicalGasCheck, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FacilitiesMedicalGasCheck>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FacilitiesMedicalGasCheck?
}

interface FacilitiesFireSafetyDrillRepository : JpaRepository<FacilitiesFireSafetyDrill, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FacilitiesFireSafetyDrill>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FacilitiesFireSafetyDrill?
}

interface FacilitiesGatePassRepository : JpaRepository<FacilitiesGatePass, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FacilitiesGatePass>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FacilitiesGatePass?
}

interface FacilitiesHelpdeskTicketRepository : JpaRepository<FacilitiesHelpdeskTicket, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FacilitiesHelpdeskTicket>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FacilitiesHelpdeskTicket?
}

interface FacilitiesCallCentreLogRepository : JpaRepository<FacilitiesCallCentreLog, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FacilitiesCallCentreLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FacilitiesCallCentreLog?
}
