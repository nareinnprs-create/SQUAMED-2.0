package com.squamed.core.oncology.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.oncology.api.ChecklistCheckDto
import com.squamed.core.oncology.api.ChecklistItemView
import com.squamed.core.oncology.api.ChemoOrderCreateDto
import com.squamed.core.oncology.api.ChemoOrderDrugDto
import com.squamed.core.oncology.api.ChemoOrderStatusDto
import com.squamed.core.oncology.api.ChemoOrderView
import com.squamed.core.oncology.api.DaycareAdmissionCreateDto
import com.squamed.core.oncology.api.DaycareAdmissionView
import com.squamed.core.oncology.api.DaycareAssignDto
import com.squamed.core.oncology.api.DaycareStatusDto
import com.squamed.core.oncology.api.DiagnosisCreateDto
import com.squamed.core.oncology.api.DiagnosisUpdateDto
import com.squamed.core.oncology.api.DiagnosisView
import com.squamed.core.oncology.api.FollowUpCreateDto
import com.squamed.core.oncology.api.FollowUpStatusDto
import com.squamed.core.oncology.api.FollowUpView
import com.squamed.core.oncology.api.InfusionCreateDto
import com.squamed.core.oncology.api.InfusionUpdateDto
import com.squamed.core.oncology.api.InfusionView
import com.squamed.core.oncology.api.NextCycleDto
import com.squamed.core.oncology.api.SupportiveMedCreateDto
import com.squamed.core.oncology.api.SupportiveMedView
import com.squamed.core.oncology.domain.ChemoOrder
import com.squamed.core.oncology.domain.ChemoOrderDrug
import com.squamed.core.oncology.domain.DaycareAdmission
import com.squamed.core.oncology.domain.InfusionRecord
import com.squamed.core.oncology.domain.OncologyDiagnosis
import com.squamed.core.oncology.domain.OncologyFollowUp
import com.squamed.core.oncology.domain.PreChemoChecklist
import com.squamed.core.oncology.domain.SupportiveMedication
import com.squamed.core.oncology.repository.ChemoOrderDrugRepository
import com.squamed.core.oncology.repository.ChemoOrderRepository
import com.squamed.core.oncology.repository.DaycareAdmissionRepository
import com.squamed.core.oncology.repository.InfusionRecordRepository
import com.squamed.core.oncology.repository.OncologyDiagnosisRepository
import com.squamed.core.oncology.repository.OncologyFollowUpRepository
import com.squamed.core.oncology.repository.PreChemoChecklistRepository
import com.squamed.core.oncology.repository.SupportiveMedicationRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

