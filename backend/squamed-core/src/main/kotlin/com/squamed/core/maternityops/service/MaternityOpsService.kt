package com.squamed.core.maternityops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.maternityops.api.DeliveryRecordCreateDto
import com.squamed.core.maternityops.api.DeliveryRecordView
import com.squamed.core.maternityops.api.HighRiskPregnancyCreateDto
import com.squamed.core.maternityops.api.HighRiskPregnancyStatusDto
import com.squamed.core.maternityops.api.HighRiskPregnancyView
import com.squamed.core.maternityops.api.MaternityOpsSummaryView
import com.squamed.core.maternityops.api.MtpRecordCreateDto
import com.squamed.core.maternityops.api.MtpRecordView
import com.squamed.core.maternityops.api.NicuAdmissionCreateDto
import com.squamed.core.maternityops.api.NicuAdmissionView
import com.squamed.core.maternityops.api.NicuStatusDto
import com.squamed.core.maternityops.api.PartogramRecordCreateDto
import com.squamed.core.maternityops.api.PartogramRecordView
import com.squamed.core.maternityops.domain.HighRiskPregnancy
import com.squamed.core.maternityops.domain.MaternityDeliveryRecord
import com.squamed.core.maternityops.domain.MaternityNicuAdmission
import com.squamed.core.maternityops.domain.MtpRecord
import com.squamed.core.maternityops.domain.PartogramRecord
import com.squamed.core.maternityops.repository.HighRiskPregnancyRepository
import com.squamed.core.maternityops.repository.MaternityDeliveryRecordRepository
import com.squamed.core.maternityops.repository.MaternityNicuAdmissionRepository
import com.squamed.core.maternityops.repository.MtpRecordRepository
import com.squamed.core.maternityops.repository.PartogramRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.time.ZoneId
import java.util.UUID

