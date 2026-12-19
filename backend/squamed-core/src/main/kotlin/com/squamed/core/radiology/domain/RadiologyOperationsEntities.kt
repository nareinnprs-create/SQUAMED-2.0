package com.squamed.core.radiology.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "radiation_dose", schema = "radiology")
class RadiationDoseRecord(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "order_id", nullable = false)
  var orderId: UUID,
  @Column(name = "study_id")
  var studyId: UUID? = null,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "modality", nullable = false, length = 16)
  var modality: String,
  @Column(name = "body_part", length = 80)
  var bodyPart: String? = null,
  @Column(name = "dose_length_product")
  var doseLengthProduct: BigDecimal? = null,
  @Column(name = "ctdi_vol")
  var ctdiVol: BigDecimal? = null,
  @Column(name = "dose_area_product")
  var doseAreaProduct: BigDecimal? = null,
  @Column(name = "entrance_skin_dose")
  var entranceSkinDose: BigDecimal? = null,
  @Column(name = "effective_dose")
  var effectiveDose: BigDecimal? = null,
  @Column(name = "exposure_count", nullable = false)
  var exposureCount: Int = 1,
  @Column(name = "acquisition_datetime", nullable = false)
  var acquisitionDatetime: Instant = Instant.now(),
  @Column(name = "recorded_by")
  var recordedBy: UUID? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "dicom_config", schema = "radiology")
class DicomConfigRecord(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  /** PACS | MWL | DICOM */
  @Column(name = "config_type", nullable = false, length = 10)
  var configType: String,
  @Column(name = "name", nullable = false, length = 120)
  var name: String,
  @Column(name = "ae_title", nullable = false, length = 16)
  var aeTitle: String,
  @Column(name = "host", nullable = false, length = 120)
  var host: String,
  @Column(name = "port", nullable = false)
  var port: Int,
  @Column(name = "tls_enabled", nullable = false)
  var tlsEnabled: Boolean = false,
  @Column(name = "pacs_url", length = 500)
  var pacsUrl: String? = null,
  @Column(name = "mwl_enabled", nullable = false)
  var mwlEnabled: Boolean = true,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "teleradiology_assignment", schema = "radiology")
class TeleradiologyAssignment(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "order_id", nullable = false)
  var orderId: UUID,
  @Column(name = "assigned_to", nullable = false)
  var assignedTo: UUID,
  @Column(name = "assigned_by")
  var assignedBy: UUID? = null,
  @Column(name = "assigned_at", nullable = false)
  var assignedAt: Instant = Instant.now(),
  /** ASSIGNED | ACCEPTED | IN_PROGRESS | COMPLETED | CANCELLED */
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ASSIGNED",
  @Column(name = "remote_organization", length = 200)
  var remoteOrganization: String? = null,
  @Column(name = "due_at")
  var dueAt: Instant? = null,
  @Column(name = "accepted_at")
  var acceptedAt: Instant? = null,
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
  @Column(name = "status_note", length = 400)
  var statusNote: String? = null,
) : BaseEntity()
