package com.squamed.core.bloodbankplus.api

import com.squamed.core.bloodbankplus.domain.BloodPlusComponent
import com.squamed.core.bloodbankplus.domain.BloodPlusCrossmatch
import com.squamed.core.bloodbankplus.domain.BloodPlusDonorAppointment
import com.squamed.core.bloodbankplus.domain.BloodPlusDonorCamp
import com.squamed.core.bloodbankplus.domain.BloodPlusEraktkoshSubmission
import com.squamed.core.bloodbankplus.domain.BloodPlusHemovigilanceReport
import com.squamed.core.bloodbankplus.domain.BloodPlusIssue
import com.squamed.core.bloodbankplus.domain.BloodPlusLicenceRegister
import com.squamed.core.bloodbankplus.domain.BloodPlusNatTest
import com.squamed.core.bloodbankplus.domain.BloodPlusReactionReport
import com.squamed.core.bloodbankplus.domain.BloodPlusReturn
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class BloodPlusCampDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val campName: String,
  val location: String?,
  val campDate: LocalDate,
  val organizer: String?,
  val targetUnits: Int?,
  val collectedUnits: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: BloodPlusDonorCamp) =
      BloodPlusCampDto(
        id = e.id,
        hospitalId = e.hospitalId,
        campName = e.campName,
        location = e.location,
        campDate = e.campDate,
        organizer = e.organizer,
        targetUnits = e.targetUnits,
        collectedUnits = e.collectedUnits,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class BloodPlusCampRequest(
  val campName: String? = null,
  val location: String? = null,
  val campDate: LocalDate? = null,
  val organizer: String? = null,
  val targetUnits: Int? = null,
  val collectedUnits: Int? = null,
  val status: String? = null,
)

data class BloodPlusCampStatusRequest(
  val status: String? = null,
  val collectedUnits: Int? = null,
)

data class BloodPlusAppointmentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val campId: UUID?,
  val donorName: String,
  val bloodGroup: String,
  val phone: String?,
  val appointmentAt: Instant,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: BloodPlusDonorAppointment) =
      BloodPlusAppointmentDto(
        id = e.id,
        hospitalId = e.hospitalId,
        campId = e.campId,
        donorName = e.donorName,
        bloodGroup = e.bloodGroup,
        phone = e.phone,
        appointmentAt = e.appointmentAt,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class BloodPlusAppointmentRequest(
  val campId: UUID? = null,
  val donorName: String? = null,
  val bloodGroup: String? = null,
  val phone: String? = null,
  val appointmentAt: Instant? = null,
  val status: String? = null,
)

data class BloodPlusAppointmentStatusRequest(
  val status: String? = null,
)

data class BloodPlusComponentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val componentCode: String,
  val bloodGroup: String,
  val componentType: String,
  val expiryDate: LocalDate,
  val storageLocation: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: BloodPlusComponent) =
      BloodPlusComponentDto(
        id = e.id,
        hospitalId = e.hospitalId,
        componentCode = e.componentCode,
        bloodGroup = e.bloodGroup,
        componentType = e.componentType,
        expiryDate = e.expiryDate,
        storageLocation = e.storageLocation,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class BloodPlusComponentRequest(
  val componentCode: String? = null,
  val bloodGroup: String? = null,
  val componentType: String? = null,
  val expiryDate: LocalDate? = null,
  val storageLocation: String? = null,
  val status: String? = null,
)

data class BloodPlusComponentStatusRequest(
  val status: String? = null,
  val storageLocation: String? = null,
)

data class BloodPlusNatTestDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val componentId: UUID?,
  val testType: String,
  val result: String,
  val status: String,
  val testedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: BloodPlusNatTest) =
      BloodPlusNatTestDto(
        id = e.id,
        hospitalId = e.hospitalId,
        componentId = e.componentId,
        testType = e.testType,
        result = e.result,
        status = e.status,
        testedAt = e.testedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class BloodPlusNatTestRequest(
  val componentId: UUID? = null,
  val testType: String? = null,
  val result: String? = null,
  val status: String? = null,
  val testedAt: Instant? = null,
)

data class BloodPlusNatTestStatusRequest(
  val status: String? = null,
  val result: String? = null,
  val testedAt: Instant? = null,
)

data class BloodPlusCrossmatchDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val componentId: UUID?,
  val compatibility: String,
  val status: String,
  val performedBy: UUID?,
  val performedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: BloodPlusCrossmatch) =
      BloodPlusCrossmatchDto(
        id = e.id,
        hospitalId = e.hospitalId,
        patientId = e.patientId,
        componentId = e.componentId,
        compatibility = e.compatibility,
        status = e.status,
        performedBy = e.performedBy,
        performedAt = e.performedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class BloodPlusCrossmatchRequest(
  val patientId: UUID? = null,
  val componentId: UUID? = null,
  val compatibility: String? = null,
  val status: String? = null,
  val performedBy: UUID? = null,
  val performedAt: Instant? = null,
)

data class BloodPlusCrossmatchStatusRequest(
  val status: String? = null,
  val compatibility: String? = null,
  val performedBy: UUID? = null,
  val performedAt: Instant? = null,
)

data class BloodPlusIssueDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val componentId: UUID?,
  val crossmatchId: UUID?,
  val issuedBy: UUID?,
  val issuedAt: Instant,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: BloodPlusIssue) =
      BloodPlusIssueDto(
        id = e.id,
        hospitalId = e.hospitalId,
        patientId = e.patientId,
        componentId = e.componentId,
        crossmatchId = e.crossmatchId,
        issuedBy = e.issuedBy,
        issuedAt = e.issuedAt,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class BloodPlusIssueRequest(
  val patientId: UUID? = null,
  val componentId: UUID? = null,
  val crossmatchId: UUID? = null,
  val issuedBy: UUID? = null,
  val issuedAt: Instant? = null,
  val status: String? = null,
)

data class BloodPlusIssueStatusRequest(
  val status: String? = null,
)

data class BloodPlusReturnDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val issueId: UUID?,
  val reason: String?,
  val status: String,
  val receivedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: BloodPlusReturn) =
      BloodPlusReturnDto(
        id = e.id,
        hospitalId = e.hospitalId,
        issueId = e.issueId,
        reason = e.reason,
        status = e.status,
        receivedAt = e.receivedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class BloodPlusReturnRequest(
  val issueId: UUID? = null,
  val reason: String? = null,
  val status: String? = null,
  val receivedAt: Instant? = null,
)

data class BloodPlusReturnStatusRequest(
  val status: String? = null,
  val receivedAt: Instant? = null,
)

data class BloodPlusReactionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val issueId: UUID?,
  val reactionType: String?,
  val severity: String,
  val description: String?,
  val status: String,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: BloodPlusReactionReport) =
      BloodPlusReactionDto(
        id = e.id,
        hospitalId = e.hospitalId,
        patientId = e.patientId,
        issueId = e.issueId,
        reactionType = e.reactionType,
        severity = e.severity,
        description = e.description,
        status = e.status,
        reviewedBy = e.reviewedBy,
        reviewedAt = e.reviewedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class BloodPlusReactionRequest(
  val patientId: UUID? = null,
  val issueId: UUID? = null,
  val reactionType: String? = null,
  val severity: String? = null,
  val description: String? = null,
  val status: String? = null,
)

data class BloodPlusReactionStatusRequest(
  val status: String? = null,
  val reviewedBy: UUID? = null,
  val description: String? = null,
)

data class BloodPlusHemovigilanceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val reactionId: UUID?,
  val authorityRef: String?,
  val status: String,
  val submittedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: BloodPlusHemovigilanceReport) =
      BloodPlusHemovigilanceDto(
        id = e.id,
        hospitalId = e.hospitalId,
        reactionId = e.reactionId,
        authorityRef = e.authorityRef,
        status = e.status,
        submittedAt = e.submittedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class BloodPlusHemovigilanceRequest(
  val reactionId: UUID? = null,
  val authorityRef: String? = null,
  val status: String? = null,
)

data class BloodPlusHemovigilanceStatusRequest(
  val status: String? = null,
  val authorityRef: String? = null,
  val submittedAt: Instant? = null,
)

data class BloodPlusEraktkoshDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val submissionType: String,
  val period: String,
  val unitsCount: Int,
  val status: String,
  val submittedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: BloodPlusEraktkoshSubmission) =
      BloodPlusEraktkoshDto(
        id = e.id,
        hospitalId = e.hospitalId,
        submissionType = e.submissionType,
        period = e.period,
        unitsCount = e.unitsCount,
        status = e.status,
        submittedAt = e.submittedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class BloodPlusEraktkoshRequest(
  val submissionType: String? = null,
  val period: String? = null,
  val unitsCount: Int? = null,
  val status: String? = null,
)

data class BloodPlusEraktkoshStatusRequest(
  val status: String? = null,
  val submittedAt: Instant? = null,
)

data class BloodPlusLicenceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val licenceNo: String,
  val validUntil: LocalDate,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: BloodPlusLicenceRegister) =
      BloodPlusLicenceDto(
        id = e.id,
        hospitalId = e.hospitalId,
        licenceNo = e.licenceNo,
        validUntil = e.validUntil,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class BloodPlusLicenceRequest(
  val licenceNo: String? = null,
  val validUntil: LocalDate? = null,
  val status: String? = null,
)

data class BloodPlusLicenceStatusRequest(
  val status: String? = null,
  val validUntil: LocalDate? = null,
)
