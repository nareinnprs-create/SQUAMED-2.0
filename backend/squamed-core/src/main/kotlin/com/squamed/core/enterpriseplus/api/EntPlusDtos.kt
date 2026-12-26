package com.squamed.core.enterpriseplus.api

import com.squamed.core.enterpriseplus.domain.EntPlusBenchmarkMetric
import com.squamed.core.enterpriseplus.domain.EntPlusConfigDrift
import com.squamed.core.enterpriseplus.domain.EntPlusFranchiseBilling
import com.squamed.core.enterpriseplus.domain.EntPlusInterBranchTransfer
import com.squamed.core.enterpriseplus.domain.EntPlusMfaPolicy
import com.squamed.core.enterpriseplus.domain.EntPlusPamSession
import com.squamed.core.enterpriseplus.domain.EntPlusReleaseRing
import com.squamed.core.enterpriseplus.domain.EntPlusScimSync
import com.squamed.core.enterpriseplus.domain.EntPlusSharedService
import com.squamed.core.enterpriseplus.domain.EntPlusSsoConfig
import com.squamed.core.enterpriseplus.domain.EntPlusTransferPricingRule
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class EntPlusSharedServiceDto(
  val id: UUID?,
  val groupId: UUID?,
  val hospitalId: UUID?,
  val serviceCode: String,
  val serviceName: String,
  val ownerDepartment: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntPlusSharedService) =
      EntPlusSharedServiceDto(
        e.id,
        e.groupId,
        e.hospitalId,
        e.serviceCode,
        e.serviceName,
        e.ownerDepartment,
        e.status,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class EntPlusSharedServiceRequest(
  val groupId: UUID? = null,
  val hospitalId: UUID? = null,
  val serviceCode: String? = null,
  val serviceName: String? = null,
  val ownerDepartment: String? = null,
  val status: String? = null,
)

data class EntPlusInterBranchTransferDto(
  val id: UUID?,
  val groupId: UUID?,
  val fromHospitalId: UUID,
  val toHospitalId: UUID,
  val itemName: String,
  val quantity: BigDecimal,
  val valueInr: BigDecimal,
  val status: String,
  val requestedAt: Instant,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntPlusInterBranchTransfer) =
      EntPlusInterBranchTransferDto(
        e.id,
        e.groupId,
        e.fromHospitalId,
        e.toHospitalId,
        e.itemName,
        e.quantity,
        e.valueInr,
        e.status,
        e.requestedAt,
        e.completedAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class EntPlusInterBranchTransferRequest(
  val groupId: UUID? = null,
  val fromHospitalId: UUID? = null,
  val toHospitalId: UUID? = null,
  val itemName: String? = null,
  val quantity: BigDecimal? = null,
  val valueInr: BigDecimal? = null,
)

data class EntPlusTransferPricingRuleDto(
  val id: UUID?,
  val groupId: UUID?,
  val serviceCode: String,
  val pricingMethod: String,
  val ratePct: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntPlusTransferPricingRule) =
      EntPlusTransferPricingRuleDto(
        e.id,
        e.groupId,
        e.serviceCode,
        e.pricingMethod,
        e.ratePct,
        e.status,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class EntPlusTransferPricingRequest(
  val groupId: UUID? = null,
  val serviceCode: String? = null,
  val pricingMethod: String? = null,
  val ratePct: BigDecimal? = null,
  val status: String? = null,
)

data class EntPlusSsoConfigDto(
  val id: UUID?,
  val hospitalId: UUID,
  val providerName: String,
  val protocol: String,
  val entityId: String?,
  val metadataUrl: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntPlusSsoConfig) =
      EntPlusSsoConfigDto(
        e.id,
        e.hospitalId,
        e.providerName,
        e.protocol,
        e.entityId,
        e.metadataUrl,
        e.status,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class EntPlusSsoConfigRequest(
  val providerName: String? = null,
  val protocol: String? = null,
  val entityId: String? = null,
  val metadataUrl: String? = null,
  val status: String? = null,
)

data class EntPlusScimSyncDto(
  val id: UUID?,
  val hospitalId: UUID,
  val providerName: String,
  val usersSynced: Int,
  val groupsSynced: Int,
  val status: String,
  val syncedAt: Instant,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntPlusScimSync) =
      EntPlusScimSyncDto(
        e.id,
        e.hospitalId,
        e.providerName,
        e.usersSynced,
        e.groupsSynced,
        e.status,
        e.syncedAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class EntPlusScimSyncRequest(
  val providerName: String? = null,
  val usersSynced: Int? = null,
  val groupsSynced: Int? = null,
  val status: String? = null,
)

data class EntPlusMfaPolicyDto(
  val id: UUID?,
  val hospitalId: UUID,
  val roleCode: String,
  val mfaRequired: Boolean,
  val methods: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntPlusMfaPolicy) =
      EntPlusMfaPolicyDto(
        e.id,
        e.hospitalId,
        e.roleCode,
        e.mfaRequired,
        e.methods,
        e.status,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class EntPlusMfaPolicyRequest(
  val roleCode: String? = null,
  val mfaRequired: Boolean? = null,
  val methods: String? = null,
  val status: String? = null,
)

data class EntPlusPamSessionDto(
  val id: UUID?,
  val hospitalId: UUID,
  val userId: UUID?,
  val resourceName: String,
  val reason: String?,
  val status: String,
  val startedAt: Instant,
  val endedAt: Instant?,
  val approvedBy: UUID?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntPlusPamSession) =
      EntPlusPamSessionDto(
        e.id,
        e.hospitalId,
        e.userId,
        e.resourceName,
        e.reason,
        e.status,
        e.startedAt,
        e.endedAt,
        e.approvedBy,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class EntPlusPamSessionRequest(
  val userId: UUID? = null,
  val resourceName: String? = null,
  val reason: String? = null,
  val approvedBy: UUID? = null,
)

data class EntPlusReleaseRingDto(
  val id: UUID?,
  val groupId: UUID?,
  val ringName: String,
  val version: String,
  val status: String,
  val rolledOutAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntPlusReleaseRing) =
      EntPlusReleaseRingDto(
        e.id,
        e.groupId,
        e.ringName,
        e.releaseVersion,
        e.status,
        e.rolledOutAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class EntPlusReleaseRingRequest(
  val groupId: UUID? = null,
  val ringName: String? = null,
  val version: String? = null,
  val status: String? = null,
)

data class EntPlusConfigDriftDto(
  val id: UUID?,
  val hospitalId: UUID,
  val configKey: String,
  val expectedValue: String?,
  val actualValue: String?,
  val status: String,
  val detectedAt: Instant,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntPlusConfigDrift) =
      EntPlusConfigDriftDto(
        e.id,
        e.hospitalId,
        e.configKey,
        e.expectedValue,
        e.actualValue,
        e.status,
        e.detectedAt,
        e.resolvedAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class EntPlusConfigDriftRequest(
  val configKey: String? = null,
  val expectedValue: String? = null,
  val actualValue: String? = null,
)

data class EntPlusBenchmarkMetricDto(
  val id: UUID?,
  val groupId: UUID?,
  val metricCode: String,
  val hospitalId: UUID?,
  val period: String,
  val value: BigDecimal,
  val percentile: BigDecimal?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntPlusBenchmarkMetric) =
      EntPlusBenchmarkMetricDto(
        e.id,
        e.groupId,
        e.metricCode,
        e.hospitalId,
        e.period,
        e.value,
        e.percentile,
        e.status,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class EntPlusBenchmarkMetricRequest(
  val groupId: UUID? = null,
  val metricCode: String? = null,
  val hospitalId: UUID? = null,
  val period: String? = null,
  val value: BigDecimal? = null,
  val percentile: BigDecimal? = null,
)

data class EntPlusFranchiseBillingDto(
  val id: UUID?,
  val groupId: UUID?,
  val franchiseName: String,
  val hospitalId: UUID?,
  val feePct: BigDecimal,
  val period: String,
  val amountInr: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntPlusFranchiseBilling) =
      EntPlusFranchiseBillingDto(
        e.id,
        e.groupId,
        e.franchiseName,
        e.hospitalId,
        e.feePct,
        e.period,
        e.amountInr,
        e.status,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class EntPlusFranchiseBillingRequest(
  val groupId: UUID? = null,
  val franchiseName: String? = null,
  val hospitalId: UUID? = null,
  val feePct: BigDecimal? = null,
  val period: String? = null,
  val amountInr: BigDecimal? = null,
  val status: String? = null,
)

data class EntPlusStatusRequest(
  val status: String? = null,
)

data class EntPlusSummaryDto(
  val activeSharedServices: Long,
  val openTransfers: Long,
  val activePricingRules: Long,
  val activeSsoConfigs: Long,
  val successfulScimSyncs: Long,
  val activeMfaPolicies: Long,
  val activePamSessions: Long,
  val openReleaseRings: Long,
  val openConfigDrift: Long,
  val publishedBenchmarks: Long,
  val unpaidFranchiseBills: Long,
)
