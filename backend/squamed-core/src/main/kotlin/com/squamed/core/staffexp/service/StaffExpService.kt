package com.squamed.core.staffexp.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.staffexp.api.StaffExpAssignmentDto
import com.squamed.core.staffexp.api.StaffExpAssignmentRequest
import com.squamed.core.staffexp.api.StaffExpAssignmentStatusRequest
import com.squamed.core.staffexp.api.StaffExpCockpitDto
import com.squamed.core.staffexp.api.StaffExpCockpitRequest
import com.squamed.core.staffexp.api.StaffExpCourseDto
import com.squamed.core.staffexp.api.StaffExpCourseRequest
import com.squamed.core.staffexp.api.StaffExpGuidedTourDto
import com.squamed.core.staffexp.api.StaffExpGuidedTourRequest
import com.squamed.core.staffexp.api.StaffExpHelpArticleDto
import com.squamed.core.staffexp.api.StaffExpHelpArticleRequest
import com.squamed.core.staffexp.api.StaffExpNotificationPrefDto
import com.squamed.core.staffexp.api.StaffExpNotificationPrefRequest
import com.squamed.core.staffexp.api.StaffExpNotificationPrefStatusRequest
import com.squamed.core.staffexp.api.StaffExpReleaseNoteDto
import com.squamed.core.staffexp.api.StaffExpReleaseNoteRequest
import com.squamed.core.staffexp.api.StaffExpSavedViewDto
import com.squamed.core.staffexp.api.StaffExpSavedViewRequest
import com.squamed.core.staffexp.api.StaffExpShiftHandoverDto
import com.squamed.core.staffexp.api.StaffExpShiftHandoverRequest
import com.squamed.core.staffexp.api.StaffExpShiftHandoverStatusRequest
import com.squamed.core.staffexp.api.StaffExpStatusRequest
import com.squamed.core.staffexp.api.StaffExpSuperUserDto
import com.squamed.core.staffexp.api.StaffExpSuperUserRequest
import com.squamed.core.staffexp.api.StaffExpSuperUserStatusRequest
import com.squamed.core.staffexp.api.StaffExpTicketDto
import com.squamed.core.staffexp.api.StaffExpTicketRequest
import com.squamed.core.staffexp.domain.StaffExpGuidedTour
import com.squamed.core.staffexp.domain.StaffExpHelpArticle
import com.squamed.core.staffexp.domain.StaffExpNotificationPref
import com.squamed.core.staffexp.domain.StaffExpReleaseNote
import com.squamed.core.staffexp.domain.StaffExpRoleCockpit
import com.squamed.core.staffexp.domain.StaffExpSavedView
import com.squamed.core.staffexp.domain.StaffExpShiftHandover
import com.squamed.core.staffexp.domain.StaffExpSuperUserCert
import com.squamed.core.staffexp.domain.StaffExpSupportTicket
import com.squamed.core.staffexp.domain.StaffExpTrainingAssignment
import com.squamed.core.staffexp.domain.StaffExpTrainingCourse
import com.squamed.core.staffexp.repository.StaffExpGuidedTourRepository
import com.squamed.core.staffexp.repository.StaffExpHelpArticleRepository
import com.squamed.core.staffexp.repository.StaffExpNotificationPrefRepository
import com.squamed.core.staffexp.repository.StaffExpReleaseNoteRepository
import com.squamed.core.staffexp.repository.StaffExpRoleCockpitRepository
import com.squamed.core.staffexp.repository.StaffExpSavedViewRepository
import com.squamed.core.staffexp.repository.StaffExpShiftHandoverRepository
import com.squamed.core.staffexp.repository.StaffExpSuperUserCertRepository
import com.squamed.core.staffexp.repository.StaffExpSupportTicketRepository
import com.squamed.core.staffexp.repository.StaffExpTrainingAssignmentRepository
import com.squamed.core.staffexp.repository.StaffExpTrainingCourseRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class StaffExpService(
  private val cockpitRepository: StaffExpRoleCockpitRepository,
  private val courseRepository: StaffExpTrainingCourseRepository,
  private val assignmentRepository: StaffExpTrainingAssignmentRepository,
  private val superUserRepository: StaffExpSuperUserCertRepository,
  private val ticketRepository: StaffExpSupportTicketRepository,
  private val savedViewRepository: StaffExpSavedViewRepository,
  private val helpArticleRepository: StaffExpHelpArticleRepository,
  private val tourRepository: StaffExpGuidedTourRepository,
  private val notificationPrefRepository: StaffExpNotificationPrefRepository,
  private val releaseNoteRepository: StaffExpReleaseNoteRepository,
  private val shiftHandoverRepository: StaffExpShiftHandoverRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val COCKPIT_STATUSES = setOf("ACTIVE", "INACTIVE")
    val COURSE_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val ASSIGNMENT_STATUSES = setOf("ASSIGNED", "COMPLETED", "FAILED")
    val SUPER_USER_STATUSES = setOf("PENDING", "CERTIFIED", "EXPIRED")
    val TICKET_STATUSES = setOf("OPEN", "IN_PROGRESS", "RESOLVED", "BREACHED")
    val SAVED_VIEW_STATUSES = setOf("ACTIVE", "INACTIVE")
    val HELP_STATUSES = setOf("PUBLISHED", "DRAFT")
    val TOUR_STATUSES = setOf("ACTIVE", "INACTIVE")
    val NOTIFICATION_PREF_STATUSES = setOf("ACTIVE", "INACTIVE")
    val RELEASE_STATUSES = setOf("DRAFT", "PUBLISHED")
    val SHIFT_HANDOVER_STATUSES = setOf("DRAFT", "ACCEPTED")
  }

  // --- Role cockpits -------------------------------------------------------
  @Transactional(readOnly = true)
  fun cockpits(
    hospitalId: UUID,
    status: String?,
  ): List<StaffExpCockpitDto> {
    val st = optionalStatus(status)
    if (st != null) require(st in COCKPIT_STATUSES) { "STAFFEXP_COCKPIT_STATUS_INVALID" }
    return cockpitRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { StaffExpCockpitDto.from(it) }
  }

  @Transactional
  fun createCockpit(
    hospitalId: UUID,
    req: StaffExpCockpitRequest,
  ): StaffExpCockpitDto {
    val roleCode = requiredText(req.roleCode, 60, "STAFFEXP_COCKPIT_ROLE_REQUIRED")
    val name = requiredText(req.name, 160, "STAFFEXP_COCKPIT_NAME_REQUIRED")
    val status = normalizeStatus(req.status, COCKPIT_STATUSES, "STAFFEXP_COCKPIT_STATUS_INVALID") ?: "ACTIVE"
    val saved =
      cockpitRepository.save(
        StaffExpRoleCockpit(
          hospitalId = hospitalId,
          roleCode = roleCode,
          name = name,
          landingPath = optionalText(req.landingPath, 240),
          widgets = req.widgets?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    return StaffExpCockpitDto.from(saved)
  }

  @Transactional
  fun updateCockpitStatus(
    id: UUID,
    hospitalId: UUID,
    req: StaffExpStatusRequest,
  ): StaffExpCockpitDto {
    val status =
      normalizeStatus(req.status, COCKPIT_STATUSES, "STAFFEXP_COCKPIT_STATUS_INVALID")
        ?: throw IllegalArgumentException("STAFFEXP_COCKPIT_STATUS_INVALID")
    val entity =
      cockpitRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("STAFFEXP_COCKPIT_NOT_FOUND")
    entity.status = status
    return StaffExpCockpitDto.from(cockpitRepository.save(entity))
  }

  // --- Training courses ----------------------------------------------------
  @Transactional(readOnly = true)
  fun courses(
    hospitalId: UUID,
    status: String?,
  ): List<StaffExpCourseDto> {
    val st = optionalStatus(status)
    if (st != null) require(st in COURSE_STATUSES) { "STAFFEXP_COURSE_STATUS_INVALID" }
    return courseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { StaffExpCourseDto.from(it) }
  }

  @Transactional
  fun createCourse(
    hospitalId: UUID,
    req: StaffExpCourseRequest,
  ): StaffExpCourseDto {
    val courseCode = requiredText(req.courseCode, 60, "STAFFEXP_COURSE_CODE_REQUIRED")
    val title = requiredText(req.title, 200, "STAFFEXP_COURSE_TITLE_REQUIRED")
    req.durationMinutes?.let { require(it > 0) { "STAFFEXP_COURSE_DURATION_INVALID" } }
    val status = normalizeStatus(req.status, COURSE_STATUSES, "STAFFEXP_COURSE_STATUS_INVALID") ?: "DRAFT"
    val saved =
      courseRepository.save(
        StaffExpTrainingCourse(
          hospitalId = hospitalId,
          courseCode = courseCode,
          title = title,
          roleCode = optionalText(req.roleCode, 60),
          durationMinutes = req.durationMinutes,
          status = status,
        ),
      )
    return StaffExpCourseDto.from(saved)
  }

  @Transactional
  fun updateCourseStatus(
    id: UUID,
    hospitalId: UUID,
    req: StaffExpStatusRequest,
  ): StaffExpCourseDto {
    val status =
      normalizeStatus(req.status, COURSE_STATUSES, "STAFFEXP_COURSE_STATUS_INVALID")
        ?: throw IllegalArgumentException("STAFFEXP_COURSE_STATUS_INVALID")
    val entity =
      courseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("STAFFEXP_COURSE_NOT_FOUND")
    entity.status = status
    return StaffExpCourseDto.from(courseRepository.save(entity))
  }

  // --- Training assignments ------------------------------------------------
  @Transactional(readOnly = true)
  fun assignments(
    hospitalId: UUID,
    status: String?,
  ): List<StaffExpAssignmentDto> {
    val st = optionalStatus(status)
    if (st != null) require(st in ASSIGNMENT_STATUSES) { "STAFFEXP_ASSIGNMENT_STATUS_INVALID" }
    return assignmentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { StaffExpAssignmentDto.from(it) }
  }

  @Transactional
  fun createAssignment(
    hospitalId: UUID,
    req: StaffExpAssignmentRequest,
  ): StaffExpAssignmentDto {
    val staffName = requiredText(req.staffName, 160, "STAFFEXP_ASSIGNMENT_STAFF_REQUIRED")
    req.courseId?.let { courseId ->
      courseRepository.findByIdAndHospitalId(courseId, hospitalId)
        ?: throw IllegalArgumentException("STAFFEXP_COURSE_NOT_FOUND")
    }
    val status = normalizeStatus(req.status, ASSIGNMENT_STATUSES, "STAFFEXP_ASSIGNMENT_STATUS_INVALID") ?: "ASSIGNED"
    val score = validScore(req.scorePct)
    val saved =
      assignmentRepository.save(
        StaffExpTrainingAssignment(
          hospitalId = hospitalId,
          courseId = req.courseId,
          staffName = staffName,
          status = status,
          scorePct = score,
          completedAt = if (status == "COMPLETED") Instant.now() else null,
        ),
      )
    if (status == "COMPLETED") publishTrainingCompleted(saved)
    return StaffExpAssignmentDto.from(saved)
  }

  @Transactional
  fun updateAssignmentStatus(
    id: UUID,
    hospitalId: UUID,
    req: StaffExpAssignmentStatusRequest,
  ): StaffExpAssignmentDto {
    val status =
      normalizeStatus(req.status, ASSIGNMENT_STATUSES, "STAFFEXP_ASSIGNMENT_STATUS_INVALID")
        ?: throw IllegalArgumentException("STAFFEXP_ASSIGNMENT_STATUS_INVALID")
    val entity =
      assignmentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("STAFFEXP_ASSIGNMENT_NOT_FOUND")
    val wasCompleted = entity.status == "COMPLETED"
    req.scorePct?.let { entity.scorePct = validScore(it) }
    entity.status = status
    if (status == "COMPLETED") {
      if (entity.completedAt == null) entity.completedAt = Instant.now()
    } else {
      entity.completedAt = null
    }
    val saved = assignmentRepository.save(entity)
    if (status == "COMPLETED" && !wasCompleted) publishTrainingCompleted(saved)
    return StaffExpAssignmentDto.from(saved)
  }

  private fun publishTrainingCompleted(assignment: StaffExpTrainingAssignment) {
    publish(
      eventType = "staffexp.training_completed",
      entityType = "training_assignment",
      entityId = assignment.id,
      hospitalId = assignment.hospitalId,
      payload =
        mapOf(
          "assignmentId" to assignment.id,
          "courseId" to assignment.courseId,
          "staffName" to assignment.staffName,
          "scorePct" to assignment.scorePct,
          "completedAt" to assignment.completedAt,
        ),
    )
  }

  // --- Super-user certifications -------------------------------------------
  @Transactional(readOnly = true)
  fun superUsers(
    hospitalId: UUID,
    status: String?,
  ): List<StaffExpSuperUserDto> {
    val st = optionalStatus(status)
    if (st != null) require(st in SUPER_USER_STATUSES) { "STAFFEXP_SUPERUSER_STATUS_INVALID" }
    return superUserRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { StaffExpSuperUserDto.from(it) }
  }

  @Transactional
  fun createSuperUser(
    hospitalId: UUID,
    req: StaffExpSuperUserRequest,
  ): StaffExpSuperUserDto {
    val staffName = requiredText(req.staffName, 160, "STAFFEXP_SUPERUSER_STAFF_REQUIRED")
    val roleCode = requiredText(req.roleCode, 60, "STAFFEXP_SUPERUSER_ROLE_REQUIRED")
    val status = normalizeStatus(req.status, SUPER_USER_STATUSES, "STAFFEXP_SUPERUSER_STATUS_INVALID") ?: "PENDING"
    val saved =
      superUserRepository.save(
        StaffExpSuperUserCert(
          hospitalId = hospitalId,
          staffName = staffName,
          roleCode = roleCode,
          status = status,
          certifiedBy = if (status == "CERTIFIED") req.certifiedBy else null,
          certifiedAt = if (status == "CERTIFIED") Instant.now() else null,
        ),
      )
    return StaffExpSuperUserDto.from(saved)
  }

  @Transactional
  fun updateSuperUserStatus(
    id: UUID,
    hospitalId: UUID,
    req: StaffExpSuperUserStatusRequest,
  ): StaffExpSuperUserDto {
    val status =
      normalizeStatus(req.status, SUPER_USER_STATUSES, "STAFFEXP_SUPERUSER_STATUS_INVALID")
        ?: throw IllegalArgumentException("STAFFEXP_SUPERUSER_STATUS_INVALID")
    val entity =
      superUserRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("STAFFEXP_SUPERUSER_NOT_FOUND")
    entity.status = status
    if (status == "CERTIFIED") {
      req.certifiedBy?.let { entity.certifiedBy = it }
      if (entity.certifiedAt == null) entity.certifiedAt = Instant.now()
    } else {
      entity.certifiedAt = null
    }
    return StaffExpSuperUserDto.from(superUserRepository.save(entity))
  }

  // --- Support tickets -----------------------------------------------------
  @Transactional(readOnly = true)
  fun supportTickets(
    hospitalId: UUID,
    status: String?,
  ): List<StaffExpTicketDto> {
    val st = optionalStatus(status)
    if (st != null) require(st in TICKET_STATUSES) { "STAFFEXP_TICKET_STATUS_INVALID" }
    return ticketRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { StaffExpTicketDto.from(it) }
  }

  @Transactional
  fun createSupportTicket(
    hospitalId: UUID,
    req: StaffExpTicketRequest,
  ): StaffExpTicketDto {
    val ticketNo = requiredText(req.ticketNo, 60, "STAFFEXP_TICKET_NO_REQUIRED")
    val subject = requiredText(req.subject, 200, "STAFFEXP_TICKET_SUBJECT_REQUIRED")
    val priority = optionalText(req.priority, 20)?.uppercase() ?: "MEDIUM"
    req.slaHours?.let { require(it > 0) { "STAFFEXP_TICKET_SLA_INVALID" } }
    val status = normalizeStatus(req.status, TICKET_STATUSES, "STAFFEXP_TICKET_STATUS_INVALID") ?: "OPEN"
    val now = Instant.now()
    val dueAt = req.dueAt ?: req.slaHours?.let { now.plusSeconds(it * 3600L) }
    val saved =
      ticketRepository.save(
        StaffExpSupportTicket(
          hospitalId = hospitalId,
          ticketNo = ticketNo,
          subject = subject,
          priority = priority,
          slaHours = req.slaHours,
          dueAt = dueAt,
          status = status,
          resolvedAt = if (status == "RESOLVED") now else null,
        ),
      )
    if (status == "BREACHED") publishTicketBreached(saved)
    return StaffExpTicketDto.from(saved)
  }

  @Transactional
  fun updateSupportTicketStatus(
    id: UUID,
    hospitalId: UUID,
    req: StaffExpStatusRequest,
  ): StaffExpTicketDto {
    val status =
      normalizeStatus(req.status, TICKET_STATUSES, "STAFFEXP_TICKET_STATUS_INVALID")
        ?: throw IllegalArgumentException("STAFFEXP_TICKET_STATUS_INVALID")
    val entity =
      ticketRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("STAFFEXP_TICKET_NOT_FOUND")
    val wasBreached = entity.status == "BREACHED"
    entity.status = status
    entity.resolvedAt = if (status == "RESOLVED") (entity.resolvedAt ?: Instant.now()) else null
    val saved = ticketRepository.save(entity)
    if (status == "BREACHED" && !wasBreached) publishTicketBreached(saved)
    return StaffExpTicketDto.from(saved)
  }

  private fun publishTicketBreached(ticket: StaffExpSupportTicket) {
    publish(
      eventType = "staffexp.ticket_breached",
      entityType = "support_ticket",
      entityId = ticket.id,
      hospitalId = ticket.hospitalId,
      payload =
        mapOf(
          "ticketId" to ticket.id,
          "ticketNo" to ticket.ticketNo,
          "priority" to ticket.priority,
          "slaHours" to ticket.slaHours,
          "dueAt" to ticket.dueAt,
        ),
    )
  }

  // --- Saved views ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun savedViews(
    hospitalId: UUID,
    status: String?,
  ): List<StaffExpSavedViewDto> {
    val st = optionalStatus(status)
    if (st != null) require(st in SAVED_VIEW_STATUSES) { "STAFFEXP_SAVEDVIEW_STATUS_INVALID" }
    return savedViewRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { StaffExpSavedViewDto.from(it) }
  }

  @Transactional
  fun createSavedView(
    hospitalId: UUID,
    req: StaffExpSavedViewRequest,
  ): StaffExpSavedViewDto {
    val moduleCode = requiredText(req.moduleCode, 60, "STAFFEXP_SAVEDVIEW_MODULE_REQUIRED")
    val name = requiredText(req.name, 160, "STAFFEXP_SAVEDVIEW_NAME_REQUIRED")
    val status = normalizeStatus(req.status, SAVED_VIEW_STATUSES, "STAFFEXP_SAVEDVIEW_STATUS_INVALID") ?: "ACTIVE"
    val saved =
      savedViewRepository.save(
        StaffExpSavedView(
          hospitalId = hospitalId,
          userId = req.userId,
          moduleCode = moduleCode,
          name = name,
          filterJson = req.filterJson?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    return StaffExpSavedViewDto.from(saved)
  }

  @Transactional
  fun updateSavedViewStatus(
    id: UUID,
    hospitalId: UUID,
    req: StaffExpStatusRequest,
  ): StaffExpSavedViewDto {
    val status =
      normalizeStatus(req.status, SAVED_VIEW_STATUSES, "STAFFEXP_SAVEDVIEW_STATUS_INVALID")
        ?: throw IllegalArgumentException("STAFFEXP_SAVEDVIEW_STATUS_INVALID")
    val entity =
      savedViewRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("STAFFEXP_SAVEDVIEW_NOT_FOUND")
    entity.status = status
    return StaffExpSavedViewDto.from(savedViewRepository.save(entity))
  }

  // --- Help articles -------------------------------------------------------
  @Transactional(readOnly = true)
  fun helpArticles(
    hospitalId: UUID,
    status: String?,
  ): List<StaffExpHelpArticleDto> {
    val st = optionalStatus(status)
    if (st != null) require(st in HELP_STATUSES) { "STAFFEXP_HELP_STATUS_INVALID" }
    return helpArticleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { StaffExpHelpArticleDto.from(it) }
  }

  @Transactional
  fun createHelpArticle(
    hospitalId: UUID,
    req: StaffExpHelpArticleRequest,
  ): StaffExpHelpArticleDto {
    val slug = requiredText(req.slug, 160, "STAFFEXP_HELP_SLUG_REQUIRED")
    val title = requiredText(req.title, 200, "STAFFEXP_HELP_TITLE_REQUIRED")
    val status = normalizeStatus(req.status, HELP_STATUSES, "STAFFEXP_HELP_STATUS_INVALID") ?: "PUBLISHED"
    val saved =
      helpArticleRepository.save(
        StaffExpHelpArticle(
          hospitalId = hospitalId,
          slug = slug,
          title = title,
          body = req.body?.trim()?.ifEmpty { null },
          languageCode = optionalText(req.languageCode, 12) ?: "en",
          status = status,
        ),
      )
    return StaffExpHelpArticleDto.from(saved)
  }

  @Transactional
  fun updateHelpArticleStatus(
    id: UUID,
    hospitalId: UUID,
    req: StaffExpStatusRequest,
  ): StaffExpHelpArticleDto {
    val status =
      normalizeStatus(req.status, HELP_STATUSES, "STAFFEXP_HELP_STATUS_INVALID")
        ?: throw IllegalArgumentException("STAFFEXP_HELP_STATUS_INVALID")
    val entity =
      helpArticleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("STAFFEXP_HELP_NOT_FOUND")
    entity.status = status
    return StaffExpHelpArticleDto.from(helpArticleRepository.save(entity))
  }

  // --- Guided tours --------------------------------------------------------
  @Transactional(readOnly = true)
  fun guidedTours(
    hospitalId: UUID,
    status: String?,
  ): List<StaffExpGuidedTourDto> {
    val st = optionalStatus(status)
    if (st != null) require(st in TOUR_STATUSES) { "STAFFEXP_TOUR_STATUS_INVALID" }
    return tourRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { StaffExpGuidedTourDto.from(it) }
  }

  @Transactional
  fun createGuidedTour(
    hospitalId: UUID,
    req: StaffExpGuidedTourRequest,
  ): StaffExpGuidedTourDto {
    val tourCode = requiredText(req.tourCode, 60, "STAFFEXP_TOUR_CODE_REQUIRED")
    val status = normalizeStatus(req.status, TOUR_STATUSES, "STAFFEXP_TOUR_STATUS_INVALID") ?: "ACTIVE"
    val saved =
      tourRepository.save(
        StaffExpGuidedTour(
          hospitalId = hospitalId,
          tourCode = tourCode,
          roleCode = optionalText(req.roleCode, 60),
          stepsJson = req.stepsJson?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    return StaffExpGuidedTourDto.from(saved)
  }

  @Transactional
  fun updateGuidedTourStatus(
    id: UUID,
    hospitalId: UUID,
    req: StaffExpStatusRequest,
  ): StaffExpGuidedTourDto {
    val status =
      normalizeStatus(req.status, TOUR_STATUSES, "STAFFEXP_TOUR_STATUS_INVALID")
        ?: throw IllegalArgumentException("STAFFEXP_TOUR_STATUS_INVALID")
    val entity =
      tourRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("STAFFEXP_TOUR_NOT_FOUND")
    entity.status = status
    return StaffExpGuidedTourDto.from(tourRepository.save(entity))
  }

  // --- Notification preferences --------------------------------------------
  @Transactional(readOnly = true)
  fun notificationPrefs(
    hospitalId: UUID,
    status: String?,
  ): List<StaffExpNotificationPrefDto> {
    val st = optionalStatus(status)
    if (st != null) require(st in NOTIFICATION_PREF_STATUSES) { "STAFFEXP_NOTIFPREF_STATUS_INVALID" }
    return notificationPrefRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { StaffExpNotificationPrefDto.from(it) }
  }

  @Transactional
  fun createNotificationPref(
    hospitalId: UUID,
    req: StaffExpNotificationPrefRequest,
  ): StaffExpNotificationPrefDto {
    val channel = requiredText(req.channel, 40, "STAFFEXP_NOTIFPREF_CHANNEL_REQUIRED").uppercase()
    val eventType = requiredText(req.eventType, 80, "STAFFEXP_NOTIFPREF_EVENT_REQUIRED")
    val status = normalizeStatus(req.status, NOTIFICATION_PREF_STATUSES, "STAFFEXP_NOTIFPREF_STATUS_INVALID") ?: "ACTIVE"
    val saved =
      notificationPrefRepository.save(
        StaffExpNotificationPref(
          hospitalId = hospitalId,
          userId = req.userId,
          channel = channel,
          eventType = eventType,
          enabled = req.enabled ?: true,
          status = status,
        ),
      )
    return StaffExpNotificationPrefDto.from(saved)
  }

  @Transactional
  fun updateNotificationPrefStatus(
    id: UUID,
    hospitalId: UUID,
    req: StaffExpNotificationPrefStatusRequest,
  ): StaffExpNotificationPrefDto {
    val status =
      normalizeStatus(req.status, NOTIFICATION_PREF_STATUSES, "STAFFEXP_NOTIFPREF_STATUS_INVALID")
        ?: throw IllegalArgumentException("STAFFEXP_NOTIFPREF_STATUS_INVALID")
    val entity =
      notificationPrefRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("STAFFEXP_NOTIFPREF_NOT_FOUND")
    entity.status = status
    req.enabled?.let { entity.enabled = it }
    return StaffExpNotificationPrefDto.from(notificationPrefRepository.save(entity))
  }

  // --- Release notes -------------------------------------------------------
  @Transactional(readOnly = true)
  fun releaseNotes(
    hospitalId: UUID,
    status: String?,
  ): List<StaffExpReleaseNoteDto> {
    val st = optionalStatus(status)
    if (st != null) require(st in RELEASE_STATUSES) { "STAFFEXP_RELEASE_STATUS_INVALID" }
    return releaseNoteRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { StaffExpReleaseNoteDto.from(it) }
  }

  @Transactional
  fun createReleaseNote(
    hospitalId: UUID,
    req: StaffExpReleaseNoteRequest,
  ): StaffExpReleaseNoteDto {
    val version = requiredText(req.version, 40, "STAFFEXP_RELEASE_VERSION_REQUIRED")
    val title = requiredText(req.title, 200, "STAFFEXP_RELEASE_TITLE_REQUIRED")
    val status = normalizeStatus(req.status, RELEASE_STATUSES, "STAFFEXP_RELEASE_STATUS_INVALID") ?: "DRAFT"
    val now = Instant.now()
    val saved =
      releaseNoteRepository.save(
        StaffExpReleaseNote(
          hospitalId = hospitalId,
          version = version,
          title = title,
          body = req.body?.trim()?.ifEmpty { null },
          status = status,
          publishedAt = if (status == "PUBLISHED") now else null,
          createdAt = now,
          updatedAt = now,
        ),
      )
    if (status == "PUBLISHED") publishReleasePublished(saved)
    return StaffExpReleaseNoteDto.from(saved)
  }

  @Transactional
  fun updateReleaseNoteStatus(
    id: UUID,
    hospitalId: UUID,
    req: StaffExpStatusRequest,
  ): StaffExpReleaseNoteDto {
    val status =
      normalizeStatus(req.status, RELEASE_STATUSES, "STAFFEXP_RELEASE_STATUS_INVALID")
        ?: throw IllegalArgumentException("STAFFEXP_RELEASE_STATUS_INVALID")
    val entity =
      releaseNoteRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("STAFFEXP_RELEASE_NOT_FOUND")
    val wasPublished = entity.status == "PUBLISHED"
    entity.status = status
    entity.updatedAt = Instant.now()
    if (status == "PUBLISHED") {
      if (entity.publishedAt == null) entity.publishedAt = Instant.now()
    } else {
      entity.publishedAt = null
    }
    val saved = releaseNoteRepository.save(entity)
    if (status == "PUBLISHED" && !wasPublished) publishReleasePublished(saved)
    return StaffExpReleaseNoteDto.from(saved)
  }

  private fun publishReleasePublished(note: StaffExpReleaseNote) {
    publish(
      eventType = "staffexp.release_published",
      entityType = "release_note",
      entityId = note.id,
      hospitalId = note.hospitalId,
      payload =
        mapOf(
          "releaseNoteId" to note.id,
          "version" to note.version,
          "title" to note.title,
          "publishedAt" to note.publishedAt,
        ),
    )
  }

  // --- Shift handovers -----------------------------------------------------
  @Transactional(readOnly = true)
  fun shiftHandovers(
    hospitalId: UUID,
    status: String?,
  ): List<StaffExpShiftHandoverDto> {
    val st = optionalStatus(status)
    if (st != null) require(st in SHIFT_HANDOVER_STATUSES) { "STAFFEXP_HANDOVER_STATUS_INVALID" }
    return shiftHandoverRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { StaffExpShiftHandoverDto.from(it) }
  }

  @Transactional
  fun createShiftHandover(
    hospitalId: UUID,
    req: StaffExpShiftHandoverRequest,
  ): StaffExpShiftHandoverDto {
    val ward = requiredText(req.ward, 120, "STAFFEXP_HANDOVER_WARD_REQUIRED")
    val shift = requiredText(req.shift, 40, "STAFFEXP_HANDOVER_SHIFT_REQUIRED")
    val staffName = requiredText(req.staffName, 160, "STAFFEXP_HANDOVER_STAFF_REQUIRED")
    val status = normalizeStatus(req.status, SHIFT_HANDOVER_STATUSES, "STAFFEXP_HANDOVER_STATUS_INVALID") ?: "DRAFT"
    val saved =
      shiftHandoverRepository.save(
        StaffExpShiftHandover(
          hospitalId = hospitalId,
          ward = ward,
          shift = shift,
          staffName = staffName,
          notes = req.notes?.trim()?.ifEmpty { null },
          status = status,
          acceptedAt = if (status == "ACCEPTED") Instant.now() else null,
        ),
      )
    return StaffExpShiftHandoverDto.from(saved)
  }

  @Transactional
  fun updateShiftHandoverStatus(
    id: UUID,
    hospitalId: UUID,
    req: StaffExpShiftHandoverStatusRequest,
  ): StaffExpShiftHandoverDto {
    val status =
      normalizeStatus(req.status, SHIFT_HANDOVER_STATUSES, "STAFFEXP_HANDOVER_STATUS_INVALID")
        ?: throw IllegalArgumentException("STAFFEXP_HANDOVER_STATUS_INVALID")
    val entity =
      shiftHandoverRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("STAFFEXP_HANDOVER_NOT_FOUND")
    entity.status = status
    if (status == "ACCEPTED") {
      req.acceptedBy?.let { entity.acceptedBy = it }
      if (entity.acceptedAt == null) entity.acceptedAt = Instant.now()
    } else {
      entity.acceptedAt = null
    }
    return StaffExpShiftHandoverDto.from(shiftHandoverRepository.save(entity))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val cockpits = cockpitRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val courses = courseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val assignments = assignmentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val superUsers = superUserRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val tickets = ticketRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val savedViews = savedViewRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val articles = helpArticleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val tours = tourRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val prefs = notificationPrefRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val releases = releaseNoteRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val handovers = shiftHandoverRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeCockpits" to cockpits.count { it.status == "ACTIVE" },
      "activeCourses" to courses.count { it.status == "ACTIVE" },
      "completedAssignments" to assignments.count { it.status == "COMPLETED" },
      "certifiedSuperUsers" to superUsers.count { it.status == "CERTIFIED" },
      "openTickets" to tickets.count { it.status == "OPEN" || it.status == "IN_PROGRESS" },
      "breachedTickets" to tickets.count { it.status == "BREACHED" },
      "activeSavedViews" to savedViews.count { it.status == "ACTIVE" },
      "publishedHelpArticles" to articles.count { it.status == "PUBLISHED" },
      "activeGuidedTours" to tours.count { it.status == "ACTIVE" },
      "activeNotificationPrefs" to prefs.count { it.status == "ACTIVE" },
      "publishedReleaseNotes" to releases.count { it.status == "PUBLISHED" },
      "pendingShiftHandovers" to handovers.count { it.status == "DRAFT" },
    )
  }

  // --- Helpers -------------------------------------------------------------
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
        source = "staffexp",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  private fun optionalStatus(raw: String?): String? = raw?.trim()?.uppercase()?.ifEmpty { null }

  private fun normalizeStatus(
    raw: String?,
    allowed: Set<String>,
    code: String,
  ): String? {
    val status = optionalStatus(raw) ?: return null
    require(status in allowed) { code }
    return status
  }

  private fun requiredText(
    raw: String?,
    maxLength: Int,
    code: String,
  ): String {
    val value = raw?.trim().orEmpty()
    require(value.isNotEmpty() && value.length <= maxLength) { code }
    return value
  }

  private fun optionalText(
    raw: String?,
    maxLength: Int,
  ): String? = raw?.trim()?.take(maxLength)?.ifEmpty { null }

  private fun validScore(score: Int?): Int? {
    if (score == null) return null
    require(score in 0..100) { "STAFFEXP_ASSIGNMENT_SCORE_INVALID" }
    return score
  }
}
