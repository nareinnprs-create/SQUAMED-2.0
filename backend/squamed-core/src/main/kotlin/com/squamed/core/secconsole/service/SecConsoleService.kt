package com.squamed.core.secconsole.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.secconsole.api.SecConsoleBreakGlassReviewDto
import com.squamed.core.secconsole.api.SecConsoleBreakGlassReviewRequest
import com.squamed.core.secconsole.api.SecConsoleBreakGlassReviewStatusRequest
import com.squamed.core.secconsole.api.SecConsoleDdosEventDto
import com.squamed.core.secconsole.api.SecConsoleDdosEventRequest
import com.squamed.core.secconsole.api.SecConsoleDdosEventStatusRequest
import com.squamed.core.secconsole.api.SecConsoleForensicsCaseDto
import com.squamed.core.secconsole.api.SecConsoleForensicsCaseRequest
import com.squamed.core.secconsole.api.SecConsoleForensicsCaseStatusRequest
import com.squamed.core.secconsole.api.SecConsoleKeyRotationDto
import com.squamed.core.secconsole.api.SecConsoleKeyRotationRequest
import com.squamed.core.secconsole.api.SecConsoleKeyRotationStatusRequest
import com.squamed.core.secconsole.api.SecConsolePamApprovalDto
import com.squamed.core.secconsole.api.SecConsolePamApprovalRequest
import com.squamed.core.secconsole.api.SecConsolePamApprovalStatusRequest
import com.squamed.core.secconsole.api.SecConsoleRedTeamFindingDto
import com.squamed.core.secconsole.api.SecConsoleRedTeamFindingRequest
import com.squamed.core.secconsole.api.SecConsoleRedTeamFindingStatusRequest
import com.squamed.core.secconsole.api.SecConsoleSbomScanDto
import com.squamed.core.secconsole.api.SecConsoleSbomScanRequest
import com.squamed.core.secconsole.api.SecConsoleSiemAlertDto
import com.squamed.core.secconsole.api.SecConsoleSiemAlertRequest
import com.squamed.core.secconsole.api.SecConsoleSiemAlertStatusRequest
import com.squamed.core.secconsole.api.SecConsoleSocTicketDto
import com.squamed.core.secconsole.api.SecConsoleSocTicketRequest
import com.squamed.core.secconsole.api.SecConsoleSocTicketStatusRequest
import com.squamed.core.secconsole.api.SecConsoleTenantIsolationCheckDto
import com.squamed.core.secconsole.api.SecConsoleTenantIsolationCheckRequest
import com.squamed.core.secconsole.api.SecConsoleVulnerabilityScanDto
import com.squamed.core.secconsole.api.SecConsoleVulnerabilityScanRequest
import com.squamed.core.secconsole.api.SecConsoleWafPolicyDto
import com.squamed.core.secconsole.api.SecConsoleWafPolicyRequest
import com.squamed.core.secconsole.api.SecConsoleWafPolicyStatusRequest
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
import com.squamed.core.secconsole.repository.SecConsoleBreakGlassReviewRepository
import com.squamed.core.secconsole.repository.SecConsoleDdosEventRepository
import com.squamed.core.secconsole.repository.SecConsoleForensicsCaseRepository
import com.squamed.core.secconsole.repository.SecConsoleKeyRotationRepository
import com.squamed.core.secconsole.repository.SecConsolePamApprovalRepository
import com.squamed.core.secconsole.repository.SecConsoleRedTeamFindingRepository
import com.squamed.core.secconsole.repository.SecConsoleSbomScanRepository
import com.squamed.core.secconsole.repository.SecConsoleSiemAlertRepository
import com.squamed.core.secconsole.repository.SecConsoleSocTicketRepository
import com.squamed.core.secconsole.repository.SecConsoleTenantIsolationCheckRepository
import com.squamed.core.secconsole.repository.SecConsoleVulnerabilityScanRepository
import com.squamed.core.secconsole.repository.SecConsoleWafPolicyRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class SecConsoleService(
  private val siemAlertRepository: SecConsoleSiemAlertRepository,
  private val socTicketRepository: SecConsoleSocTicketRepository,
  private val wafPolicyRepository: SecConsoleWafPolicyRepository,
  private val ddosEventRepository: SecConsoleDdosEventRepository,
  private val pamApprovalRepository: SecConsolePamApprovalRepository,
  private val breakGlassReviewRepository: SecConsoleBreakGlassReviewRepository,
  private val sbomScanRepository: SecConsoleSbomScanRepository,
  private val vulnerabilityScanRepository: SecConsoleVulnerabilityScanRepository,
  private val redTeamFindingRepository: SecConsoleRedTeamFindingRepository,
  private val forensicsCaseRepository: SecConsoleForensicsCaseRepository,
  private val keyRotationRepository: SecConsoleKeyRotationRepository,
  private val tenantIsolationCheckRepository: SecConsoleTenantIsolationCheckRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val SEVERITIES = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
    val SIEM_STATUSES = setOf("OPEN", "TRIAGED", "CLOSED")
    val SOC_STATUSES = setOf("OPEN", "INVESTIGATING", "CONTAINED", "CLOSED")
    val WAF_ACTIONS = setOf("BLOCK", "ALLOW", "LOG")
    val WAF_STATUSES = setOf("ACTIVE", "PAUSED")
    val DDOS_STATUSES = setOf("MITIGATED", "ONGOING")
    val PAM_STATUSES = setOf("PENDING", "APPROVED", "REJECTED", "EXPIRED")
    val BREAK_GLASS_STATUSES = setOf("PENDING", "REVIEWED", "ESCALATED")
    val SBOM_STATUSES = setOf("CLEAN", "VULNERABLE", "PATCHED")
    val VULN_SCAN_STATUSES = setOf("COMPLETED", "FAILED")
    val RED_TEAM_STATUSES = setOf("OPEN", "IN_REMEDIATION", "CLOSED")
    val FORENSICS_STATUSES = setOf("OPEN", "CLOSED")
    val KEY_STATUSES = setOf("ACTIVE", "ROTATED", "REVOKED")
    val TENANT_CHECK_RESULTS = setOf("PASS", "FAIL")
  }

  // --- SIEM ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun siemAlerts(
    hospitalId: UUID,
    severity: String?,
    status: String?,
  ): List<SecConsoleSiemAlertDto> {
    val sev = severity?.trim()?.uppercase()?.ifEmpty { null }
    if (sev != null) require(sev in SEVERITIES) { "SECCONSOLE_SIEM_SEVERITY_INVALID" }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SIEM_STATUSES) { "SECCONSOLE_SIEM_STATUS_INVALID" }
    return siemAlertRepository
      .findByHospitalIdOrderByOccurredAtDesc(hospitalId)
      .filter { sev == null || it.severity == sev }
      .filter { st == null || it.status == st }
      .map { SecConsoleSiemAlertDto.from(it) }
  }

  @Transactional
  fun createSiemAlert(
    hospitalId: UUID,
    req: SecConsoleSiemAlertRequest,
  ): SecConsoleSiemAlertDto {
    val source = req.source?.trim().orEmpty()
    require(source.isNotEmpty() && source.length <= 120) { "SECCONSOLE_SIEM_SOURCE_REQUIRED" }
    val alertType = req.alertType?.trim().orEmpty()
    require(alertType.isNotEmpty() && alertType.length <= 120) { "SECCONSOLE_SIEM_TYPE_REQUIRED" }
    val severity =
      req.severity
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(severity in SEVERITIES) { "SECCONSOLE_SIEM_SEVERITY_INVALID" }
    val saved =
      siemAlertRepository.save(
        SecConsoleSiemAlert(
          hospitalId = hospitalId,
          source = source,
          severity = severity,
          alertType = alertType,
          status = "OPEN",
          occurredAt = req.occurredAt ?: Instant.now(),
        ),
      )
    if (severity == "CRITICAL") {
      publishEvent(
        "secconsole.siem_critical",
        "siem_alert",
        saved.id,
        saved.hospitalId,
        mapOf(
          "siemAlertId" to saved.id,
          "source" to saved.source,
          "alertType" to saved.alertType,
          "severity" to saved.severity,
        ),
      )
    }
    return SecConsoleSiemAlertDto.from(saved)
  }

  @Transactional
  fun updateSiemAlertStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecConsoleSiemAlertStatusRequest,
  ): SecConsoleSiemAlertDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SIEM_STATUSES) { "SECCONSOLE_SIEM_STATUS_INVALID" }
    val alert =
      siemAlertRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECCONSOLE_SIEM_NOT_FOUND")
    alert.status = status
    return SecConsoleSiemAlertDto.from(siemAlertRepository.save(alert))
  }

  // --- SOC -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun socTickets(
    hospitalId: UUID,
    severity: String?,
    status: String?,
  ): List<SecConsoleSocTicketDto> {
    val sev = severity?.trim()?.uppercase()?.ifEmpty { null }
    if (sev != null) require(sev in SEVERITIES) { "SECCONSOLE_SOC_SEVERITY_INVALID" }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SOC_STATUSES) { "SECCONSOLE_SOC_STATUS_INVALID" }
    return socTicketRepository
      .findByHospitalIdOrderByOpenedAtDesc(hospitalId)
      .filter { sev == null || it.severity == sev }
      .filter { st == null || it.status == st }
      .map { SecConsoleSocTicketDto.from(it) }
  }

  @Transactional
  fun createSocTicket(
    hospitalId: UUID,
    req: SecConsoleSocTicketRequest,
  ): SecConsoleSocTicketDto {
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "SECCONSOLE_SOC_TITLE_REQUIRED" }
    val severity =
      req.severity
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(severity in SEVERITIES) { "SECCONSOLE_SOC_SEVERITY_INVALID" }
    val saved =
      socTicketRepository.save(
        SecConsoleSocTicket(
          hospitalId = hospitalId,
          title = title,
          severity = severity,
          assignedTo = req.assignedTo,
          status = "OPEN",
          openedAt = req.openedAt ?: Instant.now(),
        ),
      )
    return SecConsoleSocTicketDto.from(saved)
  }

  @Transactional
  fun updateSocTicketStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecConsoleSocTicketStatusRequest,
  ): SecConsoleSocTicketDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SOC_STATUSES) { "SECCONSOLE_SOC_STATUS_INVALID" }
    val ticket =
      socTicketRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECCONSOLE_SOC_NOT_FOUND")
    req.assignedTo?.let { ticket.assignedTo = it }
    ticket.status = status
    ticket.closedAt = if (status == "CLOSED") (ticket.closedAt ?: Instant.now()) else null
    return SecConsoleSocTicketDto.from(socTicketRepository.save(ticket))
  }

  // --- WAF -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun wafPolicies(
    hospitalId: UUID,
    status: String?,
    action: String?,
  ): List<SecConsoleWafPolicyDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in WAF_STATUSES) { "SECCONSOLE_WAF_STATUS_INVALID" }
    val act = action?.trim()?.uppercase()?.ifEmpty { null }
    if (act != null) require(act in WAF_ACTIONS) { "SECCONSOLE_WAF_ACTION_INVALID" }
    return wafPolicyRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { act == null || it.action == act }
      .map { SecConsoleWafPolicyDto.from(it) }
  }

  @Transactional
  fun createWafPolicy(
    hospitalId: UUID,
    req: SecConsoleWafPolicyRequest,
  ): SecConsoleWafPolicyDto {
    val policyName = req.policyName?.trim().orEmpty()
    require(policyName.isNotEmpty() && policyName.length <= 160) { "SECCONSOLE_WAF_NAME_REQUIRED" }
    val action =
      req.action
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(action in WAF_ACTIONS) { "SECCONSOLE_WAF_ACTION_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in WAF_STATUSES) { "SECCONSOLE_WAF_STATUS_INVALID" }
    val saved =
      wafPolicyRepository.save(
        SecConsoleWafPolicy(
          hospitalId = hospitalId,
          policyName = policyName,
          ruleExpression = req.ruleExpression?.trim()?.ifEmpty { null },
          action = action,
          status = status,
        ),
      )
    return SecConsoleWafPolicyDto.from(saved)
  }

  @Transactional
  fun updateWafPolicyStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecConsoleWafPolicyStatusRequest,
  ): SecConsoleWafPolicyDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in WAF_STATUSES) { "SECCONSOLE_WAF_STATUS_INVALID" }
    val policy =
      wafPolicyRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECCONSOLE_WAF_NOT_FOUND")
    policy.status = status
    return SecConsoleWafPolicyDto.from(wafPolicyRepository.save(policy))
  }

  // --- DDoS ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun ddosEvents(
    hospitalId: UUID,
    status: String?,
  ): List<SecConsoleDdosEventDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DDOS_STATUSES) { "SECCONSOLE_DDOS_STATUS_INVALID" }
    return ddosEventRepository
      .findByHospitalIdOrderByOccurredAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecConsoleDdosEventDto.from(it) }
  }

  @Transactional
  fun createDdosEvent(
    hospitalId: UUID,
    req: SecConsoleDdosEventRequest,
  ): SecConsoleDdosEventDto {
    req.peakRps?.let { require(it >= 0) { "SECCONSOLE_DDOS_RPS_INVALID" } }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "MITIGATED"
    require(status in DDOS_STATUSES) { "SECCONSOLE_DDOS_STATUS_INVALID" }
    val saved =
      ddosEventRepository.save(
        SecConsoleDdosEvent(
          hospitalId = hospitalId,
          sourceIp =
            req.sourceIp
              ?.trim()
              ?.take(64)
              ?.ifEmpty { null },
          peakRps = req.peakRps,
          mitigation =
            req.mitigation
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = status,
          occurredAt = req.occurredAt ?: Instant.now(),
        ),
      )
    return SecConsoleDdosEventDto.from(saved)
  }

  @Transactional
  fun updateDdosEventStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecConsoleDdosEventStatusRequest,
  ): SecConsoleDdosEventDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DDOS_STATUSES) { "SECCONSOLE_DDOS_STATUS_INVALID" }
    val event =
      ddosEventRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECCONSOLE_DDOS_NOT_FOUND")
    event.status = status
    return SecConsoleDdosEventDto.from(ddosEventRepository.save(event))
  }

  // --- PAM -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun pamApprovals(
    hospitalId: UUID,
    status: String?,
  ): List<SecConsolePamApprovalDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PAM_STATUSES) { "SECCONSOLE_PAM_STATUS_INVALID" }
    return pamApprovalRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecConsolePamApprovalDto.from(it) }
  }

  @Transactional
  fun createPamApproval(
    hospitalId: UUID,
    req: SecConsolePamApprovalRequest,
  ): SecConsolePamApprovalDto {
    val resourceName = req.resourceName?.trim().orEmpty()
    require(resourceName.isNotEmpty() && resourceName.length <= 200) { "SECCONSOLE_PAM_RESOURCE_REQUIRED" }
    val saved =
      pamApprovalRepository.save(
        SecConsolePamApproval(
          hospitalId = hospitalId,
          userId = req.userId,
          resourceName = resourceName,
          reason = req.reason?.trim()?.ifEmpty { null },
          status = "PENDING",
        ),
      )
    return SecConsolePamApprovalDto.from(saved)
  }

  @Transactional
  fun updatePamApprovalStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecConsolePamApprovalStatusRequest,
  ): SecConsolePamApprovalDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PAM_STATUSES) { "SECCONSOLE_PAM_STATUS_INVALID" }
    val approval =
      pamApprovalRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECCONSOLE_PAM_NOT_FOUND")
    approval.status = status
    if (status == "APPROVED") {
      req.approvedBy?.let { approval.approvedBy = it }
      approval.approvedAt = Instant.now()
    } else {
      approval.approvedBy = null
      approval.approvedAt = null
    }
    val saved = pamApprovalRepository.save(approval)
    if (status == "APPROVED") {
      publishEvent(
        "secconsole.pam_approved",
        "pam_approval",
        saved.id,
        saved.hospitalId,
        mapOf("pamApprovalId" to saved.id, "userId" to saved.userId, "resourceName" to saved.resourceName, "approvedBy" to saved.approvedBy),
      )
    }
    return SecConsolePamApprovalDto.from(saved)
  }

  // --- Break-glass ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun breakGlassReviews(
    hospitalId: UUID,
    status: String?,
  ): List<SecConsoleBreakGlassReviewDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BREAK_GLASS_STATUSES) { "SECCONSOLE_BREAKGLASS_STATUS_INVALID" }
    return breakGlassReviewRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecConsoleBreakGlassReviewDto.from(it) }
  }

  @Transactional
  fun createBreakGlassReview(
    hospitalId: UUID,
    req: SecConsoleBreakGlassReviewRequest,
  ): SecConsoleBreakGlassReviewDto {
    val ref = req.breakGlassRef?.trim().orEmpty()
    require(ref.isNotEmpty() && ref.length <= 120) { "SECCONSOLE_BREAKGLASS_REF_REQUIRED" }
    val saved =
      breakGlassReviewRepository.save(
        SecConsoleBreakGlassReview(
          hospitalId = hospitalId,
          breakGlassRef = ref,
          reviewer =
            req.reviewer
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = "PENDING",
          findings = req.findings?.trim()?.ifEmpty { null },
        ),
      )
    return SecConsoleBreakGlassReviewDto.from(saved)
  }

  @Transactional
  fun updateBreakGlassReviewStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecConsoleBreakGlassReviewStatusRequest,
  ): SecConsoleBreakGlassReviewDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BREAK_GLASS_STATUSES) { "SECCONSOLE_BREAKGLASS_STATUS_INVALID" }
    val review =
      breakGlassReviewRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECCONSOLE_BREAKGLASS_NOT_FOUND")
    req.reviewer?.let { review.reviewer = it.trim().take(160).ifEmpty { null } }
    req.findings?.let { review.findings = it.trim().ifEmpty { null } }
    review.status = status
    review.reviewedAt = if (status == "PENDING") null else Instant.now()
    return SecConsoleBreakGlassReviewDto.from(breakGlassReviewRepository.save(review))
  }

  // --- SBOM ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun sbomScans(
    hospitalId: UUID,
    status: String?,
  ): List<SecConsoleSbomScanDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SBOM_STATUSES) { "SECCONSOLE_SBOM_STATUS_INVALID" }
    return sbomScanRepository
      .findByHospitalIdOrderByScannedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecConsoleSbomScanDto.from(it) }
  }

  @Transactional
  fun createSbomScan(
    hospitalId: UUID,
    req: SecConsoleSbomScanRequest,
  ): SecConsoleSbomScanDto {
    val components = req.componentCount ?: 0
    val vulnerabilities = req.vulnerabilityCount ?: 0
    require(components >= 0) { "SECCONSOLE_SBOM_COMPONENTS_INVALID" }
    require(vulnerabilities >= 0) { "SECCONSOLE_SBOM_VULNS_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
        ?: if (vulnerabilities > 0) "VULNERABLE" else "CLEAN"
    require(status in SBOM_STATUSES) { "SECCONSOLE_SBOM_STATUS_INVALID" }
    val saved =
      sbomScanRepository.save(
        SecConsoleSbomScan(
          hospitalId = hospitalId,
          componentCount = components,
          vulnerabilityCount = vulnerabilities,
          status = status,
          scannedAt = req.scannedAt ?: Instant.now(),
        ),
      )
    return SecConsoleSbomScanDto.from(saved)
  }

  // --- VAPT ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun vulnerabilityScans(
    hospitalId: UUID,
    status: String?,
  ): List<SecConsoleVulnerabilityScanDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in VULN_SCAN_STATUSES) { "SECCONSOLE_VAPT_STATUS_INVALID" }
    return vulnerabilityScanRepository
      .findByHospitalIdOrderByScannedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecConsoleVulnerabilityScanDto.from(it) }
  }

  @Transactional
  fun createVulnerabilityScan(
    hospitalId: UUID,
    req: SecConsoleVulnerabilityScanRequest,
  ): SecConsoleVulnerabilityScanDto {
    val scanType = req.scanType?.trim().orEmpty()
    require(scanType.isNotEmpty() && scanType.length <= 60) { "SECCONSOLE_VAPT_TYPE_REQUIRED" }
    val critical = req.criticalCount ?: 0
    val high = req.highCount ?: 0
    require(critical >= 0 && high >= 0) { "SECCONSOLE_VAPT_COUNTS_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "COMPLETED"
    require(status in VULN_SCAN_STATUSES) { "SECCONSOLE_VAPT_STATUS_INVALID" }
    val saved =
      vulnerabilityScanRepository.save(
        SecConsoleVulnerabilityScan(
          hospitalId = hospitalId,
          scanType = scanType,
          criticalCount = critical,
          highCount = high,
          status = status,
          scannedAt = req.scannedAt ?: Instant.now(),
          reportRef =
            req.reportRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
        ),
      )
    if (critical > 0) {
      publishEvent(
        "secconsole.vapt_critical",
        "vulnerability_scan",
        saved.id,
        saved.hospitalId,
        mapOf("vulnerabilityScanId" to saved.id, "scanType" to saved.scanType, "criticalCount" to saved.criticalCount, "highCount" to saved.highCount),
      )
    }
    return SecConsoleVulnerabilityScanDto.from(saved)
  }

  // --- Red team ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun redTeamFindings(
    hospitalId: UUID,
    severity: String?,
    status: String?,
  ): List<SecConsoleRedTeamFindingDto> {
    val sev = severity?.trim()?.uppercase()?.ifEmpty { null }
    if (sev != null) require(sev in SEVERITIES) { "SECCONSOLE_REDTEAM_SEVERITY_INVALID" }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RED_TEAM_STATUSES) { "SECCONSOLE_REDTEAM_STATUS_INVALID" }
    return redTeamFindingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { sev == null || it.severity == sev }
      .filter { st == null || it.status == st }
      .map { SecConsoleRedTeamFindingDto.from(it) }
  }

  @Transactional
  fun createRedTeamFinding(
    hospitalId: UUID,
    req: SecConsoleRedTeamFindingRequest,
  ): SecConsoleRedTeamFindingDto {
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "SECCONSOLE_REDTEAM_TITLE_REQUIRED" }
    val severity =
      req.severity
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(severity in SEVERITIES) { "SECCONSOLE_REDTEAM_SEVERITY_INVALID" }
    val saved =
      redTeamFindingRepository.save(
        SecConsoleRedTeamFinding(
          hospitalId = hospitalId,
          title = title,
          severity = severity,
          status = "OPEN",
          remediation = req.remediation?.trim()?.ifEmpty { null },
        ),
      )
    return SecConsoleRedTeamFindingDto.from(saved)
  }

  @Transactional
  fun updateRedTeamFindingStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecConsoleRedTeamFindingStatusRequest,
  ): SecConsoleRedTeamFindingDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RED_TEAM_STATUSES) { "SECCONSOLE_REDTEAM_STATUS_INVALID" }
    val finding =
      redTeamFindingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECCONSOLE_REDTEAM_NOT_FOUND")
    req.remediation?.let { finding.remediation = it.trim().ifEmpty { null } }
    finding.status = status
    return SecConsoleRedTeamFindingDto.from(redTeamFindingRepository.save(finding))
  }

  // --- Forensics -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun forensicsCases(
    hospitalId: UUID,
    status: String?,
  ): List<SecConsoleForensicsCaseDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in FORENSICS_STATUSES) { "SECCONSOLE_FORENSICS_STATUS_INVALID" }
    return forensicsCaseRepository
      .findByHospitalIdOrderByOpenedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecConsoleForensicsCaseDto.from(it) }
  }

  @Transactional
  fun createForensicsCase(
    hospitalId: UUID,
    req: SecConsoleForensicsCaseRequest,
  ): SecConsoleForensicsCaseDto {
    val caseName = req.caseName?.trim().orEmpty()
    require(caseName.isNotEmpty() && caseName.length <= 200) { "SECCONSOLE_FORENSICS_NAME_REQUIRED" }
    val saved =
      forensicsCaseRepository.save(
        SecConsoleForensicsCase(
          hospitalId = hospitalId,
          caseName = caseName,
          evidenceRef =
            req.evidenceRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = "OPEN",
          openedAt = req.openedAt ?: Instant.now(),
        ),
      )
    return SecConsoleForensicsCaseDto.from(saved)
  }

  @Transactional
  fun updateForensicsCaseStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecConsoleForensicsCaseStatusRequest,
  ): SecConsoleForensicsCaseDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in FORENSICS_STATUSES) { "SECCONSOLE_FORENSICS_STATUS_INVALID" }
    val case =
      forensicsCaseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECCONSOLE_FORENSICS_NOT_FOUND")
    case.status = status
    case.closedAt = if (status == "CLOSED") (case.closedAt ?: Instant.now()) else null
    return SecConsoleForensicsCaseDto.from(forensicsCaseRepository.save(case))
  }

  // --- Key rotation --------------------------------------------------------
  @Transactional(readOnly = true)
  fun keyRotations(
    hospitalId: UUID,
    status: String?,
  ): List<SecConsoleKeyRotationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in KEY_STATUSES) { "SECCONSOLE_KEY_STATUS_INVALID" }
    return keyRotationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecConsoleKeyRotationDto.from(it) }
  }

  @Transactional
  fun createKeyRotation(
    hospitalId: UUID,
    req: SecConsoleKeyRotationRequest,
  ): SecConsoleKeyRotationDto {
    val alias = req.keyAlias?.trim().orEmpty()
    require(alias.isNotEmpty() && alias.length <= 160) { "SECCONSOLE_KEY_ALIAS_REQUIRED" }
    val saved =
      keyRotationRepository.save(
        SecConsoleKeyRotation(
          hospitalId = hospitalId,
          keyAlias = alias,
          rotationDue = req.rotationDue,
          status = "ACTIVE",
        ),
      )
    return SecConsoleKeyRotationDto.from(saved)
  }

  @Transactional
  fun updateKeyRotationStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecConsoleKeyRotationStatusRequest,
  ): SecConsoleKeyRotationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in KEY_STATUSES) { "SECCONSOLE_KEY_STATUS_INVALID" }
    val key =
      keyRotationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECCONSOLE_KEY_NOT_FOUND")
    key.status = status
    key.rotatedAt = if (status == "ROTATED") Instant.now() else null
    return SecConsoleKeyRotationDto.from(keyRotationRepository.save(key))
  }

  // --- Tenant checks -------------------------------------------------------
  @Transactional(readOnly = true)
  fun tenantChecks(
    hospitalId: UUID,
    result: String?,
  ): List<SecConsoleTenantIsolationCheckDto> {
    val res = result?.trim()?.uppercase()?.ifEmpty { null }
    if (res != null) require(res in TENANT_CHECK_RESULTS) { "SECCONSOLE_TENANT_RESULT_INVALID" }
    return tenantIsolationCheckRepository
      .findByHospitalIdOrderByCheckedAtDesc(hospitalId)
      .filter { res == null || it.result == res }
      .map { SecConsoleTenantIsolationCheckDto.from(it) }
  }

  @Transactional
  fun createTenantCheck(
    hospitalId: UUID,
    req: SecConsoleTenantIsolationCheckRequest,
  ): SecConsoleTenantIsolationCheckDto {
    val checkName = req.checkName?.trim().orEmpty()
    require(checkName.isNotEmpty() && checkName.length <= 160) { "SECCONSOLE_TENANT_CHECK_REQUIRED" }
    val result =
      req.result
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PASS"
    require(result in TENANT_CHECK_RESULTS) { "SECCONSOLE_TENANT_RESULT_INVALID" }
    val saved =
      tenantIsolationCheckRepository.save(
        SecConsoleTenantIsolationCheck(
          hospitalId = hospitalId,
          checkName = checkName,
          result = result,
          details = req.details?.trim()?.ifEmpty { null },
          checkedAt = req.checkedAt ?: Instant.now(),
        ),
      )
    return SecConsoleTenantIsolationCheckDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val today = LocalDate.now()
    val siem = siemAlertRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    val soc = socTicketRepository.findByHospitalIdOrderByOpenedAtDesc(hospitalId)
    val waf = wafPolicyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val ddos = ddosEventRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    val pam = pamApprovalRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val breakGlass = breakGlassReviewRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val sbom = sbomScanRepository.findByHospitalIdOrderByScannedAtDesc(hospitalId)
    val vuln = vulnerabilityScanRepository.findByHospitalIdOrderByScannedAtDesc(hospitalId)
    val redTeam = redTeamFindingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val forensics = forensicsCaseRepository.findByHospitalIdOrderByOpenedAtDesc(hospitalId)
    val keys = keyRotationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val tenantChecks = tenantIsolationCheckRepository.findByHospitalIdOrderByCheckedAtDesc(hospitalId)
    return mapOf(
      "openSiemAlerts" to siem.count { it.status == "OPEN" || it.status == "TRIAGED" },
      "criticalSiemAlerts" to siem.count { it.severity == "CRITICAL" && it.status != "CLOSED" },
      "openSocTickets" to soc.count { it.status != "CLOSED" },
      "activeWafPolicies" to waf.count { it.status == "ACTIVE" },
      "ongoingDdosEvents" to ddos.count { it.status == "ONGOING" },
      "pendingPamApprovals" to pam.count { it.status == "PENDING" },
      "pendingBreakGlassReviews" to breakGlass.count { it.status == "PENDING" },
      "vulnerableSbomScans" to sbom.count { it.status == "VULNERABLE" },
      "criticalVulnerabilities" to vuln.sumOf { it.criticalCount },
      "openRedTeamFindings" to redTeam.count { it.status != "CLOSED" },
      "openForensicsCases" to forensics.count { it.status == "OPEN" },
      "keysDueRotation" to keys.count { it.status == "ACTIVE" && it.rotationDue != null && !it.rotationDue!!.isAfter(today) },
      "failedTenantChecks" to tenantChecks.count { it.result == "FAIL" },
    )
  }

  private fun publishEvent(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "secconsole",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
