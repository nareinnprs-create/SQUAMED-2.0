package com.squamed.core.edflow.service

import com.squamed.core.edflow.api.EdFlowAssessmentDto
import com.squamed.core.edflow.api.EdFlowAssessmentRequest
import com.squamed.core.edflow.api.EdFlowAssessmentStatusRequest
import com.squamed.core.edflow.api.EdFlowBoardEntryDto
import com.squamed.core.edflow.api.EdFlowBoardRequest
import com.squamed.core.edflow.api.EdFlowBoardStatusRequest
import com.squamed.core.edflow.api.EdFlowCrashCartItemDto
import com.squamed.core.edflow.api.EdFlowCrashCartRequest
import com.squamed.core.edflow.api.EdFlowCrashCartStatusRequest
import com.squamed.core.edflow.api.EdFlowDispositionDto
import com.squamed.core.edflow.api.EdFlowDispositionRequest
import com.squamed.core.edflow.api.EdFlowDispositionStatusRequest
import com.squamed.core.edflow.api.EdFlowEmsHandoverDto
import com.squamed.core.edflow.api.EdFlowEmsHandoverRequest
import com.squamed.core.edflow.api.EdFlowEmsHandoverStatusRequest
import com.squamed.core.edflow.api.EdFlowMlcDto
import com.squamed.core.edflow.api.EdFlowMlcRequest
import com.squamed.core.edflow.api.EdFlowMlcStatusRequest
import com.squamed.core.edflow.api.EdFlowOrderDto
import com.squamed.core.edflow.api.EdFlowOrderRequest
import com.squamed.core.edflow.api.EdFlowOrderStatusRequest
import com.squamed.core.edflow.domain.EdFlowAssessment
import com.squamed.core.edflow.domain.EdFlowBoardEntry
import com.squamed.core.edflow.domain.EdFlowCrashCartItem
import com.squamed.core.edflow.domain.EdFlowDispositionAction
import com.squamed.core.edflow.domain.EdFlowEmsHandover
import com.squamed.core.edflow.domain.EdFlowMlcDetail
import com.squamed.core.edflow.domain.EdFlowOrder
import com.squamed.core.edflow.repository.EdFlowAssessmentRepository
import com.squamed.core.edflow.repository.EdFlowBoardEntryRepository
import com.squamed.core.edflow.repository.EdFlowCrashCartItemRepository
import com.squamed.core.edflow.repository.EdFlowDispositionActionRepository
import com.squamed.core.edflow.repository.EdFlowEmsHandoverRepository
import com.squamed.core.edflow.repository.EdFlowMlcDetailRepository
import com.squamed.core.edflow.repository.EdFlowOrderRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class EdFlowService(
  private val boardRepository: EdFlowBoardEntryRepository,
  private val assessmentRepository: EdFlowAssessmentRepository,
  private val orderRepository: EdFlowOrderRepository,
  private val dispositionRepository: EdFlowDispositionActionRepository,
  private val crashCartRepository: EdFlowCrashCartItemRepository,
  private val mlcRepository: EdFlowMlcDetailRepository,
  private val emsHandoverRepository: EdFlowEmsHandoverRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val TRIAGE_COLORS = setOf("RED", "YELLOW", "GREEN", "BLACK")
    val BOARD_STATUSES = setOf("WAITING", "TRIAGED", "IN_TREATMENT", "OBSERVATION", "DISPOSITIONED")
    val ASSESSMENT_STATUSES = setOf("RECORDED", "REVIEWED")
    val ORDER_TYPES = setOf("LAB", "RADIOLOGY", "DRUG", "PROCEDURE")
    val ORDER_STATUSES = setOf("ORDERED", "COMPLETED", "CANCELLED")
    val DISPOSITIONS = setOf("ADMIT", "DISCHARGE", "TRANSFER", "LAMA", "DEATH", "MLC")
    val DISPOSITION_STATUSES = setOf("PLANNED", "COMPLETED", "CANCELLED")
    val CRASH_CART_STATUSES = setOf("OK", "LOW", "EXPIRED")
    val MLC_STATUSES = setOf("REGISTERED", "REPORTED", "CLOSED")
    val EMS_STATUSES = setOf("RECEIVED", "ACCEPTED")
  }

  // --- Board ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun board(
    hospitalId: UUID,
    status: String?,
    triageColor: String?,
  ): List<EdFlowBoardEntryDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BOARD_STATUSES) { "EDFLOW_BOARD_STATUS_INVALID" }
    val color = triageColor?.trim()?.uppercase()?.ifEmpty { null }
    if (color != null) require(color in TRIAGE_COLORS) { "EDFLOW_TRIAGE_COLOR_INVALID" }
    return boardRepository
      .findByHospitalIdOrderByArrivedAtAsc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { color == null || it.triageColor == color }
      .map { EdFlowBoardEntryDto.from(it) }
  }

  @Transactional
  fun createBoardEntry(
    hospitalId: UUID,
    req: EdFlowBoardRequest,
  ): EdFlowBoardEntryDto {
    req.patientId?.let { requirePatient(hospitalId, it) }
    val color =
      req.triageColor
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(color in TRIAGE_COLORS) { "EDFLOW_TRIAGE_COLOR_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "WAITING"
    require(status in BOARD_STATUSES) { "EDFLOW_BOARD_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      boardRepository.save(
        EdFlowBoardEntry(
          hospitalId = hospitalId,
          patientId = req.patientId,
          patientName =
            req.patientName
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          triageColor = color,
          cubicleOrBed =
            req.cubicleOrBed
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          doctorId = req.doctorId,
          nurseId = req.nurseId,
          status = status,
          arrivedAt = now,
          dispositionAt = if (status == "DISPOSITIONED") now else null,
        ),
      )
    if (color == "RED") publishRedAlert(saved)
    return EdFlowBoardEntryDto.from(saved)
  }

  @Transactional
  fun updateBoardStatus(
    id: UUID,
    hospitalId: UUID,
    req: EdFlowBoardStatusRequest,
  ): EdFlowBoardEntryDto {
    val entry =
      boardRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EDFLOW_BOARD_ENTRY_NOT_FOUND")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BOARD_STATUSES) { "EDFLOW_BOARD_STATUS_INVALID" }
    val previousColor = entry.triageColor
    req.triageColor?.let {
      val color = it.trim().uppercase()
      require(color in TRIAGE_COLORS) { "EDFLOW_TRIAGE_COLOR_INVALID" }
      entry.triageColor = color
    }
    req.cubicleOrBed?.let { entry.cubicleOrBed = it.trim().take(80).ifEmpty { null } }
    req.doctorId?.let { entry.doctorId = it }
    req.nurseId?.let { entry.nurseId = it }
    entry.status = status
    if (status == "DISPOSITIONED" && entry.dispositionAt == null) entry.dispositionAt = Instant.now()
    val saved = boardRepository.save(entry)
    if (saved.triageColor == "RED" && previousColor != "RED") publishRedAlert(saved)
    return EdFlowBoardEntryDto.from(saved)
  }

  // --- Assessments ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun assessments(
    hospitalId: UUID,
    entryId: UUID?,
    patientId: UUID?,
    status: String?,
  ): List<EdFlowAssessmentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ASSESSMENT_STATUSES) { "EDFLOW_ASSESSMENT_STATUS_INVALID" }
    return assessmentRepository
      .findByHospitalIdOrderByAssessedAtDesc(hospitalId)
      .filter { entryId == null || it.entryId == entryId }
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { EdFlowAssessmentDto.from(it) }
  }

  @Transactional
  fun createAssessment(
    hospitalId: UUID,
    req: EdFlowAssessmentRequest,
  ): EdFlowAssessmentDto {
    req.entryId?.let { requireEntry(hospitalId, it) }
    req.patientId?.let { requirePatient(hospitalId, it) }
    req.esiLevel?.let { require(it in 1..5) { "EDFLOW_ESI_LEVEL_INVALID" } }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "RECORDED"
    require(status in ASSESSMENT_STATUSES) { "EDFLOW_ASSESSMENT_STATUS_INVALID" }
    val saved =
      assessmentRepository.save(
        EdFlowAssessment(
          hospitalId = hospitalId,
          entryId = req.entryId,
          patientId = req.patientId,
          chiefComplaint = req.chiefComplaint?.trim()?.ifEmpty { null },
          vitalsJson = req.vitalsJson?.trim()?.ifEmpty { null },
          esiLevel = req.esiLevel,
          status = status,
          assessedBy = req.assessedBy,
          assessedAt = Instant.now(),
        ),
      )
    return EdFlowAssessmentDto.from(saved)
  }

  @Transactional
  fun updateAssessmentStatus(
    id: UUID,
    hospitalId: UUID,
    req: EdFlowAssessmentStatusRequest,
  ): EdFlowAssessmentDto {
    val assessment =
      assessmentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EDFLOW_ASSESSMENT_NOT_FOUND")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ASSESSMENT_STATUSES) { "EDFLOW_ASSESSMENT_STATUS_INVALID" }
    assessment.status = status
    return EdFlowAssessmentDto.from(assessmentRepository.save(assessment))
  }

  // --- Orders --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun orders(
    hospitalId: UUID,
    entryId: UUID?,
    status: String?,
    orderType: String?,
  ): List<EdFlowOrderDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ORDER_STATUSES) { "EDFLOW_ORDER_STATUS_INVALID" }
    val type = orderType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in ORDER_TYPES) { "EDFLOW_ORDER_TYPE_INVALID" }
    return orderRepository
      .findByHospitalIdOrderByOrderedAtDesc(hospitalId)
      .filter { entryId == null || it.entryId == entryId }
      .filter { st == null || it.status == st }
      .filter { type == null || it.orderType == type }
      .map { EdFlowOrderDto.from(it) }
  }

  @Transactional
  fun createOrder(
    hospitalId: UUID,
    req: EdFlowOrderRequest,
  ): EdFlowOrderDto {
    req.entryId?.let { requireEntry(hospitalId, it) }
    val type =
      req.orderType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in ORDER_TYPES) { "EDFLOW_ORDER_TYPE_INVALID" }
    val itemName = req.itemName?.trim().orEmpty()
    require(itemName.isNotEmpty() && itemName.length <= 200) { "EDFLOW_ORDER_ITEM_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ORDERED"
    require(status in ORDER_STATUSES) { "EDFLOW_ORDER_STATUS_INVALID" }
    val saved =
      orderRepository.save(
        EdFlowOrder(
          hospitalId = hospitalId,
          entryId = req.entryId,
          orderType = type,
          itemName = itemName,
          status = status,
          orderedAt = Instant.now(),
        ),
      )
    return EdFlowOrderDto.from(saved)
  }

  @Transactional
  fun updateOrderStatus(
    id: UUID,
    hospitalId: UUID,
    req: EdFlowOrderStatusRequest,
  ): EdFlowOrderDto {
    val order =
      orderRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EDFLOW_ORDER_NOT_FOUND")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ORDER_STATUSES) { "EDFLOW_ORDER_STATUS_INVALID" }
    order.status = status
    return EdFlowOrderDto.from(orderRepository.save(order))
  }

  // --- Dispositions --------------------------------------------------------
  @Transactional(readOnly = true)
  fun dispositions(
    hospitalId: UUID,
    entryId: UUID?,
    patientId: UUID?,
    status: String?,
  ): List<EdFlowDispositionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DISPOSITION_STATUSES) { "EDFLOW_DISPOSITION_STATUS_INVALID" }
    return dispositionRepository
      .findByHospitalIdOrderByDecidedAtDesc(hospitalId)
      .filter { entryId == null || it.entryId == entryId }
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { EdFlowDispositionDto.from(it) }
  }

  @Transactional
  fun createDisposition(
    hospitalId: UUID,
    req: EdFlowDispositionRequest,
  ): EdFlowDispositionDto {
    req.entryId?.let { requireEntry(hospitalId, it) }
    req.patientId?.let { requirePatient(hospitalId, it) }
    val disposition =
      req.disposition
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(disposition in DISPOSITIONS) { "EDFLOW_DISPOSITION_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PLANNED"
    require(status in DISPOSITION_STATUSES) { "EDFLOW_DISPOSITION_STATUS_INVALID" }
    val saved =
      dispositionRepository.save(
        EdFlowDispositionAction(
          hospitalId = hospitalId,
          entryId = req.entryId,
          patientId = req.patientId,
          disposition = disposition,
          destination =
            req.destination
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = status,
          decidedBy = req.decidedBy,
          decidedAt = Instant.now(),
        ),
      )
    if (disposition == "ADMIT") {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "edflow.admit_requested",
          occurredAt = Instant.now(),
          source = "edflow",
          entityType = "ed_disposition_action",
          entityId = saved.id,
          hospitalId = saved.hospitalId,
          payload =
            mapOf(
              "dispositionId" to saved.id,
              "entryId" to saved.entryId,
              "patientId" to saved.patientId,
              "destination" to saved.destination,
            ),
        ),
      )
    }
    return EdFlowDispositionDto.from(saved)
  }

  @Transactional
  fun updateDispositionStatus(
    id: UUID,
    hospitalId: UUID,
    req: EdFlowDispositionStatusRequest,
  ): EdFlowDispositionDto {
    val disposition =
      dispositionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EDFLOW_DISPOSITION_NOT_FOUND")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DISPOSITION_STATUSES) { "EDFLOW_DISPOSITION_STATUS_INVALID" }
    disposition.status = status
    return EdFlowDispositionDto.from(dispositionRepository.save(disposition))
  }

  // --- Crash cart ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun crashCart(
    hospitalId: UUID,
    cartCode: String?,
    status: String?,
  ): List<EdFlowCrashCartItemDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CRASH_CART_STATUSES) { "EDFLOW_CRASH_CART_STATUS_INVALID" }
    val code = cartCode?.trim()?.uppercase()?.ifEmpty { null }
    return crashCartRepository
      .findByHospitalIdOrderByCheckedAtDesc(hospitalId)
      .filter { code == null || it.cartCode.uppercase() == code }
      .filter { st == null || it.status == st }
      .map { EdFlowCrashCartItemDto.from(it) }
  }

  @Transactional
  fun createCrashCartItem(
    hospitalId: UUID,
    req: EdFlowCrashCartRequest,
  ): EdFlowCrashCartItemDto {
    val cartCode = req.cartCode?.trim().orEmpty()
    require(cartCode.isNotEmpty() && cartCode.length <= 60) { "EDFLOW_CRASH_CART_CODE_INVALID" }
    val itemName = req.itemName?.trim().orEmpty()
    require(itemName.isNotEmpty() && itemName.length <= 200) { "EDFLOW_CRASH_CART_ITEM_INVALID" }
    val quantity = req.quantity ?: 0
    require(quantity >= 0) { "EDFLOW_CRASH_CART_QUANTITY_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "OK"
    require(status in CRASH_CART_STATUSES) { "EDFLOW_CRASH_CART_STATUS_INVALID" }
    val saved =
      crashCartRepository.save(
        EdFlowCrashCartItem(
          hospitalId = hospitalId,
          cartCode = cartCode,
          itemName = itemName,
          quantity = quantity,
          status = status,
          checkedAt = Instant.now(),
        ),
      )
    return EdFlowCrashCartItemDto.from(saved)
  }

  @Transactional
  fun updateCrashCartStatus(
    id: UUID,
    hospitalId: UUID,
    req: EdFlowCrashCartStatusRequest,
  ): EdFlowCrashCartItemDto {
    val item =
      crashCartRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EDFLOW_CRASH_CART_NOT_FOUND")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CRASH_CART_STATUSES) { "EDFLOW_CRASH_CART_STATUS_INVALID" }
    req.quantity?.let {
      require(it >= 0) { "EDFLOW_CRASH_CART_QUANTITY_INVALID" }
      item.quantity = it
    }
    item.status = status
    item.checkedAt = Instant.now()
    return EdFlowCrashCartItemDto.from(crashCartRepository.save(item))
  }

  // --- MLC -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun mlc(
    hospitalId: UUID,
    entryId: UUID?,
    status: String?,
  ): List<EdFlowMlcDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MLC_STATUSES) { "EDFLOW_MLC_STATUS_INVALID" }
    return mlcRepository
      .findByHospitalIdOrderByReportedAtDesc(hospitalId)
      .filter { entryId == null || it.entryId == entryId }
      .filter { st == null || it.status == st }
      .map { EdFlowMlcDto.from(it) }
  }

  @Transactional
  fun createMlc(
    hospitalId: UUID,
    req: EdFlowMlcRequest,
  ): EdFlowMlcDto {
    req.entryId?.let { requireEntry(hospitalId, it) }
    val mlcNo = req.mlcNo?.trim().orEmpty()
    require(mlcNo.isNotEmpty() && mlcNo.length <= 80) { "EDFLOW_MLC_NO_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "REGISTERED"
    require(status in MLC_STATUSES) { "EDFLOW_MLC_STATUS_INVALID" }
    val saved =
      mlcRepository.save(
        EdFlowMlcDetail(
          hospitalId = hospitalId,
          entryId = req.entryId,
          mlcNo = mlcNo,
          policeStation =
            req.policeStation
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          firNo =
            req.firNo
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          status = status,
          reportedAt = Instant.now(),
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "edflow.mlc_registered",
        occurredAt = Instant.now(),
        source = "edflow",
        entityType = "ed_mlc_detail",
        entityId = saved.id,
        hospitalId = saved.hospitalId,
        payload =
          mapOf(
            "mlcId" to saved.id,
            "entryId" to saved.entryId,
            "mlcNo" to saved.mlcNo,
            "policeStation" to saved.policeStation,
          ),
      ),
    )
    return EdFlowMlcDto.from(saved)
  }

  @Transactional
  fun updateMlcStatus(
    id: UUID,
    hospitalId: UUID,
    req: EdFlowMlcStatusRequest,
  ): EdFlowMlcDto {
    val mlc =
      mlcRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EDFLOW_MLC_NOT_FOUND")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in MLC_STATUSES) { "EDFLOW_MLC_STATUS_INVALID" }
    mlc.status = status
    return EdFlowMlcDto.from(mlcRepository.save(mlc))
  }

  // --- EMS handover --------------------------------------------------------
  @Transactional(readOnly = true)
  fun emsHandovers(
    hospitalId: UUID,
    entryId: UUID?,
    status: String?,
  ): List<EdFlowEmsHandoverDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in EMS_STATUSES) { "EDFLOW_EMS_STATUS_INVALID" }
    return emsHandoverRepository
      .findByHospitalIdOrderByHandoverAtDesc(hospitalId)
      .filter { entryId == null || it.entryId == entryId }
      .filter { st == null || it.status == st }
      .map { EdFlowEmsHandoverDto.from(it) }
  }

  @Transactional
  fun createEmsHandover(
    hospitalId: UUID,
    req: EdFlowEmsHandoverRequest,
  ): EdFlowEmsHandoverDto {
    req.entryId?.let { requireEntry(hospitalId, it) }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "RECEIVED"
    require(status in EMS_STATUSES) { "EDFLOW_EMS_STATUS_INVALID" }
    val saved =
      emsHandoverRepository.save(
        EdFlowEmsHandover(
          hospitalId = hospitalId,
          entryId = req.entryId,
          ambulanceCode =
            req.ambulanceCode
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          prearrivalNotes = req.prearrivalNotes?.trim()?.ifEmpty { null },
          status = status,
          handoverAt = Instant.now(),
        ),
      )
    return EdFlowEmsHandoverDto.from(saved)
  }

  @Transactional
  fun updateEmsHandoverStatus(
    id: UUID,
    hospitalId: UUID,
    req: EdFlowEmsHandoverStatusRequest,
  ): EdFlowEmsHandoverDto {
    val handover =
      emsHandoverRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("EDFLOW_EMS_NOT_FOUND")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in EMS_STATUSES) { "EDFLOW_EMS_STATUS_INVALID" }
    handover.status = status
    return EdFlowEmsHandoverDto.from(emsHandoverRepository.save(handover))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val board = boardRepository.findByHospitalIdOrderByArrivedAtAsc(hospitalId)
    val assessments = assessmentRepository.findByHospitalIdOrderByAssessedAtDesc(hospitalId)
    val orders = orderRepository.findByHospitalIdOrderByOrderedAtDesc(hospitalId)
    val dispositions = dispositionRepository.findByHospitalIdOrderByDecidedAtDesc(hospitalId)
    val crashCart = crashCartRepository.findByHospitalIdOrderByCheckedAtDesc(hospitalId)
    val mlc = mlcRepository.findByHospitalIdOrderByReportedAtDesc(hospitalId)
    val ems = emsHandoverRepository.findByHospitalIdOrderByHandoverAtDesc(hospitalId)
    return mapOf(
      "boardTotal" to board.count { it.status != "DISPOSITIONED" },
      "waiting" to board.count { it.status == "WAITING" },
      "inTreatment" to board.count { it.status == "IN_TREATMENT" },
      "observation" to board.count { it.status == "OBSERVATION" },
      "redAlerts" to board.count { it.triageColor == "RED" && it.status != "DISPOSITIONED" },
      "recordedAssessments" to assessments.count { it.status == "RECORDED" },
      "pendingOrders" to orders.count { it.status == "ORDERED" },
      "plannedDispositions" to dispositions.count { it.status == "PLANNED" },
      "crashCartAlerts" to crashCart.count { it.status == "LOW" || it.status == "EXPIRED" },
      "openMlc" to mlc.count { it.status != "CLOSED" },
      "emsPending" to ems.count { it.status == "RECEIVED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun publishRedAlert(entry: EdFlowBoardEntry) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "edflow.red_alert",
        occurredAt = Instant.now(),
        source = "edflow",
        entityType = "ed_board_entry",
        entityId = entry.id,
        hospitalId = entry.hospitalId,
        payload =
          mapOf(
            "entryId" to entry.id,
            "patientId" to entry.patientId,
            "patientName" to entry.patientName,
            "triageColor" to entry.triageColor,
            "cubicleOrBed" to entry.cubicleOrBed,
          ),
      ),
    )
  }

  private fun requireEntry(
    hospitalId: UUID,
    entryId: UUID,
  ) {
    boardRepository.findByIdAndHospitalId(entryId, hospitalId)
      ?: throw IllegalArgumentException("EDFLOW_BOARD_ENTRY_NOT_FOUND")
  }

  private fun requirePatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("EDFLOW_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "EDFLOW_PATIENT_NOT_FOUND" }
  }
}
