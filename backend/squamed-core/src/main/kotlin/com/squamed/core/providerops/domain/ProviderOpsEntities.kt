package com.squamed.core.providerops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "provider_account", schema = "providerops")
class ProviderAccount(
  hospitalId: UUID,
  @Column(name = "provider_type", nullable = false, length = 20)
  var providerType: String,
  @Column(name = "provider_name", nullable = false, length = 160)
  var providerName: String,
  @Column(name = "endpoint_url", length = 500)
  var endpointUrl: String? = null,
  @Column(name = "credential_ref", length = 200)
  var credentialRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "provider_message", schema = "providerops")
class ProviderMessage(
  hospitalId: UUID,
  @Column(name = "provider_account_id")
  var providerAccountId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "channel", nullable = false, length = 20)
  var channel: String,
  @Column(name = "template_code", length = 80)
  var templateCode: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "recipient", length = 160)
  var recipient: String? = null,
  @Column(name = "body", columnDefinition = "text")
  var body: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "sent_at")
  var sentAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "send_attempt", schema = "providerops")
class SendAttempt(
  hospitalId: UUID,
  @Column(name = "message_id")
  var messageId: UUID? = null,
  @Column(name = "attempt_no", nullable = false)
  var attemptNo: Int = 1,
  @Column(name = "response_json", columnDefinition = "text")
  var responseJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "attempted_at", nullable = false)
  var attemptedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "provider_callback", schema = "providerops")
class ProviderCallback(
  hospitalId: UUID,
  @Column(name = "provider_type", nullable = false, length = 20)
  var providerType: String,
  @Column(name = "callback_ref", length = 160)
  var callbackRef: String? = null,
  @Column(name = "payload", columnDefinition = "text")
  var payload: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECEIVED",
  @Column(name = "received_at", nullable = false)
  var receivedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "upi_qr", schema = "providerops")
class UpiQr(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "invoice_ref", length = 120)
  var invoiceRef: String? = null,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "upi_uri", length = 500)
  var upiUri: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "GENERATED",
  @Column(name = "paid_at")
  var paidAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "abha_oauth_session", schema = "providerops")
class AbhaOauthSession(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "abha_address", length = 100)
  var abhaAddress: String? = null,
  @Column(name = "state_token", length = 160)
  var stateToken: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "INITIATED",
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ivr_call_request", schema = "providerops")
class IvrCallRequest(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "phone", nullable = false, length = 20)
  var phone: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "purpose", length = 200)
  var purpose: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "called_at")
  var calledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
