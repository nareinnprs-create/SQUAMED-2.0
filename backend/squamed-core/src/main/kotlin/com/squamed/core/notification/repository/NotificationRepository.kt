package com.squamed.core.notification.repository

import com.squamed.core.notification.domain.Notification
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface NotificationRepository : JpaRepository<Notification, UUID> {
  fun findByRecipientIdOrderByCreatedAtDesc(recipientId: UUID): List<Notification>

  fun findByRecipientIdAndReadAtIsNull(recipientId: UUID): List<Notification>

  // 00.02 follow-up: the bell reads the newest 100, not the recipient's entire history (16k rows and a
  // 3 s response on this data set). The full history stays reachable through the same table.
  fun findTop100ByRecipientIdOrderByCreatedAtDesc(recipientId: UUID): List<Notification>

  fun findTop100ByRecipientIdAndReadAtIsNullOrderByCreatedAtDesc(recipientId: UUID): List<Notification>
}
