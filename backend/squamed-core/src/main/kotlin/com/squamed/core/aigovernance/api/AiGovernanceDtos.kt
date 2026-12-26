package com.squamed.core.aigovernance.api

import com.squamed.core.aigovernance.domain.GovBiasCheck
import com.squamed.core.aigovernance.domain.GovConsentPolicy
import com.squamed.core.aigovernance.domain.GovCostCap
import com.squamed.core.aigovernance.domain.GovIncident
import com.squamed.core.aigovernance.domain.GovKillSwitch
import com.squamed.core.aigovernance.domain.GovModel
import com.squamed.core.aigovernance.domain.GovModelEval
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class ModelCreateRequest(
  val hospitalId: UUID? = null,
  val modelCode: String? = null,
  val name: String? = null,
  val provider: String? = null,
  val modelType: String? = null,
  val version: String? = null,
  val status: String? = null,
  val dataRegion: String? = null,
  val riskLevel: String? = null,
  val approvedForClinical: Boolean? = null,
  val approvedBy: UUID? = null,
  val approvedAt: Instant? = null,
  val notes: String? = null,
)

data class ModelStatusRequest(
  val status: String? = null,
  val approvedForClinical: Boolean? = null,
  val approvedBy: UUID? = null,
)

data class EvalCreateRequest(
  val hospitalId: UUID? = null,
  val modelId: UUID? = null,
  val evalType: String? = null,
  val datasetReference: String? = null,
  val score: Double? = null,
  val threshold: Double? = null,
  val status: String? = null,
  val evaluatedAt: Instant? = null,
  val evaluatedBy: UUID? = null,
  val notes: String? = null,
)

data class EvalStatusRequest(
  val status: String? = null,
  val notes: String? = null,
)

data class BiasCheckCreateRequest(
  val hospitalId: UUID? = null,
  val modelId: UUID? = null,
  val attribute: String? = null,
  val groupName: String? = null,
  val sampleSize: Int? = null,
  val metricValue: Double? = null,
  val disparityRatio: Double? = null,
  val status: String? = null,
  val checkedAt: Instant? = null,
  val notes: String? = null,
)

data class BiasCheckStatusRequest(
  val status: String? = null,
  val notes: String? = null,
)

data class IncidentCreateRequest(
  val hospitalId: UUID? = null,
  val modelId: UUID? = null,
  val title: String? = null,
  val incidentType: String? = null,
  val severity: String? = null,
  val description: String? = null,
  val status: String? = null,
  val reportedBy: UUID? = null,
  val reportedAt: Instant? = null,
  val notes: String? = null,
)

data class IncidentStatusRequest(
  val status: String? = null,
  val resolvedAt: Instant? = null,
  val notes: String? = null,
)

