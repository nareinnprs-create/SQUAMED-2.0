package com.squamed.core.receptionqueue.service

import com.squamed.core.hospitalconfig.repository.DepartmentRepository
import com.squamed.core.identity.repository.UserProfileRepository
import com.squamed.core.receptionqueue.api.EmergencyDutyRosterSaveDto
import com.squamed.core.receptionqueue.api.EmergencyDutyRosterView
import com.squamed.core.receptionqueue.api.OpdCalendarEntryView
import com.squamed.core.receptionqueue.api.OpdSessionAvailabilityView
import com.squamed.core.receptionqueue.api.OpdSessionSaveDto
import com.squamed.core.receptionqueue.api.OpdSessionView
import com.squamed.core.receptionqueue.api.VisitingConsultantSaveDto
import com.squamed.core.receptionqueue.api.VisitingConsultantView
import com.squamed.core.receptionqueue.domain.EmergencyDutyRoster
import com.squamed.core.receptionqueue.domain.OpdSession
import com.squamed.core.receptionqueue.domain.VisitingConsultant
import com.squamed.core.receptionqueue.repository.EmergencyDutyRosterRepository
import com.squamed.core.receptionqueue.repository.OpdSessionRepository
import com.squamed.core.receptionqueue.repository.QueueEntryRepository
import com.squamed.core.receptionqueue.repository.VisitingConsultantRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

