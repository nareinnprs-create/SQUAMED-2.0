package com.squamed.core.livepush.repository

import com.squamed.core.livepush.domain.LivePushAlertRule
import com.squamed.core.livepush.domain.LivePushCursor
import com.squamed.core.livepush.domain.LivePushDelivery
import com.squamed.core.livepush.domain.LivePushReconnectSession
import com.squamed.core.livepush.domain.LivePushSubscription
import com.squamed.core.livepush.domain.LivePushTopic
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface LivePushTopicRepository : JpaRepository<LivePushTopic, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LivePushTopic>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LivePushTopic?
}

interface LivePushSubscriptionRepository : JpaRepository<LivePushSubscription, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LivePushSubscription>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LivePushSubscription?
}

interface LivePushDeliveryRepository : JpaRepository<LivePushDelivery, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LivePushDelivery>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LivePushDelivery?
}

interface LivePushCursorRepository : JpaRepository<LivePushCursor, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LivePushCursor>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LivePushCursor?
}

interface LivePushReconnectSessionRepository : JpaRepository<LivePushReconnectSession, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LivePushReconnectSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LivePushReconnectSession?
}

interface LivePushAlertRuleRepository : JpaRepository<LivePushAlertRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<LivePushAlertRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): LivePushAlertRule?
}
