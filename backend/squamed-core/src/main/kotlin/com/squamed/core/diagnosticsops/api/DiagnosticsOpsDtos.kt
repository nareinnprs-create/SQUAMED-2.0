package com.squamed.core.diagnosticsops.api

import com.squamed.core.diagnosticsops.domain.AnalyzerAmc
import com.squamed.core.diagnosticsops.domain.CriticalResultClosure
import com.squamed.core.diagnosticsops.domain.EqasRecord
import com.squamed.core.diagnosticsops.domain.HomeCollection
import com.squamed.core.diagnosticsops.domain.OutsourcedLab
import com.squamed.core.diagnosticsops.domain.SampleTraceability
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class EqasCreateDto(
  val hospitalId: UUID? = null,
  val labSection: String? = null,
  val analyte: String? = null,
  val cyclePeriod: String? = null,
  val resultValue: Double? = null,
  val targetValue: Double? = null,
  val deviationPct: Double? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class EqasStatusDto(
  val status: String? = null,
  val reviewedBy: UUID? = null,
  val notes: String? = null,
)

data class EqasView(
  val id: UUID?,
  val hospitalId: UUID,
  val labSection: String,
  val analyte: String,
  val cyclePeriod: String,
  val resultValue: Double?,
  val targetValue: Double?,
  val deviationPct: Double?,
  val status: String,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: EqasRecord) =
      EqasView(
        e.id,
        e.hospitalId,
        e.labSection,
        e.analyte,
        e.cyclePeriod,
        e.resultValue,
        e.targetValue,
        e.deviationPct,
        e.status,
        e.reviewedBy,
        e.reviewedAt,
        e.notes,
      )
  }
}

data class HomeCollectionCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val orderId: UUID? = null,
  val collectorName: String? = null,
  val address: String? = null,
  val city: String? = null,
  val pincode: String? = null,
  val scheduledAt: Instant? = null,
  val status: String? = null,
  val specimenCount: Int? = null,
  val notes: String? = null,
)

data class HomeCollectionStatusDto(
  val status: String? = null,
  val collectedAt: Instant? = null,
  val specimenCount: Int? = null,
)

data class HomeCollectionView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val orderId: UUID?,
  val collectorName: String,
  val address: String?,
  val city: String?,
  val pincode: String?,
  val scheduledAt: Instant?,
  val collectedAt: Instant?,
  val status: String,
  val specimenCount: Int?,
  val notes: String?,
) {
  companion object {
    fun from(e: HomeCollection) =
      HomeCollectionView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.orderId,
        e.collectorName,
        e.address,
        e.city,
        e.pincode,
        e.scheduledAt,
        e.collectedAt,
        e.status,
        e.specimenCount,
        e.notes,
      )
  }
}

data class OutsourcedLabCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val orderId: UUID? = null,
  val partnerLabName: String? = null,
  val testName: String? = null,
  val sentAt: Instant? = null,
  val expectedAt: Instant? = null,
  val status: String? = null,
  val reportReference: String? = null,
  val costInr: Double? = null,
  val notes: String? = null,
)

data class OutsourcedLabStatusDto(
  val status: String? = null,
  val receivedAt: Instant? = null,
  val reportReference: String? = null,
)

data class OutsourcedLabView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val orderId: UUID?,
  val partnerLabName: String,
  val testName: String,
  val sentAt: Instant?,
  val expectedAt: Instant?,
  val receivedAt: Instant?,
  val status: String,
  val reportReference: String?,
  val costInr: Double?,
  val notes: String?,
) {
  companion object {
    fun from(e: OutsourcedLab) =
      OutsourcedLabView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.orderId,
        e.partnerLabName,
        e.testName,
        e.sentAt,
        e.expectedAt,
        e.receivedAt,
        e.status,
        e.reportReference,
        e.costInr,
        e.notes,
      )
  }
}

data class AnalyzerAmcCreateDto(
  val hospitalId: UUID? = null,
  val analyzerName: String? = null,
  val serialNumber: String? = null,
  val vendorName: String? = null,
  val amcStart: LocalDate? = null,
  val amcEnd: LocalDate? = null,
  val status: String? = null,
  val lastPmDate: LocalDate? = null,
  val nextPmDate: LocalDate? = null,
  val notes: String? = null,
)

data class AnalyzerAmcStatusDto(
  val status: String? = null,
)

data class AnalyzerAmcView(
  val id: UUID?,
  val hospitalId: UUID,
  val analyzerName: String,
  val serialNumber: String?,
  val vendorName: String,
  val amcStart: LocalDate?,
  val amcEnd: LocalDate?,
  val status: String,
  val lastPmDate: LocalDate?,
  val nextPmDate: LocalDate?,
  val notes: String?,
) {
  companion object {
    fun from(e: AnalyzerAmc) =
      AnalyzerAmcView(
        e.id,
        e.hospitalId,
        e.analyzerName,
        e.serialNumber,
        e.vendorName,
        e.amcStart,
        e.amcEnd,
        e.status,
        e.lastPmDate,
        e.nextPmDate,
        e.notes,
      )
  }
}

data class SampleTraceabilityCreateDto(
  val hospitalId: UUID? = null,
  val barcode: String? = null,
  val orderId: UUID? = null,
  val specimenType: String? = null,
  val collectedBy: String? = null,
  val collectedAt: Instant? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class SampleTraceabilityStatusDto(
  val status: String? = null,
)

data class SampleTraceabilityView(
  val id: UUID?,
  val hospitalId: UUID,
  val barcode: String,
  val orderId: UUID?,
  val specimenType: String?,
  val collectedBy: String?,
  val collectedAt: Instant?,
  val receivedAt: Instant?,
  val processedAt: Instant?,
  val reportedAt: Instant?,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: SampleTraceability) =
      SampleTraceabilityView(
        e.id,
        e.hospitalId,
        e.barcode,
        e.orderId,
        e.specimenType,
        e.collectedBy,
        e.collectedAt,
        e.receivedAt,
        e.processedAt,
        e.reportedAt,
        e.status,
        e.notes,
      )
  }
}

data class CriticalClosureCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val orderId: UUID? = null,
  val testName: String? = null,
  val resultValue: String? = null,
  val criticalFlag: Boolean? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class CriticalClosureStatusDto(
  val status: String? = null,
  val calledTo: String? = null,
  val calledAt: Instant? = null,
  val acknowledgedBy: String? = null,
  val acknowledgedAt: Instant? = null,
)

data class CriticalClosureView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val orderId: UUID?,
  val testName: String,
  val resultValue: String?,
  val criticalFlag: Boolean,
  val calledTo: String?,
  val calledAt: Instant?,
  val acknowledgedBy: String?,
  val acknowledgedAt: Instant?,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: CriticalResultClosure) =
      CriticalClosureView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.orderId,
        e.testName,
        e.resultValue,
        e.criticalFlag,
        e.calledTo,
        e.calledAt,
        e.acknowledgedBy,
        e.acknowledgedAt,
        e.status,
        e.notes,
      )
  }
}

data class DiagnosticsOpsSummaryView(
  val pendingEqas: Long,
  val homeCollectionsScheduled: Long,
  val outsourcedPending: Long,
  val amcExpiring: Long,
  val criticalResultsOpen: Long,
)
