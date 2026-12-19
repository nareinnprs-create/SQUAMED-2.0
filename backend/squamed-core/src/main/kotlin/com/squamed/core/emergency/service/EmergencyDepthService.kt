package com.squamed.core.emergency.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.emergency.api.EmsHandoverCreateDto
import com.squamed.core.emergency.api.EmsHandoverStatusDto
import com.squamed.core.emergency.api.EmsHandoverView
import com.squamed.core.emergency.api.MassCasualtyCreateDto
import com.squamed.core.emergency.api.MassCasualtyUpdateDto
import com.squamed.core.emergency.api.MassCasualtyView
import com.squamed.core.emergency.api.MlcRecordCreateDto
import com.squamed.core.emergency.api.MlcRecordUpdateDto
import com.squamed.core.emergency.api.MlcRecordView
import com.squamed.core.emergency.api.TraumaRegistryCreateDto
import com.squamed.core.emergency.api.TraumaRegistryView
import com.squamed.core.emergency.domain.EmsHandover
import com.squamed.core.emergency.domain.MassCasualtyIncident
import com.squamed.core.emergency.domain.MlcRecord
import com.squamed.core.emergency.domain.TraumaRegistry
import com.squamed.core.emergency.repository.EmergencyRegistrationRepository
import com.squamed.core.emergency.repository.EmsHandoverRepository
import com.squamed.core.emergency.repository.MassCasualtyIncidentRepository
import com.squamed.core.emergency.repository.MlcRecordRepository
import com.squamed.core.emergency.repository.TraumaRegistryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class EmergencyDepthService(
  private val registrationRepository: EmergencyRegistrationRepository,
  private val traumaRepository: TraumaRegistryRepository,
  private val massCasualtyRepository: MassCasualtyIncidentRepository,
  private val emsRepository: EmsHandoverRepository,
  private val mlcRepository: MlcRecordRepository,
) {
  @Transactional
  fun createTrauma(
    dto: TraumaRegistryCreateDto,
    actorId: UUID,
  ): TraumaRegistryView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("EMERGENCY_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("EMERGENCY_PATIENT_REQUIRED")
    dto.registrationId?.let { id ->
      val reg = registrationRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_REGISTRATION_NOT_FOUND") }
      requireSameHospital(hospitalId, reg.hospitalId)
      if (reg.patientId != patientId) throw IllegalArgumentException("EMERGENCY_REGISTRATION_PATIENT_MISMATCH")
    }
    dto.glasgowComaScale?.let { if (it !in 3..15) throw IllegalArgumentException("EMERGENCY_GCS_INVALID") }
    dto.injurySeverityScore?.let { if (it !in 0..75) throw IllegalArgumentException("EMERGENCY_ISS_INVALID") }
    val triageColor =
      dto.triageColor
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null }
    if (triageColor != null && triageColor !in setOf("red", "yellow", "green", "black")) {
      throw IllegalArgumentException("EMERGENCY_TRIAGE_COLOR_INVALID")
    }
    dto.massCasualtyIncidentId?.let { incidentId ->
      val incident =
        massCasualtyRepository.findById(incidentId).orElseThrow { IllegalArgumentException("EMERGENCY_MCI_NOT_FOUND") }
      requireSameHospital(hospitalId, incident.hospitalId)
    }
    val row =
      traumaRepository.save(
        TraumaRegistry(
          hospitalId = hospitalId,
          patientId = patientId,
          registrationId = dto.registrationId,
          massCasualtyIncidentId = dto.massCasualtyIncidentId,
          triageColor = triageColor,
          mechanism = dto.mechanism?.trim()?.ifEmpty { null },
          injuryType = dto.injuryType?.trim()?.ifEmpty { null },
          bodyRegion = dto.bodyRegion?.trim()?.ifEmpty { null },
          injurySeverityScore = dto.injurySeverityScore,
          glasgowComaScale = dto.glasgowComaScale,
          traumaTeamActivated = dto.traumaTeamActivated ?: false,
          dateOfInjury = dto.dateOfInjury,
          arrivalTime = dto.arrivalTime ?: Instant.now(),
          outcome = dto.outcome?.trim()?.ifEmpty { null },
          disposition = dto.disposition?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return TraumaRegistryView.from(row)
  }

  @Transactional(readOnly = true)
  fun listTrauma(
    registrationId: UUID?,
    hospitalId: UUID?,
  ): List<TraumaRegistryView> = traumaRepository.search(hospitalId, registrationId).map { TraumaRegistryView.from(it) }

  @Transactional
  fun createMassCasualty(
    dto: MassCasualtyCreateDto,
    actorId: UUID,
  ): MassCasualtyView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("EMERGENCY_HOSPITAL_REQUIRED")
    val code =
      dto.incidentCode
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: (
        "MCI-" +
          UUID
            .randomUUID()
            .toString()
            .take(8)
            .uppercase()
      )
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("EMERGENCY_MCI_TITLE_REQUIRED")
    if (massCasualtyRepository.findByHospitalIdAndIncidentCode(hospitalId, code) != null) throw IllegalStateException("EMERGENCY_MCI_CODE_EXISTS")
    val red = nonNegative(dto.redCount ?: 0, "EMERGENCY_MCI_COUNTS_INVALID")
    val yellow = nonNegative(dto.yellowCount ?: 0, "EMERGENCY_MCI_COUNTS_INVALID")
    val green = nonNegative(dto.greenCount ?: 0, "EMERGENCY_MCI_COUNTS_INVALID")
    val black = nonNegative(dto.blackCount ?: 0, "EMERGENCY_MCI_COUNTS_INVALID")
    val total = dto.totalCasualties ?: (red + yellow + green + black)
    nonNegative(total, "EMERGENCY_MCI_COUNTS_INVALID")
    val row =
      massCasualtyRepository.save(
        MassCasualtyIncident(
          hospitalId = hospitalId,
          incidentCode = code,
          title = title,
          incidentType = dto.incidentType?.trim()?.ifEmpty { null },
          declaredBy = actorId,
          commandLead = dto.commandLead?.trim()?.ifEmpty { null },
          triageZone = dto.triageZone?.trim()?.ifEmpty { null },
          totalCasualties = total,
          redCount = red,
          yellowCount = yellow,
          greenCount = green,
          blackCount = black,
          bedsRequired = dto.bedsRequired,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return MassCasualtyView.from(row)
  }

  @Transactional(readOnly = true)
  fun listMassCasualty(hospitalId: UUID?): List<MassCasualtyView> = massCasualtyRepository.findAllForHospital(hospitalId).map { MassCasualtyView.from(it) }

  @Transactional
  fun updateMassCasualty(
    id: UUID,
    dto: MassCasualtyUpdateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): MassCasualtyView {
    val row = massCasualtyRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_MCI_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.status != "active") throw IllegalStateException("EMERGENCY_MCI_NOT_ACTIVE")
    dto.commandLead?.let { row.commandLead = it.trim().ifEmpty { null } }
    dto.triageZone?.let { row.triageZone = it.trim().ifEmpty { null } }
    dto.redCount?.let { row.redCount = nonNegative(it, "EMERGENCY_MCI_COUNTS_INVALID") }
    dto.yellowCount?.let { row.yellowCount = nonNegative(it, "EMERGENCY_MCI_COUNTS_INVALID") }
    dto.greenCount?.let { row.greenCount = nonNegative(it, "EMERGENCY_MCI_COUNTS_INVALID") }
    dto.blackCount?.let { row.blackCount = nonNegative(it, "EMERGENCY_MCI_COUNTS_INVALID") }
    dto.totalCasualties?.let { row.totalCasualties = nonNegative(it, "EMERGENCY_MCI_COUNTS_INVALID") }
    dto.bedsRequired?.let { row.bedsRequired = nonNegative(it, "EMERGENCY_MCI_COUNTS_INVALID") }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    return MassCasualtyView.from(massCasualtyRepository.save(row))
  }

  @Transactional
  fun standDownMassCasualty(
    id: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): MassCasualtyView {
    val row = massCasualtyRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_MCI_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    if (row.status == "stand_down") throw IllegalStateException("EMERGENCY_MCI_ALREADY_STAND_DOWN")
    row.status = "stand_down"
    row.stoodDownAt = Instant.now()
    row.stoodDownBy = actorId
    row.updatedBy = actorId
    return MassCasualtyView.from(massCasualtyRepository.save(row))
  }

  @Transactional
  fun createEmsHandover(
    dto: EmsHandoverCreateDto,
    actorId: UUID,
  ): EmsHandoverView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("EMERGENCY_HOSPITAL_REQUIRED")
    val reg =
      dto.registrationId?.let { id ->
        val r = registrationRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_REGISTRATION_NOT_FOUND") }
        requireSameHospital(hospitalId, r.hospitalId)
        r
      }
    dto.gcs?.let { if (it !in 3..15) throw IllegalArgumentException("EMERGENCY_GCS_INVALID") }
    val status = (dto.status ?: "incoming").trim().lowercase()
    if (status !in EMS_STATUSES) throw IllegalArgumentException("EMERGENCY_EMS_STATUS_INVALID")
    val row =
      emsRepository.save(
        EmsHandover(
          hospitalId = hospitalId,
          registrationId = reg?.id ?: dto.registrationId,
          patientId = dto.patientId ?: reg?.patientId,
          agency = dto.agency?.trim()?.ifEmpty { null },
          ambulanceUnit = dto.ambulanceUnit?.trim()?.ifEmpty { null },
          crewLead = dto.crewLead?.trim()?.ifEmpty { null },
          eta = dto.eta,
          handoverAt = dto.handoverAt ?: if (status == "received") Instant.now() else null,
          prehospitalVitals = dto.prehospitalVitals?.trim()?.ifEmpty { null },
          interventions = dto.interventions?.trim()?.ifEmpty { null },
          gcs = dto.gcs,
          mechanism = dto.mechanism?.trim()?.ifEmpty { null },
          status = status,
          notes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
          dispatchId = dto.dispatchId,
          ambulanceId = dto.ambulanceId,
          emtId = dto.emtId,
        ).also { it.createdBy = actorId },
      )
    return EmsHandoverView.from(row)
  }

  @Transactional(readOnly = true)
  fun listEmsHandovers(hospitalId: UUID?): List<EmsHandoverView> = emsRepository.findAllForHospital(hospitalId).map { EmsHandoverView.from(it) }

  @Transactional
  fun updateEmsHandoverStatus(
    id: UUID,
    dto: EmsHandoverStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): EmsHandoverView {
    val row = emsRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_EMS_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("EMERGENCY_EMS_STATUS_REQUIRED")
    if (status !in EMS_STATUSES) throw IllegalArgumentException("EMERGENCY_EMS_STATUS_INVALID")
    row.status = status
    if (status == "received") row.handoverAt = dto.handoverAt ?: (row.handoverAt ?: Instant.now())
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    return EmsHandoverView.from(emsRepository.save(row))
  }

  @Transactional
  fun createMlcRecord(
    registrationId: UUID,
    dto: MlcRecordCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): MlcRecordView {
    val reg = registrationRepository.findById(registrationId).orElseThrow { IllegalArgumentException("EMERGENCY_REGISTRATION_NOT_FOUND") }
    requireSameHospital(hospitalId, reg.hospitalId)
    val now = Instant.now()
    val mlcNumber =
      dto.mlcNumber?.trim()?.ifEmpty { null } ?: nextMlcNumber(reg.hospitalId)
    val row =
      mlcRepository.save(
        MlcRecord(
          hospitalId = reg.hospitalId,
          registrationId = registrationId,
          patientId = reg.patientId,
          admissionId = dto.admissionId ?: reg.admittedAdmissionId,
          mlcNumber = mlcNumber,
          incidentType = dto.incidentType?.trim()?.ifEmpty { null },
          policeStation = dto.policeStation?.trim()?.ifEmpty { null },
          policeStationAddress = dto.policeStationAddress?.trim()?.ifEmpty { null },
          policeOfficerName = dto.policeOfficerName?.trim()?.ifEmpty { null },
          policeOfficerPhone = dto.policeOfficerPhone?.trim()?.ifEmpty { null },
          firNumber = dto.firNumber?.trim()?.ifEmpty { null },
          informedOfficer = dto.informedOfficer?.trim()?.ifEmpty { null },
          informedAt = if (dto.informed == true) now else null,
          injuryDescription = dto.injuryDescription?.trim()?.ifEmpty { null },
          injuryReport = dto.injuryReport?.trim()?.ifEmpty { null },
          injuryReportBy = if (dto.injuryReport?.isNotBlank() == true) actorId else null,
          injuryReportAt = if (dto.injuryReport?.isNotBlank() == true) now else null,
          samplesCollected = dto.samplesCollected ?: false,
          samplesHandedOverAt = dto.samplesHandedOverAt,
          handedOverTo = dto.handedOverTo?.trim()?.ifEmpty { null },
          courtRequisition = dto.courtRequisition ?: false,
          notes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    reg.mlcFlag = true
    if (dto.informed == true) reg.policeIntimatedAt = reg.policeIntimatedAt ?: now
    reg.updatedBy = actorId
    registrationRepository.save(reg)
    return MlcRecordView.from(row)
  }

  @Transactional(readOnly = true)
  fun listMlcRecords(
    registrationId: UUID?,
    hospitalId: UUID?,
  ): List<MlcRecordView> = mlcRepository.search(hospitalId, registrationId).map { MlcRecordView.from(it) }

  @Transactional
  fun updateMlcRecord(
    id: UUID,
    dto: MlcRecordUpdateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): MlcRecordView {
    val row = mlcRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_MLC_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val now = Instant.now()
    dto.mlcNumber?.let { row.mlcNumber = it.trim().ifEmpty { null } }
    dto.incidentType?.let { row.incidentType = it.trim().ifEmpty { null } }
    dto.admissionId?.let { row.admissionId = it }
    dto.policeStation?.let { row.policeStation = it.trim().ifEmpty { null } }
    dto.policeStationAddress?.let { row.policeStationAddress = it.trim().ifEmpty { null } }
    dto.policeOfficerName?.let { row.policeOfficerName = it.trim().ifEmpty { null } }
    dto.policeOfficerPhone?.let { row.policeOfficerPhone = it.trim().ifEmpty { null } }
    dto.firNumber?.let { row.firNumber = it.trim().ifEmpty { null } }
    dto.informedOfficer?.let { row.informedOfficer = it.trim().ifEmpty { null } }
    dto.injuryDescription?.let { row.injuryDescription = it.trim().ifEmpty { null } }
    dto.injuryReport?.let {
      row.injuryReport = it.trim().ifEmpty { null }
      if (!it.isBlank()) {
        row.injuryReportBy = actorId
        row.injuryReportAt = now
      }
    }
    dto.informed?.let { if (it) row.informedAt = row.informedAt ?: now else row.informedAt = null }
    dto.samplesCollected?.let { row.samplesCollected = it }
    dto.samplesHandedOverAt?.let { row.samplesHandedOverAt = it }
    dto.handedOverTo?.let { row.handedOverTo = it.trim().ifEmpty { null } }
    dto.courtRequisition?.let { row.courtRequisition = it }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    dto.status?.trim()?.lowercase()?.ifEmpty { null }?.let {
      if (it !in MLC_STATUSES) throw IllegalArgumentException("EMERGENCY_MLC_STATUS_INVALID")
      row.status = it
    }
    row.updatedBy = actorId
    registrationRepository.findById(row.registrationId).orElse(null)?.let { reg ->
      reg.mlcFlag = true
      if (row.informedAt != null) reg.policeIntimatedAt = reg.policeIntimatedAt ?: row.informedAt
      reg.updatedBy = actorId
      registrationRepository.save(reg)
    }
    return MlcRecordView.from(mlcRepository.save(row))
  }

  private fun nonNegative(
    value: Int,
    error: String,
  ): Int {
    if (value < 0) throw IllegalArgumentException(error)
    return value
  }

  private fun nextMlcNumber(hospitalId: UUID): String {
    val year =
      java.time.Year
        .now()
        .value
    val prefix = "MLC-$year-"
    val existing = mlcRepository.search(hospitalId, null).mapNotNull { it.mlcNumber }.toSet()
    var seq = existing.size + 1
    while ("$prefix${String.format("%04d", seq)}" in existing) seq++
    return "$prefix${String.format("%04d", seq)}"
  }

  companion object {
    private val EMS_STATUSES = setOf("incoming", "arrived", "received", "cancelled")
    private val MLC_STATUSES = setOf("open", "police_informed", "samples_handed_over", "closed")
  }
}
