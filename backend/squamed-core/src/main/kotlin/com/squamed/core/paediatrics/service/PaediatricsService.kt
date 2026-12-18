package com.squamed.core.paediatrics.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.maternity.repository.NewbornRecordRepository
import com.squamed.core.paediatrics.api.ImmunisationAdministerDto
import com.squamed.core.paediatrics.api.ImmunisationRecordView
import com.squamed.core.paediatrics.api.ImmunisationScheduleCreateDto
import com.squamed.core.paediatrics.api.NewbornFollowupCreateDto
import com.squamed.core.paediatrics.api.NewbornFollowupView
import com.squamed.core.paediatrics.api.PaediatricAdmissionCreateDto
import com.squamed.core.paediatrics.api.PaediatricAdmissionStatusDto
import com.squamed.core.paediatrics.api.PaediatricAdmissionView
import com.squamed.core.paediatrics.api.PaediatricOpdVisitCreateDto
import com.squamed.core.paediatrics.api.PaediatricOpdVisitView
import com.squamed.core.paediatrics.domain.ImmunisationRecord
import com.squamed.core.paediatrics.domain.NewbornFollowup
import com.squamed.core.paediatrics.domain.PaediatricAdmission
import com.squamed.core.paediatrics.domain.PaediatricOpdVisit
import com.squamed.core.paediatrics.repository.ImmunisationRecordRepository
import com.squamed.core.paediatrics.repository.NewbornFollowupRepository
import com.squamed.core.paediatrics.repository.PaediatricAdmissionRepository
import com.squamed.core.paediatrics.repository.PaediatricOpdVisitRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class PaediatricsService(
  private val opdVisitRepository: PaediatricOpdVisitRepository,
  private val immunisationRepository: ImmunisationRecordRepository,
  private val admissionRepository: PaediatricAdmissionRepository,
  private val followupRepository: NewbornFollowupRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val ipdAdmissionRepository: AdmissionRepository,
  private val newbornRecordRepository: NewbornRecordRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  // --- Paediatric OPD --------------------------------------------------------

  @Transactional
  fun createOpdVisit(
    dto: PaediatricOpdVisitCreateDto,
    actorId: UUID,
  ): PaediatricOpdVisitView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("PAEDIATRICS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("PAEDIATRICS_PATIENT_REQUIRED")
    val patient = patientRecordRepository.findById(patientId).orElseThrow { IllegalArgumentException("PAEDIATRICS_PATIENT_NOT_FOUND") }
    requireSameHospital(hospitalId, patient.hospitalId)
    val visitDate = dto.visitDate ?: LocalDate.now()
    val ageMonths = dto.ageMonths ?: GrowthCalculator.ageMonthsAt(patient.dateOfBirth, visitDate)
    val growth = GrowthCalculator.calculate(ageMonths, dto.weightKg, dto.heightCm)
    val summary = immunisationSummary(patientId, hospitalId)
    val visit =
      opdVisitRepository.save(
        PaediatricOpdVisit(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = dto.encounterId,
          visitDate = visitDate,
          ageMonths = ageMonths,
          weightKg = dto.weightKg,
          heightCm = dto.heightCm,
          headCircumferenceCm = dto.headCircumferenceCm,
          bmi = growth.bmi,
          weightForAgePercentile = growth.weightForAgePercentile,
          heightForAgePercentile = growth.heightForAgePercentile,
          bmiPercentile = growth.bmiPercentile,
          growthStatus = growth.growthStatus,
          immunisationSummary = summary,
          chiefComplaint = dto.chiefComplaint,
          diagnosis = dto.diagnosis,
          treatmentPlan = dto.treatmentPlan,
          notes = dto.notes,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    publish(
      "paediatrics.opd_visit_recorded",
      "opd_visit",
      visit.id,
      hospitalId,
      mapOf(
        "patientId" to patientId,
        "ageMonths" to ageMonths,
        "growthStatus" to growth.growthStatus,
      ),
    )
    return PaediatricOpdVisitView.from(visit)
  }

  @Transactional(readOnly = true)
  fun listOpdVisits(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<PaediatricOpdVisitView> =
    opdVisitRepository.list(hospitalId, patientId).map { entity ->
      val view = PaediatricOpdVisitView.from(entity)
      val hid = view.hospitalId
      val pid = view.patientId
      if (hid != null && pid != null) view.copy(immunisationSummary = immunisationSummary(pid, hid)) else view
    }

  // --- Immunisation ----------------------------------------------------------

  @Transactional
  fun generateSchedule(
    dto: ImmunisationScheduleCreateDto,
    actorId: UUID,
  ): List<ImmunisationRecordView> {
    val patientId = dto.patientId ?: throw IllegalArgumentException("PAEDIATRICS_PATIENT_REQUIRED")
    val patient = patientRecordRepository.findById(patientId).orElseThrow { IllegalArgumentException("PAEDIATRICS_PATIENT_NOT_FOUND") }
    if (dto.hospitalId != null) requireSameHospital(dto.hospitalId, patient.hospitalId)
    val hospitalId = dto.hospitalId ?: patient.hospitalId ?: throw IllegalArgumentException("PAEDIATRICS_HOSPITAL_REQUIRED")
    val scheduleType = (dto.scheduleType ?: "IAP").uppercase()
    if (scheduleType !in SCHEDULE_TYPES) throw IllegalArgumentException("PAEDIATRICS_INVALID_SCHEDULE_TYPE")
    val birthDate = dto.birthDate ?: patient.dateOfBirth
    val existing = immunisationRepository.findByPatientIdAndScheduleTypeOrderByDueDateAsc(patientId, scheduleType)
    val existingKeys = existing.map { "${it.vaccineCode}:${it.doseNumber}" }.toSet()
    val specs = if (scheduleType == "UIP") UIP_SCHEDULE else IAP_SCHEDULE
    var created = 0
    for (spec in specs) {
      val key = "${spec.code}:${spec.dose}"
      if (key in existingKeys) continue
      immunisationRepository.save(
        ImmunisationRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          vaccineCode = spec.code,
          vaccineName = spec.name,
          scheduleType = scheduleType,
          doseNumber = spec.dose,
          dueDate = birthDate.plusDays(spec.ageDays.toLong()),
          status = "scheduled",
        ).also { it.createdBy = actorId },
      )
      created++
    }
    if (created > 0) {
      publish(
        "paediatrics.immunisation_scheduled",
        "immunisation_record",
        patientId,
        hospitalId,
        mapOf(
          "patientId" to patientId,
          "scheduleType" to scheduleType,
          "created" to created,
        ),
      )
    }
    return immunisationRepository.findByPatientIdAndScheduleTypeOrderByDueDateAsc(patientId, scheduleType).map { ImmunisationRecordView.from(it) }
  }

  @Transactional(readOnly = true)
  fun listImmunisation(
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<ImmunisationRecordView> {
    val today = LocalDate.now()
    val rows = immunisationRepository.list(hospitalId, patientId).map { ImmunisationRecordView.from(it, today) }
    val wanted = status?.lowercase()?.takeIf { it.isNotBlank() }
    return if (wanted == null) rows else rows.filter { it.status == wanted }
  }

  @Transactional(readOnly = true)
  fun listDueImmunisation(
    status: String?,
    hospitalId: UUID?,
  ): List<ImmunisationRecordView> {
    val today = LocalDate.now()
    val rows = immunisationRepository.findDue(hospitalId, today.plusDays(14)).map { ImmunisationRecordView.from(it, today) }
    val wanted = status?.lowercase()?.takeIf { it.isNotBlank() }
    return if (wanted == null) rows else rows.filter { it.status == wanted }
  }

  @Transactional
  fun administer(
    id: UUID,
    dto: ImmunisationAdministerDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ImmunisationRecordView {
    val record = immunisationRepository.findById(id).orElseThrow { IllegalArgumentException("PAEDIATRICS_IMMUNISATION_NOT_FOUND") }
    requireSameHospital(hospitalId, record.hospitalId)
    if (record.administeredDate != null) throw IllegalArgumentException("PAEDIATRICS_IMMUNISATION_ALREADY_ADMINISTERED")
    val administeredDate = dto.administeredDate ?: LocalDate.now()
    if (administeredDate.isBefore(record.dueDate.minusDays(7))) throw IllegalArgumentException("PAEDIATRICS_IMMUNISATION_TOO_EARLY")
    record.administeredDate = administeredDate
    record.batchNumber = dto.batchNumber
    record.site = dto.site
    record.route = dto.route
    record.notes = dto.notes
    record.administeredBy = actorId
    record.status = "administered"
    record.updatedBy = actorId
    immunisationRepository.save(record)
    publish(
      "paediatrics.immunisation_administered",
      "immunisation_record",
      record.id,
      record.hospitalId,
      mapOf(
        "patientId" to record.patientId,
        "vaccineCode" to record.vaccineCode,
        "doseNumber" to record.doseNumber,
      ),
    )
    return ImmunisationRecordView.from(record)
  }

  // --- Paediatric admission --------------------------------------------------

  @Transactional
  fun createAdmission(
    dto: PaediatricAdmissionCreateDto,
    actorId: UUID,
  ): PaediatricAdmissionView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("PAEDIATRICS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("PAEDIATRICS_PATIENT_REQUIRED")
    dto.admissionId?.let { admissionId ->
      val admission = ipdAdmissionRepository.findById(admissionId).orElseThrow { IllegalArgumentException("PAEDIATRICS_IPD_ADMISSION_NOT_FOUND") }
      requireSameHospital(hospitalId, admission.hospitalId)
      if (admission.patientId != patientId) throw IllegalArgumentException("PAEDIATRICS_ADMISSION_PATIENT_MISMATCH")
    }
    val admission =
      admissionRepository.save(
        PaediatricAdmission(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          wardId = dto.wardId,
          bedId = dto.bedId,
          admittedAt = dto.admittedAt ?: Instant.now(),
          reason = dto.reason,
          diagnosis = dto.diagnosis,
          status = "admitted",
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    publish(
      "paediatrics.admission_created",
      "paediatric_admission",
      admission.id,
      hospitalId,
      mapOf("patientId" to patientId, "admissionId" to dto.admissionId),
    )
    return PaediatricAdmissionView.from(admission)
  }

  @Transactional(readOnly = true)
  fun listAdmissions(
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<PaediatricAdmissionView> = admissionRepository.list(hospitalId, patientId, status).map { PaediatricAdmissionView.from(it) }

  @Transactional
  fun updateAdmissionStatus(
    id: UUID,
    dto: PaediatricAdmissionStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): PaediatricAdmissionView {
    val admission = admissionRepository.findById(id).orElseThrow { IllegalArgumentException("PAEDIATRICS_ADMISSION_NOT_FOUND") }
    requireSameHospital(hospitalId, admission.hospitalId)
    val target = dto.status ?: throw IllegalArgumentException("PAEDIATRICS_STATUS_REQUIRED")
    if (target !in ADMISSION_STATUSES) throw IllegalArgumentException("PAEDIATRICS_INVALID_ADMISSION_STATUS")
    admission.status = target
    if (target == "discharged" && admission.dischargedAt == null) admission.dischargedAt = Instant.now()
    admission.updatedBy = actorId
    admissionRepository.save(admission)
    publish("paediatrics.admission_status_changed", "paediatric_admission", admission.id, admission.hospitalId, mapOf("status" to target))
    return PaediatricAdmissionView.from(admission)
  }

  // --- Newborn follow-up -----------------------------------------------------

  @Transactional
  fun createNewbornFollowup(
    dto: NewbornFollowupCreateDto,
    actorId: UUID,
  ): NewbornFollowupView {
    val newborn =
      dto.newbornRecordId?.let { id ->
        val row = newbornRecordRepository.findById(id).orElseThrow { IllegalArgumentException("PAEDIATRICS_NEWBORN_NOT_FOUND") }
        if (dto.hospitalId != null) requireSameHospital(dto.hospitalId, row.hospitalId)
        row
      }
    val hospitalId = newborn?.hospitalId ?: dto.hospitalId ?: throw IllegalArgumentException("PAEDIATRICS_HOSPITAL_REQUIRED")
    val motherId = dto.motherPatientId ?: newborn?.motherPatientId
    val patientId = dto.patientId ?: newborn?.babyPatientId ?: motherId ?: throw IllegalArgumentException("PAEDIATRICS_PATIENT_REQUIRED")
    val followup =
      followupRepository.save(
        NewbornFollowup(
          hospitalId = hospitalId,
          patientId = patientId,
          motherPatientId = motherId,
          newbornRecordId = dto.newbornRecordId,
          followupDate = dto.followupDate ?: LocalDate.now(),
          ageDays = dto.ageDays,
          weightKg = dto.weightKg,
          feeding = dto.feeding,
          jaundice = dto.jaundice,
          temperature = dto.temperature,
          complications = dto.complications,
          immunisationNotes = dto.immunisationNotes,
          nextFollowupDate = dto.nextFollowupDate,
          notes = dto.notes,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    publish(
      "paediatrics.newborn_followup_recorded",
      "newborn_followup",
      followup.id,
      hospitalId,
      mapOf(
        "patientId" to patientId,
        "newbornRecordId" to dto.newbornRecordId,
      ),
    )
    return NewbornFollowupView.from(followup)
  }

  @Transactional(readOnly = true)
  fun listNewbornFollowups(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<NewbornFollowupView> = followupRepository.list(hospitalId, patientId).map { NewbornFollowupView.from(it) }

  // --- helpers ---------------------------------------------------------------

  private fun immunisationSummary(
    patientId: UUID,
    hospitalId: UUID,
  ): String {
    val today = LocalDate.now()
    val rows = immunisationRepository.list(hospitalId, patientId)
    if (rows.isEmpty()) return "No immunisation schedule generated"
    val administered = rows.count { it.administeredDate != null }
    val overdue = rows.count { it.administeredDate == null && it.dueDate.isBefore(today) }
    return "$administered of ${rows.size} doses administered, $overdue overdue"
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
        source = "paediatrics-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  private data class VaccineSpec(
    val code: String,
    val name: String,
    val dose: Int,
    val ageDays: Int,
  )

  companion object {
    private val SCHEDULE_TYPES = setOf("IAP", "UIP")
    private val ADMISSION_STATUSES = setOf("admitted", "discharged")

    private val IAP_SCHEDULE =
      listOf(
        VaccineSpec("BCG", "BCG", 1, 0),
        VaccineSpec("OPV", "Oral polio vaccine", 0, 0),
        VaccineSpec("HEPB", "Hepatitis B", 1, 0),
        VaccineSpec("DTWP", "DTwP", 1, 42),
        VaccineSpec("IPV", "Inactivated polio vaccine", 1, 42),
        VaccineSpec("HEPB", "Hepatitis B", 2, 42),
        VaccineSpec("HIB", "Haemophilus influenzae type b", 1, 42),
        VaccineSpec("ROTA", "Rotavirus", 1, 42),
        VaccineSpec("PCV", "Pneumococcal conjugate vaccine", 1, 42),
        VaccineSpec("DTWP", "DTwP", 2, 70),
        VaccineSpec("IPV", "Inactivated polio vaccine", 2, 70),
        VaccineSpec("HIB", "Haemophilus influenzae type b", 2, 70),
        VaccineSpec("ROTA", "Rotavirus", 2, 70),
        VaccineSpec("PCV", "Pneumococcal conjugate vaccine", 2, 70),
        VaccineSpec("DTWP", "DTwP", 3, 98),
        VaccineSpec("IPV", "Inactivated polio vaccine", 3, 98),
        VaccineSpec("HIB", "Haemophilus influenzae type b", 3, 98),
        VaccineSpec("ROTA", "Rotavirus", 3, 98),
        VaccineSpec("PCV", "Pneumococcal conjugate vaccine", 3, 98),
        VaccineSpec("HEPB", "Hepatitis B", 3, 180),
        VaccineSpec("MR", "Measles-rubella", 1, 270),
        VaccineSpec("JE", "Japanese encephalitis", 1, 270),
        VaccineSpec("HEPA", "Hepatitis A", 1, 365),
        VaccineSpec("MMR", "Measles-mumps-rubella", 1, 450),
        VaccineSpec("PCV", "Pneumococcal conjugate vaccine", 4, 450),
        VaccineSpec("DTWP", "DTwP", 4, 450),
        VaccineSpec("HEPA", "Hepatitis A", 2, 540),
        VaccineSpec("IPV", "Inactivated polio vaccine", 4, 540),
        VaccineSpec("DTWP", "DTwP", 5, 730),
        VaccineSpec("OPV", "Oral polio vaccine", 4, 730),
        VaccineSpec("DTWP", "DTwP", 6, 1825),
        VaccineSpec("MR", "Measles-rubella", 2, 1825),
        VaccineSpec("TD", "Tetanus-diphtheria", 1, 3650),
        VaccineSpec("TD", "Tetanus-diphtheria", 2, 5840),
      )

    private val UIP_SCHEDULE =
      listOf(
        VaccineSpec("BCG", "BCG", 1, 0),
        VaccineSpec("OPV", "Oral polio vaccine", 0, 0),
        VaccineSpec("HEPB", "Hepatitis B", 1, 0),
        VaccineSpec("OPV", "Oral polio vaccine", 1, 42),
        VaccineSpec("PENTA", "Pentavalent (DPT-HepB-Hib)", 1, 42),
        VaccineSpec("ROTA", "Rotavirus", 1, 42),
        VaccineSpec("PCV", "Pneumococcal conjugate vaccine", 1, 42),
        VaccineSpec("IPV", "Inactivated polio vaccine", 1, 42),
        VaccineSpec("OPV", "Oral polio vaccine", 2, 70),
        VaccineSpec("PENTA", "Pentavalent (DPT-HepB-Hib)", 2, 70),
        VaccineSpec("ROTA", "Rotavirus", 2, 70),
        VaccineSpec("PCV", "Pneumococcal conjugate vaccine", 2, 70),
        VaccineSpec("OPV", "Oral polio vaccine", 3, 98),
        VaccineSpec("PENTA", "Pentavalent (DPT-HepB-Hib)", 3, 98),
        VaccineSpec("ROTA", "Rotavirus", 3, 98),
        VaccineSpec("PCV", "Pneumococcal conjugate vaccine", 3, 98),
        VaccineSpec("IPV", "Inactivated polio vaccine", 2, 98),
        VaccineSpec("MR", "Measles-rubella", 1, 270),
        VaccineSpec("JE", "Japanese encephalitis", 1, 270),
        VaccineSpec("PCV", "Pneumococcal conjugate vaccine", 4, 450),
        VaccineSpec("DPT", "Diphtheria-pertussis-tetanus booster", 1, 450),
        VaccineSpec("MR", "Measles-rubella", 2, 450),
        VaccineSpec("DPT", "Diphtheria-pertussis-tetanus booster", 2, 1825),
        VaccineSpec("TD", "Tetanus-diphtheria", 1, 3650),
        VaccineSpec("TD", "Tetanus-diphtheria", 2, 5840),
      )
  }
}
