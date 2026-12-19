package com.squamed.core.onboarding.repository

import com.squamed.core.onboarding.domain.OnboardingCutoverItem
import com.squamed.core.onboarding.domain.OnboardingImportJob
import com.squamed.core.onboarding.domain.OnboardingImportRow
import com.squamed.core.onboarding.domain.OnboardingTrainingItem
import com.squamed.core.onboarding.domain.OnboardingWizardState
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface OnboardingImportJobRepository : JpaRepository<OnboardingImportJob, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OnboardingImportJob>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OnboardingImportJob?
}

interface OnboardingImportRowRepository : JpaRepository<OnboardingImportRow, UUID> {
  fun findByJobIdOrderByRowNoAsc(jobId: UUID): List<OnboardingImportRow>
}

interface OnboardingWizardStateRepository : JpaRepository<OnboardingWizardState, UUID> {
  fun findByHospitalId(hospitalId: UUID): OnboardingWizardState?
}

interface OnboardingTrainingItemRepository : JpaRepository<OnboardingTrainingItem, UUID> {
  fun findByHospitalIdOrderByRoleNameAscTitleAsc(hospitalId: UUID): List<OnboardingTrainingItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OnboardingTrainingItem?
}

interface OnboardingCutoverItemRepository : JpaRepository<OnboardingCutoverItem, UUID> {
  fun findByHospitalIdOrderBySortOrderAscPhaseAsc(hospitalId: UUID): List<OnboardingCutoverItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OnboardingCutoverItem?
}
