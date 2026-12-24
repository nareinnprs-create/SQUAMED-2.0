package com.squamed.core.configstudio.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.configstudio.service.ConfigStudioService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/config-studio")
class ConfigStudioController(
  private val configStudioService: ConfigStudioService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/templates")
  @RequiresPermission("config:read:studio")
  @Transactional(readOnly = true)
  fun listTemplates(
    @RequestParam(name = "category", required = false) category: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "key", required = false) key: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigTemplateDto>> =
    ApiResponse.ok(
      configStudioService.list(
        hospitalId = tenantResolver.pinOrDefault(principal, null),
        category = category,
        status = status,
        key = key,
      ),
    )

  @GetMapping("/templates/{id}")
  @RequiresPermission("config:read:studio")
  @Transactional(readOnly = true)
  fun getTemplate(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigTemplateDto> = ApiResponse.ok(configStudioService.get(id, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/templates/{key}/history")
  @RequiresPermission("config:read:studio")
  @Transactional(readOnly = true)
  fun templateHistory(
    @PathVariable key: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConfigTemplateDto>> = ApiResponse.ok(configStudioService.history(key, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/templates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("config:write:studio")
  @Transactional
  fun createTemplate(
    @RequestBody req: CreateConfigTemplateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigTemplateDto> = ApiResponse.ok(configStudioService.create(req, tenantResolver.pinOrDefault(principal, null)))

  @PutMapping("/templates/{id}")
  @RequiresPermission("config:write:studio")
  @Transactional
  fun updateTemplate(
    @PathVariable id: UUID,
    @RequestBody req: UpdateConfigTemplateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigTemplateDto> = ApiResponse.ok(configStudioService.update(id, req, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/templates/{id}/publish")
  @RequiresPermission("config:publish:studio")
  @Transactional
  fun publishTemplate(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigTemplateDto> =
    ApiResponse.ok(
      configStudioService.publish(
        id = id,
        hospitalId = tenantResolver.pinOrDefault(principal, null),
        actorId = principal.userId,
      ),
    )

  @PostMapping("/templates/{id}/clone")
  @RequiresPermission("config:write:studio")
  @Transactional
  fun cloneTemplate(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConfigTemplateDto> = ApiResponse.ok(configStudioService.clone(id, tenantResolver.pinOrDefault(principal, null)))

  @DeleteMapping("/templates/{id}")
  @RequiresPermission("config:write:studio")
  @Transactional
  fun deleteTemplate(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Unit> {
    configStudioService.delete(id, tenantResolver.pinOrDefault(principal, null))
    return ApiResponse.ok(null)
  }
}
