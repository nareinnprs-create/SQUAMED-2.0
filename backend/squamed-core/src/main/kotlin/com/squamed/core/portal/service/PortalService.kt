package com.squamed.core.portal.service

import com.squamed.core.billing.api.PaymentCreateDto
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.service.BillingService
import com.squamed.core.encounter.repository.PrescriptionRepository
import com.squamed.core.identity.repository.UserProfileRepository
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.ipd.repository.DischargeSummaryRepository
import com.squamed.core.laboratory.repository.LabOrderRepository
import com.squamed.core.laboratory.repository.LabReportRepository
import com.squamed.core.notification.repository.NotificationRepository
import com.squamed.core.nursing.repository.NursingCarePlanRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.portal.api.PortalAccountLinkDto
import com.squamed.core.portal.api.PortalAppointmentView
import com.squamed.core.portal.api.PortalBillView
import com.squamed.core.portal.api.PortalCarePlanView
import com.squamed.core.portal.api.PortalChannelOptInDto
import com.squamed.core.portal.api.PortalConsentCaptureDto
import com.squamed.core.portal.api.PortalConsentView
import com.squamed.core.portal.api.PortalDischargeView
import com.squamed.core.portal.api.PortalDoctorView
import com.squamed.core.portal.api.PortalMeView
import com.squamed.core.portal.api.PortalNotificationView
import com.squamed.core.portal.api.PortalPrescriptionView
import com.squamed.core.portal.api.PortalProfileUpdateDto
import com.squamed.core.portal.api.PortalPushSubscriptionView
import com.squamed.core.portal.api.PortalReportView
import com.squamed.core.portal.api.PortalSlotView
import com.squamed.core.portal.domain.PortalAccount
import com.squamed.core.portal.domain.PushSubscription
import com.squamed.core.portal.repository.PortalAccountRepository
import com.squamed.core.portal.repository.PushSubscriptionRepository
import com.squamed.core.radiology.repository.RadOrderRepository
import com.squamed.core.radiology.repository.RadiologyReportRepository
import com.squamed.core.scheduling.repository.AppointmentRepository
import com.squamed.core.scheduling.repository.SessionSlotRepository
import com.squamed.core.scheduling.service.SchedulingService
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID

