package com.squamed.core.maternalchild.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.maternalchild.api.MatChildCtgDto
import com.squamed.core.maternalchild.api.MatChildCtgRequest
import com.squamed.core.maternalchild.api.MatChildDeliveryDto
import com.squamed.core.maternalchild.api.MatChildDeliveryRequest
import com.squamed.core.maternalchild.api.MatChildGrowthDto
import com.squamed.core.maternalchild.api.MatChildGrowthRequest
import com.squamed.core.maternalchild.api.MatChildHighRiskDto
import com.squamed.core.maternalchild.api.MatChildHighRiskRequest
import com.squamed.core.maternalchild.api.MatChildImnciDto
import com.squamed.core.maternalchild.api.MatChildImnciRequest
import com.squamed.core.maternalchild.api.MatChildKmcDto
import com.squamed.core.maternalchild.api.MatChildKmcRequest
import com.squamed.core.maternalchild.api.MatChildMalnutritionDto
import com.squamed.core.maternalchild.api.MatChildMalnutritionRequest
import com.squamed.core.maternalchild.api.MatChildMcpCardDto
import com.squamed.core.maternalchild.api.MatChildMcpCardRequest
import com.squamed.core.maternalchild.api.MatChildMtpDto
import com.squamed.core.maternalchild.api.MatChildMtpRequest
import com.squamed.core.maternalchild.api.MatChildNicuDto
import com.squamed.core.maternalchild.api.MatChildNicuRequest
import com.squamed.core.maternalchild.api.MatChildPaediatricDoseDto
import com.squamed.core.maternalchild.api.MatChildPaediatricDoseRequest
import com.squamed.core.maternalchild.api.MatChildPartogramDto
import com.squamed.core.maternalchild.api.MatChildPartogramRequest
import com.squamed.core.maternalchild.api.MatChildPcpndtDto
import com.squamed.core.maternalchild.api.MatChildPcpndtRequest
import com.squamed.core.maternalchild.api.MatChildReferralTransportDto
import com.squamed.core.maternalchild.api.MatChildReferralTransportRequest
import com.squamed.core.maternalchild.api.MatChildStatusRequest
import com.squamed.core.maternalchild.api.MatChildUipDto
import com.squamed.core.maternalchild.api.MatChildUipRequest
import com.squamed.core.maternalchild.domain.MatChildCtgRecord
import com.squamed.core.maternalchild.domain.MatChildDeliveryRecord
import com.squamed.core.maternalchild.domain.MatChildGrowthChartEntry
import com.squamed.core.maternalchild.domain.MatChildHighRiskPregnancy
import com.squamed.core.maternalchild.domain.MatChildImnciAssessment
import com.squamed.core.maternalchild.domain.MatChildKmcRecord
import com.squamed.core.maternalchild.domain.MatChildMalnutritionRecord
import com.squamed.core.maternalchild.domain.MatChildMcpCardEntry
import com.squamed.core.maternalchild.domain.MatChildMtpCase
import com.squamed.core.maternalchild.domain.MatChildNicuAdmission
import com.squamed.core.maternalchild.domain.MatChildPaediatricDoseCheck
import com.squamed.core.maternalchild.domain.MatChildPartogram
import com.squamed.core.maternalchild.domain.MatChildPcpndtForm
import com.squamed.core.maternalchild.domain.MatChildReferralTransport
import com.squamed.core.maternalchild.domain.MatChildUipImmunization
import com.squamed.core.maternalchild.repository.MatChildCtgRecordRepository
import com.squamed.core.maternalchild.repository.MatChildDeliveryRecordRepository
import com.squamed.core.maternalchild.repository.MatChildGrowthChartEntryRepository
import com.squamed.core.maternalchild.repository.MatChildHighRiskPregnancyRepository
import com.squamed.core.maternalchild.repository.MatChildImnciAssessmentRepository
import com.squamed.core.maternalchild.repository.MatChildKmcRecordRepository
import com.squamed.core.maternalchild.repository.MatChildMalnutritionRecordRepository
import com.squamed.core.maternalchild.repository.MatChildMcpCardEntryRepository
import com.squamed.core.maternalchild.repository.MatChildMtpCaseRepository
import com.squamed.core.maternalchild.repository.MatChildNicuAdmissionRepository
import com.squamed.core.maternalchild.repository.MatChildPaediatricDoseCheckRepository
import com.squamed.core.maternalchild.repository.MatChildPartogramRepository
import com.squamed.core.maternalchild.repository.MatChildPcpndtFormRepository
import com.squamed.core.maternalchild.repository.MatChildReferralTransportRepository
import com.squamed.core.maternalchild.repository.MatChildUipImmunizationRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class MatChildService(
  private val highRiskRepository: MatChildHighRiskPregnancyRepository,
  private val partogramRepository: MatChildPartogramRepository,
  private val ctgRepository: MatChildCtgRecordRepository,
  private val deliveryRepository: MatChildDeliveryRecordRepository,
  private val mtpRepository: MatChildMtpCaseRepository,
  private val pcpndtRepository: MatChildPcpndtFormRepository,
  private val nicuRepository: MatChildNicuAdmissionRepository,
  private val kmcRepository: MatChildKmcRecordRepository,
  private val mcpCardRepository: MatChildMcpCardEntryRepository,
  private val referralTransportRepository: MatChildReferralTransportRepository,
  private val imnciRepository: MatChildImnciAssessmentRepository,
  private val malnutritionRepository: MatChildMalnutritionRecordRepository,
  private val uipRepository: MatChildUipImmunizationRepository,
  private val growthRepository: MatChildGrowthChartEntryRepository,
  private val paediatricDoseRepository: MatChildPaediatricDoseCheckRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val HIGH_RISK_STATUSES = setOf("ACTIVE", "DELIVERED", "CLOSED")
    val PARTOGRAM_STATUSES = setOf("RECORDED", "REVIEWED")
    val CTG_CATEGORIES = setOf("CATEGORY_I", "CATEGORY_II", "CATEGORY_III")
    val CTG_STATUSES = setOf("RECORDED", "REVIEWED", "ESCALATED")
    val DELIVERY_TYPES = setOf("NORMAL", "ASSISTED", "LSCS")
    val DELIVERY_STATUSES = setOf("COMPLETED", "REFERRED")
    val MTP_STATUSES = setOf("PENDING", "APPROVED", "COMPLETED", "REJECTED")
    val PCPNDT_FORM_TYPES = setOf("F", "III")
    val PCPNDT_STATUSES = setOf("DRAFT", "SUBMITTED", "ACCEPTED")
    val NICU_LEVELS = setOf("SNCU", "NICU_LEVEL_II", "NICU_LEVEL_III")
    val NICU_STATUSES = setOf("ADMITTED", "DISCHARGED", "TRANSFERRED")
    val KMC_STATUSES = setOf("ACTIVE", "COMPLETED")
    val MCP_STATUSES = setOf("PENDING", "COMPLETED")
    val TRANSPORT_STATUSES = setOf("REQUESTED", "DISPATCHED", "COMPLETED")
    val IMNCI_STATUSES = setOf("COMPLETED", "REFERRED")
    val MALNUTRITION_GRADES = setOf("SAM", "MAM")
    val MALNUTRITION_STATUSES = setOf("ENROLLED", "FOLLOW_UP", "DISCHARGED")
    val UIP_STATUSES = setOf("DUE", "ADMINISTERED", "MISSED")
    val GROWTH_STATUSES = setOf("RECORDED")
    val PAEDIATRIC_DOSE_STATUSES = setOf("CHECKED", "OVERRIDDEN")
  }

  // --- High-risk pregnancy -------------------------------------------------
  @Transactional(readOnly = true)
  fun highRisk(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildHighRiskDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in HIGH_RISK_STATUSES) { "MATCHILD_HIGH_RISK_STATUS_INVALID" }
    return highRiskRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildHighRiskDto.from(it) }
  }

  @Transactional
  fun createHighRisk(
    hospitalId: UUID,
    req: MatChildHighRiskRequest,
  ): MatChildHighRiskDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("MATCHILD_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val riskLevel = req.riskLevel?.trim().orEmpty()
    require(riskLevel.isNotEmpty() && riskLevel.length <= 40) { "MATCHILD_HIGH_RISK_LEVEL_INVALID" }
    req.gravida?.let { require(it >= 0) { "MATCHILD_HIGH_RISK_GRAVIDA_INVALID" } }
    req.para?.let { require(it >= 0) { "MATCHILD_HIGH_RISK_PARA_INVALID" } }
    val saved =
      highRiskRepository.save(
        MatChildHighRiskPregnancy(
          hospitalId = hospitalId,
          patientId = patientId,
          gravida = req.gravida,
          para = req.para,
          riskFactors = req.riskFactors?.trim()?.ifEmpty { null },
          riskLevel = riskLevel,
          edd = req.edd,
          status = "ACTIVE",
        ),
      )
    return MatChildHighRiskDto.from(saved)
  }

  @Transactional
  fun updateHighRiskStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildHighRiskDto {
    val status = requireStatus(req.status, HIGH_RISK_STATUSES, "MATCHILD_HIGH_RISK_STATUS_INVALID")
    val record =
      highRiskRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_HIGH_RISK_NOT_FOUND")
    record.status = status
    return MatChildHighRiskDto.from(highRiskRepository.save(record))
  }

  // --- Partogram -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun partograms(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildPartogramDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PARTOGRAM_STATUSES) { "MATCHILD_PARTOGRAM_STATUS_INVALID" }
    return partogramRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildPartogramDto.from(it) }
  }

  @Transactional
  fun createPartogram(
    hospitalId: UUID,
    req: MatChildPartogramRequest,
  ): MatChildPartogramDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("MATCHILD_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    req.cervicalDilationCm?.let { require(it >= BigDecimal.ZERO && it <= BigDecimal.TEN) { "MATCHILD_PARTOGRAM_DILATION_INVALID" } }
    req.fetalHeartRate?.let { require(it > 0 && it <= 300) { "MATCHILD_PARTOGRAM_FHR_INVALID" } }
    val saved =
      partogramRepository.save(
        MatChildPartogram(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = req.admissionId,
          cervicalDilationCm = req.cervicalDilationCm,
          fetalHeartRate = req.fetalHeartRate,
          contractions =
            req.contractions
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          recordedAt = req.recordedAt ?: Instant.now(),
          status = "RECORDED",
        ),
      )
    return MatChildPartogramDto.from(saved)
  }

  @Transactional
  fun updatePartogramStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildPartogramDto {
    val status = requireStatus(req.status, PARTOGRAM_STATUSES, "MATCHILD_PARTOGRAM_STATUS_INVALID")
    val record =
      partogramRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_PARTOGRAM_NOT_FOUND")
    record.status = status
    return MatChildPartogramDto.from(partogramRepository.save(record))
  }

  // --- CTG -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun ctgRecords(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildCtgDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CTG_STATUSES) { "MATCHILD_CTG_STATUS_INVALID" }
    return ctgRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildCtgDto.from(it) }
  }

  @Transactional
  fun createCtg(
    hospitalId: UUID,
    req: MatChildCtgRequest,
  ): MatChildCtgDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("MATCHILD_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val category =
      req.category
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(category in CTG_CATEGORIES) { "MATCHILD_CTG_CATEGORY_INVALID" }
    val saved =
      ctgRepository.save(
        MatChildCtgRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          traceSummary = req.traceSummary?.trim()?.ifEmpty { null },
          category = category,
          status = "RECORDED",
          recordedAt = req.recordedAt ?: Instant.now(),
        ),
      )
    if (category == "CATEGORY_III") publishCtgEscalated(saved)
    return MatChildCtgDto.from(saved)
  }

  @Transactional
  fun updateCtgStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildCtgDto {
    val status = requireStatus(req.status, CTG_STATUSES, "MATCHILD_CTG_STATUS_INVALID")
    val record =
      ctgRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_CTG_NOT_FOUND")
    val previous = record.status
    record.status = status
    val saved = ctgRepository.save(record)
    if (status == "ESCALATED" && previous != "ESCALATED") publishCtgEscalated(saved)
    return MatChildCtgDto.from(saved)
  }

  private fun publishCtgEscalated(record: MatChildCtgRecord) {
    publish(
      eventType = "maternalchild.ctg_escalated",
      entityType = "ctg_record",
      entityId = record.id,
      hospitalId = record.hospitalId,
      payload =
        mapOf(
          "ctgRecordId" to record.id,
          "patientId" to record.patientId,
          "category" to record.category,
          "status" to record.status,
          "location" to "MATERNAL_CHILD",
        ),
    )
  }

  // --- Delivery ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun deliveries(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildDeliveryDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DELIVERY_STATUSES) { "MATCHILD_DELIVERY_STATUS_INVALID" }
    return deliveryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildDeliveryDto.from(it) }
  }

  @Transactional
  fun createDelivery(
    hospitalId: UUID,
    req: MatChildDeliveryRequest,
  ): MatChildDeliveryDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("MATCHILD_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val deliveryType =
      req.deliveryType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(deliveryType in DELIVERY_TYPES) { "MATCHILD_DELIVERY_TYPE_INVALID" }
    req.birthWeightG?.let { require(it > 0) { "MATCHILD_DELIVERY_BIRTH_WEIGHT_INVALID" } }
    val saved =
      deliveryRepository.save(
        MatChildDeliveryRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          deliveryType = deliveryType,
          outcome =
            req.outcome
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          babySex =
            req.babySex
              ?.trim()
              ?.take(20)
              ?.ifEmpty { null },
          birthWeightG = req.birthWeightG,
          deliveredAt = req.deliveredAt ?: Instant.now(),
          status = "COMPLETED",
        ),
      )
    publish(
      eventType = "maternalchild.delivery_recorded",
      entityType = "delivery_record",
      entityId = saved.id,
      hospitalId = saved.hospitalId,
      payload =
        mapOf(
          "deliveryId" to saved.id,
          "patientId" to saved.patientId,
          "deliveryType" to saved.deliveryType,
          "birthWeightG" to saved.birthWeightG,
          "status" to saved.status,
          "location" to "MATERNAL_CHILD",
        ),
    )
    return MatChildDeliveryDto.from(saved)
  }

  @Transactional
  fun updateDeliveryStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildDeliveryDto {
    val status = requireStatus(req.status, DELIVERY_STATUSES, "MATCHILD_DELIVERY_STATUS_INVALID")
    val record =
      deliveryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_DELIVERY_NOT_FOUND")
    record.status = status
    return MatChildDeliveryDto.from(deliveryRepository.save(record))
  }

  // --- MTP -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun mtpCases(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildMtpDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MTP_STATUSES) { "MATCHILD_MTP_STATUS_INVALID" }
    return mtpRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildMtpDto.from(it) }
  }

  @Transactional
  fun createMtp(
    hospitalId: UUID,
    req: MatChildMtpRequest,
  ): MatChildMtpDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("MATCHILD_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val weeks = req.gestationWeeks ?: throw IllegalArgumentException("MATCHILD_MTP_GESTATION_REQUIRED")
    require(weeks > 0) { "MATCHILD_MTP_GESTATION_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in MTP_STATUSES) { "MATCHILD_MTP_STATUS_INVALID" }
    var approvedBy: UUID? = null
    var approvedAt: Instant? = null
    if (status == "APPROVED") {
      approvedBy = req.approvedBy ?: throw IllegalArgumentException("MATCHILD_MTP_APPROVER_REQUIRED")
      approvedAt = Instant.now()
    }
    val saved =
      mtpRepository.save(
        MatChildMtpCase(
          hospitalId = hospitalId,
          patientId = patientId,
          gestationWeeks = weeks,
          approvalRef =
            req.approvalRef
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = status,
          approvedBy = approvedBy,
          approvedAt = approvedAt,
        ),
      )
    return MatChildMtpDto.from(saved)
  }

  @Transactional
  fun updateMtpStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildMtpDto {
    val status = requireStatus(req.status, MTP_STATUSES, "MATCHILD_MTP_STATUS_INVALID")
    val record =
      mtpRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_MTP_NOT_FOUND")
    if (status == "APPROVED") {
      val approver = req.approvedBy ?: throw IllegalArgumentException("MATCHILD_MTP_APPROVER_REQUIRED")
      record.approvedBy = approver
      record.approvedAt = record.approvedAt ?: Instant.now()
    } else {
      req.approvedBy?.let { record.approvedBy = it }
    }
    record.status = status
    return MatChildMtpDto.from(mtpRepository.save(record))
  }

  // --- PCPNDT --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun pcpndtForms(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildPcpndtDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PCPNDT_STATUSES) { "MATCHILD_PCPNDT_STATUS_INVALID" }
    return pcpndtRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildPcpndtDto.from(it) }
  }

  @Transactional
  fun createPcpndtForm(
    hospitalId: UUID,
    req: MatChildPcpndtRequest,
  ): MatChildPcpndtDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("MATCHILD_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val formType =
      req.formType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(formType in PCPNDT_FORM_TYPES) { "MATCHILD_PCPNDT_FORM_TYPE_INVALID" }
    val saved =
      pcpndtRepository.save(
        MatChildPcpndtForm(
          hospitalId = hospitalId,
          patientId = patientId,
          formType = formType,
          registrationNo =
            req.registrationNo
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          status = "DRAFT",
        ),
      )
    return MatChildPcpndtDto.from(saved)
  }

  @Transactional
  fun updatePcpndtStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildPcpndtDto {
    val status = requireStatus(req.status, PCPNDT_STATUSES, "MATCHILD_PCPNDT_STATUS_INVALID")
    val record =
      pcpndtRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_PCPNDT_NOT_FOUND")
    record.status = status
    if (status == "SUBMITTED") record.submittedAt = req.submittedAt ?: record.submittedAt ?: Instant.now()
    if (status == "ACCEPTED") record.submittedAt = record.submittedAt ?: req.submittedAt ?: Instant.now()
    return MatChildPcpndtDto.from(pcpndtRepository.save(record))
  }

  // --- NICU ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun nicuAdmissions(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildNicuDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in NICU_STATUSES) { "MATCHILD_NICU_STATUS_INVALID" }
    return nicuRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildNicuDto.from(it) }
  }

  @Transactional
  fun createNicuAdmission(
    hospitalId: UUID,
    req: MatChildNicuRequest,
  ): MatChildNicuDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val level =
      req.nicuLevel
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(level in NICU_LEVELS) { "MATCHILD_NICU_LEVEL_INVALID" }
    req.birthWeightG?.let { require(it > 0) { "MATCHILD_NICU_BIRTH_WEIGHT_INVALID" } }
    val saved =
      nicuRepository.save(
        MatChildNicuAdmission(
          hospitalId = hospitalId,
          patientId = req.patientId,
          babyName =
            req.babyName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          birthWeightG = req.birthWeightG,
          gestationWeeks = req.gestationWeeks,
          nicuLevel = level,
          status = "ADMITTED",
          admittedAt = req.admittedAt ?: Instant.now(),
        ),
      )
    publish(
      eventType = "maternalchild.nicu_admitted",
      entityType = "nicu_admission",
      entityId = saved.id,
      hospitalId = saved.hospitalId,
      payload =
        mapOf(
          "nicuAdmissionId" to saved.id,
          "patientId" to saved.patientId,
          "babyName" to saved.babyName,
          "nicuLevel" to saved.nicuLevel,
          "status" to saved.status,
          "location" to "MATERNAL_CHILD",
        ),
    )
    return MatChildNicuDto.from(saved)
  }

  @Transactional
  fun updateNicuStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildNicuDto {
    val status = requireStatus(req.status, NICU_STATUSES, "MATCHILD_NICU_STATUS_INVALID")
    val record =
      nicuRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_NICU_NOT_FOUND")
    record.status = status
    when (status) {
      "DISCHARGED", "TRANSFERRED" -> record.dischargedAt = req.dischargedAt ?: record.dischargedAt ?: Instant.now()
      else -> record.dischargedAt = null
    }
    return MatChildNicuDto.from(nicuRepository.save(record))
  }

  // --- KMC -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun kmcRecords(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildKmcDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in KMC_STATUSES) { "MATCHILD_KMC_STATUS_INVALID" }
    return kmcRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildKmcDto.from(it) }
  }

  @Transactional
  fun createKmc(
    hospitalId: UUID,
    req: MatChildKmcRequest,
  ): MatChildKmcDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    req.hoursPerDay?.let { require(it >= BigDecimal.ZERO && it <= BigDecimal.valueOf(24)) { "MATCHILD_KMC_HOURS_INVALID" } }
    val saved =
      kmcRepository.save(
        MatChildKmcRecord(
          hospitalId = hospitalId,
          patientId = req.patientId,
          motherName =
            req.motherName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          hoursPerDay = req.hoursPerDay,
          status = "ACTIVE",
          recordedAt = req.recordedAt ?: Instant.now(),
        ),
      )
    return MatChildKmcDto.from(saved)
  }

  @Transactional
  fun updateKmcStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildKmcDto {
    val status = requireStatus(req.status, KMC_STATUSES, "MATCHILD_KMC_STATUS_INVALID")
    val record =
      kmcRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_KMC_NOT_FOUND")
    record.status = status
    return MatChildKmcDto.from(kmcRepository.save(record))
  }

  // --- MCP card ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun mcpCards(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildMcpCardDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MCP_STATUSES) { "MATCHILD_MCP_STATUS_INVALID" }
    return mcpCardRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildMcpCardDto.from(it) }
  }

  @Transactional
  fun createMcpCard(
    hospitalId: UUID,
    req: MatChildMcpCardRequest,
  ): MatChildMcpCardDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("MATCHILD_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val milestone = req.milestone?.trim().orEmpty()
    require(milestone.isNotEmpty() && milestone.length <= 160) { "MATCHILD_MCP_MILESTONE_INVALID" }
    val completed = req.completed ?: false
    val saved =
      mcpCardRepository.save(
        MatChildMcpCardEntry(
          hospitalId = hospitalId,
          patientId = patientId,
          milestone = milestone,
          dueDate = req.dueDate,
          completed = completed,
          status = if (completed) "COMPLETED" else "PENDING",
        ),
      )
    return MatChildMcpCardDto.from(saved)
  }

  @Transactional
  fun updateMcpCardStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildMcpCardDto {
    val status = requireStatus(req.status, MCP_STATUSES, "MATCHILD_MCP_STATUS_INVALID")
    val record =
      mcpCardRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_MCP_NOT_FOUND")
    record.status = status
    record.completed = status == "COMPLETED"
    return MatChildMcpCardDto.from(mcpCardRepository.save(record))
  }

  // --- Referral transport --------------------------------------------------
  @Transactional(readOnly = true)
  fun referralTransport(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildReferralTransportDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TRANSPORT_STATUSES) { "MATCHILD_TRANSPORT_STATUS_INVALID" }
    return referralTransportRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildReferralTransportDto.from(it) }
  }

  @Transactional
  fun createReferralTransport(
    hospitalId: UUID,
    req: MatChildReferralTransportRequest,
  ): MatChildReferralTransportDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val toFacility = req.toFacility?.trim().orEmpty()
    require(toFacility.isNotEmpty() && toFacility.length <= 200) { "MATCHILD_TRANSPORT_TO_FACILITY_INVALID" }
    val saved =
      referralTransportRepository.save(
        MatChildReferralTransport(
          hospitalId = hospitalId,
          patientId = req.patientId,
          fromFacility =
            req.fromFacility
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          toFacility = toFacility,
          reason = req.reason?.trim()?.ifEmpty { null },
          status = "REQUESTED",
        ),
      )
    return MatChildReferralTransportDto.from(saved)
  }

  @Transactional
  fun updateReferralTransportStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildReferralTransportDto {
    val status = requireStatus(req.status, TRANSPORT_STATUSES, "MATCHILD_TRANSPORT_STATUS_INVALID")
    val record =
      referralTransportRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_TRANSPORT_NOT_FOUND")
    record.status = status
    if (status == "DISPATCHED" || status == "COMPLETED") {
      record.dispatchedAt = req.dispatchedAt ?: record.dispatchedAt ?: Instant.now()
    }
    return MatChildReferralTransportDto.from(referralTransportRepository.save(record))
  }

  // --- IMNCI ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun imnciAssessments(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildImnciDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in IMNCI_STATUSES) { "MATCHILD_IMNCI_STATUS_INVALID" }
    return imnciRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildImnciDto.from(it) }
  }

  @Transactional
  fun createImnci(
    hospitalId: UUID,
    req: MatChildImnciRequest,
  ): MatChildImnciDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("MATCHILD_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    req.ageMonths?.let { require(it >= 0) { "MATCHILD_IMNCI_AGE_INVALID" } }
    val saved =
      imnciRepository.save(
        MatChildImnciAssessment(
          hospitalId = hospitalId,
          patientId = patientId,
          ageMonths = req.ageMonths,
          dangerSigns = req.dangerSigns?.trim()?.ifEmpty { null },
          classification =
            req.classification
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = "COMPLETED",
          assessedAt = req.assessedAt ?: Instant.now(),
        ),
      )
    return MatChildImnciDto.from(saved)
  }

  @Transactional
  fun updateImnciStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildImnciDto {
    val status = requireStatus(req.status, IMNCI_STATUSES, "MATCHILD_IMNCI_STATUS_INVALID")
    val record =
      imnciRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_IMNCI_NOT_FOUND")
    record.status = status
    return MatChildImnciDto.from(imnciRepository.save(record))
  }

  // --- Malnutrition --------------------------------------------------------
  @Transactional(readOnly = true)
  fun malnutrition(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildMalnutritionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MALNUTRITION_STATUSES) { "MATCHILD_MALNUTRITION_STATUS_INVALID" }
    return malnutritionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildMalnutritionDto.from(it) }
  }

  @Transactional
  fun createMalnutrition(
    hospitalId: UUID,
    req: MatChildMalnutritionRequest,
  ): MatChildMalnutritionDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("MATCHILD_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val grade =
      req.grade
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(grade in MALNUTRITION_GRADES) { "MATCHILD_MALNUTRITION_GRADE_INVALID" }
    val saved =
      malnutritionRepository.save(
        MatChildMalnutritionRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          weightForHeight =
            req.weightForHeight
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          grade = grade,
          status = "ENROLLED",
        ),
      )
    return MatChildMalnutritionDto.from(saved)
  }

  @Transactional
  fun updateMalnutritionStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildMalnutritionDto {
    val status = requireStatus(req.status, MALNUTRITION_STATUSES, "MATCHILD_MALNUTRITION_STATUS_INVALID")
    val record =
      malnutritionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_MALNUTRITION_NOT_FOUND")
    record.status = status
    return MatChildMalnutritionDto.from(malnutritionRepository.save(record))
  }

  // --- UIP immunization ----------------------------------------------------
  @Transactional(readOnly = true)
  fun uipImmunizations(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildUipDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in UIP_STATUSES) { "MATCHILD_UIP_STATUS_INVALID" }
    return uipRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildUipDto.from(it) }
  }

  @Transactional
  fun createUipImmunization(
    hospitalId: UUID,
    req: MatChildUipRequest,
  ): MatChildUipDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("MATCHILD_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val vaccineCode = req.vaccineCode?.trim().orEmpty()
    require(vaccineCode.isNotEmpty() && vaccineCode.length <= 60) { "MATCHILD_UIP_VACCINE_INVALID" }
    val doseNumber = req.doseNumber ?: throw IllegalArgumentException("MATCHILD_UIP_DOSE_REQUIRED")
    require(doseNumber > 0) { "MATCHILD_UIP_DOSE_INVALID" }
    val saved =
      uipRepository.save(
        MatChildUipImmunization(
          hospitalId = hospitalId,
          patientId = patientId,
          vaccineCode = vaccineCode,
          doseNumber = doseNumber,
          aefi = req.aefi ?: false,
          status = "DUE",
        ),
      )
    if (saved.aefi) publishAefiReported(saved)
    return MatChildUipDto.from(saved)
  }

  @Transactional
  fun updateUipStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildUipDto {
    val status = requireStatus(req.status, UIP_STATUSES, "MATCHILD_UIP_STATUS_INVALID")
    val record =
      uipRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_UIP_NOT_FOUND")
    record.status = status
    if (status == "ADMINISTERED") record.administeredAt = req.administeredAt ?: record.administeredAt ?: Instant.now()
    return MatChildUipDto.from(uipRepository.save(record))
  }

  private fun publishAefiReported(record: MatChildUipImmunization) {
    publish(
      eventType = "maternalchild.aefi_reported",
      entityType = "uip_immunization",
      entityId = record.id,
      hospitalId = record.hospitalId,
      payload =
        mapOf(
          "immunizationId" to record.id,
          "patientId" to record.patientId,
          "vaccineCode" to record.vaccineCode,
          "doseNumber" to record.doseNumber,
          "aefi" to record.aefi,
          "status" to record.status,
          "location" to "MATERNAL_CHILD",
        ),
    )
  }

  // --- Growth chart --------------------------------------------------------
  @Transactional(readOnly = true)
  fun growthEntries(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildGrowthDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in GROWTH_STATUSES) { "MATCHILD_GROWTH_STATUS_INVALID" }
    return growthRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildGrowthDto.from(it) }
  }

  @Transactional
  fun createGrowthEntry(
    hospitalId: UUID,
    req: MatChildGrowthRequest,
  ): MatChildGrowthDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("MATCHILD_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val ageMonths = req.ageMonths ?: throw IllegalArgumentException("MATCHILD_GROWTH_AGE_REQUIRED")
    require(ageMonths >= 0) { "MATCHILD_GROWTH_AGE_INVALID" }
    val weightKg = req.weightKg ?: throw IllegalArgumentException("MATCHILD_GROWTH_WEIGHT_REQUIRED")
    require(weightKg > BigDecimal.ZERO) { "MATCHILD_GROWTH_WEIGHT_INVALID" }
    req.heightCm?.let { require(it > BigDecimal.ZERO) { "MATCHILD_GROWTH_HEIGHT_INVALID" } }
    val saved =
      growthRepository.save(
        MatChildGrowthChartEntry(
          hospitalId = hospitalId,
          patientId = patientId,
          ageMonths = ageMonths,
          weightKg = weightKg,
          heightCm = req.heightCm,
          status = "RECORDED",
          recordedAt = req.recordedAt ?: Instant.now(),
        ),
      )
    return MatChildGrowthDto.from(saved)
  }

  @Transactional
  fun updateGrowthStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildGrowthDto {
    val status = requireStatus(req.status, GROWTH_STATUSES, "MATCHILD_GROWTH_STATUS_INVALID")
    val record =
      growthRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_GROWTH_NOT_FOUND")
    record.status = status
    return MatChildGrowthDto.from(growthRepository.save(record))
  }

  // --- Paediatric dose check -----------------------------------------------
  @Transactional(readOnly = true)
  fun paediatricDoseChecks(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<MatChildPaediatricDoseDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PAEDIATRIC_DOSE_STATUSES) { "MATCHILD_DOSE_STATUS_INVALID" }
    return paediatricDoseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { MatChildPaediatricDoseDto.from(it) }
  }

  @Transactional
  fun createPaediatricDoseCheck(
    hospitalId: UUID,
    req: MatChildPaediatricDoseRequest,
  ): MatChildPaediatricDoseDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("MATCHILD_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val drugName = req.drugName?.trim().orEmpty()
    require(drugName.isNotEmpty() && drugName.length <= 200) { "MATCHILD_DOSE_DRUG_INVALID" }
    val weightKg = req.weightKg ?: throw IllegalArgumentException("MATCHILD_DOSE_WEIGHT_REQUIRED")
    require(weightKg > BigDecimal.ZERO) { "MATCHILD_DOSE_WEIGHT_INVALID" }
    val saved =
      paediatricDoseRepository.save(
        MatChildPaediatricDoseCheck(
          hospitalId = hospitalId,
          patientId = patientId,
          drugName = drugName,
          weightKg = weightKg,
          calculatedDose =
            req.calculatedDose
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "CHECKED",
          checkedAt = req.checkedAt ?: Instant.now(),
        ),
      )
    return MatChildPaediatricDoseDto.from(saved)
  }

  @Transactional
  fun updatePaediatricDoseStatus(
    id: UUID,
    hospitalId: UUID,
    req: MatChildStatusRequest,
  ): MatChildPaediatricDoseDto {
    val status = requireStatus(req.status, PAEDIATRIC_DOSE_STATUSES, "MATCHILD_DOSE_STATUS_INVALID")
    val record =
      paediatricDoseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MATCHILD_DOSE_NOT_FOUND")
    record.status = status
    return MatChildPaediatricDoseDto.from(paediatricDoseRepository.save(record))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val highRisk = highRiskRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val partograms = partogramRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val ctg = ctgRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val deliveries = deliveryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val mtp = mtpRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val pcpndt = pcpndtRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val nicu = nicuRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val kmc = kmcRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val mcp = mcpCardRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val transport = referralTransportRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val imnci = imnciRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val malnutrition = malnutritionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val uip = uipRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val growth = growthRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val doseChecks = paediatricDoseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeHighRisk" to highRisk.count { it.status == "ACTIVE" },
      "recordedPartograms" to partograms.size,
      "ctgCategoryIII" to ctg.count { it.category == "CATEGORY_III" },
      "deliveriesCompleted" to deliveries.count { it.status == "COMPLETED" },
      "pendingMtp" to mtp.count { it.status == "PENDING" },
      "pcpndtSubmitted" to pcpndt.count { it.status == "SUBMITTED" || it.status == "ACCEPTED" },
      "nicuAdmitted" to nicu.count { it.status == "ADMITTED" },
      "kmcActive" to kmc.count { it.status == "ACTIVE" },
      "mcpPending" to mcp.count { it.status == "PENDING" },
      "transportRequested" to transport.count { it.status == "REQUESTED" },
      "imnciReferred" to imnci.count { it.status == "REFERRED" },
      "malnutritionEnrolled" to malnutrition.count { it.status == "ENROLLED" },
      "uipDue" to uip.count { it.status == "DUE" },
      "growthEntries" to growth.size,
      "doseChecks" to doseChecks.size,
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun requireStatus(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String {
    val status = value?.trim()?.uppercase().orEmpty()
    require(status in allowed) { code }
    return status
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "maternalchild",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("MATCHILD_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "MATCHILD_PATIENT_NOT_FOUND" }
    return patient
  }
}
