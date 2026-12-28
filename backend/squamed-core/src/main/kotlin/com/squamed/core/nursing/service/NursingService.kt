package com.squamed.core.nursing.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.encounter.repository.PrescriptionRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.masterdata.repository.DrugRepository
import com.squamed.core.medsafety.domain.IndiaDrugRules
import com.squamed.core.nursing.api.AssessmentTemplateDto
import com.squamed.core.nursing.api.BcmaAdministerDto
import com.squamed.core.nursing.api.BcmaAdministerResultView
import com.squamed.core.nursing.api.BcmaVerifyDto
import com.squamed.core.nursing.api.BcmaVerifyView
import com.squamed.core.nursing.api.CarePlanApplyDto
import com.squamed.core.nursing.api.CarePlanTemplateDto
import com.squamed.core.nursing.api.DeteriorationBundleCreateDto
import com.squamed.core.nursing.api.DeteriorationBundleStatusDto
import com.squamed.core.nursing.api.DeteriorationBundleView
import com.squamed.core.nursing.api.EarlyWarningCreateDto
import com.squamed.core.nursing.api.EarlyWarningScoreView
import com.squamed.core.nursing.api.InfusionPumpCreateDto
import com.squamed.core.nursing.api.InfusionPumpRecordView
import com.squamed.core.nursing.api.MarAdministerDto
import com.squamed.core.nursing.api.MarCreateDto
import com.squamed.core.nursing.api.MarOmitDto
import com.squamed.core.nursing.api.MarScheduleDto
import com.squamed.core.nursing.api.MarStatusDto
import com.squamed.core.nursing.api.MarView
import com.squamed.core.nursing.api.NursingAssessmentCreateDto
import com.squamed.core.nursing.api.NursingAssessmentView
import com.squamed.core.nursing.api.NursingCarePlanCreateDto
import com.squamed.core.nursing.api.NursingCarePlanStatusDto
import com.squamed.core.nursing.api.NursingCarePlanView
import com.squamed.core.nursing.api.NursingHandoverCreateDto
import com.squamed.core.nursing.api.NursingHandoverView
import com.squamed.core.nursing.api.NursingNoteCreateDto
import com.squamed.core.nursing.api.NursingNoteView
import com.squamed.core.nursing.api.PatientWorkloadView
import com.squamed.core.nursing.api.RiskAssessmentCreateDto
import com.squamed.core.nursing.api.RiskAssessmentView
import com.squamed.core.nursing.api.RiskScaleDto
import com.squamed.core.nursing.api.SchedulablePrescriptionView
import com.squamed.core.nursing.api.VitalsCreateDto
import com.squamed.core.nursing.api.VitalsView
import com.squamed.core.nursing.domain.AssessmentTemplate
import com.squamed.core.nursing.domain.CarePlanTemplate
import com.squamed.core.nursing.domain.DeteriorationBundle
import com.squamed.core.nursing.domain.EarlyWarningScore
import com.squamed.core.nursing.domain.InfusionPumpRecord
import com.squamed.core.nursing.domain.MedicationAdministrationRecord
import com.squamed.core.nursing.domain.NursingAssessment
import com.squamed.core.nursing.domain.NursingCarePlan
import com.squamed.core.nursing.domain.NursingHandover
import com.squamed.core.nursing.domain.NursingNote
import com.squamed.core.nursing.domain.RiskAssessment
import com.squamed.core.nursing.domain.RiskScale
import com.squamed.core.nursing.domain.VitalsEntry
import com.squamed.core.nursing.repository.AssessmentTemplateRepository
import com.squamed.core.nursing.repository.CarePlanTemplateRepository
import com.squamed.core.nursing.repository.DeteriorationBundleRepository
import com.squamed.core.nursing.repository.EarlyWarningScoreRepository
import com.squamed.core.nursing.repository.InfusionPumpRecordRepository
import com.squamed.core.nursing.repository.MedicationAdministrationRecordRepository
import com.squamed.core.nursing.repository.NursingAssessmentRepository
import com.squamed.core.nursing.repository.NursingCarePlanRepository
import com.squamed.core.nursing.repository.NursingHandoverRepository
import com.squamed.core.nursing.repository.NursingNoteRepository
import com.squamed.core.nursing.repository.RiskAssessmentRepository
import com.squamed.core.nursing.repository.RiskScaleRepository
import com.squamed.core.nursing.repository.VitalsEntryRepository
import com.squamed.core.task.api.TaskCreateDto
import com.squamed.core.task.service.TaskService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class NursingService(
  private val assessmentRepository: NursingAssessmentRepository,
  private val carePlanRepository: NursingCarePlanRepository,
  private val noteRepository: NursingNoteRepository,
  private val handoverRepository: NursingHandoverRepository,
  private val vitalsRepository: VitalsEntryRepository,
  private val marRepository: MedicationAdministrationRecordRepository,
  private val riskAssessmentRepository: RiskAssessmentRepository,
  private val assessmentTemplateRepository: AssessmentTemplateRepository,
  private val carePlanTemplateRepository: CarePlanTemplateRepository,
  private val riskScaleRepository: RiskScaleRepository,
  private val prescriptionRepository: PrescriptionRepository,
  private val drugRepository: DrugRepository,
  private val patientRecordLookup: com.squamed.core.patient.repository.PatientRecordRepository,
  private val taskService: TaskService,
  private val eventPublisher: DomainEventPublisher,
  private val infusionPumpRecordRepository: InfusionPumpRecordRepository,
  private val earlyWarningScoreRepository: EarlyWarningScoreRepository,
  private val deteriorationBundleRepository: DeteriorationBundleRepository,
  private val admissionRepository: com.squamed.core.ipd.repository.AdmissionRepository,
) {
  @Transactional
  fun createAssessment(
    dto: NursingAssessmentCreateDto,
    actorId: UUID,
  ): NursingAssessmentView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("NURSING_PATIENT_REQUIRED")
    val assessmentType = dto.assessmentType ?: throw IllegalArgumentException("NURSING_ASSESSMENT_TYPE_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("NURSING_HOSPITAL_REQUIRED")
    // 04.03: a template (when given) defines the required fields.
    var templateCode: String? = null
    var fieldsJson: String? = null
    if (dto.templateCode != null) {
      val template =
        assessmentTemplateRepository.findByHospitalIdAndCode(hospitalId, dto.templateCode)
          ?: throw IllegalArgumentException("ASSESSMENT_TEMPLATE_NOT_FOUND")
      if (!template.isActive) throw IllegalArgumentException("ASSESSMENT_TEMPLATE_INACTIVE")
      val required = OBJECT_MAPPER.readTree(template.fieldsJson).map { it.asText() }
      required.forEach { field ->
        if (dto.fields[field].isNullOrBlank()) throw IllegalArgumentException("ASSESSMENT_FIELD_REQUIRED")
      }
      templateCode = template.code
      fieldsJson = OBJECT_MAPPER.writeValueAsString(dto.fields)
    }
    val assessment =
      assessmentRepository.save(
        NursingAssessment(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          assessmentType = assessmentType,
          findings = dto.findings,
          riskLevel = dto.riskLevel,
          assessedBy = actorId,
          templateCode = templateCode,
          fieldsJson = fieldsJson,
        ).also { it.createdBy = actorId },
      )
    return NursingAssessmentView.from(assessment)
  }

  // -- 04.03 configurable assessment forms --

  @Transactional
  fun upsertAssessmentTemplate(
    dto: AssessmentTemplateDto,
    hospitalId: UUID,
  ): AssessmentTemplateDto {
    if (dto.code.isBlank() || dto.name.isBlank()) throw IllegalArgumentException("ASSESSMENT_TEMPLATE_FIELDS_REQUIRED")
    if (dto.fields.isEmpty() || dto.fields.any { it.isBlank() }) throw IllegalArgumentException("ASSESSMENT_TEMPLATE_FIELDS_REQUIRED")
    val template =
      assessmentTemplateRepository.findByHospitalIdAndCode(hospitalId, dto.code)
        ?: AssessmentTemplate(hospitalId = hospitalId, code = dto.code, name = dto.name, fieldsJson = "[]")
    template.name = dto.name
    template.fieldsJson = OBJECT_MAPPER.writeValueAsString(dto.fields)
    template.isActive = dto.isActive
    return AssessmentTemplateDto.from(assessmentTemplateRepository.save(template))
  }

  @Transactional(readOnly = true)
  fun listAssessmentTemplates(hospitalId: UUID): List<AssessmentTemplateDto> =
    assessmentTemplateRepository.findByHospitalIdOrderByCode(hospitalId).map { AssessmentTemplateDto.from(it) }

  // -- 04.03 care-plan templates (problem -> intervention -> goal) --

  @Transactional
  fun upsertCarePlanTemplate(
    dto: CarePlanTemplateDto,
    hospitalId: UUID,
  ): CarePlanTemplateDto {
    if (dto.code.isBlank() || dto.name.isBlank() || dto.problem.isBlank()) throw IllegalArgumentException("CAREPLAN_TEMPLATE_FIELDS_REQUIRED")
    val template =
      carePlanTemplateRepository.findByHospitalIdAndCode(hospitalId, dto.code)
        ?: CarePlanTemplate(hospitalId = hospitalId, code = dto.code, name = dto.name, problem = dto.problem)
    template.name = dto.name
    template.problem = dto.problem
    template.goal = dto.goal
    template.interventions = dto.interventions
    template.isActive = dto.isActive
    return CarePlanTemplateDto.from(carePlanTemplateRepository.save(template))
  }

  @Transactional(readOnly = true)
  fun listCarePlanTemplates(hospitalId: UUID): List<CarePlanTemplateDto> =
    carePlanTemplateRepository.findByHospitalIdOrderByCode(hospitalId).map { CarePlanTemplateDto.from(it) }

  @Transactional
  fun applyCarePlanTemplate(
    dto: CarePlanApplyDto,
    actorId: UUID,
  ): NursingCarePlanView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("NURSING_HOSPITAL_REQUIRED")
    val template =
      carePlanTemplateRepository.findByHospitalIdAndCode(hospitalId, dto.templateCode)
        ?: throw IllegalArgumentException("CAREPLAN_TEMPLATE_NOT_FOUND")
    if (!template.isActive) throw IllegalArgumentException("CAREPLAN_TEMPLATE_INACTIVE")
    val plan =
      carePlanRepository.save(
        NursingCarePlan(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          admissionId = dto.admissionId,
          title = template.name,
          goal = template.goal,
          interventions = template.interventions,
          problem = template.problem,
          templateCode = template.code,
        ).also { it.createdBy = actorId },
      )
    publishCarePlan(plan, "applied")
    return NursingCarePlanView.from(plan)
  }

  // -- 04.03 configurable risk scales --

  @Transactional
  fun upsertRiskScale(
    dto: RiskScaleDto,
    hospitalId: UUID,
  ): RiskScaleDto {
    if (dto.code.isBlank() || dto.name.isBlank()) throw IllegalArgumentException("RISK_SCALE_FIELDS_REQUIRED")
    if (dto.lowMax < dto.minScore || dto.moderateMax < dto.lowMax) throw IllegalArgumentException("RISK_SCALE_THRESHOLDS_INVALID")
    val scale =
      riskScaleRepository.findByHospitalIdAndCode(hospitalId, dto.code)
        ?: RiskScale(hospitalId = hospitalId, code = dto.code, name = dto.name, lowMax = dto.lowMax, moderateMax = dto.moderateMax)
    scale.name = dto.name
    scale.minScore = dto.minScore
    scale.lowMax = dto.lowMax
    scale.moderateMax = dto.moderateMax
    scale.isActive = dto.isActive
    return RiskScaleDto.from(riskScaleRepository.save(scale))
  }

  @Transactional(readOnly = true)
  fun listRiskScales(hospitalId: UUID): List<RiskScaleDto> = riskScaleRepository.findByHospitalIdOrderByCode(hospitalId).map { RiskScaleDto.from(it) }

  @Transactional(readOnly = true)
  fun listAssessments(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<NursingAssessmentView> {
    val rows =
      if (patientId != null) {
        assessmentRepository.findByPatientIdOrderByAssessedAtDesc(patientId, hospitalId)
      } else {
        assessmentRepository.findAllByHospital(hospitalId)
      }
    return rows.sortedByDescending { it.assessedAt }.map { NursingAssessmentView.from(it) }
  }

  @Transactional
  fun createCarePlan(
    dto: NursingCarePlanCreateDto,
    actorId: UUID,
  ): NursingCarePlanView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("NURSING_PATIENT_REQUIRED")
    val title = dto.title ?: throw IllegalArgumentException("NURSING_CAREPLAN_TITLE_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("NURSING_HOSPITAL_REQUIRED")
    val plan =
      carePlanRepository.save(
        NursingCarePlan(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          title = title,
          goal = dto.goal,
          interventions = dto.interventions,
          problem = dto.problem,
        ).also { it.createdBy = actorId },
      )
    publishCarePlan(plan, "created")
    return NursingCarePlanView.from(plan)
  }

  @Transactional(readOnly = true)
  fun listCarePlans(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<NursingCarePlanView> {
    val rows =
      if (patientId != null) {
        carePlanRepository.findByPatientIdOrderByCreatedAtDesc(patientId, hospitalId)
      } else {
        carePlanRepository.findAllByHospital(hospitalId)
      }
    return rows.sortedByDescending { it.createdAt ?: Instant.EPOCH }.map { NursingCarePlanView.from(it) }
  }

  @Transactional
  fun updateCarePlanStatus(
    id: UUID,
    dto: NursingCarePlanStatusDto,
    actorId: UUID,
  ): NursingCarePlanView {
    val plan = carePlanRepository.findById(id).orElseThrow { IllegalArgumentException("NURSING_CAREPLAN_NOT_FOUND") }
    val status = dto.status ?: throw IllegalArgumentException("NURSING_CAREPLAN_STATUS_REQUIRED")
    if (status !in CAREPLAN_STATUSES) throw IllegalArgumentException("NURSING_CAREPLAN_INVALID_STATUS")
    val now = Instant.now()
    plan.status = status
    plan.updatedBy = actorId
    if (status == "completed") {
      plan.completedAt = now
    } else {
      plan.completedAt = null
    }
    carePlanRepository.save(plan)
    publishCarePlan(plan, status)
    return NursingCarePlanView.from(plan)
  }

  @Transactional
  fun createNote(
    dto: NursingNoteCreateDto,
    actorId: UUID,
  ): NursingNoteView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("NURSING_PATIENT_REQUIRED")
    val content = dto.content ?: throw IllegalArgumentException("NURSING_NOTE_CONTENT_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("NURSING_HOSPITAL_REQUIRED")
    val note =
      noteRepository.save(
        NursingNote(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          noteType = dto.noteType ?: "progress",
          content = content,
          authoredBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return NursingNoteView.from(note)
  }

  @Transactional(readOnly = true)
  fun listNotes(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<NursingNoteView> {
    val rows =
      if (patientId != null) {
        noteRepository.findByPatientIdOrderByAuthoredAtDesc(patientId, hospitalId)
      } else {
        noteRepository.findAllByHospital(hospitalId)
      }
    return rows.sortedByDescending { it.authoredAt }.map { NursingNoteView.from(it) }
  }

  @Transactional
  fun createHandover(
    dto: NursingHandoverCreateDto,
    actorId: UUID,
  ): NursingHandoverView {
    val shift = dto.shift ?: throw IllegalArgumentException("NURSING_HANDOVER_SHIFT_REQUIRED")
    if (shift !in SHIFTS) throw IllegalArgumentException("NURSING_HANDOVER_INVALID_SHIFT")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("NURSING_HOSPITAL_REQUIRED")
    val handover =
      handoverRepository.save(
        NursingHandover(
          hospitalId = hospitalId,
          wardId = dto.wardId,
          shift = shift,
          situation = dto.situation,
          background = dto.background,
          assessment = dto.assessment,
          recommendation = dto.recommendation,
          authoredBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return NursingHandoverView.from(handover)
  }

  @Transactional(readOnly = true)
  fun listHandovers(
    wardId: UUID?,
    hospitalId: UUID?,
  ): List<NursingHandoverView> {
    val rows =
      if (wardId != null) {
        handoverRepository.findByWardIdOrderByAuthoredAtDesc(wardId, hospitalId)
      } else {
        handoverRepository.findAllByOrderByAuthoredAtDesc(hospitalId)
      }
    return rows.map { NursingHandoverView.from(it) }
  }

  @Transactional
  fun recordVitals(
    dto: VitalsCreateDto,
    actorId: UUID,
  ): VitalsView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("NURSING_PATIENT_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("NURSING_HOSPITAL_REQUIRED")
    val vitals =
      vitalsRepository.save(
        VitalsEntry(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          systolic = dto.systolic,
          diastolic = dto.diastolic,
          heartRate = dto.heartRate,
          respiratoryRate = dto.respiratoryRate,
          temperature = dto.temperature,
          oxygenSaturation = dto.oxygenSaturation,
          gcs = dto.gcs,
          recordedBy = actorId,
          recordedAt = dto.recordedAt ?: Instant.now(),
        ).also { it.createdBy = actorId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "nursing.vitals_recorded",
        occurredAt = Instant.now(),
        source = "nursing-service",
        entityType = "vitals_entry",
        entityId = vitals.id,
        hospitalId = hospitalId,
        payload = mapOf("patientId" to patientId),
      ),
    )
    return VitalsView.from(vitals)
  }

  @Transactional(readOnly = true)
  fun listVitals(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<VitalsView> {
    val rows =
      if (patientId != null) {
        vitalsRepository.findByPatientIdOrderByRecordedAtDesc(patientId, hospitalId)
      } else {
        vitalsRepository.findAllByHospital(hospitalId)
      }
    return rows.sortedByDescending { it.recordedAt }.map { VitalsView.from(it) }
  }

  @Transactional
  fun createMar(
    dto: MarCreateDto,
    actorId: UUID,
  ): MarView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("NURSING_PATIENT_REQUIRED")
    val medicationName = dto.medicationName ?: throw IllegalArgumentException("NURSING_MAR_MEDICATION_REQUIRED")
    val scheduledAt = dto.scheduledAt ?: throw IllegalArgumentException("NURSING_MAR_SCHEDULED_AT_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("NURSING_HOSPITAL_REQUIRED")
    val mar =
      marRepository.save(
        MedicationAdministrationRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          medicationName = medicationName,
          dose = dto.dose,
          route = dto.route,
          scheduledAt = scheduledAt,
        ).also { it.createdBy = actorId },
      )
    return MarView.from(mar)
  }

  @Transactional(readOnly = true)
  fun listMar(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<MarView> {
    val rows =
      if (patientId != null) {
        marRepository.findByPatientIdOrderByScheduledAtDesc(patientId, hospitalId)
      } else {
        marRepository.findAllByHospital(hospitalId)
      }
    return rows.sortedByDescending { it.scheduledAt }.map { MarView.from(it) }
  }

  @Transactional
  fun updateMarStatus(
    id: UUID,
    dto: MarStatusDto,
    actorId: UUID,
  ): MarView {
    val mar = marRepository.findById(id).orElseThrow { IllegalArgumentException("NURSING_MAR_NOT_FOUND") }
    val status = dto.status ?: throw IllegalArgumentException("NURSING_MAR_STATUS_REQUIRED")
    if (status !in MAR_STATUSES) throw IllegalArgumentException("NURSING_MAR_INVALID_STATUS")
    val now = Instant.now()
    mar.status = status
    mar.updatedBy = actorId
    when (status) {
      "administered" -> {
        mar.administeredAt = now
        mar.administeredBy = actorId
        mar.omittedReason = null
      }

      "omitted" -> {
        mar.omittedReason = dto.omittedReason
        mar.administeredAt = null
        mar.administeredBy = null
      }

      else -> {
        mar.administeredAt = null
        mar.administeredBy = null
        mar.omittedReason = null
      }
    }
    marRepository.save(mar)
    if (status == "administered") {
      publishMar(mar, "nursing.medication_administered", mapOf("patientId" to mar.patientId, "medicationName" to mar.medicationName))
    }
    return MarView.from(mar)
  }

  // -- 04.02 eMAR: schedule from an active prescription, barcode-checked administration, omissions --

  @Transactional(readOnly = true)
  fun schedulablePrescriptions(
    patientId: UUID?,
    admissionId: UUID?,
    hospitalId: UUID?,
  ): List<SchedulablePrescriptionView> {
    val resolvedPatientId =
      if (admissionId != null) {
        val admission =
          admissionRepository.findById(admissionId).orElseThrow { IllegalArgumentException("ADMISSION_NOT_FOUND") }
        if (hospitalId != null) requireSameHospital(hospitalId, admission.hospitalId)
        if (patientId != null && patientId != admission.patientId) throw IllegalArgumentException("NURSING_PATIENT_ADMISSION_MISMATCH")
        admission.patientId
      } else {
        patientId ?: throw IllegalArgumentException("NURSING_PATIENT_REQUIRED")
      }
    val patient =
      patientRecordLookup.findById(resolvedPatientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    if (hospitalId != null && patient.hospitalId != null) requireSameHospital(hospitalId, patient.hospitalId)
    return prescriptionRepository
      .findByPatientId(resolvedPatientId)
      .filter { it.status == "prescribed" || it.status == "active" }
      .sortedByDescending { it.prescribedAt ?: it.createdAt ?: Instant.EPOCH }
      .map { rx ->
        val frequency = rx.frequency?.trim()?.uppercase()
        val isPrn = frequency == "PRN" || rx.isPrn
        SchedulablePrescriptionView.from(rx, isPrn, if (isPrn) null else frequency?.let { FREQUENCY_HOURS[it] })
      }
  }

  @Transactional
  fun scheduleMar(
    dto: MarScheduleDto,
    actorId: UUID,
  ): List<MarView> {
    val prescription = prescriptionRepository.findById(dto.prescriptionId).orElseThrow { IllegalArgumentException("PRESCRIPTION_NOT_FOUND") }
    if (prescription.status != "prescribed" && prescription.status != "active") throw IllegalArgumentException("PRESCRIPTION_NOT_ACTIVE")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("NURSING_HOSPITAL_REQUIRED")
    val frequency = prescription.frequency?.trim()?.uppercase()
    val isPrn = frequency == "PRN" || prescription.isPrn
    val intervalHours = frequency?.let { FREQUENCY_HOURS[it] }
    val doseCount = dto.doses ?: 1
    if (!isPrn && intervalHours == null && doseCount > 1) throw IllegalArgumentException("MAR_FREQUENCY_UNSCHEDULABLE")
    val start = dto.startAt ?: Instant.now()
    val drug = prescription.drugId?.let { drugRepository.findById(it).orElse(null) }
    val safetyText =
      listOfNotNull(
        prescription.drugName,
        prescription.genericName,
        prescription.brandName,
        drug?.name,
        drug?.genericName,
        drug?.brandName,
        drug?.category,
        drug?.atcCode,
      ).joinToString(" ")
    val highAlert =
      HIGH_ALERT_TOKENS.any { token -> safetyText.lowercase().contains(token) } ||
        IndiaDrugRules.isHighAlert(safetyText) ||
        IndiaDrugRules.isChemo(safetyText)
    val rows =
      (0 until doseCount.coerceAtLeast(1)).map { index ->
        marRepository.save(
          MedicationAdministrationRecord(
            hospitalId = hospitalId,
            patientId = prescription.patientId,
            admissionId = dto.admissionId,
            medicationName = prescription.drugName,
            dose = prescription.dose,
            route = prescription.route,
            scheduledAt = if (intervalHours != null) start.plus(Duration.ofHours(intervalHours * index)) else start,
            prescriptionId = prescription.id,
            drugCode = prescription.drugId?.toString() ?: prescription.drugName,
            isPrn = isPrn,
            highAlert = highAlert,
          ).also { it.createdBy = actorId },
        )
      }
    rows.forEach { row ->
      publishMar(row, "nursing.dose_scheduled", mapOf("patientId" to row.patientId, "scheduledAt" to row.scheduledAt.toString()))
    }
    return rows.map { MarView.from(it) }
  }

  @Transactional
  fun administerMar(
    id: UUID,
    dto: MarAdministerDto,
    actorId: UUID,
  ): MarView {
    val mar = marRepository.findById(id).orElseThrow { IllegalArgumentException("NURSING_MAR_NOT_FOUND") }
    if (mar.status != "scheduled") throw IllegalArgumentException("MAR_NOT_SCHEDULED")
    // Barcode patient + drug hard block (SAFETY: mismatch = block).
    val patientBarcode = dto.patientBarcode?.trim()
    val drugBarcode = dto.drugBarcode?.trim()
    if (patientBarcode.isNullOrEmpty() || drugBarcode.isNullOrEmpty()) throw IllegalArgumentException("MAR_BARCODE_REQUIRED")
    val patient = patientRecordLookup.findById(mar.patientId).orElse(null)
    val expectedPatient = patient?.mrn ?: patient?.id?.toString()
    if (expectedPatient != null && patientBarcode != expectedPatient) throw IllegalStateException("MAR_BARCODE_MISMATCH")
    if (mar.drugCode != null && drugBarcode != mar.drugCode) throw IllegalStateException("MAR_BARCODE_MISMATCH")
    // PRN doses need a reason.
    val prnReason = dto.prnReason?.trim()
    if (mar.isPrn && prnReason.isNullOrEmpty()) throw IllegalArgumentException("MAR_PRN_REASON_REQUIRED")
    // High-alert doses need a second checker who is not the administrator.
    if (mar.highAlert) {
      val checker = dto.secondCheckerId ?: throw IllegalArgumentException("HIGH_ALERT_SECOND_CHECK_REQUIRED")
      if (checker == actorId) throw IllegalArgumentException("HIGH_ALERT_SECOND_CHECK_REQUIRED")
    }
    val now = Instant.now()
    mar.status = "administered"
    mar.administeredAt = now
    mar.administeredBy = actorId
    mar.omittedReason = null
    mar.omissionCode = null
    mar.secondCheckerId = dto.secondCheckerId
    mar.barcodeVerified = true
    mar.prnReason = prnReason
    mar.updatedBy = actorId
    marRepository.save(mar)
    publishMar(mar, "nursing.dose_administered", mapOf("patientId" to mar.patientId, "medicationName" to mar.medicationName))
    return MarView.from(mar)
  }

  @Transactional
  fun omitMar(
    id: UUID,
    dto: MarOmitDto,
    actorId: UUID,
  ): MarView {
    val mar = marRepository.findById(id).orElseThrow { IllegalArgumentException("NURSING_MAR_NOT_FOUND") }
    if (mar.status != "scheduled") throw IllegalArgumentException("MAR_NOT_SCHEDULED")
    val code = dto.code.trim().uppercase()
    if (code !in OMISSION_CODES) throw IllegalArgumentException("MAR_OMISSION_CODE_INVALID")
    val reason = dto.reason?.trim()
    if (reason.isNullOrEmpty()) throw IllegalArgumentException("MAR_OMISSION_REASON_REQUIRED")
    mar.status = "omitted"
    mar.omissionCode = code
    mar.omittedReason = reason
    mar.administeredAt = null
    mar.administeredBy = null
    mar.updatedBy = actorId
    marRepository.save(mar)
    publishMar(mar, "nursing.dose_omitted", mapOf("patientId" to mar.patientId, "code" to code, "reason" to reason))
    // Omission notifies the prescriber through the task engine (unassigned if the rx has no prescriber).
    if (dto.notifyDoctor != false) {
      val rx = mar.prescriptionId?.let { prescriptionRepository.findById(it).orElse(null) }
      taskService.createTask(
        TaskCreateDto(
          hospitalId = mar.hospitalId,
          title = "Omitted dose: ${mar.medicationName}",
          description = "$code - $reason",
          assigneeId = rx?.prescribedBy,
          priority = "high",
          relatedType = "MAR",
          relatedId = mar.id,
        ),
        actorId,
      )
    }
    return MarView.from(mar)
  }

  private fun publishMar(
    mar: MedicationAdministrationRecord,
    eventType: String,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "nursing-service",
        entityType = "medication_administration_record",
        entityId = mar.id,
        hospitalId = mar.hospitalId,
        payload = payload,
      ),
    )
  }

  @Transactional
  fun createRiskAssessment(
    dto: RiskAssessmentCreateDto,
    actorId: UUID,
  ): RiskAssessmentView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("NURSING_PATIENT_REQUIRED")
    val riskType = dto.riskType ?: throw IllegalArgumentException("NURSING_RISK_TYPE_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("NURSING_HOSPITAL_REQUIRED")
    // 04.03: a configured scale derives the level from the score.
    var level = dto.level
    var scaleCode: String? = null
    if (dto.scaleCode != null) {
      val scale =
        riskScaleRepository.findByHospitalIdAndCode(hospitalId, dto.scaleCode)
          ?: throw IllegalArgumentException("RISK_SCALE_NOT_FOUND")
      if (!scale.isActive) throw IllegalArgumentException("RISK_SCALE_INACTIVE")
      val score = dto.score ?: throw IllegalArgumentException("RISK_SCORE_REQUIRED")
      if (score < scale.minScore) throw IllegalArgumentException("RISK_SCORE_OUT_OF_RANGE")
      level =
        when {
          score <= scale.lowMax -> "low"
          score <= scale.moderateMax -> "moderate"
          else -> "high"
        }
      scaleCode = scale.code
    }
    val assessment =
      riskAssessmentRepository.save(
        RiskAssessment(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          riskType = riskType,
          score = dto.score,
          level = level,
          assessedBy = actorId,
          scaleCode = scaleCode,
        ).also { it.createdBy = actorId },
      )
    return RiskAssessmentView.from(assessment)
  }

  @Transactional(readOnly = true)
  fun listRiskAssessments(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<RiskAssessmentView> {
    val rows =
      if (patientId != null) {
        riskAssessmentRepository.findByPatientIdOrderByAssessedAtDesc(patientId, hospitalId)
      } else {
        riskAssessmentRepository.findAllByHospital(hospitalId)
      }
    return rows.sortedByDescending { it.assessedAt }.map { RiskAssessmentView.from(it) }
  }

  private fun publishCarePlan(
    plan: NursingCarePlan,
    change: String,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "nursing.careplan_updated",
        occurredAt = Instant.now(),
        source = "nursing-service",
        entityType = "nursing_careplan",
        entityId = plan.id,
        hospitalId = plan.hospitalId,
        payload = mapOf("patientId" to plan.patientId, "status" to plan.status, "change" to change),
      ),
    )
  }

  // -- M3 BCMA five-rights verification + smart pump hook --

  @Transactional(readOnly = true)
  fun bcmaVerify(
    marId: UUID,
    dto: BcmaVerifyDto,
  ): BcmaVerifyView {
    val mar = marRepository.findById(marId).orElseThrow { IllegalArgumentException("NURSING_MAR_NOT_FOUND") }
    val patient = patientRecordLookup.findById(mar.patientId).orElse(null)
    val expectedPatient = patient?.mrn ?: patient?.id?.toString()
    val patientInput = (dto.patientBarcode ?: dto.patientQr)?.trim()
    val rightPatient = matchesScan(patientInput, expectedPatient)
    val drugInput = (dto.drugBarcode ?: dto.drugQr)?.trim()
    val rightDrug =
      matchesScan(drugInput, mar.drugCode) || matchesScan(drugInput, mar.medicationName)
    val rightDose =
      if (mar.dose.isNullOrBlank()) {
        true
      } else {
        normalizeToken(dto.dose) == normalizeToken(mar.dose)
      }
    val rightRoute =
      if (mar.route.isNullOrBlank()) {
        true
      } else {
        normalizeToken(dto.route) == normalizeToken(mar.route)
      }
    val rightTime = dto.rightTime ?: (kotlin.math.abs(Duration.between(mar.scheduledAt, Instant.now()).toMinutes()) <= 240)
    val messages = mutableListOf<String>()
    if (!rightPatient) messages += "RIGHT_PATIENT_FAILED"
    if (!rightDrug) messages += "RIGHT_DRUG_FAILED"
    if (!rightDose) messages += "RIGHT_DOSE_FAILED"
    if (!rightRoute) messages += "RIGHT_ROUTE_FAILED"
    if (!rightTime) messages += "RIGHT_TIME_FAILED"
    return BcmaVerifyView(
      marId = mar.id,
      rightPatient = rightPatient,
      rightDrug = rightDrug,
      rightDose = rightDose,
      rightRoute = rightRoute,
      rightTime = rightTime,
      allRightsVerified = rightPatient && rightDrug && rightDose && rightRoute && rightTime,
      messages = messages,
      expectedPatientBarcode = expectedPatient,
      expectedDrugCode = mar.drugCode,
    )
  }

  @Transactional
  fun administerBcma(
    id: UUID,
    dto: BcmaAdministerDto,
    actorId: UUID,
  ): BcmaAdministerResultView {
    val mar = marRepository.findById(id).orElseThrow { IllegalArgumentException("NURSING_MAR_NOT_FOUND") }
    if (mar.status != "scheduled") throw IllegalArgumentException("MAR_NOT_SCHEDULED")
    val rights =
      bcmaVerify(
        id,
        BcmaVerifyDto(
          patientBarcode = dto.patientBarcode,
          patientQr = dto.patientQr,
          drugBarcode = dto.drugBarcode,
          drugQr = dto.drugQr,
          dose = dto.dose,
          route = dto.route,
          rightTime = dto.rightTime,
        ),
      )
    if (!rights.allRightsVerified) throw IllegalStateException("BCMA_FIVE_RIGHTS_FAILED:${rights.messages.joinToString(",")}")
    val prnReason = dto.prnReason?.trim()
    if (mar.isPrn && prnReason.isNullOrEmpty()) throw IllegalArgumentException("MAR_PRN_REASON_REQUIRED")
    if (mar.highAlert) {
      val checker = dto.secondCheckerId ?: throw IllegalArgumentException("HIGH_ALERT_SECOND_CHECK_REQUIRED")
      if (checker == actorId) throw IllegalArgumentException("HIGH_ALERT_SECOND_CHECK_REQUIRED")
    }
    val now = Instant.now()
    mar.status = "administered"
    mar.administeredAt = now
    mar.administeredBy = actorId
    mar.omittedReason = null
    mar.omissionCode = null
    mar.secondCheckerId = dto.secondCheckerId
    mar.barcodeVerified = true
    mar.prnReason = prnReason
    mar.updatedBy = actorId
    marRepository.save(mar)
    publishMar(mar, "nursing.dose_administered", mapOf("patientId" to mar.patientId, "medicationName" to mar.medicationName, "bcma" to true))
    val pump =
      dto.pumpDeviceId?.trim()?.takeIf { it.isNotEmpty() }?.let { deviceId ->
        infusionPumpRecordRepository.save(
          InfusionPumpRecord(
            hospitalId = mar.hospitalId,
            patientId = mar.patientId,
            admissionId = mar.admissionId,
            marId = mar.id,
            deviceId = deviceId,
            drugName = mar.medicationName,
            dose = mar.dose,
            rateMlPerHour = dto.pumpRateMlPerHour,
            volumeMl = dto.pumpVolumeMl,
            route = dto.pumpRoute?.trim()?.takeIf { it.isNotEmpty() } ?: mar.route,
            recordedBy = actorId,
          ).also { it.createdBy = actorId },
        )
      }
    return BcmaAdministerResultView(MarView.from(mar), rights, pump?.let { InfusionPumpRecordView.from(it) })
  }

  private fun matchesScan(
    input: String?,
    expected: String?,
  ): Boolean {
    if (input.isNullOrBlank() || expected.isNullOrBlank()) return false
    val raw = input.trim()
    if (raw.equals(expected.trim(), ignoreCase = true)) return true
    val tokens = raw.split(Regex("[:|/,;\\s]+")).filter { it.isNotBlank() }
    return tokens.any { it.equals(expected.trim(), ignoreCase = true) }
  }

  private fun normalizeToken(value: String?): String = value?.trim()?.lowercase()?.replace(Regex("\\s+"), "") ?: ""

  @Transactional
  fun createInfusionPumpRecord(
    dto: InfusionPumpCreateDto,
    actorId: UUID,
  ): InfusionPumpRecordView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("NURSING_HOSPITAL_REQUIRED")
    if (dto.deviceId.isBlank() || dto.drugName.isBlank()) throw IllegalArgumentException("PUMP_RECORD_FIELDS_REQUIRED")
    val row =
      infusionPumpRecordRepository.save(
        InfusionPumpRecord(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          admissionId = dto.admissionId,
          marId = dto.marId,
          deviceId = dto.deviceId.trim(),
          drugName = dto.drugName.trim(),
          dose = dto.dose,
          rateMlPerHour = dto.rateMlPerHour,
          volumeMl = dto.volumeMl,
          route = dto.route,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return InfusionPumpRecordView.from(row)
  }

  @Transactional(readOnly = true)
  fun listInfusionPumpRecords(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<InfusionPumpRecordView> {
    val rows =
      if (patientId != null) {
        infusionPumpRecordRepository.findByPatientIdOrderByStartedAtDesc(patientId, hospitalId)
      } else {
        infusionPumpRecordRepository.findAllByHospital(hospitalId)
      }
    return rows.map { InfusionPumpRecordView.from(it) }
  }

  @Transactional
  fun stopInfusionPumpRecord(
    id: UUID,
    hospitalId: UUID?,
    actorId: UUID,
  ): InfusionPumpRecordView {
    val row = infusionPumpRecordRepository.findById(id).orElseThrow { IllegalArgumentException("PUMP_RECORD_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.status == "running") {
      row.status = "stopped"
      row.stoppedAt = Instant.now()
      row.updatedBy = actorId
      infusionPumpRecordRepository.save(row)
    }
    return InfusionPumpRecordView.from(row)
  }

  // -- M4 NEWS/MEWS + deterioration bundle + workload --

  @Transactional
  fun recordEarlyWarning(
    dto: EarlyWarningCreateDto,
    actorId: UUID,
  ): EarlyWarningScoreView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("NURSING_HOSPITAL_REQUIRED")
    val latest = vitalsRepository.findByPatientIdOrderByRecordedAtDesc(dto.patientId, hospitalId).firstOrNull()
    val rr = dto.respiratoryRate ?: latest?.respiratoryRate
    val spo2 = dto.oxygenSaturation ?: latest?.oxygenSaturation
    val systolic = dto.systolic ?: latest?.systolic
    val hr = dto.heartRate ?: latest?.heartRate
    val temp = dto.temperature ?: latest?.temperature
    val gcs = dto.gcs ?: latest?.gcs
    val consciousness = dto.consciousness
    val supplemental = dto.supplementalOxygen ?: false
    val type = (dto.scoreType ?: "NEWS2").trim().uppercase()
    if (type !in setOf("NEWS2", "NEWS", "MEWS")) throw IllegalArgumentException("EWS_SCORE_TYPE_INVALID")
    val score =
      if (type == "MEWS") {
        mewsScore(rr, systolic, hr, temp, consciousness, gcs)
      } else {
        news2Score(rr, spo2, supplemental, systolic, hr, temp, consciousness, gcs)
      }
    val riskLevel =
      when {
        score >= 7 || (type != "MEWS" && score >= 5) -> "high"
        score >= 3 -> "medium"
        else -> "low"
      }
    val escalation =
      when (riskLevel) {
        "high" -> "Immediate senior clinician review / rapid response; activate deterioration or sepsis bundle"
        "medium" -> "Increase monitoring frequency and inform the treating doctor"
        else -> "Continue routine monitoring"
      }
    val row =
      earlyWarningScoreRepository.save(
        EarlyWarningScore(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          admissionId = dto.admissionId,
          scoreType = if (type == "MEWS") "MEWS" else "NEWS2",
          respiratoryRate = rr,
          oxygenSaturation = spo2,
          supplementalOxygen = supplemental,
          systolic = systolic,
          heartRate = hr,
          temperature = temp,
          consciousness = consciousness,
          gcs = gcs,
          score = score,
          riskLevel = riskLevel,
          escalation = escalation,
          bundleTriggered = riskLevel == "high",
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return EarlyWarningScoreView.from(row)
  }

  private fun news2Score(
    rr: Int?,
    spo2: Int?,
    supplementalOxygen: Boolean,
    systolic: Int?,
    hr: Int?,
    temp: Double?,
    consciousness: String?,
    gcs: Int?,
  ): Int {
    var total = 0
    rr?.let {
      total +=
        when {
          it <= 8 -> 3
          it <= 11 -> 1
          it <= 20 -> 0
          it <= 24 -> 2
          else -> 3
        }
    }
    spo2?.let {
      total +=
        when {
          it <= 91 -> 3
          it <= 93 -> 2
          it <= 95 -> 1
          else -> 0
        }
    }
    if (supplementalOxygen) total += 2
    systolic?.let {
      total +=
        when {
          it <= 90 -> 3
          it <= 100 -> 2
          it <= 110 -> 1
          it <= 219 -> 0
          else -> 3
        }
    }
    hr?.let {
      total +=
        when {
          it <= 40 -> 3
          it <= 50 -> 1
          it <= 90 -> 0
          it <= 110 -> 1
          it <= 130 -> 2
          else -> 3
        }
    }
    temp?.let {
      total +=
        when {
          it <= 35.0 -> 3
          it <= 36.0 -> 1
          it <= 38.0 -> 0
          it <= 39.0 -> 1
          else -> 2
        }
    }
    total += consciousnessScore(consciousness, gcs)
    return total
  }

  private fun mewsScore(
    rr: Int?,
    systolic: Int?,
    hr: Int?,
    temp: Double?,
    consciousness: String?,
    gcs: Int?,
  ): Int {
    var total = 0
    rr?.let {
      total +=
        when {
          it < 10 -> 2
          it <= 14 -> 0
          it <= 20 -> 1
          it <= 29 -> 2
          else -> 3
        }
    }
    hr?.let {
      total +=
        when {
          it < 40 -> 2
          it <= 50 -> 1
          it <= 100 -> 0
          it <= 110 -> 1
          it <= 129 -> 2
          else -> 3
        }
    }
    systolic?.let {
      total +=
        when {
          it < 70 -> 3
          it <= 80 -> 2
          it <= 100 -> 1
          it <= 199 -> 0
          else -> 2
        }
    }
    temp?.let {
      total +=
        when {
          it < 35.0 -> 2
          it <= 38.4 -> 0
          else -> 2
        }
    }
    val avpu =
      when (consciousness?.trim()?.lowercase()) {
        "voice", "v" -> 2
        "pain", "p", "unresponsive", "u" -> 3
        "confused", "new confusion" -> 1
        else -> if (gcs != null && gcs < 15) 3 else 0
      }
    total += avpu
    return total
  }

  private fun consciousnessScore(
    consciousness: String?,
    gcs: Int?,
  ): Int {
    if (gcs != null && gcs < 15) return 3
    return when (consciousness?.trim()?.lowercase()) {
      "alert", "a", null, "" -> 0
      "confused", "new confusion", "c" -> 3
      "voice", "v", "pain", "p", "unresponsive", "u" -> 3
      else -> 0
    }
  }

  @Transactional(readOnly = true)
  fun listEarlyWarnings(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<EarlyWarningScoreView> {
    val rows =
      if (patientId != null) {
        earlyWarningScoreRepository.findByPatientIdOrderByRecordedAtDesc(patientId, hospitalId)
      } else {
        earlyWarningScoreRepository.findAllByHospital(hospitalId)
      }
    return rows.map { EarlyWarningScoreView.from(it) }
  }

  @Transactional
  fun createDeteriorationBundle(
    dto: DeteriorationBundleCreateDto,
    actorId: UUID,
  ): DeteriorationBundleView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("NURSING_HOSPITAL_REQUIRED")
    val trigger = (dto.triggerType ?: "sepsis").trim().lowercase()
    if (trigger !in setOf("sepsis", "deterioration", "rapid_response", "code_blue")) {
      throw IllegalArgumentException("BUNDLE_TRIGGER_TYPE_INVALID")
    }
    val checklist =
      dto.checklist.filter { it.isNotBlank() }.ifEmpty {
        if (trigger == "sepsis") {
          listOf(
            "Measure serum lactate",
            "Blood cultures before antibiotics",
            "Administer IV broad-spectrum antibiotics",
            "IV fluid resuscitation",
            "Monitor urine output",
            "Repeat lactate and reassess",
          )
        } else {
          listOf(
            "Airway and breathing assessment",
            "Oxygen therapy to target saturation",
            "IV access and fluid assessment",
            "Notify treating doctor / rapid response",
            "Continuous monitoring",
            "Reassess and document response",
          )
        }
      }
    val row =
      deteriorationBundleRepository.save(
        DeteriorationBundle(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          admissionId = dto.admissionId,
          triggerType = trigger,
          checklistJson = OBJECT_MAPPER.writeValueAsString(checklist),
          notes = dto.notes,
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return DeteriorationBundleView.from(row)
  }

  @Transactional(readOnly = true)
  fun listDeteriorationBundles(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<DeteriorationBundleView> {
    val rows =
      if (patientId != null) {
        deteriorationBundleRepository.findByPatientIdOrderByOpenedAtDesc(patientId, hospitalId)
      } else {
        deteriorationBundleRepository.findAllByHospital(hospitalId)
      }
    return rows.map { DeteriorationBundleView.from(it) }
  }

  @Transactional
  fun updateDeteriorationBundle(
    id: UUID,
    dto: DeteriorationBundleStatusDto,
    hospitalId: UUID?,
    actorId: UUID,
  ): DeteriorationBundleView {
    val row = deteriorationBundleRepository.findById(id).orElseThrow { IllegalArgumentException("BUNDLE_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = dto.status.trim().lowercase()
    if (status !in setOf("open", "in_progress", "completed", "cancelled")) throw IllegalArgumentException("BUNDLE_STATUS_INVALID")
    row.status = status
    row.closedAt = if (status == "completed" || status == "cancelled") Instant.now() else null
    dto.checklist?.let { row.checklistJson = OBJECT_MAPPER.writeValueAsString(it) }
    dto.notes?.let { row.notes = it }
    row.updatedBy = actorId
    deteriorationBundleRepository.save(row)
    return DeteriorationBundleView.from(row)
  }

  @Transactional(readOnly = true)
  fun workload(
    wardId: UUID?,
    hospitalId: UUID?,
  ): List<PatientWorkloadView> {
    val admissions =
      if (wardId != null) {
        admissionRepository.findByWardId(wardId, hospitalId).filter { it.status == "admitted" }
      } else {
        admissionRepository.findByStatus("admitted", hospitalId)
      }
    val scoped = admissions.map { it.patientId to it.id }
    val fallback =
      if (scoped.isNotEmpty()) {
        scoped
      } else {
        (
          marRepository.findAllByHospital(hospitalId).map { it.patientId } +
            carePlanRepository.findAllByHospital(hospitalId).map { it.patientId } +
            earlyWarningScoreRepository.findAllByHospital(hospitalId).map { it.patientId }
        ).distinct().map { it to null }
      }
    return fallback
      .map { (patientId, admissionId) ->
        val meds = marRepository.findByPatientIdOrderByScheduledAtDesc(patientId, hospitalId).filter { it.status == "scheduled" }
        val plans = carePlanRepository.findByPatientIdOrderByCreatedAtDesc(patientId, hospitalId).filter { it.status in setOf("active", "in_progress") }
        val latestEws = earlyWarningScoreRepository.findByPatientIdOrderByRecordedAtDesc(patientId, hospitalId).firstOrNull()
        val score =
          meds.size + meds.count { it.highAlert } + plans.size * 2 +
            when {
              latestEws == null -> 0
              latestEws.score >= 7 -> 4
              latestEws.score >= 5 -> 2
              latestEws.score >= 3 -> 1
              else -> 0
            }
        PatientWorkloadView(
          patientId = patientId,
          admissionId = admissionId,
          scheduledMeds = meds.size,
          highAlertScheduled = meds.count { it.highAlert },
          activeCarePlans = plans.size,
          latestNewsScore = latestEws?.score,
          riskLevel = latestEws?.riskLevel,
          acuityLevel =
            if (score >= 6) {
              "high"
            } else if (score >= 3) {
              "medium"
            } else {
              "low"
            },
          workloadScore = score,
        )
      }.sortedByDescending { it.workloadScore }
  }

  companion object {
    val OBJECT_MAPPER =
      com.fasterxml.jackson.databind
        .ObjectMapper()
    val CAREPLAN_STATUSES = setOf("active", "in_progress", "completed", "cancelled")
    val MAR_STATUSES = setOf("scheduled", "administered", "omitted")
    val SHIFTS = setOf("morning", "evening", "night")
    val OMISSION_CODES =
      setOf("PATIENT_REFUSED", "NPO", "VOMITING", "UNAVAILABLE", "HELD_FOR_CLINICAL_REASON", "PATIENT_ABSENT")
    val HIGH_ALERT_TOKENS =
      listOf(
        "insulin",
        "heparin",
        "warfarin",
        "morphine",
        "potassium",
        "digoxin",
        "methotrexate",
        "cisplatin",
        "carboplatin",
        "doxorubicin",
        "cyclophosphamide",
        "paclitaxel",
        "vincristine",
        "rituximab",
        "oxaliplatin",
      )
    val FREQUENCY_HOURS =
      mapOf("OD" to 24L, "HS" to 24L, "BD" to 12L, "BID" to 12L, "TID" to 8L, "TDS" to 8L, "QID" to 6L, "QDS" to 6L)
  }
}
