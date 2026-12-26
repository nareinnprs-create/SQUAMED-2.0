package com.squamed.core.adapterhub.repository

import com.squamed.core.adapterhub.domain.AdapterApiClient
import com.squamed.core.adapterhub.domain.AdapterCertificationRecord
import com.squamed.core.adapterhub.domain.AdapterConfig
import com.squamed.core.adapterhub.domain.AdapterDlqMessage
import com.squamed.core.adapterhub.domain.AdapterReplayJob
import com.squamed.core.adapterhub.domain.AdapterRun
import com.squamed.core.adapterhub.domain.AdapterWebhookDelivery
import com.squamed.core.adapterhub.domain.AdapterWebhookSubscription
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AdapterConfigRepository : JpaRepository<AdapterConfig, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AdapterConfig>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdapterConfig?
}

interface AdapterRunRepository : JpaRepository<AdapterRun, UUID> {
  fun findByHospitalIdOrderByRanAtDesc(hospitalId: UUID): List<AdapterRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdapterRun?
}

interface AdapterDlqMessageRepository : JpaRepository<AdapterDlqMessage, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AdapterDlqMessage>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdapterDlqMessage?
}

interface AdapterReplayJobRepository : JpaRepository<AdapterReplayJob, UUID> {
  fun findByHospitalIdOrderByRequestedAtDesc(hospitalId: UUID): List<AdapterReplayJob>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdapterReplayJob?
}

interface AdapterWebhookSubscriptionRepository : JpaRepository<AdapterWebhookSubscription, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AdapterWebhookSubscription>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdapterWebhookSubscription?
}

interface AdapterWebhookDeliveryRepository : JpaRepository<AdapterWebhookDelivery, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AdapterWebhookDelivery>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdapterWebhookDelivery?
}

interface AdapterApiClientRepository : JpaRepository<AdapterApiClient, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AdapterApiClient>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdapterApiClient?
}

interface AdapterCertificationRecordRepository : JpaRepository<AdapterCertificationRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AdapterCertificationRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdapterCertificationRecord?
}
