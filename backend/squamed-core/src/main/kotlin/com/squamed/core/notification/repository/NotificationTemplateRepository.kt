package com.squamed.core.notification.repository

import com.squamed.core.notification.domain.NotificationTemplate
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface NotificationTemplateRepository : JpaRepository<NotificationTemplate, UUID> {
  fun findFirstByCodeAndHospitalId(
    code: String,
    hospitalId: UUID,
  ): NotificationTemplate?

  fun findFirstByCodeAndHospitalIdIsNull(code: String): NotificationTemplate?

  fun findByHospitalIdOrderByCodeAsc(hospitalId: UUID): List<NotificationTemplate>

  fun findByHospitalIdIsNullOrderByCodeAsc(): List<NotificationTemplate>
}
