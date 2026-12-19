package com.squamed.core.radiology.repository

import com.squamed.core.radiology.domain.AerbEquipmentRegistration
import com.squamed.core.radiology.domain.AerbLicence
import com.squamed.core.radiology.domain.ConnectorCheckLog
import com.squamed.core.radiology.domain.ContrastConsent
import com.squamed.core.radiology.domain.CriticalFindingCommunication
import com.squamed.core.radiology.domain.TeleradiologistCredential
import com.squamed.core.radiology.domain.TeleradiologyPayout
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface ContrastConsentRepository : JpaRepository<ContrastConsent, UUID> {
  fun findByOrderId(orderId: UUID): ContrastConsent?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ContrastConsent?

  @Query("select c from ContrastConsent c where (:hid is null or c.hospitalId = :hid) order by c.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<ContrastConsent>
}

interface AerbLicenceRepository : JpaRepository<AerbLicence, UUID> {
  fun findByHospitalIdOrderByValidUntilDesc(hospitalId: UUID): List<AerbLicence>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AerbLicence?

  fun findByHospitalIdAndLicenceNoIgnoreCase(
    hospitalId: UUID,
    licenceNo: String,
  ): AerbLicence?

  fun findByHospitalIdAndStatus(
    hospitalId: UUID,
    status: String,
  ): List<AerbLicence>
}

interface AerbEquipmentRegistrationRepository : JpaRepository<AerbEquipmentRegistration, UUID> {
  fun findByHospitalIdOrderByModalityAsc(hospitalId: UUID): List<AerbEquipmentRegistration>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AerbEquipmentRegistration?

  fun findByHospitalIdAndAerbRegNoIgnoreCase(
    hospitalId: UUID,
    aerbRegNo: String,
  ): AerbEquipmentRegistration?

  fun findByHospitalIdAndModalityAndStatus(
    hospitalId: UUID,
    modality: String,
    status: String,
  ): List<AerbEquipmentRegistration>
}

interface TeleradiologistCredentialRepository : JpaRepository<TeleradiologistCredential, UUID> {
  fun findByHospitalIdOrderByRadiologistNameAsc(hospitalId: UUID): List<TeleradiologistCredential>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TeleradiologistCredential?

  fun findByHospitalIdAndUserIdOrderByValidUntilDesc(
    hospitalId: UUID,
    userId: UUID,
  ): List<TeleradiologistCredential>

  fun findByHospitalIdAndUserIdAndRegistrationNoIgnoreCase(
    hospitalId: UUID,
    userId: UUID,
    registrationNo: String,
  ): TeleradiologistCredential?
}

interface TeleradiologyPayoutRepository : JpaRepository<TeleradiologyPayout, UUID> {
  @Query(
    "select p from TeleradiologyPayout p where (:hid is null or p.hospitalId = :hid) " +
      "and (:status is null or p.status = :status) order by p.createdAt desc",
  )
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String?,
  ): List<TeleradiologyPayout>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TeleradiologyPayout?

  fun findByAssignmentId(assignmentId: UUID): TeleradiologyPayout?
}

interface CriticalFindingCommunicationRepository : JpaRepository<CriticalFindingCommunication, UUID> {
  fun findByCriticalFindingIdOrderByAttemptedAtDesc(criticalFindingId: UUID): List<CriticalFindingCommunication>
}

interface ConnectorCheckLogRepository : JpaRepository<ConnectorCheckLog, UUID> {
  @Query(
    "select l from ConnectorCheckLog l where (:hid is null or l.hospitalId = :hid) " +
      "and (:type is null or l.connectorType = :type) order by l.checkedAt desc",
  )
  fun findRecent(
    @Param("hid") hospitalId: UUID?,
    @Param("type") connectorType: String?,
    pageable: org.springframework.data.domain.Pageable,
  ): List<ConnectorCheckLog>
}
