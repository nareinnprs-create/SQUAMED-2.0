package com.squamed.core.emergency.repository

import com.squamed.core.emergency.domain.Ambulance
import com.squamed.core.emergency.domain.AmbulanceDispatch
import com.squamed.core.emergency.domain.BroughtDeadRecord
import com.squamed.core.emergency.domain.EmergencyActivationWorklist
import com.squamed.core.emergency.domain.EmergencyCashlessAuthorization
import com.squamed.core.emergency.domain.EmergencyDepositWaiver
import com.squamed.core.emergency.domain.EmergencyEquipmentCheck
import com.squamed.core.emergency.domain.EmergencyProtocol
import com.squamed.core.emergency.domain.EmergencyStockAlert
import com.squamed.core.emergency.domain.Emt
import com.squamed.core.emergency.domain.ProtocolApplication
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface BroughtDeadRecordRepository : JpaRepository<BroughtDeadRecord, UUID> {
  @Query("select b from BroughtDeadRecord b where (:hid is null or b.hospitalId = :hid) order by b.declaredAt desc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<BroughtDeadRecord>

  fun findByHospitalIdAndRegistrationIdOrderByDeclaredAtDesc(
    hospitalId: UUID,
    registrationId: UUID,
  ): List<BroughtDeadRecord>
}

interface EmergencyProtocolRepository : JpaRepository<EmergencyProtocol, UUID> {
  @Query(
    "select p from EmergencyProtocol p where p.isActive = true and (p.hospitalId is null or p.hospitalId = :hid) order by p.category asc, p.name asc",
  )
  fun findActiveForHospital(
    @Param("hid") hid: UUID?,
  ): List<EmergencyProtocol>

  @Query(
    "select p from EmergencyProtocol p where p.code = :code and p.isActive = true and (p.hospitalId is null or p.hospitalId = :hid) order by p.hospitalId nulls last",
  )
  fun findActiveByCode(
    @Param("hid") hid: UUID?,
    @Param("code") code: String,
  ): List<EmergencyProtocol>
}

interface ProtocolApplicationRepository : JpaRepository<ProtocolApplication, UUID> {
  @Query(
    "select a from ProtocolApplication a where (:hid is null or a.hospitalId = :hid) and (:registrationId is null or a.registrationId = :registrationId) order by a.appliedAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("registrationId") registrationId: UUID?,
  ): List<ProtocolApplication>
}

interface EmergencyStockAlertRepository : JpaRepository<EmergencyStockAlert, UUID> {
  fun findByHospitalIdAndAlertKey(
    hospitalId: UUID,
    alertKey: String,
  ): EmergencyStockAlert?

  @Query("select a from EmergencyStockAlert a where (:hid is null or a.hospitalId = :hid) order by a.updatedAt desc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<EmergencyStockAlert>
}

interface EmergencyEquipmentCheckRepository : JpaRepository<EmergencyEquipmentCheck, UUID> {
  @Query(
    "select c from EmergencyEquipmentCheck c where (:hid is null or c.hospitalId = :hid) and (:equipmentType is null or c.equipmentType = :equipmentType) order by c.checkedAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("equipmentType") equipmentType: String?,
  ): List<EmergencyEquipmentCheck>
}

interface AmbulanceRepository : JpaRepository<Ambulance, UUID> {
  @Query("select a from Ambulance a where (:hid is null or a.hospitalId = :hid) order by a.vehicleNumber asc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<Ambulance>

  fun findByHospitalIdAndVehicleNumber(
    hospitalId: UUID,
    vehicleNumber: String,
  ): Ambulance?
}

interface EmtRepository : JpaRepository<Emt, UUID> {
  @Query("select e from Emt e where (:hid is null or e.hospitalId = :hid) order by e.fullName asc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<Emt>
}

interface AmbulanceDispatchRepository : JpaRepository<AmbulanceDispatch, UUID> {
  @Query(
    "select d from AmbulanceDispatch d where (:hid is null or d.hospitalId = :hid) and (:status is null or d.status = :status) order by d.createdAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
  ): List<AmbulanceDispatch>

  fun findByHospitalIdAndDispatchNumber(
    hospitalId: UUID,
    dispatchNumber: String,
  ): AmbulanceDispatch?
}

interface EmergencyCashlessAuthorizationRepository : JpaRepository<EmergencyCashlessAuthorization, UUID> {
  @Query(
    "select c from EmergencyCashlessAuthorization c where (:hid is null or c.hospitalId = :hid) and (:registrationId is null or c.registrationId = :registrationId) and (:patientId is null or c.patientId = :patientId) order by c.createdAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("registrationId") registrationId: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<EmergencyCashlessAuthorization>
}

interface EmergencyDepositWaiverRepository : JpaRepository<EmergencyDepositWaiver, UUID> {
  @Query(
    "select w from EmergencyDepositWaiver w where (:hid is null or w.hospitalId = :hid) and (:registrationId is null or w.registrationId = :registrationId) and (:patientId is null or w.patientId = :patientId) order by w.createdAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("registrationId") registrationId: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<EmergencyDepositWaiver>
}

interface EmergencyActivationWorklistRepository : JpaRepository<EmergencyActivationWorklist, UUID> {
  @Query(
    "select w from EmergencyActivationWorklist w where (:hid is null or w.hospitalId = :hid) and (:incidentId is null or w.incidentId = :incidentId) and (:traumaId is null or w.traumaId = :traumaId) order by w.triggeredAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("incidentId") incidentId: UUID?,
    @Param("traumaId") traumaId: UUID?,
  ): List<EmergencyActivationWorklist>
}
