package com.squamed.core.receptionqueue.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.encounter.repository.ClinicalNoteRepository
import com.squamed.core.encounter.repository.DiagnosisRepository
import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.encounter.repository.OrderEntryRepository
import com.squamed.core.encounter.repository.PrescriptionRepository
import com.squamed.core.hospitalconfig.repository.DepartmentRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.identity.domain.UserStatus
import com.squamed.core.identity.repository.UserAccountRepository
import com.squamed.core.identity.repository.UserProfileRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientIdentifierRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.receptionqueue.api.ExternalReferralDto
import com.squamed.core.receptionqueue.api.OpdCasePaperDto
import com.squamed.core.receptionqueue.api.OpdCasePaperSaveDto
import com.squamed.core.receptionqueue.api.OpdOptionDepartmentDto
import com.squamed.core.receptionqueue.api.OpdOptionDoctorDto
import com.squamed.core.receptionqueue.api.OpdOptionsView
import com.squamed.core.receptionqueue.api.PrintableCasePaperView
import com.squamed.core.receptionqueue.api.PrintableDiagnosisView
import com.squamed.core.receptionqueue.api.PrintableDoctorView
import com.squamed.core.receptionqueue.api.PrintableDocumentView
import com.squamed.core.receptionqueue.api.PrintableHospitalView
import com.squamed.core.receptionqueue.api.PrintableInvestigationView
import com.squamed.core.receptionqueue.api.PrintablePatientView
import com.squamed.core.receptionqueue.api.PrintablePrescriptionView
import com.squamed.core.receptionqueue.api.PrintableQueueView
import com.squamed.core.receptionqueue.api.PrintableReceiptView
import com.squamed.core.receptionqueue.api.PrintableVisitView
import com.squamed.core.receptionqueue.api.VisitingConsultantView
import com.squamed.core.receptionqueue.domain.OpdCasePaper
import com.squamed.core.receptionqueue.domain.VisitRegistration
import com.squamed.core.receptionqueue.repository.ConsultReceiptRepository
import com.squamed.core.receptionqueue.repository.ExternalReferralRepository
import com.squamed.core.receptionqueue.repository.OpdCasePaperRepository
import com.squamed.core.receptionqueue.repository.QueueEntryRepository
import com.squamed.core.receptionqueue.repository.VisitRegistrationRepository
import com.squamed.core.receptionqueue.repository.VisitingConsultantRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.util.UUID

