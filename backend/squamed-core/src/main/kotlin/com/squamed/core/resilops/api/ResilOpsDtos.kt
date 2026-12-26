package com.squamed.core.resilops.api

import com.squamed.core.resilops.domain.ResilOpsBackupRun
import com.squamed.core.resilops.domain.ResilOpsBreachDrill
import com.squamed.core.resilops.domain.ResilOpsChaosExperiment
import com.squamed.core.resilops.domain.ResilOpsDrDrill
import com.squamed.core.resilops.domain.ResilOpsDrPlan
import com.squamed.core.resilops.domain.ResilOpsIncidentRunbook
import com.squamed.core.resilops.domain.ResilOpsLoadTestRun
import com.squamed.core.resilops.domain.ResilOpsRestoreTest
import com.squamed.core.resilops.domain.ResilOpsSloDefinition
import com.squamed.core.resilops.domain.ResilOpsSloMeasurement
import com.squamed.core.resilops.domain.ResilOpsStatusPageComponent
import com.squamed.core.resilops.domain.ResilOpsTenantIsolationTest
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ResilOpsBackupDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val backupRef: String,
  val backupType: String,
  val sizeMb: BigDecimal?,
  val immutabilityUntil: Instant?,
  val status: String,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ResilOpsBackupRun) =
      ResilOpsBackupDto(e.id, e.hospitalId, e.backupRef, e.backupType, e.sizeMb, e.immutabilityUntil, e.status, e.completedAt, e.createdAt, e.updatedAt)
  }
}

data class ResilOpsBackupRequest(
  val backupRef: String? = null,
  val backupType: String? = null,
  val sizeMb: BigDecimal? = null,
  val immutabilityUntil: Instant? = null,
  val status: String? = null,
  val completedAt: Instant? = null,
)

data class ResilOpsBackupStatusRequest(
  val status: String? = null,
  val completedAt: Instant? = null,
)

data class ResilOpsRestoreTestDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val backupId: UUID?,
  val rpoMinutes: Int?,
  val rtoMinutes: Int?,
  val status: String,
  val executedAt: Instant?,
  val evidenceRef: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ResilOpsRestoreTest) =
      ResilOpsRestoreTestDto(e.id, e.hospitalId, e.backupId, e.rpoMinutes, e.rtoMinutes, e.status, e.executedAt, e.evidenceRef, e.createdAt, e.updatedAt)
  }
}

data class ResilOpsRestoreTestRequest(
  val backupId: UUID? = null,
  val rpoMinutes: Int? = null,
  val rtoMinutes: Int? = null,
  val status: String? = null,
  val executedAt: Instant? = null,
  val evidenceRef: String? = null,
)

data class ResilOpsRestoreStatusRequest(
  val status: String? = null,
  val executedAt: Instant? = null,
  val evidenceRef: String? = null,
  val rpoMinutes: Int? = null,
  val rtoMinutes: Int? = null,
)

data class ResilOpsDrPlanDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val planName: String,
  val region: String?,
  val rpoMinutes: Int,
  val rtoMinutes: Int,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ResilOpsDrPlan) =
      ResilOpsDrPlanDto(e.id, e.hospitalId, e.planName, e.region, e.rpoMinutes, e.rtoMinutes, e.status, e.approvedBy, e.approvedAt, e.createdAt, e.updatedAt)
  }
}

data class ResilOpsDrPlanRequest(
  val planName: String? = null,
  val region: String? = null,
  val rpoMinutes: Int? = null,
  val rtoMinutes: Int? = null,
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class ResilOpsDrPlanStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class ResilOpsDrDrillDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val drPlanId: UUID?,
  val drillDate: LocalDate,
  val status: String,
  val result: String?,
  val evidenceRef: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ResilOpsDrDrill) = ResilOpsDrDrillDto(e.id, e.hospitalId, e.drPlanId, e.drillDate, e.status, e.result, e.evidenceRef, e.createdAt, e.updatedAt)
  }
}

data class ResilOpsDrDrillRequest(
  val drPlanId: UUID? = null,
  val drillDate: LocalDate? = null,
  val status: String? = null,
  val result: String? = null,
  val evidenceRef: String? = null,
)

data class ResilOpsDrillStatusRequest(
  val status: String? = null,
  val result: String? = null,
  val evidenceRef: String? = null,
)

data class ResilOpsChaosDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val experimentName: String,
  val targetComponent: String,
  val status: String,
  val result: String?,
  val executedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ResilOpsChaosExperiment) =
      ResilOpsChaosDto(e.id, e.hospitalId, e.experimentName, e.targetComponent, e.status, e.result, e.executedAt, e.createdAt, e.updatedAt)
  }
}

data class ResilOpsChaosRequest(
  val experimentName: String? = null,
  val targetComponent: String? = null,
  val status: String? = null,
  val result: String? = null,
  val executedAt: Instant? = null,
)

