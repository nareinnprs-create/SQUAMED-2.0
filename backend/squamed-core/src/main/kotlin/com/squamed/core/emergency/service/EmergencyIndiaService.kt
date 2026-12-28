package com.squamed.core.emergency.service

import com.squamed.core.billing.api.PostChargeDto
import com.squamed.core.billing.service.BillingService
import com.squamed.core.bloodbank.domain.BloodReservation
import com.squamed.core.bloodbank.repository.BloodReservationRepository
import com.squamed.core.bloodbank.repository.BloodUnitRepository
import com.squamed.core.clinicalsafety.api.ApplyTemplateDto
import com.squamed.core.clinicalsafety.repository.OrderSetTemplateRepository
import com.squamed.core.clinicalsafety.service.ClinicalSafetyService
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.emergency.api.ActivationWorklistView
import com.squamed.core.emergency.api.AmbulanceCreateDto
import com.squamed.core.emergency.api.AmbulanceView
import com.squamed.core.emergency.api.BedOption
import com.squamed.core.emergency.api.BloodUnitOption
import com.squamed.core.emergency.api.BroughtDeadCreateDto
import com.squamed.core.emergency.api.BroughtDeadMrdUpdateDto
import com.squamed.core.emergency.api.BroughtDeadView
import com.squamed.core.emergency.api.CashlessCreateDto
import com.squamed.core.emergency.api.CashlessDecisionDto
import com.squamed.core.emergency.api.CashlessView
import com.squamed.core.emergency.api.DispatchCreateDto
import com.squamed.core.emergency.api.DispatchHandoverDto
import com.squamed.core.emergency.api.DispatchLocationDto
import com.squamed.core.emergency.api.DispatchStatusDto
import com.squamed.core.emergency.api.DispatchView
import com.squamed.core.emergency.api.EmergencyLookupsView
import com.squamed.core.emergency.api.EmsHandoverView
import com.squamed.core.emergency.api.EmtCreateDto
import com.squamed.core.emergency.api.EmtView
import com.squamed.core.emergency.api.EquipmentCheckCreateDto
import com.squamed.core.emergency.api.EquipmentCheckView
import com.squamed.core.emergency.api.MlcAgeEstimationDto
import com.squamed.core.emergency.api.MlcFirCopyDto
import com.squamed.core.emergency.api.MlcInjuryReportDto
import com.squamed.core.emergency.api.MlcRecordView
import com.squamed.core.emergency.api.OrderSetOption
import com.squamed.core.emergency.api.OtRoomOption
import com.squamed.core.emergency.api.ProtocolApplicationView
import com.squamed.core.emergency.api.ProtocolApplyDto
import com.squamed.core.emergency.api.ProtocolView
import com.squamed.core.emergency.api.StockAlertAckDto
import com.squamed.core.emergency.api.StockAlertView
import com.squamed.core.emergency.api.TraumaActivateDto
import com.squamed.core.emergency.api.WaiverCreateDto
import com.squamed.core.emergency.api.WaiverDecisionDto
import com.squamed.core.emergency.api.WaiverView
import com.squamed.core.emergency.domain.Ambulance
import com.squamed.core.emergency.domain.AmbulanceDispatch
import com.squamed.core.emergency.domain.BroughtDeadRecord
import com.squamed.core.emergency.domain.EmergencyActivationWorklist
import com.squamed.core.emergency.domain.EmergencyCashlessAuthorization
import com.squamed.core.emergency.domain.EmergencyDepositWaiver
import com.squamed.core.emergency.domain.EmergencyEquipmentCheck
import com.squamed.core.emergency.domain.EmergencyProtocol
import com.squamed.core.emergency.domain.EmergencyRegistration
import com.squamed.core.emergency.domain.EmergencyStockAlert
import com.squamed.core.emergency.domain.EmsHandover
import com.squamed.core.emergency.domain.Emt
import com.squamed.core.emergency.domain.MlcRecord
import com.squamed.core.emergency.domain.ProtocolApplication
import com.squamed.core.emergency.domain.TraumaRegistry
import com.squamed.core.emergency.repository.AmbulanceDispatchRepository
import com.squamed.core.emergency.repository.AmbulanceRepository
import com.squamed.core.emergency.repository.BroughtDeadRecordRepository
import com.squamed.core.emergency.repository.EmergencyActivationWorklistRepository
import com.squamed.core.emergency.repository.EmergencyCashlessAuthorizationRepository
import com.squamed.core.emergency.repository.EmergencyDepositWaiverRepository
import com.squamed.core.emergency.repository.EmergencyEquipmentCheckRepository
import com.squamed.core.emergency.repository.EmergencyProtocolRepository
import com.squamed.core.emergency.repository.EmergencyRegistrationRepository
import com.squamed.core.emergency.repository.EmergencyStockAlertRepository
import com.squamed.core.emergency.repository.EmsHandoverRepository
import com.squamed.core.emergency.repository.EmtRepository
import com.squamed.core.emergency.repository.MassCasualtyIncidentRepository
import com.squamed.core.emergency.repository.MlcRecordRepository
import com.squamed.core.emergency.repository.ProtocolApplicationRepository
import com.squamed.core.emergency.repository.TraumaRegistryRepository
import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.encounter.service.EncounterService
import com.squamed.core.hospitalconfig.repository.BedRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.ipd.api.AdmissionCreateDto
import com.squamed.core.ipd.service.AdmissionService
import com.squamed.core.ops.repository.EdEncounterRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.pharmacy.repository.PharmacyStockRepository
import com.squamed.core.statutory.api.DeathCreateDto
import com.squamed.core.statutory.service.StatutoryService
import com.squamed.core.surgery.domain.OtAllocation
import com.squamed.core.surgery.domain.SurgerySchedule
import com.squamed.core.surgery.repository.OtAllocationRepository
import com.squamed.core.surgery.repository.OtRoomRepository
import com.squamed.core.surgery.repository.SurgeryScheduleRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.UUID

data class EmergencyFileDownload(
  val bytes: ByteArray,
  val contentType: String,
  val fileName: String,
)

