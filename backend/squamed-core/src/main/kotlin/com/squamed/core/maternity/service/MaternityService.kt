package com.squamed.core.maternity.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.maternity.api.AncRegistrationCreateDto
import com.squamed.core.maternity.api.AncRegistrationView
import com.squamed.core.maternity.api.AncVisitCreateDto
import com.squamed.core.maternity.api.AncVisitView
import com.squamed.core.maternity.api.DeliveryCreateDto
import com.squamed.core.maternity.api.DeliveryView
import com.squamed.core.maternity.api.DischargeCreateDto
import com.squamed.core.maternity.api.DischargeView
import com.squamed.core.maternity.api.LabourAdmissionCreateDto
import com.squamed.core.maternity.api.LabourAdmissionView
import com.squamed.core.maternity.api.LabourStatusDto
import com.squamed.core.maternity.api.NewbornCreateDto
import com.squamed.core.maternity.api.NewbornView
import com.squamed.core.maternity.api.NicuAdmissionCreateDto
import com.squamed.core.maternity.api.NicuAdmissionView
import com.squamed.core.maternity.api.NicuFeedCreateDto
import com.squamed.core.maternity.api.NicuFeedView
import com.squamed.core.maternity.api.NicuStatusDto
import com.squamed.core.maternity.api.NicuVentilationCreateDto
import com.squamed.core.maternity.api.NicuVentilationView
import com.squamed.core.maternity.api.NicuVitalsCreateDto
import com.squamed.core.maternity.api.NicuVitalsView
import com.squamed.core.maternity.api.PartogramCreateDto
import com.squamed.core.maternity.api.PartogramView
import com.squamed.core.maternity.api.PostnatalCreateDto
import com.squamed.core.maternity.api.PostnatalView
import com.squamed.core.maternity.domain.AncRegistration
import com.squamed.core.maternity.domain.AncVisit
import com.squamed.core.maternity.domain.DeliveryRecord
import com.squamed.core.maternity.domain.LabourAdmission
import com.squamed.core.maternity.domain.MaternityDischarge
import com.squamed.core.maternity.domain.NewbornRecord
import com.squamed.core.maternity.domain.NicuAdmission
import com.squamed.core.maternity.domain.NicuFeed
import com.squamed.core.maternity.domain.NicuVentilation
import com.squamed.core.maternity.domain.NicuVitals
import com.squamed.core.maternity.domain.PartogramEntry
import com.squamed.core.maternity.domain.PostnatalCare
import com.squamed.core.maternity.repository.AncRegistrationRepository
import com.squamed.core.maternity.repository.AncVisitRepository
import com.squamed.core.maternity.repository.DeliveryRecordRepository
import com.squamed.core.maternity.repository.LabourAdmissionRepository
import com.squamed.core.maternity.repository.MaternityDischargeRepository
import com.squamed.core.maternity.repository.NewbornRecordRepository
import com.squamed.core.maternity.repository.NicuAdmissionRepository
import com.squamed.core.maternity.repository.NicuFeedRepository
import com.squamed.core.maternity.repository.NicuVentilationRepository
import com.squamed.core.maternity.repository.NicuVitalsRepository
import com.squamed.core.maternity.repository.PartogramEntryRepository
import com.squamed.core.maternity.repository.PostnatalCareRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class MaternityService(
  private val registrationRepository: AncRegistrationRepository,
  private val visitRepository: AncVisitRepository,
  private val labourRepository: LabourAdmissionRepository,
  private val partogramRepository: PartogramEntryRepository,
  private val deliveryRepository: DeliveryRecordRepository,
  private val newbornRepository: NewbornRecordRepository,
  private val postnatalRepository: PostnatalCareRepository,
  private val dischargeRepository: MaternityDischargeRepository,
  private val nicuAdmissionRepository: NicuAdmissionRepository,
  private val nicuVitalsRepository: NicuVitalsRepository,
  private val nicuFeedRepository: NicuFeedRepository,
  private val nicuVentilationRepository: NicuVentilationRepository,
  private val admissionRepository: AdmissionRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  // --- ANC -------------------------------------------------------------------

  @Transactional
  fun createAncRegistration(
    dto: AncRegistrationCreateDto,
    actorId: UUID,
  ): AncRegistrationView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("MATERNITY_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("MATERNITY_PATIENT_REQUIRED")
    val gravida = dto.gravida ?: throw IllegalArgumentException("MATERNITY_GRAVIDA_REQUIRED")
    if (gravida < 1) throw IllegalArgumentException("MATERNITY_GRAVIDA_INVALID")
    val para = dto.para ?: 0
    val abortions = dto.abortions ?: 0
    val livingChildren = dto.livingChildren ?: 0
    if (para < 0 || abortions < 0 || livingChildren < 0) throw IllegalArgumentException("MATERNITY_OBSTETRIC_HISTORY_INVALID")
    val lmp = dto.lmpDate
    val edd = dto.eddDate ?: lmp?.plusDays(280) ?: throw IllegalArgumentException("MATERNITY_LMP_OR_EDD_REQUIRED")
    val risk = dto.riskFactors?.trim()?.takeIf { it.isNotEmpty() }
    val registration =
      registrationRepository.save(
        AncRegistration(
          hospitalId = hospitalId,
          patientId = patientId,
          gravida = gravida,
          para = para,
          abortions = abortions,
          livingChildren = livingChildren,
          lmpDate = lmp,
          eddDate = edd,
          heightCm = dto.heightCm,
          bookingWeightKg = dto.bookingWeightKg,
          bloodGroup = dto.bloodGroup,
          riskFactors = risk,
          highRisk = dto.highRisk ?: (risk != null),
          status = "active",
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    publish("maternity.anc_registered", "anc_registration", registration.id, hospitalId, mapOf("patientId" to patientId, "highRisk" to registration.highRisk))
    return AncRegistrationView.from(registration)
  }

  @Transactional(readOnly = true)
  fun listAncRegistrations(
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<AncRegistrationView> = registrationRepository.list(hospitalId, patientId, status).map { AncRegistrationView.from(it) }

  @Transactional(readOnly = true)
  fun getAncRegistration(
    id: UUID,
    hospitalId: UUID?,
  ): AncRegistrationView = AncRegistrationView.from(findRegistration(id, hospitalId))

  @Transactional
  fun createAncVisit(
    registrationId: UUID,
    dto: AncVisitCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AncVisitView {
    val registration = findRegistration(registrationId, hospitalId)
    val visitDate = dto.visitDate ?: LocalDate.now()
    val gestationalAge =
      dto.gestationalAgeWeeks
        ?: registration.lmpDate?.let {
          ChronoUnit.WEEKS
            .between(it, visitDate)
            .toInt()
            .takeIf { w -> w >= 0 }
        }
    val visit =
      visitRepository.save(
        AncVisit(
          hospitalId = registration.hospitalId,
          registrationId = registrationId,
          patientId = registration.patientId,
          visitDate = visitDate,
          gestationalAgeWeeks = gestationalAge,
          weightKg = dto.weightKg,
          bpSystolic = dto.bpSystolic,
          bpDiastolic = dto.bpDiastolic,
          urineAlbumin = dto.urineAlbumin,
          urineSugar = dto.urineSugar,
          hemoglobin = dto.hemoglobin,
          fundalHeightCm = dto.fundalHeightCm,
          fetalHeartRate = dto.fetalHeartRate,
          riskFactors = dto.riskFactors,
          notes = dto.notes,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    publish(
      "maternity.anc_visit_recorded",
      "anc_visit",
      visit.id,
      registration.hospitalId,
      mapOf(
        "patientId" to registration.patientId,
        "registrationId" to registrationId,
      ),
    )
    return AncVisitView.from(visit)
  }

  @Transactional(readOnly = true)
  fun listAncVisits(
    registrationId: UUID,
    hospitalId: UUID?,
  ): List<AncVisitView> {
    findRegistration(registrationId, hospitalId)
    return visitRepository.findByRegistrationIdOrderByVisitDateDesc(registrationId).map { AncVisitView.from(it) }
  }

  // --- Labour / partogram ----------------------------------------------------

  @Transactional
  fun createLabourAdmission(
    dto: LabourAdmissionCreateDto,
    actorId: UUID,
  ): LabourAdmissionView {
    val registration = dto.registrationId?.let { findRegistration(it, dto.hospitalId) }
    val hospitalId = registration?.hospitalId ?: dto.hospitalId ?: throw IllegalArgumentException("MATERNITY_HOSPITAL_REQUIRED")
    if (registration != null) requireSameHospital(dto.hospitalId, registration.hospitalId)
    val patientId = registration?.patientId ?: dto.patientId ?: throw IllegalArgumentException("MATERNITY_PATIENT_REQUIRED")
    dto.admissionId?.let { admissionId ->
      val admission = admissionRepository.findById(admissionId).orElseThrow { IllegalArgumentException("MATERNITY_ADMISSION_NOT_FOUND") }
      requireSameHospital(hospitalId, admission.hospitalId)
      if (admission.patientId != patientId) throw IllegalArgumentException("MATERNITY_ADMISSION_PATIENT_MISMATCH")
    }
    val admittedAt = dto.admittedAt ?: Instant.now()
    val gestation =
      dto.gestationWeeks
        ?: registration?.lmpDate?.let {
          ChronoUnit.WEEKS
            .between(it, admittedAt.atZone(java.time.ZoneOffset.UTC).toLocalDate())
            .toInt()
            .takeIf { w -> w >= 0 }
        }
    val labour =
      labourRepository.save(
        LabourAdmission(
          hospitalId = hospitalId,
          registrationId = registration?.id,
          patientId = patientId,
          admissionId = dto.admissionId,
          admittedAt = admittedAt,
          gestationWeeks = gestation,
          cervicalDilationCm = dto.cervicalDilationCm,
          effacementPercent = dto.effacementPercent,
          station = dto.station,
          membraneStatus = dto.membraneStatus,
          contractionsPer10Min = dto.contractionsPer10Min,
          fetalHeartRate = dto.fetalHeartRate,
          bpSystolic = dto.bpSystolic,
          bpDiastolic = dto.bpDiastolic,
          riskFactors = dto.riskFactors ?: registration?.riskFactors,
          status = "admitted",
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    if (registration != null) {
      registration.status = "in_labour"
      registration.updatedBy = actorId
      registrationRepository.save(registration)
    }
    publish("maternity.labour_admitted", "labour_admission", labour.id, hospitalId, mapOf("patientId" to patientId, "registrationId" to registration?.id))
    return LabourAdmissionView.from(labour)
  }

  @Transactional(readOnly = true)
  fun listLabourAdmissions(
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<LabourAdmissionView> = labourRepository.list(hospitalId, patientId, status).map { LabourAdmissionView.from(it) }

  @Transactional
  fun updateLabourStatus(
    id: UUID,
    dto: LabourStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): LabourAdmissionView {
    val labour = findLabour(id, hospitalId)
    val target = dto.status ?: throw IllegalArgumentException("MATERNITY_STATUS_REQUIRED")
    if (target !in LABOUR_STATUSES) throw IllegalArgumentException("MATERNITY_INVALID_LABOUR_STATUS")
    labour.status = target
    labour.updatedBy = actorId
    labourRepository.save(labour)
    publish("maternity.labour_status_changed", "labour_admission", labour.id, labour.hospitalId, mapOf("patientId" to labour.patientId, "status" to target))
    return LabourAdmissionView.from(labour)
  }

  @Transactional
  fun createPartogramEntry(
    labourId: UUID,
    dto: PartogramCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): PartogramView {
    val labour = findLabour(labourId, hospitalId)
    val entry =
      partogramRepository.save(
        PartogramEntry(
          hospitalId = labour.hospitalId,
          labourAdmissionId = labourId,
          patientId = labour.patientId,
          recordedAt = dto.recordedAt ?: Instant.now(),
          cervicalDilationCm = dto.cervicalDilationCm,
          descentStation = dto.descentStation,
          effacementPercent = dto.effacementPercent,
          contractionsPer10Min = dto.contractionsPer10Min,
          contractionDurationSec = dto.contractionDurationSec,
          fetalHeartRate = dto.fetalHeartRate,
          bpSystolic = dto.bpSystolic,
          bpDiastolic = dto.bpDiastolic,
          pulse = dto.pulse,
          temperature = dto.temperature,
          urineOutputMl = dto.urineOutputMl,
          amnioticFluid = dto.amnioticFluid,
          oxytocinUnits = dto.oxytocinUnits,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    // Keep the labour board's latest progress in sync with the partogram.
    dto.cervicalDilationCm?.let { labour.cervicalDilationCm = it }
    dto.effacementPercent?.let { labour.effacementPercent = it }
    dto.descentStation?.let { labour.station = it }
    dto.contractionsPer10Min?.let { labour.contractionsPer10Min = it }
    dto.fetalHeartRate?.let { labour.fetalHeartRate = it }
    dto.bpSystolic?.let { labour.bpSystolic = it }
    dto.bpDiastolic?.let { labour.bpDiastolic = it }
    if (labour.status == "admitted") labour.status = "in_labour"
    labour.updatedBy = actorId
    labourRepository.save(labour)
    publish(
      "maternity.partogram_recorded",
      "partogram_entry",
      entry.id,
      labour.hospitalId,
      mapOf(
        "patientId" to labour.patientId,
        "labourAdmissionId" to labourId,
      ),
    )
    return PartogramView.from(entry)
  }

  @Transactional(readOnly = true)
  fun listPartogram(
    labourId: UUID,
    hospitalId: UUID?,
  ): List<PartogramView> {
    findLabour(labourId, hospitalId)
    return partogramRepository.findByLabourAdmissionIdOrderByRecordedAtAsc(labourId).map { PartogramView.from(it) }
  }

  // --- Delivery / newborn ----------------------------------------------------

  @Transactional
  fun createDelivery(
    labourId: UUID,
    dto: DeliveryCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DeliveryView {
    val labour = findLabour(labourId, hospitalId)
    val mode = (dto.deliveryMode ?: "normal").lowercase()
    if (mode !in DELIVERY_MODES) throw IllegalArgumentException("MATERNITY_INVALID_DELIVERY_MODE")
    val outcome = (dto.outcome ?: "live_birth").lowercase()
    if (outcome !in DELIVERY_OUTCOMES) throw IllegalArgumentException("MATERNITY_INVALID_OUTCOME")
    val delivery =
      deliveryRepository.save(
        DeliveryRecord(
          hospitalId = labour.hospitalId,
          labourAdmissionId = labourId,
          registrationId = labour.registrationId,
          patientId = labour.patientId,
          deliveredAt = dto.deliveredAt ?: Instant.now(),
          deliveryMode = mode,
          presentation = dto.presentation,
          outcome = outcome,
          bloodLossMl = dto.bloodLossMl,
          episiotomy = dto.episiotomy ?: false,
          perinealTear = dto.perinealTear,
          complications = dto.complications,
          apgar1 = dto.apgar1,
          apgar5 = dto.apgar5,
          conductedBy = dto.conductedBy ?: actorId,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    labour.status = "delivered"
    labour.updatedBy = actorId
    labourRepository.save(labour)
    labour.registrationId?.let { regId ->
      registrationRepository.findById(regId).ifPresent { reg ->
        reg.status = "delivered"
        reg.updatedBy = actorId
        registrationRepository.save(reg)
      }
    }
    publish(
      "maternity.delivered",
      "delivery_record",
      delivery.id,
      labour.hospitalId,
      mapOf(
        "patientId" to labour.patientId,
        "deliveryMode" to mode,
        "outcome" to outcome,
      ),
    )
    return DeliveryView.from(delivery)
  }

  @Transactional(readOnly = true)
  fun listDeliveries(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<DeliveryView> = deliveryRepository.list(hospitalId, patientId).map { DeliveryView.from(it) }

  @Transactional(readOnly = true)
  fun getDeliveryForLabour(
    labourId: UUID,
    hospitalId: UUID?,
  ): DeliveryView {
    findLabour(labourId, hospitalId)
    val delivery =
      deliveryRepository.findByLabourAdmissionIdOrderByDeliveredAtDesc(labourId).firstOrNull()
        ?: throw IllegalArgumentException("MATERNITY_DELIVERY_NOT_FOUND")
    return DeliveryView.from(delivery)
  }

  @Transactional
  fun createNewborn(
    deliveryId: UUID,
    dto: NewbornCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): NewbornView {
    val delivery = findDelivery(deliveryId, hospitalId)
    val nicuAdmitted = dto.nicuAdmitted ?: false
    val newborn =
      newbornRepository.save(
        NewbornRecord(
          hospitalId = delivery.hospitalId,
          deliveryRecordId = deliveryId,
          motherPatientId = delivery.patientId,
          babyPatientId = dto.babyPatientId,
          sex = dto.sex,
          weightKg = dto.weightKg,
          lengthCm = dto.lengthCm,
          headCircumferenceCm = dto.headCircumferenceCm,
          apgar1 = dto.apgar1 ?: delivery.apgar1,
          apgar5 = dto.apgar5 ?: delivery.apgar5,
          apgar10 = dto.apgar10,
          resuscitation = dto.resuscitation,
          feedingType = dto.feedingType,
          status = dto.status ?: if (nicuAdmitted) "nicu" else "stable",
          nicuAdmitted = nicuAdmitted,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    if (dto.nicuAdmitted == true) {
      val nicu =
        nicuAdmissionRepository.save(
          NicuAdmission(
            hospitalId = delivery.hospitalId,
            newbornRecordId = newborn.id,
            patientId = newborn.babyPatientId,
            motherPatientId = newborn.motherPatientId,
            babyName = null,
            admittedAt = Instant.now(),
            indication = "NICU admission at birth",
            birthWeightKg = newborn.weightKg,
            currentWeightKg = newborn.weightKg,
            status = "admitted",
          ).also { it.createdBy = actorId },
        )
      publish(
        "maternity.nicu_admitted",
        "nicu_admission",
        nicu.id,
        delivery.hospitalId,
        mapOf(
          "newbornRecordId" to newborn.id,
          "motherPatientId" to newborn.motherPatientId,
        ),
      )
    }
    publish(
      "maternity.newborn_recorded",
      "newborn_record",
      newborn.id,
      delivery.hospitalId,
      mapOf(
        "deliveryRecordId" to deliveryId,
        "motherPatientId" to newborn.motherPatientId,
      ),
    )
    return NewbornView.from(newborn)
  }

  @Transactional(readOnly = true)
  fun listNewborns(
    deliveryId: UUID,
    hospitalId: UUID?,
  ): List<NewbornView> {
    findDelivery(deliveryId, hospitalId)
    return newbornRepository.findByDeliveryRecordIdOrderByCreatedAtAsc(deliveryId).map { NewbornView.from(it) }
  }

  @Transactional(readOnly = true)
  fun listAllNewborns(hospitalId: UUID?): List<NewbornView> = newbornRepository.list(hospitalId).map { NewbornView.from(it) }

  // --- Postnatal / discharge -------------------------------------------------

  @Transactional
  fun createPostnatalCare(
    dto: PostnatalCreateDto,
    actorId: UUID,
  ): PostnatalView {
    val delivery = dto.deliveryRecordId?.let { findDelivery(it, dto.hospitalId) }
    val registration = dto.registrationId?.let { findRegistration(it, dto.hospitalId) }
    if (delivery != null && dto.hospitalId != null) requireSameHospital(dto.hospitalId, delivery.hospitalId)
    if (registration != null && dto.hospitalId != null) requireSameHospital(dto.hospitalId, registration.hospitalId)
    val hospitalId =
      delivery?.hospitalId ?: registration?.hospitalId ?: dto.hospitalId ?: throw IllegalArgumentException("MATERNITY_HOSPITAL_REQUIRED")
    val patientId =
      delivery?.patientId ?: registration?.patientId ?: dto.patientId ?: throw IllegalArgumentException("MATERNITY_PATIENT_REQUIRED")
    val care =
      postnatalRepository.save(
        PostnatalCare(
          hospitalId = hospitalId,
          registrationId = dto.registrationId ?: delivery?.registrationId ?: registration?.id,
          deliveryRecordId = dto.deliveryRecordId,
          patientId = patientId,
          careDate = dto.careDate ?: LocalDate.now(),
          bpSystolic = dto.bpSystolic,
          bpDiastolic = dto.bpDiastolic,
          pulse = dto.pulse,
          temperature = dto.temperature,
          uterusInvolution = dto.uterusInvolution,
          lochia = dto.lochia,
          perineum = dto.perineum,
          breastfeeding = dto.breastfeeding,
          painScore = dto.painScore,
          complications = dto.complications,
          notes = dto.notes,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    publish("maternity.postnatal_recorded", "postnatal_care", care.id, hospitalId, mapOf("patientId" to patientId, "deliveryRecordId" to dto.deliveryRecordId))
    return PostnatalView.from(care)
  }

  @Transactional(readOnly = true)
  fun listPostnatalCare(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<PostnatalView> = postnatalRepository.list(hospitalId, patientId).map { PostnatalView.from(it) }

  @Transactional
  fun createDischarge(
    dto: DischargeCreateDto,
    actorId: UUID,
  ): DischargeView {
    val delivery = dto.deliveryRecordId?.let { findDelivery(it, dto.hospitalId) }
    val registration = dto.registrationId?.let { findRegistration(it, dto.hospitalId) }
    if (delivery != null && dto.hospitalId != null) requireSameHospital(dto.hospitalId, delivery.hospitalId)
    if (registration != null && dto.hospitalId != null) requireSameHospital(dto.hospitalId, registration.hospitalId)
    val hospitalId =
      delivery?.hospitalId ?: registration?.hospitalId ?: dto.hospitalId ?: throw IllegalArgumentException("MATERNITY_HOSPITAL_REQUIRED")
    val patientId =
      delivery?.patientId ?: registration?.patientId ?: dto.patientId ?: throw IllegalArgumentException("MATERNITY_PATIENT_REQUIRED")
    dto.admissionId?.let { admissionId ->
      val admission = admissionRepository.findById(admissionId).orElseThrow { IllegalArgumentException("MATERNITY_ADMISSION_NOT_FOUND") }
      requireSameHospital(hospitalId, admission.hospitalId)
      if (admission.patientId != patientId) throw IllegalArgumentException("MATERNITY_ADMISSION_PATIENT_MISMATCH")
    }
    val discharge =
      dischargeRepository.save(
        MaternityDischarge(
          hospitalId = hospitalId,
          registrationId = dto.registrationId ?: delivery?.registrationId ?: registration?.id,
          deliveryRecordId = dto.deliveryRecordId,
          patientId = patientId,
          admissionId = dto.admissionId,
          dischargedAt = dto.dischargedAt ?: Instant.now(),
          dischargeType = dto.dischargeType ?: "routine",
          motherCondition = dto.motherCondition,
          babyCondition = dto.babyCondition,
          followUpDate = dto.followUpDate,
          followUpPlan = dto.followUpPlan,
          medications = dto.medications,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    val regId = discharge.registrationId
    if (regId != null) {
      registrationRepository.findById(regId).ifPresent { reg ->
        reg.status = "discharged"
        reg.updatedBy = actorId
        registrationRepository.save(reg)
      }
    }
    publish("maternity.discharged", "maternity_discharge", discharge.id, hospitalId, mapOf("patientId" to patientId, "admissionId" to dto.admissionId))
    return DischargeView.from(discharge)
  }

  @Transactional(readOnly = true)
  fun listDischarges(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<DischargeView> = dischargeRepository.list(hospitalId, patientId).map { DischargeView.from(it) }

  // --- NICU ------------------------------------------------------------------

  @Transactional
  fun createNicuAdmission(
    dto: NicuAdmissionCreateDto,
    actorId: UUID,
  ): NicuAdmissionView {
    val newborn =
      dto.newbornRecordId?.let { id ->
        val row = newbornRepository.findById(id).orElseThrow { IllegalArgumentException("MATERNITY_NEWBORN_NOT_FOUND") }
        if (dto.hospitalId != null) requireSameHospital(dto.hospitalId, row.hospitalId)
        row
      }
    val hospitalId = newborn?.hospitalId ?: dto.hospitalId ?: throw IllegalArgumentException("MATERNITY_HOSPITAL_REQUIRED")
    val motherId = dto.motherPatientId ?: newborn?.motherPatientId
    val babyId = dto.patientId ?: newborn?.babyPatientId
    if (motherId == null && babyId == null && dto.babyName.isNullOrBlank()) throw IllegalArgumentException("MATERNITY_NICU_BABY_REQUIRED")
    val admission =
      nicuAdmissionRepository.save(
        NicuAdmission(
          hospitalId = hospitalId,
          newbornRecordId = dto.newbornRecordId,
          patientId = babyId,
          motherPatientId = motherId,
          babyName = dto.babyName,
          admittedAt = dto.admittedAt ?: Instant.now(),
          indication = dto.indication,
          birthWeightKg = dto.birthWeightKg ?: newborn?.weightKg,
          currentWeightKg = dto.currentWeightKg ?: dto.birthWeightKg ?: newborn?.weightKg,
          status = "admitted",
          bedLabel = dto.bedLabel,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    if (newborn != null) {
      newborn.nicuAdmitted = true
      newborn.status = "nicu"
      newborn.updatedBy = actorId
      newbornRepository.save(newborn)
    }
    publish(
      "maternity.nicu_admitted",
      "nicu_admission",
      admission.id,
      hospitalId,
      mapOf("newbornRecordId" to dto.newbornRecordId, "motherPatientId" to motherId),
    )
    return NicuAdmissionView.from(admission)
  }

  @Transactional(readOnly = true)
  fun listNicuAdmissions(
    status: String?,
    hospitalId: UUID?,
  ): List<NicuAdmissionView> = nicuAdmissionRepository.list(hospitalId, status).map { NicuAdmissionView.from(it) }

  @Transactional
  fun updateNicuStatus(
    id: UUID,
    dto: NicuStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): NicuAdmissionView {
    val admission = findNicuAdmission(id, hospitalId)
    val target = dto.status ?: throw IllegalArgumentException("MATERNITY_STATUS_REQUIRED")
    if (target !in NICU_STATUSES) throw IllegalArgumentException("MATERNITY_INVALID_NICU_STATUS")
    admission.status = target
    admission.updatedBy = actorId
    nicuAdmissionRepository.save(admission)
    if (target == "discharged") {
      admission.newbornRecordId?.let { newbornId ->
        newbornRepository.findById(newbornId).ifPresent { newborn ->
          newborn.status = "stable"
          newborn.updatedBy = actorId
          newbornRepository.save(newborn)
        }
      }
    }
    publish("maternity.nicu_status_changed", "nicu_admission", admission.id, admission.hospitalId, mapOf("status" to target))
    return NicuAdmissionView.from(admission)
  }

  @Transactional
  fun recordNicuVitals(
    nicuId: UUID,
    dto: NicuVitalsCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): NicuVitalsView {
    val admission = findNicuAdmission(nicuId, hospitalId)
    val vitals =
      nicuVitalsRepository.save(
        NicuVitals(
          hospitalId = admission.hospitalId,
          nicuAdmissionId = nicuId,
          recordedAt = dto.recordedAt ?: Instant.now(),
          temperature = dto.temperature,
          heartRate = dto.heartRate,
          respiratoryRate = dto.respiratoryRate,
          spo2 = dto.spo2,
          bpSystolic = dto.bpSystolic,
          bpDiastolic = dto.bpDiastolic,
          weightKg = dto.weightKg,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    dto.weightKg?.let { weight ->
      admission.currentWeightKg = weight
      admission.updatedBy = actorId
      nicuAdmissionRepository.save(admission)
    }
    publish("maternity.nicu_vitals_recorded", "nicu_vitals", vitals.id, admission.hospitalId, mapOf("nicuAdmissionId" to nicuId))
    return NicuVitalsView.from(vitals)
  }

  @Transactional(readOnly = true)
  fun listNicuVitals(
    nicuId: UUID,
    hospitalId: UUID?,
  ): List<NicuVitalsView> {
    findNicuAdmission(nicuId, hospitalId)
    return nicuVitalsRepository.findByNicuAdmissionIdOrderByRecordedAtDesc(nicuId).map { NicuVitalsView.from(it) }
  }

  @Transactional
  fun recordNicuFeed(
    nicuId: UUID,
    dto: NicuFeedCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): NicuFeedView {
    val admission = findNicuAdmission(nicuId, hospitalId)
    val feed =
      nicuFeedRepository.save(
        NicuFeed(
          hospitalId = admission.hospitalId,
          nicuAdmissionId = nicuId,
          fedAt = dto.fedAt ?: Instant.now(),
          feedType = dto.feedType,
          route = dto.route,
          volumeMl = dto.volumeMl,
          tolerance = dto.tolerance,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    publish("maternity.nicu_feed_recorded", "nicu_feed", feed.id, admission.hospitalId, mapOf("nicuAdmissionId" to nicuId))
    return NicuFeedView.from(feed)
  }

  @Transactional(readOnly = true)
  fun listNicuFeeds(
    nicuId: UUID,
    hospitalId: UUID?,
  ): List<NicuFeedView> {
    findNicuAdmission(nicuId, hospitalId)
    return nicuFeedRepository.findByNicuAdmissionIdOrderByFedAtDesc(nicuId).map { NicuFeedView.from(it) }
  }

  @Transactional
  fun recordNicuVentilation(
    nicuId: UUID,
    dto: NicuVentilationCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): NicuVentilationView {
    val admission = findNicuAdmission(nicuId, hospitalId)
    val mode = (dto.mode ?: "room_air").lowercase()
    if (mode !in VENTILATION_MODES) throw IllegalArgumentException("MATERNITY_INVALID_VENTILATION_MODE")
    val record =
      nicuVentilationRepository.save(
        NicuVentilation(
          hospitalId = admission.hospitalId,
          nicuAdmissionId = nicuId,
          recordedAt = dto.recordedAt ?: Instant.now(),
          mode = mode,
          fio2Percent = dto.fio2Percent,
          peep = dto.peep,
          rate = dto.rate,
          status = dto.status ?: "active",
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    publish("maternity.nicu_ventilation_recorded", "nicu_ventilation", record.id, admission.hospitalId, mapOf("nicuAdmissionId" to nicuId, "mode" to mode))
    return NicuVentilationView.from(record)
  }

  @Transactional(readOnly = true)
  fun listNicuVentilation(
    nicuId: UUID,
    hospitalId: UUID?,
  ): List<NicuVentilationView> {
    findNicuAdmission(nicuId, hospitalId)
    return nicuVentilationRepository.findByNicuAdmissionIdOrderByRecordedAtDesc(nicuId).map { NicuVentilationView.from(it) }
  }

  // --- lookups / helpers -----------------------------------------------------

  private fun findRegistration(
    id: UUID,
    hospitalId: UUID?,
  ): AncRegistration {
    val row = registrationRepository.findById(id).orElseThrow { IllegalArgumentException("MATERNITY_ANC_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    return row
  }

  private fun findLabour(
    id: UUID,
    hospitalId: UUID?,
  ): LabourAdmission {
    val row = labourRepository.findById(id).orElseThrow { IllegalArgumentException("MATERNITY_LABOUR_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    return row
  }

  private fun findDelivery(
    id: UUID,
    hospitalId: UUID?,
  ): DeliveryRecord {
    val row = deliveryRepository.findById(id).orElseThrow { IllegalArgumentException("MATERNITY_DELIVERY_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    return row
  }

  private fun findNicuAdmission(
    id: UUID,
    hospitalId: UUID?,
  ): NicuAdmission {
    val row = nicuAdmissionRepository.findById(id).orElseThrow { IllegalArgumentException("MATERNITY_NICU_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    return row
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "maternity-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  companion object {
    private val LABOUR_STATUSES = setOf("admitted", "in_labour", "delivered", "discharged")
    private val DELIVERY_MODES = setOf("normal", "assisted", "cesarean")
    private val DELIVERY_OUTCOMES = setOf("live_birth", "stillbirth")
    private val NICU_STATUSES = setOf("admitted", "discharged")
    private val VENTILATION_MODES = setOf("room_air", "oxygen", "cpap", "ventilator", "hfnc")
  }
}
