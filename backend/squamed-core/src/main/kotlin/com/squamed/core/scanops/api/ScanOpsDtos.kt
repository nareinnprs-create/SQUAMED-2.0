package com.squamed.core.scanops.api

import com.squamed.core.scanops.domain.ScanOpsBarcodeScan
import com.squamed.core.scanops.domain.ScanOpsLabelPrintJob
import com.squamed.core.scanops.domain.ScanOpsLabelTemplate
import com.squamed.core.scanops.domain.ScanOpsScannerDevice
import com.squamed.core.scanops.domain.ScanOpsSpecimenLabel
import com.squamed.core.scanops.domain.ScanOpsStatutoryPrint
import com.squamed.core.scanops.domain.ScanOpsWristbandPrint
import java.time.Instant
import java.util.UUID

data class ScannerDeviceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val deviceCode: String,
  val location: String?,
  val scannerType: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ScanOpsScannerDevice) =
      ScannerDeviceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        deviceCode = entity.deviceCode,
        location = entity.location,
        scannerType = entity.scannerType,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ScannerDeviceRequest(
  val deviceCode: String? = null,
  val location: String? = null,
  val scannerType: String? = null,
  val status: String? = null,
)

data class BarcodeScanDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val scannerId: UUID?,
  val patientId: UUID?,
  val scanType: String,
  val scannedCode: String,
  val result: String,
  val status: String,
  val scannedBy: UUID?,
  val scannedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ScanOpsBarcodeScan) =
      BarcodeScanDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        scannerId = entity.scannerId,
        patientId = entity.patientId,
        scanType = entity.scanType,
        scannedCode = entity.scannedCode,
        result = entity.result,
        status = entity.status,
        scannedBy = entity.scannedBy,
        scannedAt = entity.scannedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class BarcodeScanRequest(
  val scannerId: UUID? = null,
  val patientId: UUID? = null,
  val scanType: String? = null,
  val scannedCode: String? = null,
  val result: String? = null,
  val status: String? = null,
  val scannedBy: UUID? = null,
)

data class LabelTemplateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val templateCode: String,
  val name: String,
  val labelType: String,
  val format: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ScanOpsLabelTemplate) =
      LabelTemplateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        templateCode = entity.templateCode,
        name = entity.name,
        labelType = entity.labelType,
        format = entity.format,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LabelTemplateRequest(
  val templateCode: String? = null,
  val name: String? = null,
  val labelType: String? = null,
  val format: String? = null,
  val status: String? = null,
)

data class LabelPrintJobDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val templateId: UUID?,
  val patientId: UUID?,
  val referenceRef: String?,
  val copies: Int,
  val status: String,
  val printedBy: UUID?,
  val printedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ScanOpsLabelPrintJob) =
      LabelPrintJobDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        templateId = entity.templateId,
        patientId = entity.patientId,
        referenceRef = entity.referenceRef,
        copies = entity.copies,
        status = entity.status,
        printedBy = entity.printedBy,
        printedAt = entity.printedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LabelPrintJobRequest(
  val templateId: UUID? = null,
  val patientId: UUID? = null,
  val referenceRef: String? = null,
  val copies: Int? = null,
  val status: String? = null,
)

data class WristbandPrintDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val bandCode: String,
  val status: String,
  val printedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ScanOpsWristbandPrint) =
      WristbandPrintDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        bandCode = entity.bandCode,
        status = entity.status,
        printedAt = entity.printedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WristbandPrintRequest(
  val patientId: UUID? = null,
  val bandCode: String? = null,
  val status: String? = null,
)

data class SpecimenLabelDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val specimenRef: String,
  val barcode: String,
  val status: String,
  val printedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ScanOpsSpecimenLabel) =
      SpecimenLabelDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        specimenRef = entity.specimenRef,
        barcode = entity.barcode,
        status = entity.status,
        printedAt = entity.printedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SpecimenLabelRequest(
  val patientId: UUID? = null,
  val specimenRef: String? = null,
  val barcode: String? = null,
  val status: String? = null,
)

data class StatutoryPrintDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val printType: String,
  val referenceRef: String?,
  val status: String,
  val printedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ScanOpsStatutoryPrint) =
      StatutoryPrintDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        printType = entity.printType,
        referenceRef = entity.referenceRef,
        status = entity.status,
        printedAt = entity.printedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class StatutoryPrintRequest(
  val printType: String? = null,
  val referenceRef: String? = null,
  val status: String? = null,
)

data class ScanOpsStatusRequest(
  val status: String? = null,
  val printedBy: UUID? = null,
)