// 06.03: every portal read is scoped to the account's own patient id; nothing accepts a patient
// id from the caller.
@Service
class PortalService(
  private val accountRepository: PortalAccountRepository,
  private val pushRepository: PushSubscriptionRepository,
  private val patientRepository: PatientRecordRepository,
  private val appointmentRepository: AppointmentRepository,
  private val slotRepository: SessionSlotRepository,
  private val labOrderRepository: LabOrderRepository,
  private val labReportRepository: LabReportRepository,
  private val radOrderRepository: RadOrderRepository,
  private val radiologyReportRepository: RadiologyReportRepository,
  private val prescriptionRepository: PrescriptionRepository,
  private val invoiceRepository: InvoiceRepository,
  private val admissionRepository: AdmissionRepository,
  private val dischargeSummaryRepository: DischargeSummaryRepository,
  private val carePlanRepository: NursingCarePlanRepository,
  private val notificationRepository: NotificationRepository,
  private val billingService: BillingService,
  private val schedulingService: SchedulingService,
  private val userProfileRepository: UserProfileRepository,
  private val consentService: com.squamed.core.consent.service.ConsentService,
  @Value("\${squamed.portal.push.vapid-public:}") private val vapidPublicKey: String = "",
) {
  @Transactional
  fun linkAccount(
    dto: PortalAccountLinkDto,
    actorId: UUID?,
  ): PortalMeView {
    if (accountRepository.findByUserId(dto.userId) != null) throw IllegalStateException("PORTAL_ACCOUNT_EXISTS")
    val patient = patientRepository.findById(dto.patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    val hospitalId = patient.hospitalId ?: throw IllegalArgumentException("PATIENT_HOSPITAL_REQUIRED")
    val account =
      accountRepository.save(
        PortalAccount(
          userId = dto.userId,
          patientId = dto.patientId,
          hospitalId = hospitalId,
          abhaNumber = dto.abhaNumber,
          abhaAddress = dto.abhaAddress,
        ).also { it.createdBy = actorId },
      )
    return me(account)
  }

  @Transactional(readOnly = true)
  fun meFor(userId: UUID): PortalMeView = me(accountFor(userId))

  @Transactional
  fun updateProfile(
    userId: UUID,
    dto: PortalProfileUpdateDto,
  ): PortalMeView {
    val account = accountFor(userId)
    val patient = patientRepository.findById(account.patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    dto.phone?.let { raw ->
      val value = raw.trim()
      if (value.isNotEmpty() && !Regex("^[0-9+\\-\\s()]{6,20}$").matches(value)) throw IllegalArgumentException("PORTAL_PHONE_INVALID")
      patient.phone = value.ifEmpty { null }
    }
    dto.alternatePhone?.let { raw ->
      val value = raw.trim()
      if (value.isNotEmpty() && !Regex("^[0-9+\\-\\s()]{6,20}$").matches(value)) throw IllegalArgumentException("PORTAL_PHONE_INVALID")
      patient.alternatePhone = value.ifEmpty { null }
    }
    dto.email?.let { raw ->
      val value = raw.trim()
      if (value.isNotEmpty() && !Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(value)) throw IllegalArgumentException("PORTAL_EMAIL_INVALID")
      patient.email = value.ifEmpty { null }
    }
    dto.addressLine1?.let { patient.addressLine1 = it.trim().take(300).ifEmpty { null } }
    dto.city?.let { patient.city = it.trim().take(100).ifEmpty { null } }
    dto.postalCode?.let { patient.postalCode = it.trim().take(20).ifEmpty { null } }
    dto.languagePreference?.let { raw ->
      val value = raw.trim().ifEmpty { null } ?: return@let
      if (value.length > 30) throw IllegalArgumentException("PORTAL_LANGUAGE_INVALID")
      patient.languagePreference = value
    }
    dto.communicationPreference?.let { raw ->
      val value = raw.trim().lowercase().ifEmpty { null } ?: return@let
      if (value !in setOf("phone", "sms", "whatsapp", "email")) throw IllegalArgumentException("PORTAL_COMMUNICATION_PREFERENCE_INVALID")
      patient.communicationPreference = value
    }
    patient.updatedBy = userId
    patientRepository.save(patient)
    var accountChanged = false
    dto.abhaNumber?.let { raw ->
      val value = raw.trim()
      if (value.isEmpty()) {
        account.abhaNumber = null
      } else {
        if (!Regex("^\\d{2}-?\\d{4}-?\\d{4}-?\\d{4}$").matches(value)) throw IllegalArgumentException("ABHA_NUMBER_INVALID")
        account.abhaNumber = value
      }
      accountChanged = true
    }
    dto.abhaAddress?.let { raw ->
      val value = raw.trim()
      if (value.isEmpty()) {
        account.abhaAddress = null
      } else {
        if (!Regex("^[A-Za-z0-9._-]{4,}@[A-Za-z0-9.-]+$").matches(value)) throw IllegalArgumentException("ABHA_ADDRESS_INVALID")
        account.abhaAddress = value
      }
      accountChanged = true
    }
    if (accountChanged) {
      account.updatedBy = userId
      accountRepository.save(account)
    }
    return me(account)
  }

  @Transactional
  fun cancelAppointment(
    userId: UUID,
    appointmentId: UUID,
  ): PortalAppointmentView {
    val account = accountFor(userId)
    val appointment =
      appointmentRepository.findById(appointmentId).orElseThrow { IllegalArgumentException("APPOINTMENT_NOT_FOUND") }
    if (appointment.patientId != account.patientId || appointment.hospitalId != account.hospitalId) {
      throw AccessDeniedException("PORTAL_ACCESS_DENIED: appointment not yours")
    }
    if (appointment.status in setOf("cancelled", "completed", "no-show")) {
      throw IllegalStateException("APPOINTMENT_NOT_CANCELLABLE")
    }
    appointment.status = "cancelled"
    appointment.cancelledAt = java.time.Instant.now()
    appointment.cancelledReason = "cancelled by patient via portal"
    schedulingService.releaseOnCancel(appointment)
    appointmentRepository.save(appointment)
    return PortalAppointmentView(appointment.id, appointment.scheduledStart, appointment.status, appointment.appointmentType, appointment.doctorId)
  }

  @Transactional(readOnly = true)
  fun consents(userId: UUID): List<PortalConsentView> {
    val account = accountFor(userId)
    return consentService.listForPatient(account.patientId, account.hospitalId).map { it.toPortalView() }
  }

  @Transactional
  fun captureConsent(
    userId: UUID,
    dto: PortalConsentCaptureDto,
  ): PortalConsentView {
    val account = accountFor(userId)
    val view =
      consentService.capture(
        com.squamed.core.consent.api.ConsentCaptureDto(
          hospitalId = account.hospitalId,
          patientId = account.patientId,
          purpose = dto.purpose,
          scope = dto.scope,
          signedByName = dto.signedByName?.trim()?.ifEmpty { null } ?: me(account).name,
          channelOptIns =
            dto.channelOptIns?.map {
              com.squamed.core.consent.api
                .ChannelOptInDto(it.channel, it.optedIn)
            },
        ),
        userId,
      )
    return view.toPortalView()
  }

  @Transactional
  fun withdrawConsent(
    userId: UUID,
    consentId: UUID,
    reason: String?,
  ): PortalConsentView {
    val account = accountFor(userId)
    val existing = consentService.getConsent(consentId, account.hospitalId)
    if (existing.patientId != account.patientId) throw AccessDeniedException("PORTAL_ACCESS_DENIED: consent not yours")
    return consentService.withdraw(consentId, userId, reason, account.hospitalId).toPortalView()
  }

  private fun com.squamed.core.consent.api.ConsentView.toPortalView(): PortalConsentView =
    PortalConsentView(
      id = id,
      patientId = patientId,
      purpose = purpose,
      status = status,
      scope = scope,
      signedByName = signedByName,
      signedAt = signedAt,
      expiresAt = expiresAt,
      withdrawnAt = withdrawnAt,
      channelOptIns = channelOptIns.map { PortalChannelOptInDto(it.channel, it.optedIn) },
    )

  // The portal offers a doctor before it offers that doctor's slots; the patient never types an id.
  @Transactional(readOnly = true)
  fun doctors(userId: UUID): List<PortalDoctorView> {
    val account = accountFor(userId)
    return slotRepository.findDoctorIdsWithOpenSlots(account.hospitalId, LocalDate.now()).mapNotNull { doctorId ->
      userProfileRepository.findByUserId(doctorId).orElse(null)?.let { PortalDoctorView(doctorId, it.effectiveDisplayName) }
    }
  }

  @Transactional(readOnly = true)
  fun appointments(userId: UUID): List<PortalAppointmentView> {
    val account = accountFor(userId)
    return appointmentRepository.findByPatientId(account.patientId).sortedByDescending { it.scheduledStart }.map {
      PortalAppointmentView(it.id, it.scheduledStart, it.status, it.appointmentType, it.doctorId)
    }
  }

  @Transactional(readOnly = true)
  fun slots(
    userId: UUID,
    doctorId: UUID,
    from: LocalDate?,
    to: LocalDate?,
  ): List<PortalSlotView> {
    val account = accountFor(userId)
    val start = from ?: LocalDate.now()
    val end = to ?: start.plusDays(13)
    return slotRepository
      .findByHospitalIdAndDoctorIdAndSlotDateBetweenOrderBySlotDateAscStartTimeAsc(account.hospitalId, doctorId, start, end)
      .filter { it.status == "open" }
      .map { PortalSlotView(it.id, it.doctorId, it.slotDate, it.startTime, it.status) }
  }

  @Transactional
  fun book(
    userId: UUID,
    principal: com.squamed.core.identity.security.SquamedPrincipal,
    slotId: UUID,
    appointmentType: String,
    reason: String?,
  ): PortalAppointmentView {
    val account = accountFor(userId)
    val appointment =
      schedulingService.book(
        principal,
        slotId,
        SchedulingService.BookingRequest(
          patientId = account.patientId,
          appointmentType = appointmentType,
          reason = reason,
          source = "portal",
        ),
        overrideNoShowLimit = false,
      )
    return PortalAppointmentView(appointment.id, appointment.scheduledStart, appointment.status, appointment.appointmentType, appointment.doctorId)
  }

  @Transactional(readOnly = true)
  fun reports(userId: UUID): List<PortalReportView> {
    val account = accountFor(userId)
    val lab =
      labOrderRepository.findByPatientIdOrderByOrderedAtDesc(account.patientId).map { order ->
        val report = order.id?.let { labReportRepository.findTopByLabOrderIdOrderByReportVersionDesc(it) }
        PortalReportView("LAB", order.id!!, order.orderNumber, order.status, report?.id, report?.reportVersion, if (report == null) null else "PUBLISHED")
      }
    val rad =
      radOrderRepository.findByPatientId(account.patientId).map { order ->
        val report = order.id?.let { radiologyReportRepository.findByOrderIdOrderByReportVersionDesc(it).firstOrNull() }
        PortalReportView("RADIOLOGY", order.id!!, order.accession, order.status, report?.id, report?.reportVersion, report?.status)
      }
    return lab + rad
  }

  @Transactional(readOnly = true)
  fun prescriptions(userId: UUID): List<PortalPrescriptionView> {
    val account = accountFor(userId)
    return prescriptionRepository.findByPatientId(account.patientId).sortedByDescending { it.createdAt }.map {
      PortalPrescriptionView(it.id, it.drugName, it.dose, it.frequency, it.route, it.status, it.createdAt)
    }
  }

  @Transactional(readOnly = true)
  fun bills(userId: UUID): List<PortalBillView> {
    val account = accountFor(userId)
    return invoiceRepository.findByPatientId(account.hospitalId, account.patientId).sortedByDescending { it.issuedAt }.map {
      PortalBillView(it.id, it.invoiceNumber, it.totalInr, it.amountDueInr, it.status, it.issuedAt)
    }
  }

  @Transactional
  fun pay(
    userId: UUID,
    invoiceId: UUID,
  ): PortalBillView {
    val account = accountFor(userId)
    val invoice =
      invoiceRepository.findById(invoiceId).orElse(null)
        ?: throw IllegalArgumentException("INVOICE_NOT_FOUND")
    if (invoice.patientId != account.patientId) throw AccessDeniedException("PORTAL_ACCESS_DENIED: invoice not yours")
    if (invoice.status == "paid" || invoice.amountDueInr.signum() <= 0) throw IllegalStateException("INVOICE_ALREADY_PAID")
    billingService.recordPayment(
      invoiceId,
      PaymentCreateDto(method = "online", amountInr = invoice.amountDueInr, reference = "portal"),
      null,
      account.hospitalId,
    )
    val updated = invoiceRepository.findById(invoiceId).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
    return PortalBillView(updated.id, updated.invoiceNumber, updated.totalInr, updated.amountDueInr, updated.status, updated.issuedAt)
  }

  @Transactional(readOnly = true)
  fun discharge(userId: UUID): List<PortalDischargeView> {
    val account = accountFor(userId)
    return admissionRepository
      .findByPatientId(account.patientId, account.hospitalId)
      .sortedByDescending { it.admittedAt }
      .mapNotNull { admission ->
        admission.id?.let { dischargeSummaryRepository.findByAdmissionId(it).orElse(null) }?.let { summary ->
          PortalDischargeView(
            admissionId = admission.id!!,
            status = summary.status,
            signedAt = summary.signedAt,
            summaryText = summary.summaryText,
            followUpPlan = summary.followUpPlan,
            medicationsAtDischarge = summary.medicationsAtDischarge,
            instructions = summary.instructions,
          )
        }
      }
  }

  @Transactional(readOnly = true)
  fun carePlans(userId: UUID): List<PortalCarePlanView> {
    val account = accountFor(userId)
    return carePlanRepository.findByPatientIdOrderByCreatedAtDesc(account.patientId, account.hospitalId).map {
      PortalCarePlanView(it.id, it.title, it.problem, it.goal, it.interventions, it.status)
    }
  }

  @Transactional(readOnly = true)
  fun notifications(userId: UUID): List<PortalNotificationView> =
    notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId).map {
      PortalNotificationView(it.id, it.type, it.title, it.body, it.readAt, it.createdAt)
    }

  @Transactional
  fun readNotification(
    userId: UUID,
    notificationId: UUID,
  ): PortalNotificationView {
    val notification = notificationRepository.findById(notificationId).orElseThrow { IllegalArgumentException("NOTIFICATION_NOT_FOUND") }
    if (notification.recipientId != userId) throw AccessDeniedException("PORTAL_ACCESS_DENIED: notification not yours")
    if (notification.readAt == null) {
      notification.readAt = java.time.Instant.now()
      notificationRepository.save(notification)
    }
    return PortalNotificationView(notification.id, notification.type, notification.title, notification.body, notification.readAt, notification.createdAt)
  }

  @Transactional
  fun subscribePush(
    userId: UUID,
    endpoint: String,
    p256dh: String,
    auth: String,
    platform: String? = null,
    deviceName: String? = null,
    userAgent: String? = null,
  ): PortalPushSubscriptionView {
    val cleanEndpoint = endpoint.trim()
    val cleanP256dh = p256dh.trim()
    val cleanAuth = auth.trim()
    if (cleanEndpoint.isEmpty() || cleanP256dh.isEmpty() || cleanAuth.isEmpty()) {
      throw IllegalArgumentException("PUSH_SUBSCRIPTION_INVALID")
    }
    if (cleanEndpoint.length > 600 || cleanP256dh.length > 300 || cleanAuth.length > 200) {
      throw IllegalArgumentException("PUSH_SUBSCRIPTION_INVALID")
    }
    val endpointUri =
      runCatching { java.net.URI(cleanEndpoint) }.getOrNull() ?: throw IllegalArgumentException("PUSH_ENDPOINT_INVALID")
    val scheme = endpointUri.scheme?.lowercase()
    val host = endpointUri.host?.lowercase().orEmpty()
    val validEndpoint = scheme == "https" || (scheme == "http" && (host == "localhost" || host == "127.0.0.1"))
    if (!validEndpoint || host.isBlank()) throw IllegalArgumentException("PUSH_ENDPOINT_INVALID")
    val cleanPlatform =
      platform
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null }
        ?.take(20) ?: "web"
    if (cleanPlatform !in setOf("web", "android", "ios", "pwa")) throw IllegalArgumentException("PUSH_PLATFORM_INVALID")
    val now = java.time.Instant.now()
    val existing = pushRepository.findByEndpoint(cleanEndpoint)
    val subscription =
      existing?.also {
        if (it.userId != userId) throw AccessDeniedException("PORTAL_ACCESS_DENIED: endpoint owned by another user")
        it.p256dh = cleanP256dh
        it.auth = cleanAuth
        it.platform = cleanPlatform
        it.deviceName = deviceName?.trim()?.take(120)?.ifEmpty { null }
        it.userAgent = userAgent?.trim()?.take(300)?.ifEmpty { null }
        it.active = true
        it.lastSeenAt = now
        it.failureCount = 0
        it.lastFailureAt = null
        it.updatedBy = userId
      } ?: PushSubscription(
        userId = userId,
        endpoint = cleanEndpoint,
        p256dh = cleanP256dh,
        auth = cleanAuth,
        platform = cleanPlatform,
        deviceName = deviceName?.trim()?.take(120)?.ifEmpty { null },
        userAgent = userAgent?.trim()?.take(300)?.ifEmpty { null },
        lastSeenAt = now,
        active = true,
      ).also { it.createdBy = userId }
    val saved = pushRepository.save(subscription)
    return saved.toPushView()
  }

  @Transactional(readOnly = true)
  fun pushSubscriptions(userId: UUID): List<PortalPushSubscriptionView> = pushRepository.findByUserIdOrderByCreatedAtDesc(userId).map { it.toPushView() }

  /**
   * Web Push delivery needs VAPID keys + an HTTPS origin. Until they are configured this endpoint
   * reports the deployment gap instead of pretending delivery is live.
   */
  @Transactional(readOnly = true)
  fun pushStatus(userId: UUID): Map<String, Any?> {
    accountFor(userId)
    val subscriptions = pushRepository.findByUserIdOrderByCreatedAtDesc(userId)
    return mapOf(
      "configured" to vapidPublicKey.isNotBlank(),
      "subscriptions" to subscriptions.count { it.active },
      "vapidPublicKey" to vapidPublicKey.ifBlank { null },
      "platforms" to subscriptions.filter { it.active }.map { it.platform }.distinct(),
      "lastSeenAt" to subscriptions.mapNotNull { it.lastSeenAt }.maxOrNull(),
    )
  }

  private fun PushSubscription.toPushView(): PortalPushSubscriptionView =
    PortalPushSubscriptionView(
      id = id,
      endpoint = endpoint,
      createdAt = createdAt,
      platform = platform,
      deviceName = deviceName,
      active = active,
      lastSeenAt = lastSeenAt,
    )

  private fun accountFor(userId: UUID): PortalAccount {
    val account = accountRepository.findByUserId(userId) ?: throw AccessDeniedException("PORTAL_ACCOUNT_REQUIRED")
    if (account.status != "ACTIVE") throw AccessDeniedException("PORTAL_ACCOUNT_INACTIVE")
    return account
  }

  private fun me(account: PortalAccount): PortalMeView {
    val patient = patientRepository.findById(account.patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    return PortalMeView(
      accountId = account.id,
      patientId = account.patientId,
      hospitalId = account.hospitalId,
      mrn = patient.mrn,
      name = listOfNotNull(patient.firstName, patient.lastName).joinToString(" "),
      abhaNumber = account.abhaNumber,
      abhaAddress = account.abhaAddress,
      phone = patient.phone,
      email = patient.email,
      alternatePhone = patient.alternatePhone,
      addressLine1 = patient.addressLine1,
      city = patient.city,
      postalCode = patient.postalCode,
      languagePreference = patient.languagePreference,
      communicationPreference = patient.communicationPreference,
    )
  }
}
