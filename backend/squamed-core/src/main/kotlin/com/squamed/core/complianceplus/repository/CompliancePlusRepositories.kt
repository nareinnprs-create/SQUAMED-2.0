package com.squamed.core.complianceplus.repository

import com.squamed.core.complianceplus.domain.CompPlusBirthDeathReport
import com.squamed.core.complianceplus.domain.CompPlusComplianceCalendar
import com.squamed.core.complianceplus.domain.CompPlusInspectionEvidence
import com.squamed.core.complianceplus.domain.CompPlusMmCase
import com.squamed.core.complianceplus.domain.CompPlusMtpRecord
import com.squamed.core.complianceplus.domain.CompPlusNabhEvidencePack
import com.squamed.core.complianceplus.domain.CompPlusOutcomeRegistryEntry
import com.squamed.core.complianceplus.domain.CompPlusPcpndtForm
import com.squamed.core.complianceplus.domain.CompPlusPvAdverseEvent
import com.squamed.core.complianceplus.domain.CompPlusRegulatoryAlert
import com.squamed.core.complianceplus.domain.CompPlusRegulatoryRuleVersion
import com.squamed.core.complianceplus.domain.CompPlusStatutorySubmission
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface CompPlusNabhEvidencePackRepository : JpaRepository<CompPlusNabhEvidencePack, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CompPlusNabhEvidencePack>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CompPlusNabhEvidencePack?
}

interface CompPlusComplianceCalendarRepository : JpaRepository<CompPlusComplianceCalendar, UUID> {
  fun findByHospitalIdOrderByDueDateAsc(hospitalId: UUID): List<CompPlusComplianceCalendar>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CompPlusComplianceCalendar?
}

interface CompPlusMmCaseRepository : JpaRepository<CompPlusMmCase, UUID> {
  fun findByHospitalIdOrderByCaseDateDesc(hospitalId: UUID): List<CompPlusMmCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CompPlusMmCase?
}

interface CompPlusOutcomeRegistryEntryRepository : JpaRepository<CompPlusOutcomeRegistryEntry, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<CompPlusOutcomeRegistryEntry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CompPlusOutcomeRegistryEntry?
}

interface CompPlusPvAdverseEventRepository : JpaRepository<CompPlusPvAdverseEvent, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CompPlusPvAdverseEvent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CompPlusPvAdverseEvent?
}

interface CompPlusRegulatoryRuleVersionRepository : JpaRepository<CompPlusRegulatoryRuleVersion, UUID> {
  fun findByHospitalIdOrderByEffectiveFromDesc(hospitalId: UUID): List<CompPlusRegulatoryRuleVersion>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CompPlusRegulatoryRuleVersion?
}

interface CompPlusRegulatoryAlertRepository : JpaRepository<CompPlusRegulatoryAlert, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CompPlusRegulatoryAlert>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CompPlusRegulatoryAlert?
}

interface CompPlusStatutorySubmissionRepository : JpaRepository<CompPlusStatutorySubmission, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CompPlusStatutorySubmission>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CompPlusStatutorySubmission?
}

interface CompPlusPcpndtFormRepository : JpaRepository<CompPlusPcpndtForm, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CompPlusPcpndtForm>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CompPlusPcpndtForm?
}

interface CompPlusMtpRecordRepository : JpaRepository<CompPlusMtpRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CompPlusMtpRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CompPlusMtpRecord?
}

interface CompPlusBirthDeathReportRepository : JpaRepository<CompPlusBirthDeathReport, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CompPlusBirthDeathReport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CompPlusBirthDeathReport?
}

interface CompPlusInspectionEvidenceRepository : JpaRepository<CompPlusInspectionEvidence, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CompPlusInspectionEvidence>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CompPlusInspectionEvidence?
}
