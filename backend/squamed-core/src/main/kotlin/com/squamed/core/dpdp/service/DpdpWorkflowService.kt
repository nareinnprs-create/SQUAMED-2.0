package com.squamed.core.dpdp.service

import com.squamed.core.consent.domain.Consent
import com.squamed.core.consent.repository.ConsentRepository
import com.squamed.core.dpdp.repository.DpdpBreachRepository
import com.squamed.core.dpdp.repository.DpdpDpiaRepository
import com.squamed.core.dpdp.repository.DpdpNoticeAcknowledgementRepository
import com.squamed.core.dpdp.repository.DpdpNoticeRepository
import com.squamed.core.dpdp.repository.DpdpRetentionRuleRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class NoticeCreateDto(
  val code: String? = null,
  val noticeVersion: Int? = null,
  val title: String? = null,
  val purpose: String? = null,
  val language: String? = null,
  val content: String? = null,
  val status: String? = null,
  val effectiveFrom: Instant? = null,
)

data class NoticeUpdateDto(
  val title: String? = null,
  val purpose: String? = null,
  val language: String? = null,
  val content: String? = null,
  val status: String? = null,
  val effectiveFrom: Instant? = null,
)

data class NoticeAcknowledgeDto(
  val patientId: UUID? = null,
  val channel: String? = null,
)

data class BreachCreateDto(
  val referenceNo: String? = null,
  val title: String? = null,
  val description: String? = null,
  val occurredAt: Instant? = null,
  val discoveredAt: Instant? = null,
  val affectedCount: Int? = null,
  val severity: String? = null,
  val remediation: String? = null,
  val dpoName: String? = null,
  val dpoEmail: String? = null,
  val dpoContact: String? = null,
  val rootCause: String? = null,
)

data class BreachUpdateDto(
  val status: String? = null,
  val notifiedAuthorityAt: Instant? = null,
  val notifiedPrincipalsAt: Instant? = null,
  val remediation: String? = null,
  val severity: String? = null,
  val dpoName: String? = null,
  val dpoEmail: String? = null,
  val dpoContact: String? = null,
  val notifiedAuthorityRef: String? = null,
  val notifiedPrincipalsCount: Int? = null,
  val rootCause: String? = null,
)

data class BreachEscalateDto(
  val dpoName: String? = null,
  val dpoEmail: String? = null,
  val dpoContact: String? = null,
  val note: String? = null,
)

data class BreachNotifyDpbDto(
  val referenceNo: String? = null,
  val note: String? = null,
)

data class BreachNotifyPrincipalsDto(
  val notifiedCount: Int? = null,
  val channel: String? = null,
  val note: String? = null,
)

data class BreachCloseDto(
  val rootCause: String? = null,
  val remediation: String? = null,
  val note: String? = null,
)

data class RetentionRuleCreateDto(
  val recordType: String? = null,
  val retentionMonths: Int? = null,
  val legalBasis: String? = null,
  val disposition: String? = null,
  val active: Boolean? = null,
  val notes: String? = null,
)

data class RetentionRuleUpdateDto(
  val retentionMonths: Int? = null,
  val legalBasis: String? = null,
  val disposition: String? = null,
  val active: Boolean? = null,
  val notes: String? = null,
)

data class DpiaCreateDto(
  val title: String? = null,
  val processingPurpose: String? = null,
  val dataCategories: String? = null,
  val riskLevel: String? = null,
  val mitigations: String? = null,
  val owner: String? = null,
  val reviewDueOn: LocalDate? = null,
)

data class DpiaUpdateDto(
  val title: String? = null,
  val processingPurpose: String? = null,
  val dataCategories: String? = null,
  val riskLevel: String? = null,
  val mitigations: String? = null,
  val owner: String? = null,
  val status: String? = null,
  val reviewDueOn: LocalDate? = null,
)

