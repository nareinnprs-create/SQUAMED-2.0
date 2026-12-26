package com.squamed.core.icuops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.icuops.api.CodeBlueDto
import com.squamed.core.icuops.api.CodeBlueRequest
import com.squamed.core.icuops.api.CodeBlueStatusRequest
import com.squamed.core.icuops.api.DeviceStatusRequest
import com.squamed.core.icuops.api.DeviceTelemetryDto
import com.squamed.core.icuops.api.DeviceTelemetryRequest
import com.squamed.core.icuops.api.FlowSheetDto
import com.squamed.core.icuops.api.FlowSheetRequest
import com.squamed.core.icuops.api.FlowSheetStatusRequest
import com.squamed.core.icuops.api.InfusionDto
import com.squamed.core.icuops.api.InfusionRequest
import com.squamed.core.icuops.api.InfusionStatusRequest
import com.squamed.core.icuops.api.NewsEscalateRequest
import com.squamed.core.icuops.api.NewsScoreDto
import com.squamed.core.icuops.api.NewsScoreRequest
import com.squamed.core.icuops.api.TeleIcuDto
import com.squamed.core.icuops.api.TeleIcuRequest
import com.squamed.core.icuops.api.TeleIcuStatusRequest
import com.squamed.core.icuops.api.VentWeaningDto
import com.squamed.core.icuops.api.VentWeaningRequest
import com.squamed.core.icuops.api.VentWeaningStatusRequest
import com.squamed.core.icuops.domain.IcuOpsCodeBlueEvent
import com.squamed.core.icuops.domain.IcuOpsDeviceTelemetry
import com.squamed.core.icuops.domain.IcuOpsHduFlowSheet
import com.squamed.core.icuops.domain.IcuOpsInfusionPump
import com.squamed.core.icuops.domain.IcuOpsNewsMewsScore
import com.squamed.core.icuops.domain.IcuOpsTeleIcuConsult
import com.squamed.core.icuops.domain.IcuOpsVentWeaning
import com.squamed.core.icuops.repository.IcuOpsCodeBlueEventRepository
import com.squamed.core.icuops.repository.IcuOpsDeviceTelemetryRepository
import com.squamed.core.icuops.repository.IcuOpsHduFlowSheetRepository
import com.squamed.core.icuops.repository.IcuOpsInfusionPumpRepository
import com.squamed.core.icuops.repository.IcuOpsNewsMewsScoreRepository
import com.squamed.core.icuops.repository.IcuOpsTeleIcuConsultRepository
import com.squamed.core.icuops.repository.IcuOpsVentWeaningRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class IcuOpsService(
  private val flowSheetRepository: IcuOpsHduFlowSheetRepository,
  private val ventWeaningRepository: IcuOpsVentWeaningRepository,
  private val infusionPumpRepository: IcuOpsInfusionPumpRepository,
  private val newsScoreRepository: IcuOpsNewsMewsScoreRepository,
  private val codeBlueRepository: IcuOpsCodeBlueEventRepository,
  private val teleIcuRepository: IcuOpsTeleIcuConsultRepository,
  private val deviceTelemetryRepository: IcuOpsDeviceTelemetryRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val VENT_STATUSES = setOf("READY", "NOT_READY", "IN_PROGRESS", "EXTUBATED")
    val INFUSION_STATUSES = setOf("RUNNING", "PAUSED", "STOPPED")
    val CODE_BLUE_STATUSES = setOf("ACTIVE", "ENDED", "OUTCOME_RECORDED")
    val TELE_ICU_STATUSES = setOf("REQUESTED", "ACCEPTED", "COMPLETED", "CANCELLED")
    val DEVICE_STATUSES = setOf("ONLINE", "OFFLINE", "ALARM")
    val NEWS_RISK_LEVELS = setOf("LOW", "MEDIUM", "HIGH")
    const val NEWS_ESCALATION_THRESHOLD = 5
  }

  // --- HDU flowsheets ------------------------------------------------------
  @Transactional(readOnly = true)
  fun flowsheets(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<FlowSheetDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    return flowSheetRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { FlowSheetDto.from(it) }
  }

  @Transactional
  fun createFlowSheet(
    hospitalId: UUID,
    req: FlowSheetRequest,
  ): FlowSheetDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ICUOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    req.gcs?.let { require(it in 3..15) { "ICUOPS_FLOWSHEET_GCS_INVALID" } }
    req.mapMmhg?.let { require(it in 0..250) { "ICUOPS_FLOWSHEET_MAP_INVALID" } }
    req.urineMl?.let { require(it >= 0) { "ICUOPS_FLOWSHEET_URINE_INVALID" } }
    val saved =
      flowSheetRepository.save(
        IcuOpsHduFlowSheet(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = req.admissionId,
          shift =
            req.shift
              ?.trim()
              ?.take(20)
              ?.ifEmpty { null },
          gcs = req.gcs,
          mapMmhg = req.mapMmhg,
          urineMl = req.urineMl,
          fluidBalanceMl = req.fluidBalanceMl,
          notes = req.notes?.trim()?.ifEmpty { null },
          status = "RECORDED",
          recordedBy = req.recordedBy,
          recordedAt = Instant.now(),
        ),
      )
    return FlowSheetDto.from(saved)
  }

  @Transactional
  fun updateFlowSheetStatus(
    id: UUID,
    hospitalId: UUID,
    req: FlowSheetStatusRequest,
  ): FlowSheetDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status.isNotEmpty() && status.length <= 20) { "ICUOPS_FLOWSHEET_STATUS_INVALID" }
    val sheet =
      flowSheetRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ICUOPS_FLOWSHEET_NOT_FOUND")
    sheet.status = status
    req.notes?.let { sheet.notes = it.trim().ifEmpty { null } }
    return FlowSheetDto.from(flowSheetRepository.save(sheet))
  }

  // --- Ventilator weaning --------------------------------------------------
  @Transactional(readOnly = true)
  fun ventWeaning(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<VentWeaningDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in VENT_STATUSES) { "ICUOPS_VENT_STATUS_INVALID" }
    return ventWeaningRepository
      .findByHospitalIdOrderByAssessedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { VentWeaningDto.from(it) }
  }

  @Transactional
  fun createVentWeaning(
    hospitalId: UUID,
    req: VentWeaningRequest,
  ): VentWeaningDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ICUOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val mode = req.mode?.trim().orEmpty()
    require(mode.isNotEmpty() && mode.length <= 40) { "ICUOPS_VENT_MODE_INVALID" }
    val readiness =
      req.weaningReadiness
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "IN_PROGRESS"
    require(readiness in VENT_STATUSES) { "ICUOPS_VENT_STATUS_INVALID" }
    req.fio2Pct?.let { require(it in 21..100) { "ICUOPS_VENT_FIO2_INVALID" } }
    req.tidalVolumeMl?.let { require(it > 0) { "ICUOPS_VENT_TIDAL_VOLUME_INVALID" } }
    val saved =
      ventWeaningRepository.save(
        IcuOpsVentWeaning(
          hospitalId = hospitalId,
          patientId = patientId,
          mode = mode,
          fio2Pct = req.fio2Pct,
          peepCmh2o = req.peepCmh2o,
          tidalVolumeMl = req.tidalVolumeMl,
          rsbi = req.rsbi,
          weaningReadiness = readiness,
          status = readiness,
          assessedBy = req.assessedBy,
          assessedAt = Instant.now(),
        ),
      )
    return VentWeaningDto.from(saved)
  }

  @Transactional
  fun updateVentWeaningStatus(
    id: UUID,
    hospitalId: UUID,
    req: VentWeaningStatusRequest,
  ): VentWeaningDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in VENT_STATUSES) { "ICUOPS_VENT_STATUS_INVALID" }
    val assessment =
      ventWeaningRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ICUOPS_VENT_NOT_FOUND")
    assessment.status = status
    assessment.weaningReadiness = status
    return VentWeaningDto.from(ventWeaningRepository.save(assessment))
  }

  // --- Infusion pumps ------------------------------------------------------
  @Transactional(readOnly = true)
  fun infusions(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<InfusionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in INFUSION_STATUSES) { "ICUOPS_INFUSION_STATUS_INVALID" }
    return infusionPumpRepository
      .findByHospitalIdOrderByStartedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { InfusionDto.from(it) }
  }

  @Transactional
  fun createInfusion(
    hospitalId: UUID,
    req: InfusionRequest,
  ): InfusionDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ICUOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val drugName = req.drugName?.trim().orEmpty()
    require(drugName.isNotEmpty() && drugName.length <= 160) { "ICUOPS_INFUSION_DRUG_INVALID" }
    val rate = req.rateMlHr ?: throw IllegalArgumentException("ICUOPS_INFUSION_RATE_REQUIRED")
    require(rate >= BigDecimal.ZERO) { "ICUOPS_INFUSION_RATE_INVALID" }
    val saved =
      infusionPumpRepository.save(
        IcuOpsInfusionPump(
          hospitalId = hospitalId,
          patientId = patientId,
          drugName = drugName,
          rateMlHr = rate,
          dose =
            req.dose
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          pumpCode =
            req.pumpCode
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          status = "RUNNING",
          startedAt = Instant.now(),
        ),
      )
    return InfusionDto.from(saved)
  }

  @Transactional
  fun updateInfusionStatus(
    id: UUID,
    hospitalId: UUID,
    req: InfusionStatusRequest,
  ): InfusionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in INFUSION_STATUSES) { "ICUOPS_INFUSION_STATUS_INVALID" }
    val pump =
      infusionPumpRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ICUOPS_INFUSION_NOT_FOUND")
    pump.status = status
    pump.stoppedAt =
      when (status) {
        "STOPPED" -> req.stoppedAt ?: pump.stoppedAt ?: Instant.now()
        else -> null
      }
    return InfusionDto.from(infusionPumpRepository.save(pump))
  }

  // --- NEWS-MEWS -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun newsScores(
    hospitalId: UUID,
    patientId: UUID?,
    riskLevel: String?,
  ): List<NewsScoreDto> {
    val risk = riskLevel?.trim()?.uppercase()?.ifEmpty { null }
    if (risk != null) require(risk in NEWS_RISK_LEVELS) { "ICUOPS_NEWS_RISK_INVALID" }
    return newsScoreRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { risk == null || it.riskLevel == risk }
      .map { NewsScoreDto.from(it) }
  }

  @Transactional
  fun createNewsScore(
    hospitalId: UUID,
    req: NewsScoreRequest,
  ): NewsScoreDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ICUOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val score = req.score ?: throw IllegalArgumentException("ICUOPS_NEWS_SCORE_REQUIRED")
    require(score >= 0) { "ICUOPS_NEWS_SCORE_INVALID" }
    val risk =
      req.riskLevel
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: defaultRisk(score)
    require(risk in NEWS_RISK_LEVELS) { "ICUOPS_NEWS_RISK_INVALID" }
    val escalated = score >= NEWS_ESCALATION_THRESHOLD
    val saved =
      newsScoreRepository.save(
        IcuOpsNewsMewsScore(
          hospitalId = hospitalId,
          patientId = patientId,
          score = score,
          riskLevel = risk,
          respiration = req.respiration,
          spo2 = req.spo2,
          bpSys = req.bpSys,
          pulse = req.pulse,
          temperature = req.temperature,
          consciousness =
            req.consciousness
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          escalated = escalated,
          recordedAt = req.recordedAt ?: Instant.now(),
        ),
      )
    if (escalated) publishNewsEscalated(saved)
    return NewsScoreDto.from(saved)
  }

  @Transactional
  fun escalateNewsScore(
    id: UUID,
    hospitalId: UUID,
    req: NewsEscalateRequest?,
  ): NewsScoreDto {
    val news =
      newsScoreRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ICUOPS_NEWS_NOT_FOUND")
    req?.riskLevel?.let {
      val risk = it.trim().uppercase()
      require(risk in NEWS_RISK_LEVELS) { "ICUOPS_NEWS_RISK_INVALID" }
      news.riskLevel = risk
    }
    val wasEscalated = news.escalated
    news.escalated = true
    val saved = newsScoreRepository.save(news)
    if (!wasEscalated) publishNewsEscalated(saved)
    return NewsScoreDto.from(saved)
  }

  private fun defaultRisk(score: Int): String =
    when {
      score >= 7 -> "HIGH"
      score >= NEWS_ESCALATION_THRESHOLD -> "MEDIUM"
      else -> "LOW"
    }

  private fun publishNewsEscalated(news: IcuOpsNewsMewsScore) {
    publish(
      eventType = "icuops.news_escalated",
      entityType = "news_mews_score",
      entityId = news.id,
      hospitalId = news.hospitalId,
      payload =
        mapOf(
          "newsScoreId" to news.id,
          "patientId" to news.patientId,
          "score" to news.score,
          "riskLevel" to news.riskLevel,
          "escalated" to news.escalated,
          "location" to "ICU_OPS",
        ),
    )
  }

  // --- Code blue -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun codeBlueEvents(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<CodeBlueDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CODE_BLUE_STATUSES) { "ICUOPS_CODE_BLUE_STATUS_INVALID" }
    return codeBlueRepository
      .findByHospitalIdOrderByCalledAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { CodeBlueDto.from(it) }
  }

  @Transactional
  fun createCodeBlue(
    hospitalId: UUID,
    req: CodeBlueRequest,
  ): CodeBlueDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val location = req.location?.trim().orEmpty()
    require(location.isNotEmpty() && location.length <= 200) { "ICUOPS_CODE_BLUE_LOCATION_INVALID" }
    val saved =
      codeBlueRepository.save(
        IcuOpsCodeBlueEvent(
          hospitalId = hospitalId,
          patientId = req.patientId,
          location = location,
          calledAt = req.calledAt ?: Instant.now(),
          teamLead = req.teamLead,
          status = "ACTIVE",
          notes = req.notes?.trim()?.ifEmpty { null },
        ),
      )
    publish(
      eventType = "icuops.code_blue_called",
      entityType = "code_blue_event",
      entityId = saved.id,
      hospitalId = saved.hospitalId,
      payload =
        mapOf(
          "codeBlueId" to saved.id,
          "patientId" to saved.patientId,
          "area" to saved.location,
          "calledAt" to saved.calledAt,
          "status" to saved.status,
          "location" to "ICU_OPS",
        ),
    )
    return CodeBlueDto.from(saved)
  }

  @Transactional
  fun updateCodeBlueStatus(
    id: UUID,
    hospitalId: UUID,
    req: CodeBlueStatusRequest,
  ): CodeBlueDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CODE_BLUE_STATUSES) { "ICUOPS_CODE_BLUE_STATUS_INVALID" }
    val event =
      codeBlueRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ICUOPS_CODE_BLUE_NOT_FOUND")
    if (status == "OUTCOME_RECORDED") {
      val outcome = req.outcome?.trim() ?: event.outcome
      require(!outcome.isNullOrEmpty() && outcome.length <= 80) { "ICUOPS_CODE_BLUE_OUTCOME_REQUIRED" }
      event.outcome = outcome
    } else if (req.outcome != null) {
      event.outcome =
        req.outcome
          .trim()
          .take(80)
          .ifEmpty { null }
    }
    event.status = status
    event.endedAt =
      when (status) {
        "ENDED", "OUTCOME_RECORDED" -> req.endedAt ?: event.endedAt ?: Instant.now()
        else -> null
      }
    req.notes?.let { event.notes = it.trim().ifEmpty { null } }
    return CodeBlueDto.from(codeBlueRepository.save(event))
  }

  // --- Tele-ICU consults ---------------------------------------------------
  @Transactional(readOnly = true)
  fun teleIcuConsults(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<TeleIcuDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TELE_ICU_STATUSES) { "ICUOPS_TELEICU_STATUS_INVALID" }
    return teleIcuRepository
      .findByHospitalIdOrderByRequestedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { TeleIcuDto.from(it) }
  }

  @Transactional
  fun createTeleIcuConsult(
    hospitalId: UUID,
    req: TeleIcuRequest,
  ): TeleIcuDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("ICUOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val saved =
      teleIcuRepository.save(
        IcuOpsTeleIcuConsult(
          hospitalId = hospitalId,
          patientId = patientId,
          requestingHospital =
            req.requestingHospital
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          specialistName =
            req.specialistName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          reason = req.reason?.trim()?.ifEmpty { null },
          status = "REQUESTED",
          requestedAt = Instant.now(),
          notes = req.notes?.trim()?.ifEmpty { null },
        ),
      )
    publish(
      eventType = "icuops.teleicu_requested",
      entityType = "tele_icu_consult",
      entityId = saved.id,
      hospitalId = saved.hospitalId,
      payload =
        mapOf(
          "consultId" to saved.id,
          "patientId" to saved.patientId,
          "requestingHospital" to saved.requestingHospital,
          "specialistName" to saved.specialistName,
          "status" to saved.status,
          "location" to "ICU_OPS",
        ),
    )
    return TeleIcuDto.from(saved)
  }

  @Transactional
  fun updateTeleIcuStatus(
    id: UUID,
    hospitalId: UUID,
    req: TeleIcuStatusRequest,
  ): TeleIcuDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TELE_ICU_STATUSES) { "ICUOPS_TELEICU_STATUS_INVALID" }
    val consult =
      teleIcuRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ICUOPS_TELEICU_NOT_FOUND")
    consult.status = status
    if (status == "ACCEPTED" || status == "COMPLETED") {
      consult.respondedAt = consult.respondedAt ?: Instant.now()
    }
    req.specialistName?.let { consult.specialistName = it.trim().take(160).ifEmpty { null } }
    req.notes?.let { consult.notes = it.trim().ifEmpty { null } }
    return TeleIcuDto.from(teleIcuRepository.save(consult))
  }

  // --- Device telemetry ----------------------------------------------------
  @Transactional(readOnly = true)
  fun devices(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DeviceTelemetryDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DEVICE_STATUSES) { "ICUOPS_DEVICE_STATUS_INVALID" }
    return deviceTelemetryRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DeviceTelemetryDto.from(it) }
  }

  @Transactional
  fun createDeviceTelemetry(
    hospitalId: UUID,
    req: DeviceTelemetryRequest,
  ): DeviceTelemetryDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val deviceCode = req.deviceCode?.trim().orEmpty()
    require(deviceCode.isNotEmpty() && deviceCode.length <= 80) { "ICUOPS_DEVICE_CODE_INVALID" }
    val deviceType = req.deviceType?.trim().orEmpty()
    require(deviceType.isNotEmpty() && deviceType.length <= 60) { "ICUOPS_DEVICE_TYPE_INVALID" }
    val metricName = req.metricName?.trim().orEmpty()
    require(metricName.isNotEmpty() && metricName.length <= 80) { "ICUOPS_DEVICE_METRIC_INVALID" }
    val metricValue = req.metricValue ?: throw IllegalArgumentException("ICUOPS_DEVICE_VALUE_REQUIRED")
    val saved =
      deviceTelemetryRepository.save(
        IcuOpsDeviceTelemetry(
          hospitalId = hospitalId,
          patientId = req.patientId,
          deviceCode = deviceCode,
          deviceType = deviceType,
          metricName = metricName,
          metricValue = metricValue,
          unit =
            req.unit
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          status = "ONLINE",
          recordedAt = req.recordedAt ?: Instant.now(),
        ),
      )
    return DeviceTelemetryDto.from(saved)
  }

  @Transactional
  fun updateDeviceStatus(
    id: UUID,
    hospitalId: UUID,
    req: DeviceStatusRequest,
  ): DeviceTelemetryDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DEVICE_STATUSES) { "ICUOPS_DEVICE_STATUS_INVALID" }
    val device =
      deviceTelemetryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ICUOPS_DEVICE_NOT_FOUND")
    device.status = status
    return DeviceTelemetryDto.from(deviceTelemetryRepository.save(device))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val flowsheets = flowSheetRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val vents = ventWeaningRepository.findByHospitalIdOrderByAssessedAtDesc(hospitalId)
    val infusions = infusionPumpRepository.findByHospitalIdOrderByStartedAtDesc(hospitalId)
    val news = newsScoreRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val codeBlues = codeBlueRepository.findByHospitalIdOrderByCalledAtDesc(hospitalId)
    val teleIcu = teleIcuRepository.findByHospitalIdOrderByRequestedAtDesc(hospitalId)
    val devices = deviceTelemetryRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    return mapOf(
      "flowsheets" to flowsheets.size,
      "activeVentilations" to vents.count { it.status == "IN_PROGRESS" || it.status == "READY" || it.status == "NOT_READY" },
      "runningInfusions" to infusions.count { it.status == "RUNNING" },
      "escalatedNews" to news.count { it.escalated },
      "activeCodeBlue" to codeBlues.count { it.status == "ACTIVE" },
      "pendingTeleIcu" to teleIcu.count { it.status == "REQUESTED" || it.status == "ACCEPTED" },
      "deviceAlarms" to devices.count { it.status == "ALARM" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun publish(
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
        source = "icuops",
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
        IllegalArgumentException("ICUOPS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "ICUOPS_PATIENT_NOT_FOUND" }
    return patient
  }
}
