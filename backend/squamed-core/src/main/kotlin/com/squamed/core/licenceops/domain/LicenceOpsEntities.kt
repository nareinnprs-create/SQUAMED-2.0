package com.squamed.core.licenceops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "hospital_licence", schema = "licenceops")
class HospitalLicence(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "licence_type", nullable = false, length = 30)
  var licenceType: String,
  @Column(name = "licence_number", nullable = false, length = 120)
  var licenceNumber: String,
  @Column(name = "issuing_authority", length = 200)
  var issuingAuthority: String? = null,
  @Column(name = "valid_from")
  var validFrom: LocalDate? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "VALID",
  @Column(name = "document_reference", length = 255)
  var documentReference: String? = null,
  @Column(name = "verified_by")
  var verifiedBy: UUID? = null,
  @Column(name = "verified_at")
  var verifiedAt: Instant? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "inspection_record", schema = "licenceops")
class InspectionRecord(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "inspection_type", nullable = false, length = 20)
  var inspectionType: String,
  @Column(name = "scheduled_date")
  var scheduledDate: LocalDate? = null,
  @Column(name = "conducted_date")
  var conductedDate: LocalDate? = null,
  @Column(name = "inspector_name", length = 200)
  var inspectorName: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCHEDULED",
  @Column(name = "score", precision = 6, scale = 2)
  var score: BigDecimal? = null,
  @Column(name = "findings", columnDefinition = "text")
  var findings: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "inspection_action", schema = "licenceops")
class InspectionAction(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "inspection_id", nullable = false)
  var inspectionId: UUID,
  @Column(name = "finding", nullable = false, columnDefinition = "text")
  var finding: String,
  @Column(name = "severity", nullable = false, length = 10)
  var severity: String = "MEDIUM",
  @Column(name = "corrective_action", columnDefinition = "text")
  var correctiveAction: String? = null,
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
  @Column(name = "evidence_reference", length = 255)
  var evidenceReference: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "compliance_evidence", schema = "licenceops")
class ComplianceEvidence(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "licence_id")
  var licenceId: UUID? = null,
  @Column(name = "inspection_id")
  var inspectionId: UUID? = null,
  @Column(name = "evidence_type", nullable = false, length = 60)
  var evidenceType: String,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "file_reference", length = 255)
  var fileReference: String? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()
