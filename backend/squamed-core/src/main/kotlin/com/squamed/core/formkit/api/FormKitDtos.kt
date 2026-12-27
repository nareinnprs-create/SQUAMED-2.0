package com.squamed.core.formkit.api

import com.squamed.core.formkit.domain.FormKitDraft
import com.squamed.core.formkit.domain.FormKitPickerRegistry
import com.squamed.core.formkit.domain.FormKitUnsavedGuardLog
import com.squamed.core.formkit.domain.FormKitValidationRule
import com.squamed.core.formkit.domain.FormKitWizardDefinition
import com.squamed.core.formkit.domain.FormKitWizardRun
import java.time.Instant
import java.util.UUID

data class FormKitDraftDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val formCode: String,
  val entityRef: String?,
  val payloadJson: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FormKitDraft) =
      FormKitDraftDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        formCode = entity.formCode,
        entityRef = entity.entityRef,
        payloadJson = entity.payloadJson,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FormKitDraftRequest(
  val userId: UUID? = null,
  val formCode: String? = null,
  val entityRef: String? = null,
  val payloadJson: String? = null,
  val status: String? = null,
)

data class FormKitDraftStatusRequest(
  val status: String? = null,
  val payloadJson: String? = null,
)

data class FormKitValidationRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val formCode: String,
  val fieldKey: String,
  val ruleType: String,
  val ruleValue: String?,
  val message: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FormKitValidationRule) =
      FormKitValidationRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        formCode = entity.formCode,
        fieldKey = entity.fieldKey,
        ruleType = entity.ruleType,
        ruleValue = entity.ruleValue,
        message = entity.message,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FormKitValidationRuleRequest(
  val formCode: String? = null,
  val fieldKey: String? = null,
  val ruleType: String? = null,
  val ruleValue: String? = null,
  val message: String? = null,
  val status: String? = null,
)

data class FormKitValidationRuleStatusRequest(
  val status: String? = null,
)

data class FormKitWizardDefinitionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val wizardCode: String,
  val name: String,
  val stepsJson: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FormKitWizardDefinition) =
      FormKitWizardDefinitionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        wizardCode = entity.wizardCode,
        name = entity.name,
        stepsJson = entity.stepsJson,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FormKitWizardDefinitionRequest(
  val wizardCode: String? = null,
  val name: String? = null,
  val stepsJson: String? = null,
  val status: String? = null,
)

data class FormKitWizardDefinitionStatusRequest(
  val status: String? = null,
)

data class FormKitWizardRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val wizardCode: String,
  val userId: UUID?,
  val entityRef: String?,
  val currentStep: Int,
  val status: String,
  val payloadJson: String?,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FormKitWizardRun) =
      FormKitWizardRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        wizardCode = entity.wizardCode,
        userId = entity.userId,
        entityRef = entity.entityRef,
        currentStep = entity.currentStep,
        status = entity.status,
        payloadJson = entity.payloadJson,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FormKitWizardRunRequest(
  val wizardCode: String? = null,
  val userId: UUID? = null,
  val entityRef: String? = null,
  val currentStep: Int? = null,
  val status: String? = null,
  val payloadJson: String? = null,
)

data class FormKitWizardRunStatusRequest(
  val status: String? = null,
  val currentStep: Int? = null,
  val payloadJson: String? = null,
)

data class FormKitPickerRegistryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val pickerCode: String,
  val label: String,
  val sourceUrl: String?,
  val searchFields: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FormKitPickerRegistry) =
      FormKitPickerRegistryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        pickerCode = entity.pickerCode,
        label = entity.label,
        sourceUrl = entity.sourceUrl,
        searchFields = entity.searchFields,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FormKitPickerRegistryRequest(
  val pickerCode: String? = null,
  val label: String? = null,
  val sourceUrl: String? = null,
  val searchFields: String? = null,
  val status: String? = null,
)

data class FormKitPickerRegistryStatusRequest(
  val status: String? = null,
)

data class FormKitUnsavedGuardDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val formCode: String,
  val action: String,
  val occurredAt: Instant?,
  val status: String,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: FormKitUnsavedGuardLog) =
      FormKitUnsavedGuardDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        formCode = entity.formCode,
        action = entity.action,
        occurredAt = entity.occurredAt,
        status = entity.status,
        createdAt = entity.createdAt,
      )
  }
}

data class FormKitUnsavedGuardRequest(
  val userId: UUID? = null,
  val formCode: String? = null,
  val action: String? = null,
  val occurredAt: Instant? = null,
)
