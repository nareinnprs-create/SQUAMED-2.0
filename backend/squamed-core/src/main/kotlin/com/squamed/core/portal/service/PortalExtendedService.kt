package com.squamed.core.portal.service

import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.PaymentRepository
import com.squamed.core.cx.service.CxService
import com.squamed.core.encounter.repository.PrescriptionRepository
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.notification.api.NotificationPreferenceUpsertDto
import com.squamed.core.notification.service.NotificationPreferenceService
import com.squamed.core.portal.api.PortalAppointmentView
import com.squamed.core.portal.domain.PortalAccount
import com.squamed.core.portal.repository.PortalAccountRepository
import com.squamed.core.scheduling.repository.AppointmentRepository
import com.squamed.core.scheduling.service.SchedulingService
import com.squamed.core.telemedicine.repository.TelemedicineConsultRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.sql.Timestamp
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID

data class PortalRescheduleDto(
  val slotId: UUID,
)

data class PortalRefillDto(
  val notes: String? = null,
)

data class PortalTeleconsultRequestDto(
  val preferredAt: Instant? = null,
  val mode: String = "VIDEO",
  val reason: String,
)

data class PortalReminderCreateDto(
  val title: String,
  val remindAt: Instant,
  val channel: String = "in_app",
  val category: String = "medication",
)

data class PortalCaregiverInviteDto(
  val name: String,
  val relation: String,
  val phone: String? = null,
  val email: String? = null,
  val accessLevel: String = "VIEW",
)

data class PortalCaregiverAcceptDto(
  val inviteCode: String,
)

data class PortalFeedbackDto(
  val score: Int,
  val category: String,
  val comment: String? = null,
)

data class PortalIntlDeskDto(
  val country: String,
  val language: String,
  val interpreterNeeded: Boolean = false,
  val notes: String? = null,
  val visaSupportNeeded: Boolean = false,
  val translatorLanguage: String? = null,
  val airportPickupRequired: Boolean = false,
  val airportPickupAt: Instant? = null,
  val airportPickupDetails: String? = null,
  val packageEstimateNeeded: Boolean = false,
  val recordsRequested: String? = null,
)

