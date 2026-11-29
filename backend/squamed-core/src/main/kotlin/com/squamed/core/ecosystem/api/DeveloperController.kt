package com.squamed.core.ecosystem.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.ecosystem.service.AppAnalytics
import com.squamed.core.ecosystem.service.AppView
import com.squamed.core.ecosystem.service.CredentialView
import com.squamed.core.ecosystem.service.DeveloperService
import com.squamed.core.ecosystem.service.DeveloperView
import com.squamed.core.ecosystem.service.IssuedCredential
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.util.UUID

data class DeveloperCreateRequest(
  val name: String,
  val email: String,
  val organization: String? = null,
)

data class AppCreateRequest(
  val developerId: UUID,
  val hospitalId: UUID? = null,
  val name: String,
  val description: String? = null,
  val scopes: List<String>,
  val redirectUris: List<String>? = null,
)

data class CredentialCreateRequest(
  val expiresAt: Instant? = null,
)

data class WebhookRegisterRequest(
  val url: String,
  val eventTypes: List<String>,
)

data class OAuthClientRequest(
  val redirectUris: List<String> = emptyList(),
)

data class SandboxRequest(
  val developerName: String,
  val name: String? = null,
  val patients: Int = 3,
)

@RestController
@RequestMapping("/api/v1/developer")
class DeveloperController(
  private val developerService: DeveloperService,
  private val webhookService: com.squamed.core.ecosystem.service.WebhookService,
  private val sandboxService: com.squamed.core.ecosystem.service.SandboxProvisioningService,
  private val oauthService: com.squamed.core.ecosystem.service.OAuthService,
) {
  @GetMapping("/accounts")
  @RequiresPermission("developer:read:app")
  fun accounts(): ApiResponse<List<DeveloperView>> = ApiResponse.ok(developerService.developers())

  @PostMapping("/accounts")
  @RequiresPermission("developer:manage:app")
  fun registerAccount(
    @RequestBody req: DeveloperCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeveloperView> = ApiResponse.ok(developerService.registerDeveloper(req.name, req.email, req.organization, principal.userId))

  @GetMapping("/apps")
  @RequiresPermission("developer:read:app")
  fun apps(
    @RequestParam(name = "developerId", required = false) developerId: UUID?,
  ): ApiResponse<List<AppView>> = ApiResponse.ok(developerService.apps(developerId))

  @PostMapping("/apps")
  @RequiresPermission("developer:manage:app")
  fun registerApp(
    @RequestBody req: AppCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AppView> =
    ApiResponse.ok(
      developerService.registerApp(
        req.developerId,
        req.hospitalId,
        req.name,
        req.description,
        req.scopes,
        req.redirectUris,
        principal.userId,
      ),
    )

  @GetMapping("/apps/{appId}/credentials")
  @RequiresPermission("developer:read:app")
  fun credentials(
    @PathVariable appId: UUID,
  ): ApiResponse<List<CredentialView>> = ApiResponse.ok(developerService.credentials(appId))

  @PostMapping("/apps/{appId}/credentials")
  @RequiresPermission("developer:manage:app")
  fun issueCredential(
    @PathVariable appId: UUID,
    @RequestBody req: CredentialCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IssuedCredential> = ApiResponse.ok(developerService.issueCredential(appId, req.expiresAt, principal.userId))

  @PostMapping("/credentials/{credentialId}/revoke")
  @RequiresPermission("developer:manage:app")
  fun revokeCredential(
    @PathVariable credentialId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CredentialView> = ApiResponse.ok(developerService.revokeCredential(credentialId, principal.userId))

  @GetMapping("/apps/{appId}/analytics")
  @RequiresPermission("developer:read:app")
  fun analytics(
    @PathVariable appId: UUID,
  ): ApiResponse<AppAnalytics> = ApiResponse.ok(developerService.analytics(appId))

  // 08.01 second slice: webhooks and a self-service sandbox.
  @GetMapping("/apps/{appId}/webhooks")
  @RequiresPermission("developer:read:app")
  fun webhooks(
    @PathVariable appId: UUID,
  ): ApiResponse<List<com.squamed.core.ecosystem.service.WebhookView>> = ApiResponse.ok(webhookService.endpoints(appId))

  @PostMapping("/apps/{appId}/webhooks")
  @RequiresPermission("developer:manage:app")
  fun registerWebhook(
    @PathVariable appId: UUID,
    @RequestBody req: com.squamed.core.ecosystem.api.WebhookRegisterRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.ecosystem.service.WebhookRegistration> =
    ApiResponse.ok(webhookService.register(appId, req.url, req.eventTypes, principal.userId))

  @GetMapping("/webhooks/{endpointId}/deliveries")
  @RequiresPermission("developer:read:app")
  fun deliveries(
    @PathVariable endpointId: UUID,
  ): ApiResponse<List<com.squamed.core.ecosystem.service.DeliveryView>> = ApiResponse.ok(webhookService.deliveries(endpointId))

  @PostMapping("/sandbox")
  @RequiresPermission("developer:manage:app")
  fun provisionSandbox(
    @RequestBody req: SandboxRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.ecosystem.service.SandboxView> =
    ApiResponse.ok(sandboxService.provision(req.developerName, req.name, req.patients, principal.userId))

  // 08.01: OAuth clients for a backend that mints short-lived tokens instead of holding a key.
  @GetMapping("/apps/{appId}/oauth-clients")
  @RequiresPermission("developer:read:app")
  fun oauthClients(
    @PathVariable appId: UUID,
  ): ApiResponse<List<com.squamed.core.ecosystem.service.OAuthClientView>> = ApiResponse.ok(oauthService.clients(appId))

  @PostMapping("/apps/{appId}/oauth-clients")
  @RequiresPermission("developer:manage:app")
  fun registerOAuthClient(
    @PathVariable appId: UUID,
    @RequestBody req: OAuthClientRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.ecosystem.service.OAuthClientRegistration> = ApiResponse.ok(oauthService.register(appId, req.redirectUris, principal.userId))
}
