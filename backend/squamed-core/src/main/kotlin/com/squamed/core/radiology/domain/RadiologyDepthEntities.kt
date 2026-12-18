package com.squamed.core.radiology.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "report_template", schema = "radiology")
class RadiologyReportTemplate(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "code", nullable = false, length = 40)
  var code: String,
  @Column(name = "name", nullable = false, length = 120)
  var name: String,
  @Column(name = "modality", length = 16)
  var modality: String? = null,
  @Column(name = "body_part", length = 80)
  var bodyPart: String? = null,
  @Column(name = "findings_template", nullable = false, columnDefinition = "TEXT")
  var findingsTemplate: String = "",
  @Column(name = "impression_template", nullable = false, columnDefinition = "TEXT")
  var impressionTemplate: String = "",
  @Column(name = "default_icd_codes", length = 200)
  var defaultIcdCodes: String? = null,
  @Column(name = "default_snomed_codes", length = 200)
  var defaultSnomedCodes: String? = null,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "critical_finding_ack", schema = "radiology")
class RadiologyCriticalFindingAck(
  @Column(name = "critical_finding_id", nullable = false)
  var criticalFindingId: UUID,
  @Column(name = "actor_id")
  var actorId: UUID? = null,
  @Column(name = "note", length = 400)
  var note: String? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : BaseEntity()
