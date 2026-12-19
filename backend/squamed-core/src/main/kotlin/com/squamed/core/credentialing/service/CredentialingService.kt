package com.squamed.core.credentialing.service

import com.squamed.core.credentialing.api.CredentialingCheckView
import com.squamed.core.credentialing.api.CredentialingEnforcementLogView
import com.squamed.core.credentialing.api.CredentialingPolicyDto
import com.squamed.core.credentialing.api.CredentialingPolicyView
import com.squamed.core.credentialing.domain.CredentialingEnforcementLog
import com.squamed.core.credentialing.domain.CredentialingPolicy
import com.squamed.core.credentialing.repository.CredentialingEnforcementLogRepository
import com.squamed.core.credentialing.repository.CredentialingPolicyRepository
import com.squamed.core.hr.api.PrivilegeView
import com.squamed.core.hr.domain.Privilege
import com.squamed.core.hr.repository.CredentialRepository
import com.squamed.core.hr.repository.PrivilegeRepository
import com.squamed.core.masterdata.repository.EmployeeRepository
import org.springframework.dao.DataAccessException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class CredentialingService(
  private val policyRepository: CredentialingPolicyRepository,
  private val logRepository: CredentialingEnforcementLogRepository,
  private val employeeRepository: EmployeeRepository,
  private val privilegeRepository: PrivilegeRepository,
  private val credentialRepository: CredentialRepository,
  private val jdbcTemplate: JdbcTemplate,
) {
  companion object {
    const val ACTION_SCHEDULE_OPD = "SCHEDULE_OPD"
    const val ACTION_PRESCRIBE = "PRESCRIBE"
    const val ACTION_BOOK_OT = "BOOK_OT"
  }

  private fun policyFor(
    hospitalId: UUID,
    actorId: UUID?,
  ): CredentialingPolicy =
    policyRepository.findByHospitalId(hospitalId)
      ?: policyRepository.save(
        CredentialingPolicy(hospitalId = hospitalId).also {
          it.createdBy = actorId
          it.updatedBy = actorId
        },
      )

  @Transactional
  fun policy(
    hospitalId: UUID,
    actorId: UUID?,
  ): CredentialingPolicyView = CredentialingPolicyView.from(policyFor(hospitalId, actorId))

  @Transactional
  fun updatePolicy(
    hospitalId: UUID,
    dto: CredentialingPolicyDto,
    actorId: UUID?,
  ): CredentialingPolicyView {
    val policy = policyFor(hospitalId, actorId)
    dto.enforceScheduling?.let { policy.enforceScheduling = it }
    dto.enforcePrescribing?.let { policy.enforcePrescribing = it }
    dto.enforceOtBooking?.let { policy.enforceOtBooking = it }
    dto.strictMode?.let { policy.strictMode = it }
    dto.graceDays?.let {
      if (it < 0) throw IllegalArgumentException("GRACE_DAYS_INVALID")
      policy.graceDays = it
    }
    policy.updatedBy = actorId
    return CredentialingPolicyView.from(policyRepository.save(policy))
  }

  private fun normalizedAction(action: String): String {
    val a = action.trim().uppercase()
    return when {
      a in setOf("SCHEDULE_OPD", "OPD_SCHEDULE", "SCHEDULE", "SCHEDULING") -> ACTION_SCHEDULE_OPD
      a in setOf("PRESCRIBE", "PRESCRIPTION", "PRESCRIBING") -> ACTION_PRESCRIBE
      a in setOf("BOOK_OT", "OT_BOOKING", "SURGERY", "BOOK_SURGERY") -> ACTION_BOOK_OT
      else -> a
    }
  }

  private fun privilegeMatches(
    privilege: Privilege,
    action: String,
  ): Boolean {
    val code =
      privilege.privilegeCode
        .trim()
        .uppercase()
        .replace('-', '_')
        .replace(' ', '_')
    val name = privilege.privilegeName.trim().uppercase()
    return when (action) {
      ACTION_SCHEDULE_OPD -> {
        code in setOf("SCHEDULE_OPD", "OPD_SCHEDULE", "OPD", "SCHEDULING", "VISITING_CONSULTANT") ||
          code.contains("SCHEDULE") || name.contains("OPD") || name.contains("SCHEDULE")
      }

      ACTION_PRESCRIBE -> {
        code in setOf("PRESCRIBE", "PRESCRIPTION", "PRESCRIBING", "RX") ||
          code.contains("PRESCRIB") || name.contains("PRESCRIB")
      }

      ACTION_BOOK_OT -> {
        code in setOf("BOOK_OT", "OT_BOOKING", "SURGERY", "SURGICAL", "OT") ||
          code.startsWith("OT_") || code.contains("SURG") || name.contains("OT") || name.contains("SURG")
      }

      else -> {
        code == action
      }
    }
  }

  private fun policyEnforces(
    policy: CredentialingPolicy,
    action: String,
  ): Boolean =
    when (action) {
      ACTION_SCHEDULE_OPD -> policy.enforceScheduling
      ACTION_PRESCRIBE -> policy.enforcePrescribing
      ACTION_BOOK_OT -> policy.enforceOtBooking
      else -> false
    }

  @Transactional
  fun enforce(
    hospitalId: UUID,
    subjectUserId: UUID?,
    rawAction: String,
    actorUserId: UUID?,
    endpoint: String?,
    contextRef: String?,
  ): CredentialingCheckView {
    val action = normalizedAction(rawAction)
    val policy = policyFor(hospitalId, actorUserId)
    val evaluatedAt = Instant.now()
    val employee = subjectUserId?.let { employeeRepository.findByHospitalIdAndUserId(hospitalId, it) }
    var allowed = true
    var reason = "NO_EMPLOYEE_LINK"
    var privilegeId: UUID? = null
    var credentialId: UUID? = null
    var enforced = false

    if (subjectUserId == null) {
      reason = "NO_SUBJECT"
    } else if (!policyEnforces(policy, action)) {
      reason = "POLICY_DISABLED"
    } else {
      enforced = true
      if (employee == null) {
        allowed = !policy.strictMode
        reason = if (allowed) "NO_EMPLOYEE_LINK" else "EMPLOYEE_NOT_LINKED"
      } else {
        val employeeId = employee.id!!
        val today = LocalDate.now()
        val graceCutoff = today.minusDays(policy.graceDays.toLong())
        val privileges = privilegeRepository.findByHospitalIdAndEmployeeIdOrderByCreatedAtDesc(hospitalId, employeeId)
        val relevant = privileges.filter { privilegeMatches(it, action) }
        val active =
          relevant.firstOrNull { privilege ->
            val expiresOn = privilege.expiresOn
            privilege.status == "ACTIVE" && (expiresOn == null || !expiresOn.isBefore(graceCutoff))
          }
        val revoked = relevant.firstOrNull { it.status == "REVOKED" }
        val expired =
          relevant.firstOrNull { privilege ->
            val expiresOn = privilege.expiresOn
            privilege.status == "EXPIRED" ||
              (privilege.status == "ACTIVE" && expiresOn != null && expiresOn.isBefore(graceCutoff))
          }
        val credentials =
          credentialRepository
            .findByHospitalIdAndEmployeeIdOrderByExpiresOnDesc(hospitalId, employeeId)
            .filter { credential ->
              val type = credential.credentialType.uppercase()
              type.contains("MEDICAL") || type.contains("LICENSE") || type.contains("REGISTRATION") || type.contains("PRACTICE")
            }
        val expiredCredential = credentials.firstOrNull { it.expiresOn.isBefore(today) || it.status == "EXPIRED" }
        when {
          active != null -> {
            allowed = true
            reason = "ACTIVE_PRIVILEGE"
            privilegeId = active.id
          }

          relevant.isNotEmpty() -> {
            allowed = false
            if (revoked != null && relevant.none { it.status == "ACTIVE" }) {
              reason = "PRIVILEGE_REVOKED"
              privilegeId = revoked.id
            } else if (expired != null) {
              reason = "PRIVILEGE_EXPIRED"
              privilegeId = expired.id
            } else {
              reason = "PRIVILEGE_NOT_ACTIVE"
              privilegeId = relevant.first().id
            }
          }

          expiredCredential != null -> {
            allowed = false
            reason = "CREDENTIAL_EXPIRED"
            credentialId = expiredCredential.id
          }

          policy.strictMode -> {
            allowed = false
            reason = "PRIVILEGE_REQUIRED"
          }

          else -> {
            allowed = true
            reason = "NO_PRIVILEGE_RECORD"
          }
        }
      }
    }

    val log =
      CredentialingEnforcementLog(
        hospitalId = hospitalId,
        actorUserId = actorUserId,
        subjectUserId = subjectUserId,
        employeeId = employee?.id,
        action = action,
        endpoint = endpoint?.take(240),
        allowed = allowed,
        reason = reason,
        privilegeId = privilegeId,
        credentialId = credentialId,
        contextRef = contextRef?.take(200),
        occurredAt = evaluatedAt,
      ).also {
        it.createdBy = actorUserId
        it.updatedBy = actorUserId
      }
    logRepository.save(log)
    return CredentialingCheckView(
      allowed = allowed,
      action = action,
      subjectUserId = subjectUserId,
      employeeId = employee?.id,
      reason = reason,
      privilegeId = privilegeId,
      credentialId = credentialId,
      policyEnforced = enforced,
      evaluatedAt = evaluatedAt,
    )
  }

  @Transactional(readOnly = true)
  fun enforcementLog(
    hospitalId: UUID,
    limit: Int,
  ): List<CredentialingEnforcementLogView> =
    logRepository
      .findByHospitalIdOrderByOccurredAtDesc(hospitalId)
      .take(limit.coerceIn(1, 500))
      .map(CredentialingEnforcementLogView::from)

  @Transactional
  fun extendPrivilege(
    id: UUID,
    hospitalId: UUID,
    expiresOn: LocalDate,
    notes: String?,
    actorId: UUID?,
  ): PrivilegeView {
    if (expiresOn.isBefore(LocalDate.now())) throw IllegalArgumentException("PRIVILEGE_EXPIRY_INVALID")
    val privilege = privilegeRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PRIVILEGE_NOT_FOUND")
    privilege.expiresOn = expiresOn
    privilege.status = "ACTIVE"
    if (privilege.grantedOn == null) privilege.grantedOn = LocalDate.now()
    if (privilege.approvedBy == null) privilege.approvedBy = actorId
    if (privilege.approvedAt == null) privilege.approvedAt = Instant.now()
    notes?.let { privilege.notes = it }
    privilege.updatedBy = actorId
    return PrivilegeView.from(privilegeRepository.save(privilege))
  }

  fun templateDoctorId(templateId: UUID): UUID? = queryUuid("select doctor_id from scheduling.schedule_template where id = ?", templateId)

  fun slotDoctorId(slotId: UUID): UUID? = queryUuid("select doctor_id from scheduling.session_slot where id = ?", slotId)

  fun surgerySurgeonId(scheduleId: UUID): UUID? = queryUuid("select surgeon_id from surgery.surgery_schedule where id = ?", scheduleId)

  private fun queryUuid(
    sql: String,
    id: UUID,
  ): UUID? =
    try {
      jdbcTemplate.queryForObject(sql, UUID::class.java, id)
    } catch (_: DataAccessException) {
      null
    }
}
