package com.squamed.core.infectionops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.infectionops.api.AmrCreateDto
import com.squamed.core.infectionops.api.AmrStatusDto
import com.squamed.core.infectionops.api.AmrView
import com.squamed.core.infectionops.api.BmwCreateDto
import com.squamed.core.infectionops.api.BmwStatusDto
import com.squamed.core.infectionops.api.BmwView
import com.squamed.core.infectionops.api.DisinfectionAuditCreateDto
import com.squamed.core.infectionops.api.DisinfectionAuditStatusDto
import com.squamed.core.infectionops.api.DisinfectionAuditView
import com.squamed.core.infectionops.api.HaiCreateDto
import com.squamed.core.infectionops.api.HaiStatusDto
import com.squamed.core.infectionops.api.HaiView
import com.squamed.core.infectionops.api.InfectionOpsSummaryView
import com.squamed.core.infectionops.api.IsolationCreateDto
import com.squamed.core.infectionops.api.IsolationStatusDto
import com.squamed.core.infectionops.api.IsolationView
import com.squamed.core.infectionops.api.NeedleStickCreateDto
import com.squamed.core.infectionops.api.NeedleStickStatusDto
import com.squamed.core.infectionops.api.NeedleStickView
import com.squamed.core.infectionops.domain.InfectionOpsAmr
import com.squamed.core.infectionops.domain.InfectionOpsBmw
import com.squamed.core.infectionops.domain.InfectionOpsDisinfectionAudit
import com.squamed.core.infectionops.domain.InfectionOpsHai
import com.squamed.core.infectionops.domain.InfectionOpsIsolation
import com.squamed.core.infectionops.domain.InfectionOpsNeedleStick
import com.squamed.core.infectionops.repository.InfectionOpsAmrRepository
import com.squamed.core.infectionops.repository.InfectionOpsBmwRepository
import com.squamed.core.infectionops.repository.InfectionOpsDisinfectionAuditRepository
import com.squamed.core.infectionops.repository.InfectionOpsHaiRepository
import com.squamed.core.infectionops.repository.InfectionOpsIsolationRepository
import com.squamed.core.infectionops.repository.InfectionOpsNeedleStickRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class InfectionOpsService(
  private val haiRepository: InfectionOpsHaiRepository,
  private val isolationRepository: InfectionOpsIsolationRepository,
  private val amrRepository: InfectionOpsAmrRepository,
  private val bmwRepository: InfectionOpsBmwRepository,
  private val needleStickRepository: InfectionOpsNeedleStickRepository,
  private val auditRepository: InfectionOpsDisinfectionAuditRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  // -- HAI surveillance --

  @Transactional(readOnly = true)
  fun listHai(
    status: String?,
    patientId: UUID?,
    infectionType: String?,
    hospitalId: UUID?,
  ): List<HaiView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in HAI_STATUSES) {
      throw IllegalArgumentException("INFECTIONOPS_HAI_STATUS_INVALID")
    }
    val normalizedType = norm(infectionType)
    if (normalizedType != null && normalizedType !in HAI_TYPES) {
      throw IllegalArgumentException("INFECTIONOPS_HAI_TYPE_INVALID")
    }
    return haiRepository.search(hospitalId, patientId, normalizedStatus, normalizedType).map { HaiView.from(it) }
  }

  @Transactional
  fun createHai(
    dto: HaiCreateDto,
    actorId: UUID,
  ): HaiView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("INFECTIONOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("INFECTIONOPS_PATIENT_REQUIRED")
    val infectionType = norm(dto.infectionType) ?: throw IllegalArgumentException("INFECTIONOPS_HAI_TYPE_REQUIRED")
    if (infectionType !in HAI_TYPES) throw IllegalArgumentException("INFECTIONOPS_HAI_TYPE_INVALID")
    val status = norm(dto.status) ?: "SUSPECTED"
    if (status !in HAI_STATUSES) throw IllegalArgumentException("INFECTIONOPS_HAI_STATUS_INVALID")
    val row =
      haiRepository.save(
        InfectionOpsHai(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          infectionType = infectionType,
          organism = dto.organism?.trim()?.ifEmpty { null },
          specimenDate = dto.specimenDate ?: LocalDate.now(),
          status = status,
          isolationRequired = dto.isolationRequired ?: false,
          reportedBy = dto.reportedBy ?: actorId,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    if (row.status == "CONFIRMED") publishHaiConfirmed(row)
    return HaiView.from(row)
  }

  @Transactional
  fun updateHaiStatus(
    id: UUID,
    dto: HaiStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): HaiView {
    val row = haiRepository.findById(id).orElseThrow { IllegalArgumentException("INFECTIONOPS_HAI_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("INFECTIONOPS_HAI_STATUS_REQUIRED")
    if (status !in HAI_STATUSES) throw IllegalArgumentException("INFECTIONOPS_HAI_STATUS_INVALID")
    val previous = row.status
    row.status = status
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    val saved = haiRepository.save(row)
    if (saved.status == "CONFIRMED" && previous != "CONFIRMED") publishHaiConfirmed(saved)
    return HaiView.from(saved)
  }

  private fun publishHaiConfirmed(row: InfectionOpsHai) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "infectionops.hai_confirmed",
        occurredAt = Instant.now(),
        source = "infection-ops-service",
        entityType = "hai_surveillance",
        entityId = row.id,
        hospitalId = row.hospitalId,
        payload =
          mapOf(
            "haiId" to row.id,
            "patientId" to row.patientId,
            "infectionType" to row.infectionType,
            "organism" to row.organism,
            "specimenDate" to row.specimenDate.toString(),
            "isolationRequired" to row.isolationRequired,
            "location" to "INFECTION_CONTROL",
          ),
      ),
    )
  }

  // -- isolation precautions --

  @Transactional(readOnly = true)
  fun listIsolation(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<IsolationView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in ISOLATION_STATUSES) {
      throw IllegalArgumentException("INFECTIONOPS_ISOLATION_STATUS_INVALID")
    }
    return isolationRepository.search(hospitalId, patientId, normalizedStatus).map { IsolationView.from(it) }
  }

  @Transactional
  fun createIsolation(
    dto: IsolationCreateDto,
    actorId: UUID,
  ): IsolationView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("INFECTIONOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("INFECTIONOPS_PATIENT_REQUIRED")
    val precautionType = norm(dto.precautionType) ?: throw IllegalArgumentException("INFECTIONOPS_PRECAUTION_TYPE_REQUIRED")
    if (precautionType !in PRECAUTION_TYPES) throw IllegalArgumentException("INFECTIONOPS_PRECAUTION_TYPE_INVALID")
    val startDate = dto.startDate ?: LocalDate.now()
    dto.endDate?.let {
      if (it.isBefore(startDate)) throw IllegalArgumentException("INFECTIONOPS_ISOLATION_DATES_INVALID")
    }
    val row =
      isolationRepository.save(
        InfectionOpsIsolation(
          hospitalId = hospitalId,
          patientId = patientId,
          precautionType = precautionType,
          reason = dto.reason?.trim()?.ifEmpty { null },
          startDate = startDate,
          endDate = dto.endDate,
          roomOrBed = dto.roomOrBed?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return IsolationView.from(row)
  }

  @Transactional
  fun updateIsolationStatus(
    id: UUID,
    dto: IsolationStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): IsolationView {
    val row = isolationRepository.findById(id).orElseThrow { IllegalArgumentException("INFECTIONOPS_ISOLATION_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("INFECTIONOPS_ISOLATION_STATUS_REQUIRED")
    if (status !in ISOLATION_STATUSES) throw IllegalArgumentException("INFECTIONOPS_ISOLATION_STATUS_INVALID")
    row.status = status
    if (status == "DISCONTINUED") {
      val endDate = dto.endDate ?: row.endDate ?: LocalDate.now()
      if (endDate.isBefore(row.startDate)) throw IllegalArgumentException("INFECTIONOPS_ISOLATION_DATES_INVALID")
      row.endDate = endDate
    } else if (dto.endDate != null) {
      if (dto.endDate.isBefore(row.startDate)) throw IllegalArgumentException("INFECTIONOPS_ISOLATION_DATES_INVALID")
      row.endDate = dto.endDate
    }
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return IsolationView.from(isolationRepository.save(row))
  }

  // -- AMR stewardship --

  @Transactional(readOnly = true)
  fun listAmr(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<AmrView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in AMR_STATUSES) {
      throw IllegalArgumentException("INFECTIONOPS_AMR_STATUS_INVALID")
    }
    return amrRepository.search(hospitalId, patientId, normalizedStatus).map { AmrView.from(it) }
  }

  @Transactional
  fun createAmr(
    dto: AmrCreateDto,
    actorId: UUID,
  ): AmrView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("INFECTIONOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("INFECTIONOPS_PATIENT_REQUIRED")
    val antibioticName =
      dto.antibioticName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("INFECTIONOPS_ANTIBIOTIC_REQUIRED")
    val status = norm(dto.status) ?: "REVIEW"
    if (status !in AMR_STATUSES) throw IllegalArgumentException("INFECTIONOPS_AMR_STATUS_INVALID")
    dto.durationDays?.let {
      if (it !in 1..365) throw IllegalArgumentException("INFECTIONOPS_DURATION_INVALID")
    }
    val row =
      amrRepository.save(
        InfectionOpsAmr(
          hospitalId = hospitalId,
          patientId = patientId,
          antibioticName = antibioticName,
          indication = dto.indication?.trim()?.ifEmpty { null },
          cultureSent = dto.cultureSent ?: false,
          deEscalationPlanned = dto.deEscalationPlanned ?: false,
          durationDays = dto.durationDays,
          status = status,
          reviewedBy = dto.reviewedBy,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return AmrView.from(row)
  }

  @Transactional
  fun updateAmrStatus(
    id: UUID,
    dto: AmrStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AmrView {
    val row = amrRepository.findById(id).orElseThrow { IllegalArgumentException("INFECTIONOPS_AMR_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("INFECTIONOPS_AMR_STATUS_REQUIRED")
    if (status !in AMR_STATUSES) throw IllegalArgumentException("INFECTIONOPS_AMR_STATUS_INVALID")
    row.status = status
    if (dto.reviewedBy != null) {
      row.reviewedBy = dto.reviewedBy
    } else if (status != "REVIEW" && row.reviewedBy == null) {
      row.reviewedBy = actorId
    }
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return AmrView.from(amrRepository.save(row))
  }

  // -- biomedical waste --

  @Transactional(readOnly = true)
  fun listBmw(
    status: String?,
    category: String?,
    from: LocalDate?,
    to: LocalDate?,
    hospitalId: UUID?,
  ): List<BmwView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in BMW_STATUSES) {
      throw IllegalArgumentException("INFECTIONOPS_BMW_STATUS_INVALID")
    }
    val normalizedCategory = norm(category)
    if (normalizedCategory != null && normalizedCategory !in BMW_CATEGORIES) {
      throw IllegalArgumentException("INFECTIONOPS_BMW_CATEGORY_INVALID")
    }
    if (from != null && to != null && to.isBefore(from)) throw IllegalArgumentException("INFECTIONOPS_DATE_RANGE_INVALID")
    return bmwRepository.search(hospitalId, normalizedStatus, normalizedCategory, from, to).map { BmwView.from(it) }
  }

  @Transactional
  fun createBmw(
    dto: BmwCreateDto,
    actorId: UUID,
  ): BmwView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("INFECTIONOPS_HOSPITAL_REQUIRED")
    val category = norm(dto.category) ?: throw IllegalArgumentException("INFECTIONOPS_BMW_CATEGORY_REQUIRED")
    if (category !in BMW_CATEGORIES) throw IllegalArgumentException("INFECTIONOPS_BMW_CATEGORY_INVALID")
    val weightKg = dto.weightKg ?: throw IllegalArgumentException("INFECTIONOPS_BMW_WEIGHT_REQUIRED")
    if (weightKg <= 0.0) throw IllegalArgumentException("INFECTIONOPS_BMW_WEIGHT_INVALID")
    dto.bagsCount?.let {
      if (it < 0) throw IllegalArgumentException("INFECTIONOPS_BMW_BAGS_INVALID")
    }
    val status = norm(dto.status) ?: "COLLECTED"
    if (status !in BMW_STATUSES) throw IllegalArgumentException("INFECTIONOPS_BMW_STATUS_INVALID")
    val row =
      bmwRepository.save(
        InfectionOpsBmw(
          hospitalId = hospitalId,
          category = category,
          weightKg = weightKg,
          bagsCount = dto.bagsCount,
          collectedAt = dto.collectedAt ?: LocalDate.now(),
          vendorName = dto.vendorName?.trim()?.ifEmpty { null },
          manifestNumber = dto.manifestNumber?.trim()?.ifEmpty { null },
          status = status,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return BmwView.from(row)
  }

  @Transactional
  fun updateBmwStatus(
    id: UUID,
    dto: BmwStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): BmwView {
    val row = bmwRepository.findById(id).orElseThrow { IllegalArgumentException("INFECTIONOPS_BMW_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("INFECTIONOPS_BMW_STATUS_REQUIRED")
    if (status !in BMW_STATUSES) throw IllegalArgumentException("INFECTIONOPS_BMW_STATUS_INVALID")
    row.status = status
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return BmwView.from(bmwRepository.save(row))
  }

  // -- needle-stick exposures --

  @Transactional(readOnly = true)
  fun listNeedleStick(
    status: String?,
    department: String?,
    hospitalId: UUID?,
  ): List<NeedleStickView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in EXPOSURE_STATUSES) {
      throw IllegalArgumentException("INFECTIONOPS_EXPOSURE_STATUS_INVALID")
    }
    val normalizedDepartment = department?.trim()?.ifEmpty { null }
    return needleStickRepository.search(hospitalId, normalizedStatus, normalizedDepartment).map { NeedleStickView.from(it) }
  }

  @Transactional
  fun createNeedleStick(
    dto: NeedleStickCreateDto,
    actorId: UUID,
  ): NeedleStickView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("INFECTIONOPS_HOSPITAL_REQUIRED")
    val staffName = dto.staffName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("INFECTIONOPS_STAFF_NAME_REQUIRED")
    val exposureDate = dto.exposureDate ?: LocalDate.now()
    dto.followUpDate?.let {
      if (it.isBefore(exposureDate)) throw IllegalArgumentException("INFECTIONOPS_EXPOSURE_DATES_INVALID")
    }
    val status = norm(dto.status) ?: "REPORTED"
    if (status !in EXPOSURE_STATUSES) throw IllegalArgumentException("INFECTIONOPS_EXPOSURE_STATUS_INVALID")
    val row =
      needleStickRepository.save(
        InfectionOpsNeedleStick(
          hospitalId = hospitalId,
          staffName = staffName,
          department = dto.department?.trim()?.ifEmpty { null },
          exposureDate = exposureDate,
          sourcePatientId = dto.sourcePatientId,
          injuryType = dto.injuryType?.trim()?.ifEmpty { null },
          pepStarted = dto.pepStarted ?: false,
          status = status,
          followUpDate = dto.followUpDate,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "infectionops.exposure_reported",
        occurredAt = Instant.now(),
        source = "infection-ops-service",
        entityType = "needle_stick_exposure",
        entityId = row.id,
        hospitalId = row.hospitalId,
        payload =
          mapOf(
            "exposureId" to row.id,
            "staffName" to row.staffName,
            "department" to row.department,
            "exposureDate" to row.exposureDate.toString(),
            "pepStarted" to row.pepStarted,
            "location" to "INFECTION_CONTROL",
          ),
      ),
    )
    return NeedleStickView.from(row)
  }

  @Transactional
  fun updateNeedleStickStatus(
    id: UUID,
    dto: NeedleStickStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): NeedleStickView {
    val row = needleStickRepository.findById(id).orElseThrow { IllegalArgumentException("INFECTIONOPS_EXPOSURE_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("INFECTIONOPS_EXPOSURE_STATUS_REQUIRED")
    if (status !in EXPOSURE_STATUSES) throw IllegalArgumentException("INFECTIONOPS_EXPOSURE_STATUS_INVALID")
    dto.followUpDate?.let {
      if (it.isBefore(row.exposureDate)) throw IllegalArgumentException("INFECTIONOPS_EXPOSURE_DATES_INVALID")
      row.followUpDate = it
    }
    row.status = status
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return NeedleStickView.from(needleStickRepository.save(row))
  }

  // -- disinfection audits --

  @Transactional(readOnly = true)
  fun listAudits(
    status: String?,
    area: String?,
    hospitalId: UUID?,
  ): List<DisinfectionAuditView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in AUDIT_STATUSES) {
      throw IllegalArgumentException("INFECTIONOPS_AUDIT_STATUS_INVALID")
    }
    val normalizedArea = area?.trim()?.ifEmpty { null }
    return auditRepository.search(hospitalId, normalizedStatus, normalizedArea).map { DisinfectionAuditView.from(it) }
  }

  @Transactional
  fun createAudit(
    dto: DisinfectionAuditCreateDto,
    actorId: UUID,
  ): DisinfectionAuditView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("INFECTIONOPS_HOSPITAL_REQUIRED")
    val area = dto.area?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("INFECTIONOPS_AREA_REQUIRED")
    val status = norm(dto.status) ?: "REVIEW"
    if (status !in AUDIT_STATUSES) throw IllegalArgumentException("INFECTIONOPS_AUDIT_STATUS_INVALID")
    dto.score?.let {
      if (it < 0.0 || it > 100.0) throw IllegalArgumentException("INFECTIONOPS_AUDIT_SCORE_INVALID")
    }
    val row =
      auditRepository.save(
        InfectionOpsDisinfectionAudit(
          hospitalId = hospitalId,
          area = area,
          auditDate = dto.auditDate ?: LocalDate.now(),
          score = dto.score,
          checklist = dto.checklist,
          status = status,
          correctiveAction = dto.correctiveAction?.trim()?.ifEmpty { null },
          auditedBy = dto.auditedBy ?: actorId,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return DisinfectionAuditView.from(row)
  }

  @Transactional
  fun updateAuditStatus(
    id: UUID,
    dto: DisinfectionAuditStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DisinfectionAuditView {
    val row = auditRepository.findById(id).orElseThrow { IllegalArgumentException("INFECTIONOPS_AUDIT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("INFECTIONOPS_AUDIT_STATUS_REQUIRED")
    if (status !in AUDIT_STATUSES) throw IllegalArgumentException("INFECTIONOPS_AUDIT_STATUS_INVALID")
    row.status = status
    dto.correctiveAction
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.correctiveAction = it }
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return DisinfectionAuditView.from(auditRepository.save(row))
  }

  // -- summary --

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): InfectionOpsSummaryView =
    InfectionOpsSummaryView(
      confirmedHai = haiRepository.countConfirmed(hospitalId),
      activeIsolations = isolationRepository.countActive(hospitalId),
      openAmrReviews = amrRepository.countOpenReviews(hospitalId),
      bmwWeightTotal = bmwRepository.sumWeightKg(hospitalId),
      openNeedleStick = needleStickRepository.countOpen(hospitalId),
      failedAudits = auditRepository.countFailed(hospitalId),
    )

  private fun norm(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  companion object {
    val HAI_TYPES = setOf("CAUTI", "CLABSI", "VAP", "SSI", "OTHER")
    val HAI_STATUSES = setOf("SUSPECTED", "CONFIRMED", "RULED_OUT")
    val PRECAUTION_TYPES = setOf("CONTACT", "DROPLET", "AIRBORNE", "PROTECTIVE")
    val ISOLATION_STATUSES = setOf("ACTIVE", "DISCONTINUED")
    val AMR_STATUSES = setOf("REVIEW", "APPROVED", "STOPPED", "COMPLETED")
    val BMW_CATEGORIES = setOf("YELLOW", "RED", "BLUE", "WHITE")
    val BMW_STATUSES = setOf("COLLECTED", "STORED", "HANDED_OVER", "DISPOSED")
    val EXPOSURE_STATUSES = setOf("REPORTED", "UNDER_FOLLOWUP", "CLOSED")
    val AUDIT_STATUSES = setOf("PASS", "FAIL", "REVIEW")
  }
}
