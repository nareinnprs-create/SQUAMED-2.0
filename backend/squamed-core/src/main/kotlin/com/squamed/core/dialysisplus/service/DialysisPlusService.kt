package com.squamed.core.dialysisplus.service

import com.squamed.core.dialysisplus.api.DialysisPlusAnemiaDto
import com.squamed.core.dialysisplus.api.DialysisPlusAnemiaRequest
import com.squamed.core.dialysisplus.api.DialysisPlusAnemiaStatusRequest
import com.squamed.core.dialysisplus.api.DialysisPlusDialyzerReuseDto
import com.squamed.core.dialysisplus.api.DialysisPlusDialyzerReuseRequest
import com.squamed.core.dialysisplus.api.DialysisPlusDialyzerReuseStatusRequest
import com.squamed.core.dialysisplus.api.DialysisPlusHepatitisIsolationDto
import com.squamed.core.dialysisplus.api.DialysisPlusHepatitisIsolationRequest
import com.squamed.core.dialysisplus.api.DialysisPlusHepatitisIsolationStatusRequest
import com.squamed.core.dialysisplus.api.DialysisPlusHomeVisitDto
import com.squamed.core.dialysisplus.api.DialysisPlusHomeVisitRequest
import com.squamed.core.dialysisplus.api.DialysisPlusHomeVisitStatusRequest
import com.squamed.core.dialysisplus.api.DialysisPlusPeritonealDto
import com.squamed.core.dialysisplus.api.DialysisPlusPeritonealRequest
import com.squamed.core.dialysisplus.api.DialysisPlusPeritonealStatusRequest
import com.squamed.core.dialysisplus.api.DialysisPlusPmndpClaimDto
import com.squamed.core.dialysisplus.api.DialysisPlusPmndpClaimRequest
import com.squamed.core.dialysisplus.api.DialysisPlusPmndpStatusRequest
import com.squamed.core.dialysisplus.api.DialysisPlusVascularAccessDto
import com.squamed.core.dialysisplus.api.DialysisPlusVascularAccessRequest
import com.squamed.core.dialysisplus.api.DialysisPlusVascularAccessStatusRequest
import com.squamed.core.dialysisplus.api.DialysisPlusWaterQualityDto
import com.squamed.core.dialysisplus.api.DialysisPlusWaterQualityRequest
import com.squamed.core.dialysisplus.api.DialysisPlusWaterQualityStatusRequest
import com.squamed.core.dialysisplus.domain.DialysisPlusAnemiaProtocol
import com.squamed.core.dialysisplus.domain.DialysisPlusDialyzerReuse
import com.squamed.core.dialysisplus.domain.DialysisPlusHepatitisIsolation
import com.squamed.core.dialysisplus.domain.DialysisPlusHomeDialysisVisit
import com.squamed.core.dialysisplus.domain.DialysisPlusPeritonealDialysis
import com.squamed.core.dialysisplus.domain.DialysisPlusPmndpClaim
import com.squamed.core.dialysisplus.domain.DialysisPlusVascularAccess
import com.squamed.core.dialysisplus.domain.DialysisPlusWaterQualityLog
import com.squamed.core.dialysisplus.repository.DialysisPlusAnemiaProtocolRepository
import com.squamed.core.dialysisplus.repository.DialysisPlusDialyzerReuseRepository
import com.squamed.core.dialysisplus.repository.DialysisPlusHepatitisIsolationRepository
import com.squamed.core.dialysisplus.repository.DialysisPlusHomeDialysisVisitRepository
import com.squamed.core.dialysisplus.repository.DialysisPlusPeritonealDialysisRepository
import com.squamed.core.dialysisplus.repository.DialysisPlusPmndpClaimRepository
import com.squamed.core.dialysisplus.repository.DialysisPlusVascularAccessRepository
import com.squamed.core.dialysisplus.repository.DialysisPlusWaterQualityLogRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class DialysisPlusService(
  private val pmndpClaimRepository: DialysisPlusPmndpClaimRepository,
  private val dialyzerReuseRepository: DialysisPlusDialyzerReuseRepository,
  private val waterQualityLogRepository: DialysisPlusWaterQualityLogRepository,
  private val hepatitisIsolationRepository: DialysisPlusHepatitisIsolationRepository,
  private val vascularAccessRepository: DialysisPlusVascularAccessRepository,
  private val anemiaProtocolRepository: DialysisPlusAnemiaProtocolRepository,
  private val peritonealDialysisRepository: DialysisPlusPeritonealDialysisRepository,
  private val homeDialysisVisitRepository: DialysisPlusHomeDialysisVisitRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PMNDP_STATUSES = setOf("DRAFT", "SUBMITTED", "APPROVED", "SETTLED", "REJECTED")
    val REUSE_STATUSES = setOf("IN_USE", "REPROCESSED", "DISCARDED")
    val WATER_STATUSES = setOf("PASS", "WARN", "FAIL")
    val WATER_TEST_TYPES = setOf("TOC", "BACTERIAL", "ENDOTOXIN", "CHLORINE")
    val ISOLATION_STATUSES = setOf("ACTIVE", "RELEASED")
    val ISOLATION_TYPES = setOf("HBSAG", "HCV", "HIV", "NONE")
    val ACCESS_STATUSES = setOf("FUNCTIONAL", "STENOSIS", "FAILED")
    val ACCESS_TYPES = setOf("AV_FISTULA", "AV_GRAFT", "CVC", "PD_CATHETER")
    val ANEMIA_STATUSES = setOf("PLANNED", "ADMINISTERED", "REVIEWED")
    val PD_STATUSES = setOf("ACTIVE", "PAUSED", "STOPPED")
    val PD_EXCHANGE_TYPES = setOf("CAPD", "APD")
    val HOME_VISIT_STATUSES = setOf("PLANNED", "COMPLETED", "MISSED")
  }

  // --- PMNDP claims --------------------------------------------------------
  @Transactional(readOnly = true)
  fun pmndpClaims(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DialysisPlusPmndpClaimDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PMNDP_STATUSES) { "DIALYSISPLUS_PMNDP_STATUS_INVALID" }
    return pmndpClaimRepository
      .findByHospitalIdOrderBySessionDateDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DialysisPlusPmndpClaimDto.from(it) }
  }

  @Transactional
  fun createPmndpClaim(
    hospitalId: UUID,
    req: DialysisPlusPmndpClaimRequest,
  ): DialysisPlusPmndpClaimDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIALYSISPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val sessionDate = req.sessionDate ?: throw IllegalArgumentException("DIALYSISPLUS_SESSION_DATE_REQUIRED")
    val amount = req.amountInr ?: throw IllegalArgumentException("DIALYSISPLUS_AMOUNT_REQUIRED")
    require(amount >= BigDecimal.ZERO) { "DIALYSISPLUS_AMOUNT_INVALID" }
    val saved =
      pmndpClaimRepository.save(
        DialysisPlusPmndpClaim(
          hospitalId = hospitalId,
          patientId = patientId,
          sessionDate = sessionDate,
          packageCode =
            req.packageCode
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          amountInr = amount,
          status = "DRAFT",
        ),
      )
    return DialysisPlusPmndpClaimDto.from(saved)
  }

  @Transactional
  fun updatePmndpStatus(
    id: UUID,
    hospitalId: UUID,
    req: DialysisPlusPmndpStatusRequest,
  ): DialysisPlusPmndpClaimDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PMNDP_STATUSES) { "DIALYSISPLUS_PMNDP_STATUS_INVALID" }
    val claim =
      pmndpClaimRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIALYSISPLUS_PMNDP_NOT_FOUND")
    val wasSubmitted = claim.status == "SUBMITTED" || claim.status == "APPROVED" || claim.status == "SETTLED"
    val now = Instant.now()
    claim.status = status
    when (status) {
      "SUBMITTED" -> {
        if (claim.submittedAt == null) claim.submittedAt = now
        claim.settledAt = null
      }

      "SETTLED" -> {
        if (claim.submittedAt == null) claim.submittedAt = now
        claim.settledAt = req.settledAt ?: claim.settledAt ?: now
      }

      "DRAFT", "REJECTED" -> {
        claim.settledAt = null
      }

      "APPROVED" -> {
        if (claim.submittedAt == null) claim.submittedAt = now
      }
    }
    val saved = pmndpClaimRepository.save(claim)
    if (status == "SUBMITTED" && !wasSubmitted) publishPmndpSubmitted(saved)
    return DialysisPlusPmndpClaimDto.from(saved)
  }

  private fun publishPmndpSubmitted(claim: DialysisPlusPmndpClaim) {
    publishEvent(
      eventType = "dialysisplus.pmndp_submitted",
      entityType = "pmndp_claim",
      entityId = claim.id,
      hospitalId = claim.hospitalId,
      payload =
        mapOf(
          "pmndpClaimId" to claim.id,
          "patientId" to claim.patientId,
          "sessionDate" to claim.sessionDate,
          "packageCode" to claim.packageCode,
          "amountInr" to claim.amountInr,
          "status" to claim.status,
          "location" to "DIALYSIS_PLUS",
        ),
    )
  }

  // --- Dialyzer reuse ------------------------------------------------------
  @Transactional(readOnly = true)
  fun dialyzerReuse(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DialysisPlusDialyzerReuseDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in REUSE_STATUSES) { "DIALYSISPLUS_REUSE_STATUS_INVALID" }
    return dialyzerReuseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DialysisPlusDialyzerReuseDto.from(it) }
  }

  @Transactional
  fun createDialyzerReuse(
    hospitalId: UUID,
    req: DialysisPlusDialyzerReuseRequest,
  ): DialysisPlusDialyzerReuseDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val code = req.dialyzerCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "DIALYSISPLUS_DIALYZER_CODE_INVALID" }
    val reuseNo = req.reuseNo ?: throw IllegalArgumentException("DIALYSISPLUS_REUSE_NO_REQUIRED")
    require(reuseNo > 0) { "DIALYSISPLUS_REUSE_NO_INVALID" }
    val saved =
      dialyzerReuseRepository.save(
        DialysisPlusDialyzerReuse(
          hospitalId = hospitalId,
          patientId = req.patientId,
          dialyzerCode = code,
          reuseNo = reuseNo,
          status = "IN_USE",
          lastUsedAt = Instant.now(),
        ),
      )
    return DialysisPlusDialyzerReuseDto.from(saved)
  }

  @Transactional
  fun updateDialyzerReuseStatus(
    id: UUID,
    hospitalId: UUID,
    req: DialysisPlusDialyzerReuseStatusRequest,
  ): DialysisPlusDialyzerReuseDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in REUSE_STATUSES) { "DIALYSISPLUS_REUSE_STATUS_INVALID" }
    val reuse =
      dialyzerReuseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIALYSISPLUS_REUSE_NOT_FOUND")
    reuse.status = status
    if (status == "IN_USE") reuse.lastUsedAt = Instant.now()
    return DialysisPlusDialyzerReuseDto.from(dialyzerReuseRepository.save(reuse))
  }

  // --- Water quality -------------------------------------------------------
  @Transactional(readOnly = true)
  fun waterQuality(
    hospitalId: UUID,
    status: String?,
    testType: String?,
  ): List<DialysisPlusWaterQualityDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in WATER_STATUSES) { "DIALYSISPLUS_WATER_STATUS_INVALID" }
    val type = testType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in WATER_TEST_TYPES) { "DIALYSISPLUS_WATER_TEST_TYPE_INVALID" }
    return waterQualityLogRepository
      .findByHospitalIdOrderByTestedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.testType == type }
      .map { DialysisPlusWaterQualityDto.from(it) }
  }

  @Transactional
  fun createWaterQuality(
    hospitalId: UUID,
    req: DialysisPlusWaterQualityRequest,
  ): DialysisPlusWaterQualityDto {
    val location = req.location?.trim().orEmpty()
    require(location.isNotEmpty() && location.length <= 120) { "DIALYSISPLUS_WATER_LOCATION_INVALID" }
    val testType =
      req.testType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(testType in WATER_TEST_TYPES) { "DIALYSISPLUS_WATER_TEST_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PASS"
    require(status in WATER_STATUSES) { "DIALYSISPLUS_WATER_STATUS_INVALID" }
    val saved =
      waterQualityLogRepository.save(
        DialysisPlusWaterQualityLog(
          hospitalId = hospitalId,
          location = location,
          testType = testType,
          result =
            req.result
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = status,
          testedAt = req.testedAt ?: Instant.now(),
        ),
      )
    if (status == "FAIL") publishWaterFailed(saved)
    return DialysisPlusWaterQualityDto.from(saved)
  }

  @Transactional
  fun updateWaterQualityStatus(
    id: UUID,
    hospitalId: UUID,
    req: DialysisPlusWaterQualityStatusRequest,
  ): DialysisPlusWaterQualityDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in WATER_STATUSES) { "DIALYSISPLUS_WATER_STATUS_INVALID" }
    val log =
      waterQualityLogRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIALYSISPLUS_WATER_NOT_FOUND")
    val wasFail = log.status == "FAIL"
    log.status = status
    req.result?.let { log.result = it.trim().take(120).ifEmpty { null } }
    val saved = waterQualityLogRepository.save(log)
    if (status == "FAIL" && !wasFail) publishWaterFailed(saved)
    return DialysisPlusWaterQualityDto.from(saved)
  }

  private fun publishWaterFailed(log: DialysisPlusWaterQualityLog) {
    publishEvent(
      eventType = "dialysisplus.water_quality_failed",
      entityType = "water_quality_log",
      entityId = log.id,
      hospitalId = log.hospitalId,
      payload =
        mapOf(
          "waterQualityLogId" to log.id,
          "location" to log.location,
          "testType" to log.testType,
          "result" to log.result,
          "status" to log.status,
          "testedAt" to log.testedAt,
          "eventLocation" to "DIALYSIS_PLUS",
        ),
    )
  }

  // --- Hepatitis isolation -------------------------------------------------
  @Transactional(readOnly = true)
  fun hepatitisIsolation(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DialysisPlusHepatitisIsolationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ISOLATION_STATUSES) { "DIALYSISPLUS_ISOLATION_STATUS_INVALID" }
    return hepatitisIsolationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DialysisPlusHepatitisIsolationDto.from(it) }
  }

  @Transactional
  fun createHepatitisIsolation(
    hospitalId: UUID,
    req: DialysisPlusHepatitisIsolationRequest,
  ): DialysisPlusHepatitisIsolationDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIALYSISPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val machineCode = req.machineCode?.trim().orEmpty()
    require(machineCode.isNotEmpty() && machineCode.length <= 60) { "DIALYSISPLUS_MACHINE_CODE_INVALID" }
    val type =
      req.isolationType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in ISOLATION_TYPES) { "DIALYSISPLUS_ISOLATION_TYPE_INVALID" }
    val saved =
      hepatitisIsolationRepository.save(
        DialysisPlusHepatitisIsolation(
          hospitalId = hospitalId,
          patientId = patientId,
          machineCode = machineCode,
          isolationType = type,
          status = "ACTIVE",
        ),
      )
    publishIsolationAssigned(saved)
    return DialysisPlusHepatitisIsolationDto.from(saved)
  }

  @Transactional
  fun updateHepatitisIsolationStatus(
    id: UUID,
    hospitalId: UUID,
    req: DialysisPlusHepatitisIsolationStatusRequest,
  ): DialysisPlusHepatitisIsolationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ISOLATION_STATUSES) { "DIALYSISPLUS_ISOLATION_STATUS_INVALID" }
    val isolation =
      hepatitisIsolationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIALYSISPLUS_ISOLATION_NOT_FOUND")
    val wasActive = isolation.status == "ACTIVE"
    isolation.status = status
    val saved = hepatitisIsolationRepository.save(isolation)
    if (status == "ACTIVE" && !wasActive) publishIsolationAssigned(saved)
    return DialysisPlusHepatitisIsolationDto.from(saved)
  }

  private fun publishIsolationAssigned(isolation: DialysisPlusHepatitisIsolation) {
    publishEvent(
      eventType = "dialysisplus.isolation_assigned",
      entityType = "hepatitis_isolation",
      entityId = isolation.id,
      hospitalId = isolation.hospitalId,
      payload =
        mapOf(
          "isolationId" to isolation.id,
          "patientId" to isolation.patientId,
          "machineCode" to isolation.machineCode,
          "isolationType" to isolation.isolationType,
          "status" to isolation.status,
          "location" to "DIALYSIS_PLUS",
        ),
    )
  }

  // --- Vascular access -----------------------------------------------------
  @Transactional(readOnly = true)
  fun vascularAccess(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DialysisPlusVascularAccessDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ACCESS_STATUSES) { "DIALYSISPLUS_ACCESS_STATUS_INVALID" }
    return vascularAccessRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DialysisPlusVascularAccessDto.from(it) }
  }

  @Transactional
  fun createVascularAccess(
    hospitalId: UUID,
    req: DialysisPlusVascularAccessRequest,
  ): DialysisPlusVascularAccessDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIALYSISPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val accessType =
      req.accessType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(accessType in ACCESS_TYPES) { "DIALYSISPLUS_ACCESS_TYPE_INVALID" }
    val saved =
      vascularAccessRepository.save(
        DialysisPlusVascularAccess(
          hospitalId = hospitalId,
          patientId = patientId,
          accessType = accessType,
          site =
            req.site
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "FUNCTIONAL",
        ),
      )
    return DialysisPlusVascularAccessDto.from(saved)
  }

  @Transactional
  fun updateVascularAccessStatus(
    id: UUID,
    hospitalId: UUID,
    req: DialysisPlusVascularAccessStatusRequest,
  ): DialysisPlusVascularAccessDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ACCESS_STATUSES) { "DIALYSISPLUS_ACCESS_STATUS_INVALID" }
    val access =
      vascularAccessRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIALYSISPLUS_ACCESS_NOT_FOUND")
    access.status = status
    return DialysisPlusVascularAccessDto.from(vascularAccessRepository.save(access))
  }

  // --- Anemia protocol -----------------------------------------------------
  @Transactional(readOnly = true)
  fun anemiaProtocols(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DialysisPlusAnemiaDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ANEMIA_STATUSES) { "DIALYSISPLUS_ANEMIA_STATUS_INVALID" }
    return anemiaProtocolRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DialysisPlusAnemiaDto.from(it) }
  }

  @Transactional
  fun createAnemiaProtocol(
    hospitalId: UUID,
    req: DialysisPlusAnemiaRequest,
  ): DialysisPlusAnemiaDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIALYSISPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val hb = req.hemoglobinGdl ?: throw IllegalArgumentException("DIALYSISPLUS_HEMOGLOBIN_REQUIRED")
    require(hb >= BigDecimal.ZERO && hb <= BigDecimal("30.0")) { "DIALYSISPLUS_HEMOGLOBIN_INVALID" }
    val saved =
      anemiaProtocolRepository.save(
        DialysisPlusAnemiaProtocol(
          hospitalId = hospitalId,
          patientId = patientId,
          hemoglobinGdl = hb,
          esaDose =
            req.esaDose
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          ironStatus =
            req.ironStatus
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          status = "PLANNED",
        ),
      )
    return DialysisPlusAnemiaDto.from(saved)
  }

  @Transactional
  fun updateAnemiaStatus(
    id: UUID,
    hospitalId: UUID,
    req: DialysisPlusAnemiaStatusRequest,
  ): DialysisPlusAnemiaDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ANEMIA_STATUSES) { "DIALYSISPLUS_ANEMIA_STATUS_INVALID" }
    val protocol =
      anemiaProtocolRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIALYSISPLUS_ANEMIA_NOT_FOUND")
    protocol.status = status
    return DialysisPlusAnemiaDto.from(anemiaProtocolRepository.save(protocol))
  }

  // --- Peritoneal dialysis -------------------------------------------------
  @Transactional(readOnly = true)
  fun peritonealDialysis(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DialysisPlusPeritonealDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PD_STATUSES) { "DIALYSISPLUS_PD_STATUS_INVALID" }
    return peritonealDialysisRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DialysisPlusPeritonealDto.from(it) }
  }

  @Transactional
  fun createPeritonealDialysis(
    hospitalId: UUID,
    req: DialysisPlusPeritonealRequest,
  ): DialysisPlusPeritonealDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIALYSISPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val exchangeType =
      req.exchangeType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(exchangeType in PD_EXCHANGE_TYPES) { "DIALYSISPLUS_PD_EXCHANGE_TYPE_INVALID" }
    val cycles = req.cyclesPerDay ?: throw IllegalArgumentException("DIALYSISPLUS_PD_CYCLES_REQUIRED")
    require(cycles > 0) { "DIALYSISPLUS_PD_CYCLES_INVALID" }
    val saved =
      peritonealDialysisRepository.save(
        DialysisPlusPeritonealDialysis(
          hospitalId = hospitalId,
          patientId = patientId,
          exchangeType = exchangeType,
          cyclesPerDay = cycles,
          status = "ACTIVE",
        ),
      )
    return DialysisPlusPeritonealDto.from(saved)
  }

  @Transactional
  fun updatePeritonealStatus(
    id: UUID,
    hospitalId: UUID,
    req: DialysisPlusPeritonealStatusRequest,
  ): DialysisPlusPeritonealDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PD_STATUSES) { "DIALYSISPLUS_PD_STATUS_INVALID" }
    val pd =
      peritonealDialysisRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIALYSISPLUS_PD_NOT_FOUND")
    pd.status = status
    return DialysisPlusPeritonealDto.from(peritonealDialysisRepository.save(pd))
  }

  // --- Home dialysis visits ------------------------------------------------
  @Transactional(readOnly = true)
  fun homeVisits(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DialysisPlusHomeVisitDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in HOME_VISIT_STATUSES) { "DIALYSISPLUS_HOME_VISIT_STATUS_INVALID" }
    return homeDialysisVisitRepository
      .findByHospitalIdOrderByVisitDateDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DialysisPlusHomeVisitDto.from(it) }
  }

  @Transactional
  fun createHomeVisit(
    hospitalId: UUID,
    req: DialysisPlusHomeVisitRequest,
  ): DialysisPlusHomeVisitDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DIALYSISPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val visitDate = req.visitDate ?: throw IllegalArgumentException("DIALYSISPLUS_VISIT_DATE_REQUIRED")
    val saved =
      homeDialysisVisitRepository.save(
        DialysisPlusHomeDialysisVisit(
          hospitalId = hospitalId,
          patientId = patientId,
          visitDate = visitDate,
          status = "PLANNED",
          notes = req.notes?.trim()?.ifEmpty { null },
        ),
      )
    return DialysisPlusHomeVisitDto.from(saved)
  }

  @Transactional
  fun updateHomeVisitStatus(
    id: UUID,
    hospitalId: UUID,
    req: DialysisPlusHomeVisitStatusRequest,
  ): DialysisPlusHomeVisitDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in HOME_VISIT_STATUSES) { "DIALYSISPLUS_HOME_VISIT_STATUS_INVALID" }
    val visit =
      homeDialysisVisitRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DIALYSISPLUS_HOME_VISIT_NOT_FOUND")
    visit.status = status
    req.notes?.let { visit.notes = it.trim().ifEmpty { null } }
    return DialysisPlusHomeVisitDto.from(homeDialysisVisitRepository.save(visit))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val claims = pmndpClaimRepository.findByHospitalIdOrderBySessionDateDesc(hospitalId)
    val reuse = dialyzerReuseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val water = waterQualityLogRepository.findByHospitalIdOrderByTestedAtDesc(hospitalId)
    val isolation = hepatitisIsolationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val access = vascularAccessRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val anemia = anemiaProtocolRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val pd = peritonealDialysisRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val visits = homeDialysisVisitRepository.findByHospitalIdOrderByVisitDateDesc(hospitalId)
    return mapOf(
      "pmndpDraft" to claims.count { it.status == "DRAFT" },
      "pmndpSubmitted" to claims.count { it.status == "SUBMITTED" },
      "pmndpSettled" to claims.count { it.status == "SETTLED" },
      "reuseInUse" to reuse.count { it.status == "IN_USE" },
      "waterFail" to water.count { it.status == "FAIL" },
      "isolationActive" to isolation.count { it.status == "ACTIVE" },
      "accessFunctional" to access.count { it.status == "FUNCTIONAL" },
      "anemiaPlanned" to anemia.count { it.status == "PLANNED" },
      "pdActive" to pd.count { it.status == "ACTIVE" },
      "homeVisitsPlanned" to visits.count { it.status == "PLANNED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun publishEvent(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "dialysisplus",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("DIALYSISPLUS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "DIALYSISPLUS_PATIENT_NOT_FOUND" }
    return patient
  }
}
