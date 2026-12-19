package com.squamed.core.clinicalsafety.api

import com.squamed.core.clinicalsafety.domain.AgeEstimation
import com.squamed.core.clinicalsafety.domain.DamaConsent
import com.squamed.core.clinicalsafety.domain.DeathSummary
import com.squamed.core.clinicalsafety.domain.OutcomeRegistryEvent
import com.squamed.core.clinicalsafety.domain.ReferralPacket
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class AgeEstimationCreateDto(
  val hospitalId: UUID? = null,
  val estimatedAgeYears: Int,
  val estimatedDob: LocalDate? = null,
  val method: String,
  val confidence: String? = null,
  val notes: String? = null,
)

data class AgeEstimationView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val estimatedAgeYears: Int,
  val estimatedDob: LocalDate?,
  val method: String,
  val confidence: String?,
  val notes: String?,
  val recordedBy: UUID?,
  val recordedAt: Instant?,
) {
  companion object {
    fun from(e: AgeEstimation) =
      AgeEstimationView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.estimatedAgeYears,
        e.estimatedDob,
        e.method,
        e.confidence,
        e.notes,
        e.recordedBy,
        e.recordedAt,
      )
  }
}

data class DeathSummaryCreateDto(
  val hospitalId: UUID? = null,
  val encounterId: UUID? = null,
  val admissionId: UUID? = null,
  val deathDateTime: Instant? = null,
  val deathType: String? = null,
  val immediateCause: String,
  val antecedentCause: String? = null,
  val underlyingCause: String? = null,
  val durationOfIllness: String? = null,
  val mannerOfDeath: String? = null,
  val placeOfDeath: String? = null,
  val mlcNumber: String? = null,
  val postmortemRequired: Boolean? = null,
  val informantName: String? = null,
  val informantRelation: String? = null,
  val informantPhone: String? = null,
  val bodyHandedTo: String? = null,
  val declaredByDoctorName: String? = null,
  val notes: String? = null,
)

data class DeathSummaryView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val admissionId: UUID?,
  val deathDateTime: Instant,
  val deathType: String?,
  val immediateCause: String,
  val antecedentCause: String?,
  val underlyingCause: String?,
  val durationOfIllness: String?,
  val mannerOfDeath: String?,
  val placeOfDeath: String?,
  val mlcNumber: String?,
  val postmortemRequired: Boolean,
  val informantName: String?,
  val informantRelation: String?,
  val informantPhone: String?,
  val bodyHandedTo: String?,
  val declaredByDoctorId: UUID?,
  val declaredByDoctorName: String?,
  val notes: String?,
  val status: String,
  val finalizedAt: Instant?,
  val finalizedBy: UUID?,
  val recordedBy: UUID?,
  val recordedAt: Instant?,
) {
  companion object {
    fun from(e: DeathSummary) =
      DeathSummaryView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.encounterId,
        e.admissionId,
        e.deathDateTime,
        e.deathType,
        e.immediateCause,
        e.antecedentCause,
        e.underlyingCause,
        e.durationOfIllness,
        e.mannerOfDeath,
        e.placeOfDeath,
        e.mlcNumber,
        e.postmortemRequired,
        e.informantName,
        e.informantRelation,
        e.informantPhone,
        e.bodyHandedTo,
        e.declaredByDoctorId,
        e.declaredByDoctorName,
        e.notes,
        e.status,
        e.finalizedAt,
        e.finalizedBy,
        e.recordedBy,
        e.recordedAt,
      )
  }
}

data class DamaConsentCreateDto(
  val hospitalId: UUID? = null,
  val encounterId: UUID? = null,
  val admissionId: UUID? = null,
  val consentType: String? = null,
  val reasonCategory: String? = null,
  val reasonDetail: String? = null,
  val risksExplained: String,
  val risksAcknowledged: Boolean? = null,
  val understandingConfirmed: Boolean? = null,
  val capacityAssessed: Boolean? = null,
  val consentBy: String,
  val relativeName: String? = null,
  val relativeRelation: String? = null,
  val relativePhone: String? = null,
  val witnessName: String? = null,
  val doctorName: String? = null,
  val notes: String? = null,
)

