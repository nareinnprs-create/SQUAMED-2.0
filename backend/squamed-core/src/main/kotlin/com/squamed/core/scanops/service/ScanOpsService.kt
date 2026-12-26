package com.squamed.core.scanops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.scanops.api.BarcodeScanDto
import com.squamed.core.scanops.api.BarcodeScanRequest
import com.squamed.core.scanops.api.LabelPrintJobDto
import com.squamed.core.scanops.api.LabelPrintJobRequest
import com.squamed.core.scanops.api.LabelTemplateDto
import com.squamed.core.scanops.api.LabelTemplateRequest
import com.squamed.core.scanops.api.ScanOpsStatusRequest
import com.squamed.core.scanops.api.ScannerDeviceDto
import com.squamed.core.scanops.api.ScannerDeviceRequest
import com.squamed.core.scanops.api.SpecimenLabelDto
import com.squamed.core.scanops.api.SpecimenLabelRequest
import com.squamed.core.scanops.api.StatutoryPrintDto
import com.squamed.core.scanops.api.StatutoryPrintRequest
import com.squamed.core.scanops.api.WristbandPrintDto
import com.squamed.core.scanops.api.WristbandPrintRequest
import com.squamed.core.scanops.domain.ScanOpsBarcodeScan
import com.squamed.core.scanops.domain.ScanOpsLabelPrintJob
import com.squamed.core.scanops.domain.ScanOpsLabelTemplate
import com.squamed.core.scanops.domain.ScanOpsScannerDevice
import com.squamed.core.scanops.domain.ScanOpsSpecimenLabel
import com.squamed.core.scanops.domain.ScanOpsStatutoryPrint
import com.squamed.core.scanops.domain.ScanOpsWristbandPrint
import com.squamed.core.scanops.repository.ScanOpsBarcodeScanRepository
import com.squamed.core.scanops.repository.ScanOpsLabelPrintJobRepository
import com.squamed.core.scanops.repository.ScanOpsLabelTemplateRepository
import com.squamed.core.scanops.repository.ScanOpsScannerDeviceRepository
import com.squamed.core.scanops.repository.ScanOpsSpecimenLabelRepository
import com.squamed.core.scanops.repository.ScanOpsStatutoryPrintRepository
import com.squamed.core.scanops.repository.ScanOpsWristbandPrintRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class ScanOpsService(
  private val scannerRepository: ScanOpsScannerDeviceRepository,
  private val scanRepository: ScanOpsBarcodeScanRepository,
  private val templateRepository: ScanOpsLabelTemplateRepository,
  private val printJobRepository: ScanOpsLabelPrintJobRepository,
  private val wristbandRepository: ScanOpsWristbandPrintRepository,
  private val specimenRepository: ScanOpsSpecimenLabelRepository,
  private val statutoryRepository: ScanOpsStatutoryPrintRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val SCANNER_TYPES = setOf("BARCODE", "QR", "RFID", "BCMA")
    val SCANNER_STATUSES = setOf("ACTIVE", "INACTIVE")
    val SCAN_TYPES = setOf("WRISTBAND", "SPECIMEN", "DRUG", "IMPLANT", "PASS")
    val SCAN_RESULTS = setOf("MATCH", "MISMATCH", "UNKNOWN")
    val SCAN_STATUSES = setOf("RECORDED", "VERIFIED", "MISMATCH")
    val LABEL_TYPES = setOf("WRISTBAND", "SPECIMEN", "DRUG", "IMPLANT", "STATUTORY")
    val TEMPLATE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val PRINT_JOB_STATUSES = setOf("QUEUED", "PRINTED", "FAILED")
    val WRISTBAND_STATUSES = setOf("PRINTED", "VOID")
    val SPECIMEN_STATUSES = setOf("PRINTED", "VOID")
    val STATUTORY_TYPES = setOf("MLC", "PCPNDT", "BMW", "NDPS", "AERB", "BIRTH_DEATH")
    val STATUTORY_STATUSES = setOf("QUEUED", "PRINTED", "FAILED")
  }

  // --- Scanners ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun scanners(
    hospitalId: UUID,
    status: String?,
    scannerType: String?,
  ): List<ScannerDeviceDto> {
    val st = normalize(status)
    if (st != null) require(st in SCANNER_STATUSES) { "SCANOPS_SCANNER_STATUS_INVALID" }
    val type = normalize(scannerType)
    if (type != null) require(type in SCANNER_TYPES) { "SCANOPS_SCANNER_TYPE_INVALID" }
    return scannerRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.scannerType == type }
      .map { ScannerDeviceDto.from(it) }
  }

  @Transactional
  fun createScanner(
    hospitalId: UUID,
    req: ScannerDeviceRequest,
  ): ScannerDeviceDto {
    val deviceCode = req.deviceCode?.trim().orEmpty()
    require(deviceCode.isNotEmpty() && deviceCode.length <= 80) { "SCANOPS_SCANNER_CODE_INVALID" }
    val type = normalize(req.scannerType).orEmpty()
    require(type in SCANNER_TYPES) { "SCANOPS_SCANNER_TYPE_INVALID" }
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in SCANNER_STATUSES) { "SCANOPS_SCANNER_STATUS_INVALID" }
    val saved =
      scannerRepository.save(
        ScanOpsScannerDevice(
          hospitalId = hospitalId,
          deviceCode = deviceCode,
          location =
            req.location
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          scannerType = type,
          status = status,
        ),
      )
    return ScannerDeviceDto.from(saved)
  }

  @Transactional
  fun updateScannerStatus(
    id: UUID,
    hospitalId: UUID,
    req: ScanOpsStatusRequest,
  ): ScannerDeviceDto {
    val status = normalize(req.status).orEmpty()
    require(status in SCANNER_STATUSES) { "SCANOPS_SCANNER_STATUS_INVALID" }
    val scanner =
      scannerRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SCANOPS_SCANNER_NOT_FOUND")
    scanner.status = status
    return ScannerDeviceDto.from(scannerRepository.save(scanner))
  }

  // --- Scans ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun scans(
    hospitalId: UUID,
    status: String?,
    scanType: String?,
    patientId: UUID?,
  ): List<BarcodeScanDto> {
    val st = normalize(status)
    if (st != null) require(st in SCAN_STATUSES) { "SCANOPS_SCAN_STATUS_INVALID" }
    val type = normalize(scanType)
    if (type != null) require(type in SCAN_TYPES) { "SCANOPS_SCAN_TYPE_INVALID" }
    return scanRepository
      .findByHospitalIdOrderByScannedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.scanType == type }
      .filter { patientId == null || it.patientId == patientId }
      .map { BarcodeScanDto.from(it) }
  }

  @Transactional
  fun createScan(
    hospitalId: UUID,
    req: BarcodeScanRequest,
  ): BarcodeScanDto {
    val scanType = normalize(req.scanType).orEmpty()
    require(scanType in SCAN_TYPES) { "SCANOPS_SCAN_TYPE_INVALID" }
    val scannedCode = req.scannedCode?.trim().orEmpty()
    require(scannedCode.isNotEmpty() && scannedCode.length <= 200) { "SCANOPS_SCAN_CODE_INVALID" }
    req.scannerId?.let {
      scannerRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("SCANOPS_SCANNER_NOT_FOUND")
    }
    req.patientId?.let { findPatient(hospitalId, it) }
    val result = normalize(req.result) ?: if (req.patientId != null) "MATCH" else "UNKNOWN"
    require(result in SCAN_RESULTS) { "SCANOPS_SCAN_RESULT_INVALID" }
    val status = normalize(req.status) ?: "RECORDED"
    require(status in SCAN_STATUSES) { "SCANOPS_SCAN_STATUS_INVALID" }
    val saved =
      scanRepository.save(
        ScanOpsBarcodeScan(
          hospitalId = hospitalId,
          scannerId = req.scannerId,
          patientId = req.patientId,
          scanType = scanType,
          scannedCode = scannedCode,
          result = result,
          status = status,
          scannedBy = req.scannedBy,
          scannedAt = Instant.now(),
        ),
      )
    if (result == "MISMATCH" || status == "MISMATCH") publishScanMismatch(saved)
    return BarcodeScanDto.from(saved)
  }

  @Transactional
  fun updateScanStatus(
    id: UUID,
    hospitalId: UUID,
    req: ScanOpsStatusRequest,
  ): BarcodeScanDto {
    val status = normalize(req.status).orEmpty()
    require(status in SCAN_STATUSES) { "SCANOPS_SCAN_STATUS_INVALID" }
    val scan =
      scanRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SCANOPS_SCAN_NOT_FOUND")
    val wasMismatch = scan.status == "MISMATCH"
    scan.status = status
    if (status == "MISMATCH") scan.result = "MISMATCH"
    val saved = scanRepository.save(scan)
    if (status == "MISMATCH" && !wasMismatch) publishScanMismatch(saved)
    return BarcodeScanDto.from(saved)
  }

  private fun publishScanMismatch(scan: ScanOpsBarcodeScan) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "scanops.scan_mismatch",
        occurredAt = Instant.now(),
        source = "scanops",
        entityType = "barcode_scan",
        entityId = scan.id,
        hospitalId = scan.hospitalId,
        payload =
          mapOf(
            "scanId" to scan.id,
            "patientId" to scan.patientId,
            "scannerId" to scan.scannerId,
            "scanType" to scan.scanType,
            "scannedCode" to scan.scannedCode,
            "result" to scan.result,
            "status" to scan.status,
            "location" to "SCAN_OPS",
          ),
      ),
    )
  }

  // --- Label templates -----------------------------------------------------
  @Transactional(readOnly = true)
  fun labelTemplates(
    hospitalId: UUID,
    status: String?,
    labelType: String?,
  ): List<LabelTemplateDto> {
    val st = normalize(status)
    if (st != null) require(st in TEMPLATE_STATUSES) { "SCANOPS_TEMPLATE_STATUS_INVALID" }
    val type = normalize(labelType)
    if (type != null) require(type in LABEL_TYPES) { "SCANOPS_LABEL_TYPE_INVALID" }
    return templateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.labelType == type }
      .map { LabelTemplateDto.from(it) }
  }

  @Transactional
  fun createLabelTemplate(
    hospitalId: UUID,
    req: LabelTemplateRequest,
  ): LabelTemplateDto {
    val code = req.templateCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "SCANOPS_TEMPLATE_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "SCANOPS_TEMPLATE_NAME_INVALID" }
    val labelType = normalize(req.labelType).orEmpty()
    require(labelType in LABEL_TYPES) { "SCANOPS_LABEL_TYPE_INVALID" }
    val format =
      req.format
        ?.trim()
        ?.uppercase()
        ?.take(20)
        ?.ifEmpty { null } ?: "ZPL"
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in TEMPLATE_STATUSES) { "SCANOPS_TEMPLATE_STATUS_INVALID" }
    val saved =
      templateRepository.save(
        ScanOpsLabelTemplate(
          hospitalId = hospitalId,
          templateCode = code,
          name = name,
          labelType = labelType,
          format = format,
          status = status,
        ),
      )
    return LabelTemplateDto.from(saved)
  }

  @Transactional
  fun updateLabelTemplateStatus(
    id: UUID,
    hospitalId: UUID,
    req: ScanOpsStatusRequest,
  ): LabelTemplateDto {
    val status = normalize(req.status).orEmpty()
    require(status in TEMPLATE_STATUSES) { "SCANOPS_TEMPLATE_STATUS_INVALID" }
    val template =
      templateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SCANOPS_TEMPLATE_NOT_FOUND")
    template.status = status
    return LabelTemplateDto.from(templateRepository.save(template))
  }

  // --- Print jobs ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun printJobs(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<LabelPrintJobDto> {
    val st = normalize(status)
    if (st != null) require(st in PRINT_JOB_STATUSES) { "SCANOPS_PRINT_JOB_STATUS_INVALID" }
    return printJobRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .map { LabelPrintJobDto.from(it) }
  }

  @Transactional
  fun createPrintJob(
    hospitalId: UUID,
    req: LabelPrintJobRequest,
  ): LabelPrintJobDto {
    req.templateId?.let {
      templateRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("SCANOPS_TEMPLATE_NOT_FOUND")
    }
    req.patientId?.let { findPatient(hospitalId, it) }
    val copies = req.copies ?: 1
    require(copies >= 1) { "SCANOPS_PRINT_COPIES_INVALID" }
    val status = normalize(req.status) ?: "QUEUED"
    require(status in PRINT_JOB_STATUSES) { "SCANOPS_PRINT_JOB_STATUS_INVALID" }
    val saved =
      printJobRepository.save(
        ScanOpsLabelPrintJob(
          hospitalId = hospitalId,
          templateId = req.templateId,
          patientId = req.patientId,
          referenceRef =
            req.referenceRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          copies = copies,
          status = status,
          printedAt = if (status == "PRINTED") Instant.now() else null,
        ),
      )
    if (status == "PRINTED") publishLabelPrinted(saved)
    return LabelPrintJobDto.from(saved)
  }

  @Transactional
  fun updatePrintJobStatus(
    id: UUID,
    hospitalId: UUID,
    req: ScanOpsStatusRequest,
  ): LabelPrintJobDto {
    val status = normalize(req.status).orEmpty()
    require(status in PRINT_JOB_STATUSES) { "SCANOPS_PRINT_JOB_STATUS_INVALID" }
    val job =
      printJobRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SCANOPS_PRINT_JOB_NOT_FOUND")
    val wasPrinted = job.status == "PRINTED"
    job.status = status
    req.printedBy?.let { job.printedBy = it }
    if (status == "PRINTED") {
      job.printedAt = job.printedAt ?: Instant.now()
    }
    val saved = printJobRepository.save(job)
    if (status == "PRINTED" && !wasPrinted) publishLabelPrinted(saved)
    return LabelPrintJobDto.from(saved)
  }

  private fun publishLabelPrinted(job: ScanOpsLabelPrintJob) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "scanops.label_printed",
        occurredAt = Instant.now(),
        source = "scanops",
        entityType = "label_print_job",
        entityId = job.id,
        hospitalId = job.hospitalId,
        payload =
          mapOf(
            "printJobId" to job.id,
            "templateId" to job.templateId,
            "patientId" to job.patientId,
            "referenceRef" to job.referenceRef,
            "copies" to job.copies,
            "status" to job.status,
            "location" to "SCAN_OPS",
          ),
      ),
    )
  }

  // --- Wristbands ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun wristbands(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<WristbandPrintDto> {
    val st = normalize(status)
    if (st != null) require(st in WRISTBAND_STATUSES) { "SCANOPS_WRISTBAND_STATUS_INVALID" }
    return wristbandRepository
      .findByHospitalIdOrderByPrintedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .map { WristbandPrintDto.from(it) }
  }

  @Transactional
  fun createWristband(
    hospitalId: UUID,
    req: WristbandPrintRequest,
  ): WristbandPrintDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("SCANOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val bandCode = req.bandCode?.trim().orEmpty()
    require(bandCode.isNotEmpty() && bandCode.length <= 120) { "SCANOPS_WRISTBAND_CODE_INVALID" }
    val status = normalize(req.status) ?: "PRINTED"
    require(status in WRISTBAND_STATUSES) { "SCANOPS_WRISTBAND_STATUS_INVALID" }
    val saved =
      wristbandRepository.save(
        ScanOpsWristbandPrint(
          hospitalId = hospitalId,
          patientId = patientId,
          bandCode = bandCode,
          status = status,
          printedAt = Instant.now(),
        ),
      )
    return WristbandPrintDto.from(saved)
  }

  @Transactional
  fun updateWristbandStatus(
    id: UUID,
    hospitalId: UUID,
    req: ScanOpsStatusRequest,
  ): WristbandPrintDto {
    val status = normalize(req.status).orEmpty()
    require(status in WRISTBAND_STATUSES) { "SCANOPS_WRISTBAND_STATUS_INVALID" }
    val band =
      wristbandRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SCANOPS_WRISTBAND_NOT_FOUND")
    band.status = status
    return WristbandPrintDto.from(wristbandRepository.save(band))
  }

  // --- Specimen labels -----------------------------------------------------
  @Transactional(readOnly = true)
  fun specimenLabels(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<SpecimenLabelDto> {
    val st = normalize(status)
    if (st != null) require(st in SPECIMEN_STATUSES) { "SCANOPS_SPECIMEN_STATUS_INVALID" }
    return specimenRepository
      .findByHospitalIdOrderByPrintedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .map { SpecimenLabelDto.from(it) }
  }

  @Transactional
  fun createSpecimenLabel(
    hospitalId: UUID,
    req: SpecimenLabelRequest,
  ): SpecimenLabelDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val specimenRef = req.specimenRef?.trim().orEmpty()
    require(specimenRef.isNotEmpty() && specimenRef.length <= 160) { "SCANOPS_SPECIMEN_REF_INVALID" }
    val barcode = req.barcode?.trim().orEmpty()
    require(barcode.isNotEmpty() && barcode.length <= 160) { "SCANOPS_SPECIMEN_BARCODE_INVALID" }
    val status = normalize(req.status) ?: "PRINTED"
    require(status in SPECIMEN_STATUSES) { "SCANOPS_SPECIMEN_STATUS_INVALID" }
    val saved =
      specimenRepository.save(
        ScanOpsSpecimenLabel(
          hospitalId = hospitalId,
          patientId = req.patientId,
          specimenRef = specimenRef,
          barcode = barcode,
          status = status,
          printedAt = Instant.now(),
        ),
      )
    return SpecimenLabelDto.from(saved)
  }

  @Transactional
  fun updateSpecimenLabelStatus(
    id: UUID,
    hospitalId: UUID,
    req: ScanOpsStatusRequest,
  ): SpecimenLabelDto {
    val status = normalize(req.status).orEmpty()
    require(status in SPECIMEN_STATUSES) { "SCANOPS_SPECIMEN_STATUS_INVALID" }
    val label =
      specimenRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SCANOPS_SPECIMEN_NOT_FOUND")
    label.status = status
    return SpecimenLabelDto.from(specimenRepository.save(label))
  }

  // --- Statutory prints ----------------------------------------------------
  @Transactional(readOnly = true)
  fun statutoryPrints(
    hospitalId: UUID,
    status: String?,
    printType: String?,
  ): List<StatutoryPrintDto> {
    val st = normalize(status)
    if (st != null) require(st in STATUTORY_STATUSES) { "SCANOPS_STATUTORY_STATUS_INVALID" }
    val type = normalize(printType)
    if (type != null) require(type in STATUTORY_TYPES) { "SCANOPS_STATUTORY_TYPE_INVALID" }
    return statutoryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.printType == type }
      .map { StatutoryPrintDto.from(it) }
  }

  @Transactional
  fun createStatutoryPrint(
    hospitalId: UUID,
    req: StatutoryPrintRequest,
  ): StatutoryPrintDto {
    val printType = normalize(req.printType).orEmpty()
    require(printType in STATUTORY_TYPES) { "SCANOPS_STATUTORY_TYPE_INVALID" }
    val status = normalize(req.status) ?: "QUEUED"
    require(status in STATUTORY_STATUSES) { "SCANOPS_STATUTORY_STATUS_INVALID" }
    val saved =
      statutoryRepository.save(
        ScanOpsStatutoryPrint(
          hospitalId = hospitalId,
          printType = printType,
          referenceRef =
            req.referenceRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = status,
          printedAt = if (status == "PRINTED") Instant.now() else null,
        ),
      )
    return StatutoryPrintDto.from(saved)
  }

  @Transactional
  fun updateStatutoryPrintStatus(
    id: UUID,
    hospitalId: UUID,
    req: ScanOpsStatusRequest,
  ): StatutoryPrintDto {
    val status = normalize(req.status).orEmpty()
    require(status in STATUTORY_STATUSES) { "SCANOPS_STATUTORY_STATUS_INVALID" }
    val print =
      statutoryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SCANOPS_STATUTORY_NOT_FOUND")
    print.status = status
    if (status == "PRINTED") print.printedAt = print.printedAt ?: Instant.now()
    return StatutoryPrintDto.from(statutoryRepository.save(print))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val scanners = scannerRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val scans = scanRepository.findByHospitalIdOrderByScannedAtDesc(hospitalId)
    val templates = templateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val jobs = printJobRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val wristbands = wristbandRepository.findByHospitalIdOrderByPrintedAtDesc(hospitalId)
    val specimens = specimenRepository.findByHospitalIdOrderByPrintedAtDesc(hospitalId)
    val statutory = statutoryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeScanners" to scanners.count { it.status == "ACTIVE" },
      "recordedScans" to scans.count { it.status == "RECORDED" },
      "mismatchedScans" to scans.count { it.result == "MISMATCH" || it.status == "MISMATCH" },
      "activeTemplates" to templates.count { it.status == "ACTIVE" },
      "queuedPrintJobs" to jobs.count { it.status == "QUEUED" },
      "printedWristbands" to wristbands.count { it.status == "PRINTED" },
      "printedSpecimenLabels" to specimens.count { it.status == "PRINTED" },
      "queuedStatutoryPrints" to statutory.count { it.status == "QUEUED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("SCANOPS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "SCANOPS_PATIENT_NOT_FOUND" }
    return patient
  }
}