data class ResilOpsChaosStatusRequest(
  val status: String? = null,
  val result: String? = null,
  val executedAt: Instant? = null,
)

data class ResilOpsLoadTestDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val scenario: String,
  val virtualUsers: Int,
  val p95Ms: Int?,
  val errorPct: BigDecimal?,
  val status: String,
  val executedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ResilOpsLoadTestRun) =
      ResilOpsLoadTestDto(e.id, e.hospitalId, e.scenario, e.virtualUsers, e.p95Ms, e.errorPct, e.status, e.executedAt, e.createdAt, e.updatedAt)
  }
}

data class ResilOpsLoadTestRequest(
  val scenario: String? = null,
  val virtualUsers: Int? = null,
  val p95Ms: Int? = null,
  val errorPct: BigDecimal? = null,
  val status: String? = null,
  val executedAt: Instant? = null,
)

data class ResilOpsLoadTestStatusRequest(
  val status: String? = null,
  val p95Ms: Int? = null,
  val errorPct: BigDecimal? = null,
  val executedAt: Instant? = null,
)

data class ResilOpsTenantTestDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val testName: String,
  val result: String,
  val details: String?,
  val executedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ResilOpsTenantIsolationTest) =
      ResilOpsTenantTestDto(e.id, e.hospitalId, e.testName, e.result, e.details, e.executedAt, e.createdAt, e.updatedAt)
  }
}

data class ResilOpsTenantTestRequest(
  val testName: String? = null,
  val result: String? = null,
  val details: String? = null,
  val executedAt: Instant? = null,
)

data class ResilOpsSloDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val sloCode: String,
  val name: String,
  val targetPct: BigDecimal,
  val windowDays: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ResilOpsSloDefinition) = ResilOpsSloDto(e.id, e.hospitalId, e.sloCode, e.name, e.targetPct, e.windowDays, e.status, e.createdAt, e.updatedAt)
  }
}

data class ResilOpsSloRequest(
  val sloCode: String? = null,
  val name: String? = null,
  val targetPct: BigDecimal? = null,
  val windowDays: Int? = null,
  val status: String? = null,
)

data class ResilOpsSloStatusRequest(
  val status: String? = null,
)

data class ResilOpsSloMeasurementDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val sloId: UUID?,
  val period: String,
  val actualPct: BigDecimal,
  val errorBudgetRemainingPct: BigDecimal?,
  val status: String,
  val measuredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ResilOpsSloMeasurement) =
      ResilOpsSloMeasurementDto(e.id, e.hospitalId, e.sloId, e.period, e.actualPct, e.errorBudgetRemainingPct, e.status, e.measuredAt, e.createdAt, e.updatedAt)
  }
}

data class ResilOpsSloMeasurementRequest(
  val sloId: UUID? = null,
  val period: String? = null,
  val actualPct: BigDecimal? = null,
  val errorBudgetRemainingPct: BigDecimal? = null,
  val status: String? = null,
  val measuredAt: Instant? = null,
)

data class ResilOpsRunbookDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val runbookCode: String,
  val title: String,
  val steps: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ResilOpsIncidentRunbook) =
      ResilOpsRunbookDto(e.id, e.hospitalId, e.runbookCode, e.title, e.steps, e.status, e.approvedBy, e.approvedAt, e.createdAt, e.updatedAt)
  }
}

data class ResilOpsRunbookRequest(
  val runbookCode: String? = null,
  val title: String? = null,
  val steps: String? = null,
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class ResilOpsRunbookStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class ResilOpsStatusComponentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val componentName: String,
  val status: String,
  val updatedAt: Instant?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: ResilOpsStatusPageComponent) = ResilOpsStatusComponentDto(e.id, e.hospitalId, e.componentName, e.status, e.updatedAt, e.createdAt)
  }
}

data class ResilOpsStatusComponentRequest(
  val componentName: String? = null,
  val status: String? = null,
)

data class ResilOpsStatusComponentStatusRequest(
  val status: String? = null,
)

data class ResilOpsBreachDrillDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val drillDate: LocalDate,
  val authority: String?,
  val status: String,
  val evidenceRef: String?,
  val executedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ResilOpsBreachDrill) =
      ResilOpsBreachDrillDto(e.id, e.hospitalId, e.drillDate, e.authority, e.status, e.evidenceRef, e.executedAt, e.createdAt, e.updatedAt)
  }
}

data class ResilOpsBreachDrillRequest(
  val drillDate: LocalDate? = null,
  val authority: String? = null,
  val status: String? = null,
  val evidenceRef: String? = null,
  val executedAt: Instant? = null,
)

data class ResilOpsBreachDrillStatusRequest(
  val status: String? = null,
  val evidenceRef: String? = null,
  val executedAt: Instant? = null,
)
