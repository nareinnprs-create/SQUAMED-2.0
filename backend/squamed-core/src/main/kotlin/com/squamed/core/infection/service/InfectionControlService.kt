package com.squamed.core.infection.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.infection.api.HaiCreateDto
import com.squamed.core.infection.api.HaiView
import com.squamed.core.infection.api.IsolationCreateDto
import com.squamed.core.infection.api.IsolationEndDto
import com.squamed.core.infection.api.IsolationView
import com.squamed.core.infection.api.StewardshipCreateDto
import com.squamed.core.infection.api.StewardshipReviewDto
import com.squamed.core.infection.api.StewardshipView
import com.squamed.core.infection.domain.AntibioticStewardship
import com.squamed.core.infection.domain.HaiSurveillance
import com.squamed.core.infection.domain.IsolationManagement
import com.squamed.core.infection.repository.AntibioticStewardshipRepository
import com.squamed.core.infection.repository.HaiSurveillanceRepository
import com.squamed.core.infection.repository.IsolationManagementRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID

@Service
class InfectionControlService(
  private val haiRepository: HaiSurveillanceRepository,
  private val isolationRepository: IsolationManagementRepository,
  private val stewardshipRepository: AntibioticStewardshipRepository,
) {
  @Transactional
  fun createHai(
    dto: HaiCreateDto,
    actorId: UUID,
  ): HaiView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("IPC_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("IPC_PATIENT_REQUIRED")
    val infectionType =
      dto.infectionType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("IPC_INFECTION_TYPE_REQUIRED")
    val row =
      haiRepository.save(
        HaiSurveillance(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          infectionType = infectionType,
          site = dto.site?.trim()?.ifEmpty { null },
          organism = dto.organism?.trim()?.ifEmpty { null },
          multidrugResistant = dto.multidrugResistant ?: false,
          deviceAssociated = dto.deviceAssociated ?: false,
          deviceType = dto.deviceType?.trim()?.ifEmpty { null },
          identifiedOn = dto.identifiedOn ?: LocalDate.now(),
          isolationRequired = dto.isolationRequired ?: false,
          notes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return HaiView.from(row)
  }

  @Transactional(readOnly = true)
  fun listHai(
    status: String?,
    hospitalId: UUID?,
  ): List<HaiView> {
    val normalized = status?.trim()?.lowercase()?.ifEmpty { null }
    if (normalized != null && normalized !in ACTIVE_STATUSES) throw IllegalArgumentException("IPC_STATUS_INVALID")
    return haiRepository.search(hospitalId, normalized).map { HaiView.from(it) }
  }

  @Transactional
  fun resolveHai(
    id: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): HaiView {
    val row = haiRepository.findById(id).orElseThrow { IllegalArgumentException("IPC_HAI_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.status == "resolved") throw IllegalStateException("IPC_HAI_ALREADY_RESOLVED")
    row.status = "resolved"
    row.resolvedOn = LocalDate.now()
    row.updatedBy = actorId
    return HaiView.from(haiRepository.save(row))
  }

  @Transactional
  fun createIsolation(
    dto: IsolationCreateDto,
    actorId: UUID,
  ): IsolationView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("IPC_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("IPC_PATIENT_REQUIRED")
    val type =
      dto.isolationType
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("IPC_ISOLATION_TYPE_REQUIRED")
    if (type !in ISOLATION_TYPES) throw IllegalArgumentException("IPC_INVALID_ISOLATION_TYPE")
    val row =
      isolationRepository.save(
        IsolationManagement(
          hospitalId = hospitalId,
          patientId = patientId,
          admissionId = dto.admissionId,
          isolationType = type,
          reason = dto.reason?.trim()?.ifEmpty { null },
          startDate = dto.startDate ?: LocalDate.now(),
          bedLabel = dto.bedLabel?.trim()?.ifEmpty { null },
          precautions = dto.precautions?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return IsolationView.from(row)
  }

  @Transactional(readOnly = true)
  fun listIsolation(
    status: String?,
    hospitalId: UUID?,
  ): List<IsolationView> {
    val normalized = status?.trim()?.lowercase()?.ifEmpty { null }
    if (normalized != null && normalized !in ACTIVE_STATUSES) throw IllegalArgumentException("IPC_STATUS_INVALID")
    return isolationRepository.search(hospitalId, normalized).map { IsolationView.from(it) }
  }

  @Transactional
  fun endIsolation(
    id: UUID,
    dto: IsolationEndDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): IsolationView {
    val row = isolationRepository.findById(id).orElseThrow { IllegalArgumentException("IPC_ISOLATION_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.status == "ended") throw IllegalStateException("IPC_ISOLATION_ALREADY_ENDED")
    val endDate = dto.endDate ?: LocalDate.now()
    if (endDate.isBefore(row.startDate)) throw IllegalArgumentException("IPC_ISOLATION_DATE_INVALID")
    row.endDate = endDate
    row.status = "ended"
    dto.notes
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.notes = it }
    row.updatedBy = actorId
    return IsolationView.from(isolationRepository.save(row))
  }

  @Transactional
  fun createStewardship(
    dto: StewardshipCreateDto,
    actorId: UUID,
  ): StewardshipView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("IPC_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("IPC_PATIENT_REQUIRED")
    val antibiotic = dto.antibiotic?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("IPC_ANTIBIOTIC_REQUIRED")
    val plannedEnd = dto.plannedEndDate
    if (plannedEnd != null && plannedEnd.isBefore(dto.startDate ?: LocalDate.now())) {
      throw IllegalArgumentException("IPC_STEWARDSHIP_DATES_INVALID")
    }
    val row =
      stewardshipRepository.save(
        AntibioticStewardship(
          hospitalId = hospitalId,
          patientId = patientId,
          antibiotic = antibiotic,
          indication = dto.indication?.trim()?.ifEmpty { null },
          dose = dto.dose?.trim()?.ifEmpty { null },
          route = dto.route?.trim()?.ifEmpty { null },
          startDate = dto.startDate ?: LocalDate.now(),
          plannedEndDate = plannedEnd,
          cultureSent = dto.cultureSent ?: false,
          cultureResult = dto.cultureResult?.trim()?.ifEmpty { null },
          reviewNotes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return StewardshipView.from(row)
  }

  @Transactional(readOnly = true)
  fun listStewardship(
    status: String?,
    hospitalId: UUID?,
  ): List<StewardshipView> {
    val normalized = status?.trim()?.lowercase()?.ifEmpty { null }
    if (normalized != null && normalized !in ACTIVE_STATUSES) throw IllegalArgumentException("IPC_STATUS_INVALID")
    return stewardshipRepository.search(hospitalId, normalized).map { StewardshipView.from(it) }
  }

  @Transactional
  fun reviewStewardship(
    id: UUID,
    dto: StewardshipReviewDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): StewardshipView {
    val row = stewardshipRepository.findById(id).orElseThrow { IllegalArgumentException("IPC_STEWARDSHIP_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    dto.approvalStatus?.trim()?.lowercase()?.ifEmpty { null }?.let {
      if (it !in APPROVAL_STATUSES) throw IllegalArgumentException("IPC_APPROVAL_STATUS_INVALID")
      row.approvalStatus = it
      row.approvedBy = actorId
    }
    dto.deEscalation?.let { row.deEscalation = it.trim().ifEmpty { null } }
    dto.cultureResult?.let { row.cultureResult = it.trim().ifEmpty { null } }
    dto.reviewNotes?.let { row.reviewNotes = it.trim().ifEmpty { null } }
    dto.actualEndDate?.let {
      if (it.isBefore(row.startDate)) throw IllegalArgumentException("IPC_STEWARDSHIP_DATES_INVALID")
      row.actualEndDate = it
    }
    dto.status?.trim()?.lowercase()?.ifEmpty { null }?.let {
      if (it !in ACTIVE_STATUSES) throw IllegalArgumentException("IPC_STATUS_INVALID")
      row.status = it
    }
    row.updatedBy = actorId
    return StewardshipView.from(stewardshipRepository.save(row))
  }

  companion object {
    private val ACTIVE_STATUSES = setOf("active", "resolved", "ended", "completed")
    private val ISOLATION_TYPES = setOf("contact", "droplet", "airborne", "protective", "reverse")
    private val APPROVAL_STATUSES = setOf("pending", "approved", "restricted", "denied")
  }
}
