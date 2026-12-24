package com.squamed.core.transplant.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.transplant.api.DonorWorkupUpdateDto
import com.squamed.core.transplant.api.DonorWorkupView
import com.squamed.core.transplant.api.FollowupVisitCreateDto
import com.squamed.core.transplant.api.FollowupVisitView
import com.squamed.core.transplant.api.ImmunosuppressionPlanCreateDto
import com.squamed.core.transplant.api.ImmunosuppressionPlanStatusDto
import com.squamed.core.transplant.api.ImmunosuppressionPlanView
import com.squamed.core.transplant.api.TransplantCaseCreateDto
import com.squamed.core.transplant.api.TransplantCaseDetailView
import com.squamed.core.transplant.api.TransplantCaseNottoDto
import com.squamed.core.transplant.api.TransplantCaseStatusDto
import com.squamed.core.transplant.api.TransplantCaseView
import com.squamed.core.transplant.api.TransplantSummaryView
import com.squamed.core.transplant.domain.DonorWorkup
import com.squamed.core.transplant.domain.FollowupVisit
import com.squamed.core.transplant.domain.ImmunosuppressionPlan
import com.squamed.core.transplant.domain.TransplantCase
import com.squamed.core.transplant.repository.DonorWorkupRepository
import com.squamed.core.transplant.repository.FollowupVisitRepository
import com.squamed.core.transplant.repository.ImmunosuppressionPlanRepository
import com.squamed.core.transplant.repository.TransplantCaseRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.util.UUID

