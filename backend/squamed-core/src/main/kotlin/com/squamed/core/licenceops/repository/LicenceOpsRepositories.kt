package com.squamed.core.licenceops.repository

import com.squamed.core.licenceops.domain.ComplianceEvidence
import com.squamed.core.licenceops.domain.HospitalLicence
import com.squamed.core.licenceops.domain.InspectionAction
import com.squamed.core.licenceops.domain.InspectionRecord
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface HospitalLicenceRepository : JpaRepository<HospitalLicence, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<HospitalLicence>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HospitalLicence>
}

interface InspectionRecordRepository : JpaRepository<InspectionRecord, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<InspectionRecord>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InspectionRecord>
}

interface InspectionActionRepository : JpaRepository<InspectionAction, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<InspectionAction>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InspectionAction>
}

interface ComplianceEvidenceRepository : JpaRepository<ComplianceEvidence, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<ComplianceEvidence>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ComplianceEvidence>
}
