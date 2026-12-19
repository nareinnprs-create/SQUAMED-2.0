package com.squamed.core.ops.service

import com.squamed.core.masterdata.repository.VendorRepository
import com.squamed.core.ops.api.AssetDowntimeView
import com.squamed.core.ops.api.DowntimeCreateDto
import com.squamed.core.ops.api.DowntimeEndDto
import com.squamed.core.ops.api.PmScheduleCompleteDto
import com.squamed.core.ops.api.PmScheduleCreateDto
import com.squamed.core.ops.api.PmScheduleView
import com.squamed.core.ops.api.SafetyCheckCreateDto
import com.squamed.core.ops.api.SafetyCheckPerformDto
import com.squamed.core.ops.api.SafetyCheckView
import com.squamed.core.ops.api.VendorSlaCreateDto
import com.squamed.core.ops.api.VendorSlaPerformanceView
import com.squamed.core.ops.api.VendorSlaView
import com.squamed.core.ops.domain.AssetDowntime
import com.squamed.core.ops.domain.AssetPmSchedule
import com.squamed.core.ops.domain.SafetyCheck
import com.squamed.core.ops.domain.VendorSla
import com.squamed.core.ops.repository.AssetDowntimeRepository
import com.squamed.core.ops.repository.AssetPmScheduleRepository
import com.squamed.core.ops.repository.AssetRepository
import com.squamed.core.ops.repository.SafetyCheckRepository
import com.squamed.core.ops.repository.VendorSlaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class BiomedicalService(
  private val pmScheduleRepository: AssetPmScheduleRepository,
  private val downtimeRepository: AssetDowntimeRepository,
  private val vendorSlaRepository: VendorSlaRepository,
  private val safetyCheckRepository: SafetyCheckRepository,
  private val assetRepository: AssetRepository,
  private val vendorRepository: VendorRepository,
) {
  // ---- PM / calibration schedules ----
  @Transactional(readOnly = true)
  fun pmSchedules(
    hospitalId: UUID,
    dueBefore: LocalDate?,
  ): List<PmScheduleView> =
    (
      if (dueBefore !=
        null
      ) {
        pmScheduleRepository.findByHospitalIdAndNextDueOnLessThanEqualOrderByNextDueOnAsc(hospitalId, dueBefore)
      } else {
        pmScheduleRepository.findByHospitalIdOrderByNextDueOnAsc(hospitalId)
      }
    ).map { PmScheduleView.from(it) }

  @Transactional
  fun createPmSchedule(
    hospitalId: UUID,
    dto: PmScheduleCreateDto,
    actorId: UUID?,
  ): PmScheduleView {
    if (dto.frequencyDays <= 0) throw IllegalArgumentException("PM_FREQUENCY_INVALID")
    val asset = assetRepository.findByIdAndHospitalId(dto.assetId, hospitalId) ?: throw IllegalArgumentException("ASSET_NOT_FOUND")
    dto.vendorId?.let {
      val vendor = vendorRepository.findById(it).orElseThrow { IllegalArgumentException("VENDOR_NOT_FOUND") }
      if (vendor.hospitalId != hospitalId) throw IllegalArgumentException("VENDOR_NOT_FOUND")
    }
    val nextDue = dto.nextDueOn ?: dto.lastDoneOn?.plusDays(dto.frequencyDays.toLong()) ?: LocalDate.now().plusDays(dto.frequencyDays.toLong())
    val saved =
      pmScheduleRepository.save(
        AssetPmSchedule(
          hospitalId = hospitalId,
          assetId = dto.assetId,
          scheduleType =
            dto.scheduleType
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "PM",
          frequencyDays = dto.frequencyDays,
          lastDoneOn = dto.lastDoneOn,
          nextDueOn = nextDue,
          vendorId = dto.vendorId,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    if (asset.nextPmOn == null || asset.nextPmOn!!.isAfter(nextDue)) {
      asset.nextPmOn = nextDue
      asset.updatedBy = actorId
      assetRepository.save(asset)
    }
    return PmScheduleView.from(saved)
  }

  @Transactional
  fun completePmSchedule(
    id: UUID,
    hospitalId: UUID,
    dto: PmScheduleCompleteDto?,
    actorId: UUID?,
  ): PmScheduleView {
    val schedule = pmScheduleRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PM_SCHEDULE_NOT_FOUND")
    val doneOn = dto?.doneOn ?: LocalDate.now()
    schedule.lastDoneOn = doneOn
    schedule.nextDueOn = doneOn.plusDays(schedule.frequencyDays.toLong())
    dto?.notes?.let { schedule.notes = it }
    dto?.vendorId?.let { schedule.vendorId = it }
    schedule.updatedBy = actorId
    val saved = pmScheduleRepository.save(schedule)
    assetRepository.findByIdAndHospitalId(schedule.assetId, hospitalId)?.let { asset ->
      asset.nextPmOn = saved.nextDueOn
      asset.updatedBy = actorId
      assetRepository.save(asset)
    }
    return PmScheduleView.from(saved)
  }

  @Transactional
  fun setPmScheduleActive(
    id: UUID,
    hospitalId: UUID,
    active: Boolean,
    actorId: UUID?,
  ): PmScheduleView {
    val schedule = pmScheduleRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PM_SCHEDULE_NOT_FOUND")
    schedule.active = active
    schedule.updatedBy = actorId
    return PmScheduleView.from(pmScheduleRepository.save(schedule))
  }

  // ---- downtime ----
  @Transactional(readOnly = true)
  fun downtimes(
    hospitalId: UUID,
    openOnly: Boolean,
  ): List<AssetDowntimeView> =
    (
      if (openOnly) {
        downtimeRepository.findByHospitalIdAndEndedAtIsNullOrderByStartedAtDesc(
          hospitalId,
        )
      } else {
        downtimeRepository.findByHospitalIdOrderByStartedAtDesc(hospitalId)
      }
    ).map(AssetDowntimeView::from)

  @Transactional
  fun openDowntime(
    hospitalId: UUID,
    dto: DowntimeCreateDto,
    actorId: UUID?,
  ): AssetDowntimeView {
    if (dto.reason.isBlank()) throw IllegalArgumentException("DOWNTIME_REASON_REQUIRED")
    val asset = assetRepository.findByIdAndHospitalId(dto.assetId, hospitalId) ?: throw IllegalArgumentException("ASSET_NOT_FOUND")
    asset.status = "UNDER_MAINTENANCE"
    asset.updatedBy = actorId
    assetRepository.save(asset)
    val saved =
      downtimeRepository.save(
        AssetDowntime(
          hospitalId = hospitalId,
          assetId = dto.assetId,
          workOrderId = dto.workOrderId,
          reason = dto.reason.trim(),
          startedAt = dto.startedAt ?: Instant.now(),
          impact =
            dto.impact
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "MEDIUM",
          notes = dto.notes,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return AssetDowntimeView.from(saved)
  }

  @Transactional
  fun endDowntime(
    id: UUID,
    hospitalId: UUID,
    dto: DowntimeEndDto?,
    actorId: UUID?,
  ): AssetDowntimeView {
    val downtime = downtimeRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("DOWNTIME_NOT_FOUND")
    if (downtime.endedAt != null) throw IllegalStateException("DOWNTIME_ALREADY_ENDED")
    val end = dto?.endedAt ?: Instant.now()
    if (end.isBefore(downtime.startedAt)) throw IllegalArgumentException("DOWNTIME_END_BEFORE_START")
    downtime.endedAt = end
    downtime.downtimeMinutes =
      Duration
        .between(downtime.startedAt, end)
        .toMinutes()
        .toInt()
        .coerceAtLeast(0)
    dto?.notes?.let { downtime.notes = it }
    downtime.updatedBy = actorId
    val saved = downtimeRepository.save(downtime)
    val stillDown = downtimeRepository.findByHospitalIdAndEndedAtIsNullOrderByStartedAtDesc(hospitalId).any { it.assetId == downtime.assetId }
    if (!stillDown) {
      assetRepository.findByIdAndHospitalId(downtime.assetId, hospitalId)?.let { asset ->
        if (asset.status != "RETIRED") {
          asset.status = "ACTIVE"
          asset.updatedBy = actorId
          assetRepository.save(asset)
        }
      }
    }
    return AssetDowntimeView.from(saved)
  }

  // ---- vendor SLA ----
  @Transactional(readOnly = true)
  fun vendorSlas(hospitalId: UUID): List<VendorSlaView> = vendorSlaRepository.findByHospitalIdOrderByVendorIdAsc(hospitalId).map(VendorSlaView::from)

  @Transactional
  fun createVendorSla(
    hospitalId: UUID,
    dto: VendorSlaCreateDto,
    actorId: UUID?,
  ): VendorSlaView {
    val vendor = vendorRepository.findById(dto.vendorId).orElseThrow { IllegalArgumentException("VENDOR_NOT_FOUND") }
    if (vendor.hospitalId != hospitalId) throw IllegalArgumentException("VENDOR_NOT_FOUND")
    if (dto.responseHours <= 0 || dto.resolutionHours <= 0) throw IllegalArgumentException("SLA_HOURS_INVALID")
    if (dto.startsOn != null && dto.endsOn != null && dto.endsOn.isBefore(dto.startsOn)) throw IllegalArgumentException("SLA_DATES_INVALID")
    val saved =
      vendorSlaRepository.save(
        VendorSla(
          hospitalId = hospitalId,
          vendorId = dto.vendorId,
          contractRef = dto.contractRef,
          responseHours = dto.responseHours,
          resolutionHours = dto.resolutionHours,
          uptimeTargetPct = dto.uptimeTargetPct ?: BigDecimal("98.00"),
          penaltyPct = dto.penaltyPct ?: BigDecimal("0.00"),
          startsOn = dto.startsOn,
          endsOn = dto.endsOn,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return VendorSlaView.from(saved)
  }

  @Transactional
  fun setVendorSlaStatus(
    id: UUID,
    hospitalId: UUID,
    status: String,
    actorId: UUID?,
  ): VendorSlaView {
    val sla = vendorSlaRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("VENDOR_SLA_NOT_FOUND")
    val next = status.trim().uppercase()
    if (next !in setOf("ACTIVE", "SUSPENDED", "EXPIRED", "TERMINATED")) throw IllegalArgumentException("VENDOR_SLA_STATUS_INVALID")
    sla.status = next
    sla.updatedBy = actorId
    return VendorSlaView.from(vendorSlaRepository.save(sla))
  }

  @Transactional(readOnly = true)
  fun vendorSlaPerformance(hospitalId: UUID): List<VendorSlaPerformanceView> {
    val today = LocalDate.now()
    return vendorSlaRepository.findByHospitalIdOrderByVendorIdAsc(hospitalId).map { sla ->
      val schedules = pmScheduleRepository.findByHospitalIdAndVendorId(hospitalId, sla.vendorId).filter { it.active }
      val overdue = schedules.count { it.nextDueOn.isBefore(today) }
      val compliance =
        if (schedules.isEmpty()) {
          BigDecimal("100.00")
        } else {
          BigDecimal.valueOf(((schedules.size - overdue).toDouble() / schedules.size.toDouble()) * 100.0).setScale(2, RoundingMode.HALF_UP)
        }
      VendorSlaPerformanceView(
        slaId = sla.id,
        vendorId = sla.vendorId,
        contractRef = sla.contractRef,
        pmSchedules = schedules.size,
        overdueSchedules = overdue,
        compliancePct = compliance,
        status =
          when {
            sla.status != "ACTIVE" -> sla.status
            compliance < BigDecimal("80.00") -> "BREACH"
            overdue > 0 -> "AT_RISK"
            else -> "COMPLIANT"
          },
      )
    }
  }

  // ---- fire-safety / utility checks ----
  @Transactional(readOnly = true)
  fun safetyChecks(
    hospitalId: UUID,
    status: String?,
  ): List<SafetyCheckView> {
    val rows =
      if (status.isNullOrBlank()) {
        safetyCheckRepository.findByHospitalIdOrderByDueOnAsc(
          hospitalId,
        )
      } else {
        safetyCheckRepository.findByHospitalIdAndStatusOrderByDueOnAsc(hospitalId, status.uppercase())
      }
    return rows.map { SafetyCheckView.from(it) }
  }

  @Transactional
  fun createSafetyCheck(
    hospitalId: UUID,
    dto: SafetyCheckCreateDto,
    actorId: UUID?,
  ): SafetyCheckView {
    if (dto.location.isBlank() || dto.checklistItem.isBlank()) throw IllegalArgumentException("SAFETY_CHECK_FIELDS_REQUIRED")
    val type =
      dto.checkType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "FIRE"
    if (type !in setOf("FIRE", "UTILITY", "GAS", "WATER", "ELECTRICAL", "LIFT", "HVAC", "OTHER")) throw IllegalArgumentException("SAFETY_CHECK_TYPE_INVALID")
    val saved =
      safetyCheckRepository.save(
        SafetyCheck(
          hospitalId = hospitalId,
          checkType = type,
          location = dto.location.trim(),
          checklistItem = dto.checklistItem.trim(),
          frequency =
            dto.frequency
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "MONTHLY",
          dueOn = dto.dueOn ?: LocalDate.now().plusMonths(1),
        ).also { it.createdBy = actorId },
      )
    return SafetyCheckView.from(saved)
  }

  @Transactional
  fun performSafetyCheck(
    id: UUID,
    hospitalId: UUID,
    dto: SafetyCheckPerformDto,
    actorId: UUID?,
  ): SafetyCheckView {
    val check = safetyCheckRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("SAFETY_CHECK_NOT_FOUND")
    val result = dto.result.trim().uppercase()
    if (result !in setOf("PASS", "FAIL")) throw IllegalArgumentException("SAFETY_CHECK_RESULT_INVALID")
    check.status = result
    check.performedOn = dto.performedOn ?: LocalDate.now()
    check.performedBy = actorId
    check.resultNotes = dto.resultNotes
    check.certificateRef = dto.certificateRef
    check.updatedBy = actorId
    return SafetyCheckView.from(safetyCheckRepository.save(check))
  }
}
