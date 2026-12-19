package com.squamed.core.dataplatform.service

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

private val logger = KotlinLogging.logger {}

/** G4: periodic warehouse sync + archival job. Disable with squamed.dataplatform.jobs-enabled=false. */
@Component
class DataPlatformJobScheduler(
  private val dataPlatformService: DataPlatformService,
  @Value("\${squamed.dataplatform.jobs-enabled:true}") private val enabled: Boolean,
) {
  @Scheduled(
    fixedDelayString = "\${squamed.dataplatform.jobs-interval-ms:300000}",
    initialDelayString = "\${squamed.dataplatform.jobs-initial-delay-ms:120000}",
  )
  fun run() {
    if (!enabled) return
    try {
      val summary = dataPlatformService.runScheduledJobs(null)
      if (summary.syncFailures > 0 || summary.archivalFailures > 0) {
        logger.warn { "Data platform job finished with failures: sync=${summary.syncFailures}, archival=${summary.archivalFailures}" }
      }
    } catch (e: Exception) {
      logger.error(e) { "Data platform scheduled job failed" }
    }
  }
}