@Service
class MaternityOpsService(
  private val pregnancyRepository: HighRiskPregnancyRepository,
  private val partogramRepository: PartogramRecordRepository,
  private val deliveryRepository: MaternityDeliveryRecordRepository,
  private val mtpRepository: MtpRecordRepository,
  private val nicuRepository: MaternityNicuAdmissionRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  // --- High-risk pregnancy ---------------------------------------------------

  @Transactional(readOnly = true)
  fun listPregnancies(
    status: String?,
    riskLevel: String?,
    hospitalId: UUID?,
  ): List<HighRiskPregnancyView> {
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    val normalizedRisk = riskLevel?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in PREGNANCY_STATUSES) {
      throw IllegalArgumentException("MATERNITYOPS_INVALID_PREGNANCY_STATUS")
    }
    if (normalizedRisk != null && normalizedRisk !in RISK_LEVELS) {
      throw IllegalArgumentException("MATERNITYOPS_INVALID_RISK_LEVEL")
    }
    return pregnancyRepository.search(hospitalId, normalizedStatus, normalizedRisk).map { HighRiskPregnancyView.from(it) }
  }

  @Transactional
  fun createPregnancy(
    dto: HighRiskPregnancyCreateDto,
    actorId: UUID,
    hospitalId: UUID,
  ): HighRiskPregnancyView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("MATERNITYOPS_PATIENT_REQUIRED")
    val gravida = dto.gravida?.also { if (it < 0 || it > 30) throw IllegalArgumentException("MATERNITYOPS_INVALID_GRAVIDA") }
    val para = dto.para?.also { if (it < 0 || it > 30) throw IllegalArgumentException("MATERNITYOPS_INVALID_PARA") }
    if (dto.lmp != null && dto.edd != null && dto.edd.isBefore(dto.lmp)) {
      throw IllegalArgumentException("MATERNITYOPS_INVALID_DATES")
    }
    val riskLevel =
      (
        dto.riskLevel
          ?.trim()
          ?.uppercase()
          ?.ifEmpty { null }
      ) ?: "LOW"
    if (riskLevel !in RISK_LEVELS) throw IllegalArgumentException("MATERNITYOPS_INVALID_RISK_LEVEL")
    val row =
      pregnancyRepository.save(
        HighRiskPregnancy(
          hospitalId = hospitalId,
          patientId = patientId,
          gravida = gravida,
          para = para,
          lmp = dto.lmp,
          edd = dto.edd,
          riskFactors = dto.riskFactors,
          riskLevel = riskLevel,
          status = "ACTIVE",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    publish(
      eventType = "maternityops.risk_pregnancy_recorded",
      entityType = "high_risk_pregnancy",
      entityId = row.id,
      hospitalId = hospitalId,
      actorId = actorId,
      payload = mapOf("pregnancyId" to row.id, "patientId" to patientId, "riskLevel" to riskLevel),
    )
    return HighRiskPregnancyView.from(row)
  }

  @Transactional
  fun updatePregnancyStatus(
    id: UUID,
    dto: HighRiskPregnancyStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): HighRiskPregnancyView {
    val row = pregnancyRepository.findById(id).orElseThrow { IllegalArgumentException("MATERNITYOPS_PREGNANCY_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
        ?: throw IllegalArgumentException("MATERNITYOPS_STATUS_REQUIRED")
    if (status !in PREGNANCY_STATUSES) throw IllegalArgumentException("MATERNITYOPS_INVALID_PREGNANCY_STATUS")
    row.status = status
    row.updatedBy = actorId
    return HighRiskPregnancyView.from(pregnancyRepository.save(row))
  }

  // --- Partogram -------------------------------------------------------------

  @Transactional(readOnly = true)
  fun listPartogram(
    patientId: UUID?,
    from: Instant?,
    to: Instant?,
    hospitalId: UUID?,
  ): List<PartogramRecordView> {
    if (from != null && to != null && to.isBefore(from)) throw IllegalArgumentException("MATERNITYOPS_INVALID_DATE_RANGE")
    return partogramRepository
      .findAll()
      .filter { hospitalId == null || it.hospitalId == hospitalId }
      .filter { patientId == null || it.patientId == patientId }
      .filter { from == null || !it.recordedAt.isBefore(from) }
      .filter { to == null || !it.recordedAt.isAfter(to) }
      .sortedByDescending { it.recordedAt }
      .map { PartogramRecordView.from(it) }
  }

  @Transactional
  fun createPartogram(
    dto: PartogramRecordCreateDto,
    actorId: UUID,
    hospitalId: UUID,
  ): PartogramRecordView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("MATERNITYOPS_PATIENT_REQUIRED")
    dto.cervicalDilationCm?.also {
      if (it < 0.0 || it > 10.0) throw IllegalArgumentException("MATERNITYOPS_INVALID_DILATION")
    }
    dto.fetalHeartRate?.also {
      if (it !in 60..220) throw IllegalArgumentException("MATERNITYOPS_INVALID_FETAL_HEART_RATE")
    }
    dto.contractionsPer10Min?.also {
      if (it !in 0..10) throw IllegalArgumentException("MATERNITYOPS_INVALID_CONTRACTIONS")
    }
    if (dto.bpSystolic != null && dto.bpSystolic !in 50..300) throw IllegalArgumentException("MATERNITYOPS_INVALID_BP")
    if (dto.bpDiastolic != null && dto.bpDiastolic !in 30..200) throw IllegalArgumentException("MATERNITYOPS_INVALID_BP")
    dto.temperature?.also {
      if (it < 30.0 || it > 45.0) throw IllegalArgumentException("MATERNITYOPS_INVALID_TEMPERATURE")
    }
    dto.urineOutput?.also {
      if (it < 0.0) throw IllegalArgumentException("MATERNITYOPS_INVALID_URINE_OUTPUT")
    }
    val row =
      partogramRepository.save(
        PartogramRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          recordedAt = dto.recordedAt ?: Instant.now(),
          cervicalDilationCm = dto.cervicalDilationCm,
          fetalHeartRate = dto.fetalHeartRate,
          contractionsPer10Min = dto.contractionsPer10Min,
          membraneStatus = dto.membraneStatus?.trim()?.ifEmpty { null },
          bpSystolic = dto.bpSystolic,
          bpDiastolic = dto.bpDiastolic,
          temperature = dto.temperature,
          urineOutput = dto.urineOutput,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return PartogramRecordView.from(row)
  }

  // --- Deliveries ------------------------------------------------------------

  @Transactional(readOnly = true)
  fun listDeliveries(
    from: Instant?,
    to: Instant?,
    hospitalId: UUID?,
  ): List<DeliveryRecordView> {
    if (from != null && to != null && to.isBefore(from)) throw IllegalArgumentException("MATERNITYOPS_INVALID_DATE_RANGE")
    return deliveryRepository
      .findAll()
      .filter { hospitalId == null || it.hospitalId == hospitalId }
      .filter { from == null || !it.deliveredAt.isBefore(from) }
      .filter { to == null || !it.deliveredAt.isAfter(to) }
      .sortedByDescending { it.deliveredAt }
      .map { DeliveryRecordView.from(it) }
  }

  @Transactional
  fun createDelivery(
    dto: DeliveryRecordCreateDto,
    actorId: UUID,
    hospitalId: UUID,
  ): DeliveryRecordView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("MATERNITYOPS_PATIENT_REQUIRED")
    val deliveryType =
      dto.deliveryType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
        ?: throw IllegalArgumentException("MATERNITYOPS_DELIVERY_TYPE_REQUIRED")
    if (deliveryType !in DELIVERY_TYPES) throw IllegalArgumentException("MATERNITYOPS_INVALID_DELIVERY_TYPE")
    val outcome =
      dto.outcome
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
        ?: throw IllegalArgumentException("MATERNITYOPS_OUTCOME_REQUIRED")
    if (outcome !in OUTCOMES) throw IllegalArgumentException("MATERNITYOPS_INVALID_OUTCOME")
    dto.apgar1?.also { if (it !in 0..10) throw IllegalArgumentException("MATERNITYOPS_INVALID_APGAR") }
    dto.apgar5?.also { if (it !in 0..10) throw IllegalArgumentException("MATERNITYOPS_INVALID_APGAR") }
    dto.birthWeightKg?.also { if (it <= 0.0 || it > 10.0) throw IllegalArgumentException("MATERNITYOPS_INVALID_BIRTH_WEIGHT") }
    dto.bloodLossMl?.also { if (it < 0) throw IllegalArgumentException("MATERNITYOPS_INVALID_BLOOD_LOSS") }
    val row =
      deliveryRepository.save(
        MaternityDeliveryRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          deliveryType = deliveryType,
          outcome = outcome,
          babySex =
            dto.babySex
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null },
          birthWeightKg = dto.birthWeightKg,
          apgar1 = dto.apgar1,
          apgar5 = dto.apgar5,
          deliveredAt = dto.deliveredAt ?: Instant.now(),
          bloodLossMl = dto.bloodLossMl,
          placentaComplete = dto.placentaComplete ?: false,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    publish(
      eventType = "maternityops.delivery_recorded",
      entityType = "delivery_record",
      entityId = row.id,
      hospitalId = hospitalId,
      actorId = actorId,
      payload = mapOf("deliveryId" to row.id, "patientId" to patientId, "deliveryType" to deliveryType, "outcome" to outcome),
    )
    return DeliveryRecordView.from(row)
  }

  // --- MTP / PCPNDT ----------------------------------------------------------

  @Transactional(readOnly = true)
  fun listMtp(hospitalId: UUID?): List<MtpRecordView> = mtpRepository.search(hospitalId).map { MtpRecordView.from(it) }

  @Transactional
  fun createMtp(
    dto: MtpRecordCreateDto,
    actorId: UUID,
    hospitalId: UUID,
  ): MtpRecordView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("MATERNITYOPS_PATIENT_REQUIRED")
    dto.gestationWeeks?.also {
      if (it < 0.0 || it > 42.0) throw IllegalArgumentException("MATERNITYOPS_INVALID_GESTATION")
    }
    val mtpNumber = dto.mtpNumber?.trim()?.ifEmpty { null } ?: nextMtpNumber(hospitalId)
    val row =
      mtpRepository.save(
        MtpRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          mtpNumber = mtpNumber,
          gestationWeeks = dto.gestationWeeks,
          indication = dto.indication?.trim()?.ifEmpty { null },
          method = dto.method?.trim()?.ifEmpty { null },
          consentRecorded = dto.consentRecorded ?: false,
          pcPndtCompliant = dto.pcPndtCompliant ?: false,
          performedAt = dto.performedAt,
          performedBy = dto.performedBy?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return MtpRecordView.from(row)
  }

  private fun nextMtpNumber(hospitalId: UUID): String {
    val prefix = "MTP-${Year.now().value}-"
    var seq = mtpRepository.countByHospitalId(hospitalId) + 1
    while (mtpRepository.existsByHospitalIdAndMtpNumber(hospitalId, prefix + seq.toString().padStart(4, '0'))) seq++
    return prefix + seq.toString().padStart(4, '0')
  }

  // --- NICU / SNCU -----------------------------------------------------------

  @Transactional(readOnly = true)
  fun listNicu(
    status: String?,
    hospitalId: UUID?,
  ): List<NicuAdmissionView> {
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in NICU_STATUSES) {
      throw IllegalArgumentException("MATERNITYOPS_INVALID_NICU_STATUS")
    }
    return nicuRepository.search(hospitalId, normalizedStatus).map { NicuAdmissionView.from(it) }
  }

  @Transactional
  fun createNicu(
    dto: NicuAdmissionCreateDto,
    actorId: UUID,
    hospitalId: UUID,
  ): NicuAdmissionView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("MATERNITYOPS_PATIENT_REQUIRED")
    val nicuLevel =
      (
        dto.nicuLevel
          ?.trim()
          ?.uppercase()
          ?.ifEmpty { null }
      ) ?: "LEVEL_II"
    if (nicuLevel !in NICU_LEVELS) throw IllegalArgumentException("MATERNITYOPS_INVALID_NICU_LEVEL")
    dto.birthWeightKg?.also { if (it <= 0.0 || it > 10.0) throw IllegalArgumentException("MATERNITYOPS_INVALID_BIRTH_WEIGHT") }
    dto.gestationalAgeWeeks?.also {
      if (it < 20.0 || it > 45.0) throw IllegalArgumentException("MATERNITYOPS_INVALID_GESTATION")
    }
    val row =
      nicuRepository.save(
        MaternityNicuAdmission(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          birthWeightKg = dto.birthWeightKg,
          gestationalAgeWeeks = dto.gestationalAgeWeeks,
          nicuLevel = nicuLevel,
          status = "ADMITTED",
          admittedAt = dto.admittedAt ?: Instant.now(),
          kmcStarted = dto.kmcStarted ?: false,
          immunizationDueDate = dto.immunizationDueDate,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    publish(
      eventType = "maternityops.nicu_updated",
      entityType = "nicu_admission",
      entityId = row.id,
      hospitalId = hospitalId,
      actorId = actorId,
      payload = mapOf("nicuId" to row.id, "patientId" to patientId, "status" to row.status, "nicuLevel" to nicuLevel),
    )
    return NicuAdmissionView.from(row)
  }

  @Transactional
  fun updateNicuStatus(
    id: UUID,
    dto: NicuStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): NicuAdmissionView {
    val row = nicuRepository.findById(id).orElseThrow { IllegalArgumentException("MATERNITYOPS_NICU_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
        ?: throw IllegalArgumentException("MATERNITYOPS_STATUS_REQUIRED")
    if (status !in NICU_STATUSES) throw IllegalArgumentException("MATERNITYOPS_INVALID_NICU_STATUS")
    row.status = status
    row.dischargedAt =
      when (status) {
        "ADMITTED" -> null
        else -> dto.dischargedAt ?: row.dischargedAt ?: Instant.now()
      }
    dto.kmcStarted?.let { row.kmcStarted = it }
    row.updatedBy = actorId
    val saved = nicuRepository.save(row)
    publish(
      eventType = "maternityops.nicu_updated",
      entityType = "nicu_admission",
      entityId = saved.id,
      hospitalId = saved.hospitalId,
      actorId = actorId,
      payload = mapOf("nicuId" to saved.id, "patientId" to saved.patientId, "status" to status, "kmcStarted" to saved.kmcStarted),
    )
    return NicuAdmissionView.from(saved)
  }

  // --- Summary ---------------------------------------------------------------

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): MaternityOpsSummaryView {
    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val start = today.atStartOfDay(zone).toInstant()
    val end =
      today
        .plusDays(1)
        .atStartOfDay(zone)
        .toInstant()
        .minusNanos(1)
    val activeHighRisk =
      pregnancyRepository
        .findAll()
        .count {
          (hospitalId == null || it.hospitalId == hospitalId) &&
            it.status == "ACTIVE" &&
            (it.riskLevel == "HIGH" || it.riskLevel == "CRITICAL")
        }
    val deliveriesToday =
      deliveryRepository
        .findAll()
        .count { (hospitalId == null || it.hospitalId == hospitalId) && !it.deliveredAt.isBefore(start) && !it.deliveredAt.isAfter(end) }
    val mtpCount = mtpRepository.findAll().count { hospitalId == null || it.hospitalId == hospitalId }
    val nicuAdmitted = nicuRepository.findAll().count { (hospitalId == null || it.hospitalId == hospitalId) && it.status == "ADMITTED" }
    return MaternityOpsSummaryView(
      activeHighRisk = activeHighRisk.toLong(),
      deliveriesToday = deliveriesToday.toLong(),
      mtpCount = mtpCount.toLong(),
      nicuAdmitted = nicuAdmitted.toLong(),
    )
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    actorId: UUID,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "maternityops-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + mapOf("location" to "MATERNITY", "actorId" to actorId),
      ),
    )
  }

  companion object {
    private val RISK_LEVELS = setOf("LOW", "HIGH", "CRITICAL")
    private val PREGNANCY_STATUSES = setOf("ACTIVE", "DELIVERED", "CLOSED")
    private val DELIVERY_TYPES = setOf("NORMAL", "ASSISTED", "CESAREAN", "OTHER")
    private val OUTCOMES = setOf("LIVE_BIRTH", "STILL_BIRTH", "MATERNAL_DEATH")
    private val NICU_LEVELS = setOf("LEVEL_II", "LEVEL_III")
    private val NICU_STATUSES = setOf("ADMITTED", "DISCHARGED", "TRANSFERRED")
  }
}
