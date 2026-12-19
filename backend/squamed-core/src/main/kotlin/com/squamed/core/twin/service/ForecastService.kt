package com.squamed.core.twin.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.emergency.repository.EmergencyRegistrationRepository
import com.squamed.core.hospitalconfig.repository.BedRepository
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.surgery.repository.OtRoomRepository
import com.squamed.core.surgery.repository.SurgeryScheduleRepository
import com.squamed.core.twin.domain.ForecastRun
import com.squamed.core.twin.repository.ForecastRunRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

data class ForecastRunView(
  val id: UUID?,
  val hospitalId: UUID,
  val horizonHours: Int,
  val generatedAt: Instant,
  val summary: String?,
  val forecast: JsonNode,
  val basis: JsonNode,
)

// E3: operational twin forecasts over a configurable horizon. Deterministic arithmetic over live
// hospital state; the projection and its basis are stored together so duty managers can audit it.
@Service
class ForecastService(
  private val forecastRunRepository: ForecastRunRepository,
  private val bedRepository: BedRepository,
  private val admissionRepository: AdmissionRepository,
  private val emergencyRepository: EmergencyRegistrationRepository,
  private val surgeryRepository: SurgeryScheduleRepository,
  private val otRoomRepository: OtRoomRepository,
  private val objectMapper: ObjectMapper,
) {
  @Transactional
  fun generate(
    hospitalId: UUID,
    horizonHours: Int,
    actorId: UUID?,
  ): ForecastRunView {
    val horizon = horizonHours.coerceIn(1, 168)
    val now = Instant.now()
    val zone = ZoneId.of("Asia/Kolkata")
    val dayStart = LocalDate.now(zone).atStartOfDay(zone).toInstant()
    val horizonEnd = now.plus(Duration.ofHours(horizon.toLong()))
    val fraction = BigDecimal.valueOf(horizon.toLong()).divide(BigDecimal.valueOf(24), 4, RoundingMode.HALF_UP)

    val beds = bedRepository.findByHospitalId(hospitalId)
    val bedsTotal = beds.size
    val occupied = beds.count { it.status.equals("occupied", ignoreCase = true) }
    val available = beds.count { it.status.equals("available", ignoreCase = true) }
    val admissions = admissionRepository.findAllByHospital(hospitalId)
    val weekAgo = now.minus(Duration.ofDays(7))
    val recentAdmissions = admissions.count { it.admittedAt != null && it.admittedAt!!.isAfter(weekAgo) }
    val avgDailyAdmissions = BigDecimal.valueOf(recentAdmissions.toLong()).divide(BigDecimal.valueOf(7), 4, RoundingMode.HALF_UP)
    val expectedAdmissions = avgDailyAdmissions.multiply(fraction).setScale(2, RoundingMode.HALF_UP)
    val expectedDischarges =
      BigDecimal
        .valueOf(
          admissions
            .count { a ->
              a.status == "admitted" &&
                a.expectedDischargeAt != null &&
                a.expectedDischargeAt!!.isAfter(now) &&
                a.expectedDischargeAt!!.isBefore(horizonEnd)
            }.toLong(),
        ).setScale(2, RoundingMode.HALF_UP)
    val projectedOccupied =
      BigDecimal
        .valueOf(occupied.toLong())
        .add(expectedAdmissions)
        .subtract(expectedDischarges)
        .setScale(0, RoundingMode.HALF_UP)
        .toInt()
        .coerceIn(0, bedsTotal)
    val projectedOccupancyPct =
      if (bedsTotal == 0) {
        BigDecimal.ZERO
      } else {
        BigDecimal
          .valueOf(projectedOccupied.toLong() * 100)
          .divide(BigDecimal.valueOf(bedsTotal.toLong()), 2, RoundingMode.HALF_UP)
      }

    val arrivals = emergencyRepository.findAllForHospital(hospitalId)
    val waiting = arrivals.count { it.status == "registered" || it.status == "triaged" }
    val arrivalsLast24h = arrivals.count { !it.arrivalAt.isBefore(now.minus(Duration.ofHours(24))) }
    val dispositions =
      arrivals.mapNotNull { registration ->
        val arrived = registration.arrivalAt
        val closed = registration.dischargedAt ?: registration.updatedAt
        if (registration.status == "discharged" && closed != null && !arrived.isBefore(dayStart)) {
          Duration.between(arrived, closed).toMinutes()
        } else {
          null
        }
      }
    val meanEdMinutes = if (dispositions.isEmpty()) 60L else dispositions.average().toLong().coerceAtLeast(15)
    val edRooms = arrivals.count { it.status != "discharged" }.coerceAtLeast(1)
    val projectedEdArrivals = BigDecimal.valueOf(arrivalsLast24h.toLong()).multiply(fraction).setScale(2, RoundingMode.HALF_UP)
    val projectedEdWaiting = waiting + projectedEdArrivals.setScale(0, RoundingMode.HALF_UP).toInt()
    val projectedWaitMinutes = ((projectedEdWaiting.toLong() * meanEdMinutes) / edRooms).toInt()

    val surgeries =
      surgeryRepository
        .findAllForHospital(hospitalId)
        .filter { it.status !in setOf("cancelled", "completed") && !it.scheduledStartAt.isAfter(horizonEnd) }
    val scheduledMinutes =
      surgeries.sumOf { schedule ->
        val end = schedule.scheduledEndAt ?: schedule.scheduledStartAt.plusSeconds(3600)
        Duration.between(schedule.scheduledStartAt, end).toMinutes().coerceAtLeast(0)
      }
    val rooms = otRoomRepository.findByHospitalId(hospitalId).count { it.status == "operational" }.coerceAtLeast(1)
    val capacityMinutes = (rooms * 480 * maxOf(1, kotlin.math.ceil(horizon / 24.0).toInt()))
    val theatreUtilPct = ((scheduledMinutes.toDouble() / capacityMinutes) * 100).toInt().coerceIn(0, 200)

    val bedConfidence =
      (if (bedsTotal == 0) 0.4 else 0.6 + minOf(0.25, bedsTotal * 0.01) + minOf(0.08, recentAdmissions * 0.01)).coerceIn(0.4, 0.93)
    val edConfidence = (0.55 + minOf(0.25, arrivals.size * 0.03) + (if (dispositions.isNotEmpty()) 0.1 else 0.0)).coerceIn(0.4, 0.92)
    val theatreConfidence = (0.62 + (if (rooms > 0) 0.12 else -0.15) + minOf(0.18, surgeries.size * 0.03)).coerceIn(0.4, 0.92)
    val bedExplanation =
      listOf(
        "Current occupancy $occupied/$bedsTotal beds ($available available).",
        "7-day admission run-rate ${avgDailyAdmissions.setScale(2, RoundingMode.HALF_UP)}/day " +
          "scaled to ${horizon}h gives $expectedAdmissions expected admissions.",
        "Planned discharges inside the horizon: $expectedDischarges; projected occupancy $projectedOccupied/$bedsTotal ($projectedOccupancyPct%).",
      )
    val edExplanation =
      listOf(
        "Waiting now $waiting; arrivals in last 24h $arrivalsLast24h scaled to ${horizon}h = $projectedEdArrivals.",
        "Mean triage-to-disposition $meanEdMinutes min over ${dispositions.size} closed arrivals today; ED rooms in use $edRooms.",
        "Projected waiting $projectedEdWaiting and wait $projectedWaitMinutes min for the next arrival.",
      )
    val theatreExplanation =
      listOf(
        "$rooms operational OT rooms x 480 min/day as capacity for ${horizon}h.",
        "${surgeries.size} scheduled cases need $scheduledMinutes minutes inside the horizon.",
        "Projected theatre load $theatreUtilPct%.",
      )
    val forecast =
      mapOf(
        "beds" to
          mapOf(
            "total" to bedsTotal,
            "occupiedNow" to occupied,
            "availableNow" to available,
            "expectedAdmissions" to expectedAdmissions,
            "expectedDischarges" to expectedDischarges,
            "projectedOccupied" to projectedOccupied,
            "projectedOccupancyPct" to projectedOccupancyPct,
            "confidence" to BigDecimal.valueOf(bedConfidence).setScale(2, RoundingMode.HALF_UP),
            "explanation" to bedExplanation,
          ),
        "ed" to
          mapOf(
            "waitingNow" to waiting,
            "arrivalsLast24h" to arrivalsLast24h,
            "projectedArrivals" to projectedEdArrivals,
            "projectedWaiting" to projectedEdWaiting,
            "projectedWaitMinutes" to projectedWaitMinutes,
            "confidence" to BigDecimal.valueOf(edConfidence).setScale(2, RoundingMode.HALF_UP),
            "explanation" to edExplanation,
          ),
        "theatre" to
          mapOf(
            "scheduledCasesInHorizon" to surgeries.size,
            "scheduledMinutes" to scheduledMinutes,
            "operationalRooms" to rooms,
            "projectedUtilizationPct" to theatreUtilPct,
            "confidence" to BigDecimal.valueOf(theatreConfidence).setScale(2, RoundingMode.HALF_UP),
            "explanation" to theatreExplanation,
          ),
        "confidence" to BigDecimal.valueOf((bedConfidence + edConfidence + theatreConfidence) / 3).setScale(2, RoundingMode.HALF_UP),
        "explanation" to (bedExplanation + edExplanation + theatreExplanation),
      )
    val basis =
      listOf(
        "7-day admission run-rate ${avgDailyAdmissions.setScale(2, RoundingMode.HALF_UP)}/day scaled to ${horizon}h",
        "expected discharges from planned discharge times inside the horizon",
        "ED mean triage-to-disposition $meanEdMinutes min over ${dispositions.size} closed arrivals today",
        "$rooms operational OT rooms x 480 min/day as capacity",
        "deterministic projection; no external model",
      )
    val summary =
      "Beds $projectedOccupied/$bedsTotal ($projectedOccupancyPct%) in ${horizon}h; " +
        "ED projected waiting $projectedEdWaiting, wait $projectedWaitMinutes min; theatre load $theatreUtilPct%"
    val forecastJson = objectMapper.writeValueAsString(forecast)
    val basisJson = objectMapper.writeValueAsString(basis)
    val saved =
      forecastRunRepository.save(
        ForecastRun(
          hospitalId = hospitalId,
          horizonHours = horizon,
          generatedAt = now,
          summary = summary,
          forecastJson = forecastJson,
          basisJson = basisJson,
        ).also { it.createdBy = actorId },
      )
    return view(saved)
  }

  @Transactional(readOnly = true)
  fun latest(hospitalId: UUID): ForecastRunView? = forecastRunRepository.findTopByHospitalIdOrderByGeneratedAtDesc(hospitalId)?.let(::view)

  @Transactional(readOnly = true)
  fun history(hospitalId: UUID): List<ForecastRunView> = forecastRunRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId).take(50).map(::view)

  private fun view(run: ForecastRun): ForecastRunView =
    ForecastRunView(
      id = run.id,
      hospitalId = run.hospitalId,
      horizonHours = run.horizonHours,
      generatedAt = run.generatedAt,
      summary = run.summary,
      forecast = objectMapper.readTree(run.forecastJson),
      basis = run.basisJson?.let { objectMapper.readTree(it) } ?: objectMapper.createArrayNode(),
    )
}
