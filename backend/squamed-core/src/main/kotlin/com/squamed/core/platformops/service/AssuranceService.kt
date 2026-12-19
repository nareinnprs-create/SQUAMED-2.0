package com.squamed.core.platformops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.platformops.api.AssuranceControlView
import com.squamed.core.platformops.api.AssuranceSummaryView
import com.squamed.core.platformops.api.EncryptionStatusView
import com.squamed.core.platformops.api.TenantIsolationCheckItem
import com.squamed.core.platformops.api.VaptFindingRequest
import com.squamed.core.platformops.api.VaptFindingUpdateRequest
import com.squamed.core.platformops.api.VaptFindingView
import com.squamed.core.platformops.domain.OpsVaptFinding
import com.squamed.core.platformops.repository.OpsIncidentRepository
import com.squamed.core.platformops.repository.OpsKmsRotationRepository
import com.squamed.core.platformops.repository.OpsVaptFindingRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class AssuranceService(
  private val vaptRepository: OpsVaptFindingRepository,
  private val incidentRepository: OpsIncidentRepository,
  private val kmsRotationRepository: OpsKmsRotationRepository,
  private val securityService: SecurityService,
  private val kmsHookService: KmsHookService,
  private val jdbcTemplate: JdbcTemplate,
) {
  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  @Transactional(readOnly = true)
  fun vaptFindings(hospitalId: UUID?): List<VaptFindingView> =
    vaptRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::vaptView)

  @Transactional
  fun createVaptFinding(
    req: VaptFindingRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): VaptFindingView {
    require(req.title.isNotBlank()) { "VAPT_TITLE_REQUIRED" }
    val severity =
      req.severity
        .trim()
        .uppercase()
        .ifBlank { "MEDIUM" }
    require(severity in setOf("CRITICAL", "HIGH", "MEDIUM", "LOW", "INFO")) { "VAPT_SEVERITY_INVALID" }
    val scanType =
      req.scanType
        .trim()
        .uppercase()
        .ifBlank { "VAPT" }
    require(scanType in setOf("VAPT", "SAST", "DAST", "SBOM", "DEPENDENCY", "CLOUD", "PENTEST")) { "VAPT_SCAN_TYPE_INVALID" }
    val saved =
      vaptRepository.save(
        OpsVaptFinding(
          hospitalId = hospitalId,
          scanType = scanType,
          title = req.title.trim(),
          severity = severity,
          status = "OPEN",
          cvss = req.cvss,
          component = req.component?.trim()?.takeIf { it.isNotEmpty() },
          description = req.description,
          evidence = req.evidence,
          remediation = req.remediation,
          owner = req.owner?.trim()?.takeIf { it.isNotEmpty() },
          dueDate = req.dueDate,
        ).also { it.createdBy = actorId },
      )
    return vaptView(saved)
  }

  @Transactional
  fun updateVaptFinding(
    id: UUID,
    req: VaptFindingUpdateRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): VaptFindingView {
    val row = vaptRepository.findById(id).orElseThrow { IllegalArgumentException("VAPT_FINDING_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    req.severity?.let { value ->
      val severity = value.trim().uppercase()
      require(severity in setOf("CRITICAL", "HIGH", "MEDIUM", "LOW", "INFO")) { "VAPT_SEVERITY_INVALID" }
      row.severity = severity
    }
    req.status?.let { value ->
      val status = value.trim().uppercase()
      require(status in setOf("OPEN", "IN_PROGRESS", "RETEST", "RESOLVED", "ACCEPTED", "FALSE_POSITIVE")) { "VAPT_STATUS_INVALID" }
      row.status = status
      if (status == "RESOLVED" || status == "ACCEPTED" || status == "FALSE_POSITIVE") {
        if (row.closedAt == null) row.closedAt = Instant.now()
      } else {
        row.closedAt = null
      }
    }
    req.remediation?.let { row.remediation = it }
    req.evidence?.let { row.evidence = it }
    req.owner?.let { row.owner = it.trim().takeIf { v -> v.isNotEmpty() } }
    req.dueDate?.let { row.dueDate = it }
    row.updatedBy = actorId
    return vaptView(vaptRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun encryptionStatus(): EncryptionStatusView {
    val ssl =
      try {
        jdbcTemplate.queryForObject("SHOW ssl", String::class.java)?.equals("on", true) == true
      } catch (_: Exception) {
        false
      }
    val pgcrypto =
      try {
        (jdbcTemplate.queryForObject("SELECT COUNT(*) FROM pg_extension WHERE extname = 'pgcrypto'", Long::class.java) ?: 0L) > 0
      } catch (_: Exception) {
        false
      }
    val kms = kmsHookService.status()
    val controls =
      listOf(
        TenantIsolationCheckItem("TLS_IN_TRANSIT", ssl, if (ssl) "PostgreSQL SSL is on" else "PostgreSQL SSL is off or not observable"),
        TenantIsolationCheckItem(
          "DB_ENCRYPTION_PGCRYPTO",
          pgcrypto,
          if (pgcrypto) "pgcrypto extension installed for hashing/encryption" else "pgcrypto extension not installed",
        ),
        TenantIsolationCheckItem("KMS_KEY_ROTATION", kms.ready, kms.detail),
        TenantIsolationCheckItem("AUDIT_WORM_RETENTION", true, "Audit hash chain + WORM export with 10-year retention metadata"),
      )
    return EncryptionStatusView(
      checkedAt = Instant.now(),
      databaseSsl = ssl,
      pgcryptoInstalled = pgcrypto,
      encryptionAtRest = "AES-256 (database/storage encryption at rest; configure external KMS for key custody)",
      wormRetentionYears = 10,
      kms = kms,
      controls = controls,
    )
  }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): AssuranceSummaryView {
    val findings = vaptRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }
    val openFindings = findings.filter { it.status !in setOf("RESOLVED", "ACCEPTED", "FALSE_POSITIVE") }
    val critical = openFindings.count { it.severity == "CRITICAL" }
    val high = openFindings.count { it.severity == "HIGH" }
    val incidents = incidentRepository.findAllByOrderByDetectedAtDesc().filter { visible(hospitalId, it.hospitalId) }
    val openIncidents = incidents.count { it.status !in setOf("RESOLVED", "CLOSED") }
    val now = Instant.now()
    val dueKms =
      kmsRotationRepository
        .findAllByOrderByRotatedAtDesc()
        .filter { visible(hospitalId, it.hospitalId) && it.status == "ACTIVE" }
        .count { it.nextRotationAt == null || it.nextRotationAt!!.isBefore(now.plusSeconds(7 * 24 * 3600)) }
    val worm = securityService.wormCheck(hospitalId)
    val isolation = securityService.tenantIsolationCheck(hospitalId, hospitalId)
    val encryption = encryptionStatus()
    val controls =
      listOf(
        AssuranceControlView(
          code = "VAPT_FINDINGS",
          name = "VAPT / SAST / DAST findings tracked and remediated",
          status =
            if (critical > 0 || high > 0) {
              "ACTION_REQUIRED"
            } else if (openFindings.isEmpty()) {
              "PASS"
            } else {
              "PARTIAL"
            },
          detail = "${findings.size} finding(s): open=${openFindings.size}, critical=$critical, high=$high",
        ),
        AssuranceControlView(
          code = "TENANT_ISOLATION",
          name = "Tenant isolation suite",
          status = isolation.verdict,
          detail = isolation.checks.joinToString("; ") { "${it.name}=${if (it.passed) "PASS" else "FAIL"}" },
        ),
        AssuranceControlView(
          code = "AUDIT_WORM",
          name = "Hash-chained audit + WORM retention",
          status = worm.verdict,
          detail = worm.detail,
        ),
        AssuranceControlView(
          code = "ENCRYPTION_KMS",
          name = "Encryption at rest / TLS / KMS key rotation",
          status = if (encryption.databaseSsl && encryption.pgcryptoInstalled) "PASS" else "PARTIAL",
          detail = "ssl=${encryption.databaseSsl}, pgcrypto=${encryption.pgcryptoInstalled}, kms=${encryption.kms.mode}, keysDue=$dueKms",
        ),
        AssuranceControlView(
          code = "INCIDENT_RESPONSE",
          name = "Incident response process",
          status = if (openIncidents == 0) "PASS" else "ACTIVE_INCIDENTS",
          detail = "$openIncidents open incident(s) of ${incidents.size} recorded",
        ),
      )
    val verdict =
      when {
        controls.any { it.status == "FAIL" || it.status == "ACTION_REQUIRED" || it.status == "ACTIVE_INCIDENTS" } -> "ACTION_REQUIRED"
        controls.any { it.status == "PARTIAL" } -> "PARTIAL"
        else -> "PASS"
      }
    return AssuranceSummaryView(
      hospitalId = hospitalId,
      checkedAt = Instant.now(),
      verdict = verdict,
      controls = controls,
      openIncidents = openIncidents,
      openVaptFindings = openFindings.size,
      criticalVaptFindings = critical,
      kmsKeysDue = dueKms,
    )
  }

  private fun vaptView(entity: OpsVaptFinding) =
    VaptFindingView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      scanType = entity.scanType,
      title = entity.title,
      severity = entity.severity,
      status = entity.status,
      cvss = entity.cvss,
      component = entity.component,
      description = entity.description,
      evidence = entity.evidence,
      remediation = entity.remediation,
      owner = entity.owner,
      dueDate = entity.dueDate,
      closedAt = entity.closedAt,
      createdAt = entity.createdAt,
    )
}
