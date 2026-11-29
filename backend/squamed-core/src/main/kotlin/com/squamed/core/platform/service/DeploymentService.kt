package com.squamed.core.platform.service

import com.squamed.core.ai.domain.ModelConfig
import com.squamed.core.ai.repository.ModelConfigRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.platform.domain.PlatformLicense
import com.squamed.core.platform.domain.PlatformSetting
import com.squamed.core.platform.repository.PlatformLicenseRepository
import com.squamed.core.platform.repository.PlatformSettingRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.time.Instant
import java.util.UUID

data class EgressFinding(
  val modelName: String,
  val provider: String,
  val endpoint: String,
  val external: Boolean,
)

data class EgressAudit(
  val mode: String,
  val findings: List<EgressFinding>,
  val verdict: String,
  val detail: String,
)

data class DeploymentReport(
  val mode: String,
  val sovereignEnforced: Boolean,
  val egress: EgressAudit,
  val license: LicenseView,
)

data class LicenseView(
  val tenantName: String?,
  val maxHospitals: Int?,
  val hospitalsUsed: Int,
  val expiresAt: Instant?,
  val status: String,
)

/**
 * 08.04: the deployment mode is a runtime setting, so an on-prem installer flips it without a
 * rebuild. In SOVEREIGN mode no model provider may reach an external endpoint - that is enforced at
 * dispatch, not merely documented, and the egress audit reports what it can see.
 */
@Service
class DeploymentService(
  private val settingRepository: PlatformSettingRepository,
  private val licenseRepository: PlatformLicenseRepository,
  private val modelRepository: ModelConfigRepository,
  private val hospitalRepository: HospitalRepository,
) {
  companion object {
    const val MODE_KEY = "deployment.mode"
    val MODES = setOf("CLOUD", "PRIVATE_CLOUD", "HYBRID", "ON_PREM", "SOVEREIGN", "EDGE")
    private const val SOVEREIGN = "SOVEREIGN"
  }

  fun mode(): String = settingRepository.findBySettingKey(MODE_KEY)?.settingValue?.uppercase() ?: "CLOUD"

  @Transactional
  fun setMode(
    mode: String,
    actorId: UUID?,
  ): String {
    val next = mode.uppercase()
    require(next in MODES) { "DEPLOYMENT_MODE_INVALID" }
    val setting =
      settingRepository.findBySettingKey(MODE_KEY)
        ?: PlatformSetting(settingKey = MODE_KEY, settingValue = next).also { it.createdBy = actorId }
    setting.settingValue = next
    setting.updatedBy = actorId
    settingRepository.save(setting)
    return next
  }

  /** Blocks an external provider when the installation is sovereign. */
  fun assertProviderAllowed(model: ModelConfig) {
    if (mode() != SOVEREIGN) return
    if (model.provider.equals("ECHO", ignoreCase = true)) return
    val endpoint = endpointOf(model)
    require(!isExternal(endpoint)) { "SOVEREIGN_EGRESS_BLOCKED: $endpoint" }
  }

  fun egressAudit(): EgressAudit {
    val current = mode()
    val findings =
      modelRepository.findAllByOrderByCreatedAtAsc().map { model ->
        val endpoint = endpointOf(model)
        EgressFinding(
          modelName = model.name,
          provider = model.provider,
          endpoint = endpoint,
          external = !model.provider.equals("ECHO", ignoreCase = true) && isExternal(endpoint),
        )
      }
    val external = findings.filter { it.external }
    val verdict =
      when {
        current == SOVEREIGN && external.isNotEmpty() -> "FAIL"
        external.isNotEmpty() -> "ADVISORY"
        else -> "PASS"
      }
    val detail =
      when (verdict) {
        "FAIL" -> "${external.size} external model endpoint(s) configured while sovereign"
        "ADVISORY" -> "${external.size} external model endpoint(s); allowed outside sovereign mode"
        else -> "no external model endpoints configured"
      }
    return EgressAudit(current, findings, verdict, detail)
  }

  fun report(): DeploymentReport {
    val current = mode()
    return DeploymentReport(
      mode = current,
      sovereignEnforced = current == SOVEREIGN,
      egress = egressAudit(),
      license = license(),
    )
  }

  fun license(): LicenseView {
    val current =
      licenseRepository.findFirstByOrderByCreatedAtDesc()
        ?: return LicenseView(null, null, hospitalRepository.findAll().size, null, "UNLICENSED")
    val hospitals = hospitalRepository.findAll().size
    val expired = current.expiresAt.isBefore(Instant.now())
    val status =
      when {
        expired -> "EXPIRED"
        hospitals > current.maxHospitals -> "OVER_CAP"
        else -> "ACTIVE"
      }
    return LicenseView(current.tenantName, current.maxHospitals, hospitals, current.expiresAt, status)
  }

  @Transactional
  fun recordLicense(
    tenantName: String,
    maxHospitals: Int,
    expiresAt: Instant,
    actorId: UUID?,
  ): LicenseView {
    require(tenantName.isNotBlank()) { "LICENSE_TENANT_REQUIRED" }
    require(maxHospitals > 0) { "LICENSE_MAX_HOSPITALS_INVALID" }
    licenseRepository.save(
      PlatformLicense(tenantName = tenantName, maxHospitals = maxHospitals, expiresAt = expiresAt).also {
        it.createdBy = actorId
      },
    )
    return license()
  }

  private fun endpointOf(model: ModelConfig): String = model.baseUrl?.trim()?.removeSuffix("/") ?: "https://api.openai.com/v1"

  private fun isExternal(endpoint: String): Boolean {
    val host =
      runCatching { URI(endpoint).host?.lowercase() }.getOrNull()
        ?: return true
    return !(
      host == "localhost" ||
        host == "127.0.0.1" ||
        host == "::1" ||
        host.endsWith(".local") ||
        host.endsWith(".internal") ||
        host.startsWith("10.") ||
        host.startsWith("192.168.") ||
        Regex("^172\\.(1[6-9]|2[0-9]|3[01])\\.").containsMatchIn(host)
    )
  }
}
