package com.squamed.core.entops.service

import com.squamed.core.entops.api.EntOpsBenchmarkDto
import com.squamed.core.entops.api.EntOpsBenchmarkRequest
import com.squamed.core.entops.api.EntOpsBreakGlassDto
import com.squamed.core.entops.api.EntOpsBreakGlassRequest
import com.squamed.core.entops.api.EntOpsConfigDriftDto
import com.squamed.core.entops.api.EntOpsConfigDriftRequest
import com.squamed.core.entops.api.EntOpsFranchiseInvoiceDto
import com.squamed.core.entops.api.EntOpsFranchiseInvoiceRequest
import com.squamed.core.entops.api.EntOpsMfaEnrollmentDto
import com.squamed.core.entops.api.EntOpsMfaEnrollmentRequest
import com.squamed.core.entops.api.EntOpsPamSessionDto
import com.squamed.core.entops.api.EntOpsPamSessionRequest
import com.squamed.core.entops.api.EntOpsReleaseRingDto
import com.squamed.core.entops.api.EntOpsReleaseRingRequest
import com.squamed.core.entops.api.EntOpsScimSyncDto
import com.squamed.core.entops.api.EntOpsScimSyncRequest
import com.squamed.core.entops.api.EntOpsSharedServiceDto
import com.squamed.core.entops.api.EntOpsSharedServiceRequest
import com.squamed.core.entops.api.EntOpsSsoProviderDto
import com.squamed.core.entops.api.EntOpsSsoProviderRequest
import com.squamed.core.entops.api.EntOpsStatusRequest
import com.squamed.core.entops.api.EntOpsTransferOrderDto
import com.squamed.core.entops.api.EntOpsTransferOrderRequest
import com.squamed.core.entops.domain.EntOpsBenchmarkMetric
import com.squamed.core.entops.domain.EntOpsBreakGlassAccess
import com.squamed.core.entops.domain.EntOpsConfigDrift
import com.squamed.core.entops.domain.EntOpsFranchiseInvoice
import com.squamed.core.entops.domain.EntOpsMfaEnrollment
import com.squamed.core.entops.domain.EntOpsPamSession
import com.squamed.core.entops.domain.EntOpsReleaseRing
import com.squamed.core.entops.domain.EntOpsScimSyncLog
import com.squamed.core.entops.domain.EntOpsSharedService
import com.squamed.core.entops.domain.EntOpsSsoProvider
import com.squamed.core.entops.domain.EntOpsTransferOrder
import com.squamed.core.entops.repository.EntOpsBenchmarkMetricRepository
import com.squamed.core.entops.repository.EntOpsBreakGlassAccessRepository
import com.squamed.core.entops.repository.EntOpsConfigDriftRepository
import com.squamed.core.entops.repository.EntOpsFranchiseInvoiceRepository
import com.squamed.core.entops.repository.EntOpsMfaEnrollmentRepository
import com.squamed.core.entops.repository.EntOpsPamSessionRepository
import com.squamed.core.entops.repository.EntOpsReleaseRingRepository
import com.squamed.core.entops.repository.EntOpsScimSyncLogRepository
import com.squamed.core.entops.repository.EntOpsSharedServiceRepository
import com.squamed.core.entops.repository.EntOpsSsoProviderRepository
import com.squamed.core.entops.repository.EntOpsTransferOrderRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class EntOpsService(
  private val ssoProviderRepository: EntOpsSsoProviderRepository,
  private val scimSyncLogRepository: EntOpsScimSyncLogRepository,
  private val mfaEnrollmentRepository: EntOpsMfaEnrollmentRepository,
  private val pamSessionRepository: EntOpsPamSessionRepository,
  private val breakGlassRepository: EntOpsBreakGlassAccessRepository,
  private val sharedServiceRepository: EntOpsSharedServiceRepository,
  private val transferOrderRepository: EntOpsTransferOrderRepository,
  private val franchiseInvoiceRepository: EntOpsFranchiseInvoiceRepository,
  private val benchmarkMetricRepository: EntOpsBenchmarkMetricRepository,
  private val releaseRingRepository: EntOpsReleaseRingRepository,
  private val configDriftRepository: EntOpsConfigDriftRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val SSO_STATUSES = setOf("ACTIVE", "INACTIVE")
    val SSO_PROTOCOLS = setOf("SAML", "OIDC")
    val SCIM_STATUSES = setOf("SUCCESS", "FAILED")
    val MFA_METHODS = setOf("TOTP", "SMS", "EMAIL", "WEBAUTHN")
    val MFA_STATUSES = setOf("PENDING", "ENROLLED", "REVOKED")
    val PAM_STATUSES = setOf("ACTIVE", "ENDED", "REVOKED")
    val BREAK_GLASS_STATUSES = setOf("REQUESTED", "APPROVED", "REJECTED", "EXPIRED")
    val SHARED_SERVICE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val TRANSFER_STATUSES = setOf("REQUESTED", "IN_TRANSIT", "COMPLETED", "CANCELLED")
    val FRANCHISE_STATUSES = setOf("DRAFT", "APPROVED", "INVOICED", "PAID")
    val RELEASE_STATUSES = setOf("PLANNED", "IN_PROGRESS", "COMPLETED", "ROLLED_BACK")
    val DRIFT_STATUSES = setOf("OPEN", "RESOLVED", "ACCEPTED")
    private val DEFAULT_BREAK_GLASS_TTL: Duration = Duration.ofHours(1)
  }

  // --- SSO -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun ssoProviders(
    hospitalId: UUID,
    status: String?,
  ): List<EntOpsSsoProviderDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SSO_STATUSES) { "ENTOPS_SSO_STATUS_INVALID" }
    return ssoProviderRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntOpsSsoProviderDto.from(it) }
  }

  @Transactional
  fun createSsoProvider(
    hospitalId: UUID,
    req: EntOpsSsoProviderRequest,
  ): EntOpsSsoProviderDto {
    val name = req.providerName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "ENTOPS_SSO_PROVIDER_NAME_INVALID" }
    val protocol =
      req.protocol
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(protocol in SSO_PROTOCOLS) { "ENTOPS_SSO_PROTOCOL_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in SSO_STATUSES) { "ENTOPS_SSO_STATUS_INVALID" }
    val saved =
      ssoProviderRepository.save(
        EntOpsSsoProvider(
          hospitalId = hospitalId,
          providerName = name,
          protocol = protocol,
          metadataUrl =
            req.metadataUrl
              ?.trim()
              ?.take(500)
              ?.ifEmpty { null },
          clientId =
            req.clientId
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return EntOpsSsoProviderDto.from(saved)
  }

  @Transactional
  fun updateSsoProviderStatus(
    id: UUID,
    hospitalId: UUID,
    req: EntOpsStatusRequest,
  ): EntOpsSsoProviderDto {
    val status = requireStatus(req.status, SSO_STATUSES, "ENTOPS_SSO_STATUS_INVALID")
    val provider =
      ssoProviderRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENTOPS_SSO_NOT_FOUND")
    provider.status = status
    return EntOpsSsoProviderDto.from(ssoProviderRepository.save(provider))
  }

  // --- SCIM ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun scimSyncs(
    hospitalId: UUID,
    status: String?,
  ): List<EntOpsScimSyncDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SCIM_STATUSES) { "ENTOPS_SCIM_STATUS_INVALID" }
    return scimSyncLogRepository
      .findByHospitalIdOrderBySyncedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntOpsScimSyncDto.from(it) }
  }

  @Transactional
  fun createScimSync(
    hospitalId: UUID,
    req: EntOpsScimSyncRequest,
  ): EntOpsScimSyncDto {
    val name = req.providerName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "ENTOPS_SCIM_PROVIDER_INVALID" }
    val users = req.usersSynced ?: 0
    val groups = req.groupsSynced ?: 0
    require(users >= 0 && groups >= 0) { "ENTOPS_SCIM_COUNT_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "SUCCESS"
    require(status in SCIM_STATUSES) { "ENTOPS_SCIM_STATUS_INVALID" }
    val saved =
      scimSyncLogRepository.save(
        EntOpsScimSyncLog(
          hospitalId = hospitalId,
          providerName = name,
          usersSynced = users,
          groupsSynced = groups,
          status = status,
          syncedAt = req.syncedAt ?: Instant.now(),
        ),
      )
    return EntOpsScimSyncDto.from(saved)
  }

  // --- MFA -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun mfaEnrollments(
    hospitalId: UUID,
    status: String?,
  ): List<EntOpsMfaEnrollmentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MFA_STATUSES) { "ENTOPS_MFA_STATUS_INVALID" }
    return mfaEnrollmentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntOpsMfaEnrollmentDto.from(it) }
  }

  @Transactional
  fun createMfaEnrollment(
    hospitalId: UUID,
    req: EntOpsMfaEnrollmentRequest,
  ): EntOpsMfaEnrollmentDto {
    val method =
      req.method
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(method in MFA_METHODS) { "ENTOPS_MFA_METHOD_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in MFA_STATUSES) { "ENTOPS_MFA_STATUS_INVALID" }
    val saved =
      mfaEnrollmentRepository.save(
        EntOpsMfaEnrollment(
          hospitalId = hospitalId,
          userId = req.userId,
          method = method,
          status = status,
          enrolledAt = if (status == "ENROLLED") Instant.now() else null,
        ),
      )
    return EntOpsMfaEnrollmentDto.from(saved)
  }

  @Transactional
  fun updateMfaStatus(
    id: UUID,
    hospitalId: UUID,
    req: EntOpsStatusRequest,
  ): EntOpsMfaEnrollmentDto {
    val status = requireStatus(req.status, MFA_STATUSES, "ENTOPS_MFA_STATUS_INVALID")
    val enrollment =
      mfaEnrollmentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENTOPS_MFA_NOT_FOUND")
    enrollment.status = status
    if (status == "ENROLLED") enrollment.enrolledAt = enrollment.enrolledAt ?: Instant.now()
    return EntOpsMfaEnrollmentDto.from(mfaEnrollmentRepository.save(enrollment))
  }

  // --- PAM -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun pamSessions(
    hospitalId: UUID,
    status: String?,
  ): List<EntOpsPamSessionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PAM_STATUSES) { "ENTOPS_PAM_STATUS_INVALID" }
    return pamSessionRepository
      .findByHospitalIdOrderByStartedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntOpsPamSessionDto.from(it) }
  }

  @Transactional
  fun createPamSession(
    hospitalId: UUID,
    req: EntOpsPamSessionRequest,
  ): EntOpsPamSessionDto {
    val resource = req.resourceName?.trim().orEmpty()
    require(resource.isNotEmpty() && resource.length <= 200) { "ENTOPS_PAM_RESOURCE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in PAM_STATUSES) { "ENTOPS_PAM_STATUS_INVALID" }
    val saved =
      pamSessionRepository.save(
        EntOpsPamSession(
          hospitalId = hospitalId,
          userId = req.userId,
          resourceName = resource,
          reason = req.reason?.trim()?.ifEmpty { null },
          approvedBy = req.approvedBy,
          status = status,
          startedAt = Instant.now(),
          endedAt = if (status == "ACTIVE") null else Instant.now(),
        ),
      )
    return EntOpsPamSessionDto.from(saved)
  }

  @Transactional
  fun updatePamStatus(
    id: UUID,
    hospitalId: UUID,
    req: EntOpsStatusRequest,
  ): EntOpsPamSessionDto {
    val status = requireStatus(req.status, PAM_STATUSES, "ENTOPS_PAM_STATUS_INVALID")
    val session =
      pamSessionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENTOPS_PAM_NOT_FOUND")
    session.status = status
    session.endedAt = if (status == "ACTIVE") null else req.endedAt ?: Instant.now()
    return EntOpsPamSessionDto.from(pamSessionRepository.save(session))
  }

  // --- Break-glass ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun breakGlass(
    hospitalId: UUID,
    status: String?,
  ): List<EntOpsBreakGlassDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BREAK_GLASS_STATUSES) { "ENTOPS_BREAK_GLASS_STATUS_INVALID" }
    return breakGlassRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntOpsBreakGlassDto.from(it) }
  }

  @Transactional
  fun createBreakGlass(
    hospitalId: UUID,
    req: EntOpsBreakGlassRequest,
  ): EntOpsBreakGlassDto {
    val reason = req.reason?.trim().orEmpty()
    require(reason.isNotEmpty()) { "ENTOPS_BREAK_GLASS_REASON_REQUIRED" }
    val saved =
      breakGlassRepository.save(
        EntOpsBreakGlassAccess(
          hospitalId = hospitalId,
          userId = req.userId,
          patientId = req.patientId,
          reason = reason,
          status = "REQUESTED",
        ),
      )
    return EntOpsBreakGlassDto.from(saved)
  }

  @Transactional
  fun updateBreakGlassStatus(
    id: UUID,
    hospitalId: UUID,
    req: EntOpsStatusRequest,
  ): EntOpsBreakGlassDto {
    val status = requireStatus(req.status, BREAK_GLASS_STATUSES, "ENTOPS_BREAK_GLASS_STATUS_INVALID")
    val access =
      breakGlassRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENTOPS_BREAK_GLASS_NOT_FOUND")
    val now = Instant.now()
    when (status) {
      "APPROVED" -> {
        val approver = req.approvedBy ?: throw IllegalArgumentException("ENTOPS_BREAK_GLASS_APPROVER_REQUIRED")
        access.approvedBy = approver
        access.approvedAt = now
        access.expiresAt = req.expiresAt ?: now.plus(DEFAULT_BREAK_GLASS_TTL)
        publishEvent(
          eventType = "entops.break_glass_approved",
          entityType = "break_glass_access",
          entityId = access.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "breakGlassId" to access.id,
              "userId" to access.userId,
              "patientId" to access.patientId,
              "approvedBy" to approver,
              "expiresAt" to access.expiresAt,
            ),
        )
      }

      "REJECTED" -> {
        access.approvedBy = req.approvedBy
        access.approvedAt = null
        access.expiresAt = null
      }

      "EXPIRED" -> {
        access.expiresAt = req.expiresAt ?: access.expiresAt
      }

      else -> {
        access.approvedAt = null
        access.expiresAt = null
      }
    }
    access.status = status
    return EntOpsBreakGlassDto.from(breakGlassRepository.save(access))
  }

  // --- Shared services -----------------------------------------------------
  @Transactional(readOnly = true)
  fun sharedServices(
    hospitalId: UUID,
    status: String?,
  ): List<EntOpsSharedServiceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SHARED_SERVICE_STATUSES) { "ENTOPS_SHARED_SERVICE_STATUS_INVALID" }
    return sharedServiceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntOpsSharedServiceDto.from(it) }
  }

  @Transactional
  fun createSharedService(
    hospitalId: UUID,
    req: EntOpsSharedServiceRequest,
  ): EntOpsSharedServiceDto {
    val code = req.serviceCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "ENTOPS_SHARED_SERVICE_CODE_INVALID" }
    val name = req.serviceName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "ENTOPS_SHARED_SERVICE_NAME_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in SHARED_SERVICE_STATUSES) { "ENTOPS_SHARED_SERVICE_STATUS_INVALID" }
    val saved =
      sharedServiceRepository.save(
        EntOpsSharedService(
          hospitalId = hospitalId,
          serviceCode = code,
          serviceName = name,
          ownerDepartment =
            req.ownerDepartment
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return EntOpsSharedServiceDto.from(saved)
  }

  @Transactional
  fun updateSharedServiceStatus(
    id: UUID,
    hospitalId: UUID,
    req: EntOpsStatusRequest,
  ): EntOpsSharedServiceDto {
    val status = requireStatus(req.status, SHARED_SERVICE_STATUSES, "ENTOPS_SHARED_SERVICE_STATUS_INVALID")
    val service =
      sharedServiceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENTOPS_SHARED_SERVICE_NOT_FOUND")
    service.status = status
    return EntOpsSharedServiceDto.from(sharedServiceRepository.save(service))
  }

  // --- Transfers -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun transferOrders(
    hospitalId: UUID,
    status: String?,
  ): List<EntOpsTransferOrderDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TRANSFER_STATUSES) { "ENTOPS_TRANSFER_STATUS_INVALID" }
    return transferOrderRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntOpsTransferOrderDto.from(it) }
  }

  @Transactional
  fun createTransferOrder(
    hospitalId: UUID,
    req: EntOpsTransferOrderRequest,
  ): EntOpsTransferOrderDto {
    val item = req.itemName?.trim().orEmpty()
    require(item.isNotEmpty() && item.length <= 200) { "ENTOPS_TRANSFER_ITEM_INVALID" }
    val quantity = req.quantity ?: throw IllegalArgumentException("ENTOPS_TRANSFER_QUANTITY_REQUIRED")
    require(quantity > BigDecimal.ZERO) { "ENTOPS_TRANSFER_QUANTITY_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "REQUESTED"
    require(status in TRANSFER_STATUSES) { "ENTOPS_TRANSFER_STATUS_INVALID" }
    val saved =
      transferOrderRepository.save(
        EntOpsTransferOrder(
          hospitalId = hospitalId,
          fromHospital =
            req.fromHospital
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          toHospital =
            req.toHospital
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          itemName = item,
          quantity = quantity,
          status = status,
          completedAt = if (status == "COMPLETED") Instant.now() else null,
        ),
      )
    return EntOpsTransferOrderDto.from(saved)
  }

  @Transactional
  fun updateTransferStatus(
    id: UUID,
    hospitalId: UUID,
    req: EntOpsStatusRequest,
  ): EntOpsTransferOrderDto {
    val status = requireStatus(req.status, TRANSFER_STATUSES, "ENTOPS_TRANSFER_STATUS_INVALID")
    val order =
      transferOrderRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENTOPS_TRANSFER_NOT_FOUND")
    val wasCompleted = order.status == "COMPLETED"
    order.status = status
    order.completedAt = if (status == "COMPLETED") order.completedAt ?: Instant.now() else null
    val saved = transferOrderRepository.save(order)
    if (status == "COMPLETED" && !wasCompleted) {
      publishEvent(
        eventType = "entops.transfer_completed",
        entityType = "transfer_order",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "transferOrderId" to saved.id,
            "itemName" to saved.itemName,
            "quantity" to saved.quantity,
            "fromHospital" to saved.fromHospital,
            "toHospital" to saved.toHospital,
          ),
      )
    }
    return EntOpsTransferOrderDto.from(saved)
  }

  // --- Franchise invoices --------------------------------------------------
  @Transactional(readOnly = true)
  fun franchiseInvoices(
    hospitalId: UUID,
    status: String?,
  ): List<EntOpsFranchiseInvoiceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in FRANCHISE_STATUSES) { "ENTOPS_FRANCHISE_STATUS_INVALID" }
    return franchiseInvoiceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntOpsFranchiseInvoiceDto.from(it) }
  }

  @Transactional
  fun createFranchiseInvoice(
    hospitalId: UUID,
    req: EntOpsFranchiseInvoiceRequest,
  ): EntOpsFranchiseInvoiceDto {
    val name = req.franchiseName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "ENTOPS_FRANCHISE_NAME_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 40) { "ENTOPS_FRANCHISE_PERIOD_INVALID" }
    val feePct = req.feePct ?: throw IllegalArgumentException("ENTOPS_FRANCHISE_FEE_REQUIRED")
    require(feePct >= BigDecimal.ZERO) { "ENTOPS_FRANCHISE_FEE_INVALID" }
    val amount = req.amountInr ?: throw IllegalArgumentException("ENTOPS_FRANCHISE_AMOUNT_REQUIRED")
    require(amount >= BigDecimal.ZERO) { "ENTOPS_FRANCHISE_AMOUNT_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DRAFT"
    require(status in FRANCHISE_STATUSES) { "ENTOPS_FRANCHISE_STATUS_INVALID" }
    val saved =
      franchiseInvoiceRepository.save(
        EntOpsFranchiseInvoice(
          hospitalId = hospitalId,
          franchiseName = name,
          period = period,
          feePct = feePct,
          amountInr = amount,
          status = status,
        ),
      )
    return EntOpsFranchiseInvoiceDto.from(saved)
  }

  @Transactional
  fun updateFranchiseStatus(
    id: UUID,
    hospitalId: UUID,
    req: EntOpsStatusRequest,
  ): EntOpsFranchiseInvoiceDto {
    val status = requireStatus(req.status, FRANCHISE_STATUSES, "ENTOPS_FRANCHISE_STATUS_INVALID")
    val invoice =
      franchiseInvoiceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENTOPS_FRANCHISE_NOT_FOUND")
    invoice.status = status
    return EntOpsFranchiseInvoiceDto.from(franchiseInvoiceRepository.save(invoice))
  }

  // --- Benchmarks ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun benchmarks(
    hospitalId: UUID,
    metricCode: String?,
  ): List<EntOpsBenchmarkDto> {
    val code = metricCode?.trim()?.uppercase()?.ifEmpty { null }
    return benchmarkMetricRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { code == null || it.metricCode.uppercase() == code }
      .map { EntOpsBenchmarkDto.from(it) }
  }

  @Transactional
  fun createBenchmark(
    hospitalId: UUID,
    req: EntOpsBenchmarkRequest,
  ): EntOpsBenchmarkDto {
    val code = req.metricCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "ENTOPS_BENCHMARK_CODE_INVALID" }
    val period = req.period?.trim().orEmpty()
    require(period.isNotEmpty() && period.length <= 40) { "ENTOPS_BENCHMARK_PERIOD_INVALID" }
    val value = req.value ?: throw IllegalArgumentException("ENTOPS_BENCHMARK_VALUE_REQUIRED")
    req.percentile?.let { require(it >= BigDecimal.ZERO && it <= BigDecimal.valueOf(100)) { "ENTOPS_BENCHMARK_PERCENTILE_INVALID" } }
    val saved =
      benchmarkMetricRepository.save(
        EntOpsBenchmarkMetric(
          hospitalId = hospitalId,
          metricCode = code,
          period = period,
          value = value,
          percentile = req.percentile,
          status = "PUBLISHED",
        ),
      )
    return EntOpsBenchmarkDto.from(saved)
  }

  // --- Release rings -------------------------------------------------------
  @Transactional(readOnly = true)
  fun releaseRings(
    hospitalId: UUID,
    status: String?,
  ): List<EntOpsReleaseRingDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RELEASE_STATUSES) { "ENTOPS_RELEASE_STATUS_INVALID" }
    return releaseRingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntOpsReleaseRingDto.from(it) }
  }

  @Transactional
  fun createReleaseRing(
    hospitalId: UUID,
    req: EntOpsReleaseRingRequest,
  ): EntOpsReleaseRingDto {
    val name = req.ringName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 120) { "ENTOPS_RELEASE_RING_INVALID" }
    val version = req.releaseVersion?.trim().orEmpty()
    require(version.isNotEmpty() && version.length <= 80) { "ENTOPS_RELEASE_VERSION_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PLANNED"
    require(status in RELEASE_STATUSES) { "ENTOPS_RELEASE_STATUS_INVALID" }
    val saved =
      releaseRingRepository.save(
        EntOpsReleaseRing(
          hospitalId = hospitalId,
          ringName = name,
          releaseVersion = version,
          status = status,
          rolledOutAt = if (status == "COMPLETED") Instant.now() else null,
        ),
      )
    return EntOpsReleaseRingDto.from(saved)
  }

  @Transactional
  fun updateReleaseStatus(
    id: UUID,
    hospitalId: UUID,
    req: EntOpsStatusRequest,
  ): EntOpsReleaseRingDto {
    val status = requireStatus(req.status, RELEASE_STATUSES, "ENTOPS_RELEASE_STATUS_INVALID")
    val ring =
      releaseRingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENTOPS_RELEASE_NOT_FOUND")
    val wasCompleted = ring.status == "COMPLETED"
    ring.status = status
    ring.rolledOutAt = if (status == "COMPLETED") ring.rolledOutAt ?: Instant.now() else null
    val saved = releaseRingRepository.save(ring)
    if (status == "COMPLETED" && !wasCompleted) {
      publishEvent(
        eventType = "entops.release_completed",
        entityType = "release_ring",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "releaseRingId" to saved.id,
            "ringName" to saved.ringName,
            "releaseVersion" to saved.releaseVersion,
          ),
      )
    }
    return EntOpsReleaseRingDto.from(saved)
  }

  // --- Config drift --------------------------------------------------------
  @Transactional(readOnly = true)
  fun configDrift(
    hospitalId: UUID,
    status: String?,
  ): List<EntOpsConfigDriftDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DRIFT_STATUSES) { "ENTOPS_DRIFT_STATUS_INVALID" }
    return configDriftRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EntOpsConfigDriftDto.from(it) }
  }

  @Transactional
  fun createConfigDrift(
    hospitalId: UUID,
    req: EntOpsConfigDriftRequest,
  ): EntOpsConfigDriftDto {
    val key = req.configKey?.trim().orEmpty()
    require(key.isNotEmpty() && key.length <= 200) { "ENTOPS_DRIFT_KEY_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "OPEN"
    require(status in DRIFT_STATUSES) { "ENTOPS_DRIFT_STATUS_INVALID" }
    val saved =
      configDriftRepository.save(
        EntOpsConfigDrift(
          hospitalId = hospitalId,
          configKey = key,
          expectedValue = req.expectedValue?.trim()?.ifEmpty { null },
          actualValue = req.actualValue?.trim()?.ifEmpty { null },
          status = status,
          resolvedAt = if (status == "RESOLVED") Instant.now() else null,
        ),
      )
    return EntOpsConfigDriftDto.from(saved)
  }

  @Transactional
  fun updateDriftStatus(
    id: UUID,
    hospitalId: UUID,
    req: EntOpsStatusRequest,
  ): EntOpsConfigDriftDto {
    val status = requireStatus(req.status, DRIFT_STATUSES, "ENTOPS_DRIFT_STATUS_INVALID")
    val drift =
      configDriftRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ENTOPS_DRIFT_NOT_FOUND")
    val wasResolved = drift.status == "RESOLVED"
    drift.status = status
    drift.resolvedAt = if (status == "RESOLVED") req.resolvedAt ?: drift.resolvedAt ?: Instant.now() else null
    val saved = configDriftRepository.save(drift)
    if (status == "RESOLVED" && !wasResolved) {
      publishEvent(
        eventType = "entops.drift_resolved",
        entityType = "config_drift",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "configDriftId" to saved.id,
            "configKey" to saved.configKey,
            "resolvedAt" to saved.resolvedAt,
          ),
      )
    }
    return EntOpsConfigDriftDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val sso = ssoProviderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val mfa = mfaEnrollmentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val pam = pamSessionRepository.findByHospitalIdOrderByStartedAtDesc(hospitalId)
    val breakGlass = breakGlassRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val sharedServices = sharedServiceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val transfers = transferOrderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val franchise = franchiseInvoiceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val releases = releaseRingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val drift = configDriftRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val scim = scimSyncLogRepository.findByHospitalIdOrderBySyncedAtDesc(hospitalId)
    return mapOf(
      "activeSsoProviders" to sso.count { it.status == "ACTIVE" },
      "scimFailed" to scim.count { it.status == "FAILED" },
      "enrolledMfa" to mfa.count { it.status == "ENROLLED" },
      "activePamSessions" to pam.count { it.status == "ACTIVE" },
      "pendingBreakGlass" to breakGlass.count { it.status == "REQUESTED" },
      "approvedBreakGlass" to breakGlass.count { it.status == "APPROVED" },
      "activeSharedServices" to sharedServices.count { it.status == "ACTIVE" },
      "inTransitTransfers" to transfers.count { it.status == "IN_TRANSIT" || it.status == "REQUESTED" },
      "openFranchiseInvoices" to franchise.count { it.status != "PAID" },
      "openDrift" to drift.count { it.status == "OPEN" },
      "plannedReleases" to releases.count { it.status == "PLANNED" || it.status == "IN_PROGRESS" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun requireStatus(
    raw: String?,
    allowed: Set<String>,
    code: String,
  ): String {
    val status = raw?.trim()?.uppercase().orEmpty()
    require(status in allowed) { code }
    return status
  }

  private fun publishEvent(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "entops",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "ENTERPRISE_OPS"),
      ),
    )
  }
}
