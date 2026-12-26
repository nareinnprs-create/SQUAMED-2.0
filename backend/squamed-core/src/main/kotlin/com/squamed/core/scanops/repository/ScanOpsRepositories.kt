package com.squamed.core.scanops.repository

import com.squamed.core.scanops.domain.ScanOpsBarcodeScan
import com.squamed.core.scanops.domain.ScanOpsLabelPrintJob
import com.squamed.core.scanops.domain.ScanOpsLabelTemplate
import com.squamed.core.scanops.domain.ScanOpsScannerDevice
import com.squamed.core.scanops.domain.ScanOpsSpecimenLabel
import com.squamed.core.scanops.domain.ScanOpsStatutoryPrint
import com.squamed.core.scanops.domain.ScanOpsWristbandPrint
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ScanOpsScannerDeviceRepository : JpaRepository<ScanOpsScannerDevice, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ScanOpsScannerDevice>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ScanOpsScannerDevice?
}

interface ScanOpsBarcodeScanRepository : JpaRepository<ScanOpsBarcodeScan, UUID> {
  fun findByHospitalIdOrderByScannedAtDesc(hospitalId: UUID): List<ScanOpsBarcodeScan>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ScanOpsBarcodeScan?
}

interface ScanOpsLabelTemplateRepository : JpaRepository<ScanOpsLabelTemplate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ScanOpsLabelTemplate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ScanOpsLabelTemplate?
}

interface ScanOpsLabelPrintJobRepository : JpaRepository<ScanOpsLabelPrintJob, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ScanOpsLabelPrintJob>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ScanOpsLabelPrintJob?
}

interface ScanOpsWristbandPrintRepository : JpaRepository<ScanOpsWristbandPrint, UUID> {
  fun findByHospitalIdOrderByPrintedAtDesc(hospitalId: UUID): List<ScanOpsWristbandPrint>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ScanOpsWristbandPrint?
}

interface ScanOpsSpecimenLabelRepository : JpaRepository<ScanOpsSpecimenLabel, UUID> {
  fun findByHospitalIdOrderByPrintedAtDesc(hospitalId: UUID): List<ScanOpsSpecimenLabel>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ScanOpsSpecimenLabel?
}

interface ScanOpsStatutoryPrintRepository : JpaRepository<ScanOpsStatutoryPrint, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ScanOpsStatutoryPrint>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ScanOpsStatutoryPrint?
}
