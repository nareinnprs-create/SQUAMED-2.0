package com.squamed.core.sandboxrun.repository

import com.squamed.core.sandboxrun.domain.SandboxRunCertificate
import com.squamed.core.sandboxrun.domain.SandboxRunEndpoint
import com.squamed.core.sandboxrun.domain.SandboxRunEvidence
import com.squamed.core.sandboxrun.domain.SandboxRunSchedule
import com.squamed.core.sandboxrun.domain.SandboxRunTestCase
import com.squamed.core.sandboxrun.domain.SandboxRunTestRun
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SandboxRunEndpointRepository : JpaRepository<SandboxRunEndpoint, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SandboxRunEndpoint>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SandboxRunEndpoint?

  fun existsByHospitalIdAndEndpointCode(
    hospitalId: UUID,
    endpointCode: String,
  ): Boolean
}

interface SandboxRunTestCaseRepository : JpaRepository<SandboxRunTestCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SandboxRunTestCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SandboxRunTestCase?

  fun existsByHospitalIdAndCaseCode(
    hospitalId: UUID,
    caseCode: String,
  ): Boolean
}

interface SandboxRunTestRunRepository : JpaRepository<SandboxRunTestRun, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SandboxRunTestRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SandboxRunTestRun?
}

interface SandboxRunEvidenceRepository : JpaRepository<SandboxRunEvidence, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SandboxRunEvidence>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SandboxRunEvidence?
}

interface SandboxRunScheduleRepository : JpaRepository<SandboxRunSchedule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SandboxRunSchedule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SandboxRunSchedule?
}

interface SandboxRunCertificateRepository : JpaRepository<SandboxRunCertificate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SandboxRunCertificate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SandboxRunCertificate?
}
