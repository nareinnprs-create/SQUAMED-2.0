package com.squamed.core.audit.service

import com.squamed.core.abdm.repository.ConsentArtefactRepository
import com.squamed.core.audit.repository.AuditLogRepository
import com.squamed.core.him.repository.IntegrityFindingRepository
import com.squamed.core.statutory.repository.BirthRegisterRepository
import com.squamed.core.statutory.repository.BmwLogRepository
import com.squamed.core.statutory.repository.DeathRegisterRepository
import com.squamed.core.statutory.repository.IdspNotificationRepository
import com.squamed.core.statutory.repository.MlcCaseRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

data class EvidenceControl(
  val code: String,
  val title: String,
  /** ISO 27001:2022 annex A control or DPDP section this evidence answers to. */
  val standard: String,
  /** SATISFIED | PARTIAL | MISSING */
  val status: String,
  val evidence: Map<String, Long>,
)

data class EvidencePackView(
  val hospitalId: UUID,
  val generatedAt: Instant,
  val controls: List<EvidenceControl>,
  val satisfied: Int,
  val partial: Int,
  val missing: Int,
)

/**
 * H4.3: the audit pack a certification body asks for, assembled from what the system already records
 * instead of a folder of screenshots. Every control names the standard it answers and the counts that
 * prove it; a control with no evidence is reported MISSING, not skipped.
 */
@Service
class AuditEvidenceService(
  private val auditLogRepository: AuditLogRepository,
  private val consentRepository: com.squamed.core.consent.repository.ConsentRepository,
  private val integrityRepository: IntegrityFindingRepository,
  private val mlcRepository: MlcCaseRepository,
  private val birthRepository: BirthRegisterRepository,
  private val deathRepository: DeathRegisterRepository,
  private val bmwRepository: BmwLogRepository,
  private val idspRepository: IdspNotificationRepository,
) {
  @Transactional(readOnly = true)
  fun pack(hospitalId: UUID): EvidencePackView {
    val auditEntries = auditLogRepository.findChainedByHospital(hospitalId).size.toLong()
    val unchained = auditLogRepository.countByHospitalIdAndChainSeqIsNull(hospitalId)
    // Consent is patient-level (consent table), not the ABDM artefact: DPDP asks for the patient's grant.
    val consents = consentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val findings = integrityRepository.findAllForHospital(hospitalId, null)
    val registers =
      mlcRepository.findAllForHospital(hospitalId).size +
        birthRepository.findAllForHospital(hospitalId).size +
        deathRepository.findAllForHospital(hospitalId).size +
        bmwRepository.findAllForHospital(hospitalId).size +
        idspRepository.findAllForHospital(hospitalId).size

    val controls =
      listOf(
        EvidenceControl(
          code = "AUDIT_TRAIL",
          title = "Every clinical and financial write is audited",
          standard = "ISO 27001:2022 A.8.15",
          status =
            if (auditEntries > 0 && unchained == 0L) {
              "SATISFIED"
            } else if (auditEntries > 0) {
              "PARTIAL"
            } else {
              "MISSING"
            },
          evidence = mapOf("chainedEntries" to auditEntries, "unchainedEntries" to unchained),
        ),
        EvidenceControl(
          code = "CONSENT_GOVERNANCE",
          title = "Consent is captured, withdrawn and honoured",
          standard = "DPDP Act 2023 s.6",
          status =
            when {
              consents.isEmpty() -> "MISSING"
              consents.any { it.status == "withdrawn" } -> "SATISFIED"
              else -> "PARTIAL"
            },
          evidence =
            mapOf(
              "artefacts" to consents.size.toLong(),
              "granted" to consents.count { it.status == "GRANTED" }.toLong(),
              "withdrawn" to consents.count { it.status == "withdrawn" }.toLong(),
            ),
        ),
        EvidenceControl(
          code = "REVENUE_INTEGRITY",
          title = "Integrity findings are detected and triaged",
          standard = "SOC 2 CC4.1",
          status = if (findings.isNotEmpty()) "SATISFIED" else "MISSING",
          evidence = mapOf("findings" to findings.size.toLong(), "open" to findings.count { it.status == "OPEN" }.toLong()),
        ),
        EvidenceControl(
          code = "STATUTORY_REGISTERS",
          title = "Statutory registers are kept",
          standard = "DPDP Act 2023 s.8(7) / BMW Rules 2016",
          status = if (registers > 0) "SATISFIED" else "MISSING",
          evidence = mapOf("registerEntries" to registers.toLong()),
        ),
      )

    return EvidencePackView(
      hospitalId = hospitalId,
      generatedAt = Instant.now(),
      controls = controls,
      satisfied = controls.count { it.status == "SATISFIED" },
      partial = controls.count { it.status == "PARTIAL" },
      missing = controls.count { it.status == "MISSING" },
    )
  }
}
