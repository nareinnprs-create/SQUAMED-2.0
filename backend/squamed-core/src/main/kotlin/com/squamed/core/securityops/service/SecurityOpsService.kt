package com.squamed.core.securityops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.securityops.api.AccessReviewCreateDto
import com.squamed.core.securityops.api.AccessReviewStatusDto
import com.squamed.core.securityops.api.AccessReviewView
import com.squamed.core.securityops.api.DrDrillCreateDto
import com.squamed.core.securityops.api.DrDrillStatusDto
import com.squamed.core.securityops.api.DrDrillView
import com.squamed.core.securityops.api.IncidentCreateDto
import com.squamed.core.securityops.api.IncidentStatusDto
import com.squamed.core.securityops.api.IncidentView
import com.squamed.core.securityops.api.KeyRotationCreateDto
import com.squamed.core.securityops.api.KeyRotationStatusDto
import com.squamed.core.securityops.api.KeyRotationView
import com.squamed.core.securityops.api.ResidencyCreateDto
import com.squamed.core.securityops.api.ResidencyStatusDto
import com.squamed.core.securityops.api.ResidencyView
import com.squamed.core.securityops.api.SecurityOpsSummaryView
import com.squamed.core.securityops.api.VulnerabilityCreateDto
import com.squamed.core.securityops.api.VulnerabilityStatusDto
import com.squamed.core.securityops.api.VulnerabilityView
import com.squamed.core.securityops.domain.AccessReview
import com.squamed.core.securityops.domain.DataResidencyAttestation
import com.squamed.core.securityops.domain.DrDrill
import com.squamed.core.securityops.domain.KeyRotation
import com.squamed.core.securityops.domain.SecurityIncident
import com.squamed.core.securityops.domain.VulnerabilityFinding
import com.squamed.core.securityops.repository.AccessReviewRepository
import com.squamed.core.securityops.repository.DataResidencyAttestationRepository
import com.squamed.core.securityops.repository.DrDrillRepository
import com.squamed.core.securityops.repository.KeyRotationRepository
import com.squamed.core.securityops.repository.SecurityIncidentRepository
import com.squamed.core.securityops.repository.VulnerabilityFindingRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class SecurityOpsService(
  private val vulnerabilityRepository: VulnerabilityFindingRepository,
  private val incidentRepository: SecurityIncidentRepository,
  private val accessReviewRepository: AccessReviewRepository,
  private val keyRotationRepository: KeyRotationRepository,
  private val drDrillRepository: DrDrillRepository,
  private val residencyRepository: DataResidencyAttestationRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  private val scanTypes = setOf("SAST", "DAST", "VAPT", "DEPENDENCY", "CONFIG")
  private val severities = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
  private val vulnerabilityStatuses = setOf("OPEN", "TRIAGED", "FIXED", "ACCEPTED_RISK", "CLOSED")
  private val incidentTypes = setOf("BREACH", "RANSOMWARE", "UNAUTHORIZED_ACCESS", "PHISHING", "DDoS", "OTHER")
  private val incidentStatuses = setOf("OPEN", "CONTAINED", "ERADICATED", "RECOVERED", "CLOSED")
  private val accessReviewStatuses = setOf("PENDING", "IN_PROGRESS", "COMPLETED")
  private val keyTypes = setOf("JWT", "DATA", "API", "TLS")
  private val keyRotationStatuses = setOf("CURRENT", "DUE", "OVERDUE")
  private val drillTypes = setOf("BACKUP_RESTORE", "FAILOVER", "FULL_DR", "RANSOMWARE")
  private val drillStatuses = setOf("SCHEDULED", "COMPLETED", "FAILED")
  private val residencyStatuses = setOf("COMPLIANT", "NON_COMPLIANT", "REVIEW")

  private fun String?.trimOrNull(): String? = this?.trim()?.ifEmpty { null }

  private fun publishSecurityEvent(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID?,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "security-ops-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "SECURITY"),
      ),
    )
  }

  // --- vulnerabilities -------------------------------------------------------
  @Transactional(readOnly = true)
  fun listVulnerabilities(
    hospitalId: UUID?,
    status: String?,
    severity: String?,
    scanType: String?,
  ): List<VulnerabilityView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedSeverity = severity.trimOrNull()?.uppercase()
    val wantedScan = scanType.trimOrNull()?.uppercase()
    val rows =
      if (hospitalId !=
        null
      ) {
        vulnerabilityRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      } else {
        vulnerabilityRepository.findAllByOrderByCreatedAtDesc()
      }
    return rows
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedSeverity == null || it.severity.equals(wantedSeverity, ignoreCase = true) }
      .filter { wantedScan == null || it.scanType.equals(wantedScan, ignoreCase = true) }
      .map(VulnerabilityView::from)
  }

  @Transactional
  fun createVulnerability(
    hospitalId: UUID,
    dto: VulnerabilityCreateDto,
    actorId: UUID?,
  ): VulnerabilityView {
    val scanType = dto.scanType.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("VULNERABILITY_SCAN_TYPE_REQUIRED")
    if (scanType !in scanTypes) throw IllegalArgumentException("VULNERABILITY_SCAN_TYPE_INVALID")
    val title = dto.title.trimOrNull() ?: throw IllegalArgumentException("VULNERABILITY_TITLE_REQUIRED")
    val severity = dto.severity.trimOrNull()?.uppercase() ?: "MEDIUM"
    if (severity !in severities) throw IllegalArgumentException("VULNERABILITY_SEVERITY_INVALID")
    val saved =
      vulnerabilityRepository.save(
        VulnerabilityFinding(
          hospitalId = hospitalId,
          scanType = scanType,
          title = title,
          severity = severity,
          asset = dto.asset.trimOrNull(),
          status = "OPEN",
          foundAt = dto.foundAt ?: Instant.now(),
          dueDate = dto.dueDate,
          owner = dto.owner.trimOrNull(),
          remediation = dto.remediation.trimOrNull(),
          evidenceReference = dto.evidenceReference.trimOrNull(),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return VulnerabilityView.from(saved)
  }

  @Transactional
  fun updateVulnerabilityStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: VulnerabilityStatusDto,
    actorId: UUID?,
  ): VulnerabilityView {
    val finding = vulnerabilityRepository.findById(id).orElseThrow { IllegalArgumentException("VULNERABILITY_NOT_FOUND") }
    if (hospitalId != null && finding.hospitalId != hospitalId) throw IllegalArgumentException("VULNERABILITY_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("VULNERABILITY_STATUS_REQUIRED")
    if (next !in vulnerabilityStatuses) throw IllegalArgumentException("VULNERABILITY_STATUS_INVALID")
    finding.status = next
    dto.owner.trimOrNull()?.let { finding.owner = it }
    dto.remediation.trimOrNull()?.let { finding.remediation = it }
    dto.evidenceReference.trimOrNull()?.let { finding.evidenceReference = it }
    finding.updatedBy = actorId
    return VulnerabilityView.from(vulnerabilityRepository.save(finding))
  }

  // --- security incidents ----------------------------------------------------
  @Transactional(readOnly = true)
  fun listIncidents(
    hospitalId: UUID?,
    status: String?,
    severity: String?,
    incidentType: String?,
  ): List<IncidentView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedSeverity = severity.trimOrNull()?.uppercase()
    val wantedType = incidentType.trimOrNull()?.uppercase()
    val rows =
      if (hospitalId != null) incidentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else incidentRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedSeverity == null || it.severity.equals(wantedSeverity, ignoreCase = true) }
      .filter { wantedType == null || it.incidentType.equals(wantedType, ignoreCase = true) }
      .map(IncidentView::from)
  }

  @Transactional
  fun createIncident(
    hospitalId: UUID,
    dto: IncidentCreateDto,
    actorId: UUID?,
  ): IncidentView {
    val title = dto.title.trimOrNull() ?: throw IllegalArgumentException("INCIDENT_TITLE_REQUIRED")
    val type = dto.incidentType.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("INCIDENT_TYPE_REQUIRED")
    if (type !in incidentTypes) throw IllegalArgumentException("INCIDENT_TYPE_INVALID")
    val severity = dto.severity.trimOrNull()?.uppercase() ?: "MEDIUM"
    if (severity !in severities) throw IllegalArgumentException("INCIDENT_SEVERITY_INVALID")
    val affected = dto.affectedRecords
    if (affected != null && affected < 0) throw IllegalArgumentException("INCIDENT_AFFECTED_RECORDS_INVALID")
    val saved =
      incidentRepository.save(
        SecurityIncident(
          hospitalId = hospitalId,
          title = title,
          incidentType = type,
          severity = severity,
          status = "OPEN",
          detectedAt = dto.detectedAt ?: Instant.now(),
          affectedRecords = affected,
          dpdpNotified = dto.dpdpNotified ?: false,
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    publishSecurityEvent(
      eventType = "securityops.security_incident_opened",
      entityType = "security_incident",
      entityId = saved.id,
      hospitalId = saved.hospitalId,
      payload =
        mapOf(
          "incidentId" to saved.id,
          "title" to saved.title,
          "incidentType" to saved.incidentType,
          "severity" to saved.severity,
          "status" to saved.status,
          "detectedAt" to saved.detectedAt,
        ),
    )
    return IncidentView.from(saved)
  }

  @Transactional
  fun updateIncidentStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: IncidentStatusDto,
    actorId: UUID?,
  ): IncidentView {
    val incident = incidentRepository.findById(id).orElseThrow { IllegalArgumentException("INCIDENT_NOT_FOUND") }
    if (hospitalId != null && incident.hospitalId != hospitalId) throw IllegalArgumentException("INCIDENT_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("INCIDENT_STATUS_REQUIRED")
    if (next !in incidentStatuses) throw IllegalArgumentException("INCIDENT_STATUS_INVALID")
    val affected = dto.affectedRecords
    if (affected != null && affected < 0) throw IllegalArgumentException("INCIDENT_AFFECTED_RECORDS_INVALID")
    incident.status = next
    dto.containedAt?.let { incident.containedAt = it }
    if (next == "CONTAINED" && incident.containedAt == null) incident.containedAt = Instant.now()
    dto.closedAt?.let { incident.closedAt = it }
    if (next == "CLOSED" && incident.closedAt == null) incident.closedAt = Instant.now()
    affected?.let { incident.affectedRecords = it }
    dto.dpdpNotified?.let { incident.dpdpNotified = it }
    dto.notes.trimOrNull()?.let { incident.notes = it }
    incident.updatedBy = actorId
    return IncidentView.from(incidentRepository.save(incident))
  }

  // --- access reviews --------------------------------------------------------
  @Transactional(readOnly = true)
  fun listAccessReviews(
    hospitalId: UUID?,
    status: String?,
    reviewPeriod: String?,
  ): List<AccessReviewView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedPeriod = reviewPeriod.trimOrNull()
    val rows =
      if (hospitalId !=
        null
      ) {
        accessReviewRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      } else {
        accessReviewRepository.findAllByOrderByCreatedAtDesc()
      }
    return rows
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedPeriod == null || it.reviewPeriod.equals(wantedPeriod, ignoreCase = true) }
      .map(AccessReviewView::from)
  }

  @Transactional
  fun createAccessReview(
    hospitalId: UUID,
    dto: AccessReviewCreateDto,
    actorId: UUID?,
  ): AccessReviewView {
    val period = dto.reviewPeriod.trimOrNull() ?: throw IllegalArgumentException("ACCESS_REVIEW_PERIOD_REQUIRED")
    val saved =
      accessReviewRepository.save(
        AccessReview(
          hospitalId = hospitalId,
          reviewPeriod = period,
          scope = dto.scope.trimOrNull(),
          reviewer = dto.reviewer.trimOrNull(),
          status = "PENDING",
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return AccessReviewView.from(saved)
  }

  @Transactional
  fun updateAccessReviewStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: AccessReviewStatusDto,
    actorId: UUID?,
  ): AccessReviewView {
    val review = accessReviewRepository.findById(id).orElseThrow { IllegalArgumentException("ACCESS_REVIEW_NOT_FOUND") }
    if (hospitalId != null && review.hospitalId != hospitalId) throw IllegalArgumentException("ACCESS_REVIEW_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("ACCESS_REVIEW_STATUS_REQUIRED")
    if (next !in accessReviewStatuses) throw IllegalArgumentException("ACCESS_REVIEW_STATUS_INVALID")
    review.status = next
    dto.findings.trimOrNull()?.let { review.findings = it }
    dto.completedAt?.let { review.completedAt = it }
    if (next == "COMPLETED" && review.completedAt == null) review.completedAt = Instant.now()
    review.updatedBy = actorId
    return AccessReviewView.from(accessReviewRepository.save(review))
  }

  // --- key rotations ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun listKeyRotations(
    hospitalId: UUID?,
    status: String?,
    keyType: String?,
  ): List<KeyRotationView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedType = keyType.trimOrNull()?.uppercase()
    val rows =
      if (hospitalId != null) keyRotationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else keyRotationRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedType == null || it.keyType.equals(wantedType, ignoreCase = true) }
      .map(KeyRotationView::from)
  }

  @Transactional
  fun createKeyRotation(
    hospitalId: UUID,
    dto: KeyRotationCreateDto,
    actorId: UUID?,
  ): KeyRotationView {
    val keyName = dto.keyName.trimOrNull() ?: throw IllegalArgumentException("KEY_ROTATION_NAME_REQUIRED")
    val keyType = dto.keyType.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("KEY_ROTATION_TYPE_REQUIRED")
    if (keyType !in keyTypes) throw IllegalArgumentException("KEY_ROTATION_TYPE_INVALID")
    val status = dto.status.trimOrNull()?.uppercase() ?: "CURRENT"
    if (status !in keyRotationStatuses) throw IllegalArgumentException("KEY_ROTATION_STATUS_INVALID")
    val saved =
      keyRotationRepository.save(
        KeyRotation(
          hospitalId = hospitalId,
          keyName = keyName,
          keyType = keyType,
          lastRotatedAt = dto.lastRotatedAt,
          nextRotationDue = dto.nextRotationDue,
          status = status,
          owner = dto.owner.trimOrNull(),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return KeyRotationView.from(saved)
  }

  @Transactional
  fun updateKeyRotationStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: KeyRotationStatusDto,
    actorId: UUID?,
  ): KeyRotationView {
    val rotation = keyRotationRepository.findById(id).orElseThrow { IllegalArgumentException("KEY_ROTATION_NOT_FOUND") }
    if (hospitalId != null && rotation.hospitalId != hospitalId) throw IllegalArgumentException("KEY_ROTATION_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("KEY_ROTATION_STATUS_REQUIRED")
    if (next !in keyRotationStatuses) throw IllegalArgumentException("KEY_ROTATION_STATUS_INVALID")
    rotation.status = next
    dto.lastRotatedAt?.let { rotation.lastRotatedAt = it }
    dto.nextRotationDue?.let { rotation.nextRotationDue = it }
    rotation.updatedBy = actorId
    return KeyRotationView.from(keyRotationRepository.save(rotation))
  }

  // --- DR drills -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun listDrDrills(
    hospitalId: UUID?,
    status: String?,
    drillType: String?,
  ): List<DrDrillView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedType = drillType.trimOrNull()?.uppercase()
    val rows =
      if (hospitalId != null) drDrillRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else drDrillRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedType == null || it.drillType.equals(wantedType, ignoreCase = true) }
      .map(DrDrillView::from)
  }

  @Transactional
  fun createDrDrill(
    hospitalId: UUID,
    dto: DrDrillCreateDto,
    actorId: UUID?,
  ): DrDrillView {
    val drillType = dto.drillType.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("DR_DRILL_TYPE_REQUIRED")
    if (drillType !in drillTypes) throw IllegalArgumentException("DR_DRILL_TYPE_INVALID")
    val status = dto.status.trimOrNull()?.uppercase() ?: "SCHEDULED"
    if (status !in drillStatuses) throw IllegalArgumentException("DR_DRILL_STATUS_INVALID")
    if (dto.rpoMinutes != null && dto.rpoMinutes < 0) throw IllegalArgumentException("DR_DRILL_RPO_INVALID")
    if (dto.rtoMinutes != null && dto.rtoMinutes < 0) throw IllegalArgumentException("DR_DRILL_RTO_INVALID")
    val saved =
      drDrillRepository.save(
        DrDrill(
          hospitalId = hospitalId,
          drillType = drillType,
          scheduledDate = dto.scheduledDate,
          executedDate = dto.executedDate,
          rpoMinutes = dto.rpoMinutes,
          rtoMinutes = dto.rtoMinutes,
          status = status,
          findings = dto.findings.trimOrNull(),
          evidenceReference = dto.evidenceReference.trimOrNull(),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    if (saved.status == "COMPLETED") publishDrDrillCompleted(saved)
    return DrDrillView.from(saved)
  }

  @Transactional
  fun updateDrDrillStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: DrDrillStatusDto,
    actorId: UUID?,
  ): DrDrillView {
    val drill = drDrillRepository.findById(id).orElseThrow { IllegalArgumentException("DR_DRILL_NOT_FOUND") }
    if (hospitalId != null && drill.hospitalId != hospitalId) throw IllegalArgumentException("DR_DRILL_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("DR_DRILL_STATUS_REQUIRED")
    if (next !in drillStatuses) throw IllegalArgumentException("DR_DRILL_STATUS_INVALID")
    if (dto.rpoMinutes != null && dto.rpoMinutes < 0) throw IllegalArgumentException("DR_DRILL_RPO_INVALID")
    if (dto.rtoMinutes != null && dto.rtoMinutes < 0) throw IllegalArgumentException("DR_DRILL_RTO_INVALID")
    drill.status = next
    dto.executedDate?.let { drill.executedDate = it }
    if (next == "COMPLETED" && drill.executedDate == null) drill.executedDate = LocalDate.now()
    dto.rpoMinutes?.let { drill.rpoMinutes = it }
    dto.rtoMinutes?.let { drill.rtoMinutes = it }
    dto.findings.trimOrNull()?.let { drill.findings = it }
    dto.evidenceReference.trimOrNull()?.let { drill.evidenceReference = it }
    drill.updatedBy = actorId
    val saved = drDrillRepository.save(drill)
    if (next == "COMPLETED") publishDrDrillCompleted(saved)
    return DrDrillView.from(saved)
  }

  private fun publishDrDrillCompleted(saved: DrDrill) {
    publishSecurityEvent(
      eventType = "securityops.dr_drill_completed",
      entityType = "dr_drill",
      entityId = saved.id,
      hospitalId = saved.hospitalId,
      payload =
        mapOf(
          "drillId" to saved.id,
          "drillType" to saved.drillType,
          "status" to saved.status,
          "executedDate" to saved.executedDate,
          "rpoMinutes" to saved.rpoMinutes,
          "rtoMinutes" to saved.rtoMinutes,
          "evidenceReference" to saved.evidenceReference,
        ),
    )
  }

  // --- data residency --------------------------------------------------------
  @Transactional(readOnly = true)
  fun listResidency(
    hospitalId: UUID?,
    status: String?,
    region: String?,
  ): List<ResidencyView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedRegion = region.trimOrNull()
    val rows =
      if (hospitalId != null) residencyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else residencyRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedRegion == null || it.region.equals(wantedRegion, ignoreCase = true) }
      .map(ResidencyView::from)
  }

  @Transactional
  fun createResidency(
    hospitalId: UUID,
    dto: ResidencyCreateDto,
    actorId: UUID?,
  ): ResidencyView {
    val region = dto.region.trimOrNull() ?: throw IllegalArgumentException("RESIDENCY_REGION_REQUIRED")
    val status = dto.status.trimOrNull()?.uppercase() ?: "REVIEW"
    if (status !in residencyStatuses) throw IllegalArgumentException("RESIDENCY_STATUS_INVALID")
    val saved =
      residencyRepository.save(
        DataResidencyAttestation(
          hospitalId = hospitalId,
          region = region,
          cloudProvider = dto.cloudProvider.trimOrNull(),
          dataCategories = dto.dataCategories.trimOrNull(),
          status = status,
          attestedBy = dto.attestedBy.trimOrNull(),
          attestedAt = dto.attestedAt,
          validUntil = dto.validUntil,
          evidenceReference = dto.evidenceReference.trimOrNull(),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return ResidencyView.from(saved)
  }

  @Transactional
  fun updateResidencyStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: ResidencyStatusDto,
    actorId: UUID?,
  ): ResidencyView {
    val attestation = residencyRepository.findById(id).orElseThrow { IllegalArgumentException("RESIDENCY_NOT_FOUND") }
    if (hospitalId != null && attestation.hospitalId != hospitalId) throw IllegalArgumentException("RESIDENCY_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("RESIDENCY_STATUS_REQUIRED")
    if (next !in residencyStatuses) throw IllegalArgumentException("RESIDENCY_STATUS_INVALID")
    attestation.status = next
    dto.attestedBy.trimOrNull()?.let { attestation.attestedBy = it }
    dto.attestedAt?.let { attestation.attestedAt = it }
    dto.validUntil?.let { attestation.validUntil = it }
    attestation.updatedBy = actorId
    return ResidencyView.from(residencyRepository.save(attestation))
  }

  // --- summary ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): SecurityOpsSummaryView {
    val vulnerabilities =
      if (hospitalId != null) vulnerabilityRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else vulnerabilityRepository.findAll()
    val incidents =
      if (hospitalId != null) incidentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else incidentRepository.findAll()
    val reviews =
      if (hospitalId != null) accessReviewRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else accessReviewRepository.findAll()
    val rotations =
      if (hospitalId != null) keyRotationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else keyRotationRepository.findAll()
    val drills =
      if (hospitalId != null) drDrillRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else drDrillRepository.findAll()
    val residency =
      if (hospitalId != null) residencyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId) else residencyRepository.findAll()
    return SecurityOpsSummaryView(
      openCriticalHighVulnerabilities =
        vulnerabilities
          .count {
            it.status in setOf("OPEN", "TRIAGED") && it.severity in setOf("CRITICAL", "HIGH")
          }.toLong(),
      openIncidents = incidents.count { it.status != "CLOSED" }.toLong(),
      pendingAccessReviews = reviews.count { it.status == "PENDING" }.toLong(),
      overdueKeyRotations = rotations.count { it.status == "OVERDUE" }.toLong(),
      failedDrDrills = drills.count { it.status == "FAILED" }.toLong(),
      compliantResidencyAttestations = residency.count { it.status == "COMPLIANT" }.toLong(),
    )
  }
}
