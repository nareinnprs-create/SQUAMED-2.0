package com.squamed.core.formkit.repository

import com.squamed.core.formkit.domain.FormKitDraft
import com.squamed.core.formkit.domain.FormKitPickerRegistry
import com.squamed.core.formkit.domain.FormKitUnsavedGuardLog
import com.squamed.core.formkit.domain.FormKitValidationRule
import com.squamed.core.formkit.domain.FormKitWizardDefinition
import com.squamed.core.formkit.domain.FormKitWizardRun
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface FormKitDraftRepository : JpaRepository<FormKitDraft, UUID> {
  fun findByHospitalIdOrderByUpdatedAtDesc(hospitalId: UUID): List<FormKitDraft>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FormKitDraft?
}

interface FormKitValidationRuleRepository : JpaRepository<FormKitValidationRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FormKitValidationRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FormKitValidationRule?
}

interface FormKitWizardDefinitionRepository : JpaRepository<FormKitWizardDefinition, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FormKitWizardDefinition>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FormKitWizardDefinition?
}

interface FormKitWizardRunRepository : JpaRepository<FormKitWizardRun, UUID> {
  fun findByHospitalIdOrderByStartedAtDesc(hospitalId: UUID): List<FormKitWizardRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FormKitWizardRun?
}

interface FormKitPickerRegistryRepository : JpaRepository<FormKitPickerRegistry, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FormKitPickerRegistry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FormKitPickerRegistry?
}

interface FormKitUnsavedGuardLogRepository : JpaRepository<FormKitUnsavedGuardLog, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<FormKitUnsavedGuardLog>
}
