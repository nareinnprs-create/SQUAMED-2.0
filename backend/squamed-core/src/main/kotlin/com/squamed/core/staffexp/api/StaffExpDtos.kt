package com.squamed.core.staffexp.api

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
import java.time.Instant
import java.util.UUID

data class StaffExpCockpitDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val roleCode: String,
  val name: String,
  val landingPath: String?,
  val widgets: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: StaffExpRoleCockpit) = StaffExpCockpitDto(e.id, e.hospitalId, e.roleCode, e.name, e.landingPath, e.widgets, e.status, e.createdAt, e.updatedAt)
  }
}

data class StaffExpCockpitRequest(
  val roleCode: String? = null,
  val name: String? = null,
  val landingPath: String? = null,
  val widgets: String? = null,
  val status: String? = null,
)

data class StaffExpCourseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val courseCode: String,
  val title: String,
  val roleCode: String?,
  val durationMinutes: Int?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: StaffExpTrainingCourse) =
      StaffExpCourseDto(e.id, e.hospitalId, e.courseCode, e.title, e.roleCode, e.durationMinutes, e.status, e.createdAt, e.updatedAt)
  }
}

data class StaffExpCourseRequest(
  val courseCode: String? = null,
  val title: String? = null,
  val roleCode: String? = null,
  val durationMinutes: Int? = null,
  val status: String? = null,
)

data class StaffExpAssignmentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val courseId: UUID?,
  val staffName: String,
  val status: String,
  val scorePct: Int?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: StaffExpTrainingAssignment) =
      StaffExpAssignmentDto(e.id, e.hospitalId, e.courseId, e.staffName, e.status, e.scorePct, e.completedAt, e.createdAt, e.updatedAt)
  }
}

data class StaffExpAssignmentRequest(
  val courseId: UUID? = null,
  val staffName: String? = null,
  val status: String? = null,
  val scorePct: Int? = null,
)

data class StaffExpAssignmentStatusRequest(
  val status: String? = null,
  val scorePct: Int? = null,
)

data class StaffExpSuperUserDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffName: String,
  val roleCode: String,
  val status: String,
  val certifiedBy: UUID?,
  val certifiedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: StaffExpSuperUserCert) =
      StaffExpSuperUserDto(e.id, e.hospitalId, e.staffName, e.roleCode, e.status, e.certifiedBy, e.certifiedAt, e.createdAt, e.updatedAt)
  }
}

data class StaffExpSuperUserRequest(
  val staffName: String? = null,
  val roleCode: String? = null,
  val status: String? = null,
  val certifiedBy: UUID? = null,
)

data class StaffExpSuperUserStatusRequest(
  val status: String? = null,
  val certifiedBy: UUID? = null,
)

data class StaffExpTicketDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ticketNo: String,
  val subject: String,
  val priority: String,
  val slaHours: Int?,
  val dueAt: Instant?,
  val status: String,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: StaffExpSupportTicket) =
      StaffExpTicketDto(e.id, e.hospitalId, e.ticketNo, e.subject, e.priority, e.slaHours, e.dueAt, e.status, e.resolvedAt, e.createdAt, e.updatedAt)
  }
}

data class StaffExpTicketRequest(
  val ticketNo: String? = null,
  val subject: String? = null,
  val priority: String? = null,
  val slaHours: Int? = null,
  val dueAt: Instant? = null,
  val status: String? = null,
)

data class StaffExpSavedViewDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val moduleCode: String,
  val name: String,
  val filterJson: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: StaffExpSavedView) = StaffExpSavedViewDto(e.id, e.hospitalId, e.userId, e.moduleCode, e.name, e.filterJson, e.status, e.createdAt, e.updatedAt)
  }
}

data class StaffExpSavedViewRequest(
  val userId: UUID? = null,
  val moduleCode: String? = null,
  val name: String? = null,
  val filterJson: String? = null,
  val status: String? = null,
)

data class StaffExpHelpArticleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val slug: String,
  val title: String,
  val body: String?,
  val languageCode: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: StaffExpHelpArticle) = StaffExpHelpArticleDto(e.id, e.hospitalId, e.slug, e.title, e.body, e.languageCode, e.status, e.createdAt, e.updatedAt)
  }
}

data class StaffExpHelpArticleRequest(
  val slug: String? = null,
  val title: String? = null,
  val body: String? = null,
  val languageCode: String? = null,
  val status: String? = null,
)

data class StaffExpGuidedTourDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val tourCode: String,
  val roleCode: String?,
  val stepsJson: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: StaffExpGuidedTour) = StaffExpGuidedTourDto(e.id, e.hospitalId, e.tourCode, e.roleCode, e.stepsJson, e.status, e.createdAt, e.updatedAt)
  }
}

data class StaffExpGuidedTourRequest(
  val tourCode: String? = null,
  val roleCode: String? = null,
  val stepsJson: String? = null,
  val status: String? = null,
)

data class StaffExpNotificationPrefDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val channel: String,
  val eventType: String,
  val enabled: Boolean,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: StaffExpNotificationPref) =
      StaffExpNotificationPrefDto(e.id, e.hospitalId, e.userId, e.channel, e.eventType, e.enabled, e.status, e.createdAt, e.updatedAt)
  }
}

data class StaffExpNotificationPrefRequest(
  val userId: UUID? = null,
  val channel: String? = null,
  val eventType: String? = null,
  val enabled: Boolean? = null,
  val status: String? = null,
)

data class StaffExpNotificationPrefStatusRequest(
  val status: String? = null,
  val enabled: Boolean? = null,
)

data class StaffExpReleaseNoteDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val version: String,
  val title: String,
  val body: String?,
  val status: String,
  val publishedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: StaffExpReleaseNote) = StaffExpReleaseNoteDto(e.id, e.hospitalId, e.version, e.title, e.body, e.status, e.publishedAt, e.createdAt, e.updatedAt)
  }
}

data class StaffExpReleaseNoteRequest(
  val version: String? = null,
  val title: String? = null,
  val body: String? = null,
  val status: String? = null,
)

data class StaffExpShiftHandoverDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ward: String,
  val shift: String,
  val staffName: String,
  val notes: String?,
  val status: String,
  val acceptedBy: UUID?,
  val acceptedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: StaffExpShiftHandover) =
      StaffExpShiftHandoverDto(e.id, e.hospitalId, e.ward, e.shift, e.staffName, e.notes, e.status, e.acceptedBy, e.acceptedAt, e.createdAt, e.updatedAt)
  }
}

data class StaffExpShiftHandoverRequest(
  val ward: String? = null,
  val shift: String? = null,
  val staffName: String? = null,
  val notes: String? = null,
  val status: String? = null,
)

data class StaffExpShiftHandoverStatusRequest(
  val status: String? = null,
  val acceptedBy: UUID? = null,
)

data class StaffExpStatusRequest(
  val status: String? = null,
)
