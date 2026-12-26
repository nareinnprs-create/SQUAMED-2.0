package com.squamed.core.entops.api

import com.squamed.core.entops.domain.EntOpsBenchmarkMetric
import com.squamed.core.entops.domain.EntOpsBreakGlassAccess
import com.squamed.core.entops.domain.EntOpsConfigDrift
import com.squamed.core.entops.domain.EntOpsFranchiseInvoice
import com.squamed.core.entops.domain.EntOpsMfaEnrollment
import com.squamed.core.entops.domain.EntOpsPamSession
import com.squamed.core.entops.domain.EntOpsReleaseRing
import com.squamed.core.entops.domain.EntOpsScimSyncLog
import com.squamed.core.entops.domain.EntOpsSharedService
import com.squamed.core.entops.domain.EntOpsSsoProvider
import com.squamed.core.entops.domain.EntOpsTransferOrder
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class EntOpsSsoProviderDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val providerName: String,
  val protocol: String,
  val metadataUrl: String?,
  val clientId: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntOpsSsoProvider) =
      EntOpsSsoProviderDto(e.id, e.hospitalId, e.providerName, e.protocol, e.metadataUrl, e.clientId, e.status, e.createdAt, e.updatedAt)
  }
}

data class EntOpsSsoProviderRequest(
  val providerName: String? = null,
  val protocol: String? = null,
  val metadataUrl: String? = null,
  val clientId: String? = null,
  val status: String? = null,
)

data class EntOpsScimSyncDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val providerName: String,
  val usersSynced: Int,
  val groupsSynced: Int,
  val status: String,
  val syncedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntOpsScimSyncLog) =
      EntOpsScimSyncDto(e.id, e.hospitalId, e.providerName, e.usersSynced, e.groupsSynced, e.status, e.syncedAt, e.createdAt, e.updatedAt)
  }
}

data class EntOpsScimSyncRequest(
  val providerName: String? = null,
  val usersSynced: Int? = null,
  val groupsSynced: Int? = null,
  val status: String? = null,
  val syncedAt: Instant? = null,
)

data class EntOpsMfaEnrollmentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val method: String,
  val status: String,
  val enrolledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntOpsMfaEnrollment) = EntOpsMfaEnrollmentDto(e.id, e.hospitalId, e.userId, e.method, e.status, e.enrolledAt, e.createdAt, e.updatedAt)
  }
}

data class EntOpsMfaEnrollmentRequest(
  val userId: UUID? = null,
  val method: String? = null,
  val status: String? = null,
)

data class EntOpsPamSessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val resourceName: String,
  val reason: String?,
  val approvedBy: UUID?,
  val status: String,
  val startedAt: Instant?,
  val endedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntOpsPamSession) =
      EntOpsPamSessionDto(e.id, e.hospitalId, e.userId, e.resourceName, e.reason, e.approvedBy, e.status, e.startedAt, e.endedAt, e.createdAt, e.updatedAt)
  }
}

data class EntOpsPamSessionRequest(
  val userId: UUID? = null,
  val resourceName: String? = null,
  val reason: String? = null,
  val approvedBy: UUID? = null,
  val status: String? = null,
)

data class EntOpsBreakGlassDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val patientId: UUID?,
  val reason: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val expiresAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntOpsBreakGlassAccess) =
      EntOpsBreakGlassDto(e.id, e.hospitalId, e.userId, e.patientId, e.reason, e.status, e.approvedBy, e.approvedAt, e.expiresAt, e.createdAt, e.updatedAt)
  }
}

data class EntOpsBreakGlassRequest(
  val userId: UUID? = null,
  val patientId: UUID? = null,
  val reason: String? = null,
)

data class EntOpsSharedServiceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val serviceCode: String,
  val serviceName: String,
  val ownerDepartment: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntOpsSharedService) =
      EntOpsSharedServiceDto(e.id, e.hospitalId, e.serviceCode, e.serviceName, e.ownerDepartment, e.status, e.createdAt, e.updatedAt)
  }
}

data class EntOpsSharedServiceRequest(
  val serviceCode: String? = null,
  val serviceName: String? = null,
  val ownerDepartment: String? = null,
  val status: String? = null,
)

data class EntOpsTransferOrderDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val fromHospital: String?,
  val toHospital: String?,
  val itemName: String,
  val quantity: BigDecimal,
  val status: String,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntOpsTransferOrder) =
      EntOpsTransferOrderDto(e.id, e.hospitalId, e.fromHospital, e.toHospital, e.itemName, e.quantity, e.status, e.completedAt, e.createdAt, e.updatedAt)
  }
}

data class EntOpsTransferOrderRequest(
  val fromHospital: String? = null,
  val toHospital: String? = null,
  val itemName: String? = null,
  val quantity: BigDecimal? = null,
  val status: String? = null,
)

data class EntOpsFranchiseInvoiceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val franchiseName: String,
  val period: String,
  val feePct: BigDecimal,
  val amountInr: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntOpsFranchiseInvoice) =
      EntOpsFranchiseInvoiceDto(e.id, e.hospitalId, e.franchiseName, e.period, e.feePct, e.amountInr, e.status, e.createdAt, e.updatedAt)
  }
}

data class EntOpsFranchiseInvoiceRequest(
  val franchiseName: String? = null,
  val period: String? = null,
  val feePct: BigDecimal? = null,
  val amountInr: BigDecimal? = null,
  val status: String? = null,
)

data class EntOpsBenchmarkDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val metricCode: String,
  val period: String,
  val value: BigDecimal,
  val percentile: BigDecimal?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntOpsBenchmarkMetric) =
      EntOpsBenchmarkDto(e.id, e.hospitalId, e.metricCode, e.period, e.value, e.percentile, e.status, e.createdAt, e.updatedAt)
  }
}

data class EntOpsBenchmarkRequest(
  val metricCode: String? = null,
  val period: String? = null,
  val value: BigDecimal? = null,
  val percentile: BigDecimal? = null,
)

data class EntOpsReleaseRingDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ringName: String,
  val releaseVersion: String,
  val status: String,
  val rolledOutAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntOpsReleaseRing) = EntOpsReleaseRingDto(e.id, e.hospitalId, e.ringName, e.releaseVersion, e.status, e.rolledOutAt, e.createdAt, e.updatedAt)
  }
}

data class EntOpsReleaseRingRequest(
  val ringName: String? = null,
  val releaseVersion: String? = null,
  val status: String? = null,
)

data class EntOpsConfigDriftDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val configKey: String,
  val expectedValue: String?,
  val actualValue: String?,
  val status: String,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: EntOpsConfigDrift) =
      EntOpsConfigDriftDto(e.id, e.hospitalId, e.configKey, e.expectedValue, e.actualValue, e.status, e.resolvedAt, e.createdAt, e.updatedAt)
  }
}

data class EntOpsConfigDriftRequest(
  val configKey: String? = null,
  val expectedValue: String? = null,
  val actualValue: String? = null,
  val status: String? = null,
)

data class EntOpsStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
  val expiresAt: Instant? = null,
  val endedAt: Instant? = null,
  val resolvedAt: Instant? = null,
)