/** Printable Indian OPD documents, case paper persistence and picker options. */
@Service
class OpdDocumentService(
  private val visitRegistrationRepository: VisitRegistrationRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val patientIdentifierRepository: PatientIdentifierRepository,
  private val hospitalRepository: HospitalRepository,
  private val departmentRepository: DepartmentRepository,
  private val userAccountRepository: UserAccountRepository,
  private val userProfileRepository: UserProfileRepository,
  private val queueEntryRepository: QueueEntryRepository,
  private val consultReceiptRepository: ConsultReceiptRepository,
  private val opdCasePaperRepository: OpdCasePaperRepository,
  private val encounterRepository: EncounterRepository,
  private val diagnosisRepository: DiagnosisRepository,
  private val prescriptionRepository: PrescriptionRepository,
  private val orderEntryRepository: OrderEntryRepository,
  private val clinicalNoteRepository: ClinicalNoteRepository,
  private val externalReferralRepository: ExternalReferralRepository,
  private val visitingConsultantRepository: VisitingConsultantRepository,
) {
  companion object {
    private val PRINT_TYPES =
      setOf(
        "opd-slip",
        "registration-slip",
        "case-paper",
        "case-sheet",
        "consultation-receipt",
        "investigation-slip",
        "prescription-slip",
      )
    private val doctorRoles = setOf("DOCTOR", "SURGEON", "ANAESTHESIOLOGIST", "RADIOLOGIST", "PATHOLOGIST", "CMO")
  }

  @Transactional(readOnly = true)
  fun options(hospitalId: UUID): OpdOptionsView {
    val departmentNames = departmentRepository.findByHospitalId(hospitalId).associate { it.id to it.name }
    val departments =
      departmentRepository
        .findByHospitalId(hospitalId)
        .filter { it.status.equals("active", ignoreCase = true) }
        .sortedBy { it.name.lowercase() }
        .mapNotNull { dept ->
          dept.id?.let {
            OpdOptionDepartmentDto(id = it, name = dept.name, code = dept.code, type = dept.type)
          }
        }
    val doctors =
      userAccountRepository
        .findByStatus(UserStatus.ACTIVE)
        .mapNotNull { user ->
          val id = user.id ?: return@mapNotNull null
          val roles =
            userAccountRepository
              .findActiveRolesForUser(id)
              .filter { it.hospitalId == null || it.hospitalId == hospitalId }
              .map { it.role.name }
              .distinct()
          if (roles.none { it in doctorRoles || it.contains("DOCTOR") }) return@mapNotNull null
          val profile = userProfileRepository.findByUserId(id).orElse(null)
          OpdOptionDoctorDto(
            id = id,
            name = profile?.effectiveDisplayName ?: user.email,
            email = user.email,
            registrationNumber = profile?.registrationNumber,
            qualification = profile?.qualification,
          )
        }.sortedBy { it.name.lowercase() }
    val visiting =
      visitingConsultantRepository
        .findByHospitalIdOrderByFullNameAsc(hospitalId)
        .filter { it.active }
        .map { VisitingConsultantView.from(it, departmentNames[it.departmentId]) }
    return OpdOptionsView(departments = departments, doctors = doctors, visitingConsultants = visiting)
  }

  @Transactional(readOnly = true)
  fun getCasePaper(
    visitId: UUID,
    hospitalId: UUID,
  ): OpdCasePaperDto {
    val visit = findVisit(visitId, hospitalId)
    val hId = visit.hospitalId ?: throw IllegalStateException("VISIT_HOSPITAL_MISSING")
    val existing = opdCasePaperRepository.findByHospitalIdAndVisitId(hId, visitId)
    return existing?.let { OpdCasePaperDto.from(it) }
      ?: OpdCasePaperDto(
        hospitalId = hId,
        visitId = visitId,
        patientId = visit.patientId,
        doctorId = visit.doctorId,
        departmentId = visit.departmentId,
      )
  }

  @Transactional
  fun saveCasePaper(
    visitId: UUID,
    dto: OpdCasePaperSaveDto,
    hospitalId: UUID,
    actorId: UUID?,
  ): OpdCasePaperDto {
    val visit = findVisit(visitId, hospitalId)
    val hId = visit.hospitalId ?: throw IllegalStateException("VISIT_HOSPITAL_MISSING")
    val existing = opdCasePaperRepository.findByHospitalIdAndVisitId(hId, visitId)
    val paper =
      existing
        ?: OpdCasePaper(
          hospitalId = hId,
          visitId = visitId,
          patientId = visit.patientId,
          doctorId = visit.doctorId,
          departmentId = visit.departmentId,
        ).also { it.createdBy = actorId }
    dto.doctorId?.let { paper.doctorId = it }
    dto.departmentId?.let { paper.departmentId = it }
    paper.chiefComplaint = dto.chiefComplaint?.trim()?.ifEmpty { null } ?: paper.chiefComplaint.takeIf { dto.chiefComplaint == null }
    paper.history = dto.history?.trim()?.ifEmpty { null } ?: paper.history.takeIf { dto.history == null }
    paper.examination = dto.examination?.trim()?.ifEmpty { null } ?: paper.examination.takeIf { dto.examination == null }
    paper.diagnosis = dto.diagnosis?.trim()?.ifEmpty { null } ?: paper.diagnosis.takeIf { dto.diagnosis == null }
    paper.advice = dto.advice?.trim()?.ifEmpty { null } ?: paper.advice.takeIf { dto.advice == null }
    paper.investigations = dto.investigations?.trim()?.ifEmpty { null } ?: paper.investigations.takeIf { dto.investigations == null }
    dto.followUpDate?.let { paper.followUpDate = it }
    paper.followUpInstructions =
      dto.followUpInstructions?.trim()?.ifEmpty { null } ?: paper.followUpInstructions.takeIf { dto.followUpInstructions == null }
    paper.notes = dto.notes?.trim()?.ifEmpty { null } ?: paper.notes.takeIf { dto.notes == null }
    paper.updatedBy = actorId
    return OpdCasePaperDto.from(opdCasePaperRepository.save(paper))
  }

  @Transactional(readOnly = true)
  fun buildPrintable(
    visitId: UUID,
    documentType: String,
    hospitalId: UUID,
    receiptId: UUID? = null,
  ): PrintableDocumentView {
    val type = documentType.trim().lowercase()
    if (type !in PRINT_TYPES) throw IllegalArgumentException("PRINT_DOCUMENT_TYPE_INVALID")
    val visit = findVisit(visitId, hospitalId)
    val hId = visit.hospitalId ?: throw IllegalStateException("VISIT_HOSPITAL_MISSING")
    val patient =
      patientRecordRepository.findById(visit.patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    val hospital = hospitalRepository.findById(hId).orElse(null)
    val department = visit.departmentId?.let { departmentRepository.findById(it).orElse(null) }
    val profile = visit.doctorId?.let { userProfileRepository.findByUserId(it).orElse(null) }
    val doctor =
      PrintableDoctorView(
        id = visit.doctorId,
        name = profile?.effectiveDisplayName ?: if (visit.doctorId != null) "Doctor" else "Duty Medical Officer",
        registrationNumber = profile?.registrationNumber,
        qualification = profile?.qualification,
        departmentName = department?.name,
      )
    val paper = opdCasePaperRepository.findByHospitalIdAndVisitId(hId, visitId)
    val encounter = encounterRepository.findByVisitId(visitId).maxByOrNull { it.createdAt ?: Instant.EPOCH }
    val diagnoses =
      encounter?.id?.let { diagnosisRepository.findByEncounterIdAndIsActiveTrue(it) }.orEmpty().map {
        PrintableDiagnosisView(
          code = it.code,
          system = it.system,
          name = it.name,
          type = it.type,
          notes = it.notes,
        )
      }
    val prescriptions =
      encounter?.id?.let { prescriptionRepository.findByEncounterId(it) }.orEmpty().map {
        PrintablePrescriptionView(
          drugName = it.drugName,
          strength = it.strength,
          form = it.form,
          dose = it.dose,
          frequency = it.frequency,
          frequencyCode = it.frequencyCode,
          route = it.route,
          duration = it.duration,
          instructions = it.instructions,
          quantity = it.quantity,
          isPrn = it.isPrn,
          status = it.status,
        )
      }
    val investigations =
      encounter?.id?.let { orderEntryRepository.findByEncounterId(it) }.orEmpty().map {
        PrintableInvestigationView(
          orderType = it.orderType,
          orderCode = it.orderCode,
          orderName = it.orderName,
          status = it.status,
          priority = it.priority,
          instructions = it.instructions,
          orderedAt = it.orderedAt,
        )
      }
    val latestNote =
      encounter?.id?.let { clinicalNoteRepository.findByEncounterId(it).maxByOrNull { note -> note.createdAt ?: Instant.EPOCH } }
    val queueEntry = queueEntryRepository.findTopByVisitId(visitId)
    val queue =
      queueEntry?.let {
        PrintableQueueView(
          tokenNumber = it.tokenNumber,
          queueType = it.queueType,
          queueDate = it.queueDate,
          status = it.status,
          qrPayload = "SQM:${it.hospitalId}:${it.queueType}:${it.tokenNumber}:${it.queueDate}",
        )
      }
    val receipts = consultReceiptRepository.findByVisitId(hId, visitId)
    val receipt =
      if (type == "consultation-receipt") {
        val selected =
          if (receiptId != null) {
            receipts.firstOrNull { it.id == receiptId }
          } else {
            receipts.filter { it.status == "issued" }.maxByOrNull { it.issuedAt }
              ?: receipts.maxByOrNull { it.issuedAt }
          } ?: throw IllegalArgumentException("CONSULT_RECEIPT_NOT_FOUND")
        PrintableReceiptView(
          receiptNumber = selected.receiptNumber,
          amountInr = selected.amountInr,
          mode = selected.mode,
          status = selected.status,
          issuedAt = selected.issuedAt,
        )
      } else {
        null
      }
    val advice = paper?.advice ?: latestNote?.plan ?: latestNote?.assessment
    val title =
      when (type) {
        "opd-slip" -> "OPD Slip"
        "registration-slip" -> "Registration Slip"
        "case-paper" -> "OPD Case Paper"
        "case-sheet" -> "OPD Case Sheet"
        "consultation-receipt" -> "Consultation Receipt"
        "investigation-slip" -> "Investigation Slip"
        else -> "Prescription Slip"
      }
    val keyPart =
      when {
        receipt != null -> receipt.receiptNumber
        else -> visit.visitNumber
      }
    val barcodeValue = "SQM-${type.uppercase()}:${hospital?.code.orEmpty()}:$keyPart:${patient.mrn}"
    return PrintableDocumentView(
      documentType = type,
      title = title,
      hospital =
        hospital?.let {
          PrintableHospitalView(
            id = it.id,
            name = it.name,
            code = it.code,
            legalName = it.legalName,
            addressLine1 = it.addressLine1,
            addressLine2 = it.addressLine2,
            city = it.city,
            region = it.region,
            country = it.country,
            postalCode = it.postalCode,
            phone = it.phone,
            email = it.email,
            licenseNumber = it.licenseNumber,
          )
        },
      patient = patientView(patient),
      doctor = doctor,
      visit =
        PrintableVisitView(
          id = visit.id,
          visitNumber = visit.visitNumber,
          visitType = visit.visitType,
          caseType = visit.caseType,
          status = visit.status,
          priority = visit.priority,
          reason = visit.reason,
          registeredAt = visit.registeredAt,
          createdAt = visit.createdAt,
          feeWaived = visit.feeWaived,
          consultationFeeInr = visit.consultationFeeInr,
          casePaperFeeInr = visit.casePaperFeeInr,
          totalFeeInr = visit.totalFeeInr,
        ),
      queue = queue,
      receipt = receipt,
      casePaper =
        PrintableCasePaperView(
          chiefComplaint = paper?.chiefComplaint ?: encounter?.chiefComplaint,
          history = paper?.history,
          examination = paper?.examination,
          diagnosis = paper?.diagnosis,
          advice = advice,
          investigations = paper?.investigations,
          followUpDate = paper?.followUpDate,
          followUpInstructions = paper?.followUpInstructions,
        ),
      diagnoses = diagnoses,
      prescriptions = prescriptions,
      investigations = investigations,
      advice = advice,
      followUpDate = paper?.followUpDate,
      followUpInstructions = paper?.followUpInstructions,
      barcodeValue = barcodeValue,
      qrPayload = barcodeValue,
      printedAt = Instant.now(),
    )
  }

  @Transactional(readOnly = true)
  fun buildReferralPrint(
    referralId: UUID,
    hospitalId: UUID,
  ): PrintableDocumentView {
    val referral =
      externalReferralRepository.findByIdAndHospitalId(referralId, hospitalId)
        ?: throw IllegalArgumentException("EXTERNAL_REFERRAL_NOT_FOUND")
    val patient =
      patientRecordRepository.findById(referral.patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    val hospital = hospitalRepository.findById(referral.hospitalId).orElse(null)
    val department = referral.referredToDepartmentId?.let { departmentRepository.findById(it).orElse(null) }
    val visitNumber = referral.visitId?.let { visitRegistrationRepository.findById(it).orElse(null)?.visitNumber }
    val barcodeValue =
      "SQM-REFERRAL:${hospital?.code.orEmpty()}:${referral.referralNumber}:${patient.mrn}"
    return PrintableDocumentView(
      documentType = "referral-letter",
      title = "External Referral Letter",
      hospital =
        hospital?.let {
          PrintableHospitalView(
            id = it.id,
            name = it.name,
            code = it.code,
            legalName = it.legalName,
            addressLine1 = it.addressLine1,
            addressLine2 = it.addressLine2,
            city = it.city,
            region = it.region,
            country = it.country,
            postalCode = it.postalCode,
            phone = it.phone,
            email = it.email,
            licenseNumber = it.licenseNumber,
          )
        },
      patient = patientView(patient),
      doctor =
        PrintableDoctorView(
          name = referral.referringDoctorName,
          registrationNumber = referral.referringDoctorRegistration,
          departmentName = referral.referringHospital,
        ),
      casePaper =
        PrintableCasePaperView(
          diagnosis = referral.diagnosis,
          advice = referral.reason,
          investigations = referral.referralLetter,
        ),
      advice = referral.reason,
      referral =
        ExternalReferralDto.from(
          entity = referral,
          patientName = fullName(patient),
          patientMrn = patient.mrn,
          visitNumber = visitNumber,
          departmentName = department?.name,
        ),
      barcodeValue = barcodeValue,
      qrPayload = barcodeValue,
      printedAt = Instant.now(),
    )
  }

  private fun findVisit(
    visitId: UUID,
    hospitalId: UUID,
  ): VisitRegistration {
    val visit =
      visitRegistrationRepository.findById(visitId).orElseThrow { IllegalArgumentException("VISIT_NOT_FOUND") }
    requireSameHospital(hospitalId, visit.hospitalId)
    return visit
  }

  private fun patientView(patient: PatientRecord): PrintablePatientView {
    val age =
      patient.ageYears ?: runCatching {
        Period.between(patient.dateOfBirth, LocalDate.now()).years.coerceAtLeast(0)
      }.getOrDefault(0)
    val address =
      listOfNotNull(
        patient.addressLine1,
        patient.addressLine2,
        patient.city,
        patient.postalCode,
      ).filter { it.isNotBlank() }.joinToString(", ").ifEmpty { null }
    val identifiers =
      patient.id?.let { patientIdentifierRepository.findByPatientId(it) }.orEmpty().map {
        "${it.idType}: ${it.idValue}"
      }
    return PrintablePatientView(
      id = patient.id,
      mrn = patient.mrn,
      name = fullName(patient),
      firstName = patient.firstName,
      lastName = patient.lastName,
      dateOfBirth = patient.dateOfBirth,
      ageYears = age,
      gender = patient.gender,
      phone = patient.phone,
      address = address,
      city = patient.city,
      qid = patient.qid,
      bloodGroup = patient.bloodGroup,
      fatherName = patient.fatherName,
      spouseName = patient.spouseName,
      identifiers = identifiers,
    )
  }

  private fun fullName(patient: PatientRecord): String =
    listOfNotNull(patient.title, patient.firstName, patient.middleName, patient.lastName)
      .filter { it.isNotBlank() }
      .joinToString(" ")
      .ifBlank { patient.mrn }
}