@Service
class OncologyService(
  private val diagnosisRepository: OncologyDiagnosisRepository,
  private val orderRepository: ChemoOrderRepository,
  private val drugRepository: ChemoOrderDrugRepository,
  private val checklistRepository: PreChemoChecklistRepository,
  private val admissionRepository: DaycareAdmissionRepository,
  private val infusionRepository: InfusionRecordRepository,
  private val supportiveRepository: SupportiveMedicationRepository,
  private val followUpRepository: OncologyFollowUpRepository,
) {
  // -- diagnosis / staging --

  @Transactional
  fun createDiagnosis(
    dto: DiagnosisCreateDto,
    actorId: UUID,
  ): DiagnosisView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGY_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGY_PATIENT_REQUIRED")
    val cancerType = dto.cancerType?.trim()?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("ONCOLOGY_CANCER_TYPE_REQUIRED")
    val diagnosis =
      diagnosisRepository.save(
        OncologyDiagnosis(
          hospitalId = hospitalId,
          patientId = patientId,
          cancerType = cancerType,
          primarySite = dto.primarySite?.trim()?.takeIf { it.isNotEmpty() },
          histology = dto.histology?.trim()?.takeIf { it.isNotEmpty() },
          icdCode = dto.icdCode?.trim()?.takeIf { it.isNotEmpty() },
          stagingSystem = dto.stagingSystem?.trim()?.takeIf { it.isNotEmpty() },
          tnmT = dto.tnmT?.trim()?.takeIf { it.isNotEmpty() },
          tnmN = dto.tnmN?.trim()?.takeIf { it.isNotEmpty() },
          tnmM = dto.tnmM?.trim()?.takeIf { it.isNotEmpty() },
          overallStage = dto.overallStage?.trim()?.takeIf { it.isNotEmpty() },
          grade = dto.grade?.trim()?.takeIf { it.isNotEmpty() },
          diagnosisDate = dto.diagnosisDate,
          oncologistName = dto.oncologistName?.trim()?.takeIf { it.isNotEmpty() },
          notes = dto.notes?.trim()?.takeIf { it.isNotEmpty() },
        ).also { it.createdBy = actorId },
      )
    return DiagnosisView.from(diagnosis)
  }

  @Transactional
  fun updateDiagnosis(
    id: UUID,
    dto: DiagnosisUpdateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DiagnosisView {
    val diagnosis = findDiagnosis(id, hospitalId)
    dto.status?.let {
      val status = it.trim().lowercase()
      if (status !in DIAGNOSIS_STATUSES) throw IllegalArgumentException("ONCOLOGY_INVALID_DIAGNOSIS_STATUS")
      diagnosis.status = status
    }
    dto.overallStage?.let { diagnosis.overallStage = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.tnmT?.let { diagnosis.tnmT = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.tnmN?.let { diagnosis.tnmN = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.tnmM?.let { diagnosis.tnmM = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.grade?.let { diagnosis.grade = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.oncologistName?.let { diagnosis.oncologistName = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.notes?.let { diagnosis.notes = it.trim().takeIf { v -> v.isNotEmpty() } }
    diagnosis.updatedBy = actorId
    return DiagnosisView.from(diagnosisRepository.save(diagnosis))
  }

  @Transactional(readOnly = true)
  fun listDiagnoses(
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<DiagnosisView> =
    diagnosisRepository
      .findAllForHospital(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { status == null || it.status == status.trim().lowercase() }
      .sortedByDescending { it.createdAt }
      .map { DiagnosisView.from(it) }

  @Transactional(readOnly = true)
  fun getDiagnosis(
    id: UUID,
    hospitalId: UUID?,
  ): DiagnosisView = DiagnosisView.from(findDiagnosis(id, hospitalId))

  // -- chemotherapy regimen / cycle orders with BSA + dose calculation --

  @Transactional
  fun createOrder(
    dto: ChemoOrderCreateDto,
    actorId: UUID,
  ): ChemoOrderView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGY_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGY_PATIENT_REQUIRED")
    val regimenName = dto.regimenName?.trim()?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("ONCOLOGY_REGIMEN_REQUIRED")
    val heightCm = dto.heightCm ?: throw IllegalArgumentException("ONCOLOGY_HEIGHT_REQUIRED")
    val weightKg = dto.weightKg ?: throw IllegalArgumentException("ONCOLOGY_WEIGHT_REQUIRED")
    val bsa = calculateBsa(heightCm, weightKg)
    val cycle = dto.cycleNumber ?: 1
    if (cycle < 1) throw IllegalArgumentException("ONCOLOGY_INVALID_CYCLE_NUMBER")
    dto.totalCycles?.let { if (it < cycle) throw IllegalArgumentException("ONCOLOGY_INVALID_TOTAL_CYCLES") }
    if (dto.drugs.isEmpty()) throw IllegalArgumentException("ONCOLOGY_DRUGS_REQUIRED")
    dto.diagnosisId?.let { diagnosisId ->
      val diagnosis = findDiagnosis(diagnosisId, hospitalId)
      if (diagnosis.patientId != patientId) throw IllegalArgumentException("ONCOLOGY_DIAGNOSIS_PATIENT_MISMATCH")
    }
    val order =
      orderRepository.save(
        ChemoOrder(
          hospitalId = hospitalId,
          patientId = patientId,
          diagnosisId = dto.diagnosisId,
          regimenName = regimenName,
          regimenCode = dto.regimenCode?.trim()?.takeIf { it.isNotEmpty() },
          cycleNumber = cycle,
          totalCycles = dto.totalCycles,
          heightCm = heightCm,
          weightKg = weightKg,
          bsaM2 = bsa,
          plannedDate = dto.plannedDate,
          orderedByName = dto.orderedByName?.trim()?.takeIf { it.isNotEmpty() },
          notes = dto.notes?.trim()?.takeIf { it.isNotEmpty() },
        ).also { it.createdBy = actorId },
      )
    val orderId = order.id ?: throw IllegalStateException("ONCOLOGY_ORDER_ID_MISSING")
    val drugs = dto.drugs.map { drugRepository.save(buildDrug(order, it, actorId)) }
    seedChecklistInternal(order, actorId)
    return ChemoOrderView.from(order, drugs)
  }

  @Transactional
  fun nextCycle(
    id: UUID,
    dto: NextCycleDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ChemoOrderView {
    val previous = findOrder(id, hospitalId)
    if (previous.status == "cancelled") throw IllegalArgumentException("ONCOLOGY_ORDER_LOCKED")
    if (previous.totalCycles != null && previous.cycleNumber >= previous.totalCycles!!) {
      throw IllegalArgumentException("ONCOLOGY_MAX_CYCLES_REACHED")
    }
    val heightCm = dto.heightCm ?: previous.heightCm
    val weightKg = dto.weightKg ?: previous.weightKg
    val bsa = calculateBsa(heightCm, weightKg)
    val plannedDate = dto.plannedDate ?: previous.plannedDate?.plusDays(21)
    val order =
      orderRepository.save(
        ChemoOrder(
          hospitalId = previous.hospitalId,
          patientId = previous.patientId,
          diagnosisId = previous.diagnosisId,
          regimenName = previous.regimenName,
          regimenCode = previous.regimenCode,
          cycleNumber = previous.cycleNumber + 1,
          totalCycles = previous.totalCycles,
          heightCm = heightCm,
          weightKg = weightKg,
          bsaM2 = bsa,
          plannedDate = plannedDate,
          orderedByName = dto.orderedByName?.trim()?.takeIf { it.isNotEmpty() } ?: previous.orderedByName,
          notes = previous.notes,
        ).also { it.createdBy = actorId },
      )
    val previousDrugs = drugRepository.findByOrderIdOrderByCreatedAtAsc(id)
    val drugs =
      previousDrugs.map { old ->
        val newDrug =
          ChemoOrderDrug(
            hospitalId = order.hospitalId,
            orderId = order.id ?: throw IllegalStateException("ONCOLOGY_ORDER_ID_MISSING"),
            drugName = old.drugName,
            dosePerM2 = old.dosePerM2,
            doseMg =
              if (old.dosePerM2 != null) {
                old.dosePerM2!!.multiply(bsa).setScale(2, RoundingMode.HALF_UP)
              } else {
                old.doseMg
              },
            doseUnit = old.doseUnit,
            route = old.route,
            infusionDurationMin = old.infusionDurationMin,
            dayNumber = old.dayNumber,
            notes = old.notes,
          ).also { it.createdBy = actorId }
        drugRepository.save(newDrug)
      }
    seedChecklistInternal(order, actorId)
    return ChemoOrderView.from(order, drugs)
  }

  @Transactional(readOnly = true)
  fun listOrders(
    patientId: UUID?,
    status: String?,
    diagnosisId: UUID?,
    hospitalId: UUID?,
  ): List<ChemoOrderView> =
    orderRepository
      .findAllForHospital(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { status == null || it.status == status.trim().lowercase() }
      .filter { diagnosisId == null || it.diagnosisId == diagnosisId }
      .sortedByDescending { it.createdAt }
      .map { toOrderView(it) }

  @Transactional(readOnly = true)
  fun getOrder(
    id: UUID,
    hospitalId: UUID?,
  ): ChemoOrderView = toOrderView(findOrder(id, hospitalId))

  @Transactional
  fun updateOrderStatus(
    id: UUID,
    dto: ChemoOrderStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ChemoOrderView {
    val order = findOrder(id, hospitalId)
    val target = dto.status?.trim()?.lowercase() ?: throw IllegalArgumentException("ONCOLOGY_STATUS_REQUIRED")
    if (target !in ORDER_STATUSES) throw IllegalArgumentException("ONCOLOGY_INVALID_ORDER_STATUS")
    if (order.status == "completed" || order.status == "cancelled") throw IllegalArgumentException("ONCOLOGY_ORDER_LOCKED")
    when (target) {
      "cleared" -> {
        if (order.status != "planned") throw IllegalArgumentException("ONCOLOGY_INVALID_STATUS_TRANSITION")
        requireChecklistComplete(id)
      }

      "in_progress" -> {
        if (order.status != "planned" && order.status != "cleared") throw IllegalArgumentException("ONCOLOGY_INVALID_STATUS_TRANSITION")
        requireChecklistComplete(id)
      }

      "completed" -> {
        if (order.status != "in_progress") throw IllegalArgumentException("ONCOLOGY_INVALID_STATUS_TRANSITION")
      }

      "cancelled" -> {
        Unit
      }

      else -> {
        throw IllegalArgumentException("ONCOLOGY_INVALID_STATUS_TRANSITION")
      }
    }
    order.status = target
    order.updatedBy = actorId
    return toOrderView(orderRepository.save(order))
  }

  // -- pre-chemo labs clearance checklist --

  @Transactional
  fun seedChecklist(
    orderId: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): List<ChecklistItemView> {
    val order = findOrder(orderId, hospitalId)
    seedChecklistInternal(order, actorId)
    return checklistRepository.findByOrderIdOrderByCreatedAtAsc(orderId).map { ChecklistItemView.from(it) }
  }

  @Transactional(readOnly = true)
  fun getChecklist(
    orderId: UUID,
    hospitalId: UUID?,
  ): List<ChecklistItemView> {
    findOrder(orderId, hospitalId)
    return checklistRepository.findByOrderIdOrderByCreatedAtAsc(orderId).map { ChecklistItemView.from(it) }
  }

  @Transactional
  fun checkChecklistItem(
    orderId: UUID,
    itemId: UUID,
    dto: ChecklistCheckDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ChecklistItemView {
    findOrder(orderId, hospitalId)
    val item = checklistRepository.findById(itemId).orElseThrow { IllegalArgumentException("ONCOLOGY_CHECKLIST_ITEM_NOT_FOUND") }
    requireSameHospital(hospitalId, item.hospitalId)
    if (item.orderId != orderId) throw IllegalArgumentException("ONCOLOGY_CHECKLIST_ITEM_NOT_FOUND")
    item.checked = true
    dto.resultValue?.let { item.resultValue = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.notes?.let { item.notes = it.trim().takeIf { v -> v.isNotEmpty() } }
    item.checkedBy = actorId
    item.checkedAt = Instant.now()
    item.updatedBy = actorId
    return ChecklistItemView.from(checklistRepository.save(item))
  }

  // -- day-care admission / chair-bed assignment --

  @Transactional
  fun createDaycareAdmission(
    dto: DaycareAdmissionCreateDto,
    actorId: UUID,
  ): DaycareAdmissionView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGY_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGY_PATIENT_REQUIRED")
    dto.chemoOrderId?.let { orderId ->
      val order = findOrder(orderId, hospitalId)
      if (order.patientId != patientId) throw IllegalArgumentException("ONCOLOGY_ORDER_PATIENT_MISMATCH")
    }
    val resourceType = normalizeResourceType(dto.resourceType)
    val admissionNumber =
      dto.admissionNumber?.trim()?.takeIf { it.isNotEmpty() }
        ?: "DC-${LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)}-${UUID.randomUUID().toString().take(4).uppercase()}"
    val admission =
      admissionRepository.save(
        DaycareAdmission(
          hospitalId = hospitalId,
          patientId = patientId,
          chemoOrderId = dto.chemoOrderId,
          admissionNumber = admissionNumber,
          unitName = dto.unitName?.trim()?.takeIf { it.isNotEmpty() } ?: "Day Care",
          resourceType = resourceType,
          resourceLabel = dto.resourceLabel?.trim()?.takeIf { it.isNotEmpty() },
          attendingDoctor = dto.attendingDoctor?.trim()?.takeIf { it.isNotEmpty() },
          admittedAt = dto.admittedAt ?: Instant.now(),
          notes = dto.notes?.trim()?.takeIf { it.isNotEmpty() },
        ).also { it.createdBy = actorId },
      )
    return DaycareAdmissionView.from(admission)
  }

  @Transactional(readOnly = true)
  fun listDaycareAdmissions(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<DaycareAdmissionView> =
    admissionRepository
      .findAllForHospital(hospitalId)
      .filter { status == null || it.status == status.trim().lowercase() }
      .filter { patientId == null || it.patientId == patientId }
      .sortedByDescending { it.admittedAt }
      .map { DaycareAdmissionView.from(it) }

  @Transactional
  fun assignDaycareResource(
    id: UUID,
    dto: DaycareAssignDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DaycareAdmissionView {
    val admission = findAdmission(id, hospitalId)
    if (admission.status == "discharged") throw IllegalArgumentException("ONCOLOGY_ADMISSION_CLOSED")
    val resourceType = normalizeResourceType(dto.resourceType) ?: throw IllegalArgumentException("ONCOLOGY_RESOURCE_TYPE_REQUIRED")
    val label = dto.resourceLabel?.trim()?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("ONCOLOGY_RESOURCE_LABEL_REQUIRED")
    admission.resourceType = resourceType
    admission.resourceLabel = label
    admission.updatedBy = actorId
    return DaycareAdmissionView.from(admissionRepository.save(admission))
  }

  @Transactional
  fun updateDaycareStatus(
    id: UUID,
    dto: DaycareStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DaycareAdmissionView {
    val admission = findAdmission(id, hospitalId)
    val target = dto.status?.trim()?.lowercase() ?: throw IllegalArgumentException("ONCOLOGY_STATUS_REQUIRED")
    if (target !in DAYCARE_STATUSES) throw IllegalArgumentException("ONCOLOGY_INVALID_ADMISSION_STATUS")
    if (admission.status == "discharged") throw IllegalArgumentException("ONCOLOGY_ADMISSION_CLOSED")
    if (target == "discharged") admission.dischargedAt = Instant.now()
    admission.status = target
    admission.updatedBy = actorId
    return DaycareAdmissionView.from(admissionRepository.save(admission))
  }

  // -- infusion administration record --

  @Transactional
  fun startInfusion(
    dto: InfusionCreateDto,
    actorId: UUID,
  ): InfusionView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGY_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGY_PATIENT_REQUIRED")
    val drugName = dto.drugName?.trim()?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("ONCOLOGY_INFUSION_DRUG_REQUIRED")
    dto.chemoOrderId?.let { orderId ->
      val order = findOrder(orderId, hospitalId)
      if (order.patientId != patientId) throw IllegalArgumentException("ONCOLOGY_ORDER_PATIENT_MISMATCH")
      if (order.status == "completed" || order.status == "cancelled") throw IllegalArgumentException("ONCOLOGY_ORDER_LOCKED")
      requireChecklistComplete(orderId)
      if (order.status != "in_progress") {
        order.status = "in_progress"
        order.updatedBy = actorId
        orderRepository.save(order)
      }
    }
    dto.daycareAdmissionId?.let { admissionId ->
      val admission = findAdmission(admissionId, hospitalId)
      if (admission.patientId != patientId) throw IllegalArgumentException("ONCOLOGY_ADMISSION_PATIENT_MISMATCH")
      if (admission.status == "discharged") throw IllegalArgumentException("ONCOLOGY_ADMISSION_CLOSED")
    }
    dto.rateMlPerHr?.let { if (it < 0) throw IllegalArgumentException("ONCOLOGY_INVALID_RATE") }
    val infusion =
      infusionRepository.save(
        InfusionRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          chemoOrderId = dto.chemoOrderId,
          daycareAdmissionId = dto.daycareAdmissionId,
          drugName = drugName,
          dose = dto.dose?.trim()?.takeIf { it.isNotEmpty() },
          doseMg = dto.doseMg,
          rateMlPerHr = dto.rateMlPerHr,
          route = dto.route?.trim()?.takeIf { it.isNotEmpty() } ?: "IV",
          startTime = dto.startTime ?: Instant.now(),
          administeredBy = actorId,
          notes = dto.notes?.trim()?.takeIf { it.isNotEmpty() },
        ).also { it.createdBy = actorId },
      )
    return InfusionView.from(infusion)
  }

  @Transactional(readOnly = true)
  fun listInfusions(
    orderId: UUID?,
    admissionId: UUID?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<InfusionView> =
    infusionRepository
      .findAllForHospital(hospitalId)
      .filter { orderId == null || it.chemoOrderId == orderId }
      .filter { admissionId == null || it.daycareAdmissionId == admissionId }
      .filter { patientId == null || it.patientId == patientId }
      .sortedByDescending { it.startTime }
      .map { InfusionView.from(it) }

  @Transactional
  fun updateInfusion(
    id: UUID,
    dto: InfusionUpdateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): InfusionView {
    val infusion = findInfusion(id, hospitalId)
    val targetStatus =
      dto.status?.trim()?.lowercase()?.also {
        if (it !in INFUSION_STATUSES) throw IllegalArgumentException("ONCOLOGY_INVALID_INFUSION_STATUS")
      }
    if (infusion.status != "running" && targetStatus == "running") throw IllegalArgumentException("ONCOLOGY_INFUSION_LOCKED")
    dto.rateMlPerHr?.let {
      if (it < 0) throw IllegalArgumentException("ONCOLOGY_INVALID_RATE")
      infusion.rateMlPerHr = it
    }
    if (targetStatus != null) {
      infusion.status = targetStatus
      if (targetStatus == "completed" || targetStatus == "stopped") {
        infusion.endTime = dto.endTime ?: Instant.now()
      }
    }
    dto.endTime?.let { infusion.endTime = it }
    dto.adverseReaction?.let { infusion.adverseReaction = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.reactionSeverity?.let {
      val severity = it.trim().lowercase()
      if (severity !in REACTION_SEVERITIES) throw IllegalArgumentException("ONCOLOGY_INVALID_REACTION_SEVERITY")
      infusion.reactionSeverity = severity
    }
    dto.reactionAction?.let { infusion.reactionAction = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.notes?.let { infusion.notes = it.trim().takeIf { v -> v.isNotEmpty() } }
    infusion.updatedBy = actorId
    return InfusionView.from(infusionRepository.save(infusion))
  }

  // -- supportive medications --

  @Transactional
  fun createSupportiveMed(
    dto: SupportiveMedCreateDto,
    actorId: UUID,
  ): SupportiveMedView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGY_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGY_PATIENT_REQUIRED")
    val drugName = dto.drugName?.trim()?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("ONCOLOGY_MED_DRUG_REQUIRED")
    dto.chemoOrderId?.let { orderId ->
      val order = findOrder(orderId, hospitalId)
      if (order.patientId != patientId) throw IllegalArgumentException("ONCOLOGY_ORDER_PATIENT_MISMATCH")
    }
    val status =
      (dto.status?.trim()?.lowercase() ?: "planned").also {
        if (it !in SUPPORTIVE_STATUSES) throw IllegalArgumentException("ONCOLOGY_INVALID_SUPPORTIVE_STATUS")
      }
    val med =
      supportiveRepository.save(
        SupportiveMedication(
          hospitalId = hospitalId,
          patientId = patientId,
          chemoOrderId = dto.chemoOrderId,
          drugName = drugName,
          dose = dto.dose?.trim()?.takeIf { it.isNotEmpty() },
          route = dto.route?.trim()?.takeIf { it.isNotEmpty() },
          frequency = dto.frequency?.trim()?.takeIf { it.isNotEmpty() },
          status = status,
          givenAt = if (status == "administered") dto.givenAt ?: Instant.now() else null,
          givenBy = if (status == "administered") actorId else null,
          notes = dto.notes?.trim()?.takeIf { it.isNotEmpty() },
        ).also { it.createdBy = actorId },
      )
    return SupportiveMedView.from(med)
  }

  @Transactional(readOnly = true)
  fun listSupportiveMeds(
    patientId: UUID?,
    orderId: UUID?,
    hospitalId: UUID?,
  ): List<SupportiveMedView> =
    supportiveRepository
      .findAllForHospital(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { orderId == null || it.chemoOrderId == orderId }
      .sortedByDescending { it.createdAt }
      .map { SupportiveMedView.from(it) }

  @Transactional
  fun administerSupportiveMed(
    id: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): SupportiveMedView {
    val med = supportiveRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGY_MED_NOT_FOUND") }
    requireSameHospital(hospitalId, med.hospitalId)
    if (med.status != "administered") {
      med.status = "administered"
      med.givenAt = Instant.now()
      med.givenBy = actorId
      med.updatedBy = actorId
      supportiveRepository.save(med)
    }
    return SupportiveMedView.from(med)
  }

  // -- follow-up --

  @Transactional
  fun createFollowUp(
    dto: FollowUpCreateDto,
    actorId: UUID,
  ): FollowUpView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGY_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGY_PATIENT_REQUIRED")
    val followUpDate = dto.followUpDate ?: throw IllegalArgumentException("ONCOLOGY_FOLLOWUP_DATE_REQUIRED")
    dto.diagnosisId?.let { diagnosisId ->
      val diagnosis = findDiagnosis(diagnosisId, hospitalId)
      if (diagnosis.patientId != patientId) throw IllegalArgumentException("ONCOLOGY_DIAGNOSIS_PATIENT_MISMATCH")
    }
    dto.chemoOrderId?.let { orderId ->
      val order = findOrder(orderId, hospitalId)
      if (order.patientId != patientId) throw IllegalArgumentException("ONCOLOGY_ORDER_PATIENT_MISMATCH")
    }
    val followUp =
      followUpRepository.save(
        OncologyFollowUp(
          hospitalId = hospitalId,
          patientId = patientId,
          diagnosisId = dto.diagnosisId,
          chemoOrderId = dto.chemoOrderId,
          followUpDate = followUpDate,
          purpose = dto.purpose?.trim()?.takeIf { it.isNotEmpty() },
          clinicianName = dto.clinicianName?.trim()?.takeIf { it.isNotEmpty() },
          notes = dto.notes?.trim()?.takeIf { it.isNotEmpty() },
        ).also { it.createdBy = actorId },
      )
    return FollowUpView.from(followUp)
  }

  @Transactional(readOnly = true)
  fun listFollowUps(
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<FollowUpView> =
    followUpRepository
      .findAllForHospital(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { status == null || it.status == status.trim().lowercase() }
      .sortedBy { it.followUpDate }
      .map { FollowUpView.from(it) }

  @Transactional
  fun updateFollowUpStatus(
    id: UUID,
    dto: FollowUpStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): FollowUpView {
    val followUp = followUpRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGY_FOLLOWUP_NOT_FOUND") }
    requireSameHospital(hospitalId, followUp.hospitalId)
    val target = dto.status?.trim()?.lowercase() ?: throw IllegalArgumentException("ONCOLOGY_STATUS_REQUIRED")
    if (target !in FOLLOWUP_STATUSES) throw IllegalArgumentException("ONCOLOGY_INVALID_FOLLOWUP_STATUS")
    followUp.status = target
    dto.outcome?.let { followUp.outcome = it.trim().takeIf { v -> v.isNotEmpty() } }
    dto.notes?.let { followUp.notes = it.trim().takeIf { v -> v.isNotEmpty() } }
    followUp.updatedBy = actorId
    return FollowUpView.from(followUpRepository.save(followUp))
  }

  // -- helpers --

  private fun findDiagnosis(
    id: UUID,
    hospitalId: UUID?,
  ): OncologyDiagnosis {
    val diagnosis = diagnosisRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGY_DIAGNOSIS_NOT_FOUND") }
    requireSameHospital(hospitalId, diagnosis.hospitalId)
    return diagnosis
  }

  private fun findOrder(
    id: UUID,
    hospitalId: UUID?,
  ): ChemoOrder {
    val order = orderRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGY_ORDER_NOT_FOUND") }
    requireSameHospital(hospitalId, order.hospitalId)
    return order
  }

  private fun findAdmission(
    id: UUID,
    hospitalId: UUID?,
  ): DaycareAdmission {
    val admission = admissionRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGY_ADMISSION_NOT_FOUND") }
    requireSameHospital(hospitalId, admission.hospitalId)
    return admission
  }

  private fun findInfusion(
    id: UUID,
    hospitalId: UUID?,
  ): InfusionRecord {
    val infusion = infusionRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGY_INFUSION_NOT_FOUND") }
    requireSameHospital(hospitalId, infusion.hospitalId)
    return infusion
  }

  private fun toOrderView(order: ChemoOrder): ChemoOrderView {
    val orderId = order.id ?: throw IllegalStateException("ONCOLOGY_ORDER_ID_MISSING")
    return ChemoOrderView.from(order, drugRepository.findByOrderIdOrderByCreatedAtAsc(orderId))
  }

  private fun calculateBsa(
    heightCm: Double,
    weightKg: Double,
  ): BigDecimal {
    if (heightCm <= 0 || weightKg <= 0) throw IllegalArgumentException("ONCOLOGY_INVALID_ANTHROPOMETRICS")
    val bsa = Math.sqrt(heightCm * weightKg / 3600.0)
    return BigDecimal.valueOf(bsa).setScale(4, RoundingMode.HALF_UP)
  }

  private fun buildDrug(
    order: ChemoOrder,
    dto: ChemoOrderDrugDto,
    actorId: UUID,
  ): ChemoOrderDrug {
    val orderId = order.id ?: throw IllegalStateException("ONCOLOGY_ORDER_ID_MISSING")
    val name = dto.drugName?.trim()?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("ONCOLOGY_DRUG_NAME_REQUIRED")
    val dosePerM2 = dto.dosePerM2?.also { if (it.signum() < 0) throw IllegalArgumentException("ONCOLOGY_INVALID_DOSE") }
    val doseMg =
      when {
        dosePerM2 != null -> {
          dosePerM2.multiply(order.bsaM2).setScale(2, RoundingMode.HALF_UP)
        }

        dto.doseMg != null -> {
          if (dto.doseMg.signum() < 0) throw IllegalArgumentException("ONCOLOGY_INVALID_DOSE")
          dto.doseMg.setScale(2, RoundingMode.HALF_UP)
        }

        else -> {
          throw IllegalArgumentException("ONCOLOGY_DRUG_DOSE_REQUIRED")
        }
      }
    val dayNumber = dto.dayNumber ?: 1
    if (dayNumber < 1) throw IllegalArgumentException("ONCOLOGY_INVALID_DAY_NUMBER")
    dto.infusionDurationMin?.let { if (it <= 0) throw IllegalArgumentException("ONCOLOGY_INVALID_INFUSION_DURATION") }
    return ChemoOrderDrug(
      hospitalId = order.hospitalId,
      orderId = orderId,
      drugName = name,
      dosePerM2 = dosePerM2,
      doseMg = doseMg,
      doseUnit = dto.doseUnit?.trim()?.takeIf { it.isNotEmpty() } ?: "mg",
      route = dto.route?.trim()?.takeIf { it.isNotEmpty() } ?: "IV",
      infusionDurationMin = dto.infusionDurationMin,
      dayNumber = dayNumber,
      notes = dto.notes?.trim()?.takeIf { it.isNotEmpty() },
    ).also { it.createdBy = actorId }
  }

  private fun seedChecklistInternal(
    order: ChemoOrder,
    actorId: UUID,
  ) {
    val orderId = order.id ?: throw IllegalStateException("ONCOLOGY_ORDER_ID_MISSING")
    val existingCodes = checklistRepository.findByOrderIdOrderByCreatedAtAsc(orderId).map { it.itemCode }.toSet()
    DEFAULT_CHECKLIST.forEach { seed ->
      if (seed.code !in existingCodes) {
        checklistRepository.save(
          PreChemoChecklist(
            hospitalId = order.hospitalId,
            orderId = orderId,
            itemCode = seed.code,
            itemName = seed.name,
            category = seed.category,
            required = seed.required,
          ).also { it.createdBy = actorId },
        )
      }
    }
  }

  private fun requireChecklistComplete(orderId: UUID) {
    val required = checklistRepository.findByOrderIdOrderByCreatedAtAsc(orderId).filter { it.required }
    if (required.isEmpty() || required.any { !it.checked }) {
      throw IllegalArgumentException("ONCOLOGY_PRE_CHEMO_CHECKLIST_INCOMPLETE")
    }
  }

  private fun normalizeResourceType(raw: String?): String? {
    val value = raw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
    if (value !in RESOURCE_TYPES) throw IllegalArgumentException("ONCOLOGY_INVALID_RESOURCE_TYPE")
    return value
  }

  data class ChecklistSeed(
    val code: String,
    val name: String,
    val category: String,
    val required: Boolean,
  )

  companion object {
    val DIAGNOSIS_STATUSES = setOf("active", "remission", "recurrence", "closed")
    val ORDER_STATUSES = setOf("planned", "cleared", "in_progress", "completed", "cancelled")
    val DAYCARE_STATUSES = setOf("admitted", "in_session", "discharged")
    val RESOURCE_TYPES = setOf("chair", "bed")
    val INFUSION_STATUSES = setOf("running", "completed", "stopped")
    val REACTION_SEVERITIES = setOf("none", "mild", "moderate", "severe")
    val SUPPORTIVE_STATUSES = setOf("planned", "administered")
    val FOLLOWUP_STATUSES = setOf("scheduled", "completed", "missed")

    val DEFAULT_CHECKLIST =
      listOf(
        ChecklistSeed("cbc", "CBC — Hb, WBC, platelets", "lab", true),
        ChecklistSeed("anc", "Absolute neutrophil count (ANC)", "lab", true),
        ChecklistSeed("rft", "Renal function — creatinine / eGFR", "lab", true),
        ChecklistSeed("lft", "Liver function — bilirubin, ALT, AST", "lab", true),
        ChecklistSeed("ecg", "ECG / echocardiography baseline", "clinical", true),
        ChecklistSeed("consent", "Informed chemotherapy consent signed", "consent", true),
        ChecklistSeed("bsa_check", "Height, weight and BSA verified", "clinical", true),
        ChecklistSeed("pregnancy", "Pregnancy test (if applicable)", "safety", false),
      )
  }
}
