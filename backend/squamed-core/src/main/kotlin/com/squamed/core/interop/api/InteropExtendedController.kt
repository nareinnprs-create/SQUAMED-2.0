package com.squamed.core.interop.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.interop.service.HieExchangeCreateDto
import com.squamed.core.interop.service.HieExchangeService
import com.squamed.core.interop.service.HieExchangeView
import com.squamed.core.interop.service.InteropReliabilityService
import com.squamed.core.interop.service.TerminologyConceptView
import com.squamed.core.interop.service.TerminologyService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

data class OutboxReplayDto(
  val eventId: UUID? = null,
)

@RestController
@RequestMapping("/api/v1/interop")
class InteropExtendedController(
  private val terminologyService: TerminologyService,
  private val hieExchangeService: HieExchangeService,
  private val reliabilityService: InteropReliabilityService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/terminology/systems")
  @RequiresPermission("integration:read:terminology")
  fun terminologySystems(): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(terminologyService.systems())

  @GetMapping("/terminology/search")
  @RequiresPermission("integration:read:terminology")
  fun terminologySearch(
    @RequestParam(name = "q", required = false) q: String?,
    @RequestParam(name = "system", required = false) system: String?,
    @RequestParam(name = "limit", defaultValue = "25") limit: Int,
  ): ApiResponse<List<TerminologyConceptView>> = ApiResponse.ok(terminologyService.search(q, system, limit))

  @GetMapping("/terminology/lookup")
  @RequiresPermission("integration:read:terminology")
  fun terminologyLookup(
    @RequestParam(name = "system") system: String,
    @RequestParam(name = "code") code: String,
  ): ApiResponse<TerminologyConceptView> = ApiResponse.ok(terminologyService.lookup(system, code))

  @GetMapping("/hie/exchanges")
  @RequiresPermission("integration:read:hie")
  fun hieExchanges(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HieExchangeView>> = ApiResponse.ok(hieExchangeService.list(tenantResolver.pinOrDefault(principal, null), patientId))

  @PostMapping("/hie/exchanges")
  @RequiresPermission("integration:manage:hie")
  fun createHieExchange(
    @RequestBody dto: HieExchangeCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HieExchangeView> = ApiResponse.ok(hieExchangeService.create(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/hie/exchanges/{id}/dispatch")
  @RequiresPermission("integration:manage:hie")
  fun dispatchHieExchange(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HieExchangeView> = ApiResponse.ok(hieExchangeService.dispatch(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/hie/exchanges/{id}/ack")
  @RequiresPermission("integration:manage:hie")
  fun acknowledgeHieExchange(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HieExchangeView> = ApiResponse.ok(hieExchangeService.acknowledge(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/reliability/outbox")
  @RequiresPermission("integration:read:reliability")
  fun outbox(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "limit", defaultValue = "50") limit: Int,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(reliabilityService.outbox(status, limit))

  @PostMapping("/reliability/outbox/replay")
  @RequiresPermission("integration:manage:reliability")
  fun replayOutbox(
    @RequestBody(required = false) dto: OutboxReplayDto?,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(reliabilityService.replayOutbox(dto?.eventId))

  @GetMapping("/reliability/dlq")
  @RequiresPermission("integration:read:reliability")
  fun dlq(
    @RequestParam(name = "integration", required = false) integration: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "limit", defaultValue = "50") limit: Int,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(reliabilityService.dlq(integration, status, limit))

  @PostMapping("/reliability/dlq/{id}/replay")
  @RequiresPermission("integration:manage:reliability")
  fun replayDlq(
    @PathVariable id: UUID,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(reliabilityService.replayDlq(id))
}

/** FHIR R4 CapabilityStatement + SMART on FHIR discovery metadata. */
@RestController
@RequestMapping("/api/v1/fhir")
class FhirMetadataController {
  @GetMapping("/metadata")
  @RequiresPermission("integration:read:terminology")
  fun metadata(): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      mapOf(
        "resourceType" to "CapabilityStatement",
        "status" to "active",
        "date" to "2026-01-01",
        "kind" to "instance",
        "fhirVersion" to "4.0.1",
        "format" to listOf("json"),
        "publisher" to "SQUAMED",
        "software" to mapOf("name" to "SQUAMED Core", "version" to "2.0"),
        "implementation" to mapOf("description" to "SQUAMED FHIR R4 facade"),
        "rest" to
          listOf(
            mapOf(
              "mode" to "server",
              "security" to
                mapOf(
                  "service" to
                    listOf(
                      mapOf("coding" to listOf(mapOf("system" to "http://terminology.hl7.org/CodeSystem/restful-security-service", "code" to "SMART-on-FHIR"))),
                    ),
                  "description" to "OAuth 2.0 bearer tokens with SMART on FHIR scopes",
                ),
              "resource" to
                listOf(
                  resource("Patient", "patient:read:patient"),
                  resource("Practitioner", "identity:read:user"),
                  resource("Organization", "hospital-config:read:hospital"),
                  resource("Encounter", "encounter:read:encounter"),
                  resource("Condition", "clinical:read:encounter"),
                  resource("Observation", "clinical:read:vital"),
                  resource("MedicationRequest", "pharmacy:read:stock"),
                  resource("ServiceRequest", "orders:read:order"),
                  resource("AllergyIntolerance", "patient:read:patient"),
                  resource("DiagnosticReport", "laboratory:read:lab"),
                ),
            ),
          ),
      ),
    )

  @GetMapping(value = ["/.well-known/smart-configuration", "/smart-configuration"])
  @RequiresPermission("integration:read:terminology")
  fun smartConfiguration(): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      mapOf(
        "issuer" to "squamed",
        "authorization_endpoint" to "/api/v1/oauth/authorize",
        "token_endpoint" to "/api/v1/oauth/token",
        "capabilities" to
          listOf(
            "launch-ehr",
            "launch-standalone",
            "client-public",
            "client-confidential-symmetric",
            "context-ehr-patient",
            "context-ehr-encounter",
            "permission-v2",
            "smart-custom-fields",
          ),
        "scopes_supported" to
          listOf(
            "openid",
            "profile",
            "launch",
            "launch/patient",
            "patient/*.read",
            "user/*.read",
            "offline_access",
          ),
        "response_types_supported" to listOf("code"),
        "grant_types_supported" to listOf("authorization_code", "refresh_token", "client_credentials"),
        "code_challenge_methods_supported" to listOf("S256"),
      ),
    )

  private fun resource(
    type: String,
    permission: String,
  ): Map<String, Any?> =
    mapOf(
      "type" to type,
      "interaction" to listOf(mapOf("code" to "read"), mapOf("code" to "search-type")),
      "searchParam" to listOf(mapOf("name" to "_count", "type" to "number")),
      "extension" to listOf(mapOf("url" to "urn:squamed:required-permission", "valueString" to permission)),
    )
}
