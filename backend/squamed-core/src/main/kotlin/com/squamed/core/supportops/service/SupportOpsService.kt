package com.squamed.core.supportops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.supportops.api.BiomedicalAssetCreateDto
import com.squamed.core.supportops.api.BiomedicalAssetStatusDto
import com.squamed.core.supportops.api.BiomedicalAssetView
import com.squamed.core.supportops.api.BiomedicalWorkOrderCreateDto
import com.squamed.core.supportops.api.BiomedicalWorkOrderStatusDto
import com.squamed.core.supportops.api.BiomedicalWorkOrderView
import com.squamed.core.supportops.api.HousekeepingTaskCreateDto
import com.squamed.core.supportops.api.HousekeepingTaskStatusDto
import com.squamed.core.supportops.api.HousekeepingTaskView
import com.squamed.core.supportops.api.KitchenDietOrderCreateDto
import com.squamed.core.supportops.api.KitchenDietOrderStatusDto
import com.squamed.core.supportops.api.KitchenDietOrderView
import com.squamed.core.supportops.api.MortuaryRecordCreateDto
import com.squamed.core.supportops.api.MortuaryRecordStatusDto
import com.squamed.core.supportops.api.MortuaryRecordView
import com.squamed.core.supportops.api.SupportOpsSummaryView
import com.squamed.core.supportops.api.TransportRequestCreateDto
import com.squamed.core.supportops.api.TransportRequestStatusDto
import com.squamed.core.supportops.api.TransportRequestView
import com.squamed.core.supportops.domain.BiomedicalAsset
import com.squamed.core.supportops.domain.BiomedicalWorkOrder
import com.squamed.core.supportops.domain.HousekeepingTask
import com.squamed.core.supportops.domain.KitchenDietOrder
import com.squamed.core.supportops.domain.MortuaryRecord
import com.squamed.core.supportops.domain.TransportRequest
import com.squamed.core.supportops.repository.BiomedicalAssetRepository
import com.squamed.core.supportops.repository.BiomedicalWorkOrderRepository
import com.squamed.core.supportops.repository.HousekeepingTaskRepository
import com.squamed.core.supportops.repository.KitchenDietOrderRepository
import com.squamed.core.supportops.repository.MortuaryRecordRepository
import com.squamed.core.supportops.repository.TransportRequestRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class SupportOpsService(
  private val assetRepository: BiomedicalAssetRepository,
  private val workOrderRepository: BiomedicalWorkOrderRepository,
  private val housekeepingRepository: HousekeepingTaskRepository,
  private val transportRepository: TransportRequestRepository,
  private val mortuaryRepository: MortuaryRecordRepository,
  private val dietOrderRepository: KitchenDietOrderRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  // ---- biomedical assets ----
  @Transactional(readOnly = true)
  fun listAssets(
    hospitalId: UUID,
    status: String?,
    category: String?,
    location: String?,
  ): List<BiomedicalAssetView> {
    val normalizedStatus = normalize(status)
    if (normalizedStatus != null && normalizedStatus !in ASSET_STATUSES) throw IllegalArgumentException("SUPPORTOPS_ASSET_STATUS_INVALID")
    val normalizedCategory = normalize(category)
    if (normalizedCategory != null && normalizedCategory !in ASSET_CATEGORIES) throw IllegalArgumentException("SUPPORTOPS_ASSET_CATEGORY_INVALID")
    val loc = location?.trim()?.ifEmpty { null }
    return assetRepository
      .search(hospitalId, normalizedStatus, normalizedCategory)
      .filter { loc == null || it.location?.contains(loc, ignoreCase = true) == true }
      .map { BiomedicalAssetView.from(it) }
  }

  @Transactional
  fun createAsset(
    hospitalId: UUID,
    dto: BiomedicalAssetCreateDto,
    actorId: UUID?,
  ): BiomedicalAssetView {
    val code = dto.assetCode?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("SUPPORTOPS_ASSET_CODE_REQUIRED")
    val name = dto.name?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("SUPPORTOPS_ASSET_NAME_REQUIRED")
    val category = normalize(dto.category) ?: "OTHER"
    if (category !in ASSET_CATEGORIES) throw IllegalArgumentException("SUPPORTOPS_ASSET_CATEGORY_INVALID")
    val status = normalize(dto.status) ?: "ACTIVE"
    if (status !in ASSET_STATUSES) throw IllegalArgumentException("SUPPORTOPS_ASSET_STATUS_INVALID")
    if (assetRepository.existsByHospitalIdAndAssetCodeIgnoreCase(hospitalId, code)) throw IllegalArgumentException("SUPPORTOPS_ASSET_CODE_EXISTS")
    val row =
      assetRepository.save(
        BiomedicalAsset(
          hospitalId = hospitalId,
          assetCode = code,
          name = name,
          category = category,
          manufacturer = dto.manufacturer?.trim()?.ifEmpty { null },
          model = dto.model?.trim()?.ifEmpty { null },
          serialNumber = dto.serialNumber?.trim()?.ifEmpty { null },
          location = dto.location?.trim()?.ifEmpty { null },
          status = status,
          lastPmDate = dto.lastPmDate,
          nextPmDate = dto.nextPmDate,
          amcEnd = dto.amcEnd,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    if (status == "DOWN") publishAssetDown(row, actorId)
    return BiomedicalAssetView.from(row)
  }

  @Transactional
  fun updateAssetStatus(
    id: UUID,
    hospitalId: UUID,
    dto: BiomedicalAssetStatusDto,
    actorId: UUID?,
  ): BiomedicalAssetView {
    val row = assetRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SUPPORTOPS_ASSET_NOT_FOUND")
    val status = normalize(dto.status) ?: throw IllegalArgumentException("SUPPORTOPS_ASSET_STATUS_REQUIRED")
    if (status !in ASSET_STATUSES) throw IllegalArgumentException("SUPPORTOPS_ASSET_STATUS_INVALID")
    row.status = status
    dto.nextPmDate?.let { row.nextPmDate = it }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    val saved = assetRepository.save(row)
    if (status == "DOWN") publishAssetDown(saved, actorId)
    return BiomedicalAssetView.from(saved)
  }

  // ---- work orders ----
  @Transactional(readOnly = true)
  fun listWorkOrders(
    hospitalId: UUID,
    status: String?,
    priority: String?,
    assetId: UUID?,
  ): List<BiomedicalWorkOrderView> {
    val normalizedStatus = normalize(status)
    if (normalizedStatus != null && normalizedStatus !in WORK_ORDER_STATUSES) throw IllegalArgumentException("SUPPORTOPS_WORK_ORDER_STATUS_INVALID")
    val normalizedPriority = normalize(priority)
    if (normalizedPriority != null && normalizedPriority !in WORK_ORDER_PRIORITIES) throw IllegalArgumentException("SUPPORTOPS_WORK_ORDER_PRIORITY_INVALID")
    return workOrderRepository.search(hospitalId, normalizedStatus, normalizedPriority, assetId).map { BiomedicalWorkOrderView.from(it) }
  }

  @Transactional
  fun createWorkOrder(
    hospitalId: UUID,
    dto: BiomedicalWorkOrderCreateDto,
    actorId: UUID?,
  ): BiomedicalWorkOrderView {
    val asset = dto.assetId?.let { assetRepository.findByIdAndHospitalId(it, hospitalId) ?: throw IllegalArgumentException("SUPPORTOPS_ASSET_NOT_FOUND") }
    val assetName = dto.assetName?.trim()?.ifEmpty { null } ?: asset?.name ?: throw IllegalArgumentException("SUPPORTOPS_WORK_ORDER_ASSET_REQUIRED")
    val issueType = normalize(dto.issueType) ?: throw IllegalArgumentException("SUPPORTOPS_WORK_ORDER_ISSUE_TYPE_REQUIRED")
    if (issueType !in WORK_ORDER_ISSUE_TYPES) throw IllegalArgumentException("SUPPORTOPS_WORK_ORDER_ISSUE_TYPE_INVALID")
    val priority = normalize(dto.priority) ?: "MEDIUM"
    if (priority !in WORK_ORDER_PRIORITIES) throw IllegalArgumentException("SUPPORTOPS_WORK_ORDER_PRIORITY_INVALID")
    val row =
      workOrderRepository.save(
        BiomedicalWorkOrder(
          hospitalId = hospitalId,
          assetId = dto.assetId,
          assetName = assetName,
          issueType = issueType,
          priority = priority,
          status = "OPEN",
          reportedBy = dto.reportedBy ?: actorId,
          assignedTo = dto.assignedTo,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    if (priority == "CRITICAL") publishCriticalWorkOrder(row, actorId)
    return BiomedicalWorkOrderView.from(row)
  }

  @Transactional
  fun updateWorkOrderStatus(
    id: UUID,
    hospitalId: UUID,
    dto: BiomedicalWorkOrderStatusDto,
    actorId: UUID?,
  ): BiomedicalWorkOrderView {
    val row = workOrderRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SUPPORTOPS_WORK_ORDER_NOT_FOUND")
    val status = normalize(dto.status) ?: throw IllegalArgumentException("SUPPORTOPS_WORK_ORDER_STATUS_REQUIRED")
    if (status !in WORK_ORDER_STATUSES) throw IllegalArgumentException("SUPPORTOPS_WORK_ORDER_STATUS_INVALID")
    dto.downtimeMinutes?.let { if (it < 0) throw IllegalArgumentException("SUPPORTOPS_DOWNTIME_MINUTES_INVALID") }
    row.status = status
    dto.assignedTo?.let { row.assignedTo = it }
    dto.resolutionNotes?.let { row.resolutionNotes = it.trim().ifEmpty { null } }
    if (status == "RESOLVED" || status == "CLOSED") {
      val resolvedAt = dto.resolvedAt ?: row.resolvedAt ?: Instant.now()
      if (resolvedAt.isBefore(row.reportedAt)) throw IllegalArgumentException("SUPPORTOPS_RESOLVED_BEFORE_REPORTED")
      row.resolvedAt = resolvedAt
      row.downtimeMinutes =
        dto.downtimeMinutes ?: row.downtimeMinutes ?: Duration
          .between(row.reportedAt, resolvedAt)
          .toMinutes()
          .toInt()
          .coerceAtLeast(0)
    } else {
      dto.resolvedAt?.let { row.resolvedAt = it }
      dto.downtimeMinutes?.let { row.downtimeMinutes = it }
    }
    row.updatedBy = actorId
    return BiomedicalWorkOrderView.from(workOrderRepository.save(row))
  }

  // ---- housekeeping ----
  @Transactional(readOnly = true)
  fun listHousekeeping(
    hospitalId: UUID,
    status: String?,
    area: String?,
    taskType: String?,
  ): List<HousekeepingTaskView> {
    val normalizedStatus = normalize(status)
    if (normalizedStatus != null && normalizedStatus !in HOUSEKEEPING_STATUSES) throw IllegalArgumentException("SUPPORTOPS_HOUSEKEEPING_STATUS_INVALID")
    val normalizedType = normalize(taskType)
    if (normalizedType != null && normalizedType !in HOUSEKEEPING_TYPES) throw IllegalArgumentException("SUPPORTOPS_HOUSEKEEPING_TYPE_INVALID")
    val areaFilter = area?.trim()?.ifEmpty { null }
    return housekeepingRepository
      .search(hospitalId, normalizedStatus, normalizedType)
      .filter { areaFilter == null || it.area.contains(areaFilter, ignoreCase = true) }
      .map { HousekeepingTaskView.from(it) }
  }

  @Transactional
  fun createHousekeeping(
    hospitalId: UUID,
    dto: HousekeepingTaskCreateDto,
    actorId: UUID?,
  ): HousekeepingTaskView {
    val area = dto.area?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("SUPPORTOPS_HOUSEKEEPING_AREA_REQUIRED")
    val taskType = normalize(dto.taskType) ?: "CLEANING"
    if (taskType !in HOUSEKEEPING_TYPES) throw IllegalArgumentException("SUPPORTOPS_HOUSEKEEPING_TYPE_INVALID")
    val priority = normalize(dto.priority) ?: "MEDIUM"
    if (priority !in HOUSEKEEPING_PRIORITIES) throw IllegalArgumentException("SUPPORTOPS_HOUSEKEEPING_PRIORITY_INVALID")
    val row =
      housekeepingRepository.save(
        HousekeepingTask(
          hospitalId = hospitalId,
          area = area,
          taskType = taskType,
          priority = priority,
          status = "OPEN",
          assignedTo = dto.assignedTo,
          scheduledAt = dto.scheduledAt,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return HousekeepingTaskView.from(row)
  }

  @Transactional
  fun updateHousekeepingStatus(
    id: UUID,
    hospitalId: UUID,
    dto: HousekeepingTaskStatusDto,
    actorId: UUID?,
  ): HousekeepingTaskView {
    val row = housekeepingRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SUPPORTOPS_HOUSEKEEPING_NOT_FOUND")
    val status = normalize(dto.status) ?: throw IllegalArgumentException("SUPPORTOPS_HOUSEKEEPING_STATUS_REQUIRED")
    if (status !in HOUSEKEEPING_STATUSES) throw IllegalArgumentException("SUPPORTOPS_HOUSEKEEPING_STATUS_INVALID")
    row.status = status
    dto.assignedTo?.let { row.assignedTo = it }
    if (status == "COMPLETED") row.completedAt = dto.completedAt ?: row.completedAt ?: Instant.now()
    dto.completedAt?.let { row.completedAt = it }
    row.updatedBy = actorId
    return HousekeepingTaskView.from(housekeepingRepository.save(row))
  }

  // ---- transport ----
  @Transactional(readOnly = true)
  fun listTransport(
    hospitalId: UUID,
    status: String?,
    requestType: String?,
    patientId: UUID?,
  ): List<TransportRequestView> {
    val normalizedStatus = normalize(status)
    if (normalizedStatus != null && normalizedStatus !in TRANSPORT_STATUSES) throw IllegalArgumentException("SUPPORTOPS_TRANSPORT_STATUS_INVALID")
    val normalizedType = normalize(requestType)
    if (normalizedType != null && normalizedType !in TRANSPORT_TYPES) throw IllegalArgumentException("SUPPORTOPS_TRANSPORT_TYPE_INVALID")
    return transportRepository.search(hospitalId, normalizedStatus, normalizedType, patientId).map { TransportRequestView.from(it) }
  }

  @Transactional
  fun createTransport(
    hospitalId: UUID,
    dto: TransportRequestCreateDto,
    actorId: UUID?,
  ): TransportRequestView {
    val requestType = normalize(dto.requestType) ?: throw IllegalArgumentException("SUPPORTOPS_TRANSPORT_TYPE_REQUIRED")
    if (requestType !in TRANSPORT_TYPES) throw IllegalArgumentException("SUPPORTOPS_TRANSPORT_TYPE_INVALID")
    val fromLocation = dto.fromLocation?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("SUPPORTOPS_TRANSPORT_FROM_REQUIRED")
    val toLocation = dto.toLocation?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("SUPPORTOPS_TRANSPORT_TO_REQUIRED")
    val priority = normalize(dto.priority) ?: "ROUTINE"
    if (priority !in TRANSPORT_PRIORITIES) throw IllegalArgumentException("SUPPORTOPS_TRANSPORT_PRIORITY_INVALID")
    val row =
      transportRepository.save(
        TransportRequest(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          requestType = requestType,
          fromLocation = fromLocation,
          toLocation = toLocation,
          priority = priority,
          status = "REQUESTED",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return TransportRequestView.from(row)
  }

  @Transactional
  fun updateTransportStatus(
    id: UUID,
    hospitalId: UUID,
    dto: TransportRequestStatusDto,
    actorId: UUID?,
  ): TransportRequestView {
    val row = transportRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SUPPORTOPS_TRANSPORT_NOT_FOUND")
    val status = normalize(dto.status) ?: throw IllegalArgumentException("SUPPORTOPS_TRANSPORT_STATUS_REQUIRED")
    if (status !in TRANSPORT_STATUSES) throw IllegalArgumentException("SUPPORTOPS_TRANSPORT_STATUS_INVALID")
    row.status = status
    dto.assignedTo?.let { row.assignedTo = it }
    if (status == "COMPLETED" || status == "CANCELLED") row.completedAt = dto.completedAt ?: row.completedAt ?: Instant.now()
    dto.completedAt?.let { row.completedAt = it }
    row.updatedBy = actorId
    return TransportRequestView.from(transportRepository.save(row))
  }

  // ---- mortuary ----
  @Transactional(readOnly = true)
  fun listMortuary(
    hospitalId: UUID,
    status: String?,
    policeCase: Boolean?,
  ): List<MortuaryRecordView> {
    val normalizedStatus = normalize(status)
    if (normalizedStatus != null && normalizedStatus !in MORTUARY_STATUSES) throw IllegalArgumentException("SUPPORTOPS_MORTUARY_STATUS_INVALID")
    return mortuaryRepository.search(hospitalId, normalizedStatus, policeCase).map { MortuaryRecordView.from(it) }
  }

  @Transactional
  fun createMortuary(
    hospitalId: UUID,
    dto: MortuaryRecordCreateDto,
    actorId: UUID?,
  ): MortuaryRecordView {
    val bodyTag = dto.bodyTag?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("SUPPORTOPS_MORTUARY_TAG_REQUIRED")
    if (mortuaryRepository.existsByHospitalIdAndBodyTagIgnoreCase(hospitalId, bodyTag)) throw IllegalArgumentException("SUPPORTOPS_MORTUARY_TAG_EXISTS")
    val row =
      mortuaryRepository.save(
        MortuaryRecord(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          bodyTag = bodyTag,
          receivedAt = dto.receivedAt ?: Instant.now(),
          causeOfDeath = dto.causeOfDeath?.trim()?.ifEmpty { null },
          policeCase = dto.policeCase ?: false,
          mlcNumber = dto.mlcNumber?.trim()?.ifEmpty { null },
          status = "IN_MORTUARY",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return MortuaryRecordView.from(row)
  }

  @Transactional
  fun updateMortuaryStatus(
    id: UUID,
    hospitalId: UUID,
    dto: MortuaryRecordStatusDto,
    actorId: UUID?,
  ): MortuaryRecordView {
    val row = mortuaryRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SUPPORTOPS_MORTUARY_NOT_FOUND")
    val status = normalize(dto.status) ?: throw IllegalArgumentException("SUPPORTOPS_MORTUARY_STATUS_REQUIRED")
    if (status !in MORTUARY_STATUSES) throw IllegalArgumentException("SUPPORTOPS_MORTUARY_STATUS_INVALID")
    row.status = status
    if (status == "RELEASED" || status == "CLOSED") row.releasedAt = dto.releasedAt ?: row.releasedAt ?: Instant.now()
    dto.releasedAt?.let { row.releasedAt = it }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    return MortuaryRecordView.from(mortuaryRepository.save(row))
  }

  // ---- kitchen diet orders ----
  @Transactional(readOnly = true)
  fun listDietOrders(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
    dietType: String?,
  ): List<KitchenDietOrderView> {
    val normalizedStatus = normalize(status)
    if (normalizedStatus != null && normalizedStatus !in DIET_STATUSES) throw IllegalArgumentException("SUPPORTOPS_DIET_STATUS_INVALID")
    val normalizedType = normalize(dietType)
    if (normalizedType != null && normalizedType !in DIET_TYPES) throw IllegalArgumentException("SUPPORTOPS_DIET_TYPE_INVALID")
    return dietOrderRepository.search(hospitalId, normalizedStatus, patientId, normalizedType).map { KitchenDietOrderView.from(it) }
  }

  @Transactional
  fun createDietOrder(
    hospitalId: UUID,
    dto: KitchenDietOrderCreateDto,
    actorId: UUID?,
  ): KitchenDietOrderView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("SUPPORTOPS_DIET_PATIENT_REQUIRED")
    val dietType = normalize(dto.dietType) ?: throw IllegalArgumentException("SUPPORTOPS_DIET_TYPE_REQUIRED")
    if (dietType !in DIET_TYPES) throw IllegalArgumentException("SUPPORTOPS_DIET_TYPE_INVALID")
    val row =
      dietOrderRepository.save(
        KitchenDietOrder(
          hospitalId = hospitalId,
          patientId = patientId,
          dietType = dietType,
          allergies = dto.allergies?.trim()?.ifEmpty { null },
          status = "ORDERED",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return KitchenDietOrderView.from(row)
  }

  @Transactional
  fun updateDietOrderStatus(
    id: UUID,
    hospitalId: UUID,
    dto: KitchenDietOrderStatusDto,
    actorId: UUID?,
  ): KitchenDietOrderView {
    val row = dietOrderRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SUPPORTOPS_DIET_NOT_FOUND")
    val status = normalize(dto.status) ?: throw IllegalArgumentException("SUPPORTOPS_DIET_STATUS_REQUIRED")
    if (status !in DIET_STATUSES) throw IllegalArgumentException("SUPPORTOPS_DIET_STATUS_INVALID")
    row.status = status
    if (status == "DELIVERED") row.deliveredAt = dto.deliveredAt ?: row.deliveredAt ?: Instant.now()
    dto.deliveredAt?.let { row.deliveredAt = it }
    row.updatedBy = actorId
    return KitchenDietOrderView.from(dietOrderRepository.save(row))
  }

  // ---- summary ----
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): SupportOpsSummaryView =
    SupportOpsSummaryView(
      assetsDown = assetRepository.countByStatus(hospitalId, "DOWN"),
      calibrationDue = assetRepository.countCalibrationDue(hospitalId, LocalDate.now()),
      openWorkOrders = workOrderRepository.countOpen(hospitalId),
      housekeepingOpen = housekeepingRepository.countOpen(hospitalId),
      transportPending = transportRepository.countPending(hospitalId),
      mortuaryBodiesIn = mortuaryRepository.countInMortuary(hospitalId),
      dietOrdersPending = dietOrderRepository.countPending(hospitalId),
    )

  private fun publishAssetDown(
    asset: BiomedicalAsset,
    actorId: UUID?,
  ) {
    publish(
      hospitalId = asset.hospitalId,
      eventType = "supportops.asset_down",
      entityType = "biomedical_asset",
      entityId = asset.id,
      actorId = actorId,
      payload =
        mapOf(
          "assetId" to asset.id?.toString(),
          "assetCode" to asset.assetCode,
          "name" to asset.name,
          "assetLocation" to asset.location,
          "status" to asset.status,
          "location" to "SUPPORT",
        ),
    )
  }

  private fun publishCriticalWorkOrder(
    order: BiomedicalWorkOrder,
    actorId: UUID?,
  ) {
    publish(
      hospitalId = order.hospitalId,
      eventType = "supportops.critical_work_order",
      entityType = "biomedical_work_order",
      entityId = order.id,
      actorId = actorId,
      payload =
        mapOf(
          "workOrderId" to order.id?.toString(),
          "assetId" to order.assetId?.toString(),
          "assetName" to order.assetName,
          "issueType" to order.issueType,
          "priority" to order.priority,
          "location" to "SUPPORT",
        ),
    )
  }

  private fun publish(
    hospitalId: UUID,
    eventType: String,
    entityType: String,
    entityId: UUID?,
    actorId: UUID?,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "support-ops-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
        actorType = "user",
        actorId = actorId,
      ),
    )
  }

  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  companion object {
    val ASSET_CATEGORIES = setOf("IMAGING", "ICU", "LAB", "SURGICAL", "OTHER")
    val ASSET_STATUSES = setOf("ACTIVE", "UNDER_REPAIR", "DOWN", "CALIBRATION_DUE", "RETIRED")
    val WORK_ORDER_ISSUE_TYPES = setOf("PM", "CALIBRATION", "BREAKDOWN", "INSPECTION")
    val WORK_ORDER_PRIORITIES = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
    val WORK_ORDER_STATUSES = setOf("OPEN", "ASSIGNED", "IN_PROGRESS", "RESOLVED", "CLOSED")
    val HOUSEKEEPING_TYPES = setOf("CLEANING", "DISINFECTION", "WASTE", "LINEN", "OTHER")
    val HOUSEKEEPING_PRIORITIES = setOf("LOW", "MEDIUM", "HIGH")
    val HOUSEKEEPING_STATUSES = setOf("OPEN", "IN_PROGRESS", "COMPLETED")
    val TRANSPORT_TYPES = setOf("PATIENT", "SPECIMEN", "EQUIPMENT", "DOCUMENT", "MORTUARY")
    val TRANSPORT_PRIORITIES = setOf("ROUTINE", "URGENT", "STAT")
    val TRANSPORT_STATUSES = setOf("REQUESTED", "ASSIGNED", "IN_TRANSIT", "COMPLETED", "CANCELLED")
    val MORTUARY_STATUSES = setOf("IN_MORTUARY", "RELEASED", "CLOSED")
    val DIET_TYPES = setOf("NORMAL", "DIABETIC", "RENAL", "LOW_SALT", "LIQUID", "NPO", "OTHER")
    val DIET_STATUSES = setOf("ORDERED", "PREPARING", "DELIVERED", "CANCELLED")
  }
}
