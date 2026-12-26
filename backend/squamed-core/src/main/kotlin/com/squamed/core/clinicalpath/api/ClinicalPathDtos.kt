package com.squamed.core.clinicalpath.api

import com.squamed.core.clinicalpath.domain.ClinPathCdsOverrideLog
import com.squamed.core.clinicalpath.domain.ClinPathCdsRule
import com.squamed.core.clinicalpath.domain.ClinPathClinicalPathway
import com.squamed.core.clinicalpath.domain.ClinPathHazardLog
import com.squamed.core.clinicalpath.domain.ClinPathNoteTemplate
import com.squamed.core.clinicalpath.domain.ClinPathOrderSetLine
import com.squamed.core.clinicalpath.domain.ClinPathOrderSetTemplate
import com.squamed.core.clinicalpath.domain.ClinPathPathwayStep
import com.squamed.core.clinicalpath.domain.ClinPathPostMarketSurveillance
import com.squamed.core.clinicalpath.domain.ClinPathSafetyCase
import java.time.Instant
import java.util.UUID

data class ClinPathStatusRequest(
  val status: String? = null,
)

data class ClinPathPathwayDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val pathwayCode: String,
  val name: String,
  val specialty: String?,
  val version: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinPathClinicalPathway) =
      ClinPathPathwayDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        pathwayCode = entity.pathwayCode,
        name = entity.name,
        specialty = entity.specialty,
        version = entity.pathwayVersion,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinPathPathwayRequest(
  val pathwayCode: String? = null,
  val name: String? = null,
  val specialty: String? = null,
  val version: String? = null,
)

data class ClinPathStepDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val pathwayId: UUID?,
  val stepOrder: Int,
  val stepName: String,
  val description: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinPathPathwayStep) =
      ClinPathStepDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        pathwayId = entity.pathwayId,
        stepOrder = entity.stepOrder,
        stepName = entity.stepName,
        description = entity.description,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinPathStepRequest(
  val pathwayId: UUID? = null,
  val stepOrder: Int? = null,
  val stepName: String? = null,
  val description: String? = null,
)

data class ClinPathOrderSetDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val specialty: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinPathOrderSetTemplate) =
      ClinPathOrderSetDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        code = entity.code,
        name = entity.name,
        specialty = entity.specialty,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinPathOrderSetRequest(
  val code: String? = null,
  val name: String? = null,
  val specialty: String? = null,
)

data class ClinPathOrderSetLineDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val orderSetTemplateId: UUID?,
  val orderType: String,
  val itemName: String,
  val dose: String?,
  val route: String?,
  val frequency: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinPathOrderSetLine) =
      ClinPathOrderSetLineDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        orderSetTemplateId = entity.orderSetTemplateId,
        orderType = entity.orderType,
        itemName = entity.itemName,
        dose = entity.dose,
        route = entity.route,
        frequency = entity.frequency,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinPathOrderSetLineRequest(
  val orderSetTemplateId: UUID? = null,
  val orderType: String? = null,
  val itemName: String? = null,
  val dose: String? = null,
  val route: String? = null,
  val frequency: String? = null,
)

data class ClinPathCdsRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleCode: String,
  val name: String,
  val triggerType: String?,
  val conditionSummary: String?,
  val actionSummary: String?,
  val severity: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinPathCdsRule) =
      ClinPathCdsRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ruleCode = entity.ruleCode,
        name = entity.name,
        triggerType = entity.triggerType,
        conditionSummary = entity.conditionSummary,
        actionSummary = entity.actionSummary,
        severity = entity.severity,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinPathCdsRuleRequest(
  val ruleCode: String? = null,
  val name: String? = null,
  val triggerType: String? = null,
  val conditionSummary: String? = null,
  val actionSummary: String? = null,
  val severity: String? = null,
)

data class ClinPathCdsOverrideDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val cdsRuleId: UUID?,
  val overrideReason: String?,
  val overriddenBy: UUID?,
  val overriddenAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinPathCdsOverrideLog) =
      ClinPathCdsOverrideDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        cdsRuleId = entity.cdsRuleId,
        overrideReason = entity.overrideReason,
        overriddenBy = entity.overriddenBy,
        overriddenAt = entity.overriddenAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinPathCdsOverrideRequest(
  val patientId: UUID? = null,
  val cdsRuleId: UUID? = null,
  val overrideReason: String? = null,
)

data class ClinPathSafetyCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseCode: String,
  val title: String,
  val hazardSummary: String?,
  val mitigation: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinPathSafetyCase) =
      ClinPathSafetyCaseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseCode = entity.caseCode,
        title = entity.title,
        hazardSummary = entity.hazardSummary,
        mitigation = entity.mitigation,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinPathSafetyCaseRequest(
  val caseCode: String? = null,
  val title: String? = null,
  val hazardSummary: String? = null,
  val mitigation: String? = null,
)

data class ClinPathHazardDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val hazardCode: String,
  val description: String?,
  val severity: String,
  val likelihood: String?,
  val riskScore: Int?,
  val status: String,
  val owner: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinPathHazardLog) =
      ClinPathHazardDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        hazardCode = entity.hazardCode,
        description = entity.description,
        severity = entity.severity,
        likelihood = entity.likelihood,
        riskScore = entity.riskScore,
        status = entity.status,
        owner = entity.owner,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinPathHazardRequest(
  val hazardCode: String? = null,
  val description: String? = null,
  val severity: String? = null,
  val likelihood: String? = null,
  val riskScore: Int? = null,
  val owner: String? = null,
)

data class ClinPathPmsDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val productOrModule: String,
  val period: String,
  val adverseEvents: Int,
  val status: String,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinPathPostMarketSurveillance) =
      ClinPathPmsDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        productOrModule = entity.productOrModule,
        period = entity.period,
        adverseEvents = entity.adverseEvents,
        status = entity.status,
        reviewedBy = entity.reviewedBy,
        reviewedAt = entity.reviewedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinPathPmsRequest(
  val productOrModule: String? = null,
  val period: String? = null,
  val adverseEvents: Int? = null,
)

data class ClinPathNoteTemplateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val templateCode: String,
  val name: String,
  val specialty: String?,
  val languageCode: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ClinPathNoteTemplate) =
      ClinPathNoteTemplateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        templateCode = entity.templateCode,
        name = entity.name,
        specialty = entity.specialty,
        languageCode = entity.languageCode,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ClinPathNoteTemplateRequest(
  val templateCode: String? = null,
  val name: String? = null,
  val specialty: String? = null,
  val languageCode: String? = null,
)
