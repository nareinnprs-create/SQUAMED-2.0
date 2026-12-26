package com.squamed.core.otdepthops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.otdepthops.api.OtDepthAnesthesiaDto
import com.squamed.core.otdepthops.api.OtDepthAnesthesiaRequest
import com.squamed.core.otdepthops.api.OtDepthAnesthesiaStatusRequest
import com.squamed.core.otdepthops.api.OtDepthChecklistDto
import com.squamed.core.otdepthops.api.OtDepthChecklistRequest
import com.squamed.core.otdepthops.api.OtDepthChecklistStatusRequest
import com.squamed.core.otdepthops.api.OtDepthCssdDto
import com.squamed.core.otdepthops.api.OtDepthCssdRequest
import com.squamed.core.otdepthops.api.OtDepthCssdStatusRequest
import com.squamed.core.otdepthops.api.OtDepthImplantDto
import com.squamed.core.otdepthops.api.OtDepthImplantRequest
import com.squamed.core.otdepthops.api.OtDepthPacDto
import com.squamed.core.otdepthops.api.OtDepthPacRequest
import com.squamed.core.otdepthops.api.OtDepthPacStatusRequest
import com.squamed.core.otdepthops.api.OtDepthPacuDto
import com.squamed.core.otdepthops.api.OtDepthPacuRequest
import com.squamed.core.otdepthops.api.OtDepthPacuStatusRequest
import com.squamed.core.otdepthops.api.OtDepthScheduleDto
import com.squamed.core.otdepthops.api.OtDepthScheduleRequest
import com.squamed.core.otdepthops.api.OtDepthStatusRequest
import com.squamed.core.otdepthops.domain.OtDepthAnesthesiaRecord
import com.squamed.core.otdepthops.domain.OtDepthCssdInstrumentCycle
import com.squamed.core.otdepthops.domain.OtDepthImplantTrace
import com.squamed.core.otdepthops.domain.OtDepthPacAssessment
import com.squamed.core.otdepthops.domain.OtDepthPacuRecord
import com.squamed.core.otdepthops.domain.OtDepthSchedule
import com.squamed.core.otdepthops.domain.OtDepthWhoChecklist
import com.squamed.core.otdepthops.repository.OtDepthAnesthesiaRecordRepository
import com.squamed.core.otdepthops.repository.OtDepthCssdInstrumentCycleRepository
import com.squamed.core.otdepthops.repository.OtDepthImplantTraceRepository
import com.squamed.core.otdepthops.repository.OtDepthPacAssessmentRepository
import com.squamed.core.otdepthops.repository.OtDepthPacuRecordRepository
import com.squamed.core.otdepthops.repository.OtDepthScheduleRepository
import com.squamed.core.otdepthops.repository.OtDepthWhoChecklistRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class OtDepthService(
  private val scheduleRepository: OtDepthScheduleRepository,
  private val pacRepository: OtDepthPacAssessmentRepository,
  private val checklistRepository: OtDepthWhoChecklistRepository,
  private val anesthesiaRepository: OtDepthAnesthesiaRecordRepository,
  private val pacuRepository: OtDepthPacuRecordRepository,
  private val implantRepository: OtDepthImplantTraceRepository,
  private val cssdRepository: OtDepthCssdInstrumentCycleRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val SCHEDULE_STATUSES = setOf("SCHEDULED", "IN_PROGRESS", "COMPLETED", "CANCELLED")
    val PAC_STATUSES = setOf("PENDING", "APPROVED", "ON_HOLD")
    val CHECKLIST_STATUSES = setOf("IN_PROGRESS", "COMPLETED", "SIGNED")
    val ANESTHESIA_STATUSES = setOf("IN_PROGRESS", "COMPLETED")
    val PACU_STATUSES = setOf("IN_PACU", "DISCHARGED", "TRANSFERRED")
    val IMPLANT_STATUSES = setOf("IMPLANTED", "EXPLANTED", "RETURNED")
    val CSSD_STATUSES = setOf("IN_CSSD", "STERILISED", "ISSUED", "QUARANTINED")
  }

  // --- OT Schedule ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun schedules(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OtDepthScheduleDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SCHEDULE_STATUSES) { "OTDEPTH_SCHEDULE_STATUS_INVALID" }
    return scheduleRepository
      .findByHospitalIdOrderByScheduledStartDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OtDepthScheduleDto.from(it) }
  }

  @Transactional
  fun createSchedule(
    hospitalId: UUID,
    req: OtDepthScheduleRequest,
  ): OtDepthScheduleDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("OTDEPTH_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val theatre = req.theatre?.trim().orEmpty()
    require(theatre.isNotEmpty() && theatre.length <= 80) { "OTDEPTH_SCHEDULE_THEATRE_INVALID" }
    val procedureName = req.procedureName?.trim().orEmpty()
    require(procedureName.isNotEmpty() && procedureName.length <= 200) { "OTDEPTH_SCHEDULE_PROCEDURE_INVALID" }
    val start = req.scheduledStart ?: throw IllegalArgumentException("OTDEPTH_SCHEDULE_START_REQUIRED")
    val end = req.scheduledEnd ?: throw IllegalArgumentException("OTDEPTH_SCHEDULE_END_REQUIRED")
    require(end.isAfter(start)) { "OTDEPTH_SCHEDULE_WINDOW_INVALID" }
    val saved =
      scheduleRepository.save(
        OtDepthSchedule(
          hospitalId = hospitalId,
          patientId = patientId,
          theatre = theatre,
          procedureName = procedureName,
          surgeonName =
            req.surgeonName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          anaesthetistName =
            req.anaesthetistName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          scheduledStart = start,
          scheduledEnd = end,
          status = "SCHEDULED",
        ),
      )
    publish(
      eventType = "otdepthops.schedule_created",
      entityType = "ot_schedule",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "scheduleId" to saved.id,
          "patientId" to saved.patientId,
          "theatre" to saved.theatre,
          "procedureName" to saved.procedureName,
          "scheduledStart" to saved.scheduledStart,
          "status" to saved.status,
        ),
    )
    return OtDepthScheduleDto.from(saved)
  }

  @Transactional
  fun updateScheduleStatus(
    id: UUID,
    hospitalId: UUID,
    req: OtDepthStatusRequest,
  ): OtDepthScheduleDto {
    val status = normalize(req.status)
    require(status in SCHEDULE_STATUSES) { "OTDEPTH_SCHEDULE_STATUS_INVALID" }
    val row =
      scheduleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OTDEPTH_SCHEDULE_NOT_FOUND")
    row.status = status
    return OtDepthScheduleDto.from(scheduleRepository.save(row))
  }

  // --- PAC assessment ------------------------------------------------------
  @Transactional(readOnly = true)
  fun pacAssessments(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OtDepthPacDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PAC_STATUSES) { "OTDEPTH_PAC_STATUS_INVALID" }
    return pacRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OtDepthPacDto.from(it) }
  }

  @Transactional
  fun createPac(
    hospitalId: UUID,
    req: OtDepthPacRequest,
  ): OtDepthPacDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("OTDEPTH_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val saved =
      pacRepository.save(
        OtDepthPacAssessment(
          hospitalId = hospitalId,
          patientId = patientId,
          asaGrade =
            req.asaGrade
              ?.trim()
              ?.take(20)
              ?.ifEmpty { null },
          airwayAssessment = req.airwayAssessment?.trim()?.ifEmpty { null },
          anaesthesiaPlan = req.anaesthesiaPlan?.trim()?.ifEmpty { null },
          risks = req.risks?.trim()?.ifEmpty { null },
          status = "PENDING",
        ),
      )
    return OtDepthPacDto.from(saved)
  }

  @Transactional
  fun updatePacStatus(
    id: UUID,
    hospitalId: UUID,
    req: OtDepthPacStatusRequest,
  ): OtDepthPacDto {
    val status = normalize(req.status)
    require(status in PAC_STATUSES) { "OTDEPTH_PAC_STATUS_INVALID" }
    val row =
      pacRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OTDEPTH_PAC_NOT_FOUND")
    row.status = status
    if (status == "APPROVED") {
      row.assessedAt = Instant.now()
      req.assessedBy?.let { row.assessedBy = it }
    }
    return OtDepthPacDto.from(pacRepository.save(row))
  }

  // --- WHO checklist -------------------------------------------------------
  @Transactional(readOnly = true)
  fun checklists(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OtDepthChecklistDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CHECKLIST_STATUSES) { "OTDEPTH_CHECKLIST_STATUS_INVALID" }
    return checklistRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OtDepthChecklistDto.from(it) }
  }

  @Transactional
  fun createChecklist(
    hospitalId: UUID,
    req: OtDepthChecklistRequest,
  ): OtDepthChecklistDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("OTDEPTH_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val scheduleId = req.otScheduleId
    if (scheduleId != null) findSchedule(hospitalId, scheduleId)
    val saved =
      checklistRepository.save(
        OtDepthWhoChecklist(
          hospitalId = hospitalId,
          patientId = patientId,
          otScheduleId = scheduleId,
          signIn = req.signIn == true,
          timeOut = req.timeOut == true,
          signOut = req.signOut == true,
          teamMembers = req.teamMembers?.trim()?.ifEmpty { null },
          notes = req.notes?.trim()?.ifEmpty { null },
          status = "IN_PROGRESS",
        ),
      )
    return OtDepthChecklistDto.from(saved)
  }

  @Transactional
  fun updateChecklistStatus(
    id: UUID,
    hospitalId: UUID,
    req: OtDepthChecklistStatusRequest,
  ): OtDepthChecklistDto {
    val status = normalize(req.status)
    require(status in CHECKLIST_STATUSES) { "OTDEPTH_CHECKLIST_STATUS_INVALID" }
    val row =
      checklistRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OTDEPTH_CHECKLIST_NOT_FOUND")
    req.signIn?.let { row.signIn = it }
    req.timeOut?.let { row.timeOut = it }
    req.signOut?.let { row.signOut = it }
    req.teamMembers?.let { row.teamMembers = it.trim().ifEmpty { null } }
    req.notes?.let { row.notes = it.trim().ifEmpty { null } }
    if (status == "SIGNED") {
      require(row.signIn && row.timeOut && row.signOut) { "OTDEPTH_CHECKLIST_INCOMPLETE" }
      row.completedAt = Instant.now()
    } else if (status == "COMPLETED") {
      row.completedAt = Instant.now()
    }
    val wasSigned = row.status == "SIGNED"
    row.status = status
    val saved = checklistRepository.save(row)
    if (status == "SIGNED" && !wasSigned) {
      publish(
        eventType = "otdepthops.checklist_signed",
        entityType = "who_checklist",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "checklistId" to saved.id,
            "patientId" to saved.patientId,
            "otScheduleId" to saved.otScheduleId,
            "signIn" to saved.signIn,
            "timeOut" to saved.timeOut,
            "signOut" to saved.signOut,
            "status" to saved.status,
          ),
      )
    }
    return OtDepthChecklistDto.from(saved)
  }

  // --- Anesthesia record ---------------------------------------------------
  @Transactional(readOnly = true)
  fun anesthesiaRecords(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OtDepthAnesthesiaDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ANESTHESIA_STATUSES) { "OTDEPTH_ANESTHESIA_STATUS_INVALID" }
    return anesthesiaRepository
      .findByHospitalIdOrderByStartedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OtDepthAnesthesiaDto.from(it) }
  }

  @Transactional
  fun createAnesthesia(
    hospitalId: UUID,
    req: OtDepthAnesthesiaRequest,
  ): OtDepthAnesthesiaDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("OTDEPTH_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val scheduleId = req.otScheduleId
    if (scheduleId != null) findSchedule(hospitalId, scheduleId)
    val type = req.anaesthesiaType?.trim().orEmpty()
    require(type.isNotEmpty() && type.length <= 80) { "OTDEPTH_ANESTHESIA_TYPE_INVALID" }
    val saved =
      anesthesiaRepository.save(
        OtDepthAnesthesiaRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          otScheduleId = scheduleId,
          anaesthesiaType = type,
          agents = req.agents?.trim()?.ifEmpty { null },
          airwayDevice =
            req.airwayDevice
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          monitoring = req.monitoring?.trim()?.ifEmpty { null },
          complications = req.complications?.trim()?.ifEmpty { null },
          status = "IN_PROGRESS",
          startedAt = req.startedAt ?: Instant.now(),
        ),
      )
    return OtDepthAnesthesiaDto.from(saved)
  }

  @Transactional
  fun updateAnesthesiaStatus(
    id: UUID,
    hospitalId: UUID,
    req: OtDepthAnesthesiaStatusRequest,
  ): OtDepthAnesthesiaDto {
    val status = normalize(req.status)
    require(status in ANESTHESIA_STATUSES) { "OTDEPTH_ANESTHESIA_STATUS_INVALID" }
    val row =
      anesthesiaRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OTDEPTH_ANESTHESIA_NOT_FOUND")
    row.status = status
    req.complications?.let { row.complications = it.trim().ifEmpty { null } }
    if (status == "COMPLETED") {
      row.endedAt = req.endedAt ?: Instant.now()
    } else {
      req.endedAt?.let { row.endedAt = it }
    }
    return OtDepthAnesthesiaDto.from(anesthesiaRepository.save(row))
  }

  // --- PACU record ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun pacuRecords(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OtDepthPacuDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PACU_STATUSES) { "OTDEPTH_PACU_STATUS_INVALID" }
    return pacuRepository
      .findByHospitalIdOrderByAdmittedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OtDepthPacuDto.from(it) }
  }

  @Transactional
  fun createPacu(
    hospitalId: UUID,
    req: OtDepthPacuRequest,
  ): OtDepthPacuDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("OTDEPTH_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val scheduleId = req.otScheduleId
    if (scheduleId != null) findSchedule(hospitalId, scheduleId)
    req.aldreteScore?.let { require(it in 0..10) { "OTDEPTH_PACU_ALDRETE_INVALID" } }
    req.painScore?.let { require(it in 0..10) { "OTDEPTH_PACU_PAIN_INVALID" } }
    val saved =
      pacuRepository.save(
        OtDepthPacuRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          otScheduleId = scheduleId,
          aldreteScore = req.aldreteScore,
          painScore = req.painScore,
          nausea = req.nausea == true,
          dischargeCriteriaMet = req.dischargeCriteriaMet == true,
          status = "IN_PACU",
          admittedAt = req.admittedAt ?: Instant.now(),
        ),
      )
    return OtDepthPacuDto.from(saved)
  }

  @Transactional
  fun updatePacuStatus(
    id: UUID,
    hospitalId: UUID,
    req: OtDepthPacuStatusRequest,
  ): OtDepthPacuDto {
    val status = normalize(req.status)
    require(status in PACU_STATUSES) { "OTDEPTH_PACU_STATUS_INVALID" }
    val row =
      pacuRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OTDEPTH_PACU_NOT_FOUND")
    req.aldreteScore?.let {
      require(it in 0..10) { "OTDEPTH_PACU_ALDRETE_INVALID" }
      row.aldreteScore = it
    }
    req.painScore?.let {
      require(it in 0..10) { "OTDEPTH_PACU_PAIN_INVALID" }
      row.painScore = it
    }
    req.nausea?.let { row.nausea = it }
    req.dischargeCriteriaMet?.let { row.dischargeCriteriaMet = it }
    row.status = status
    if (status == "DISCHARGED" || status == "TRANSFERRED") {
      row.dischargedAt = req.dischargedAt ?: Instant.now()
    } else {
      req.dischargedAt?.let { row.dischargedAt = it }
    }
    return OtDepthPacuDto.from(pacuRepository.save(row))
  }

  // --- Implant traceability ------------------------------------------------
  @Transactional(readOnly = true)
  fun implants(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<OtDepthImplantDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in IMPLANT_STATUSES) { "OTDEPTH_IMPLANT_STATUS_INVALID" }
    return implantRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { OtDepthImplantDto.from(it) }
  }

  @Transactional
  fun createImplant(
    hospitalId: UUID,
    req: OtDepthImplantRequest,
  ): OtDepthImplantDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("OTDEPTH_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val scheduleId = req.otScheduleId
    if (scheduleId != null) findSchedule(hospitalId, scheduleId)
    val code = req.implantCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 120) { "OTDEPTH_IMPLANT_CODE_INVALID" }
    val saved =
      implantRepository.save(
        OtDepthImplantTrace(
          hospitalId = hospitalId,
          patientId = patientId,
          otScheduleId = scheduleId,
          implantCode = code,
          serialNumber =
            req.serialNumber
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          lotNumber =
            req.lotNumber
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          manufacturer =
            req.manufacturer
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          expiryDate = req.expiryDate,
          status = "IMPLANTED",
        ),
      )
    publish(
      eventType = "otdepthops.implant_implanted",
      entityType = "implant_trace",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "implantId" to saved.id,
          "patientId" to saved.patientId,
          "otScheduleId" to saved.otScheduleId,
          "implantCode" to saved.implantCode,
          "serialNumber" to saved.serialNumber,
          "lotNumber" to saved.lotNumber,
          "status" to saved.status,
        ),
    )
    return OtDepthImplantDto.from(saved)
  }

  @Transactional
  fun updateImplantStatus(
    id: UUID,
    hospitalId: UUID,
    req: OtDepthStatusRequest,
  ): OtDepthImplantDto {
    val status = normalize(req.status)
    require(status in IMPLANT_STATUSES) { "OTDEPTH_IMPLANT_STATUS_INVALID" }
    val row =
      implantRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OTDEPTH_IMPLANT_NOT_FOUND")
    row.status = status
    return OtDepthImplantDto.from(implantRepository.save(row))
  }

  // --- CSSD cycles ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun cssdCycles(
    hospitalId: UUID,
    status: String?,
  ): List<OtDepthCssdDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CSSD_STATUSES) { "OTDEPTH_CSSD_STATUS_INVALID" }
    return cssdRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { OtDepthCssdDto.from(it) }
  }

  @Transactional
  fun createCssdCycle(
    hospitalId: UUID,
    req: OtDepthCssdRequest,
  ): OtDepthCssdDto {
    val setCode = req.setCode?.trim().orEmpty()
    require(setCode.isNotEmpty() && setCode.length <= 80) { "OTDEPTH_CSSD_SET_CODE_INVALID" }
    val setName = req.setName?.trim().orEmpty()
    require(setName.isNotEmpty() && setName.length <= 160) { "OTDEPTH_CSSD_SET_NAME_INVALID" }
    val saved =
      cssdRepository.save(
        OtDepthCssdInstrumentCycle(
          hospitalId = hospitalId,
          setCode = setCode,
          setName = setName,
          washerCycle =
            req.washerCycle
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          sterilizerCode =
            req.sterilizerCode
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          biologicalIndicator =
            req.biologicalIndicator
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          status = "IN_CSSD",
        ),
      )
    return OtDepthCssdDto.from(saved)
  }

  @Transactional
  fun updateCssdStatus(
    id: UUID,
    hospitalId: UUID,
    req: OtDepthCssdStatusRequest,
  ): OtDepthCssdDto {
    val status = normalize(req.status)
    require(status in CSSD_STATUSES) { "OTDEPTH_CSSD_STATUS_INVALID" }
    val row =
      cssdRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OTDEPTH_CSSD_NOT_FOUND")
    req.washerCycle?.let { row.washerCycle = it.trim().take(80).ifEmpty { null } }
    req.sterilizerCode?.let { row.sterilizerCode = it.trim().take(80).ifEmpty { null } }
    req.biologicalIndicator?.let { row.biologicalIndicator = it.trim().take(40).ifEmpty { null } }
    val wasSterilised = row.status == "STERILISED"
    row.status = status
    if (status == "STERILISED") {
      row.completedAt = req.completedAt ?: row.completedAt ?: Instant.now()
    } else if (req.completedAt != null) {
      row.completedAt = req.completedAt
    }
    val saved = cssdRepository.save(row)
    if (status == "STERILISED" && !wasSterilised) {
      publish(
        eventType = "otdepthops.cssd_cycle_completed",
        entityType = "cssd_instrument_cycle",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "cycleId" to saved.id,
            "setCode" to saved.setCode,
            "setName" to saved.setName,
            "sterilizerCode" to saved.sterilizerCode,
            "biologicalIndicator" to saved.biologicalIndicator,
            "status" to saved.status,
          ),
      )
    }
    return OtDepthCssdDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val schedules = scheduleRepository.findByHospitalIdOrderByScheduledStartDesc(hospitalId)
    val pac = pacRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val checklists = checklistRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val anesthesia = anesthesiaRepository.findByHospitalIdOrderByStartedAtDesc(hospitalId)
    val pacu = pacuRepository.findByHospitalIdOrderByAdmittedAtDesc(hospitalId)
    val implants = implantRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val cssd = cssdRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "scheduledCases" to schedules.count { it.status == "SCHEDULED" || it.status == "IN_PROGRESS" },
      "pendingPac" to pac.count { it.status == "PENDING" },
      "approvedPac" to pac.count { it.status == "APPROVED" },
      "signedChecklists" to checklists.count { it.status == "SIGNED" },
      "activeAnesthesia" to anesthesia.count { it.status == "IN_PROGRESS" },
      "inPacu" to pacu.count { it.status == "IN_PACU" },
      "implantedDevices" to implants.count { it.status == "IMPLANTED" },
      "cssdInProgress" to cssd.count { it.status == "IN_CSSD" },
      "cssdQuarantined" to cssd.count { it.status == "QUARANTINED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalize(value: String?): String = value?.trim()?.uppercase().orEmpty()

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("OTDEPTH_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "OTDEPTH_PATIENT_NOT_FOUND" }
  }

  private fun findSchedule(
    hospitalId: UUID,
    scheduleId: UUID,
  ): OtDepthSchedule =
    scheduleRepository.findByIdAndHospitalId(scheduleId, hospitalId)
      ?: throw IllegalArgumentException("OTDEPTH_SCHEDULE_NOT_FOUND")

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "otdepthops",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
