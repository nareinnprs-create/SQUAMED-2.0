package com.squamed.core.patientaccess.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.patientaccess.api.AbhaLinkDto
import com.squamed.core.patientaccess.api.AbhaLinkRequest
import com.squamed.core.patientaccess.api.AbhaStatusRequest
import com.squamed.core.patientaccess.api.AppointmentDto
import com.squamed.core.patientaccess.api.AppointmentRequest
import com.squamed.core.patientaccess.api.AppointmentStatusRequest
import com.squamed.core.patientaccess.api.CaregiverDto
import com.squamed.core.patientaccess.api.CaregiverRequest
import com.squamed.core.patientaccess.api.ConsentPrefDto
import com.squamed.core.patientaccess.api.ConsentPrefRequest
import com.squamed.core.patientaccess.api.DocumentDto
import com.squamed.core.patientaccess.api.DocumentRequest
import com.squamed.core.patientaccess.api.DocumentStatusRequest
import com.squamed.core.patientaccess.api.GrievanceDto
import com.squamed.core.patientaccess.api.GrievanceRequest
import com.squamed.core.patientaccess.api.GrievanceStatusRequest
import com.squamed.core.patientaccess.api.PaymentDto
import com.squamed.core.patientaccess.api.PaymentRequest
import com.squamed.core.patientaccess.api.PaymentStatusRequest
import com.squamed.core.patientaccess.domain.CaregiverAccess
import com.squamed.core.patientaccess.domain.PatientAccessAbhaLink
import com.squamed.core.patientaccess.domain.PatientAppointment
import com.squamed.core.patientaccess.domain.PatientConsentPref
import com.squamed.core.patientaccess.domain.PatientDocumentAccess
import com.squamed.core.patientaccess.domain.PatientGrievance
import com.squamed.core.patientaccess.domain.PatientPayment
import com.squamed.core.patientaccess.repository.CaregiverAccessRepository
import com.squamed.core.patientaccess.repository.PatientAccessAbhaLinkRepository
import com.squamed.core.patientaccess.repository.PatientAppointmentRepository
import com.squamed.core.patientaccess.repository.PatientConsentPrefRepository
import com.squamed.core.patientaccess.repository.PatientDocumentAccessRepository
import com.squamed.core.patientaccess.repository.PatientGrievanceRepository
import com.squamed.core.patientaccess.repository.PatientPaymentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class PatientAccessService(
  private val PatientAccessAbhaLinkRepository: PatientAccessAbhaLinkRepository,
  private val appointmentRepository: PatientAppointmentRepository,
  private val paymentRepository: PatientPaymentRepository,
  private val caregiverRepository: CaregiverAccessRepository,
  private val grievanceRepository: PatientGrievanceRepository,
  private val documentRepository: PatientDocumentAccessRepository,
  private val preferenceRepository: PatientConsentPrefRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ABHA_STATUSES = setOf("LINKED", "UNLINKED", "PENDING", "FAILED")
    val APPOINTMENT_STATUSES = setOf("REQUESTED", "CONFIRMED", "CANCELLED", "COMPLETED")
    val APPOINTMENT_SOURCES = setOf("APP", "WHATSAPP", "IVR", "CALL_CENTRE")
    val PAYMENT_METHODS = setOf("UPI", "CARD", "NETBANKING", "CASH")
    val PAYMENT_STATUSES = setOf("PENDING", "PAID", "FAILED", "REFUNDED")
    val ACCESS_LEVELS = setOf("VIEW", "PAY", "BOOK")
    val CAREGIVER_STATUSES = setOf("ACTIVE", "REVOKED")
    val GRIEVANCE_CATEGORIES = setOf("CLINICAL", "BILLING", "INFRA", "STAFF", "OTHER")
    val GRIEVANCE_PRIORITIES = setOf("LOW", "MEDIUM", "HIGH")
    val GRIEVANCE_STATUSES = setOf("OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED")
    val DOCUMENT_TYPES = setOf("DISCHARGE", "REPORT", "BILL", "CONSENT", "CERTIFICATE")
    val DOCUMENT_STATUSES = setOf("AVAILABLE", "REQUESTED", "DELIVERED", "EXPIRED")
    val CHANNEL_PREFS = setOf("WHATSAPP", "SMS", "IVR", "APP")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- ABHA ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun abhaLinks(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<AbhaLinkDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ABHA_STATUSES) { "PATIENTACCESS_ABHA_STATUS_INVALID" }
    return PatientAccessAbhaLinkRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.linkStatus == st }
      .map { AbhaLinkDto.from(it) }
  }

  @Transactional
  fun createAbhaLink(
    hospitalId: UUID,
    req: AbhaLinkRequest,
  ): AbhaLinkDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATIENTACCESS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val abhaNumber = req.abhaNumber?.trim().orEmpty()
    require(abhaNumber.isNotEmpty() && abhaNumber.length <= 20) { "PATIENTACCESS_ABHA_NUMBER_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "LINKED"
    require(status in ABHA_STATUSES) { "PATIENTACCESS_ABHA_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      PatientAccessAbhaLinkRepository.save(
        PatientAccessAbhaLink(
          hospitalId = hospitalId,
          patientId = patientId,
          abhaNumber = abhaNumber,
          abhaAddress =
            req.abhaAddress
              ?.trim()
              ?.take(100)
              ?.ifEmpty { null },
          linkStatus = status,
          verifiedAt = if (status == "LINKED") now else null,
          linkedAt = if (status == "LINKED") now else null,
          notes =
            req.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ),
      )
    if (status == "LINKED") publishAbhaLinked(saved)
    return AbhaLinkDto.from(saved)
  }

  @Transactional
  fun updateAbhaStatus(
    id: UUID,
    hospitalId: UUID,
    req: AbhaStatusRequest,
  ): AbhaLinkDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ABHA_STATUSES) { "PATIENTACCESS_ABHA_STATUS_INVALID" }
    val link =
      PatientAccessAbhaLinkRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTACCESS_ABHA_NOT_FOUND")
    req.abhaAddress?.let { link.abhaAddress = it.trim().take(100).ifEmpty { null } }
    val now = Instant.now()
    val wasLinked = link.linkStatus == "LINKED"
    link.linkStatus = status
    when (status) {
      "LINKED" -> {
        if (link.linkedAt == null) link.linkedAt = now
        if (link.verifiedAt == null) link.verifiedAt = now
      }

      "UNLINKED", "FAILED" -> {
        link.linkedAt = null
      }
    }
    val saved = PatientAccessAbhaLinkRepository.save(link)
    if (status == "LINKED" && !wasLinked) publishAbhaLinked(saved)
    return AbhaLinkDto.from(saved)
  }

  private fun publishAbhaLinked(link: PatientAccessAbhaLink) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "patientaccess.abha_linked",
        occurredAt = Instant.now(),
        source = "patientaccess",
        entityType = "abha_link",
        entityId = link.id,
        hospitalId = link.hospitalId,
        payload =
          mapOf(
            "abhaLinkId" to link.id,
            "patientId" to link.patientId,
            "abhaNumber" to link.abhaNumber,
            "abhaAddress" to link.abhaAddress,
            "status" to link.linkStatus,
            "location" to "PATIENT_ACCESS",
          ),
      ),
    )
  }

  // --- Appointments --------------------------------------------------------
  @Transactional(readOnly = true)
  fun appointments(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    from: LocalDate?,
    to: LocalDate?,
  ): List<AppointmentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in APPOINTMENT_STATUSES) { "PATIENTACCESS_APPOINTMENT_STATUS_INVALID" }
    return appointmentRepository
      .findByHospitalIdOrderByAppointmentDateDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { from == null || !it.appointmentDate.isBefore(from) }
      .filter { to == null || !it.appointmentDate.isAfter(to) }
      .map { AppointmentDto.from(it) }
  }

  @Transactional
  fun createAppointment(
    hospitalId: UUID,
    req: AppointmentRequest,
  ): AppointmentDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATIENTACCESS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val department = req.department?.trim().orEmpty()
    require(department.isNotEmpty() && department.length <= 120) { "PATIENTACCESS_APPOINTMENT_DEPARTMENT_INVALID" }
    val date = req.appointmentDate ?: throw IllegalArgumentException("PATIENTACCESS_APPOINTMENT_DATE_REQUIRED")
    val source =
      req.source
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "APP"
    require(source in APPOINTMENT_SOURCES) { "PATIENTACCESS_APPOINTMENT_SOURCE_INVALID" }
    val saved =
      appointmentRepository.save(
        PatientAppointment(
          hospitalId = hospitalId,
          patientId = patientId,
          department = department,
          doctorName =
            req.doctorName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          appointmentDate = date,
          slot =
            req.slot
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          status = "REQUESTED",
          source = source,
          notes =
            req.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ),
      )
    return AppointmentDto.from(saved)
  }

  @Transactional
  fun updateAppointmentStatus(
    id: UUID,
    hospitalId: UUID,
    req: AppointmentStatusRequest,
  ): AppointmentDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in APPOINTMENT_STATUSES) { "PATIENTACCESS_APPOINTMENT_STATUS_INVALID" }
    val appointment =
      appointmentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTACCESS_APPOINTMENT_NOT_FOUND")
    appointment.status = status
    return AppointmentDto.from(appointmentRepository.save(appointment))
  }

  // --- Payments ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun payments(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PaymentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PAYMENT_STATUSES) { "PATIENTACCESS_PAYMENT_STATUS_INVALID" }
    return paymentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PaymentDto.from(it) }
  }

  @Transactional
  fun createPayment(
    hospitalId: UUID,
    req: PaymentRequest,
  ): PaymentDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATIENTACCESS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val amount = req.amountInr ?: throw IllegalArgumentException("PATIENTACCESS_PAYMENT_AMOUNT_REQUIRED")
    require(amount >= BigDecimal.ZERO) { "PATIENTACCESS_PAYMENT_AMOUNT_INVALID" }
    val method =
      req.method
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(method in PAYMENT_METHODS) { "PATIENTACCESS_PAYMENT_METHOD_INVALID" }
    val saved =
      paymentRepository.save(
        PatientPayment(
          hospitalId = hospitalId,
          patientId = patientId,
          invoiceId = req.invoiceId,
          amountInr = amount,
          method = method,
          upiIntentReference = if (method == "UPI") "UPI-${UUID.randomUUID()}" else null,
          status = "PENDING",
          notes =
            req.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ),
      )
    return PaymentDto.from(saved)
  }

  @Transactional
  fun updatePaymentStatus(
    id: UUID,
    hospitalId: UUID,
    req: PaymentStatusRequest,
  ): PaymentDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PAYMENT_STATUSES) { "PATIENTACCESS_PAYMENT_STATUS_INVALID" }
    val payment =
      paymentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTACCESS_PAYMENT_NOT_FOUND")
    payment.status = status
    payment.paidAt =
      when (status) {
        "PAID" -> req.paidAt ?: Instant.now()
        else -> req.paidAt
      }
    return PaymentDto.from(paymentRepository.save(payment))
  }

  // --- Caregivers ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun caregivers(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<CaregiverDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CAREGIVER_STATUSES) { "PATIENTACCESS_CAREGIVER_STATUS_INVALID" }
    return caregiverRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { CaregiverDto.from(it) }
  }

  @Transactional
  fun createCaregiver(
    hospitalId: UUID,
    req: CaregiverRequest,
  ): CaregiverDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATIENTACCESS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val name = req.caregiverName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "PATIENTACCESS_CAREGIVER_NAME_INVALID" }
    val relation = req.relation?.trim().orEmpty()
    require(relation.isNotEmpty() && relation.length <= 60) { "PATIENTACCESS_CAREGIVER_RELATION_INVALID" }
    val phone = req.phone?.trim().orEmpty()
    require(phone.isNotEmpty() && phone.length <= 20) { "PATIENTACCESS_CAREGIVER_PHONE_INVALID" }
    val level =
      req.accessLevel
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "VIEW"
    require(level in ACCESS_LEVELS) { "PATIENTACCESS_CAREGIVER_ACCESS_LEVEL_INVALID" }
    val saved =
      caregiverRepository.save(
        CaregiverAccess(
          hospitalId = hospitalId,
          patientId = patientId,
          caregiverName = name,
          relation = relation,
          phone = phone,
          accessLevel = level,
          status = "ACTIVE",
          consentRecorded = req.consentRecorded ?: false,
          grantedAt = Instant.now(),
          notes =
            req.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ),
      )
    return CaregiverDto.from(saved)
  }

  @Transactional
  fun revokeCaregiver(
    id: UUID,
    hospitalId: UUID,
  ): CaregiverDto {
    val caregiver =
      caregiverRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTACCESS_CAREGIVER_NOT_FOUND")
    if (caregiver.status != "REVOKED") {
      caregiver.status = "REVOKED"
      caregiver.revokedAt = Instant.now()
    }
    return CaregiverDto.from(caregiverRepository.save(caregiver))
  }

  // --- Grievances ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun grievances(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
    category: String?,
  ): List<GrievanceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in GRIEVANCE_STATUSES) { "PATIENTACCESS_GRIEVANCE_STATUS_INVALID" }
    val cat = category?.trim()?.uppercase()?.ifEmpty { null }
    if (cat != null) require(cat in GRIEVANCE_CATEGORIES) { "PATIENTACCESS_GRIEVANCE_CATEGORY_INVALID" }
    return grievanceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .filter { cat == null || it.category == cat }
      .map { GrievanceDto.from(it) }
  }

  @Transactional
  fun createGrievance(
    hospitalId: UUID,
    req: GrievanceRequest,
  ): GrievanceDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val category =
      req.category
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(category in GRIEVANCE_CATEGORIES) { "PATIENTACCESS_GRIEVANCE_CATEGORY_INVALID" }
    val subject = req.subject?.trim().orEmpty()
    require(subject.isNotEmpty() && subject.length <= 200) { "PATIENTACCESS_GRIEVANCE_SUBJECT_INVALID" }
    val description = req.description?.trim().orEmpty()
    require(description.isNotEmpty()) { "PATIENTACCESS_GRIEVANCE_DESCRIPTION_REQUIRED" }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "MEDIUM"
    require(priority in GRIEVANCE_PRIORITIES) { "PATIENTACCESS_GRIEVANCE_PRIORITY_INVALID" }
    val saved =
      grievanceRepository.save(
        PatientGrievance(
          hospitalId = hospitalId,
          patientId = req.patientId,
          category = category,
          subject = subject,
          description = description,
          priority = priority,
          status = "OPEN",
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "patientaccess.grievance_opened",
        occurredAt = Instant.now(),
        source = "patientaccess",
        entityType = "patient_grievance",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "grievanceId" to saved.id,
            "patientId" to saved.patientId,
            "category" to saved.category,
            "priority" to saved.priority,
            "status" to saved.status,
            "location" to "PATIENT_ACCESS",
          ),
      ),
    )
    return GrievanceDto.from(saved)
  }

  @Transactional
  fun updateGrievanceStatus(
    id: UUID,
    hospitalId: UUID,
    req: GrievanceStatusRequest,
  ): GrievanceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in GRIEVANCE_STATUSES) { "PATIENTACCESS_GRIEVANCE_STATUS_INVALID" }
    val grievance =
      grievanceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTACCESS_GRIEVANCE_NOT_FOUND")
    grievance.status = status
    req.assignedTo?.let { grievance.assignedTo = it }
    req.resolutionNotes?.let { grievance.resolutionNotes = it.trim().take(1000).ifEmpty { null } }
    grievance.resolvedAt =
      if (status == "RESOLVED" || status == "CLOSED") {
        grievance.resolvedAt ?: Instant.now()
      } else {
        null
      }
    return GrievanceDto.from(grievanceRepository.save(grievance))
  }

  // --- Documents -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun documents(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DocumentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DOCUMENT_STATUSES) { "PATIENTACCESS_DOCUMENT_STATUS_INVALID" }
    return documentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DocumentDto.from(it) }
  }

  @Transactional
  fun createDocument(
    hospitalId: UUID,
    req: DocumentRequest,
  ): DocumentDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATIENTACCESS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val type =
      req.documentType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in DOCUMENT_TYPES) { "PATIENTACCESS_DOCUMENT_TYPE_INVALID" }
    val reference = req.documentReference?.trim().orEmpty()
    require(reference.isNotEmpty() && reference.length <= 160) { "PATIENTACCESS_DOCUMENT_REFERENCE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "AVAILABLE"
    require(status in DOCUMENT_STATUSES) { "PATIENTACCESS_DOCUMENT_STATUS_INVALID" }
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "PATIENTACCESS_LANGUAGE_INVALID" }
    val now = Instant.now()
    val saved =
      documentRepository.save(
        PatientDocumentAccess(
          hospitalId = hospitalId,
          patientId = patientId,
          documentType = type,
          documentReference = reference,
          status = status,
          requestedAt = if (status == "REQUESTED" || status == "DELIVERED") now else null,
          deliveredAt = if (status == "DELIVERED") now else null,
          languageCode = language,
          notes =
            req.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ),
      )
    return DocumentDto.from(saved)
  }

  @Transactional
  fun updateDocumentStatus(
    id: UUID,
    hospitalId: UUID,
    req: DocumentStatusRequest,
  ): DocumentDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DOCUMENT_STATUSES) { "PATIENTACCESS_DOCUMENT_STATUS_INVALID" }
    val document =
      documentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTACCESS_DOCUMENT_NOT_FOUND")
    document.status = status
    if (status == "REQUESTED" && document.requestedAt == null) document.requestedAt = Instant.now()
    if (status == "DELIVERED") document.deliveredAt = req.deliveredAt ?: Instant.now()
    if (req.deliveredAt != null && status != "DELIVERED") document.deliveredAt = req.deliveredAt
    req.languageCode?.let {
      val language = it.trim().lowercase()
      require(LANGUAGE_PATTERN.matches(language)) { "PATIENTACCESS_LANGUAGE_INVALID" }
      document.languageCode = language
    }
    return DocumentDto.from(documentRepository.save(document))
  }

  // --- Preferences ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun preferences(
    hospitalId: UUID,
    patientId: UUID?,
  ): List<ConsentPrefDto> =
    if (patientId != null) {
      listOfNotNull(preferenceRepository.findByHospitalIdAndPatientId(hospitalId, patientId)).map { ConsentPrefDto.from(it) }
    } else {
      preferenceRepository.findByHospitalIdOrderByUpdatedAtDesc(hospitalId).map { ConsentPrefDto.from(it) }
    }

  @Transactional
  fun upsertPreference(
    hospitalId: UUID,
    req: ConsentPrefRequest,
  ): ConsentPrefDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATIENTACCESS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val existing = preferenceRepository.findByHospitalIdAndPatientId(hospitalId, patientId)
    val pref = existing ?: PatientConsentPref(hospitalId = hospitalId, patientId = patientId)
    req.languageCode?.let {
      val language = it.trim().lowercase()
      require(LANGUAGE_PATTERN.matches(language)) { "PATIENTACCESS_LANGUAGE_INVALID" }
      pref.languageCode = language
    }
    req.channelPref?.let {
      val channel = it.trim().uppercase()
      require(channel in CHANNEL_PREFS) { "PATIENTACCESS_CHANNEL_INVALID" }
      pref.channelPref = channel
    }
    req.dataSharingConsent?.let { pref.dataSharingConsent = it }
    req.marketingConsent?.let { pref.marketingConsent = it }
    return ConsentPrefDto.from(preferenceRepository.save(pref))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val abha = PatientAccessAbhaLinkRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val appointments = appointmentRepository.findByHospitalIdOrderByAppointmentDateDesc(hospitalId)
    val caregivers = caregiverRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val grievances = grievanceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val documents = documentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "linkedAbha" to abha.count { it.linkStatus == "LINKED" },
      "confirmedAppointments" to appointments.count { it.status == "CONFIRMED" },
      "pendingPayments" to paymentRepository.countByHospitalIdAndStatus(hospitalId, "PENDING"),
      "activeCaregivers" to caregivers.count { it.status == "ACTIVE" },
      "openGrievances" to grievances.count { it.status == "OPEN" || it.status == "IN_PROGRESS" },
      "availableDocuments" to documents.count { it.status == "AVAILABLE" || it.status == "DELIVERED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("PATIENTACCESS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "PATIENTACCESS_PATIENT_NOT_FOUND" }
    return patient
  }
}
