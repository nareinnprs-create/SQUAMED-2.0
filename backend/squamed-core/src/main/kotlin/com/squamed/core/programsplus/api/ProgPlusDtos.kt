package com.squamed.core.programsplus.api

import com.squamed.core.programsplus.domain.ProgPlusAefiRecord
import com.squamed.core.programsplus.domain.ProgPlusHepatitisCase
import com.squamed.core.programsplus.domain.ProgPlusHivIctcRecord
import com.squamed.core.programsplus.domain.ProgPlusHwcVisit
import com.squamed.core.programsplus.domain.ProgPlusNikshaySubmission
import com.squamed.core.programsplus.domain.ProgPlusNppcdScreening
import com.squamed.core.programsplus.domain.ProgPlusOutbreakAlert
import com.squamed.core.programsplus.domain.ProgPlusRabiesCase
import com.squamed.core.programsplus.domain.ProgPlusRareDiseaseCase
import com.squamed.core.programsplus.domain.ProgPlusStiCase
import com.squamed.core.programsplus.domain.ProgPlusTelemanasFollowup
import com.squamed.core.programsplus.domain.ProgPlusVectorBorneCase
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ProgPlusHivIctcDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val testType: String,
  val result: String,
  val linkageStatus: String?,
  val status: String,
  val testedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProgPlusHivIctcRecord) =
      ProgPlusHivIctcDto(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.testType,
        entity.result,
        entity.linkageStatus,
        entity.status,
        entity.testedAt,
        entity.createdAt,
        entity.updatedAt,
      )
  }
}

data class ProgPlusHivIctcRequest(
  val patientId: UUID? = null,
  val testType: String? = null,
  val result: String? = null,
  val linkageStatus: String? = null,
  val status: String? = null,
  val testedAt: Instant? = null,
)

data class ProgPlusHivStatusRequest(
  val status: String? = null,
  val linkageStatus: String? = null,
)

data class ProgPlusVectorDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val disease: String,
  val confirmation: String?,
  val status: String,
  val reportedToIdsp: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProgPlusVectorBorneCase) =
      ProgPlusVectorDto(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.disease,
        entity.confirmation,
        entity.status,
        entity.reportedToIdsp,
        entity.createdAt,
        entity.updatedAt,
      )
  }
}

data class ProgPlusVectorRequest(
  val patientId: UUID? = null,
  val disease: String? = null,
  val confirmation: String? = null,
  val status: String? = null,
  val reportedToIdsp: Boolean? = null,
)

data class ProgPlusVectorStatusRequest(
  val status: String? = null,
  val confirmation: String? = null,
  val reportedToIdsp: Boolean? = null,
)

data class ProgPlusRabiesDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val exposureCategory: String,
  val asvGiven: Boolean,
  val arvGiven: Boolean,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProgPlusRabiesCase) =
      ProgPlusRabiesDto(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.exposureCategory,
        entity.asvGiven,
        entity.arvGiven,
        entity.status,
        entity.createdAt,
        entity.updatedAt,
      )
  }
}

data class ProgPlusRabiesRequest(
  val patientId: UUID? = null,
  val exposureCategory: String? = null,
  val asvGiven: Boolean? = null,
  val arvGiven: Boolean? = null,
  val status: String? = null,
)

data class ProgPlusRabiesStatusRequest(
  val status: String? = null,
  val asvGiven: Boolean? = null,
  val arvGiven: Boolean? = null,
)

data class ProgPlusHepatitisDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val hepatitisType: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProgPlusHepatitisCase) =
      ProgPlusHepatitisDto(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.hepatitisType,
        entity.status,
        entity.createdAt,
        entity.updatedAt,
      )
  }
}

data class ProgPlusHepatitisRequest(
  val patientId: UUID? = null,
  val hepatitisType: String? = null,
  val status: String? = null,
)

data class ProgPlusStiDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val syndrome: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProgPlusStiCase) =
      ProgPlusStiDto(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.syndrome,
        entity.status,
        entity.createdAt,
        entity.updatedAt,
      )
  }
}

data class ProgPlusStiRequest(
  val patientId: UUID? = null,
  val syndrome: String? = null,
  val status: String? = null,
)

