package com.squamed.core.oncoplus.api

import com.squamed.core.oncoplus.domain.OncoPlusBrainDeathCertification
import com.squamed.core.oncoplus.domain.OncoPlusCancerRegistrySubmission
import com.squamed.core.oncoplus.domain.OncoPlusCathPostRecovery
import com.squamed.core.oncoplus.domain.OncoPlusCathStemiCase
import com.squamed.core.oncoplus.domain.OncoPlusChemoCycle
import com.squamed.core.oncoplus.domain.OncoPlusClinicalTrialPatient
import com.squamed.core.oncoplus.domain.OncoPlusImmunosuppressionFollowup
import com.squamed.core.oncoplus.domain.OncoPlusNottoApproval
import com.squamed.core.oncoplus.domain.OncoPlusNuclearMedicineScan
import com.squamed.core.oncoplus.domain.OncoPlusNutritionPlan
import com.squamed.core.oncoplus.domain.OncoPlusRadiotherapyPlan
import com.squamed.core.oncoplus.domain.OncoPlusSurvivorshipFollowup
import com.squamed.core.oncoplus.domain.OncoPlusTransplantWorkup
import com.squamed.core.oncoplus.domain.OncoPlusTumourBoardCase
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class OncoPlusRadiotherapyDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val site: String,
  val doseGy: BigDecimal,
  val fractions: Int,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusRadiotherapyPlan) =
      OncoPlusRadiotherapyDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.site,
        e.doseGy,
        e.fractions,
        e.status,
        e.approvedBy,
        e.approvedAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class OncoPlusRadiotherapyRequest(
  val patientId: UUID? = null,
  val site: String? = null,
  val doseGy: BigDecimal? = null,
  val fractions: Int? = null,
)

data class OncoPlusRadiotherapyStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class OncoPlusNuclearMedicineDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val isotope: String,
  val scanType: String,
  val status: String,
  val reportedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusNuclearMedicineScan) =
      OncoPlusNuclearMedicineDto(e.id, e.hospitalId, e.patientId, e.isotope, e.scanType, e.status, e.reportedAt, e.createdAt, e.updatedAt)
  }
}

data class OncoPlusNuclearMedicineRequest(
  val patientId: UUID? = null,
  val isotope: String? = null,
  val scanType: String? = null,
)

data class OncoPlusStatusRequest(
  val status: String? = null,
)

data class OncoPlusTumourBoardDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val diagnosis: String,
  val recommendation: String?,
  val status: String,
  val heldAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusTumourBoardCase) =
      OncoPlusTumourBoardDto(e.id, e.hospitalId, e.patientId, e.diagnosis, e.recommendation, e.status, e.heldAt, e.createdAt, e.updatedAt)
  }
}

data class OncoPlusTumourBoardRequest(
  val patientId: UUID? = null,
  val diagnosis: String? = null,
  val recommendation: String? = null,
)

data class OncoPlusTumourBoardStatusRequest(
  val status: String? = null,
  val recommendation: String? = null,
)

data class OncoPlusCancerRegistryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val registryType: String,
  val period: String,
  val status: String,
  val submittedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusCancerRegistrySubmission) =
      OncoPlusCancerRegistryDto(e.id, e.hospitalId, e.patientId, e.registryType, e.period, e.status, e.submittedAt, e.createdAt, e.updatedAt)
  }
}

data class OncoPlusCancerRegistryRequest(
  val patientId: UUID? = null,
  val registryType: String? = null,
  val period: String? = null,
)

data class OncoPlusSurvivorshipDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val visitDate: LocalDate,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusSurvivorshipFollowup) =
      OncoPlusSurvivorshipDto(e.id, e.hospitalId, e.patientId, e.visitDate, e.status, e.notes, e.createdAt, e.updatedAt)
  }
}

data class OncoPlusSurvivorshipRequest(
  val patientId: UUID? = null,
  val visitDate: LocalDate? = null,
  val notes: String? = null,
)

data class OncoPlusSurvivorshipStatusRequest(
  val status: String? = null,
  val notes: String? = null,
)

data class OncoPlusClinicalTrialDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val trialCode: String,
  val phase: String?,
  val status: String,
  val enrolledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusClinicalTrialPatient) =
      OncoPlusClinicalTrialDto(e.id, e.hospitalId, e.patientId, e.trialCode, e.phase, e.status, e.enrolledAt, e.createdAt, e.updatedAt)
  }
}

