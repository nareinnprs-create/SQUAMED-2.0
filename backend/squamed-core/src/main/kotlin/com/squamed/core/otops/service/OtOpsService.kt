package com.squamed.core.otops.service

import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.otops.api.AnesthesiaCreateDto
import com.squamed.core.otops.api.AnesthesiaStatusDto
import com.squamed.core.otops.api.AnesthesiaView
import com.squamed.core.otops.api.CssdCreateDto
import com.squamed.core.otops.api.CssdStatusDto
import com.squamed.core.otops.api.CssdView
import com.squamed.core.otops.api.ImplantCreateDto
import com.squamed.core.otops.api.ImplantView
import com.squamed.core.otops.api.OtOpsSummaryView
import com.squamed.core.otops.api.PreopChecklistCompleteDto
import com.squamed.core.otops.api.PreopChecklistCreateDto
import com.squamed.core.otops.api.PreopChecklistView
import com.squamed.core.otops.api.RecoveryCreateDto
import com.squamed.core.otops.api.RecoveryStatusDto
import com.squamed.core.otops.api.RecoveryView
import com.squamed.core.otops.domain.OrImplantUse
import com.squamed.core.otops.domain.OtAnesthesiaRecord
import com.squamed.core.otops.domain.OtCssdCycle
import com.squamed.core.otops.domain.OtPreopChecklist
import com.squamed.core.otops.domain.OtRecoveryRecord
import com.squamed.core.otops.repository.OrImplantUseRepository
import com.squamed.core.otops.repository.OtAnesthesiaRecordRepository
import com.squamed.core.otops.repository.OtCssdCycleRepository
import com.squamed.core.otops.repository.OtPreopChecklistRepository
import com.squamed.core.otops.repository.OtRecoveryRecordRepository
import com.squamed.core.pharmacy.service.BillingLinkService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

