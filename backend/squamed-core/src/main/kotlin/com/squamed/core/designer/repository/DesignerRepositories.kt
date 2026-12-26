package com.squamed.core.designer.repository

import com.squamed.core.designer.domain.DesignerFormDesign
import com.squamed.core.designer.domain.DesignerFormField
import com.squamed.core.designer.domain.DesignerPreviewRun
import com.squamed.core.designer.domain.DesignerPrintLayout
import com.squamed.core.designer.domain.DesignerPublishHistory
import com.squamed.core.designer.domain.DesignerRollbackHistory
import com.squamed.core.designer.domain.DesignerRuleDesign
import com.squamed.core.designer.domain.DesignerVersion
import com.squamed.core.designer.domain.DesignerWorkflowGraph
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DesignerFormDesignRepository : JpaRepository<DesignerFormDesign, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DesignerFormDesign>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DesignerFormDesign?
}

interface DesignerFormFieldRepository : JpaRepository<DesignerFormField, UUID> {
  fun findByHospitalIdOrderByPositionAscCreatedAtDesc(hospitalId: UUID): List<DesignerFormField>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DesignerFormField?
}

interface DesignerRuleDesignRepository : JpaRepository<DesignerRuleDesign, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DesignerRuleDesign>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DesignerRuleDesign?
}

interface DesignerPrintLayoutRepository : JpaRepository<DesignerPrintLayout, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DesignerPrintLayout>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DesignerPrintLayout?
}

interface DesignerWorkflowGraphRepository : JpaRepository<DesignerWorkflowGraph, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DesignerWorkflowGraph>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DesignerWorkflowGraph?
}

interface DesignerVersionRepository : JpaRepository<DesignerVersion, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DesignerVersion>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DesignerVersion?
}

interface DesignerPreviewRunRepository : JpaRepository<DesignerPreviewRun, UUID> {
  fun findByHospitalIdOrderByRanAtDesc(hospitalId: UUID): List<DesignerPreviewRun>
}

interface DesignerPublishHistoryRepository : JpaRepository<DesignerPublishHistory, UUID> {
  fun findByHospitalIdOrderByPublishedAtDesc(hospitalId: UUID): List<DesignerPublishHistory>
}

interface DesignerRollbackHistoryRepository : JpaRepository<DesignerRollbackHistory, UUID> {
  fun findByHospitalIdOrderByRolledBackAtDesc(hospitalId: UUID): List<DesignerRollbackHistory>
}