data class OncoPlusClinicalTrialRequest(
  val patientId: UUID? = null,
  val trialCode: String? = null,
  val phase: String? = null,
)

data class OncoPlusNutritionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val planSummary: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusNutritionPlan) = OncoPlusNutritionDto(e.id, e.hospitalId, e.patientId, e.planSummary, e.status, e.createdAt, e.updatedAt)
  }
}

data class OncoPlusNutritionRequest(
  val patientId: UUID? = null,
  val planSummary: String? = null,
)

data class OncoPlusChemoCycleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val regimen: String,
  val cycleNo: Int,
  val status: String,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusChemoCycle) =
      OncoPlusChemoCycleDto(e.id, e.hospitalId, e.patientId, e.regimen, e.cycleNo, e.status, e.startedAt, e.completedAt, e.createdAt, e.updatedAt)
  }
}

data class OncoPlusChemoCycleRequest(
  val patientId: UUID? = null,
  val regimen: String? = null,
  val cycleNo: Int? = null,
)

data class OncoPlusTransplantWorkupDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val organ: String,
  val donorName: String?,
  val status: String,
  val clearedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusTransplantWorkup) =
      OncoPlusTransplantWorkupDto(e.id, e.hospitalId, e.patientId, e.organ, e.donorName, e.status, e.clearedAt, e.createdAt, e.updatedAt)
  }
}

data class OncoPlusTransplantWorkupRequest(
  val patientId: UUID? = null,
  val organ: String? = null,
  val donorName: String? = null,
)

data class OncoPlusNottoDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val donorRef: String?,
  val status: String,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusNottoApproval) = OncoPlusNottoDto(e.id, e.hospitalId, e.patientId, e.donorRef, e.status, e.approvedAt, e.createdAt, e.updatedAt)
  }
}

data class OncoPlusNottoRequest(
  val patientId: UUID? = null,
  val donorRef: String? = null,
)

data class OncoPlusBrainDeathDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val panelMembers: String?,
  val certifiedAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusBrainDeathCertification) =
      OncoPlusBrainDeathDto(e.id, e.hospitalId, e.patientId, e.panelMembers, e.certifiedAt, e.status, e.createdAt, e.updatedAt)
  }
}

data class OncoPlusBrainDeathRequest(
  val patientId: UUID? = null,
  val panelMembers: String? = null,
)

data class OncoPlusBrainDeathStatusRequest(
  val status: String? = null,
  val panelMembers: String? = null,
)

data class OncoPlusImmunosuppressionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val drugLevel: String?,
  val status: String,
  val visitDate: LocalDate,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusImmunosuppressionFollowup) =
      OncoPlusImmunosuppressionDto(e.id, e.hospitalId, e.patientId, e.drugLevel, e.status, e.visitDate, e.createdAt, e.updatedAt)
  }
}

data class OncoPlusImmunosuppressionRequest(
  val patientId: UUID? = null,
  val drugLevel: String? = null,
  val visitDate: LocalDate? = null,
)

data class OncoPlusImmunosuppressionStatusRequest(
  val status: String? = null,
  val drugLevel: String? = null,
)

data class OncoPlusStemiDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val doorToBalloonMin: Int?,
  val status: String,
  val activatedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusCathStemiCase) =
      OncoPlusStemiDto(e.id, e.hospitalId, e.patientId, e.doorToBalloonMin, e.status, e.activatedAt, e.createdAt, e.updatedAt)
  }
}

data class OncoPlusStemiRequest(
  val patientId: UUID? = null,
  val doorToBalloonMin: Int? = null,
)

data class OncoPlusStemiStatusRequest(
  val status: String? = null,
  val doorToBalloonMin: Int? = null,
)

data class OncoPlusCathRecoveryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val sheathRemoved: Boolean,
  val status: String,
  val dischargedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: OncoPlusCathPostRecovery) =
      OncoPlusCathRecoveryDto(e.id, e.hospitalId, e.patientId, e.sheathRemoved, e.status, e.dischargedAt, e.createdAt, e.updatedAt)
  }
}

data class OncoPlusCathRecoveryRequest(
  val patientId: UUID? = null,
  val sheathRemoved: Boolean? = null,
)

data class OncoPlusCathRecoveryStatusRequest(
  val status: String? = null,
  val sheathRemoved: Boolean? = null,
)
