package com.squamed.core.providerops.api

import com.squamed.core.providerops.domain.AbhaOauthSession
import com.squamed.core.providerops.domain.IvrCallRequest
import com.squamed.core.providerops.domain.ProviderAccount
import com.squamed.core.providerops.domain.ProviderCallback
import com.squamed.core.providerops.domain.ProviderMessage
import com.squamed.core.providerops.domain.SendAttempt
import com.squamed.core.providerops.domain.UpiQr
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class ProviderAccountDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val providerType: String,
  val providerName: String,
  val endpointUrl: String?,
  val credentialRef: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProviderAccount) =
      ProviderAccountDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        providerType = entity.providerType,
        providerName = entity.providerName,
        endpointUrl = entity.endpointUrl,
        credentialRef = entity.credentialRef,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ProviderAccountRequest(
  val providerType: String? = null,
  val providerName: String? = null,
  val endpointUrl: String? = null,
  val credentialRef: String? = null,
  val status: String? = null,
)

data class ProviderAccountStatusRequest(
  val status: String? = null,
)

data class ProviderMessageDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val providerAccountId: UUID?,
  val patientId: UUID?,
  val channel: String,
  val templateCode: String?,
  val languageCode: String,
  val recipient: String?,
  val body: String?,
  val status: String,
  val sentAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProviderMessage) =
      ProviderMessageDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        providerAccountId = entity.providerAccountId,
        patientId = entity.patientId,
        channel = entity.channel,
        templateCode = entity.templateCode,
        languageCode = entity.languageCode,
        recipient = entity.recipient,
        body = entity.body,
        status = entity.status,
        sentAt = entity.sentAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ProviderMessageRequest(
  val providerAccountId: UUID? = null,
  val patientId: UUID? = null,
  val channel: String? = null,
  val templateCode: String? = null,
  val languageCode: String? = null,
  val recipient: String? = null,
  val body: String? = null,
)

data class ProviderMessageStatusRequest(
  val status: String? = null,
)

data class SendAttemptDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val messageId: UUID?,
  val attemptNo: Int,
  val responseJson: String?,
  val status: String,
  val attemptedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SendAttempt) =
      SendAttemptDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        messageId = entity.messageId,
        attemptNo = entity.attemptNo,
        responseJson = entity.responseJson,
        status = entity.status,
        attemptedAt = entity.attemptedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SendAttemptRequest(
  val messageId: UUID? = null,
  val attemptNo: Int? = null,
  val responseJson: String? = null,
  val status: String? = null,
  val attemptedAt: Instant? = null,
)

data class SendAttemptStatusRequest(
  val status: String? = null,
  val responseJson: String? = null,
)

data class ProviderCallbackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val providerType: String,
  val callbackRef: String?,
  val payload: String?,
  val status: String,
  val receivedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ProviderCallback) =
      ProviderCallbackDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        providerType = entity.providerType,
        callbackRef = entity.callbackRef,
        payload = entity.payload,
        status = entity.status,
        receivedAt = entity.receivedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ProviderCallbackRequest(
  val providerType: String? = null,
  val callbackRef: String? = null,
  val payload: String? = null,
  val status: String? = null,
)

data class ProviderCallbackStatusRequest(
  val status: String? = null,
)

data class UpiQrDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val invoiceRef: String?,
  val amountInr: BigDecimal,
  val upiUri: String?,
  val status: String,
  val paidAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: UpiQr) =
      UpiQrDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        invoiceRef = entity.invoiceRef,
        amountInr = entity.amountInr,
        upiUri = entity.upiUri,
        status = entity.status,
        paidAt = entity.paidAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class UpiQrRequest(
  val patientId: UUID? = null,
  val invoiceRef: String? = null,
  val amountInr: BigDecimal? = null,
  val upiId: String? = null,
  val payeeName: String? = null,
)

data class UpiQrStatusRequest(
  val status: String? = null,
  val paidAt: Instant? = null,
)

data class AbhaOauthSessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val abhaAddress: String?,
  val stateToken: String?,
  val status: String,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AbhaOauthSession) =
      AbhaOauthSessionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        abhaAddress = entity.abhaAddress,
        stateToken = entity.stateToken,
        status = entity.status,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AbhaOauthSessionRequest(
  val patientId: UUID? = null,
  val abhaAddress: String? = null,
  val stateToken: String? = null,
)

data class AbhaOauthSessionStatusRequest(
  val status: String? = null,
  val abhaAddress: String? = null,
)

data class IvrCallRequestDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val phone: String,
  val languageCode: String,
  val purpose: String?,
  val status: String,
  val calledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: IvrCallRequest) =
      IvrCallRequestDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        phone = entity.phone,
        languageCode = entity.languageCode,
        purpose = entity.purpose,
        status = entity.status,
        calledAt = entity.calledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class IvrCallRequestCreate(
  val patientId: UUID? = null,
  val phone: String? = null,
  val languageCode: String? = null,
  val purpose: String? = null,
)

data class IvrCallStatusRequest(
  val status: String? = null,
)
