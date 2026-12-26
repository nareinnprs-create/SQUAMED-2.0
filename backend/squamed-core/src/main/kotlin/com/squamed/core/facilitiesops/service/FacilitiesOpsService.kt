package com.squamed.core.facilitiesops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.facilitiesops.api.CallCentreLogDto
import com.squamed.core.facilitiesops.api.CallCentreLogRequest
import com.squamed.core.facilitiesops.api.CallCentreStatusRequest
import com.squamed.core.facilitiesops.api.EngineeringStatusRequest
import com.squamed.core.facilitiesops.api.EngineeringWorkOrderDto
import com.squamed.core.facilitiesops.api.EngineeringWorkOrderRequest
import com.squamed.core.facilitiesops.api.FireDrillStatusRequest
import com.squamed.core.facilitiesops.api.FireSafetyDrillDto
import com.squamed.core.facilitiesops.api.FireSafetyDrillRequest
import com.squamed.core.facilitiesops.api.GatePassDto
import com.squamed.core.facilitiesops.api.GatePassRequest
import com.squamed.core.facilitiesops.api.GatePassStatusRequest
import com.squamed.core.facilitiesops.api.HelpdeskStatusRequest
import com.squamed.core.facilitiesops.api.HelpdeskTicketDto
import com.squamed.core.facilitiesops.api.HelpdeskTicketRequest
import com.squamed.core.facilitiesops.api.LaundryBatchDto
import com.squamed.core.facilitiesops.api.LaundryBatchRequest
import com.squamed.core.facilitiesops.api.LaundryStatusRequest
import com.squamed.core.facilitiesops.api.MedicalGasCheckDto
import com.squamed.core.facilitiesops.api.MedicalGasCheckRequest
import com.squamed.core.facilitiesops.api.MedicalGasStatusRequest
import com.squamed.core.facilitiesops.domain.FacilitiesCallCentreLog
import com.squamed.core.facilitiesops.domain.FacilitiesEngineeringWorkOrder
import com.squamed.core.facilitiesops.domain.FacilitiesFireSafetyDrill
import com.squamed.core.facilitiesops.domain.FacilitiesGatePass
import com.squamed.core.facilitiesops.domain.FacilitiesHelpdeskTicket
import com.squamed.core.facilitiesops.domain.FacilitiesLaundryBatch
import com.squamed.core.facilitiesops.domain.FacilitiesMedicalGasCheck
import com.squamed.core.facilitiesops.repository.FacilitiesCallCentreLogRepository
import com.squamed.core.facilitiesops.repository.FacilitiesEngineeringWorkOrderRepository
import com.squamed.core.facilitiesops.repository.FacilitiesFireSafetyDrillRepository
import com.squamed.core.facilitiesops.repository.FacilitiesGatePassRepository
import com.squamed.core.facilitiesops.repository.FacilitiesHelpdeskTicketRepository
import com.squamed.core.facilitiesops.repository.FacilitiesLaundryBatchRepository
import com.squamed.core.facilitiesops.repository.FacilitiesMedicalGasCheckRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class FacilitiesOpsService(
  private val laundryRepository: FacilitiesLaundryBatchRepository,
  private val engineeringRepository: FacilitiesEngineeringWorkOrderRepository,
  private val gasRepository: FacilitiesMedicalGasCheckRepository,
  private val fireDrillRepository: FacilitiesFireSafetyDrillRepository,
  private val gatePassRepository: FacilitiesGatePassRepository,
  private val helpdeskRepository: FacilitiesHelpdeskTicketRepository,
  private val callCentreRepository: FacilitiesCallCentreLogRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val LAUNDRY_STATUSES = setOf("RECEIVED", "WASHING", "READY", "DISPATCHED")
    val ENGINEERING_STATUSES = setOf("OPEN", "ASSIGNED", "IN_PROGRESS", "RESOLVED", "CLOSED")
    val ENGINEERING_CATEGORIES = setOf("ELECTRICAL", "HVAC", "MEDICAL_GAS", "WATER", "CIVIL")
    val PRIORITIES = setOf("LOW", "MEDIUM", "HIGH")
    val GAS_TYPES = setOf("OXYGEN", "VACUUM", "AIR", "N2O")
    val GAS_STATUSES = setOf("OK", "LOW", "LEAK", "MAINTENANCE")
    val GAS_ALERT_STATUSES = setOf("LOW", "LEAK")
    val FIRE_STATUSES = setOf("COMPLETED", "FOLLOW_UP")
    val GATE_TYPES = setOf("VISITOR", "ATTENDANT", "VENDOR", "VEHICLE")
    val GATE_STATUSES = setOf("ISSUED", "ENTERED", "EXITED", "EXPIRED")
    val HELPDESK_CATEGORIES = setOf("IT", "EHR", "BIOMEDICAL", "FACILITY", "OTHER")
    val HELPDESK_STATUSES = setOf("OPEN", "ASSIGNED", "RESOLVED", "CLOSED")
    val CALL_TYPES = setOf("APPOINTMENT", "QUERY", "GRIEVANCE", "EMERGENCY")
    val CALL_STATUSES = setOf("LOGGED", "CONVERTED", "CLOSED")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- Laundry -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun laundryBatches(
    hospitalId: UUID,
    status: String?,
  ): List<LaundryBatchDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in LAUNDRY_STATUSES) { "FACILITIESOPS_LAUNDRY_STATUS_INVALID" }
    return laundryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { LaundryBatchDto.from(it) }
  }

  @Transactional
  fun createLaundryBatch(
    hospitalId: UUID,
    req: LaundryBatchRequest,
  ): LaundryBatchDto {
    val batchNo = req.batchNo?.trim().orEmpty()
    require(batchNo.isNotEmpty() && batchNo.length <= 60) { "FACILITIESOPS_LAUNDRY_BATCH_NO_INVALID" }
    val linenType = req.linenType?.trim().orEmpty()
    require(linenType.isNotEmpty() && linenType.length <= 80) { "FACILITIESOPS_LAUNDRY_LINEN_TYPE_INVALID" }
    val soiled = req.soiledCount ?: throw IllegalArgumentException("FACILITIESOPS_LAUNDRY_SOILED_COUNT_REQUIRED")
    require(soiled >= 0) { "FACILITIESOPS_LAUNDRY_SOILED_COUNT_INVALID" }
    val clean = req.cleanCount ?: 0
    require(clean >= 0) { "FACILITIESOPS_LAUNDRY_CLEAN_COUNT_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "RECEIVED"
    require(status in LAUNDRY_STATUSES) { "FACILITIESOPS_LAUNDRY_STATUS_INVALID" }
    val saved =
      laundryRepository.save(
        FacilitiesLaundryBatch(
          hospitalId = hospitalId,
          batchNo = batchNo,
          linenType = linenType,
          soiledCount = soiled,
          cleanCount = clean,
          status = status,
          receivedAt = req.receivedAt ?: Instant.now(),
          completedAt = if (status == "DISPATCHED") Instant.now() else null,
        ),
      )
    return LaundryBatchDto.from(saved)
  }

  @Transactional
  fun updateLaundryStatus(
    id: UUID,
    hospitalId: UUID,
    req: LaundryStatusRequest,
  ): LaundryBatchDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in LAUNDRY_STATUSES) { "FACILITIESOPS_LAUNDRY_STATUS_INVALID" }
    val batch =
      laundryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FACILITIESOPS_LAUNDRY_NOT_FOUND")
    req.cleanCount?.let {
      require(it >= 0) { "FACILITIESOPS_LAUNDRY_CLEAN_COUNT_INVALID" }
      batch.cleanCount = it
    }
    batch.status = status
    batch.completedAt =
      when (status) {
        "DISPATCHED" -> req.completedAt ?: batch.completedAt ?: Instant.now()
        else -> req.completedAt
      }
    return LaundryBatchDto.from(laundryRepository.save(batch))
  }

  // --- Engineering ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun workOrders(
    hospitalId: UUID,
    status: String?,
    category: String?,
  ): List<EngineeringWorkOrderDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ENGINEERING_STATUSES) { "FACILITIESOPS_ENGINEERING_STATUS_INVALID" }
    val cat = category?.trim()?.uppercase()?.ifEmpty { null }
    if (cat != null) require(cat in ENGINEERING_CATEGORIES) { "FACILITIESOPS_ENGINEERING_CATEGORY_INVALID" }
    return engineeringRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { cat == null || it.category == cat }
      .map { EngineeringWorkOrderDto.from(it) }
  }

  @Transactional
  fun createWorkOrder(
    hospitalId: UUID,
    req: EngineeringWorkOrderRequest,
  ): EngineeringWorkOrderDto {
    val asset = req.assetOrArea?.trim().orEmpty()
    require(asset.isNotEmpty() && asset.length <= 160) { "FACILITIESOPS_ENGINEERING_ASSET_INVALID" }
    val category =
      req.category
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(category in ENGINEERING_CATEGORIES) { "FACILITIESOPS_ENGINEERING_CATEGORY_INVALID" }
    val issue = req.issue?.trim().orEmpty()
    require(issue.isNotEmpty()) { "FACILITIESOPS_ENGINEERING_ISSUE_REQUIRED" }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "MEDIUM"
    require(priority in PRIORITIES) { "FACILITIESOPS_PRIORITY_INVALID" }
    req.downtimeMinutes?.let { require(it >= 0) { "FACILITIESOPS_ENGINEERING_DOWNTIME_INVALID" } }
    val saved =
      engineeringRepository.save(
        FacilitiesEngineeringWorkOrder(
          hospitalId = hospitalId,
          assetOrArea = asset,
          category = category,
          issue = issue,
          priority = priority,
          status = "OPEN",
          assignedTo = req.assignedTo,
          downtimeMinutes = req.downtimeMinutes,
        ),
      )
    return EngineeringWorkOrderDto.from(saved)
  }

  @Transactional
  fun updateWorkOrderStatus(
    id: UUID,
    hospitalId: UUID,
    req: EngineeringStatusRequest,
  ): EngineeringWorkOrderDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ENGINEERING_STATUSES) { "FACILITIESOPS_ENGINEERING_STATUS_INVALID" }
    val order =
      engineeringRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FACILITIESOPS_ENGINEERING_NOT_FOUND")
    req.assignedTo?.let { order.assignedTo = it }
    req.downtimeMinutes?.let {
      require(it >= 0) { "FACILITIESOPS_ENGINEERING_DOWNTIME_INVALID" }
      order.downtimeMinutes = it
    }
    val wasResolved = order.status == "RESOLVED" || order.status == "CLOSED"
    order.status = status
    val nowResolved = status == "RESOLVED" || status == "CLOSED"
    order.resolvedAt =
      if (nowResolved) {
        req.resolvedAt ?: order.resolvedAt ?: Instant.now()
      } else {
        null
      }
    val saved = engineeringRepository.save(order)
    if (nowResolved && !wasResolved) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "facilitiesops.work_order_resolved",
          occurredAt = Instant.now(),
          source = "facilitiesops",
          entityType = "engineering_work_order",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "workOrderId" to saved.id,
              "assetOrArea" to saved.assetOrArea,
              "category" to saved.category,
              "priority" to saved.priority,
              "status" to saved.status,
              "downtimeMinutes" to saved.downtimeMinutes,
              "location" to "FACILITIES",
            ),
        ),
      )
    }
    return EngineeringWorkOrderDto.from(saved)
  }

  // --- Medical gas ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun gasChecks(
    hospitalId: UUID,
    status: String?,
    gasType: String?,
  ): List<MedicalGasCheckDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in GAS_STATUSES) { "FACILITIESOPS_GAS_STATUS_INVALID" }
    val gt = gasType?.trim()?.uppercase()?.ifEmpty { null }
    if (gt != null) require(gt in GAS_TYPES) { "FACILITIESOPS_GAS_TYPE_INVALID" }
    return gasRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { gt == null || it.gasType == gt }
      .map { MedicalGasCheckDto.from(it) }
  }

  @Transactional
  fun createGasCheck(
    hospitalId: UUID,
    req: MedicalGasCheckRequest,
  ): MedicalGasCheckDto {
    val location = req.location?.trim().orEmpty()
    require(location.isNotEmpty() && location.length <= 160) { "FACILITIESOPS_GAS_LOCATION_INVALID" }
    val gasType =
      req.gasType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(gasType in GAS_TYPES) { "FACILITIESOPS_GAS_TYPE_INVALID" }
    val pressure = req.pressureBar ?: throw IllegalArgumentException("FACILITIESOPS_GAS_PRESSURE_REQUIRED")
    require(pressure >= BigDecimal.ZERO) { "FACILITIESOPS_GAS_PRESSURE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "OK"
    require(status in GAS_STATUSES) { "FACILITIESOPS_GAS_STATUS_INVALID" }
    val saved =
      gasRepository.save(
        FacilitiesMedicalGasCheck(
          hospitalId = hospitalId,
          location = location,
          gasType = gasType,
          pressureBar = pressure,
          checkedBy = req.checkedBy,
          checkedAt = req.checkedAt ?: Instant.now(),
          status = status,
          notes = req.notes?.trim()?.ifEmpty { null },
        ),
      )
    if (saved.status in GAS_ALERT_STATUSES) publishGasAlert(saved)
    return MedicalGasCheckDto.from(saved)
  }

  @Transactional
  fun updateGasStatus(
    id: UUID,
    hospitalId: UUID,
    req: MedicalGasStatusRequest,
  ): MedicalGasCheckDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in GAS_STATUSES) { "FACILITIESOPS_GAS_STATUS_INVALID" }
    val check =
      gasRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FACILITIESOPS_GAS_NOT_FOUND")
    req.pressureBar?.let {
      require(it >= BigDecimal.ZERO) { "FACILITIESOPS_GAS_PRESSURE_INVALID" }
      check.pressureBar = it
    }
    req.notes?.let { check.notes = it.trim().ifEmpty { null } }
    val wasAlert = check.status in GAS_ALERT_STATUSES
    check.status = status
    val saved = gasRepository.save(check)
    if (saved.status in GAS_ALERT_STATUSES && !wasAlert) publishGasAlert(saved)
    return MedicalGasCheckDto.from(saved)
  }

  private fun publishGasAlert(check: FacilitiesMedicalGasCheck) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "facilitiesops.gas_alert",
        occurredAt = Instant.now(),
        source = "facilitiesops",
        entityType = "medical_gas_check",
        entityId = check.id,
        hospitalId = check.hospitalId,
        payload =
          mapOf(
            "gasCheckId" to check.id,
            "gasLocation" to check.location,
            "gasType" to check.gasType,
            "pressureBar" to check.pressureBar,
            "status" to check.status,
            "notes" to check.notes,
            "location" to "FACILITIES",
          ),
      ),
    )
  }

  // --- Fire safety ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun fireDrills(
    hospitalId: UUID,
    status: String?,
  ): List<FireSafetyDrillDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in FIRE_STATUSES) { "FACILITIESOPS_FIRE_STATUS_INVALID" }
    return fireDrillRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FireSafetyDrillDto.from(it) }
  }

  @Transactional
  fun createFireDrill(
    hospitalId: UUID,
    req: FireSafetyDrillRequest,
  ): FireSafetyDrillDto {
    val drillDate = req.drillDate ?: throw IllegalArgumentException("FACILITIESOPS_FIRE_DATE_REQUIRED")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "COMPLETED"
    require(status in FIRE_STATUSES) { "FACILITIESOPS_FIRE_STATUS_INVALID" }
    req.evacuationTimeSec?.let { require(it >= 0) { "FACILITIESOPS_FIRE_EVACUATION_TIME_INVALID" } }
    req.participants?.let { require(it >= 0) { "FACILITIESOPS_FIRE_PARTICIPANTS_INVALID" } }
    val saved =
      fireDrillRepository.save(
        FacilitiesFireSafetyDrill(
          hospitalId = hospitalId,
          drillDate = drillDate,
          conductedBy =
            req.conductedBy
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          evacuationTimeSec = req.evacuationTimeSec,
          participants = req.participants,
          status = status,
          findings = req.findings?.trim()?.ifEmpty { null },
        ),
      )
    if (saved.status == "COMPLETED") publishFireDrillCompleted(saved)
    return FireSafetyDrillDto.from(saved)
  }

  @Transactional
  fun updateFireDrillStatus(
    id: UUID,
    hospitalId: UUID,
    req: FireDrillStatusRequest,
  ): FireSafetyDrillDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in FIRE_STATUSES) { "FACILITIESOPS_FIRE_STATUS_INVALID" }
    val drill =
      fireDrillRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FACILITIESOPS_FIRE_NOT_FOUND")
    req.findings?.let { drill.findings = it.trim().ifEmpty { null } }
    val wasCompleted = drill.status == "COMPLETED"
    drill.status = status
    val saved = fireDrillRepository.save(drill)
    if (saved.status == "COMPLETED" && !wasCompleted) publishFireDrillCompleted(saved)
    return FireSafetyDrillDto.from(saved)
  }

  private fun publishFireDrillCompleted(drill: FacilitiesFireSafetyDrill) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "facilitiesops.fire_drill_completed",
        occurredAt = Instant.now(),
        source = "facilitiesops",
        entityType = "fire_safety_drill",
        entityId = drill.id,
        hospitalId = drill.hospitalId,
        payload =
          mapOf(
            "fireDrillId" to drill.id,
            "drillDate" to drill.drillDate,
            "conductedBy" to drill.conductedBy,
            "evacuationTimeSec" to drill.evacuationTimeSec,
            "participants" to drill.participants,
            "status" to drill.status,
          ),
      ),
    )
  }

  // --- Gate passes ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun gatePasses(
    hospitalId: UUID,
    status: String?,
    passType: String?,
  ): List<GatePassDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in GATE_STATUSES) { "FACILITIESOPS_GATE_STATUS_INVALID" }
    val pt = passType?.trim()?.uppercase()?.ifEmpty { null }
    if (pt != null) require(pt in GATE_TYPES) { "FACILITIESOPS_GATE_TYPE_INVALID" }
    return gatePassRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { pt == null || it.passType == pt }
      .map { GatePassDto.from(it) }
  }

  @Transactional
  fun createGatePass(
    hospitalId: UUID,
    req: GatePassRequest,
  ): GatePassDto {
    val passType =
      req.passType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(passType in GATE_TYPES) { "FACILITIESOPS_GATE_TYPE_INVALID" }
    val passNo = req.passNo?.trim().orEmpty()
    require(passNo.isNotEmpty() && passNo.length <= 60) { "FACILITIESOPS_GATE_PASS_NO_INVALID" }
    val personName = req.personName?.trim().orEmpty()
    require(personName.isNotEmpty() && personName.length <= 160) { "FACILITIESOPS_GATE_PERSON_NAME_INVALID" }
    val validFrom = req.validFrom ?: Instant.now()
    val validUntil = req.validUntil ?: throw IllegalArgumentException("FACILITIESOPS_GATE_VALID_UNTIL_REQUIRED")
    require(!validUntil.isBefore(validFrom)) { "FACILITIESOPS_GATE_VALIDITY_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ISSUED"
    require(status in GATE_STATUSES) { "FACILITIESOPS_GATE_STATUS_INVALID" }
    val saved =
      gatePassRepository.save(
        FacilitiesGatePass(
          hospitalId = hospitalId,
          passType = passType,
          passNo = passNo,
          personName = personName,
          purpose = req.purpose?.trim()?.ifEmpty { null },
          validFrom = validFrom,
          validUntil = validUntil,
          status = status,
        ),
      )
    return GatePassDto.from(saved)
  }

  @Transactional
  fun updateGatePassStatus(
    id: UUID,
    hospitalId: UUID,
    req: GatePassStatusRequest,
  ): GatePassDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in GATE_STATUSES) { "FACILITIESOPS_GATE_STATUS_INVALID" }
    val pass =
      gatePassRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FACILITIESOPS_GATE_NOT_FOUND")
    req.validUntil?.let {
      require(!it.isBefore(pass.validFrom)) { "FACILITIESOPS_GATE_VALIDITY_INVALID" }
      pass.validUntil = it
    }
    pass.status = status
    return GatePassDto.from(gatePassRepository.save(pass))
  }

  // --- Helpdesk ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun helpdeskTickets(
    hospitalId: UUID,
    status: String?,
    category: String?,
  ): List<HelpdeskTicketDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in HELPDESK_STATUSES) { "FACILITIESOPS_HELPDESK_STATUS_INVALID" }
    val cat = category?.trim()?.uppercase()?.ifEmpty { null }
    if (cat != null) require(cat in HELPDESK_CATEGORIES) { "FACILITIESOPS_HELPDESK_CATEGORY_INVALID" }
    return helpdeskRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { cat == null || it.category == cat }
      .map { HelpdeskTicketDto.from(it) }
  }

  @Transactional
  fun createHelpdeskTicket(
    hospitalId: UUID,
    req: HelpdeskTicketRequest,
  ): HelpdeskTicketDto {
    val category =
      req.category
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(category in HELPDESK_CATEGORIES) { "FACILITIESOPS_HELPDESK_CATEGORY_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "FACILITIESOPS_HELPDESK_TITLE_INVALID" }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "MEDIUM"
    require(priority in PRIORITIES) { "FACILITIESOPS_PRIORITY_INVALID" }
    val saved =
      helpdeskRepository.save(
        FacilitiesHelpdeskTicket(
          hospitalId = hospitalId,
          category = category,
          title = title,
          description = req.description?.trim()?.ifEmpty { null },
          priority = priority,
          status = "OPEN",
          raisedBy = req.raisedBy,
        ),
      )
    return HelpdeskTicketDto.from(saved)
  }

  @Transactional
  fun updateHelpdeskStatus(
    id: UUID,
    hospitalId: UUID,
    req: HelpdeskStatusRequest,
  ): HelpdeskTicketDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in HELPDESK_STATUSES) { "FACILITIESOPS_HELPDESK_STATUS_INVALID" }
    val ticket =
      helpdeskRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FACILITIESOPS_HELPDESK_NOT_FOUND")
    req.assignedTo?.let { ticket.assignedTo = it }
    ticket.status = status
    ticket.resolvedAt =
      if (status == "RESOLVED" || status == "CLOSED") {
        req.resolvedAt ?: ticket.resolvedAt ?: Instant.now()
      } else {
        null
      }
    return HelpdeskTicketDto.from(helpdeskRepository.save(ticket))
  }

  // --- Call centre ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun callLogs(
    hospitalId: UUID,
    status: String?,
    callType: String?,
  ): List<CallCentreLogDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CALL_STATUSES) { "FACILITIESOPS_CALL_STATUS_INVALID" }
    val ct = callType?.trim()?.uppercase()?.ifEmpty { null }
    if (ct != null) require(ct in CALL_TYPES) { "FACILITIESOPS_CALL_TYPE_INVALID" }
    return callCentreRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { ct == null || it.callType == ct }
      .map { CallCentreLogDto.from(it) }
  }

  @Transactional
  fun createCallLog(
    hospitalId: UUID,
    req: CallCentreLogRequest,
  ): CallCentreLogDto {
    val callType =
      req.callType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(callType in CALL_TYPES) { "FACILITIESOPS_CALL_TYPE_INVALID" }
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "FACILITIESOPS_LANGUAGE_INVALID" }
    val saved =
      callCentreRepository.save(
        FacilitiesCallCentreLog(
          hospitalId = hospitalId,
          callerPhone =
            req.callerPhone
              ?.trim()
              ?.take(30)
              ?.ifEmpty { null },
          callerName =
            req.callerName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          callType = callType,
          languageCode = language,
          status = "LOGGED",
          agentId = req.agentId,
          loggedAt = req.loggedAt ?: Instant.now(),
        ),
      )
    return CallCentreLogDto.from(saved)
  }

  @Transactional
  fun updateCallStatus(
    id: UUID,
    hospitalId: UUID,
    req: CallCentreStatusRequest,
  ): CallCentreLogDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CALL_STATUSES) { "FACILITIESOPS_CALL_STATUS_INVALID" }
    val log =
      callCentreRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FACILITIESOPS_CALL_NOT_FOUND")
    req.agentId?.let { log.agentId = it }
    log.status = status
    return CallCentreLogDto.from(callCentreRepository.save(log))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val laundry = laundryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val workOrders = engineeringRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val gasChecks = gasRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val drills = fireDrillRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val gatePasses = gatePassRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val tickets = helpdeskRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val calls = callCentreRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "laundryPending" to laundry.count { it.status == "RECEIVED" || it.status == "WASHING" || it.status == "READY" },
      "openWorkOrders" to workOrders.count { it.status == "OPEN" || it.status == "ASSIGNED" || it.status == "IN_PROGRESS" },
      "gasAlerts" to gasChecks.count { it.status in GAS_ALERT_STATUSES },
      "fireDrillsCompleted" to drills.count { it.status == "COMPLETED" },
      "activeGatePasses" to gatePasses.count { it.status == "ISSUED" || it.status == "ENTERED" },
      "openHelpdesk" to tickets.count { it.status == "OPEN" || it.status == "ASSIGNED" },
      "openCalls" to calls.count { it.status == "LOGGED" },
    )
  }
}
