package com.squamed.core.supportops.repository

import com.squamed.core.supportops.domain.BiomedicalAsset
import com.squamed.core.supportops.domain.BiomedicalWorkOrder
import com.squamed.core.supportops.domain.HousekeepingTask
import com.squamed.core.supportops.domain.KitchenDietOrder
import com.squamed.core.supportops.domain.MortuaryRecord
import com.squamed.core.supportops.domain.TransportRequest
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate
import java.util.UUID

interface BiomedicalAssetRepository : JpaRepository<BiomedicalAsset, UUID> {
  @Query(
    """
    select a from BiomedicalAsset a
    where (:hid is null or a.hospitalId = :hid)
      and (:status is null or a.status = :status)
      and (:category is null or a.category = :category)
    order by a.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("category") category: String?,
  ): List<BiomedicalAsset>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BiomedicalAsset?

  fun existsByHospitalIdAndAssetCodeIgnoreCase(
    hospitalId: UUID,
    assetCode: String,
  ): Boolean

  @Query(
    """
    select count(a) from BiomedicalAsset a
    where (:hid is null or a.hospitalId = :hid) and a.status = :status
    """,
  )
  fun countByStatus(
    @Param("hid") hid: UUID?,
    @Param("status") status: String,
  ): Long

  @Query(
    """
    select count(a) from BiomedicalAsset a
    where (:hid is null or a.hospitalId = :hid)
      and a.status <> 'RETIRED'
      and (a.status = 'CALIBRATION_DUE' or (a.nextPmDate is not null and a.nextPmDate <= :today))
    """,
  )
  fun countCalibrationDue(
    @Param("hid") hid: UUID?,
    @Param("today") today: LocalDate,
  ): Long
}

interface BiomedicalWorkOrderRepository : JpaRepository<BiomedicalWorkOrder, UUID> {
  @Query(
    """
    select w from BiomedicalWorkOrder w
    where (:hid is null or w.hospitalId = :hid)
      and (:status is null or w.status = :status)
      and (:priority is null or w.priority = :priority)
      and (:assetId is null or w.assetId = :assetId)
    order by w.reportedAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("priority") priority: String?,
    @Param("assetId") assetId: UUID?,
  ): List<BiomedicalWorkOrder>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BiomedicalWorkOrder?

  @Query(
    """
    select count(w) from BiomedicalWorkOrder w
    where (:hid is null or w.hospitalId = :hid) and w.status in ('OPEN', 'ASSIGNED', 'IN_PROGRESS')
    """,
  )
  fun countOpen(
    @Param("hid") hid: UUID?,
  ): Long
}

interface HousekeepingTaskRepository : JpaRepository<HousekeepingTask, UUID> {
  @Query(
    """
    select t from HousekeepingTask t
    where (:hid is null or t.hospitalId = :hid)
      and (:status is null or t.status = :status)
      and (:taskType is null or t.taskType = :taskType)
    order by t.createdAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("taskType") taskType: String?,
  ): List<HousekeepingTask>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HousekeepingTask?

  @Query(
    """
    select count(t) from HousekeepingTask t
    where (:hid is null or t.hospitalId = :hid) and t.status in ('OPEN', 'IN_PROGRESS')
    """,
  )
  fun countOpen(
    @Param("hid") hid: UUID?,
  ): Long
}

interface TransportRequestRepository : JpaRepository<TransportRequest, UUID> {
  @Query(
    """
    select t from TransportRequest t
    where (:hid is null or t.hospitalId = :hid)
      and (:status is null or t.status = :status)
      and (:requestType is null or t.requestType = :requestType)
      and (:patientId is null or t.patientId = :patientId)
    order by t.requestedAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("requestType") requestType: String?,
    @Param("patientId") patientId: UUID?,
  ): List<TransportRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TransportRequest?

  @Query(
    """
    select count(t) from TransportRequest t
    where (:hid is null or t.hospitalId = :hid) and t.status in ('REQUESTED', 'ASSIGNED', 'IN_TRANSIT')
    """,
  )
  fun countPending(
    @Param("hid") hid: UUID?,
  ): Long
}

interface MortuaryRecordRepository : JpaRepository<MortuaryRecord, UUID> {
  @Query(
    """
    select m from MortuaryRecord m
    where (:hid is null or m.hospitalId = :hid)
      and (:status is null or m.status = :status)
      and (:policeCase is null or m.policeCase = :policeCase)
    order by m.receivedAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("policeCase") policeCase: Boolean?,
  ): List<MortuaryRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MortuaryRecord?

  fun existsByHospitalIdAndBodyTagIgnoreCase(
    hospitalId: UUID,
    bodyTag: String,
  ): Boolean

  @Query(
    """
    select count(m) from MortuaryRecord m
    where (:hid is null or m.hospitalId = :hid) and m.status = 'IN_MORTUARY'
    """,
  )
  fun countInMortuary(
    @Param("hid") hid: UUID?,
  ): Long
}

interface KitchenDietOrderRepository : JpaRepository<KitchenDietOrder, UUID> {
  @Query(
    """
    select d from KitchenDietOrder d
    where (:hid is null or d.hospitalId = :hid)
      and (:status is null or d.status = :status)
      and (:patientId is null or d.patientId = :patientId)
      and (:dietType is null or d.dietType = :dietType)
    order by d.orderedAt desc
    """,
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
    @Param("dietType") dietType: String?,
  ): List<KitchenDietOrder>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): KitchenDietOrder?

  @Query(
    """
    select count(d) from KitchenDietOrder d
    where (:hid is null or d.hospitalId = :hid) and d.status in ('ORDERED', 'PREPARING')
    """,
  )
  fun countPending(
    @Param("hid") hid: UUID?,
  ): Long
}