data class ConsentPolicyCreateRequest(
  val hospitalId: UUID? = null,
  val policyName: String? = null,
  val purpose: String? = null,
  val consentRequired: Boolean? = null,
  val phiRedactionRequired: Boolean? = null,
  val retentionDays: Int? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class ConsentPolicyStatusRequest(
  val status: String? = null,
  val notes: String? = null,
)

data class KillSwitchCreateRequest(
  val hospitalId: UUID? = null,
  val scope: String? = null,
  val targetCode: String? = null,
  val active: Boolean? = null,
  val reason: String? = null,
  val notes: String? = null,
)

data class KillSwitchStatusRequest(
  val active: Boolean? = null,
  val reason: String? = null,
)

data class CostCapCreateRequest(
  val hospitalId: UUID? = null,
  val periodMonth: String? = null,
  val costCapInr: BigDecimal? = null,
  val spentInr: BigDecimal? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class CostCapStatusRequest(
  val spentInr: BigDecimal? = null,
  val notes: String? = null,
)

data class ModelView(
  val id: UUID?,
  val hospitalId: UUID,
  val modelCode: String,
  val name: String,
  val provider: String,
  val modelType: String,
  val version: String,
  val status: String,
  val dataRegion: String?,
  val riskLevel: String,
  val approvedForClinical: Boolean,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val createdBy: UUID?,
  val updatedBy: UUID?,
  val rowVersion: Long,
) {
  companion object {
    fun from(e: GovModel) =
      ModelView(
        e.id,
        e.hospitalId,
        e.modelCode,
        e.name,
        e.provider,
        e.modelType,
        e.modelVersion,
        e.status,
        e.dataRegion,
        e.riskLevel,
        e.approvedForClinical,
        e.approvedBy,
        e.approvedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
        e.createdBy,
        e.updatedBy,
        e.version,
      )
  }
}

data class EvalView(
  val id: UUID?,
  val hospitalId: UUID,
  val modelId: UUID,
  val evalType: String,
  val datasetReference: String,
  val score: Double,
  val threshold: Double,
  val status: String,
  val evaluatedAt: Instant,
  val evaluatedBy: UUID?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val rowVersion: Long,
) {
  companion object {
    fun from(e: GovModelEval) =
      EvalView(
        e.id,
        e.hospitalId,
        e.modelId,
        e.evalType,
        e.datasetReference,
        e.score,
        e.threshold,
        e.status,
        e.evaluatedAt,
        e.evaluatedBy,
        e.notes,
        e.createdAt,
        e.updatedAt,
        e.version,
      )
  }
}

data class BiasCheckView(
  val id: UUID?,
  val hospitalId: UUID,
  val modelId: UUID,
  val attribute: String,
  val groupName: String,
  val sampleSize: Int,
  val metricValue: Double,
  val disparityRatio: Double,
  val status: String,
  val checkedAt: Instant,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val rowVersion: Long,
) {
  companion object {
    fun from(e: GovBiasCheck) =
      BiasCheckView(
        e.id,
        e.hospitalId,
        e.modelId,
        e.attribute,
        e.groupName,
        e.sampleSize,
        e.metricValue,
        e.disparityRatio,
        e.status,
        e.checkedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
        e.version,
      )
  }
}

data class IncidentView(
  val id: UUID?,
  val hospitalId: UUID,
  val modelId: UUID?,
  val title: String,
  val incidentType: String,
  val severity: String,
  val description: String,
  val status: String,
  val reportedBy: UUID?,
  val reportedAt: Instant,
  val resolvedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val rowVersion: Long,
) {
  companion object {
    fun from(e: GovIncident) =
      IncidentView(
        e.id,
        e.hospitalId,
        e.modelId,
        e.title,
        e.incidentType,
        e.severity,
        e.description,
        e.status,
        e.reportedBy,
        e.reportedAt,
        e.resolvedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
        e.version,
      )
  }
}

data class ConsentPolicyView(
  val id: UUID?,
  val hospitalId: UUID,
  val policyName: String,
  val purpose: String,
  val consentRequired: Boolean,
  val phiRedactionRequired: Boolean,
  val retentionDays: Int,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val rowVersion: Long,
) {
  companion object {
    fun from(e: GovConsentPolicy) =
      ConsentPolicyView(
        e.id,
        e.hospitalId,
        e.policyName,
        e.purpose,
        e.consentRequired,
        e.phiRedactionRequired,
        e.retentionDays,
        e.status,
        e.notes,
        e.createdAt,
        e.updatedAt,
        e.version,
      )
  }
}

data class KillSwitchView(
  val id: UUID?,
  val hospitalId: UUID,
  val scope: String,
  val targetCode: String,
  val active: Boolean,
  val reason: String?,
  val activatedBy: UUID?,
  val activatedAt: Instant?,
  val deactivatedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val rowVersion: Long,
) {
  companion object {
    fun from(e: GovKillSwitch) =
      KillSwitchView(
        e.id,
        e.hospitalId,
        e.scope,
        e.targetCode,
        e.active,
        e.reason,
        e.activatedBy,
        e.activatedAt,
        e.deactivatedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
        e.version,
      )
  }
}

data class CostCapView(
  val id: UUID?,
  val hospitalId: UUID,
  val periodMonth: String,
  val costCapInr: BigDecimal,
  val spentInr: BigDecimal,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val rowVersion: Long,
) {
  companion object {
    fun from(e: GovCostCap) =
      CostCapView(
        e.id,
        e.hospitalId,
        e.periodMonth,
        e.costCapInr,
        e.spentInr,
        e.status,
        e.notes,
        e.createdAt,
        e.updatedAt,
        e.version,
      )
  }
}

data class AiGovernanceSummaryView(
  val activeModels: Long,
  val failedEvaluations: Long,
  val openIncidents: Long,
  val activeKillSwitches: Long,
  val costCapExceeded: Long,
  val activeConsentPolicies: Long,
)
