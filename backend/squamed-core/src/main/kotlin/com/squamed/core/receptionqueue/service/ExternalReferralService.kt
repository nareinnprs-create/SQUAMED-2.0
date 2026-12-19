package com.squamed.core.receptionqueue.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.hospitalconfig.repository.DepartmentRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.receptionqueue.api.ExternalReferralCommissionCreateDto
import com.squamed.core.receptionqueue.api.ExternalReferralCommissionDto
import com.squamed.core.receptionqueue.api.ExternalReferralCommissionStatusDto
import com.squamed.core.receptionqueue.api.ExternalReferralCreateDto
import com.squamed.core.receptionqueue.api.ExternalReferralDto
import com.squamed.core.receptionqueue.api.ExternalReferralStatusUpdateDto
import com.squamed.core.receptionqueue.domain.ExternalReferral
import com.squamed.core.receptionqueue.domain.ExternalReferralCommission
import com.squamed.core.receptionqueue.repository.ExternalReferralCommissionRepository
import com.squamed.core.receptionqueue.repository.ExternalReferralRepository
import com.squamed.core.receptionqueue.repository.VisitRegistrationRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.util.UUID

/** External referring-doctor workflow: referral letter, tracking and separate commission/payout ledger. */
@Service
class ExternalReferralService(
  private val externalReferralRepository: ExternalReferralRepository,
  private val commissionRepository: ExternalReferralCommissionRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val visitRegistrationRepository: VisitRegistrationRepository,
  private val departmentRepository: DepartmentRepository,
) {
  companion object {
    private val STATUSES = setOf("received", "scheduled", "consulted", "closed", "cancelled")
    private val COMMISSION_TYPES = setOf("fixed", "percentage")
    private val PAYOUT_STATUSES = setOf("pending", "approved", "paid", "cancelled")
  }

  @Transactional
  fun create(
    dto: ExternalReferralCreateDto,
    hospitalId: UUID,
    actorId: UUID?,
  ): ExternalReferralDto {
    val patientId = dto.patientId ?: throw IllegalArgumentException("PATIENT_ID_REQUIRED")
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    requireSameHospital(hospitalId, patient.hospitalId)
    dto.visitId?.let { visitId ->
      val visit =
        visitRegistrationRepository.findById(visitId).orElseThrow { IllegalArgumentException("VISIT_NOT_FOUND") }
      requireSameHospital(hospitalId, visit.hospitalId)
      if (visit.patientId != patientId) throw IllegalArgumentException("VISIT_PATIENT_MISMATCH")
    }
    val doctorName =
      dto.referringDoctorName?.trim()?.ifEmpty { null }
        ?: throw IllegalArgumentException("REFERRING_DOCTOR_NAME_REQUIRED")
    val status = normalizeStatus(dto.status ?: "received")
    val prefix = "ER-${Year.now().value}-"
    val latest =
      externalReferralRepository.findTopByHospitalIdAndReferralNumberStartingWithOrderByReferralNumberDesc(hospitalId, prefix)
    val sequence = latest?.referralNumber?.substringAfterLast('-')?.toIntOrNull() ?: 0
    val referral =
      ExternalReferral(
        hospitalId = hospitalId,
        patientId = patientId,
        visitId = dto.visitId,
        referralNumber = String.format("%s%04d", prefix, sequence + 1),
        referralDate = dto.referralDate ?: LocalDate.now(),
        referringDoctorName = doctorName,
        referringDoctorRegistration = dto.referringDoctorRegistration?.trim()?.ifEmpty { null },
        referringHospital = dto.referringHospital?.trim()?.ifEmpty { null },
        referringPhone = dto.referringPhone?.trim()?.ifEmpty { null },
        referringEmail = dto.referringEmail?.trim()?.ifEmpty { null },
        referredToDepartmentId = dto.referredToDepartmentId,
        referredToDoctorName = dto.referredToDoctorName?.trim()?.ifEmpty { null },
        referredToFacility = dto.referredToFacility?.trim()?.ifEmpty { null },
        diagnosis = dto.diagnosis?.trim()?.ifEmpty { null },
        reason = dto.reason?.trim()?.ifEmpty { null },
        referralLetter = dto.referralLetter?.trim()?.ifEmpty { null },
        status = status,
        trackingNotes = dto.trackingNotes?.trim()?.ifEmpty { null },
        closedAt = if (status == "closed") Instant.now() else null,
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    return toView(externalReferralRepository.save(referral))
  }

  @Transactional(readOnly = true)
  fun list(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<ExternalReferralDto> {
    val normalizedStatus = status?.trim()?.lowercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in STATUSES) {
      throw IllegalArgumentException("EXTERNAL_REFERRAL_STATUS_INVALID")
    }
    return externalReferralRepository.search(hospitalId, normalizedStatus, patientId).map { toView(it) }
  }

  @Transactional(readOnly = true)
  fun get(
    id: UUID,
    hospitalId: UUID,
  ): ExternalReferralDto = toView(findReferral(id, hospitalId))

  @Transactional
  fun updateStatus(
    id: UUID,
    dto: ExternalReferralStatusUpdateDto,
    hospitalId: UUID,
    actorId: UUID?,
  ): ExternalReferralDto {
    val referral = findReferral(id, hospitalId)
    val status = normalizeStatus(dto.status ?: referral.status)
    referral.status = status
    if (status == "closed") {
      if (referral.closedAt == null) referral.closedAt = Instant.now()
    } else {
      referral.closedAt = null
    }
    dto.trackingNotes?.let { referral.trackingNotes = it.trim().ifEmpty { null } }
    referral.updatedBy = actorId
    return toView(externalReferralRepository.save(referral))
  }

  @Transactional
  fun addCommission(
    referralId: UUID,
    dto: ExternalReferralCommissionCreateDto,
    hospitalId: UUID,
    actorId: UUID?,
  ): ExternalReferralCommissionDto {
    val referral = findReferral(referralId, hospitalId)
    val type = (dto.commissionType ?: "fixed").trim().lowercase()
    if (type !in COMMISSION_TYPES) throw IllegalArgumentException("COMMISSION_TYPE_INVALID")
    val value = dto.commissionValue ?: BigDecimal.ZERO
    if (value < BigDecimal.ZERO) throw IllegalArgumentException("COMMISSION_VALUE_INVALID")
    val baseAmount = dto.baseAmountInr
    if (baseAmount != null && baseAmount < BigDecimal.ZERO) throw IllegalArgumentException("COMMISSION_BASE_INVALID")
    val computed =
      dto.commissionAmountInr
        ?: if (type == "percentage") {
          (baseAmount ?: BigDecimal.ZERO).multiply(value).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        } else {
          value
        }
    if (computed < BigDecimal.ZERO) throw IllegalArgumentException("COMMISSION_AMOUNT_INVALID")
    val payoutStatus = normalizePayoutStatus(dto.payoutStatus ?: "pending")
    val commission =
      ExternalReferralCommission(
        hospitalId = hospitalId,
        referralId = referralId,
        referringDoctorName = dto.referringDoctorName?.trim()?.ifEmpty { null } ?: referral.referringDoctorName,
        referringDoctorRegistration =
          dto.referringDoctorRegistration?.trim()?.ifEmpty { null } ?: referral.referringDoctorRegistration,
        referringHospital = dto.referringHospital?.trim()?.ifEmpty { null } ?: referral.referringHospital,
        commissionType = type,
        commissionValue = value,
        baseAmountInr = baseAmount,
        commissionAmountInr = computed,
        payoutStatus = payoutStatus,
        payoutDate = dto.payoutDate ?: if (payoutStatus == "paid") LocalDate.now() else null,
        payoutReference = dto.payoutReference?.trim()?.ifEmpty { null },
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    return ExternalReferralCommissionDto.from(commissionRepository.save(commission))
  }

  @Transactional(readOnly = true)
  fun listCommissions(
    referralId: UUID,
    hospitalId: UUID,
  ): List<ExternalReferralCommissionDto> {
    findReferral(referralId, hospitalId)
    return commissionRepository.findByHospitalIdAndReferralIdOrderByCreatedAtDesc(hospitalId, referralId).map {
      ExternalReferralCommissionDto.from(it)
    }
  }

  @Transactional
  fun updateCommissionStatus(
    commissionId: UUID,
    dto: ExternalReferralCommissionStatusDto,
    hospitalId: UUID,
    actorId: UUID?,
  ): ExternalReferralCommissionDto {
    val commission =
      commissionRepository.findByIdAndHospitalId(commissionId, hospitalId)
        ?: throw IllegalArgumentException("REFERRAL_COMMISSION_NOT_FOUND")
    val status = normalizePayoutStatus(dto.payoutStatus ?: commission.payoutStatus)
    commission.payoutStatus = status
    if (status == "paid") {
      commission.payoutDate = dto.payoutDate ?: commission.payoutDate ?: LocalDate.now()
      dto.payoutReference?.let { commission.payoutReference = it.trim().ifEmpty { null } }
    } else {
      dto.payoutDate?.let { commission.payoutDate = it }
    }
    dto.notes?.let { commission.notes = it.trim().ifEmpty { null } }
    commission.updatedBy = actorId
    return ExternalReferralCommissionDto.from(commissionRepository.save(commission))
  }

  private fun findReferral(
    id: UUID,
    hospitalId: UUID,
  ): ExternalReferral =
    externalReferralRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("EXTERNAL_REFERRAL_NOT_FOUND")

  private fun toView(referral: ExternalReferral): ExternalReferralDto {
    val patient = patientRecordRepository.findById(referral.patientId).orElse(null)
    val patientName =
      patient?.let {
        listOfNotNull(it.firstName, it.middleName, it.lastName).filter { part -> part.isNotBlank() }.joinToString(" ")
      }
    val visitNumber = referral.visitId?.let { visitRegistrationRepository.findById(it).orElse(null)?.visitNumber }
    val departmentName = referral.referredToDepartmentId?.let { departmentRepository.findById(it).orElse(null)?.name }
    return ExternalReferralDto.from(
      entity = referral,
      patientName = patientName,
      patientMrn = patient?.mrn,
      visitNumber = visitNumber,
      departmentName = departmentName,
    )
  }

  private fun normalizeStatus(value: String): String {
    val normalized = value.trim().lowercase()
    if (normalized !in STATUSES) throw IllegalArgumentException("EXTERNAL_REFERRAL_STATUS_INVALID")
    return normalized
  }

  private fun normalizePayoutStatus(value: String): String {
    val normalized = value.trim().lowercase()
    if (normalized !in PAYOUT_STATUSES) throw IllegalArgumentException("PAYOUT_STATUS_INVALID")
    return normalized
  }
}
