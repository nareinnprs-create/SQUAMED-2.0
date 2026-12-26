package com.squamed.core.interopcert.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "interface_inventory", schema = "interopcert")
class InteropCertInterface(
  hospitalId: UUID,
  @Column(name = "interface_code", nullable = false, length = 80)
  var interfaceCode: String,
  @Column(name = "interface_name", nullable = false, length = 160)
  var interfaceName: String,
  @Column(name = "protocol", nullable = false, length = 20)
  var protocol: String,
  @Column(name = "direction", nullable = false, length = 20)
  var direction: String,
  @Column(name = "owner", length = 160)
  var owner: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "credential_reference", schema = "interopcert")
class InteropCertCredentialReference(
  hospitalId: UUID,
  @Column(name = "interface_id")
  var interfaceId: UUID? = null,
  @Column(name = "credential_type", nullable = false, length = 20)
  var credentialType: String,
  @Column(name = "vault_ref", length = 200)
  var vaultRef: String? = null,
  @Column(name = "expires_at")
  var expiresAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "certification_checklist", schema = "interopcert")
class InteropCertChecklistItem(
  hospitalId: UUID,
  @Column(name = "interface_id")
  var interfaceId: UUID? = null,
  @Column(name = "checklist_item", nullable = false, length = 240)
  var checklistItem: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "verified_by")
  var verifiedBy: UUID? = null,
  @Column(name = "verified_at")
  var verifiedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "certification_test", schema = "interopcert")
class InteropCertCertificationTest(
  hospitalId: UUID,
  @Column(name = "interface_id")
  var interfaceId: UUID? = null,
  @Column(name = "test_name", nullable = false, length = 200)
  var testName: String,
  @Column(name = "environment", nullable = false, length = 20)
  var environment: String,
  @Column(name = "result", nullable = false, length = 10)
  var result: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "executed_at", nullable = false)
  var executedAt: Instant = Instant.now(),
  @Column(name = "evidence_ref", length = 240)
  var evidenceRef: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "adapter_certification", schema = "interopcert")
class InteropCertAdapterCertification(
  hospitalId: UUID,
  @Column(name = "interface_code", nullable = false, length = 80)
  var interfaceCode: String,
  @Column(name = "certification_type", nullable = false, length = 80)
  var certificationType: String,
  @Column(name = "certificate_ref", length = 240)
  var certificateRef: String? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "certified_by")
  var certifiedBy: UUID? = null,
  @Column(name = "certified_at")
  var certifiedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "message_replay", schema = "interopcert")
class InteropCertMessageReplay(
  hospitalId: UUID,
  @Column(name = "interface_code", nullable = false, length = 80)
  var interfaceCode: String,
  @Column(name = "message_ref", nullable = false, length = 200)
  var messageRef: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "reconciliation_record", schema = "interopcert")
class InteropCertReconciliationRecord(
  hospitalId: UUID,
  @Column(name = "interface_code", nullable = false, length = 80)
  var interfaceCode: String,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "sent_count", nullable = false)
  var sentCount: Int = 0,
  @Column(name = "received_count", nullable = false)
  var receivedCount: Int = 0,
  @Column(name = "mismatch_count", nullable = false)
  var mismatchCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "reconciled_at")
  var reconciledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rate_limit_policy", schema = "interopcert")
class InteropCertRateLimitPolicy(
  hospitalId: UUID,
  @Column(name = "interface_code", nullable = false, length = 80)
  var interfaceCode: String,
  @Column(name = "limit_per_minute", nullable = false)
  var limitPerMinute: Int,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
