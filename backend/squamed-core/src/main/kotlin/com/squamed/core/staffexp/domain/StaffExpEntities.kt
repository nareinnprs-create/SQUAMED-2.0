package com.squamed.core.staffexp.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.UuidGenerator
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "role_cockpit_config", schema = "staffexp")
class StaffExpRoleCockpit(
  hospitalId: UUID,
  @Column(name = "role_code", nullable = false, length = 60)
  var roleCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "landing_path", length = 240)
  var landingPath: String? = null,
  @Column(name = "widgets", columnDefinition = "text")
  var widgets: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "training_course", schema = "staffexp")
class StaffExpTrainingCourse(
  hospitalId: UUID,
  @Column(name = "course_code", nullable = false, length = 60)
  var courseCode: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "role_code", length = 60)
  var roleCode: String? = null,
  @Column(name = "duration_minutes")
  var durationMinutes: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "training_assignment", schema = "staffexp")
class StaffExpTrainingAssignment(
  hospitalId: UUID,
  @Column(name = "course_id")
  var courseId: UUID? = null,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ASSIGNED",
  @Column(name = "score_pct")
  var scorePct: Int? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "super_user_certification", schema = "staffexp")
class StaffExpSuperUserCert(
  hospitalId: UUID,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "role_code", nullable = false, length = 60)
  var roleCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "certified_by")
  var certifiedBy: UUID? = null,
  @Column(name = "certified_at")
  var certifiedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "support_ticket", schema = "staffexp")
class StaffExpSupportTicket(
  hospitalId: UUID,
  @Column(name = "ticket_no", nullable = false, length = 60)
  var ticketNo: String,
  @Column(name = "subject", nullable = false, length = 200)
  var subject: String,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "MEDIUM",
  @Column(name = "sla_hours")
  var slaHours: Int? = null,
  @Column(name = "due_at")
  var dueAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "saved_view", schema = "staffexp")
class StaffExpSavedView(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "module_code", nullable = false, length = 60)
  var moduleCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "filter_json", columnDefinition = "text")
  var filterJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "help_article", schema = "staffexp")
class StaffExpHelpArticle(
  hospitalId: UUID,
  @Column(name = "slug", nullable = false, length = 160)
  var slug: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "body", columnDefinition = "text")
  var body: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PUBLISHED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "guided_tour", schema = "staffexp")
class StaffExpGuidedTour(
  hospitalId: UUID,
  @Column(name = "tour_code", nullable = false, length = 60)
  var tourCode: String,
  @Column(name = "role_code", length = 60)
  var roleCode: String? = null,
  @Column(name = "steps_json", columnDefinition = "text")
  var stepsJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "notification_preference", schema = "staffexp")
class StaffExpNotificationPref(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "channel", nullable = false, length = 40)
  var channel: String,
  @Column(name = "event_type", nullable = false, length = 80)
  var eventType: String,
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

// Standalone (not HospitalScopedEntity): table has a business `version` column that collides with the optimistic-lock column.
@Entity
@Table(name = "release_note", schema = "staffexp")
class StaffExpReleaseNote(
  @Id
  @GeneratedValue
  @UuidGenerator
  @Column(name = "id", updatable = false, nullable = false)
  var id: UUID? = null,
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "release_version", nullable = false, length = 40)
  var version: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "body", columnDefinition = "text")
  var body: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "published_at")
  var publishedAt: Instant? = null,
  @Column(name = "created_at", nullable = false)
  var createdAt: Instant = Instant.now(),
  @Column(name = "updated_at", nullable = false)
  var updatedAt: Instant = Instant.now(),
  @Column(name = "created_by")
  var createdBy: UUID? = null,
  @Column(name = "updated_by")
  var updatedBy: UUID? = null,
)

@Entity
@Table(name = "shift_handover_note", schema = "staffexp")
class StaffExpShiftHandover(
  hospitalId: UUID,
  @Column(name = "ward", nullable = false, length = 120)
  var ward: String,
  @Column(name = "shift", nullable = false, length = 40)
  var shift: String,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "accepted_by")
  var acceptedBy: UUID? = null,
  @Column(name = "accepted_at")
  var acceptedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
