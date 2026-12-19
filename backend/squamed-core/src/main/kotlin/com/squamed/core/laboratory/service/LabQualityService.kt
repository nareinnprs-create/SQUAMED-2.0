package com.squamed.core.laboratory.service

import com.squamed.core.laboratory.domain.LabCalibrationRecord
import com.squamed.core.laboratory.repository.LabCalibrationRepository
import com.squamed.core.laboratory.repository.QcRunRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

data class CalibrationInput(
  val instrument: String,
  val testCode: String,
  val calibrationType: String? = null,
  val standardLot: String? = null,
  val expectedValue: BigDecimal? = null,
  val measuredValue: BigDecimal? = null,
  val unit: String? = null,
  val acceptanceLimitPct: Double? = null,
  val result: String? = null,
  val notes: String? = null,
  val performedAt: Instant? = null,
  val nextDueAt: Instant? = null,
)

data class CalibrationView(
  val id: UUID?,
  val hospitalId: UUID,
  val instrument: String,
  val testCode: String,
  val calibrationType: String,
  val standardLot: String?,
  val expectedValue: BigDecimal?,
  val measuredValue: BigDecimal?,
  val unit: String?,
  val acceptanceLimitPct: Double,
  val deviationPct: Double?,
  val result: String,
  val notes: String?,
  val performedBy: UUID?,
  val performedAt: Instant?,
  val nextDueAt: Instant?,
) {
  companion object {
    fun from(entity: LabCalibrationRecord) =
      CalibrationView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        instrument = entity.instrument,
        testCode = entity.testCode,
        calibrationType = entity.calibrationType,
        standardLot = entity.standardLot,
        expectedValue = entity.expectedValue,
        measuredValue = entity.measuredValue,
        unit = entity.unit,
        acceptanceLimitPct = entity.acceptanceLimitPct,
        deviationPct = entity.deviationPct,
        result = entity.result,
        notes = entity.notes,
        performedBy = entity.performedBy,
        performedAt = entity.performedAt,
        nextDueAt = entity.nextDueAt,
      )
  }
}

data class LeveyJenningsPointView(
  val id: UUID?,
  val runAt: Instant?,
  val observedValue: Double,
  val targetMean: Double,
  val targetSd: Double,
  val zValue: Double,
  val westgardRules: List<String>,
  val status: String,
  val instrument: String?,
  val level: String,
  val note: String?,
)

data class LeveyJenningsView(
  val testCode: String,
  val level: String?,
  val instrument: String?,
  val targetMean: Double?,
  val targetSd: Double?,
  val acceptedCount: Int,
  val warningCount: Int,
  val rejectedCount: Int,
  val points: List<LeveyJenningsPointView>,
)