/** Indian OPD scheduling: weekly doctor sessions with token caps, visiting consultants, calendar and ED roster. */
@Service
class OpdSchedulingService(
  private val opdSessionRepository: OpdSessionRepository,
  private val visitingConsultantRepository: VisitingConsultantRepository,
  private val emergencyDutyRosterRepository: EmergencyDutyRosterRepository,
  private val departmentRepository: DepartmentRepository,
  private val userProfileRepository: UserProfileRepository,
  private val queueEntryRepository: QueueEntryRepository,
) {
  companion object {
    private val SESSIONS = setOf("morning", "evening")
    private val CONSULTANT_TYPES = setOf("regular", "visiting")
    private val ROSTER_SHIFTS = setOf("morning", "evening", "night", "full_day")
  }

  @Transactional(readOnly = true)
  fun listSessions(
    hospitalId: UUID,
    doctorId: UUID?,
    departmentId: UUID?,
    weekday: Int?,
    active: Boolean?,
  ): List<OpdSessionView> {
    val departments = departmentNames(hospitalId)
    val visiting = visitingConsultantRepository.findByHospitalIdOrderByFullNameAsc(hospitalId).associateBy { it.id }
    return opdSessionRepository
      .findByHospitalIdOrderByWeekdayAscStartTimeAsc(hospitalId)
      .filter { doctorId == null || it.doctorId == doctorId }
      .filter { departmentId == null || it.departmentId == departmentId }
      .filter { weekday == null || it.weekday == weekday }
      .filter { active == null || it.active == active }
      .map { session ->
        OpdSessionView.from(
          entity = session,
          doctorName = session.doctorId?.let { doctorName(it) },
          visitingConsultantName = session.visitingConsultantId?.let { visiting[it]?.fullName },
          departmentName = departments[session.departmentId],
        )
      }
  }

  @Transactional
  fun createSession(
    dto: OpdSessionSaveDto,
    hospitalId: UUID,
    actorId: UUID?,
  ): OpdSessionView {
    val session =
      OpdSession(
        hospitalId = hospitalId,
        doctorId = dto.doctorId,
        visitingConsultantId = dto.visitingConsultantId,
        departmentId = dto.departmentId,
        weekday = dto.weekday ?: throw IllegalArgumentException("OPD_SESSION_WEEKDAY_REQUIRED"),
        session = (dto.session ?: "morning").trim().lowercase(),
        startTime = dto.startTime ?: throw IllegalArgumentException("OPD_SESSION_START_REQUIRED"),
        endTime = dto.endTime ?: throw IllegalArgumentException("OPD_SESSION_END_REQUIRED"),
        tokenCap = dto.tokenCap ?: 30,
        roomNumber = dto.roomNumber?.trim()?.ifEmpty { null },
        consultantType = (dto.consultantType ?: if (dto.visitingConsultantId != null) "visiting" else "regular").trim().lowercase(),
        validFrom = dto.validFrom,
        validTo = dto.validTo,
        active = dto.active ?: true,
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    validateSession(session, hospitalId)
    return toSessionView(opdSessionRepository.save(session))
  }

  @Transactional
  fun updateSession(
    id: UUID,
    dto: OpdSessionSaveDto,
    hospitalId: UUID,
    actorId: UUID?,
  ): OpdSessionView {
    val session = findSession(id, hospitalId)
    dto.doctorId?.let { session.doctorId = it }
    dto.visitingConsultantId?.let { session.visitingConsultantId = it }
    dto.departmentId?.let { session.departmentId = it }
    dto.weekday?.let { session.weekday = it }
    dto.session?.let { session.session = it.trim().lowercase() }
    dto.startTime?.let { session.startTime = it }
    dto.endTime?.let { session.endTime = it }
    dto.tokenCap?.let { session.tokenCap = it }
    dto.roomNumber?.let { session.roomNumber = it.trim().ifEmpty { null } }
    dto.consultantType?.let { session.consultantType = it.trim().lowercase() }
    dto.validFrom?.let { session.validFrom = it }
    dto.validTo?.let { session.validTo = it }
    dto.active?.let { session.active = it }
    validateSession(session, hospitalId)
    session.updatedBy = actorId
    return toSessionView(opdSessionRepository.save(session))
  }

  @Transactional
  fun deactivateSession(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): OpdSessionView {
    val session = findSession(id, hospitalId)
    session.active = false
    session.updatedBy = actorId
    return toSessionView(opdSessionRepository.save(session))
  }

  @Transactional(readOnly = true)
  fun availability(
    sessionId: UUID,
    date: LocalDate,
    hospitalId: UUID,
  ): OpdSessionAvailabilityView {
    val session = findSession(sessionId, hospitalId)
    val matchesWeekday = date.dayOfWeek.value == session.weekday
    val booked =
      if (matchesWeekday) {
        queueEntryRepository.countByHospitalIdAndOpdSessionIdAndQueueDate(hospitalId, sessionId, date)
      } else {
        0L
      }
    val remaining = (session.tokenCap.toLong() - booked).coerceAtLeast(0)
    return OpdSessionAvailabilityView(
      sessionId = session.id,
      date = date,
      matchesWeekday = matchesWeekday,
      tokenCap = session.tokenCap,
      bookedCount = booked,
      remainingTokens = remaining,
      full = remaining <= 0,
    )
  }

  @Transactional(readOnly = true)
  fun calendar(
    hospitalId: UUID,
    from: LocalDate,
    to: LocalDate,
    departmentId: UUID?,
    doctorId: UUID?,
  ): List<OpdCalendarEntryView> {
    if (to.isBefore(from)) throw IllegalArgumentException("OPD_CALENDAR_RANGE_INVALID")
    if (ChronoUnit.DAYS.between(from, to) > 62) throw IllegalArgumentException("OPD_CALENDAR_RANGE_TOO_LARGE")
    val departments = departmentNames(hospitalId)
    val visiting = visitingConsultantRepository.findByHospitalIdOrderByFullNameAsc(hospitalId).associateBy { it.id }
    val sessions =
      opdSessionRepository
        .findByHospitalIdAndActiveTrue(hospitalId)
        .filter { departmentId == null || it.departmentId == departmentId }
        .filter { doctorId == null || it.doctorId == doctorId }
    val entries = mutableListOf<OpdCalendarEntryView>()
    var date = from
    while (!date.isAfter(to)) {
      val weekday = date.dayOfWeek.value
      sessions.filter { it.weekday == weekday }.forEach { session ->
        val validFrom = session.validFrom
        val validTo = session.validTo
        if (validFrom != null && date.isBefore(validFrom)) return@forEach
        if (validTo != null && date.isAfter(validTo)) return@forEach
        val sessionId = session.id ?: return@forEach
        val booked = queueEntryRepository.countByHospitalIdAndOpdSessionIdAndQueueDate(hospitalId, sessionId, date)
        val remaining = (session.tokenCap.toLong() - booked).coerceAtLeast(0)
        entries +=
          OpdCalendarEntryView(
            date = date,
            weekday = weekday,
            sessionId = sessionId,
            session = session.session,
            startTime = session.startTime,
            endTime = session.endTime,
            tokenCap = session.tokenCap,
            bookedCount = booked,
            remainingTokens = remaining,
            full = remaining <= 0,
            roomNumber = session.roomNumber,
            doctorId = session.doctorId,
            doctorName = session.doctorId?.let { doctorName(it) },
            visitingConsultantId = session.visitingConsultantId,
            visitingConsultantName = session.visitingConsultantId?.let { visiting[it]?.fullName },
            departmentId = session.departmentId,
            departmentName = departments[session.departmentId],
            consultantType = session.consultantType,
            active = session.active,
          )
      }
      date = date.plusDays(1)
    }
    return entries.sortedWith(
      compareBy<OpdCalendarEntryView> { it.date }
        .thenBy { it.departmentName.orEmpty().lowercase() }
        .thenBy { it.startTime },
    )
  }

  @Transactional(readOnly = true)
  fun listVisitingConsultants(
    hospitalId: UUID,
    active: Boolean?,
  ): List<VisitingConsultantView> {
    val departments = departmentNames(hospitalId)
    return visitingConsultantRepository
      .findByHospitalIdOrderByFullNameAsc(hospitalId)
      .filter { active == null || it.active == active }
      .map { VisitingConsultantView.from(it, departments[it.departmentId]) }
  }

  @Transactional
  fun createVisitingConsultant(
    dto: VisitingConsultantSaveDto,
    hospitalId: UUID,
    actorId: UUID?,
  ): VisitingConsultantView {
    val fullName = dto.fullName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("VISITING_CONSULTANT_NAME_REQUIRED")
    val consultant =
      VisitingConsultant(
        hospitalId = hospitalId,
        doctorId = dto.doctorId,
        fullName = fullName,
        registrationNumber = dto.registrationNumber?.trim()?.ifEmpty { null },
        qualification = dto.qualification?.trim()?.ifEmpty { null },
        specialty = dto.specialty?.trim()?.ifEmpty { null },
        departmentId = dto.departmentId,
        phone = dto.phone?.trim()?.ifEmpty { null },
        email = dto.email?.trim()?.ifEmpty { null },
        visitFeeInr = dto.visitFeeInr ?: BigDecimal.ZERO,
        commissionPercent = dto.commissionPercent ?: BigDecimal.ZERO,
        active = dto.active ?: true,
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    validateConsultant(consultant)
    return toConsultantView(visitingConsultantRepository.save(consultant))
  }

  @Transactional
  fun updateVisitingConsultant(
    id: UUID,
    dto: VisitingConsultantSaveDto,
    hospitalId: UUID,
    actorId: UUID?,
  ): VisitingConsultantView {
    val consultant = findConsultant(id, hospitalId)
    dto.doctorId?.let { consultant.doctorId = it }
    dto.fullName?.let { consultant.fullName = it.trim() }
    dto.registrationNumber?.let { consultant.registrationNumber = it.trim().ifEmpty { null } }
    dto.qualification?.let { consultant.qualification = it.trim().ifEmpty { null } }
    dto.specialty?.let { consultant.specialty = it.trim().ifEmpty { null } }
    dto.departmentId?.let { consultant.departmentId = it }
    dto.phone?.let { consultant.phone = it.trim().ifEmpty { null } }
    dto.email?.let { consultant.email = it.trim().ifEmpty { null } }
    dto.visitFeeInr?.let { consultant.visitFeeInr = it }
    dto.commissionPercent?.let { consultant.commissionPercent = it }
    dto.active?.let { consultant.active = it }
    validateConsultant(consultant)
    consultant.updatedBy = actorId
    return toConsultantView(visitingConsultantRepository.save(consultant))
  }

  @Transactional
  fun deactivateVisitingConsultant(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): VisitingConsultantView {
    val consultant = findConsultant(id, hospitalId)
    consultant.active = false
    consultant.updatedBy = actorId
    return toConsultantView(visitingConsultantRepository.save(consultant))
  }

  @Transactional(readOnly = true)
  fun listEmergencyRoster(
    hospitalId: UUID,
    from: LocalDate?,
    to: LocalDate?,
    departmentId: UUID?,
  ): List<EmergencyDutyRosterView> {
    val departments = departmentNames(hospitalId)
    val rows =
      if (from != null && to != null) {
        emergencyDutyRosterRepository.findByHospitalIdAndDutyDateBetweenOrderByDutyDateAscShiftAsc(hospitalId, from, to)
      } else {
        emergencyDutyRosterRepository.findByHospitalIdOrderByDutyDateDesc(hospitalId)
      }
    return rows
      .filter { departmentId == null || it.departmentId == departmentId }
      .map { toRosterView(it, departments) }
  }

  @Transactional
  fun createEmergencyRoster(
    dto: EmergencyDutyRosterSaveDto,
    hospitalId: UUID,
    actorId: UUID?,
  ): EmergencyDutyRosterView {
    val roster =
      EmergencyDutyRoster(
        hospitalId = hospitalId,
        dutyDate = dto.dutyDate ?: throw IllegalArgumentException("DUTY_DATE_REQUIRED"),
        shift = (dto.shift ?: "morning").trim().lowercase(),
        doctorId = dto.doctorId,
        staffName = dto.staffName?.trim()?.ifEmpty { null },
        departmentId = dto.departmentId,
        dutyRole = dto.dutyRole?.trim()?.ifEmpty { null } ?: "duty_doctor",
        phone = dto.phone?.trim()?.ifEmpty { null },
        notes = dto.notes?.trim()?.ifEmpty { null },
        active = dto.active ?: true,
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    validateRoster(roster)
    return toRosterView(emergencyDutyRosterRepository.save(roster), departmentNames(hospitalId))
  }

  @Transactional
  fun updateEmergencyRoster(
    id: UUID,
    dto: EmergencyDutyRosterSaveDto,
    hospitalId: UUID,
    actorId: UUID?,
  ): EmergencyDutyRosterView {
    val roster = findRoster(id, hospitalId)
    dto.dutyDate?.let { roster.dutyDate = it }
    dto.shift?.let { roster.shift = it.trim().lowercase() }
    dto.doctorId?.let { roster.doctorId = it }
    dto.staffName?.let { roster.staffName = it.trim().ifEmpty { null } }
    dto.departmentId?.let { roster.departmentId = it }
    dto.dutyRole?.let { roster.dutyRole = it.trim().ifEmpty { null } ?: "duty_doctor" }
    dto.phone?.let { roster.phone = it.trim().ifEmpty { null } }
    dto.notes?.let { roster.notes = it.trim().ifEmpty { null } }
    dto.active?.let { roster.active = it }
    validateRoster(roster)
    roster.updatedBy = actorId
    return toRosterView(emergencyDutyRosterRepository.save(roster), departmentNames(hospitalId))
  }

  @Transactional
  fun deactivateEmergencyRoster(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): EmergencyDutyRosterView {
    val roster = findRoster(id, hospitalId)
    roster.active = false
    roster.updatedBy = actorId
    return toRosterView(emergencyDutyRosterRepository.save(roster), departmentNames(hospitalId))
  }

  private fun validateSession(
    session: OpdSession,
    hospitalId: UUID,
  ) {
    if (session.weekday !in 1..7) throw IllegalArgumentException("OPD_SESSION_WEEKDAY_INVALID")
    if (session.session !in SESSIONS) throw IllegalArgumentException("OPD_SESSION_NAME_INVALID")
    if (!session.endTime.isAfter(session.startTime)) throw IllegalArgumentException("OPD_SESSION_WINDOW_INVALID")
    if (session.tokenCap <= 0) throw IllegalArgumentException("OPD_SESSION_TOKEN_CAP_INVALID")
    if (session.consultantType !in CONSULTANT_TYPES) throw IllegalArgumentException("OPD_SESSION_CONSULTANT_TYPE_INVALID")
    if (session.doctorId == null && session.visitingConsultantId == null) {
      throw IllegalArgumentException("OPD_SESSION_DOCTOR_REQUIRED")
    }
    session.visitingConsultantId?.let { findConsultant(it, hospitalId) }
    val validFrom = session.validFrom
    val validTo = session.validTo
    if (validFrom != null && validTo != null && validTo.isBefore(validFrom)) {
      throw IllegalArgumentException("OPD_SESSION_VALIDITY_INVALID")
    }
  }

  private fun validateConsultant(consultant: VisitingConsultant) {
    if (consultant.fullName.isBlank()) throw IllegalArgumentException("VISITING_CONSULTANT_NAME_REQUIRED")
    if (consultant.visitFeeInr < BigDecimal.ZERO || consultant.commissionPercent < BigDecimal.ZERO) {
      throw IllegalArgumentException("VISITING_CONSULTANT_FEES_INVALID")
    }
  }

  private fun validateRoster(roster: EmergencyDutyRoster) {
    if (roster.shift !in ROSTER_SHIFTS) throw IllegalArgumentException("EMERGENCY_ROSTER_SHIFT_INVALID")
    if (roster.doctorId == null && roster.staffName.isNullOrBlank()) {
      throw IllegalArgumentException("EMERGENCY_ROSTER_STAFF_REQUIRED")
    }
  }

  private fun findSession(
    id: UUID,
    hospitalId: UUID,
  ): OpdSession =
    opdSessionRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("OPD_SESSION_NOT_FOUND")

  private fun findConsultant(
    id: UUID,
    hospitalId: UUID,
  ): VisitingConsultant =
    visitingConsultantRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("VISITING_CONSULTANT_NOT_FOUND")

  private fun findRoster(
    id: UUID,
    hospitalId: UUID,
  ): EmergencyDutyRoster =
    emergencyDutyRosterRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("EMERGENCY_ROSTER_NOT_FOUND")

  private fun toSessionView(session: OpdSession): OpdSessionView {
    val departments = departmentNames(session.hospitalId)
    val visiting = session.visitingConsultantId?.let { visitingConsultantRepository.findById(it).orElse(null) }
    return OpdSessionView.from(
      entity = session,
      doctorName = session.doctorId?.let { doctorName(it) },
      visitingConsultantName = visiting?.fullName,
      departmentName = departments[session.departmentId],
    )
  }

  private fun toConsultantView(consultant: VisitingConsultant): VisitingConsultantView =
    VisitingConsultantView.from(consultant, departmentNames(consultant.hospitalId)[consultant.departmentId])

  private fun toRosterView(
    roster: EmergencyDutyRoster,
    departments: Map<UUID?, String>,
  ): EmergencyDutyRosterView =
    EmergencyDutyRosterView.from(
      entity = roster,
      doctorName = roster.doctorId?.let { doctorName(it) },
      departmentName = departments[roster.departmentId],
    )

  private fun departmentNames(hospitalId: UUID): Map<UUID?, String> = departmentRepository.findByHospitalId(hospitalId).associate { it.id to it.name }

  private fun doctorName(userId: UUID): String = userProfileRepository.findByUserId(userId).orElse(null)?.effectiveDisplayName ?: "Doctor"
}