@Service
class OtOpsService(
  private val preopChecklistRepository: OtPreopChecklistRepository,
  private val anesthesiaRepository: OtAnesthesiaRecordRepository,
  private val implantRepository: OrImplantUseRepository,
  private val recoveryRepository: OtRecoveryRecordRepository,
  private val cssdRepository: OtCssdCycleRepository,
  private val billingLinkService: BillingLinkService,
  private val eventPublisher: DomainEventPublisher,
) {
  @Transactional(readOnly = true)
  fun listChecklists(
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<PreopChecklistView> {
    val normalized = normalize(status)
    if (normalized != null && normalized !in CHECKLIST_STATUSES) throw IllegalArgumentException("OTOPS_CHECKLIST_STATUS_INVALID")
    return preopChecklistRepository.search(hospitalId, patientId, normalized).map { PreopChecklistView.from(it) }
  }

  @Transactional
  fun createChecklist(
    dto: PreopChecklistCreateDto,
    actorId: UUID,
  ): PreopChecklistView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("OTOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("OTOPS_PATIENT_REQUIRED")
    val items = dto.checklistItems ?: JsonNodeFactory.instance.arrayNode()
    if (!items.isArray) throw IllegalArgumentException("OTOPS_CHECKLIST_ITEMS_INVALID")
    val row =
      preopChecklistRepository.save(
        OtPreopChecklist(
          hospitalId = hospitalId,
          patientId = patientId,
          surgeryId = dto.surgeryId,
          checklistItems = items,
          status = "PENDING",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return PreopChecklistView.from(row)
  }

  @Transactional
  fun completeChecklist(
    id: UUID,
    dto: PreopChecklistCompleteDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): PreopChecklistView {
    val row = preopChecklistRepository.findById(id).orElseThrow { IllegalArgumentException("OTOPS_CHECKLIST_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.status != "COMPLETED") {
      row.status = "COMPLETED"
      row.completedBy = actorId
      row.completedAt = Instant.now()
      dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
      row.updatedBy = actorId
      preopChecklistRepository.save(row)
      eventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "otops.preop_completed",
          occurredAt = Instant.now(),
          source = "ot-ops-service",
          entityType = "preop_checklist",
          entityId = row.id,
          hospitalId = row.hospitalId,
          payload =
            mapOf(
              "patientId" to row.patientId.toString(),
              "surgeryId" to row.surgeryId?.toString(),
              "checklistId" to row.id?.toString(),
              "location" to "OT",
            ),
        ),
      )
    }
    return PreopChecklistView.from(row)
  }

  @Transactional(readOnly = true)
  fun listAnesthesia(
    patientId: UUID?,
    surgeryId: UUID?,
    hospitalId: UUID?,
  ): List<AnesthesiaView> = anesthesiaRepository.search(hospitalId, patientId, surgeryId).map { AnesthesiaView.from(it) }

  @Transactional
  fun createAnesthesia(
    dto: AnesthesiaCreateDto,
    actorId: UUID,
  ): AnesthesiaView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("OTOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("OTOPS_PATIENT_REQUIRED")
    val type = normalize(dto.anesthesiaType) ?: throw IllegalArgumentException("OTOPS_ANESTHESIA_TYPE_REQUIRED")
    if (type !in ANESTHESIA_TYPES) throw IllegalArgumentException("OTOPS_ANESTHESIA_TYPE_INVALID")
    dto.preopHr?.let { if (it !in 0..300) throw IllegalArgumentException("OTOPS_PREOP_HR_INVALID") }
    dto.preopBpSys?.let { if (it !in 0..300) throw IllegalArgumentException("OTOPS_PREOP_BP_SYS_INVALID") }
    dto.preopBpDia?.let { if (it !in 0..200) throw IllegalArgumentException("OTOPS_PREOP_BP_DIA_INVALID") }
    dto.estimatedBloodLossMl?.let { if (it < 0) throw IllegalArgumentException("OTOPS_BLOOD_LOSS_INVALID") }
    dto.fluidsMl?.let { if (it < 0) throw IllegalArgumentException("OTOPS_FLUIDS_INVALID") }
    dto.urineOutputMl?.let { if (it < 0) throw IllegalArgumentException("OTOPS_URINE_OUTPUT_INVALID") }
    val agents = dto.inductionAgents ?: JsonNodeFactory.instance.arrayNode()
    if (!agents.isArray) throw IllegalArgumentException("OTOPS_INDUCTION_AGENTS_INVALID")
    val events = dto.intraopEvents ?: JsonNodeFactory.instance.arrayNode()
    if (!events.isArray) throw IllegalArgumentException("OTOPS_INTRAOP_EVENTS_INVALID")
    val row =
      anesthesiaRepository.save(
        OtAnesthesiaRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          surgeryId = dto.surgeryId,
          anesthesiaType = type,
          asaGrade = dto.asaGrade?.trim()?.ifEmpty { null },
          preopHr = dto.preopHr,
          preopBpSys = dto.preopBpSys,
          preopBpDia = dto.preopBpDia,
          inductionAgents = agents,
          airway = dto.airway?.trim()?.ifEmpty { null },
          intraopEvents = events,
          estimatedBloodLossMl = dto.estimatedBloodLossMl,
          fluidsMl = dto.fluidsMl,
          urineOutputMl = dto.urineOutputMl,
          status = "IN_PROGRESS",
          startedAt = dto.startedAt ?: Instant.now(),
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return AnesthesiaView.from(row)
  }

  @Transactional
  fun updateAnesthesiaStatus(
    id: UUID,
    dto: AnesthesiaStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AnesthesiaView {
    val row = anesthesiaRepository.findById(id).orElseThrow { IllegalArgumentException("OTOPS_ANESTHESIA_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = normalize(dto.status) ?: throw IllegalArgumentException("OTOPS_ANESTHESIA_STATUS_REQUIRED")
    if (status !in ANESTHESIA_STATUSES) throw IllegalArgumentException("OTOPS_ANESTHESIA_STATUS_INVALID")
    val previous = row.status
    row.status = status
    if (status == "COMPLETED") {
      row.completedAt = dto.completedAt ?: row.completedAt ?: Instant.now()
    } else {
      row.completedAt = dto.completedAt
    }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    anesthesiaRepository.save(row)
    if (status == "COMPLETED" && previous != "COMPLETED") {
      eventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "otops.anesthesia_completed",
          occurredAt = Instant.now(),
          source = "ot-ops-service",
          entityType = "anesthesia_record",
          entityId = row.id,
          hospitalId = row.hospitalId,
          payload =
            mapOf(
              "patientId" to row.patientId.toString(),
              "surgeryId" to row.surgeryId?.toString(),
              "anesthesiaRecordId" to row.id?.toString(),
              "anesthesiaType" to row.anesthesiaType,
              "location" to "OT",
            ),
        ),
      )
    }
    return AnesthesiaView.from(row)
  }

  @Transactional(readOnly = true)
  fun listImplants(
    patientId: UUID?,
    surgeryId: UUID?,
    hospitalId: UUID?,
  ): List<ImplantView> = implantRepository.search(hospitalId, patientId, surgeryId).map { ImplantView.from(it) }

  @Transactional
  fun createImplant(
    dto: ImplantCreateDto,
    actorId: UUID,
  ): ImplantView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("OTOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("OTOPS_PATIENT_REQUIRED")
    val itemName = dto.itemName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("OTOPS_IMPLANT_NAME_REQUIRED")
    val unitPrice = dto.unitPriceInr ?: throw IllegalArgumentException("OTOPS_IMPLANT_PRICE_REQUIRED")
    if (unitPrice < BigDecimal.ZERO) throw IllegalArgumentException("OTOPS_IMPLANT_PRICE_INVALID")
    val gstRate = dto.gstRate ?: BigDecimal.ZERO
    if (gstRate < BigDecimal.ZERO) throw IllegalArgumentException("OTOPS_IMPLANT_GST_INVALID")
    val quantity = dto.quantity ?: 1
    if (quantity < 1) throw IllegalArgumentException("OTOPS_IMPLANT_QUANTITY_INVALID")
    val row =
      implantRepository.save(
        OrImplantUse(
          hospitalId = hospitalId,
          surgeryId = dto.surgeryId,
          patientId = patientId,
          encounterId = dto.encounterId,
          itemCode = dto.itemCode?.trim()?.ifEmpty { null },
          itemName = itemName,
          batchNumber = dto.batchNumber?.trim()?.ifEmpty { null },
          serialNumber = dto.serialNumber?.trim()?.ifEmpty { null },
          quantity = quantity,
          unitPriceInr = unitPrice.setScale(2, RoundingMode.HALF_UP),
          gstRate = gstRate.setScale(2, RoundingMode.HALF_UP),
          usedAt = dto.usedAt ?: Instant.now(),
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ImplantView.from(row)
  }

  @Transactional
  fun billImplant(
    id: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): ImplantView {
    val row = implantRepository.findById(id).orElseThrow { IllegalArgumentException("OTOPS_IMPLANT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.billed) throw IllegalStateException("OTOPS_IMPLANT_ALREADY_BILLED")
    val implantId = row.id ?: throw IllegalStateException("OTOPS_IMPLANT_ID_MISSING")
    val taxCategory =
      when {
        row.gstRate.compareTo(BigDecimal("12")) == 0 -> "GOODS_GST_12"
        row.gstRate.compareTo(BigDecimal("5")) == 0 -> "GOODS_GST_5"
        else -> "EXEMPT_SERVICE"
      }
    val result =
      billingLinkService.postCharge(
        hospitalId = row.hospitalId,
        patientId = row.patientId,
        encounterId = row.encounterId,
        chargeCode = row.itemCode,
        chargeName = row.itemName,
        category = "IMPLANT",
        quantity = row.quantity,
        unitPrice = row.unitPriceInr,
        taxCategory = taxCategory,
        hsnCode = "9018",
        referenceType = "or_implant_use",
        referenceId = implantId,
        actorId = actorId,
        sourceEventId = implantId,
      )
    row.billed = true
    row.chargeId = result.chargeId
    row.updatedBy = actorId
    implantRepository.save(row)
    return ImplantView.from(row)
  }

  @Transactional(readOnly = true)
  fun listRecovery(
    status: String?,
    hospitalId: UUID?,
  ): List<RecoveryView> {
    val normalized = normalize(status)
    if (normalized != null && normalized !in RECOVERY_STATUSES) throw IllegalArgumentException("OTOPS_RECOVERY_STATUS_INVALID")
    return recoveryRepository.search(hospitalId, normalized).map { RecoveryView.from(it) }
  }

  @Transactional
  fun createRecovery(
    dto: RecoveryCreateDto,
    actorId: UUID,
  ): RecoveryView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("OTOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("OTOPS_PATIENT_REQUIRED")
    dto.aldreteScore?.let { if (it !in 0..10) throw IllegalArgumentException("OTOPS_ALDRETE_INVALID") }
    dto.bpSystolic?.let { if (it !in 0..300) throw IllegalArgumentException("OTOPS_BP_SYSTOLIC_INVALID") }
    dto.bpDiastolic?.let { if (it !in 0..200) throw IllegalArgumentException("OTOPS_BP_DIASTOLIC_INVALID") }
    dto.heartRate?.let { if (it !in 0..300) throw IllegalArgumentException("OTOPS_HEART_RATE_INVALID") }
    dto.spo2?.let { if (it !in 0..100) throw IllegalArgumentException("OTOPS_SPO2_INVALID") }
    dto.painScore?.let { if (it !in 0..10) throw IllegalArgumentException("OTOPS_PAIN_SCORE_INVALID") }
    val row =
      recoveryRepository.save(
        OtRecoveryRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          surgeryId = dto.surgeryId,
          aldreteScore = dto.aldreteScore,
          bpSystolic = dto.bpSystolic,
          bpDiastolic = dto.bpDiastolic,
          heartRate = dto.heartRate,
          spo2 = dto.spo2,
          painScore = dto.painScore,
          status = "IN_RECOVERY",
          admittedAt = dto.admittedAt ?: Instant.now(),
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return RecoveryView.from(row)
  }

  @Transactional
  fun updateRecoveryStatus(
    id: UUID,
    dto: RecoveryStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): RecoveryView {
    val row = recoveryRepository.findById(id).orElseThrow { IllegalArgumentException("OTOPS_RECOVERY_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = normalize(dto.status) ?: throw IllegalArgumentException("OTOPS_RECOVERY_STATUS_REQUIRED")
    if (status !in RECOVERY_STATUSES) throw IllegalArgumentException("OTOPS_RECOVERY_STATUS_INVALID")
    row.status = status
    if (status == "DISCHARGED" || status == "TRANSFERRED") {
      row.dischargedAt = dto.dischargedAt ?: row.dischargedAt ?: Instant.now()
    } else {
      row.dischargedAt = dto.dischargedAt
    }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    recoveryRepository.save(row)
    return RecoveryView.from(row)
  }

  @Transactional(readOnly = true)
  fun listCssd(
    status: String?,
    hospitalId: UUID?,
  ): List<CssdView> {
    val normalized = normalize(status)
    if (normalized != null && normalized !in CSSD_STATUSES) throw IllegalArgumentException("OTOPS_CSSD_STATUS_INVALID")
    return cssdRepository.search(hospitalId, normalized).map { CssdView.from(it) }
  }

  @Transactional
  fun createCssd(
    dto: CssdCreateDto,
    actorId: UUID,
  ): CssdView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("OTOPS_HOSPITAL_REQUIRED")
    val cycleNumber = dto.cycleNumber?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("OTOPS_CSSD_CYCLE_NUMBER_REQUIRED")
    val loadType = dto.loadType?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("OTOPS_CSSD_LOAD_TYPE_REQUIRED")
    val items = dto.items ?: JsonNodeFactory.instance.arrayNode()
    if (!items.isArray) throw IllegalArgumentException("OTOPS_CSSD_ITEMS_INVALID")
    val bio = normalize(dto.biologicalIndicator) ?: "PENDING"
    if (bio !in BIO_INDICATORS) throw IllegalArgumentException("OTOPS_CSSD_BIO_INDICATOR_INVALID")
    val row =
      cssdRepository.save(
        OtCssdCycle(
          hospitalId = hospitalId,
          cycleNumber = cycleNumber,
          loadType = loadType,
          items = items,
          sterilizer = dto.sterilizer?.trim()?.ifEmpty { null },
          cycleStartedAt = dto.cycleStartedAt ?: Instant.now(),
          biologicalIndicator = bio,
          status = "IN_PROGRESS",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return CssdView.from(row)
  }

  @Transactional
  fun updateCssdStatus(
    id: UUID,
    dto: CssdStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): CssdView {
    val row = cssdRepository.findById(id).orElseThrow { IllegalArgumentException("OTOPS_CSSD_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = normalize(dto.status)
    if (status != null && status !in CSSD_STATUSES) throw IllegalArgumentException("OTOPS_CSSD_STATUS_INVALID")
    val bio = normalize(dto.biologicalIndicator)
    if (bio != null && bio !in BIO_INDICATORS) throw IllegalArgumentException("OTOPS_CSSD_BIO_INDICATOR_INVALID")
    if (status == null && bio == null && dto.releasedBy == null && dto.notes == null) {
      throw IllegalArgumentException("OTOPS_CSSD_STATUS_REQUIRED")
    }
    val effectiveStatus = status ?: row.status
    val effectiveBio = bio ?: row.biologicalIndicator
    if (effectiveStatus == "RELEASED" && effectiveBio != "PASS") {
      throw IllegalArgumentException("OTOPS_CSSD_RELEASE_REQUIRES_PASS")
    }
    val previousStatus = row.status
    row.biologicalIndicator = effectiveBio
    row.status = effectiveStatus
    if (effectiveStatus == "COMPLETED" || effectiveStatus == "RELEASED") {
      row.cycleCompletedAt = row.cycleCompletedAt ?: Instant.now()
    }
    if (effectiveStatus == "RELEASED") {
      row.releasedBy = dto.releasedBy ?: row.releasedBy ?: actorId
    } else if (dto.releasedBy != null) {
      row.releasedBy = dto.releasedBy
    }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    cssdRepository.save(row)
    if (effectiveStatus == "RELEASED" && previousStatus != "RELEASED") {
      eventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "otops.cssd_released",
          occurredAt = Instant.now(),
          source = "ot-ops-service",
          entityType = "cssd_cycle",
          entityId = row.id,
          hospitalId = row.hospitalId,
          payload =
            mapOf(
              "cycleId" to row.id?.toString(),
              "cycleNumber" to row.cycleNumber,
              "loadType" to row.loadType,
              "sterilizer" to row.sterilizer,
              "biologicalIndicator" to row.biologicalIndicator,
              "releasedBy" to row.releasedBy?.toString(),
              "location" to "OT",
            ),
        ),
      )
    }
    return CssdView.from(row)
  }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): OtOpsSummaryView =
    OtOpsSummaryView(
      pendingPreopChecklists = preopChecklistRepository.countByStatus(hospitalId, "PENDING"),
      anesthesiaInProgress = anesthesiaRepository.countByStatus(hospitalId, "IN_PROGRESS"),
      unbilledImplants = implantRepository.countUnbilled(hospitalId),
      inRecovery = recoveryRepository.countByStatus(hospitalId, "IN_RECOVERY"),
      cssdInProgress = cssdRepository.countByStatus(hospitalId, "IN_PROGRESS"),
      cssdQuarantined = cssdRepository.countByStatus(hospitalId, "QUARANTINED"),
    )

  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  companion object {
    val CHECKLIST_STATUSES = setOf("PENDING", "COMPLETED")
    val ANESTHESIA_TYPES = setOf("GENERAL", "SPINAL", "EPIDURAL", "LOCAL", "SEDATION")
    val ANESTHESIA_STATUSES = setOf("IN_PROGRESS", "COMPLETED")
    val RECOVERY_STATUSES = setOf("IN_RECOVERY", "DISCHARGED", "TRANSFERRED")
    val CSSD_STATUSES = setOf("IN_PROGRESS", "COMPLETED", "QUARANTINED", "RELEASED")
    val BIO_INDICATORS = setOf("PASS", "FAIL", "PENDING")
  }
}