@Service
class LabQualityService(
  private val calibrationRepository: LabCalibrationRepository,
  private val qcRunRepository: QcRunRepository,
) {
  @Transactional
  fun createCalibration(
    hospitalId: UUID,
    input: CalibrationInput,
    actorId: UUID?,
  ): CalibrationView {
    val instrument = input.instrument.trim()
    val testCode = input.testCode.trim().uppercase()
    require(instrument.isNotEmpty()) { "CALIBRATION_INSTRUMENT_REQUIRED" }
    require(testCode.isNotEmpty()) { "CALIBRATION_TEST_REQUIRED" }
    val type =
      input.calibrationType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ROUTINE"
    val limit = input.acceptanceLimitPct ?: 2.0
    require(limit > 0.0) { "CALIBRATION_LIMIT_INVALID" }
    val expected = input.expectedValue
    val measured = input.measuredValue
    val providedResult =
      input.result
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
    if (providedResult != null && providedResult !in setOf("PASS", "FAIL")) {
      throw IllegalArgumentException("CALIBRATION_RESULT_INVALID")
    }
    var deviation: Double? = null
    val computed: String? =
      if (expected != null && measured != null) {
        val dev =
          if (expected.compareTo(BigDecimal.ZERO) == 0) {
            if (measured.compareTo(BigDecimal.ZERO) == 0) 0.0 else 100.0
          } else {
            measured
              .subtract(expected)
              .abs()
              .divide(expected.abs(), 6, RoundingMode.HALF_UP)
              .multiply(BigDecimal.valueOf(100))
              .toDouble()
          }
        deviation = dev
        if (dev <= limit) "PASS" else "FAIL"
      } else {
        null
      }
    val result = computed ?: providedResult ?: throw IllegalArgumentException("CALIBRATION_RESULT_REQUIRED")
    if (computed != null && providedResult != null && computed != providedResult) {
      throw IllegalArgumentException("CALIBRATION_RESULT_MISMATCH")
    }
    val saved =
      calibrationRepository.save(
        LabCalibrationRecord(
          hospitalId = hospitalId,
          instrument = instrument,
          testCode = testCode,
          calibrationType = type,
          standardLot = input.standardLot?.trim()?.ifEmpty { null },
          expectedValue = expected,
          measuredValue = measured,
          unit = input.unit?.trim()?.ifEmpty { null },
          acceptanceLimitPct = limit,
          deviationPct = deviation,
          result = result,
          notes =
            input.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
          performedBy = actorId,
          performedAt = input.performedAt ?: Instant.now(),
          nextDueAt = input.nextDueAt,
        ).also { it.createdBy = actorId },
      )
    return CalibrationView.from(saved)
  }

  @Transactional(readOnly = true)
  fun calibrations(
    hospitalId: UUID?,
    instrument: String?,
    testCode: String?,
  ): List<CalibrationView> {
    val instrumentFilter = instrument?.trim()?.ifEmpty { null }
    val testFilter = testCode?.trim()?.ifEmpty { null }
    val rows =
      if (hospitalId !=
        null
      ) {
        calibrationRepository.findByHospitalIdOrderByPerformedAtDesc(hospitalId)
      } else {
        calibrationRepository.findAllByOrderByPerformedAtDesc()
      }
    return rows
      .filter { instrumentFilter == null || it.instrument.equals(instrumentFilter, ignoreCase = true) }
      .filter { testFilter == null || it.testCode.equals(testFilter, ignoreCase = true) }
      .map { CalibrationView.from(it) }
  }

  @Transactional(readOnly = true)
  fun leveyJennings(
    hospitalId: UUID?,
    testCode: String,
    level: String?,
    instrument: String?,
  ): LeveyJenningsView {
    val code = testCode.trim()
    require(code.isNotEmpty()) { "QC_TEST_CODE_REQUIRED" }
    val normalizedLevel = level?.trim()?.uppercase()?.ifEmpty { null }
    val normalizedInstrument = instrument?.trim()?.ifEmpty { null }
    val rows =
      qcRunRepository
        .findAllForHospital(hospitalId)
        .filter { it.testCode.equals(code, ignoreCase = true) }
        .filter { normalizedLevel == null || it.level.equals(normalizedLevel, ignoreCase = true) }
        .filter { normalizedInstrument == null || it.instrument.equals(normalizedInstrument, ignoreCase = true) }
        .sortedWith(compareBy({ it.runAt }, { it.createdAt }))
    val points =
      rows.map { run ->
        val z = if (run.targetSd > 0.0) (run.observedValue - run.targetMean) / run.targetSd else 0.0
        LeveyJenningsPointView(
          id = run.id,
          runAt = run.runAt,
          observedValue = run.observedValue,
          targetMean = run.targetMean,
          targetSd = run.targetSd,
          zValue = z,
          westgardRules =
            run.westgardRules
              ?.split(",")
              ?.map { it.trim() }
              ?.filter { it.isNotEmpty() } ?: emptyList(),
          status = run.status,
          instrument = run.instrument,
          level = run.level,
          note = run.note,
        )
      }
    val latest = rows.lastOrNull()
    return LeveyJenningsView(
      testCode = code.uppercase(),
      level = normalizedLevel,
      instrument = normalizedInstrument,
      targetMean = latest?.targetMean,
      targetSd = latest?.targetSd,
      acceptedCount = rows.count { it.status == "ACCEPTED" },
      warningCount = rows.count { it.status == "WARNING" },
      rejectedCount = rows.count { it.status == "REJECTED" },
      points = points,
    )
  }
}
