package com.squamed.core.oncology.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.oncology.api.ChemoSafetyCreateDto
import com.squamed.core.oncology.api.ChemoSafetyView
import com.squamed.core.oncology.api.ClinicalTrialCreateDto
import com.squamed.core.oncology.api.ClinicalTrialStatusDto
import com.squamed.core.oncology.api.ClinicalTrialView
import com.squamed.core.oncology.api.ExtravasationCreateDto
import com.squamed.core.oncology.api.ExtravasationView
import com.squamed.core.oncology.api.ProtocolTemplateCreateDto
import com.squamed.core.oncology.api.ProtocolTemplateView
import com.squamed.core.oncology.api.StagingCreateDto
import com.squamed.core.oncology.api.StagingView
import com.squamed.core.oncology.api.TumourBoardCreateDto
import com.squamed.core.oncology.api.TumourBoardUpdateDto
import com.squamed.core.oncology.api.TumourBoardView
import com.squamed.core.oncology.domain.ChemoSafetyCheck
import com.squamed.core.oncology.domain.ClinicalTrialFlag
import com.squamed.core.oncology.domain.ExtravasationRecord
import com.squamed.core.oncology.domain.ProtocolTemplate
import com.squamed.core.oncology.domain.StagingAssessment
import com.squamed.core.oncology.domain.TumourBoardCase
import com.squamed.core.oncology.repository.ChemoOrderRepository
import com.squamed.core.oncology.repository.ChemoSafetyCheckRepository
import com.squamed.core.oncology.repository.ClinicalTrialFlagRepository
import com.squamed.core.oncology.repository.ExtravasationRecordRepository
import com.squamed.core.oncology.repository.OncologyDiagnosisRepository
import com.squamed.core.oncology.repository.ProtocolTemplateRepository
import com.squamed.core.oncology.repository.StagingAssessmentRepository
import com.squamed.core.oncology.repository.TumourBoardCaseRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class OncologyDepthService(
  private val diagnosisRepository: OncologyDiagnosisRepository,
  private val orderRepository: ChemoOrderRepository,
  private val tumourBoardRepository: TumourBoardCaseRepository,
  private val safetyCheckRepository: ChemoSafetyCheckRepository,
  private val extravasationRepository: ExtravasationRecordRepository,
  private val protocolRepository: ProtocolTemplateRepository,
  private val stagingRepository: StagingAssessmentRepository,
  private val trialRepository: ClinicalTrialFlagRepository,
) {
  @Transactional
  fun createTumourBoard(
    dto: TumourBoardCreateDto,
    actorId: UUID,
  ): TumourBoardView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGY_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGY_PATIENT_REQUIRED")
    dto.diagnosisId?.let { id ->
      val diagnosis = diagnosisRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGY_DIAGNOSIS_NOT_FOUND") }
      requireSameHospital(hospitalId, diagnosis.hospitalId)
      if (diagnosis.patientId != patientId) throw IllegalArgumentException("ONCOLOGY_DIAGNOSIS_PATIENT_MISMATCH")
    }
    val row =
      tumourBoardRepository.save(
        TumourBoardCase(
          hospitalId = hospitalId,
          patientId = patientId,
          diagnosisId = dto.diagnosisId,
          boardDate = dto.boardDate ?: LocalDate.now(),
          presentation = dto.presentation?.trim()?.ifEmpty { null },
          stagingSummary = dto.stagingSummary?.trim()?.ifEmpty { null },
          recommendation = dto.recommendation?.trim()?.ifEmpty { null },
          decision = dto.decision?.trim()?.ifEmpty { null },
          attendees = dto.attendees?.trim()?.ifEmpty { null },
          status = "scheduled",
          presentedBy = actorId,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return TumourBoardView.from(row)
  }

  @Transactional(readOnly = true)
  fun listTumourBoard(hospitalId: UUID?): List<TumourBoardView> = tumourBoardRepository.findAllForHospital(hospitalId).map { TumourBoardView.from(it) }

  @Transactional
  fun updateTumourBoard(
    id: UUID,
    dto: TumourBoardUpdateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): TumourBoardView {
    val row = tumourBoardRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGY_TUMOUR_BOARD_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    dto.recommendation?.let { row.recommendation = it.trim().ifEmpty { null } }
    dto.decision?.let { row.decision = it.trim().ifEmpty { null } }
    dto.attendees?.let { row.attendees = it.trim().ifEmpty { null } }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    dto.status?.let {
      val next = it.trim().lowercase()
      if (next !in BOARD_STATUSES) throw IllegalArgumentException("ONCOLOGY_TUMOUR_BOARD_STATUS_INVALID")
      row.status = next
    }
    row.updatedBy = actorId
    return TumourBoardView.from(tumourBoardRepository.save(row))
  }

  @Transactional
  fun addSafetyCheck(
    orderId: UUID,
    dto: ChemoSafetyCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ChemoSafetyView {
    val order = orderRepository.findById(orderId).orElseThrow { IllegalArgumentException("ONCOLOGY_ORDER_NOT_FOUND") }
    requireSameHospital(hospitalId, order.hospitalId)
    val row =
      safetyCheckRepository.save(
        ChemoSafetyCheck(
          hospitalId = order.hospitalId,
          patientId = order.patientId,
          orderId = orderId,
          heightWeightVerified = dto.heightWeightVerified ?: false,
          bsaVerified = dto.bsaVerified ?: false,
          drugDoseVerified = dto.drugDoseVerified ?: false,
          protocolVerified = dto.protocolVerified ?: false,
          allergyCheck = dto.allergyCheck ?: false,
          consentVerified = dto.consentVerified ?: false,
          extravasationKitReady = dto.extravasationKitReady ?: false,
          checkedBy = actorId,
          checkedAt = Instant.now(),
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ChemoSafetyView.from(row)
  }

  @Transactional(readOnly = true)
  fun listSafetyChecks(
    orderId: UUID,
    hospitalId: UUID?,
  ): List<ChemoSafetyView> {
    val order = orderRepository.findById(orderId).orElseThrow { IllegalArgumentException("ONCOLOGY_ORDER_NOT_FOUND") }
    requireSameHospital(hospitalId, order.hospitalId)
    return safetyCheckRepository.findByOrderIdOrderByCheckedAtDesc(orderId).map { ChemoSafetyView.from(it) }
  }

  @Transactional
  fun addExtravasation(
    dto: ExtravasationCreateDto,
    actorId: UUID,
  ): ExtravasationView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGY_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGY_PATIENT_REQUIRED")
    val drugName = dto.drugName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("ONCOLOGY_DRUG_REQUIRED")
    val grade =
      dto.grade
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
    if (grade != null && grade !in EXTRAVASATION_GRADES) throw IllegalArgumentException("ONCOLOGY_EXTRAVASATION_GRADE_INVALID")
    val row =
      extravasationRepository.save(
        ExtravasationRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          infusionRecordId = dto.infusionRecordId,
          chemoOrderId = dto.chemoOrderId,
          drugName = drugName,
          site = dto.site?.trim()?.ifEmpty { null },
          occurredAt = dto.occurredAt ?: Instant.now(),
          grade = grade,
          symptoms = dto.symptoms?.trim()?.ifEmpty { null },
          antidoteGiven = dto.antidoteGiven?.trim()?.ifEmpty { null },
          actionsTaken = dto.actionsTaken?.trim()?.ifEmpty { null },
          outcome = dto.outcome?.trim()?.ifEmpty { null },
          reportedBy = actorId,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ExtravasationView.from(row)
  }

  @Transactional(readOnly = true)
  fun listExtravasations(hospitalId: UUID?): List<ExtravasationView> = extravasationRepository.findAllForHospital(hospitalId).map { ExtravasationView.from(it) }

  @Transactional
  fun createProtocol(
    dto: ProtocolTemplateCreateDto,
    actorId: UUID,
  ): ProtocolTemplateView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGY_HOSPITAL_REQUIRED")
    val code =
      dto.code
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("ONCOLOGY_PROTOCOL_CODE_REQUIRED")
    val name = dto.name?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("ONCOLOGY_PROTOCOL_NAME_REQUIRED")
    if (protocolRepository.findByHospitalIdAndCode(hospitalId, code) != null) throw IllegalStateException("ONCOLOGY_PROTOCOL_CODE_EXISTS")
    val row =
      protocolRepository.save(
        ProtocolTemplate(
          hospitalId = hospitalId,
          code = code,
          name = name,
          cancerType = dto.cancerType?.trim()?.ifEmpty { null },
          drugs = dto.drugs?.trim()?.ifEmpty { null },
          cycleDays = dto.cycleDays,
          notes = dto.notes?.trim()?.ifEmpty { null },
          active = true,
        ).also { it.createdBy = actorId },
      )
    return ProtocolTemplateView.from(row)
  }

  @Transactional(readOnly = true)
  fun listProtocols(hospitalId: UUID?): List<ProtocolTemplateView> = protocolRepository.findAllForHospital(hospitalId).map { ProtocolTemplateView.from(it) }

  @Transactional
  fun addStaging(
    dto: StagingCreateDto,
    actorId: UUID,
  ): StagingView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGY_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGY_PATIENT_REQUIRED")
    dto.diagnosisId?.let { id ->
      val diagnosis = diagnosisRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGY_DIAGNOSIS_NOT_FOUND") }
      requireSameHospital(hospitalId, diagnosis.hospitalId)
    }
    val row =
      stagingRepository.save(
        StagingAssessment(
          hospitalId = hospitalId,
          patientId = patientId,
          diagnosisId = dto.diagnosisId,
          assessedOn = dto.assessedOn ?: LocalDate.now(),
          stagingSystem = dto.stagingSystem?.trim()?.ifEmpty { null },
          tnmT = dto.tnmT?.trim()?.ifEmpty { null },
          tnmN = dto.tnmN?.trim()?.ifEmpty { null },
          tnmM = dto.tnmM?.trim()?.ifEmpty { null },
          overallStage = dto.overallStage?.trim()?.ifEmpty { null },
          grade = dto.grade?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return StagingView.from(row)
  }

  @Transactional(readOnly = true)
  fun listStaging(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<StagingView> = stagingRepository.search(hospitalId, patientId).map { StagingView.from(it) }

  @Transactional
  fun flagTrial(
    dto: ClinicalTrialCreateDto,
    actorId: UUID,
  ): ClinicalTrialView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGY_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGY_PATIENT_REQUIRED")
    val trialCode =
      dto.trialCode
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("ONCOLOGY_TRIAL_CODE_REQUIRED")
    val status = (dto.status ?: "screening").trim().lowercase()
    if (status !in TRIAL_STATUSES) throw IllegalArgumentException("ONCOLOGY_TRIAL_STATUS_INVALID")
    val row =
      trialRepository.save(
        ClinicalTrialFlag(
          hospitalId = hospitalId,
          patientId = patientId,
          diagnosisId = dto.diagnosisId,
          trialCode = trialCode,
          trialName = dto.trialName?.trim()?.ifEmpty { null },
          phase = dto.phase?.trim()?.ifEmpty { null },
          status = status,
          eligibilityNotes = dto.eligibilityNotes?.trim()?.ifEmpty { null },
          flaggedBy = actorId,
          flaggedAt = Instant.now(),
        ).also { it.createdBy = actorId },
      )
    return ClinicalTrialView.from(row)
  }

  @Transactional(readOnly = true)
  fun listTrials(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<ClinicalTrialView> = trialRepository.search(hospitalId, patientId).map { ClinicalTrialView.from(it) }

  @Transactional
  fun updateTrialStatus(
    id: UUID,
    dto: ClinicalTrialStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ClinicalTrialView {
    val row = trialRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGY_TRIAL_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("ONCOLOGY_TRIAL_STATUS_REQUIRED")
    if (status !in TRIAL_STATUSES) throw IllegalArgumentException("ONCOLOGY_TRIAL_STATUS_INVALID")
    row.status = status
    row.updatedBy = actorId
    return ClinicalTrialView.from(trialRepository.save(row))
  }

  companion object {
    private val BOARD_STATUSES = setOf("scheduled", "presented", "decided", "closed")
    private val EXTRAVASATION_GRADES = setOf("1", "2", "3", "4")
    private val TRIAL_STATUSES = setOf("screening", "eligible", "enrolled", "ineligible", "closed")
  }
}
