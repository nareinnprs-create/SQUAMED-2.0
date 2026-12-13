package com.squamed.core.bi.service

import com.squamed.core.emergency.repository.EmergencyRegistrationRepository
import com.squamed.core.hospitalconfig.repository.BedRepository
import com.squamed.core.surgery.repository.OtRoomRepository
import com.squamed.core.surgery.repository.SurgeryScheduleRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

data class FlowForecast(
  /** What is true right now. */
  val current: Map<String, Int>,
  /** The deterministic projection, with the rule that produced it. */
  val projected: Map<String, Int>,
  val basis: List<String>,
)

data class OperationsTwinView(
  val generatedAt: Instant,
  val ed: FlowForecast,
  val beds: FlowForecast,
  val theatre: FlowForecast,
)

/**
 * H2.3 operations twin v1. Not a model: three flows, each projected from the state the hospital is
 * actually in, with the arithmetic returned alongside so a duty manager can argue with it.
 *
 *   ED wait      = waiting x (mean triage-to-disposition today / ED rooms in use)
 *   beds in 4h   = occupied + admissions today/24h x 4 - discharges today/24h x 4
 *   theatre load = scheduled minutes today / (OT rooms x 8h)
 */
@Service
class OperationsTwinService(
  private val emergencyRepository: EmergencyRegistrationRepository,
  private val bedRepository: BedRepository,
  private val surgeryRepository: SurgeryScheduleRepository,
  private val otRoomRepository: OtRoomRepository,
) {
  @Transactional(readOnly = true)
  fun twin(hospitalId: UUID): OperationsTwinView {
    val now = Instant.now()
    val zone = ZoneId.of("Asia/Kolkata")
    val dayStart = LocalDate.now(zone).atStartOfDay(zone).toInstant()

    val arrivals = emergencyRepository.findAllForHospital(hospitalId)
    val waiting = arrivals.count { it.status == "registered" || it.status == "triaged" }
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
    val edWait = ((waiting.toLong() * meanEdMinutes) / edRooms).toInt()

    val beds = bedRepository.findByHospitalId(hospitalId)
    val occupied = beds.count { it.status == "occupied" }
    val admissionsToday = arrivals.count { !it.arrivalAt.isBefore(dayStart) }
    val bedForecast = occupied + ((admissionsToday / 24.0) * 4).toInt()

    val surgeries = surgeryRepository.findAllForHospital(hospitalId)
    val todayMinutes =
      surgeries
        .filter { !it.scheduledStartAt.isBefore(dayStart) }
        .sumOf { schedule ->
          val end = schedule.scheduledEndAt ?: schedule.scheduledStartAt.plusSeconds(3600)
          Duration.between(schedule.scheduledStartAt, end).toMinutes()
        }
    val rooms = otRoomRepository.findByHospitalId(hospitalId).count { it.status == "operational" }.coerceAtLeast(1)
    val otLoad = ((todayMinutes.toDouble() / (rooms * 480)) * 100).toInt().coerceIn(0, 200)

    return OperationsTwinView(
      generatedAt = now,
      ed =
        FlowForecast(
          current = mapOf("waiting" to waiting, "inTreatment" to (edRooms - waiting).coerceAtLeast(0)),
          projected = mapOf("waitMinutesForNextArrival" to edWait),
          basis =
            listOf(
              "mean triage-to-disposition today: $meanEdMinutes min over ${dispositions.size} closed arrivals",
              "ED rooms in use: $edRooms, waiting: $waiting",
            ),
        ),
      beds =
        FlowForecast(
          current = mapOf("total" to beds.size, "occupied" to occupied, "available" to beds.count { it.status == "available" }),
          projected = mapOf("occupiedIn4h" to bedForecast.coerceAtMost(beds.size)),
          basis =
            listOf(
              "ED arrivals today: $admissionsToday used as the admission rate proxy",
              "no discharge plan is counted; the projection is an upper bound",
            ),
        ),
      theatre =
        FlowForecast(
          current = mapOf("roomsOperational" to rooms, "scheduledMinutesToday" to todayMinutes.toInt()),
          projected = mapOf("loadPercent" to otLoad),
          basis = listOf("$rooms operational OT rooms x 480 min as the day's capacity"),
        ),
    )
  }
}
