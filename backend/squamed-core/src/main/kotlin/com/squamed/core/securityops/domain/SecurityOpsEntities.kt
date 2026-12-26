package com.squamed.core.securityops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "vulnerability_finding", schema = "securityops")
class VulnerabilityFinding(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "scan_type", nullable = false, length = 20)
  var scanType: String,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "severity", nullable = false, length = 10)
  var severity: String = "MEDIUM",
  @Column(name = "asset", length = 255)
  var asset: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "found_at", nullable = false)
  var foundAt: Instant = Instant.now(),
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "owner", length = 200)
  var owner: String? = null,
  @Column(name = "remediation", columnDefinition = "text")
  var remediation: String? = null,
  @Column(name = "evidence_reference", length = 255)
  var evidenceReference: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "security_incident", schema = "securityops")
class SecurityIncident(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "incident_type", nullable = false, length = 30)
  var incidentType: String,
  @Column(name = "severity", nullable = false, length = 10)
  var severity: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "detected_at", nullable = false)
  var detectedAt: Instant = Instant.now(),
  @Column(name = "contained_at")
  var containedAt: Instant? = null,
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
  @Column(name = "affected_records")
  var affectedRecords: Int? = null,
  @Column(name = "dpdp_notified", nullable = false)
  var dpdpNotified: Boolean = false,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "access_review", schema = "securityops")
class AccessReview(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "review_period", nullable = false, length = 60)
  var reviewPeriod: String,
  @Column(name = "scope", columnDefinition = "text")
  var scope: String? = null,
  @Column(name = "reviewer", length = 200)
  var reviewer: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "findings", columnDefinition = "text")
  var findings: String? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "key_rotation", schema = "securityops")
class KeyRotation(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "key_name", nullable = false, length = 200)
  var keyName: String,
  @Column(name = "key_type", nullable = false, length = 20)
  var keyType: String,
  @Column(name = "last_rotated_at")
  var lastRotatedAt: Instant? = null,
  @Column(name = "next_rotation_due")
  var nextRotationDue: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CURRENT",
  @Column(name = "owner", length = 200)
  var owner: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "dr_drill", schema = "securityops")
class DrDrill(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "drill_type", nullable = false, length = 30)
  var drillType: String,
  @Column(name = "scheduled_date")
  var scheduledDate: LocalDate? = null,
  @Column(name = "executed_date")
  var executedDate: LocalDate? = null,
  @Column(name = "rpo_minutes")
  var rpoMinutes: Int? = null,
  @Column(name = "rto_minutes")
  var rtoMinutes: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCHEDULED",
  @Column(name = "findings", columnDefinition = "text")
  var findings: String? = null,
  @Column(name = "evidence_reference", length = 255)
  var evidenceReference: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "data_residency_attestation", schema = "securityops")
class DataResidencyAttestation(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "region", nullable = false, length = 80)
  var region: String,
  @Column(name = "cloud_provider", length = 120)
  var cloudProvider: String? = null,
  @Column(name = "data_categories", columnDefinition = "text")
  var dataCategories: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REVIEW",
  @Column(name = "attested_by", length = 200)
  var attestedBy: String? = null,
  @Column(name = "attested_at")
  var attestedAt: Instant? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "evidence_reference", length = 255)
  var evidenceReference: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()
