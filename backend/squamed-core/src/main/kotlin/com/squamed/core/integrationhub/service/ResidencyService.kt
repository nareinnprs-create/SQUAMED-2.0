package com.squamed.core.integrationhub.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.integrationhub.domain.IhDataRoute
import com.squamed.core.integrationhub.domain.IhResidencyPolicy
import com.squamed.core.integrationhub.repository.IhDataRouteRepository
import com.squamed.core.integrationhub.repository.IhResidencyPolicyRepository
import org.springframework.core.env.Environment
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.time.Instant
import java.util.UUID

data class ResidencyPolicyRequest(
  val hospitalId: UUID? = null,
  val jurisdiction: String = "IN",
  val region: String = "ap-south-1",
  val deploymentMode: String = "CLOUD",
  val crossBorderAllowed: Boolean = false,
  val retentionDays: Int = 3650,
  val encryptionAtRest: String = "AES-256",
  val keyReference: String? = null,
  val backupRegion: String? = null,
  val status: String = "ACTIVE",
  val notes: String? = null,
)

data class ResidencyPolicyView(
  val id: UUID?,
  val hospitalId: UUID?,
  val jurisdiction: String,
  val region: String,
  val deploymentMode: String,
  val crossBorderAllowed: Boolean,
  val retentionDays: Int,
  val encryptionAtRest: String,
  val keyReference: String?,
  val backupRegion: String?,
  val status: String,
  val notes: String?,
)

data class DataRouteRequest(
  val hospitalId: UUID? = null,
  val dataClass: String,
  val destination: String,
  val region: String = "ap-south-1",
  val provider: String? = null,
  val allowed: Boolean = true,
  val encryption: String = "TLS1.3+AES-256",
  val notes: String? = null,
)

data class DataRouteView(
  val id: UUID?,
  val hospitalId: UUID?,
  val dataClass: String,
  val destination: String,
  val region: String,
  val provider: String?,
  val allowed: Boolean,
  val encryption: String,
  val notes: String?,
)

data class ResidencyCheck(
  val name: String,
  val passed: Boolean,
  val detail: String,
  val blocking: Boolean = true,
)

data class ResidencyStatusView(
  val hospitalId: UUID?,
  val generatedAt: Instant,
  val verdict: String,
  val summary: String,
  val jurisdiction: String,
  val region: String,
  val deploymentMode: String,
  val hostingProvider: String,
  val databaseHost: String?,
  val storageRegion: String?,
  val telemetryEndpoint: String?,
  val retentionDays: Int,
  val policy: ResidencyPolicyView,
  val routes: List<DataRouteView>,
  val checks: List<ResidencyCheck>,
  val externalConstraints: List<String>,
)

