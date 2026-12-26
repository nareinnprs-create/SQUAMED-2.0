package com.squamed.core.diagnosticsplus.api

import com.squamed.core.diagnosticsplus.domain.DiagPlusContrastConsent
import com.squamed.core.diagnosticsplus.domain.DiagPlusDicomStudyLink
import com.squamed.core.diagnosticsplus.domain.DiagPlusHistopathCase
import com.squamed.core.diagnosticsplus.domain.DiagPlusMicroCulture
import com.squamed.core.diagnosticsplus.domain.DiagPlusMolecularTest
import com.squamed.core.diagnosticsplus.domain.DiagPlusPhlebotomyRound
import com.squamed.core.diagnosticsplus.domain.DiagPlusRadiationDoseRecord
import com.squamed.core.diagnosticsplus.domain.DiagPlusTeleradiologyCase
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class DiagPlusHistopathDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val specimenType: String,
  val accessionNo: String,
  val grossFinding: String?,
  val microscopy: String?,
  val diagnosis: String?,
  val status: String,
  val reportedBy: UUID?,
  val reportedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DiagPlusHistopathCase) =
      DiagPlusHistopathDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        specimenType = entity.specimenType,
        accessionNo = entity.accessionNo,
        grossFinding = entity.grossFinding,
        microscopy = entity.microscopy,
        diagnosis = entity.diagnosis,
        status = entity.status,
        reportedBy = entity.reportedBy,
        reportedAt = entity.reportedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DiagPlusHistopathRequest(
  val patientId: UUID? = null,
  val specimenType: String? = null,
  val accessionNo: String? = null,
  val grossFinding: String? = null,
  val microscopy: String? = null,
  val diagnosis: String? = null,
)

data class DiagPlusHistopathStatusRequest(
  val status: String? = null,
  val grossFinding: String? = null,
  val microscopy: String? = null,
  val diagnosis: String? = null,
  val reportedBy: UUID? = null,
)

data class DiagPlusMicroDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val specimenType: String,
  val organism: String?,
  val sensitivity: String?,
  val status: String,
  val resultAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DiagPlusMicroCulture) =
      DiagPlusMicroDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        specimenType = entity.specimenType,
        organism = entity.organism,
        sensitivity = entity.sensitivity,
        status = entity.status,
        resultAt = entity.resultAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DiagPlusMicroRequest(
  val patientId: UUID? = null,
  val specimenType: String? = null,
  val organism: String? = null,
  val sensitivity: String? = null,
)

data class DiagPlusMicroStatusRequest(
  val status: String? = null,
  val organism: String? = null,
  val sensitivity: String? = null,
)

data class DiagPlusMolecularDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val testCode: String,
  val testName: String,
  val method: String?,
  val result: String?,
  val status: String,
  val resultedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DiagPlusMolecularTest) =
      DiagPlusMolecularDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        testCode = entity.testCode,
        testName = entity.testName,
        method = entity.method,
        result = entity.result,
        status = entity.status,
        resultedAt = entity.resultedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DiagPlusMolecularRequest(
  val patientId: UUID? = null,
  val testCode: String? = null,
  val testName: String? = null,
  val method: String? = null,
  val result: String? = null,
)

data class DiagPlusMolecularStatusRequest(
  val status: String? = null,
  val result: String? = null,
)

data class DiagPlusPhlebotomyDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ward: String,
  val patientId: UUID,
  val collectorId: UUID?,
  val scheduledAt: Instant?,
  val collectedAt: Instant?,
  val samplesCount: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DiagPlusPhlebotomyRound) =
      DiagPlusPhlebotomyDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ward = entity.ward,
        patientId = entity.patientId,
        collectorId = entity.collectorId,
        scheduledAt = entity.scheduledAt,
        collectedAt = entity.collectedAt,
        samplesCount = entity.samplesCount,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DiagPlusPhlebotomyRequest(
  val ward: String? = null,
  val patientId: UUID? = null,
  val collectorId: UUID? = null,
  val scheduledAt: Instant? = null,
  val samplesCount: Int? = null,
)

data class DiagPlusPhlebotomyStatusRequest(
  val status: String? = null,
  val collectedAt: Instant? = null,
  val samplesCount: Int? = null,
)

data class DiagPlusTeleradiologyDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val studyType: String,
  val remoteRadiologist: String?,
  val priority: String,
  val status: String,
  val sentAt: Instant?,
  val reportedAt: Instant?,
  val reportSummary: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DiagPlusTeleradiologyCase) =
      DiagPlusTeleradiologyDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        studyType = entity.studyType,
        remoteRadiologist = entity.remoteRadiologist,
        priority = entity.priority,
        status = entity.status,
        sentAt = entity.sentAt,
        reportedAt = entity.reportedAt,
        reportSummary = entity.reportSummary,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DiagPlusTeleradiologyRequest(
  val patientId: UUID? = null,
  val studyType: String? = null,
  val remoteRadiologist: String? = null,
  val priority: String? = null,
)

data class DiagPlusTeleradiologyStatusRequest(
  val status: String? = null,
  val reportSummary: String? = null,
)

data class DiagPlusRadiationDoseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val modality: String,
  val studyType: String,
  val doseMsv: BigDecimal,
  val bodyPart: String?,
  val aerbReference: String?,
  val status: String,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DiagPlusRadiationDoseRecord) =
      DiagPlusRadiationDoseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        modality = entity.modality,
        studyType = entity.studyType,
        doseMsv = entity.doseMsv,
        bodyPart = entity.bodyPart,
        aerbReference = entity.aerbReference,
        status = entity.status,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DiagPlusRadiationDoseRequest(
  val patientId: UUID? = null,
  val modality: String? = null,
  val studyType: String? = null,
  val doseMsv: BigDecimal? = null,
  val bodyPart: String? = null,
  val aerbReference: String? = null,
)

data class DiagPlusContrastConsentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val studyType: String,
  val contrastAgent: String?,
  val egfr: BigDecimal?,
  val allergyScreened: Boolean,
  val status: String,
  val consentedBy: UUID?,
  val consentedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DiagPlusContrastConsent) =
      DiagPlusContrastConsentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        studyType = entity.studyType,
        contrastAgent = entity.contrastAgent,
        egfr = entity.egfr,
        allergyScreened = entity.allergyScreened,
        status = entity.status,
        consentedBy = entity.consentedBy,
        consentedAt = entity.consentedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DiagPlusContrastConsentRequest(
  val patientId: UUID? = null,
  val studyType: String? = null,
  val contrastAgent: String? = null,
  val egfr: BigDecimal? = null,
  val allergyScreened: Boolean? = null,
)

data class DiagPlusContrastStatusRequest(
  val status: String? = null,
  val consentedBy: UUID? = null,
  val egfr: BigDecimal? = null,
  val allergyScreened: Boolean? = null,
)

data class DiagPlusDicomLinkDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val accessionNo: String,
  val studyUid: String,
  val pacsUrl: String?,
  val modality: String?,
  val status: String,
  val linkedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DiagPlusDicomStudyLink) =
      DiagPlusDicomLinkDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        accessionNo = entity.accessionNo,
        studyUid = entity.studyUid,
        pacsUrl = entity.pacsUrl,
        modality = entity.modality,
        status = entity.status,
        linkedAt = entity.linkedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DiagPlusDicomLinkRequest(
  val patientId: UUID? = null,
  val accessionNo: String? = null,
  val studyUid: String? = null,
  val pacsUrl: String? = null,
  val modality: String? = null,
)
