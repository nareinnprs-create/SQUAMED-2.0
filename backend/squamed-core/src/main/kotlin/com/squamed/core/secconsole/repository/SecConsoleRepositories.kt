package com.squamed.core.secconsole.repository

import com.squamed.core.secconsole.domain.SecConsoleBreakGlassReview
import com.squamed.core.secconsole.domain.SecConsoleDdosEvent
import com.squamed.core.secconsole.domain.SecConsoleForensicsCase
import com.squamed.core.secconsole.domain.SecConsoleKeyRotation
import com.squamed.core.secconsole.domain.SecConsolePamApproval
import com.squamed.core.secconsole.domain.SecConsoleRedTeamFinding
import com.squamed.core.secconsole.domain.SecConsoleSbomScan
import com.squamed.core.secconsole.domain.SecConsoleSiemAlert
import com.squamed.core.secconsole.domain.SecConsoleSocTicket
import com.squamed.core.secconsole.domain.SecConsoleTenantIsolationCheck
import com.squamed.core.secconsole.domain.SecConsoleVulnerabilityScan
import com.squamed.core.secconsole.domain.SecConsoleWafPolicy
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SecConsoleSiemAlertRepository : JpaRepository<SecConsoleSiemAlert, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<SecConsoleSiemAlert>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecConsoleSiemAlert?
}

interface SecConsoleSocTicketRepository : JpaRepository<SecConsoleSocTicket, UUID> {
  fun findByHospitalIdOrderByOpenedAtDesc(hospitalId: UUID): List<SecConsoleSocTicket>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecConsoleSocTicket?
}

interface SecConsoleWafPolicyRepository : JpaRepository<SecConsoleWafPolicy, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecConsoleWafPolicy>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecConsoleWafPolicy?
}

interface SecConsoleDdosEventRepository : JpaRepository<SecConsoleDdosEvent, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<SecConsoleDdosEvent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecConsoleDdosEvent?
}

interface SecConsolePamApprovalRepository : JpaRepository<SecConsolePamApproval, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecConsolePamApproval>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecConsolePamApproval?
}

interface SecConsoleBreakGlassReviewRepository : JpaRepository<SecConsoleBreakGlassReview, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecConsoleBreakGlassReview>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecConsoleBreakGlassReview?
}

interface SecConsoleSbomScanRepository : JpaRepository<SecConsoleSbomScan, UUID> {
  fun findByHospitalIdOrderByScannedAtDesc(hospitalId: UUID): List<SecConsoleSbomScan>
}

interface SecConsoleVulnerabilityScanRepository : JpaRepository<SecConsoleVulnerabilityScan, UUID> {
  fun findByHospitalIdOrderByScannedAtDesc(hospitalId: UUID): List<SecConsoleVulnerabilityScan>
}

interface SecConsoleRedTeamFindingRepository : JpaRepository<SecConsoleRedTeamFinding, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecConsoleRedTeamFinding>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecConsoleRedTeamFinding?
}

interface SecConsoleForensicsCaseRepository : JpaRepository<SecConsoleForensicsCase, UUID> {
  fun findByHospitalIdOrderByOpenedAtDesc(hospitalId: UUID): List<SecConsoleForensicsCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecConsoleForensicsCase?
}

interface SecConsoleKeyRotationRepository : JpaRepository<SecConsoleKeyRotation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecConsoleKeyRotation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecConsoleKeyRotation?
}

interface SecConsoleTenantIsolationCheckRepository : JpaRepository<SecConsoleTenantIsolationCheck, UUID> {
  fun findByHospitalIdOrderByCheckedAtDesc(hospitalId: UUID): List<SecConsoleTenantIsolationCheck>
}
