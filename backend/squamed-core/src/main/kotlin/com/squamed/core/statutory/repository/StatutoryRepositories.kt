package com.squamed.core.statutory.repository

import com.squamed.core.statutory.domain.BirthRegister
import com.squamed.core.statutory.domain.BmwLog
import com.squamed.core.statutory.domain.DeathRegister
import com.squamed.core.statutory.domain.IdspNotification
import com.squamed.core.statutory.domain.MlcCase
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface MlcCaseRepository : JpaRepository<MlcCase, UUID> {
  @Query("select m from MlcCase m where (:hid is null or m.hospitalId = :hid) order by m.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<MlcCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MlcCase?
}

interface BirthRegisterRepository : JpaRepository<BirthRegister, UUID> {
  @Query("select b from BirthRegister b where (:hid is null or b.hospitalId = :hid) order by b.birthAt desc")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<BirthRegister>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BirthRegister?
}

interface DeathRegisterRepository : JpaRepository<DeathRegister, UUID> {
  @Query("select d from DeathRegister d where (:hid is null or d.hospitalId = :hid) order by d.deathAt desc")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<DeathRegister>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DeathRegister?
}

interface BmwLogRepository : JpaRepository<BmwLog, UUID> {
  @Query("select w from BmwLog w where (:hid is null or w.hospitalId = :hid) order by w.collectedAt desc")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<BmwLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BmwLog?
}

interface IdspNotificationRepository : JpaRepository<IdspNotification, UUID> {
  @Query("select n from IdspNotification n where (:hid is null or n.hospitalId = :hid) order by n.notifiedAt desc")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<IdspNotification>

  fun findByHospitalIdOrderByNotifiedAtDesc(hospitalId: UUID): List<IdspNotification>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IdspNotification?
}
