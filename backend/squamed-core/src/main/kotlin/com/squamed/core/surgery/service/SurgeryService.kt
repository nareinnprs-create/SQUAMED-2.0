package com.squamed.core.surgery.service

import com.squamed.core.billing.service.ChargeCaptureService
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.surgery.api.ChecklistCreateDto
import com.squamed.core.surgery.api.ConsumableRequestDto
import com.squamed.core.surgery.api.ConsumableView
import com.squamed.core.surgery.api.ImplantCreateDto
import com.squamed.core.surgery.api.ImplantView
import com.squamed.core.surgery.api.InstrumentCreateDto
import com.squamed.core.surgery.api.InstrumentStatusDto
import com.squamed.core.surgery.api.InstrumentView
import com.squamed.core.surgery.api.IntraOpCreateDto
import com.squamed.core.surgery.api.IntraOpView
import com.squamed.core.surgery.api.OtAllocationCreateDto
import com.squamed.core.surgery.api.OtAllocationView
import com.squamed.core.surgery.api.OtRoomCreateDto
import com.squamed.core.surgery.api.OtRoomView
import com.squamed.core.surgery.api.PostOpCreateDto
import com.squamed.core.surgery.api.PostOpView
import com.squamed.core.surgery.api.PreOpChecklistView
import com.squamed.core.surgery.api.SsiFlagDto
import com.squamed.core.surgery.api.SurgeryScheduleCreateDto
import com.squamed.core.surgery.api.SurgeryScheduleView
import com.squamed.core.surgery.api.SurgeryStatusDto
import com.squamed.core.surgery.api.SurgicalTeamCreateDto
import com.squamed.core.surgery.api.SurgicalTeamView
import com.squamed.core.surgery.api.WhoChecklistView
import com.squamed.core.surgery.domain.ImplantRecord
import com.squamed.core.surgery.domain.InstrumentTracking
import com.squamed.core.surgery.domain.IntraOpRecord
import com.squamed.core.surgery.domain.OtAllocation
import com.squamed.core.surgery.domain.OtRoom
import com.squamed.core.surgery.domain.PostOpRecord
import com.squamed.core.surgery.domain.PreOpChecklist
import com.squamed.core.surgery.domain.SurgerySchedule
import com.squamed.core.surgery.domain.SurgicalConsumable
import com.squamed.core.surgery.domain.SurgicalTeam
import com.squamed.core.surgery.repository.ImplantRecordRepository
import com.squamed.core.surgery.repository.InstrumentTrackingRepository
import com.squamed.core.surgery.repository.IntraOpRecordRepository
import com.squamed.core.surgery.repository.OtAllocationRepository
import com.squamed.core.surgery.repository.OtRoomRepository
import com.squamed.core.surgery.repository.PostOpRecordRepository
import com.squamed.core.surgery.repository.PreOpChecklistRepository
import com.squamed.core.surgery.repository.SurgeryScheduleRepository
import com.squamed.core.surgery.repository.SurgicalConsumableRepository
import com.squamed.core.surgery.repository.SurgicalTeamRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class SurgeryService(
  private val scheduleRepository: SurgeryScheduleRepository,
  private val otRoomRepository: OtRoomRepository,
  private val allocationRepository: OtAllocationRepository,
  private val teamRepository: SurgicalTeamRepository,
  private val instrumentRepository: InstrumentTrackingRepository,
  private val implantRepository: ImplantRecordRepository,
  private val checklistRepository: PreOpChecklistRepository,
  private val intraOpRepository: IntraOpRecordRepository,
  private val postOpRepository: PostOpRecordRepository,
  private val consumableRepository: SurgicalConsumableRepository,
  private val consentRepository: com.squamed.core.consent.repository.ConsentRepository,
  private val taskService: com.squamed.core.task.service.TaskService,
  private val eventPublisher: DomainEventPublisher,
  private val patientRecordRepository: com.squamed.core.patient.repository.PatientRecordRepository,
  private val handoffService: com.squamed.core.handoff.service.HandoffService,
  private val chargeCaptureService: ChargeCaptureService,
  private val admissionRepository: com.squamed.core.ipd.repository.AdmissionRepository,
  private val encounterRepository: com.squamed.core.encounter.repository.EncounterRepository,
) {
  private fun scheduleView(schedule: SurgerySchedule): SurgeryScheduleView {
    val patientName =
      schedule.patientId?.let { id ->
        patientRecordRepository
          .findById(id)
          .orElse(null)
          ?.let { listOfNotNull(it.firstName, it.lastName).joinToString(" ").trim().ifBlank { null } }
      }
    return SurgeryScheduleView.from(schedule, patientName)
  }

  @Transactional
  fun createOtRoom(
    dto: OtRoomCreateDto,
    actorId: UUID,
  ): OtRoomView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("SURGERY_HOSPITAL_REQUIRED")
    val name = dto.name ?: throw IllegalArgumentException("SURGERY_OT_ROOM_NAME_REQUIRED")
    val code = dto.code ?: throw IllegalArgumentException("SURGERY_OT_ROOM_CODE_REQUIRED")
    val room = otRoomRepository.save(OtRoom(hospitalId = hospitalId, name = name, code = code).also { it.createdBy = actorId })
    return OtRoomView.from(room)
  }

  @Transactional(readOnly = true)
  fun listOtRooms(hospitalId: UUID?): List<OtRoomView> {
    val rooms = if (hospitalId != null) otRoomRepository.findByHospitalId(hospitalId) else otRoomRepository.findAll()
    return rooms.map { OtRoomView.from(it) }
  }

  @Transactional
  fun createSchedule(
    dto: SurgeryScheduleCreateDto,
    actorId: UUID,
  ): SurgeryScheduleView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("SURGERY_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("SURGERY_PATIENT_REQUIRED")
    val procedureName = dto.procedureName ?: throw IllegalArgumentException("SURGERY_PROCEDURE_REQUIRED")
    val startAt = dto.scheduledStartAt ?: throw IllegalArgumentException("SURGERY_START_REQUIRED")
    val schedule =
      scheduleRepository.save(
        SurgerySchedule(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          bookingNumber = dto.bookingNumber,
          procedureName = procedureName,
          procedureCode = dto.procedureCode,
          specialty = dto.specialty,
          surgeonId = dto.surgeonId,
          consentId = dto.consentId,
          scheduledStartAt = startAt,
          scheduledEndAt = dto.scheduledEndAt,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    publishSurgeryEvent("surgery.scheduled", schedule, actorId)
    return scheduleView(schedule)
  }

  @Transactional(readOnly = true)
  fun listSchedules(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<SurgeryScheduleView> {
    val rows =
      when {
        status != null -> scheduleRepository.findByStatus(hospitalId, status)
        patientId != null -> scheduleRepository.findByPatientId(hospitalId, patientId)
        else -> scheduleRepository.findAllForHospital(hospitalId)
      }
    return rows.sortedBy { it.scheduledStartAt }.map { scheduleView(it) }
  }

  @Transactional(readOnly = true)
  fun getSchedule(
    id: UUID,
    hospitalId: UUID?,
  ): SurgeryScheduleView = scheduleView(findSchedule(id, hospitalId))

  @Transactional
  fun updateStatus(
    id: UUID,
    dto: SurgeryStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): SurgeryScheduleView {
    val schedule = findSchedule(id, hospitalId)
    val target = dto.status ?: throw IllegalArgumentException("SURGERY_STATUS_REQUIRED")
    if (target !in SCHEDULE_STATUSES) throw IllegalArgumentException("SURGERY_INVALID_STATUS")
    val now = Instant.now()
    when (target) {
      "started" -> {
        if (schedule.status !in setOf("scheduled", "confirmed", "checklist_done")) {
          throw IllegalArgumentException("SURGERY_CANNOT_START")
        }
        // 04.06: consent gate + WHO sign-in/time-out must be complete before the knife.
        val consentId = schedule.consentId ?: throw IllegalArgumentException("SURGERY_CONSENT_REQUIRED")
        val consent = consentRepository.findById(consentId).orElseThrow { IllegalArgumentException("SURGERY_CONSENT_REQUIRED") }
        if (consent.status != "granted") throw IllegalArgumentException("SURGERY_CONSENT_WITHDRAWN")
        requireWhoStage(id, setOf("SIGN_IN", "TIME_OUT"))
        schedule.actualStartAt = now
      }

      "completed" -> {
        if (schedule.status != "started") throw IllegalArgumentException("SURGERY_CANNOT_COMPLETE")
        // 04.06: WHO sign-out must be complete before the case closes.
        requireWhoStage(id, setOf("SIGN_OUT"))
        schedule.actualEndAt = now
        val allocation = allocationRepository.findBySurgeryScheduleId(id)
        if (allocation != null) {
          allocation.status = "completed"
          allocation.updatedBy = actorId
          allocationRepository.save(allocation)
        }
      }

      else -> {
        if (schedule.status == "completed" || schedule.status == "cancelled") throw IllegalArgumentException("SURGERY_STATUS_LOCKED")
      }
    }
    schedule.status = target
    schedule.updatedBy = actorId
    scheduleRepository.save(schedule)
    publishSurgeryEvent("surgery.${target.snakeToKebab()}", schedule, actorId)
    if (target == "completed") {
      captureProcedureCharge(schedule, actorId)
    }
    return scheduleView(schedule)
  }

  @Transactional
  fun attachConsent(
    id: UUID,
    dto: com.squamed.core.surgery.api.ConsentAttachDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): SurgeryScheduleView {
    val schedule = findSchedule(id, hospitalId)
    if (schedule.status == "completed" || schedule.status == "cancelled") throw IllegalArgumentException("SURGERY_STATUS_LOCKED")
    val consent = consentRepository.findById(dto.consentId).orElseThrow { IllegalArgumentException("SURGERY_CONSENT_REQUIRED") }
    if (consent.patientId != schedule.patientId) throw IllegalArgumentException("SURGERY_CONSENT_REQUIRED")
    if (consent.status != "granted" || consent.withdrawnAt != null) throw IllegalArgumentException("SURGERY_CONSENT_WITHDRAWN")
    if (consent.expiresAt != null && !consent.expiresAt!!.isAfter(Instant.now())) throw IllegalArgumentException("SURGERY_CONSENT_WITHDRAWN")
    schedule.consentId = consent.id
    schedule.updatedBy = actorId
    scheduleRepository.save(schedule)
    return scheduleView(schedule)
  }

  @Transactional
  fun allocateOt(
    id: UUID,
    dto: OtAllocationCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): OtAllocationView {
    val schedule = findSchedule(id, hospitalId)
    val otRoomId = dto.otRoomId ?: throw IllegalArgumentException("SURGERY_OT_ROOM_REQUIRED")
    val room = otRoomRepository.findById(otRoomId).orElseThrow { IllegalArgumentException("SURGERY_OT_ROOM_NOT_FOUND") }
    if (room.hospitalId != schedule.hospitalId) throw IllegalArgumentException("SURGERY_OT_ROOM_NOT_FOUND")
    val start = dto.startTime ?: throw IllegalArgumentException("SURGERY_ALLOCATION_START_REQUIRED")
    val end = dto.endTime
    if (end != null && !end.isAfter(start)) throw IllegalArgumentException("SURGERY_ALLOCATION_TIME_INVALID")
    val conflict =
      allocationRepository.findAllByOtRoomId(otRoomId).any { other ->
        val otherEnd = other.endTime
        other.surgeryScheduleId != id &&
          other.status !in setOf("completed", "cancelled") &&
          (end == null || otherEnd == null || (other.startTime < end && otherEnd > start))
      }
    if (conflict) throw IllegalArgumentException("SURGERY_OT_CONFLICT")
    val existing = allocationRepository.findBySurgeryScheduleId(id)
    if (existing != null) {
      existing.otRoomId = otRoomId
      existing.startTime = start
      existing.endTime = end
      existing.updatedBy = actorId
      return OtAllocationView.from(allocationRepository.save(existing))
    }
    val allocation =
      allocationRepository.save(
        OtAllocation(
          hospitalId = schedule.hospitalId,
          otRoomId = otRoomId,
          surgeryScheduleId = id,
          startTime = start,
          endTime = end,
        ).also { it.createdBy = actorId },
      )
    return OtAllocationView.from(allocation)
  }

  @Transactional(readOnly = true)
  fun getAllocation(
    id: UUID,
    hospitalId: UUID?,
  ): OtAllocationView? {
    findSchedule(id, hospitalId)
    return allocationRepository.findBySurgeryScheduleId(id)?.let { OtAllocationView.from(it) }
  }

  @Transactional
  fun addTeamMember(
    id: UUID,
    dto: SurgicalTeamCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): SurgicalTeamView {
    val schedule = findSchedule(id, hospitalId)
    val staffName = dto.staffName ?: throw IllegalArgumentException("SURGERY_TEAM_NAME_REQUIRED")
    val role = dto.role ?: throw IllegalArgumentException("SURGERY_TEAM_ROLE_REQUIRED")
    if (role !in TEAM_ROLES) throw IllegalArgumentException("SURGERY_TEAM_INVALID_ROLE")
    val member =
      teamRepository.save(
        SurgicalTeam(
          hospitalId = schedule.hospitalId,
          surgeryScheduleId = id,
          staffName = staffName,
          role = role,
        ).also { it.createdBy = actorId },
      )
    return SurgicalTeamView.from(member)
  }

  @Transactional(readOnly = true)
  fun listTeam(
    id: UUID,
    hospitalId: UUID?,
  ): List<SurgicalTeamView> {
    findSchedule(id, hospitalId)
    return teamRepository.findBySurgeryScheduleId(id).map { SurgicalTeamView.from(it) }
  }

  @Transactional
  fun addInstrument(
    id: UUID,
    dto: InstrumentCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): InstrumentView {
    val schedule = findSchedule(id, hospitalId)
    val name = dto.instrumentName ?: throw IllegalArgumentException("SURGERY_INSTRUMENT_NAME_REQUIRED")
    return InstrumentView.from(
      instrumentRepository.save(
        InstrumentTracking(
          hospitalId = schedule.hospitalId,
          surgeryScheduleId = id,
          instrumentName = name,
          setName = dto.setName,
        ).also { it.createdBy = actorId },
      ),
    )
  }

  @Transactional
  fun updateInstrumentStatus(
    scheduleId: UUID,
    instrumentId: UUID,
    dto: InstrumentStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): InstrumentView {
    findSchedule(scheduleId, hospitalId)
    val instrument = findInstrument(instrumentId)
    if (instrument.surgeryScheduleId != scheduleId) throw IllegalArgumentException("SURGERY_INSTRUMENT_NOT_FOUND")
    // 00.04 tenant sweep: instrumentId is not schedule-scoped, so check the row itself
    requireSameHospital(hospitalId, instrument.hospitalId)
    val status = dto.status ?: throw IllegalArgumentException("SURGERY_INSTRUMENT_STATUS_REQUIRED")
    if (status !in INSTRUMENT_STATUSES) throw IllegalArgumentException("SURGERY_INSTRUMENT_INVALID_STATUS")
    instrument.status = status
    instrument.countedBy = if (status == "returned") actorId else null
    instrument.updatedBy = actorId
    return InstrumentView.from(instrumentRepository.save(instrument))
  }

  @Transactional(readOnly = true)
  fun listInstruments(
    scheduleId: UUID,
    hospitalId: UUID?,
  ): List<InstrumentView> {
    findSchedule(scheduleId, hospitalId)
    return instrumentRepository.findBySurgeryScheduleId(scheduleId).map { InstrumentView.from(it) }
  }

  @Transactional
  fun addImplant(
    id: UUID,
    dto: ImplantCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ImplantView {
    val schedule = findSchedule(id, hospitalId)
    val name = dto.implantName ?: throw IllegalArgumentException("SURGERY_IMPLANT_NAME_REQUIRED")
    val implant =
      implantRepository.save(
        ImplantRecord(
          hospitalId = schedule.hospitalId,
          surgeryScheduleId = id,
          implantName = name,
          catalogNumber = dto.catalogNumber,
          lotNumber = dto.lotNumber,
          expiryDate = dto.expiryDate,
          quantity = dto.quantity ?: 1,
          implantedBy = actorId,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return ImplantView.from(implant)
  }

  @Transactional(readOnly = true)
  fun listImplants(
    scheduleId: UUID,
    hospitalId: UUID?,
  ): List<ImplantView> {
    findSchedule(scheduleId, hospitalId)
    return implantRepository.findBySurgeryScheduleId(scheduleId).map { ImplantView.from(it) }
  }

  @Transactional
  fun addChecklistItem(
    id: UUID,
    dto: ChecklistCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): PreOpChecklistView {
    val schedule = findSchedule(id, hospitalId)
    val item = dto.checklistItem ?: throw IllegalArgumentException("SURGERY_CHECKLIST_ITEM_REQUIRED")
    val stage =
      dto.stage
        ?.trim()
        ?.uppercase()
        ?.takeIf { it in WHO_ITEMS.keys }
    return PreOpChecklistView.from(
      checklistRepository.save(
        PreOpChecklist(
          hospitalId = schedule.hospitalId,
          surgeryScheduleId = id,
          checklistItem = item,
          category = dto.category ?: stage?.let { "who" },
          stage = stage,
        ).also { it.createdBy = actorId },
      ),
    )
  }

  @Transactional
  fun checkChecklistItem(
    scheduleId: UUID,
    itemId: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): PreOpChecklistView {
    findSchedule(scheduleId, hospitalId)
    val item =
      checklistRepository
        .findById(itemId)
        .orElseThrow { IllegalArgumentException("SURGERY_CHECKLIST_ITEM_NOT_FOUND") }
    // 00.04 tenant sweep: itemId is not schedule-scoped, so check the row itself
    requireSameHospital(hospitalId, item.hospitalId)
    item.checked = true
    item.checkedBy = actorId
    item.checkedAt = Instant.now()
    item.updatedBy = actorId
    return PreOpChecklistView.from(checklistRepository.save(item))
  }

  @Transactional(readOnly = true)
  fun listChecklist(
    scheduleId: UUID,
    hospitalId: UUID?,
  ): List<PreOpChecklistView> {
    findSchedule(scheduleId, hospitalId)
    return checklistRepository.findBySurgeryScheduleId(scheduleId).map { PreOpChecklistView.from(it) }
  }

  @Transactional
  fun recordIntraOp(
    id: UUID,
    dto: IntraOpCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): IntraOpView {
    val schedule = findSchedule(id, hospitalId)
    val eventName = dto.eventName ?: throw IllegalArgumentException("SURGERY_INTRAOP_EVENT_REQUIRED")
    return IntraOpView.from(
      intraOpRepository.save(
        IntraOpRecord(
          hospitalId = schedule.hospitalId,
          surgeryScheduleId = id,
          eventName = eventName,
          notes = dto.notes,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      ),
    )
  }

  @Transactional(readOnly = true)
  fun listIntraOp(
    scheduleId: UUID,
    hospitalId: UUID?,
  ): List<IntraOpView> {
    findSchedule(scheduleId, hospitalId)
    return intraOpRepository.findBySurgeryScheduleId(scheduleId).map { IntraOpView.from(it) }
  }

  @Transactional
  fun recordPostOp(
    id: UUID,
    dto: PostOpCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): PostOpView {
    val schedule = findSchedule(id, hospitalId)
    val destination = dto.destination ?: throw IllegalArgumentException("SURGERY_POSTOP_DESTINATION_REQUIRED")
    if (destination !in POSTOP_DESTINATIONS) throw IllegalArgumentException("SURGERY_POSTOP_INVALID_DESTINATION")
    val saved =
      postOpRepository.save(
        PostOpRecord(
          hospitalId = schedule.hospitalId,
          surgeryScheduleId = id,
          patientCondition = dto.patientCondition,
          destination = destination,
          painScore = dto.painScore,
          drainOutputMl = dto.drainOutputMl,
          complications = dto.complications,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    // Post-op ICU/ward destinations hand off from OT to the receiving unit.
    if (destination in setOf("icu", "ward")) {
      val targetDepartment = if (destination == "icu") "ICU" else "WARD"
      handoffService.create(
        com.squamed.core.handoff.api.HandoffCreateDto(
          patientId = schedule.patientId,
          encounterId = null,
          sourceDepartment = "OT",
          targetDepartment = targetDepartment,
          sourceType = "OT",
          targetType = targetDepartment,
          title = "Post-op handoff",
          summary = dto.patientCondition,
          priority = if (targetDepartment == "ICU") "URGENT" else "ROUTINE",
          payload =
            mapOf(
              "surgeryId" to id,
              "admissionId" to schedule.admissionId,
              "patientId" to schedule.patientId,
              "destination" to destination,
              "dedupeKey" to "post-op:$id:$destination",
            ),
        ),
        schedule.hospitalId,
        actorId,
      )
    }
    return PostOpView.from(saved)
  }

  @Transactional(readOnly = true)
  fun getPostOp(
    scheduleId: UUID,
    hospitalId: UUID?,
  ): PostOpView {
    findSchedule(scheduleId, hospitalId)
    val record =
      postOpRepository.findFirstBySurgeryScheduleIdOrderByRecordedAtDesc(scheduleId)
        ?: throw IllegalArgumentException("SURGERY_POSTOP_NOT_FOUND")
    return PostOpView.from(record)
  }

  private fun findSchedule(
    id: UUID,
    hospitalId: UUID?,
  ): SurgerySchedule {
    val schedule = scheduleRepository.findById(id).orElseThrow { IllegalArgumentException("SURGERY_SCHEDULE_NOT_FOUND") }
    requireSameHospital(hospitalId, schedule.hospitalId) // 00.04 tenant sweep
    return schedule
  }

  private fun findInstrument(id: UUID): InstrumentTracking =
    instrumentRepository.findById(id).orElseThrow { IllegalArgumentException("SURGERY_INSTRUMENT_NOT_FOUND") }

  private fun publishSurgeryEvent(
    eventType: String,
    schedule: SurgerySchedule,
    actorId: UUID,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "surgery-service",
        entityType = "surgery_schedule",
        entityId = schedule.id,
        hospitalId = schedule.hospitalId,
        payload = mapOf("patientId" to schedule.patientId, "status" to schedule.status, "actorId" to actorId),
      ),
    )
  }

  private fun String.snakeToKebab(): String = this.replace("_", "-")

  private fun resolveChargeContext(schedule: SurgerySchedule): SurgeryChargeContext {
    val admission = schedule.admissionId?.let { admissionRepository.findById(it).orElse(null) }
    val encounter =
      admission?.encounterId?.let { encounterRepository.findById(it).orElse(null) }
        ?: encounterRepository
          .findByPatientId(schedule.patientId)
          .filter { it.hospitalId == null || it.hospitalId == schedule.hospitalId }
          .maxByOrNull { it.startedAt ?: Instant.EPOCH }
    return SurgeryChargeContextResolver.resolve(
      schedulePatientId = schedule.patientId,
      scheduleAdmissionId = schedule.admissionId,
      admission = admission,
      encounter = encounter,
    )
  }

  private fun captureProcedureCharge(
    schedule: SurgerySchedule,
    actorId: UUID,
  ) {
    val scheduleId = schedule.id ?: return
    val code = schedule.procedureCode ?: schedule.procedureName
    val context = resolveChargeContext(schedule)
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "billing.chargeable_performed",
        occurredAt = Instant.now(),
        source = "surgery-service",
        entityType = "surgery-schedule",
        entityId = scheduleId,
        hospitalId = schedule.hospitalId,
        payload =
          mapOf(
            "orderNumber" to (schedule.bookingNumber ?: scheduleId.toString()),
            "patientId" to context.patientId.toString(),
            "postedBy" to actorId.toString(),
            "admissionId" to context.admissionId?.toString(),
            "encounterId" to context.encounterId?.toString(),
            "visitId" to context.visitId?.toString(),
            "chargeCategory" to "PROCEDURE",
            "tests" to listOf(mapOf("testCode" to code, "testName" to schedule.procedureName, "quantity" to 1)),
          ),
        recipientIds = emptyList(),
      ),
    )
    chargeCaptureService.captureForEntity(
      hospitalId = schedule.hospitalId,
      patientId = context.patientId,
      visitId = context.visitId,
      encounterId = context.encounterId,
      admissionId = context.admissionId,
      category = "PROCEDURE",
      code = code,
      name = schedule.procedureName,
      quantity = 1,
      referenceType = "surgery-schedule",
      referenceId = scheduleId,
      postedBy = actorId,
    )
  }

  // -- 04.06 WHO staged checklist, consumables -> charge events, SSI flag --

  private fun requireWhoStage(
    scheduleId: UUID,
    stages: Set<String>,
  ) {
    val items = checklistRepository.findBySurgeryScheduleIdOrderByCreatedAtAsc(scheduleId).filter { it.stage in stages }
    if (items.isEmpty() || items.any { !it.checked }) throw IllegalArgumentException("SURGERY_WHO_INCOMPLETE")
  }

  @Transactional
  fun seedWhoChecklist(
    scheduleId: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): WhoChecklistView {
    val schedule = findSchedule(scheduleId, hospitalId)
    val existing = checklistRepository.findBySurgeryScheduleIdOrderByCreatedAtAsc(scheduleId)
    if (existing.none { it.stage != null }) {
      WHO_ITEMS.forEach { (stage, items) ->
        items.forEach { item ->
          checklistRepository.save(
            PreOpChecklist(
              hospitalId = schedule.hospitalId,
              surgeryScheduleId = scheduleId,
              checklistItem = item,
              category = "who",
              stage = stage,
            ).also { it.createdBy = actorId },
          )
        }
      }
    }
    val rows = checklistRepository.findBySurgeryScheduleIdOrderByCreatedAtAsc(scheduleId)
    return whoView(scheduleId, rows)
  }

  @Transactional(readOnly = true)
  fun getWhoChecklist(
    scheduleId: UUID,
    hospitalId: UUID?,
  ): WhoChecklistView {
    findSchedule(scheduleId, hospitalId)
    return whoView(scheduleId, checklistRepository.findBySurgeryScheduleIdOrderByCreatedAtAsc(scheduleId))
  }

  // The staged view groups on stage, falling back to category so items added before stage existed still show.
  private fun whoView(
    scheduleId: UUID,
    rows: List<PreOpChecklist>,
  ): WhoChecklistView {
    fun stageOf(row: PreOpChecklist): String? {
      val raw = row.stage?.takeIf { it.isNotBlank() } ?: row.category ?: return null
      return raw.trim().uppercase().takeIf { it in WHO_ITEMS.keys }
    }
    return WhoChecklistView(
      scheduleId = scheduleId,
      signIn = rows.filter { stageOf(it) == "SIGN_IN" }.map { PreOpChecklistView.from(it) },
      timeOut = rows.filter { stageOf(it) == "TIME_OUT" }.map { PreOpChecklistView.from(it) },
      signOut = rows.filter { stageOf(it) == "SIGN_OUT" }.map { PreOpChecklistView.from(it) },
    )
  }

  @Transactional
  fun addConsumable(
    scheduleId: UUID,
    dto: ConsumableRequestDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ConsumableView {
    val schedule = findSchedule(scheduleId, hospitalId)
    if (dto.name.isBlank()) throw IllegalArgumentException("SURGERY_CONSUMABLE_NAME_REQUIRED")
    if (dto.quantity <= 0) throw IllegalArgumentException("SURGERY_CONSUMABLE_QUANTITY_INVALID")
    val eventId = UUID.randomUUID()
    val saved =
      consumableRepository.save(
        SurgicalConsumable(
          hospitalId = schedule.hospitalId,
          surgeryScheduleId = scheduleId,
          name = dto.name.trim(),
          quantity = dto.quantity,
          unitPriceInr = dto.unitPriceInr,
          chargeEventId = eventId,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    // 04.06: consumables feed the chunk-3 charge ledger as performed billable events. Each
    // consumable is its own charge reference so multiple consumables on one schedule do not collide.
    val consumableId = saved.id ?: throw IllegalStateException("SURGERY_CONSUMABLE_ID_MISSING")
    val code = schedule.procedureCode ?: dto.name.trim()
    val context = resolveChargeContext(schedule)
    eventPublisher.publish(
      DomainEvent(
        eventId = eventId,
        eventType = "billing.chargeable_performed",
        occurredAt = Instant.now(),
        source = "surgery-service",
        entityType = "surgical-consumable",
        entityId = consumableId,
        hospitalId = schedule.hospitalId,
        payload =
          mapOf(
            "orderNumber" to (schedule.bookingNumber ?: scheduleId.toString()),
            "patientId" to context.patientId.toString(),
            "postedBy" to actorId.toString(),
            "admissionId" to context.admissionId?.toString(),
            "encounterId" to context.encounterId?.toString(),
            "visitId" to context.visitId?.toString(),
            "chargeCategory" to "PROCEDURE",
            "tests" to listOf(mapOf("testCode" to code, "testName" to dto.name.trim(), "quantity" to dto.quantity)),
          ),
        recipientIds = emptyList(),
      ),
    )
    chargeCaptureService.captureForEntity(
      hospitalId = schedule.hospitalId,
      patientId = context.patientId,
      visitId = context.visitId,
      encounterId = context.encounterId,
      admissionId = context.admissionId,
      category = "PROCEDURE",
      code = code,
      name = dto.name.trim(),
      quantity = dto.quantity,
      referenceType = "surgical-consumable",
      referenceId = consumableId,
      unitPriceOverride = dto.unitPriceInr,
      postedBy = actorId,
    )
    return ConsumableView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listConsumables(
    scheduleId: UUID,
    hospitalId: UUID?,
  ): List<ConsumableView> {
    findSchedule(scheduleId, hospitalId)
    return consumableRepository.findBySurgeryScheduleIdOrderByRecordedAtDesc(scheduleId).map { ConsumableView.from(it) }
  }

  // 04.06 SSI follow-up flag -> IPC hand-off (task).
  @Transactional
  fun flagSsi(
    scheduleId: UUID,
    dto: SsiFlagDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): Map<String, Any?> {
    val schedule = findSchedule(scheduleId, hospitalId)
    if (dto.note.isBlank()) throw IllegalArgumentException("SURGERY_SSI_NOTE_REQUIRED")
    val task =
      taskService.createTask(
        com.squamed.core.task.api.TaskCreateDto(
          hospitalId = schedule.hospitalId,
          title = "SSI follow-up: ${schedule.procedureName}",
          description = dto.note.trim(),
          priority = "high",
          relatedType = "SSI",
          relatedId = scheduleId,
        ),
        actorId,
      )
    return mapOf("scheduleId" to scheduleId, "taskId" to task.id, "status" to "flagged")
  }

  companion object {
    val SCHEDULE_STATUSES = setOf("scheduled", "confirmed", "checklist_done", "started", "completed", "cancelled")

    // 04.06 WHO Surgical Safety Checklist (three stages).
    val WHO_ITEMS =
      linkedMapOf(
        "SIGN_IN" to
          listOf(
            "Patient identity confirmed",
            "Site marked / not applicable",
            "Consent signed",
            "Allergies checked",
            "Airway / aspiration risk assessed",
          ),
        "TIME_OUT" to
          listOf(
            "Team introduced by name and role",
            "Procedure and site confirmed by the team",
            "Antibiotic prophylaxis given within 60 min",
            "Imaging displayed",
          ),
        "SIGN_OUT" to
          listOf(
            "Instrument and sponge counts correct",
            "Specimen labelled with patient name",
            "Equipment problems recorded",
            "Recovery plan agreed",
          ),
      )
    val TEAM_ROLES = setOf("surgeon", "assistant", "anaesthetist", "nurse", "scout", "technician", "perfusionist")
    val INSTRUMENT_STATUSES = setOf("booked", "checked_in", "sterilized", "in_use", "returned", "decontaminated")
    val POSTOP_DESTINATIONS = setOf("ward", "icu", "observation", "recovery", "stepdown")
  }
}
