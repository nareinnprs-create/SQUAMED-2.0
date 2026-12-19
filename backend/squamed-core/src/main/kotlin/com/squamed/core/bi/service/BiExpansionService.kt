package com.squamed.core.bi.service

import com.squamed.core.analytics.service.ExpandedAnalyticsService
import com.squamed.core.bi.domain.BoardPack
import com.squamed.core.bi.domain.ExportRun
import com.squamed.core.bi.domain.ExportSchedule
import com.squamed.core.bi.repository.BoardPackRepository
import com.squamed.core.bi.repository.ExportRunRepository
import com.squamed.core.bi.repository.ExportScheduleRepository
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

data class ExportScheduleInput(
  val name: String,
  val exportType: String = "KPI_CSV",
  val period: String? = null,
  val cadence: String = "MONTHLY",
  val recipients: String? = null,
  val enabled: Boolean? = null,
)

// E3: scheduled exports, export run history and persisted board packs.
@Service
class BiExpansionService(
  private val scheduleRepository: ExportScheduleRepository,
  private val runRepository: ExportRunRepository,
  private val boardPackRepository: BoardPackRepository,
  private val biService: BiService,
  private val analyticsService: ExpandedAnalyticsService,
) {
  companion object {
    private val EXPORT_TYPES = setOf("KPI_CSV", "BOARD_PACK", "QUALITY_CSV", "POPULATION_HEALTH_CSV")
    private val CADENCES = setOf("DAILY", "WEEKLY", "MONTHLY")
    private val PERIOD = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
  }

  @Transactional(readOnly = true)
  fun schedules(hospitalId: UUID): List<ExportSchedule> = scheduleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)

  @Transactional
  fun createSchedule(
    hospitalId: UUID,
    input: ExportScheduleInput,
    actorId: UUID?,
  ): ExportSchedule {
    require(input.name.isNotBlank()) { "BI_EXPORT_NAME_REQUIRED" }
    val type = input.exportType.trim().uppercase()
    require(type in EXPORT_TYPES) { "BI_EXPORT_TYPE_INVALID" }
    val cadence = input.cadence.trim().uppercase()
    require(cadence in CADENCES) { "BI_EXPORT_CADENCE_INVALID" }
    val period = input.period?.trim()?.takeIf { it.isNotBlank() }
    if (period != null) require(PERIOD.matches(period)) { "BI_PERIOD_INVALID" }
    val now = Instant.now()
    return scheduleRepository.save(
      ExportSchedule(
        hospitalId = hospitalId,
        name = input.name.trim().take(160),
        exportType = type,
        period = period,
        cadence = cadence,
        recipients = input.recipients?.trim()?.take(500),
        enabled = input.enabled ?: true,
        nextRunAt = now.plus(Duration.ofMinutes(1)),
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun updateSchedule(
    id: UUID,
    hospitalId: UUID,
    input: ExportScheduleInput,
    actorId: UUID?,
  ): ExportSchedule {
    val schedule = scheduleRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BI_EXPORT_SCHEDULE_NOT_FOUND")
    if (input.name.isNotBlank()) schedule.name = input.name.trim().take(160)
    val type = input.exportType.trim().uppercase()
    require(type in EXPORT_TYPES) { "BI_EXPORT_TYPE_INVALID" }
    schedule.exportType = type
    val cadence = input.cadence.trim().uppercase()
    require(cadence in CADENCES) { "BI_EXPORT_CADENCE_INVALID" }
    schedule.cadence = cadence
    input.period?.trim()?.takeIf { it.isNotBlank() }?.let {
      require(PERIOD.matches(it)) { "BI_PERIOD_INVALID" }
      schedule.period = it
    }
    schedule.recipients = input.recipients?.trim()?.take(500)
    input.enabled?.let { schedule.enabled = it }
    schedule.updatedBy = actorId
    return scheduleRepository.save(schedule)
  }

  @Transactional
  fun deleteSchedule(
    id: UUID,
    hospitalId: UUID,
  ) {
    val schedule = scheduleRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BI_EXPORT_SCHEDULE_NOT_FOUND")
    scheduleRepository.delete(schedule)
  }

  @Transactional
  fun runSchedule(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): ExportRun {
    val schedule = scheduleRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BI_EXPORT_SCHEDULE_NOT_FOUND")
    return execute(schedule, actorId)
  }

  @Transactional
  fun runNow(
    hospitalId: UUID,
    exportType: String,
    period: String?,
    actorId: UUID?,
  ): ExportRun {
    val type = exportType.trim().uppercase()
    require(type in EXPORT_TYPES) { "BI_EXPORT_TYPE_INVALID" }
    val resolvedPeriod = period?.trim()?.takeIf { it.isNotBlank() } ?: currentPeriod()
    require(PERIOD.matches(resolvedPeriod)) { "BI_PERIOD_INVALID" }
    val pseudo = ExportSchedule(hospitalId = hospitalId, name = "On-demand $type", exportType = type, period = resolvedPeriod)
    return execute(pseudo, actorId)
  }

  @Transactional
  fun runs(hospitalId: UUID): List<ExportRun> = runRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId).take(100)

  @Transactional(readOnly = true)
  fun run(
    id: UUID,
    hospitalId: UUID,
  ): ExportRun = runRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BI_EXPORT_RUN_NOT_FOUND")

  @Transactional
  fun boardPacks(
    hospitalId: UUID,
    period: String?,
  ): List<Map<String, Any?>> {
    val rows =
      if (period.isNullOrBlank()) {
        boardPackRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId)
      } else {
        require(PERIOD.matches(period)) { "BI_PERIOD_INVALID" }
        boardPackRepository.findByHospitalIdAndPeriodOrderByGeneratedAtDesc(hospitalId, period)
      }
    return rows.map { pack ->
      mapOf(
        "id" to pack.id,
        "hospitalId" to pack.hospitalId,
        "period" to pack.period,
        "title" to pack.title,
        "generatedBy" to pack.generatedBy,
        "generatedAt" to pack.generatedAt,
      )
    }
  }

  @Transactional
  fun generateBoardPack(
    hospitalId: UUID,
    period: String,
    actorId: UUID?,
  ): BoardPack {
    require(PERIOD.matches(period)) { "BI_PERIOD_INVALID" }
    val html = biService.boardPackHtml(hospitalId, period)
    return boardPackRepository.save(
      BoardPack(
        hospitalId = hospitalId,
        period = period,
        title = "Management Board Pack - $period",
        html = html,
        generatedBy = actorId,
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun boardPack(
    id: UUID,
    hospitalId: UUID,
  ): BoardPack = boardPackRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BI_BOARD_PACK_NOT_FOUND")

  @Scheduled(cron = "0 15 * * * *")
  fun runDueSchedules() {
    val due = scheduleRepository.findByEnabledTrueAndNextRunAtBefore(Instant.now())
    due.forEach { schedule ->
      runCatching { execute(schedule, null) }
    }
  }

  private fun execute(
    schedule: ExportSchedule,
    actorId: UUID?,
  ): ExportRun {
    val period = schedule.period?.takeIf { PERIOD.matches(it) } ?: currentPeriod()
    val (content, rowCount) =
      when (schedule.exportType) {
        "BOARD_PACK" -> {
          val html = biService.boardPackHtml(schedule.hospitalId, period)
          boardPackRepository.save(
            BoardPack(
              hospitalId = schedule.hospitalId,
              period = period,
              title = "Management Board Pack - $period",
              html = html,
              generatedBy = actorId,
            ).also { it.createdBy = actorId },
          )
          html to html.lines().size
        }

        "QUALITY_CSV" -> {
          val dash = analyticsService.qualityDashboard(schedule.hospitalId)
          val csv =
            buildString {
              appendLine("code,label,value,unit,target,status,basis")
              dash.indicators.forEach {
                appendLine("${it.code},${csvCell(it.label)},${it.value},${it.unit},${csvCell(it.target)},${it.status},${csvCell(it.basis)}")
              }
            }
          csv to (dash.indicators.size + 1)
        }

        "POPULATION_HEALTH_CSV" -> {
          val view = analyticsService.populationHealth(schedule.hospitalId)
          val csv =
            buildString {
              appendLine("section,key,value")
              appendLine("summary,totalPatients,${view.totalPatients}")
              appendLine("summary,admissionsActive,${view.admissionsActive}")
              appendLine("summary,chronicDiseasePatients,${view.chronicDiseasePatients}")
              appendLine("summary,avgEncountersPerPatient,${view.avgEncountersPerPatient}")
              view.ageBands.forEach { appendLine("ageBand,${csvCell(it.label)},${it.count}") }
              view.genderDistribution.forEach { appendLine("gender,${csvCell(it.label)},${it.count}") }
              view.encounterTypes.forEach { appendLine("encounterType,${csvCell(it.label)},${it.count}") }
            }
          csv to csv.lines().size
        }

        else -> {
          val csv = biService.exportCsv(schedule.hospitalId, period)
          csv to csv.lines().size
        }
      }
    val now = Instant.now()
    val run =
      runRepository.save(
        ExportRun(
          scheduleId = schedule.id,
          hospitalId = schedule.hospitalId,
          exportType = schedule.exportType,
          period = period,
          status = "COMPLETED",
          rowCount = rowCount,
          content = content,
          generatedAt = now,
        ).also { it.createdBy = actorId },
      )
    if (schedule.id != null) {
      schedule.lastRunAt = now
      schedule.nextRunAt = nextRun(schedule.cadence, now)
      schedule.updatedBy = actorId
      scheduleRepository.save(schedule)
    }
    return run
  }

  private fun nextRun(
    cadence: String,
    from: Instant,
  ): Instant =
    when (cadence.uppercase()) {
      "DAILY" -> from.plus(Duration.ofDays(1))
      "WEEKLY" -> from.plus(Duration.ofDays(7))
      else -> from.plus(Duration.ofDays(30))
    }

  private fun currentPeriod(): String = LocalDate.now(ZoneOffset.UTC).toString().substring(0, 7)

  private fun csvCell(value: String?): String = "\"${(value ?: "").replace("\"", "\"\"")}\""
}
