package com.squamed.core.ipd.service

import com.squamed.core.admissionrcm.domain.AdmissionBillingLink
import com.squamed.core.admissionrcm.domain.AdmissionPackageLink
import com.squamed.core.admissionrcm.repository.AdmissionBillingLinkRepository
import com.squamed.core.admissionrcm.repository.AdmissionPackageRepository
import com.squamed.core.admissionrcm.repository.DischargeExceptionRepository
import com.squamed.core.admissionrcm.repository.FinalBillReconciliationRepository
import com.squamed.core.admissionrcm.service.AdmissionSetupService
import com.squamed.core.billing.api.PostChargeDto
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.TariffItemRepository
import com.squamed.core.billing.service.BillingService
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.hospitalconfig.domain.Bed
import com.squamed.core.hospitalconfig.repository.BedRepository
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.identity.service.DepartmentScopeService
import com.squamed.core.ipd.api.AdmissionCreateDto
import com.squamed.core.ipd.api.AdmissionDischargeDto
import com.squamed.core.ipd.api.AdmissionRequestCompleteDto
import com.squamed.core.ipd.api.AdmissionRequestCreateDto
import com.squamed.core.ipd.api.AdmissionRequestView
import com.squamed.core.ipd.api.AdmissionTransferDto
import com.squamed.core.ipd.api.AdmissionTransferView
import com.squamed.core.ipd.api.AdmissionView
import com.squamed.core.ipd.api.AttendantCreateDto
import com.squamed.core.ipd.api.AttendantView
import com.squamed.core.ipd.api.BedBoardRowView
import com.squamed.core.ipd.api.DietManifestRowView
import com.squamed.core.ipd.api.DietOrderRequestDto
import com.squamed.core.ipd.api.DietOrderView
import com.squamed.core.ipd.api.DischargeChecklistView
import com.squamed.core.ipd.api.DischargeSummaryUpsertDto
import com.squamed.core.ipd.api.DischargeSummaryView
import com.squamed.core.ipd.api.PlanDischargeDto
import com.squamed.core.ipd.api.RoomChargeRequestDto
import com.squamed.core.ipd.api.SummarySignDto
import com.squamed.core.ipd.domain.Admission
import com.squamed.core.ipd.domain.AdmissionRequest
import com.squamed.core.ipd.domain.AdmissionTransfer
import com.squamed.core.ipd.domain.Attendant
import com.squamed.core.ipd.domain.DischargeChecklist
import com.squamed.core.ipd.domain.DischargeSummary
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.ipd.repository.AdmissionRequestRepository
import com.squamed.core.ipd.repository.AdmissionTransferRepository
import com.squamed.core.ipd.repository.AttendantRepository
import com.squamed.core.ipd.repository.DischargeChecklistRepository
import com.squamed.core.ipd.repository.DischargeSummaryRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.task.api.TaskCreateDto
import com.squamed.core.task.service.TaskService
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class AdmissionService(
  private val admissionRepository: AdmissionRepository,
  private val admissionRequestRepository: AdmissionRequestRepository,
  private val transferRepository: AdmissionTransferRepository,
  private val dischargeSummaryRepository: DischargeSummaryRepository,
  private val attendantRepository: AttendantRepository,
  private val dischargeChecklistRepository: DischargeChecklistRepository,
  private val dietOrderRepository: com.squamed.core.ipd.repository.DietOrderRepository,
  private val bedRepository: BedRepository,
  private val roomRepository: com.squamed.core.hospitalconfig.repository.RoomRepository,
  private val chargeRepository: com.squamed.core.billing.repository.ChargeRepository,
  private val invoiceRepository: InvoiceRepository,
  private val tariffItemRepository: TariffItemRepository,
  private val billingService: BillingService,
  private val allergyRepository: com.squamed.core.patient.repository.AllergyRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val taskService: TaskService,
  private val eventPublisher: DomainEventPublisher,
  private val notificationEventService: com.squamed.core.notification.service.NotificationEventService,
  private val admissionSetupService: AdmissionSetupService,
  private val admissionPackageRepository: AdmissionPackageRepository,
  private val admissionBillingLinkRepository: AdmissionBillingLinkRepository,
  private val dischargeExceptionRepository: DischargeExceptionRepository,
  private val finalBillReconciliationRepository: FinalBillReconciliationRepository,
  private val wardRepository: com.squamed.core.hospitalconfig.repository.WardRepository,
  private val handoffService: com.squamed.core.handoff.service.HandoffService,
  private val departmentScopeService: DepartmentScopeService,
) {
  @Transactional
  fun admit(
    dto: AdmissionCreateDto,
    actorId: UUID,
  ): AdmissionView = admit(dto, actorId, null)

  @Transactional
  fun admit(
    dto: AdmissionCreateDto,
    actorId: UUID,
    principal: SquamedPrincipal?,
  ): AdmissionView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("ADMISSION_PATIENT_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ADMISSION_HOSPITAL_REQUIRED")
    val admissionType = dto.admissionType ?: "elective"
    if (admissionType !in ADMISSION_TYPES) throw IllegalArgumentException("ADMISSION_INVALID_TYPE")
    val source = dto.source ?: "reception"
    if (source !in ADMISSION_SOURCES) throw IllegalArgumentException("ADMISSION_INVALID_SOURCE")
    val isolation = (dto.isolationType ?: "NONE").uppercase()
    if (isolation !in ISOLATION_TYPES) throw IllegalArgumentException("ADMISSION_ISOLATION_INVALID")
    val payerType = normalizePayerType(dto.payerType ?: "cash")
    val estimatedCost = dto.estimatedCost ?: BigDecimal.ZERO
    if (estimatedCost.signum() < 0) throw IllegalArgumentException("ADMISSION_ESTIMATED_COST_INVALID")
    val advanceDeposit = dto.advanceDeposit ?: BigDecimal.ZERO
    if (advanceDeposit.signum() < 0) throw IllegalArgumentException("ADMISSION_ADVANCE_DEPOSIT_INVALID")
    val creditLimit = dto.creditLimit ?: BigDecimal.ZERO
    if (creditLimit.signum() < 0) throw IllegalArgumentException("ADMISSION_CREDIT_LIMIT_INVALID")
    val admitting = dto.admittingConsultantId ?: dto.attendingDoctorId
    val treating = dto.treatingConsultantId ?: admitting

    val bed = allocateBed(hospitalId, dto.bedId, dto.wardId, isolation, patientId)
    if (principal != null) requireWardAccess(principal.userId, bed.wardId, hospitalId)
    val roomCategory =
      dto.roomCategory?.trim()?.ifBlank { null }
        ?: bed.roomId?.let { roomRepository.findById(it).orElse(null)?.type }
        ?: bed.type
    val now = Instant.now()
    val admission =
      admissionRepository.save(
        Admission(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = dto.encounterId,
          visitId = dto.visitId,
          admissionType = admissionType,
          status = "admitted",
          bedId = bed.id,
          wardId = dto.wardId ?: bed.wardId,
          roomId = bed.roomId,
          attendingDoctorId = dto.attendingDoctorId ?: treating,
          admissionDiagnosis = dto.admissionDiagnosis,
          source = source,
          admittedAt = now,
          admittedBy = actorId,
          isolationType = isolation,
          payerType = payerType,
          payerName = dto.payerName?.trim()?.ifBlank { null },
          policyId = dto.policyId,
          policyNumber = dto.policyNumber?.trim()?.ifBlank { null },
          memberId = dto.memberId?.trim()?.ifBlank { null },
          preauthId = dto.preauthId,
          preauthNumber = dto.preauthNumber?.trim()?.ifBlank { null },
          packageId = dto.packageId,
          packageVersionId = dto.packageVersionId,
          packageCode = dto.packageCode?.trim()?.ifBlank { null },
          estimatedCost = estimatedCost,
          advanceDeposit = advanceDeposit,
          creditLimit = creditLimit,
          admittingConsultantId = admitting,
          treatingConsultantId = treating,
          roomCategory = roomCategory,
          admissionConsentSigned = dto.admissionConsentSigned == true,
          admissionConsentAt = if (dto.admissionConsentSigned == true) now else null,
          admissionConsentByName = dto.admissionConsentByName?.trim()?.ifBlank { null },
        ).also { it.createdBy = actorId },
      )
    occupyBed(bed)
    val admissionId = admission.id ?: throw IllegalStateException("ADMISSION_ID_MISSING")
    admissionSetupService.applyAdmissionSetup(admission, dto, actorId, principal)
    // 04.01: created + admitted + bed assignment are separate cataloged events.
    publish(admission, "admission.created", now, mapOf("patientId" to patientId, "admissionType" to admissionType, "payerType" to payerType))
    publish(admission, "admission.admitted", now, mapOf("patientId" to patientId, "bedId" to bed.id, "admissionType" to admissionType))
    publish(admission, "admission.bed_assigned", now, mapOf("bedId" to bed.id, "isolationType" to isolation))
    return admissionView(admission)
  }

  @Transactional(readOnly = true)
  fun listAdmissions(
    patientId: UUID?,
    status: String?,
    wardId: UUID?,
    hospitalId: UUID?,
    actorId: UUID? = null,
  ): List<AdmissionView> {
    val admissions =
      when {
        patientId != null -> admissionRepository.findByPatientId(patientId, hospitalId)
        status != null -> admissionRepository.findByStatus(status, hospitalId)
        wardId != null -> admissionRepository.findByWardId(wardId, hospitalId)
        else -> admissionRepository.findAllByHospital(hospitalId)
      }
    return admissions
      .filter { canAccessAdmission(actorId, it) }
      .sortedByDescending { it.admittedAt ?: Instant.EPOCH }
      .map { admissionView(it) }
  }

  @Transactional(readOnly = true)
  fun getAdmission(
    id: UUID,
    hospitalId: UUID?,
    actorId: UUID? = null,
  ): AdmissionView {
    val admission = findAdmission(id)
    // 00.04 tenant sweep: the parent admission's hospital gates this read.
    requireSameHospital(hospitalId, admission.hospitalId)
    requireAdmissionScope(actorId, admission)
    return admissionView(admission)
  }

  @Transactional(readOnly = true)
  fun requireAdmissionAccess(
    admissionId: UUID,
    hospitalId: UUID?,
    actorId: UUID?,
  ) {
    val admission = findAdmission(admissionId)
    requireSameHospital(hospitalId, admission.hospitalId)
    requireAdmissionScope(actorId, admission)
  }

  @Transactional(readOnly = true)
  fun listTransfers(
    admissionId: UUID,
    hospitalId: UUID?,
    actorId: UUID? = null,
  ): List<AdmissionTransferView> {
    // 00.04 tenant sweep: sub-resources are admission-keyed - one parent check covers them.
    val admission = findAdmission(admissionId)
    requireSameHospital(hospitalId, admission.hospitalId)
    requireAdmissionScope(actorId, admission)
    return transferRepository.findByAdmissionIdOrderByTransferredAtDesc(admissionId).map { AdmissionTransferView.from(it) }
  }

  private fun canAccessAdmission(
    actorId: UUID?,
    admission: Admission,
  ): Boolean {
    if (actorId == null) return true
    return canAccessWard(actorId, admission.wardId, admission.hospitalId)
  }

  private fun requireAdmissionScope(
    actorId: UUID?,
    admission: Admission,
  ) {
    if (!canAccessAdmission(actorId, admission)) throw AccessDeniedException("DEPARTMENT_FORBIDDEN")
  }

  private fun canAccessWard(
    actorId: UUID?,
    wardId: UUID?,
    hospitalId: UUID?,
  ): Boolean {
    if (actorId == null || wardId == null) return true
    val ward = wardRepository.findById(wardId).orElse(null) ?: return true
    if (!departmentScopeService.canAccessDepartmentId(actorId, ward.departmentId, ward.hospitalId)) return false
    val scope = departmentScopeService.accessScopeFor(actorId)
    if (scope.isAdmin || !scope.explicitLocationScope) return true
    return wardLocationTokens(ward).any { it in scope.locations }
  }

  private fun requireWardAccess(
    actorId: UUID?,
    wardId: UUID?,
    hospitalId: UUID?,
  ) {
    if (actorId == null || wardId == null) return
    val ward = wardRepository.findById(wardId).orElse(null) ?: return
    departmentScopeService.requireDepartmentAccess(actorId, ward.departmentId, ward.hospitalId)
    val scope = departmentScopeService.accessScopeFor(actorId)
    if (scope.isAdmin || !scope.explicitLocationScope) return
    if (wardLocationTokens(ward).none { it in scope.locations }) throw AccessDeniedException("LOCATION_FORBIDDEN")
  }

  private fun wardLocationTokens(ward: com.squamed.core.hospitalconfig.domain.Ward): Set<String> {
    val tokens = linkedSetOf<String>()
    listOfNotNull(ward.type, ward.code, ward.name).forEach { raw ->
      val value = raw.trim().uppercase()
      if (value.isNotEmpty()) tokens.add(value)
      if (value.contains("ICU")) tokens.add("ICU")
      if (value.contains("NICU")) tokens.add("NICU")
      if (value.contains("EMERGENCY") || value == "ER" || value.contains("CASUALTY")) tokens.add("EMERGENCY")
      if (value.contains("THEATRE") || value.contains("OPERATION") || value == "OT") tokens.add("OT")
      if (value.contains("DIALYSIS")) tokens.add("DIALYSIS")
      if (value.contains("LABOUR") || value.contains("MATERNITY")) tokens.add("LABOUR_ROOM")
      if (value.contains("ONCOLOGY")) tokens.add("ONCOLOGY_DAYCARE")
      if (value.contains("WARD") || value.contains("GENERAL")) tokens.add("WARD")
    }
    return tokens
  }

  @Transactional
  fun transfer(
    admissionId: UUID,
    dto: AdmissionTransferDto,
    actorId: UUID,
  ): AdmissionView {
    val admission = findAdmission(admissionId)
    requireAdmissionScope(actorId, admission)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val toBedId = dto.toBedId ?: throw IllegalArgumentException("ADMISSION_TO_BED_REQUIRED")
    val currentBedId = admission.bedId
    if (toBedId == currentBedId) throw IllegalArgumentException("ADMISSION_SAME_BED")
    val toBed = bedRepository.findById(toBedId).orElseThrow { IllegalArgumentException("ADMISSION_BED_NOT_FOUND") }
    requireWardAccess(actorId, toBed.wardId, admission.hospitalId)
    if (toBed.status != "available") throw IllegalArgumentException("ADMISSION_BED_NOT_AVAILABLE")
    // 04.01: transfers keep the isolation + gender rules.
    if (toBed.isolationType != admission.isolationType) throw IllegalArgumentException("ADMISSION_BED_RULE_VIOLATION")
    val patientGender =
      patientRecordRepository
        .findById(admission.patientId)
        .orElse(null)
        ?.gender
        ?.lowercase()
    if (toBed.genderPolicy != "ANY" && patientGender != null && toBed.genderPolicy.lowercase() != patientGender) {
      throw IllegalArgumentException("ADMISSION_BED_RULE_VIOLATION")
    }
    val activePackage = admissionPackageRepository.findFirstByAdmissionIdAndStatusOrderBySelectedAtDesc(admissionId, "ACTIVE")
    val toRoomCategory = toBed.roomId?.let { roomRepository.findById(it).orElse(null)?.type } ?: toBed.type
    val allowedRoomCategories = activePackage?.allowedRoomCategories
    if (!allowedRoomCategories.isNullOrBlank()) {
      val allowed = allowedRoomCategories.split(",").map { it.trim().lowercase() }
      if (toRoomCategory.trim().lowercase() !in allowed) throw IllegalArgumentException("ADMISSION_PACKAGE_ROOM_CATEGORY_MISMATCH")
    }

    val oldBed = currentBedId?.let { bedRepository.findById(it).orElseThrow { IllegalArgumentException("ADMISSION_BED_NOT_FOUND") } }
    val now = Instant.now()
    val transfer =
      transferRepository.save(
        AdmissionTransfer(
          admissionId = admissionId,
          fromBedId = currentBedId,
          toBedId = toBedId,
          reason = dto.reason,
          transferredAt = now,
          transferredBy = actorId,
        ),
      )
    admission.bedId = toBedId
    admission.wardId = toBed.wardId
    admission.roomId = toBed.roomId
    admission.roomCategory = toRoomCategory
    admission.updatedBy = actorId
    admissionRepository.save(admission)
    oldBed?.status = "available"
    toBed.status = "occupied"
    bedRepository.saveAll(listOfNotNull(oldBed, toBed))
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "admission.transferred",
        occurredAt = now,
        source = "ipd-service",
        entityType = "admission",
        entityId = admissionId,
        hospitalId = admission.hospitalId,
        payload = mapOf("patientId" to admission.patientId, "fromBedId" to currentBedId, "toBedId" to toBedId, "reason" to dto.reason),
      ),
    )
    publish(admission, "admission.bed_assigned", now, mapOf("patientId" to admission.patientId, "bedId" to toBedId, "fromBedId" to currentBedId))
    val targetDepartment = if (isIcuBed(toBed)) "ICU" else "WARD"
    handoffService.create(
      com.squamed.core.handoff.api.HandoffCreateDto(
        patientId = admission.patientId,
        encounterId = null,
        sourceDepartment = "WARD",
        targetDepartment = targetDepartment,
        sourceType = "IPD",
        targetType = targetDepartment,
        title = "Patient transfer handoff",
        summary = dto.reason,
        priority = if (targetDepartment == "ICU") "URGENT" else "ROUTINE",
        payload =
          mapOf(
            "admissionId" to admissionId,
            "patientId" to admission.patientId,
            "fromBedId" to currentBedId,
            "bedId" to toBedId,
            "wardId" to toBed.wardId,
            "reason" to dto.reason,
            "dedupeKey" to "admission-transfer:${transfer.id}",
          ),
      ),
      admission.hospitalId,
      actorId,
    )
    return admissionView(admission)
  }

  private fun isIcuBed(bed: Bed): Boolean {
    val ward = bed.wardId?.let { wardRepository.findById(it).orElse(null) }
    val haystack = listOfNotNull(ward?.type, ward?.name, ward?.code, bed.type, bed.label).joinToString(" ").lowercase()
    return haystack.contains("icu") || haystack.contains("intensive care") || haystack.contains("critical care")
  }

  @Transactional
  fun discharge(
    admissionId: UUID,
    dto: AdmissionDischargeDto,
    actorId: UUID,
  ): AdmissionView {
    val admission = findAdmission(admissionId)
    requireAdmissionScope(actorId, admission)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val dischargeType = (dto.dischargeType ?: "routine").trim().lowercase()
    if (dischargeType !in DISCHARGE_TYPES) throw IllegalArgumentException("DISCHARGE_TYPE_INVALID")
    // 04.01: the discharge checklist gates the state machine.
    val checklist = dischargeChecklistRepository.findByAdmissionId(admissionId).orElse(null)
    val summary = dischargeSummaryRepository.findByAdmissionId(admissionId).orElse(null)
    val hasUnpaid = hasBlockingUnpaidInvoice(admission)
    if (checklist?.pharmacyReturnDone != true || checklist.finalBillVerified != true || summary?.status != "SIGNED" || hasUnpaid) {
      throw IllegalStateException("DISCHARGE_CHECKLIST_INCOMPLETE")
    }
    val activeChecklist = checklist ?: throw IllegalStateException("DISCHARGE_CHECKLIST_INCOMPLETE")
    val insured = admission.payerType != "cash" && admission.payerType != "credit"
    if (insured) {
      if (!activeChecklist.preauthClosureDone) throw IllegalStateException("DISCHARGE_PREAUTH_CLOSURE_REQUIRED")
      if (!activeChecklist.summarySubmitted) throw IllegalStateException("DISCHARGE_SUMMARY_SUBMISSION_REQUIRED")
      if (!activeChecklist.claimPacketAssembled) throw IllegalStateException("DISCHARGE_CLAIM_PACKET_REQUIRED")
      if (!activeChecklist.shareSplitDone) throw IllegalStateException("DISCHARGE_SHARE_SPLIT_REQUIRED")
      if (!activeChecklist.finalBillReconciled) throw IllegalStateException("DISCHARGE_FINAL_BILL_RECONCILIATION_REQUIRED")
    } else if (admission.payerType == "credit") {
      if (!activeChecklist.summarySubmitted) throw IllegalStateException("DISCHARGE_SUMMARY_SUBMISSION_REQUIRED")
      if (!activeChecklist.finalBillReconciled) throw IllegalStateException("DISCHARGE_FINAL_BILL_RECONCILIATION_REQUIRED")
    }
    val exception = dischargeExceptionRepository.findByAdmissionId(admissionId)
    if (dischargeType in RISK_CONSENT_DISCHARGE_TYPES) {
      if (exception?.riskConsentSigned != true && !activeChecklist.riskConsentDone) {
        throw IllegalStateException("DISCHARGE_RISK_CONSENT_REQUIRED")
      }
    }
    if (dischargeType in DEATH_DISCHARGE_TYPES) {
      val deathOk = exception != null && (!exception.deathSummary.isNullOrBlank() || !exception.causeOfDeath.isNullOrBlank())
      val handoverOk = exception != null && !exception.bodyHandoverTo.isNullOrBlank() && exception.bodyHandoverAt != null
      if (!deathOk || !handoverOk) throw IllegalStateException("DISCHARGE_DEATH_WORKFLOW_REQUIRED")
    }
    val now = Instant.now()
    admission.status = "discharged"
    admission.dischargedAt = now
    admission.dischargeType = dischargeType
    admission.dischargeNotes = dto.dischargeNotes
    admission.updatedBy = actorId
    admissionRepository.save(admission)
    // 04.01: the released bed goes to housekeeping (cleaning), not straight back to available.
    releaseBedForHousekeeping(admission, actorId)
    if (dto.summaryText != null || dto.followUpPlan != null || dto.medicationsAtDischarge != null || dto.instructions != null) {
      upsertSummary(
        admissionId,
        DischargeSummaryUpsertDto(
          summaryText = dto.summaryText,
          followUpPlan = dto.followUpPlan,
          medicationsAtDischarge = dto.medicationsAtDischarge,
          instructions = dto.instructions,
        ),
        actorId,
      )
    }
    publish(admission, "admission.discharged", now, mapOf("patientId" to admission.patientId, "dischargeType" to dischargeType))
    notificationEventService.notifyPatient(
      patientId = admission.patientId,
      hospitalId = admission.hospitalId,
      templateCode = "discharge_summary",
      variables =
        mapOf(
          "dischargeDate" to now.toString(),
          "summary" to (summary?.summaryText ?: ""),
          "followUpPlan" to (summary?.followUpPlan ?: ""),
          "instructions" to (summary?.instructions ?: ""),
          "medications" to (summary?.medicationsAtDischarge ?: ""),
        ),
      actorId = actorId,
    )
    // Discharge records hand off to MRD for statutory/medical-record completion.
    handoffService.create(
      com.squamed.core.handoff.api.HandoffCreateDto(
        patientId = admission.patientId,
        encounterId = null,
        sourceDepartment = "IPD",
        targetDepartment = "MRD",
        sourceType = "IPD",
        targetType = "MRD",
        title = "Discharge medical records handoff",
        summary = "Discharge type: $dischargeType",
        priority = "ROUTINE",
        payload =
          mapOf(
            "admissionId" to admissionId,
            "patientId" to admission.patientId,
            "encounterId" to null,
            "dischargeType" to dischargeType,
            "dedupeKey" to "discharge:$admissionId",
          ),
      ),
      admission.hospitalId,
      actorId,
    )
    return admissionView(admission)
  }

  // -- 04.01 expected-discharge planning + checklist + summary signature --

  @Transactional
  fun planDischarge(
    admissionId: UUID,
    dto: PlanDischargeDto,
    actorId: UUID,
  ): AdmissionView {
    val admission = findAdmission(admissionId)
    requireAdmissionScope(actorId, admission)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    admission.expectedDischargeAt = dto.expectedDischargeAt
    admission.updatedBy = actorId
    admissionRepository.save(admission)
    publish(admission, "admission.discharge_planned", Instant.now(), mapOf("expectedDischargeAt" to dto.expectedDischargeAt.toString()))
    return admissionView(admission)
  }

  @Transactional
  fun getChecklist(
    admissionId: UUID,
    hospitalId: UUID?,
    actorId: UUID? = null,
  ): DischargeChecklistView {
    val admission = findAdmission(admissionId)
    requireSameHospital(hospitalId, admission.hospitalId)
    requireAdmissionScope(actorId, admission)
    return dischargeChecklistRepository.findByAdmissionId(admissionId).map { DischargeChecklistView.from(it) }.orElseGet {
      DischargeChecklistView(admissionId, false, null, false, null, null)
    }
  }

  @Transactional
  fun completeChecklistItem(
    admissionId: UUID,
    item: String,
    actorId: UUID,
  ): DischargeChecklistView {
    val admission = findAdmission(admissionId)
    requireAdmissionScope(actorId, admission)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val checklist = dischargeChecklistRepository.findByAdmissionId(admissionId).orElseGet { DischargeChecklist(admissionId = admissionId) }
    when (item.lowercase()) {
      "pharmacy_return" -> {
        checklist.pharmacyReturnDone = true
        checklist.pharmacyReturnAt = Instant.now()
      }

      "final_bill" -> {
        if (hasBlockingUnpaidInvoice(admission)) throw IllegalStateException("DISCHARGE_BILL_UNSETTLED")
        checklist.finalBillVerified = true
      }

      // 04.08: the medication-reconciliation review opens a task for the attending doctor.
      "med_rec" -> {
        checklist.medRecDone = true
        checklist.medRecAt = Instant.now()
        taskService.createTask(
          TaskCreateDto(
            hospitalId = admission.hospitalId,
            title = "Medication reconciliation review",
            description = "Review the discharge medication list before the summary is signed (admission ${admission.id})",
            assigneeId = admission.attendingDoctorId,
            priority = "normal",
            relatedType = "DISCHARGE",
            relatedId = admission.id,
          ),
          actorId,
        )
      }

      "preauth_closure" -> {
        checklist.preauthClosureDone = true
        checklist.preauthClosureAt = Instant.now()
      }

      "summary_submitted" -> {
        checklist.summarySubmitted = true
        checklist.summarySubmittedAt = Instant.now()
      }

      "claim_packet" -> {
        checklist.claimPacketAssembled = true
        checklist.claimPacketAt = Instant.now()
      }

      "share_split" -> {
        checklist.shareSplitDone = true
        checklist.shareSplitAt = Instant.now()
      }

      "final_bill_reconciled" -> {
        checklist.finalBillReconciled = true
        checklist.finalBillReconciledAt = Instant.now()
      }

      "risk_consent" -> {
        checklist.riskConsentDone = true
        checklist.riskConsentAt = Instant.now()
      }

      "death_summary" -> {
        checklist.deathSummaryDone = true
        checklist.deathSummaryAt = Instant.now()
      }

      "body_handover" -> {
        checklist.bodyHandoverDone = true
        checklist.bodyHandoverAt = Instant.now()
      }

      "attendant_pass" -> {
        checklist.attendantPassReturned = true
        checklist.attendantPassReturnedAt = Instant.now()
      }

      else -> {
        throw IllegalArgumentException("DISCHARGE_CHECKLIST_ITEM_INVALID")
      }
    }
    if (checklist.pharmacyReturnDone && checklist.finalBillVerified) {
      checklist.completedBy = actorId
      checklist.completedAt = Instant.now()
    }
    return DischargeChecklistView.from(dischargeChecklistRepository.save(checklist))
  }

  @Transactional
  fun signSummary(
    admissionId: UUID,
    dto: SummarySignDto,
    actorId: UUID,
  ): DischargeSummaryView {
    requireAdmissionScope(actorId, findAdmission(admissionId))
    // 04.08: the summary cannot finalize before the medication-reconciliation review.
    val checklist = dischargeChecklistRepository.findByAdmissionId(admissionId).orElse(null)
    if (checklist?.medRecDone != true) throw IllegalStateException("DISCHARGE_MEDREC_REQUIRED")
    val summary = dischargeSummaryRepository.findByAdmissionId(admissionId).orElseThrow { IllegalArgumentException("ADMISSION_SUMMARY_MISSING") }
    if (summary.status == "SIGNED") throw IllegalArgumentException("SUMMARY_ALREADY_SIGNED")
    if (dto.icdCodes.isEmpty() || dto.icdCodes.any { it.isBlank() }) throw IllegalArgumentException("SUMMARY_ICD_REQUIRED")
    if (summary.summaryText.isNullOrBlank()) throw IllegalArgumentException("SUMMARY_TEXT_REQUIRED")
    summary.status = "SIGNED"
    summary.icdCodes = dto.icdCodes.joinToString(",") { it.trim() }
    summary.signedBy = actorId
    summary.signedAt = Instant.now()
    val saved = dischargeSummaryRepository.save(summary)
    checklist.summarySubmitted = true
    checklist.summarySubmittedAt = checklist.summarySubmittedAt ?: Instant.now()
    checklist.updatedBy = actorId
    dischargeChecklistRepository.save(checklist)
    val admission = findAdmission(admissionId)
    publish(admission, "admission.summary_signed", Instant.now(), mapOf("icdCodes" to saved.icdCodes))
    return DischargeSummaryView.from(saved)
  }

  // -- 04.01 bed board + housekeeping transitions --

  @Transactional(readOnly = true)
  fun bedBoard(
    hospitalId: UUID?,
    actorId: UUID? = null,
  ): List<BedBoardRowView> {
    val beds =
      (if (hospitalId == null) bedRepository.findAll() else bedRepository.findAll().filter { it.hospitalId == hospitalId })
        .filter { canAccessWard(actorId, it.wardId, it.hospitalId) }
    val occupants =
      admissionRepository
        .findAllByHospital(hospitalId)
        .filter { it.status == "admitted" && it.bedId != null }
        .associateBy { it.bedId }
    val names =
      occupants.values
        .mapNotNull { it.patientId }
        .distinct()
        .associateWith { patientName(it) }
    val rooms = (if (hospitalId == null) roomRepository.findAll() else roomRepository.findByHospitalId(hospitalId)).associateBy { it.id }
    return beds
      .sortedWith(compareBy({ it.wardId?.toString() ?: "" }, { it.label }))
      .map { bed ->
        val occupant = occupants[bed.id]
        BedBoardRowView(
          bedId = bed.id,
          label = bed.label,
          wardId = bed.wardId,
          roomId = bed.roomId,
          status = bed.status,
          isolationType = bed.isolationType,
          genderPolicy = bed.genderPolicy,
          admissionId = occupant?.id,
          patientId = occupant?.patientId,
          admittedAt = occupant?.admittedAt,
          patientName = occupant?.patientId?.let { names[it] },
          roomCategory = bed.roomId?.let { rooms[it]?.type } ?: bed.type,
          bedType = bed.type,
        )
      }
  }

  @Transactional
  fun markBed(
    bedId: UUID,
    status: String,
    hospitalId: UUID?,
    actorId: UUID? = null,
  ): BedBoardRowView {
    val bed = bedRepository.findById(bedId).orElseThrow { IllegalArgumentException("ADMISSION_BED_NOT_FOUND") }
    requireSameHospital(hospitalId, bed.hospitalId)
    requireWardAccess(actorId, bed.wardId, bed.hospitalId)
    if (status !in setOf("cleaning", "available")) throw IllegalArgumentException("BED_STATUS_INVALID")
    bed.status = status
    val saved = bedRepository.save(bed)
    return BedBoardRowView(saved.id, saved.label, saved.wardId, saved.roomId, saved.status, saved.isolationType, saved.genderPolicy, null, null, null, null)
  }

  @Transactional
  fun upsertDischargeSummary(
    admissionId: UUID,
    dto: DischargeSummaryUpsertDto,
    actorId: UUID,
  ): DischargeSummaryView = upsertSummary(admissionId, dto, actorId)

  @Transactional(readOnly = true)
  fun getDischargeSummary(
    admissionId: UUID,
    hospitalId: UUID?,
    actorId: UUID? = null,
  ): DischargeSummaryView {
    val admission = findAdmission(admissionId)
    requireSameHospital(hospitalId, admission.hospitalId)
    requireAdmissionScope(actorId, admission)
    return dischargeSummaryRepository
      .findByAdmissionId(admissionId)
      .map { DischargeSummaryView.from(it) }
      .orElseThrow { IllegalArgumentException("ADMISSION_SUMMARY_MISSING") }
  }

  @Transactional(readOnly = true)
  fun listAttendants(
    admissionId: UUID,
    hospitalId: UUID?,
  ): List<AttendantView> {
    requireSameHospital(hospitalId, findAdmission(admissionId).hospitalId)
    return attendantRepository.findByAdmissionId(admissionId).map { AttendantView.from(it) }
  }

  @Transactional
  fun addAttendant(
    admissionId: UUID,
    dto: AttendantCreateDto,
    actorId: UUID,
  ): AttendantView {
    val name = dto.name ?: throw IllegalArgumentException("ATTENDANT_NAME_REQUIRED")
    val attendant =
      attendantRepository.save(
        Attendant(
          admissionId = admissionId,
          name = name,
          relationship = dto.relationship,
          phone = dto.phone,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return AttendantView.from(attendant)
  }

  private fun upsertSummary(
    admissionId: UUID,
    dto: DischargeSummaryUpsertDto,
    actorId: UUID,
  ): DischargeSummaryView {
    requireAdmissionScope(actorId, findAdmission(admissionId))
    val summary =
      dischargeSummaryRepository.findByAdmissionId(admissionId).orElseGet {
        DischargeSummary(admissionId = admissionId, preparedAt = Instant.now())
      }
    // 04.01: a signed summary is immutable.
    if (summary.status == "SIGNED") throw IllegalArgumentException("SUMMARY_ALREADY_SIGNED")
    summary.summaryText = dto.summaryText ?: summary.summaryText
    summary.followUpPlan = dto.followUpPlan ?: summary.followUpPlan
    summary.medicationsAtDischarge = dto.medicationsAtDischarge ?: summary.medicationsAtDischarge
    summary.instructions = dto.instructions ?: summary.instructions
    if (summary.createdAt == null) summary.preparedBy = actorId
    dischargeSummaryRepository.save(summary)
    return DischargeSummaryView.from(summary)
  }

  private fun allocateBed(
    hospitalId: UUID,
    requestedBedId: UUID?,
    wardId: UUID?,
    isolation: String,
    patientId: UUID,
  ): Bed {
    val patientGender =
      patientRecordRepository
        .findById(patientId)
        .orElse(null)
        ?.gender
        ?.lowercase()

    fun allowed(bed: Bed): Boolean {
      // Isolation beds serve isolation patients; non-isolation patients stay in NONE beds.
      if (bed.isolationType != isolation) return false
      // Gender policy: ANY or the patient's gender.
      if (bed.genderPolicy != "ANY" && patientGender != null && bed.genderPolicy.lowercase() != patientGender) return false
      return true
    }
    if (requestedBedId != null) {
      val bed = bedRepository.findByIdForUpdate(requestedBedId).orElseThrow { IllegalArgumentException("ADMISSION_BED_NOT_FOUND") }
      if (bed.hospitalId != hospitalId) throw IllegalArgumentException("ADMISSION_BED_NOT_FOUND")
      if (bed.status != "available") throw IllegalArgumentException("ADMISSION_BED_NOT_AVAILABLE")
      if (!allowed(bed)) throw IllegalArgumentException("ADMISSION_BED_RULE_VIOLATION")
      return bed
    }
    val candidates =
      bedRepository
        .findByHospitalIdAndStatusForUpdate(hospitalId, "available")
        .filter { bed -> allowed(bed) }
    val bed = if (wardId != null) candidates.firstOrNull { it.wardId == wardId } else candidates.firstOrNull()
    return bed ?: throw IllegalArgumentException("ADMISSION_NO_BED_AVAILABLE")
  }

  private fun occupyBed(bed: Bed) {
    bed.status = "occupied"
    bedRepository.save(bed)
  }

  // 04.01: bed release = cleaning + a housekeeping task; the board shows cleaning until cleared.
  private fun releaseBedForHousekeeping(
    admission: Admission,
    actorId: UUID,
  ) {
    val bedId = admission.bedId ?: return
    val bed = bedRepository.findById(bedId).orElseThrow { IllegalArgumentException("ADMISSION_BED_NOT_FOUND") }
    bed.status = "cleaning"
    bedRepository.save(bed)
    val task =
      taskService.createTask(
        TaskCreateDto(
          hospitalId = admission.hospitalId,
          title = "Housekeeping: bed ${bed.label}",
          description = "Terminal cleaning for bed ${bed.label} after discharge of admission ${admission.id}",
          priority = "normal",
          relatedType = "HOUSEKEEPING",
          relatedId = bed.id,
        ),
        actorId,
      )
    publish(admission, "housekeeping.task_created", Instant.now(), mapOf("bedId" to bed.id, "taskId" to task.id))
  }

  private fun publish(
    admission: Admission,
    eventType: String,
    at: Instant,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = at,
        source = "ipd-service",
        entityType = "admission",
        entityId = admission.id,
        hospitalId = admission.hospitalId,
        payload = payload,
      ),
    )
  }

  // -- 04.08 room charges, interim bills, dietary --

  @Transactional
  fun postRoomCharge(
    admissionId: UUID,
    dto: RoomChargeRequestDto,
    principal: SquamedPrincipal,
  ): com.squamed.core.billing.api.ChargeView {
    val admission = findAdmission(admissionId)
    val bed = admission.bedId?.let { bedRepository.findById(it).orElse(null) }
    val end = admission.dischargedAt ?: Instant.now()
    val start = admission.admittedAt ?: end
    val hours =
      dto.hours ?: kotlin.math
        .ceil(
          java.time.Duration
            .between(start, end)
            .toMinutes() / 60.0,
        ).toInt()
        .coerceAtLeast(1)
    if (hours <= 0) throw IllegalArgumentException("ROOM_CHARGE_HOURS_INVALID")
    // India: the room master carries the per-day tariff; fall back to a tariff item when absent.
    val room = bed?.roomId?.let { roomRepository.findById(it).orElse(null) }
    val roomCategory = (admission.roomCategory ?: room?.type ?: bed?.type ?: "standard").trim().lowercase()
    val activePackage = admissionPackageRepository.findFirstByAdmissionIdAndStatusOrderBySelectedAtDesc(admissionId, "ACTIVE")
    if (activePackage != null) {
      if (!packageRoomAllowed(activePackage, roomCategory)) throw IllegalArgumentException("PACKAGE_ROOM_CATEGORY_VIOLATION")
      val packageHours = activePackage.packageDays * 24
      if (packageHours > 0 && hours <= packageHours) throw IllegalStateException("ROOM_CHARGE_INCLUDED_IN_PACKAGE")
    }
    val roomCode = "ROOM-" + (bed?.type ?: "standard").uppercase()
    val rate =
      dto.unitPriceInr
        ?: room?.tariffPerDay?.takeIf { it.signum() > 0 }
        ?: tariffItemRepository.findByCode(admission.hospitalId, roomCode).firstOrNull { it.isActive }?.priceInr
        ?: throw IllegalArgumentException("ROOM_RATE_NOT_CONFIGURED")
    val posted =
      billingService.postCharge(
        PostChargeDto(
          patientId = admission.patientId,
          hospitalId = admission.hospitalId,
          admissionId = admissionId,
          chargeCode = roomCode,
          chargeName = "IPD room charge (${bed?.type ?: "standard"})",
          category = "room",
          quantity = hours,
          unitPriceInr = rate,
          reason = "IPD room charge: $hours hour(s) at $rate",
        ),
        principal.userId,
        admission.hospitalId,
      )
    admissionBillingLinkRepository.save(
      AdmissionBillingLink(
        hospitalId = admission.hospitalId,
        admissionId = admissionId,
        patientId = admission.patientId,
        chargeId = posted.id,
        packageVersionId = activePackage?.packageVersionId,
        category = "room",
        description = "IPD room charge (${bed?.type ?: "standard"})",
        amount = rate.multiply(BigDecimal.valueOf(hours.toLong())),
        includedInPackage = false,
        deviation = activePackage != null,
      ).also { it.createdBy = principal.userId },
    )
    return posted
  }

  private fun packageRoomAllowed(
    link: AdmissionPackageLink,
    category: String?,
  ): Boolean {
    val allowed =
      link.allowedRoomCategories
        ?.split(",")
        ?.map { it.trim().lowercase() }
        ?.filter { it.isNotEmpty() }
        .orEmpty()
    if (allowed.isEmpty()) return true
    return category?.trim()?.lowercase() in allowed
  }

  @Transactional
  fun interimBill(
    admissionId: UUID,
    principal: SquamedPrincipal,
  ): com.squamed.core.billing.api.InvoiceDetailView {
    val admission = findAdmission(admissionId)
    postRoomRent(admission, principal)
    val payerClass =
      when (admission.payerType.lowercase()) {
        "cash" -> "general"
        "tpa", "insurance" -> "tpa"
        "corporate", "credit" -> "corporate"
        "cghs" -> "cghs"
        "esic" -> "esic"
        "pmjay" -> "pmjay"
        "state_scheme" -> "state_scheme"
        else -> "general"
      }
    val links = admissionBillingLinkRepository.findByAdmissionIdOrderByCreatedAtDesc(admissionId)
    val chargeIds = InterimBillScope.chargeIds(admissionId, links)
    if (chargeIds.isEmpty()) throw IllegalArgumentException("NO_CHARGES_TO_INVOICE")
    val issued =
      billingService.issueInvoice(
        patientId = admission.patientId,
        visitId = null,
        invoiceType = "IP",
        discountInr = null,
        payerClass = payerClass,
        discountReason = null,
        principal = principal,
        hospitalId = admission.hospitalId,
        chargeIds = chargeIds,
      )
    val invoiceId = issued.invoice.id
    if (invoiceId != null) {
      links.filter { it.invoiceId == null && it.chargeId in chargeIds }.forEach {
        it.invoiceId = invoiceId
        it.updatedBy = principal.userId
        admissionBillingLinkRepository.save(it)
      }
    }
    return issued
  }

  /**
   * India bills room rent per day by room class. The charge is posted once per admission (the source
   * event id is deterministic), so repeated interim-bill views do not duplicate it.
   */
  private fun postRoomRent(
    admission: Admission,
    principal: SquamedPrincipal,
  ) {
    val admissionId = admission.id ?: return
    val admittedAt = admission.admittedAt ?: return
    val roomId = admission.roomId ?: admission.bedId?.let { bedRepository.findById(it).orElse(null)?.roomId } ?: return
    val room = roomRepository.findById(roomId).orElse(null) ?: return
    val tariff = room.tariffPerDay
    if (tariff.signum() <= 0) return
    val elapsed = java.time.Duration.between(admittedAt, Instant.now())
    val hours = elapsed.toHours()
    val days = ((hours + 23) / 24).coerceAtLeast(1).toInt()
    val roomCategory = (admission.roomCategory ?: room.type).trim().lowercase()
    val activePackage = admissionPackageRepository.findFirstByAdmissionIdAndStatusOrderBySelectedAtDesc(admissionId, "ACTIVE")
    if (activePackage != null) {
      if (!packageRoomAllowed(activePackage, roomCategory)) throw IllegalArgumentException("PACKAGE_ROOM_CATEGORY_VIOLATION")
      val includedDays = activePackage.packageDays.coerceAtLeast(0)
      val billableDays = (days - includedDays).coerceAtLeast(0)
      if (billableDays == 0) {
        val existingLink =
          admissionBillingLinkRepository
            .findByAdmissionIdOrderByCreatedAtDesc(admissionId)
            .any { it.category == "room" && it.includedInPackage }
        if (!existingLink) {
          admissionBillingLinkRepository.save(
            AdmissionBillingLink(
              hospitalId = admission.hospitalId,
              admissionId = admissionId,
              patientId = admission.patientId,
              packageVersionId = activePackage.packageVersionId,
              category = "room",
              description = "Room rent included in package (${room.type})",
              amount = tariff.multiply(BigDecimal.valueOf(days.toLong())),
              includedInPackage = true,
              deviation = false,
            ).also { it.createdBy = principal.userId },
          )
        }
        return
      }
      val sourceId = UUID.nameUUIDFromBytes("room-rent-deviation:$admissionId".toByteArray())
      if (chargeRepository.findBySourceEventId(sourceId) != null) return
      val posted =
        billingService.postCharge(
          PostChargeDto(
            patientId = admission.patientId,
            hospitalId = admission.hospitalId,
            admissionId = admissionId,
            chargeCode = "ROOM-${room.code ?: room.id}",
            chargeName = "Room rent deviation (${room.type})",
            category = "room",
            quantity = billableDays,
            unitPriceInr = tariff,
            reason = "Room rent beyond package days: $billableDays day(s)",
            sourceEventId = sourceId,
          ),
          principal.userId,
          admission.hospitalId,
        )
      admissionBillingLinkRepository.save(
        AdmissionBillingLink(
          hospitalId = admission.hospitalId,
          admissionId = admissionId,
          patientId = admission.patientId,
          chargeId = posted.id,
          packageVersionId = activePackage.packageVersionId,
          category = "room",
          description = "Room rent deviation (${room.type})",
          amount = tariff.multiply(BigDecimal.valueOf(billableDays.toLong())),
          includedInPackage = false,
          deviation = true,
        ).also { it.createdBy = principal.userId },
      )
      return
    }
    val sourceId = UUID.nameUUIDFromBytes("room-rent:$admissionId".toByteArray())
    if (chargeRepository.findBySourceEventId(sourceId) != null) return
    val posted =
      billingService.postCharge(
        PostChargeDto(
          patientId = admission.patientId,
          hospitalId = admission.hospitalId,
          admissionId = admissionId,
          chargeCode = "ROOM-${room.code ?: room.id}",
          chargeName = "Room rent (${room.type})",
          category = "room",
          quantity = days,
          unitPriceInr = tariff,
          reason = "Room rent for $days day(s)",
          sourceEventId = sourceId,
        ),
        principal.userId,
        admission.hospitalId ?: throw IllegalArgumentException("ADMISSION_HOSPITAL_REQUIRED"),
      )
    admissionBillingLinkRepository.save(
      AdmissionBillingLink(
        hospitalId = admission.hospitalId,
        admissionId = admissionId,
        patientId = admission.patientId,
        chargeId = posted.id,
        category = "room",
        description = "Room rent (${room.type})",
        amount = tariff.multiply(BigDecimal.valueOf(days.toLong())),
        includedInPackage = false,
        deviation = false,
      ).also { it.createdBy = principal.userId },
    )
  }

  @Transactional
  fun createDietOrder(
    admissionId: UUID,
    dto: DietOrderRequestDto,
    principal: SquamedPrincipal,
  ): DietOrderView {
    val admission = findAdmission(admissionId)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    if (dto.dietType.isBlank()) throw IllegalArgumentException("DIET_TYPE_REQUIRED")
    // 04.08: allergy-aware diet orders.
    val haystack = (dto.dietType + " " + (dto.restrictions ?: "")).lowercase()
    val conflict =
      allergyRepository.findByPatientIdAndIsActiveTrue(admission.patientId).any { allergy ->
        val allergen = allergy.allergen.trim().lowercase()
        allergen.isNotEmpty() && allergen != "nka" && allergen.length >= 4 && haystack.contains(allergen)
      }
    if (conflict) throw IllegalArgumentException("DIET_ALLERGEN_CONFLICT")
    dietOrderRepository.findByAdmissionIdAndIsActiveTrue(admissionId).forEach {
      it.isActive = false
      dietOrderRepository.save(it)
    }
    val saved =
      dietOrderRepository.save(
        com.squamed.core.ipd.domain
          .DietOrder(
            hospitalId = admission.hospitalId,
            admissionId = admissionId,
            patientId = admission.patientId,
            dietType = dto.dietType.trim(),
            restrictions = dto.restrictions,
            notes = dto.notes,
            orderedBy = principal.userId,
          ).also { it.createdBy = principal.userId },
      )
    return DietOrderView.from(saved)
  }

  @Transactional(readOnly = true)
  fun dietManifest(hospitalId: UUID): List<DietManifestRowView> =
    dietOrderRepository.findActiveForHospital(hospitalId).map { order ->
      val patient = patientRecordRepository.findById(order.patientId).orElse(null)
      DietManifestRowView(
        admissionId = order.admissionId,
        patientId = order.patientId,
        patientName = listOfNotNull(patient?.firstName, patient?.lastName).joinToString(" ").ifBlank { "Unknown" },
        dietType = order.dietType,
        restrictions = order.restrictions,
        notes = order.notes,
        dietOrderId = order.id,
      )
    }

  @Transactional
  fun requestAdmission(
    dto: AdmissionRequestCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AdmissionRequestView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("ADMISSION_PATIENT_REQUIRED")
    val hid = hospitalId ?: throw IllegalArgumentException("ADMISSION_HOSPITAL_REQUIRED")
    val priority = (dto.priority ?: "routine").lowercase()
    if (priority !in REQUEST_PRIORITIES) throw IllegalArgumentException("ADMISSION_REQUEST_INVALID_PRIORITY")
    // One open request per patient: a second click must not queue a duplicate for reception.
    val open = admissionRequestRepository.findByPatientIdOrderByCreatedAtDesc(patientId).firstOrNull { it.status == "requested" }
    if (open != null) return requestView(open)
    val saved =
      admissionRequestRepository.save(
        AdmissionRequest(
          hospitalId = hid,
          patientId = patientId,
          encounterId = dto.encounterId,
          reason = dto.reason,
          priority = priority,
          requestedBy = actorId,
        ),
      )
    return requestView(saved)
  }

  @Transactional(readOnly = true)
  fun listAdmissionRequests(
    hospitalId: UUID?,
    status: String?,
  ): List<AdmissionRequestView> = admissionRequestRepository.list(hospitalId, status).map { requestView(it) }

  @Transactional
  fun completeAdmissionRequest(
    id: UUID,
    dto: AdmissionRequestCompleteDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AdmissionView {
    val request = admissionRequestRepository.findById(id).orElseThrow { IllegalArgumentException("ADMISSION_REQUEST_NOT_FOUND") }
    if (hospitalId != null && request.hospitalId != hospitalId) throw IllegalArgumentException("ADMISSION_REQUEST_NOT_FOUND")
    if (request.status != "requested") throw IllegalArgumentException("ADMISSION_REQUEST_NOT_OPEN")
    val admission =
      admit(
        AdmissionCreateDto(
          hospitalId = request.hospitalId,
          patientId = request.patientId,
          admissionType = dto.admissionType ?: "elective",
          bedId = dto.bedId,
          wardId = dto.wardId,
          roomId = dto.roomId,
          attendingDoctorId = dto.attendingDoctorId,
          admissionDiagnosis = dto.admissionDiagnosis ?: request.reason,
          source = "opd",
          isolationType = dto.isolationType,
          payerType = dto.payerType,
          payerName = dto.payerName,
          policyId = dto.policyId,
          policyNumber = dto.policyNumber,
          memberId = dto.memberId,
          preauthId = dto.preauthId,
          preauthNumber = dto.preauthNumber,
          packageId = dto.packageId,
          packageVersionId = dto.packageVersionId,
          packageCode = dto.packageCode,
          packageDays = dto.packageDays,
          roomCategory = dto.roomCategory,
          allowedRoomCategories = dto.allowedRoomCategories,
          estimatedCost = dto.estimatedCost,
          advanceDeposit = dto.advanceDeposit,
          advanceDepositMethod = dto.advanceDepositMethod,
          advanceDepositReference = dto.advanceDepositReference,
          creditLimit = dto.creditLimit,
          admittingConsultantId = dto.admittingConsultantId,
          treatingConsultantId = dto.treatingConsultantId,
          admissionConsentSigned = dto.admissionConsentSigned,
          admissionConsentByName = dto.admissionConsentByName,
          admissionConsentRelationship = dto.admissionConsentRelationship,
          admissionConsentWitness = dto.admissionConsentWitness,
          admissionConsentLanguage = dto.admissionConsentLanguage,
        ),
        actorId,
      )
    request.status = "admitted"
    request.admissionId = admission.id
    request.decidedBy = actorId
    request.decidedAt = Instant.now()
    request.note = dto.note
    admissionRequestRepository.save(request)
    return admission
  }

  @Transactional
  fun cancelAdmissionRequest(
    id: UUID,
    actorId: UUID,
    hospitalId: UUID?,
    note: String?,
  ): AdmissionRequestView {
    val request = admissionRequestRepository.findById(id).orElseThrow { IllegalArgumentException("ADMISSION_REQUEST_NOT_FOUND") }
    if (hospitalId != null && request.hospitalId != hospitalId) throw IllegalArgumentException("ADMISSION_REQUEST_NOT_FOUND")
    if (request.status != "requested") throw IllegalArgumentException("ADMISSION_REQUEST_NOT_OPEN")
    request.status = "cancelled"
    request.decidedBy = actorId
    request.decidedAt = Instant.now()
    request.note = note
    return requestView(admissionRequestRepository.save(request))
  }

  private fun patientName(patientId: UUID): String? =
    patientRecordRepository
      .findById(patientId)
      .orElse(null)
      ?.let { listOfNotNull(it.firstName, it.lastName).joinToString(" ").trim().ifBlank { null } }

  private fun admissionView(admission: Admission): AdmissionView = AdmissionView.from(admission, admission.patientId?.let { patientName(it) })

  private fun requestView(request: AdmissionRequest): AdmissionRequestView = AdmissionRequestView.from(request, patientName(request.patientId))

  private fun findAdmission(id: UUID): Admission = admissionRepository.findById(id).orElseThrow { IllegalArgumentException("ADMISSION_NOT_FOUND") }

  private fun hasBlockingUnpaidInvoice(admission: Admission): Boolean {
    if (admission.payerType == "cash") {
      return invoiceRepository.findByPatientId(null, admission.patientId).any { it.status == "unpaid" || it.status == "partial" }
    }
    val admissionId = admission.id ?: return true
    val reconciliation = finalBillReconciliationRepository.findByAdmissionId(admissionId)
    if (reconciliation == null) return true
    return reconciliation.balanceDue.signum() > 0
  }

  private fun normalizePayerType(raw: String): String {
    val value = raw.trim().lowercase().replace("-", "_")
    val canonical =
      when (value) {
        "pm_jay" -> "pmjay"
        "state" -> "state_scheme"
        "insurance_tpa" -> "tpa"
        "self_pay", "self" -> "cash"
        else -> value
      }
    if (canonical !in setOf("cash", "tpa", "insurance", "corporate", "cghs", "esic", "pmjay", "state_scheme", "credit")) {
      throw IllegalArgumentException("ADMISSION_PAYER_TYPE_INVALID")
    }
    return canonical
  }

  companion object {
    val ADMISSION_TYPES = setOf("emergency", "elective", "day_care", "transfer", "observation")
    val ADMISSION_SOURCES = setOf("reception", "er", "opd", "transfer")
    val ISOLATION_TYPES = setOf("NONE", "CONTACT", "DROPLET", "AIRBORNE")
    val REQUEST_PRIORITIES = setOf("routine", "urgent", "emergency")
    val DISCHARGE_TYPES =
      setOf("routine", "home", "against_advice", "dama", "lama", "absconded", "deceased", "death", "brought_dead", "transfer", "referred")
    val RISK_CONSENT_DISCHARGE_TYPES = setOf("against_advice", "dama", "lama", "absconded")
    val DEATH_DISCHARGE_TYPES = setOf("deceased", "death", "brought_dead")
  }
}