@Service
class EmergencyIndiaService(
  private val registrationRepository: EmergencyRegistrationRepository,
  private val mlcRepository: MlcRecordRepository,
  private val emsRepository: EmsHandoverRepository,
  private val traumaRepository: TraumaRegistryRepository,
  private val massCasualtyRepository: MassCasualtyIncidentRepository,
  private val broughtDeadRepository: BroughtDeadRecordRepository,
  private val protocolRepository: EmergencyProtocolRepository,
  private val protocolApplicationRepository: ProtocolApplicationRepository,
  private val stockAlertRepository: EmergencyStockAlertRepository,
  private val equipmentCheckRepository: EmergencyEquipmentCheckRepository,
  private val ambulanceRepository: AmbulanceRepository,
  private val emtRepository: EmtRepository,
  private val dispatchRepository: AmbulanceDispatchRepository,
  private val cashlessRepository: EmergencyCashlessAuthorizationRepository,
  private val waiverRepository: EmergencyDepositWaiverRepository,
  private val activationRepository: EmergencyActivationWorklistRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val hospitalRepository: HospitalRepository,
  private val bedRepository: BedRepository,
  private val pharmacyStockRepository: PharmacyStockRepository,
  private val orderSetTemplateRepository: OrderSetTemplateRepository,
  private val clinicalSafetyService: ClinicalSafetyService,
  private val statutoryService: StatutoryService,
  private val admissionService: AdmissionService,
  private val billingService: BillingService,
  private val surgeryScheduleRepository: SurgeryScheduleRepository,
  private val otRoomRepository: OtRoomRepository,
  private val otAllocationRepository: OtAllocationRepository,
  private val bloodUnitRepository: BloodUnitRepository,
  private val bloodReservationRepository: BloodReservationRepository,
  private val encounterRepository: EncounterRepository,
  private val encounterService: EncounterService,
  private val edEncounterRepository: EdEncounterRepository,
) {
  // ---- MLC statutory workflow -------------------------------------------------

  @Transactional
  fun uploadMlcFirCopy(
    mlcId: UUID,
    dto: MlcFirCopyDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): MlcRecordView {
    val row = findMlc(mlcId, hospitalId)
    val fileName = dto.fileName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("MLC_FIR_FILE_NAME_REQUIRED")
    val base64 = dto.contentBase64?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("MLC_FIR_CONTENT_REQUIRED")
    val bytes =
      try {
        Base64.getDecoder().decode(base64)
      } catch (e: IllegalArgumentException) {
        throw IllegalArgumentException("MLC_FIR_CONTENT_INVALID")
      }
    if (bytes.isEmpty()) throw IllegalArgumentException("MLC_FIR_CONTENT_REQUIRED")
    if (bytes.size > MAX_FIR_COPY_BYTES) throw IllegalArgumentException("MLC_FIR_FILE_TOO_LARGE")
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    row.firCopyFileName = fileName.take(255)
    val contentType =
      dto.contentType
        ?.trim()
        ?.take(100)
        ?.takeIf {
          it.isNotEmpty() &&
            runCatching {
              org.springframework.http.MediaType
                .parseMediaType(it)
            }.isSuccess
        }
        ?: "application/octet-stream"
    row.firCopyContentType = contentType
    row.firCopySizeBytes = bytes.size.toLong()
    row.firCopyChecksum = digest
    row.firCopyData = bytes
    row.firCopyUploadedAt = Instant.now()
    row.firCopyUploadedBy = actorId
    if (!dto.notes.isNullOrBlank()) row.notes = dto.notes.trim()
    row.updatedBy = actorId
    return MlcRecordView.from(mlcRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun downloadMlcFirCopy(
    mlcId: UUID,
    hospitalId: UUID?,
  ): EmergencyFileDownload {
    val row = findMlc(mlcId, hospitalId)
    val bytes = row.firCopyData ?: throw IllegalArgumentException("MLC_FIR_COPY_NOT_FOUND")
    return EmergencyFileDownload(
      bytes = bytes,
      contentType = row.firCopyContentType ?: "application/octet-stream",
      fileName = row.firCopyFileName ?: "fir-copy-$mlcId.bin",
    )
  }

  @Transactional
  fun estimateMlcAge(
    mlcId: UUID,
    dto: MlcAgeEstimationDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): MlcRecordView {
    val row = findMlc(mlcId, hospitalId)
    val years = dto.ageYears ?: throw IllegalArgumentException("MLC_AGE_REQUIRED")
    if (years !in 0..120) throw IllegalArgumentException("MLC_AGE_INVALID")
    val basis = dto.basis?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("MLC_AGE_BASIS_REQUIRED")
    row.ageEstimationYears = years
    row.ageEstimationBasis = basis.take(200)
    row.ageEstimationNotes = dto.notes?.trim()?.ifEmpty { null }
    row.ageEstimatedBy = actorId
    row.ageEstimatedAt = Instant.now()
    row.updatedBy = actorId
    return MlcRecordView.from(mlcRepository.save(row))
  }

  @Transactional
  fun recordMlcInjuryReport(
    mlcId: UUID,
    dto: MlcInjuryReportDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): MlcRecordView {
    val row = findMlc(mlcId, hospitalId)
    val report = dto.injuryReport?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("MLC_INJURY_REPORT_REQUIRED")
    row.injuryReport = report
    if (dto.injuryDescription != null) row.injuryDescription = dto.injuryDescription.trim().ifEmpty { null }
    if (!dto.notes.isNullOrBlank()) row.notes = dto.notes.trim()
    row.injuryReportBy = actorId
    row.injuryReportAt = Instant.now()
    row.updatedBy = actorId
    return MlcRecordView.from(mlcRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun printMlcIntimation(
    id: UUID,
    hospitalId: UUID?,
  ): String {
    val row = findMlc(id, hospitalId)
    val patient = patientRecordRepository.findById(row.patientId).orElse(null)
    val reg = registrationRepository.findById(row.registrationId).orElse(null)
    return htmlDocument(
      title = "MLC Police Intimation",
      body =
        """
        <h1>Medico-Legal Case Intimation to Police</h1>
        <p class="muted">${escape(hospitalName(row.hospitalId))}</p>
        <table>
          <tr><th>MLC number</th><td>${escape(row.mlcNumber ?: "")}</td></tr>
          <tr><th>Patient</th><td>${escape(patientName(patient))}</td></tr>
          <tr><th>MRN</th><td>${escape(patient?.mrn ?: row.patientId.toString())}</td></tr>
          <tr><th>ED registration</th><td>${escape(row.registrationId.toString())}</td></tr>
          <tr><th>Admission</th><td>${escape(row.admissionId?.toString() ?: "")}</td></tr>
          <tr><th>Arrival</th><td>${escape(reg?.arrivalMode ?: "")} ${formatInstant(reg?.arrivalAt)}</td></tr>
          <tr><th>Incident type</th><td>${escape(row.incidentType ?: "")}</td></tr>
          <tr><th>Police station</th><td>${escape(row.policeStation ?: "")}</td></tr>
          <tr><th>Police station address</th><td>${escape(row.policeStationAddress ?: "")}</td></tr>
          <tr><th>Police officer</th><td>${escape(listOfNotNull(row.policeOfficerName, row.policeOfficerPhone).joinToString(" / "))}</td></tr>
          <tr><th>FIR number</th><td>${escape(row.firNumber ?: "")}</td></tr>
          <tr><th>Informed officer</th><td>${escape(row.informedOfficer ?: "")}</td></tr>
          <tr><th>Police informed at</th><td>${formatInstant(row.informedAt)}</td></tr>
          <tr><th>FIR copy attached</th><td>${escape(row.firCopyFileName ?: "Not attached")}${row.firCopySizeBytes?.let { " ($it bytes)" } ?: ""}</td></tr>
          <tr><th>Age estimation</th><td>${row.ageEstimationYears?.let { "$it years" } ?: ""} ${escape(row.ageEstimationBasis ?: "")}</td></tr>
          <tr><th>Injury description</th><td>${escape(row.injuryDescription ?: "")}</td></tr>
          <tr><th>Status</th><td>${escape(row.status.uppercase())}</td></tr>
        </table>
        <p>This is to intimate that the above medico-legal case has been registered at ${escape(
          hospitalName(row.hospitalId),
        )} and is being treated/observed as per hospital protocol.</p>
        <div class="sign">
          <div>Date: ${formatInstant(Instant.now())}</div>
          <div>Medical Officer / Authorised Signatory</div>
        </div>
        """.trimIndent(),
    )
  }

  @Transactional(readOnly = true)
  fun printMlcInjuryReport(
    id: UUID,
    hospitalId: UUID?,
  ): String {
    val row = findMlc(id, hospitalId)
    val patient = patientRecordRepository.findById(row.patientId).orElse(null)
    return htmlDocument(
      title = "MLC Injury Report",
      body =
        """
        <h1>Medico-Legal Injury Report</h1>
        <p class="muted">${escape(hospitalName(row.hospitalId))}</p>
        <table>
          <tr><th>MLC number</th><td>${escape(row.mlcNumber ?: "")}</td></tr>
          <tr><th>Patient</th><td>${escape(patientName(patient))}</td></tr>
          <tr><th>MRN</th><td>${escape(patient?.mrn ?: row.patientId.toString())}</td></tr>
          <tr><th>Age estimation</th><td>${row.ageEstimationYears?.let { "$it years" } ?: ""} ${escape(
          row.ageEstimationBasis ?: "",
        )} ${escape(row.ageEstimationNotes ?: "")}</td></tr>
          <tr><th>Incident type</th><td>${escape(row.incidentType ?: "")}</td></tr>
          <tr><th>Injury description</th><td>${escape(row.injuryDescription ?: "")}</td></tr>
          <tr><th>Detailed injury report</th><td>${escape(row.injuryReport ?: "")}</td></tr>
          <tr><th>Recorded at</th><td>${formatInstant(row.injuryReportAt)}</td></tr>
          <tr><th>Samples collected</th><td>${if (row.samplesCollected) "Yes" else "No"}</td></tr>
          <tr><th>Court requisition</th><td>${if (row.courtRequisition) "Yes" else "No"}</td></tr>
        </table>
        <div class="sign">
          <div>Date: ${formatInstant(Instant.now())}</div>
          <div>Medical Officer / Authorised Signatory</div>
        </div>
        """.trimIndent(),
    )
  }

  @Transactional(readOnly = true)
  fun printMlcRegister(hospitalId: UUID?): String {
    val rows = mlcRepository.search(hospitalId, null)
    val body =
      buildString {
        append("<h1>Medico-Legal Case Register</h1>")
        append("<p class=\"muted\">${escape(hospitalId?.let { hospitalName(it) } ?: "All hospitals")}</p>")
        append(
          "<table><thead><tr><th>MLC #</th><th>Patient</th><th>Registration / admission</th><th>Incident</th><th>Police station / officer</th><th>FIR</th><th>Informed</th><th>Age estimate</th><th>Status</th></tr></thead><tbody>",
        )
        rows.forEach { row ->
          val patient = patientRecordRepository.findById(row.patientId).orElse(null)
          append("<tr>")
          append("<td>${escape(row.mlcNumber ?: "")}</td>")
          append("<td>${escape(patientName(patient))}<br/>${escape(patient?.mrn ?: row.patientId.toString())}</td>")
          append("<td>${escape(row.registrationId.toString())}${row.admissionId?.let { "<br/>Adm ${escape(it.toString())}" } ?: ""}</td>")
          append("<td>${escape(row.incidentType ?: "")}</td>")
          append("<td>${escape(row.policeStation ?: "")}<br/>${escape(listOfNotNull(row.policeOfficerName, row.policeOfficerPhone).joinToString(" / "))}</td>")
          append("<td>${escape(row.firNumber ?: "")}</td>")
          append("<td>${formatInstant(row.informedAt)}</td>")
          append("<td>${row.ageEstimationYears?.let { "$it y" } ?: ""}</td>")
          append("<td>${escape(row.status)}</td>")
          append("</tr>")
        }
        append("</tbody></table>")
        append("<div class=\"sign\"><div>Date: ${formatInstant(Instant.now())}</div><div>Medical Superintendent / Authorised Signatory</div></div>")
      }
    return htmlDocument(title = "MLC Register", body = body)
  }

  // ---- Brought dead / DOA -----------------------------------------------------

  @Transactional
  fun createBroughtDead(
    dto: BroughtDeadCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): BroughtDeadView {
    val type = (dto.recordType ?: "brought_dead").trim().lowercase()
    if (type !in setOf("brought_dead", "doa", "died_in_ed")) throw IllegalArgumentException("EMERGENCY_BROUGHT_DEAD_TYPE_INVALID")
    var reg = dto.registrationId?.let { findRegistration(it, hospitalId) }
    val now = Instant.now()
    val declaredAt = dto.declaredAt ?: now
    val patientId =
      reg?.patientId
        ?: dto.patientId
        ?: throw IllegalArgumentException("EMERGENCY_PATIENT_REQUIRED")
    if (reg == null) {
      val hid = hospitalId ?: throw IllegalArgumentException("EMERGENCY_HOSPITAL_REQUIRED")
      val arrivalMode = (dto.arrivalMode ?: "walk_in").trim().lowercase()
      if (arrivalMode !in EmergencyService.ARRIVAL_MODES) throw IllegalArgumentException("EMERGENCY_INVALID_ARRIVAL_MODE")
      val status =
        when (type) {
          "brought_dead" -> "brought_dead"
          "doa" -> "doa"
          else -> "deceased"
        }
      reg =
        registrationRepository.save(
          EmergencyRegistration(
            hospitalId = hid,
            patientId = patientId,
            arrivalMode = arrivalMode,
            arrivalAt = declaredAt,
            presentingComplaint = dto.causeOfDeath?.trim()?.ifEmpty { null } ?: dto.notes?.trim()?.ifEmpty { null },
            status = status,
            registeredBy = actorId,
            mlcFlag = dto.policeCase ?: false,
            mlcNotes = dto.notes?.trim()?.ifEmpty { null },
            policeIntimatedAt = if (dto.policeCase == true) now else null,
            broughtDead = true,
          ).also { it.createdBy = actorId },
        )
    }
    val registration = reg ?: throw IllegalStateException("EMERGENCY_REGISTRATION_REQUIRED")
    val hid = registration.hospitalId
    val policeCase = dto.policeCase ?: registration.mlcFlag
    val row =
      broughtDeadRepository.save(
        BroughtDeadRecord(
          hospitalId = hid,
          registrationId = registration.id,
          patientId = registration.patientId,
          recordType = type,
          broughtByName = dto.broughtByName?.trim()?.ifEmpty { null },
          broughtFrom = dto.broughtFrom?.trim()?.ifEmpty { null },
          broughtByPhone = dto.broughtByPhone?.trim()?.ifEmpty { null },
          declaredAt = declaredAt,
          declaredBy = actorId,
          policeCase = policeCase,
          mlcRecordId = dto.mlcRecordId,
          causeOfDeath = (dto.causeOfDeath ?: dto.immediateCause)?.trim()?.ifEmpty { null },
          antecedentCause = dto.antecedentCause?.trim()?.ifEmpty { null },
          manner = dto.manner?.trim()?.ifEmpty { null },
          informant = dto.informant?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
          status = "open",
          mrdReference = "MRD-DEATH-${Year.now().value}-${UUID.randomUUID().toString().take(6).uppercase()}",
          mrdStatus = if (dto.notifyMrd != false) "notified" else "pending",
          mrdNotifiedAt = if (dto.notifyMrd != false) now else null,
          mrdNotifiedBy = if (dto.notifyMrd != false) actorId else null,
        ).also { it.createdBy = actorId },
      )

    val mappedStatus =
      when (type) {
        "brought_dead" -> "brought_dead"
        "doa" -> "doa"
        else -> "deceased"
      }
    registration.status = mappedStatus
    registration.broughtDead = true
    if (policeCase) {
      registration.mlcFlag = true
      registration.policeIntimatedAt = registration.policeIntimatedAt ?: now
    }
    registration.updatedBy = actorId
    registrationRepository.save(registration)

    // Link an existing MLC or open one automatically for a police case.
    if (dto.mlcRecordId != null) {
      val mlc = findMlc(dto.mlcRecordId, hid)
      row.mlcRecordId = mlc.id
    } else if (policeCase) {
      val mlc =
        mlcRepository.save(
          MlcRecord(
            hospitalId = hid,
            registrationId = registration.id!!,
            patientId = registration.patientId,
            admissionId = registration.admittedAdmissionId,
            mlcNumber = nextMlcNumber(hid),
            incidentType = type,
            policeStation = dto.policeStation?.trim()?.ifEmpty { null },
            policeStationAddress = dto.policeStationAddress?.trim()?.ifEmpty { null },
            policeOfficerName = dto.policeOfficerName?.trim()?.ifEmpty { null },
            policeOfficerPhone = dto.policeOfficerPhone?.trim()?.ifEmpty { null },
            firNumber = dto.firNumber?.trim()?.ifEmpty { null },
            informedOfficer = dto.policeOfficerName?.trim()?.ifEmpty { null },
            informedAt = now,
            injuryDescription = dto.causeOfDeath?.trim()?.ifEmpty { null },
            notes = dto.notes?.trim()?.ifEmpty { null },
            recordedBy = actorId,
          ).also { it.createdBy = actorId },
        )
      row.mlcRecordId = mlc.id
    }

    // File the statutory death register record and mark the patient deceased.
    val cause = row.causeOfDeath
    if (dto.fileDeathCertificate != false && cause != null) {
      val death =
        statutoryService.fileDeath(
          hid,
          DeathCreateDto(
            patientId = registration.patientId,
            deathAt = declaredAt,
            immediateCause = cause,
            antecedentCause = row.antecedentCause,
            manner = row.manner,
            informant = row.informant,
          ),
          actorId,
        )
      row.deathRegisterId = death.id
      row.deathCertificateNumber = death.registrationNumber
      row.deathCertificateIssuedAt = now
      row.deathCertificateIssuedBy = actorId
    }
    patientRecordRepository.findById(registration.patientId).orElse(null)?.let { patient ->
      patient.isDeceased = true
      patient.deathDate = declaredAt.atZone(ZoneId.systemDefault()).toLocalDate()
      patient.deceasedNote = cause ?: type
      patientRecordRepository.save(patient)
    }
    row.updatedBy = actorId
    return BroughtDeadView.from(broughtDeadRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun listBroughtDead(hospitalId: UUID?): List<BroughtDeadView> = broughtDeadRepository.findAllForHospital(hospitalId).map { BroughtDeadView.from(it) }

  @Transactional
  fun updateBroughtDeadMrd(
    id: UUID,
    dto: BroughtDeadMrdUpdateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): BroughtDeadView {
    val row = broughtDeadRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_BROUGHT_DEAD_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    dto.mrdReference?.let { row.mrdReference = it.trim().ifEmpty { null } }
    dto.mrdStatus?.trim()?.lowercase()?.ifEmpty { null }?.let { status ->
      if (status !in setOf("pending", "notified", "received")) throw IllegalArgumentException("EMERGENCY_MRD_STATUS_INVALID")
      row.mrdStatus = status
      if (status != "pending") {
        row.mrdNotifiedAt = row.mrdNotifiedAt ?: Instant.now()
        row.mrdNotifiedBy = actorId
      }
    }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    return BroughtDeadView.from(broughtDeadRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun printBroughtDeadIntimation(
    id: UUID,
    hospitalId: UUID?,
  ): String {
    val row = broughtDeadRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_BROUGHT_DEAD_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val patient = patientRecordRepository.findById(row.patientId).orElse(null)
    val mlc = row.mlcRecordId?.let { mlcRepository.findById(it).orElse(null) }
    return htmlDocument(
      title = "Death Intimation",
      body =
        """
        <h1>Death Intimation (${escape(row.recordType.replace('_', ' ').uppercase())})</h1>
        <p class="muted">${escape(hospitalName(row.hospitalId))}</p>
        <table>
          <tr><th>Patient</th><td>${escape(patientName(patient))}</td></tr>
          <tr><th>MRN</th><td>${escape(patient?.mrn ?: row.patientId.toString())}</td></tr>
          <tr><th>ED registration</th><td>${escape(row.registrationId?.toString() ?: "")}</td></tr>
          <tr><th>Declared at</th><td>${formatInstant(row.declaredAt)}</td></tr>
          <tr><th>Brought by</th><td>${escape(listOfNotNull(row.broughtByName, row.broughtByPhone).joinToString(" / "))}</td></tr>
          <tr><th>Brought from</th><td>${escape(row.broughtFrom ?: "")}</td></tr>
          <tr><th>Cause of death</th><td>${escape(row.causeOfDeath ?: "")}</td></tr>
          <tr><th>Antecedent cause</th><td>${escape(row.antecedentCause ?: "")}</td></tr>
          <tr><th>Manner</th><td>${escape(row.manner ?: "")}</td></tr>
          <tr><th>Informant</th><td>${escape(row.informant ?: "")}</td></tr>
          <tr><th>Police case</th><td>${if (row.policeCase) "Yes" else "No"}</td></tr>
          <tr><th>MLC number</th><td>${escape(mlc?.mlcNumber ?: "")}</td></tr>
          <tr><th>Death certificate / register no.</th><td>${escape(row.deathCertificateNumber ?: "")}</td></tr>
          <tr><th>MRD reference</th><td>${escape(row.mrdReference ?: "")} (${escape(row.mrdStatus)})</td></tr>
          <tr><th>Notes</th><td>${escape(row.notes ?: "")}</td></tr>
        </table>
        <p>This is to intimate the death of the above patient to the Medical Records Department, police (where applicable) and the hospital administration.</p>
        <div class="sign">
          <div>Date: ${formatInstant(Instant.now())}</div>
          <div>Medical Officer / Authorised Signatory</div>
        </div>
        """.trimIndent(),
    )
  }

  @Transactional(readOnly = true)
  fun printBroughtDeadDeathCertificate(
    id: UUID,
    hospitalId: UUID?,
  ): String {
    val row = broughtDeadRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_BROUGHT_DEAD_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val deathId = row.deathRegisterId ?: throw IllegalArgumentException("EMERGENCY_DEATH_CERTIFICATE_NOT_FILED")
    return statutoryService.deathCertificateHtml(deathId, row.hospitalId)
  }

  @Transactional(readOnly = true)
  fun printBroughtDeadRegister(hospitalId: UUID?): String {
    val rows = broughtDeadRepository.findAllForHospital(hospitalId)
    val body =
      buildString {
        append("<h1>Brought Dead / DOA Register</h1>")
        append("<p class=\"muted\">${escape(hospitalId?.let { hospitalName(it) } ?: "All hospitals")}</p>")
        append(
          "<table><thead><tr><th>Declared</th><th>Type</th><th>Patient</th><th>Brought by / from</th><th>Cause</th><th>Police / MLC</th><th>Death cert / MRD</th></tr></thead><tbody>",
        )
        rows.forEach { row ->
          val patient = patientRecordRepository.findById(row.patientId).orElse(null)
          append("<tr>")
          append("<td>${formatInstant(row.declaredAt)}</td>")
          append("<td>${escape(row.recordType)}</td>")
          append("<td>${escape(patientName(patient))}<br/>${escape(patient?.mrn ?: row.patientId.toString())}</td>")
          append("<td>${escape(listOfNotNull(row.broughtByName, row.broughtFrom).joinToString(" / "))}</td>")
          append("<td>${escape(row.causeOfDeath ?: "")}</td>")
          append("<td>${if (row.policeCase) "Yes" else "No"}${row.mlcRecordId?.let { "<br/>MLC ${escape(it.toString().take(8))}" } ?: ""}</td>")
          append("<td>${escape(row.deathCertificateNumber ?: "")}<br/>MRD ${escape(row.mrdReference ?: "")} (${escape(row.mrdStatus)})</td>")
          append("</tr>")
        }
        append("</tbody></table>")
        append("<div class=\"sign\"><div>Date: ${formatInstant(Instant.now())}</div><div>Medical Superintendent / Authorised Signatory</div></div>")
      }
    return htmlDocument(title = "Brought Dead / DOA Register", body = body)
  }

  // ---- Indian emergency protocols + stock alerts + equipment checks -----------

  @Transactional(readOnly = true)
  fun listProtocols(hospitalId: UUID?): List<ProtocolView> {
    val orderSets = orderSetTemplateRepository.listActive(hospitalId)
    return protocolRepository.findActiveForHospital(hospitalId).map { protocol ->
      ProtocolView.from(protocol, orderSets.firstOrNull { it.code == protocol.linkedOrderSetCode }?.id)
    }
  }

  @Transactional
  fun applyProtocol(
    id: UUID,
    dto: ProtocolApplyDto,
    principal: SquamedPrincipal,
    hospitalId: UUID?,
  ): ProtocolApplicationView {
    val protocol = protocolRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_PROTOCOL_NOT_FOUND") }
    if (protocol.hospitalId != null) requireSameHospital(hospitalId, protocol.hospitalId)
    val hid = hospitalId ?: protocol.hospitalId ?: throw IllegalArgumentException("EMERGENCY_HOSPITAL_REQUIRED")
    val reg = dto.registrationId?.let { findRegistration(it, hid) }
    var patientId = dto.patientId ?: reg?.patientId
    val resolvedEncounterId =
      dto.encounterId?.let { rawId ->
        val core = encounterRepository.findById(rawId).orElse(null)
        if (core != null) {
          requireSameHospital(hid, core.hospitalId)
          if (patientId == null) patientId = core.patientId
          core.id
        } else {
          val ed = edEncounterRepository.findById(rawId).orElseThrow { IllegalArgumentException("ENCOUNTER_NOT_FOUND") }
          requireSameHospital(hid, ed.hospitalId)
          if (patientId == null) patientId = ed.patientId
          encounterService
            .startEncounter(
              patientId = ed.patientId,
              reason = ed.chiefComplaint,
              chiefComplaint = ed.chiefComplaint,
              hospitalId = ed.hospitalId,
              principal = principal,
              encounterType = "emergency",
            ).id
        }
      }
    val orderSets = orderSetTemplateRepository.listActive(hid)
    val orderSet = protocol.linkedOrderSetCode?.let { code -> orderSets.firstOrNull { it.code == code } }
    var ordersPlaced = 0
    if (dto.applyOrderSet != false && resolvedEncounterId != null && orderSet != null) {
      val orders =
        clinicalSafetyService.applyOrderSet(
          orderSet.id!!,
          ApplyTemplateDto(encounterId = resolvedEncounterId),
          principal,
          hid,
        )
      ordersPlaced = orders.size
    }
    val row =
      protocolApplicationRepository.save(
        ProtocolApplication(
          hospitalId = hid,
          protocolId = protocol.id!!,
          registrationId = reg?.id ?: dto.registrationId,
          patientId = patientId,
          encounterId = resolvedEncounterId,
          linkedOrderSetId = orderSet?.id,
          linkedOrderSetCode = orderSet?.code ?: protocol.linkedOrderSetCode,
          ordersPlaced = ordersPlaced,
          appliedBy = principal.userId,
          appliedAt = Instant.now(),
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = principal.userId },
      )
    return ProtocolApplicationView.from(row)
  }

  @Transactional(readOnly = true)
  fun listProtocolApplications(
    registrationId: UUID?,
    hospitalId: UUID?,
  ): List<ProtocolApplicationView> = protocolApplicationRepository.search(hospitalId, registrationId).map { ProtocolApplicationView.from(it) }

  @Transactional(readOnly = true)
  fun listStockAlerts(hospitalId: UUID?): List<StockAlertView> {
    val hid = hospitalId ?: return emptyList()
    val stocks = pharmacyStockRepository.findAllForHospital(hid).filter { it.isActive }
    val alerts = mutableListOf<StockAlertView>()
    STOCK_TARGETS.forEach { target ->
      val matching = stocks.filter { stock -> target.keywords.any { stock.drugName.lowercase().contains(it) } }
      if (matching.isEmpty()) {
        val key = "${target.alertKey}:none"
        val ack = stockAlertRepository.findByHospitalIdAndAlertKey(hid, key)
        alerts +=
          StockAlertView(
            alertKey = key,
            alertType = target.alertType,
            itemKeyword = target.itemKeyword,
            stockId = null,
            drugName = target.label,
            quantityOnHand = 0,
            reorderLevel = target.threshold,
            status = if (ack?.status == "acknowledged") "acknowledged" else "open",
            acknowledgedBy = ack?.acknowledgedBy,
            acknowledgedAt = ack?.acknowledgedAt,
            notes = ack?.notes,
          )
      } else {
        matching.forEach { stock ->
          val threshold = maxOf(stock.reorderLevel, target.threshold)
          if (stock.quantityOnHand <= threshold) {
            val key = "${target.alertKey}:${stock.id}"
            val ack = stockAlertRepository.findByHospitalIdAndAlertKey(hid, key)
            alerts +=
              StockAlertView(
                alertKey = key,
                alertType = target.alertType,
                itemKeyword = target.itemKeyword,
                stockId = stock.id,
                drugName = stock.drugName,
                quantityOnHand = stock.quantityOnHand,
                reorderLevel = threshold,
                status = if (ack?.status == "acknowledged") "acknowledged" else "open",
                acknowledgedBy = ack?.acknowledgedBy,
                acknowledgedAt = ack?.acknowledgedAt,
                notes = ack?.notes,
              )
          }
        }
      }
    }
    return alerts.sortedWith(compareBy({ it.status != "open" }, { it.alertType }, { it.drugName ?: "" }))
  }

  @Transactional
  fun acknowledgeStockAlert(
    dto: StockAlertAckDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): StockAlertView {
    val hid = hospitalId ?: throw IllegalArgumentException("EMERGENCY_HOSPITAL_REQUIRED")
    val key = dto.alertKey?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("EMERGENCY_STOCK_ALERT_KEY_REQUIRED")
    val row =
      stockAlertRepository.findByHospitalIdAndAlertKey(hid, key) ?: EmergencyStockAlert(
        hospitalId = hid,
        alertKey = key,
        alertType = dto.alertType?.trim()?.ifEmpty { null } ?: "emergency_stock",
      )
    row.alertType = dto.alertType?.trim()?.ifEmpty { null } ?: row.alertType
    row.itemKeyword = dto.itemKeyword?.trim()?.ifEmpty { null } ?: row.itemKeyword
    row.stockId = dto.stockId ?: row.stockId
    row.drugName = dto.drugName?.trim()?.ifEmpty { null } ?: row.drugName
    row.quantityOnHand = dto.quantityOnHand ?: row.quantityOnHand
    row.reorderLevel = dto.reorderLevel ?: row.reorderLevel
    row.status = "acknowledged"
    row.acknowledgedBy = actorId
    row.acknowledgedAt = Instant.now()
    row.notes = dto.notes?.trim()?.ifEmpty { null } ?: row.notes
    if (row.createdBy == null) row.createdBy = actorId
    row.updatedBy = actorId
    val saved = stockAlertRepository.save(row)
    return StockAlertView(
      saved.alertKey,
      saved.alertType,
      saved.itemKeyword,
      saved.stockId,
      saved.drugName,
      saved.quantityOnHand,
      saved.reorderLevel,
      saved.status,
      saved.acknowledgedBy,
      saved.acknowledgedAt,
      saved.notes,
    )
  }

  @Transactional
  fun createEquipmentCheck(
    dto: EquipmentCheckCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): EquipmentCheckView {
    val hid = hospitalId ?: throw IllegalArgumentException("EMERGENCY_HOSPITAL_REQUIRED")
    val type =
      dto.equipmentType
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("EMERGENCY_EQUIPMENT_TYPE_REQUIRED")
    if (type !in EQUIPMENT_TYPES) throw IllegalArgumentException("EMERGENCY_EQUIPMENT_TYPE_INVALID")
    val name = dto.equipmentName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("EMERGENCY_EQUIPMENT_NAME_REQUIRED")
    val status =
      dto.status
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "ok"
    if (status !in EQUIPMENT_STATUSES) throw IllegalArgumentException("EMERGENCY_EQUIPMENT_STATUS_INVALID")
    val checkedAt = dto.checkedAt ?: Instant.now()
    val nextDueAt = dto.nextDueAt ?: checkedAt.plus(Duration.ofHours(24))
    val row =
      equipmentCheckRepository.save(
        EmergencyEquipmentCheck(
          hospitalId = hid,
          equipmentType = type,
          equipmentName = name.take(200),
          location = dto.location?.trim()?.ifEmpty { null },
          status = status,
          checklistItems = dto.checklistItems?.trim()?.ifEmpty { null },
          findings = dto.findings?.trim()?.ifEmpty { null },
          correctiveAction = dto.correctiveAction?.trim()?.ifEmpty { null },
          checkedBy = actorId,
          checkedAt = checkedAt,
          nextDueAt = nextDueAt,
        ).also { it.createdBy = actorId },
      )
    return EquipmentCheckView.from(row)
  }

  @Transactional(readOnly = true)
  fun listEquipmentChecks(
    equipmentType: String?,
    hospitalId: UUID?,
  ): List<EquipmentCheckView> =
    equipmentCheckRepository.search(hospitalId, equipmentType?.trim()?.lowercase()?.ifEmpty { null }).map { EquipmentCheckView.from(it) }

  // ---- EMS / ambulance dispatch + tracking + handover -------------------------

  @Transactional
  fun createAmbulance(
    dto: AmbulanceCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AmbulanceView {
    val hid = hospitalId ?: throw IllegalArgumentException("EMERGENCY_HOSPITAL_REQUIRED")
    val vehicle = dto.vehicleNumber?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("EMERGENCY_AMBULANCE_NUMBER_REQUIRED")
    if (ambulanceRepository.findByHospitalIdAndVehicleNumber(hid, vehicle) != null) {
      throw IllegalStateException("EMERGENCY_AMBULANCE_EXISTS")
    }
    val type = (
      dto.type
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "BLS"
    )
    if (type !in AMBULANCE_TYPES) throw IllegalArgumentException("EMERGENCY_AMBULANCE_TYPE_INVALID")
    val status =
      dto.status
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "available"
    if (status !in AMBULANCE_STATUSES) throw IllegalArgumentException("EMERGENCY_AMBULANCE_STATUS_INVALID")
    val row =
      ambulanceRepository.save(
        Ambulance(
          hospitalId = hid,
          vehicleNumber = vehicle.take(40),
          callSign = dto.callSign?.trim()?.ifEmpty { null },
          type = type,
          makeModel = dto.makeModel?.trim()?.ifEmpty { null },
          capacity = dto.capacity,
          status = status,
          driverName = dto.driverName?.trim()?.ifEmpty { null },
          driverPhone = dto.driverPhone?.trim()?.ifEmpty { null },
          lastLat = dto.lastLat,
          lastLng = dto.lastLng,
          lastLocationLabel = dto.lastLocationLabel?.trim()?.ifEmpty { null },
          lastLocationAt = if (dto.lastLat != null || dto.lastLng != null || !dto.lastLocationLabel.isNullOrBlank()) Instant.now() else null,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return AmbulanceView.from(row)
  }

  @Transactional
  fun updateAmbulance(
    id: UUID,
    dto: AmbulanceCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AmbulanceView {
    val row = ambulanceRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_AMBULANCE_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    dto.vehicleNumber?.trim()?.ifEmpty { null }?.let { vehicle ->
      if (vehicle != row.vehicleNumber && ambulanceRepository.findByHospitalIdAndVehicleNumber(row.hospitalId, vehicle) != null) {
        throw IllegalStateException("EMERGENCY_AMBULANCE_EXISTS")
      }
      row.vehicleNumber = vehicle.take(40)
    }
    dto.callSign?.let { row.callSign = it.trim().ifEmpty { null } }
    dto.type?.trim()?.uppercase()?.ifEmpty { null }?.let { type ->
      if (type !in AMBULANCE_TYPES) throw IllegalArgumentException("EMERGENCY_AMBULANCE_TYPE_INVALID")
      row.type = type
    }
    dto.makeModel?.let { row.makeModel = it.trim().ifEmpty { null } }
    dto.capacity?.let { row.capacity = it }
    dto.status?.trim()?.lowercase()?.ifEmpty { null }?.let { status ->
      if (status !in AMBULANCE_STATUSES) throw IllegalArgumentException("EMERGENCY_AMBULANCE_STATUS_INVALID")
      row.status = status
    }
    dto.driverName?.let { row.driverName = it.trim().ifEmpty { null } }
    dto.driverPhone?.let { row.driverPhone = it.trim().ifEmpty { null } }
    if (dto.lastLat != null || dto.lastLng != null || !dto.lastLocationLabel.isNullOrBlank()) {
      row.lastLat = dto.lastLat ?: row.lastLat
      row.lastLng = dto.lastLng ?: row.lastLng
      row.lastLocationLabel = dto.lastLocationLabel?.trim()?.ifEmpty { null } ?: row.lastLocationLabel
      row.lastLocationAt = Instant.now()
    }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    return AmbulanceView.from(ambulanceRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun listAmbulances(hospitalId: UUID?): List<AmbulanceView> = ambulanceRepository.findAllForHospital(hospitalId).map { AmbulanceView.from(it) }

  @Transactional
  fun createEmt(
    dto: EmtCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): EmtView {
    val hid = hospitalId ?: throw IllegalArgumentException("EMERGENCY_HOSPITAL_REQUIRED")
    val name = dto.fullName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("EMERGENCY_EMT_NAME_REQUIRED")
    val role = (
      dto.role
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "EMT"
    )
    if (role !in EMT_ROLES) throw IllegalArgumentException("EMERGENCY_EMT_ROLE_INVALID")
    val status =
      dto.status
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "active"
    if (status !in EMT_STATUSES) throw IllegalArgumentException("EMERGENCY_EMT_STATUS_INVALID")
    dto.ambulanceId?.let { aid ->
      val amb = ambulanceRepository.findById(aid).orElseThrow { IllegalArgumentException("EMERGENCY_AMBULANCE_NOT_FOUND") }
      requireSameHospital(hid, amb.hospitalId)
    }
    val row =
      emtRepository.save(
        Emt(
          hospitalId = hid,
          fullName = name.take(160),
          role = role,
          certificationNo = dto.certificationNo?.trim()?.ifEmpty { null },
          certificationExpiry = dto.certificationExpiry,
          phone = dto.phone?.trim()?.ifEmpty { null },
          status = status,
          ambulanceId = dto.ambulanceId,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return EmtView.from(row)
  }

  @Transactional
  fun updateEmt(
    id: UUID,
    dto: EmtCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): EmtView {
    val row = emtRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_EMT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    dto.fullName
      ?.trim()
      ?.ifEmpty { null }
      ?.let { row.fullName = it.take(160) }
    dto.role?.trim()?.uppercase()?.ifEmpty { null }?.let { role ->
      if (role !in EMT_ROLES) throw IllegalArgumentException("EMERGENCY_EMT_ROLE_INVALID")
      row.role = role
    }
    dto.certificationNo?.let { row.certificationNo = it.trim().ifEmpty { null } }
    dto.certificationExpiry?.let { row.certificationExpiry = it }
    dto.phone?.let { row.phone = it.trim().ifEmpty { null } }
    dto.status?.trim()?.lowercase()?.ifEmpty { null }?.let { status ->
      if (status !in EMT_STATUSES) throw IllegalArgumentException("EMERGENCY_EMT_STATUS_INVALID")
      row.status = status
    }
    dto.ambulanceId?.let { aid ->
      val amb = ambulanceRepository.findById(aid).orElseThrow { IllegalArgumentException("EMERGENCY_AMBULANCE_NOT_FOUND") }
      requireSameHospital(row.hospitalId, amb.hospitalId)
      row.ambulanceId = aid
    }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    return EmtView.from(emtRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun listEmts(hospitalId: UUID?): List<EmtView> = emtRepository.findAllForHospital(hospitalId).map { EmtView.from(it) }

  @Transactional
  fun createDispatch(
    dto: DispatchCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DispatchView {
    val hid = hospitalId ?: throw IllegalArgumentException("EMERGENCY_HOSPITAL_REQUIRED")
    val ambulanceId = dto.ambulanceId ?: throw IllegalArgumentException("EMERGENCY_AMBULANCE_REQUIRED")
    val ambulance = ambulanceRepository.findById(ambulanceId).orElseThrow { IllegalArgumentException("EMERGENCY_AMBULANCE_NOT_FOUND") }
    requireSameHospital(hid, ambulance.hospitalId)
    dto.emtLeadId?.let { eid ->
      val emt = emtRepository.findById(eid).orElseThrow { IllegalArgumentException("EMERGENCY_EMT_NOT_FOUND") }
      requireSameHospital(hid, emt.hospitalId)
    }
    val reg = dto.registrationId?.let { findRegistration(it, hid) }
    val patientId = dto.patientId ?: reg?.patientId
    val callType =
      dto.callType
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "emergency"
    if (callType !in DISPATCH_CALL_TYPES) throw IllegalArgumentException("EMERGENCY_DISPATCH_CALL_TYPE_INVALID")
    val priority =
      dto.priority
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "routine"
    if (priority !in DISPATCH_PRIORITIES) throw IllegalArgumentException("EMERGENCY_DISPATCH_PRIORITY_INVALID")
    val status =
      dto.status
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "requested"
    if (status !in DISPATCH_STATUSES) throw IllegalArgumentException("EMERGENCY_DISPATCH_STATUS_INVALID")
    val dispatchNumber = dto.dispatchNumber?.trim()?.ifEmpty { null } ?: nextDispatchNumber(hid)
    if (dispatchRepository.findByHospitalIdAndDispatchNumber(hid, dispatchNumber) != null) {
      throw IllegalStateException("EMERGENCY_DISPATCH_NUMBER_EXISTS")
    }
    val now = Instant.now()
    val row =
      AmbulanceDispatch(
        hospitalId = hid,
        dispatchNumber = dispatchNumber.take(50),
        ambulanceId = ambulanceId,
        emtLeadId = dto.emtLeadId,
        callType = callType,
        priority = priority,
        patientId = patientId,
        registrationId = reg?.id ?: dto.registrationId,
        pickupLocation = dto.pickupLocation?.trim()?.ifEmpty { null },
        pickupLat = dto.pickupLat,
        pickupLng = dto.pickupLng,
        dropLocation = dto.dropLocation?.trim()?.ifEmpty { null },
        destinationHospital = dto.destinationHospital?.trim()?.ifEmpty { null },
        requestSource = dto.requestSource?.trim()?.ifEmpty { null },
        requesterName = dto.requesterName?.trim()?.ifEmpty { null },
        requesterPhone = dto.requesterPhone?.trim()?.ifEmpty { null },
        status = status,
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId }
    applyDispatchStatus(row, status, now)
    val saved = dispatchRepository.save(row)
    syncAmbulanceFromDispatch(ambulance, saved, status, now)
    ambulanceRepository.save(ambulance)
    return DispatchView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listDispatches(
    status: String?,
    hospitalId: UUID?,
  ): List<DispatchView> = dispatchRepository.search(hospitalId, status?.trim()?.lowercase()?.ifEmpty { null }).map { DispatchView.from(it) }

  @Transactional
  fun updateDispatchStatus(
    id: UUID,
    dto: DispatchStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DispatchView {
    val row = dispatchRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_DISPATCH_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("EMERGENCY_DISPATCH_STATUS_REQUIRED")
    if (status !in DISPATCH_STATUSES) throw IllegalArgumentException("EMERGENCY_DISPATCH_STATUS_INVALID")
    val now = Instant.now()
    row.status = status
    applyDispatchStatus(row, status, now)
    if (dto.lat != null || dto.lng != null || !dto.trackingLabel.isNullOrBlank()) {
      row.currentLat = dto.lat ?: row.currentLat
      row.currentLng = dto.lng ?: row.currentLng
      row.trackingLabel = dto.trackingLabel?.trim()?.ifEmpty { null } ?: row.trackingLabel
      row.lastPingAt = now
    }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    val saved = dispatchRepository.save(row)
    val ambulance = ambulanceRepository.findById(saved.ambulanceId).orElse(null)
    if (ambulance != null) {
      syncAmbulanceFromDispatch(ambulance, saved, status, now)
      ambulance.updatedBy = actorId
      ambulanceRepository.save(ambulance)
    }
    return DispatchView.from(saved)
  }

  @Transactional
  fun pingDispatchLocation(
    id: UUID,
    dto: DispatchLocationDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DispatchView {
    val row = dispatchRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_DISPATCH_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val now = Instant.now()
    if (dto.lat != null) row.currentLat = dto.lat
    if (dto.lng != null) row.currentLng = dto.lng
    dto.trackingLabel?.let { row.trackingLabel = it.trim().ifEmpty { null } }
    row.lastPingAt = now
    row.updatedBy = actorId
    val saved = dispatchRepository.save(row)
    ambulanceRepository.findById(saved.ambulanceId).orElse(null)?.let { amb ->
      amb.lastLat = saved.currentLat ?: amb.lastLat
      amb.lastLng = saved.currentLng ?: amb.lastLng
      amb.lastLocationLabel = saved.trackingLabel ?: amb.lastLocationLabel
      amb.lastLocationAt = now
      amb.updatedBy = actorId
      ambulanceRepository.save(amb)
    }
    return DispatchView.from(saved)
  }

  @Transactional
  fun createDispatchHandover(
    id: UUID,
    dto: DispatchHandoverDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): EmsHandoverView {
    val row = dispatchRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_DISPATCH_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    row.handoverId?.let { handoverId ->
      emsRepository.findById(handoverId).orElse(null)?.let { return EmsHandoverView.from(it) }
    }
    dto.gcs?.let { if (it !in 3..15) throw IllegalArgumentException("EMERGENCY_GCS_INVALID") }
    val ambulance = ambulanceRepository.findById(row.ambulanceId).orElse(null)
    val emt = row.emtLeadId?.let { emtRepository.findById(it).orElse(null) }
    val now = Instant.now()
    val handover =
      emsRepository.save(
        EmsHandover(
          hospitalId = row.hospitalId,
          registrationId = row.registrationId,
          patientId = row.patientId,
          agency = dto.agency?.trim()?.ifEmpty { null } ?: "Hospital EMS",
          ambulanceUnit = dto.ambulanceUnit?.trim()?.ifEmpty { null } ?: ambulance?.vehicleNumber ?: ambulance?.callSign,
          crewLead = dto.crewLead?.trim()?.ifEmpty { null } ?: emt?.fullName,
          eta = dto.eta,
          handoverAt = dto.handoverAt ?: now,
          prehospitalVitals = dto.prehospitalVitals?.trim()?.ifEmpty { null },
          interventions = dto.interventions?.trim()?.ifEmpty { null },
          gcs = dto.gcs,
          mechanism = dto.mechanism?.trim()?.ifEmpty { null },
          status = "received",
          notes = dto.notes?.trim()?.ifEmpty { null },
          recordedBy = actorId,
          dispatchId = row.id,
          ambulanceId = row.ambulanceId,
          emtId = row.emtLeadId,
        ).also { it.createdBy = actorId },
      )
    row.handoverId = handover.id
    row.status = "handover"
    row.handoverAt = handover.handoverAt
    row.updatedBy = actorId
    dispatchRepository.save(row)
    ambulance?.let { amb ->
      amb.status = "available"
      amb.updatedBy = actorId
      ambulanceRepository.save(amb)
    }
    return EmsHandoverView.from(handover)
  }

  // ---- Emergency cashless / free treatment + deposit waiver -------------------

  @Transactional
  fun createCashlessAuthorization(
    dto: CashlessCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): CashlessView {
    val hid = hospitalId ?: throw IllegalArgumentException("EMERGENCY_HOSPITAL_REQUIRED")
    val reg = dto.registrationId?.let { findRegistration(it, hid) }
    val patientId = dto.patientId ?: reg?.patientId ?: throw IllegalArgumentException("EMERGENCY_PATIENT_REQUIRED")
    val schemeType = (
      dto.schemeType
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "pmjay"
    )
    if (schemeType !in SCHEME_TYPES) throw IllegalArgumentException("EMERGENCY_SCHEME_TYPE_INVALID")
    val amount = dto.requestedAmountInr ?: BigDecimal.ZERO
    if (amount.signum() < 0) throw IllegalArgumentException("EMERGENCY_AMOUNT_INVALID")
    val row =
      cashlessRepository.save(
        EmergencyCashlessAuthorization(
          hospitalId = hid,
          registrationId = reg?.id ?: dto.registrationId,
          patientId = patientId,
          schemeType = schemeType,
          schemeName = dto.schemeName?.trim()?.ifEmpty { null },
          schemeCode = dto.schemeCode?.trim()?.ifEmpty { null },
          beneficiaryId = dto.beneficiaryId?.trim()?.ifEmpty { null },
          packageCode = dto.packageCode?.trim()?.ifEmpty { null },
          packageName = dto.packageName?.trim()?.ifEmpty { null },
          preauthReference = dto.preauthReference?.trim()?.ifEmpty { null },
          requestedAmountInr = amount,
          status = "requested",
          requestedBy = actorId,
          requestedAt = Instant.now(),
          validUntil = dto.validUntil,
          documentsNotes = dto.documentsNotes?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return CashlessView.from(row)
  }

  @Transactional(readOnly = true)
  fun listCashlessAuthorizations(
    registrationId: UUID?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<CashlessView> = cashlessRepository.search(hospitalId, registrationId, patientId).map { CashlessView.from(it) }

  @Transactional
  fun decideCashlessAuthorization(
    id: UUID,
    dto: CashlessDecisionDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): CashlessView {
    val row = cashlessRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_CASHLESS_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("EMERGENCY_CASHLESS_STATUS_REQUIRED")
    if (status !in setOf("approved", "rejected", "queried")) throw IllegalArgumentException("EMERGENCY_CASHLESS_STATUS_INVALID")
    dto.approvedAmountInr?.let {
      if (it.signum() < 0) throw IllegalArgumentException("EMERGENCY_AMOUNT_INVALID")
      row.approvedAmountInr = it
    }
    if (status == "approved" && row.approvedAmountInr == null) row.approvedAmountInr = row.requestedAmountInr
    row.status = status
    row.decidedBy = actorId
    row.decidedAt = Instant.now()
    dto.decisionNotes?.let { row.decisionNotes = it.trim().ifEmpty { null } }
    dto.preauthReference?.let { row.preauthReference = it.trim().ifEmpty { null } }
    dto.validUntil?.let { row.validUntil = it }
    row.updatedBy = actorId
    return CashlessView.from(cashlessRepository.save(row))
  }

  @Transactional
  fun createDepositWaiver(
    dto: WaiverCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): WaiverView {
    val hid = hospitalId ?: throw IllegalArgumentException("EMERGENCY_HOSPITAL_REQUIRED")
    val reg = dto.registrationId?.let { findRegistration(it, hid) }
    val patientId = dto.patientId ?: reg?.patientId ?: throw IllegalArgumentException("EMERGENCY_PATIENT_REQUIRED")
    val amount = dto.amountInr ?: throw IllegalArgumentException("EMERGENCY_WAIVER_AMOUNT_REQUIRED")
    if (amount.signum() <= 0) throw IllegalArgumentException("EMERGENCY_AMOUNT_INVALID")
    val waiverType =
      dto.waiverType
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "emergency_free_treatment"
    if (waiverType !in WAIVER_TYPES) throw IllegalArgumentException("EMERGENCY_WAIVER_TYPE_INVALID")
    dto.linkedCashlessId?.let { cid ->
      val cashless = cashlessRepository.findById(cid).orElseThrow { IllegalArgumentException("EMERGENCY_CASHLESS_NOT_FOUND") }
      requireSameHospital(hid, cashless.hospitalId)
    }
    val row =
      waiverRepository.save(
        EmergencyDepositWaiver(
          hospitalId = hid,
          registrationId = reg?.id ?: dto.registrationId,
          patientId = patientId,
          amountInr = amount,
          waiverType = waiverType,
          reason = dto.reason?.trim()?.ifEmpty { null },
          status = "requested",
          requestedBy = actorId,
          requestedAt = Instant.now(),
          linkedCashlessId = dto.linkedCashlessId,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return WaiverView.from(row)
  }

  @Transactional(readOnly = true)
  fun listDepositWaivers(
    registrationId: UUID?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<WaiverView> = waiverRepository.search(hospitalId, registrationId, patientId).map { WaiverView.from(it) }

  @Transactional
  fun decideDepositWaiver(
    id: UUID,
    dto: WaiverDecisionDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): WaiverView {
    val row = waiverRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_WAIVER_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("EMERGENCY_WAIVER_STATUS_REQUIRED")
    if (status !in setOf("approved", "rejected")) throw IllegalArgumentException("EMERGENCY_WAIVER_STATUS_INVALID")
    row.status = status
    row.approvedBy = actorId
    row.approvedAt = Instant.now()
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    return WaiverView.from(waiverRepository.save(row))
  }

  // ---- Trauma / mass-casualty activation worklist -----------------------------

  fun activateTraumaResource(
    traumaId: UUID,
    dto: TraumaActivateDto,
    principal: SquamedPrincipal,
    hospitalId: UUID?,
  ): ActivationWorklistView {
    val trauma = traumaRepository.findById(traumaId).orElseThrow { IllegalArgumentException("EMERGENCY_TRAUMA_NOT_FOUND") }
    requireSameHospital(hospitalId, trauma.hospitalId)
    val action =
      dto.action
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("EMERGENCY_ACTIVATION_ACTION_REQUIRED")
    if (action !in ACTIVATION_ACTIONS) throw IllegalArgumentException("EMERGENCY_ACTIVATION_ACTION_INVALID")
    val now = Instant.now()
    val work =
      activationRepository.save(
        EmergencyActivationWorklist(
          hospitalId = trauma.hospitalId,
          incidentId = trauma.massCasualtyIncidentId,
          traumaId = trauma.id,
          registrationId = trauma.registrationId,
          patientId = trauma.patientId,
          actionType = action,
          status = "pending",
          notes = dto.notes?.trim()?.ifEmpty { null },
          triggeredBy = principal.userId,
          triggeredAt = now,
        ).also { it.createdBy = principal.userId },
      )
    try {
      var referenceId: UUID? = null
      when (action) {
        "bed" -> {
          if (trauma.admissionId != null) {
            referenceId = trauma.admissionId
          } else {
            val admission =
              admissionService.admit(
                AdmissionCreateDto(
                  hospitalId = trauma.hospitalId,
                  patientId = trauma.patientId,
                  admissionType = "emergency",
                  bedId = dto.bedId,
                  admissionDiagnosis = "Emergency trauma: ${trauma.mechanism ?: trauma.injuryType ?: "trauma"}",
                  source = "er",
                ),
                principal.userId,
              )
            trauma.admissionId = admission.id
            trauma.bedId = dto.bedId ?: admission.bedId
            referenceId = admission.id
            trauma.registrationId?.let { regId ->
              registrationRepository.findById(regId).orElse(null)?.let { reg ->
                reg.admittedAdmissionId = admission.id
                reg.status = "admitted"
                reg.updatedBy = principal.userId
                registrationRepository.save(reg)
              }
            }
          }
        }

        "ot" -> {
          if (trauma.otScheduleId != null) {
            referenceId = trauma.otScheduleId
          } else {
            val schedule =
              surgeryScheduleRepository.save(
                SurgerySchedule(
                  hospitalId = trauma.hospitalId,
                  patientId = trauma.patientId,
                  admissionId = trauma.admissionId,
                  procedureName = dto.procedureName?.trim()?.ifEmpty { null } ?: "Emergency trauma surgery",
                  procedureCode = "EMERGENCY-TRAUMA",
                  specialty = "emergency",
                  status = "scheduled",
                  scheduledStartAt = now,
                  notes = "Activated from emergency trauma registry ${trauma.id}",
                ).also { it.createdBy = principal.userId },
              )
            dto.otRoomId?.let { roomId ->
              val room = otRoomRepository.findById(roomId).orElseThrow { IllegalArgumentException("EMERGENCY_OT_ROOM_NOT_FOUND") }
              requireSameHospital(trauma.hospitalId, room.hospitalId)
              otAllocationRepository.save(
                OtAllocation(
                  hospitalId = trauma.hospitalId,
                  otRoomId = room.id!!,
                  surgeryScheduleId = schedule.id!!,
                  startTime = now,
                  status = "allocated",
                ).also { it.createdBy = principal.userId },
              )
            }
            trauma.otScheduleId = schedule.id
            trauma.otRequested = true
            referenceId = schedule.id
          }
        }

        "blood_bank" -> {
          if (trauma.bloodReservationId != null) {
            referenceId = trauma.bloodReservationId
          } else if (dto.bloodUnitId != null) {
            val unit = bloodUnitRepository.findById(dto.bloodUnitId).orElseThrow { IllegalArgumentException("EMERGENCY_BLOOD_UNIT_NOT_FOUND") }
            requireSameHospital(trauma.hospitalId, unit.hospitalId)
            if (unit.status != "available") throw IllegalArgumentException("EMERGENCY_BLOOD_UNIT_UNAVAILABLE")
            val reservation =
              bloodReservationRepository.save(
                BloodReservation(
                  hospitalId = trauma.hospitalId,
                  patientId = trauma.patientId,
                  unitId = unit.id!!,
                  reservedFor = trauma.id,
                  status = "reserved",
                  reservedBy = principal.userId,
                ).also { it.createdBy = principal.userId },
              )
            unit.status = "reserved"
            bloodUnitRepository.save(unit)
            trauma.bloodReservationId = reservation.id
            trauma.bloodGroup = dto.bloodGroup
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: unit.bloodGroup
            trauma.bloodUnitsRequired = dto.bloodUnitsRequired ?: 1
            referenceId = reservation.id
          } else {
            trauma.bloodGroup = dto.bloodGroup
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: trauma.bloodGroup
            trauma.bloodUnitsRequired = dto.bloodUnitsRequired ?: trauma.bloodUnitsRequired ?: 1
            trauma.updatedBy = principal.userId
            traumaRepository.save(trauma)
            work.status = "pending"
            work.notes = listOfNotNull(work.notes, "Awaiting blood unit allocation").joinToString("; ")
            work.updatedBy = principal.userId
            return ActivationWorklistView.from(activationRepository.save(work))
          }
        }

        "billing" -> {
          if (trauma.billingActivated) {
            referenceId = trauma.billingChargeId
          } else {
            val charge =
              billingService.postCharge(
                PostChargeDto(
                  patientId = trauma.patientId,
                  hospitalId = trauma.hospitalId,
                  chargeCode = "EMERGENCY-TRAUMA",
                  chargeName = "Emergency trauma activation",
                  category = "emergency",
                  quantity = 1,
                  unitPriceInr = dto.amountInr ?: BigDecimal.ZERO,
                  reason = dto.notes?.trim()?.ifEmpty { null } ?: "Emergency trauma activation",
                  sourceEventId = UUID.nameUUIDFromBytes("emergency-trauma-billing:${trauma.id}".toByteArray()),
                ),
                principal.userId,
                trauma.hospitalId,
              )
            trauma.billingActivated = true
            trauma.billingChargeId = charge.id
            referenceId = charge.id
          }
        }
      }
      trauma.updatedBy = principal.userId
      traumaRepository.save(trauma)
      work.status = "completed"
      work.referenceId = referenceId
      work.completedAt = Instant.now()
      work.updatedBy = principal.userId
      return ActivationWorklistView.from(activationRepository.save(work))
    } catch (e: Exception) {
      work.status = "failed"
      work.errorMessage = e.message ?: "EMERGENCY_ACTIVATION_FAILED"
      work.updatedBy = principal.userId
      activationRepository.save(work)
      throw e
    }
  }

  @Transactional(readOnly = true)
  fun listActivationWorklist(
    incidentId: UUID?,
    traumaId: UUID?,
    hospitalId: UUID?,
  ): List<ActivationWorklistView> = activationRepository.search(hospitalId, incidentId, traumaId).map { ActivationWorklistView.from(it) }

  @Transactional(readOnly = true)
  fun getLookups(hospitalId: UUID?): EmergencyLookupsView {
    val beds =
      (if (hospitalId != null) bedRepository.findByHospitalId(hospitalId) else bedRepository.findAll())
        .map { BedOption(it.id!!, it.label, it.wardId, it.type, it.status) }
    val rooms =
      (if (hospitalId != null) otRoomRepository.findByHospitalId(hospitalId) else otRoomRepository.findAll())
        .map { OtRoomOption(it.id!!, it.name, it.code, it.status) }
    val units =
      bloodUnitRepository
        .findAllForHospital(hospitalId)
        .filter { it.status == "available" }
        .map { BloodUnitOption(it.id!!, it.unitNumber, it.bloodGroup, it.component, it.expiryDate, it.status) }
    val orderSets =
      orderSetTemplateRepository.listActive(hospitalId).map { OrderSetOption(it.id!!, it.code, it.name, it.category) }
    return EmergencyLookupsView(beds, rooms, units, orderSets)
  }

  // ---- helpers ----------------------------------------------------------------

  private fun findMlc(
    id: UUID,
    hospitalId: UUID?,
  ): MlcRecord {
    val row = mlcRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_MLC_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    return row
  }

  private fun findRegistration(
    id: UUID,
    hospitalId: UUID?,
  ): EmergencyRegistration {
    val reg = registrationRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_REGISTRATION_NOT_FOUND") }
    requireSameHospital(hospitalId, reg.hospitalId)
    return reg
  }

  private fun nextMlcNumber(hospitalId: UUID): String {
    val year = Year.now().value
    val prefix = "MLC-$year-"
    val existing = mlcRepository.search(hospitalId, null).mapNotNull { it.mlcNumber }.toSet()
    var seq = existing.size + 1
    while ("$prefix${String.format("%04d", seq)}" in existing) seq++
    return "$prefix${String.format("%04d", seq)}"
  }

  private fun nextDispatchNumber(hospitalId: UUID): String {
    val year = Year.now().value
    val prefix = "DSP-$year-"
    val existing = dispatchRepository.search(hospitalId, null).map { it.dispatchNumber }.toSet()
    var seq = existing.size + 1
    while ("$prefix${String.format("%04d", seq)}" in existing) seq++
    return "$prefix${String.format("%04d", seq)}"
  }

  private fun applyDispatchStatus(
    row: AmbulanceDispatch,
    status: String,
    now: Instant,
  ) {
    when (status) {
      "dispatched" -> {
        row.dispatchedAt = row.dispatchedAt ?: now
      }

      "en_route" -> {
        row.dispatchedAt = row.dispatchedAt ?: now
        row.enRouteAt = row.enRouteAt ?: now
      }

      "on_scene" -> {
        row.dispatchedAt = row.dispatchedAt ?: now
        row.enRouteAt = row.enRouteAt ?: now
        row.onSceneAt = row.onSceneAt ?: now
      }

      "transporting" -> {
        row.dispatchedAt = row.dispatchedAt ?: now
        row.onSceneAt = row.onSceneAt ?: now
        row.patientPickedAt = row.patientPickedAt ?: now
      }

      "arrived" -> {
        row.dispatchedAt = row.dispatchedAt ?: now
        row.arrivedAt = row.arrivedAt ?: now
      }

      "handover" -> {
        row.handoverAt = row.handoverAt ?: now
      }

      "cancelled" -> {
        row.cancelledAt = row.cancelledAt ?: now
      }
    }
  }

  private fun syncAmbulanceFromDispatch(
    ambulance: Ambulance,
    dispatch: AmbulanceDispatch,
    status: String,
    now: Instant,
  ) {
    when (status) {
      "dispatched", "en_route" -> ambulance.status = "dispatched"
      "on_scene" -> ambulance.status = "on_scene"
      "transporting" -> ambulance.status = "transporting"
      "arrived", "handover", "cancelled" -> ambulance.status = "available"
    }
    if (dispatch.currentLat != null || dispatch.currentLng != null || !dispatch.trackingLabel.isNullOrBlank()) {
      ambulance.lastLat = dispatch.currentLat ?: ambulance.lastLat
      ambulance.lastLng = dispatch.currentLng ?: ambulance.lastLng
      ambulance.lastLocationLabel = dispatch.trackingLabel ?: ambulance.lastLocationLabel
      ambulance.lastLocationAt = now
    }
  }

  private fun hospitalName(hospitalId: UUID): String = hospitalRepository.findById(hospitalId).map { it.name }.orElse("Hospital")

  private fun patientName(patient: com.squamed.core.patient.domain.PatientRecord?): String =
    patient?.let { listOfNotNull(it.title, it.firstName, it.middleName, it.lastName).filter { part -> part.isNotBlank() }.joinToString(" ") } ?: ""

  private fun formatInstant(value: Instant?): String =
    value?.let { DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm").withZone(ZoneId.systemDefault()).format(it) } ?: ""

  private fun escape(value: String?): String =
    (value ?: "")
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")

  private fun htmlDocument(
    title: String,
    body: String,
  ): String =
    """
    <!doctype html>
    <html lang="en">
    <head>
      <meta charset="utf-8" />
      <title>${escape(title)}</title>
      <style>
        body { font-family: Georgia, 'Times New Roman', serif; color: #111; margin: 32px; }
        h1 { font-size: 20px; margin: 0 0 4px; }
        .muted { color: #555; margin: 0 0 18px; }
        table { width: 100%; border-collapse: collapse; margin: 16px 0; }
        th, td { border: 1px solid #999; padding: 8px 10px; text-align: left; vertical-align: top; font-size: 14px; }
        th { width: 32%; background: #f5f5f5; font-weight: 600; }
        .sign { margin-top: 48px; display: flex; justify-content: space-between; gap: 24px; }
        @media print { body { margin: 12mm; } }
      </style>
    </head>
    <body>
      $body
      <script>window.onload = function () { window.print(); };</script>
    </body>
    </html>
    """.trimIndent()

  companion object {
    private const val MAX_FIR_COPY_BYTES = 10 * 1024 * 1024
    private val SCHEME_TYPES = setOf("pmjay", "state_scheme", "cghs", "esic", "other")
    private val WAIVER_TYPES = setOf("emergency_free_treatment", "cashless_scheme", "indigent", "other")
    private val EQUIPMENT_TYPES = setOf("emergency_tray", "defibrillator", "crash_cart", "airway_trolley")
    private val EQUIPMENT_STATUSES = setOf("ok", "issue", "overdue")
    private val AMBULANCE_TYPES = setOf("ALS", "BLS", "PATIENT_TRANSPORT", "NEONATAL", "MORTUARY")
    private val AMBULANCE_STATUSES = setOf("available", "dispatched", "on_scene", "transporting", "out_of_service")
    private val EMT_ROLES = setOf("EMT", "PARAMEDIC", "DRIVER", "DOCTOR", "NURSE")
    private val EMT_STATUSES = setOf("active", "inactive", "on_leave")
    private val DISPATCH_CALL_TYPES = setOf("emergency", "interfacility", "event", "mortuary", "patient_transport")
    private val DISPATCH_PRIORITIES = setOf("routine", "urgent", "critical")
    private val DISPATCH_STATUSES = setOf("requested", "dispatched", "en_route", "on_scene", "transporting", "arrived", "handover", "cancelled")
    private val ACTIVATION_ACTIONS = setOf("bed", "ot", "blood_bank", "billing")

    private data class StockTarget(
      val alertKey: String,
      val alertType: String,
      val itemKeyword: String,
      val keywords: List<String>,
      val threshold: Int,
      val label: String,
    )

    private val STOCK_TARGETS =
      listOf(
        StockTarget("asv", "anti_snake_venom", "anti snake venom", listOf("anti snake venom", "anti-snake venom", "snake venom", "asv"), 5, "Anti-snake venom"),
        StockTarget(
          "arv",
          "anti_rabies",
          "anti rabies",
          listOf("anti rabies", "anti-rabies", "rabies vaccine", "rabies immunoglobulin", "anti-rabies vaccine"),
          5,
          "Anti-rabies vaccine / immunoglobulin",
        ),
      )
  }
}
