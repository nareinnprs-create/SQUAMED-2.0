package com.squamed.core.criticalcare.service

import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.criticalcare.api.CodeBlueCreateDto
import com.squamed.core.criticalcare.api.CodeBlueUpdateDto
import com.squamed.core.criticalcare.api.CodeBlueView
import com.squamed.core.criticalcare.api.CriticalCareSummaryView
import com.squamed.core.criticalcare.api.FlowSheetCreateDto
import com.squamed.core.criticalcare.api.FlowSheetView
import com.squamed.core.criticalcare.api.InfusionCreateDto
import com.squamed.core.criticalcare.api.InfusionStatusDto
import com.squamed.core.criticalcare.api.InfusionView
import com.squamed.core.criticalcare.api.NewsCreateDto
import com.squamed.core.criticalcare.api.NewsView
import com.squamed.core.criticalcare.api.VentilatorCreateDto
import com.squamed.core.criticalcare.api.VentilatorView
import com.squamed.core.criticalcare.domain.CodeBlueEvent
import com.squamed.core.criticalcare.domain.CriticalInfusionRecord
import com.squamed.core.criticalcare.domain.IcuFlowSheet
import com.squamed.core.criticalcare.domain.NewsScore
import com.squamed.core.criticalcare.domain.VentilatorRecord
import com.squamed.core.criticalcare.repository.CodeBlueEventRepository
import com.squamed.core.criticalcare.repository.CriticalInfusionRecordRepository
import com.squamed.core.criticalcare.repository.IcuFlowSheetRepository
import com.squamed.core.criticalcare.repository.NewsScoreRepository
import com.squamed.core.criticalcare.repository.VentilatorRecordRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class CriticalCareService(
  private val flowSheetRepository: IcuFlowSheetRepository,
  private val ventilatorRepository: VentilatorRecordRepository,
  private val infusionRepository: CriticalInfusionRecordRepository,
  private val newsRepository: NewsScoreRepository,
  private val codeBlueRepository: CodeBlueEventRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  @Transactional
  fun createFlowSheet(
    dto: FlowSheetCreateDto,
    actorId: UUID,
  ): FlowSheetView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("CRITICALCARE_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("CRITICALCARE_PATIENT_REQUIRED")
    val shift =
      dto.shift
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("CRITICALCARE_SHIFT_REQUIRED")
    if (shift !in SHIFTS) throw IllegalArgumentException("CRITICALCARE_SHIFT_INVALID")
    dto.gcs?.let { if (it !in 3..15) throw IllegalArgumentException("CRITICALCARE_GCS_INVALID") }
    dto.mapMmhg?.let { if (it !in 20..250) throw IllegalArgumentException("CRITICALCARE_MAP_INVALID") }
    dto.heartRate?.let { if (it !in 0..300) throw IllegalArgumentException("CRITICALCARE_HEART_RATE_INVALID") }
    dto.spo2?.let { if (it !in 0..100) throw IllegalArgumentException("CRITICALCARE_SPO2_INVALID") }
    dto.respiratoryRate?.let { if (it !in 0..100) throw IllegalArgumentException("CRITICALCARE_RESPIRATORY_RATE_INVALID") }
    dto.temperatureC?.let { if (it !in 25.0..45.0) throw IllegalArgumentException("CRITICALCARE_TEMPERATURE_INVALID") }
    dto.urineOutputMl?.let { if (it < 0) throw IllegalArgumentException("CRITICALCARE_URINE_OUTPUT_INVALID") }
    val row =
      flowSheetRepository.save(
        IcuFlowSheet(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          shift = shift,
          recordedAt = dto.recordedAt ?: Instant.now(),
          gcs = dto.gcs,
          mapMmhg = dto.mapMmhg,
          heartRate = dto.heartRate,
          spo2 = dto.spo2,
          respiratoryRate = dto.respiratoryRate,
          temperatureC = dto.temperatureC,
          urineOutputMl = dto.urineOutputMl,
          fluidBalanceMl = dto.fluidBalanceMl,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return FlowSheetView.from(row)
  }

  @Transactional(readOnly = true)
  fun listFlowSheets(
    patientId: UUID?,
    from: Instant?,
    to: Instant?,
    hospitalId: UUID?,
  ): List<FlowSheetView> =
    flowSheetRepository
      .findAll()
      .filter { hospitalId == null || it.hospitalId == hospitalId }
      .filter { patientId == null || it.patientId == patientId }
      .filter { from == null || !it.recordedAt.isBefore(from) }
      .filter { to == null || !it.recordedAt.isAfter(to) }
      .sortedByDescending { it.recordedAt }
      .map { FlowSheetView.from(it) }

  @Transactional
  fun createVentilator(
    dto: VentilatorCreateDto,
    actorId: UUID,
  ): VentilatorView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("CRITICALCARE_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("CRITICALCARE_PATIENT_REQUIRED")
    val mode = dto.mode?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CRITICALCARE_VENTILATOR_MODE_REQUIRED")
    dto.fio2Pct?.let { if (it !in 21.0..100.0) throw IllegalArgumentException("CRITICALCARE_FIO2_INVALID") }
    dto.peepCmh2o?.let { if (it !in 0.0..50.0) throw IllegalArgumentException("CRITICALCARE_PEEP_INVALID") }
    dto.tidalVolumeMl?.let { if (it !in 0..2000) throw IllegalArgumentException("CRITICALCARE_TIDAL_VOLUME_INVALID") }
    dto.respiratoryRate?.let { if (it !in 0..100) throw IllegalArgumentException("CRITICALCARE_RESPIRATORY_RATE_INVALID") }
    dto.plateauPressure?.let { if (it !in 0.0..100.0) throw IllegalArgumentException("CRITICALCARE_PLATEAU_PRESSURE_INVALID") }
    dto.spo2?.let { if (it !in 0..100) throw IllegalArgumentException("CRITICALCARE_SPO2_INVALID") }
    val row =
      ventilatorRepository.save(
        VentilatorRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          mode = mode,
          fio2Pct = dto.fio2Pct,
          peepCmh2o = dto.peepCmh2o,
          tidalVolumeMl = dto.tidalVolumeMl,
          respiratoryRate = dto.respiratoryRate,
          plateauPressure = dto.plateauPressure,
          spo2 = dto.spo2,
          recordedAt = dto.recordedAt ?: Instant.now(),
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return VentilatorView.from(row)
  }

  @Transactional(readOnly = true)
  fun listVentilators(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<VentilatorView> = ventilatorRepository.search(hospitalId, patientId).map { VentilatorView.from(it) }

  @Transactional
  fun createInfusion(
    dto: InfusionCreateDto,
    actorId: UUID,
  ): InfusionView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("CRITICALCARE_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("CRITICALCARE_PATIENT_REQUIRED")
    val drugName = dto.drugName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CRITICALCARE_INFUSION_DRUG_REQUIRED")
    dto.rateMlHr?.let { if (it < 0) throw IllegalArgumentException("CRITICALCARE_INFUSION_RATE_INVALID") }
    val row =
      infusionRepository.save(
        CriticalInfusionRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          drugName = drugName,
          dose = dto.dose?.trim()?.ifEmpty { null },
          unit = dto.unit?.trim()?.ifEmpty { null },
          rateMlHr = dto.rateMlHr,
          startTime = dto.startTime ?: Instant.now(),
          status = "RUNNING",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return InfusionView.from(row)
  }

  @Transactional(readOnly = true)
  fun listInfusions(
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<InfusionView> {
    val normalized = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalized != null && normalized !in INFUSION_STATUSES) throw IllegalArgumentException("CRITICALCARE_INFUSION_STATUS_INVALID")
    return infusionRepository.search(hospitalId, patientId, normalized).map { InfusionView.from(it) }
  }

  @Transactional
  fun updateInfusionStatus(
    id: UUID,
    dto: InfusionStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): InfusionView {
    val row = infusionRepository.findById(id).orElseThrow { IllegalArgumentException("CRITICALCARE_INFUSION_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("CRITICALCARE_INFUSION_STATUS_REQUIRED")
    if (status !in INFUSION_STATUSES) throw IllegalArgumentException("CRITICALCARE_INFUSION_STATUS_INVALID")
    row.status = status
    row.endTime = if (status == "STOPPED") dto.endTime ?: Instant.now() else dto.endTime
    row.updatedBy = actorId
    infusionRepository.save(row)
    return InfusionView.from(row)
  }

  @Transactional
  fun createNews(
    dto: NewsCreateDto,
    actorId: UUID,
  ): NewsView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("CRITICALCARE_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("CRITICALCARE_PATIENT_REQUIRED")
    val score = dto.score ?: throw IllegalArgumentException("CRITICALCARE_NEWS_SCORE_REQUIRED")
    if (score !in 0..20) throw IllegalArgumentException("CRITICALCARE_NEWS_SCORE_INVALID")
    val riskLevel =
      dto.riskLevel
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: when {
        score >= 7 -> "HIGH"
        score >= 5 -> "MEDIUM"
        else -> "LOW"
      }
    if (riskLevel !in NEWS_RISK_LEVELS) throw IllegalArgumentException("CRITICALCARE_NEWS_RISK_INVALID")
    val triggers = dto.triggers
    if (triggers != null && !triggers.isArray) throw IllegalArgumentException("CRITICALCARE_NEWS_TRIGGERS_INVALID")
    val row =
      newsRepository.save(
        NewsScore(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          score = score,
          riskLevel = riskLevel,
          triggers = triggers ?: JsonNodeFactory.instance.arrayNode(),
          recordedAt = dto.recordedAt ?: Instant.now(),
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "criticalcare.news_recorded",
        occurredAt = Instant.now(),
        source = "critical-care-service",
        entityType = "news_score",
        entityId = row.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "patientId" to patientId.toString(),
            "score" to score,
            "riskLevel" to riskLevel,
            "location" to "ICU",
          ),
      ),
    )
    return NewsView.from(row)
  }

  @Transactional(readOnly = true)
  fun listNews(
    patientId: UUID?,
    riskLevel: String?,
    hospitalId: UUID?,
  ): List<NewsView> {
    val normalized = riskLevel?.trim()?.uppercase()?.ifEmpty { null }
    if (normalized != null && normalized !in NEWS_RISK_LEVELS) throw IllegalArgumentException("CRITICALCARE_NEWS_RISK_INVALID")
    return newsRepository.search(hospitalId, patientId, normalized).map { NewsView.from(it) }
  }

  @Transactional
  fun acknowledgeNews(
    id: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): NewsView {
    val row = newsRepository.findById(id).orElseThrow { IllegalArgumentException("CRITICALCARE_NEWS_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (!row.acknowledged) {
      row.acknowledged = true
      row.acknowledgedBy = actorId
      row.updatedBy = actorId
      newsRepository.save(row)
    }
    return NewsView.from(row)
  }

  @Transactional
  fun createCodeBlue(
    dto: CodeBlueCreateDto,
    actorId: UUID,
  ): CodeBlueView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("CRITICALCARE_HOSPITAL_REQUIRED")
    val location = dto.location?.trim()?.ifEmpty { null } ?: "ICU"
    val row =
      codeBlueRepository.save(
        CodeBlueEvent(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          location = location,
          calledAt = dto.calledAt ?: Instant.now(),
          arrivedAt = dto.arrivedAt,
          outcome = "ONGOING",
          teamLead = dto.teamLead?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "criticalcare.code_blue_called",
        occurredAt = Instant.now(),
        source = "critical-care-service",
        entityType = "code_blue_event",
        entityId = row.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "patientId" to dto.patientId?.toString(),
            "location" to location,
            "calledAt" to row.calledAt.toString(),
            "teamLead" to row.teamLead,
          ),
      ),
    )
    return CodeBlueView.from(row)
  }

  @Transactional(readOnly = true)
  fun listCodeBlue(
    status: String?,
    hospitalId: UUID?,
  ): List<CodeBlueView> {
    val normalized = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalized != null && normalized !in CODE_BLUE_OUTCOMES) throw IllegalArgumentException("CRITICALCARE_CODE_BLUE_OUTCOME_INVALID")
    return codeBlueRepository.search(hospitalId, normalized).map { CodeBlueView.from(it) }
  }

  @Transactional
  fun updateCodeBlue(
    id: UUID,
    dto: CodeBlueUpdateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): CodeBlueView {
    val row = codeBlueRepository.findById(id).orElseThrow { IllegalArgumentException("CRITICALCARE_CODE_BLUE_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val outcome =
      dto.outcome
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("CRITICALCARE_CODE_BLUE_OUTCOME_REQUIRED")
    if (outcome !in CODE_BLUE_OUTCOMES) throw IllegalArgumentException("CRITICALCARE_CODE_BLUE_OUTCOME_INVALID")
    row.outcome = outcome
    dto.arrivedAt?.let { row.arrivedAt = it }
    dto.roscAt?.let { row.roscAt = it }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    codeBlueRepository.save(row)
    return CodeBlueView.from(row)
  }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): CriticalCareSummaryView {
    val start = LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant()
    val end = start.plus(1, ChronoUnit.DAYS)
    return CriticalCareSummaryView(
      flowsheetsToday = flowSheetRepository.countBetween(hospitalId, start, end),
      highNewsOpen = newsRepository.countOpenHigh(hospitalId),
      runningInfusions = infusionRepository.countRunning(hospitalId),
      codeBlueEventsToday = codeBlueRepository.countBetween(hospitalId, start, end),
      ventilatorRecordsToday = ventilatorRepository.countBetween(hospitalId, start, end),
    )
  }

  companion object {
    val SHIFTS = setOf("MORNING", "EVENING", "NIGHT")
    val INFUSION_STATUSES = setOf("RUNNING", "STOPPED")
    val NEWS_RISK_LEVELS = setOf("LOW", "MEDIUM", "HIGH")
    val CODE_BLUE_OUTCOMES = setOf("ROSC", "DECEASED", "ONGOING")
  }
}
