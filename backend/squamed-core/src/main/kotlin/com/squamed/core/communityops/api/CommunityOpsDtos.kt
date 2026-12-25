package com.squamed.core.communityops.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.communityops.domain.HomeCareVisit
import com.squamed.core.communityops.domain.OutreachCamp
import com.squamed.core.communityops.domain.ReferralPartner
import com.squamed.core.communityops.domain.ReferralTracking
import com.squamed.core.communityops.domain.ScreeningRecord
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class CampCreateDto(
  val hospitalId: UUID? = null,
  val campCode: String? = null,
  val title: String? = null,
  val campType: String? = null,
  val location: String? = null,
  val villageOrWard: String? = null,
  val plannedDate: LocalDate? = null,
  val expectedBeneficiaries: Int? = null,
  val notes: String? = null,
)

data class CampStatusDto(
  val status: String? = null,
  val actualBeneficiaries: Int? = null,
)

data class CampView(
  val id: UUID?,
  val hospitalId: UUID,
  val campCode: String,
  val title: String,
  val campType: String,
  val location: String?,
  val villageOrWard: String?,
  val plannedDate: LocalDate?,
  val status: String,
  val expectedBeneficiaries: Int?,
  val actualBeneficiaries: Int?,
  val notes: String?,
) {
  companion object {
    fun from(e: OutreachCamp) =
      CampView(
        e.id,
        e.hospitalId,
        e.campCode,
        e.title,
        e.campType,
        e.location,
        e.villageOrWard,
        e.plannedDate,
        e.status,
        e.expectedBeneficiaries,
        e.actualBeneficiaries,
        e.notes,
      )
  }
}

data class ScreeningCreateDto(
  val hospitalId: UUID? = null,
  val campId: UUID? = null,
  val patientId: UUID? = null,
  val name: String? = null,
  val age: Int? = null,
  val gender: String? = null,
  val phone: String? = null,
  val screeningType: String? = null,
  val findings: String? = null,
  val riskLevel: String? = null,
  val referred: Boolean? = null,
  val referralId: UUID? = null,
  val screenedAt: Instant? = null,
  val notes: String? = null,
)

data class ScreeningView(
  val id: UUID?,
  val hospitalId: UUID,
  val campId: UUID?,
  val patientId: UUID?,
  val name: String,
  val age: Int?,
  val gender: String?,
  val phone: String?,
  val screeningType: String,
  val findings: String?,
  val riskLevel: String,
  val referred: Boolean,
  val referralId: UUID?,
  val screenedAt: Instant,
  val notes: String?,
) {
  companion object {
    fun from(e: ScreeningRecord) =
      ScreeningView(
        e.id,
        e.hospitalId,
        e.campId,
        e.patientId,
        e.name,
        e.age,
        e.gender,
        e.phone,
        e.screeningType,
        e.findings,
        e.riskLevel,
        e.referred,
        e.referralId,
        e.screenedAt,
        e.notes,
      )
  }
}

data class HomeVisitCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val visitDate: LocalDate? = null,
  val careType: String? = null,
  val caregiverName: String? = null,
  val vitals: JsonNode? = null,
  val servicesProvided: String? = null,
  val notes: String? = null,
)

data class HomeVisitStatusDto(
  val status: String? = null,
)

data class HomeVisitView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val visitDate: LocalDate,
  val careType: String,
  val caregiverName: String?,
  val vitals: JsonNode,
  val servicesProvided: String?,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: HomeCareVisit) =
      HomeVisitView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.visitDate,
        e.careType,
        e.caregiverName,
        e.vitals,
        e.servicesProvided,
        e.status,
        e.notes,
      )
  }
}

data class PartnerCreateDto(
  val hospitalId: UUID? = null,
  val name: String? = null,
  val partnerType: String? = null,
  val contactPerson: String? = null,
  val phone: String? = null,
  val address: String? = null,
  val city: String? = null,
  val notes: String? = null,
)

data class PartnerStatusDto(
  val status: String? = null,
)

data class PartnerView(
  val id: UUID?,
  val hospitalId: UUID,
  val name: String,
  val partnerType: String,
  val contactPerson: String?,
  val phone: String?,
  val address: String?,
  val city: String?,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: ReferralPartner) =
      PartnerView(
        e.id,
        e.hospitalId,
        e.name,
        e.partnerType,
        e.contactPerson,
        e.phone,
        e.address,
        e.city,
        e.status,
        e.notes,
      )
  }
}

data class ReferralCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val partnerId: UUID? = null,
  val direction: String? = null,
  val reason: String? = null,
  val notes: String? = null,
)

data class ReferralStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class ReferralView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val partnerId: UUID?,
  val direction: String,
  val reason: String?,
  val status: String,
  val referredAt: Instant,
  val acceptedAt: Instant?,
  val completedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: ReferralTracking) =
      ReferralView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.partnerId,
        e.direction,
        e.reason,
        e.status,
        e.referredAt,
        e.acceptedAt,
        e.completedAt,
        e.notes,
      )
  }
}

data class CommunityOpsSummaryView(
  val plannedCamps: Long,
  val ongoingCamps: Long,
  val screeningsTotal: Long,
  val highRiskReferred: Long,
  val homeVisitsScheduled: Long,
  val activePartners: Long,
  val openReferrals: Long,
)
