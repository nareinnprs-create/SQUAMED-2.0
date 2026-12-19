package com.squamed.core.bloodbank.service

import com.squamed.core.bloodbank.api.AntibodyScreenCreateDto
import com.squamed.core.bloodbank.api.AntibodyScreenView
import com.squamed.core.bloodbank.api.DonorCampCreateDto
import com.squamed.core.bloodbank.api.DonorCampStatusDto
import com.squamed.core.bloodbank.api.DonorCampView
import com.squamed.core.bloodbank.api.DonorScreeningCreateDto
import com.squamed.core.bloodbank.api.DonorScreeningView
import com.squamed.core.bloodbank.api.HemovigilanceCloseDto
import com.squamed.core.bloodbank.api.HemovigilanceCreateDto
import com.squamed.core.bloodbank.api.HemovigilanceView
import com.squamed.core.bloodbank.api.SeparationCreateDto
import com.squamed.core.bloodbank.api.SeparationView
import com.squamed.core.bloodbank.domain.AntibodyScreen
import com.squamed.core.bloodbank.domain.BloodUnit
import com.squamed.core.bloodbank.domain.ComponentSeparation
import com.squamed.core.bloodbank.domain.DonorCamp
import com.squamed.core.bloodbank.domain.DonorScreening
import com.squamed.core.bloodbank.domain.HemovigilanceReport
import com.squamed.core.bloodbank.repository.AntibodyScreenRepository
import com.squamed.core.bloodbank.repository.BloodDonorRepository
import com.squamed.core.bloodbank.repository.BloodUnitRepository
import com.squamed.core.bloodbank.repository.ComponentSeparationRepository
import com.squamed.core.bloodbank.repository.DonorCampRepository
import com.squamed.core.bloodbank.repository.DonorScreeningRepository
import com.squamed.core.bloodbank.repository.HemovigilanceReportRepository
import com.squamed.core.bloodbank.repository.TransfusionReactionRepository
import com.squamed.core.common.tenant.requireSameHospital
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class BloodBankDepthService(
  private val donorRepository: BloodDonorRepository,
  private val unitRepository: BloodUnitRepository,
  private val reactionRepository: TransfusionReactionRepository,
  private val campRepository: DonorCampRepository,
  private val screeningRepository: DonorScreeningRepository,
  private val separationRepository: ComponentSeparationRepository,
  private val antibodyScreenRepository: AntibodyScreenRepository,
  private val hemovigilanceRepository: HemovigilanceReportRepository,
) {
  @Transactional
  fun createCamp(
    dto: DonorCampCreateDto,
    actorId: UUID,
  ): DonorCampView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("BLOODBANK_HOSPITAL_REQUIRED")
    val code =
      dto.campCode
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("BLOODBANK_CAMP_CODE_REQUIRED")
    val name = dto.name?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("BLOODBANK_CAMP_NAME_REQUIRED")
    if (campRepository.findByHospitalIdAndCampCode(hospitalId, code) != null) throw IllegalStateException("BLOODBANK_CAMP_CODE_EXISTS")
    val row =
      campRepository.save(
        DonorCamp(
          hospitalId = hospitalId,
          campCode = code,
          name = name,
          location = dto.location?.trim()?.ifEmpty { null },
          campDate = dto.campDate ?: LocalDate.now(),
          startTime = dto.startTime?.trim()?.ifEmpty { null },
          endTime = dto.endTime?.trim()?.ifEmpty { null },
          organizer = dto.organizer?.trim()?.ifEmpty { null },
          contactPerson = dto.contactPerson?.trim()?.ifEmpty { null },
          contactPhone = dto.contactPhone?.trim()?.ifEmpty { null },
          targetUnits = dto.targetUnits,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return DonorCampView.from(row)
  }

  @Transactional(readOnly = true)
  fun listCamps(hospitalId: UUID?): List<DonorCampView> = campRepository.findAllForHospital(hospitalId).map { DonorCampView.from(it) }

  @Transactional
  fun updateCampStatus(
    id: UUID,
    dto: DonorCampStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DonorCampView {
    val row = campRepository.findById(id).orElseThrow { IllegalArgumentException("BLOODBANK_CAMP_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    dto.status?.trim()?.lowercase()?.ifEmpty { null }?.let {
      if (it !in CAMP_STATUSES) throw IllegalArgumentException("BLOODBANK_CAMP_STATUS_INVALID")
      row.status = it
    }
    dto.collectedUnits?.let {
      if (it < 0) throw IllegalArgumentException("BLOODBANK_CAMP_COLLECTED_INVALID")
      row.collectedUnits = it
    }
    row.updatedBy = actorId
    return DonorCampView.from(campRepository.save(row))
  }

  @Transactional
  fun addScreening(
    donorId: UUID,
    dto: DonorScreeningCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DonorScreeningView {
    val donor = donorRepository.findById(donorId).orElseThrow { IllegalArgumentException("BLOODBANK_DONOR_NOT_FOUND") }
    requireSameHospital(hospitalId, donor.hospitalId)
    val eligible = dto.eligible ?: true
    val reason = dto.deferralReason?.trim()?.ifEmpty { null }
    if (!eligible && reason == null) throw IllegalArgumentException("BLOODBANK_DEFERRAL_REASON_REQUIRED")
    val row =
      screeningRepository.save(
        DonorScreening(
          hospitalId = donor.hospitalId,
          donorId = donorId,
          screeningDate = dto.screeningDate ?: LocalDate.now(),
          hemoglobin = dto.hemoglobin,
          weightKg = dto.weightKg,
          bpSystolic = dto.bpSystolic,
          bpDiastolic = dto.bpDiastolic,
          pulse = dto.pulse,
          temperatureC = dto.temperatureC,
          questionnaireClear = dto.questionnaireClear ?: true,
          eligible = eligible,
          deferralReason = reason,
          screenedBy = actorId,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    if (!eligible) {
      donor.status = "deferred"
      donor.deferralReason = reason
      donor.updatedBy = actorId
      donorRepository.save(donor)
    }
    return DonorScreeningView.from(row)
  }

  @Transactional(readOnly = true)
  fun listScreenings(
    donorId: UUID,
    hospitalId: UUID?,
  ): List<DonorScreeningView> {
    val donor = donorRepository.findById(donorId).orElseThrow { IllegalArgumentException("BLOODBANK_DONOR_NOT_FOUND") }
    requireSameHospital(hospitalId, donor.hospitalId)
    return screeningRepository.findByDonorIdOrderByScreeningDateDesc(donorId).map { DonorScreeningView.from(it) }
  }

  @Transactional
  fun separate(
    dto: SeparationCreateDto,
    actorId: UUID,
  ): SeparationView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("BLOODBANK_HOSPITAL_REQUIRED")
    val parentId = dto.parentUnitId ?: throw IllegalArgumentException("BLOODBANK_UNIT_REQUIRED")
    val parent = unitRepository.findById(parentId).orElseThrow { IllegalArgumentException("BLOODBANK_UNIT_NOT_FOUND") }
    requireSameHospital(hospitalId, parent.hospitalId)
    if (parent.component != "whole_blood") throw IllegalArgumentException("BLOODBANK_ONLY_WHOLE_BLOOD_SEPARABLE")
    if (parent.status != "available") throw IllegalArgumentException("BLOODBANK_UNIT_NOT_AVAILABLE")
    if (parent.screeningStatus != "CLEARED") throw IllegalArgumentException("BLOOD_UNIT_NOT_SCREENED")
    val baseDate = parent.collectionDate ?: LocalDate.now()

    fun child(
      suffix: String,
      component: String,
      days: Int,
      volume: Int?,
    ): BloodUnit =
      unitRepository.save(
        BloodUnit(
          hospitalId = parent.hospitalId,
          unitNumber = "${parent.unitNumber}-$suffix",
          bloodGroup = parent.bloodGroup,
          component = component,
          collectionDate = baseDate,
          expiryDate = baseDate.plusDays(days.toLong()),
          volumeMl = volume,
          status = "available",
          donorId = parent.donorId,
          storageLocation = parent.storageLocation,
          screeningStatus = parent.screeningStatus,
          ttiResult = parent.ttiResult,
          natResult = parent.natResult,
        ).also { it.createdBy = actorId },
      )
    val prbc = child("PRBC", "prbc", 35, parent.volumeMl)
    val ffp = child("FFP", "ffp", 365, 200)
    val platelets = child("PLT", "platelets", 5, 50)
    val cryo = child("CRYO", "cryoprecipitate", 365, 20)
    parent.status = "separated"
    parent.updatedBy = actorId
    unitRepository.save(parent)
    val row =
      separationRepository.save(
        ComponentSeparation(
          hospitalId = parent.hospitalId,
          parentUnitId = parentId,
          method = dto.method?.trim()?.ifEmpty { null },
          prbcUnitId = prbc.id,
          ffpUnitId = ffp.id,
          plateletUnitId = platelets.id,
          cryoUnitId = cryo.id,
          notes = dto.notes?.trim()?.ifEmpty { null },
          performedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return SeparationView.from(row)
  }

  @Transactional(readOnly = true)
  fun listSeparations(hospitalId: UUID?): List<SeparationView> = separationRepository.findAllForHospital(hospitalId).map { SeparationView.from(it) }

  @Transactional
  fun addAntibodyScreen(
    dto: AntibodyScreenCreateDto,
    actorId: UUID,
  ): AntibodyScreenView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("BLOODBANK_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("BLOODBANK_PATIENT_REQUIRED")
    val result =
      dto.result
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("BLOODBANK_ANTIBODY_RESULT_REQUIRED")
    if (result !in ANTIBODY_RESULTS) throw IllegalArgumentException("BLOODBANK_ANTIBODY_RESULT_INVALID")
    val row =
      antibodyScreenRepository.save(
        AntibodyScreen(
          hospitalId = hospitalId,
          patientId = patientId,
          screenDate = dto.screenDate ?: LocalDate.now(),
          result = result,
          antibodyIdentified = dto.antibodyIdentified?.trim()?.ifEmpty { null },
          autocontrol = dto.autocontrol?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
          performedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return AntibodyScreenView.from(row)
  }

  @Transactional(readOnly = true)
  fun listAntibodyScreens(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<AntibodyScreenView> = antibodyScreenRepository.search(hospitalId, patientId).map { AntibodyScreenView.from(it) }

  @Transactional
  fun createHemovigilance(
    dto: HemovigilanceCreateDto,
    actorId: UUID,
  ): HemovigilanceView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("BLOODBANK_HOSPITAL_REQUIRED")
    val reactionId = dto.reactionId ?: throw IllegalArgumentException("BLOODBANK_REACTION_REQUIRED")
    val reaction = reactionRepository.findById(reactionId).orElseThrow { IllegalArgumentException("BLOODBANK_REACTION_NOT_FOUND") }
    requireSameHospital(hospitalId, reaction.hospitalId)
    if (hemovigilanceRepository.findByReactionId(reactionId).isNotEmpty()) throw IllegalStateException("BLOODBANK_HEMOVIGILANCE_EXISTS")
    val row =
      hemovigilanceRepository.save(
        HemovigilanceReport(
          hospitalId = reaction.hospitalId,
          reactionId = reactionId,
          transfusionRecordId = reaction.transfusionRecordId,
          patientId = reaction.patientId,
          reportDate = dto.reportDate ?: LocalDate.now(),
          reporterName = dto.reporterName?.trim()?.ifEmpty { null },
          imputability = dto.imputability?.trim()?.ifEmpty { null },
          severityGrade = dto.severityGrade?.trim()?.ifEmpty { null },
          outcome = dto.outcome?.trim()?.ifEmpty { null },
          investigationSummary = dto.investigationSummary?.trim()?.ifEmpty { null },
          bloodBankComment = dto.bloodBankComment?.trim()?.ifEmpty { null },
          reportedToAuthority = dto.reportedToAuthority ?: false,
          authorityRef = dto.authorityRef?.trim()?.ifEmpty { null },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return HemovigilanceView.from(row)
  }

  @Transactional(readOnly = true)
  fun listHemovigilance(hospitalId: UUID?): List<HemovigilanceView> = hemovigilanceRepository.findAllForHospital(hospitalId).map { HemovigilanceView.from(it) }

  @Transactional
  fun closeHemovigilance(
    id: UUID,
    dto: HemovigilanceCloseDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): HemovigilanceView {
    val row = hemovigilanceRepository.findById(id).orElseThrow { IllegalArgumentException("BLOODBANK_HEMOVIGILANCE_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.status == "closed") throw IllegalStateException("BLOODBANK_HEMOVIGILANCE_ALREADY_CLOSED")
    dto.bloodBankComment?.let { row.bloodBankComment = it.trim().ifEmpty { null } }
    dto.outcome?.let { row.outcome = it.trim().ifEmpty { null } }
    row.status = "closed"
    row.closedAt = Instant.now()
    row.updatedBy = actorId
    return HemovigilanceView.from(hemovigilanceRepository.save(row))
  }

  companion object {
    private val CAMP_STATUSES = setOf("planned", "active", "completed", "cancelled")
    private val ANTIBODY_RESULTS = setOf("negative", "positive", "equivocal")
  }
}
