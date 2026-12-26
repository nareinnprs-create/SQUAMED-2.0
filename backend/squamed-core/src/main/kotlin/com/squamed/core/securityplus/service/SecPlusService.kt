package com.squamed.core.securityplus.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.securityplus.api.SecPlusBreachNotificationDto
import com.squamed.core.securityplus.api.SecPlusBreachNotificationRequest
import com.squamed.core.securityplus.api.SecPlusBreachStatusRequest
import com.squamed.core.securityplus.api.SecPlusChaosExperimentDto
import com.squamed.core.securityplus.api.SecPlusChaosExperimentRequest
import com.squamed.core.securityplus.api.SecPlusChaosStatusRequest
import com.squamed.core.securityplus.api.SecPlusImmutableBackupDto
import com.squamed.core.securityplus.api.SecPlusImmutableBackupRequest
import com.squamed.core.securityplus.api.SecPlusIncidentResponseCaseDto
import com.squamed.core.securityplus.api.SecPlusIncidentResponseRequest
import com.squamed.core.securityplus.api.SecPlusIncidentResponseStatusRequest
import com.squamed.core.securityplus.api.SecPlusKeyCustodyRecordDto
import com.squamed.core.securityplus.api.SecPlusKeyCustodyRequest
import com.squamed.core.securityplus.api.SecPlusKeyCustodyStatusRequest
import com.squamed.core.securityplus.api.SecPlusLoadTestRunDto
import com.squamed.core.securityplus.api.SecPlusLoadTestRunRequest
import com.squamed.core.securityplus.api.SecPlusLoadTestStatusRequest
import com.squamed.core.securityplus.api.SecPlusPamCredentialDto
import com.squamed.core.securityplus.api.SecPlusPamCredentialRequest
import com.squamed.core.securityplus.api.SecPlusPamCredentialStatusRequest
import com.squamed.core.securityplus.api.SecPlusRestoreDrillDto
import com.squamed.core.securityplus.api.SecPlusRestoreDrillRequest
import com.squamed.core.securityplus.api.SecPlusRestoreDrillStatusRequest
import com.squamed.core.securityplus.api.SecPlusSbomComponentDto
import com.squamed.core.securityplus.api.SecPlusSbomComponentRequest
import com.squamed.core.securityplus.api.SecPlusSiemEventDto
import com.squamed.core.securityplus.api.SecPlusSiemEventRequest
import com.squamed.core.securityplus.api.SecPlusSocIncidentDto
import com.squamed.core.securityplus.api.SecPlusSocIncidentRequest
import com.squamed.core.securityplus.api.SecPlusSocIncidentStatusRequest
import com.squamed.core.securityplus.api.SecPlusStatusRequest
import com.squamed.core.securityplus.api.SecPlusVaptEngagementDto
import com.squamed.core.securityplus.api.SecPlusVaptEngagementRequest
import com.squamed.core.securityplus.api.SecPlusVaptStatusRequest
import com.squamed.core.securityplus.api.SecPlusWafRuleDto
import com.squamed.core.securityplus.api.SecPlusWafRuleRequest
import com.squamed.core.securityplus.api.SecPlusZeroTrustPolicyDto
import com.squamed.core.securityplus.api.SecPlusZeroTrustPolicyRequest
import com.squamed.core.securityplus.domain.SecPlusBreachNotification
import com.squamed.core.securityplus.domain.SecPlusChaosExperiment
import com.squamed.core.securityplus.domain.SecPlusImmutableBackup
import com.squamed.core.securityplus.domain.SecPlusIncidentResponseCase
import com.squamed.core.securityplus.domain.SecPlusKeyCustodyRecord
import com.squamed.core.securityplus.domain.SecPlusLoadTestRun
import com.squamed.core.securityplus.domain.SecPlusPamCredential
import com.squamed.core.securityplus.domain.SecPlusRestoreDrill
import com.squamed.core.securityplus.domain.SecPlusSbomComponent
import com.squamed.core.securityplus.domain.SecPlusSiemEvent
import com.squamed.core.securityplus.domain.SecPlusSocIncident
import com.squamed.core.securityplus.domain.SecPlusVaptEngagement
import com.squamed.core.securityplus.domain.SecPlusWafRule
import com.squamed.core.securityplus.domain.SecPlusZeroTrustPolicy
import com.squamed.core.securityplus.repository.SecPlusBreachNotificationRepository
import com.squamed.core.securityplus.repository.SecPlusChaosExperimentRepository
import com.squamed.core.securityplus.repository.SecPlusImmutableBackupRepository
import com.squamed.core.securityplus.repository.SecPlusIncidentResponseCaseRepository
import com.squamed.core.securityplus.repository.SecPlusKeyCustodyRecordRepository
import com.squamed.core.securityplus.repository.SecPlusLoadTestRunRepository
import com.squamed.core.securityplus.repository.SecPlusPamCredentialRepository
import com.squamed.core.securityplus.repository.SecPlusRestoreDrillRepository
import com.squamed.core.securityplus.repository.SecPlusSbomComponentRepository
import com.squamed.core.securityplus.repository.SecPlusSiemEventRepository
import com.squamed.core.securityplus.repository.SecPlusSocIncidentRepository
import com.squamed.core.securityplus.repository.SecPlusVaptEngagementRepository
import com.squamed.core.securityplus.repository.SecPlusWafRuleRepository
import com.squamed.core.securityplus.repository.SecPlusZeroTrustPolicyRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class SecPlusService(
  private val zeroTrustPolicyRepository: SecPlusZeroTrustPolicyRepository,
  private val siemEventRepository: SecPlusSiemEventRepository,
  private val socIncidentRepository: SecPlusSocIncidentRepository,
  private val wafRuleRepository: SecPlusWafRuleRepository,
  private val pamCredentialRepository: SecPlusPamCredentialRepository,
  private val immutableBackupRepository: SecPlusImmutableBackupRepository,
  private val restoreDrillRepository: SecPlusRestoreDrillRepository,
  private val loadTestRunRepository: SecPlusLoadTestRunRepository,
  private val chaosExperimentRepository: SecPlusChaosExperimentRepository,
  private val incidentResponseCaseRepository: SecPlusIncidentResponseCaseRepository,
  private val breachNotificationRepository: SecPlusBreachNotificationRepository,
  private val vaptEngagementRepository: SecPlusVaptEngagementRepository,
  private val sbomComponentRepository: SecPlusSbomComponentRepository,
  private val keyCustodyRecordRepository: SecPlusKeyCustodyRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ZERO_TRUST_STATUSES = setOf("ACTIVE", "INACTIVE")
    val SIEM_STATUSES = setOf("OPEN", "TRIAGED", "CLOSED")
    val SOC_STATUSES = setOf("OPEN", "INVESTIGATING", "CONTAINED", "CLOSED")
    val WAF_ACTIONS = setOf("BLOCK", "ALLOW", "LOG")
    val WAF_STATUSES = setOf("ACTIVE", "PAUSED")
    val PAM_STATUSES = setOf("ACTIVE", "ROTATION_DUE", "REVOKED")
    val BACKUP_TYPES = setOf("FULL", "INCREMENTAL")
    val BACKUP_STATUSES = setOf("COMPLETED", "FAILED")
    val RESTORE_STATUSES = setOf("PLANNED", "COMPLETED", "FAILED")
    val LOAD_TEST_STATUSES = setOf("PLANNED", "RUNNING", "PASSED", "FAILED")
    val CHAOS_STATUSES = setOf("PLANNED", "COMPLETED", "FAILED")
    val INCIDENT_STATUSES = setOf("OPEN", "CONTAINED", "RESOLVED", "CLOSED")
    val BREACH_STATUSES = setOf("PENDING", "NOTIFIED", "CLOSED")
    val VAPT_STATUSES = setOf("PLANNED", "IN_PROGRESS", "COMPLETED")
    val SBOM_STATUSES = setOf("CLEAN", "VULNERABLE", "PATCHED")
    val KEY_STATUSES = setOf("ACTIVE", "ROTATED", "REVOKED")

    private fun String?.trimOrNull(): String? = this?.trim()?.ifEmpty { null }

    private fun String?.normalizedStatus(): String = this?.trim()?.uppercase().orEmpty()

    private fun requiredText(
      value: String?,
      max: Int,
      code: String,
    ): String {
      val trimmed = value.trimOrNull() ?: throw IllegalArgumentException(code)
      require(trimmed.length <= max) { code }
      return trimmed
    }

    private fun optionalText(
      value: String?,
      max: Int,
      code: String,
    ): String? {
      val trimmed = value.trimOrNull() ?: return null
      require(trimmed.length <= max) { code }
      return trimmed
    }

    private fun requiredStatus(
      value: String?,
      allowed: Set<String>,
      code: String,
    ): String {
      val status = value.normalizedStatus()
      require(status in allowed) { code }
      return status
    }

    private fun statusOrDefault(
      value: String?,
      allowed: Set<String>,
      code: String,
      default: String,
    ): String = if (value.trimOrNull() == null) default else requiredStatus(value, allowed, code)

    private fun optionalStatusFilter(
      value: String?,
      allowed: Set<String>,
      code: String,
    ): String? {
      val status = value.trimOrNull()?.uppercase() ?: return null
      require(status in allowed) { code }
      return status
    }
  }

  private fun publish(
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
        source = "securityplus",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  // --- Zero trust ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun zeroTrustPolicies(
    hospitalId: UUID,
    status: String?,
  ): List<SecPlusZeroTrustPolicyDto> {
    val st = optionalStatusFilter(status, ZERO_TRUST_STATUSES, "SECPLUS_ZERO_TRUST_STATUS_INVALID")
    return zeroTrustPolicyRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecPlusZeroTrustPolicyDto.from(it) }
  }

  @Transactional
  fun createZeroTrustPolicy(
    hospitalId: UUID,
    req: SecPlusZeroTrustPolicyRequest,
  ): SecPlusZeroTrustPolicyDto {
    val policyName = requiredText(req.policyName, 200, "SECPLUS_ZERO_TRUST_NAME_INVALID")
    val scope = requiredText(req.scope, 255, "SECPLUS_ZERO_TRUST_SCOPE_INVALID")
    val status = statusOrDefault(req.status, ZERO_TRUST_STATUSES, "SECPLUS_ZERO_TRUST_STATUS_INVALID", "ACTIVE")
    val saved =
      zeroTrustPolicyRepository.save(
        SecPlusZeroTrustPolicy(
          hospitalId = hospitalId,
          policyName = policyName,
          scope = scope,
          status = status,
        ),
      )
    return SecPlusZeroTrustPolicyDto.from(saved)
  }

  @Transactional
  fun updateZeroTrustStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecPlusStatusRequest,
  ): SecPlusZeroTrustPolicyDto {
    val status = requiredStatus(req.status, ZERO_TRUST_STATUSES, "SECPLUS_ZERO_TRUST_STATUS_INVALID")
    val policy =
      zeroTrustPolicyRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECPLUS_ZERO_TRUST_NOT_FOUND")
    policy.status = status
    return SecPlusZeroTrustPolicyDto.from(zeroTrustPolicyRepository.save(policy))
  }

  // --- SIEM ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun siemEvents(
    hospitalId: UUID,
    status: String?,
    severity: String?,
  ): List<SecPlusSiemEventDto> {
    val st = optionalStatusFilter(status, SIEM_STATUSES, "SECPLUS_SIEM_STATUS_INVALID")
    val sev = severity.trimOrNull()?.uppercase()
    return siemEventRepository
      .findByHospitalIdOrderByOccurredAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { sev == null || it.severity == sev }
      .map { SecPlusSiemEventDto.from(it) }
  }

  @Transactional
  fun createSiemEvent(
    hospitalId: UUID,
    req: SecPlusSiemEventRequest,
  ): SecPlusSiemEventDto {
    val source = requiredText(req.source, 120, "SECPLUS_SIEM_SOURCE_INVALID")
    val severity = requiredText(req.severity, 20, "SECPLUS_SIEM_SEVERITY_INVALID").uppercase()
    val eventType = requiredText(req.eventType, 120, "SECPLUS_SIEM_EVENT_TYPE_INVALID")
    val saved =
      siemEventRepository.save(
        SecPlusSiemEvent(
          hospitalId = hospitalId,
          source = source,
          severity = severity,
          eventType = eventType,
          status = "OPEN",
          occurredAt = req.occurredAt ?: Instant.now(),
        ),
      )
    if (severity == "CRITICAL") {
      publish(
        eventType = "securityplus.siem_critical",
        entityType = "siem_event",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "siemEventId" to saved.id,
            "source" to saved.source,
            "severity" to saved.severity,
            "eventType" to saved.eventType,
            "occurredAt" to saved.occurredAt,
          ),
      )
    }
    return SecPlusSiemEventDto.from(saved)
  }

  @Transactional
  fun updateSiemStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecPlusStatusRequest,
  ): SecPlusSiemEventDto {
    val status = requiredStatus(req.status, SIEM_STATUSES, "SECPLUS_SIEM_STATUS_INVALID")
    val event =
      siemEventRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECPLUS_SIEM_NOT_FOUND")
    event.status = status
    return SecPlusSiemEventDto.from(siemEventRepository.save(event))
  }

  // --- SOC incidents -------------------------------------------------------
  @Transactional(readOnly = true)
  fun socIncidents(
    hospitalId: UUID,
    status: String?,
  ): List<SecPlusSocIncidentDto> {
    val st = optionalStatusFilter(status, SOC_STATUSES, "SECPLUS_SOC_STATUS_INVALID")
    return socIncidentRepository
      .findByHospitalIdOrderByOpenedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecPlusSocIncidentDto.from(it) }
  }

  @Transactional
  fun createSocIncident(
    hospitalId: UUID,
    req: SecPlusSocIncidentRequest,
  ): SecPlusSocIncidentDto {
    val title = requiredText(req.title, 200, "SECPLUS_SOC_TITLE_INVALID")
    val severity = requiredText(req.severity, 20, "SECPLUS_SOC_SEVERITY_INVALID").uppercase()
    val saved =
      socIncidentRepository.save(
        SecPlusSocIncident(
          hospitalId = hospitalId,
          title = title,
          severity = severity,
          status = "OPEN",
          assignedTo = req.assignedTo,
          openedAt = req.openedAt ?: Instant.now(),
        ),
      )
    return SecPlusSocIncidentDto.from(saved)
  }

  @Transactional
  fun updateSocStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecPlusSocIncidentStatusRequest,
  ): SecPlusSocIncidentDto {
    val status = requiredStatus(req.status, SOC_STATUSES, "SECPLUS_SOC_STATUS_INVALID")
    val incident =
      socIncidentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECPLUS_SOC_NOT_FOUND")
    incident.status = status
    req.assignedTo?.let { incident.assignedTo = it }
    incident.closedAt =
      if (status == "CLOSED") {
        incident.closedAt ?: Instant.now()
      } else {
        null
      }
    return SecPlusSocIncidentDto.from(socIncidentRepository.save(incident))
  }

  // --- WAF -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun wafRules(
    hospitalId: UUID,
    status: String?,
  ): List<SecPlusWafRuleDto> {
    val st = optionalStatusFilter(status, WAF_STATUSES, "SECPLUS_WAF_STATUS_INVALID")
    return wafRuleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecPlusWafRuleDto.from(it) }
  }

  @Transactional
  fun createWafRule(
    hospitalId: UUID,
    req: SecPlusWafRuleRequest,
  ): SecPlusWafRuleDto {
    val ruleName = requiredText(req.ruleName, 200, "SECPLUS_WAF_RULE_NAME_INVALID")
    val pattern = optionalText(req.pattern, 500, "SECPLUS_WAF_PATTERN_INVALID")
    val action = requiredStatus(req.action, WAF_ACTIONS, "SECPLUS_WAF_ACTION_INVALID")
    val status = statusOrDefault(req.status, WAF_STATUSES, "SECPLUS_WAF_STATUS_INVALID", "ACTIVE")
    val saved =
      wafRuleRepository.save(
        SecPlusWafRule(
          hospitalId = hospitalId,
          ruleName = ruleName,
          pattern = pattern,
          action = action,
          status = status,
        ),
      )
    return SecPlusWafRuleDto.from(saved)
  }

  @Transactional
  fun updateWafStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecPlusStatusRequest,
  ): SecPlusWafRuleDto {
    val status = requiredStatus(req.status, WAF_STATUSES, "SECPLUS_WAF_STATUS_INVALID")
    val rule =
      wafRuleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECPLUS_WAF_NOT_FOUND")
    rule.status = status
    return SecPlusWafRuleDto.from(wafRuleRepository.save(rule))
  }

  // --- PAM -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun pamCredentials(
    hospitalId: UUID,
    status: String?,
  ): List<SecPlusPamCredentialDto> {
    val st = optionalStatusFilter(status, PAM_STATUSES, "SECPLUS_PAM_STATUS_INVALID")
    return pamCredentialRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecPlusPamCredentialDto.from(it) }
  }

  @Transactional
  fun createPamCredential(
    hospitalId: UUID,
    req: SecPlusPamCredentialRequest,
  ): SecPlusPamCredentialDto {
    val name = requiredText(req.credentialName, 200, "SECPLUS_PAM_NAME_INVALID")
    val vaultRef = optionalText(req.vaultRef, 255, "SECPLUS_PAM_VAULT_REF_INVALID")
    val status = statusOrDefault(req.status, PAM_STATUSES, "SECPLUS_PAM_STATUS_INVALID", "ACTIVE")
    val saved =
      pamCredentialRepository.save(
        SecPlusPamCredential(
          hospitalId = hospitalId,
          credentialName = name,
          vaultRef = vaultRef,
          rotationDue = req.rotationDue,
          status = status,
        ),
      )
    return SecPlusPamCredentialDto.from(saved)
  }

  @Transactional
  fun updatePamStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecPlusPamCredentialStatusRequest,
  ): SecPlusPamCredentialDto {
    val status = requiredStatus(req.status, PAM_STATUSES, "SECPLUS_PAM_STATUS_INVALID")
    val credential =
      pamCredentialRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECPLUS_PAM_NOT_FOUND")
    credential.status = status
    req.rotationDue?.let { credential.rotationDue = it }
    return SecPlusPamCredentialDto.from(pamCredentialRepository.save(credential))
  }

  // --- Immutable backups ---------------------------------------------------
  @Transactional(readOnly = true)
  fun backups(
    hospitalId: UUID,
    status: String?,
  ): List<SecPlusImmutableBackupDto> {
    val st = optionalStatusFilter(status, BACKUP_STATUSES, "SECPLUS_BACKUP_STATUS_INVALID")
    return immutableBackupRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecPlusImmutableBackupDto.from(it) }
  }

  @Transactional
  fun createBackup(
    hospitalId: UUID,
    req: SecPlusImmutableBackupRequest,
  ): SecPlusImmutableBackupDto {
    val backupRef = requiredText(req.backupRef, 200, "SECPLUS_BACKUP_REF_INVALID")
    val backupType = requiredStatus(req.backupType, BACKUP_TYPES, "SECPLUS_BACKUP_TYPE_INVALID")
    val status = statusOrDefault(req.status, BACKUP_STATUSES, "SECPLUS_BACKUP_STATUS_INVALID", "COMPLETED")
    val saved =
      immutableBackupRepository.save(
        SecPlusImmutableBackup(
          hospitalId = hospitalId,
          backupRef = backupRef,
          backupType = backupType,
          immutabilityUntil = req.immutabilityUntil,
          status = status,
          completedAt = req.completedAt ?: Instant.now(),
        ),
      )
    return SecPlusImmutableBackupDto.from(saved)
  }

  @Transactional
  fun updateBackupStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecPlusStatusRequest,
  ): SecPlusImmutableBackupDto {
    val status = requiredStatus(req.status, BACKUP_STATUSES, "SECPLUS_BACKUP_STATUS_INVALID")
    val backup =
      immutableBackupRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECPLUS_BACKUP_NOT_FOUND")
    backup.status = status
    return SecPlusImmutableBackupDto.from(immutableBackupRepository.save(backup))
  }

  // --- Restore drills ------------------------------------------------------
  @Transactional(readOnly = true)
  fun restoreDrills(
    hospitalId: UUID,
    status: String?,
  ): List<SecPlusRestoreDrillDto> {
    val st = optionalStatusFilter(status, RESTORE_STATUSES, "SECPLUS_RESTORE_STATUS_INVALID")
    return restoreDrillRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecPlusRestoreDrillDto.from(it) }
  }

  @Transactional
  fun createRestoreDrill(
    hospitalId: UUID,
    req: SecPlusRestoreDrillRequest,
  ): SecPlusRestoreDrillDto {
    req.backupId?.let { findBackup(hospitalId, it) }
    validateDrillMetrics(req.rpoMinutes, req.rtoMinutes)
    val status = statusOrDefault(req.status, RESTORE_STATUSES, "SECPLUS_RESTORE_STATUS_INVALID", "PLANNED")
    val now = Instant.now()
    val saved =
      restoreDrillRepository.save(
        SecPlusRestoreDrill(
          hospitalId = hospitalId,
          backupId = req.backupId,
          rpoMinutes = req.rpoMinutes,
          rtoMinutes = req.rtoMinutes,
          status = status,
          executedAt = req.executedAt ?: if (status == "COMPLETED" || status == "FAILED") now else null,
          evidenceRef = optionalText(req.evidenceRef, 255, "SECPLUS_RESTORE_EVIDENCE_INVALID"),
        ),
      )
    if (status == "COMPLETED") publishRestoreCompleted(saved)
    return SecPlusRestoreDrillDto.from(saved)
  }

  @Transactional
  fun updateRestoreStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecPlusRestoreDrillStatusRequest,
  ): SecPlusRestoreDrillDto {
    val status = requiredStatus(req.status, RESTORE_STATUSES, "SECPLUS_RESTORE_STATUS_INVALID")
    validateDrillMetrics(req.rpoMinutes, req.rtoMinutes)
    val drill =
      restoreDrillRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECPLUS_RESTORE_NOT_FOUND")
    val wasCompleted = drill.status == "COMPLETED"
    drill.status = status
    req.rpoMinutes?.let { drill.rpoMinutes = it }
    req.rtoMinutes?.let { drill.rtoMinutes = it }
    req.evidenceRef?.let { drill.evidenceRef = optionalText(it, 255, "SECPLUS_RESTORE_EVIDENCE_INVALID") }
    drill.executedAt =
      when (status) {
        "COMPLETED", "FAILED" -> req.executedAt ?: drill.executedAt ?: Instant.now()
        else -> req.executedAt
      }
    val saved = restoreDrillRepository.save(drill)
    if (status == "COMPLETED" && !wasCompleted) publishRestoreCompleted(saved)
    return SecPlusRestoreDrillDto.from(saved)
  }

  private fun publishRestoreCompleted(drill: SecPlusRestoreDrill) {
    publish(
      eventType = "securityplus.restore_drill_completed",
      entityType = "restore_drill",
      entityId = drill.id,
      hospitalId = drill.hospitalId,
      payload =
        mapOf(
          "restoreDrillId" to drill.id,
          "backupId" to drill.backupId,
          "rpoMinutes" to drill.rpoMinutes,
          "rtoMinutes" to drill.rtoMinutes,
          "evidenceRef" to drill.evidenceRef,
        ),
    )
  }

  private fun validateDrillMetrics(
    rpoMinutes: Int?,
    rtoMinutes: Int?,
  ) {
    require(rpoMinutes == null || rpoMinutes >= 0) { "SECPLUS_RESTORE_RPO_INVALID" }
    require(rtoMinutes == null || rtoMinutes >= 0) { "SECPLUS_RESTORE_RTO_INVALID" }
  }

  private fun findBackup(
    hospitalId: UUID,
    backupId: UUID,
  ): SecPlusImmutableBackup =
    immutableBackupRepository.findByIdAndHospitalId(backupId, hospitalId)
      ?: throw IllegalArgumentException("SECPLUS_BACKUP_NOT_FOUND")

  // --- Load tests ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun loadTests(
    hospitalId: UUID,
    status: String?,
  ): List<SecPlusLoadTestRunDto> {
    val st = optionalStatusFilter(status, LOAD_TEST_STATUSES, "SECPLUS_LOAD_TEST_STATUS_INVALID")
    return loadTestRunRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecPlusLoadTestRunDto.from(it) }
  }

  @Transactional
  fun createLoadTest(
    hospitalId: UUID,
    req: SecPlusLoadTestRunRequest,
  ): SecPlusLoadTestRunDto {
    val scenario = requiredText(req.scenario, 200, "SECPLUS_LOAD_TEST_SCENARIO_INVALID")
    val virtualUsers = req.virtualUsers ?: throw IllegalArgumentException("SECPLUS_LOAD_TEST_USERS_REQUIRED")
    require(virtualUsers > 0) { "SECPLUS_LOAD_TEST_USERS_INVALID" }
    validateLoadMetrics(req.p95Ms, req.errorPct)
    val status = statusOrDefault(req.status, LOAD_TEST_STATUSES, "SECPLUS_LOAD_TEST_STATUS_INVALID", "PLANNED")
    val saved =
      loadTestRunRepository.save(
        SecPlusLoadTestRun(
          hospitalId = hospitalId,
          scenario = scenario,
          virtualUsers = virtualUsers,
          p95Ms = req.p95Ms,
          errorPct = req.errorPct,
          status = status,
          executedAt = req.executedAt ?: if (status == "RUNNING" || status == "PASSED" || status == "FAILED") Instant.now() else null,
        ),
      )
    return SecPlusLoadTestRunDto.from(saved)
  }

  @Transactional
  fun updateLoadTestStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecPlusLoadTestStatusRequest,
  ): SecPlusLoadTestRunDto {
    val status = requiredStatus(req.status, LOAD_TEST_STATUSES, "SECPLUS_LOAD_TEST_STATUS_INVALID")
    validateLoadMetrics(req.p95Ms, req.errorPct)
    val run =
      loadTestRunRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECPLUS_LOAD_TEST_NOT_FOUND")
    run.status = status
    req.p95Ms?.let { run.p95Ms = it }
    req.errorPct?.let { run.errorPct = it }
    run.executedAt =
      when (status) {
        "PLANNED" -> req.executedAt
        else -> req.executedAt ?: run.executedAt ?: Instant.now()
      }
    return SecPlusLoadTestRunDto.from(loadTestRunRepository.save(run))
  }

  private fun validateLoadMetrics(
    p95Ms: Int?,
    errorPct: BigDecimal?,
  ) {
    require(p95Ms == null || p95Ms >= 0) { "SECPLUS_LOAD_TEST_P95_INVALID" }
    require(errorPct == null || (errorPct >= BigDecimal.ZERO && errorPct <= BigDecimal("100"))) {
      "SECPLUS_LOAD_TEST_ERROR_PCT_INVALID"
    }
  }

  // --- Chaos experiments ---------------------------------------------------
  @Transactional(readOnly = true)
  fun chaosExperiments(
    hospitalId: UUID,
    status: String?,
  ): List<SecPlusChaosExperimentDto> {
    val st = optionalStatusFilter(status, CHAOS_STATUSES, "SECPLUS_CHAOS_STATUS_INVALID")
    return chaosExperimentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecPlusChaosExperimentDto.from(it) }
  }

  @Transactional
  fun createChaosExperiment(
    hospitalId: UUID,
    req: SecPlusChaosExperimentRequest,
  ): SecPlusChaosExperimentDto {
    val name = requiredText(req.experimentName, 200, "SECPLUS_CHAOS_NAME_INVALID")
    val target = requiredText(req.targetComponent, 200, "SECPLUS_CHAOS_TARGET_INVALID")
    val status = statusOrDefault(req.status, CHAOS_STATUSES, "SECPLUS_CHAOS_STATUS_INVALID", "PLANNED")
    val saved =
      chaosExperimentRepository.save(
        SecPlusChaosExperiment(
          hospitalId = hospitalId,
          experimentName = name,
          targetComponent = target,
          status = status,
          result = optionalText(req.result, 400, "SECPLUS_CHAOS_RESULT_INVALID"),
          executedAt = req.executedAt ?: if (status == "COMPLETED" || status == "FAILED") Instant.now() else null,
        ),
      )
    return SecPlusChaosExperimentDto.from(saved)
  }

  @Transactional
  fun updateChaosStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecPlusChaosStatusRequest,
  ): SecPlusChaosExperimentDto {
    val status = requiredStatus(req.status, CHAOS_STATUSES, "SECPLUS_CHAOS_STATUS_INVALID")
    val experiment =
      chaosExperimentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECPLUS_CHAOS_NOT_FOUND")
    experiment.status = status
    req.result?.let { experiment.result = optionalText(it, 400, "SECPLUS_CHAOS_RESULT_INVALID") }
    experiment.executedAt =
      when (status) {
        "PLANNED" -> req.executedAt
        else -> req.executedAt ?: experiment.executedAt ?: Instant.now()
      }
    return SecPlusChaosExperimentDto.from(chaosExperimentRepository.save(experiment))
  }

  // --- Incident response ---------------------------------------------------
  @Transactional(readOnly = true)
  fun incidentResponseCases(
    hospitalId: UUID,
    status: String?,
  ): List<SecPlusIncidentResponseCaseDto> {
    val st = optionalStatusFilter(status, INCIDENT_STATUSES, "SECPLUS_INCIDENT_STATUS_INVALID")
    return incidentResponseCaseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecPlusIncidentResponseCaseDto.from(it) }
  }

  @Transactional
  fun createIncidentResponse(
    hospitalId: UUID,
    req: SecPlusIncidentResponseRequest,
  ): SecPlusIncidentResponseCaseDto {
    val incidentType = requiredText(req.incidentType, 80, "SECPLUS_INCIDENT_TYPE_INVALID")
    val severity = requiredText(req.severity, 20, "SECPLUS_INCIDENT_SEVERITY_INVALID").uppercase()
    val status = statusOrDefault(req.status, INCIDENT_STATUSES, "SECPLUS_INCIDENT_STATUS_INVALID", "OPEN")
    val saved =
      incidentResponseCaseRepository.save(
        SecPlusIncidentResponseCase(
          hospitalId = hospitalId,
          incidentType = incidentType,
          severity = severity,
          status = status,
          notifiedAt = req.notifiedAt,
          closedAt = if (status == "CLOSED") Instant.now() else null,
        ),
      )
    publish(
      eventType = "securityplus.incident_opened",
      entityType = "incident_response_case",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "caseId" to saved.id,
          "incidentType" to saved.incidentType,
          "severity" to saved.severity,
          "status" to saved.status,
        ),
    )
    return SecPlusIncidentResponseCaseDto.from(saved)
  }

  @Transactional
  fun updateIncidentResponseStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecPlusIncidentResponseStatusRequest,
  ): SecPlusIncidentResponseCaseDto {
    val status = requiredStatus(req.status, INCIDENT_STATUSES, "SECPLUS_INCIDENT_STATUS_INVALID")
    val case =
      incidentResponseCaseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECPLUS_INCIDENT_NOT_FOUND")
    case.status = status
    req.notifiedAt?.let { case.notifiedAt = it }
    case.closedAt =
      if (status == "CLOSED") {
        case.closedAt ?: Instant.now()
      } else {
        null
      }
    return SecPlusIncidentResponseCaseDto.from(incidentResponseCaseRepository.save(case))
  }

  // --- Breach notifications ------------------------------------------------
  @Transactional(readOnly = true)
  fun breachNotifications(
    hospitalId: UUID,
    status: String?,
  ): List<SecPlusBreachNotificationDto> {
    val st = optionalStatusFilter(status, BREACH_STATUSES, "SECPLUS_BREACH_STATUS_INVALID")
    return breachNotificationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecPlusBreachNotificationDto.from(it) }
  }

  @Transactional
  fun createBreachNotification(
    hospitalId: UUID,
    req: SecPlusBreachNotificationRequest,
  ): SecPlusBreachNotificationDto {
    req.caseId?.let { findIncidentCase(hospitalId, it) }
    val status = statusOrDefault(req.status, BREACH_STATUSES, "SECPLUS_BREACH_STATUS_INVALID", "PENDING")
    val saved =
      breachNotificationRepository.save(
        SecPlusBreachNotification(
          hospitalId = hospitalId,
          caseId = req.caseId,
          authority = optionalText(req.authority, 160, "SECPLUS_BREACH_AUTHORITY_INVALID"),
          notifiedAt = if (status == "NOTIFIED") req.notifiedAt ?: Instant.now() else req.notifiedAt,
          status = status,
        ),
      )
    return SecPlusBreachNotificationDto.from(saved)
  }

  @Transactional
  fun updateBreachStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecPlusBreachStatusRequest,
  ): SecPlusBreachNotificationDto {
    val status = requiredStatus(req.status, BREACH_STATUSES, "SECPLUS_BREACH_STATUS_INVALID")
    val notification =
      breachNotificationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECPLUS_BREACH_NOT_FOUND")
    notification.status = status
    req.authority?.let { notification.authority = optionalText(it, 160, "SECPLUS_BREACH_AUTHORITY_INVALID") }
    if (status == "NOTIFIED") {
      notification.notifiedAt = req.notifiedAt ?: notification.notifiedAt ?: Instant.now()
    } else if (req.notifiedAt != null) {
      notification.notifiedAt = req.notifiedAt
    }
    return SecPlusBreachNotificationDto.from(breachNotificationRepository.save(notification))
  }

  private fun findIncidentCase(
    hospitalId: UUID,
    caseId: UUID,
  ): SecPlusIncidentResponseCase =
    incidentResponseCaseRepository.findByIdAndHospitalId(caseId, hospitalId)
      ?: throw IllegalArgumentException("SECPLUS_INCIDENT_NOT_FOUND")

  // --- VAPT ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun vaptEngagements(
    hospitalId: UUID,
    status: String?,
  ): List<SecPlusVaptEngagementDto> {
    val st = optionalStatusFilter(status, VAPT_STATUSES, "SECPLUS_VAPT_STATUS_INVALID")
    return vaptEngagementRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecPlusVaptEngagementDto.from(it) }
  }

  @Transactional
  fun createVaptEngagement(
    hospitalId: UUID,
    req: SecPlusVaptEngagementRequest,
  ): SecPlusVaptEngagementDto {
    val vendorName = requiredText(req.vendorName, 200, "SECPLUS_VAPT_VENDOR_INVALID")
    val scope = optionalText(req.scope, 4000, "SECPLUS_VAPT_SCOPE_INVALID")
    val status = statusOrDefault(req.status, VAPT_STATUSES, "SECPLUS_VAPT_STATUS_INVALID", "PLANNED")
    val saved =
      vaptEngagementRepository.save(
        SecPlusVaptEngagement(
          hospitalId = hospitalId,
          vendorName = vendorName,
          scope = scope,
          status = status,
          reportRef = optionalText(req.reportRef, 255, "SECPLUS_VAPT_REPORT_REF_INVALID"),
          completedAt = req.completedAt ?: if (status == "COMPLETED") Instant.now() else null,
        ),
      )
    if (status == "COMPLETED") publishVaptCompleted(saved)
    return SecPlusVaptEngagementDto.from(saved)
  }

  @Transactional
  fun updateVaptStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecPlusVaptStatusRequest,
  ): SecPlusVaptEngagementDto {
    val status = requiredStatus(req.status, VAPT_STATUSES, "SECPLUS_VAPT_STATUS_INVALID")
    val engagement =
      vaptEngagementRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECPLUS_VAPT_NOT_FOUND")
    val wasCompleted = engagement.status == "COMPLETED"
    engagement.status = status
    req.reportRef?.let { engagement.reportRef = optionalText(it, 255, "SECPLUS_VAPT_REPORT_REF_INVALID") }
    engagement.completedAt =
      when (status) {
        "COMPLETED" -> req.completedAt ?: engagement.completedAt ?: Instant.now()
        else -> req.completedAt
      }
    val saved = vaptEngagementRepository.save(engagement)
    if (status == "COMPLETED" && !wasCompleted) publishVaptCompleted(saved)
    return SecPlusVaptEngagementDto.from(saved)
  }

  private fun publishVaptCompleted(engagement: SecPlusVaptEngagement) {
    publish(
      eventType = "securityplus.vapt_completed",
      entityType = "vapt_engagement",
      entityId = engagement.id,
      hospitalId = engagement.hospitalId,
      payload =
        mapOf(
          "vaptId" to engagement.id,
          "vendorName" to engagement.vendorName,
          "reportRef" to engagement.reportRef,
          "completedAt" to engagement.completedAt,
        ),
    )
  }

  // --- SBOM ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun sbomComponents(
    hospitalId: UUID,
    status: String?,
  ): List<SecPlusSbomComponentDto> {
    val st = optionalStatusFilter(status, SBOM_STATUSES, "SECPLUS_SBOM_STATUS_INVALID")
    return sbomComponentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.vulnerabilityStatus == st }
      .map { SecPlusSbomComponentDto.from(it) }
  }

  @Transactional
  fun createSbomComponent(
    hospitalId: UUID,
    req: SecPlusSbomComponentRequest,
  ): SecPlusSbomComponentDto {
    val componentName = requiredText(req.componentName, 200, "SECPLUS_SBOM_COMPONENT_INVALID")
    val version = requiredText(req.version, 60, "SECPLUS_SBOM_VERSION_INVALID")
    val license = optionalText(req.license, 120, "SECPLUS_SBOM_LICENSE_INVALID")
    val status = statusOrDefault(req.vulnerabilityStatus, SBOM_STATUSES, "SECPLUS_SBOM_STATUS_INVALID", "CLEAN")
    val saved =
      sbomComponentRepository.save(
        SecPlusSbomComponent(
          hospitalId = hospitalId,
          componentName = componentName,
          componentVersion = version,
          license = license,
          vulnerabilityStatus = status,
        ),
      )
    return SecPlusSbomComponentDto.from(saved)
  }

  // --- Key custody ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun keyCustodyRecords(
    hospitalId: UUID,
    status: String?,
  ): List<SecPlusKeyCustodyRecordDto> {
    val st = optionalStatusFilter(status, KEY_STATUSES, "SECPLUS_KEY_STATUS_INVALID")
    return keyCustodyRecordRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SecPlusKeyCustodyRecordDto.from(it) }
  }

  @Transactional
  fun createKeyCustodyRecord(
    hospitalId: UUID,
    req: SecPlusKeyCustodyRequest,
  ): SecPlusKeyCustodyRecordDto {
    val keyAlias = requiredText(req.keyAlias, 200, "SECPLUS_KEY_ALIAS_INVALID")
    val custodian = optionalText(req.custodian, 160, "SECPLUS_KEY_CUSTODIAN_INVALID")
    val status = statusOrDefault(req.status, KEY_STATUSES, "SECPLUS_KEY_STATUS_INVALID", "ACTIVE")
    val saved =
      keyCustodyRecordRepository.save(
        SecPlusKeyCustodyRecord(
          hospitalId = hospitalId,
          keyAlias = keyAlias,
          custodian = custodian,
          rotationDue = req.rotationDue,
          status = status,
        ),
      )
    return SecPlusKeyCustodyRecordDto.from(saved)
  }

  @Transactional
  fun updateKeyCustodyStatus(
    id: UUID,
    hospitalId: UUID,
    req: SecPlusKeyCustodyStatusRequest,
  ): SecPlusKeyCustodyRecordDto {
    val status = requiredStatus(req.status, KEY_STATUSES, "SECPLUS_KEY_STATUS_INVALID")
    val record =
      keyCustodyRecordRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SECPLUS_KEY_NOT_FOUND")
    record.status = status
    req.rotationDue?.let { record.rotationDue = it }
    return SecPlusKeyCustodyRecordDto.from(keyCustodyRecordRepository.save(record))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val zeroTrust = zeroTrustPolicyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val siem = siemEventRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    val soc = socIncidentRepository.findByHospitalIdOrderByOpenedAtDesc(hospitalId)
    val waf = wafRuleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val pam = pamCredentialRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val backups = immutableBackupRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val drills = restoreDrillRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val loadTests = loadTestRunRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val chaos = chaosExperimentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val incidents = incidentResponseCaseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val breaches = breachNotificationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val vapt = vaptEngagementRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val sbom = sbomComponentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val keys = keyCustodyRecordRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeZeroTrust" to zeroTrust.count { it.status == "ACTIVE" },
      "openSiemEvents" to siem.count { it.status == "OPEN" },
      "criticalSiemEvents" to siem.count { it.severity == "CRITICAL" && it.status != "CLOSED" },
      "openSocIncidents" to soc.count { it.status == "OPEN" || it.status == "INVESTIGATING" },
      "activeWafRules" to waf.count { it.status == "ACTIVE" },
      "pamRotationDue" to pam.count { it.status == "ROTATION_DUE" },
      "completedBackups" to backups.count { it.status == "COMPLETED" },
      "failedBackups" to backups.count { it.status == "FAILED" },
      "completedRestoreDrills" to drills.count { it.status == "COMPLETED" },
      "passedLoadTests" to loadTests.count { it.status == "PASSED" },
      "completedChaos" to chaos.count { it.status == "COMPLETED" },
      "openIncidents" to incidents.count { it.status != "CLOSED" },
      "pendingBreaches" to breaches.count { it.status == "PENDING" },
      "completedVapt" to vapt.count { it.status == "COMPLETED" },
      "vulnerableSbom" to sbom.count { it.vulnerabilityStatus == "VULNERABLE" },
      "activeKeys" to keys.count { it.status == "ACTIVE" },
    )
  }
}
