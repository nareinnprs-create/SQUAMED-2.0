package com.squamed.core.formkit.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.formkit.api.FormKitDraftDto
import com.squamed.core.formkit.api.FormKitDraftRequest
import com.squamed.core.formkit.api.FormKitDraftStatusRequest
import com.squamed.core.formkit.api.FormKitPickerRegistryDto
import com.squamed.core.formkit.api.FormKitPickerRegistryRequest
import com.squamed.core.formkit.api.FormKitPickerRegistryStatusRequest
import com.squamed.core.formkit.api.FormKitUnsavedGuardDto
import com.squamed.core.formkit.api.FormKitUnsavedGuardRequest
import com.squamed.core.formkit.api.FormKitValidationRuleDto
import com.squamed.core.formkit.api.FormKitValidationRuleRequest
import com.squamed.core.formkit.api.FormKitValidationRuleStatusRequest
import com.squamed.core.formkit.api.FormKitWizardDefinitionDto
import com.squamed.core.formkit.api.FormKitWizardDefinitionRequest
import com.squamed.core.formkit.api.FormKitWizardDefinitionStatusRequest
import com.squamed.core.formkit.api.FormKitWizardRunDto
import com.squamed.core.formkit.api.FormKitWizardRunRequest
import com.squamed.core.formkit.api.FormKitWizardRunStatusRequest
import com.squamed.core.formkit.domain.FormKitDraft
import com.squamed.core.formkit.domain.FormKitPickerRegistry
import com.squamed.core.formkit.domain.FormKitUnsavedGuardLog
import com.squamed.core.formkit.domain.FormKitValidationRule
import com.squamed.core.formkit.domain.FormKitWizardDefinition
import com.squamed.core.formkit.domain.FormKitWizardRun
import com.squamed.core.formkit.repository.FormKitDraftRepository
import com.squamed.core.formkit.repository.FormKitPickerRegistryRepository
import com.squamed.core.formkit.repository.FormKitUnsavedGuardLogRepository
import com.squamed.core.formkit.repository.FormKitValidationRuleRepository
import com.squamed.core.formkit.repository.FormKitWizardDefinitionRepository
import com.squamed.core.formkit.repository.FormKitWizardRunRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class FormKitService(
  private val draftRepository: FormKitDraftRepository,
  private val ruleRepository: FormKitValidationRuleRepository,
  private val wizardDefinitionRepository: FormKitWizardDefinitionRepository,
  private val wizardRunRepository: FormKitWizardRunRepository,
  private val pickerRegistryRepository: FormKitPickerRegistryRepository,
  private val unsavedGuardLogRepository: FormKitUnsavedGuardLogRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val DRAFT_STATUSES = setOf("DRAFT", "SUBMITTED", "ABANDONED")
    val RULE_TYPES = setOf("REQUIRED", "REGEX", "MIN", "MAX", "DATE_RANGE")
    val ACTIVE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val RUN_STATUSES = setOf("IN_PROGRESS", "COMPLETED", "ABANDONED")
  }

  // --- Drafts --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun drafts(
    hospitalId: UUID,
    formCode: String?,
    status: String?,
    userId: UUID?,
  ): List<FormKitDraftDto> {
    val code = formCode?.trim()?.ifEmpty { null }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DRAFT_STATUSES) { "FORMKIT_DRAFT_STATUS_INVALID" }
    return draftRepository
      .findByHospitalIdOrderByUpdatedAtDesc(hospitalId)
      .filter { code == null || it.formCode == code }
      .filter { st == null || it.status == st }
      .filter { userId == null || it.userId == userId }
      .map { FormKitDraftDto.from(it) }
  }

  @Transactional
  fun createDraft(
    hospitalId: UUID,
    req: FormKitDraftRequest,
  ): FormKitDraftDto {
    val formCode = req.formCode?.trim().orEmpty()
    require(formCode.isNotEmpty() && formCode.length <= 80) { "FORMKIT_DRAFT_FORM_CODE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DRAFT"
    require(status in DRAFT_STATUSES) { "FORMKIT_DRAFT_STATUS_INVALID" }
    val saved =
      draftRepository.save(
        FormKitDraft(
          hospitalId = hospitalId,
          userId = req.userId,
          formCode = formCode,
          entityRef =
            req.entityRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          payloadJson = req.payloadJson,
          status = status,
        ),
      )
    if (status == "SUBMITTED") publishDraftSubmitted(saved)
    return FormKitDraftDto.from(saved)
  }

  @Transactional
  fun updateDraftStatus(
    id: UUID,
    hospitalId: UUID,
    req: FormKitDraftStatusRequest,
  ): FormKitDraftDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DRAFT_STATUSES) { "FORMKIT_DRAFT_STATUS_INVALID" }
    val draft =
      draftRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FORMKIT_DRAFT_NOT_FOUND")
    req.payloadJson?.let { draft.payloadJson = it }
    val wasSubmitted = draft.status == "SUBMITTED"
    draft.status = status
    val saved = draftRepository.save(draft)
    if (status == "SUBMITTED" && !wasSubmitted) publishDraftSubmitted(saved)
    return FormKitDraftDto.from(saved)
  }

  private fun publishDraftSubmitted(draft: FormKitDraft) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "formkit.draft_submitted",
        occurredAt = Instant.now(),
        source = "formkit",
        entityType = "form_draft",
        entityId = draft.id,
        hospitalId = draft.hospitalId,
        payload =
          mapOf(
            "draftId" to draft.id,
            "formCode" to draft.formCode,
            "entityRef" to draft.entityRef,
            "userId" to draft.userId,
            "status" to draft.status,
            "location" to "FORM_KIT",
          ),
      ),
    )
  }

  // --- Validation rules ----------------------------------------------------
  @Transactional(readOnly = true)
  fun validationRules(
    hospitalId: UUID,
    formCode: String?,
    fieldKey: String?,
    status: String?,
  ): List<FormKitValidationRuleDto> {
    val code = formCode?.trim()?.ifEmpty { null }
    val field = fieldKey?.trim()?.ifEmpty { null }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ACTIVE_STATUSES) { "FORMKIT_RULE_STATUS_INVALID" }
    return ruleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { code == null || it.formCode == code }
      .filter { field == null || it.fieldKey == field }
      .filter { st == null || it.status == st }
      .map { FormKitValidationRuleDto.from(it) }
  }

  @Transactional
  fun createValidationRule(
    hospitalId: UUID,
    req: FormKitValidationRuleRequest,
  ): FormKitValidationRuleDto {
    val formCode = req.formCode?.trim().orEmpty()
    require(formCode.isNotEmpty() && formCode.length <= 80) { "FORMKIT_RULE_FORM_CODE_INVALID" }
    val fieldKey = req.fieldKey?.trim().orEmpty()
    require(fieldKey.isNotEmpty() && fieldKey.length <= 120) { "FORMKIT_RULE_FIELD_KEY_INVALID" }
    val ruleType =
      req.ruleType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(ruleType in RULE_TYPES) { "FORMKIT_RULE_TYPE_INVALID" }
    val ruleValue = req.ruleValue?.trim()?.ifEmpty { null }
    if (ruleType == "REQUIRED") {
      // REQUIRED needs no comparison value.
    } else {
      require(ruleValue != null) { "FORMKIT_RULE_VALUE_REQUIRED" }
    }
    if (ruleType == "REGEX" && ruleValue != null) {
      require(runCatching { Regex(ruleValue) }.isSuccess) { "FORMKIT_RULE_REGEX_INVALID" }
    }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in ACTIVE_STATUSES) { "FORMKIT_RULE_STATUS_INVALID" }
    val saved =
      ruleRepository.save(
        FormKitValidationRule(
          hospitalId = hospitalId,
          formCode = formCode,
          fieldKey = fieldKey,
          ruleType = ruleType,
          ruleValue = ruleValue,
          message =
            req.message
              ?.trim()
              ?.take(300)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return FormKitValidationRuleDto.from(saved)
  }

  @Transactional
  fun updateValidationRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: FormKitValidationRuleStatusRequest,
  ): FormKitValidationRuleDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ACTIVE_STATUSES) { "FORMKIT_RULE_STATUS_INVALID" }
    val rule =
      ruleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FORMKIT_RULE_NOT_FOUND")
    rule.status = status
    return FormKitValidationRuleDto.from(ruleRepository.save(rule))
  }

  // --- Wizard definitions --------------------------------------------------
  @Transactional(readOnly = true)
  fun wizards(
    hospitalId: UUID,
    status: String?,
  ): List<FormKitWizardDefinitionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ACTIVE_STATUSES) { "FORMKIT_WIZARD_STATUS_INVALID" }
    return wizardDefinitionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FormKitWizardDefinitionDto.from(it) }
  }

  @Transactional
  fun createWizard(
    hospitalId: UUID,
    req: FormKitWizardDefinitionRequest,
  ): FormKitWizardDefinitionDto {
    val wizardCode = req.wizardCode?.trim().orEmpty()
    require(wizardCode.isNotEmpty() && wizardCode.length <= 80) { "FORMKIT_WIZARD_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "FORMKIT_WIZARD_NAME_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in ACTIVE_STATUSES) { "FORMKIT_WIZARD_STATUS_INVALID" }
    val saved =
      wizardDefinitionRepository.save(
        FormKitWizardDefinition(
          hospitalId = hospitalId,
          wizardCode = wizardCode,
          name = name,
          stepsJson = req.stepsJson,
          status = status,
        ),
      )
    return FormKitWizardDefinitionDto.from(saved)
  }

  @Transactional
  fun updateWizardStatus(
    id: UUID,
    hospitalId: UUID,
    req: FormKitWizardDefinitionStatusRequest,
  ): FormKitWizardDefinitionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ACTIVE_STATUSES) { "FORMKIT_WIZARD_STATUS_INVALID" }
    val wizard =
      wizardDefinitionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FORMKIT_WIZARD_NOT_FOUND")
    wizard.status = status
    return FormKitWizardDefinitionDto.from(wizardDefinitionRepository.save(wizard))
  }

  // --- Wizard runs ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun wizardRuns(
    hospitalId: UUID,
    wizardCode: String?,
    status: String?,
  ): List<FormKitWizardRunDto> {
    val code = wizardCode?.trim()?.ifEmpty { null }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RUN_STATUSES) { "FORMKIT_WIZARD_RUN_STATUS_INVALID" }
    return wizardRunRepository
      .findByHospitalIdOrderByStartedAtDesc(hospitalId)
      .filter { code == null || it.wizardCode == code }
      .filter { st == null || it.status == st }
      .map { FormKitWizardRunDto.from(it) }
  }

  @Transactional
  fun createWizardRun(
    hospitalId: UUID,
    req: FormKitWizardRunRequest,
  ): FormKitWizardRunDto {
    val wizardCode = req.wizardCode?.trim().orEmpty()
    require(wizardCode.isNotEmpty() && wizardCode.length <= 80) { "FORMKIT_WIZARD_RUN_CODE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "IN_PROGRESS"
    require(status in RUN_STATUSES) { "FORMKIT_WIZARD_RUN_STATUS_INVALID" }
    val step = req.currentStep ?: 1
    require(step >= 1) { "FORMKIT_WIZARD_RUN_STEP_INVALID" }
    val now = Instant.now()
    val saved =
      wizardRunRepository.save(
        FormKitWizardRun(
          hospitalId = hospitalId,
          wizardCode = wizardCode,
          userId = req.userId,
          entityRef =
            req.entityRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          currentStep = step,
          status = status,
          payloadJson = req.payloadJson,
          startedAt = now,
          completedAt = if (status == "COMPLETED") now else null,
        ),
      )
    if (status == "COMPLETED") publishWizardCompleted(saved)
    return FormKitWizardRunDto.from(saved)
  }

  @Transactional
  fun updateWizardRunStatus(
    id: UUID,
    hospitalId: UUID,
    req: FormKitWizardRunStatusRequest,
  ): FormKitWizardRunDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RUN_STATUSES) { "FORMKIT_WIZARD_RUN_STATUS_INVALID" }
    val run =
      wizardRunRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FORMKIT_WIZARD_RUN_NOT_FOUND")
    req.currentStep?.let {
      require(it >= 1) { "FORMKIT_WIZARD_RUN_STEP_INVALID" }
      run.currentStep = it
    }
    req.payloadJson?.let { run.payloadJson = it }
    val wasCompleted = run.status == "COMPLETED"
    run.status = status
    if (status == "COMPLETED") {
      if (run.completedAt == null) run.completedAt = Instant.now()
    } else {
      run.completedAt = null
    }
    val saved = wizardRunRepository.save(run)
    if (status == "COMPLETED" && !wasCompleted) publishWizardCompleted(saved)
    return FormKitWizardRunDto.from(saved)
  }

  private fun publishWizardCompleted(run: FormKitWizardRun) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "formkit.wizard_completed",
        occurredAt = Instant.now(),
        source = "formkit",
        entityType = "wizard_run",
        entityId = run.id,
        hospitalId = run.hospitalId,
        payload =
          mapOf(
            "wizardRunId" to run.id,
            "wizardCode" to run.wizardCode,
            "entityRef" to run.entityRef,
            "userId" to run.userId,
            "currentStep" to run.currentStep,
            "status" to run.status,
            "location" to "FORM_KIT",
          ),
      ),
    )
  }

  // --- Picker registry -----------------------------------------------------
  @Transactional(readOnly = true)
  fun pickers(
    hospitalId: UUID,
    status: String?,
  ): List<FormKitPickerRegistryDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ACTIVE_STATUSES) { "FORMKIT_PICKER_STATUS_INVALID" }
    return pickerRegistryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FormKitPickerRegistryDto.from(it) }
  }

  @Transactional
  fun createPicker(
    hospitalId: UUID,
    req: FormKitPickerRegistryRequest,
  ): FormKitPickerRegistryDto {
    val pickerCode = req.pickerCode?.trim().orEmpty()
    require(pickerCode.isNotEmpty() && pickerCode.length <= 80) { "FORMKIT_PICKER_CODE_INVALID" }
    val label = req.label?.trim().orEmpty()
    require(label.isNotEmpty() && label.length <= 160) { "FORMKIT_PICKER_LABEL_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in ACTIVE_STATUSES) { "FORMKIT_PICKER_STATUS_INVALID" }
    val saved =
      pickerRegistryRepository.save(
        FormKitPickerRegistry(
          hospitalId = hospitalId,
          pickerCode = pickerCode,
          label = label,
          sourceUrl =
            req.sourceUrl
              ?.trim()
              ?.take(240)
              ?.ifEmpty { null },
          searchFields =
            req.searchFields
              ?.trim()
              ?.take(300)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return FormKitPickerRegistryDto.from(saved)
  }

  @Transactional
  fun updatePickerStatus(
    id: UUID,
    hospitalId: UUID,
    req: FormKitPickerRegistryStatusRequest,
  ): FormKitPickerRegistryDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ACTIVE_STATUSES) { "FORMKIT_PICKER_STATUS_INVALID" }
    val picker =
      pickerRegistryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("FORMKIT_PICKER_NOT_FOUND")
    picker.status = status
    return FormKitPickerRegistryDto.from(pickerRegistryRepository.save(picker))
  }

  // --- Unsaved guard log ---------------------------------------------------
  @Transactional(readOnly = true)
  fun unsavedGuardLogs(
    hospitalId: UUID,
    formCode: String?,
  ): List<FormKitUnsavedGuardDto> {
    val code = formCode?.trim()?.ifEmpty { null }
    return unsavedGuardLogRepository
      .findByHospitalIdOrderByOccurredAtDesc(hospitalId)
      .filter { code == null || it.formCode == code }
      .map { FormKitUnsavedGuardDto.from(it) }
  }

  @Transactional
  fun createUnsavedGuardLog(
    hospitalId: UUID,
    req: FormKitUnsavedGuardRequest,
  ): FormKitUnsavedGuardDto {
    val formCode = req.formCode?.trim().orEmpty()
    require(formCode.isNotEmpty() && formCode.length <= 80) { "FORMKIT_GUARD_FORM_CODE_INVALID" }
    val action = req.action?.trim().orEmpty()
    require(action.isNotEmpty() && action.length <= 80) { "FORMKIT_GUARD_ACTION_INVALID" }
    val saved =
      unsavedGuardLogRepository.save(
        FormKitUnsavedGuardLog(
          hospitalId = hospitalId,
          userId = req.userId,
          formCode = formCode,
          action = action,
          occurredAt = req.occurredAt ?: Instant.now(),
          status = "LOGGED",
        ),
      )
    return FormKitUnsavedGuardDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val drafts = draftRepository.findByHospitalIdOrderByUpdatedAtDesc(hospitalId)
    val rules = ruleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val wizards = wizardDefinitionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val runs = wizardRunRepository.findByHospitalIdOrderByStartedAtDesc(hospitalId)
    val pickers = pickerRegistryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val guards = unsavedGuardLogRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    return mapOf(
      "activeDrafts" to drafts.count { it.status == "DRAFT" },
      "submittedDrafts" to drafts.count { it.status == "SUBMITTED" },
      "activeRules" to rules.count { it.status == "ACTIVE" },
      "activeWizards" to wizards.count { it.status == "ACTIVE" },
      "inProgressRuns" to runs.count { it.status == "IN_PROGRESS" },
      "completedRuns" to runs.count { it.status == "COMPLETED" },
      "activePickers" to pickers.count { it.status == "ACTIVE" },
      "unsavedGuardEvents" to guards.size,
    )
  }
}
