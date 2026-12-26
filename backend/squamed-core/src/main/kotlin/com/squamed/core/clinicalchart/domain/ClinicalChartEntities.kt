package com.squamed.core.clinicalchart.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "chart_note", schema = "clinicalchart")
class ClinChartNote(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "note_type", nullable = false, length = 20)
  var noteType: String,
  @Column(name = "specialty", length = 120)
  var specialty: String? = null,
  @Column(name = "content", columnDefinition = "text")
  var content: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "authored_by")
  var authoredBy: UUID? = null,
  @Column(name = "authored_at", nullable = false)
  var authoredAt: Instant = Instant.now(),
  @Column(name = "signed_by")
  var signedBy: UUID? = null,
  @Column(name = "signed_at")
  var signedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "clinical_order", schema = "clinicalchart")
class ClinChartOrder(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "order_type", nullable = false, length = 20)
  var orderType: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "details", columnDefinition = "text")
  var details: String? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "ROUTINE",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ORDERED",
  @Column(name = "ordered_by")
  var orderedBy: UUID? = null,
  @Column(name = "ordered_at", nullable = false)
  var orderedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_alert", schema = "clinicalchart")
class ClinChartAlert(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "alert_type", nullable = false, length = 20)
  var alertType: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "care_team_member", schema = "clinicalchart")
class ClinChartCareTeamMember(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "staff_id")
  var staffId: UUID? = null,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "role_code", nullable = false, length = 40)
  var roleCode: String,
  @Column(name = "specialty", length = 120)
  var specialty: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "chart_document", schema = "clinicalchart")
class ClinChartDocument(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "document_type", nullable = false, length = 40)
  var documentType: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "reference_ref", length = 160)
  var referenceRef: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "AVAILABLE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "discharge_checklist", schema = "clinicalchart")
class ClinChartDischargeChecklist(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "completed", nullable = false)
  var completed: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "referral_letter", schema = "clinicalchart")
class ClinChartReferralLetter(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "referred_to", nullable = false, length = 200)
  var referredTo: String,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