data class DamaConsentView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val admissionId: UUID?,
  val consentType: String,
  val reasonCategory: String?,
  val reasonDetail: String?,
  val risksExplained: String,
  val risksAcknowledged: Boolean,
  val understandingConfirmed: Boolean,
  val capacityAssessed: Boolean,
  val consentBy: String,
  val relativeName: String?,
  val relativeRelation: String?,
  val relativePhone: String?,
  val witnessName: String?,
  val doctorId: UUID?,
  val doctorName: String?,
  val notes: String?,
  val signedAt: Instant,
  val recordedBy: UUID?,
  val recordedAt: Instant?,
) {
  companion object {
    fun from(e: DamaConsent) =
      DamaConsentView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.encounterId,
        e.admissionId,
        e.consentType,
        e.reasonCategory,
        e.reasonDetail,
        e.risksExplained,
        e.risksAcknowledged,
        e.understandingConfirmed,
        e.capacityAssessed,
        e.consentBy,
        e.relativeName,
        e.relativeRelation,
        e.relativePhone,
        e.witnessName,
        e.doctorId,
        e.doctorName,
        e.notes,
        e.signedAt,
        e.recordedBy,
        e.recordedAt,
      )
  }
}

data class ReferralPacketCreateDto(
  val hospitalId: UUID? = null,
  val referralId: UUID? = null,
  val targetFacility: String,
  val referralLevel: String? = null,
  val reasonForReferral: String,
  val diagnosisSummary: String? = null,
  val investigationsSummary: String? = null,
  val treatmentGiven: String? = null,
  val allergies: String? = null,
  val pregnancyStatus: String? = null,
  val consentObtained: Boolean? = null,
  val transportMode: String? = null,
  val escortDetails: String? = null,
  val receivingFacilityContact: String? = null,
  val referringDoctorName: String? = null,
  val referringDoctorRegistration: String? = null,
  val notes: String? = null,
)

data class ReferralPacketStatusDto(
  val status: String,
  val notes: String? = null,
)

data class ReferralPacketView(
  val id: UUID?,
  val hospitalId: UUID,
  val referralId: UUID?,
  val encounterId: UUID,
  val patientId: UUID,
  val targetFacility: String,
  val referralLevel: String?,
  val reasonForReferral: String,
  val diagnosisSummary: String?,
  val vitalsSnapshot: String?,
  val investigationsSummary: String?,
  val treatmentGiven: String?,
  val medications: String?,
  val allergies: String?,
  val pregnancyStatus: String?,
  val consentObtained: Boolean,
  val transportMode: String?,
  val escortDetails: String?,
  val receivingFacilityContact: String?,
  val referringDoctorId: UUID?,
  val referringDoctorName: String?,
  val referringDoctorRegistration: String?,
  val packetStatus: String,
  val sentAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: ReferralPacket) =
      ReferralPacketView(
        e.id,
        e.hospitalId,
        e.referralId,
        e.encounterId,
        e.patientId,
        e.targetFacility,
        e.referralLevel,
        e.reasonForReferral,
        e.diagnosisSummary,
        e.vitalsSnapshotJson,
        e.investigationsSummary,
        e.treatmentGiven,
        e.medicationsJson,
        e.allergies,
        e.pregnancyStatus,
        e.consentObtained,
        e.transportMode,
        e.escortDetails,
        e.receivingFacilityContact,
        e.referringDoctorId,
        e.referringDoctorName,
        e.referringDoctorRegistration,
        e.packetStatus,
        e.sentAt,
        e.notes,
        e.createdAt,
      )
  }
}

data class OutcomeEventCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID,
  val encounterId: UUID? = null,
  val admissionId: UUID? = null,
  val eventType: String,
  val eventDate: LocalDate? = null,
  val category: String? = null,
  val severity: String? = null,
  val outcome: String? = null,
  val readmissionWithinDays: Int? = null,
  val ssiGrade: String? = null,
  val reactionType: String? = null,
  val relatedId: UUID? = null,
  val details: Map<String, String> = emptyMap(),
  val notes: String? = null,
)

data class OutcomeEventView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val admissionId: UUID?,
  val eventType: String,
  val eventDate: LocalDate,
  val category: String?,
  val severity: String?,
  val outcome: String?,
  val readmissionWithinDays: Int?,
  val ssiGrade: String?,
  val reactionType: String?,
  val relatedId: UUID?,
  val details: Map<String, String>,
  val reportedBy: UUID?,
  val reportedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(
      e: OutcomeRegistryEvent,
      details: Map<String, String>,
    ) = OutcomeEventView(
      e.id,
      e.hospitalId,
      e.patientId,
      e.encounterId,
      e.admissionId,
      e.eventType,
      e.eventDate,
      e.category,
      e.severity,
      e.outcome,
      e.readmissionWithinDays,
      e.ssiGrade,
      e.reactionType,
      e.relatedId,
      details,
      e.reportedBy,
      e.reportedAt,
      e.notes,
    )
  }
}

data class NabhIndicatorView(
  val code: String,
  val name: String,
  val description: String?,
  val targetPercent: Double?,
  val numeratorLabel: String?,
  val denominatorLabel: String?,
  val numerator: Long,
  val denominator: Long,
  val ratePercent: Double?,
  val status: String,
  val periodDays: Int,
)
