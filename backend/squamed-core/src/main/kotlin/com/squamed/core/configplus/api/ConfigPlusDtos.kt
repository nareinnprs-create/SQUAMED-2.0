package com.squamed.core.configplus.api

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
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ConfigPlusFormDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val formCode: String,
  val name: String,
  val schemaJson: String?,
  val version: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusFormDefinition) =
      ConfigPlusFormDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        formCode = entity.formCode,
        name = entity.name,
        schemaJson = entity.schemaJson,
        version = entity.version,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusFormRequest(
  val formCode: String? = null,
  val name: String? = null,
  val schemaJson: String? = null,
)

data class ConfigPlusRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleCode: String,
  val name: String,
  val expression: String?,
  val version: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusRuleDefinition) =
      ConfigPlusRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ruleCode = entity.ruleCode,
        name = entity.name,
        expression = entity.expression,
        version = entity.version,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusRuleRequest(
  val ruleCode: String? = null,
  val name: String? = null,
  val expression: String? = null,
)

data class ConfigPlusPrintTemplateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val templateCode: String,
  val name: String,
  val format: String,
  val version: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusPrintTemplate) =
      ConfigPlusPrintTemplateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        templateCode = entity.templateCode,
        name = entity.name,
        format = entity.format,
        version = entity.version,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusPrintTemplateRequest(
  val templateCode: String? = null,
  val name: String? = null,
  val format: String? = null,
)

data class ConfigPlusWorkflowDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val workflowCode: String,
  val name: String,
  val states: String?,
  val version: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusWorkflowDefinition) =
      ConfigPlusWorkflowDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        workflowCode = entity.workflowCode,
        name = entity.name,
        states = entity.states,
        version = entity.version,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusWorkflowRequest(
  val workflowCode: String? = null,
  val name: String? = null,
  val states: String? = null,
)

data class ConfigPlusConfigVersionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val configType: String,
  val configCode: String,
  val version: Int,
  val status: String,
  val publishedBy: UUID?,
  val publishedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusConfigVersion) =
      ConfigPlusConfigVersionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        configType = entity.configType,
        configCode = entity.configCode,
        version = entity.version,
        status = entity.status,
        publishedBy = entity.publishedBy,
        publishedAt = entity.publishedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusConfigVersionRequest(
  val configType: String? = null,
  val configCode: String? = null,
  val version: Int? = null,
)

data class ConfigPlusSopMappingDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val sopCode: String,
  val processName: String,
  val moduleCode: String?,
  val owner: String?,
  val status: String,
  val mappedBy: UUID?,
  val mappedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusSopMapping) =
      ConfigPlusSopMappingDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        sopCode = entity.sopCode,
        processName = entity.processName,
        moduleCode = entity.moduleCode,
        owner = entity.owner,
        status = entity.status,
        mappedBy = entity.mappedBy,
        mappedAt = entity.mappedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusSopMappingRequest(
  val sopCode: String? = null,
  val processName: String? = null,
  val moduleCode: String? = null,
  val owner: String? = null,
)

data class ConfigPlusTrainingCourseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val courseCode: String,
  val title: String,
  val roleCode: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusTrainingCourse) =
      ConfigPlusTrainingCourseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        courseCode = entity.courseCode,
        title = entity.title,
        roleCode = entity.roleCode,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusTrainingCourseRequest(
  val courseCode: String? = null,
  val title: String? = null,
  val roleCode: String? = null,
)

data class ConfigPlusTrainingAssignmentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val courseId: UUID?,
  val staffName: String,
  val status: String,
  val scorePct: Int?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusTrainingAssignment) =
      ConfigPlusTrainingAssignmentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        courseId = entity.courseId,
        staffName = entity.staffName,
        status = entity.status,
        scorePct = entity.scorePct,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusTrainingAssignmentRequest(
  val courseId: UUID? = null,
  val staffName: String? = null,
  val scorePct: Int? = null,
)

data class ConfigPlusSuperUserDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffName: String,
  val roleCode: String,
  val status: String,
  val certifiedBy: UUID?,
  val certifiedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusSuperUserCertification) =
      ConfigPlusSuperUserDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffName = entity.staffName,
        roleCode = entity.roleCode,
        status = entity.status,
        certifiedBy = entity.certifiedBy,
        certifiedAt = entity.certifiedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusSuperUserRequest(
  val staffName: String? = null,
  val roleCode: String? = null,
)

data class ConfigPlusCutoverPlanDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val planName: String,
  val goLiveDate: LocalDate?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusCutoverPlan) =
      ConfigPlusCutoverPlanDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        planName = entity.planName,
        goLiveDate = entity.goLiveDate,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusCutoverPlanRequest(
  val planName: String? = null,
  val goLiveDate: LocalDate? = null,
)

data class ConfigPlusCutoverTaskDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val cutoverPlanId: UUID?,
  val taskName: String,
  val owner: String?,
  val dueDate: LocalDate?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusCutoverTask) =
      ConfigPlusCutoverTaskDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        cutoverPlanId = entity.cutoverPlanId,
        taskName = entity.taskName,
        owner = entity.owner,
        dueDate = entity.dueDate,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusCutoverTaskRequest(
  val cutoverPlanId: UUID? = null,
  val taskName: String? = null,
  val owner: String? = null,
  val dueDate: LocalDate? = null,
)

data class ConfigPlusHypercareDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val title: String,
  val severity: String,
  val status: String,
  val raisedAt: Instant?,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusHypercareTicket) =
      ConfigPlusHypercareDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        title = entity.title,
        severity = entity.severity,
        status = entity.status,
        raisedAt = entity.raisedAt,
        resolvedAt = entity.resolvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusHypercareRequest(
  val title: String? = null,
  val severity: String? = null,
)

data class ConfigPlusReleaseNoteDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val version: String,
  val title: String,
  val body: String?,
  val publishedAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusReleaseNote) =
      ConfigPlusReleaseNoteDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        version = entity.releaseVersion,
        title = entity.title,
        body = entity.body,
        publishedAt = entity.publishedAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusReleaseNoteRequest(
  val version: String? = null,
  val title: String? = null,
  val body: String? = null,
)

data class ConfigPlusHelpArticleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val slug: String,
  val title: String,
  val body: String?,
  val languageCode: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusHelpArticle) =
      ConfigPlusHelpArticleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        slug = entity.slug,
        title = entity.title,
        body = entity.body,
        languageCode = entity.languageCode,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusHelpArticleRequest(
  val slug: String? = null,
  val title: String? = null,
  val body: String? = null,
  val languageCode: String? = null,
)

data class ConfigPlusSlaTicketDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ticketNo: String,
  val subject: String,
  val priority: String,
  val slaHours: Int?,
  val status: String,
  val dueAt: Instant?,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusSlaTicket) =
      ConfigPlusSlaTicketDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ticketNo = entity.ticketNo,
        subject = entity.subject,
        priority = entity.priority,
        slaHours = entity.slaHours,
        status = entity.status,
        dueAt = entity.dueAt,
        resolvedAt = entity.resolvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusSlaTicketRequest(
  val ticketNo: String? = null,
  val subject: String? = null,
  val priority: String? = null,
  val slaHours: Int? = null,
  val dueAt: Instant? = null,
)

data class ConfigPlusExtensionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val extensionCode: String,
  val name: String,
  val category: String?,
  val status: String,
  val installedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusMarketplaceExtension) =
      ConfigPlusExtensionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        extensionCode = entity.extensionCode,
        name = entity.name,
        category = entity.category,
        status = entity.status,
        installedAt = entity.installedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusExtensionRequest(
  val extensionCode: String? = null,
  val name: String? = null,
  val category: String? = null,
)

data class ConfigPlusRoiMetricDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val metricCode: String,
  val baselineValue: BigDecimal?,
  val currentValue: BigDecimal?,
  val period: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusRoiMetric) =
      ConfigPlusRoiMetricDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        metricCode = entity.metricCode,
        baselineValue = entity.baselineValue,
        currentValue = entity.currentValue,
        period = entity.period,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusRoiMetricRequest(
  val metricCode: String? = null,
  val baselineValue: BigDecimal? = null,
  val currentValue: BigDecimal? = null,
  val period: String? = null,
)

data class ConfigPlusPilotCriterionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val criterion: String,
  val targetValue: String?,
  val actualValue: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigPlusPilotSuccessCriterion) =
      ConfigPlusPilotCriterionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        criterion = entity.criterion,
        targetValue = entity.targetValue,
        actualValue = entity.actualValue,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConfigPlusPilotCriterionRequest(
  val criterion: String? = null,
  val targetValue: String? = null,
  val actualValue: String? = null,
)

data class ConfigPlusStatusRequest(
  val status: String? = null,
  val scorePct: Int? = null,
  val actualValue: String? = null,
)
