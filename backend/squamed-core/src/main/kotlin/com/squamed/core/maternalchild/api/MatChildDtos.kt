package com.squamed.core.maternalchild.api

import com.squamed.core.maternalchild.domain.MatChildCtgRecord
import com.squamed.core.maternalchild.domain.MatChildDeliveryRecord
import com.squamed.core.maternalchild.domain.MatChildGrowthChartEntry
import com.squamed.core.maternalchild.domain.MatChildHighRiskPregnancy
import com.squamed.core.maternalchild.domain.MatChildImnciAssessment
import com.squamed.core.maternalchild.domain.MatChildKmcRecord
import com.squamed.core.maternalchild.domain.MatChildMalnutritionRecord
import com.squamed.core.maternalchild.domain.MatChildMcpCardEntry
import com.squamed.core.maternalchild.domain.MatChildMtpCase
import com.squamed.core.maternalchild.domain.MatChildNicuAdmission
import com.squamed.core.maternalchild.domain.MatChildPaediatricDoseCheck
import com.squamed.core.maternalchild.domain.MatChildPartogram
import com.squamed.core.maternalchild.domain.MatChildPcpndtForm
import com.squamed.core.maternalchild.domain.MatChildReferralTransport
import com.squamed.core.maternalchild.domain.MatChildUipImmunization
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class MatChildStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
  val submittedAt: Instant? = null,
  val dischargedAt: Instant? = null,
  val dispatchedAt: Instant? = null,
  val administeredAt: Instant? = null,
)

// --- High-risk pregnancy ---------------------------------------------------
data class MatChildHighRiskDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val gravida: Int?,
  val para: Int?,
  val riskFactors: String?,
  val riskLevel: String,
  val edd: LocalDate?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildHighRiskPregnancy) =
      MatChildHighRiskDto(e.id, e.hospitalId, e.patientId, e.gravida, e.para, e.riskFactors, e.riskLevel, e.edd, e.status, e.createdAt, e.updatedAt)
  }
}

data class MatChildHighRiskRequest(
  val patientId: UUID? = null,
  val gravida: Int? = null,
  val para: Int? = null,
  val riskFactors: String? = null,
  val riskLevel: String? = null,
  val edd: LocalDate? = null,
)

// --- Partogram -------------------------------------------------------------
data class MatChildPartogramDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val admissionId: UUID?,
  val cervicalDilationCm: BigDecimal?,
  val fetalHeartRate: Int?,
  val contractions: String?,
  val recordedAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildPartogram) =
      MatChildPartogramDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.admissionId,
        e.cervicalDilationCm,
        e.fetalHeartRate,
        e.contractions,
        e.recordedAt,
        e.status,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class MatChildPartogramRequest(
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val cervicalDilationCm: BigDecimal? = null,
  val fetalHeartRate: Int? = null,
  val contractions: String? = null,
  val recordedAt: Instant? = null,
)

// --- CTG -------------------------------------------------------------------
data class MatChildCtgDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val traceSummary: String?,
  val category: String,
  val status: String,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildCtgRecord) =
      MatChildCtgDto(e.id, e.hospitalId, e.patientId, e.traceSummary, e.category, e.status, e.recordedAt, e.createdAt, e.updatedAt)
  }
}

data class MatChildCtgRequest(
  val patientId: UUID? = null,
  val traceSummary: String? = null,
  val category: String? = null,
  val recordedAt: Instant? = null,
)

// --- Delivery --------------------------------------------------------------
data class MatChildDeliveryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val deliveryType: String,
  val outcome: String?,
  val babySex: String?,
  val birthWeightG: Int?,
  val deliveredAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildDeliveryRecord) =
      MatChildDeliveryDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.deliveryType,
        e.outcome,
        e.babySex,
        e.birthWeightG,
        e.deliveredAt,
        e.status,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class MatChildDeliveryRequest(
  val patientId: UUID? = null,
  val deliveryType: String? = null,
  val outcome: String? = null,
  val babySex: String? = null,
  val birthWeightG: Int? = null,
  val deliveredAt: Instant? = null,
)

// --- MTP -------------------------------------------------------------------
data class MatChildMtpDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val gestationWeeks: Int,
  val approvalRef: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildMtpCase) =
      MatChildMtpDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.gestationWeeks,
        e.approvalRef,
        e.status,
        e.approvedBy,
        e.approvedAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class MatChildMtpRequest(
  val patientId: UUID? = null,
  val gestationWeeks: Int? = null,
  val approvalRef: String? = null,
  val status: String? = null,
  val approvedBy: UUID? = null,
)

// --- PCPNDT ----------------------------------------------------------------
data class MatChildPcpndtDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val formType: String,
  val registrationNo: String?,
  val status: String,
  val submittedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildPcpndtForm) =
      MatChildPcpndtDto(e.id, e.hospitalId, e.patientId, e.formType, e.registrationNo, e.status, e.submittedAt, e.createdAt, e.updatedAt)
  }
}

data class MatChildPcpndtRequest(
  val patientId: UUID? = null,
  val formType: String? = null,
  val registrationNo: String? = null,
  val submittedAt: Instant? = null,
)

