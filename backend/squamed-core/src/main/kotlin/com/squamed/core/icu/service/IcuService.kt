package com.squamed.core.icu.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.icu.api.ApacheScoreRequestDto
import com.squamed.core.icu.api.ApacheScoreView
import com.squamed.core.icu.api.CodeTeamEventCreateDto
import com.squamed.core.icu.api.CodeTeamEventResolveDto
import com.squamed.core.icu.api.CodeTeamEventView
import com.squamed.core.icu.api.CriticalAlertCreateDto
import com.squamed.core.icu.api.CriticalAlertStatusDto
import com.squamed.core.icu.api.CriticalAlertView
import com.squamed.core.icu.api.FlowsheetRowView
import com.squamed.core.icu.api.FluidBalanceCreateDto
import com.squamed.core.icu.api.FluidBalanceTotalsView
import com.squamed.core.icu.api.FluidBalanceView
import com.squamed.core.icu.api.IcuVitalsCreateDto
import com.squamed.core.icu.api.IcuVitalsView
import com.squamed.core.icu.api.InfusionCreateDto
import com.squamed.core.icu.api.InfusionStatusDto
import com.squamed.core.icu.api.InfusionView
import com.squamed.core.icu.api.SeverityScoreRequestDto
import com.squamed.core.icu.api.SeverityScoreView
import com.squamed.core.icu.api.SeverityTrendView
import com.squamed.core.icu.api.VentilationCreateDto
import com.squamed.core.icu.api.VentilationView
import com.squamed.core.icu.domain.IcuApacheScore
import com.squamed.core.icu.domain.IcuCodeTeamEvent
import com.squamed.core.icu.domain.IcuCriticalAlert
import com.squamed.core.icu.domain.IcuFluidBalance
import com.squamed.core.icu.domain.IcuInfusionRecord
import com.squamed.core.icu.domain.IcuSeverityScore
import com.squamed.core.icu.domain.IcuVentilationRecord
import com.squamed.core.icu.domain.IcuVitalsEntry
import com.squamed.core.icu.repository.IcuApacheScoreRepository
import com.squamed.core.icu.repository.IcuCodeTeamEventRepository
import com.squamed.core.icu.repository.IcuCriticalAlertRepository
import com.squamed.core.icu.repository.IcuFluidBalanceRepository
import com.squamed.core.icu.repository.IcuInfusionRecordRepository
import com.squamed.core.icu.repository.IcuSeverityScoreRepository
import com.squamed.core.icu.repository.IcuVentilationRecordRepository
import com.squamed.core.icu.repository.IcuVitalsEntryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class IcuService(
  private val vitalsRepository: IcuVitalsEntryRepository,
  private val fluidBalanceRepository: IcuFluidBalanceRepository,
  private val ventilationRepository: IcuVentilationRecordRepository,
  private val infusionRepository: IcuInfusionRecordRepository,
  private val alertRepository: IcuCriticalAlertRepository,
  private val severityScoreRepository: IcuSeverityScoreRepository,
  private val apacheScoreRepository: IcuApacheScoreRepository,
  private val codeTeamEventRepository: IcuCodeTeamEventRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  @Transactional
  fun recordVitals(
    dto: IcuVitalsCreateDto,
    actorId: UUID,
  ): IcuVitalsView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("ICU_PATIENT_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ICU_HOSPITAL_REQUIRED")
    val vitals =
      vitalsRepository.save(
        IcuVitalsEntry(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          systolic = dto.systolic,
          diastolic = dto.diastolic,
          heartRate = dto.heartRate,
          respiratoryRate = dto.respiratoryRate,
          temperature = dto.temperature,
          oxygenSaturation = dto.oxygenSaturation,
          map = dto.map,
          etco2 = dto.etco2,
          gcs = dto.gcs,
          recordedBy = actorId,
          recordedAt = dto.recordedAt ?: Instant.now(),
        ).also { it.createdBy = actorId },
      )
    return IcuVitalsView.from(vitals)
  }

  @Transactional(readOnly = true)
  fun listVitals(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<IcuVitalsView> {
    val rows =
      if (patientId != null) {
        vitalsRepository.findByPatientIdOrderByRecordedAtDesc(patientId, hospitalId)
      } else {
        vitalsRepository.findAllByHospital(hospitalId)
      }
    return rows.sortedByDescending { it.recordedAt }.map { IcuVitalsView.from(it) }
  }

  @Transactional
  fun createFluidBalance(
    dto: FluidBalanceCreateDto,
    actorId: UUID,
  ): FluidBalanceView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("ICU_PATIENT_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ICU_HOSPITAL_REQUIRED")
    val balance =
      fluidBalanceRepository.save(
        IcuFluidBalance(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          inputMl = dto.inputMl,
          outputMl = dto.outputMl,
          inputType = dto.inputType,
          outputType = dto.outputType,
          balanceAt = dto.balanceAt ?: Instant.now(),
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return FluidBalanceView.from(balance)
  }

  @Transactional(readOnly = true)
  fun listFluidBalance(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<FluidBalanceView> {
    val rows =
      if (patientId != null) {
        fluidBalanceRepository.findByPatientIdOrderByBalanceAtDesc(patientId, hospitalId)
      } else {
        fluidBalanceRepository.findAllByHospital(hospitalId)
      }
    return rows.sortedByDescending { it.balanceAt }.map { FluidBalanceView.from(it) }
  }

  @Transactional
  fun createVentilation(
    dto: VentilationCreateDto,
    actorId: UUID,
  ): VentilationView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("ICU_PATIENT_REQUIRED")
    val mode = dto.mode ?: throw IllegalArgumentException("ICU_VENTILATION_MODE_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ICU_HOSPITAL_REQUIRED")
    val record =
      ventilationRepository.save(
        IcuVentilationRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          mode = mode,
          fio2Percent = dto.fio2Percent,
          peep = dto.peep,
          tidalVolumeMl = dto.tidalVolumeMl,
          respiratoryRateSet = dto.respiratoryRateSet,
          oxygenSaturation = dto.oxygenSaturation,
          recordedBy = actorId,
          recordedAt = dto.recordedAt ?: Instant.now(),
        ).also { it.createdBy = actorId },
      )
    return VentilationView.from(record)
  }

  @Transactional(readOnly = true)
  fun listVentilation(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<VentilationView> {
    val rows =
      if (patientId != null) {
        ventilationRepository.findByPatientIdOrderByRecordedAtDesc(patientId, hospitalId)
      } else {
        ventilationRepository.findAllByHospital(hospitalId)
      }
    return rows.sortedByDescending { it.recordedAt }.map { VentilationView.from(it) }
  }

  @Transactional
  fun createInfusion(
    dto: InfusionCreateDto,
    actorId: UUID,
  ): InfusionView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("ICU_PATIENT_REQUIRED")
    val drugName = dto.drugName ?: throw IllegalArgumentException("ICU_INFUSION_DRUG_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ICU_HOSPITAL_REQUIRED")
    val infusion =
      infusionRepository.save(
        IcuInfusionRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          drugName = drugName,
          dose = dto.dose,
          rateMlPerHour = dto.rateMlPerHour,
          route = dto.route,
          startedAt = dto.startedAt ?: Instant.now(),
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return InfusionView.from(infusion)
  }

  @Transactional(readOnly = true)
  fun listInfusions(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<InfusionView> {
    val rows =
      if (patientId != null) {
        infusionRepository.findByPatientIdOrderByStartedAtDesc(patientId, hospitalId)
      } else {
        infusionRepository.findAllByHospital(hospitalId)
      }
    return rows.sortedByDescending { it.startedAt }.map { InfusionView.from(it) }
  }

  @Transactional
  fun updateInfusionStatus(
    id: UUID,
    dto: InfusionStatusDto,
    actorId: UUID,
  ): InfusionView {
    val infusion = infusionRepository.findById(id).orElseThrow { IllegalArgumentException("ICU_INFUSION_NOT_FOUND") }
    val status = dto.status ?: throw IllegalArgumentException("ICU_INFUSION_STATUS_REQUIRED")
    if (status !in INFUSION_STATUSES) throw IllegalArgumentException("ICU_INFUSION_INVALID_STATUS")
    val now = Instant.now()
    infusion.status = status
    infusion.updatedBy = actorId
    if (status == "stopped") {
      infusion.stoppedAt = now
    } else {
      infusion.stoppedAt = null
    }
    infusionRepository.save(infusion)
    return InfusionView.from(infusion)
  }

  @Transactional
  fun createAlert(
    dto: CriticalAlertCreateDto,
    actorId: UUID,
  ): CriticalAlertView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("ICU_PATIENT_REQUIRED")
    val alertType = dto.alertType ?: throw IllegalArgumentException("ICU_ALERT_TYPE_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ICU_HOSPITAL_REQUIRED")
    val alert =
      alertRepository.save(
        IcuCriticalAlert(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          alertType = alertType,
          severity = dto.severity ?: "critical",
          message = dto.message,
          payload = dto.payload,
        ).also { it.createdBy = actorId },
      )
    val alertId = alert.id
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "icu.critical_alert",
        occurredAt = Instant.now(),
        source = "icu-service",
        entityType = "icu_critical_alert",
        entityId = alertId,
        hospitalId = hospitalId,
        payload = mapOf("patientId" to patientId, "alertType" to alertType, "severity" to alert.severity),
      ),
    )
    return CriticalAlertView.from(alert)
  }

  @Transactional(readOnly = true)
  fun listAlerts(
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<CriticalAlertView> {
    val rows =
      when {
        patientId != null && status != null -> alertRepository.findByPatientIdAndStatusOrderByTriggeredAtDesc(patientId, status, hospitalId)
        patientId != null -> alertRepository.findByPatientIdOrderByTriggeredAtDesc(patientId, hospitalId)
        else -> alertRepository.findAllByHospital(hospitalId)
      }
    return rows.sortedByDescending { it.triggeredAt }.map { CriticalAlertView.from(it) }
  }

  @Transactional
  fun acknowledgeAlert(
    id: UUID,
    actorId: UUID,
  ): CriticalAlertView {
    val alert = findAlert(id)
    if (alert.status == "open") {
      val now = Instant.now()
      alert.status = "acknowledged"
      alert.acknowledgedBy = actorId
      alert.acknowledgedAt = now
      alert.updatedBy = actorId
      alertRepository.save(alert)
    }
    return CriticalAlertView.from(alert)
  }

  @Transactional
  fun updateAlertStatus(
    id: UUID,
    dto: CriticalAlertStatusDto,
    actorId: UUID,
  ): CriticalAlertView {
    val alert = findAlert(id)
    val status = dto.status ?: throw IllegalArgumentException("ICU_ALERT_STATUS_REQUIRED")
    if (status !in ALERT_STATUSES) throw IllegalArgumentException("ICU_ALERT_INVALID_STATUS")
    val now = Instant.now()
    alert.status = status
    alert.updatedBy = actorId
    if (status != "open" && alert.acknowledgedAt == null) {
      alert.acknowledgedBy = actorId
      alert.acknowledgedAt = now
    }
    if (status == "open") {
      alert.acknowledgedBy = null
      alert.acknowledgedAt = null
    }
    alertRepository.save(alert)
    return CriticalAlertView.from(alert)
  }

  private fun findAlert(id: UUID): IcuCriticalAlert = alertRepository.findById(id).orElseThrow { IllegalArgumentException("ICU_ALERT_NOT_FOUND") }

  // -- 04.05 ICU flowsheet, fluid-balance totals, SOFA severity score --

  @Transactional(readOnly = true)
  fun flowsheet(
    patientId: UUID,
    hours: Int,
  ): List<FlowsheetRowView> {
    val window = hours.coerceIn(1, 72)
    val from = Instant.now().minus(Duration.ofHours(window.toLong()))
    val vitals = vitalsRepository.findByPatientIdOrderByRecordedAtDesc(patientId, null).filter { !it.recordedAt.isBefore(from) }
    val ventilation = ventilationRepository.findByPatientIdOrderByRecordedAtDesc(patientId, null).filter { !it.recordedAt.isBefore(from) }
    val infusions = infusionRepository.findByPatientIdOrderByStartedAtDesc(patientId, null)
    val fluids = fluidBalanceRepository.findByPatientIdOrderByBalanceAtDesc(patientId, null).filter { !it.balanceAt.isBefore(from) }
    val hourStarts =
      (
        vitals.map { it.recordedAt } + ventilation.map { it.recordedAt } + fluids.map { it.balanceAt } + infusions.map { it.startedAt }
      ).map { it.truncatedTo(ChronoUnit.HOURS) }.distinct().sortedDescending()
    return hourStarts.map { hourStart ->
      val hourEnd = hourStart.plusSeconds(3600)
      val hourVitals = vitals.filter { it.recordedAt >= hourStart && it.recordedAt < hourEnd }.maxByOrNull { it.recordedAt }
      val hourVent = ventilation.filter { it.recordedAt >= hourStart && it.recordedAt < hourEnd }.maxByOrNull { it.recordedAt }
      val hourFluids = fluids.filter { it.balanceAt >= hourStart && it.balanceAt < hourEnd }
      val input = hourFluids.sumOf { it.inputMl ?: 0.0 }
      val output = hourFluids.sumOf { it.outputMl ?: 0.0 }
      FlowsheetRowView(
        hourStart = hourStart,
        vitals = hourVitals?.let { IcuVitalsView.from(it) },
        ventilation = hourVent?.let { VentilationView.from(it) },
        infusions =
          infusions
            .filter { it.startedAt < hourEnd && (it.stoppedAt == null || it.stoppedAt!! >= hourStart) }
            .map { InfusionView.from(it) },
        inputMl = input,
        outputMl = output,
        netMl = input - output,
      )
    }
  }

  @Transactional(readOnly = true)
  fun fluidBalanceTotals(
    patientId: UUID,
    hours: Int,
  ): FluidBalanceTotalsView {
    val window = hours.coerceIn(1, 168)
    val from = Instant.now().minus(Duration.ofHours(window.toLong()))
    val rows = fluidBalanceRepository.findByPatientIdOrderByBalanceAtDesc(patientId, null).filter { !it.balanceAt.isBefore(from) }
    val input = rows.sumOf { it.inputMl ?: 0.0 }
    val output = rows.sumOf { it.outputMl ?: 0.0 }
    return FluidBalanceTotalsView(patientId, window, input, output, input - output)
  }

  @Transactional
  fun recordSeverityScore(
    dto: SeverityScoreRequestDto,
    actorId: UUID,
  ): SeverityScoreView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ICU_HOSPITAL_REQUIRED")
    val respiration =
      if (dto.pao2 != null && dto.fio2 != null && dto.fio2 > 0) {
        val ratio = dto.pao2 / dto.fio2
        val supported = dto.ventilated == true
        // SOFA: 3/4 require respiratory support; below 300 without support stays at 2.
        when {
          ratio >= 400 -> 0
          ratio >= 300 -> 1
          ratio >= 200 -> 2
          supported && ratio < 100 -> 4
          supported -> 3
          else -> 2
        }
      } else {
        0
      }
    val coagulation =
      dto.platelets?.let { p ->
        when {
          p >= 150 -> 0
          p >= 100 -> 1
          p >= 50 -> 2
          p >= 20 -> 3
          else -> 4
        }
      } ?: 0
    val liver =
      dto.bilirubin?.let { b ->
        when {
          b < 1.2 -> 0
          b < 2.0 -> 1
          b < 6.0 -> 2
          b < 12.0 -> 3
          else -> 4
        }
      } ?: 0
    val cardiovascular =
      when (dto.vasopressor?.lowercase()) {
        "high" -> 4
        "low" -> 3
        "moderate" -> 2
        else -> if ((dto.map ?: 70) < 70) 1 else 0
      }
    val cns =
      dto.gcs?.let { g ->
        when {
          g >= 15 -> 0
          g >= 13 -> 1
          g >= 10 -> 2
          g >= 6 -> 3
          else -> 4
        }
      } ?: 0
    val renal =
      dto.creatinine?.let { c ->
        when {
          c < 1.2 -> 0
          c < 2.0 -> 1
          c < 3.5 -> 2
          c < 5.0 -> 3
          else -> 4
        }
      } ?: 0
    val total = respiration + coagulation + liver + cardiovascular + cns + renal
    val saved =
      severityScoreRepository.save(
        IcuSeverityScore(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          admissionId = dto.admissionId,
          scoreType = "SOFA",
          respiration = respiration,
          coagulation = coagulation,
          liver = liver,
          cardiovascular = cardiovascular,
          cns = cns,
          renal = renal,
          total = total,
          inputsJson =
            com.fasterxml.jackson.databind
              .ObjectMapper()
              .writeValueAsString(
                mapOf(
                  "pao2" to dto.pao2,
                  "fio2" to dto.fio2,
                  "platelets" to dto.platelets,
                  "bilirubin" to dto.bilirubin,
                  "map" to dto.map,
                  "vasopressor" to dto.vasopressor,
                  "gcs" to dto.gcs,
                  "creatinine" to dto.creatinine,
                ),
              ),
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return SeverityScoreView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listSeverityScores(patientId: UUID): List<SeverityScoreView> =
    severityScoreRepository.findByPatientIdOrderByRecordedAtDesc(patientId).map { SeverityScoreView.from(it) }

  // -- M5 APACHE II trend + code-blue / rapid-response logs --

  @Transactional
  fun recordApacheScore(
    dto: ApacheScoreRequestDto,
    actorId: UUID,
  ): ApacheScoreView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ICU_HOSPITAL_REQUIRED")
    val agePoints =
      dto.ageYears?.let {
        when {
          it <= 44 -> 0
          it <= 54 -> 2
          it <= 64 -> 3
          it <= 74 -> 5
          else -> 6
        }
      } ?: 0
    val tempPoints =
      dto.temperature?.let {
        when {
          it in 36.0..38.4 -> 0
          it in 34.0..35.9 || it in 38.5..38.9 -> 1
          it in 32.0..33.9 || it in 39.0..40.9 -> 3
          else -> 4
        }
      } ?: 0
    val mapPoints =
      dto.meanArterialPressure?.let {
        when {
          it in 70.0..109.0 -> 0
          it in 110.0..129.0 || it in 50.0..69.0 -> 2
          it in 130.0..159.0 -> 3
          else -> 4
        }
      } ?: 0
    val hrPoints =
      dto.heartRate?.let {
        when {
          it in 70..109 -> 0
          it in 110..139 || it in 55..69 -> 2
          it in 40..54 || it in 140..179 -> 3
          else -> 4
        }
      } ?: 0
    val rrPoints =
      dto.respiratoryRate?.let {
        when {
          it in 12..24 -> 0
          it in 25..34 || it in 10..11 -> 1
          it in 6..9 -> 2
          it in 35..49 -> 3
          else -> 4
        }
      } ?: 0
    val oxygenationPoints =
      if (dto.pao2 != null && dto.fio2 != null && dto.fio2 >= 0.5) {
        val aaGradient = (713.0 * dto.fio2) - dto.pao2
        when {
          aaGradient < 200 -> 0
          aaGradient < 350 -> 2
          aaGradient < 500 -> 3
          else -> 4
        }
      } else {
        dto.pao2?.let {
          when {
            it > 70 -> 0
            it >= 61 -> 1
            it >= 55 -> 3
            else -> 4
          }
        } ?: 0
      }
    val phPoints =
      dto.ph?.let {
        when {
          it in 7.33..7.49 -> 0
          it in 7.50..7.59 || it in 7.25..7.32 -> 1
          it in 7.60..7.69 || it in 7.15..7.24 -> 2
          else -> 4
        }
      } ?: 0
    val sodiumPoints =
      dto.sodium?.let {
        when {
          it in 130.0..149.0 -> 0
          it in 150.0..154.0 || it in 120.0..129.0 -> 1
          it in 155.0..159.0 || it in 111.0..119.0 -> 2
          else -> 4
        }
      } ?: 0
    val potassiumPoints =
      dto.potassium?.let {
        when {
          it in 3.5..5.4 -> 0
          it in 5.5..5.9 || it in 3.0..3.4 -> 1
          it in 2.5..2.9 -> 2
          it in 6.0..6.9 -> 3
          else -> 4
        }
      } ?: 0
    val creatininePoints =
      dto.creatinine?.let {
        when {
          it in 0.6..1.4 -> 0
          it in 1.5..1.9 || it < 0.6 -> 2
          it in 2.0..3.4 -> 3
          else -> 4
        }
      } ?: 0
    val hematocritPoints =
      dto.hematocrit?.let {
        when {
          it in 30.0..45.9 -> 0
          it in 46.0..49.9 || it in 20.0..29.9 -> 1
          it in 50.0..59.9 || it < 20.0 -> 2
          else -> 4
        }
      } ?: 0
    val wbcPoints =
      dto.wbc?.let {
        when {
          it in 3.0..14.9 -> 0
          it in 15.0..19.9 || it in 1.0..2.9 -> 1
          it in 20.0..39.9 || it < 1.0 -> 2
          else -> 4
        }
      } ?: 0
    val gcsPoints = dto.gcs?.let { (15 - it.coerceIn(3, 15)) } ?: 0
    val acute =
      tempPoints + mapPoints + hrPoints + rrPoints + oxygenationPoints + phPoints +
        sodiumPoints + potassiumPoints + creatininePoints + hematocritPoints + wbcPoints + gcsPoints
    val chronic = (dto.chronicHealthPoints ?: 0).coerceIn(0, 5)
    val total = acute + agePoints + chronic
    val risk = round2(100.0 / (1.0 + kotlin.math.exp(-(-3.517 + 0.146 * total))))
    val saved =
      apacheScoreRepository.save(
        IcuApacheScore(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          admissionId = dto.admissionId,
          ageYears = dto.ageYears,
          temperature = dto.temperature,
          meanArterialPressure = dto.meanArterialPressure,
          heartRate = dto.heartRate,
          respiratoryRate = dto.respiratoryRate,
          fio2 = dto.fio2,
          pao2 = dto.pao2,
          ph = dto.ph,
          sodium = dto.sodium,
          potassium = dto.potassium,
          creatinine = dto.creatinine,
          hematocrit = dto.hematocrit,
          wbc = dto.wbc,
          gcs = dto.gcs,
          chronicHealthPoints = chronic,
          acutePhysiologyScore = acute,
          agePoints = agePoints,
          chronicPoints = chronic,
          total = total,
          riskOfDeathPercent = risk,
          inputsJson =
            com.fasterxml.jackson.databind
              .ObjectMapper()
              .writeValueAsString(dto),
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return ApacheScoreView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listApacheScores(
    patientId: UUID,
    hospitalId: UUID?,
  ): List<ApacheScoreView> = apacheScoreRepository.findByPatientIdOrderByRecordedAtDesc(patientId, hospitalId).map { ApacheScoreView.from(it) }

  @Transactional(readOnly = true)
  fun severityTrend(
    patientId: UUID,
    hospitalId: UUID?,
  ): SeverityTrendView =
    SeverityTrendView(
      patientId = patientId,
      sofa = severityScoreRepository.findByPatientIdOrderByRecordedAtDesc(patientId).map { SeverityScoreView.from(it) },
      apache = apacheScoreRepository.findByPatientIdOrderByRecordedAtDesc(patientId, hospitalId).map { ApacheScoreView.from(it) },
    )

  @Transactional
  fun createCodeTeamEvent(
    dto: CodeTeamEventCreateDto,
    actorId: UUID,
  ): CodeTeamEventView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ICU_HOSPITAL_REQUIRED")
    val type =
      dto.eventType
        .trim()
        .uppercase()
        .replace(' ', '_')
        .replace('-', '_')
    if (type !in CODE_TEAM_EVENT_TYPES) throw IllegalArgumentException("CODE_TEAM_EVENT_TYPE_INVALID")
    val row =
      codeTeamEventRepository.save(
        IcuCodeTeamEvent(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          admissionId = dto.admissionId,
          eventType = type,
          location = dto.location,
          calledAt = dto.calledAt ?: Instant.now(),
          respondedAt = dto.respondedAt,
          teamLead = dto.teamLead,
          notes = dto.notes,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "icu.code_team_event",
        occurredAt = Instant.now(),
        source = "icu-service",
        entityType = "code_team_event",
        entityId = row.id,
        hospitalId = hospitalId,
        payload = mapOf("patientId" to dto.patientId?.toString(), "eventType" to type),
      ),
    )
    return CodeTeamEventView.from(row)
  }

  @Transactional(readOnly = true)
  fun listCodeTeamEvents(
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<CodeTeamEventView> = codeTeamEventRepository.list(hospitalId, patientId, status).map { CodeTeamEventView.from(it) }

  @Transactional
  fun resolveCodeTeamEvent(
    id: UUID,
    dto: CodeTeamEventResolveDto,
    hospitalId: UUID?,
    actorId: UUID,
  ): CodeTeamEventView {
    val row = codeTeamEventRepository.findById(id).orElseThrow { IllegalArgumentException("CODE_TEAM_EVENT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    row.status = "resolved"
    row.outcome = dto.outcome ?: row.outcome
    row.notes = dto.notes ?: row.notes
    row.respondedAt = dto.respondedAt ?: row.respondedAt
    row.updatedBy = actorId
    codeTeamEventRepository.save(row)
    return CodeTeamEventView.from(row)
  }

  private fun round2(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0

  companion object {
    val INFUSION_STATUSES = setOf("active", "stopped")
    val CODE_TEAM_EVENT_TYPES = setOf("CODE_BLUE", "RAPID_RESPONSE", "CODE_STROKE", "CODE_SEPSIS")
    val ALERT_STATUSES = setOf("open", "acknowledged", "resolved")
  }
}
