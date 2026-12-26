package com.squamed.core.configplus.repository

import com.squamed.core.configplus.domain.ConfigPlusConfigVersion
import com.squamed.core.configplus.domain.ConfigPlusCutoverPlan
import com.squamed.core.configplus.domain.ConfigPlusCutoverTask
import com.squamed.core.configplus.domain.ConfigPlusFormDefinition
import com.squamed.core.configplus.domain.ConfigPlusHelpArticle
import com.squamed.core.configplus.domain.ConfigPlusHypercareTicket
import com.squamed.core.configplus.domain.ConfigPlusMarketplaceExtension
import com.squamed.core.configplus.domain.ConfigPlusPilotSuccessCriterion
import com.squamed.core.configplus.domain.ConfigPlusPrintTemplate
import com.squamed.core.configplus.domain.ConfigPlusReleaseNote
import com.squamed.core.configplus.domain.ConfigPlusRoiMetric
import com.squamed.core.configplus.domain.ConfigPlusRuleDefinition
import com.squamed.core.configplus.domain.ConfigPlusSlaTicket
import com.squamed.core.configplus.domain.ConfigPlusSopMapping
import com.squamed.core.configplus.domain.ConfigPlusSuperUserCertification
import com.squamed.core.configplus.domain.ConfigPlusTrainingAssignment
import com.squamed.core.configplus.domain.ConfigPlusTrainingCourse
import com.squamed.core.configplus.domain.ConfigPlusWorkflowDefinition
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ConfigPlusFormDefinitionRepository : JpaRepository<ConfigPlusFormDefinition, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusFormDefinition>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusFormDefinition?
}

interface ConfigPlusRuleDefinitionRepository : JpaRepository<ConfigPlusRuleDefinition, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusRuleDefinition>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusRuleDefinition?
}

interface ConfigPlusPrintTemplateRepository : JpaRepository<ConfigPlusPrintTemplate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusPrintTemplate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusPrintTemplate?
}

interface ConfigPlusWorkflowDefinitionRepository : JpaRepository<ConfigPlusWorkflowDefinition, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusWorkflowDefinition>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusWorkflowDefinition?
}

interface ConfigPlusConfigVersionRepository : JpaRepository<ConfigPlusConfigVersion, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusConfigVersion>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusConfigVersion?
}

interface ConfigPlusSopMappingRepository : JpaRepository<ConfigPlusSopMapping, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusSopMapping>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusSopMapping?
}

interface ConfigPlusTrainingCourseRepository : JpaRepository<ConfigPlusTrainingCourse, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusTrainingCourse>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusTrainingCourse?
}

interface ConfigPlusTrainingAssignmentRepository : JpaRepository<ConfigPlusTrainingAssignment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusTrainingAssignment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusTrainingAssignment?
}

interface ConfigPlusSuperUserCertificationRepository : JpaRepository<ConfigPlusSuperUserCertification, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusSuperUserCertification>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusSuperUserCertification?
}

interface ConfigPlusCutoverPlanRepository : JpaRepository<ConfigPlusCutoverPlan, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusCutoverPlan>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusCutoverPlan?
}

interface ConfigPlusCutoverTaskRepository : JpaRepository<ConfigPlusCutoverTask, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusCutoverTask>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusCutoverTask?
}

interface ConfigPlusHypercareTicketRepository : JpaRepository<ConfigPlusHypercareTicket, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusHypercareTicket>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusHypercareTicket?
}

interface ConfigPlusReleaseNoteRepository : JpaRepository<ConfigPlusReleaseNote, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusReleaseNote>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusReleaseNote?
}

interface ConfigPlusHelpArticleRepository : JpaRepository<ConfigPlusHelpArticle, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusHelpArticle>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusHelpArticle?
}

interface ConfigPlusSlaTicketRepository : JpaRepository<ConfigPlusSlaTicket, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusSlaTicket>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusSlaTicket?
}

interface ConfigPlusMarketplaceExtensionRepository : JpaRepository<ConfigPlusMarketplaceExtension, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusMarketplaceExtension>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusMarketplaceExtension?
}

interface ConfigPlusRoiMetricRepository : JpaRepository<ConfigPlusRoiMetric, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusRoiMetric>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusRoiMetric?
}

interface ConfigPlusPilotSuccessCriterionRepository : JpaRepository<ConfigPlusPilotSuccessCriterion, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConfigPlusPilotSuccessCriterion>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigPlusPilotSuccessCriterion?
}