@Service
class TransplantService(
  private val caseRepository: TransplantCaseRepository,
  private val workupRepository: DonorWorkupRepository,
  private val planRepository: ImmunosuppressionPlanRepository,
  private val followupRepository: FollowupVisitRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  @Transactional(readOnly = true)
  fun listCases(
    status: String?,
    organType: String?,
    hospitalId: UUID?,
  ): List<TransplantCaseView> {
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    val normalizedOrgan = organType?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in CASE_STATUSES) throw IllegalArgumentException("TRANSPLANT_INVALID_STATUS")
    if (normalizedOrgan != null && normalizedOrgan !in ORGAN_TYPES) throw IllegalArgumentException("TRANSPLANT_INVALID_ORGAN_TYPE")
    return caseRepository.search(hospitalId, normalizedStatus, normalizedOrgan).map { TransplantCaseView.from(it) }
  }

  @Transactional
  fun createCase(
    dto: TransplantCaseCreateDto,
    actorId: UUID,
  ): TransplantCaseView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("TRANSPLANT_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("TRANSPLANT_PATIENT_REQUIRED")
    val organType =
      dto.organType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("TRANSPLANT_ORGAN_REQUIRED")
    if (organType !in ORGAN_TYPES) throw IllegalArgumentException("TRANSPLANT_INVALID_ORGAN_TYPE")
    val caseType =
      dto.caseType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("TRANSPLANT_CASE_TYPE_REQUIRED")
    if (caseType !in CASE_TYPES) throw IllegalArgumentException("TRANSPLANT_INVALID_CASE_TYPE")
    val now = Instant.now()
    val transplantCase =
      caseRepository.save(
        TransplantCase(
          hospitalId = hospitalId,
          patientId = patientId,
          donorPatientId = dto.donorPatientId,
          caseNumber = nextCaseNumber(hospitalId),
          organType = organType,
          caseType = caseType,
          status = "WORKUP",
          nottoReference = dto.nottoReference?.trim()?.ifEmpty { null },
          brainDeathCertified = dto.brainDeathCertified ?: false,
          brainDeathCertifiedAt = dto.brainDeathCertifiedAt ?: if (dto.brainDeathCertified == true) now else null,
          transplantDate = dto.transplantDate,
          surgeonName = dto.surgeonName?.trim()?.ifEmpty { null },
          coordinatorName = dto.coordinatorName?.trim()?.ifEmpty { null },
          hlaMatching = dto.hlaMatching?.trim()?.ifEmpty { null },
          crossmatchResult = dto.crossmatchResult?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    val caseId = transplantCase.id ?: throw IllegalStateException("TRANSPLANT_CASE_ID_MISSING")
    DEFAULT_WORKUP_STEPS.forEach { (code, name) ->
      workupRepository.save(
        DonorWorkup(
          hospitalId = hospitalId,
          transplantCaseId = caseId,
          stepCode = code,
          stepName = name,
          status = "PENDING",
        ).also { it.createdBy = actorId },
      )
    }
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "transplant.case_created",
        occurredAt = now,
        source = "transplant-service",
        entityType = "transplant_case",
        entityId = caseId,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "patientId" to patientId,
            "caseNumber" to transplantCase.caseNumber,
            "organType" to organType,
            "caseType" to caseType,
            "location" to "TRANSPLANT",
          ),
      ),
    )
    return TransplantCaseView.from(transplantCase)
  }

  @Transactional(readOnly = true)
  fun getCase(
    id: UUID,
    hospitalId: UUID?,
  ): TransplantCaseDetailView {
    val transplantCase = findCase(id, hospitalId)
    return TransplantCaseDetailView(
      case = TransplantCaseView.from(transplantCase),
      workup = workupRepository.findByTransplantCaseIdOrderByStepCodeAsc(id).map { DonorWorkupView.from(it) },
      plans = planRepository.findByTransplantCaseIdOrderByCreatedAtDesc(id).map { ImmunosuppressionPlanView.from(it) },
      visits = followupRepository.findByTransplantCaseIdOrderByVisitDateDesc(id).map { FollowupVisitView.from(it) },
    )
  }

  @Transactional
  fun updateStatus(
    id: UUID,
    dto: TransplantCaseStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): TransplantCaseView {
    val transplantCase = findCase(id, hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("TRANSPLANT_STATUS_REQUIRED")
    if (status !in CASE_STATUSES) throw IllegalArgumentException("TRANSPLANT_INVALID_STATUS")
    val previousStatus = transplantCase.status
    transplantCase.status = status
    dto.transplantDate?.let { transplantCase.transplantDate = it }
    if (status == "TRANSPLANTED" && transplantCase.transplantDate == null) {
      transplantCase.transplantDate = LocalDate.now()
    }
    transplantCase.updatedBy = actorId
    caseRepository.save(transplantCase)
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "transplant.case_status_changed",
        occurredAt = Instant.now(),
        source = "transplant-service",
        entityType = "transplant_case",
        entityId = transplantCase.id,
        hospitalId = transplantCase.hospitalId,
        payload =
          mapOf(
            "patientId" to transplantCase.patientId,
            "previousStatus" to previousStatus,
            "status" to status,
            "location" to "TRANSPLANT",
          ),
      ),
    )
    return TransplantCaseView.from(transplantCase)
  }

  @Transactional
  fun updateNotto(
    id: UUID,
    dto: TransplantCaseNottoDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): TransplantCaseView {
    val transplantCase = findCase(id, hospitalId)
    dto.nottoReference?.let { transplantCase.nottoReference = it.trim().ifEmpty { null } }
    dto.brainDeathCertified?.let { certified ->
      transplantCase.brainDeathCertified = certified
      transplantCase.brainDeathCertifiedAt =
        when {
          !certified -> null
          dto.brainDeathCertifiedAt != null -> dto.brainDeathCertifiedAt
          transplantCase.brainDeathCertifiedAt != null -> transplantCase.brainDeathCertifiedAt
          else -> Instant.now()
        }
    }
    if (dto.brainDeathCertified == null && dto.brainDeathCertifiedAt != null) {
      transplantCase.brainDeathCertifiedAt = dto.brainDeathCertifiedAt
    }
    transplantCase.updatedBy = actorId
    return TransplantCaseView.from(caseRepository.save(transplantCase))
  }

  // -- donor workup --

  @Transactional(readOnly = true)
  fun listWorkup(
    caseId: UUID?,
    hospitalId: UUID?,
  ): List<DonorWorkupView> {
    if (caseId != null) findCase(caseId, hospitalId)
    return workupRepository.search(hospitalId, caseId).map { DonorWorkupView.from(it) }
  }

  @Transactional
  fun updateWorkup(
    id: UUID,
    dto: DonorWorkupUpdateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DonorWorkupView {
    val workup = workupRepository.findById(id).orElseThrow { IllegalArgumentException("TRANSPLANT_WORKUP_NOT_FOUND") }
    requireSameHospital(hospitalId, workup.hospitalId)
    dto.status?.let {
      val status = it.trim().uppercase()
      if (status !in WORKUP_STATUSES) throw IllegalArgumentException("TRANSPLANT_INVALID_WORKUP_STATUS")
      workup.status = status
      workup.completedAt =
        if (status == "COMPLETED") (dto.completedAt ?: Instant.now()) else null
    }
    dto.notes?.let { workup.notes = it.trim().ifEmpty { null } }
    workup.updatedBy = actorId
    return DonorWorkupView.from(workupRepository.save(workup))
  }

  // -- immunosuppression plans --

  @Transactional(readOnly = true)
  fun listPlans(
    caseId: UUID?,
    hospitalId: UUID?,
  ): List<ImmunosuppressionPlanView> {
    if (caseId != null) findCase(caseId, hospitalId)
    return planRepository.search(hospitalId, caseId).map { ImmunosuppressionPlanView.from(it) }
  }

  @Transactional
  fun createPlan(
    dto: ImmunosuppressionPlanCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ImmunosuppressionPlanView {
    val caseId = dto.caseId ?: throw IllegalArgumentException("TRANSPLANT_PLAN_CASE_REQUIRED")
    val transplantCase = findCase(caseId, hospitalId)
    val drugName = dto.drugName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("TRANSPLANT_DRUG_NAME_REQUIRED")
    if (dto.startDate != null && dto.endDate != null && dto.endDate.isBefore(dto.startDate)) {
      throw IllegalArgumentException("TRANSPLANT_PLAN_INVALID_DATES")
    }
    val plan =
      planRepository.save(
        ImmunosuppressionPlan(
          hospitalId = transplantCase.hospitalId,
          transplantCaseId = caseId,
          drugName = drugName,
          dose = dto.dose?.trim()?.ifEmpty { null },
          frequency = dto.frequency?.trim()?.ifEmpty { null },
          startDate = dto.startDate,
          endDate = dto.endDate,
          status = "ACTIVE",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ImmunosuppressionPlanView.from(plan)
  }

  @Transactional
  fun updatePlanStatus(
    id: UUID,
    dto: ImmunosuppressionPlanStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ImmunosuppressionPlanView {
    val plan = planRepository.findById(id).orElseThrow { IllegalArgumentException("TRANSPLANT_PLAN_NOT_FOUND") }
    requireSameHospital(hospitalId, plan.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("TRANSPLANT_PLAN_STATUS_REQUIRED")
    if (status !in PLAN_STATUSES) throw IllegalArgumentException("TRANSPLANT_INVALID_PLAN_STATUS")
    plan.status = status
    if (status == "STOPPED" && plan.endDate == null) plan.endDate = LocalDate.now()
    plan.updatedBy = actorId
    return ImmunosuppressionPlanView.from(planRepository.save(plan))
  }

  // -- follow-up visits --

  @Transactional(readOnly = true)
  fun listFollowups(
    caseId: UUID?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<FollowupVisitView> {
    if (caseId != null) findCase(caseId, hospitalId)
    return followupRepository.search(hospitalId, caseId, patientId).map { FollowupVisitView.from(it) }
  }

  @Transactional
  fun createFollowup(
    dto: FollowupVisitCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): FollowupVisitView {
    val caseId = dto.caseId ?: throw IllegalArgumentException("TRANSPLANT_FOLLOWUP_CASE_REQUIRED")
    val transplantCase = findCase(caseId, hospitalId)
    dto.patientId?.let {
      if (it != transplantCase.patientId) throw IllegalArgumentException("TRANSPLANT_FOLLOWUP_PATIENT_MISMATCH")
    }
    val visitDate = dto.visitDate ?: throw IllegalArgumentException("TRANSPLANT_VISIT_DATE_REQUIRED")
    dto.creatinine?.let { if (it < 0.0) throw IllegalArgumentException("TRANSPLANT_INVALID_CREATININE") }
    dto.egfr?.let { if (it < 0.0) throw IllegalArgumentException("TRANSPLANT_INVALID_EGFR") }
    dto.tacrolimusLevel?.let { if (it < 0.0) throw IllegalArgumentException("TRANSPLANT_INVALID_TACROLIMUS") }
    dto.bpSystolic?.let { if (it !in 1..300) throw IllegalArgumentException("TRANSPLANT_INVALID_BLOOD_PRESSURE") }
    dto.bpDiastolic?.let { if (it !in 1..300) throw IllegalArgumentException("TRANSPLANT_INVALID_BLOOD_PRESSURE") }
    val visit =
      followupRepository.save(
        FollowupVisit(
          hospitalId = transplantCase.hospitalId,
          transplantCaseId = caseId,
          patientId = transplantCase.patientId,
          visitDate = visitDate,
          creatinine = dto.creatinine,
          egfr = dto.egfr,
          tacrolimusLevel = dto.tacrolimusLevel,
          bpSystolic = dto.bpSystolic,
          bpDiastolic = dto.bpDiastolic,
          rejectionEpisode = dto.rejectionEpisode ?: false,
          infection = dto.infection ?: false,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return FollowupVisitView.from(visit)
  }

  // -- summary --

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): TransplantSummaryView {
    val cases = caseRepository.search(hospitalId, null, null)
    val byStatus = CASE_STATUSES.associateWith { status -> cases.count { it.status == status } }
    val byOrgan = ORGAN_TYPES.associateWith { organ -> cases.count { it.organType == organ } }
    val activePlans = planRepository.search(hospitalId, null).count { it.status == "ACTIVE" }
    val pendingWorkup = workupRepository.search(hospitalId, null).count { it.status == "PENDING" }
    return TransplantSummaryView(
      totalCases = cases.size,
      byStatus = byStatus,
      byOrgan = byOrgan,
      activeImmunosuppression = activePlans,
      pendingWorkup = pendingWorkup,
    )
  }

  private fun findCase(
    id: UUID,
    hospitalId: UUID?,
  ): TransplantCase {
    val transplantCase = caseRepository.findById(id).orElseThrow { IllegalArgumentException("TRANSPLANT_CASE_NOT_FOUND") }
    requireSameHospital(hospitalId, transplantCase.hospitalId)
    return transplantCase
  }

  // shortcut: max+1 case numbering per hospital/year, move to a DB sequence if concurrent creates collide
  private fun nextCaseNumber(hospitalId: UUID): String {
    val prefix = "TXP-${Year.now().value}-"
    val last = caseRepository.findTopByHospitalIdAndCaseNumberStartingWithOrderByCaseNumberDesc(hospitalId, prefix)
    val next = (last?.caseNumber?.removePrefix(prefix)?.toIntOrNull() ?: 0) + 1
    return prefix + next.toString().padStart(4, '0')
  }

  companion object {
    val ORGAN_TYPES = listOf("KIDNEY", "LIVER", "HEART", "LUNG", "CORNEA", "PANCREAS", "BONE_MARROW", "OTHER")
    val CASE_TYPES = setOf("LIVING_DONOR", "DECEASED_DONOR")
    val CASE_STATUSES = listOf("WORKUP", "APPROVED", "WAITING", "SCHEDULED", "TRANSPLANTED", "FOLLOW_UP", "CANCELLED")
    val WORKUP_STATUSES = setOf("PENDING", "COMPLETED", "NOT_APPLICABLE")
    val PLAN_STATUSES = setOf("ACTIVE", "STOPPED")
    val DEFAULT_WORKUP_STEPS =
      listOf(
        "ID_VERIFICATION" to "ID verification",
        "BLOOD_GROUP" to "Blood group",
        "HLA" to "HLA matching",
        "CROSSMATCH" to "Crossmatch",
        "INFECTION_SCREENING" to "Infection screening",
        "ORGAN_FUNCTION" to "Organ function",
        "CONSENT" to "Consent",
        "NOTTO_LEGAL" to "NOTTO / legal clearance",
      )
  }
}
