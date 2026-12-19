package com.squamed.core.clinicalsafety.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.clinicalsafety.api.AgeEstimationCreateDto
import com.squamed.core.clinicalsafety.api.AgeEstimationView
import com.squamed.core.clinicalsafety.api.DamaConsentCreateDto
import com.squamed.core.clinicalsafety.api.DamaConsentView
import com.squamed.core.clinicalsafety.api.DeathSummaryCreateDto
import com.squamed.core.clinicalsafety.api.DeathSummaryView
import com.squamed.core.clinicalsafety.api.NabhIndicatorView
import com.squamed.core.clinicalsafety.api.OutcomeEventCreateDto
import com.squamed.core.clinicalsafety.api.OutcomeEventView
import com.squamed.core.clinicalsafety.api.ReferralPacketCreateDto
import com.squamed.core.clinicalsafety.api.ReferralPacketStatusDto
import com.squamed.core.clinicalsafety.api.ReferralPacketView
import com.squamed.core.clinicalsafety.domain.AgeEstimation
import com.squamed.core.clinicalsafety.domain.DamaConsent
import com.squamed.core.clinicalsafety.domain.DeathSummary
import com.squamed.core.clinicalsafety.domain.OutcomeRegistryEvent
import com.squamed.core.clinicalsafety.domain.ReferralPacket
import com.squamed.core.clinicalsafety.repository.AgeEstimationRepository
import com.squamed.core.clinicalsafety.repository.ClinicalOutcomeIndicatorRepository
import com.squamed.core.clinicalsafety.repository.DamaConsentRepository
import com.squamed.core.clinicalsafety.repository.DeathSummaryRepository
import com.squamed.core.clinicalsafety.repository.OutcomeRegistryEventRepository
import com.squamed.core.clinicalsafety.repository.ReferralPacketRepository
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.encounter.repository.DiagnosisRepository
import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.encounter.repository.PrescriptionRepository
import com.squamed.core.encounter.repository.ReferralRepository
import com.squamed.core.encounter.repository.VitalSignRepository
import com.squamed.core.identity.repository.UserProfileRepository
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.patient.repository.AllergyRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@Service
class IndiaClinicalService(
  private val ageEstimationRepository: AgeEstimationRepository,
  private val deathSummaryRepository: DeathSummaryRepository,
  private val damaConsentRepository: DamaConsentRepository,
  private val referralPacketRepository: ReferralPacketRepository,
  private val outcomeRegistryEventRepository: OutcomeRegistryEventRepository,
  private val nabhIndicatorRepository: ClinicalOutcomeIndicatorRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val encounterRepository: EncounterRepository,
  private val diagnosisRepository: DiagnosisRepository,
  private val vitalSignRepository: VitalSignRepository,
  private val prescriptionRepository: PrescriptionRepository,
  private val referralRepository: ReferralRepository,
  private val allergyRepository: AllergyRepository,
  private val userProfileRepository: UserProfileRepository,
  private val admissionRepository: AdmissionRepository,
) {
  private val mapper = ObjectMapper()
  private val indiaZone: ZoneId = ZoneId.of("Asia/Kolkata")

  // -- age estimation --------------------------------------------------------

  @Transactional(readOnly = true)
  fun latestAgeEstimation(
    patientId: UUID,
    hospitalId: UUID?,
  ): AgeEstimationView? {
    val patient = findPatient(patientId)
    requireSameHospital(hospitalId, patient.hospitalId)
    return ageEstimationRepository.listForPatient(patientId, hospitalId).firstOrNull()?.let { AgeEstimationView.from(it) }
  }

  @Transactional(readOnly = true)
  fun listAgeEstimations(
    patientId: UUID,
    hospitalId: UUID?,
  ): List<AgeEstimationView> {
    val patient = findPatient(patientId)
    requireSameHospital(hospitalId, patient.hospitalId)
    return ageEstimationRepository.listForPatient(patientId, hospitalId).map { AgeEstimationView.from(it) }
  }

  @Transactional
  fun createAgeEstimation(
    patientId: UUID,
    dto: AgeEstimationCreateDto,
    hospitalId: UUID,
    actorId: UUID,
  ): AgeEstimationView {
    val age = dto.estimatedAgeYears
    if (age < 0 || age > 120) throw IllegalArgumentException("AGE_ESTIMATION_RANGE_INVALID")
    val method = dto.method.trim().lowercase()
    if (method.isEmpty()) throw IllegalArgumentException("AGE_ESTIMATION_METHOD_REQUIRED")
    if (method !in AGE_METHODS) throw IllegalArgumentException("AGE_ESTIMATION_METHOD_INVALID")
    val patient = findPatient(patientId)
    requireSameHospital(hospitalId, patient.hospitalId)
    val dob = dto.estimatedDob ?: LocalDate.now().minusYears(age.toLong())
    val row =
      ageEstimationRepository.save(
        AgeEstimation(
          hospitalId = hospitalId,
          patientId = patientId,
          estimatedAgeYears = age,
          estimatedDob = dob,
          method = method,
          confidence = dto.confidence?.trim()?.takeIf { it.isNotEmpty() },
          notes = dto.notes,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    // India registration: keep the patient master consistent with the estimated age/DOB marker.
    patient.ageYears = age
    patient.dateOfBirth = dob
    patient.dobEstimated = true
    patient.updatedBy = actorId
    patientRecordRepository.save(patient)
    return AgeEstimationView.from(row)
  }

  // -- structured death summary ---------------------------------------------

  @Transactional(readOnly = true)
  fun listDeathSummaries(
    patientId: UUID,
    hospitalId: UUID?,
  ): List<DeathSummaryView> {
    val patient = findPatient(patientId)
    requireSameHospital(hospitalId, patient.hospitalId)
    return deathSummaryRepository.listForPatient(patientId, hospitalId).map { DeathSummaryView.from(it) }
  }

  @Transactional(readOnly = true)
  fun getDeathSummary(
    id: UUID,
    hospitalId: UUID?,
  ): DeathSummaryView {
    val row = deathSummaryRepository.findById(id).orElseThrow { IllegalArgumentException("DEATH_SUMMARY_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    return DeathSummaryView.from(row)
  }

  @Transactional
  fun createDeathSummary(
    patientId: UUID,
    dto: DeathSummaryCreateDto,
    hospitalId: UUID,
    actorId: UUID,
  ): DeathSummaryView {
    val immediateCause = dto.immediateCause.trim()
    if (immediateCause.isEmpty()) throw IllegalArgumentException("DEATH_IMMEDIATE_CAUSE_REQUIRED")
    val patient = findPatient(patientId)
    requireSameHospital(hospitalId, patient.hospitalId)
    val encounter = dto.encounterId?.let { findEncounter(it, hospitalId) }
    if (encounter != null && encounter.patientId != patientId) throw IllegalArgumentException("ENCOUNTER_PATIENT_MISMATCH")
    val doctorProfile = userProfileRepository.findByUserId(actorId).orElse(null)
    val row =
      deathSummaryRepository.save(
        DeathSummary(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = dto.encounterId,
          admissionId = dto.admissionId,
          deathDateTime = dto.deathDateTime ?: Instant.now(),
          deathType =
            dto.deathType
              ?.trim()
              ?.lowercase()
              ?.takeIf { it.isNotEmpty() },
          immediateCause = immediateCause,
          antecedentCause = dto.antecedentCause?.trim()?.takeIf { it.isNotEmpty() },
          underlyingCause = dto.underlyingCause?.trim()?.takeIf { it.isNotEmpty() },
          durationOfIllness = dto.durationOfIllness?.trim()?.takeIf { it.isNotEmpty() },
          mannerOfDeath =
            dto.mannerOfDeath
              ?.trim()
              ?.lowercase()
              ?.takeIf { it.isNotEmpty() },
          placeOfDeath = dto.placeOfDeath?.trim()?.takeIf { it.isNotEmpty() },
          mlcNumber = dto.mlcNumber?.trim()?.takeIf { it.isNotEmpty() },
          postmortemRequired = dto.postmortemRequired ?: false,
          informantName = dto.informantName?.trim()?.takeIf { it.isNotEmpty() },
          informantRelation = dto.informantRelation?.trim()?.takeIf { it.isNotEmpty() },
          informantPhone = dto.informantPhone?.trim()?.takeIf { it.isNotEmpty() },
          bodyHandedTo = dto.bodyHandedTo?.trim()?.takeIf { it.isNotEmpty() },
          declaredByDoctorId = actorId,
          declaredByDoctorName = dto.declaredByDoctorName?.trim()?.takeIf { it.isNotEmpty() } ?: doctorProfile?.effectiveDisplayName,
          notes = dto.notes,
          status = "draft",
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return DeathSummaryView.from(row)
  }

  @Transactional
  fun finalizeDeathSummary(
    id: UUID,
    hospitalId: UUID?,
    actorId: UUID,
  ): DeathSummaryView {
    val row = deathSummaryRepository.findById(id).orElseThrow { IllegalArgumentException("DEATH_SUMMARY_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.status == "final") throw IllegalStateException("DEATH_SUMMARY_ALREADY_FINAL")
    val now = Instant.now()
    row.status = "final"
    row.finalizedAt = now
    row.finalizedBy = actorId
    row.updatedBy = actorId
    deathSummaryRepository.save(row)
    val patient = patientRecordRepository.findById(row.patientId).orElse(null)
    if (patient != null) {
      patient.isDeceased = true
      patient.deathDate = row.deathDateTime.atZone(indiaZone).toLocalDate()
      patient.deceasedNote = row.immediateCause.take(255)
      patient.updatedBy = actorId
      patientRecordRepository.save(patient)
    }
    return DeathSummaryView.from(row)
  }

  // -- DAMA / LAMA risk consent ---------------------------------------------

  @Transactional(readOnly = true)
  fun listDamaConsents(
    patientId: UUID,
    hospitalId: UUID?,
  ): List<DamaConsentView> {
    val patient = findPatient(patientId)
    requireSameHospital(hospitalId, patient.hospitalId)
    return damaConsentRepository.listForPatient(patientId, hospitalId).map { DamaConsentView.from(it) }
  }

  @Transactional
  fun createDamaConsent(
    patientId: UUID,
    dto: DamaConsentCreateDto,
    hospitalId: UUID,
    actorId: UUID,
  ): DamaConsentView {
    val risks = dto.risksExplained.trim()
    if (risks.isEmpty()) throw IllegalArgumentException("DAMA_RISKS_REQUIRED")
    if (dto.risksAcknowledged != true || dto.understandingConfirmed != true || dto.capacityAssessed != true) {
      throw IllegalArgumentException("DAMA_RISK_CONSENT_INCOMPLETE")
    }
    val consentType = (dto.consentType ?: "DAMA").trim().uppercase()
    if (consentType !in setOf("DAMA", "LAMA")) throw IllegalArgumentException("DAMA_TYPE_INVALID")
    val consentBy = dto.consentBy.trim().lowercase()
    if (consentBy !in setOf("patient", "relative", "guardian")) throw IllegalArgumentException("DAMA_CONSENT_BY_INVALID")
    if (consentBy != "patient") {
      if (dto.relativeName.isNullOrBlank() || dto.relativeRelation.isNullOrBlank()) {
        throw IllegalArgumentException("DAMA_RELATIVE_DETAILS_REQUIRED")
      }
    }
    val patient = findPatient(patientId)
    requireSameHospital(hospitalId, patient.hospitalId)
    dto.encounterId?.let {
      val encounter = findEncounter(it, hospitalId)
      if (encounter.patientId != patientId) throw IllegalArgumentException("ENCOUNTER_PATIENT_MISMATCH")
    }
    val doctorProfile = userProfileRepository.findByUserId(actorId).orElse(null)
    val row =
      damaConsentRepository.save(
        DamaConsent(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = dto.encounterId,
          admissionId = dto.admissionId,
          consentType = consentType,
          reasonCategory = dto.reasonCategory?.trim()?.takeIf { it.isNotEmpty() },
          reasonDetail = dto.reasonDetail,
          risksExplained = risks,
          risksAcknowledged = true,
          understandingConfirmed = true,
          capacityAssessed = true,
          consentBy = consentBy,
          relativeName = dto.relativeName?.trim()?.takeIf { it.isNotEmpty() },
          relativeRelation = dto.relativeRelation?.trim()?.takeIf { it.isNotEmpty() },
          relativePhone = dto.relativePhone?.trim()?.takeIf { it.isNotEmpty() },
          witnessName = dto.witnessName?.trim()?.takeIf { it.isNotEmpty() },
          doctorId = actorId,
          doctorName = dto.doctorName?.trim()?.takeIf { it.isNotEmpty() } ?: doctorProfile?.effectiveDisplayName,
          notes = dto.notes,
          signedAt = Instant.now(),
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return DamaConsentView.from(row)
  }

  // -- referral-to-higher-centre packet -------------------------------------

  @Transactional(readOnly = true)
  fun listReferralPackets(
    encounterId: UUID,
    hospitalId: UUID?,
  ): List<ReferralPacketView> {
    findEncounter(encounterId, hospitalId)
    return referralPacketRepository.listForEncounter(encounterId, hospitalId).map { ReferralPacketView.from(it) }
  }

  @Transactional(readOnly = true)
  fun getReferralPacket(
    id: UUID,
    hospitalId: UUID?,
  ): ReferralPacketView {
    val row = referralPacketRepository.findById(id).orElseThrow { IllegalArgumentException("REFERRAL_PACKET_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    return ReferralPacketView.from(row)
  }

  @Transactional
  fun createReferralPacket(
    encounterId: UUID,
    dto: ReferralPacketCreateDto,
    hospitalId: UUID,
    actorId: UUID,
  ): ReferralPacketView {
    val targetFacility = dto.targetFacility.trim()
    val reason = dto.reasonForReferral.trim()
    if (targetFacility.isEmpty()) throw IllegalArgumentException("REFERRAL_FACILITY_REQUIRED")
    if (reason.isEmpty()) throw IllegalArgumentException("REFERRAL_REASON_REQUIRED")
    val encounter = findEncounter(encounterId, hospitalId)
    val patient = findPatient(encounter.patientId)
    requireSameHospital(hospitalId, patient.hospitalId)
    dto.referralId?.let { referralId ->
      val referral = referralRepository.findById(referralId).orElseThrow { IllegalArgumentException("REFERRAL_NOT_FOUND") }
      requireSameHospital(hospitalId, referral.hospitalId)
      if (referral.encounterId != encounterId) throw IllegalArgumentException("REFERRAL_ENCOUNTER_MISMATCH")
    }
    val doctorProfile = userProfileRepository.findByUserId(actorId).orElse(null)
    val doctorId = encounter.doctorId ?: actorId
    val doctorFromEncounter = if (doctorId != actorId) userProfileRepository.findByUserId(doctorId).orElse(null) else doctorProfile
    val diagnosisSummary =
      dto.diagnosisSummary?.trim()?.takeIf { it.isNotEmpty() } ?: run {
        val active = diagnosisRepository.findByEncounterIdAndIsActiveTrue(encounterId)
        active.joinToString("; ") { "${it.code} ${it.name}" }.takeIf { it.isNotEmpty() }
      }
    val latestVital = vitalSignRepository.findByEncounterId(encounterId).maxByOrNull { it.recordedAt ?: Instant.EPOCH }
    val vitalsJson = latestVital?.let { mapper.writeValueAsString(it) }
    val medications =
      run {
        val meds = prescriptionRepository.findByEncounterId(encounterId)
        if (meds.isEmpty()) {
          null
        } else {
          mapper.writeValueAsString(
            meds.map {
              mapOf(
                "drugName" to it.drugName,
                "dose" to it.dose,
                "frequency" to it.frequency,
                "route" to it.route,
                "duration" to it.duration,
              )
            },
          )
        }
      }
    val allergies =
      dto.allergies?.trim()?.takeIf { it.isNotEmpty() } ?: run {
        val active = allergyRepository.findByPatientIdAndIsActiveTrue(encounter.patientId)
        active.joinToString("; ") { "${it.allergen} (${it.severity})" }.takeIf { it.isNotEmpty() } ?: "None documented"
      }
    val row =
      referralPacketRepository.save(
        ReferralPacket(
          hospitalId = hospitalId,
          referralId = dto.referralId,
          encounterId = encounterId,
          patientId = encounter.patientId,
          targetFacility = targetFacility,
          referralLevel =
            dto.referralLevel
              ?.trim()
              ?.lowercase()
              ?.takeIf { it.isNotEmpty() } ?: "tertiary",
          reasonForReferral = reason,
          diagnosisSummary = diagnosisSummary,
          vitalsSnapshotJson = vitalsJson,
          investigationsSummary = dto.investigationsSummary?.trim()?.takeIf { it.isNotEmpty() },
          treatmentGiven = dto.treatmentGiven?.trim()?.takeIf { it.isNotEmpty() },
          medicationsJson = medications,
          allergies = allergies,
          pregnancyStatus = dto.pregnancyStatus?.trim()?.takeIf { it.isNotEmpty() },
          consentObtained = dto.consentObtained ?: false,
          transportMode = dto.transportMode?.trim()?.takeIf { it.isNotEmpty() },
          escortDetails = dto.escortDetails?.trim()?.takeIf { it.isNotEmpty() },
          receivingFacilityContact = dto.receivingFacilityContact?.trim()?.takeIf { it.isNotEmpty() },
          referringDoctorId = doctorId,
          referringDoctorName =
            dto.referringDoctorName?.trim()?.takeIf { it.isNotEmpty() }
              ?: doctorFromEncounter?.effectiveDisplayName
              ?: doctorProfile?.effectiveDisplayName,
          referringDoctorRegistration =
            dto.referringDoctorRegistration?.trim()?.takeIf { it.isNotEmpty() }
              ?: doctorFromEncounter?.registrationNumber
              ?: doctorProfile?.registrationNumber,
          packetStatus = "draft",
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return ReferralPacketView.from(row)
  }

  @Transactional
  fun updateReferralPacketStatus(
    id: UUID,
    dto: ReferralPacketStatusDto,
    hospitalId: UUID?,
    actorId: UUID,
  ): ReferralPacketView {
    val row = referralPacketRepository.findById(id).orElseThrow { IllegalArgumentException("REFERRAL_PACKET_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = dto.status.trim().lowercase()
    if (status !in setOf("draft", "sent", "accepted", "declined", "cancelled")) {
      throw IllegalArgumentException("REFERRAL_PACKET_STATUS_INVALID")
    }
    row.packetStatus = status
    if (status == "sent" && row.sentAt == null) row.sentAt = Instant.now()
    dto.notes?.let { row.notes = it }
    row.updatedBy = actorId
    referralPacketRepository.save(row)
    return ReferralPacketView.from(row)
  }

  // -- outcome registry + NABH indicators -----------------------------------

  @Transactional
  fun createOutcomeEvent(
    dto: OutcomeEventCreateDto,
    hospitalId: UUID,
    actorId: UUID,
  ): OutcomeEventView {
    val eventType = dto.eventType.trim().uppercase()
    if (eventType !in OUTCOME_EVENT_TYPES) throw IllegalArgumentException("OUTCOME_EVENT_TYPE_INVALID")
    val patient = findPatient(dto.patientId)
    requireSameHospital(hospitalId, patient.hospitalId)
    dto.encounterId?.let {
      val encounter = findEncounter(it, hospitalId)
      if (encounter.patientId != dto.patientId) throw IllegalArgumentException("ENCOUNTER_PATIENT_MISMATCH")
    }
    if (eventType == "READMISSION" && dto.readmissionWithinDays == null) {
      throw IllegalArgumentException("READMISSION_DAYS_REQUIRED")
    }
    if (eventType == "TRANSFUSION_REACTION" && dto.reactionType.isNullOrBlank()) {
      throw IllegalArgumentException("TRANSFUSION_REACTION_TYPE_REQUIRED")
    }
    if (eventType == "SSI" && dto.ssiGrade.isNullOrBlank()) {
      throw IllegalArgumentException("SSI_GRADE_REQUIRED")
    }
    val eventDate = dto.eventDate ?: LocalDate.now()
    if (eventDate.isAfter(LocalDate.now().plusDays(1))) throw IllegalArgumentException("OUTCOME_EVENT_DATE_FUTURE")
    val row =
      outcomeRegistryEventRepository.save(
        OutcomeRegistryEvent(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          encounterId = dto.encounterId,
          admissionId = dto.admissionId,
          eventType = eventType,
          eventDate = eventDate,
          category = dto.category?.trim()?.takeIf { it.isNotEmpty() },
          severity = dto.severity?.trim()?.takeIf { it.isNotEmpty() },
          outcome = dto.outcome?.trim()?.takeIf { it.isNotEmpty() },
          readmissionWithinDays = dto.readmissionWithinDays,
          ssiGrade = dto.ssiGrade?.trim()?.takeIf { it.isNotEmpty() },
          reactionType = dto.reactionType?.trim()?.takeIf { it.isNotEmpty() },
          relatedId = dto.relatedId,
          detailsJson = if (dto.details.isEmpty()) null else mapper.writeValueAsString(dto.details),
          reportedBy = actorId,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return OutcomeEventView.from(row, parseDetails(row.detailsJson))
  }

  @Transactional(readOnly = true)
  fun listOutcomeEvents(
    hospitalId: UUID?,
    eventType: String?,
    from: LocalDate?,
    to: LocalDate?,
  ): List<OutcomeEventView> {
    val type = eventType?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
    if (type != null && type !in OUTCOME_EVENT_TYPES) throw IllegalArgumentException("OUTCOME_EVENT_TYPE_INVALID")
    return searchOutcomeEvents(hospitalId, type, from, to).map { OutcomeEventView.from(it, parseDetails(it.detailsJson)) }
  }

  private fun searchOutcomeEvents(
    hospitalId: UUID?,
    eventType: String?,
    from: LocalDate?,
    to: LocalDate?,
  ): List<com.squamed.core.clinicalsafety.domain.OutcomeRegistryEvent> {
    val rows =
      if (hospitalId != null) {
        outcomeRegistryEventRepository.findByHospitalIdOrderByEventDateDescReportedAtDesc(hospitalId)
      } else {
        outcomeRegistryEventRepository.findAllByOrderByEventDateDescReportedAtDesc()
      }
    return rows.filter { row ->
      (eventType == null || row.eventType == eventType) &&
        (from == null || !row.eventDate.isBefore(from)) &&
        (to == null || !row.eventDate.isAfter(to))
    }
  }

  @Transactional(readOnly = true)
  fun outcomeIndicators(
    hospitalId: UUID?,
    days: Int,
  ): List<NabhIndicatorView> {
    val window = days.coerceIn(1, 730)
    val fromDate = LocalDate.now().minusDays((window - 1).toLong())
    val fromInstant = fromDate.atStartOfDay(indiaZone).toInstant()
    val events = searchOutcomeEvents(hospitalId, null, fromDate, null)
    val deathSummaries =
      deathSummaryRepository
        .listForHospital(hospitalId)
        .filter { it.status == "final" && !it.deathDateTime.isBefore(fromInstant) }
    val admissions =
      admissionRepository
        .findAll()
        .filter { (hospitalId == null || it.hospitalId == hospitalId) && !(it.admittedAt ?: it.createdAt ?: Instant.EPOCH).isBefore(fromInstant) }
        .size
        .toLong()
    val encounters =
      (if (hospitalId != null) encounterRepository.findByHospitalId(hospitalId) else encounterRepository.findAll())
        .filter { !(it.startedAt ?: it.createdAt ?: Instant.EPOCH).isBefore(fromInstant) }
        .size
        .toLong()
    val denominator = if (admissions > 0) admissions else encounters
    val definitions = nabhIndicatorRepository.findByIsActiveTrueOrderBySortOrderAscCodeAsc()
    return definitions.map { def ->
      val numerator =
        when (def.code) {
          "MORTALITY_RATE" -> deathSummaries.size.toLong()
          "MORBIDITY_RATE" -> events.count { it.eventType == "MORBIDITY" }.toLong()
          "READMISSION_30D" -> events.count { it.eventType == "READMISSION" && (it.readmissionWithinDays ?: 999) <= 30 }.toLong()
          "SSI_RATE" -> events.count { it.eventType == "SSI" }.toLong()
          "TRANSFUSION_REACTION_RATE" -> events.count { it.eventType == "TRANSFUSION_REACTION" }.toLong()
          else -> events.count { it.eventType == def.code }.toLong()
        }
      val rate = if (denominator > 0) round2(numerator.toDouble() * 100.0 / denominator.toDouble()) else null
      val target = def.targetPercent
      val status =
        if (rate == null) {
          "NO_DATA"
        } else if (target == null) {
          "TRACKED"
        } else if (def.code in LOWER_IS_BETTER && rate <= target) {
          "MET"
        } else if (def.code !in LOWER_IS_BETTER && rate >= target) {
          "MET"
        } else {
          "NOT_MET"
        }
      NabhIndicatorView(
        code = def.code,
        name = def.name,
        description = def.description,
        targetPercent = def.targetPercent,
        numeratorLabel = def.numeratorLabel,
        denominatorLabel = def.denominatorLabel,
        numerator = numerator,
        denominator = denominator,
        ratePercent = rate,
        status = status,
        periodDays = window,
      )
    }
  }

  private fun findPatient(patientId: UUID) = patientRecordRepository.findById(patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }

  private fun findEncounter(
    encounterId: UUID,
    hospitalId: UUID?,
  ): com.squamed.core.encounter.domain.Encounter {
    val encounter = encounterRepository.findById(encounterId).orElseThrow { IllegalArgumentException("ENCOUNTER_NOT_FOUND") }
    requireSameHospital(hospitalId, encounter.hospitalId)
    return encounter
  }

  private fun parseDetails(raw: String?): Map<String, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    return try {
      val node = mapper.readTree(raw)
      node.fieldNames().asSequence().associateWith { node[it].asText() }
    } catch (ex: Exception) {
      emptyMap()
    }
  }

  private fun round2(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0

  companion object {
    val AGE_METHODS = setOf("dental", "radiographic", "physical", "document", "relative_history", "clinical")
    val OUTCOME_EVENT_TYPES = setOf("MORTALITY", "MORBIDITY", "READMISSION", "SSI", "TRANSFUSION_REACTION")
    val LOWER_IS_BETTER = setOf("MORTALITY_RATE", "MORBIDITY_RATE", "READMISSION_30D", "SSI_RATE", "TRANSFUSION_REACTION_RATE")
  }
}