@Service
class ResidencyService(
  private val policyRepository: IhResidencyPolicyRepository,
  private val routeRepository: IhDataRouteRepository,
  private val environment: Environment,
) {
  companion object {
    private val indiaRegex = Regex("(?i)(ap-south-[12]|mumbai|india|^in-|bom|delhi)")

    fun isIndiaRegion(region: String?): Boolean = !region.isNullOrBlank() && indiaRegex.containsMatchIn(region.trim())

    fun verdictFor(
      checks: List<ResidencyCheck>,
      constraints: List<String>,
    ): String =
      when {
        checks.any { it.blocking && !it.passed } -> "FAIL"
        constraints.isNotEmpty() || checks.any { !it.passed } -> "PARTIAL"
        else -> "PASS"
      }
  }

  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  private fun findPolicy(hospitalId: UUID?): IhResidencyPolicy {
    val rows = policyRepository.findAllByOrderByCreatedAtDesc()
    return rows.firstOrNull { it.hospitalId != null && it.hospitalId == hospitalId }
      ?: rows.firstOrNull { it.hospitalId == null }
      ?: IhResidencyPolicy()
  }

  private fun effectiveRoutes(hospitalId: UUID?): List<IhDataRoute> {
    val rows = routeRepository.findAllByOrderByDataClassAsc()
    val tenant = rows.filter { hospitalId != null && it.hospitalId == hospitalId }.associateBy { it.dataClass.uppercase() }
    val global = rows.filter { it.hospitalId == null }
    return (global + rows.filter { it.hospitalId == hospitalId })
      .distinctBy { it.id }
      .map { row ->
        tenant[row.dataClass.uppercase()] ?: row
      }.distinctBy { it.dataClass.uppercase() }
      .sortedBy { it.dataClass }
  }

  @Transactional(readOnly = true)
  fun policies(hospitalId: UUID?): List<ResidencyPolicyView> =
    policyRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::policyView)

  @Transactional
  fun upsertPolicy(
    req: ResidencyPolicyRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): ResidencyPolicyView {
    require(req.jurisdiction.trim().uppercase() == "IN") { "RESIDENCY_JURISDICTION_UNSUPPORTED" }
    require(req.region.isNotBlank()) { "RESIDENCY_REGION_REQUIRED" }
    require(req.retentionDays in 1..36500) { "RESIDENCY_RETENTION_INVALID" }
    val mode =
      req.deploymentMode
        .trim()
        .uppercase()
        .ifBlank { "CLOUD" }
    require(mode in setOf("CLOUD", "NEON_MUMBAI", "ON_PREM", "HYBRID", "SOVEREIGN")) { "RESIDENCY_DEPLOYMENT_MODE_INVALID" }
    val existing =
      policyRepository.findAllByOrderByCreatedAtDesc().firstOrNull {
        if (hospitalId == null) it.hospitalId == null else it.hospitalId == hospitalId
      }
    val row = existing ?: IhResidencyPolicy(hospitalId = hospitalId).also { it.createdBy = actorId }
    row.jurisdiction = req.jurisdiction.trim().uppercase()
    row.region = req.region.trim()
    row.deploymentMode = mode
    row.crossBorderAllowed = req.crossBorderAllowed
    row.retentionDays = req.retentionDays
    row.encryptionAtRest = req.encryptionAtRest.trim().ifEmpty { "AES-256" }
    row.keyReference = req.keyReference?.trim()?.takeIf { it.isNotEmpty() }
    row.backupRegion = req.backupRegion?.trim()?.takeIf { it.isNotEmpty() }
    row.status =
      req.status
        .trim()
        .uppercase()
        .ifBlank { "ACTIVE" }
    row.notes = req.notes
    row.updatedBy = actorId
    return policyView(policyRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun routes(hospitalId: UUID?): List<DataRouteView> = effectiveRoutes(hospitalId).map(::routeView)

  @Transactional
  fun upsertRoute(
    req: DataRouteRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): DataRouteView {
    require(req.dataClass.isNotBlank() && req.destination.isNotBlank()) { "RESIDENCY_ROUTE_FIELDS_REQUIRED" }
    val dataClass = req.dataClass.trim().uppercase()
    val existing =
      routeRepository.findAllByOrderByDataClassAsc().firstOrNull {
        it.dataClass.equals(dataClass, true) && it.hospitalId == hospitalId
      }
    val row = existing ?: IhDataRoute(hospitalId = hospitalId, dataClass = dataClass, destination = req.destination.trim()).also { it.createdBy = actorId }
    row.destination = req.destination.trim()
    row.region = req.region.trim().ifEmpty { "ap-south-1" }
    row.provider = req.provider?.trim()?.takeIf { it.isNotEmpty() }
    row.allowed = req.allowed
    row.encryption = req.encryption.trim().ifEmpty { "TLS1.3+AES-256" }
    row.notes = req.notes
    row.updatedBy = actorId
    return routeView(routeRepository.save(row))
  }

  @Transactional
  fun deleteRoute(
    id: UUID,
    boundHospitalId: UUID?,
  ) {
    val row = routeRepository.findById(id).orElseThrow { IllegalArgumentException("RESIDENCY_ROUTE_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    routeRepository.delete(row)
  }

  @Transactional(readOnly = true)
  fun status(hospitalId: UUID?): ResidencyStatusView {
    val policy = findPolicy(hospitalId)
    val routes = effectiveRoutes(hospitalId)
    val hostingProvider = environment.getProperty("SQUAMED_HOSTING_PROVIDER")?.trim()?.ifEmpty { null } ?: "cloudflare"
    val deployMode =
      environment
        .getProperty("SQUAMED_DEPLOYMENT_MODE")
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: policy.deploymentMode
    val region =
      environment.getProperty("SQUAMED_DEPLOY_REGION")?.trim()?.ifEmpty { null }
        ?: environment.getProperty("SQUAMED_DB_REGION")?.trim()?.ifEmpty { null }
        ?: policy.region
    val dbHost = parseHost(environment.getProperty("DB_URL"))
    val storageRegion = environment.getProperty("SQUAMED_STORAGE_REGION")?.trim()?.ifEmpty { null } ?: region
    val telemetryEndpoint = environment.getProperty("OTEL_EXPORTER_OTLP_ENDPOINT")?.trim()?.ifEmpty { null }
    val checks = mutableListOf<ResidencyCheck>()
    checks += ResidencyCheck("POLICY_JURISDICTION_IN", policy.jurisdiction.equals("IN", true), "Policy jurisdiction=${policy.jurisdiction}")
    checks += ResidencyCheck("REGION_IN_INDIA", isIndiaRegion(region), "Effective region=$region (policy=${policy.region})")
    checks +=
      ResidencyCheck(
        "DEPLOYMENT_MODE_SUPPORTED",
        deployMode in setOf("CLOUD", "NEON_MUMBAI", "ON_PREM", "HYBRID", "SOVEREIGN"),
        "Deployment mode=$deployMode",
      )
    checks += ResidencyCheck("CROSS_BORDER_DISABLED", !policy.crossBorderAllowed, "crossBorderAllowed=${policy.crossBorderAllowed}")
    val outOfRegionRoutes = routes.filter { it.allowed && !isIndiaRegion(it.region) }
    val routeDetail =
      if (outOfRegionRoutes.isEmpty()) {
        "${routes.count { it.allowed }} allowed route(s) in India region"
      } else {
        "Out-of-region allowed routes: ${outOfRegionRoutes.joinToString(", ") { "${it.dataClass}->${it.region}" }}"
      }
    checks += ResidencyCheck("DATA_ROUTES_IN_REGION", outOfRegionRoutes.isEmpty(), routeDetail)
    checks +=
      ResidencyCheck(
        "ENCRYPTION_AT_REST",
        policy.encryptionAtRest.isNotBlank() && Regex("(?i)(aes|chacha|kms)").containsMatchIn(policy.encryptionAtRest),
        "Encryption at rest=${policy.encryptionAtRest}",
      )
    checks +=
      ResidencyCheck(
        "BACKUP_REGION_IN_INDIA",
        policy.backupRegion.isNullOrBlank() || isIndiaRegion(policy.backupRegion),
        "Backup region=${policy.backupRegion ?: "same-as-primary"}",
        blocking = false,
      )
    val dbInRegion =
      dbHost == null || dbHost.isBlank() || dbHost.contains("localhost") || dbHost.contains("127.0.0.1") || isIndiaRegion(region) || dbHost.contains("mumbai")
    checks += ResidencyCheck("DATABASE_REGION_IN_INDIA", dbInRegion, "Database host=${dbHost ?: "self-hosted/unknown"}; region=$region", blocking = false)
    val telemetryLocal =
      telemetryEndpoint == null ||
        telemetryEndpoint.contains("localhost") ||
        telemetryEndpoint.contains("127.0.0.1") ||
        telemetryEndpoint.contains(":4317") ||
        environment.getProperty("SQUAMED_TELEMETRY_IN_REGION", "false").toBoolean() ||
        isIndiaRegion(region)
    checks +=
      ResidencyCheck(
        "TELEMETRY_IN_REGION",
        telemetryLocal,
        if (telemetryEndpoint == null) "OTLP endpoint not configured (self-hosted default)" else "OTLP endpoint=$telemetryEndpoint",
        blocking = false,
      )
    checks +=
      ResidencyCheck(
        "STORAGE_REGION_IN_INDIA",
        isIndiaRegion(storageRegion),
        "Object storage region=$storageRegion",
        blocking = false,
      )
    val constraints = mutableListOf<String>()
    if (hostingProvider.equals("cloudflare", true) && !isIndiaRegion(region)) {
      constraints +=
        "Cloudflare has no India container/R2 region (APAC/Incheon only). " +
        "Strict India residency requires Neon Mumbai, on-prem, or another India-region host."
    }
    if (!isIndiaRegion(region)) {
      constraints += "Configured region '$region' is outside India; set SQUAMED_DEPLOY_REGION/SQUAMED_DB_REGION to ap-south-1 (Mumbai) or run on-prem."
    }
    if (!telemetryLocal) {
      constraints += "OTLP telemetry endpoint appears external to India; route traces to a self-hosted collector in-region."
    }
    val verdict = verdictFor(checks, constraints)
    val summary =
      when (verdict) {
        "PASS" -> "All India residency controls satisfied for region $region"
        "PARTIAL" -> "Controls configured but deployment has external hosting constraints: ${constraints.firstOrNull() ?: "non-blocking check failed"}"
        else -> "Residency non-compliant: ${checks.filter { it.blocking && !it.passed }.joinToString("; ") { it.name }}"
      }
    return ResidencyStatusView(
      hospitalId = hospitalId,
      generatedAt = Instant.now(),
      verdict = verdict,
      summary = summary,
      jurisdiction = policy.jurisdiction,
      region = region,
      deploymentMode = deployMode,
      hostingProvider = hostingProvider,
      databaseHost = dbHost,
      storageRegion = storageRegion,
      telemetryEndpoint = telemetryEndpoint,
      retentionDays = policy.retentionDays,
      policy = policyView(policy),
      routes = routes.map(::routeView),
      checks = checks,
      externalConstraints = constraints,
    )
  }

  private fun parseHost(url: String?): String? {
    if (url.isNullOrBlank()) return null
    return try {
      val normalized = if (url.startsWith("jdbc:")) url.removePrefix("jdbc:") else url
      URI(normalized).host
    } catch (_: Exception) {
      null
    }
  }

  private fun policyView(entity: IhResidencyPolicy) =
    ResidencyPolicyView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      jurisdiction = entity.jurisdiction,
      region = entity.region,
      deploymentMode = entity.deploymentMode,
      crossBorderAllowed = entity.crossBorderAllowed,
      retentionDays = entity.retentionDays,
      encryptionAtRest = entity.encryptionAtRest,
      keyReference = entity.keyReference,
      backupRegion = entity.backupRegion,
      status = entity.status,
      notes = entity.notes,
    )

  private fun routeView(entity: IhDataRoute) =
    DataRouteView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      dataClass = entity.dataClass,
      destination = entity.destination,
      region = entity.region,
      provider = entity.provider,
      allowed = entity.allowed,
      encryption = entity.encryption,
      notes = entity.notes,
    )
}
