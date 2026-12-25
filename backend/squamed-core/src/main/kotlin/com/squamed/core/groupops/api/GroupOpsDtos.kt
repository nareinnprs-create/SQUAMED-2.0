package com.squamed.core.groupops.api

import com.squamed.core.groupops.domain.CentralContract
import com.squamed.core.groupops.domain.GroupBenchmark
import com.squamed.core.groupops.domain.InterBranchTransfer
import com.squamed.core.groupops.domain.SharedServiceRequest
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class TransferCreateDto(
  val sourceHospitalId: UUID? = null,
  val targetHospitalId: UUID? = null,
  val patientId: UUID? = null,
  val reason: String? = null,
  val notes: String? = null,
)

data class TransferStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class TransferView(
  val id: UUID?,
  val sourceHospitalId: UUID,
  val targetHospitalId: UUID,
  val transferNumber: String,
  val patientId: UUID,
  val reason: String,
  val status: String,
  val requestedAt: Instant,
  val approvedAt: Instant?,
  val completedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: InterBranchTransfer) =
      TransferView(
        e.id,
        e.sourceHospitalId,
        e.targetHospitalId,
        e.transferNumber,
        e.patientId,
        e.reason,
        e.status,
        e.requestedAt,
        e.approvedAt,
        e.completedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class ContractCreateDto(
  val groupId: UUID? = null,
  val contractNumber: String? = null,
  val title: String? = null,
  val vendorName: String? = null,
  val category: String? = null,
  val valueInr: BigDecimal? = null,
  val status: String? = null,
  val validFrom: LocalDate? = null,
  val validUntil: LocalDate? = null,
  val notes: String? = null,
)

data class ContractStatusDto(
  val status: String? = null,
)

data class ContractView(
  val id: UUID?,
  val groupId: UUID,
  val contractNumber: String,
  val title: String,
  val vendorName: String,
  val category: String?,
  val valueInr: BigDecimal,
  val status: String,
  val validFrom: LocalDate?,
  val validUntil: LocalDate?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CentralContract) =
      ContractView(
        e.id,
        e.groupId,
        e.contractNumber,
        e.title,
        e.vendorName,
        e.category,
        e.valueInr,
        e.status,
        e.validFrom,
        e.validUntil,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class SharedServiceCreateDto(
  val groupId: UUID? = null,
  val hospitalId: UUID? = null,
  val serviceType: String? = null,
  val title: String? = null,
  val notes: String? = null,
)

data class SharedServiceStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class SharedServiceView(
  val id: UUID?,
  val groupId: UUID,
  val hospitalId: UUID,
  val serviceType: String,
  val title: String,
  val requestedBy: UUID?,
  val status: String,
  val requestedAt: Instant,
  val completedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SharedServiceRequest) =
      SharedServiceView(
        e.id,
        e.groupId,
        e.hospitalId,
        e.serviceType,
        e.title,
        e.requestedBy,
        e.status,
        e.requestedAt,
        e.completedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class BenchmarkUpsertDto(
  val groupId: UUID? = null,
  val hospitalId: UUID? = null,
  val metricCode: String? = null,
  val metricName: String? = null,
  val period: String? = null,
  val value: BigDecimal? = null,
  val unit: String? = null,
  val notes: String? = null,
)

data class BenchmarkView(
  val id: UUID?,
  val groupId: UUID,
  val hospitalId: UUID,
  val metricCode: String,
  val metricName: String,
  val period: String,
  val value: BigDecimal,
  val unit: String?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: GroupBenchmark) =
      BenchmarkView(
        e.id,
        e.groupId,
        e.hospitalId,
        e.metricCode,
        e.metricName,
        e.period,
        e.value,
        e.unit,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class GroupOpsSummaryView(
  val openTransfers: Long,
  val activeContractsValueInr: BigDecimal,
  val openSharedServiceRequests: Long,
  val benchmarkCount: Long,
)
