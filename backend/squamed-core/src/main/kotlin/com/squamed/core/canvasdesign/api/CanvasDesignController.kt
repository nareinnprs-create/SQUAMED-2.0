package com.squamed.core.canvasdesign.api

import com.squamed.core.canvasdesign.service.CanvasDesignService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/designer-canvas")
class CanvasDesignController(
  private val service: CanvasDesignService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  // --- Projects ------------------------------------------------------------
  @GetMapping("/projects")
  @RequiresPermission("canvasdesign:read:canvas")
  @Transactional(readOnly = true)
  fun projects(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "artifactType", required = false) artifactType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CanvasDesignProjectDto>> = ApiResponse.ok(service.projects(hospitalId(principal), status, artifactType))

  @PostMapping("/projects")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("canvasdesign:write:canvas")
  @Transactional
  fun createProject(
    @RequestBody req: CanvasDesignProjectRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CanvasDesignProjectDto> = ApiResponse.ok(service.createProject(hospitalId(principal), req))

  @PatchMapping("/projects/{id}/status")
  @RequiresPermission("canvasdesign:write:canvas")
  @Transactional
  fun updateProjectStatus(
    @PathVariable id: UUID,
    @RequestBody req: CanvasDesignProjectStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CanvasDesignProjectDto> = ApiResponse.ok(service.updateProjectStatus(id, hospitalId(principal), req))

  // --- Nodes ---------------------------------------------------------------
  @GetMapping("/nodes")
  @RequiresPermission("canvasdesign:read:canvas")
  @Transactional(readOnly = true)
  fun nodes(
    @RequestParam(name = "projectId", required = false) projectId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "nodeType", required = false) nodeType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CanvasDesignNodeDto>> = ApiResponse.ok(service.nodes(hospitalId(principal), projectId, status, nodeType))

  @PostMapping("/nodes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("canvasdesign:write:canvas")
  @Transactional
  fun createNode(
    @RequestBody req: CanvasDesignNodeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CanvasDesignNodeDto> = ApiResponse.ok(service.createNode(hospitalId(principal), req))

  @PatchMapping("/nodes/{id}/status")
  @RequiresPermission("canvasdesign:write:canvas")
  @Transactional
  fun updateNodeStatus(
    @PathVariable id: UUID,
    @RequestBody req: CanvasDesignNodeStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CanvasDesignNodeDto> = ApiResponse.ok(service.updateNodeStatus(id, hospitalId(principal), req))

  // --- Edges ---------------------------------------------------------------
  @GetMapping("/edges")
  @RequiresPermission("canvasdesign:read:canvas")
  @Transactional(readOnly = true)
  fun edges(
    @RequestParam(name = "projectId", required = false) projectId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CanvasDesignEdgeDto>> = ApiResponse.ok(service.edges(hospitalId(principal), projectId, status))

  @PostMapping("/edges")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("canvasdesign:write:canvas")
  @Transactional
  fun createEdge(
    @RequestBody req: CanvasDesignEdgeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CanvasDesignEdgeDto> = ApiResponse.ok(service.createEdge(hospitalId(principal), req))

  @PatchMapping("/edges/{id}/status")
  @RequiresPermission("canvasdesign:write:canvas")
  @Transactional
  fun updateEdgeStatus(
    @PathVariable id: UUID,
    @RequestBody req: CanvasDesignEdgeStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CanvasDesignEdgeDto> = ApiResponse.ok(service.updateEdgeStatus(id, hospitalId(principal), req))

  // --- Validations ---------------------------------------------------------
  @GetMapping("/validations")
  @RequiresPermission("canvasdesign:read:canvas")
  @Transactional(readOnly = true)
  fun validations(
    @RequestParam(name = "projectId", required = false) projectId: UUID?,
    @RequestParam(name = "result", required = false) result: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CanvasDesignValidationDto>> = ApiResponse.ok(service.validations(hospitalId(principal), projectId, result, status))

  @PostMapping("/validations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("canvasdesign:write:canvas")
  @Transactional
  fun createValidation(
    @RequestBody req: CanvasDesignValidationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CanvasDesignValidationDto> = ApiResponse.ok(service.createValidation(hospitalId(principal), req))

  // --- Snapshots -----------------------------------------------------------
  @GetMapping("/snapshots")
  @RequiresPermission("canvasdesign:read:canvas")
  @Transactional(readOnly = true)
  fun snapshots(
    @RequestParam(name = "projectId", required = false) projectId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CanvasDesignSnapshotDto>> = ApiResponse.ok(service.snapshots(hospitalId(principal), projectId, status))

  @PostMapping("/snapshots")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("canvasdesign:write:canvas")
  @Transactional
  fun createSnapshot(
    @RequestBody req: CanvasDesignSnapshotRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CanvasDesignSnapshotDto> = ApiResponse.ok(service.createSnapshot(hospitalId(principal), req, principal.userId))

  // --- Publishes -----------------------------------------------------------
  @GetMapping("/publishes")
  @RequiresPermission("canvasdesign:read:canvas")
  @Transactional(readOnly = true)
  fun publishes(
    @RequestParam(name = "projectId", required = false) projectId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CanvasDesignPublishDto>> = ApiResponse.ok(service.publishes(hospitalId(principal), projectId, status))

  @PostMapping("/publishes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("canvasdesign:publish:canvas")
  @Transactional
  fun createPublish(
    @RequestBody req: CanvasDesignPublishRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CanvasDesignPublishDto> = ApiResponse.ok(service.createPublish(hospitalId(principal), req, principal.userId))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("canvasdesign:read:canvas")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(hospitalId(principal)))
}
