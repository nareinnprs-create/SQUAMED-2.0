package com.squamed.core.interopcert.repository

import com.squamed.core.interopcert.domain.InteropCertAdapterCertification
import com.squamed.core.interopcert.domain.InteropCertCertificationTest
import com.squamed.core.interopcert.domain.InteropCertChecklistItem
import com.squamed.core.interopcert.domain.InteropCertCredentialReference
import com.squamed.core.interopcert.domain.InteropCertInterface
import com.squamed.core.interopcert.domain.InteropCertMessageReplay
import com.squamed.core.interopcert.domain.InteropCertRateLimitPolicy
import com.squamed.core.interopcert.domain.InteropCertReconciliationRecord
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface InteropCertInterfaceRepository : JpaRepository<InteropCertInterface, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InteropCertInterface>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InteropCertInterface?
}

interface InteropCertCredentialReferenceRepository : JpaRepository<InteropCertCredentialReference, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InteropCertCredentialReference>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InteropCertCredentialReference?
}

interface InteropCertChecklistItemRepository : JpaRepository<InteropCertChecklistItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InteropCertChecklistItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InteropCertChecklistItem?
}

interface InteropCertCertificationTestRepository : JpaRepository<InteropCertCertificationTest, UUID> {
  fun findByHospitalIdOrderByExecutedAtDesc(hospitalId: UUID): List<InteropCertCertificationTest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InteropCertCertificationTest?
}

interface InteropCertAdapterCertificationRepository : JpaRepository<InteropCertAdapterCertification, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InteropCertAdapterCertification>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InteropCertAdapterCertification?
}

interface InteropCertMessageReplayRepository : JpaRepository<InteropCertMessageReplay, UUID> {
  fun findByHospitalIdOrderByRequestedAtDesc(hospitalId: UUID): List<InteropCertMessageReplay>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InteropCertMessageReplay?
}

interface InteropCertReconciliationRecordRepository : JpaRepository<InteropCertReconciliationRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InteropCertReconciliationRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InteropCertReconciliationRecord?
}

interface InteropCertRateLimitPolicyRepository : JpaRepository<InteropCertRateLimitPolicy, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InteropCertRateLimitPolicy>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InteropCertRateLimitPolicy?
}
