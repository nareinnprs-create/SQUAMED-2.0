package com.squamed.core.notification.repository

import com.squamed.core.notification.domain.NotificationProviderConfig
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface NotificationProviderConfigRepository : JpaRepository<NotificationProviderConfig, UUID> {
  fun findByHospitalIdAndChannel(
    hospitalId: UUID,
    channel: String,
  ): NotificationProviderConfig?

  fun findByHospitalIdOrderByChannelAsc(hospitalId: UUID): List<NotificationProviderConfig>
}
