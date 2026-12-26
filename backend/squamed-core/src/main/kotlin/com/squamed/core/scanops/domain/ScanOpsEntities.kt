package com.squamed.core.scanops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "scanner_device", schema = "scanops")
class ScanOpsScannerDevice(
  hospitalId: UUID,
  @Column(name = "device_code", nullable = false, length = 80)
  var deviceCode: String,
  @Column(name = "location", length = 160)
  var location: String? = null,
  @Column(name = "scanner_type", nullable = false, length = 20)
  var scannerType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "barcode_scan", schema = "scanops")
class ScanOpsBarcodeScan(
  hospitalId: UUID,
  @Column(name = "scanner_id")
  var scannerId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "scan_type", nullable = false, length = 20)
  var scanType: String,
  @Column(name = "scanned_code", nullable = false, length = 200)
  var scannedCode: String,
  @Column(name = "result", nullable = false, length = 20)
  var result: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "scanned_by")
  var scannedBy: UUID? = null,
  @Column(name = "scanned_at", nullable = false)
  var scannedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "label_template", schema = "scanops")
class ScanOpsLabelTemplate(
  hospitalId: UUID,
  @Column(name = "template_code", nullable = false, length = 80)
  var templateCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "label_type", nullable = false, length = 20)
  var labelType: String,
  @Column(name = "format", nullable = false, length = 20)
  var format: String = "ZPL",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "label_print_job", schema = "scanops")
class ScanOpsLabelPrintJob(
  hospitalId: UUID,
  @Column(name = "template_id")
  var templateId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "reference_ref", length = 160)
  var referenceRef: String? = null,
  @Column(name = "copies", nullable = false)
  var copies: Int = 1,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "printed_by")
  var printedBy: UUID? = null,
  @Column(name = "printed_at")
  var printedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "wristband_print", schema = "scanops")
class ScanOpsWristbandPrint(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "band_code", nullable = false, length = 120)
  var bandCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PRINTED",
  @Column(name = "printed_at", nullable = false)
  var printedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "specimen_label", schema = "scanops")
class ScanOpsSpecimenLabel(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "specimen_ref", nullable = false, length = 160)
  var specimenRef: String,
  @Column(name = "barcode", nullable = false, length = 160)
  var barcode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PRINTED",
  @Column(name = "printed_at", nullable = false)
  var printedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "statutory_print", schema = "scanops")
class ScanOpsStatutoryPrint(
  hospitalId: UUID,
  @Column(name = "print_type", nullable = false, length = 20)
  var printType: String,
  @Column(name = "reference_ref", length = 160)
  var referenceRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "printed_at")
  var printedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
