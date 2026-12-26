package com.squamed.core.realtimeops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.realtimeops.api.RealtimeOpsAlertDto
import com.squamed.core.realtimeops.api.RealtimeOpsAlertRequest
import com.squamed.core.realtimeops.api.RealtimeOpsAlertStatusRequest
import com.squamed.core.realtimeops.api.RealtimeOpsBoardDto
import com.squamed.core.realtimeops.api.RealtimeOpsBoardRequest
import com.squamed.core.realtimeops.api.RealtimeOpsBoardStatusRequest
import com.squamed.core.realtimeops.api.RealtimeOpsColumnDto
import com.squamed.core.realtimeops.api.RealtimeOpsColumnRequest
import com.squamed.core.realtimeops.api.RealtimeOpsColumnStatusRequest
import com.squamed.core.realtimeops.api.RealtimeOpsEscalationDto
import com.squamed.core.realtimeops.api.RealtimeOpsEscalationRequest
import com.squamed.core.realtimeops.api.RealtimeOpsEscalationStatusRequest
import com.squamed.core.realtimeops.api.RealtimeOpsEventDto
import com.squamed.core.realtimeops.api.RealtimeOpsEventRequest
import com.squamed.core.realtimeops.api.RealtimeOpsItemDto
import com.squamed.core.realtimeops.api.RealtimeOpsItemRequest
import com.squamed.core.realtimeops.api.RealtimeOpsItemStatusRequest
import com.squamed.core.realtimeops.api.RealtimeOpsPresenceDto
import com.squamed.core.realtimeops.api.RealtimeOpsPresenceRequest
import com.squamed.core.realtimeops.api.RealtimeOpsPresenceStatusRequest
import com.squamed.core.realtimeops.api.RealtimeOpsSubscriptionDto
import com.squamed.core.realtimeops.api.RealtimeOpsSubscriptionRequest
import com.squamed.core.realtimeops.api.RealtimeOpsSubscriptionStatusRequest
import com.squamed.core.realtimeops.domain.RealtimeOpsAlert
import com.squamed.core.realtimeops.domain.RealtimeOpsAlertEscalation
import com.squamed.core.realtimeops.domain.RealtimeOpsBoardColumn
import com.squamed.core.realtimeops.domain.RealtimeOpsBoardItem
import com.squamed.core.realtimeops.domain.RealtimeOpsEventLog
import com.squamed.core.realtimeops.domain.RealtimeOpsLiveBoard
import com.squamed.core.realtimeops.domain.RealtimeOpsPresenceSession
import com.squamed.core.realtimeops.domain.RealtimeOpsSubscription
import com.squamed.core.realtimeops.repository.RealtimeOpsAlertEscalationRepository
import com.squamed.core.realtimeops.repository.RealtimeOpsAlertRepository
import com.squamed.core.realtimeops.repository.RealtimeOpsBoardColumnRepository
import com.squamed.core.realtimeops.repository.RealtimeOpsBoardItemRepository
import com.squamed.core.realtimeops.repository.RealtimeOpsEventLogRepository
import com.squamed.core.realtimeops.repository.RealtimeOpsLiveBoardRepository
import com.squamed.core.realtimeops.repository.RealtimeOpsPresenceSessionRepository
import com.squamed.core.realtimeops.repository.RealtimeOpsSubscriptionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class RealtimeOpsService(
  private val boardRepository: RealtimeOpsLiveBoardRepository,
  private val columnRepository: RealtimeOpsBoardColumnRepository,
  private val itemRepository: RealtimeOpsBoardItemRepository,
  private val alertRepository: RealtimeOpsAlertRepository,
  private val escalationRepository: RealtimeOpsAlertEscalationRepository,
  private val presenceRepository: RealtimeOpsPresenceSessionRepository,
  private val subscriptionRepository: RealtimeOpsSubscriptionRepository,
  private val eventLogRepository: RealtimeOpsEventLogRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val BOARD_TYPES = setOf("BED", "ED", "OT", "QUEUE", "PHARMACY", "ICU")
    val BOARD_STATUSES = setOf("ACTIVE", "INACTIVE")
    val COLUMN_STATUSES = setOf("ACTIVE", "INACTIVE")
    val ITEM_STATUSES = setOf("ACTIVE", "ARCHIVED")
    val ITEM_PRIORITIES = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
    val ALERT_SEVERITIES = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
    val ALERT_STATUSES = setOf("OPEN", "ACKNOWLEDGED", "ESCALATED", "CLOSED")
    val ESCALATION_STATUSES = setOf("PENDING", "SENT", "ACKNOWLEDGED")
    val PRESENCE_STATUSES = setOf("ONLINE", "AWAY", "OFFLINE")
    val SUBSCRIPTION_STATUSES = setOf("ACTIVE", "PAUSED")
    val EVENT_STATUSES = setOf("PUBLISHED", "FAILED")
  }

  // --- Boards --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun boards(
    hospitalId: UUID,
    status: String?,
    boardType: String?,
  ): List<RealtimeOpsBoardDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BOARD_STATUSES) { "REALTIMEOPS_BOARD_STATUS_INVALID" }
    val type = boardType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in BOARD_TYPES) { "REALTIMEOPS_BOARD_TYPE_INVALID" }
    return boardRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.boardType == type }
      .map { RealtimeOpsBoardDto.from(it) }
  }

  @Transactional
  fun createBoard(
    hospitalId: UUID,
    req: RealtimeOpsBoardRequest,
  ): RealtimeOpsBoardDto {
    val code = req.boardCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "REALTIMEOPS_BOARD_CODE_INVALID" }
    val name = req.boardName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "REALTIMEOPS_BOARD_NAME_INVALID" }
    val type =
      req.boardType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in BOARD_TYPES) { "REALTIMEOPS_BOARD_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in BOARD_STATUSES) { "REALTIMEOPS_BOARD_STATUS_INVALID" }
    val saved =
      boardRepository.save(
        RealtimeOpsLiveBoard(
          hospitalId = hospitalId,
          boardCode = code,
          boardName = name,
          boardType = type,
          status = status,
        ),
      )
    return RealtimeOpsBoardDto.from(saved)
  }

  @Transactional
  fun updateBoardStatus(
    id: UUID,
    hospitalId: UUID,
    req: RealtimeOpsBoardStatusRequest,
  ): RealtimeOpsBoardDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BOARD_STATUSES) { "REALTIMEOPS_BOARD_STATUS_INVALID" }
    val board =
      boardRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REALTIMEOPS_BOARD_NOT_FOUND")
    board.status = status
    return RealtimeOpsBoardDto.from(boardRepository.save(board))
  }

  // --- Columns -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun columns(
    hospitalId: UUID,
    boardId: UUID?,
    status: String?,
  ): List<RealtimeOpsColumnDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in COLUMN_STATUSES) { "REALTIMEOPS_COLUMN_STATUS_INVALID" }
    return columnRepository
      .findByHospitalIdOrderByPositionAsc(hospitalId)
      .filter { boardId == null || it.boardId == boardId }
      .filter { st == null || it.status == st }
      .map { RealtimeOpsColumnDto.from(it) }
  }

  @Transactional
  fun createColumn(
    hospitalId: UUID,
    req: RealtimeOpsColumnRequest,
  ): RealtimeOpsColumnDto {
    req.boardId?.let { findBoard(hospitalId, it) }
    val key = req.columnKey?.trim().orEmpty()
    require(key.isNotEmpty() && key.length <= 80) { "REALTIMEOPS_COLUMN_KEY_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "REALTIMEOPS_COLUMN_TITLE_INVALID" }
    val position = req.position ?: 0
    require(position >= 0) { "REALTIMEOPS_COLUMN_POSITION_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in COLUMN_STATUSES) { "REALTIMEOPS_COLUMN_STATUS_INVALID" }
    val saved =
      columnRepository.save(
        RealtimeOpsBoardColumn(
          hospitalId = hospitalId,
          boardId = req.boardId,
          columnKey = key,
          title = title,
          position = position,
          status = status,
        ),
      )
    return RealtimeOpsColumnDto.from(saved)
  }

  @Transactional
  fun updateColumnStatus(
    id: UUID,
    hospitalId: UUID,
    req: RealtimeOpsColumnStatusRequest,
  ): RealtimeOpsColumnDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in COLUMN_STATUSES) { "REALTIMEOPS_COLUMN_STATUS_INVALID" }
    val column =
      columnRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REALTIMEOPS_COLUMN_NOT_FOUND")
    column.status = status
    return RealtimeOpsColumnDto.from(columnRepository.save(column))
  }

  // --- Items ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun items(
    hospitalId: UUID,
    boardId: UUID?,
    columnKey: String?,
    status: String?,
  ): List<RealtimeOpsItemDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ITEM_STATUSES) { "REALTIMEOPS_ITEM_STATUS_INVALID" }
    val key = columnKey?.trim()?.ifEmpty { null }
    return itemRepository
      .findByHospitalIdOrderByUpdatedAtDesc(hospitalId)
      .filter { boardId == null || it.boardId == boardId }
      .filter { key == null || it.columnKey == key }
      .filter { st == null || it.status == st }
      .map { RealtimeOpsItemDto.from(it) }
  }

  @Transactional
  fun createItem(
    hospitalId: UUID,
    req: RealtimeOpsItemRequest,
  ): RealtimeOpsItemDto {
    req.boardId?.let { findBoard(hospitalId, it) }
    val columnKey = req.columnKey?.trim().orEmpty()
    require(columnKey.isNotEmpty() && columnKey.length <= 80) { "REALTIMEOPS_ITEM_COLUMN_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "REALTIMEOPS_ITEM_TITLE_INVALID" }
    req.patientId?.let { findPatient(hospitalId, it) }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "MEDIUM"
    require(priority in ITEM_PRIORITIES) { "REALTIMEOPS_ITEM_PRIORITY_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in ITEM_STATUSES) { "REALTIMEOPS_ITEM_STATUS_INVALID" }
    val saved =
      itemRepository.save(
        RealtimeOpsBoardItem(
          hospitalId = hospitalId,
          boardId = req.boardId,
          columnKey = columnKey,
          patientId = req.patientId,
          referenceRef =
            req.referenceRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          title = title,
          subtitle =
            req.subtitle
              ?.trim()
              ?.take(300)
              ?.ifEmpty { null },
          priority = priority,
          status = status,
        ),
      )
    publishBoardUpdated(saved)
    return RealtimeOpsItemDto.from(saved)
  }

  @Transactional
  fun updateItemStatus(
    id: UUID,
    hospitalId: UUID,
    req: RealtimeOpsItemStatusRequest,
  ): RealtimeOpsItemDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ITEM_STATUSES) { "REALTIMEOPS_ITEM_STATUS_INVALID" }
    val item =
      itemRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REALTIMEOPS_ITEM_NOT_FOUND")
    item.status = status
    val saved = itemRepository.save(item)
    publishBoardUpdated(saved)
    return RealtimeOpsItemDto.from(saved)
  }

  private fun publishBoardUpdated(item: RealtimeOpsBoardItem) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "realtimeops.board_updated",
        occurredAt = Instant.now(),
        source = "realtimeops",
        entityType = "board_item",
        entityId = item.id,
        hospitalId = item.hospitalId,
        payload =
          mapOf(
            "itemId" to item.id,
            "boardId" to item.boardId,
            "columnKey" to item.columnKey,
            "status" to item.status,
            "priority" to item.priority,
            "location" to "REALTIME_OPS",
          ),
      ),
    )
  }

  // --- Alerts --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun alerts(
    hospitalId: UUID,
    status: String?,
    severity: String?,
  ): List<RealtimeOpsAlertDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ALERT_STATUSES) { "REALTIMEOPS_ALERT_STATUS_INVALID" }
    val sev = severity?.trim()?.uppercase()?.ifEmpty { null }
    if (sev != null) require(sev in ALERT_SEVERITIES) { "REALTIMEOPS_ALERT_SEVERITY_INVALID" }
    return alertRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { sev == null || it.severity == sev }
      .map { RealtimeOpsAlertDto.from(it) }
  }

  @Transactional
  fun createAlert(
    hospitalId: UUID,
    req: RealtimeOpsAlertRequest,
  ): RealtimeOpsAlertDto {
    val alertType = req.alertType?.trim().orEmpty()
    require(alertType.isNotEmpty() && alertType.length <= 80) { "REALTIMEOPS_ALERT_TYPE_INVALID" }
    val severity =
      req.severity
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(severity in ALERT_SEVERITIES) { "REALTIMEOPS_ALERT_SEVERITY_INVALID" }
    val saved =
      alertRepository.save(
        RealtimeOpsAlert(
          hospitalId = hospitalId,
          boardCode =
            req.boardCode
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          alertType = alertType,
          severity = severity,
          message = req.message?.trim()?.ifEmpty { null },
          status = "OPEN",
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "realtimeops.alert_opened",
        occurredAt = Instant.now(),
        source = "realtimeops",
        entityType = "realtime_alert",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "alertId" to saved.id,
            "boardCode" to saved.boardCode,
            "alertType" to saved.alertType,
            "severity" to saved.severity,
            "status" to saved.status,
            "location" to "REALTIME_OPS",
          ),
      ),
    )
    return RealtimeOpsAlertDto.from(saved)
  }

  @Transactional
  fun updateAlertStatus(
    id: UUID,
    hospitalId: UUID,
    req: RealtimeOpsAlertStatusRequest,
    actorId: UUID? = null,
  ): RealtimeOpsAlertDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ALERT_STATUSES) { "REALTIMEOPS_ALERT_STATUS_INVALID" }
    val alert =
      alertRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REALTIMEOPS_ALERT_NOT_FOUND")
    alert.status = status
    if (status == "ACKNOWLEDGED") {
      alert.acknowledgedBy = req.acknowledgedBy ?: actorId
      alert.acknowledgedAt = Instant.now()
    }
    return RealtimeOpsAlertDto.from(alertRepository.save(alert))
  }

  // --- Escalations ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun escalations(
    hospitalId: UUID,
    status: String?,
    alertId: UUID?,
  ): List<RealtimeOpsEscalationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ESCALATION_STATUSES) { "REALTIMEOPS_ESCALATION_STATUS_INVALID" }
    return escalationRepository
      .findByHospitalIdOrderByEscalatedAtDesc(hospitalId)
      .filter { alertId == null || it.alertId == alertId }
      .filter { st == null || it.status == st }
      .map { RealtimeOpsEscalationDto.from(it) }
  }

  @Transactional
  fun createEscalation(
    hospitalId: UUID,
    req: RealtimeOpsEscalationRequest,
  ): RealtimeOpsEscalationDto {
    req.alertId?.let { findAlert(hospitalId, it) }
    val level = req.level ?: 1
    require(level >= 1) { "REALTIMEOPS_ESCALATION_LEVEL_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in ESCALATION_STATUSES) { "REALTIMEOPS_ESCALATION_STATUS_INVALID" }
    val saved =
      escalationRepository.save(
        RealtimeOpsAlertEscalation(
          hospitalId = hospitalId,
          alertId = req.alertId,
          escalateToRole =
            req.escalateToRole
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          escalateToUser = req.escalateToUser,
          level = level,
          status = status,
          escalatedAt = Instant.now(),
        ),
      )
    if (saved.status == "SENT") publishAlertEscalated(saved)
    return RealtimeOpsEscalationDto.from(saved)
  }

  @Transactional
  fun updateEscalationStatus(
    id: UUID,
    hospitalId: UUID,
    req: RealtimeOpsEscalationStatusRequest,
  ): RealtimeOpsEscalationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ESCALATION_STATUSES) { "REALTIMEOPS_ESCALATION_STATUS_INVALID" }
    val escalation =
      escalationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REALTIMEOPS_ESCALATION_NOT_FOUND")
    val wasSent = escalation.status == "SENT"
    escalation.status = status
    escalation.escalatedAt = Instant.now()
    val saved = escalationRepository.save(escalation)
    if (status == "SENT" && !wasSent) publishAlertEscalated(saved)
    return RealtimeOpsEscalationDto.from(saved)
  }

  private fun publishAlertEscalated(escalation: RealtimeOpsAlertEscalation) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "realtimeops.alert_escalated",
        occurredAt = Instant.now(),
        source = "realtimeops",
        entityType = "alert_escalation",
        entityId = escalation.id,
        hospitalId = escalation.hospitalId,
        payload =
          mapOf(
            "escalationId" to escalation.id,
            "alertId" to escalation.alertId,
            "level" to escalation.level,
            "escalateToRole" to escalation.escalateToRole,
            "status" to escalation.status,
            "location" to "REALTIME_OPS",
          ),
      ),
    )
  }

  // --- Presence ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun presence(
    hospitalId: UUID,
    status: String?,
    moduleCode: String?,
  ): List<RealtimeOpsPresenceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PRESENCE_STATUSES) { "REALTIMEOPS_PRESENCE_STATUS_INVALID" }
    val module = moduleCode?.trim()?.ifEmpty { null }
    return presenceRepository
      .findByHospitalIdOrderByLastSeenAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { module == null || it.moduleCode == module }
      .map { RealtimeOpsPresenceDto.from(it) }
  }

  @Transactional
  fun createPresence(
    hospitalId: UUID,
    req: RealtimeOpsPresenceRequest,
  ): RealtimeOpsPresenceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ONLINE"
    require(status in PRESENCE_STATUSES) { "REALTIMEOPS_PRESENCE_STATUS_INVALID" }
    val saved =
      presenceRepository.save(
        RealtimeOpsPresenceSession(
          hospitalId = hospitalId,
          userId = req.userId,
          moduleCode =
            req.moduleCode
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          status = status,
          lastSeenAt = Instant.now(),
        ),
      )
    return RealtimeOpsPresenceDto.from(saved)
  }

  @Transactional
  fun updatePresenceStatus(
    id: UUID,
    hospitalId: UUID,
    req: RealtimeOpsPresenceStatusRequest,
  ): RealtimeOpsPresenceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PRESENCE_STATUSES) { "REALTIMEOPS_PRESENCE_STATUS_INVALID" }
    val session =
      presenceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REALTIMEOPS_PRESENCE_NOT_FOUND")
    session.status = status
    session.lastSeenAt = Instant.now()
    return RealtimeOpsPresenceDto.from(presenceRepository.save(session))
  }

  // --- Subscriptions -------------------------------------------------------
  @Transactional(readOnly = true)
  fun subscriptions(
    hospitalId: UUID,
    status: String?,
    topic: String?,
  ): List<RealtimeOpsSubscriptionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SUBSCRIPTION_STATUSES) { "REALTIMEOPS_SUBSCRIPTION_STATUS_INVALID" }
    val tp = topic?.trim()?.ifEmpty { null }
    return subscriptionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { tp == null || it.topic == tp }
      .map { RealtimeOpsSubscriptionDto.from(it) }
  }

  @Transactional
  fun createSubscription(
    hospitalId: UUID,
    req: RealtimeOpsSubscriptionRequest,
  ): RealtimeOpsSubscriptionDto {
    val topic = req.topic?.trim().orEmpty()
    require(topic.isNotEmpty() && topic.length <= 160) { "REALTIMEOPS_SUBSCRIPTION_TOPIC_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in SUBSCRIPTION_STATUSES) { "REALTIMEOPS_SUBSCRIPTION_STATUS_INVALID" }
    val saved =
      subscriptionRepository.save(
        RealtimeOpsSubscription(
          hospitalId = hospitalId,
          userId = req.userId,
          topic = topic,
          status = status,
        ),
      )
    return RealtimeOpsSubscriptionDto.from(saved)
  }

  @Transactional
  fun updateSubscriptionStatus(
    id: UUID,
    hospitalId: UUID,
    req: RealtimeOpsSubscriptionStatusRequest,
  ): RealtimeOpsSubscriptionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SUBSCRIPTION_STATUSES) { "REALTIMEOPS_SUBSCRIPTION_STATUS_INVALID" }
    val subscription =
      subscriptionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REALTIMEOPS_SUBSCRIPTION_NOT_FOUND")
    subscription.status = status
    return RealtimeOpsSubscriptionDto.from(subscriptionRepository.save(subscription))
  }

  // --- Events --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun events(
    hospitalId: UUID,
    status: String?,
    topic: String?,
  ): List<RealtimeOpsEventDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in EVENT_STATUSES) { "REALTIMEOPS_EVENT_STATUS_INVALID" }
    val tp = topic?.trim()?.ifEmpty { null }
    return eventLogRepository
      .findByHospitalIdOrderByPublishedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { tp == null || it.topic == tp }
      .map { RealtimeOpsEventDto.from(it) }
  }

  @Transactional
  fun createEvent(
    hospitalId: UUID,
    req: RealtimeOpsEventRequest,
  ): RealtimeOpsEventDto {
    val topic = req.topic?.trim().orEmpty()
    require(topic.isNotEmpty() && topic.length <= 160) { "REALTIMEOPS_EVENT_TOPIC_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PUBLISHED"
    require(status in EVENT_STATUSES) { "REALTIMEOPS_EVENT_STATUS_INVALID" }
    val saved =
      eventLogRepository.save(
        RealtimeOpsEventLog(
          hospitalId = hospitalId,
          topic = topic,
          payload = req.payload?.trim()?.ifEmpty { null },
          status = status,
          publishedAt = Instant.now(),
        ),
      )
    return RealtimeOpsEventDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val boards = boardRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val columns = columnRepository.findByHospitalIdOrderByPositionAsc(hospitalId)
    val items = itemRepository.findByHospitalIdOrderByUpdatedAtDesc(hospitalId)
    val alerts = alertRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val escalations = escalationRepository.findByHospitalIdOrderByEscalatedAtDesc(hospitalId)
    val presence = presenceRepository.findByHospitalIdOrderByLastSeenAtDesc(hospitalId)
    val subscriptions = subscriptionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val events = eventLogRepository.findByHospitalIdOrderByPublishedAtDesc(hospitalId)
    return mapOf(
      "activeBoards" to boards.count { it.status == "ACTIVE" },
      "activeColumns" to columns.count { it.status == "ACTIVE" },
      "activeItems" to items.count { it.status == "ACTIVE" },
      "openAlerts" to alerts.count { it.status == "OPEN" || it.status == "ESCALATED" },
      "pendingEscalations" to escalations.count { it.status == "PENDING" },
      "onlinePresence" to presence.count { it.status == "ONLINE" },
      "activeSubscriptions" to subscriptions.count { it.status == "ACTIVE" },
      "publishedEvents" to events.count { it.status == "PUBLISHED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findBoard(
    hospitalId: UUID,
    boardId: UUID,
  ): RealtimeOpsLiveBoard =
    boardRepository.findByIdAndHospitalId(boardId, hospitalId)
      ?: throw IllegalArgumentException("REALTIMEOPS_BOARD_NOT_FOUND")

  private fun findAlert(
    hospitalId: UUID,
    alertId: UUID,
  ): RealtimeOpsAlert =
    alertRepository.findByIdAndHospitalId(alertId, hospitalId)
      ?: throw IllegalArgumentException("REALTIMEOPS_ALERT_NOT_FOUND")

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("REALTIMEOPS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "REALTIMEOPS_PATIENT_NOT_FOUND" }
  }
}
