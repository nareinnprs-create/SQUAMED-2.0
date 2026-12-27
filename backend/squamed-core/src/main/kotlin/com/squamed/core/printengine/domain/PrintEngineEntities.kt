package com.squamed.core.printengine.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "print_template", schema = "printengine")
class PrintEngineTemplate(
  hospitalId: UUID,
  @Column(name = "template_code", nullable = false, length = 80)
  var templateCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "print_type", nullable = false, length = 20)
  var printType: String,
  @Column(name = "paper_size", nullable = false, length = 20)
  var paperSize: String = "A4",
  @Column(name = "body_html", columnDefinition = "text")
  var bodyHtml: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "print_job", schema = "printengine")
class PrintEngineJob(
  hospitalId: UUID,
  @Column(name = "template_code", nullable = false, length = 80)
  var templateCode: String,
  @Column(name = "reference_ref", length = 160)
  var referenceRef: String? = null,
  @Column(name = "payload_json", columnDefinition = "text")
  var payloadJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "file_ref", length = 200)
  var fileRef: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "statutory_print_library", schema = "printengine")
class PrintEngineStatutoryItem(
  hospitalId: UUID,
  @Column(name = "print_code", nullable = false, length = 40)
  var printCode: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "scheduled_report", schema = "printengine")
class PrintEngineScheduledReport(
  hospitalId: UUID,
  @Column(name = "report_code", nullable = false, length = 80)
  var reportCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "cron_expr", length = 100)
  var cronExpr: String? = null,
  @Column(name = "format", nullable = false, length = 20)
  var format: String = "PDF",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "last_run_at")
  var lastRunAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "report_run", schema = "printengine")
class PrintEngineReportRun(
  hospitalId: UUID,
  @Column(name = "scheduled_report_id")
  var scheduledReportId: UUID? = null,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "output_ref", length = 200)
  var outputRef: String? = null,
  @Column(name = "ran_at", nullable = false)
  var ranAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mis_export", schema = "printengine")
class PrintEngineMisExport(
  hospitalId: UUID,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "payload_json", columnDefinition = "text")
  var payloadJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "GENERATED",
  @Column(name = "generated_at", nullable = false)
  var generatedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
