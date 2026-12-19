package com.squamed.core.ipd.service

import com.squamed.core.hospitalconfig.repository.BedRepository
import com.squamed.core.ipd.api.BedHousekeepingView
import com.squamed.core.ipd.api.BedReservationView
import com.squamed.core.ipd.api.ClearanceItemDto
import com.squamed.core.ipd.api.DischargeClearanceView
import com.squamed.core.ipd.api.HousekeepingActionDto
import com.squamed.core.ipd.api.HousekeepingRequestDto
import com.squamed.core.ipd.api.ReservationCreateDto
import com.squamed.core.ipd.api.ReservationFulfilDto
import com.squamed.core.ipd.domain.BedHousekeeping
import com.squamed.core.ipd.domain.BedReservation
import com.squamed.core.ipd.domain.DischargeClearance
import com.squamed.core.ipd.repository.BedHousekeepingRepository
import com.squamed.core.ipd.repository.BedReservationRepository
import com.squamed.core.ipd.repository.DischargeClearanceRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class IpdOperationsService(
  private val housekeepingRepository: BedHousekeepingRepository,
  private val reservationRepository: BedReservationRepository,
  private val clearanceRepository: DischargeClearanceRepository,
  private val bedRepository: BedRepository,
) {
  @Transactional(readOnly = true)
  fun housekeeping(
    hospitalId: UUID,
    status: String?,
  ): List<BedHousekeepingView> =
    (
      if (status.isNullOrBlank()) {
        housekeepingRepository.findByHospitalIdOrderByRequestedAtDesc(
          hospitalId,
        )
      } else {
        housekeepingRepository.findByHospitalIdAndStatusOrderByRequestedAtAsc(hospitalId, status.uppercase())
      }
    ).map(BedHousekeepingView::from)

  @Transactional
  fun requestHousekeeping(
    hospitalId: UUID,
    dto: HousekeepingRequestDto,
    actorId: UUID?,
  ): BedHousekeepingView {
    val bed = bedRepository.findById(dto.bedId).orElseThrow { IllegalArgumentException("BED_NOT_FOUND") }
    if (bed.hospitalId != hospitalId) throw IllegalArgumentException("BED_NOT_FOUND")
    if (bed.status == "occupied") throw IllegalStateException("BED_OCCUPIED")
    val existing = housekeepingRepository.findFirstByBedIdAndStatusInOrderByRequestedAtDesc(dto.bedId, listOf("DIRTY", "CLEANING"))
    if (existing != null) return BedHousekeepingView.from(existing)
    bed.status = "cleaning"
    bed.updatedBy = actorId
    bedRepository.save(bed)
    val saved =
      housekeepingRepository.save(
        BedHousekeeping(
          hospitalId = hospitalId,
          bedId = dto.bedId,
          admissionId = dto.admissionId,
          priority =
            dto.priority
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "ROUTINE",
          assignedTo = dto.assignedTo,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return BedHousekeepingView.from(saved)
  }

  @Transactional
  fun startHousekeeping(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): BedHousekeepingView {
    val job = housekeepingRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("HOUSEKEEPING_NOT_FOUND")
    if (job.status == "READY") throw IllegalStateException("HOUSEKEEPING_ALREADY_COMPLETE")
    job.status = "CLEANING"
    if (job.startedAt == null) job.startedAt = Instant.now()
    job.updatedBy = actorId
    return BedHousekeepingView.from(housekeepingRepository.save(job))
  }

  @Transactional
  fun completeHousekeeping(
    id: UUID,
    hospitalId: UUID,
    dto: HousekeepingActionDto?,
    actorId: UUID?,
  ): BedHousekeepingView {
    val job = housekeepingRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("HOUSEKEEPING_NOT_FOUND")
    if (job.status == "READY") return BedHousekeepingView.from(job)
    val now = Instant.now()
    if (job.startedAt == null) job.startedAt = job.requestedAt
    job.status = "READY"
    job.completedAt = now
    job.turnaroundMinutes =
      Duration
        .between(job.requestedAt, now)
        .toMinutes()
        .toInt()
        .coerceAtLeast(0)
    dto?.notes?.let { job.notes = it }
    dto?.assignedTo?.let { job.assignedTo = it }
    job.updatedBy = actorId
    val saved = housekeepingRepository.save(job)
    bedRepository.findById(job.bedId).orElse(null)?.let { bed ->
      if (bed.status != "occupied") {
        bed.status = "available"
        bed.updatedBy = actorId
        bedRepository.save(bed)
      }
    }
    return BedHousekeepingView.from(saved)
  }

  @Transactional(readOnly = true)
  fun reservations(
    hospitalId: UUID,
    status: String?,
  ): List<BedReservationView> =
    (
      if (status.isNullOrBlank()) {
        reservationRepository.findByHospitalIdOrderByReservedFromDesc(
          hospitalId,
        )
      } else {
        reservationRepository.findByHospitalIdAndStatusOrderByReservedFromDesc(hospitalId, status.uppercase())
      }
    ).map(BedReservationView::from)

  @Transactional
  fun createReservation(
    hospitalId: UUID,
    dto: ReservationCreateDto,
    actorId: UUID?,
  ): BedReservationView {
    val bed = bedRepository.findById(dto.bedId).orElseThrow { IllegalArgumentException("BED_NOT_FOUND") }
    if (bed.hospitalId != hospitalId) throw IllegalArgumentException("BED_NOT_FOUND")
    if (bed.status == "occupied") throw IllegalStateException("BED_OCCUPIED")
    if (reservationRepository.findByHospitalIdAndBedIdAndStatus(hospitalId, dto.bedId, "ACTIVE").isNotEmpty()) {
      throw IllegalStateException("BED_ALREADY_RESERVED")
    }
    if (dto.reservedUntil != null && dto.reservedUntil.isBefore(Instant.now())) throw IllegalArgumentException("RESERVATION_WINDOW_INVALID")
    val saved =
      reservationRepository.save(
        BedReservation(
          hospitalId = hospitalId,
          bedId = dto.bedId,
          patientId = dto.patientId,
          admissionId = dto.admissionId,
          reservedUntil = dto.reservedUntil,
          reason = dto.reason,
          reservedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return BedReservationView.from(saved)
  }

  @Transactional
  fun cancelReservation(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): BedReservationView {
    val reservation = reservationRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RESERVATION_NOT_FOUND")
    if (reservation.status != "ACTIVE") throw IllegalStateException("RESERVATION_NOT_ACTIVE")
    reservation.status = "CANCELLED"
    reservation.releasedAt = Instant.now()
    reservation.updatedBy = actorId
    return BedReservationView.from(reservationRepository.save(reservation))
  }

  @Transactional
  fun fulfilReservation(
    id: UUID,
    hospitalId: UUID,
    dto: ReservationFulfilDto?,
    actorId: UUID?,
  ): BedReservationView {
    val reservation = reservationRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RESERVATION_NOT_FOUND")
    if (reservation.status != "ACTIVE") throw IllegalStateException("RESERVATION_NOT_ACTIVE")
    reservation.status = "FULFILLED"
    reservation.admissionId = dto?.admissionId ?: reservation.admissionId
    reservation.releasedAt = Instant.now()
    reservation.updatedBy = actorId
    return BedReservationView.from(reservationRepository.save(reservation))
  }

  @Transactional(readOnly = true)
  fun clearances(
    hospitalId: UUID,
    status: String?,
  ): List<DischargeClearanceView> =
    (
      if (status.isNullOrBlank()) {
        clearanceRepository.findByHospitalIdOrderByCreatedAtDesc(
          hospitalId,
        )
      } else {
        clearanceRepository.findByHospitalIdAndStatusOrderByCreatedAtDesc(hospitalId, status.uppercase())
      }
    ).map(DischargeClearanceView::from)

  @Transactional(readOnly = true)
  fun clearanceForAdmission(
    admissionId: UUID,
    hospitalId: UUID,
  ): DischargeClearanceView =
    DischargeClearanceView.from(
      clearanceRepository.findByAdmissionId(admissionId)?.takeIf { it.hospitalId == hospitalId }
        ?: throw IllegalArgumentException("CLEARANCE_NOT_FOUND"),
    )

  @Transactional
  fun initClearance(
    admissionId: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): DischargeClearanceView {
    clearanceRepository.findByAdmissionId(admissionId)?.let { existing ->
      if (existing.hospitalId != hospitalId) throw IllegalArgumentException("CLEARANCE_NOT_FOUND")
      return DischargeClearanceView.from(existing)
    }
    val saved =
      clearanceRepository.save(
        DischargeClearance(hospitalId = hospitalId, admissionId = admissionId).also { it.createdBy = actorId },
      )
    return DischargeClearanceView.from(saved)
  }

  @Transactional
  fun setClearanceItem(
    id: UUID,
    hospitalId: UUID,
    dto: ClearanceItemDto,
    actorId: UUID?,
  ): DischargeClearanceView {
    val clearance = clearanceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("CLEARANCE_NOT_FOUND")
    if (clearance.status == "CLEARED") throw IllegalStateException("CLEARANCE_ALREADY_COMPLETE")
    val flag = dto.cleared
    when (dto.item.trim().lowercase()) {
      "pharmacy" -> clearance.pharmacyCleared = flag
      "billing" -> clearance.billingCleared = flag
      "nursing" -> clearance.nursingCleared = flag
      "diet" -> clearance.dietCleared = flag
      "records" -> clearance.recordsCleared = flag
      "admin" -> clearance.adminCleared = flag
      else -> throw IllegalArgumentException("CLEARANCE_ITEM_INVALID")
    }
    dto.notes?.let { clearance.notes = it }
    clearance.updatedBy = actorId
    return DischargeClearanceView.from(clearanceRepository.save(clearance))
  }

  @Transactional
  fun completeClearance(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): DischargeClearanceView {
    val clearance = clearanceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("CLEARANCE_NOT_FOUND")
    if (clearance.status == "CLEARED") return DischargeClearanceView.from(clearance)
    val view = DischargeClearanceView.from(clearance)
    if (view.pendingItems.isNotEmpty()) throw IllegalStateException("DISCHARGE_CLEARANCE_INCOMPLETE")
    clearance.status = "CLEARED"
    clearance.clearedBy = actorId
    clearance.clearedAt = Instant.now()
    clearance.updatedBy = actorId
    return DischargeClearanceView.from(clearanceRepository.save(clearance))
  }
}
