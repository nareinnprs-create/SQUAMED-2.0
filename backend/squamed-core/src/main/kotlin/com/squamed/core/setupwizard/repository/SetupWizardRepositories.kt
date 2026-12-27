package com.squamed.core.setupwizard.repository

import com.squamed.core.setupwizard.domain.SetupWizardChecklistItem
import com.squamed.core.setupwizard.domain.SetupWizardGoLiveReadiness
import com.squamed.core.setupwizard.domain.SetupWizardPrintTask
import com.squamed.core.setupwizard.domain.SetupWizardProject
import com.squamed.core.setupwizard.domain.SetupWizardRoleTask
import com.squamed.core.setupwizard.domain.SetupWizardStep
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SetupWizardProjectRepository : JpaRepository<SetupWizardProject, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SetupWizardProject>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SetupWizardProject?
}

interface SetupWizardStepRepository : JpaRepository<SetupWizardStep, UUID> {
  fun findByHospitalIdOrderByStepOrderAsc(hospitalId: UUID): List<SetupWizardStep>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SetupWizardStep?
}

interface SetupWizardChecklistItemRepository : JpaRepository<SetupWizardChecklistItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SetupWizardChecklistItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SetupWizardChecklistItem?
}

interface SetupWizardRoleTaskRepository : JpaRepository<SetupWizardRoleTask, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SetupWizardRoleTask>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SetupWizardRoleTask?
}

interface SetupWizardPrintTaskRepository : JpaRepository<SetupWizardPrintTask, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SetupWizardPrintTask>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SetupWizardPrintTask?
}

interface SetupWizardGoLiveReadinessRepository : JpaRepository<SetupWizardGoLiveReadiness, UUID> {
  fun findByHospitalIdOrderByAssessedAtDesc(hospitalId: UUID): List<SetupWizardGoLiveReadiness>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SetupWizardGoLiveReadiness?
}
