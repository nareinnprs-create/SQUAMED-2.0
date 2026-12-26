package com.squamed.core.interopcert.api

import com.squamed.core.interopcert.domain.InteropCertAdapterCertification
import com.squamed.core.interopcert.domain.InteropCertCertificationTest
import com.squamed.core.interopcert.domain.InteropCertChecklistItem
import com.squamed.core.interopcert.domain.InteropCertCredentialReference
import com.squamed.core.interopcert.domain.InteropCertInterface
import com.squamed.core.interopcert.domain.InteropCertMessageReplay
import com.squamed.core.interopcert.domain.InteropCertRateLimitPolicy
import com.squamed.core.interopcert.domain.InteropCertReconciliationRecord
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class InteropCertInterfaceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val interfaceCode: String,
  val interfaceName: String,
  val protocol: String,
  val direction: String,
  val owner: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InteropCertInterface) =
      InteropCertInterfaceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        interfaceCode = entity.interfaceCode,
        interfaceName = entity.interfaceName,
        protocol = entity.protocol,
        direction = entity.direction,
        owner = entity.owner,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InteropCertInterfaceRequest(
  val interfaceCode: String? = null,
  val interfaceName: String? = null,
  val protocol: String? = null,
  val direction: String? = null,
  val owner: String? = null,
  val status: String? = null,
)

data class InteropCertInterfaceStatusRequest(
  val status: String? = null,
)

data class InteropCertCredentialDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val interfaceId: UUID?,
  val credentialType: String,
  val vaultRef: String?,
  val expiresAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InteropCertCredentialReference) =
      InteropCertCredentialDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        interfaceId = entity.interfaceId,
        credentialType = entity.credentialType,
        vaultRef = entity.vaultRef,
        expiresAt = entity.expiresAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InteropCertCredentialRequest(
  val interfaceId: UUID? = null,
  val credentialType: String? = null,
  val vaultRef: String? = null,
  val expiresAt: Instant? = null,
  val status: String? = null,
)

data class InteropCertCredentialStatusRequest(
  val status: String? = null,
  val expiresAt: Instant? = null,
)

data class InteropCertChecklistDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val interfaceId: UUID?,
  val checklistItem: String,
  val status: String,
  val verifiedBy: UUID?,
  val verifiedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InteropCertChecklistItem) =
      InteropCertChecklistDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        interfaceId = entity.interfaceId,
        checklistItem = entity.checklistItem,
        status = entity.status,
        verifiedBy = entity.verifiedBy,
        verifiedAt = entity.verifiedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InteropCertChecklistRequest(
  val interfaceId: UUID? = null,
  val checklistItem: String? = null,
  val status: String? = null,
)

data class InteropCertChecklistStatusRequest(
  val status: String? = null,
  val verifiedBy: UUID? = null,
)

data class InteropCertTestDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val interfaceId: UUID?,
  val testName: String,
  val environment: String,
  val result: String,
  val status: String,
  val executedAt: Instant?,
  val evidenceRef: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InteropCertCertificationTest) =
      InteropCertTestDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        interfaceId = entity.interfaceId,
        testName = entity.testName,
        environment = entity.environment,
        result = entity.result,
        status = entity.status,
        executedAt = entity.executedAt,
        evidenceRef = entity.evidenceRef,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InteropCertTestRequest(
  val interfaceId: UUID? = null,
  val testName: String? = null,
  val environment: String? = null,
  val result: String? = null,
  val evidenceRef: String? = null,
  val executedAt: Instant? = null,
)

data class InteropCertTestStatusRequest(
  val status: String? = null,
  val result: String? = null,
  val evidenceRef: String? = null,
)

data class InteropCertCertificationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val interfaceCode: String,
  val certificationType: String,
  val certificateRef: String?,
  val validUntil: LocalDate?,
  val status: String,
  val certifiedBy: UUID?,
  val certifiedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InteropCertAdapterCertification) =
      InteropCertCertificationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        interfaceCode = entity.interfaceCode,
        certificationType = entity.certificationType,
        certificateRef = entity.certificateRef,
        validUntil = entity.validUntil,
        status = entity.status,
        certifiedBy = entity.certifiedBy,
        certifiedAt = entity.certifiedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InteropCertCertificationRequest(
  val interfaceCode: String? = null,
  val certificationType: String? = null,
  val certificateRef: String? = null,
  val validUntil: LocalDate? = null,
  val status: String? = null,
)

data class InteropCertCertificationStatusRequest(
  val status: String? = null,
  val certificateRef: String? = null,
  val validUntil: LocalDate? = null,
)

data class InteropCertReplayDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val interfaceCode: String,
  val messageRef: String,
  val status: String,
  val requestedBy: UUID?,
  val requestedAt: Instant?,
  val completedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InteropCertMessageReplay) =
      InteropCertReplayDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        interfaceCode = entity.interfaceCode,
        messageRef = entity.messageRef,
        status = entity.status,
        requestedBy = entity.requestedBy,
        requestedAt = entity.requestedAt,
        completedAt = entity.completedAt,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InteropCertReplayRequest(
  val interfaceCode: String? = null,
  val messageRef: String? = null,
  val notes: String? = null,
)

data class InteropCertReplayStatusRequest(
  val status: String? = null,
  val notes: String? = null,
)

data class InteropCertReconciliationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val interfaceCode: String,
  val period: String,
  val sentCount: Int,
  val receivedCount: Int,
  val mismatchCount: Int,
  val status: String,
  val reconciledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InteropCertReconciliationRecord) =
      InteropCertReconciliationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        interfaceCode = entity.interfaceCode,
        period = entity.period,
        sentCount = entity.sentCount,
        receivedCount = entity.receivedCount,
        mismatchCount = entity.mismatchCount,
        status = entity.status,
        reconciledAt = entity.reconciledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InteropCertReconciliationRequest(
  val interfaceCode: String? = null,
  val period: String? = null,
  val sentCount: Int? = null,
  val receivedCount: Int? = null,
  val mismatchCount: Int? = null,
  val status: String? = null,
)

data class InteropCertReconciliationStatusRequest(
  val status: String? = null,
  val sentCount: Int? = null,
  val receivedCount: Int? = null,
  val mismatchCount: Int? = null,
)

data class InteropCertRateLimitDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val interfaceCode: String,
  val limitPerMinute: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InteropCertRateLimitPolicy) =
      InteropCertRateLimitDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        interfaceCode = entity.interfaceCode,
        limitPerMinute = entity.limitPerMinute,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InteropCertRateLimitRequest(
  val interfaceCode: String? = null,
  val limitPerMinute: Int? = null,
  val status: String? = null,
)

data class InteropCertRateLimitStatusRequest(
  val status: String? = null,
  val limitPerMinute: Int? = null,
)
