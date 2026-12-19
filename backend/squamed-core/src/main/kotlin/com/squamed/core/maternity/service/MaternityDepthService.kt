package com.squamed.core.maternity.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.maternity.api.CtgCreateDto
import com.squamed.core.maternity.api.CtgView
import com.squamed.core.maternity.api.LabourStageCreateDto
import com.squamed.core.maternity.api.LabourStageView
import com.squamed.core.maternity.api.NewbornLinkDto
import com.squamed.core.maternity.api.NewbornView
import com.squamed.core.maternity.api.NicuFlowsheetCreateDto
import com.squamed.core.maternity.api.NicuFlowsheetView
import com.squamed.core.maternity.domain.CtgTracing
import com.squamed.core.maternity.domain.LabourStage
import com.squamed.core.maternity.domain.NicuFlowsheet
import com.squamed.core.maternity.repository.CtgTracingRepository
import com.squamed.core.maternity.repository.LabourAdmissionRepository
import com.squamed.core.maternity.repository.LabourStageRepository
import com.squamed.core.maternity.repository.NewbornLinkRepository
import com.squamed.core.maternity.repository.NicuAdmissionRepository
import com.squamed.core.maternity.repository.NicuFlowsheetRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class MaternityDepthService(
  private val labourRepository: LabourAdmissionRepository,
  private val stageRepository: LabourStageRepository,
  private val ctgRepository: CtgTracingRepository,
  private val nicuRepository: NicuAdmissionRepository,
  private val flowsheetRepository: NicuFlowsheetRepository,
  private val newbornRepository: NewbornLinkRepository,
) {
  @Transactional
  fun addStage(
    labourId: UUID,
    dto: LabourStageCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): LabourStageView {
    val labour = labourRepository.findById(labourId).orElseThrow { IllegalArgumentException("MATERNITY_LABOUR_NOT_FOUND") }
    requireSameHospital(hospitalId, labour.hospitalId)
    val stage = dto.stage?.trim()?.lowercase() ?: throw IllegalArgumentException("MATERNITY_STAGE_REQUIRED")
    if (stage !in STAGES) throw IllegalArgumentException("MATERNITY_INVALID_STAGE")
    val startedAt = dto.startedAt ?: Instant.now()
    val endedAt = dto.endedAt
    if (endedAt != null && endedAt.isBefore(startedAt)) throw IllegalArgumentException("MATERNITY_STAGE_TIME_INVALID")
    val duration =
      dto.durationMin ?: endedAt?.let { ChronoUnit.MINUTES.between(startedAt, it).toInt() }
    if (duration != null && duration < 0) throw IllegalArgumentException("MATERNITY_STAGE_DURATION_INVALID")
    val row =
      stageRepository.save(
        LabourStage(
          hospitalId = labour.hospitalId,
          labourAdmissionId = labourId,
          patientId = labour.patientId,
          stage = stage,
          startedAt = startedAt,
          endedAt = endedAt,
          durationMin = duration,
          notes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return LabourStageView.from(row)
  }

  @Transactional(readOnly = true)
  fun listStages(
    labourId: UUID,
    hospitalId: UUID?,
  ): List<LabourStageView> {
    val labour = labourRepository.findById(labourId).orElseThrow { IllegalArgumentException("MATERNITY_LABOUR_NOT_FOUND") }
    requireSameHospital(hospitalId, labour.hospitalId)
    return stageRepository.findByLabourAdmissionIdOrderByStartedAtAsc(labourId).map { LabourStageView.from(it) }
  }

  @Transactional
  fun addCtg(
    labourId: UUID,
    dto: CtgCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): CtgView {
    val labour = labourRepository.findById(labourId).orElseThrow { IllegalArgumentException("MATERNITY_LABOUR_NOT_FOUND") }
    requireSameHospital(hospitalId, labour.hospitalId)
    val baseline =
      dto.baselineFhr?.also {
        if (it !in 60..220) throw IllegalArgumentException("MATERNITY_CTG_BASELINE_INVALID")
      }
    val category =
      dto.category
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
    if (category != null && category !in CTG_CATEGORIES) throw IllegalArgumentException("MATERNITY_CTG_CATEGORY_INVALID")
    val row =
      ctgRepository.save(
        CtgTracing(
          hospitalId = labour.hospitalId,
          labourAdmissionId = labourId,
          patientId = labour.patientId,
          recordedAt = dto.recordedAt ?: Instant.now(),
          baselineFhr = baseline,
          variability = dto.variability?.trim()?.ifEmpty { null },
          accelerations = dto.accelerations,
          decelerations = dto.decelerations?.trim()?.ifEmpty { null },
          contractionsPer10Min = dto.contractionsPer10Min,
          category = category,
          notes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return CtgView.from(row)
  }

  @Transactional(readOnly = true)
  fun listCtg(
    labourId: UUID,
    hospitalId: UUID?,
  ): List<CtgView> {
    val labour = labourRepository.findById(labourId).orElseThrow { IllegalArgumentException("MATERNITY_LABOUR_NOT_FOUND") }
    requireSameHospital(hospitalId, labour.hospitalId)
    return ctgRepository.findByLabourAdmissionIdOrderByRecordedAtDesc(labourId).map { CtgView.from(it) }
  }

  @Transactional
  fun addFlowsheet(
    nicuId: UUID,
    dto: NicuFlowsheetCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): NicuFlowsheetView {
    val admission = nicuRepository.findById(nicuId).orElseThrow { IllegalArgumentException("MATERNITY_NICU_NOT_FOUND") }
    requireSameHospital(hospitalId, admission.hospitalId)
    val row =
      flowsheetRepository.save(
        NicuFlowsheet(
          hospitalId = admission.hospitalId,
          nicuAdmissionId = nicuId,
          recordedAt = dto.recordedAt ?: Instant.now(),
          shift = dto.shift?.trim()?.ifEmpty { null },
          intakeMl = dto.intakeMl,
          outputMl = dto.outputMl,
          urineMl = dto.urineMl,
          stoolMl = dto.stoolMl,
          phototherapy = dto.phototherapy?.trim()?.ifEmpty { null },
          oxygenSupport = dto.oxygenSupport?.trim()?.ifEmpty { null },
          weightKg = dto.weightKg,
          notes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    dto.weightKg?.let {
      admission.currentWeightKg = it
      admission.updatedBy = actorId
      nicuRepository.save(admission)
    }
    return NicuFlowsheetView.from(row)
  }

  @Transactional(readOnly = true)
  fun listFlowsheets(
    nicuId: UUID,
    hospitalId: UUID?,
  ): List<NicuFlowsheetView> {
    val admission = nicuRepository.findById(nicuId).orElseThrow { IllegalArgumentException("MATERNITY_NICU_NOT_FOUND") }
    requireSameHospital(hospitalId, admission.hospitalId)
    return flowsheetRepository.findByNicuAdmissionIdOrderByRecordedAtDesc(nicuId).map { NicuFlowsheetView.from(it) }
  }

  @Transactional(readOnly = true)
  fun listMotherNewborns(
    motherPatientId: UUID,
    hospitalId: UUID?,
  ): List<NewbornView> = newbornRepository.findByMother(hospitalId, motherPatientId).map { NewbornView.from(it) }

  @Transactional
  fun linkNewborn(
    id: UUID,
    dto: NewbornLinkDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): NewbornView {
    val newborn = newbornRepository.findById(id).orElseThrow { IllegalArgumentException("MATERNITY_NEWBORN_NOT_FOUND") }
    requireSameHospital(hospitalId, newborn.hospitalId)
    val babyId = dto.babyPatientId ?: throw IllegalArgumentException("MATERNITY_BABY_PATIENT_REQUIRED")
    if (babyId == newborn.motherPatientId) throw IllegalArgumentException("MATERNITY_BABY_MOTHER_MISMATCH")
    newborn.babyPatientId = babyId
    newborn.updatedBy = actorId
    return NewbornView.from(newbornRepository.save(newborn))
  }

  companion object {
    private val STAGES = setOf("first", "second", "third", "fourth")
    private val CTG_CATEGORIES = setOf("I", "II", "III")
  }
}