@Service
class DpdpWorkflowService(
  private val noticeRepository: DpdpNoticeRepository,
  private val acknowledgementRepository: DpdpNoticeAcknowledgementRepository,
  private val breachRepository: DpdpBreachRepository,
  private val retentionRepository: DpdpRetentionRuleRepository,
  private val dpiaRepository: DpdpDpiaRepository,
  private val consentRepository: ConsentRepository,
  private val requestRepository: com.squamed.core.dpdp.repository.DpdpRequestRepository,
  private val breachEventRepository: com.squamed.core.dpdp.repository.DpdpBreachEventRepository,
) {
  // --- notices ---------------------------------------------------------------
  @Transactional
  fun createNotice(
    hospitalId: UUID,
    dto: NoticeCreateDto,
    actorId: UUID?,
  ): DpdpNotice {
    val code =
      dto.code
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("NOTICE_CODE_REQUIRED")
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("NOTICE_TITLE_REQUIRED")
    val purpose = dto.purpose?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("NOTICE_PURPOSE_REQUIRED")
    val content = dto.content?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("NOTICE_CONTENT_REQUIRED")
    val language =
      (
        dto.language
          ?.trim()
          ?.lowercase()
          ?.ifEmpty { null } ?: "en"
      ).take(10)
    val existing = noticeRepository.findByHospitalIdOrderByCodeAscNoticeVersionDesc(hospitalId).filter { it.code == code && it.language == language }
    val version = dto.noticeVersion ?: ((existing.maxOfOrNull { it.noticeVersion } ?: 0) + 1)
    if (existing.any { it.noticeVersion == version }) throw IllegalStateException("NOTICE_VERSION_EXISTS")
    val status = normalizeNoticeStatus(dto.status ?: "DRAFT")
    return noticeRepository.save(
      DpdpNotice(
        hospitalId = hospitalId,
        code = code,
        noticeVersion = version,
        title = title,
        purpose = purpose,
        language = language,
        content = content,
        status = status,
        effectiveFrom = dto.effectiveFrom ?: if (status == "ACTIVE") Instant.now() else null,
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun notices(hospitalId: UUID): List<DpdpNotice> = noticeRepository.findByHospitalIdOrderByCodeAscNoticeVersionDesc(hospitalId)

  @Transactional
  fun updateNotice(
    id: UUID,
    hospitalId: UUID,
    dto: NoticeUpdateDto,
    actorId: UUID?,
  ): DpdpNotice {
    val notice = noticeRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("NOTICE_NOT_FOUND")
    dto.title?.let { notice.title = it.trim().ifEmpty { throw IllegalArgumentException("NOTICE_TITLE_REQUIRED") } }
    dto.purpose?.let { notice.purpose = it.trim().ifEmpty { throw IllegalArgumentException("NOTICE_PURPOSE_REQUIRED") } }
    dto.language?.let { notice.language = it.trim().lowercase().take(10) }
    dto.content?.let { notice.content = it.trim().ifEmpty { throw IllegalArgumentException("NOTICE_CONTENT_REQUIRED") } }
    dto.status?.let {
      notice.status = normalizeNoticeStatus(it)
      if (notice.status == "ACTIVE" && notice.effectiveFrom == null) notice.effectiveFrom = Instant.now()
    }
    dto.effectiveFrom?.let { notice.effectiveFrom = it }
    notice.updatedBy = actorId
    return noticeRepository.save(notice)
  }

  @Transactional
  fun acknowledgeNotice(
    hospitalId: UUID,
    noticeId: UUID,
    dto: NoticeAcknowledgeDto,
    actorId: UUID?,
  ): DpdpNoticeAcknowledgement {
    val notice = noticeRepository.findByIdAndHospitalId(noticeId, hospitalId) ?: throw IllegalArgumentException("NOTICE_NOT_FOUND")
    if (notice.status != "ACTIVE") throw IllegalStateException("NOTICE_NOT_ACTIVE")
    val patientId = dto.patientId ?: throw IllegalArgumentException("NOTICE_PATIENT_REQUIRED")
    return acknowledgementRepository.save(
      DpdpNoticeAcknowledgement(
        hospitalId = hospitalId,
        noticeId = noticeId,
        patientId = patientId,
        channel = dto.channel?.trim()?.ifEmpty { null } ?: "in_person",
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun acknowledgements(
    hospitalId: UUID,
    patientId: UUID?,
  ): List<DpdpNoticeAcknowledgement> =
    if (patientId == null) {
      acknowledgementRepository.findByHospitalIdOrderByAcknowledgedAtDesc(hospitalId)
    } else {
      acknowledgementRepository.findByHospitalIdAndPatientIdOrderByAcknowledgedAtDesc(hospitalId, patientId)
    }

  // --- breach notifications --------------------------------------------------
  @Transactional
  fun createBreach(
    hospitalId: UUID,
    dto: BreachCreateDto,
    actorId: UUID?,
  ): DpdpBreach {
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("BREACH_TITLE_REQUIRED")
    val reference =
      dto.referenceNo
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: (
        "BR-" +
          UUID
            .randomUUID()
            .toString()
            .take(8)
            .uppercase()
      )
    val severity = normalizeSeverity(dto.severity ?: "MEDIUM")
    if ((dto.affectedCount ?: 0) < 0) throw IllegalArgumentException("BREACH_AFFECTED_INVALID")
    val discovered = dto.discoveredAt ?: Instant.now()
    val saved =
      breachRepository.save(
        DpdpBreach(
          hospitalId = hospitalId,
          referenceNo = reference,
          title = title,
          description = dto.description?.trim()?.ifEmpty { null },
          occurredAt = dto.occurredAt,
          discoveredAt = discovered,
          affectedCount = dto.affectedCount ?: 0,
          severity = severity,
          remediation = dto.remediation?.trim()?.ifEmpty { null },
          dpoName = dto.dpoName?.trim()?.ifEmpty { null },
          dpoEmail = dto.dpoEmail?.trim()?.ifEmpty { null },
          dpoContact = dto.dpoContact?.trim()?.ifEmpty { null },
          dueToAuthorityAt = discovered.plusSeconds(72L * 3600),
          dueToPrincipalsAt = discovered.plusSeconds(72L * 3600),
          rootCause = dto.rootCause?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    recordBreachEvent(saved, "IDENTIFIED", "Breach recorded with severity $severity; affected ${saved.affectedCount}.", actorId)
    return saved
  }

  @Transactional(readOnly = true)
  fun breaches(hospitalId: UUID): List<DpdpBreach> = breachRepository.findByHospitalIdOrderByDiscoveredAtDesc(hospitalId)

  @Transactional
  fun updateBreach(
    id: UUID,
    hospitalId: UUID,
    dto: BreachUpdateDto,
    actorId: UUID?,
  ): DpdpBreach {
    val breach = breachRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BREACH_NOT_FOUND")
    dto.severity?.let { breach.severity = normalizeSeverity(it) }
    dto.dpoName?.let { breach.dpoName = it.trim().ifEmpty { null } }
    dto.dpoEmail?.let { breach.dpoEmail = it.trim().ifEmpty { null } }
    dto.dpoContact?.let { breach.dpoContact = it.trim().ifEmpty { null } }
    dto.notifiedAuthorityRef?.let { breach.notifiedAuthorityRef = it.trim().ifEmpty { null } }
    dto.notifiedPrincipalsCount?.let {
      if (it < 0) throw IllegalArgumentException("BREACH_AFFECTED_INVALID")
      breach.notifiedPrincipalsCount = it
    }
    dto.rootCause?.let { breach.rootCause = it.trim().ifEmpty { null } }
    dto.status?.let {
      val next = it.trim().uppercase()
      if (next !in breachStatuses) throw IllegalArgumentException("BREACH_STATUS_INVALID")
      breach.status = next
      if (next == "NOTIFIED_TO_DPB" && breach.notifiedAuthorityAt == null) breach.notifiedAuthorityAt = Instant.now()
      if (next == "NOTIFIED_TO_PRINCIPALS" && breach.notifiedPrincipalsAt == null) breach.notifiedPrincipalsAt = Instant.now()
      if (next == "CLOSED") breach.closedAt = breach.closedAt ?: Instant.now()
    }
    dto.notifiedAuthorityAt?.let { breach.notifiedAuthorityAt = it }
    dto.notifiedPrincipalsAt?.let { breach.notifiedPrincipalsAt = it }
    dto.remediation?.let { breach.remediation = it.trim().ifEmpty { null } }
    breach.updatedBy = actorId
    val saved = breachRepository.save(breach)
    recordBreachEvent(saved, "UPDATED", "Breach updated; status ${saved.status}, severity ${saved.severity}.", actorId)
    return saved
  }

  @Transactional
  fun escalateBreach(
    id: UUID,
    hospitalId: UUID,
    dto: BreachEscalateDto,
    actorId: UUID?,
  ): DpdpBreach {
    val breach = breachRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BREACH_NOT_FOUND")
    if (breach.status == "CLOSED") throw IllegalStateException("BREACH_ALREADY_CLOSED")
    dto.dpoName?.let { breach.dpoName = it.trim().ifEmpty { null } }
    dto.dpoEmail?.let { breach.dpoEmail = it.trim().ifEmpty { null } }
    dto.dpoContact?.let { breach.dpoContact = it.trim().ifEmpty { null } }
    if (breach.dpoName.isNullOrBlank() && breach.dpoEmail.isNullOrBlank()) {
      throw IllegalArgumentException("BREACH_DPO_CONTACT_REQUIRED")
    }
    val now = Instant.now()
    breach.escalatedToDpoAt = breach.escalatedToDpoAt ?: now
    breach.escalationLevel = "DPO"
    if (breach.status in setOf("IDENTIFIED", "INVESTIGATING")) breach.status = "ESCALATED_TO_DPO"
    breach.updatedBy = actorId
    val saved = breachRepository.save(breach)
    recordBreachEvent(saved, "ESCALATED_TO_DPO", dto.note?.trim()?.ifEmpty { null } ?: "Escalated to DPO ${saved.dpoName ?: saved.dpoEmail ?: ""}.", actorId)
    return saved
  }

  @Transactional
  fun notifyDpb(
    id: UUID,
    hospitalId: UUID,
    dto: BreachNotifyDpbDto,
    actorId: UUID?,
  ): DpdpBreach {
    val breach = breachRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BREACH_NOT_FOUND")
    if (breach.status == "CLOSED") throw IllegalStateException("BREACH_ALREADY_CLOSED")
    breach.notifiedAuthorityAt = breach.notifiedAuthorityAt ?: Instant.now()
    dto.referenceNo?.let { breach.notifiedAuthorityRef = it.trim().ifEmpty { null } }
    breach.status = "NOTIFIED_TO_DPB"
    breach.escalationLevel = if (breach.escalatedToDpoAt != null) "DPO" else "BOARD"
    breach.updatedBy = actorId
    val saved = breachRepository.save(breach)
    recordBreachEvent(
      saved,
      "NOTIFIED_TO_DPB",
      dto.note?.trim()?.ifEmpty { null } ?: "Data Protection Board notified; ref ${saved.notifiedAuthorityRef ?: "-"}.",
      actorId,
    )
    return saved
  }

  @Transactional
  fun notifyPrincipals(
    id: UUID,
    hospitalId: UUID,
    dto: BreachNotifyPrincipalsDto,
    actorId: UUID?,
  ): DpdpBreach {
    val breach = breachRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BREACH_NOT_FOUND")
    if (breach.status == "CLOSED") throw IllegalStateException("BREACH_ALREADY_CLOSED")
    val count = dto.notifiedCount ?: breach.affectedCount
    if (count < 0) throw IllegalArgumentException("BREACH_AFFECTED_INVALID")
    breach.notifiedPrincipalsAt = breach.notifiedPrincipalsAt ?: Instant.now()
    breach.notifiedPrincipalsCount = count
    breach.status = "NOTIFIED_TO_PRINCIPALS"
    breach.updatedBy = actorId
    val saved = breachRepository.save(breach)
    recordBreachEvent(
      saved,
      "NOTIFIED_TO_PRINCIPALS",
      dto.note?.trim()?.ifEmpty { null } ?: "Affected principals notified ($count) via ${dto.channel?.trim()?.ifEmpty { null } ?: "registered channel"}.",
      actorId,
    )
    return saved
  }

  @Transactional
  fun closeBreach(
    id: UUID,
    hospitalId: UUID,
    dto: BreachCloseDto,
    actorId: UUID?,
  ): DpdpBreach {
    val breach = breachRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BREACH_NOT_FOUND")
    if (breach.status == "CLOSED") throw IllegalStateException("BREACH_ALREADY_CLOSED")
    dto.rootCause?.let { breach.rootCause = it.trim().ifEmpty { null } }
    dto.remediation?.let { breach.remediation = it.trim().ifEmpty { null } }
    if (breach.rootCause.isNullOrBlank()) throw IllegalArgumentException("BREACH_ROOT_CAUSE_REQUIRED")
    if (breach.remediation.isNullOrBlank()) throw IllegalArgumentException("BREACH_REMEDIATION_REQUIRED")
    if (breach.notifiedAuthorityAt == null) throw IllegalStateException("BREACH_DPB_NOTIFICATION_REQUIRED")
    breach.status = "CLOSED"
    breach.closedAt = Instant.now()
    breach.updatedBy = actorId
    val saved = breachRepository.save(breach)
    recordBreachEvent(saved, "CLOSED", dto.note?.trim()?.ifEmpty { null } ?: "Breach investigation closed.", actorId)
    return saved
  }

  @Transactional(readOnly = true)
  fun breachEvents(
    hospitalId: UUID,
    breachId: UUID?,
  ): List<DpdpBreachEvent> =
    if (breachId == null) {
      breachEventRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    } else {
      breachEventRepository.findByHospitalIdAndBreachIdOrderByOccurredAtAsc(hospitalId, breachId)
    }

  @Transactional(readOnly = true)
  fun breachAlerts(hospitalId: UUID): List<Map<String, Any?>> {
    val now = Instant.now()
    return breaches(hospitalId).filter { it.status != "CLOSED" }.flatMap { b ->
      buildList {
        if (b.notifiedAuthorityAt == null && b.dueToAuthorityAt != null && b.dueToAuthorityAt!!.isBefore(now)) {
          add(
            mapOf(
              "breachId" to b.id,
              "referenceNo" to b.referenceNo,
              "alertType" to "DPB_NOTIFICATION_OVERDUE",
              "dueAt" to b.dueToAuthorityAt,
              "severity" to b.severity,
              "message" to "DPB notification overdue for ${b.referenceNo}",
            ),
          )
        }
        if (b.notifiedPrincipalsAt == null && b.dueToPrincipalsAt != null && b.dueToPrincipalsAt!!.isBefore(now)) {
          add(
            mapOf(
              "breachId" to b.id,
              "referenceNo" to b.referenceNo,
              "alertType" to "PRINCIPAL_NOTIFICATION_OVERDUE",
              "dueAt" to b.dueToPrincipalsAt,
              "severity" to b.severity,
              "message" to "Data-principal notification overdue for ${b.referenceNo}",
            ),
          )
        }
        if (b.severity in setOf("HIGH", "CRITICAL") && b.escalatedToDpoAt == null) {
          add(
            mapOf(
              "breachId" to b.id,
              "referenceNo" to b.referenceNo,
              "alertType" to "DPO_ESCALATION_REQUIRED",
              "dueAt" to b.dueToAuthorityAt,
              "severity" to b.severity,
              "message" to "High-severity breach ${b.referenceNo} not yet escalated to DPO",
            ),
          )
        }
      }
    }
  }

  private fun recordBreachEvent(
    breach: DpdpBreach,
    eventType: String,
    detail: String?,
    actorId: UUID?,
  ) {
    breachEventRepository.save(
      DpdpBreachEvent(
        hospitalId = breach.hospitalId,
        breachId = breach.id!!,
        eventType = eventType,
        detail = detail?.take(600),
        actorId = actorId,
        occurredAt = Instant.now(),
      ).also { it.createdBy = actorId },
    )
  }

  // --- retention rules -------------------------------------------------------
  @Transactional
  fun createRetentionRule(
    hospitalId: UUID,
    dto: RetentionRuleCreateDto,
    actorId: UUID?,
  ): DpdpRetentionRule {
    val recordType = dto.recordType?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("RETENTION_RECORD_TYPE_REQUIRED")
    val months = dto.retentionMonths ?: throw IllegalArgumentException("RETENTION_MONTHS_REQUIRED")
    if (months <= 0) throw IllegalArgumentException("RETENTION_MONTHS_INVALID")
    return retentionRepository.save(
      DpdpRetentionRule(
        hospitalId = hospitalId,
        recordType = recordType,
        retentionMonths = months,
        legalBasis = dto.legalBasis?.trim()?.ifEmpty { null },
        disposition =
          dto.disposition
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "ANONYMIZE",
        active = dto.active ?: true,
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun retentionRules(hospitalId: UUID): List<DpdpRetentionRule> = retentionRepository.findByHospitalIdOrderByRecordTypeAsc(hospitalId)

  @Transactional
  fun updateRetentionRule(
    id: UUID,
    hospitalId: UUID,
    dto: RetentionRuleUpdateDto,
    actorId: UUID?,
  ): DpdpRetentionRule {
    val rule = retentionRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RETENTION_RULE_NOT_FOUND")
    dto.retentionMonths?.let {
      if (it <= 0) throw IllegalArgumentException("RETENTION_MONTHS_INVALID")
      rule.retentionMonths = it
    }
    dto.legalBasis?.let { rule.legalBasis = it.trim().ifEmpty { null } }
    dto.disposition?.let { rule.disposition = it.trim().uppercase().ifEmpty { "ANONYMIZE" } }
    dto.active?.let { rule.active = it }
    dto.notes?.let { rule.notes = it.trim().ifEmpty { null } }
    rule.updatedBy = actorId
    return retentionRepository.save(rule)
  }

  // --- DPIA register ---------------------------------------------------------
  @Transactional
  fun createDpia(
    hospitalId: UUID,
    dto: DpiaCreateDto,
    actorId: UUID?,
  ): DpdpDpia {
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("DPIA_TITLE_REQUIRED")
    val purpose = dto.processingPurpose?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("DPIA_PURPOSE_REQUIRED")
    return dpiaRepository.save(
      DpdpDpia(
        hospitalId = hospitalId,
        title = title,
        processingPurpose = purpose,
        dataCategories = dto.dataCategories?.trim()?.ifEmpty { null },
        riskLevel = normalizeSeverity(dto.riskLevel ?: "MEDIUM"),
        mitigations = dto.mitigations?.trim()?.ifEmpty { null },
        owner = dto.owner?.trim()?.ifEmpty { null },
        reviewDueOn = dto.reviewDueOn,
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun dpias(hospitalId: UUID): List<DpdpDpia> = dpiaRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)

  @Transactional
  fun updateDpia(
    id: UUID,
    hospitalId: UUID,
    dto: DpiaUpdateDto,
    actorId: UUID?,
  ): DpdpDpia {
    val dpia = dpiaRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("DPIA_NOT_FOUND")
    dto.title?.let { dpia.title = it.trim().ifEmpty { throw IllegalArgumentException("DPIA_TITLE_REQUIRED") } }
    dto.processingPurpose?.let { dpia.processingPurpose = it.trim().ifEmpty { throw IllegalArgumentException("DPIA_PURPOSE_REQUIRED") } }
    dto.dataCategories?.let { dpia.dataCategories = it.trim().ifEmpty { null } }
    dto.riskLevel?.let { dpia.riskLevel = normalizeSeverity(it) }
    dto.mitigations?.let { dpia.mitigations = it.trim().ifEmpty { null } }
    dto.owner?.let { dpia.owner = it.trim().ifEmpty { null } }
    dto.reviewDueOn?.let { dpia.reviewDueOn = it }
    dto.status?.let {
      val next = it.trim().uppercase()
      if (next !in setOf("DRAFT", "IN_REVIEW", "APPROVED", "REJECTED")) throw IllegalArgumentException("DPIA_STATUS_INVALID")
      dpia.status = next
      dpia.approvedAt = if (next == "APPROVED") (dpia.approvedAt ?: Instant.now()) else null
    }
    dpia.updatedBy = actorId
    return dpiaRepository.save(dpia)
  }

  // --- consent manager summary ----------------------------------------------
  @Transactional(readOnly = true)
  fun consentSummary(hospitalId: UUID): Map<String, Any?> {
    val now = Instant.now()
    val consents = consentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val byStatus = consents.groupingBy { Consent.effectiveStatus(it.status, it.expiresAt, it.withdrawnAt, now, it.revokedAt) }.eachCount()
    val byPurpose = consents.groupingBy { it.purpose }.eachCount()
    val byType = consents.groupingBy { it.consentType ?: "general" }.eachCount()
    val notices = noticeRepository.findByHospitalIdOrderByCodeAscNoticeVersionDesc(hospitalId)
    return mapOf(
      "totalConsents" to consents.size,
      "byStatus" to byStatus,
      "byPurpose" to byPurpose,
      "byType" to byType,
      "activeNotices" to notices.count { it.status == "ACTIVE" },
      "noticeAcknowledgements" to acknowledgementRepository.findByHospitalIdOrderByAcknowledgedAtDesc(hospitalId).size,
      "openRightsRequests" to requestRepository.findAllForHospital(hospitalId).count { it.status == "RECEIVED" },
    )
  }

  private val breachStatuses =
    setOf("IDENTIFIED", "INVESTIGATING", "ESCALATED_TO_DPO", "NOTIFIED_TO_DPB", "NOTIFIED_TO_PRINCIPALS", "CONTAINED", "CLOSED")

  private fun normalizeNoticeStatus(raw: String): String {
    val next = raw.trim().uppercase()
    if (next !in setOf("DRAFT", "ACTIVE", "RETIRED")) throw IllegalArgumentException("NOTICE_STATUS_INVALID")
    return next
  }

  private fun normalizeSeverity(raw: String): String {
    val next = raw.trim().uppercase()
    if (next !in setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")) throw IllegalArgumentException("RISK_LEVEL_INVALID")
    return next
  }
}
