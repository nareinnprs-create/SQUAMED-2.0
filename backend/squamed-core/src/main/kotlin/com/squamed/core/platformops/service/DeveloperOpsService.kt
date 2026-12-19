package com.squamed.core.platformops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.platformops.api.ApiDocsMetadataView
import com.squamed.core.platformops.api.ApiVersionRequest
import com.squamed.core.platformops.api.ApiVersionView
import com.squamed.core.platformops.api.DevApiKeyRequest
import com.squamed.core.platformops.api.DevApiKeyView
import com.squamed.core.platformops.api.IssuedDevApiKeyView
import com.squamed.core.platformops.api.ListingVersionRequest
import com.squamed.core.platformops.api.ListingVersionStatusRequest
import com.squamed.core.platformops.api.ListingVersionView
import com.squamed.core.platformops.domain.OpsApiVersion
import com.squamed.core.platformops.domain.OpsDevApiKey
import com.squamed.core.platformops.domain.OpsListingVersion
import com.squamed.core.platformops.repository.OpsApiVersionRepository
import com.squamed.core.platformops.repository.OpsDevApiKeyRepository
import com.squamed.core.platformops.repository.OpsListingVersionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.UUID

@Service
class DeveloperOpsService(
  private val apiKeyRepository: OpsDevApiKeyRepository,
  private val apiVersionRepository: OpsApiVersionRepository,
  private val listingVersionRepository: OpsListingVersionRepository,
) {
  private val secureRandom = SecureRandom()

  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  @Transactional(readOnly = true)
  fun apiKeys(hospitalId: UUID?): List<DevApiKeyView> =
    apiKeyRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::keyView)

  @Transactional
  fun issueApiKey(
    req: DevApiKeyRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): IssuedDevApiKeyView {
    require(req.developerName.isNotBlank() && req.keyName.isNotBlank()) { "DEV_KEY_FIELDS_REQUIRED" }
    val environment = req.environment.uppercase()
    require(environment in setOf("SANDBOX", "PRODUCTION")) { "DEV_KEY_ENVIRONMENT_INVALID" }
    val scopes =
      req.scopes
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
    require(scopes.isNotEmpty()) { "DEV_KEY_SCOPES_REQUIRED" }
    val prefix = "sqm_" + (if (environment == "SANDBOX") "sbx" else "live") + "_" + randomHex(4)
    val secret = prefix + "_" + randomHex(24)
    val saved =
      apiKeyRepository.save(
        OpsDevApiKey(
          hospitalId = hospitalId,
          developerName = req.developerName.trim(),
          keyName = req.keyName.trim(),
          keyPrefix = prefix,
          secretHash = sha256(secret),
          scopes = scopes.joinToString(","),
          environment = environment,
          expiresAt = req.expiresAt,
        ).also { it.createdBy = actorId },
      )
    return IssuedDevApiKeyView(key = keyView(saved), secret = secret)
  }

  @Transactional
  fun revokeApiKey(
    id: UUID,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): DevApiKeyView {
    val row = apiKeyRepository.findById(id).orElseThrow { IllegalArgumentException("DEV_KEY_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    require(row.status == "ACTIVE") { "DEV_KEY_NOT_ACTIVE" }
    row.status = "REVOKED"
    row.revokedAt = Instant.now()
    row.updatedBy = actorId
    return keyView(apiKeyRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun apiVersions(hospitalId: UUID?): List<ApiVersionView> =
    apiVersionRepository.findAllByOrderByReleasedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::versionView)

  @Transactional
  fun upsertApiVersion(
    req: ApiVersionRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): ApiVersionView {
    require(req.version.isNotBlank()) { "API_VERSION_REQUIRED" }
    val status = req.status.uppercase()
    require(status in setOf("CURRENT", "DEPRECATED", "SUNSET")) { "API_VERSION_STATUS_INVALID" }
    if (status == "CURRENT") {
      apiVersionRepository.findAllByOrderByReleasedAtDesc().filter { it.hospitalId == hospitalId && it.status == "CURRENT" }.forEach {
        it.status = "DEPRECATED"
        it.updatedBy = actorId
        apiVersionRepository.save(it)
      }
    }
    val existing =
      apiVersionRepository.findAllByOrderByReleasedAtDesc().firstOrNull { it.hospitalId == hospitalId && it.apiVersion.equals(req.version.trim(), true) }
    val row = existing ?: OpsApiVersion(hospitalId = hospitalId, apiVersion = req.version.trim()).also { it.createdBy = actorId }
    row.apiVersion = req.version.trim()
    row.status = status
    row.releasedAt = req.releasedAt ?: row.releasedAt
    row.sunsetAt = req.sunsetAt
    row.notes = req.notes
    row.updatedBy = actorId
    return versionView(apiVersionRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun listingVersions(hospitalId: UUID?): List<ListingVersionView> =
    listingVersionRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::listingView)

  @Transactional
  fun createListingVersion(
    req: ListingVersionRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): ListingVersionView {
    require(req.listingCode.isNotBlank() && req.version.isNotBlank()) { "LISTING_VERSION_FIELDS_REQUIRED" }
    val exists =
      listingVersionRepository.findAllByOrderByCreatedAtDesc().any {
        it.listingCode.equals(req.listingCode.trim(), true) && it.listingVersion.equals(req.version.trim(), true)
      }
    require(!exists) { "LISTING_VERSION_EXISTS" }
    val saved =
      listingVersionRepository.save(
        OpsListingVersion(
          hospitalId = hospitalId,
          listingCode = req.listingCode.trim(),
          listingVersion = req.version.trim(),
          changelog = req.changelog,
          securityGatePassed = req.securityGatePassed,
          sandboxKeyPrefix = req.sandboxKeyPrefix,
        ).also { it.createdBy = actorId },
      )
    return listingView(saved)
  }

  @Transactional
  fun updateListingVersionStatus(
    id: UUID,
    req: ListingVersionStatusRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): ListingVersionView {
    val row = listingVersionRepository.findById(id).orElseThrow { IllegalArgumentException("LISTING_VERSION_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    val status = req.status.uppercase()
    require(status in setOf("DRAFT", "IN_REVIEW", "PUBLISHED", "DEPRECATED", "REVOKED")) { "LISTING_VERSION_STATUS_INVALID" }
    if (status == "PUBLISHED") {
      require(row.securityGatePassed) { "LISTING_SECURITY_GATE_REQUIRED" }
      row.releasedAt = Instant.now()
    }
    row.status = status
    row.updatedBy = actorId
    return listingView(listingVersionRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun apiDocsMetadata(): ApiDocsMetadataView {
    val versions = apiVersionRepository.findAllByOrderByReleasedAtDesc().map(::versionView)
    return ApiDocsMetadataView(
      service = "squamed-core",
      version = versions.firstOrNull { it.status == "CURRENT" }?.version ?: "v1",
      openapiUrl = "/v3/api-docs",
      swaggerUrl = "/swagger-ui.html",
      fhirBase = "/fhir/R4",
      currentVersion = versions.firstOrNull { it.status == "CURRENT" }?.version,
      supportedVersions = versions,
      rateLimitPolicy = "Scoped per API key and tenant: 600 requests/min (burst 60), 429 with Retry-After",
      authMethods = listOf("OAuth2 client credentials", "Scoped API key (Bearer)", "FHIR SMART on FHIR"),
      scopes =
        listOf(
          "patient:read:patient",
          "patient:write:patient",
          "encounter:read:encounter",
          "orders:read:order",
          "orders:write:order",
          "laboratory:read:lab",
          "radiology:read:worklist",
          "pharmacy:read:stock",
          "billing:read:invoice",
          "scheduling:read:appointment",
        ),
      documents =
        listOf(
          "OpenAPI 3.1 JSON at /v3/api-docs",
          "Swagger UI at /swagger-ui.html",
          "FHIR R4 CapabilityStatement at /fhir/R4/metadata",
          "Webhook signatures: HMAC-SHA256 over raw body with X-Squamed-Signature",
          "Versioning policy: additive changes within a major version; deprecations announced 90 days before sunset",
        ),
    )
  }

  private fun randomHex(bytes: Int): String {
    val buffer = ByteArray(bytes)
    secureRandom.nextBytes(buffer)
    return buffer.joinToString("") { "%02x".format(it) }
  }

  private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

  private fun keyView(entity: OpsDevApiKey) =
    DevApiKeyView(
      entity.id,
      entity.hospitalId,
      entity.developerName,
      entity.keyName,
      entity.keyPrefix,
      entity.scopes
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() },
      entity.environment,
      entity.status,
      entity.expiresAt,
      entity.lastUsedAt,
      entity.revokedAt,
      entity.createdAt,
    )

  private fun versionView(entity: OpsApiVersion) =
    ApiVersionView(
      entity.id,
      entity.hospitalId,
      entity.apiVersion,
      entity.status,
      entity.releasedAt,
      entity.sunsetAt,
      entity.notes,
    )

  private fun listingView(entity: OpsListingVersion) =
    ListingVersionView(
      entity.id,
      entity.hospitalId,
      entity.listingCode,
      entity.listingVersion,
      entity.status,
      entity.changelog,
      entity.releasedAt,
      entity.securityGatePassed,
      entity.sandboxKeyPrefix,
    )
}
