package com.squamed.core.scribe.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.scribe.service.ScribeSegment
import com.squamed.core.scribe.service.ScribeService
import com.squamed.core.scribe.service.SegmentJsonCodec
import org.springframework.http.MediaType
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.util.UUID

data class ScribeCreateRequest(
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val patientName: String? = null,
  val chiefComplaint: String? = null,
  val consentId: UUID? = null,
  val language: String? = null,
  val template: String? = null,
)

data class ScribeTemplateRequest(
  val template: String,
)

data class ScribeStopRecordingRequest(
  val transcriptText: String? = null,
  val durationSeconds: Int? = null,
)

data class ScribeTranscriptRequest(
  val text: String,
  val segments: List<ScribeSegmentDto>? = null,
)

data class ScribeSegmentDto(
  val speaker: String,
  val text: String,
)

data class ScribeDraftRequest(
  val draft: String,
)

@RestController
@RequestMapping("/api/v1/scribe")
@com.squamed.core.entitlement.api.RequiresFeature("scribe")
class ScribeController(
  private val scribeService: ScribeService,
  private val segmentCodec: SegmentJsonCodec,
  private val tenantResolver: TenantResolver,
  private val sttProvider: com.squamed.core.scribe.service.SpeechToTextProvider,
) {
  @GetMapping("/sessions")
  @RequiresPermission("ai:read:agent")
  fun list(
    // 00.04 tenant sweep: dictation transcripts are pinned to the caller's hospital (null = admin).
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(scribeService.list(principal.hospitalId).map { it.toView(segmentCodec) })

  @GetMapping("/sessions/{id}")
  @RequiresPermission("ai:read:agent")
  fun detail(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(scribeService.find(id, principal.hospitalId).toView(segmentCodec))

  @PostMapping("/sessions")
  @RequiresPermission("ai:manage:agent")
  fun create(
    @RequestBody req: ScribeCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> {
    val session =
      scribeService.create(
        req.patientId,
        req.encounterId,
        req.patientName,
        req.chiefComplaint,
        tenantResolver.pinOrDefault(principal, null),
        req.consentId,
        req.language ?: "en",
        req.template ?: "SOAP",
      )
    return ApiResponse.ok(session.toView(segmentCodec))
  }

  @PostMapping("/sessions/{id}/template")
  @RequiresPermission("ai:manage:agent")
  fun setTemplate(
    @PathVariable id: UUID,
    @RequestBody req: ScribeTemplateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(scribeService.setTemplate(id, principal.hospitalId, req.template).toView(segmentCodec))

  @PostMapping("/sessions/{id}/enhance")
  @RequiresPermission("ai:manage:agent")
  fun enhance(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(scribeService.enhance(id, principal.hospitalId, principal.userId).toView(segmentCodec))

  @PostMapping("/sessions/{id}/start-recording")
  @RequiresPermission("ai:manage:agent")
  fun startRecording(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(scribeService.startRecording(id, principal.hospitalId).toView(segmentCodec))

  @PostMapping("/sessions/{id}/stop-recording")
  @RequiresPermission("ai:manage:agent")
  fun stopRecording(
    @PathVariable id: UUID,
    @RequestBody req: ScribeStopRecordingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(scribeService.stopRecording(id, principal.hospitalId, req.transcriptText, req.durationSeconds).toView(segmentCodec))

  @PostMapping("/sessions/{id}/audio", consumes = ["multipart/form-data"])
  @RequiresPermission("ai:manage:agent")
  fun transcribeAudio(
    @PathVariable id: UUID,
    @RequestParam("file") file: MultipartFile,
    @RequestParam("contentType", required = false) contentType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      scribeService.processAudio(id, principal.hospitalId, file.bytes, contentType ?: file.contentType).toView(segmentCodec),
    )

  @PostMapping("/sessions/{id}/transcript")
  @RequiresPermission("ai:manage:agent")
  fun setTranscript(
    @PathVariable id: UUID,
    @RequestBody req: ScribeTranscriptRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> {
    val segments = req.segments?.map { ScribeSegment(it.speaker, it.text) }
    return ApiResponse.ok(scribeService.setTranscript(id, principal.hospitalId, req.text, segments).toView(segmentCodec))
  }

  @PostMapping("/sessions/{id}/generate")
  @RequiresPermission("ai:manage:agent")
  fun generate(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(scribeService.generateDraft(id, principal.hospitalId).toView(segmentCodec))

  @PostMapping("/sessions/{id}/draft")
  @RequiresPermission("ai:manage:agent")
  fun updateDraft(
    @AuthenticationPrincipal principal: SquamedPrincipal,
    @PathVariable id: UUID,
    @RequestBody req: ScribeDraftRequest,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(scribeService.updateDraft(id, principal.hospitalId, req.draft, principal.userId).toView(segmentCodec))

  @PostMapping("/sessions/{id}/sign")
  @RequiresPermission("ai:manage:agent")
  fun sign(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(scribeService.sign(id, principal.hospitalId, principal.userId).toView(segmentCodec))

  @DeleteMapping("/sessions/{id}")
  @RequiresPermission("ai:manage:agent")
  fun delete(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> {
    scribeService.delete(id, principal.hospitalId)
    return ApiResponse.ok(mapOf("deleted" to true))
  }

  @GetMapping("/sessions/{id}/corrections")
  @RequiresPermission("ai:read:agent")
  fun corrections(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> =
    ApiResponse.ok(
      scribeService.corrections(id, principal.hospitalId).map {
        mapOf(
          "id" to it.id,
          "charsChanged" to it.charsChanged,
          "originalDraft" to it.originalDraft,
          "editedDraft" to it.editedDraft,
          "createdAt" to it.createdAt,
        )
      },
    )

  @GetMapping("/pipeline")
  @RequiresPermission("ai:read:agent")
  fun pipeline(): ApiResponse<Map<String, Any?>> = ApiResponse.ok(scribeService.pipeline())

  // Local-language voice/STT provider abstraction: active provider and supported Indian locales.
  @GetMapping("/stt/config")
  @RequiresPermission("ai:read:agent")
  fun sttConfig(): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      mapOf(
        "providerId" to sttProvider.providerId(),
        "supportedLanguages" to sttProvider.supportedLanguages(),
        "fallback" to "echo/sandbox",
      ),
    )
}

private fun com.squamed.core.scribe.domain.ScribeSession.toView(codec: SegmentJsonCodec): Map<String, Any?> =
  mapOf(
    "id" to id,
    "patientId" to patientId,
    "encounterId" to encounterId,
    "patientName" to patientName,
    "chiefComplaint" to chiefComplaint,
    "source" to source,
    "status" to status,
    "stage" to stage,
    "transcript" to transcript,
    "segments" to codec.decode(segmentsJson),
    "speakerMap" to codec.decodeMaps(speakerMapJson),
    "draft" to draft,
    "durationSeconds" to durationSeconds,
    "signedAt" to signedAt,
    "consentId" to consentId,
    "recording" to (recordingStartedAt != null && signedAt == null),
    "language" to language,
    "template" to template,
    "extractedData" to extractedData,
    "createdAt" to createdAt,
  )
