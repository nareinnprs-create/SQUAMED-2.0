package com.squamed.core.consentcenter.repository

import com.squamed.core.consentcenter.domain.ConsentCenterAuditLog
import com.squamed.core.consentcenter.domain.ConsentCenterEvidence
import com.squamed.core.consentcenter.domain.ConsentCenterRecord
import com.squamed.core.consentcenter.domain.ConsentCenterRequirement
import com.squamed.core.consentcenter.domain.ConsentCenterTemplate
import com.squamed.core.consentcenter.domain.ConsentCenterWithdrawal
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ConsentCenterTemplateRepository : JpaRepository<ConsentCenterTemplate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConsentCenterTemplate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsentCenterTemplate?
}

interface ConsentCenterRecordRepository : JpaRepository<ConsentCenterRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConsentCenterRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsentCenterRecord?
}

interface ConsentCenterEvidenceRepository : JpaRepository<ConsentCenterEvidence, UUID> {
  fun findByHospitalIdOrderByCapturedAtDesc(hospitalId: UUID): List<ConsentCenterEvidence>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsentCenterEvidence?
}

interface ConsentCenterWithdrawalRepository : JpaRepository<ConsentCenterWithdrawal, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConsentCenterWithdrawal>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsentCenterWithdrawal?
}

interface ConsentCenterRequirementRepository : JpaRepository<ConsentCenterRequirement, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ConsentCenterRequirement>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConsentCenterRequirement?
}

interface ConsentCenterAuditLogRepository : JpaRepository<ConsentCenterAuditLog, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<ConsentCenterAuditLog>
}
