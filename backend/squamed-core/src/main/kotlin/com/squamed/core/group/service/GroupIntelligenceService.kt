package com.squamed.core.group.service

import com.squamed.core.emergency.repository.EmergencyRegistrationRepository
import com.squamed.core.hospitalconfig.repository.BedRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.ipd.repository.AdmissionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

data class HospitalCapacity(
  val hospitalId: UUID,
  val name: String,
  val code: String,
  val bedsTotal: Int,
  val bedsFree: Int,
  val occupancyPct: BigDecimal,
  val edWaiting: Int,
  val admissions: Int,
  /** 0-100: higher is a better place to move this patient. */
  val transferScore: Int,
  val reasons: List<String>,
)

data class GroupIntelligenceView(
  val groupId: UUID,
  val hospitals: List<HospitalCapacity>,
  val totals: Map<String, Int>,
)

data class BenchmarkRow(
  val label: String,
  val metric: String,
  val value: BigDecimal,
  val rank: Int,
)

data class BenchmarkBoardView(
  val groupId: UUID,
  val metric: String,
  val rows: List<BenchmarkRow>,
  val optedIn: Int,
)

/**
 * H4.1/H4.2: what the group knows about its own capacity, and the transfer recommendation that
 * follows from it. Deterministic on purpose - a duty manager can see why one hospital beat another.
 */
@Service
class GroupIntelligenceService(
  private val hospitalRepository: HospitalRepository,
  private val bedRepository: BedRepository,
  private val emergencyRepository: EmergencyRegistrationRepository,
  private val admissionRepository: AdmissionRepository,
) {
  @Transactional(readOnly = true)
  fun intelligence(groupId: UUID): GroupIntelligenceView {
    val hospitals = hospitalRepository.findAll().filter { it.groupId == groupId }
    val capacity = hospitals.map { capacityOf(it.id!!, it.name, it.code) }
    return GroupIntelligenceView(
      groupId = groupId,
      hospitals = capacity,
      totals =
        mapOf(
          "bedsTotal" to capacity.sumOf { it.bedsTotal },
          "bedsFree" to capacity.sumOf { it.bedsFree },
          "edWaiting" to capacity.sumOf { it.edWaiting },
          "admissions" to capacity.sumOf { it.admissions },
        ),
    )
  }

  @Transactional(readOnly = true)
  fun transferRecommendations(
    groupId: UUID,
    fromHospitalId: UUID?,
  ): List<HospitalCapacity> =
    hospitalRepository
      .findAll()
      .filter { it.groupId == groupId && it.id != fromHospitalId }
      .map { capacityOf(it.id!!, it.name, it.code) }
      .sortedByDescending { it.transferScore }

  @Transactional(readOnly = true)
  fun benchmarks(
    groupId: UUID,
    metric: String,
  ): BenchmarkBoardView {
    val optedIn = hospitalRepository.findAll().filter { it.groupId == groupId && it.benchmarksOptIn }
    val values =
      optedIn.map { hospital ->
        val capacity = capacityOf(hospital.id!!, hospital.name, hospital.code)
        hospital to
          when (metric.uppercase()) {
            "ED_WAIT" -> BigDecimal.valueOf(capacity.edWaiting.toLong())
            "FREE_BEDS" -> BigDecimal.valueOf(capacity.bedsFree.toLong())
            else -> capacity.occupancyPct
          }
      }
    // Anonymised: a hospital sees its rank, not its peers' names.
    val ranked = values.sortedBy { it.second }
    return BenchmarkBoardView(
      groupId = groupId,
      metric = metric.uppercase(),
      rows =
        ranked.mapIndexed { index, (_, value) ->
          BenchmarkRow(label = "Hospital ${index + 1}", metric = metric.uppercase(), value = value, rank = index + 1)
        },
      optedIn = optedIn.size,
    )
  }

  private fun capacityOf(
    hospitalId: UUID,
    name: String,
    code: String,
  ): HospitalCapacity {
    val beds = bedRepository.findByHospitalId(hospitalId)
    val occupied = beds.count { it.status == "occupied" }
    val free = beds.count { it.status == "available" }
    val arrivals = emergencyRepository.findAllForHospital(hospitalId)
    val waiting = arrivals.count { it.status == "registered" || it.status == "triaged" }
    val admissions = admissionRepository.findAllByHospital(hospitalId).count { it.status == "admitted" }
    val occupancy =
      if (beds.isEmpty()) {
        BigDecimal.ZERO
      } else {
        BigDecimal.valueOf(occupied.toLong() * 100).divide(BigDecimal.valueOf(beds.size.toLong()), 1, RoundingMode.HALF_UP)
      }
    // Score: free beds dominate, ED pressure and occupancy push away.
    val score = (free * 8 - waiting * 5 - (occupancy.toDouble() / 10).toInt()).coerceIn(0, 100)
    val reasons =
      buildList {
        add("$free of ${beds.size} beds free")
        add("$waiting waiting in ED")
        add("$admissions inpatients")
      }
    return HospitalCapacity(
      hospitalId = hospitalId,
      name = name,
      code = code,
      bedsTotal = beds.size,
      bedsFree = free,
      occupancyPct = occupancy,
      edWaiting = waiting,
      admissions = admissions,
      transferScore = score,
      reasons = reasons,
    )
  }
}
