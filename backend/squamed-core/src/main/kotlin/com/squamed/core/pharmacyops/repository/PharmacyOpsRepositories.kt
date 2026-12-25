package com.squamed.core.pharmacyops.repository

import com.squamed.core.pharmacyops.domain.AdrReport
import com.squamed.core.pharmacyops.domain.ControlledSubstanceAudit
import com.squamed.core.pharmacyops.domain.ExpiryQuarantine
import com.squamed.core.pharmacyops.domain.GenericSubstitution
import com.squamed.core.pharmacyops.domain.PharmacyOpsColdChainLog
import com.squamed.core.pharmacyops.domain.PharmacyOpsDrugRecall
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AdrReportRepository : JpaRepository<AdrReport, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AdrReport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdrReport?
}

interface PharmacyOpsDrugRecallRepository : JpaRepository<PharmacyOpsDrugRecall, UUID> {
  fun findByHospitalIdOrderByInitiatedAtDesc(hospitalId: UUID): List<PharmacyOpsDrugRecall>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyOpsDrugRecall?
}

interface ExpiryQuarantineRepository : JpaRepository<ExpiryQuarantine, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ExpiryQuarantine>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ExpiryQuarantine?
}

interface ControlledSubstanceAuditRepository : JpaRepository<ControlledSubstanceAudit, UUID> {
  fun findByHospitalIdOrderByAuditDateDesc(hospitalId: UUID): List<ControlledSubstanceAudit>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ControlledSubstanceAudit?
}

interface GenericSubstitutionRepository : JpaRepository<GenericSubstitution, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<GenericSubstitution>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): GenericSubstitution?
}

interface PharmacyOpsColdChainLogRepository : JpaRepository<PharmacyOpsColdChainLog, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<PharmacyOpsColdChainLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyOpsColdChainLog?
}
