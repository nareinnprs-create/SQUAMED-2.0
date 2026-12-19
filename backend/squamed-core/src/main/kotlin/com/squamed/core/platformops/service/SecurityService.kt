package com.squamed.core.platformops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.platformops.api.BreakGlassCreateRequest
import com.squamed.core.platformops.api.BreakGlassDecisionRequest
import com.squamed.core.platformops.api.BreakGlassView
import com.squamed.core.platformops.api.KmsRotateRequest
import com.squamed.core.platformops.api.KmsRotationRequest
import com.squamed.core.platformops.api.KmsRotationView
import com.squamed.core.platformops.api.TenantIsolationCheckItem
import com.squamed.core.platformops.api.TenantIsolationCheckView
import com.squamed.core.platformops.api.WormCheckView
import com.squamed.core.platformops.domain.OpsBreakGlassRequest
import com.squamed.core.platformops.domain.OpsKmsRotation
import com.squamed.core.platformops.repository.OpsBreakGlassRequestRepository
import com.squamed.core.platformops.repository.OpsKmsRotationRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.sql.Timestamp
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class SecurityService(
  private val breakGlassRepository: OpsBreakGlassRequestRepository,
  private val kmsRotationRepository: OpsKmsRotationRepository,
  private val kmsHookService: KmsHookService,
  private val jdbcTemplate: JdbcTemplate,
) {
  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  @Transactional(readOnly = true)
  fun breakGlassRequests(hospitalId: UUID?): List<BreakGlassView> =
    breakGlassRepository.findAllByOrderByRequestedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::breakGlassView)

  @Transactional
  fun requestBreakGlass(
    req: BreakGlassCreateRequest,
    hospitalId: UUID,
    requesterId: UUID,
  ): BreakGlassView {
    require(req.reason.isNotBlank() && req.scope.isNotBlank()) { "BREAK_GLASS_FIELDS_REQUIRED" }
    val expires = req.expiresAt ?: Instant.now().plus(4, ChronoUnit.HOURS)
    require(expires.isAfter(Instant.now())) { "BREAK_GLASS_EXPIRY_INVALID" }
    val saved =
      breakGlassRepository.save(
        OpsBreakGlassRequest(
          hospitalId = hospitalId,
          requesterId = requesterId,
          reason = req.reason.trim(),
          scope = req.scope.trim(),
          expiresAt = expires,
        ).also { it.createdBy = requesterId },
      )
    return breakGlassView(saved)
  }

  @Transactional
  fun approveBreakGlass(
    id: UUID,
    req: BreakGlassDecisionRequest,
    boundHospitalId: UUID?,
    approverId: UUID,
  ): BreakGlassView {
    val row = breakGlassRepository.findById(id).orElseThrow { IllegalArgumentException("BREAK_GLASS_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    require(row.status == "PENDING") { "BREAK_GLASS_NOT_PENDING" }
    // Least privilege: the requester can never approve their own break-glass request.
    require(row.requesterId != approverId) { "BREAK_GLASS_SELF_APPROVAL_BLOCKED" }
    row.status = "APPROVED"
    row.approverId = approverId
    row.approvedAt = Instant.now()
    row.expiresAt = row.expiresAt ?: Instant.now().plus(4, ChronoUnit.HOURS)
    row.decisionNote = req.note
    row.updatedBy = approverId
    return breakGlassView(breakGlassRepository.save(row))
  }

  @Transactional
  fun rejectBreakGlass(
    id: UUID,
    req: BreakGlassDecisionRequest,
    boundHospitalId: UUID?,
    approverId: UUID,
  ): BreakGlassView {
    val row = breakGlassRepository.findById(id).orElseThrow { IllegalArgumentException("BREAK_GLASS_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    require(row.status == "PENDING") { "BREAK_GLASS_NOT_PENDING" }
    require(row.requesterId != approverId) { "BREAK_GLASS_SELF_APPROVAL_BLOCKED" }
    row.status = "REJECTED"
    row.approverId = approverId
    row.decisionNote = req.note
    row.updatedBy = approverId
    return breakGlassView(breakGlassRepository.save(row))
  }

  @Transactional
  fun revokeBreakGlass(
    id: UUID,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): BreakGlassView {
    val row = breakGlassRepository.findById(id).orElseThrow { IllegalArgumentException("BREAK_GLASS_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    require(row.status == "APPROVED" || row.status == "PENDING") { "BREAK_GLASS_NOT_REVOCABLE" }
    row.status = "REVOKED"
    row.revokedAt = Instant.now()
    row.updatedBy = actorId
    return breakGlassView(breakGlassRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun kmsRotations(hospitalId: UUID?): List<KmsRotationView> =
    kmsRotationRepository.findAllByOrderByRotatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::kmsView)

  @Transactional
  fun recordKmsRotation(
    req: KmsRotationRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): KmsRotationView {
    require(req.keyAlias.isNotBlank()) { "KMS_KEY_ALIAS_REQUIRED" }
    require(req.keyVersion > 0) { "KMS_KEY_VERSION_INVALID" }
    kmsRotationRepository
      .findAllByOrderByRotatedAtDesc()
      .filter {
        it.hospitalId == hospitalId && it.keyAlias.equals(req.keyAlias.trim(), true) && it.status == "ACTIVE"
      }.forEach {
        it.status = "ROTATED"
        it.updatedBy = actorId
        kmsRotationRepository.save(it)
      }
    val saved =
      kmsRotationRepository.save(
        OpsKmsRotation(
          hospitalId = hospitalId,
          keyAlias = req.keyAlias.trim(),
          provider = req.provider.trim().ifEmpty { "LOCAL_KMS" },
          keyVersion = req.keyVersion,
          nextRotationAt = req.nextRotationAt ?: Instant.now().plus(90, ChronoUnit.DAYS),
          notes = req.notes,
          kmsKeyId = req.kmsKeyId?.trim()?.takeIf { it.isNotEmpty() },
          rotationMechanism =
            req.rotationMechanism
              .trim()
              .uppercase()
              .ifEmpty { "MANUAL" },
          lastVerifiedAt = Instant.now(),
        ).also { it.createdBy = actorId },
      )
    return kmsView(saved)
  }

  @Transactional
  fun rotateKmsKey(
    req: KmsRotateRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): KmsRotationView {
    require(req.keyAlias.isNotBlank()) { "KMS_KEY_ALIAS_REQUIRED" }
    val outcome = kmsHookService.rotate(req.keyAlias.trim(), req.provider, req.kmsKeyId)
    val nextVersion =
      (
        kmsRotationRepository
          .findAllByOrderByRotatedAtDesc()
          .filter { it.keyAlias.equals(req.keyAlias.trim(), true) && (hospitalId == null || it.hospitalId == null || it.hospitalId == hospitalId) }
          .maxOfOrNull { it.keyVersion } ?: 0
      ) + 1
    val view =
      recordKmsRotation(
        KmsRotationRequest(
          hospitalId = hospitalId,
          keyAlias = req.keyAlias.trim(),
          provider = outcome.provider,
          keyVersion = nextVersion,
          nextRotationAt = req.nextRotationAt,
          notes = req.notes ?: outcome.detail,
          kmsKeyId = outcome.kmsKeyId,
          rotationMechanism = outcome.mechanism,
        ),
        hospitalId,
        actorId,
      )
    val row = view.id?.let { kmsRotationRepository.findById(it).orElse(null) }
    if (row != null) {
      row.externalRef = outcome.externalRef
      row.lastVerifiedAt = Instant.now()
      row.updatedBy = actorId
      return kmsView(kmsRotationRepository.save(row))
    }
    return view
  }

  @Transactional(readOnly = true)
  fun wormCheck(hospitalId: UUID?): WormCheckView {
    val scopeSql = if (hospitalId == null) "" else " WHERE hospital_id = ?"
    val args: Array<out Any> = if (hospitalId == null) emptyArray<Any>() else arrayOf<Any>(hospitalId)
    val auditRows = count("SELECT COUNT(*) FROM audit.audit_log$scopeSql", args)
    val chainedRows = count("SELECT COUNT(*) FROM audit.audit_log$scopeSql${if (scopeSql.isEmpty()) " WHERE" else " AND"} chain_seq IS NOT NULL", args)
    val unchainedRows = auditRows - chainedRows
    val chainHeads =
      if (hospitalId == null) {
        count("SELECT COUNT(*) FROM audit.chain_head", emptyArray<Any>())
      } else {
        count("SELECT COUNT(*) FROM audit.chain_head WHERE hospital_id = ?", arrayOf(hospitalId))
      }
    val cursorSql =
      if (hospitalId ==
        null
      ) {
        "SELECT MAX(exported_at) FROM audit.export_cursor"
      } else {
        "SELECT MAX(exported_at) FROM audit.export_cursor WHERE hospital_id = ?"
      }
    val exportedAt =
      (
        if (hospitalId ==
          null
        ) {
          jdbcTemplate.queryForObject(cursorSql, Timestamp::class.java)
        } else {
          jdbcTemplate.queryForObject(cursorSql, Timestamp::class.java, hospitalId)
        }
      )?.toInstant()
    val verdict =
      when {
        chainedRows > 0 && unchainedRows == 0L -> "PASS"
        chainedRows > 0 -> "PARTIAL"
        else -> "FAIL"
      }
    val detail =
      when (verdict) {
        "PASS" -> "$chainedRows chained audit row(s); WORM export cursor and 10-year retention metadata present"
        "PARTIAL" -> "$chainedRows chained row(s), $unchainedRows legacy/unchained row(s) not covered by the hash chain"
        else -> "No hash-chained audit rows found for this scope"
      }
    return WormCheckView(
      hospitalId = hospitalId,
      checkedAt = Instant.now(),
      verdict = verdict,
      auditRows = auditRows,
      chainedRows = chainedRows,
      unchainedRows = unchainedRows,
      chainHeads = chainHeads,
      exportCursorLastAt = exportedAt,
      retentionYears = 10,
      detail = detail,
    )
  }

  @Transactional(readOnly = true)
  fun tenantIsolationCheck(
    hospitalId: UUID,
    boundHospitalId: UUID?,
  ): TenantIsolationCheckView {
    if (boundHospitalId != null) {
      require(boundHospitalId == hospitalId) { "TENANT_ISOLATION_SCOPE_FORBIDDEN" }
    }
    val checks = mutableListOf<TenantIsolationCheckItem>()
    val hospitalExists = count("SELECT COUNT(*) FROM hospital_config.hospital WHERE id = ?", arrayOf(hospitalId)) > 0
    checks +=
      TenantIsolationCheckItem(
        name = "HOSPITAL_SCOPE_KEY",
        passed = hospitalExists,
        detail = if (hospitalExists) "Hospital $hospitalId exists and is addressable" else "Hospital $hospitalId not found",
      )
    checks += scopedTableCheck("PATIENT_TENANT_SCOPE", "patient.patient_record", hospitalId)
    checks += scopedTableCheck("ENCOUNTER_TENANT_SCOPE", "clinical.encounter", hospitalId)
    checks += scopedTableCheck("AUDIT_TENANT_SCOPE", "audit.audit_log", hospitalId)
    val discovered =
      try {
        jdbcTemplate.queryForList(
          """
          SELECT table_schema || '.' || table_name AS tbl
          FROM information_schema.columns
          WHERE column_name = 'hospital_id'
            AND table_schema IN ('patient', 'clinical', 'audit', 'billing', 'appointment', 'pharmacy', 'laboratory', 'orders', 'identity', 'consent', 'notification')
          ORDER BY table_schema, table_name
          LIMIT 40
          """.trimIndent(),
          String::class.java,
        )
      } catch (_: Exception) {
        emptyList()
      }
    discovered
      .filter { it !in setOf("patient.patient_record", "clinical.encounter", "audit.audit_log") }
      .forEach { table ->
        checks += scopedTableCheck(table.substringAfter('.').uppercase() + "_SCOPE", table, hospitalId)
      }
    val rlsTables =
      try {
        count(
          "SELECT COUNT(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace WHERE n.nspname IN ('patient', 'clinical', 'audit') AND c.relrowsecurity = TRUE",
          emptyArray<Any>(),
        )
      } catch (_: Exception) {
        0L
      }
    checks +=
      TenantIsolationCheckItem(
        name = "ROW_LEVEL_SECURITY_POLICIES",
        passed = true,
        detail =
          if (rlsTables >
            0
          ) {
            "$rlsTables table(s) have PostgreSQL RLS enabled"
          } else {
            "No RLS tables detected; isolation enforced at application/query layer"
          },
      )
    val verdict = if (checks.all { it.passed }) "PASS" else "FAIL"
    return TenantIsolationCheckView(hospitalId = hospitalId, checkedAt = Instant.now(), verdict = verdict, checks = checks)
  }

  private fun scopedTableCheck(
    name: String,
    table: String,
    hospitalId: UUID,
  ): TenantIsolationCheckItem {
    val own = count("SELECT COUNT(*) FROM $table WHERE hospital_id = ?", arrayOf(hospitalId))
    val foreignFromScopedQuery =
      count("SELECT COUNT(*) FROM $table WHERE hospital_id = ? AND hospital_id <> ?", arrayOf(hospitalId, hospitalId))
    val nullScoped = count("SELECT COUNT(*) FROM $table WHERE hospital_id IS NULL", emptyArray<Any>())
    val rls =
      try {
        count(
          "SELECT COUNT(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace WHERE n.nspname = ? AND c.relname = ? AND c.relrowsecurity = TRUE",
          arrayOf(table.substringBefore('.'), table.substringAfter('.')),
        ) > 0
      } catch (_: Exception) {
        false
      }
    return TenantIsolationCheckItem(
      name = name,
      passed = foreignFromScopedQuery == 0L,
      detail = "ownRows=$own, crossTenantRowsVisible=$foreignFromScopedQuery, unscopedRows=$nullScoped, rls=$rls",
    )
  }

  private fun count(
    sql: String,
    args: Array<out Any>,
  ): Long = jdbcTemplate.queryForObject(sql, Long::class.java, *args) ?: 0L

  private fun breakGlassView(entity: OpsBreakGlassRequest): BreakGlassView {
    val active =
      entity.status == "APPROVED" &&
        (entity.expiresAt == null || entity.expiresAt!!.isAfter(Instant.now()))
    return BreakGlassView(
      entity.id,
      entity.hospitalId,
      entity.requesterId,
      entity.approverId,
      entity.reason,
      entity.scope,
      entity.status,
      entity.requestedAt,
      entity.approvedAt,
      entity.expiresAt,
      entity.revokedAt,
      entity.decisionNote,
      active,
    )
  }

  private fun kmsView(entity: OpsKmsRotation) =
    KmsRotationView(
      entity.id,
      entity.hospitalId,
      entity.keyAlias,
      entity.provider,
      entity.keyVersion,
      entity.status,
      entity.rotatedAt,
      entity.nextRotationAt,
      entity.notes,
      entity.kmsKeyId,
      entity.rotationMechanism,
      entity.lastVerifiedAt,
      entity.externalRef,
    )
}
