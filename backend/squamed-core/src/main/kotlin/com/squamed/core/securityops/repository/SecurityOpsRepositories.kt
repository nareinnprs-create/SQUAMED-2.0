package com.squamed.core.securityops.repository

import com.squamed.core.securityops.domain.AccessReview
import com.squamed.core.securityops.domain.DataResidencyAttestation
import com.squamed.core.securityops.domain.DrDrill
import com.squamed.core.securityops.domain.KeyRotation
import com.squamed.core.securityops.domain.SecurityIncident
import com.squamed.core.securityops.domain.VulnerabilityFinding
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface VulnerabilityFindingRepository : JpaRepository<VulnerabilityFinding, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<VulnerabilityFinding>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<VulnerabilityFinding>
}

interface SecurityIncidentRepository : JpaRepository<SecurityIncident, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<SecurityIncident>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecurityIncident>
}

interface AccessReviewRepository : JpaRepository<AccessReview, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<AccessReview>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AccessReview>
}

interface KeyRotationRepository : JpaRepository<KeyRotation, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<KeyRotation>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<KeyRotation>
}

interface DrDrillRepository : JpaRepository<DrDrill, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<DrDrill>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DrDrill>
}

interface DataResidencyAttestationRepository : JpaRepository<DataResidencyAttestation, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<DataResidencyAttestation>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DataResidencyAttestation>
}