// --- NICU ------------------------------------------------------------------
data class MatChildNicuDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val babyName: String?,
  val birthWeightG: Int?,
  val gestationWeeks: Int?,
  val nicuLevel: String,
  val status: String,
  val admittedAt: Instant?,
  val dischargedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildNicuAdmission) =
      MatChildNicuDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.babyName,
        e.birthWeightG,
        e.gestationWeeks,
        e.nicuLevel,
        e.status,
        e.admittedAt,
        e.dischargedAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class MatChildNicuRequest(
  val patientId: UUID? = null,
  val babyName: String? = null,
  val birthWeightG: Int? = null,
  val gestationWeeks: Int? = null,
  val nicuLevel: String? = null,
  val admittedAt: Instant? = null,
)

// --- KMC -------------------------------------------------------------------
data class MatChildKmcDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val motherName: String?,
  val hoursPerDay: BigDecimal?,
  val status: String,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildKmcRecord) =
      MatChildKmcDto(e.id, e.hospitalId, e.patientId, e.motherName, e.hoursPerDay, e.status, e.recordedAt, e.createdAt, e.updatedAt)
  }
}

data class MatChildKmcRequest(
  val patientId: UUID? = null,
  val motherName: String? = null,
  val hoursPerDay: BigDecimal? = null,
  val recordedAt: Instant? = null,
)

// --- MCP card --------------------------------------------------------------
data class MatChildMcpCardDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val milestone: String,
  val dueDate: LocalDate?,
  val completed: Boolean,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildMcpCardEntry) =
      MatChildMcpCardDto(e.id, e.hospitalId, e.patientId, e.milestone, e.dueDate, e.completed, e.status, e.createdAt, e.updatedAt)
  }
}

data class MatChildMcpCardRequest(
  val patientId: UUID? = null,
  val milestone: String? = null,
  val dueDate: LocalDate? = null,
  val completed: Boolean? = null,
)

// --- Referral transport ----------------------------------------------------
data class MatChildReferralTransportDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val fromFacility: String?,
  val toFacility: String,
  val reason: String?,
  val status: String,
  val dispatchedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildReferralTransport) =
      MatChildReferralTransportDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.fromFacility,
        e.toFacility,
        e.reason,
        e.status,
        e.dispatchedAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class MatChildReferralTransportRequest(
  val patientId: UUID? = null,
  val fromFacility: String? = null,
  val toFacility: String? = null,
  val reason: String? = null,
)

// --- IMNCI -----------------------------------------------------------------
data class MatChildImnciDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val ageMonths: Int?,
  val dangerSigns: String?,
  val classification: String?,
  val status: String,
  val assessedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildImnciAssessment) =
      MatChildImnciDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.ageMonths,
        e.dangerSigns,
        e.classification,
        e.status,
        e.assessedAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class MatChildImnciRequest(
  val patientId: UUID? = null,
  val ageMonths: Int? = null,
  val dangerSigns: String? = null,
  val classification: String? = null,
  val assessedAt: Instant? = null,
)

// --- Malnutrition ----------------------------------------------------------
data class MatChildMalnutritionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val weightForHeight: String?,
  val grade: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildMalnutritionRecord) =
      MatChildMalnutritionDto(e.id, e.hospitalId, e.patientId, e.weightForHeight, e.grade, e.status, e.createdAt, e.updatedAt)
  }
}

data class MatChildMalnutritionRequest(
  val patientId: UUID? = null,
  val weightForHeight: String? = null,
  val grade: String? = null,
)

// --- UIP immunization ------------------------------------------------------
data class MatChildUipDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val vaccineCode: String,
  val doseNumber: Int,
  val aefi: Boolean,
  val status: String,
  val administeredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildUipImmunization) =
      MatChildUipDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.vaccineCode,
        e.doseNumber,
        e.aefi,
        e.status,
        e.administeredAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class MatChildUipRequest(
  val patientId: UUID? = null,
  val vaccineCode: String? = null,
  val doseNumber: Int? = null,
  val aefi: Boolean? = null,
  val administeredAt: Instant? = null,
)

// --- Growth chart ----------------------------------------------------------
data class MatChildGrowthDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val ageMonths: Int,
  val weightKg: BigDecimal,
  val heightCm: BigDecimal?,
  val status: String,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildGrowthChartEntry) =
      MatChildGrowthDto(e.id, e.hospitalId, e.patientId, e.ageMonths, e.weightKg, e.heightCm, e.status, e.recordedAt, e.createdAt, e.updatedAt)
  }
}

data class MatChildGrowthRequest(
  val patientId: UUID? = null,
  val ageMonths: Int? = null,
  val weightKg: BigDecimal? = null,
  val heightCm: BigDecimal? = null,
  val recordedAt: Instant? = null,
)

// --- Paediatric dose check -------------------------------------------------
data class MatChildPaediatricDoseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val drugName: String,
  val weightKg: BigDecimal,
  val calculatedDose: String?,
  val status: String,
  val checkedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MatChildPaediatricDoseCheck) =
      MatChildPaediatricDoseDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.drugName,
        e.weightKg,
        e.calculatedDose,
        e.status,
        e.checkedAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class MatChildPaediatricDoseRequest(
  val patientId: UUID? = null,
  val drugName: String? = null,
  val weightKg: BigDecimal? = null,
  val calculatedDose: String? = null,
  val checkedAt: Instant? = null,
)
