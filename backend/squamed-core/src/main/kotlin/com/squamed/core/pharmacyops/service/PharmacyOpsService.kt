package com.squamed.core.pharmacyops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.pharmacyops.api.AdrCreateDto
import com.squamed.core.pharmacyops.api.AdrStatusDto
import com.squamed.core.pharmacyops.api.AdrView
import com.squamed.core.pharmacyops.api.ColdChainCreateDto
import com.squamed.core.pharmacyops.api.ColdChainView
import com.squamed.core.pharmacyops.api.ControlledAuditCreateDto
import com.squamed.core.pharmacyops.api.ControlledAuditStatusDto
import com.squamed.core.pharmacyops.api.ControlledAuditView
import com.squamed.core.pharmacyops.api.PharmacyOpsSummaryView
import com.squamed.core.pharmacyops.api.QuarantineCreateDto
import com.squamed.core.pharmacyops.api.QuarantineStatusDto
import com.squamed.core.pharmacyops.api.QuarantineView
import com.squamed.core.pharmacyops.api.RecallCreateDto
import com.squamed.core.pharmacyops.api.RecallStatusDto
import com.squamed.core.pharmacyops.api.RecallView
import com.squamed.core.pharmacyops.api.SubstitutionCreateDto
import com.squamed.core.pharmacyops.api.SubstitutionStatusDto
import com.squamed.core.pharmacyops.api.SubstitutionView
import com.squamed.core.pharmacyops.domain.AdrReport
import com.squamed.core.pharmacyops.domain.ControlledSubstanceAudit
import com.squamed.core.pharmacyops.domain.ExpiryQuarantine
import com.squamed.core.pharmacyops.domain.GenericSubstitution
import com.squamed.core.pharmacyops.domain.PharmacyOpsColdChainLog
import com.squamed.core.pharmacyops.domain.PharmacyOpsDrugRecall
import com.squamed.core.pharmacyops.repository.AdrReportRepository
import com.squamed.core.pharmacyops.repository.ControlledSubstanceAuditRepository
import com.squamed.core.pharmacyops.repository.ExpiryQuarantineRepository
import com.squamed.core.pharmacyops.repository.GenericSubstitutionRepository
import com.squamed.core.pharmacyops.repository.PharmacyOpsColdChainLogRepository
import com.squamed.core.pharmacyops.repository.PharmacyOpsDrugRecallRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class PharmacyOpsService(
  private val adrRepository: AdrReportRepository,
  private val recallRepository: PharmacyOpsDrugRecallRepository,
  private val quarantineRepository: ExpiryQuarantineRepository,
  private val controlledAuditRepository: ControlledSubstanceAuditRepository,
  private val substitutionRepository: GenericSubstitutionRepository,
  private val coldChainRepository: PharmacyOpsColdChainLogRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  private val adrStatuses = setOf("DRAFT", "SUBMITTED", "PVPI_ACKNOWLEDGED", "CLOSED")
  private val severities = setOf("MILD", "MODERATE", "SEVERE")
  private val seriousnessLevels = setOf("NON_SERIOUS", "SERIOUS")
  private val recallStatuses = setOf("OPEN", "QUARANTINED", "RETURNED", "CLOSED")
  private val recallClasses = setOf("CLASS_I", "CLASS_II", "CLASS_III")
  private val quarantineStatuses = setOf("QUARANTINED", "DESTROYED", "RETURNED_TO_VENDOR")
  private val registerTypes = setOf("SCHEDULE_H", "SCHEDULE_H1", "SCHEDULE_X", "NDPS")
  private val auditStatuses = setOf("BALANCED", "VARIANCE", "UNDER_REVIEW")
  private val substitutionStatuses = setOf("PENDING", "APPROVED", "REJECTED", "DISPENSED")

  private fun String?.trimOrNull(): String? = this?.trim()?.ifEmpty { null }

  private fun money(value: BigDecimal): BigDecimal = value.setScale(2, RoundingMode.HALF_UP)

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
        source = "pharmacy-ops-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  // ---- ADR / PvPI ----
  @Transactional(readOnly = true)
  fun listAdr(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<AdrView> {
    val wanted = status.trimOrNull()?.uppercase()
    return adrRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { wanted == null || it.status.equals(wanted, ignoreCase = true) }
      .filter { patientId == null || it.patientId == patientId }
      .map(AdrView::from)
  }

  @Transactional
  fun createAdr(
    hospitalId: UUID,
    dto: AdrCreateDto,
    actorId: UUID?,
  ): AdrView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("ADR_PATIENT_REQUIRED")
    val drugName = dto.drugName.trimOrNull() ?: throw IllegalArgumentException("ADR_DRUG_REQUIRED")
    val reaction = dto.reactionDescription.trimOrNull() ?: throw IllegalArgumentException("ADR_REACTION_REQUIRED")
    val reporter = dto.reporterName.trimOrNull() ?: throw IllegalArgumentException("ADR_REPORTER_REQUIRED")
    val severity = dto.severity.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("ADR_SEVERITY_REQUIRED")
    if (severity !in severities) throw IllegalArgumentException("ADR_SEVERITY_INVALID")
    val seriousness = dto.seriousness.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("ADR_SERIOUSNESS_REQUIRED")
    if (seriousness !in seriousnessLevels) throw IllegalArgumentException("ADR_SERIOUSNESS_INVALID")
    val status = dto.status.trimOrNull()?.uppercase() ?: "DRAFT"
    if (status !in setOf("DRAFT", "SUBMITTED")) throw IllegalArgumentException("ADR_STATUS_INVALID")
    val submitted = status == "SUBMITTED"
    val saved =
      adrRepository.save(
        AdrReport(
          hospitalId = hospitalId,
          patientId = patientId,
          drugName = drugName,
          batchNumber = dto.batchNumber.trimOrNull(),
          reactionDescription = reaction,
          severity = severity,
          seriousness = seriousness,
          reporterName = reporter,
          status = status,
          reportedAt = if (submitted) Instant.now() else null,
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    if (submitted) {
      publish(
        "pharmacyops.adr_submitted",
        "adr_report",
        saved.id,
        hospitalId,
        mapOf(
          "adrId" to saved.id,
          "patientId" to saved.patientId,
          "drugName" to saved.drugName,
          "severity" to saved.severity,
          "seriousness" to saved.seriousness,
          "status" to saved.status,
        ),
      )
    }
    return AdrView.from(saved)
  }

  @Transactional
  fun updateAdrStatus(
    id: UUID,
    hospitalId: UUID,
    dto: AdrStatusDto,
    actorId: UUID?,
  ): AdrView {
    val status = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("ADR_STATUS_REQUIRED")
    if (status !in adrStatuses) throw IllegalArgumentException("ADR_STATUS_INVALID")
    val adr =
      adrRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ADR_NOT_FOUND")
    val previous = adr.status
    adr.status = status
    if (status == "SUBMITTED" && adr.reportedAt == null) adr.reportedAt = Instant.now()
    dto.pvpiReference.trimOrNull()?.let { adr.pvpiReference = it }
    adr.updatedBy = actorId
    val saved = adrRepository.save(adr)
    if (status == "SUBMITTED" && previous != "SUBMITTED") {
      publish(
        "pharmacyops.adr_submitted",
        "adr_report",
        saved.id,
        hospitalId,
        mapOf(
          "adrId" to saved.id,
          "patientId" to saved.patientId,
          "drugName" to saved.drugName,
          "severity" to saved.severity,
          "seriousness" to saved.seriousness,
          "status" to saved.status,
        ),
      )
    }
    return AdrView.from(saved)
  }

  // ---- Drug recalls ----
  @Transactional(readOnly = true)
  fun listRecalls(
    hospitalId: UUID,
    status: String?,
    drugName: String?,
  ): List<RecallView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedDrug = drugName.trimOrNull()
    return recallRepository
      .findByHospitalIdOrderByInitiatedAtDesc(hospitalId)
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedDrug == null || it.drugName.contains(wantedDrug, ignoreCase = true) }
      .map(RecallView::from)
  }

  @Transactional
  fun createRecall(
    hospitalId: UUID,
    dto: RecallCreateDto,
    actorId: UUID?,
  ): RecallView {
    val drugName = dto.drugName.trimOrNull() ?: throw IllegalArgumentException("RECALL_DRUG_REQUIRED")
    val recallClass = dto.recallClass.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("RECALL_CLASS_REQUIRED")
    if (recallClass !in recallClasses) throw IllegalArgumentException("RECALL_CLASS_INVALID")
    val affected = dto.affectedQuantity ?: BigDecimal.ZERO
    if (affected.signum() < 0) throw IllegalArgumentException("RECALL_QUANTITY_INVALID")
    val saved =
      recallRepository.save(
        PharmacyOpsDrugRecall(
          hospitalId = hospitalId,
          drugName = drugName,
          batchNumber = dto.batchNumber.trimOrNull(),
          manufacturer = dto.manufacturer.trimOrNull(),
          recallClass = recallClass,
          reason = dto.reason.trimOrNull(),
          status = "OPEN",
          initiatedAt = Instant.now(),
          affectedQuantity = money(affected),
          recoveredQuantity = BigDecimal.ZERO.setScale(2),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    publish(
      "pharmacyops.recall_opened",
      "drug_recall",
      saved.id,
      hospitalId,
      mapOf(
        "recallId" to saved.id,
        "drugName" to saved.drugName,
        "batchNumber" to saved.batchNumber,
        "recallClass" to saved.recallClass,
        "affectedQuantity" to saved.affectedQuantity,
        "status" to saved.status,
      ),
    )
    return RecallView.from(saved)
  }

  @Transactional
  fun updateRecallStatus(
    id: UUID,
    hospitalId: UUID,
    dto: RecallStatusDto,
    actorId: UUID?,
  ): RecallView {
    val status = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("RECALL_STATUS_REQUIRED")
    if (status !in recallStatuses) throw IllegalArgumentException("RECALL_STATUS_INVALID")
    val recall =
      recallRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RECALL_NOT_FOUND")
    dto.recoveredQuantity?.let { recovered ->
      if (recovered.signum() < 0) throw IllegalArgumentException("RECALL_RECOVERED_INVALID")
      if (recovered > recall.affectedQuantity) throw IllegalArgumentException("RECALL_RECOVERED_EXCEEDS_AFFECTED")
      recall.recoveredQuantity = money(recovered)
    }
    recall.status = status
    if (status == "CLOSED" && recall.closedAt == null) recall.closedAt = Instant.now()
    dto.notes.trimOrNull()?.let { recall.notes = it }
    recall.updatedBy = actorId
    return RecallView.from(recallRepository.save(recall))
  }

  // ---- Expiry quarantine ----
  @Transactional(readOnly = true)
  fun listQuarantine(
    hospitalId: UUID,
    status: String?,
    drugName: String?,
  ): List<QuarantineView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedDrug = drugName.trimOrNull()
    return quarantineRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedDrug == null || it.drugName.contains(wantedDrug, ignoreCase = true) }
      .map(QuarantineView::from)
  }

  @Transactional
  fun createQuarantine(
    hospitalId: UUID,
    dto: QuarantineCreateDto,
    actorId: UUID?,
  ): QuarantineView {
    val drugName = dto.drugName.trimOrNull() ?: throw IllegalArgumentException("QUARANTINE_DRUG_REQUIRED")
    val quantity = dto.quantity ?: throw IllegalArgumentException("QUARANTINE_QUANTITY_REQUIRED")
    if (quantity.signum() <= 0) throw IllegalArgumentException("QUARANTINE_QUANTITY_INVALID")
    val saved =
      quarantineRepository.save(
        ExpiryQuarantine(
          hospitalId = hospitalId,
          stockId = dto.stockId,
          drugName = drugName,
          batchNumber = dto.batchNumber.trimOrNull(),
          expiryDate = dto.expiryDate,
          quantity = money(quantity),
          location = dto.location.trimOrNull(),
          status = "QUARANTINED",
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return QuarantineView.from(saved)
  }

  @Transactional
  fun updateQuarantineStatus(
    id: UUID,
    hospitalId: UUID,
    dto: QuarantineStatusDto,
    actorId: UUID?,
  ): QuarantineView {
    val status = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("QUARANTINE_STATUS_REQUIRED")
    if (status !in quarantineStatuses) throw IllegalArgumentException("QUARANTINE_STATUS_INVALID")
    val row =
      quarantineRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("QUARANTINE_NOT_FOUND")
    row.status = status
    row.actionDate = dto.actionDate ?: row.actionDate ?: if (status != "QUARANTINED") LocalDate.now() else null
    row.updatedBy = actorId
    return QuarantineView.from(quarantineRepository.save(row))
  }

  // ---- Controlled substance audits ----
  @Transactional(readOnly = true)
  fun listControlledAudits(
    hospitalId: UUID,
    status: String?,
    registerType: String?,
  ): List<ControlledAuditView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedRegister = registerType.trimOrNull()?.uppercase()
    return controlledAuditRepository
      .findByHospitalIdOrderByAuditDateDesc(hospitalId)
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedRegister == null || it.registerType.equals(wantedRegister, ignoreCase = true) }
      .map(ControlledAuditView::from)
  }

  @Transactional
  fun createControlledAudit(
    hospitalId: UUID,
    dto: ControlledAuditCreateDto,
    actorId: UUID?,
  ): ControlledAuditView {
    val registerType = dto.registerType.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("CONTROLLED_REGISTER_REQUIRED")
    if (registerType !in registerTypes) throw IllegalArgumentException("CONTROLLED_REGISTER_INVALID")
    val opening = dto.openingBalance ?: BigDecimal.ZERO
    val received = dto.receivedQty ?: BigDecimal.ZERO
    val dispensed = dto.dispensedQty ?: BigDecimal.ZERO
    if (opening.signum() < 0 || received.signum() < 0 || dispensed.signum() < 0) {
      throw IllegalArgumentException("CONTROLLED_QUANTITY_INVALID")
    }
    val expected = money(opening.add(received).subtract(dispensed))
    val closing = dto.closingBalance?.let { money(it) } ?: expected
    if (closing.signum() < 0) throw IllegalArgumentException("CONTROLLED_CLOSING_INVALID")
    val variance = money(closing.subtract(expected))
    val status = if (variance.signum() == 0) "BALANCED" else "VARIANCE"
    val saved =
      controlledAuditRepository.save(
        ControlledSubstanceAudit(
          hospitalId = hospitalId,
          registerType = registerType,
          auditDate = dto.auditDate ?: LocalDate.now(),
          openingBalance = money(opening),
          receivedQty = money(received),
          dispensedQty = money(dispensed),
          closingBalance = closing,
          variance = variance,
          status = status,
          auditedBy = actorId,
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return ControlledAuditView.from(saved)
  }

  @Transactional
  fun updateControlledAuditStatus(
    id: UUID,
    hospitalId: UUID,
    dto: ControlledAuditStatusDto,
    actorId: UUID?,
  ): ControlledAuditView {
    val status = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("CONTROLLED_STATUS_REQUIRED")
    if (status !in auditStatuses) throw IllegalArgumentException("CONTROLLED_STATUS_INVALID")
    val row =
      controlledAuditRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONTROLLED_AUDIT_NOT_FOUND")
    row.status = status
    dto.notes.trimOrNull()?.let { row.notes = it }
    row.updatedBy = actorId
    return ControlledAuditView.from(controlledAuditRepository.save(row))
  }

  // ---- Generic / Jan Aushadhi substitution ----
  @Transactional(readOnly = true)
  fun listSubstitutions(
    hospitalId: UUID,
    status: String?,
    janAushadhi: Boolean?,
  ): List<SubstitutionView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    return substitutionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { janAushadhi == null || it.janAushadhi == janAushadhi }
      .map(SubstitutionView::from)
  }

  @Transactional
  fun createSubstitution(
    hospitalId: UUID,
    dto: SubstitutionCreateDto,
    actorId: UUID?,
  ): SubstitutionView {
    val prescribed = dto.prescribedDrug.trimOrNull() ?: throw IllegalArgumentException("SUBSTITUTION_PRESCRIBED_REQUIRED")
    val substituted = dto.substitutedDrug.trimOrNull() ?: throw IllegalArgumentException("SUBSTITUTION_SUBSTITUTED_REQUIRED")
    val saved = dto.priceSavedInr ?: BigDecimal.ZERO
    if (saved.signum() < 0) throw IllegalArgumentException("SUBSTITUTION_PRICE_INVALID")
    val row =
      substitutionRepository.save(
        GenericSubstitution(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          prescribedDrug = prescribed,
          substitutedDrug = substituted,
          janAushadhi = dto.janAushadhi ?: false,
          priceSavedInr = money(saved),
          doctorApproval = dto.doctorApproval ?: false,
          status = "PENDING",
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return SubstitutionView.from(row)
  }

  @Transactional
  fun updateSubstitutionStatus(
    id: UUID,
    hospitalId: UUID,
    dto: SubstitutionStatusDto,
    actorId: UUID?,
  ): SubstitutionView {
    val status = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("SUBSTITUTION_STATUS_REQUIRED")
    if (status !in substitutionStatuses) throw IllegalArgumentException("SUBSTITUTION_STATUS_INVALID")
    val row =
      substitutionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SUBSTITUTION_NOT_FOUND")
    val approval = dto.doctorApproval ?: row.doctorApproval
    if (status == "APPROVED" && !approval) throw IllegalArgumentException("SUBSTITUTION_DOCTOR_APPROVAL_REQUIRED")
    row.doctorApproval = approval
    row.status = status
    row.updatedBy = actorId
    return SubstitutionView.from(substitutionRepository.save(row))
  }

  // ---- Cold chain ----
  @Transactional(readOnly = true)
  fun listColdChain(
    hospitalId: UUID,
    status: String?,
    location: String?,
  ): List<ColdChainView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedLocation = location.trimOrNull()
    return coldChainRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedLocation == null || it.location.contains(wantedLocation, ignoreCase = true) }
      .map(ColdChainView::from)
  }

  @Transactional
  fun createColdChain(
    hospitalId: UUID,
    dto: ColdChainCreateDto,
    actorId: UUID?,
  ): ColdChainView {
    val location = dto.location.trimOrNull() ?: throw IllegalArgumentException("COLD_CHAIN_LOCATION_REQUIRED")
    val equipment = dto.equipmentName.trimOrNull() ?: throw IllegalArgumentException("COLD_CHAIN_EQUIPMENT_REQUIRED")
    val temperature = dto.temperatureC ?: throw IllegalArgumentException("COLD_CHAIN_TEMPERATURE_REQUIRED")
    val min = dto.minC ?: BigDecimal("2.00")
    val max = dto.maxC ?: BigDecimal("8.00")
    if (min > max) throw IllegalArgumentException("COLD_CHAIN_RANGE_INVALID")
    val status = if (temperature < min || temperature > max) "EXCURSION" else "OK"
    val saved =
      coldChainRepository.save(
        PharmacyOpsColdChainLog(
          hospitalId = hospitalId,
          location = location,
          equipmentName = equipment,
          temperatureC = temperature.setScale(2, RoundingMode.HALF_UP),
          minC = min.setScale(2, RoundingMode.HALF_UP),
          maxC = max.setScale(2, RoundingMode.HALF_UP),
          recordedAt = dto.recordedAt ?: Instant.now(),
          status = status,
          correctiveAction = dto.correctiveAction.trimOrNull(),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    if (status == "EXCURSION") {
      publish(
        "pharmacyops.cold_chain_excursion",
        "cold_chain_log",
        saved.id,
        hospitalId,
        mapOf(
          "location" to "PHARMACY",
          "locationName" to saved.location,
          "equipmentName" to saved.equipmentName,
          "temperatureC" to saved.temperatureC,
          "minC" to saved.minC,
          "maxC" to saved.maxC,
          "status" to saved.status,
        ),
      )
    }
    return ColdChainView.from(saved)
  }

  // ---- Summary ----
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): PharmacyOpsSummaryView {
    val adr = adrRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val recalls = recallRepository.findByHospitalIdOrderByInitiatedAtDesc(hospitalId)
    val quarantine = quarantineRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val audits = controlledAuditRepository.findByHospitalIdOrderByAuditDateDesc(hospitalId)
    val substitutions = substitutionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val coldChain = coldChainRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val quarantinedQty =
      quarantine
        .filter { it.status == "QUARANTINED" }
        .fold(BigDecimal.ZERO) { acc, row -> acc.add(row.quantity) }
        .setScale(2, RoundingMode.HALF_UP)
    return PharmacyOpsSummaryView(
      openAdr = adr.count { it.status != "CLOSED" },
      openRecalls = recalls.count { it.status != "CLOSED" },
      quarantinedQuantity = quarantinedQty,
      controlledAuditsWithVariance = audits.count { it.variance.signum() != 0 },
      pendingSubstitutions = substitutions.count { it.status == "PENDING" },
      coldChainExcursions = coldChain.count { it.status == "EXCURSION" },
    )
  }
}
