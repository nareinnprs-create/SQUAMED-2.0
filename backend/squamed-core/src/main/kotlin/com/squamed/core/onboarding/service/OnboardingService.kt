package com.squamed.core.onboarding.service

import com.squamed.core.onboarding.api.CutoverItemCreateDto
import com.squamed.core.onboarding.api.CutoverItemUpdateDto
import com.squamed.core.onboarding.api.CutoverItemView
import com.squamed.core.onboarding.api.ImportJobView
import com.squamed.core.onboarding.api.ReadinessSummary
import com.squamed.core.onboarding.api.TrainingItemCreateDto
import com.squamed.core.onboarding.api.TrainingItemUpdateDto
import com.squamed.core.onboarding.api.TrainingItemView
import com.squamed.core.onboarding.api.WizardStateView
import com.squamed.core.onboarding.api.WizardUpdateRequest
import com.squamed.core.onboarding.domain.OnboardingCutoverItem
import com.squamed.core.onboarding.domain.OnboardingTrainingItem
import com.squamed.core.onboarding.domain.OnboardingWizardState
import com.squamed.core.onboarding.repository.OnboardingCutoverItemRepository
import com.squamed.core.onboarding.repository.OnboardingImportJobRepository
import com.squamed.core.onboarding.repository.OnboardingTrainingItemRepository
import com.squamed.core.onboarding.repository.OnboardingWizardStateRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class OnboardingService(
  private val wizardRepository: OnboardingWizardStateRepository,
  private val trainingRepository: OnboardingTrainingItemRepository,
  private val cutoverRepository: OnboardingCutoverItemRepository,
  private val importJobRepository: OnboardingImportJobRepository,
) {
  private val wizardStatuses = setOf("IN_PROGRESS", "READY", "LIVE")
  private val itemStatuses = setOf("PENDING", "IN_PROGRESS", "COMPLETED")
  private val cutoverStatuses = setOf("PENDING", "IN_PROGRESS", "DONE", "BLOCKED")

  @Transactional(readOnly = true)
  fun wizard(hospitalId: UUID): WizardStateView =
    wizardRepository.findByHospitalId(hospitalId)?.let(WizardStateView::from)
      ?: WizardStateView(
        hospitalId = hospitalId,
        currentStep = "imports",
        completedSteps = emptyList(),
        goLiveDate = null,
        owner = null,
        status = "IN_PROGRESS",
        notes = null,
      )

  @Transactional
  fun updateWizard(
    hospitalId: UUID,
    dto: WizardUpdateRequest,
    actorId: UUID?,
  ): WizardStateView {
    val state =
      wizardRepository.findByHospitalId(hospitalId)
        ?: OnboardingWizardState(hospitalId = hospitalId).also {
          it.createdBy = actorId
        }
    dto.currentStep
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
      ?.let { state.currentStep = it }
    dto.completedSteps?.let { steps ->
      state.completedSteps =
        steps
          .map { it.trim() }
          .filter { it.isNotEmpty() }
          .distinct()
          .joinToString(",")
    }
    dto.goLiveDate?.let { state.goLiveDate = it }
    dto.owner?.let { state.owner = it.trim().ifEmpty { null } }
    dto.notes?.let { state.notes = it }
    dto.status?.let { raw ->
      val status = raw.trim().uppercase()
      if (status !in wizardStatuses) throw IllegalArgumentException("WIZARD_STATUS_INVALID")
      state.status = status
    }
    state.updatedBy = actorId
    return WizardStateView.from(wizardRepository.save(state))
  }

  @Transactional(readOnly = true)
  fun training(hospitalId: UUID): List<TrainingItemView> = trainingRepository.findByHospitalIdOrderByRoleNameAscTitleAsc(hospitalId).map(TrainingItemView::from)

  @Transactional
  fun addTraining(
    hospitalId: UUID,
    dto: TrainingItemCreateDto,
    actorId: UUID?,
  ): TrainingItemView {
    val roleName =
      dto.roleName
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("TRAINING_ROLE_REQUIRED")
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("TRAINING_TITLE_REQUIRED")
    val status = (dto.status ?: "PENDING").trim().uppercase()
    if (status !in itemStatuses) throw IllegalArgumentException("TRAINING_STATUS_INVALID")
    val item =
      OnboardingTrainingItem(
        hospitalId = hospitalId,
        roleName = roleName,
        title = title,
        description = dto.description?.trim()?.ifEmpty { null },
        required = dto.required ?: true,
        status = status,
        completedBy = if (status == "COMPLETED") actorId else null,
        completedAt = if (status == "COMPLETED") Instant.now() else null,
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    return try {
      TrainingItemView.from(trainingRepository.save(item))
    } catch (ex: DataIntegrityViolationException) {
      throw IllegalStateException("TRAINING_ITEM_EXISTS", ex)
    }
  }

  @Transactional
  fun updateTraining(
    hospitalId: UUID,
    id: UUID,
    dto: TrainingItemUpdateDto,
    actorId: UUID?,
  ): TrainingItemView {
    val item =
      trainingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TRAINING_ITEM_NOT_FOUND")
    val status = (dto.status ?: "").trim().uppercase()
    if (status !in itemStatuses) throw IllegalArgumentException("TRAINING_STATUS_INVALID")
    item.status = status
    if (status == "COMPLETED") {
      item.completedBy = actorId
      item.completedAt = Instant.now()
    } else {
      item.completedBy = null
      item.completedAt = null
    }
    item.updatedBy = actorId
    return TrainingItemView.from(trainingRepository.save(item))
  }

  @Transactional(readOnly = true)
  fun cutover(hospitalId: UUID): List<CutoverItemView> = cutoverRepository.findByHospitalIdOrderBySortOrderAscPhaseAsc(hospitalId).map(CutoverItemView::from)

  @Transactional
  fun addCutover(
    hospitalId: UUID,
    dto: CutoverItemCreateDto,
    actorId: UUID?,
  ): CutoverItemView {
    val phase =
      dto.phase
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("CUTOVER_PHASE_REQUIRED")
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CUTOVER_TITLE_REQUIRED")
    val status = (dto.status ?: "PENDING").trim().uppercase()
    if (status !in cutoverStatuses) throw IllegalArgumentException("CUTOVER_STATUS_INVALID")
    val item =
      OnboardingCutoverItem(
        hospitalId = hospitalId,
        phase = phase,
        title = title,
        owner = dto.owner?.trim()?.ifEmpty { null },
        status = status,
        sortOrder = dto.sortOrder ?: 0,
        dueAt = dto.dueAt,
        completedAt = if (status == "DONE") Instant.now() else null,
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    return try {
      CutoverItemView.from(cutoverRepository.save(item))
    } catch (ex: DataIntegrityViolationException) {
      throw IllegalStateException("CUTOVER_ITEM_EXISTS", ex)
    }
  }

  @Transactional
  fun updateCutover(
    hospitalId: UUID,
    id: UUID,
    dto: CutoverItemUpdateDto,
    actorId: UUID?,
  ): CutoverItemView {
    val item =
      cutoverRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CUTOVER_ITEM_NOT_FOUND")
    dto.status?.let { raw ->
      val status = raw.trim().uppercase()
      if (status !in cutoverStatuses) throw IllegalArgumentException("CUTOVER_STATUS_INVALID")
      item.status = status
      item.completedAt = if (status == "DONE") Instant.now() else null
    }
    dto.owner?.let { item.owner = it.trim().ifEmpty { null } }
    dto.dueAt?.let { item.dueAt = it }
    dto.notes?.let { item.notes = it.trim().ifEmpty { null } }
    item.updatedBy = actorId
    return CutoverItemView.from(cutoverRepository.save(item))
  }

  @Transactional(readOnly = true)
  fun readiness(hospitalId: UUID): ReadinessSummary {
    val wizard = wizard(hospitalId)
    val training = trainingRepository.findByHospitalIdOrderByRoleNameAscTitleAsc(hospitalId)
    val cutover = cutoverRepository.findByHospitalIdOrderBySortOrderAscPhaseAsc(hospitalId)
    val jobs = importJobRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map(ImportJobView::from)
    val trainingDone = training.count { it.status == "COMPLETED" }
    val requiredOpen = training.count { it.required && it.status != "COMPLETED" }
    val cutoverDone = cutover.count { it.status == "DONE" }
    val blocked = cutover.count { it.status == "BLOCKED" }
    return ReadinessSummary(
      hospitalId = hospitalId,
      wizard = wizard,
      trainingTotal = training.size,
      trainingDone = trainingDone,
      requiredTrainingOpen = requiredOpen,
      cutoverTotal = cutover.size,
      cutoverDone = cutoverDone,
      blockedCutover = blocked,
      importJobs = jobs,
      readyForGoLive = requiredOpen == 0 && blocked == 0 && cutover.isNotEmpty() && cutoverDone == cutover.size,
    )
  }
}