@Service
class PortalExtendedService(
  private val jdbc: JdbcTemplate,
  private val accountRepository: PortalAccountRepository,
  private val appointmentRepository: AppointmentRepository,
  private val schedulingService: SchedulingService,
  private val invoiceRepository: InvoiceRepository,
  private val paymentRepository: PaymentRepository,
  private val prescriptionRepository: PrescriptionRepository,
  private val telemedicineConsultRepository: TelemedicineConsultRepository,
  private val cxService: CxService,
  private val preferenceService: NotificationPreferenceService,
  @Value("\${squamed.portal.push.vapid-public:}") private val vapidPublicKey: String = "",
) {
  // --- Appointments ---------------------------------------------------------
  @Transactional
  fun rescheduleAppointment(
    userId: UUID,
    principal: SquamedPrincipal,
    appointmentId: UUID,
    newSlotId: UUID,
  ): PortalAppointmentView {
    val account = accountFor(userId)
    val appointment =
      appointmentRepository.findById(appointmentId).orElseThrow { IllegalArgumentException("APPOINTMENT_NOT_FOUND") }
    if (appointment.patientId != account.patientId || appointment.hospitalId != account.hospitalId) {
      throw AccessDeniedException("PORTAL_ACCESS_DENIED: appointment not yours")
    }
    if (appointment.status == "completed") throw IllegalStateException("APPOINTMENT_NOT_RESCHEDULABLE")
    val updated = schedulingService.reschedule(principal, appointment, newSlotId)
    return PortalAppointmentView(updated.id, updated.scheduledStart, updated.status, updated.appointmentType, updated.doctorId)
  }

  // --- Payments -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun payments(userId: UUID): List<Map<String, Any?>> {
    val account = accountFor(userId)
    val invoices = invoiceRepository.findByPatientId(account.hospitalId, account.patientId)
    return invoices
      .flatMap { invoice ->
        paymentRepository.findByInvoiceId(invoice.id!!).map { payment ->
          mapOf<String, Any?>(
            "id" to payment.id,
            "invoiceId" to invoice.id,
            "invoiceNumber" to invoice.invoiceNumber,
            "amountInr" to payment.amountInr,
            "method" to payment.method,
            "reference" to payment.reference,
            "status" to payment.status,
            "receivedAt" to payment.receivedAt,
          )
        }
      }.sortedByDescending { (it["receivedAt"] as? Instant) ?: Instant.EPOCH }
  }

  // --- Prescription refill requests ----------------------------------------
  @Transactional
  fun requestRefill(
    userId: UUID,
    prescriptionId: UUID,
    dto: PortalRefillDto,
  ): Map<String, Any?> {
    val account = accountFor(userId)
    val prescription =
      prescriptionRepository.findById(prescriptionId).orElseThrow { IllegalArgumentException("PRESCRIPTION_NOT_FOUND") }
    if (prescription.patientId != account.patientId) throw AccessDeniedException("PORTAL_ACCESS_DENIED: prescription not yours")
    val id =
      jdbc.queryForObject(
        """
        insert into portal.service_request (hospital_id, patient_id, request_type, reference_id, details, created_by, updated_by)
        values (?, ?, 'REFILL', ?, ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        account.hospitalId,
        account.patientId,
        prescriptionId,
        dto.notes?.trim()?.take(1000) ?: "Refill requested for ${prescription.drugName}",
        userId,
        userId,
      )!!
    return serviceRequestRow(id)
  }

  @Transactional(readOnly = true)
  fun serviceRequests(userId: UUID): List<Map<String, Any?>> {
    val account = accountFor(userId)
    return jdbc
      .queryForList(
        "select * from portal.service_request where patient_id = ? and hospital_id = ? order by created_at desc limit 100",
        account.patientId,
        account.hospitalId,
      ).map { it.toServiceRequestView() }
  }

  // --- Teleconsultation -----------------------------------------------------
  @Transactional(readOnly = true)
  fun teleconsults(userId: UUID): Map<String, Any?> {
    val account = accountFor(userId)
    val consults =
      telemedicineConsultRepository.findByPatientIdOrderByScheduledAtDesc(account.patientId).map {
        mapOf(
          "id" to it.id,
          "scheduledAt" to it.scheduledAt,
          "consultType" to it.consultType,
          "mode" to it.mode,
          "status" to it.status,
          "meetingRef" to it.meetingRef,
        )
      }
    val requests =
      jdbc
        .queryForList(
          "select * from portal.teleconsult_request where patient_id = ? and hospital_id = ? order by created_at desc limit 50",
          account.patientId,
          account.hospitalId,
        ).map { it.toTeleconsultRequestView() }
    return mapOf("consults" to consults, "requests" to requests)
  }

  @Transactional
  fun requestTeleconsult(
    userId: UUID,
    dto: PortalTeleconsultRequestDto,
  ): Map<String, Any?> {
    val account = accountFor(userId)
    val mode = dto.mode.trim().uppercase()
    if (mode !in setOf("VIDEO", "AUDIO", "CHAT")) throw IllegalArgumentException("PORTAL_TELECONSULT_MODE_INVALID")
    if (dto.reason.isBlank()) throw IllegalArgumentException("PORTAL_TELECONSULT_REASON_REQUIRED")
    val id =
      jdbc.queryForObject(
        """
        insert into portal.teleconsult_request (hospital_id, patient_id, preferred_at, mode, reason, created_by, updated_by)
        values (?, ?, ?, ?, ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        account.hospitalId,
        account.patientId,
        dto.preferredAt?.let { Timestamp.from(it) },
        mode,
        dto.reason.trim().take(600),
        userId,
        userId,
      )!!
    val rows = jdbc.queryForList("select * from portal.teleconsult_request where id = ?", id)
    return rows.first().toTeleconsultRequestView()
  }

  // --- Reminders ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun reminders(userId: UUID): List<Map<String, Any?>> {
    val account = accountFor(userId)
    return jdbc
      .queryForList(
        "select * from portal.reminder where patient_id = ? and hospital_id = ? order by remind_at asc limit 200",
        account.patientId,
        account.hospitalId,
      ).map { it.toReminderView() }
  }

  @Transactional
  fun createReminder(
    userId: UUID,
    dto: PortalReminderCreateDto,
  ): Map<String, Any?> {
    val account = accountFor(userId)
    if (dto.title.isBlank()) throw IllegalArgumentException("PORTAL_REMINDER_TITLE_REQUIRED")
    val channel = dto.channel.trim().lowercase()
    if (channel !in setOf("in_app", "sms", "whatsapp", "email")) throw IllegalArgumentException("PORTAL_REMINDER_CHANNEL_INVALID")
    val category =
      dto.category
        .trim()
        .lowercase()
        .ifEmpty { "medication" }
        .take(40)
    val id =
      jdbc.queryForObject(
        """
        insert into portal.reminder (hospital_id, patient_id, title, remind_at, channel, category, created_by, updated_by)
        values (?, ?, ?, ?, ?, ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        account.hospitalId,
        account.patientId,
        dto.title.trim().take(200),
        Timestamp.from(dto.remindAt),
        channel,
        category,
        userId,
        userId,
      )!!
    return jdbc.queryForList("select * from portal.reminder where id = ?", id).first().toReminderView()
  }

  @Transactional
  fun dismissReminder(
    userId: UUID,
    reminderId: UUID,
  ): Map<String, Any?> {
    val account = accountFor(userId)
    val updated =
      jdbc.update(
        "update portal.reminder set status = 'DISMISSED', updated_at = now(), updated_by = ?, version = version + 1 where id = ? and patient_id = ?",
        userId,
        reminderId,
        account.patientId,
      )
    if (updated == 0) throw IllegalArgumentException("PORTAL_REMINDER_NOT_FOUND")
    return jdbc.queryForList("select * from portal.reminder where id = ?", reminderId).first().toReminderView()
  }

  // --- Family / caregiver access -------------------------------------------
  @Transactional(readOnly = true)
  fun caregivers(userId: UUID): List<Map<String, Any?>> {
    val account = accountFor(userId)
    return jdbc
      .queryForList(
        "select * from portal.caregiver_access where patient_id = ? and hospital_id = ? order by created_at desc",
        account.patientId,
        account.hospitalId,
      ).map { it.toCaregiverView() }
  }

  @Transactional
  fun inviteCaregiver(
    userId: UUID,
    dto: PortalCaregiverInviteDto,
  ): Map<String, Any?> {
    val account = accountFor(userId)
    if (dto.name.isBlank() || dto.relation.isBlank()) throw IllegalArgumentException("PORTAL_CAREGIVER_FIELDS_REQUIRED")
    val level =
      dto.accessLevel
        .trim()
        .uppercase()
        .ifEmpty { "VIEW" }
    if (level !in setOf("VIEW", "FULL")) throw IllegalArgumentException("PORTAL_CAREGIVER_ACCESS_LEVEL_INVALID")
    val code =
      UUID
        .randomUUID()
        .toString()
        .replace("-", "")
        .take(8)
        .uppercase()
    val id =
      jdbc.queryForObject(
        """
        insert into portal.caregiver_access
          (hospital_id, patient_id, name, relation, phone, email, access_level, status, invite_code, created_by, updated_by)
        values (?, ?, ?, ?, ?, ?, ?, 'INVITED', ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        account.hospitalId,
        account.patientId,
        dto.name.trim().take(200),
        dto.relation.trim().take(60),
        dto.phone
          ?.trim()
          ?.take(30)
          ?.ifEmpty { null },
        dto.email
          ?.trim()
          ?.take(200)
          ?.ifEmpty { null },
        level,
        code,
        userId,
        userId,
      )!!
    return jdbc.queryForList("select * from portal.caregiver_access where id = ?", id).first().toCaregiverView()
  }

  @Transactional
  fun revokeCaregiver(
    userId: UUID,
    caregiverId: UUID,
  ): Map<String, Any?> {
    val account = accountFor(userId)
    val updated =
      jdbc.update(
        """
        update portal.caregiver_access
        set status = 'REVOKED', revoked_at = now(), updated_at = now(), updated_by = ?, version = version + 1
        where id = ? and patient_id = ? and status <> 'REVOKED'
        """.trimIndent(),
        userId,
        caregiverId,
        account.patientId,
      )
    if (updated == 0) throw IllegalArgumentException("PORTAL_CAREGIVER_NOT_FOUND")
    return jdbc.queryForList("select * from portal.caregiver_access where id = ?", caregiverId).first().toCaregiverView()
  }

  @Transactional
  fun acceptCaregiverInvite(
    userId: UUID,
    inviteCode: String,
  ): Map<String, Any?> {
    val code = inviteCode.trim().uppercase()
    val rows =
      jdbc.queryForList(
        "select * from portal.caregiver_access where invite_code = ? and status = 'INVITED'",
        code,
      )
    val row = rows.firstOrNull() ?: throw IllegalArgumentException("PORTAL_CAREGIVER_INVITE_NOT_FOUND")
    val patientId = row["patient_id"] as UUID
    val hospitalId = row["hospital_id"] as UUID
    val existing = accountRepository.findByUserId(userId)
    if (existing != null && existing.patientId != patientId) {
      throw IllegalStateException("PORTAL_CAREGIVER_ACCOUNT_CONFLICT")
    }
    if (existing == null) {
      accountRepository.save(
        PortalAccount(
          userId = userId,
          patientId = patientId,
          hospitalId = hospitalId,
        ).also { it.createdBy = userId },
      )
    }
    jdbc.update(
      """
      update portal.caregiver_access
      set caregiver_user_id = ?, status = 'ACTIVE', accepted_at = now(), updated_at = now(), updated_by = ?, version = version + 1
      where id = ?
      """.trimIndent(),
      userId,
      userId,
      row["id"],
    )
    return mapOf(
      "patientId" to patientId,
      "hospitalId" to hospitalId,
      "caregiverName" to row["name"],
      "accessLevel" to row["access_level"],
      "status" to "ACTIVE",
    )
  }

  // --- Feedback + loyalty ---------------------------------------------------
  @Transactional
  fun submitFeedback(
    userId: UUID,
    dto: PortalFeedbackDto,
  ): Map<String, Any?> {
    val account = accountFor(userId)
    val feedback = cxService.recordFeedback(account.hospitalId, account.patientId, dto.score, dto.category, dto.comment, userId)
    val points = 10
    val existing =
      jdbc
        .queryForList(
          "select id, points from portal.loyalty_account where hospital_id = ? and patient_id = ?",
          account.hospitalId,
          account.patientId,
        ).firstOrNull()
    val total =
      if (existing == null) {
        jdbc.update(
          "insert into portal.loyalty_account (hospital_id, patient_id, points, tier, created_by, updated_by) values (?, ?, ?, 'BRONZE', ?, ?)",
          account.hospitalId,
          account.patientId,
          points,
          userId,
          userId,
        )
        points
      } else {
        val newTotal = (existing["points"] as Number).toInt() + points
        jdbc.update(
          "update portal.loyalty_account set points = ?, tier = ?, updated_at = now(), updated_by = ?, version = version + 1 where id = ?",
          newTotal,
          tierFor(newTotal),
          userId,
          existing["id"],
        )
        newTotal
      }
    jdbc.update(
      "insert into portal.loyalty_ledger (hospital_id, patient_id, points, reason, reference_type, reference_id) values (?, ?, ?, ?, 'FEEDBACK', ?)",
      account.hospitalId,
      account.patientId,
      points,
      "Feedback submitted",
      feedback.id,
    )
    return mapOf(
      "feedbackId" to feedback.id,
      "score" to feedback.score,
      "category" to feedback.category,
      "status" to feedback.status,
      "pointsAwarded" to points,
      "points" to total,
      "tier" to tierFor(total),
    )
  }

  @Transactional(readOnly = true)
  fun loyalty(userId: UUID): Map<String, Any?> {
    val account = accountFor(userId)
    val row =
      jdbc
        .queryForList(
          "select points, tier from portal.loyalty_account where hospital_id = ? and patient_id = ?",
          account.hospitalId,
          account.patientId,
        ).firstOrNull()
    val points = (row?.get("points") as? Number)?.toInt() ?: 0
    val ledger =
      jdbc
        .queryForList(
          "select * from portal.loyalty_ledger where patient_id = ? and hospital_id = ? order by created_at desc limit 25",
          account.patientId,
          account.hospitalId,
        ).map { entry ->
          mapOf(
            "id" to entry["id"],
            "points" to entry["points"],
            "reason" to entry["reason"],
            "referenceType" to entry["reference_type"],
            "referenceId" to entry["reference_id"],
            "createdAt" to entry["created_at"].asInstant(),
          )
        }
    return mapOf("points" to points, "tier" to (row?.get("tier") ?: tierFor(points)), "ledger" to ledger)
  }

  private fun tierFor(points: Int): String =
    when {
      points >= 500 -> "PLATINUM"
      points >= 200 -> "GOLD"
      points >= 50 -> "SILVER"
      else -> "BRONZE"
    }

  // --- International patient desk ------------------------------------------
  @Transactional(readOnly = true)
  fun intlCases(userId: UUID): List<Map<String, Any?>> {
    val account = accountFor(userId)
    return jdbc
      .queryForList(
        "select * from cx.intl_case where patient_id = ? and hospital_id = ? order by created_at desc limit 50",
        account.patientId,
        account.hospitalId,
      ).map { row ->
        mapOf(
          "id" to row["id"],
          "country" to row["country"],
          "language" to row["language"],
          "interpreterNeeded" to row["interpreter_needed"],
          "status" to row["status"],
          "notes" to row["notes"],
          "visaSupportNeeded" to row["visa_support_needed"],
          "visaStatus" to row["visa_status"],
          "visaNotes" to row["visa_notes"],
          "translatorLanguage" to row["translator_language"],
          "translatorAssigned" to row["translator_assigned"],
          "translatorContact" to row["translator_contact"],
          "airportPickupRequired" to row["airport_pickup_required"],
          "airportPickupAt" to row["airport_pickup_at"].asInstant(),
          "airportPickupDetails" to row["airport_pickup_details"],
          "packageEstimateNeeded" to row["package_estimate_needed"],
          "packageEstimateInr" to row["package_estimate_inr"],
          "packageNotes" to row["package_notes"],
          "recordsRequested" to row["records_requested"],
          "recordsStatus" to row["records_status"],
          "recordsSharedAt" to row["records_shared_at"].asInstant(),
          "createdAt" to row["created_at"].asInstant(),
        )
      }
  }

  @Transactional
  fun openIntlCase(
    userId: UUID,
    dto: PortalIntlDeskDto,
  ): Map<String, Any?> {
    val account = accountFor(userId)
    if (dto.country.isBlank() || dto.language.isBlank()) throw IllegalArgumentException("CX_INTL_FIELDS_REQUIRED")
    val created =
      cxService.openIntlCase(
        account.hospitalId,
        account.patientId,
        dto.country,
        dto.language,
        dto.interpreterNeeded,
        null,
        dto.notes,
        userId,
        visaSupportNeeded = dto.visaSupportNeeded,
        translatorLanguage = dto.translatorLanguage,
        airportPickupRequired = dto.airportPickupRequired,
        airportPickupAt = dto.airportPickupAt,
        airportPickupDetails = dto.airportPickupDetails,
        packageEstimateNeeded = dto.packageEstimateNeeded,
        recordsRequested = dto.recordsRequested,
      )
    return mapOf(
      "id" to created.id,
      "country" to created.country,
      "language" to created.language,
      "interpreterNeeded" to created.interpreterNeeded,
      "status" to created.status,
      "notes" to created.notes,
      "visaSupportNeeded" to created.visaSupportNeeded,
      "visaStatus" to created.visaStatus,
      "translatorLanguage" to created.translatorLanguage,
      "airportPickupRequired" to created.airportPickupRequired,
      "airportPickupAt" to created.airportPickupAt,
      "airportPickupDetails" to created.airportPickupDetails,
      "packageEstimateNeeded" to created.packageEstimateNeeded,
      "recordsRequested" to created.recordsRequested,
      "recordsStatus" to created.recordsStatus,
      "createdAt" to created.createdAt,
    )
  }

  // --- Notification preference centre --------------------------------------
  @Transactional(readOnly = true)
  fun preferences(userId: UUID): List<Map<String, Any?>> {
    val account = accountFor(userId)
    return preferenceService.list(account.hospitalId, account.patientId, null)
  }

  @Transactional
  fun updatePreference(
    userId: UUID,
    dto: NotificationPreferenceUpsertDto,
  ): Map<String, Any?> {
    val account = accountFor(userId)
    return preferenceService.upsert(
      account.hospitalId,
      dto.copy(patientId = account.patientId, userId = null),
      userId,
    )
  }

  // --- Mobile / PWA metadata ------------------------------------------------
  @Transactional(readOnly = true)
  fun mobileMeta(userId: UUID): Map<String, Any?> {
    val account = accountFor(userId)
    val activeSubscriptions =
      jdbc.queryForObject(
        "select count(*) from portal.push_subscription where user_id = ? and active = true",
        Long::class.java,
        userId,
      ) ?: 0L
    val locales =
      jdbc
        .queryForList("select code, english_name, native_name, direction, coverage from portal.supported_locale where enabled = true order by sort_order")
        .map {
          mapOf(
            "code" to it["code"],
            "englishName" to it["english_name"],
            "nativeName" to it["native_name"],
            "direction" to it["direction"],
            "coverage" to it["coverage"],
          )
        }
    return mapOf(
      "appName" to "SQUAMED Patient",
      "version" to "2.0.0",
      "installable" to true,
      "offlineRoutes" to
        listOf(
          "/portal",
          "/portal/appointments",
          "/portal/reports",
          "/portal/prescriptions",
          "/portal/bills",
          "/portal/records",
          "/portal/documents",
          "/portal/passes",
          "/portal/rights",
        ),
      "lowBandwidth" to mapOf("cacheFirst" to true, "textOnlyFallback" to true, "imageQuality" to "low", "payloadBudgetKb" to 150),
      "push" to
        mapOf(
          "configured" to vapidPublicKey.isNotBlank(),
          "vapidPublicKey" to vapidPublicKey.ifBlank { null },
          "activeSubscriptions" to activeSubscriptions,
          "platforms" to
            jdbc
              .queryForList("select distinct platform from portal.push_subscription where user_id = ? and active = true", userId)
              .mapNotNull { it["platform"]?.toString() },
        ),
      "patientId" to account.patientId,
      "locales" to locales,
    )
  }

  @Transactional
  fun unsubscribePush(
    userId: UUID,
    subscriptionId: UUID,
  ): Map<String, Any?> {
    val updated = jdbc.update("delete from portal.push_subscription where id = ? and user_id = ?", subscriptionId, userId)
    if (updated == 0) throw IllegalArgumentException("PORTAL_PUSH_SUBSCRIPTION_NOT_FOUND")
    return mapOf("removed" to true)
  }

  // --- Accessibility + locale metadata -------------------------------------
  @Transactional(readOnly = true)
  fun accessibilityPages(): List<Map<String, Any?>> =
    jdbc
      .queryForList("select * from portal.a11y_page_audit order by surface, route")
      .map {
        mapOf(
          "id" to it["id"],
          "route" to it["route"],
          "surface" to it["surface"],
          "status" to it["status"],
          "checks" to it["checks"],
          "notes" to it["notes"],
          "auditedAt" to it["audited_at"].asInstant(),
        )
      }

  @Transactional(readOnly = true)
  fun accessibilityAudit(): List<Map<String, Any?>> =
    jdbc
      .queryForList("select * from portal.a11y_audit order by criterion")
      .map {
        mapOf(
          "criterion" to it["criterion"],
          "level" to it["level"],
          "title" to it["title"],
          "status" to it["status"],
          "notes" to it["notes"],
          "verifiedAt" to it["verified_at"].asInstant(),
        )
      }

  @Transactional(readOnly = true)
  fun locales(): List<Map<String, Any?>> =
    jdbc
      .queryForList("select * from portal.supported_locale where enabled = true order by sort_order")
      .map {
        mapOf(
          "code" to it["code"],
          "englishName" to it["english_name"],
          "nativeName" to it["native_name"],
          "direction" to it["direction"],
          "coverage" to it["coverage"],
        )
      }

  // --- Helpers --------------------------------------------------------------
  private fun accountFor(userId: UUID): PortalAccount {
    val account = accountRepository.findByUserId(userId) ?: throw AccessDeniedException("PORTAL_ACCOUNT_REQUIRED")
    if (account.status != "ACTIVE") throw AccessDeniedException("PORTAL_ACCOUNT_INACTIVE")
    return account
  }

  private fun serviceRequestRow(id: UUID): Map<String, Any?> =
    jdbc.queryForList("select * from portal.service_request where id = ?", id).first().toServiceRequestView()

  private fun Map<String, Any?>.toServiceRequestView(): Map<String, Any?> =
    mapOf(
      "id" to this["id"],
      "requestType" to this["request_type"],
      "referenceId" to this["reference_id"],
      "details" to this["details"],
      "status" to this["status"],
      "createdAt" to this["created_at"].asInstant(),
    )

  private fun Map<String, Any?>.toTeleconsultRequestView(): Map<String, Any?> =
    mapOf(
      "id" to this["id"],
      "preferredAt" to this["preferred_at"].asInstant(),
      "mode" to this["mode"],
      "reason" to this["reason"],
      "status" to this["status"],
      "consultId" to this["consult_id"],
      "notes" to this["notes"],
      "createdAt" to this["created_at"].asInstant(),
    )

  private fun Map<String, Any?>.toReminderView(): Map<String, Any?> =
    mapOf(
      "id" to this["id"],
      "title" to this["title"],
      "remindAt" to this["remind_at"].asInstant(),
      "channel" to this["channel"],
      "category" to this["category"],
      "status" to this["status"],
      "createdAt" to this["created_at"].asInstant(),
    )

  private fun Map<String, Any?>.toCaregiverView(): Map<String, Any?> =
    mapOf(
      "id" to this["id"],
      "name" to this["name"],
      "relation" to this["relation"],
      "phone" to this["phone"],
      "email" to this["email"],
      "accessLevel" to this["access_level"],
      "status" to this["status"],
      "inviteCode" to this["invite_code"],
      "caregiverUserId" to this["caregiver_user_id"],
      "acceptedAt" to this["accepted_at"].asInstant(),
      "revokedAt" to this["revoked_at"].asInstant(),
      "createdAt" to this["created_at"].asInstant(),
    )

  private fun Any?.asInstant(): Instant? =
    when (this) {
      is Timestamp -> toInstant()
      is OffsetDateTime -> toInstant()
      is Instant -> this
      else -> null
    }
}
