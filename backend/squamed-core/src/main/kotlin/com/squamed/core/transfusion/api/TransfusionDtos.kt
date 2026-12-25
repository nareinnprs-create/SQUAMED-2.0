package com.squamed.core.transfusion.api

import com.squamed.core.transfusion.domain.ComponentUnit
import com.squamed.core.transfusion.domain.CrossmatchRequest
import com.squamed.core.transfusion.domain.Donation
import com.squamed.core.transfusion.domain.Donor
import com.squamed.core.transfusion.domain.HemovigilanceReaction
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class DonorCreateDto(
  val hospitalId: UUID? = null,
  val donorCode: String? = null,
  val name: String? = null,
  val phone: String? = null,
  val bloodGroup: String? = null,
  val rhFactor: String? = null,
  val dateOfBirth: LocalDate? = null,
  val gender: String? = null,
  val lastDonationDate: LocalDate? = null,
  val notes: String? = null,
)

data class DonorStatusDto(
  val status: String? = null,
)

data class DonationCreateDto(
  val hospitalId: UUID? = null,
  val donorId: UUID? = null,
  val donationNumber: String? = null,
  val bloodGroup: String? = null,
  val componentType: String? = null,
  val collectionDate: LocalDate? = null,
  val expiryDate: LocalDate? = null,
  val screeningResults: String? = null,
  val notes: String? = null,
)

data class DonationStatusDto(
  val status: String? = null,
)

data class ComponentCreateDto(
  val hospitalId: UUID? = null,
  val donationId: UUID? = null,
  val unitNumber: String? = null,
  val componentType: String? = null,
  val bloodGroup: String? = null,
  val rhFactor: String? = null,
  val expiryDate: LocalDate? = null,
  val storageLocation: String? = null,
  val notes: String? = null,
)

data class ComponentStatusDto(
  val status: String? = null,
)

data class CrossmatchCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val componentUnitId: UUID? = null,
  val urgency: String? = null,
  val notes: String? = null,
)

data class CrossmatchResultDto(
  val crossmatchResult: String? = null,
  val componentUnitId: UUID? = null,
  val notes: String? = null,
)

data class ReactionCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val componentUnitId: UUID? = null,
  val reactionType: String? = null,
  val severity: String? = null,
  val symptoms: String? = null,
  val actionTaken: String? = null,
  val notes: String? = null,
)

data class ReactionStatusDto(
  val status: String? = null,
)

data class DonorView(
  val id: UUID?,
  val hospitalId: UUID?,
  val donorCode: String,
  val name: String,
  val phone: String?,
  val bloodGroup: String,
  val rhFactor: String,
  val dateOfBirth: LocalDate?,
  val gender: String?,
  val lastDonationDate: LocalDate?,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(entity: Donor) =
      DonorView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        donorCode = entity.donorCode,
        name = entity.name,
        phone = entity.phone,
        bloodGroup = entity.bloodGroup,
        rhFactor = entity.rhFactor,
        dateOfBirth = entity.dateOfBirth,
        gender = entity.gender,
        lastDonationDate = entity.lastDonationDate,
        status = entity.status,
        notes = entity.notes,
      )
  }
}

data class DonationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val donorId: UUID?,
  val donationNumber: String,
  val bloodGroup: String,
  val componentType: String,
  val collectionDate: LocalDate,
  val expiryDate: LocalDate,
  val status: String,
  val screeningResults: String?,
  val notes: String?,
) {
  companion object {
    fun from(entity: Donation) =
      DonationView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        donorId = entity.donorId,
        donationNumber = entity.donationNumber,
        bloodGroup = entity.bloodGroup,
        componentType = entity.componentType,
        collectionDate = entity.collectionDate,
        expiryDate = entity.expiryDate,
        status = entity.status,
        screeningResults = entity.screeningResults,
        notes = entity.notes,
      )
  }
}

data class ComponentUnitView(
  val id: UUID?,
  val hospitalId: UUID?,
  val donationId: UUID,
  val unitNumber: String,
  val componentType: String,
  val bloodGroup: String,
  val rhFactor: String,
  val expiryDate: LocalDate,
  val status: String,
  val storageLocation: String?,
  val notes: String?,
) {
  companion object {
    fun from(entity: ComponentUnit) =
      ComponentUnitView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        donationId = entity.donationId,
        unitNumber = entity.unitNumber,
        componentType = entity.componentType,
        bloodGroup = entity.bloodGroup,
        rhFactor = entity.rhFactor,
        expiryDate = entity.expiryDate,
        status = entity.status,
        storageLocation = entity.storageLocation,
        notes = entity.notes,
      )
  }
}

data class CrossmatchView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val encounterId: UUID?,
  val componentUnitId: UUID?,
  val requestedBy: UUID?,
  val urgency: String,
  val status: String,
  val crossmatchResult: String,
  val requestedAt: Instant,
  val issuedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(entity: CrossmatchRequest) =
      CrossmatchView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        encounterId = entity.encounterId,
        componentUnitId = entity.componentUnitId,
        requestedBy = entity.requestedBy,
        urgency = entity.urgency,
        status = entity.status,
        crossmatchResult = entity.crossmatchResult,
        requestedAt = entity.requestedAt,
        issuedAt = entity.issuedAt,
        notes = entity.notes,
      )
  }
}

data class ReactionView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val componentUnitId: UUID?,
  val reactionType: String,
  val severity: String,
  val symptoms: String?,
  val actionTaken: String?,
  val reportedAt: Instant,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(entity: HemovigilanceReaction) =
      ReactionView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        componentUnitId = entity.componentUnitId,
        reactionType = entity.reactionType,
        severity = entity.severity,
        symptoms = entity.symptoms,
        actionTaken = entity.actionTaken,
        reportedAt = entity.reportedAt,
        status = entity.status,
        notes = entity.notes,
      )
  }
}

data class TransfusionSummaryView(
  val donorsActive: Int,
  val availableUnits: Int,
  val pendingCrossmatch: Int,
  val reactionsOpen: Int,
  val expiringWithin7Days: Int,
)
