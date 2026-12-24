package com.squamed.core.cathlab.api

import com.squamed.core.cathlab.domain.CathCase
import com.squamed.core.cathlab.domain.CathConsumableUse
import com.squamed.core.cathlab.domain.CathProtocol
import com.squamed.core.cathlab.domain.ContrastConsent
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class CathProtocolStepDto(
  val step: Int,
  val title: String,
  val detail: String,
  val critical: Boolean = false,
)

data class CathProtocolView(
  val code: String,
  val name: String,
  val category: String,
  val steps: List<CathProtocolStepDto>,
  val firstLineDrugs: List<String>,
  val isActive: Boolean,
  val sortOrder: Int,
) {
  companion object {
    fun from(
      e: CathProtocol,
      steps: List<CathProtocolStepDto>,
      drugs: List<String>,
    ) = CathProtocolView(
      code = e.code,
      name = e.name,
      category = e.category,
      steps = steps,
      firstLineDrugs = drugs,
      isActive = e.isActive,
      sortOrder = e.sortOrder,
    )
  }
}

data class CathCaseCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val procedureCode: String? = null,
  val procedureName: String? = null,
  val priority: String? = null,
  val scheduledAt: Instant? = null,
  val diagnosis: String? = null,
  val operatorName: String? = null,
)

data class CathCaseStatusDto(
  val status: String? = null,
)

data class CathCaseReportDto(
  val findings: String? = null,
  val complication: String? = null,
  val notes: String? = null,
)

data class CathCaseView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val caseNumber: String,
  val procedureCode: String?,
  val procedureName: String,
  val priority: String,
  val status: String,
  val scheduledAt: Instant?,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val operatorName: String?,
  val assistantName: String?,
  val accessSite: String?,
  val diagnosis: String?,
  val findings: String?,
  val complication: String?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CathCase) =
      CathCaseView(
        id = e.id,
        hospitalId = e.hospitalId,
        patientId = e.patientId,
        encounterId = e.encounterId,
        caseNumber = e.caseNumber,
        procedureCode = e.procedureCode,
        procedureName = e.procedureName,
        priority = e.priority,
        status = e.status,
        scheduledAt = e.scheduledAt,
        startedAt = e.startedAt,
        completedAt = e.completedAt,
        operatorName = e.operatorName,
        assistantName = e.assistantName,
        accessSite = e.accessSite,
        diagnosis = e.diagnosis,
        findings = e.findings,
        complication = e.complication,
        notes = e.notes,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class ContrastConsentCreateDto(
  val hospitalId: UUID? = null,
  val cathCaseId: UUID? = null,
  val patientId: UUID? = null,
  val consentStatus: String? = null,
  val consentedBy: String? = null,
  val witnessName: String? = null,
  val egfr: BigDecimal? = null,
  val allergyHistory: String? = null,
  val contrastType: String? = null,
  val contrastVolumeMl: Int? = null,
  val notes: String? = null,
)

data class ContrastConsentSignDto(
  val consentedBy: String? = null,
  val witnessName: String? = null,
)

data class ContrastConsentView(
  val id: UUID?,
  val hospitalId: UUID,
  val cathCaseId: UUID?,
  val patientId: UUID,
  val consentStatus: String,
  val consentedBy: String?,
  val witnessName: String?,
  val egfr: BigDecimal?,
  val allergyHistory: String?,
  val contrastType: String?,
  val contrastVolumeMl: Int?,
  val signedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ContrastConsent) =
      ContrastConsentView(
        id = e.id,
        hospitalId = e.hospitalId,
        cathCaseId = e.cathCaseId,
        patientId = e.patientId,
        consentStatus = e.consentStatus,
        consentedBy = e.consentedBy,
        witnessName = e.witnessName,
        egfr = e.egfr,
        allergyHistory = e.allergyHistory,
        contrastType = e.contrastType,
        contrastVolumeMl = e.contrastVolumeMl,
        signedAt = e.signedAt,
        notes = e.notes,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CathConsumableCreateDto(
  val cathCaseId: UUID? = null,
  val itemCode: String? = null,
  val itemName: String? = null,
  val batchNumber: String? = null,
  val serialNumber: String? = null,
  val quantity: Int? = null,
  val unitPriceInr: BigDecimal? = null,
  val gstRate: BigDecimal? = null,
  val usedAt: Instant? = null,
  val notes: String? = null,
)

data class CathConsumableView(
  val id: UUID?,
  val hospitalId: UUID,
  val cathCaseId: UUID,
  val itemCode: String?,
  val itemName: String,
  val batchNumber: String?,
  val serialNumber: String?,
  val quantity: Int,
  val unitPriceInr: BigDecimal,
  val gstRate: BigDecimal,
  val billed: Boolean,
  val chargeId: UUID?,
  val usedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CathConsumableUse) =
      CathConsumableView(
        id = e.id,
        hospitalId = e.hospitalId,
        cathCaseId = e.cathCaseId,
        itemCode = e.itemCode,
        itemName = e.itemName,
        batchNumber = e.batchNumber,
        serialNumber = e.serialNumber,
        quantity = e.quantity,
        unitPriceInr = e.unitPriceInr,
        gstRate = e.gstRate,
        billed = e.billed,
        chargeId = e.chargeId,
        usedAt = e.usedAt,
        notes = e.notes,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class CathSummaryView(
  val totalCases: Int,
  val byStatus: Map<String, Int>,
  val byPriority: Map<String, Int>,
  val pendingConsents: Int,
  val unbilledConsumablesCount: Int,
  val unbilledConsumablesValue: BigDecimal,
)
