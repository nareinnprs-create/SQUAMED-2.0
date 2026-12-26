package com.squamed.core.deeplinks.service

import com.squamed.core.deeplinks.api.DeepLinksRouteDto
import com.squamed.core.deeplinks.api.DeepLinksRouteRequest
import com.squamed.core.deeplinks.api.DeepLinksShortcutDto
import com.squamed.core.deeplinks.api.DeepLinksShortcutRequest
import com.squamed.core.deeplinks.api.DeepLinksSpecialtyViewDto
import com.squamed.core.deeplinks.api.DeepLinksSpecialtyViewRequest
import com.squamed.core.deeplinks.api.DeepLinksStatusRequest
import com.squamed.core.deeplinks.domain.DeepLinksDepartmentShortcut
import com.squamed.core.deeplinks.domain.DeepLinksRoute
import com.squamed.core.deeplinks.domain.DeepLinksSpecialtyPageView
import com.squamed.core.deeplinks.repository.DeepLinksDepartmentShortcutRepository
import com.squamed.core.deeplinks.repository.DeepLinksRouteRepository
import com.squamed.core.deeplinks.repository.DeepLinksSpecialtyPageViewRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class DeepLinksService(
  private val routeRepository: DeepLinksRouteRepository,
  private val specialtyViewRepository: DeepLinksSpecialtyPageViewRepository,
  private val shortcutRepository: DeepLinksDepartmentShortcutRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ROUTE_GROUPS = setOf("SPECIALTY", "DEPARTMENT", "PATIENT")
    val ROUTE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val SHORTCUT_STATUSES = setOf("ACTIVE", "INACTIVE")
    val VIEW_STATUSES = setOf("VIEWED")
  }

  // --- Routes --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun routes(
    hospitalId: UUID,
    routeGroup: String?,
    status: String?,
  ): List<DeepLinksRouteDto> {
    val group = routeGroup?.trim()?.uppercase()?.ifEmpty { null }
    if (group != null) require(group in ROUTE_GROUPS) { "DEEPLINKS_ROUTE_GROUP_INVALID" }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ROUTE_STATUSES) { "DEEPLINKS_ROUTE_STATUS_INVALID" }
    return routeRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { group == null || it.routeGroup == group }
      .filter { st == null || it.status == st }
      .map { DeepLinksRouteDto.from(it) }
  }

  @Transactional
  fun createRoute(
    hospitalId: UUID,
    req: DeepLinksRouteRequest,
  ): DeepLinksRouteDto {
    val routePath = path(req.routePath, "DEEPLINKS_ROUTE_PATH_INVALID")
    val targetPath = path(req.targetPath, "DEEPLINKS_ROUTE_TARGET_INVALID")
    val group =
      req.routeGroup
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(group in ROUTE_GROUPS) { "DEEPLINKS_ROUTE_GROUP_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in ROUTE_STATUSES) { "DEEPLINKS_ROUTE_STATUS_INVALID" }
    val saved =
      routeRepository.save(
        DeepLinksRoute(
          hospitalId = hospitalId,
          routePath = routePath,
          targetPath = targetPath,
          routeGroup = group,
          status = status,
        ),
      )
    if (saved.status == "ACTIVE") publishRouteActivated(saved)
    return DeepLinksRouteDto.from(saved)
  }

  @Transactional
  fun updateRouteStatus(
    id: UUID,
    hospitalId: UUID,
    req: DeepLinksStatusRequest,
  ): DeepLinksRouteDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ROUTE_STATUSES) { "DEEPLINKS_ROUTE_STATUS_INVALID" }
    val route =
      routeRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DEEPLINKS_ROUTE_NOT_FOUND")
    val wasActive = route.status == "ACTIVE"
    route.status = status
    val saved = routeRepository.save(route)
    if (status == "ACTIVE" && !wasActive) publishRouteActivated(saved)
    return DeepLinksRouteDto.from(saved)
  }

  private fun publishRouteActivated(route: DeepLinksRoute) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "deeplinks.route_activated",
        occurredAt = Instant.now(),
        source = "deeplinks",
        entityType = "deep_link_route",
        entityId = route.id,
        hospitalId = route.hospitalId,
        payload =
          mapOf(
            "routeId" to route.id,
            "routePath" to route.routePath,
            "targetPath" to route.targetPath,
            "routeGroup" to route.routeGroup,
            "status" to route.status,
            "location" to "DEEP_LINKS",
          ),
      ),
    )
  }

  // --- Specialty page views ------------------------------------------------
  @Transactional(readOnly = true)
  fun specialtyViews(
    hospitalId: UUID,
    specialtyCode: String?,
    patientId: UUID?,
    status: String?,
  ): List<DeepLinksSpecialtyViewDto> {
    val code = specialtyCode?.trim()?.lowercase()?.ifEmpty { null }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in VIEW_STATUSES) { "DEEPLINKS_VIEW_STATUS_INVALID" }
    return specialtyViewRepository
      .findByHospitalIdOrderByViewedAtDesc(hospitalId)
      .filter { code == null || it.specialtyCode == code }
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DeepLinksSpecialtyViewDto.from(it) }
  }

  @Transactional
  fun createSpecialtyView(
    hospitalId: UUID,
    req: DeepLinksSpecialtyViewRequest,
  ): DeepLinksSpecialtyViewDto {
    val code =
      req.specialtyCode
        ?.trim()
        ?.lowercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "DEEPLINKS_SPECIALTY_CODE_INVALID" }
    req.patientId?.let { findPatient(hospitalId, it) }
    val saved =
      specialtyViewRepository.save(
        DeepLinksSpecialtyPageView(
          hospitalId = hospitalId,
          specialtyCode = code,
          patientId = req.patientId,
          viewedBy = req.viewedBy,
          viewedAt = Instant.now(),
          status = "VIEWED",
        ),
      )
    return DeepLinksSpecialtyViewDto.from(saved)
  }

  // --- Department shortcuts ------------------------------------------------
  @Transactional(readOnly = true)
  fun shortcuts(
    hospitalId: UUID,
    roleScope: String?,
    status: String?,
  ): List<DeepLinksShortcutDto> {
    val scope = roleScope?.trim()?.uppercase()?.ifEmpty { null }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SHORTCUT_STATUSES) { "DEEPLINKS_SHORTCUT_STATUS_INVALID" }
    return shortcutRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { scope == null || it.roleScope?.uppercase() == scope }
      .filter { st == null || it.status == st }
      .map { DeepLinksShortcutDto.from(it) }
  }

  @Transactional
  fun createShortcut(
    hospitalId: UUID,
    req: DeepLinksShortcutRequest,
  ): DeepLinksShortcutDto {
    val code =
      req.shortcutCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "DEEPLINKS_SHORTCUT_CODE_INVALID" }
    val label = req.label?.trim().orEmpty()
    require(label.isNotEmpty() && label.length <= 160) { "DEEPLINKS_SHORTCUT_LABEL_INVALID" }
    val targetPath = path(req.targetPath, "DEEPLINKS_SHORTCUT_TARGET_INVALID")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in SHORTCUT_STATUSES) { "DEEPLINKS_SHORTCUT_STATUS_INVALID" }
    val saved =
      shortcutRepository.save(
        DeepLinksDepartmentShortcut(
          hospitalId = hospitalId,
          shortcutCode = code,
          label = label,
          targetPath = targetPath,
          roleScope =
            req.roleScope
              ?.trim()
              ?.uppercase()
              ?.take(80)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "deeplinks.shortcut_created",
        occurredAt = Instant.now(),
        source = "deeplinks",
        entityType = "department_shortcut",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "shortcutId" to saved.id,
            "shortcutCode" to saved.shortcutCode,
            "label" to saved.label,
            "targetPath" to saved.targetPath,
            "roleScope" to saved.roleScope,
            "status" to saved.status,
            "location" to "DEEP_LINKS",
          ),
      ),
    )
    return DeepLinksShortcutDto.from(saved)
  }

  @Transactional
  fun updateShortcutStatus(
    id: UUID,
    hospitalId: UUID,
    req: DeepLinksStatusRequest,
  ): DeepLinksShortcutDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SHORTCUT_STATUSES) { "DEEPLINKS_SHORTCUT_STATUS_INVALID" }
    val shortcut =
      shortcutRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DEEPLINKS_SHORTCUT_NOT_FOUND")
    shortcut.status = status
    return DeepLinksShortcutDto.from(shortcutRepository.save(shortcut))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val routes = routeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val views = specialtyViewRepository.findByHospitalIdOrderByViewedAtDesc(hospitalId)
    val shortcuts = shortcutRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "totalRoutes" to routes.size,
      "activeRoutes" to routes.count { it.status == "ACTIVE" },
      "specialtyRoutes" to routes.count { it.routeGroup == "SPECIALTY" },
      "departmentRoutes" to routes.count { it.routeGroup == "DEPARTMENT" },
      "patientRoutes" to routes.count { it.routeGroup == "PATIENT" },
      "specialtyViews" to views.size,
      "totalShortcuts" to shortcuts.size,
      "activeShortcuts" to shortcuts.count { it.status == "ACTIVE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun path(
    raw: String?,
    code: String,
  ): String {
    val value = raw?.trim().orEmpty()
    require(value.startsWith("/") && value.length <= 300) { code }
    return value
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("DEEPLINKS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "DEEPLINKS_PATIENT_NOT_FOUND" }
    return patient
  }
}