data class ProgPlusAefiDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val vaccineCode: String,
  val reaction: String?,
  val severity: String,
  val status: String,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProgPlusAefiRecord) =
      ProgPlusAefiDto(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.vaccineCode,
        entity.reaction,
        entity.severity,
        entity.status,
        entity.reviewedBy,
        entity.reviewedAt,
        entity.createdAt,
        entity.updatedAt,
      )
  }
}

data class ProgPlusAefiRequest(
  val patientId: UUID? = null,
  val vaccineCode: String? = null,
  val reaction: String? = null,
  val severity: String? = null,
  val status: String? = null,
)

data class ProgPlusAefiStatusRequest(
  val status: String? = null,
  val reviewedBy: UUID? = null,
)

data class ProgPlusNppcdDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val hearingScreening: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProgPlusNppcdScreening) =
      ProgPlusNppcdDto(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.hearingScreening,
        entity.status,
        entity.createdAt,
        entity.updatedAt,
      )
  }
}

data class ProgPlusNppcdRequest(
  val patientId: UUID? = null,
  val hearingScreening: String? = null,
  val status: String? = null,
)

data class ProgPlusRareDiseaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val diseaseName: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProgPlusRareDiseaseCase) =
      ProgPlusRareDiseaseDto(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.diseaseName,
        entity.status,
        entity.createdAt,
        entity.updatedAt,
      )
  }
}

data class ProgPlusRareDiseaseRequest(
  val patientId: UUID? = null,
  val diseaseName: String? = null,
  val status: String? = null,
)

data class ProgPlusHwcVisitDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val hwcCode: String,
  val services: String?,
  val visitDate: LocalDate,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProgPlusHwcVisit) =
      ProgPlusHwcVisitDto(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.hwcCode,
        entity.services,
        entity.visitDate,
        entity.status,
        entity.createdAt,
        entity.updatedAt,
      )
  }
}

data class ProgPlusHwcVisitRequest(
  val patientId: UUID? = null,
  val hwcCode: String? = null,
  val services: String? = null,
  val visitDate: LocalDate? = null,
  val status: String? = null,
)

data class ProgPlusNikshayDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val nikshayRef: String?,
  val period: String,
  val status: String,
  val submittedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProgPlusNikshaySubmission) =
      ProgPlusNikshayDto(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.nikshayRef,
        entity.period,
        entity.status,
        entity.submittedAt,
        entity.createdAt,
        entity.updatedAt,
      )
  }
}

data class ProgPlusNikshayRequest(
  val patientId: UUID? = null,
  val nikshayRef: String? = null,
  val period: String? = null,
  val status: String? = null,
  val submittedAt: Instant? = null,
)

data class ProgPlusNikshayStatusRequest(
  val status: String? = null,
  val nikshayRef: String? = null,
  val submittedAt: Instant? = null,
)

data class ProgPlusTelemanasDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val contactDate: LocalDate,
  val outcome: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProgPlusTelemanasFollowup) =
      ProgPlusTelemanasDto(
        entity.id,
        entity.hospitalId,
        entity.patientId,
        entity.contactDate,
        entity.outcome,
        entity.status,
        entity.createdAt,
        entity.updatedAt,
      )
  }
}

data class ProgPlusTelemanasRequest(
  val patientId: UUID? = null,
  val contactDate: LocalDate? = null,
  val outcome: String? = null,
  val status: String? = null,
)

data class ProgPlusTelemanasStatusRequest(
  val status: String? = null,
  val outcome: String? = null,
)

data class ProgPlusOutbreakAlertDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val disease: String,
  val location: String?,
  val casesCount: Int,
  val status: String,
  val reportedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProgPlusOutbreakAlert) =
      ProgPlusOutbreakAlertDto(
        entity.id,
        entity.hospitalId,
        entity.disease,
        entity.location,
        entity.casesCount,
        entity.status,
        entity.reportedAt,
        entity.createdAt,
        entity.updatedAt,
      )
  }
}

data class ProgPlusOutbreakAlertRequest(
  val disease: String? = null,
  val location: String? = null,
  val casesCount: Int? = null,
  val status: String? = null,
  val reportedAt: Instant? = null,
)

data class ProgPlusStatusRequest(
  val status: String? = null,
)
