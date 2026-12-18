package com.squamed.core.paediatrics.service

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.exp

data class GrowthResult(
  val bmi: Double?,
  val weightForAgePercentile: Double?,
  val heightForAgePercentile: Double?,
  val bmiPercentile: Double?,
  val growthStatus: String?,
)

/**
 * Approximate WHO-style growth percentile helper for the paediatric OPD screen.
 * It interpolates published median values and uses a proportional SD model, so the number is a
 * screening aid only - it is not a substitute for a validated WHO/CDC LMS table.
 */
object GrowthCalculator {
  private val weightMedian =
    listOf(
      0 to 3.3,
      3 to 6.0,
      6 to 7.9,
      9 to 8.9,
      12 to 9.6,
      18 to 10.9,
      24 to 12.2,
      36 to 14.3,
      48 to 16.3,
      60 to 18.3,
      84 to 23.0,
      120 to 30.0,
      180 to 55.0,
    )
  private val heightMedian =
    listOf(
      0 to 49.9,
      3 to 61.4,
      6 to 67.6,
      9 to 72.0,
      12 to 75.7,
      18 to 82.3,
      24 to 87.8,
      36 to 96.1,
      48 to 103.3,
      60 to 110.0,
      84 to 121.0,
      120 to 138.0,
      180 to 165.0,
    )
  private val bmiMedian =
    listOf(
      0 to 13.4,
      6 to 17.0,
      12 to 16.5,
      24 to 16.0,
      36 to 15.7,
      48 to 15.4,
      60 to 15.3,
      84 to 15.5,
      120 to 16.2,
      180 to 19.0,
    )

  fun ageMonthsAt(
    dateOfBirth: LocalDate,
    onDate: LocalDate,
  ): Int =
    ChronoUnit.MONTHS
      .between(dateOfBirth, onDate)
      .toInt()
      .coerceAtLeast(0)

  fun calculate(
    ageMonths: Int?,
    weightKg: Double?,
    heightCm: Double?,
  ): GrowthResult {
    val bmi =
      if (weightKg != null && heightCm != null && heightCm > 0) {
        round1(weightKg / ((heightCm / 100.0) * (heightCm / 100.0)))
      } else {
        null
      }
    if (ageMonths == null || ageMonths < 0) {
      return GrowthResult(bmi, null, null, null, null)
    }
    val weightPct =
      if (weightKg != null) {
        val median = interpolate(weightMedian, ageMonths)
        percentile(weightKg, median, median * 0.13)
      } else {
        null
      }
    val heightPct =
      if (heightCm != null) {
        val median = interpolate(heightMedian, ageMonths)
        percentile(heightCm, median, median * 0.045)
      } else {
        null
      }
    val bmiPct =
      if (bmi != null) {
        val median = interpolate(bmiMedian, ageMonths)
        percentile(bmi, median, maxOf(1.3, median * 0.08))
      } else {
        null
      }
    val status =
      when {
        ageMonths < 24 && weightPct != null -> {
          when {
            weightPct < 3.0 -> "underweight"
            weightPct > 97.0 -> "high_weight"
            else -> "normal"
          }
        }

        bmiPct != null -> {
          when {
            bmiPct < 5.0 -> "underweight"
            bmiPct < 85.0 -> "normal"
            bmiPct < 95.0 -> "overweight"
            else -> "obese"
          }
        }

        else -> {
          null
        }
      }
    return GrowthResult(bmi, weightPct, heightPct, bmiPct, status)
  }

  private fun interpolate(
    points: List<Pair<Int, Double>>,
    ageMonths: Int,
  ): Double {
    if (ageMonths <= points.first().first) return points.first().second
    if (ageMonths >= points.last().first) return points.last().second
    for (i in 0 until points.size - 1) {
      val (x0, y0) = points[i]
      val (x1, y1) = points[i + 1]
      if (ageMonths in x0..x1) {
        val ratio = (ageMonths - x0).toDouble() / (x1 - x0).toDouble()
        return y0 + ratio * (y1 - y0)
      }
    }
    return points.last().second
  }

  private fun percentile(
    value: Double,
    median: Double,
    sd: Double,
  ): Double {
    if (sd <= 0.0) return 50.0
    val z = (value - median) / sd
    return round1((normalCdf(z) * 100.0).coerceIn(0.1, 99.9))
  }

  private fun normalCdf(z: Double): Double {
    val t = 1.0 / (1.0 + 0.2316419 * abs(z))
    val d = 0.3989423 * exp(-z * z / 2.0)
    val p = d * t * (0.3193815 + t * (-0.3565638 + t * (1.781478 + t * (-1.821256 + t * 1.330274))))
    return if (z > 0) 1.0 - p else p
  }

  private fun round1(value: Double): Double = kotlin.math.round(value * 10.0) / 10.0
}
