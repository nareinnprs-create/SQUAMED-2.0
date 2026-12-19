package com.squamed.core.patientdocs.api

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class PrintRow(
  val label: String,
  val value: String,
)

data class PrintSection(
  val key: String,
  val title: String,
  val paragraphs: List<String> = emptyList(),
  val rows: List<PrintRow> = emptyList(),
  val tableHeaders: List<String> = emptyList(),
  val tableRows: List<List<String>> = emptyList(),
)

/** One printable/local-language document consumed by the web print components. */
data class PrintDocumentView(
  val documentType: String,
  val locale: String,
  val title: String,
  val hospitalName: String?,
  val patientName: String?,
  val mrn: String?,
  val generatedAt: Instant,
  val labels: Map<String, String>,
  val sections: List<PrintSection>,
  val meta: Map<String, Any?> = emptyMap(),
)

data class GrievanceCreateDto(
  val category: String = "general",
  val subject: String,
  val description: String? = null,
  val severity: String = "NORMAL",
)

data class GrievanceActionDto(
  val notes: String? = null,
  val resolution: String? = null,
  val assignedTo: UUID? = null,
)

data class MedicalRecordsRequestCreateDto(
  val recordsRequested: String,
  val purpose: String? = null,
  val deliveryMode: String = "PICKUP",
  val pageCount: Int = 1,
  val notes: String? = null,
)

data class MedicalRecordsUpdateDto(
  val status: String? = null,
  val paymentStatus: String? = null,
  val paymentReference: String? = null,
  val notes: String? = null,
  val rejectionReason: String? = null,
)

data class DpdpRequestCreateDto(
  val requestType: String,
  val details: String,
)

data class DpdpRespondDto(
  val status: String,
  val response: String,
)

data class VisitorPassIssueRequest(
  val patientId: UUID,
  val visitId: UUID? = null,
  val visitorName: String,
  val relation: String = "attendant",
  val phone: String? = null,
  val idReference: String? = null,
  val purpose: String? = null,
  val hostName: String? = null,
  val validMinutes: Int = 480,
)

data class VisitorPassScanDto(
  val qrToken: String,
  val gate: String = "MAIN_GATE",
  val direction: String = "ENTRY",
)

data class VisitorPassScanView(
  val allowed: Boolean,
  val result: String,
  val reason: String?,
  val movementId: UUID?,
  val scannedAt: Instant,
  val passId: UUID?,
  val passNumber: String?,
  val visitorName: String?,
  val patientId: UUID?,
  val patientName: String?,
  val validUntil: Instant?,
  val direction: String,
  val gate: String,
)

data class MedicalRecordsFeePreview(
  val pageCount: Int,
  val deliveryMode: String,
  val feeInr: BigDecimal,
)
