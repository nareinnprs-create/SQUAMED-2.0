package com.squamed.core.radiology.api

import com.squamed.core.radiology.domain.DicomConfigRecord
import com.squamed.core.radiology.domain.RadiationDoseRecord
import com.squamed.core.radiology.domain.TeleradiologyAssignment
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class RadiationDoseRequestDto(
  val studyId: UUID? = null,
  val bodyPart: String? = null,
  val doseLengthProduct: BigDecimal? = null,
  val ctdiVol: BigDecimal? = null,
  val doseAreaProduct: BigDecimal? = null,
  val entranceSkinDose: BigDecimal? = null,
  val effectiveDose: BigDecimal? = null,
  val exposureCount: Int? = null,
  val acquisitionDatetime: Instant? = null,
  val notes: String? = null,
)

data class RadiationDoseView(
  val id: UUID?,
  val hospitalId: UUID,
  val orderId: UUID,
  val studyId: UUID?,
  val patientId: UUID,
  val modality: String,
  val bodyPart: String?,
  val doseLengthProduct: BigDecimal?,
  val ctdiVol: BigDecimal?,
  val doseAreaProduct: BigDecimal?,
  val entranceSkinDose: BigDecimal?,
  val effectiveDose: BigDecimal?,
  val exposureCount: Int,
  val acquisitionDatetime: Instant?,
  val recordedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(entity: RadiationDoseRecord) =
      RadiationDoseView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        orderId = entity.orderId,
        studyId = entity.studyId,
        patientId = entity.patientId,
        modality = entity.modality,
        bodyPart = entity.bodyPart,
        doseLengthProduct = entity.doseLengthProduct,
        ctdiVol = entity.ctdiVol,
        doseAreaProduct = entity.doseAreaProduct,
        entranceSkinDose = entity.entranceSkinDose,
        effectiveDose = entity.effectiveDose,
        exposureCount = entity.exposureCount,
        acquisitionDatetime = entity.acquisitionDatetime,
        recordedBy = entity.recordedBy,
        notes = entity.notes,
      )
  }
}

data class RadiationDoseSummaryView(
  val orderId: UUID?,
  val records: Int,
  val totalExposures: Int,
  val totalDoseLengthProduct: BigDecimal,
  val totalDoseAreaProduct: BigDecimal,
  val totalEffectiveDose: BigDecimal,
  val maxEffectiveDose: BigDecimal,
)

data class DicomConfigRequestDto(
  val configType: String,
  val name: String,
  val aeTitle: String,
  val host: String,
  val port: Int,
  val tlsEnabled: Boolean = false,
  val pacsUrl: String? = null,
  val mwlEnabled: Boolean = true,
  val notes: String? = null,
  val isActive: Boolean = true,
  val hospitalId: UUID? = null,
)

data class DicomConfigView(
  val id: UUID?,
  val hospitalId: UUID,
  val configType: String,
  val name: String,
  val aeTitle: String,
  val host: String,
  val port: Int,
  val tlsEnabled: Boolean,
  val pacsUrl: String?,
  val mwlEnabled: Boolean,
  val notes: String?,
  val isActive: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DicomConfigRecord) =
      DicomConfigView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        configType = entity.configType,
        name = entity.name,
        aeTitle = entity.aeTitle,
        host = entity.host,
        port = entity.port,
        tlsEnabled = entity.tlsEnabled,
        pacsUrl = entity.pacsUrl,
        mwlEnabled = entity.mwlEnabled,
        notes = entity.notes,
        isActive = entity.isActive,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TeleradAssignmentRequestDto(
  val assignedTo: UUID,
  val remoteOrganization: String? = null,
  val dueAt: Instant? = null,
  val notes: String? = null,
)

data class TeleradStatusRequestDto(
  val status: String,
  val note: String? = null,
)

data class TeleradAssignmentView(
  val id: UUID?,
  val hospitalId: UUID,
  val orderId: UUID,
  val accession: String?,
  val modality: String?,
  val assignedTo: UUID,
  val assignedBy: UUID?,
  val assignedAt: Instant?,
  val status: String,
  val remoteOrganization: String?,
  val dueAt: Instant?,
  val acceptedAt: Instant?,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val notes: String?,
  val statusNote: String?,
) {
  companion object {
    fun from(
      entity: TeleradiologyAssignment,
      accession: String? = null,
      modality: String? = null,
    ) = TeleradAssignmentView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      orderId = entity.orderId,
      accession = accession,
      modality = modality,
      assignedTo = entity.assignedTo,
      assignedBy = entity.assignedBy,
      assignedAt = entity.assignedAt,
      status = entity.status,
      remoteOrganization = entity.remoteOrganization,
      dueAt = entity.dueAt,
      acceptedAt = entity.acceptedAt,
      startedAt = entity.startedAt,
      completedAt = entity.completedAt,
      notes = entity.notes,
      statusNote = entity.statusNote,
    )
  }
}
