package com.squamed.core.infectionops.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.infectionops.domain.InfectionOpsAmr
import com.squamed.core.infectionops.domain.InfectionOpsBmw
import com.squamed.core.infectionops.domain.InfectionOpsDisinfectionAudit
import com.squamed.core.infectionops.domain.InfectionOpsHai
import com.squamed.core.infectionops.domain.InfectionOpsIsolation
import com.squamed.core.infectionops.domain.InfectionOpsNeedleStick
import java.time.LocalDate
import java.util.UUID

data class HaiCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val infectionType: String? = null,
  val organism: String? = null,
  val specimenDate: LocalDate? = null,
  val status: String? = null,
  val isolationRequired: Boolean? = null,
  val reportedBy: UUID? = null,
  val notes: String? = null,
)

data class HaiStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class HaiView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val admissionId: UUID?,
  val infectionType: String,
  val organism: String?,
  val specimenDate: LocalDate,
  val status: String,
  val isolationRequired: Boolean,
  val reportedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: InfectionOpsHai) =
      HaiView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.admissionId,
        e.infectionType,
        e.organism,
        e.specimenDate,
        e.status,
        e.isolationRequired,
        e.reportedBy,
        e.notes,
      )
  }
}

data class IsolationCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val precautionType: String? = null,
  val reason: String? = null,
  val startDate: LocalDate? = null,
  val endDate: LocalDate? = null,
  val roomOrBed: String? = null,
  val notes: String? = null,
)

data class IsolationStatusDto(
  val status: String? = null,
  val endDate: LocalDate? = null,
  val notes: String? = null,
)

data class IsolationView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val precautionType: String,
  val reason: String?,
  val startDate: LocalDate,
  val endDate: LocalDate?,
  val status: String,
  val roomOrBed: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: InfectionOpsIsolation) =
      IsolationView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.precautionType,
        e.reason,
        e.startDate,
        e.endDate,
        e.status,
        e.roomOrBed,
        e.notes,
      )
  }
}

data class AmrCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val antibioticName: String? = null,
  val indication: String? = null,
  val cultureSent: Boolean? = null,
  val deEscalationPlanned: Boolean? = null,
  val durationDays: Int? = null,
  val status: String? = null,
  val reviewedBy: UUID? = null,
  val notes: String? = null,
)

data class AmrStatusDto(
  val status: String? = null,
  val reviewedBy: UUID? = null,
  val notes: String? = null,
)

data class AmrView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val antibioticName: String,
  val indication: String?,
  val cultureSent: Boolean,
  val deEscalationPlanned: Boolean,
  val durationDays: Int?,
  val status: String,
  val reviewedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: InfectionOpsAmr) =
      AmrView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.antibioticName,
        e.indication,
        e.cultureSent,
        e.deEscalationPlanned,
        e.durationDays,
        e.status,
        e.reviewedBy,
        e.notes,
      )
  }
}

data class BmwCreateDto(
  val hospitalId: UUID? = null,
  val category: String? = null,
  val weightKg: Double? = null,
  val bagsCount: Int? = null,
  val collectedAt: LocalDate? = null,
  val vendorName: String? = null,
  val manifestNumber: String? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class BmwStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class BmwView(
  val id: UUID?,
  val hospitalId: UUID,
  val category: String,
  val weightKg: Double,
  val bagsCount: Int?,
  val collectedAt: LocalDate,
  val vendorName: String?,
  val manifestNumber: String?,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: InfectionOpsBmw) =
      BmwView(
        e.id,
        e.hospitalId,
        e.category,
        e.weightKg,
        e.bagsCount,
        e.collectedAt,
        e.vendorName,
        e.manifestNumber,
        e.status,
        e.notes,
      )
  }
}

data class NeedleStickCreateDto(
  val hospitalId: UUID? = null,
  val staffName: String? = null,
  val department: String? = null,
  val exposureDate: LocalDate? = null,
  val sourcePatientId: UUID? = null,
  val injuryType: String? = null,
  val pepStarted: Boolean? = null,
  val status: String? = null,
  val followUpDate: LocalDate? = null,
  val notes: String? = null,
)

data class NeedleStickStatusDto(
  val status: String? = null,
  val followUpDate: LocalDate? = null,
  val notes: String? = null,
)

data class NeedleStickView(
  val id: UUID?,
  val hospitalId: UUID,
  val staffName: String,
  val department: String?,
  val exposureDate: LocalDate,
  val sourcePatientId: UUID?,
  val injuryType: String?,
  val pepStarted: Boolean,
  val status: String,
  val followUpDate: LocalDate?,
  val notes: String?,
) {
  companion object {
    fun from(e: InfectionOpsNeedleStick) =
      NeedleStickView(
        e.id,
        e.hospitalId,
        e.staffName,
        e.department,
        e.exposureDate,
        e.sourcePatientId,
        e.injuryType,
        e.pepStarted,
        e.status,
        e.followUpDate,
        e.notes,
      )
  }
}

data class DisinfectionAuditCreateDto(
  val hospitalId: UUID? = null,
  val area: String? = null,
  val auditDate: LocalDate? = null,
  val score: Double? = null,
  val checklist: JsonNode? = null,
  val status: String? = null,
  val correctiveAction: String? = null,
  val auditedBy: UUID? = null,
  val notes: String? = null,
)

data class DisinfectionAuditStatusDto(
  val status: String? = null,
  val correctiveAction: String? = null,
  val notes: String? = null,
)

data class DisinfectionAuditView(
  val id: UUID?,
  val hospitalId: UUID,
  val area: String,
  val auditDate: LocalDate,
  val score: Double?,
  val checklist: JsonNode?,
  val status: String,
  val correctiveAction: String?,
  val auditedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: InfectionOpsDisinfectionAudit) =
      DisinfectionAuditView(
        e.id,
        e.hospitalId,
        e.area,
        e.auditDate,
        e.score,
        e.checklist,
        e.status,
        e.correctiveAction,
        e.auditedBy,
        e.notes,
      )
  }
}

data class InfectionOpsSummaryView(
  val confirmedHai: Long,
  val activeIsolations: Long,
  val openAmrReviews: Long,
  val bmwWeightTotal: Double,
  val openNeedleStick: Long,
  val failedAudits: Long,
)
