package com.squamed.core.notification.service

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/** Scheduled retry for FAILED outbound notifications (exponential backoff, capped at maxAttempts). */
@Component
class NotificationRetryJob(
  private val dispatchService: NotificationDispatchService,
) {
  private val logger = LoggerFactory.getLogger(javaClass)

  @Scheduled(fixedDelayString = "\${squamed.notifications.retry-ms:60000}")
  fun retryFailed() {
    val attempted = dispatchService.retryDue()
    if (attempted > 0) logger.info("Retried {} failed notification request(s)", attempted)
  }
}
