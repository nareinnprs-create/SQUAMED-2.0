package com.squamed.core.analytics.service

import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.emergency.repository.EmergencyRegistrationRepository
import com.squamed.core.hospitalconfig.domain.Hospital
import com.squamed.core.hospitalconfig.repository.BedRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.insurance.repository.ClaimRepository
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.laboratory.repository.CriticalResultRepository
import com.squamed.core.laboratory.repository.LabOrderRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.scheduling.repository.AppointmentRepository
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

data class QualityIndicator(
  val code: String,
  val label: String,
  val value: BigDecimal,
  val unit: String,
  val target: String,
  val status: String,
  val basis: String,
)

data class QualityDashboardView(
  val hospitalId: UUID,
  val generatedAt: Instant,
  val indicators: List<QualityIndicator>,
  val overallStatus: String,
)

data class PopulationBand(
  val label: String,
  val count: Long,
)

data class PopulationHealthView(
  val hospitalId: UUID,
  val totalPatients: Long,
  val ageBands: List<PopulationBand>,
  val genderDistribution: List<PopulationBand>,
  val topDiagnoses: List<Map<String, Any?>>,
  val encounterTypes: List<PopulationBand>,
  val admissionsActive: Long,
  val chronicDiseasePatients: Long,
  val avgEncountersPerPatient: BigDecimal,
)

data class BenchmarkRowView(
  val label: String,
  val value: BigDecimal,
  val rank: Int,
  val you: Boolean,
)

data class BenchmarkBoard(
  val metric: String,
  val unit: String,
  val higherIsBetter: Boolean,
  val rows: List<BenchmarkRowView>,
)

data class GroupBenchmarkingView(
  val available: Boolean,
  val reason: String? = null,
  val groupId: UUID? = null,
  val hospitalId: UUID? = null,
  val hospitals: Int = 0,
  val optedIn: Int = 0,
  val boards: List<BenchmarkBoard> = emptyList(),
)

