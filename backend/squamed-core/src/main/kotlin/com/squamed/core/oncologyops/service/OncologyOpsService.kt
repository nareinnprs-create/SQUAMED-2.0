package com.squamed.core.oncologyops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.oncologyops.api.CancerRegistryCreateDto
import com.squamed.core.oncologyops.api.CancerRegistryView
import com.squamed.core.oncologyops.api.ChemoCycleCreateDto
import com.squamed.core.oncologyops.api.ChemoCycleStatusDto
import com.squamed.core.oncologyops.api.ChemoCycleView
import com.squamed.core.oncologyops.api.ExtravasationCreateDto
import com.squamed.core.oncologyops.api.ExtravasationView
import com.squamed.core.oncologyops.api.OncologyOpsSummaryView
import com.squamed.core.oncologyops.api.PalliativeVisitCreateDto
import com.squamed.core.oncologyops.api.PalliativeVisitView
import com.squamed.core.oncologyops.api.ProtocolView
import com.squamed.core.oncologyops.api.TumorBoardCreateDto
import com.squamed.core.oncologyops.api.TumorBoardStatusDto
import com.squamed.core.oncologyops.api.TumorBoardView
import com.squamed.core.oncologyops.domain.CancerRegistry
import com.squamed.core.oncologyops.domain.ChemoCycle
import com.squamed.core.oncologyops.domain.ExtravasationEvent
import com.squamed.core.oncologyops.domain.PalliativeVisit
import com.squamed.core.oncologyops.domain.TumorBoard
import com.squamed.core.oncologyops.repository.CancerRegistryRepository
import com.squamed.core.oncologyops.repository.ChemoCycleRepository
import com.squamed.core.oncologyops.repository.ChemoProtocolRepository
import com.squamed.core.oncologyops.repository.ExtravasationEventRepository
import com.squamed.core.oncologyops.repository.PalliativeVisitRepository
import com.squamed.core.oncologyops.repository.TumorBoardRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class OncologyOpsService(
  private val protocolRepository: ChemoProtocolRepository,
  private val cycleRepository: ChemoCycleRepository,
  private val extravasationRepository: ExtravasationEventRepository,
  private val tumorBoardRepository: TumorBoardRepository,
  private val registryRepository: CancerRegistryRepository,
  private val palliativeRepository: PalliativeVisitRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  @Transactional(readOnly = true)
  fun listProtocols(activeOnly: Boolean): List<ProtocolView> =
    (if (activeOnly) protocolRepository.findActiveOrdered() else protocolRepository.findAllOrdered()).map { ProtocolView.from(it) }

  @Transactional(readOnly = true)
  fun getProtocol(code: String): ProtocolView {
    val normalized = code.trim().uppercase()
    val row = protocolRepository.findById(normalized).orElseThrow { IllegalArgumentException("ONCOLOGYOPS_PROTOCOL_NOT_FOUND") }
    return ProtocolView.from(row)
  }

  @Transactional
  fun createCycle(
    dto: ChemoCycleCreateDto,
    actorId: UUID,
  ): ChemoCycleView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGYOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGYOPS_PATIENT_REQUIRED")
    val protocolCode =
      dto.protocolCode
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("ONCOLOGYOPS_PROTOCOL_REQUIRED")
    protocolRepository.findById(protocolCode).orElseThrow { IllegalArgumentException("ONCOLOGYOPS_PROTOCOL_NOT_FOUND") }
    val cycleNumber = dto.cycleNumber ?: 1
    if (cycleNumber < 1) throw IllegalArgumentException("ONCOLOGYOPS_CYCLE_NUMBER_INVALID")
    dto.bsa?.let { if (it !in 0.1..5.0) throw IllegalArgumentException("ONCOLOGYOPS_BSA_INVALID") }
    val row =
      cycleRepository.save(
        ChemoCycle(
          hospitalId = hospitalId,
          patientId = patientId,
          protocolCode = protocolCode,
          cycleNumber = cycleNumber,
          plannedDate = dto.plannedDate,
          status = "PLANNED",
          bsa = dto.bsa,
          doseModificationReason = dto.doseModificationReason?.trim()?.ifEmpty { null },
          premedicationGiven = dto.premedicationGiven ?: false,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ChemoCycleView.from(row)
  }

  @Transactional(readOnly = true)
  fun listCycles(
    patientId: UUID?,
    status: String?,
    protocolCode: String?,
    hospitalId: UUID?,
  ): List<ChemoCycleView> {
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in CYCLE_STATUSES) throw IllegalArgumentException("ONCOLOGYOPS_CYCLE_STATUS_INVALID")
    val normalizedProtocol = protocolCode?.trim()?.uppercase()?.ifEmpty { null }
    return cycleRepository.search(hospitalId, patientId, normalizedStatus, normalizedProtocol).map { ChemoCycleView.from(it) }
  }

  @Transactional
  fun updateCycleStatus(
    id: UUID,
    dto: ChemoCycleStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ChemoCycleView {
    val row = cycleRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGYOPS_CYCLE_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("ONCOLOGYOPS_CYCLE_STATUS_REQUIRED")
    if (status !in CYCLE_STATUSES) throw IllegalArgumentException("ONCOLOGYOPS_CYCLE_STATUS_INVALID")
    row.status = status
    if (status == "ADMINISTERED") {
      row.administeredDate = dto.administeredDate ?: row.administeredDate ?: LocalDate.now()
    } else {
      dto.administeredDate?.let { row.administeredDate = it }
    }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    cycleRepository.save(row)
    if (status == "ADMINISTERED") {
      publish(
        hospitalId = row.hospitalId,
        eventType = "oncologyops.cycle_administered",
        entityType = "chemo_cycle",
        entityId = row.id,
        actorId = actorId,
        payload =
          mapOf(
            "patientId" to row.patientId.toString(),
            "protocolCode" to row.protocolCode,
            "cycleNumber" to row.cycleNumber,
            "administeredDate" to row.administeredDate?.toString(),
            "location" to "ONCOLOGY",
          ),
      )
    }
    return ChemoCycleView.from(row)
  }

  @Transactional
  fun createExtravasation(
    dto: ExtravasationCreateDto,
    actorId: UUID,
  ): ExtravasationView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGYOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGYOPS_PATIENT_REQUIRED")
    val drugName = dto.drugName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("ONCOLOGYOPS_DRUG_REQUIRED")
    val severity =
      (
        dto.severity
          ?.trim()
          ?.uppercase()
          ?.ifEmpty { null }
      ) ?: "MILD"
    if (severity !in EXTRAVASATION_SEVERITIES) throw IllegalArgumentException("ONCOLOGYOPS_EXTRAVASATION_SEVERITY_INVALID")
    dto.chemoCycleId?.let { cycleId ->
      val cycle = cycleRepository.findById(cycleId).orElseThrow { IllegalArgumentException("ONCOLOGYOPS_CYCLE_NOT_FOUND") }
      requireSameHospital(hospitalId, cycle.hospitalId)
      if (cycle.patientId != patientId) throw IllegalArgumentException("ONCOLOGYOPS_CYCLE_PATIENT_MISMATCH")
    }
    val row =
      extravasationRepository.save(
        ExtravasationEvent(
          hospitalId = hospitalId,
          patientId = patientId,
          chemoCycleId = dto.chemoCycleId,
          drugName = drugName,
          site = dto.site?.trim()?.ifEmpty { null },
          severity = severity,
          symptoms = dto.symptoms?.trim()?.ifEmpty { null },
          antidoteGiven = dto.antidoteGiven ?: false,
          actionTaken = dto.actionTaken?.trim()?.ifEmpty { null },
          reportedAt = Instant.now(),
          status = "OPEN",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    publish(
      hospitalId = hospitalId,
      eventType = "oncologyops.extravasation_reported",
      entityType = "extravasation_event",
      entityId = row.id,
      actorId = actorId,
      payload =
        mapOf(
          "patientId" to patientId.toString(),
          "drugName" to drugName,
          "severity" to severity,
          "chemoCycleId" to row.chemoCycleId?.toString(),
          "location" to "ONCOLOGY",
        ),
    )
    return ExtravasationView.from(row)
  }

  @Transactional(readOnly = true)
  fun listExtravasations(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<ExtravasationView> {
    val normalized = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalized != null && normalized !in EXTRAVASATION_STATUSES) throw IllegalArgumentException("ONCOLOGYOPS_EXTRAVASATION_STATUS_INVALID")
    return extravasationRepository.search(hospitalId, normalized, patientId).map { ExtravasationView.from(it) }
  }

  @Transactional
  fun closeExtravasation(
    id: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): ExtravasationView {
    val row = extravasationRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGYOPS_EXTRAVASATION_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.status != "CLOSED") {
      row.status = "CLOSED"
      row.updatedBy = actorId
      extravasationRepository.save(row)
    }
    return ExtravasationView.from(row)
  }

  @Transactional
  fun createTumorBoard(
    dto: TumorBoardCreateDto,
    actorId: UUID,
  ): TumorBoardView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGYOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGYOPS_PATIENT_REQUIRED")
    val row =
      tumorBoardRepository.save(
        TumorBoard(
          hospitalId = hospitalId,
          patientId = patientId,
          meetingDate = dto.meetingDate ?: LocalDate.now(),
          diagnosis = dto.diagnosis?.trim()?.ifEmpty { null },
          staging = dto.staging?.trim()?.ifEmpty { null },
          attendees = dto.attendees?.trim()?.ifEmpty { null },
          recommendation = dto.recommendation?.trim()?.ifEmpty { null },
          decision = dto.decision?.trim()?.ifEmpty { null },
          status = "SCHEDULED",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return TumorBoardView.from(row)
  }

  @Transactional(readOnly = true)
  fun listTumorBoards(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<TumorBoardView> {
    val normalized = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalized != null && normalized !in TUMOR_BOARD_STATUSES) throw IllegalArgumentException("ONCOLOGYOPS_TUMOR_BOARD_STATUS_INVALID")
    return tumorBoardRepository.search(hospitalId, normalized, patientId).map { TumorBoardView.from(it) }
  }

  @Transactional
  fun updateTumorBoardStatus(
    id: UUID,
    dto: TumorBoardStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): TumorBoardView {
    val row = tumorBoardRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGYOPS_TUMOR_BOARD_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("ONCOLOGYOPS_TUMOR_BOARD_STATUS_REQUIRED")
    if (status !in TUMOR_BOARD_STATUSES) throw IllegalArgumentException("ONCOLOGYOPS_TUMOR_BOARD_STATUS_INVALID")
    row.status = status
    dto.decision?.let { row.decision = it.trim().ifEmpty { null } }
    dto.recommendation?.let { row.recommendation = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    tumorBoardRepository.save(row)
    return TumorBoardView.from(row)
  }

  @Transactional
  fun createRegistry(
    dto: CancerRegistryCreateDto,
    actorId: UUID,
  ): CancerRegistryView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGYOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGYOPS_PATIENT_REQUIRED")
    val cancerSite = dto.cancerSite?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("ONCOLOGYOPS_CANCER_SITE_REQUIRED")
    val registryType =
      (
        dto.registryType
          ?.trim()
          ?.uppercase()
          ?.ifEmpty { null }
      ) ?: "HOSPITAL"
    if (registryType !in REGISTRY_TYPES) throw IllegalArgumentException("ONCOLOGYOPS_REGISTRY_TYPE_INVALID")
    val row =
      registryRepository.save(
        CancerRegistry(
          hospitalId = hospitalId,
          patientId = patientId,
          registryType = registryType,
          cancerSite = cancerSite,
          icdCode = dto.icdCode?.trim()?.ifEmpty { null },
          histology = dto.histology?.trim()?.ifEmpty { null },
          stage = dto.stage?.trim()?.ifEmpty { null },
          diagnosisDate = dto.diagnosisDate,
          treatmentStatus = dto.treatmentStatus?.trim()?.ifEmpty { null },
          followUpDate = dto.followUpDate,
          notified = false,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return CancerRegistryView.from(row)
  }

  @Transactional(readOnly = true)
  fun listRegistry(
    registryType: String?,
    patientId: UUID?,
    notified: Boolean?,
    hospitalId: UUID?,
  ): List<CancerRegistryView> {
    val normalized = registryType?.trim()?.uppercase()?.ifEmpty { null }
    if (normalized != null && normalized !in REGISTRY_TYPES) throw IllegalArgumentException("ONCOLOGYOPS_REGISTRY_TYPE_INVALID")
    return registryRepository.search(hospitalId, normalized, patientId, notified).map { CancerRegistryView.from(it) }
  }

  @Transactional
  fun notifyRegistry(
    id: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): CancerRegistryView {
    val row = registryRepository.findById(id).orElseThrow { IllegalArgumentException("ONCOLOGYOPS_REGISTRY_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (!row.notified) {
      row.notified = true
      row.updatedBy = actorId
      registryRepository.save(row)
      publish(
        hospitalId = row.hospitalId,
        eventType = "oncologyops.registry_notified",
        entityType = "cancer_registry",
        entityId = row.id,
        actorId = actorId,
        payload =
          mapOf(
            "patientId" to row.patientId.toString(),
            "registryType" to row.registryType,
            "cancerSite" to row.cancerSite,
            "location" to "ONCOLOGY",
          ),
      )
    }
    return CancerRegistryView.from(row)
  }

  @Transactional
  fun createPalliativeVisit(
    dto: PalliativeVisitCreateDto,
    actorId: UUID,
  ): PalliativeVisitView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("ONCOLOGYOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("ONCOLOGYOPS_PATIENT_REQUIRED")
    dto.painScore?.let { if (it !in 0..10) throw IllegalArgumentException("ONCOLOGYOPS_PAIN_SCORE_INVALID") }
    val row =
      palliativeRepository.save(
        PalliativeVisit(
          hospitalId = hospitalId,
          patientId = patientId,
          visitDate = dto.visitDate ?: LocalDate.now(),
          painScore = dto.painScore,
          symptoms = dto.symptoms?.trim()?.ifEmpty { null },
          performanceStatus = dto.performanceStatus?.trim()?.ifEmpty { null },
          plan = dto.plan?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return PalliativeVisitView.from(row)
  }

  @Transactional(readOnly = true)
  fun listPalliativeVisits(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<PalliativeVisitView> = palliativeRepository.search(hospitalId, patientId).map { PalliativeVisitView.from(it) }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): OncologyOpsSummaryView =
    OncologyOpsSummaryView(
      cyclesPlanned = cycleRepository.countByStatus(hospitalId, "PLANNED"),
      cyclesAdministered = cycleRepository.countByStatus(hospitalId, "ADMINISTERED"),
      openExtravasations = extravasationRepository.countOpen(hospitalId),
      tumourBoardsScheduled = tumorBoardRepository.countScheduled(hospitalId),
      registryCases = registryRepository.countAllForHospital(hospitalId),
      hbcrNotified = registryRepository.countNotifiedByType(hospitalId, "HBCR"),
      ncrpNotified = registryRepository.countNotifiedByType(hospitalId, "NCRP"),
    )

  private fun publish(
    hospitalId: UUID,
    eventType: String,
    entityType: String,
    entityId: UUID?,
    actorId: UUID?,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "oncology-ops-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
        actorType = "user",
        actorId = actorId,
      ),
    )
  }

  companion object {
    val CYCLE_STATUSES = setOf("PLANNED", "ADMINISTERED", "DELAYED", "CANCELLED")
    val EXTRAVASATION_SEVERITIES = setOf("MILD", "MODERATE", "SEVERE")
    val EXTRAVASATION_STATUSES = setOf("OPEN", "CLOSED")
    val TUMOR_BOARD_STATUSES = setOf("SCHEDULED", "COMPLETED", "CANCELLED")
    val REGISTRY_TYPES = setOf("HBCR", "NCRP", "HOSPITAL")
  }
}
