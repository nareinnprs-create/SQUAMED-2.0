package com.squamed.core.emergency.repository

import com.squamed.core.emergency.domain.EmsHandover
import com.squamed.core.emergency.domain.MassCasualtyIncident
import com.squamed.core.emergency.domain.MlcRecord
import com.squamed.core.emergency.domain.TraumaRegistry
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface TraumaRegistryRepository : JpaRepository<TraumaRegistry, UUID> {
  @Query(
    "select t from TraumaRegistry t where (:hid is null or t.hospitalId = :hid) and (:registrationId is null or t.registrationId = :registrationId) order by t.createdAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("registrationId") registrationId: UUID?,
  ): List<TraumaRegistry>
}

interface MassCasualtyIncidentRepository : JpaRepository<MassCasualtyIncident, UUID> {
  @Query("select m from MassCasualtyIncident m where (:hid is null or m.hospitalId = :hid) order by m.declaredAt desc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<MassCasualtyIncident>

  fun findByHospitalIdAndIncidentCode(
    hospitalId: UUID,
    incidentCode: String,
  ): MassCasualtyIncident?
}

interface EmsHandoverRepository : JpaRepository<EmsHandover, UUID> {
  @Query("select e from EmsHandover e where (:hid is null or e.hospitalId = :hid) order by e.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<EmsHandover>
}

interface MlcRecordRepository : JpaRepository<MlcRecord, UUID> {
  @Query(
    "select m from MlcRecord m where (:hid is null or m.hospitalId = :hid) and (:registrationId is null or m.registrationId = :registrationId) order by m.createdAt desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("registrationId") registrationId: UUID?,
  ): List<MlcRecord>
}
