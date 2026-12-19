package com.squamed.core.radiology.repository

import com.squamed.core.radiology.domain.DicomConfigRecord
import com.squamed.core.radiology.domain.RadiationDoseRecord
import com.squamed.core.radiology.domain.TeleradiologyAssignment
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface RadiationDoseRepository : JpaRepository<RadiationDoseRecord, UUID> {
  @Query(
    "select d from RadiationDoseRecord d where (:hid is null or d.hospitalId = :hid) " +
      "and (:oid is null or d.orderId = :oid) order by d.acquisitionDatetime desc",
  )
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
    @Param("oid") orderId: UUID?,
  ): List<RadiationDoseRecord>
}

interface DicomConfigRepository : JpaRepository<DicomConfigRecord, UUID> {
  @Query(
    "select c from DicomConfigRecord c where (:hid is null or c.hospitalId = :hid) " +
      "and (:type is null or c.configType = :type) order by c.createdAt desc",
  )
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
    @Param("type") configType: String?,
  ): List<DicomConfigRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DicomConfigRecord?

  fun findByHospitalIdAndConfigTypeAndName(
    hospitalId: UUID,
    configType: String,
    name: String,
  ): DicomConfigRecord?
}

interface TeleradiologyAssignmentRepository : JpaRepository<TeleradiologyAssignment, UUID> {
  @Query(
    "select a from TeleradiologyAssignment a where (:hid is null or a.hospitalId = :hid) " +
      "and (:status is null or a.status = :status) " +
      "and (:oid is null or a.orderId = :oid) order by a.assignedAt desc",
  )
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String?,
    @Param("oid") orderId: UUID?,
  ): List<TeleradiologyAssignment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TeleradiologyAssignment?

  fun countByOrderIdAndStatusNotIn(
    orderId: UUID,
    statuses: Collection<String>,
  ): Long
}
