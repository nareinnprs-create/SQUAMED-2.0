package com.squamed.core.insurance.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.insurance.api.PortalSubmissionView
import com.squamed.core.insurance.api.PortalSubmitRequest
import com.squamed.core.insurance.api.SchemeRuleRequest
import com.squamed.core.insurance.api.SchemeRuleView
import com.squamed.core.insurance.domain.PortalSubmission
import com.squamed.core.insurance.domain.SchemeRule
import com.squamed.core.insurance.repository.ClaimRepository
import com.squamed.core.insurance.repository.InsurancePolicyRepository
import com.squamed.core.insurance.repository.PayerRepository
import com.squamed.core.insurance.repository.PortalSubmissionRepository
import com.squamed.core.insurance.repository.PreauthRepository
import com.squamed.core.insurance.repository.SchemeRuleRepository
import com.squamed.core.nhcx.service.NhcxBundleService
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.Base64
import java.util.UUID

@Service
class SchemeRuleService(
  private val schemeRuleRepository: SchemeRuleRepository,
  private val portalSubmissionRepository: PortalSubmissionRepository,
  private val claimRepository: ClaimRepository,
  private val preauthRepository: PreauthRepository,
  private val policyRepository: InsurancePolicyRepository,
  private val payerRepository: PayerRepository,
  private val nhcxBundleService: NhcxBundleService,
  private val jdbcTemplate: JdbcTemplate,
  private val objectMapper: ObjectMapper,
) {
  private val schemeRegex = Regex("^[A-Z0-9_-]{2,40}$")
  private val stateRegex = Regex("^[A-Z0-9]{2,4}$")
  private val portalTypes = setOf("PREAUTH", "CLAIM", "QUERY", "APPEAL", "DISCHARGE", "OTHER")
  private val portalSchemes =
    listOf(
      Triple("PMJAY", "Ayushman Bharat PM-JAY", "PM-JAY"),
      Triple("CGHS", "Central Government Health Scheme", "CGHS"),
      Triple("ESIC", "Employees' State Insurance Corporation", "ESIC"),
      Triple("STATE_SCHEME", "State government health scheme", "State scheme"),
      Triple("AYUSHMAN", "Ayushman Bharat / state empanelled scheme", "Ayushman"),
    )

  private fun view(entity: SchemeRule): SchemeRuleView =
    SchemeRuleView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      schemeCode = entity.schemeCode,
      stateCode = entity.stateCode,
      packageCode = entity.packageCode,
      packageId = entity.packageId,
      rateCeilingInr = entity.rateCeilingInr,
      effectiveFrom = entity.effectiveFrom,
      effectiveTo = entity.effectiveTo,
      isActive = entity.isActive,
      notes = entity.notes,
      coPayPct = entity.coPayPct,
      deductibleInr = entity.deductibleInr,
      subLimitInr = entity.subLimitInr,
      roomRentCapInr = entity.roomRentCapInr,
    )

  private fun submissionView(entity: PortalSubmission): PortalSubmissionView =
    PortalSubmissionView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      schemeCode = entity.schemeCode,
      stateCode = entity.stateCode,
      submissionType = entity.submissionType,
      preauthId = entity.preauthId,
      claimId = entity.claimId,
      admissionId = entity.admissionId,
      mode = entity.mode,
      status = entity.status,
      portalReference = entity.portalReference,
      requestPayload = entity.requestPayload,
      responsePayload = entity.responsePayload,
      errorMessage = entity.errorMessage,
      submittedBy = entity.submittedBy,
      submittedAt = entity.submittedAt,
    )

  @Transactional(readOnly = true)
  fun listRules(
    hospitalId: UUID,
    schemeCode: String?,
    stateCode: String?,
  ): List<SchemeRuleView> {
    val scheme = schemeCode?.trim()?.uppercase()?.ifBlank { null }
    val state = stateCode?.trim()?.uppercase()?.ifBlank { null }
    val rows =
      if (scheme != null) {
        schemeRuleRepository.findByHospitalIdAndSchemeCodeOrderByStateCodeAscPackageCodeAsc(hospitalId, scheme)
      } else {
        schemeRuleRepository.findByHospitalIdOrderBySchemeCodeAscStateCodeAscPackageCodeAsc(hospitalId)
      }
    return rows.filter { state == null || it.stateCode.equals(state, ignoreCase = true) }.map(::view)
  }

  @Transactional
  fun upsertRule(
    hospitalId: UUID,
    request: SchemeRuleRequest,
    actorId: UUID?,
  ): SchemeRuleView {
    val scheme = request.schemeCode.trim().uppercase()
    if (!schemeRegex.matches(scheme)) throw IllegalArgumentException("SCHEME_CODE_INVALID")
    val state =
      request.stateCode
        ?.trim()
        ?.uppercase()
        ?.ifBlank { null }
        ?.also { if (!stateRegex.matches(it)) throw IllegalArgumentException("SCHEME_STATE_CODE_INVALID") }
    val packageCode =
      request.packageCode
        ?.trim()
        ?.ifBlank { null }
        ?.uppercase()
    var packageId = request.packageId
    if (packageCode != null) {
      val found =
        jdbcTemplate
          .queryForList(
            "select id from billing.billing_package where upper(code) = upper(?) order by hospital_id nulls last limit 1",
            packageCode,
          ).firstOrNull()
          ?.get("id") as? UUID
      if (found == null) throw IllegalArgumentException("SCHEME_PACKAGE_NOT_FOUND")
      packageId = found
    } else if (packageId != null) {
      val exists =
        jdbcTemplate.queryForList("select 1 from billing.billing_package where id = ? limit 1", packageId).isNotEmpty()
      if (!exists) throw IllegalArgumentException("SCHEME_PACKAGE_NOT_FOUND")
    }
    if (request.rateCeilingInr != null && request.rateCeilingInr.signum() < 0) {
      throw IllegalArgumentException("SCHEME_RATE_CEILING_INVALID")
    }
    val coPay = request.coPayPct?.setScale(2, RoundingMode.HALF_UP) ?: BigDecimal.ZERO
    if (coPay.signum() < 0 || coPay > BigDecimal("100")) throw IllegalArgumentException("SCHEME_COPAY_INVALID")
    val deductible = request.deductibleInr?.setScale(2, RoundingMode.HALF_UP) ?: BigDecimal.ZERO
    if (deductible.signum() < 0) throw IllegalArgumentException("SCHEME_DEDUCTIBLE_INVALID")
    if (request.subLimitInr != null && request.subLimitInr.signum() < 0) throw IllegalArgumentException("SCHEME_SUBLIMIT_INVALID")
    if (request.roomRentCapInr != null && request.roomRentCapInr.signum() < 0) {
      throw IllegalArgumentException("SCHEME_ROOM_RENT_CAP_INVALID")
    }
    if (request.effectiveFrom != null && request.effectiveTo != null && request.effectiveTo.isBefore(request.effectiveFrom)) {
      throw IllegalArgumentException("SCHEME_RULE_DATES_INVALID")
    }
    val existingById = request.id?.let { schemeRuleRepository.findByIdAndHospitalId(it, hospitalId) }
    if (request.id != null && existingById == null) throw IllegalArgumentException("SCHEME_RULE_NOT_FOUND")
    val duplicate =
      schemeRuleRepository.findByHospitalIdAndSchemeCodeOrderByStateCodeAscPackageCodeAsc(hospitalId, scheme).firstOrNull { row ->
        row.id != existingById?.id &&
          (row.stateCode ?: "").equals(state ?: "", ignoreCase = true) &&
          (row.packageCode ?: "").equals(packageCode ?: "", ignoreCase = true)
      }
    if (duplicate != null) throw IllegalArgumentException("SCHEME_RULE_EXISTS")
    val entity =
      existingById
        ?: SchemeRule(
          hospitalId = hospitalId,
          schemeCode = scheme,
          stateCode = state,
          packageCode = packageCode,
          rateCeilingInr = request.rateCeilingInr?.setScale(2, RoundingMode.HALF_UP),
          isActive = request.isActive,
        ).also { it.createdBy = actorId }
    entity.schemeCode = scheme
    entity.stateCode = state
    entity.packageCode = packageCode
    entity.packageId = packageId
    entity.rateCeilingInr = request.rateCeilingInr?.setScale(2, RoundingMode.HALF_UP)
    entity.effectiveFrom = request.effectiveFrom
    entity.effectiveTo = request.effectiveTo
    entity.isActive = request.isActive
    entity.coPayPct = coPay
    entity.deductibleInr = deductible
    entity.subLimitInr = request.subLimitInr?.setScale(2, RoundingMode.HALF_UP)
    entity.roomRentCapInr = request.roomRentCapInr?.setScale(2, RoundingMode.HALF_UP)
    entity.notes =
      request.notes
        ?.trim()
        ?.ifBlank { null }
        ?.take(400)
    entity.updatedBy = actorId
    return view(schemeRuleRepository.save(entity))
  }

  @Transactional(readOnly = true)
  fun validatePackage(
    hospitalId: UUID,
    schemeCode: String?,
    stateCode: String?,
    packageCode: String,
    amountInr: BigDecimal?,
  ): Map<String, Any?> {
    val code = packageCode.trim()
    if (code.isEmpty()) throw IllegalArgumentException("PACKAGE_CODE_REQUIRED")
    val scheme = schemeCode?.trim()?.uppercase()?.ifBlank { null }
    val state = stateCode?.trim()?.uppercase()?.ifBlank { null }
    val pkg =
      jdbcTemplate
        .queryForList(
          "select id, code, name, scheme, description, inclusions, exclusions, package_type, is_active " +
            "from billing.billing_package where upper(code) = upper(?) and (hospital_id = ? or hospital_id is null) " +
            "order by hospital_id nulls last limit 1",
          code,
          hospitalId,
        ).firstOrNull()
    if (pkg == null) {
      return mapOf(
        "packageCode" to code,
        "schemeCode" to scheme,
        "stateCode" to state,
        "valid" to false,
        "issues" to listOf("PACKAGE_NOT_FOUND"),
      )
    }
    val packageId = pkg["id"] as UUID
    val versionPrice =
      jdbcTemplate
        .queryForList(
          "select price_qar from billing.package_version where package_id = ? and is_active = true " +
            "order by package_version desc limit 1",
          packageId,
        ).firstOrNull()
        ?.get("price_qar")
        ?.let { (it as? BigDecimal) ?: BigDecimal(it.toString()) }
    val effectivePrice = (amountInr ?: versionPrice ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    val today = LocalDate.now()
    val applicableRule =
      if (scheme == null) {
        null
      } else {
        schemeRuleRepository
          .findByHospitalIdAndSchemeCodeOrderByStateCodeAscPackageCodeAsc(hospitalId, scheme)
          .filter { rule ->
            rule.isActive &&
              (rule.effectiveFrom == null || !today.isBefore(rule.effectiveFrom)) &&
              (rule.effectiveTo == null || !today.isAfter(rule.effectiveTo)) &&
              (rule.packageCode == null || rule.packageCode?.equals(code, ignoreCase = true) == true) &&
              (rule.stateCode == null || (state != null && rule.stateCode?.equals(state, ignoreCase = true) == true))
          }.sortedByDescending { rule ->
            var score = 0
            if (rule.packageCode != null) score += 4
            if (rule.stateCode != null) score += 2
            score
          }.firstOrNull()
      }
    val ceiling = applicableRule?.rateCeilingInr
    val withinCeiling = ceiling == null || effectivePrice <= ceiling
    val active = pkg["is_active"] == true
    val inclusions = pkg["inclusions"]?.toString()?.trim().orEmpty()
    val exclusions = pkg["exclusions"]?.toString()?.trim().orEmpty()
    val issues = mutableListOf<String>()
    if (!active) issues += "PACKAGE_INACTIVE"
    if (inclusions.isEmpty()) issues += "INCLUSIONS_MISSING"
    if (exclusions.isEmpty()) issues += "EXCLUSIONS_MISSING"
    if (!withinCeiling) issues += "EXCEEDS_SCHEME_CEILING"
    val packageScheme = pkg["scheme"]?.toString()?.trim().orEmpty()
    val schemeMismatch =
      scheme != null && packageScheme.isNotEmpty() && !packageScheme.equals(scheme, ignoreCase = true)
    if (schemeMismatch) issues += "PACKAGE_SCHEME_MISMATCH"
    return mapOf(
      "packageId" to packageId,
      "packageCode" to pkg["code"],
      "packageName" to pkg["name"],
      "packageScheme" to pkg["scheme"],
      "packageType" to pkg["package_type"],
      "schemeCode" to scheme,
      "stateCode" to state,
      "packagePriceInr" to versionPrice?.setScale(2, RoundingMode.HALF_UP),
      "effectivePriceInr" to effectivePrice,
      "rateCeilingInr" to ceiling?.setScale(2, RoundingMode.HALF_UP),
      "withinCeiling" to withinCeiling,
      "varianceInr" to ceiling?.let { effectivePrice.subtract(it).setScale(2, RoundingMode.HALF_UP) },
      "inclusions" to inclusions.ifBlank { null },
      "exclusions" to exclusions.ifBlank { null },
      "hasInclusions" to inclusions.isNotEmpty(),
      "hasExclusions" to exclusions.isNotEmpty(),
      "ruleId" to applicableRule?.id,
      "valid" to issues.isEmpty(),
      "issues" to issues,
    )
  }

  // -- government portal readiness + sandbox fallback ------------------------------------------

  private fun portalConfig(
    scheme: String,
    key: String,
  ): String? {
    val schemeKey = scheme.uppercase().replace('-', '_')
    val propKey = key.lowercase().replace('-', '_')
    return System.getProperty("squamed.scheme-portal.${scheme.lowercase()}.$key")?.takeIf { it.isNotBlank() }
      ?: System.getenv("SQUAMED_SCHEME_PORTAL_${schemeKey}_${key.uppercase().replace('-', '_')}")?.takeIf { it.isNotBlank() }
      ?: System.getenv("SQUAMED_SCHEME_PORTAL_${key.uppercase().replace('-', '_')}")?.takeIf { it.isNotBlank() }
      ?: System.getProperty("squamed.scheme-portal.$propKey")?.takeIf { it.isNotBlank() }
  }

  fun portalStatus(): Map<String, Any?> =
    mapOf(
      "sandboxFallback" to true,
      "schemes" to
        portalSchemes.map { (code, name, label) ->
          val url = portalConfig(code, "url")
          mapOf(
            "code" to code,
            "name" to name,
            "label" to label,
            "configured" to !url.isNullOrBlank(),
            "urlConfigured" to !url.isNullOrBlank(),
            "usernameConfigured" to !portalConfig(code, "username").isNullOrBlank(),
            "clientIdConfigured" to !portalConfig(code, "client-id").isNullOrBlank(),
            "defaultMode" to if (!url.isNullOrBlank()) "live" else "sandbox",
            "sandboxFallback" to true,
          )
        },
      "note" to
        "Set SQUAMED_SCHEME_PORTAL_<SCHEME>_URL (or SQUAMED_SCHEME_PORTAL_URL) and credentials to submit live; otherwise submissions are recorded as sandbox acknowledgements.",
    )

  private fun fieldText(
    node: JsonNode?,
    vararg fields: String,
  ): String? {
    if (node == null) return null
    for (field in fields) {
      val direct = node.get(field)
      if (direct != null && !direct.isNull) return direct.asText()
    }
    node.fields().forEach { (_, value) ->
      if (value.isObject) {
        val nested = fieldText(value, *fields)
        if (nested != null) return nested
      }
    }
    return null
  }

  @Transactional
  fun submit(
    hospitalId: UUID,
    request: PortalSubmitRequest,
    actorId: UUID?,
  ): PortalSubmissionView {
    val type = request.submissionType.trim().uppercase()
    if (type !in portalTypes) throw IllegalArgumentException("PORTAL_SUBMISSION_TYPE_INVALID")
    val claim = request.claimId?.let { claimRepository.findByIdAndHospitalId(it, hospitalId) ?: throw IllegalArgumentException("INSURANCE_CLAIM_NOT_FOUND") }
    val preauth =
      request.preauthId?.let {
        preauthRepository.findByIdAndHospitalId(it, hospitalId)
          ?: throw IllegalArgumentException("INSURANCE_PREAUTH_NOT_FOUND")
      }
    if (request.admissionId != null) {
      val exists =
        jdbcTemplate.queryForList("select 1 from ipd.admission where id = ? and hospital_id = ?", request.admissionId, hospitalId).isNotEmpty()
      if (!exists) throw IllegalArgumentException("INSURANCE_ADMISSION_NOT_FOUND")
    }
    if (claim == null && preauth == null && request.admissionId == null) {
      throw IllegalArgumentException("PORTAL_SUBMISSION_TARGET_REQUIRED")
    }
    val payerId = claim?.payerId ?: preauth?.let { policyRepository.findByIdAndHospitalId(it.policyId, hospitalId)?.payerId }
    val payer = payerId?.let { payerRepository.findById(it).orElse(null) }
    val schemeCode =
      (
        request.schemeCode
          ?.trim()
          ?.uppercase()
          ?.ifBlank { null }
          ?: payer
            ?.schemeCode
            ?.trim()
            ?.uppercase()
            ?.ifBlank { null }
          ?: payer?.payerType?.trim()?.uppercase()
          ?: "GENERAL"
      )
    val stateCode =
      request.stateCode
        ?.trim()
        ?.uppercase()
        ?.ifBlank { null }
        ?: payer
          ?.stateCode
          ?.trim()
          ?.uppercase()
          ?.ifBlank { null }
    val payloadMap =
      mutableMapOf<String, Any?>(
        "submissionType" to type,
        "schemeCode" to schemeCode,
        "stateCode" to stateCode,
        "claimId" to claim?.id,
        "preauthId" to preauth?.id,
        "admissionId" to (request.admissionId ?: claim?.admissionId ?: preauth?.admissionId),
        "note" to request.note?.trim()?.ifBlank { null },
      )
    if (claim != null) {
      payloadMap["bundle"] = nhcxBundleService.bundle(hospitalId, claim.id!!)
    }
    if (preauth != null) {
      payloadMap["preauth"] =
        mapOf(
          "id" to preauth.id,
          "policyId" to preauth.policyId,
          "patientId" to preauth.patientId,
          "requestedAmount" to preauth.requestedAmount,
          "approvedAmount" to preauth.approvedAmount,
          "status" to preauth.status,
          "admissionId" to preauth.admissionId,
        )
    }
    val requestJson = objectMapper.valueToTree<JsonNode>(payloadMap)
    val url = portalConfig(schemeCode, "url")
    val requestedMode =
      request.mode
        ?.trim()
        ?.lowercase()
        ?.ifBlank { null }
    if (requestedMode != null && requestedMode !in setOf("sandbox", "live", "stub")) {
      throw IllegalArgumentException("PORTAL_MODE_UNSUPPORTED")
    }
    val useLive = requestedMode == "live" && !url.isNullOrBlank()
    val now = Instant.now()
    val submission =
      if (useLive) {
        sendLive(
          hospitalId,
          schemeCode,
          stateCode,
          type,
          claim?.id,
          preauth?.id,
          request.admissionId ?: claim?.admissionId ?: preauth?.admissionId,
          requestJson,
          url!!,
          actorId,
          now,
        )
      } else {
        val digest =
          MessageDigest
            .getInstance("SHA-256")
            .digest("$schemeCode|$type|${claim?.id ?: preauth?.id ?: request.admissionId}|$now".toByteArray())
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
            .uppercase()
        val reference = "SBX-$type-${digest.take(10)}"
        val response =
          objectMapper.valueToTree<JsonNode>(
            mapOf(
              "status" to "SANDBOX_ACKNOWLEDGED",
              "portalReference" to reference,
              "message" to
                if (requestedMode == "live") {
                  "Live portal URL is not configured for $schemeCode; recorded sandbox acknowledgement."
                } else {
                  "Sandbox fallback acknowledgement; no live government portal submission was made."
                },
            ),
          )
        portalSubmissionRepository.save(
          PortalSubmission(
            hospitalId = hospitalId,
            schemeCode = schemeCode,
            stateCode = stateCode,
            submissionType = type,
            preauthId = preauth?.id,
            claimId = claim?.id,
            admissionId = request.admissionId ?: claim?.admissionId ?: preauth?.admissionId,
            mode = "sandbox",
            status = "SANDBOX_ACKNOWLEDGED",
            portalReference = reference,
            requestPayload = requestJson,
            responsePayload = response,
            submittedBy = actorId,
            submittedAt = now,
          ).also { it.createdBy = actorId },
        )
      }
    return submissionView(submission)
  }

  private fun sendLive(
    hospitalId: UUID,
    schemeCode: String,
    stateCode: String?,
    type: String,
    claimId: UUID?,
    preauthId: UUID?,
    admissionId: UUID?,
    requestJson: JsonNode,
    url: String,
    actorId: UUID?,
    now: Instant,
  ): PortalSubmission {
    val builder =
      HttpRequest
        .newBuilder()
        .uri(URI.create(url))
        .timeout(Duration.ofSeconds(20))
        .header("Content-Type", "application/json")
        .header("Accept", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestJson)))
    val username = portalConfig(schemeCode, "username")
    val password = portalConfig(schemeCode, "password")
    val clientId = portalConfig(schemeCode, "client-id")
    val clientSecret = portalConfig(schemeCode, "client-secret")
    if (username != null && password != null) {
      builder.header("Authorization", "Basic " + Base64.getEncoder().encodeToString("$username:$password".toByteArray()))
    }
    if (clientId != null) builder.header("client_id", clientId)
    if (clientSecret != null) builder.header("client_secret", clientSecret)
    val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
    return try {
      val response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString())
      val responseJson = runCatching { objectMapper.readTree(response.body()) }.getOrNull()
      val ok = response.statusCode() in 200..299
      val reference = fieldText(responseJson, "portalReference", "ackNo", "reference", "id")
      val status =
        if (!ok) {
          "FAILED"
        } else if (!reference.isNullOrBlank()) {
          "ACKNOWLEDGED"
        } else {
          "SUBMITTED"
        }
      portalSubmissionRepository.save(
        PortalSubmission(
          hospitalId = hospitalId,
          schemeCode = schemeCode,
          stateCode = stateCode,
          submissionType = type,
          preauthId = preauthId,
          claimId = claimId,
          admissionId = admissionId,
          mode = "live",
          status = status,
          portalReference = reference?.take(120),
          requestPayload = requestJson,
          responsePayload = responseJson,
          errorMessage = if (ok) null else "HTTP ${response.statusCode()}: ${response.body().take(300)}".take(400),
          submittedBy = actorId,
          submittedAt = now,
        ).also { it.createdBy = actorId },
      )
    } catch (e: Exception) {
      portalSubmissionRepository.save(
        PortalSubmission(
          hospitalId = hospitalId,
          schemeCode = schemeCode,
          stateCode = stateCode,
          submissionType = type,
          preauthId = preauthId,
          claimId = claimId,
          admissionId = admissionId,
          mode = "live",
          status = "FAILED",
          requestPayload = requestJson,
          errorMessage = "Portal submission failed: ${e.message ?: e.javaClass.simpleName}".take(400),
          submittedBy = actorId,
          submittedAt = now,
        ).also { it.createdBy = actorId },
      )
    }
  }

  @Transactional(readOnly = true)
  fun submissions(
    hospitalId: UUID,
    claimId: UUID?,
    preauthId: UUID?,
  ): List<PortalSubmissionView> {
    val rows =
      when {
        claimId != null -> portalSubmissionRepository.findByHospitalIdAndClaimIdOrderBySubmittedAtDesc(hospitalId, claimId)
        preauthId != null -> portalSubmissionRepository.findByHospitalIdAndPreauthIdOrderBySubmittedAtDesc(hospitalId, preauthId)
        else -> portalSubmissionRepository.findByHospitalIdOrderBySubmittedAtDesc(hospitalId)
      }
    return rows.map(::submissionView)
  }

  @Transactional(readOnly = true)
  fun deskStaff(
    query: String?,
    hospitalId: UUID,
    roles: List<String>? = null,
  ): List<Map<String, Any?>> {
    val needle = query?.trim()?.lowercase()?.ifBlank { null }
    val requiredRoles = roles?.filter { it.isNotBlank() } ?: emptyList()
    val rows =
      jdbcTemplate.queryForList(
        "select u.id, u.email, " +
          "coalesce(nullif(p.display_name, ''), trim(coalesce(p.first_name, '') || ' ' || coalesce(p.last_name, '')), u.email) as display_name, " +
          "coalesce((select string_agg(r.name, ',') from identity.user_role ur " +
          "join identity.role r on r.id = ur.role_id where ur.user_id = u.id), '') as roles " +
          "from identity.user u left join identity.user_profile p on p.user_id = u.id " +
          "where u.status = 'active' and exists (" +
          "select 1 from identity.user_role ur where ur.user_id = u.id and (ur.hospital_id = ? or ur.hospital_id is null)" +
          ") order by display_name limit 200",
        hospitalId,
      )
    return rows
      .map { row ->
        val roleList =
          row["roles"]
            ?.toString()
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() } ?: emptyList()
        mapOf(
          "id" to row["id"],
          "displayName" to row["display_name"],
          "email" to row["email"],
          "roles" to roleList,
        )
      }.filter { row ->
        (needle == null || row["displayName"].toString().lowercase().contains(needle) || row["email"].toString().lowercase().contains(needle)) &&
          (requiredRoles.isEmpty() || (row["roles"] as List<*>).any { it.toString() in requiredRoles })
      }
  }
}
