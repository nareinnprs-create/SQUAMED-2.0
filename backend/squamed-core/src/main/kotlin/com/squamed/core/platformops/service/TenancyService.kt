package com.squamed.core.platformops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.platformops.api.DataRequestCreateRequest
import com.squamed.core.platformops.api.DataRequestUpdateRequest
import com.squamed.core.platformops.api.DataRequestView
import com.squamed.core.platformops.api.FeatureFlagEvaluateView
import com.squamed.core.platformops.api.FeatureFlagRequest
import com.squamed.core.platformops.api.FeatureFlagView
import com.squamed.core.platformops.api.OnboardingRequest
import com.squamed.core.platformops.api.OnboardingView
import com.squamed.core.platformops.api.SubscriptionRecordRequest
import com.squamed.core.platformops.api.SubscriptionRecordView
import com.squamed.core.platformops.api.UsageMeterView
import com.squamed.core.platformops.api.UsageRecordRequest
import com.squamed.core.platformops.api.UsageSummaryView
import com.squamed.core.platformops.domain.OpsDataRequest
import com.squamed.core.platformops.domain.OpsFeatureFlag
import com.squamed.core.platformops.domain.OpsSubscriptionRecord
import com.squamed.core.platformops.domain.OpsTenantOnboarding
import com.squamed.core.platformops.domain.OpsUsageMeter
import com.squamed.core.platformops.repository.OpsDataRequestRepository
import com.squamed.core.platformops.repository.OpsFeatureFlagRepository
import com.squamed.core.platformops.repository.OpsSubscriptionRecordRepository
import com.squamed.core.platformops.repository.OpsTenantOnboardingRepository
import com.squamed.core.platformops.repository.OpsUsageMeterRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class TenancyService(
  private val onboardingRepository: OpsTenantOnboardingRepository,
  private val featureFlagRepository: OpsFeatureFlagRepository,
  private val usageRepository: OpsUsageMeterRepository,
  private val subscriptionRepository: OpsSubscriptionRecordRepository,
  private val dataRequestRepository: OpsDataRequestRepository,
) {
  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  @Transactional(readOnly = true)
  fun onboardings(hospitalId: UUID?): List<OnboardingView> =
    onboardingRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::onboardingView)

  @Transactional
  fun upsertOnboarding(
    req: OnboardingRequest,
    hospitalId: UUID,
    actorId: UUID?,
  ): OnboardingView {
    require(req.tenantName.isNotBlank()) { "ONBOARDING_TENANT_REQUIRED" }
    val status = req.status.uppercase()
    require(status in setOf("IN_PROGRESS", "BLOCKED", "LIVE", "PAUSED")) { "ONBOARDING_STATUS_INVALID" }
    val existing = onboardingRepository.findAllByOrderByCreatedAtDesc().firstOrNull { it.hospitalId == hospitalId }
    val row =
      existing ?: OpsTenantOnboarding(hospitalId = hospitalId, tenantName = req.tenantName.trim()).also { it.createdBy = actorId }
    row.tenantName = req.tenantName.trim()
    row.status = status
    row.currentStep = req.currentStep
    row.checklist = req.checklist
    row.owner = req.owner
    row.goLiveDate = req.goLiveDate
    row.notes = req.notes
    row.updatedBy = actorId
    return onboardingView(onboardingRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun featureFlags(hospitalId: UUID?): List<FeatureFlagView> =
    featureFlagRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::flagView)

  @Transactional
  fun upsertFeatureFlag(
    req: FeatureFlagRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): FeatureFlagView {
    val key = req.flagKey.trim()
    require(key.isNotEmpty() && req.name.isNotBlank()) { "FEATURE_FLAG_FIELDS_REQUIRED" }
    require(req.rolloutPercent in 0..100) { "FEATURE_FLAG_ROLLOUT_INVALID" }
    val existing =
      featureFlagRepository.findAllByOrderByCreatedAtDesc().firstOrNull {
        it.hospitalId == hospitalId && it.flagKey.equals(key, ignoreCase = true)
      }
    val row =
      existing ?: OpsFeatureFlag(hospitalId = hospitalId, flagKey = key, name = req.name.trim()).also { it.createdBy = actorId }
    row.flagKey = key
    row.name = req.name.trim()
    row.description = req.description
    row.enabled = req.enabled
    row.rolloutPercent = req.rolloutPercent
    row.updatedBy = actorId
    return flagView(featureFlagRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun evaluateFeatureFlag(
    flagKey: String,
    hospitalId: UUID?,
  ): FeatureFlagEvaluateView {
    val key = flagKey.trim()
    val all = featureFlagRepository.findAllByOrderByCreatedAtDesc().filter { it.flagKey.equals(key, ignoreCase = true) }
    val tenant = hospitalId?.let { hid -> all.firstOrNull { it.hospitalId == hid } }
    val chosen = tenant ?: all.firstOrNull { it.hospitalId == null }
    if (chosen == null) {
      return FeatureFlagEvaluateView(key, hospitalId, enabled = false, rolloutPercent = 0, source = "DEFAULT_OFF")
    }
    val effective = chosen.enabled && chosen.rolloutPercent > 0
    return FeatureFlagEvaluateView(
      flagKey = key,
      hospitalId = hospitalId,
      enabled = effective,
      rolloutPercent = chosen.rolloutPercent,
      source = if (chosen.hospitalId == null) "GLOBAL" else "TENANT",
    )
  }

  @Transactional
  fun recordUsage(
    req: UsageRecordRequest,
    hospitalId: UUID,
    actorId: UUID?,
  ): UsageMeterView {
    require(req.metricKey.isNotBlank()) { "USAGE_METRIC_REQUIRED" }
    require(req.quantity >= BigDecimal.ZERO) { "USAGE_QUANTITY_INVALID" }
    require(!req.periodEnd.isBefore(req.periodStart)) { "USAGE_PERIOD_INVALID" }
    val saved =
      usageRepository.save(
        OpsUsageMeter(
          hospitalId = hospitalId,
          metricKey = req.metricKey.trim(),
          quantity = req.quantity,
          unit = req.unit.trim().ifEmpty { "count" },
          periodStart = req.periodStart,
          periodEnd = req.periodEnd,
        ).also { it.createdBy = actorId },
      )
    return usageView(saved)
  }

  @Transactional(readOnly = true)
  fun usage(hospitalId: UUID?): List<UsageMeterView> =
    usageRepository.findAllByOrderByRecordedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::usageView)

  @Transactional(readOnly = true)
  fun usageSummary(
    hospitalId: UUID,
    metricKey: String,
  ): UsageSummaryView {
    val rows = usageRepository.findAllByOrderByRecordedAtDesc().filter { it.hospitalId == hospitalId && it.metricKey.equals(metricKey.trim(), true) }
    val total = rows.fold(BigDecimal.ZERO) { acc, row -> acc + row.quantity }
    return UsageSummaryView(
      hospitalId = hospitalId,
      metricKey = metricKey.trim(),
      totalQuantity = total,
      unit = rows.firstOrNull()?.unit ?: "count",
      entries = rows.size,
    )
  }

  @Transactional(readOnly = true)
  fun subscriptionRecords(hospitalId: UUID?): List<SubscriptionRecordView> =
    subscriptionRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::subscriptionView)

  @Transactional
  fun createSubscriptionRecord(
    req: SubscriptionRecordRequest,
    hospitalId: UUID,
    actorId: UUID?,
  ): SubscriptionRecordView {
    require(req.planCode.isNotBlank()) { "SUBSCRIPTION_PLAN_REQUIRED" }
    val status = req.status.uppercase()
    require(status in setOf("ACTIVE", "TRIAL", "PAST_DUE", "CANCELLED")) { "SUBSCRIPTION_STATUS_INVALID" }
    if (status == "ACTIVE" || status == "TRIAL") {
      subscriptionRepository.findAllByOrderByCreatedAtDesc().filter { it.hospitalId == hospitalId && it.status == "ACTIVE" }.forEach {
        it.status = "SUPERSEDED"
        it.updatedBy = actorId
        subscriptionRepository.save(it)
      }
    }
    val saved =
      subscriptionRepository.save(
        OpsSubscriptionRecord(
          hospitalId = hospitalId,
          planCode = req.planCode.trim(),
          status = status,
          billingCycle = req.billingCycle.uppercase(),
          amount = req.amount,
          currency = req.currency.uppercase(),
          startedAt = req.startedAt,
          renewsAt = req.renewsAt,
          notes = req.notes,
        ).also { it.createdBy = actorId },
      )
    return subscriptionView(saved)
  }

  @Transactional(readOnly = true)
  fun dataRequests(hospitalId: UUID?): List<DataRequestView> =
    dataRequestRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::dataRequestView)

  @Transactional
  fun createDataRequest(
    req: DataRequestCreateRequest,
    hospitalId: UUID,
    actorId: UUID?,
  ): DataRequestView {
    val type = req.requestType.uppercase()
    require(type in setOf("EXPORT", "DELETION")) { "DATA_REQUEST_TYPE_INVALID" }
    require(req.subjectType.isNotBlank() && req.subjectRef.isNotBlank()) { "DATA_REQUEST_SUBJECT_REQUIRED" }
    val saved =
      dataRequestRepository.save(
        OpsDataRequest(
          hospitalId = hospitalId,
          requestType = type,
          subjectType = req.subjectType.trim(),
          subjectRef = req.subjectRef.trim(),
          reason = req.reason,
          requestedBy = actorId,
          dueAt = req.dueAt ?: Instant.now().plusSeconds(30L * 24 * 3600),
        ).also { it.createdBy = actorId },
      )
    return dataRequestView(saved)
  }

  @Transactional
  fun updateDataRequest(
    id: UUID,
    req: DataRequestUpdateRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): DataRequestView {
    val row = dataRequestRepository.findById(id).orElseThrow { IllegalArgumentException("DATA_REQUEST_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    val status = req.status.uppercase()
    require(status in setOf("REQUESTED", "PROCESSING", "COMPLETED", "REJECTED")) { "DATA_REQUEST_STATUS_INVALID" }
    row.status = status
    if (req.resolution != null) row.resolution = req.resolution
    if (status == "COMPLETED" || status == "REJECTED") row.completedAt = Instant.now()
    row.updatedBy = actorId
    return dataRequestView(dataRequestRepository.save(row))
  }

  private fun onboardingView(entity: OpsTenantOnboarding) =
    OnboardingView(
      entity.id,
      entity.hospitalId,
      entity.tenantName,
      entity.status,
      entity.currentStep,
      entity.checklist,
      entity.owner,
      entity.goLiveDate,
      entity.notes,
    )

  private fun flagView(entity: OpsFeatureFlag) =
    FeatureFlagView(entity.id, entity.hospitalId, entity.flagKey, entity.name, entity.description, entity.enabled, entity.rolloutPercent)

  private fun usageView(entity: OpsUsageMeter) =
    UsageMeterView(
      entity.id,
      entity.hospitalId,
      entity.metricKey,
      entity.quantity,
      entity.unit,
      entity.periodStart,
      entity.periodEnd,
      entity.recordedAt,
    )

  private fun subscriptionView(entity: OpsSubscriptionRecord) =
    SubscriptionRecordView(
      entity.id,
      entity.hospitalId,
      entity.planCode,
      entity.status,
      entity.billingCycle,
      entity.amount,
      entity.currency,
      entity.startedAt,
      entity.renewsAt,
      entity.cancelledAt,
      entity.notes,
    )

  private fun dataRequestView(entity: OpsDataRequest) =
    DataRequestView(
      entity.id,
      entity.hospitalId,
      entity.requestType,
      entity.subjectType,
      entity.subjectRef,
      entity.status,
      entity.reason,
      entity.requestedBy,
      entity.dueAt,
      entity.completedAt,
      entity.resolution,
    )
}
