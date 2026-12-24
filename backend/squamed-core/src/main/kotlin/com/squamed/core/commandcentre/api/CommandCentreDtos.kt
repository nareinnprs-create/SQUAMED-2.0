package com.squamed.core.commandcentre.api

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class BedsSectionView(
  val total: Long,
  val occupied: Long,
  val available: Long,
  val occupancyPct: Double,
)

data class EmergencySectionView(
  val activeRegistrations: Long,
  val triagePending: Long,
  val criticalEsi: Long,
)

data class OtSectionView(
  val todayCases: Long,
  val scheduled: Long,
  val inProgress: Long,
)

data class HandoffsSectionView(
  val pending: Long,
  val accepted: Long,
  val overdue: Long,
  val byTargetDepartment: Map<String, Long>,
)

data class PharmacySectionView(
  val stockAlerts: Long,
  val expiringSoon: Long,
  val satelliteLocations: Long,
  val satelliteStockValue: BigDecimal,
)

data class BillingSectionView(
  val invoicesToday: Long,
  val collectedToday: BigDecimal,
  val outstandingInvoices: Long,
  val unpaidAmount: BigDecimal,
)

data class QualitySectionView(
  val openIncidents: Long,
  val openCapa: Long,
)

data class WorklistsSectionView(
  val total: Long,
)

data class CommandCentreAlertView(
  val id: String,
  val severity: String,
  val area: String,
  val title: String,
  val detail: String,
  val count: Long,
  val link: String,
)

data class CommandCentreOverviewView(
  val generatedAt: Instant,
  val hospitalId: UUID,
  val beds: BedsSectionView,
  val emergency: EmergencySectionView,
  val ot: OtSectionView,
  val handoffs: HandoffsSectionView,
  val pharmacy: PharmacySectionView,
  val billing: BillingSectionView,
  val quality: QualitySectionView,
  val worklists: WorklistsSectionView,
  val alerts: List<CommandCentreAlertView>,
  val notes: List<String> = emptyList(),
)
