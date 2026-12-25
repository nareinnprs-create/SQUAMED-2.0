package com.squamed.core.oncologyops.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.oncologyops.domain.CancerRegistry
import com.squamed.core.oncologyops.domain.ChemoCycle
import com.squamed.core.oncologyops.domain.ChemoProtocol
import com.squamed.core.oncologyops.domain.ExtravasationEvent
import com.squamed.core.oncologyops.domain.PalliativeVisit
import com.squamed.core.oncologyops.domain.TumorBoard
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ProtocolView(
  val code: String,
  val name: String,
  val cancerType: String?,
  val regimen: String?,
  val drugs: JsonNode,
  val cycles: Int?,
  val cycleDays: Int?,
  val emetogenicLevel: String?,
  val extravasationRisk: String?,
  val isActive: Boolean,
  val sortOrder: Int,
) {
  companion object {
    fun from(e: ChemoProtocol) =
      ProtocolView(
        e.code,
        e.name,
        e.cancerType,
        e.regimen,
        e.drugs,
        e.cycles,
        e.cycleDays,
        e.emetogenicLevel,
        e.extravasationRisk,
        e.isActive,
        e.sortOrder,
      )
  }
}

data class ChemoCycleCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val protocolCode: String? = null,
  val cycleNumber: Int? = null,
  val plannedDate: LocalDate? = null,
  val bsa: Double? = null,
  val doseModificationReason: String? = null,
  val premedicationGiven: Boolean? = null,
  val notes: String? = null,
)

data class ChemoCycleStatusDto(
  val status: String? = null,
  val administeredDate: LocalDate? = null,
  val notes: String? = null,
)

data class ChemoCycleView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val protocolCode: String,
  val cycleNumber: Int,
  val plannedDate: LocalDate?,
  val administeredDate: LocalDate?,
  val status: String,
  val bsa: Double?,
  val doseModificationReason: String?,
  val premedicationGiven: Boolean,
  val notes: String?,
) {
  companion object {
    fun from(e: ChemoCycle) =
      ChemoCycleView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.protocolCode,
        e.cycleNumber,
        e.plannedDate,
        e.administeredDate,
        e.status,
        e.bsa,
        e.doseModificationReason,
        e.premedicationGiven,
        e.notes,
      )
  }
}

data class ExtravasationCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val chemoCycleId: UUID? = null,
  val drugName: String? = null,
  val site: String? = null,
  val severity: String? = null,
  val symptoms: String? = null,
  val antidoteGiven: Boolean? = null,
  val actionTaken: String? = null,
  val notes: String? = null,
)

data class ExtravasationView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val chemoCycleId: UUID?,
  val drugName: String,
  val site: String?,
  val severity: String,
  val symptoms: String?,
  val antidoteGiven: Boolean,
  val actionTaken: String?,
  val reportedAt: Instant,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: ExtravasationEvent) =
      ExtravasationView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.chemoCycleId,
        e.drugName,
        e.site,
        e.severity,
        e.symptoms,
        e.antidoteGiven,
        e.actionTaken,
        e.reportedAt,
        e.status,
        e.notes,
      )
  }
}

data class TumorBoardCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val meetingDate: LocalDate? = null,
  val diagnosis: String? = null,
  val staging: String? = null,
  val attendees: String? = null,
  val recommendation: String? = null,
  val decision: String? = null,
  val notes: String? = null,
)

data class TumorBoardStatusDto(
  val status: String? = null,
  val decision: String? = null,
  val recommendation: String? = null,
)

data class TumorBoardView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val meetingDate: LocalDate,
  val diagnosis: String?,
  val staging: String?,
  val attendees: String?,
  val recommendation: String?,
  val decision: String?,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: TumorBoard) =
      TumorBoardView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.meetingDate,
        e.diagnosis,
        e.staging,
        e.attendees,
        e.recommendation,
        e.decision,
        e.status,
        e.notes,
      )
  }
}

data class CancerRegistryCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val registryType: String? = null,
  val cancerSite: String? = null,
  val icdCode: String? = null,
  val histology: String? = null,
  val stage: String? = null,
  val diagnosisDate: LocalDate? = null,
  val treatmentStatus: String? = null,
  val followUpDate: LocalDate? = null,
  val notes: String? = null,
)

data class CancerRegistryView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val registryType: String,
  val cancerSite: String,
  val icdCode: String?,
  val histology: String?,
  val stage: String?,
  val diagnosisDate: LocalDate?,
  val treatmentStatus: String?,
  val followUpDate: LocalDate?,
  val notified: Boolean,
  val notes: String?,
) {
  companion object {
    fun from(e: CancerRegistry) =
      CancerRegistryView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.registryType,
        e.cancerSite,
        e.icdCode,
        e.histology,
        e.stage,
        e.diagnosisDate,
        e.treatmentStatus,
        e.followUpDate,
        e.notified,
        e.notes,
      )
  }
}

data class PalliativeVisitCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val visitDate: LocalDate? = null,
  val painScore: Int? = null,
  val symptoms: String? = null,
  val performanceStatus: String? = null,
  val plan: String? = null,
  val notes: String? = null,
)

data class PalliativeVisitView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val visitDate: LocalDate,
  val painScore: Int?,
  val symptoms: String?,
  val performanceStatus: String?,
  val plan: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: PalliativeVisit) =
      PalliativeVisitView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.visitDate,
        e.painScore,
        e.symptoms,
        e.performanceStatus,
        e.plan,
        e.notes,
      )
  }
}

data class OncologyOpsSummaryView(
  val cyclesPlanned: Long,
  val cyclesAdministered: Long,
  val openExtravasations: Long,
  val tumourBoardsScheduled: Long,
  val registryCases: Long,
  val hbcrNotified: Long,
  val ncrpNotified: Long,
)
