package com.squamed.core.dialysis.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.dialysis.api.AnemiaCreateDto
import com.squamed.core.dialysis.api.AnemiaView
import com.squamed.core.dialysis.api.MachineFlowsheetCreateDto
import com.squamed.core.dialysis.api.MachineFlowsheetView
import com.squamed.core.dialysis.api.ReuseCreateDto
import com.squamed.core.dialysis.api.ReuseView
import com.squamed.core.dialysis.api.VascularAccessCreateDto
import com.squamed.core.dialysis.api.VascularAccessView
import com.squamed.core.dialysis.api.WaterQualityCreateDto
import com.squamed.core.dialysis.api.WaterQualityView
import com.squamed.core.dialysis.domain.DialysisAnemiaTracking
import com.squamed.core.dialysis.domain.DialysisMachineFlowsheet
import com.squamed.core.dialysis.domain.DialysisVascularAccess
import com.squamed.core.dialysis.domain.DialysisWaterQualityLog
import com.squamed.core.dialysis.domain.DialyzerReuse
import com.squamed.core.dialysis.repository.DialysisAnemiaRepository
import com.squamed.core.dialysis.repository.DialysisMachineFlowsheetRepository
import com.squamed.core.dialysis.repository.DialysisSessionRepository
import com.squamed.core.dialysis.repository.DialysisVascularAccessRepository
import com.squamed.core.dialysis.repository.DialysisWaterQualityRepository
import com.squamed.core.dialysis.repository.DialyzerReuseRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class DialysisDepthService(
  private val sessionRepository: DialysisSessionRepository,
  private val flowsheetRepository: DialysisMachineFlowsheetRepository,
  private val reuseRepository: DialyzerReuseRepository,
  private val waterQualityRepository: DialysisWaterQualityRepository,
  private val anemiaRepository: DialysisAnemiaRepository,
  private val accessRepository: DialysisVascularAccessRepository,
) {
  @Transactional
  fun addFlowsheet(
    sessionId: UUID,
    dto: MachineFlowsheetCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): MachineFlowsheetView {
    val session = sessionRepository.findById(sessionId).orElseThrow { IllegalArgumentException("DIALYSIS_SESSION_NOT_FOUND") }
    requireSameHospital(hospitalId, session.hospitalId)
    val row =
      flowsheetRepository.save(
        DialysisMachineFlowsheet(
          hospitalId = session.hospitalId,
          sessionId = sessionId,
          patientId = session.patientId,
          recordedAt = dto.recordedAt ?: Instant.now(),
          bloodFlowMlMin = dto.bloodFlowMlMin,
          dialysateFlowMlMin = dto.dialysateFlowMlMin,
          arterialPressure = dto.arterialPressure,
          venousPressure = dto.venousPressure,
          tmpMmhg = dto.tmpMmhg,
          ufRemovedMl = dto.ufRemovedMl,
          conductivity = dto.conductivity,
          dialysateTempC = dto.dialysateTempC,
          alarms = dto.alarms?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return MachineFlowsheetView.from(row)
  }

  @Transactional(readOnly = true)
  fun listFlowsheets(
    sessionId: UUID,
    hospitalId: UUID?,
  ): List<MachineFlowsheetView> {
    val session = sessionRepository.findById(sessionId).orElseThrow { IllegalArgumentException("DIALYSIS_SESSION_NOT_FOUND") }
    requireSameHospital(hospitalId, session.hospitalId)
    return flowsheetRepository.findBySessionIdOrderByRecordedAtDesc(sessionId).map { MachineFlowsheetView.from(it) }
  }

  @Transactional
  fun addReuse(
    dto: ReuseCreateDto,
    actorId: UUID,
  ): ReuseView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIALYSIS_HOSPITAL_REQUIRED")
    val serial = dto.dialyzerSerial?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("DIALYSIS_DIALYZER_SERIAL_REQUIRED")
    val reuseNumber = dto.reuseNumber ?: 1
    if (reuseNumber < 1) throw IllegalArgumentException("DIALYSIS_REUSE_NUMBER_INVALID")
    val session =
      dto.sessionId?.let {
        val s = sessionRepository.findById(it).orElseThrow { IllegalArgumentException("DIALYSIS_SESSION_NOT_FOUND") }
        requireSameHospital(hospitalId, s.hospitalId)
        s
      }
    val row =
      reuseRepository.save(
        DialyzerReuse(
          hospitalId = hospitalId,
          sessionId = session?.id,
          patientId = dto.patientId ?: session?.patientId,
          dialyzerSerial = serial,
          reuseNumber = reuseNumber,
          reuseDate = dto.reuseDate ?: LocalDate.now(),
          disinfectant = dto.disinfectant?.trim()?.ifEmpty { null },
          residualTestResult = dto.residualTestResult?.trim()?.ifEmpty { null },
          passed = dto.passed ?: true,
          performedBy = actorId,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ReuseView.from(row)
  }

  @Transactional(readOnly = true)
  fun listReuse(hospitalId: UUID?): List<ReuseView> = reuseRepository.findAllForHospital(hospitalId).map { ReuseView.from(it) }

  @Transactional
  fun addWaterQuality(
    dto: WaterQualityCreateDto,
    actorId: UUID,
  ): WaterQualityView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIALYSIS_HOSPITAL_REQUIRED")
    val samplePoint = dto.samplePoint?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("DIALYSIS_SAMPLE_POINT_REQUIRED")
    val testType = dto.testType?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("DIALYSIS_TEST_TYPE_REQUIRED")
    val passed =
      dto.passed
        ?: if (dto.resultValue != null && dto.limitValue != null) dto.resultValue <= dto.limitValue else true
    val row =
      waterQualityRepository.save(
        DialysisWaterQualityLog(
          hospitalId = hospitalId,
          logDate = dto.logDate ?: LocalDate.now(),
          samplePoint = samplePoint,
          testType = testType,
          resultValue = dto.resultValue,
          unit = dto.unit?.trim()?.ifEmpty { null },
          limitValue = dto.limitValue,
          passed = passed,
          actionTaken = dto.actionTaken?.trim()?.ifEmpty { null },
          recordedBy = actorId,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return WaterQualityView.from(row)
  }

  @Transactional(readOnly = true)
  fun listWaterQuality(hospitalId: UUID?): List<WaterQualityView> = waterQualityRepository.findAllForHospital(hospitalId).map { WaterQualityView.from(it) }

  @Transactional
  fun addAnemia(
    patientId: UUID,
    dto: AnemiaCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AnemiaView {
    val hid = hospitalId ?: throw IllegalArgumentException("DIALYSIS_HOSPITAL_REQUIRED")
    val row =
      anemiaRepository.save(
        DialysisAnemiaTracking(
          hospitalId = hid,
          patientId = patientId,
          recordedDate = dto.recordedDate ?: LocalDate.now(),
          hemoglobin = dto.hemoglobin,
          hematocrit = dto.hematocrit,
          ferritin = dto.ferritin,
          tsat = dto.tsat,
          esaDose = dto.esaDose?.trim()?.ifEmpty { null },
          ironDose = dto.ironDose?.trim()?.ifEmpty { null },
          transfusionRequired = dto.transfusionRequired ?: false,
          notes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return AnemiaView.from(row)
  }

  @Transactional(readOnly = true)
  fun listAnemia(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<AnemiaView> = anemiaRepository.search(hospitalId, patientId).map { AnemiaView.from(it) }

  @Transactional
  fun addAccess(
    patientId: UUID,
    dto: VascularAccessCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): VascularAccessView {
    val hid = hospitalId ?: throw IllegalArgumentException("DIALYSIS_HOSPITAL_REQUIRED")
    val accessType =
      dto.accessType
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("DIALYSIS_ACCESS_TYPE_REQUIRED")
    if (accessType !in ACCESS_TYPES) throw IllegalArgumentException("DIALYSIS_INVALID_ACCESS_TYPE")
    val status = (dto.status ?: "active").trim().lowercase()
    if (status !in ACCESS_STATUSES) throw IllegalArgumentException("DIALYSIS_INVALID_ACCESS_STATUS")
    val row =
      accessRepository.save(
        DialysisVascularAccess(
          hospitalId = hid,
          patientId = patientId,
          accessType = accessType,
          site = dto.site?.trim()?.ifEmpty { null },
          insertionDate = dto.insertionDate,
          status = status,
          lastCannulationDate = dto.lastCannulationDate,
          complications = dto.complications?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return VascularAccessView.from(row)
  }

  @Transactional(readOnly = true)
  fun listAccess(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<VascularAccessView> = accessRepository.search(hospitalId, patientId).map { VascularAccessView.from(it) }

  companion object {
    private val ACCESS_TYPES = setOf("avf", "avg", "cvc", "permcath", "tunneled_catheter", "graft")
    private val ACCESS_STATUSES = setOf("active", "failing", "thrombosed", "removed")
  }
}
