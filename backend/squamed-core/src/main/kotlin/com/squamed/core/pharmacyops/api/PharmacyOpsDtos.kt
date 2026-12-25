package com.squamed.core.pharmacyops.api

import com.squamed.core.pharmacyops.domain.AdrReport
import com.squamed.core.pharmacyops.domain.ControlledSubstanceAudit
import com.squamed.core.pharmacyops.domain.ExpiryQuarantine
import com.squamed.core.pharmacyops.domain.GenericSubstitution
import com.squamed.core.pharmacyops.domain.PharmacyOpsColdChainLog
import com.squamed.core.pharmacyops.domain.PharmacyOpsDrugRecall
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// ---- ADR / PvPI ----
data class AdrCreateDto(
  val patientId: UUID? = null,
  val drugName: String? = null,
  val batchNumber: String? = null,
  val reactionDescription: String? = null,
  val severity: String? = null,
  val seriousness: String? = null,
  val reporterName: String? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class AdrStatusDto(
  val status: String? = null,
  val pvpiReference: String? = null,
)

data class AdrView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val drugName: String,
  val batchNumber: String?,
  val reactionDescription: String,
  val severity: String,
  val seriousness: String,
  val reporterName: String,
  val status: String,
  val pvpiReference: String?,
  val reportedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AdrReport) =
      AdrView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.drugName,
        e.batchNumber,
        e.reactionDescription,
        e.severity,
        e.seriousness,
        e.reporterName,
        e.status,
        e.pvpiReference,
        e.reportedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// ---- Drug recalls ----
data class RecallCreateDto(
  val drugName: String? = null,
  val batchNumber: String? = null,
  val manufacturer: String? = null,
  val recallClass: String? = null,
  val reason: String? = null,
  val affectedQuantity: BigDecimal? = null,
  val notes: String? = null,
)

data class RecallStatusDto(
  val status: String? = null,
  val recoveredQuantity: BigDecimal? = null,
  val notes: String? = null,
)

data class RecallView(
  val id: UUID?,
  val hospitalId: UUID,
  val drugName: String,
  val batchNumber: String?,
  val manufacturer: String?,
  val recallClass: String,
  val reason: String?,
  val status: String,
  val initiatedAt: Instant?,
  val closedAt: Instant?,
  val affectedQuantity: BigDecimal,
  val recoveredQuantity: BigDecimal,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: PharmacyOpsDrugRecall) =
      RecallView(
        e.id,
        e.hospitalId,
        e.drugName,
        e.batchNumber,
        e.manufacturer,
        e.recallClass,
        e.reason,
        e.status,
        e.initiatedAt,
        e.closedAt,
        e.affectedQuantity,
        e.recoveredQuantity,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// ---- Expiry quarantine ----
data class QuarantineCreateDto(
  val stockId: UUID? = null,
  val drugName: String? = null,
  val batchNumber: String? = null,
  val expiryDate: LocalDate? = null,
  val quantity: BigDecimal? = null,
  val location: String? = null,
  val notes: String? = null,
)

data class QuarantineStatusDto(
  val status: String? = null,
  val actionDate: LocalDate? = null,
)

data class QuarantineView(
  val id: UUID?,
  val hospitalId: UUID,
  val stockId: UUID?,
  val drugName: String,
  val batchNumber: String?,
  val expiryDate: LocalDate?,
  val quantity: BigDecimal,
  val location: String?,
  val status: String,
  val actionDate: LocalDate?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ExpiryQuarantine) =
      QuarantineView(
        e.id,
        e.hospitalId,
        e.stockId,
        e.drugName,
        e.batchNumber,
        e.expiryDate,
        e.quantity,
        e.location,
        e.status,
        e.actionDate,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// ---- Controlled substance audits ----
data class ControlledAuditCreateDto(
  val registerType: String? = null,
  val auditDate: LocalDate? = null,
  val openingBalance: BigDecimal? = null,
  val receivedQty: BigDecimal? = null,
  val dispensedQty: BigDecimal? = null,
  val closingBalance: BigDecimal? = null,
  val notes: String? = null,
)

data class ControlledAuditStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class ControlledAuditView(
  val id: UUID?,
  val hospitalId: UUID,
  val registerType: String,
  val auditDate: LocalDate,
  val openingBalance: BigDecimal,
  val receivedQty: BigDecimal,
  val dispensedQty: BigDecimal,
  val closingBalance: BigDecimal,
  val variance: BigDecimal,
  val status: String,
  val auditedBy: UUID?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ControlledSubstanceAudit) =
      ControlledAuditView(
        e.id,
        e.hospitalId,
        e.registerType,
        e.auditDate,
        e.openingBalance,
        e.receivedQty,
        e.dispensedQty,
        e.closingBalance,
        e.variance,
        e.status,
        e.auditedBy,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// ---- Generic / Jan Aushadhi substitution ----
data class SubstitutionCreateDto(
  val patientId: UUID? = null,
  val prescribedDrug: String? = null,
  val substitutedDrug: String? = null,
  val janAushadhi: Boolean? = null,
  val priceSavedInr: BigDecimal? = null,
  val doctorApproval: Boolean? = null,
  val notes: String? = null,
)

data class SubstitutionStatusDto(
  val status: String? = null,
  val doctorApproval: Boolean? = null,
)

data class SubstitutionView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID?,
  val prescribedDrug: String,
  val substitutedDrug: String,
  val janAushadhi: Boolean,
  val priceSavedInr: BigDecimal,
  val doctorApproval: Boolean,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: GenericSubstitution) =
      SubstitutionView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.prescribedDrug,
        e.substitutedDrug,
        e.janAushadhi,
        e.priceSavedInr,
        e.doctorApproval,
        e.status,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

// ---- Cold chain ----
data class ColdChainCreateDto(
  val location: String? = null,
  val equipmentName: String? = null,
  val temperatureC: BigDecimal? = null,
  val minC: BigDecimal? = null,
  val maxC: BigDecimal? = null,
  val recordedAt: Instant? = null,
  val correctiveAction: String? = null,
  val notes: String? = null,
)

data class ColdChainView(
  val id: UUID?,
  val hospitalId: UUID,
  val location: String,
  val equipmentName: String,
  val temperatureC: BigDecimal,
  val minC: BigDecimal,
  val maxC: BigDecimal,
  val recordedAt: Instant?,
  val status: String,
  val correctiveAction: String?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: PharmacyOpsColdChainLog) =
      ColdChainView(
        e.id,
        e.hospitalId,
        e.location,
        e.equipmentName,
        e.temperatureC,
        e.minC,
        e.maxC,
        e.recordedAt,
        e.status,
        e.correctiveAction,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class PharmacyOpsSummaryView(
  val openAdr: Int,
  val openRecalls: Int,
  val quarantinedQuantity: BigDecimal,
  val controlledAuditsWithVariance: Int,
  val pendingSubstitutions: Int,
  val coldChainExcursions: Int,
)
