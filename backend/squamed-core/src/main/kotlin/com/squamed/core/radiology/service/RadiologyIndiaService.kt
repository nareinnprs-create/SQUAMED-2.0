package com.squamed.core.radiology.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.consent.api.ConsentCaptureDto
import com.squamed.core.consent.service.ConsentService
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.radiology.api.AerbEquipmentRequest
import com.squamed.core.radiology.api.AerbEquipmentView
import com.squamed.core.radiology.api.AerbLicenceRequest
import com.squamed.core.radiology.api.AerbLicenceView
import com.squamed.core.radiology.api.ContrastConsentDeclineRequest
import com.squamed.core.radiology.api.ContrastConsentRequest
import com.squamed.core.radiology.api.ContrastConsentSignRequest
import com.squamed.core.radiology.api.ContrastConsentView
import com.squamed.core.radiology.api.CriticalFindingCloseRequest
import com.squamed.core.radiology.api.CriticalFindingCommunicationRequest
import com.squamed.core.radiology.api.CriticalFindingCommunicationView
import com.squamed.core.radiology.api.CriticalFindingView
import com.squamed.core.radiology.api.PayoutCreateRequest
import com.squamed.core.radiology.api.PayoutStatusRequest
import com.squamed.core.radiology.api.PayoutView
import com.squamed.core.radiology.api.TeleradCredentialRequest
import com.squamed.core.radiology.api.TeleradCredentialView
import com.squamed.core.radiology.domain.AerbEquipmentRegistration
import com.squamed.core.radiology.domain.AerbLicence
import com.squamed.core.radiology.domain.ContrastConsent
import com.squamed.core.radiology.domain.CriticalFindingCommunication
import com.squamed.core.radiology.domain.TeleradiologistCredential
import com.squamed.core.radiology.domain.TeleradiologyPayout
import com.squamed.core.radiology.repository.AerbEquipmentRegistrationRepository
import com.squamed.core.radiology.repository.AerbLicenceRepository
import com.squamed.core.radiology.repository.ContrastConsentRepository
import com.squamed.core.radiology.repository.CriticalFindingCommunicationRepository
import com.squamed.core.radiology.repository.RadOrderRepository
import com.squamed.core.radiology.repository.RadiologyCriticalFindingRepository
import com.squamed.core.radiology.repository.RadiologyReportRepository
import com.squamed.core.radiology.repository.TeleradiologistCredentialRepository
import com.squamed.core.radiology.repository.TeleradiologyAssignmentRepository
import com.squamed.core.radiology.repository.TeleradiologyPayoutRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class RadiologyIndiaService(
  private val contrastConsentRepository: ContrastConsentRepository,
  private val licenceRepository: AerbLicenceRepository,
  private val equipmentRepository: AerbEquipmentRegistrationRepository,
  private val credentialRepository: TeleradiologistCredentialRepository,
  private val payoutRepository: TeleradiologyPayoutRepository,
  private val assignmentRepository: TeleradiologyAssignmentRepository,
  private val criticalFindingRepository: RadiologyCriticalFindingRepository,
  private val criticalCommunicationRepository: CriticalFindingCommunicationRepository,
  private val radOrderRepository: RadOrderRepository,
  private val reportRepository: RadiologyReportRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val hospitalRepository: HospitalRepository,
  private val consentService: ConsentService,
) {
  // -- contrast consent -----------------------------------------------------

  @Transactional(readOnly = true)
  fun contrastConsents(hospitalId: UUID?): List<ContrastConsentView> =
    contrastConsentRepository.findAllForHospital(hospitalId).map { consent ->
      val order = radOrderRepository.findById(consent.orderId).orElse(null)
      ContrastConsentView.from(consent, order?.accession)
    }

  @Transactional(readOnly = true)
  fun contrastConsentForOrder(
    orderId: UUID,
    hospitalId: UUID?,
  ): ContrastConsentView? {
    val order = radOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
    requireSameHospital(hospitalId, order.hospitalId)
    val consent = contrastConsentRepository.findByOrderId(orderId) ?: return null
    return ContrastConsentView.from(consent, order.accession)
  }

  @Transactional
  fun createContrastConsent(
    orderId: UUID,
    hospitalId: UUID?,
    dto: ContrastConsentRequest,
    actorId: UUID?,
  ): ContrastConsentView {
    val order = radOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
    requireSameHospital(hospitalId, order.hospitalId)
    val existing = contrastConsentRepository.findByOrderId(orderId)
    if (existing != null && existing.status == "SIGNED") throw IllegalStateException("CONTRAST_CONSENT_ALREADY_SIGNED")
    val consent =
      existing
        ?: ContrastConsent(
          hospitalId = order.hospitalId,
          orderId = orderId,
          patientId = order.patientId,
        ).also { it.createdBy = actorId }
    consent.contrastAgent = dto.contrastAgent
      ?.trim()
      ?.take(120)
      ?.ifEmpty { null } ?: order.contrastAgent
    consent.witnessName =
      dto.witnessName
        ?.trim()
        ?.take(200)
        ?.ifEmpty { null }
    consent.renalCheckNote =
      dto.renalCheckNote
        ?.trim()
        ?.take(400)
        ?.ifEmpty { null }
    consent.allergyScreen =
      dto.allergyScreen
        ?.trim()
        ?.take(400)
        ?.ifEmpty { null }
    consent.notes =
      dto.notes
        ?.trim()
        ?.take(600)
        ?.ifEmpty { null }
    if (!dto.signedByName.isNullOrBlank()) {
      applySignature(consent, order, dto.signedByName.trim(), dto.signatureData, actorId)
    }
    consent.updatedBy = actorId
    return ContrastConsentView.from(contrastConsentRepository.save(consent), order.accession)
  }

  @Transactional
  fun signContrastConsent(
    orderId: UUID,
    hospitalId: UUID?,
    dto: ContrastConsentSignRequest,
    actorId: UUID?,
  ): ContrastConsentView {
    val order = radOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
    requireSameHospital(hospitalId, order.hospitalId)
    val existing = contrastConsentRepository.findByOrderId(orderId)
    if (existing != null && existing.status == "SIGNED") throw IllegalStateException("CONTRAST_CONSENT_ALREADY_SIGNED")
    val consent =
      existing
        ?: ContrastConsent(
          hospitalId = order.hospitalId,
          orderId = orderId,
          patientId = order.patientId,
        ).also { it.createdBy = actorId }
    val signedByName = dto.signedByName.trim()
    if (signedByName.isEmpty()) throw IllegalArgumentException("CONTRAST_CONSENT_SIGNER_REQUIRED")
    if (!dto.witnessName.isNullOrBlank()) consent.witnessName = dto.witnessName.trim().take(200)
    if (!dto.renalCheckNote.isNullOrBlank()) consent.renalCheckNote = dto.renalCheckNote.trim().take(400)
    if (!dto.allergyScreen.isNullOrBlank()) consent.allergyScreen = dto.allergyScreen.trim().take(400)
    if (!dto.notes.isNullOrBlank()) consent.notes = dto.notes.trim().take(600)
    applySignature(consent, order, signedByName, dto.signatureData, actorId)
    consent.updatedBy = actorId
    return ContrastConsentView.from(contrastConsentRepository.save(consent), order.accession)
  }

  private fun applySignature(
    consent: ContrastConsent,
    order: com.squamed.core.radiology.domain.RadOrder,
    signedByName: String,
    signatureData: String?,
    actorId: UUID?,
  ) {
    val signature = signatureData?.trim()?.ifEmpty { null } ?: "signed:$signedByName"
    val captured =
      consentService.capture(
        ConsentCaptureDto(
          hospitalId = order.hospitalId,
          patientId = order.patientId,
          encounterId = order.encounterId,
          purpose = "treatment",
          consentType = "procedure",
          scope = "Radiology contrast consent for ${order.accession} ${order.modality} ${order.bodyPart}${consent.contrastAgent?.let { " ($it)" } ?: ""}",
          signatureData = signature,
          signedByName = signedByName,
          signatureMethod = "handwriting",
          witnessName = consent.witnessName,
        ),
        actorId ?: SYSTEM_ACTOR,
      )
    consent.consentId = captured.id
    consent.signedByName = signedByName.take(200)
    consent.status = "SIGNED"
    consent.signedAt = Instant.now()
    consent.declinedReason = null
  }

  @Transactional
  fun declineContrastConsent(
    orderId: UUID,
    hospitalId: UUID?,
    dto: ContrastConsentDeclineRequest,
    actorId: UUID?,
  ): ContrastConsentView {
    val order = radOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
    requireSameHospital(hospitalId, order.hospitalId)
    val reason = dto.reason.trim()
    if (reason.isEmpty()) throw IllegalArgumentException("CONTRAST_DECLINE_REASON_REQUIRED")
    val existing = contrastConsentRepository.findByOrderId(orderId)
    if (existing != null && existing.status == "SIGNED") throw IllegalStateException("CONTRAST_CONSENT_ALREADY_SIGNED")
    val consent =
      existing
        ?: ContrastConsent(
          hospitalId = order.hospitalId,
          orderId = orderId,
          patientId = order.patientId,
        ).also { it.createdBy = actorId }
    consent.status = "DECLINED"
    consent.declinedReason = reason.take(400)
    consent.updatedBy = actorId
    return ContrastConsentView.from(contrastConsentRepository.save(consent), order.accession)
  }

  /** Called by study completion: a contrast order cannot proceed without a signed consent. */
  fun requireContrastConsentIfNeeded(
    orderId: UUID,
    contrastRequired: Boolean,
  ) {
    if (!contrastRequired) return
    val consent = contrastConsentRepository.findByOrderId(orderId)
    if (consent == null || consent.status != "SIGNED") throw IllegalStateException("RADIOLOGY_CONTRAST_CONSENT_REQUIRED")
  }

  // -- AERB licence / equipment registration --------------------------------

  @Transactional(readOnly = true)
  fun licences(hospitalId: UUID): List<AerbLicenceView> = licenceRepository.findByHospitalIdOrderByValidUntilDesc(hospitalId).map { AerbLicenceView.from(it) }

  @Transactional
  fun createLicence(
    hospitalId: UUID,
    dto: AerbLicenceRequest,
    actorId: UUID?,
  ): AerbLicenceView {
    val licenceNo = dto.licenceNo.trim()
    val facilityName = dto.facilityName.trim()
    if (licenceNo.isEmpty() || facilityName.isEmpty()) throw IllegalArgumentException("AERB_LICENCE_FIELDS_REQUIRED")
    if (dto.issuedOn != null && dto.validUntil != null && dto.validUntil.isBefore(dto.issuedOn)) {
      throw IllegalArgumentException("AERB_LICENCE_VALIDITY_INVALID")
    }
    val status = (
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    )
    if (status !in setOf("ACTIVE", "EXPIRED", "SUSPENDED")) throw IllegalArgumentException("AERB_LICENCE_STATUS_INVALID")
    if (licenceRepository.findByHospitalIdAndLicenceNoIgnoreCase(hospitalId, licenceNo) != null) {
      throw IllegalStateException("AERB_LICENCE_EXISTS")
    }
    return AerbLicenceView.from(
      licenceRepository.save(
        AerbLicence(
          hospitalId = hospitalId,
          licenceNo = licenceNo.take(120),
          facilityName = facilityName.take(200),
          scope =
            dto.scope
              ?.trim()
              ?.take(300)
              ?.ifEmpty { null },
          issuedOn = dto.issuedOn,
          validUntil = dto.validUntil,
          status = status,
          documentRef =
            dto.documentRef
              ?.trim()
              ?.take(300)
              ?.ifEmpty { null },
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      ),
    )
  }

  @Transactional(readOnly = true)
  fun equipment(hospitalId: UUID): List<AerbEquipmentView> =
    equipmentRepository.findByHospitalIdOrderByModalityAsc(hospitalId).map { AerbEquipmentView.from(it) }

  @Transactional
  fun createEquipment(
    hospitalId: UUID,
    dto: AerbEquipmentRequest,
    actorId: UUID?,
  ): AerbEquipmentView {
    val name = dto.equipmentName.trim()
    val modality = dto.modality.trim().uppercase()
    val regNo = dto.aerbRegNo.trim()
    if (name.isEmpty() || modality.isEmpty() || regNo.isEmpty()) throw IllegalArgumentException("AERB_EQUIPMENT_FIELDS_REQUIRED")
    if (modality.length > 16) throw IllegalArgumentException("AERB_EQUIPMENT_MODALITY_INVALID")
    val licence =
      dto.licenceId?.let {
        licenceRepository.findByIdAndHospitalId(it, hospitalId) ?: throw IllegalArgumentException("AERB_LICENCE_NOT_FOUND")
      }
    val status = (
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    )
    if (status !in setOf("ACTIVE", "DECOMMISSIONED")) throw IllegalArgumentException("AERB_EQUIPMENT_STATUS_INVALID")
    if (equipmentRepository.findByHospitalIdAndAerbRegNoIgnoreCase(hospitalId, regNo) != null) {
      throw IllegalStateException("AERB_EQUIPMENT_EXISTS")
    }
    return AerbEquipmentView.from(
      equipmentRepository.save(
        AerbEquipmentRegistration(
          hospitalId = hospitalId,
          licenceId = licence?.id,
          equipmentName = name.take(150),
          modality = modality,
          model =
            dto.model
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          serialNo =
            dto.serialNo
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          aerbRegNo = regNo.take(120),
          installationDate = dto.installationDate,
          status = status,
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      ),
    )
  }

  /** AERB enforcement: active unexpired licence plus an active registered unit for the modality. */
  fun requireAerbCompliance(
    hospitalId: UUID,
    modality: String,
  ) {
    val today = LocalDate.now()
    val licences = licenceRepository.findByHospitalIdAndStatus(hospitalId, "ACTIVE")
    val validLicence = licences.any { it.validUntil == null || !it.validUntil!!.isBefore(today) }
    if (!validLicence) throw IllegalStateException("AERB_LICENCE_REQUIRED")
    val normalized = modality.trim().uppercase()
    val candidates = modalityAliases(normalized)
    val registered =
      candidates.any { candidate ->
        equipmentRepository.findByHospitalIdAndModalityAndStatus(hospitalId, candidate, "ACTIVE").isNotEmpty()
      }
    if (!registered) throw IllegalStateException("AERB_EQUIPMENT_NOT_REGISTERED: $normalized")
  }

  private fun modalityAliases(modality: String): List<String> =
    when (modality) {
      "MR" -> listOf("MR", "MRI")
      "MRI" -> listOf("MRI", "MR")
      "XR" -> listOf("XR", "DX", "CR")
      "DX", "CR" -> listOf(modality, "XR")
      else -> listOf(modality)
    }

  // -- teleradiology credentialing / payout ---------------------------------

  @Transactional(readOnly = true)
  fun credentials(hospitalId: UUID): List<TeleradCredentialView> =
    credentialRepository.findByHospitalIdOrderByRadiologistNameAsc(hospitalId).map { TeleradCredentialView.from(it) }

  @Transactional
  fun createCredential(
    hospitalId: UUID,
    dto: TeleradCredentialRequest,
    actorId: UUID?,
  ): TeleradCredentialView {
    val name = dto.radiologistName.trim()
    val regNo = dto.registrationNo.trim()
    if (name.isEmpty() || regNo.isEmpty()) throw IllegalArgumentException("TELERAD_CREDENTIAL_FIELDS_REQUIRED")
    if (dto.payoutRateInr != null && dto.payoutRateInr < BigDecimal.ZERO) throw IllegalArgumentException("TELERAD_PAYOUT_RATE_INVALID")
    val status = (
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    )
    if (status !in setOf("ACTIVE", "SUSPENDED", "EXPIRED")) throw IllegalArgumentException("TELERAD_CREDENTIAL_STATUS_INVALID")
    if (credentialRepository.findByHospitalIdAndUserIdAndRegistrationNoIgnoreCase(hospitalId, dto.userId, regNo) != null) {
      throw IllegalStateException("TELERAD_CREDENTIAL_EXISTS")
    }
    return TeleradCredentialView.from(
      credentialRepository.save(
        TeleradiologistCredential(
          hospitalId = hospitalId,
          userId = dto.userId,
          radiologistName = name.take(200),
          registrationNo = regNo.take(120),
          council =
            dto.council
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          qualification =
            dto.qualification
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          validUntil = dto.validUntil,
          status = status,
          payoutRateInr = dto.payoutRateInr,
          payoutMode =
            dto.payoutMode
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      ),
    )
  }

  @Transactional
  fun updateCredentialStatus(
    id: UUID,
    hospitalId: UUID,
    status: String,
    actorId: UUID?,
  ): TeleradCredentialView {
    val credential =
      credentialRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TELERAD_CREDENTIAL_NOT_FOUND")
    val next = status.trim().uppercase()
    if (next !in setOf("ACTIVE", "SUSPENDED", "EXPIRED")) throw IllegalArgumentException("TELERAD_CREDENTIAL_STATUS_INVALID")
    credential.status = next
    credential.updatedBy = actorId
    return TeleradCredentialView.from(credentialRepository.save(credential))
  }

  /** Called by teleradiology assignment: the assignee needs an active, unexpired credential. */
  fun requireActiveCredential(
    hospitalId: UUID,
    userId: UUID,
  ): TeleradiologistCredential {
    val today = LocalDate.now()
    return credentialRepository
      .findByHospitalIdAndUserIdOrderByValidUntilDesc(hospitalId, userId)
      .firstOrNull { it.status == "ACTIVE" && (it.validUntil == null || !it.validUntil!!.isBefore(today)) }
      ?: throw IllegalStateException("TELERAD_CREDENTIAL_REQUIRED")
  }

  @Transactional(readOnly = true)
  fun payouts(
    hospitalId: UUID?,
    status: String?,
  ): List<PayoutView> {
    val normalized = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalized != null && normalized !in setOf("PENDING", "APPROVED", "PAID", "CANCELLED")) {
      throw IllegalArgumentException("TELERAD_PAYOUT_STATUS_INVALID")
    }
    return payoutRepository.findAllForHospital(hospitalId, normalized).map { PayoutView.from(it) }
  }

  @Transactional
  fun createPayout(
    hospitalId: UUID,
    dto: PayoutCreateRequest,
    actorId: UUID?,
  ): PayoutView {
    val assignment =
      assignmentRepository.findByIdAndHospitalId(dto.assignmentId, hospitalId)
        ?: throw IllegalArgumentException("TELERAD_ASSIGNMENT_NOT_FOUND")
    if (assignment.status != "COMPLETED") throw IllegalStateException("TELERAD_ASSIGNMENT_NOT_COMPLETED")
    if (payoutRepository.findByAssignmentId(assignment.id!!) != null) throw IllegalStateException("TELERAD_PAYOUT_EXISTS")
    val credential =
      credentialRepository.findByHospitalIdAndUserIdOrderByValidUntilDesc(hospitalId, assignment.assignedTo).firstOrNull()
    val amount = dto.amountInr ?: credential?.payoutRateInr ?: throw IllegalArgumentException("TELERAD_PAYOUT_AMOUNT_REQUIRED")
    if (amount < BigDecimal.ZERO) throw IllegalArgumentException("TELERAD_PAYOUT_AMOUNT_INVALID")
    if (dto.periodStart != null && dto.periodEnd != null && dto.periodEnd.isBefore(dto.periodStart)) {
      throw IllegalArgumentException("TELERAD_PAYOUT_PERIOD_INVALID")
    }
    return PayoutView.from(
      payoutRepository.save(
        TeleradiologyPayout(
          hospitalId = hospitalId,
          assignmentId = assignment.id!!,
          credentialId = credential?.id,
          teleradiologistUserId = assignment.assignedTo,
          amountInr = amount,
          status = "PENDING",
          periodStart = dto.periodStart,
          periodEnd = dto.periodEnd,
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      ),
    )
  }

  @Transactional
  fun updatePayoutStatus(
    id: UUID,
    hospitalId: UUID,
    dto: PayoutStatusRequest,
    actorId: UUID?,
  ): PayoutView {
    val payout =
      payoutRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TELERAD_PAYOUT_NOT_FOUND")
    val next = dto.status.trim().uppercase()
    val allowed =
      when (payout.status) {
        "PENDING" -> setOf("APPROVED", "CANCELLED")
        "APPROVED" -> setOf("PAID", "CANCELLED")
        else -> emptySet()
      }
    if (next !in allowed) throw IllegalStateException("TELERAD_PAYOUT_TRANSITION_INVALID")
    val now = Instant.now()
    payout.status = next
    when (next) {
      "APPROVED" -> {
        payout.approvedBy = actorId
        payout.approvedAt = now
      }

      "PAID" -> {
        val reference = dto.paymentReference?.trim().orEmpty()
        if (reference.isEmpty()) throw IllegalArgumentException("TELERAD_PAYOUT_PAYMENT_REFERENCE_REQUIRED")
        payout.paidAt = now
        payout.paymentReference = reference.take(120)
      }
    }
    if (!dto.notes.isNullOrBlank()) payout.notes = dto.notes.trim().take(600)
    payout.updatedBy = actorId
    return PayoutView.from(payoutRepository.save(payout))
  }

  // -- closed-loop critical findings ---------------------------------------

  @Transactional(readOnly = true)
  fun criticalCommunications(
    findingId: UUID,
    hospitalId: UUID?,
  ): List<CriticalFindingCommunicationView> {
    val finding = findCriticalFinding(findingId, hospitalId)
    return criticalCommunicationRepository.findByCriticalFindingIdOrderByAttemptedAtDesc(finding.id!!).map { CriticalFindingCommunicationView.from(it) }
  }

  @Transactional
  fun addCriticalCommunication(
    findingId: UUID,
    hospitalId: UUID?,
    dto: CriticalFindingCommunicationRequest,
    actorId: UUID?,
  ): CriticalFindingCommunicationView {
    val finding = findCriticalFinding(findingId, hospitalId)
    val recipientType = dto.recipientType.trim().uppercase()
    if (recipientType !in setOf("CONSULTANT", "PATIENT", "HOD", "CMO", "OTHER")) throw IllegalArgumentException("CRITICAL_RECIPIENT_TYPE_INVALID")
    val channel = dto.channel.trim().uppercase()
    if (channel !in setOf("PHONE", "SMS", "WHATSAPP", "EMAIL", "IN_APP", "PORTAL")) throw IllegalArgumentException("CRITICAL_CHANNEL_INVALID")
    val status = (
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "NOTIFIED"
    )
    if (status !in setOf("NOTIFIED", "ACKNOWLEDGED", "FAILED")) throw IllegalArgumentException("CRITICAL_COMM_STATUS_INVALID")
    if (dto.treatingConsultantId != null) finding.treatingConsultantId = dto.treatingConsultantId
    if (recipientType == "CONSULTANT" && dto.recipientId != null && finding.treatingConsultantId == null) {
      finding.treatingConsultantId = dto.recipientId
    }
    val now = Instant.now()
    if (recipientType == "CONSULTANT" && status != "FAILED" && finding.consultantNotifiedAt == null) finding.consultantNotifiedAt = now
    if (recipientType == "PATIENT" && status != "FAILED" && finding.patientInformedAt == null) finding.patientInformedAt = now
    criticalFindingRepository.save(finding)
    val saved =
      criticalCommunicationRepository.save(
        CriticalFindingCommunication(
          hospitalId = finding.hospitalId,
          criticalFindingId = finding.id!!,
          recipientType = recipientType,
          recipientId = dto.recipientId,
          recipientName =
            dto.recipientName
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          channel = channel,
          status = status,
          message =
            dto.message
              ?.trim()
              ?.take(1000)
              ?.ifEmpty { null },
          attemptedBy = actorId,
          attemptedAt = now,
          acknowledgedAt = if (status == "ACKNOWLEDGED") now else null,
          acknowledgedBy = if (status == "ACKNOWLEDGED") actorId else null,
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return CriticalFindingCommunicationView.from(saved)
  }

  @Transactional
  fun closeCriticalFinding(
    findingId: UUID,
    hospitalId: UUID?,
    dto: CriticalFindingCloseRequest,
    actorId: UUID?,
  ): CriticalFindingView {
    val finding = findCriticalFinding(findingId, hospitalId)
    if (finding.status != "ACKNOWLEDGED") throw IllegalStateException("CRITICAL_FINDING_NOT_ACKNOWLEDGED")
    val note = dto.documentationNote.trim()
    if (note.isEmpty()) throw IllegalArgumentException("CRITICAL_DOCUMENTATION_REQUIRED")
    val comms = criticalCommunicationRepository.findByCriticalFindingIdOrderByAttemptedAtDesc(finding.id!!)
    val consultantNotified = comms.any { it.recipientType == "CONSULTANT" && it.status in setOf("NOTIFIED", "ACKNOWLEDGED") }
    val patientNotified = comms.any { it.recipientType == "PATIENT" && it.status in setOf("NOTIFIED", "ACKNOWLEDGED") }
    if (!consultantNotified) throw IllegalStateException("CRITICAL_CONSULTANT_NOT_NOTIFIED")
    if (!patientNotified) throw IllegalStateException("CRITICAL_PATIENT_NOT_INFORMED")
    if (finding.closedAt != null) throw IllegalStateException("CRITICAL_FINDING_ALREADY_CLOSED")
    finding.closedAt = Instant.now()
    finding.closedBy = actorId
    finding.documentationNote = note.take(1000)
    finding.updatedBy = actorId
    criticalFindingRepository.save(finding)
    return CriticalFindingView.from(finding)
  }

  private fun findCriticalFinding(
    id: UUID,
    hospitalId: UUID?,
  ) = criticalFindingRepository.findById(id).orElseThrow { IllegalArgumentException("CRITICAL_FINDING_NOT_FOUND") }.also {
    requireSameHospital(hospitalId, it.hospitalId)
  }

  // -- radiology report print view -----------------------------------------

  @Transactional(readOnly = true)
  fun reportPrintView(
    orderId: UUID,
    hospitalId: UUID?,
  ): Map<String, Any?> {
    val order = radOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
    requireSameHospital(hospitalId, order.hospitalId)
    val patient = patientRecordRepository.findById(order.patientId).orElse(null)
    val hospitalName = hospitalRepository.findById(order.hospitalId).orElse(null)?.name ?: ""
    val report = reportRepository.findByOrderIdOrderByReportVersionDesc(orderId).firstOrNull { it.status == "signed" }
    return mapOf(
      "orderId" to orderId,
      "accession" to order.accession,
      "modality" to order.modality,
      "bodyPart" to order.bodyPart,
      "priority" to order.priority,
      "status" to order.status,
      "orderedAt" to order.orderedAt,
      "hospitalName" to hospitalName,
      "patientName" to (patient?.let { listOfNotNull(it.firstName, it.lastName).joinToString(" ").ifBlank { it.mrn } } ?: order.patientId.toString()),
      "patientMrn" to patient?.mrn,
      "patientDob" to patient?.dateOfBirth?.toString(),
      "patientGender" to patient?.gender,
      "report" to
        report?.let {
          mapOf(
            "id" to it.id,
            "reportVersion" to it.reportVersion,
            "templateCode" to it.templateCode,
            "findings" to it.findings,
            "impression" to it.impression,
            "icdCodes" to (
              it.icdCodes
                ?.split(",")
                ?.map { c -> c.trim() }
                ?.filter { c -> c.isNotEmpty() } ?: emptyList<String>()
            ),
            "snomedCodes" to (
              it.snomedCodes
                ?.split(",")
                ?.map { c -> c.trim() }
                ?.filter { c -> c.isNotEmpty() } ?: emptyList<String>()
            ),
            "signedBy" to it.signedBy,
            "signedAt" to it.signedAt,
            "amendsReportId" to it.amendsReportId,
            "amendmentReason" to it.amendmentReason,
          )
        },
    )
  }

  companion object {
    private val SYSTEM_ACTOR = UUID.fromString("00000000-0000-0000-0000-000000000000")
  }
}