// E3: quality dashboards, population-health views and group benchmarking.
@Service
class ExpandedAnalyticsService(
  private val patientRepository: PatientRecordRepository,
  private val appointmentRepository: AppointmentRepository,
  private val labOrderRepository: LabOrderRepository,
  private val criticalResultRepository: CriticalResultRepository,
  private val bedRepository: BedRepository,
  private val admissionRepository: AdmissionRepository,
  private val invoiceRepository: InvoiceRepository,
  private val claimRepository: ClaimRepository,
  private val emergencyRepository: EmergencyRegistrationRepository,
  private val hospitalRepository: HospitalRepository,
) {
  @PersistenceContext
  private lateinit var entityManager: EntityManager

  @Transactional(readOnly = true)
  fun qualityDashboard(hospitalId: UUID): QualityDashboardView {
    val indicators = mutableListOf<QualityIndicator>()
    val appointments = appointmentRepository.pageFirst(hospitalId, null, null, null, PageRequest.of(0, 1000))
    val completed = appointments.count { it.status == "completed" }
    val noShow = appointments.count { it.status == "no-show" }
    val noShowRate =
      if (completed + noShow == 0) {
        BigDecimal.ZERO
      } else {
        BigDecimal.valueOf(noShow.toLong() * 100).divide(BigDecimal.valueOf((completed + noShow).toLong()), 2, RoundingMode.HALF_UP)
      }
    indicators +=
      QualityIndicator(
        "APPOINTMENT_NO_SHOW_RATE",
        "Appointment no-show rate",
        noShowRate,
        "%",
        "<= 10%",
        if (noShowRate <= BigDecimal("10")) "ON_TARGET" else "OFF_TARGET",
        "$noShow no-shows of ${completed + noShow} resolved appointments",
      )

    val critical = criticalResultRepository.findAllForHospital(hospitalId)
    val acked = critical.filter { it.status == "ACKNOWLEDGED" && it.ackedAt != null }
    val withinSla =
      acked.count { row ->
        val created = row.createdAt
        val ackedAt = row.ackedAt
        if (created == null || ackedAt == null) false else Duration.between(created, ackedAt).toMinutes() <= row.slaMinutes
      }
    val ackRate =
      if (acked.isEmpty()) {
        BigDecimal.ZERO
      } else {
        BigDecimal.valueOf(withinSla.toLong() * 100).divide(BigDecimal.valueOf(acked.size.toLong()), 2, RoundingMode.HALF_UP)
      }
    indicators +=
      QualityIndicator(
        "CRITICAL_RESULT_ACK_WITHIN_SLA",
        "Critical results acknowledged within SLA",
        ackRate,
        "%",
        ">= 95%",
        if (acked.isEmpty() || ackRate >= BigDecimal("95")) "ON_TARGET" else "OFF_TARGET",
        "$withinSla of ${acked.size} acknowledged critical results within SLA",
      )
    val openCritical = critical.count { it.status == "OPEN" }
    indicators +=
      QualityIndicator(
        "OPEN_CRITICAL_RESULTS",
        "Critical results still open",
        BigDecimal.valueOf(openCritical.toLong()),
        "count",
        "0",
        if (openCritical == 0) "ON_TARGET" else "OFF_TARGET",
        "${critical.size} critical results recorded",
      )

    val labs = labOrderRepository.findAllForHospital(hospitalId)
    val since = Instant.now().minus(Duration.ofDays(30))
    val released = labs.filter { it.releasedAt != null && it.orderedAt != null && it.releasedAt!!.isAfter(since) }
    val avgTat =
      if (released.isEmpty()) {
        BigDecimal.ZERO
      } else {
        val minutes =
          released.sumOf { row ->
            val ordered = row.orderedAt
            val releasedAt = row.releasedAt
            if (ordered == null || releasedAt == null) 0L else Duration.between(ordered, releasedAt).toMinutes().coerceAtLeast(0)
          }
        BigDecimal
          .valueOf(
            minutes,
          ).divide(BigDecimal.valueOf(released.size.toLong()), 2, RoundingMode.HALF_UP)
          .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP)
      }
    indicators +=
      QualityIndicator(
        "LAB_TAT_HOURS",
        "Average lab turnaround (30 days)",
        avgTat,
        "hours",
        "<= 24h",
        if (released.isEmpty() || avgTat <= BigDecimal("24")) "ON_TARGET" else "OFF_TARGET",
        "${released.size} released lab orders in the last 30 days",
      )

    val beds = bedRepository.findByHospitalId(hospitalId)
    val occupied = beds.count { it.status.equals("occupied", ignoreCase = true) }
    val occupancy =
      if (beds.isEmpty()) {
        BigDecimal.ZERO
      } else {
        BigDecimal.valueOf(occupied.toLong() * 100).divide(BigDecimal.valueOf(beds.size.toLong()), 2, RoundingMode.HALF_UP)
      }
    indicators +=
      QualityIndicator(
        "BED_OCCUPANCY_PCT",
        "Bed occupancy",
        occupancy,
        "%",
        "70-85%",
        if (beds.isEmpty() || occupancy <= BigDecimal("90")) "ON_TARGET" else "OFF_TARGET",
        "$occupied of ${beds.size} beds occupied",
      )

    val claims = claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val denied = claims.count { it.status == "DENIED" }
    val denialRate =
      if (claims.isEmpty()) {
        BigDecimal.ZERO
      } else {
        BigDecimal.valueOf(denied.toLong() * 100).divide(BigDecimal.valueOf(claims.size.toLong()), 2, RoundingMode.HALF_UP)
      }
    indicators +=
      QualityIndicator(
        "CLAIM_DENIAL_RATE",
        "Payer claim denial rate",
        denialRate,
        "%",
        "<= 5%",
        if (claims.isEmpty() || denialRate <= BigDecimal("5")) "ON_TARGET" else "OFF_TARGET",
        "$denied denied of ${claims.size} claims",
      )

    val edWaiting = emergencyRepository.findAllForHospital(hospitalId).count { it.status == "registered" || it.status == "triaged" }
    indicators +=
      QualityIndicator(
        "ED_WAITING",
        "Patients waiting in ED",
        BigDecimal.valueOf(edWaiting.toLong()),
        "count",
        "<= 10",
        if (edWaiting <= 10) "ON_TARGET" else "OFF_TARGET",
        "live ED registrations awaiting disposition",
      )

    val overall = if (indicators.any { it.status == "OFF_TARGET" }) "ATTENTION" else "ON_TARGET"
    return QualityDashboardView(hospitalId, Instant.now(), indicators, overall)
  }

  @Transactional(readOnly = true)
  fun populationHealth(hospitalId: UUID): PopulationHealthView {
    val patients = patientRepository.findAll().filter { it.hospitalId == hospitalId && it.recordsStatus != "duplicate" }
    val today = LocalDate.now()
    val bands = linkedMapOf("0-9" to 0L, "10-19" to 0L, "20-29" to 0L, "30-39" to 0L, "40-49" to 0L, "50-59" to 0L, "60-69" to 0L, "70+" to 0L)
    patients.forEach { patient ->
      val age = (patient.ageYears ?: (today.year - patient.dateOfBirth.year)).coerceAtLeast(0)
      val label =
        when {
          age < 10 -> "0-9"
          age < 20 -> "10-19"
          age < 30 -> "20-29"
          age < 40 -> "30-39"
          age < 50 -> "40-49"
          age < 60 -> "50-59"
          age < 70 -> "60-69"
          else -> "70+"
        }
      bands[label] = (bands[label] ?: 0) + 1
    }
    val gender =
      patients
        .groupBy { it.gender.ifBlank { "unknown" } }
        .map { (name, rows) -> PopulationBand(name, rows.size.toLong()) }
        .sortedByDescending { it.count }
    val encounterTypes = nameCounts("select e.encounterType, count(e) from Encounter e where e.hospitalId = :hid group by e.encounterType", hospitalId)
    val topDiagnoses =
      diagnosisCounts(hospitalId).map {
        mapOf("code" to it.first, "name" to it.second, "count" to it.third)
      }
    val chronic =
      patients.count { patient ->
        val id = patient.id
        if (id == null) {
          false
        } else {
          entityManager
            .createQuery(
              "select count(d) from Diagnosis d where d.patientId = :pid and d.isActive = true and " +
                "(d.code like 'E11%' or d.code like 'I10%' or d.code like 'J45%' or d.code like 'J44%' or d.code like 'I50%' or d.code like 'E03%')",
              Long::class.java,
            ).setParameter("pid", id)
            .singleResult > 0
        }
      }
    val encounterTotal =
      entityManager
        .createQuery("select count(e) from Encounter e where e.hospitalId = :hid", Long::class.java)
        .setParameter("hid", hospitalId)
        .singleResult
    val avgEncounters =
      if (patients.isEmpty()) {
        BigDecimal.ZERO
      } else {
        BigDecimal.valueOf(encounterTotal).divide(BigDecimal.valueOf(patients.size.toLong()), 2, RoundingMode.HALF_UP)
      }
    return PopulationHealthView(
      hospitalId = hospitalId,
      totalPatients = patients.size.toLong(),
      ageBands = bands.map { PopulationBand(it.key, it.value) },
      genderDistribution = gender,
      topDiagnoses = topDiagnoses,
      encounterTypes = encounterTypes,
      admissionsActive = admissionRepository.findAllByHospital(hospitalId).count { it.status == "admitted" }.toLong(),
      chronicDiseasePatients = chronic.toLong(),
      avgEncountersPerPatient = avgEncounters,
    )
  }

  @Transactional(readOnly = true)
  fun groupBenchmarking(
    hospitalId: UUID,
    metricFilter: String?,
  ): GroupBenchmarkingView {
    val hospital = hospitalRepository.findById(hospitalId).orElse(null)
    val groupId = hospital?.groupId ?: return GroupBenchmarkingView(available = false, reason = "HOSPITAL_NOT_IN_GROUP", hospitalId = hospitalId)
    val hospitals = hospitalRepository.findByGroupId(groupId)
    if (hospitals.isEmpty()) return GroupBenchmarkingView(available = false, reason = "GROUP_EMPTY", hospitalId = hospitalId, groupId = groupId)
    val metrics =
      listOf(
        Triple("OCCUPANCY_PCT", "%", false),
        Triple("ED_WAITING", "count", false),
        Triple("FREE_BEDS", "count", true),
        Triple("REVENUE_MONTH_INR", "INR", true),
        Triple("COLLECTION_RATE_PCT", "%", true),
        Triple("NO_SHOW_RATE_PCT", "%", false),
        Triple("CLAIM_DENIAL_RATE_PCT", "%", false),
      )
    val filter = metricFilter?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
    val selected = if (filter == null) metrics else metrics.filter { it.first == filter }
    if (selected.isEmpty()) throw IllegalArgumentException("BENCHMARK_METRIC_INVALID")
    val data = hospitals.associate { h -> h.id!! to metricsFor(h) }
    val boards =
      selected.map { (metric, unit, higherIsBetter) ->
        val ranked =
          data.entries
            .map { (hid, values) -> hid to (values[metric] ?: BigDecimal.ZERO) }
            .sortedWith(if (higherIsBetter) compareByDescending { it.second } else compareBy { it.second })
        val rows =
          ranked.mapIndexed { index, (hid, value) ->
            val peer = hospitals.first { it.id == hid }
            val label = if (hid == hospitalId || peer.benchmarksOptIn) peer.name else "Hospital ${index + 1}"
            BenchmarkRowView(label = label, value = value, rank = index + 1, you = hid == hospitalId)
          }
        BenchmarkBoard(metric = metric, unit = unit, higherIsBetter = higherIsBetter, rows = rows)
      }
    return GroupBenchmarkingView(
      available = true,
      groupId = groupId,
      hospitalId = hospitalId,
      hospitals = hospitals.size,
      optedIn = hospitals.count { it.benchmarksOptIn },
      boards = boards,
    )
  }

  private fun metricsFor(hospital: Hospital): Map<String, BigDecimal> {
    val id = hospital.id!!
    val beds = bedRepository.findByHospitalId(id)
    val occupied = beds.count { it.status.equals("occupied", ignoreCase = true) }
    val free = beds.count { it.status.equals("available", ignoreCase = true) }
    val occupancy =
      if (beds.isEmpty()) {
        BigDecimal.ZERO
      } else {
        BigDecimal.valueOf(occupied.toLong() * 100).divide(BigDecimal.valueOf(beds.size.toLong()), 2, RoundingMode.HALF_UP)
      }
    val edWaiting = emergencyRepository.findAllForHospital(id).count { it.status == "registered" || it.status == "triaged" }
    val monthStart =
      LocalDate
        .now(ZoneOffset.UTC)
        .withDayOfMonth(1)
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
    val invoices = invoiceRepository.findAllForHospital(id).filter { !it.status.equals("cancelled", ignoreCase = true) && !it.issuedAt.isBefore(monthStart) }
    val billed = invoices.fold(BigDecimal.ZERO) { acc, inv -> acc + inv.totalInr }
    val paid = invoices.fold(BigDecimal.ZERO) { acc, inv -> acc + inv.amountPaidInr }
    val collection =
      if (billed <= BigDecimal.ZERO) {
        BigDecimal.ZERO
      } else {
        paid.multiply(BigDecimal.valueOf(100)).divide(billed, 2, RoundingMode.HALF_UP)
      }
    val appointments = appointmentRepository.pageFirst(id, null, null, null, PageRequest.of(0, 1000))
    val completed = appointments.count { it.status == "completed" }
    val noShow = appointments.count { it.status == "no-show" }
    val noShowRate =
      if (completed + noShow == 0) {
        BigDecimal.ZERO
      } else {
        BigDecimal.valueOf(noShow.toLong() * 100).divide(BigDecimal.valueOf((completed + noShow).toLong()), 2, RoundingMode.HALF_UP)
      }
    val claims = claimRepository.findByHospitalIdOrderByCreatedAtDesc(id)
    val denialRate =
      if (claims.isEmpty()) {
        BigDecimal.ZERO
      } else {
        BigDecimal
          .valueOf(claims.count { it.status == "DENIED" }.toLong() * 100)
          .divide(BigDecimal.valueOf(claims.size.toLong()), 2, RoundingMode.HALF_UP)
      }
    return mapOf(
      "OCCUPANCY_PCT" to occupancy,
      "ED_WAITING" to BigDecimal.valueOf(edWaiting.toLong()),
      "FREE_BEDS" to BigDecimal.valueOf(free.toLong()),
      "REVENUE_MONTH_INR" to billed.setScale(2, RoundingMode.HALF_UP),
      "COLLECTION_RATE_PCT" to collection,
      "NO_SHOW_RATE_PCT" to noShowRate,
      "CLAIM_DENIAL_RATE_PCT" to denialRate,
    )
  }

  @Suppress("UNCHECKED_CAST")
  private fun nameCounts(
    jpql: String,
    hospitalId: UUID,
  ): List<PopulationBand> {
    val rows =
      entityManager
        .createQuery(jpql)
        .setParameter("hid", hospitalId)
        .resultList as List<Array<Any?>>
    return rows
      .map { PopulationBand((it[0] ?: "unknown").toString(), (it[1] as Number).toLong()) }
      .sortedByDescending { it.count }
  }

  @Suppress("UNCHECKED_CAST")
  private fun diagnosisCounts(hospitalId: UUID): List<Triple<String, String, Long>> {
    val rows =
      entityManager
        .createQuery(
          "select d.code, d.name, count(d) from Diagnosis d, PatientRecord p " +
            "where d.patientId = p.id and p.hospitalId = :hid and d.isActive = true " +
            "group by d.code, d.name order by count(d) desc",
        ).setParameter("hid", hospitalId)
        .setMaxResults(10)
        .resultList as List<Array<Any?>>
    return rows.map { Triple(it[0].toString(), it[1].toString(), (it[2] as Number).toLong()) }
  }
}
