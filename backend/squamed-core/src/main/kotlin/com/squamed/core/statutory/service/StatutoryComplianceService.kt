package com.squamed.core.statutory.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.audit.repository.AuditLogRepository
import com.squamed.core.contenti18n.service.ContentI18nService
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.statutory.domain.BirthRegister
import com.squamed.core.statutory.domain.BmwLog
import com.squamed.core.statutory.domain.DeathRegister
import com.squamed.core.statutory.domain.IdspNotification
import com.squamed.core.statutory.domain.MlcCase
import com.squamed.core.statutory.domain.NdpsRegister
import com.squamed.core.statutory.domain.PcpndtRegister
import com.squamed.core.statutory.domain.RadiationRegister
import com.squamed.core.statutory.domain.StatutoryLicence
import com.squamed.core.statutory.domain.StatutoryLicenceAlert
import com.squamed.core.statutory.domain.StatutoryPortalSubmission
import com.squamed.core.statutory.repository.BirthRegisterRepository
import com.squamed.core.statutory.repository.BmwBinRepository
import com.squamed.core.statutory.repository.BmwCollectionRepository
import com.squamed.core.statutory.repository.BmwLogRepository
import com.squamed.core.statutory.repository.BmwManifestRepository
import com.squamed.core.statutory.repository.BmwTransportRepository
import com.squamed.core.statutory.repository.ClinicalEstablishmentRegisterRepository
import com.squamed.core.statutory.repository.DeathRegisterRepository
import com.squamed.core.statutory.repository.FireSafetyRegisterRepository
import com.squamed.core.statutory.repository.IdspNotificationRepository
import com.squamed.core.statutory.repository.MlcCaseRepository
import com.squamed.core.statutory.repository.OrganDonationRegisterRepository
import com.squamed.core.statutory.repository.PcpndtRegisterRepository
import com.squamed.core.statutory.repository.RadiationRegisterRepository
import com.squamed.core.statutory.repository.StatutoryLicenceAlertRepository
import com.squamed.core.statutory.repository.StatutoryLicenceRepository
import com.squamed.core.statutory.repository.StatutoryNdpsRegisterRepository
import com.squamed.core.statutory.repository.StatutoryPortalSubmissionRepository
import com.squamed.core.statutory.repository.TransplantCoordinatorRepository
import com.squamed.core.statutory.repository.TransplantLicenceRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

data class PortalSubmitDto(
  val registerType: String? = null,
  val recordId: UUID? = null,
  val portalName: String? = null,
  val endpointUrl: String? = null,
  val reportingWeek: String? = null,
  val year: Int? = null,
)

data class LicenceCreateDto(
  val licenceType: String? = null,
  val licenceNumber: String? = null,
  val authority: String? = null,
  val holderName: String? = null,
  val issuedOn: LocalDate? = null,
  val validUntil: LocalDate? = null,
  val status: String? = null,
  val reminderDaysBefore: Int? = null,
  val documentRef: String? = null,
  val notes: String? = null,
)

data class LicenceUpdateDto(
  val licenceNumber: String? = null,
  val authority: String? = null,
  val holderName: String? = null,
  val issuedOn: LocalDate? = null,
  val validUntil: LocalDate? = null,
  val status: String? = null,
  val reminderDaysBefore: Int? = null,
  val documentRef: String? = null,
  val notes: String? = null,
)

@Service
class StatutoryComplianceService(
  private val portalSubmissionRepository: StatutoryPortalSubmissionRepository,
  private val licenceRepository: StatutoryLicenceRepository,
  private val licenceAlertRepository: StatutoryLicenceAlertRepository,
  private val pcpndtRepository: PcpndtRegisterRepository,
  private val mlcRepository: MlcCaseRepository,
  private val birthRepository: BirthRegisterRepository,
  private val deathRepository: DeathRegisterRepository,
  private val bmwRepository: BmwLogRepository,
  private val bmwManifestRepository: BmwManifestRepository,
  private val bmwCollectionRepository: BmwCollectionRepository,
  private val bmwTransportRepository: BmwTransportRepository,
  private val bmwBinRepository: BmwBinRepository,
  private val idspRepository: IdspNotificationRepository,
  private val radiationRepository: RadiationRegisterRepository,
  private val ndpsRepository: StatutoryNdpsRegisterRepository,
  private val fireRepository: FireSafetyRegisterRepository,
  private val clinicalRepository: ClinicalEstablishmentRegisterRepository,
  private val organRepository: OrganDonationRegisterRepository,
  private val transplantLicenceRepository: TransplantLicenceRepository,
  private val transplantCoordinatorRepository: TransplantCoordinatorRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val hospitalRepository: HospitalRepository,
  private val auditLogRepository: AuditLogRepository,
  private val objectMapper: ObjectMapper,
  private val contentI18nService: ContentI18nService,
  @Value("\${STATUTORY_PORTAL_MODE:sandbox}") private val portalMode: String = "sandbox",
  @Value("\${STATUTORY_PORTAL_URL:}") private val portalBaseUrl: String = "",
) {
  private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

  // --- Portal submission hooks ------------------------------------------------
  @Transactional
  fun submitPortal(
    hospitalId: UUID,
    dto: PortalSubmitDto,
    actorId: UUID?,
  ): StatutoryPortalSubmission {
    val registerType = (dto.registerType ?: throw IllegalArgumentException("PORTAL_REGISTER_TYPE_REQUIRED")).trim().uppercase()
    if (registerType !in REGISTER_TYPES) throw IllegalArgumentException("PORTAL_REGISTER_TYPE_INVALID")
    val portalName = dto.portalName?.trim()?.ifEmpty { null } ?: defaultPortalName(registerType)
    val payload = buildPortalPayload(hospitalId, registerType, dto)
    val endpoint = (dto.endpointUrl?.trim()?.ifEmpty { null } ?: configuredEndpoint(registerType))
    val live = portalMode.trim().equals("live", ignoreCase = true) && !endpoint.isNullOrBlank()
    val record =
      StatutoryPortalSubmission(
        hospitalId = hospitalId,
        registerType = registerType,
        recordId = dto.recordId,
        portalName = portalName,
        endpointUrl = endpoint,
        mode = if (live) "LIVE" else "SANDBOX",
        submittedBy = actorId,
      ).also { it.createdBy = actorId }
    val json = objectMapper.writeValueAsString(payload)
    record.requestPayload = json
    record.submittedAt = Instant.now()
    if (!live) {
      record.status = "SANDBOX_ACCEPTED"
      record.acknowledgementNo = "SBX-$registerType-" +
        UUID
          .randomUUID()
          .toString()
          .take(8)
          .uppercase()
      record.responseDetail = "Sandbox acceptance: payload (${json.length} bytes) validated and queued for $portalName."
    } else {
      try {
        val request =
          HttpRequest
            .newBuilder(URI.create(endpoint!!))
            .timeout(Duration.ofSeconds(20))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json))
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        record.responseDetail = response.body().take(2000)
        if (response.statusCode() in 200..299) {
          record.status = "SUBMITTED"
          record.acknowledgementNo =
            runCatching { objectMapper.readTree(response.body()).path("acknowledgementNo").asText() }
              .getOrNull()
              ?.ifBlank { null }
              ?: "ACK-$registerType-" +
              UUID
                .randomUUID()
                .toString()
                .take(8)
                .uppercase()
        } else {
          record.status = "FAILED"
          record.responseDetail = "HTTP ${response.statusCode()}: ${response.body().take(1200)}"
        }
      } catch (ex: Exception) {
        record.status = "FAILED"
        record.responseDetail = "PORTAL_UNREACHABLE: ${ex.message}".take(1500)
      }
    }
    val saved = portalSubmissionRepository.save(record)
    applySubmissionToRegister(saved, dto)
    return saved
  }

  @Transactional(readOnly = true)
  fun portalSubmissions(
    hospitalId: UUID,
    registerType: String?,
  ): List<StatutoryPortalSubmission> =
    if (registerType.isNullOrBlank()) {
      portalSubmissionRepository.findByHospitalIdOrderBySubmittedAtDesc(hospitalId)
    } else {
      portalSubmissionRepository.findByHospitalIdAndRegisterTypeOrderBySubmittedAtDesc(hospitalId, registerType.trim().uppercase())
    }

  @Transactional(readOnly = true)
  fun portalCsv(hospitalId: UUID): String =
    StatutoryFormats.csv(
      listOf("registerType", "portalName", "recordId", "mode", "status", "acknowledgementNo", "submittedAt", "responseDetail"),
      portalSubmissions(hospitalId, null).map {
        listOf(
          it.registerType,
          it.portalName,
          it.recordId?.toString(),
          it.mode,
          it.status,
          it.acknowledgementNo,
          it.submittedAt?.toString(),
          it.responseDetail,
        )
      },
    )

  // --- Licences + expiry alerting --------------------------------------------
  @Transactional
  fun createLicence(
    hospitalId: UUID,
    dto: LicenceCreateDto,
    actorId: UUID?,
  ): StatutoryLicence {
    val type = (dto.licenceType ?: throw IllegalArgumentException("LICENCE_TYPE_REQUIRED")).trim().uppercase()
    if (type !in LICENCE_TYPES) throw IllegalArgumentException("LICENCE_TYPE_INVALID")
    val number = dto.licenceNumber?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("LICENCE_NUMBER_REQUIRED")
    val reminder = dto.reminderDaysBefore ?: 60
    if (reminder < 0) throw IllegalArgumentException("LICENCE_REMINDER_DAYS_INVALID")
    val status = normalizeLicenceStatus(dto.status ?: "ACTIVE")
    val saved =
      licenceRepository.save(
        StatutoryLicence(
          hospitalId = hospitalId,
          licenceType = type,
          licenceNumber = number,
          authority = dto.authority?.trim()?.ifEmpty { null },
          holderName = dto.holderName?.trim()?.ifEmpty { null },
          issuedOn = dto.issuedOn,
          validUntil = dto.validUntil,
          status = status,
          reminderDaysBefore = reminder,
          documentRef = dto.documentRef?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    evaluateAlerts(hospitalId)
    return saved
  }

  @Transactional
  fun updateLicence(
    id: UUID,
    hospitalId: UUID,
    dto: LicenceUpdateDto,
    actorId: UUID?,
  ): StatutoryLicence {
    val licence = licenceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("LICENCE_NOT_FOUND")
    dto.licenceNumber?.let { licence.licenceNumber = it.trim().ifEmpty { throw IllegalArgumentException("LICENCE_NUMBER_REQUIRED") } }
    dto.authority?.let { licence.authority = it.trim().ifEmpty { null } }
    dto.holderName?.let { licence.holderName = it.trim().ifEmpty { null } }
    dto.issuedOn?.let { licence.issuedOn = it }
    dto.validUntil?.let { licence.validUntil = it }
    dto.status?.let { licence.status = normalizeLicenceStatus(it) }
    dto.reminderDaysBefore?.let {
      if (it < 0) throw IllegalArgumentException("LICENCE_REMINDER_DAYS_INVALID")
      licence.reminderDaysBefore = it
    }
    dto.documentRef?.let { licence.documentRef = it.trim().ifEmpty { null } }
    dto.notes?.let { licence.notes = it.trim().ifEmpty { null } }
    licence.updatedBy = actorId
    val saved = licenceRepository.save(licence)
    evaluateAlerts(hospitalId)
    return saved
  }

  @Transactional(readOnly = true)
  fun licences(
    hospitalId: UUID,
    licenceType: String?,
  ): List<StatutoryLicence> =
    if (licenceType.isNullOrBlank()) {
      licenceRepository.findByHospitalIdOrderByValidUntilAsc(hospitalId)
    } else {
      licenceRepository.findByHospitalIdAndLicenceTypeOrderByValidUntilAsc(hospitalId, licenceType.trim().uppercase())
    }

  @Transactional
  fun evaluateAlerts(
    hospitalId: UUID,
    today: LocalDate = LocalDate.now(),
  ): List<StatutoryLicenceAlert> {
    val licences = licenceRepository.findByHospitalIdOrderByValidUntilAsc(hospitalId)
    licences.filter { it.validUntil != null && it.status != "SURRENDERED" && it.status != "INACTIVE" }.forEach { licence ->
      val due = licence.validUntil!!
      val days = ChronoUnit.DAYS.between(today, due)
      val alertType =
        when {
          days < 0 -> "EXPIRED"
          days == 0L -> "EXPIRES_TODAY"
          days <= licence.reminderDaysBefore -> "EXPIRING_SOON"
          else -> null
        }
      if (alertType != null) {
        val existing = licenceAlertRepository.findByHospitalIdAndLicenceIdAndAlertTypeAndDueOn(hospitalId, licence.id!!, alertType, due)
        if (existing == null) {
          val label = licence.licenceType.replace('_', ' ')
          val message =
            when (alertType) {
              "EXPIRED" -> "$label licence ${licence.licenceNumber} expired on ${StatutoryFormats.formatDate(due)} (${-days} day(s) ago)."
              "EXPIRES_TODAY" -> "$label licence ${licence.licenceNumber} expires today (${StatutoryFormats.formatDate(due)})."
              else -> "$label licence ${licence.licenceNumber} expires in $days day(s) on ${StatutoryFormats.formatDate(due)}."
            }
          licenceAlertRepository.save(
            StatutoryLicenceAlert(
              hospitalId = hospitalId,
              licenceId = licence.id!!,
              alertType = alertType,
              dueOn = due,
              daysRemaining = days.toInt(),
              message = message,
            ),
          )
          licence.lastAlertedAt = Instant.now()
          if (alertType == "EXPIRED" && licence.status == "ACTIVE") licence.status = "EXPIRED"
          licenceRepository.save(licence)
        }
      }
    }
    return licenceAlertRepository.findByHospitalIdAndAcknowledgedFalseOrderByDueOnAsc(hospitalId)
  }

  @Transactional(readOnly = true)
  fun alerts(hospitalId: UUID): List<StatutoryLicenceAlert> = licenceAlertRepository.findByHospitalIdOrderByDueOnAsc(hospitalId)

  @Transactional
  fun acknowledgeAlert(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): StatutoryLicenceAlert {
    val alert = licenceAlertRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("LICENCE_ALERT_NOT_FOUND")
    alert.acknowledged = true
    alert.updatedBy = actorId
    return licenceAlertRepository.save(alert)
  }

  @Transactional(readOnly = true)
  fun licenceCsv(hospitalId: UUID): String =
    StatutoryFormats.csv(
      listOf("licenceType", "licenceNumber", "authority", "holderName", "issuedOn", "validUntil", "status", "reminderDaysBefore"),
      licences(hospitalId, null).map {
        listOf(
          it.licenceType,
          it.licenceNumber,
          it.authority,
          it.holderName,
          it.issuedOn?.toString(),
          it.validUntil?.toString(),
          it.status,
          it.reminderDaysBefore.toString(),
        )
      },
    )

  // --- PCPNDT audit -----------------------------------------------------------
  @Transactional
  fun auditPcpndt(
    id: UUID,
    hospitalId: UUID,
    dto: PcpndtAuditDto,
    actorId: UUID?,
  ): PcpndtRegister {
    val record = pcpndtRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PCPNDT_NOT_FOUND")
    val flags = mutableListOf<String>()
    if (record.indication.isNullOrBlank()) flags.add("indication missing")
    if (record.referringDoctor.isNullOrBlank()) flags.add("referring doctor missing")
    if (record.referredDoctorRegistration.isNullOrBlank()) flags.add("referring doctor registration missing")
    if (record.clinicRegistration.isNullOrBlank()) flags.add("clinic registration missing")
    if (record.patientAge == null) flags.add("patient age missing")
    if (record.gestationalWeeks == null) flags.add("gestational weeks missing")
    val procedureText = record.procedureName.lowercase()
    if (procedureText.contains("sex determination") || procedureText.contains("gender selection") || procedureText.contains("sex selection")) {
      flags.add("procedure wording indicates prohibited sex determination")
    }
    val requested =
      dto.auditStatus
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: if (flags.isEmpty()) "PASS" else "FLAGGED"
    if (requested !in setOf("PASS", "FLAGGED", "PENDING")) throw IllegalArgumentException("PCPNDT_AUDIT_STATUS_INVALID")
    val effective = if (requested == "PASS" && flags.isNotEmpty()) "FLAGGED" else requested
    record.auditStatus = effective
    record.auditNotes =
      listOfNotNull(
        dto.auditNotes?.trim()?.ifEmpty { null },
        if (flags.isNotEmpty()) "Auto checks: " + flags.joinToString("; ") else null,
      ).joinToString(" | ").ifEmpty { null }
    record.auditedBy = actorId
    record.auditedAt = Instant.now()
    record.updatedBy = actorId
    return pcpndtRepository.save(record)
  }

  @Transactional(readOnly = true)
  fun pcpndtAuditCsv(hospitalId: UUID): String =
    StatutoryFormats.csv(
      listOf(
        "registrationNumber",
        "formType",
        "patientName",
        "procedureName",
        "indication",
        "referringDoctor",
        "gestationalWeeks",
        "auditStatus",
        "auditNotes",
      ),
      pcpndtRepository.findByHospitalIdOrderByPerformedAtDesc(hospitalId).map {
        listOf(
          it.registrationNumber,
          it.formType,
          it.patientName,
          it.procedureName,
          it.indication,
          it.referringDoctor,
          it.gestationalWeeks?.toString(),
          it.auditStatus,
          it.auditNotes,
        )
      },
    )

  // --- Government format print / export --------------------------------------
  @Transactional(readOnly = true)
  fun pcpndtFormFHtml(
    id: UUID,
    hospitalId: UUID,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(hospitalId, lang, key, source)
    val r = pcpndtRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PCPNDT_NOT_FOUND")
    val patient = r.patientId?.let { patientRecordRepository.findById(it).orElse(null) }
    val name = r.patientName?.ifBlank { null } ?: StatutoryFormats.patientName(patient)
    return StatutoryFormats.htmlDocument(
      title = tr("statutory.form_f.title", "PCPNDT Form F"),
      lang = lang,
      body =
        """
        <h1>${tr("statutory.form_f.heading", "FORM F - Declaration of Pregnancy / Diagnostic Procedure (PCPNDT Act, 1994)")}</h1>
        <p class="muted">${StatutoryFormats.escape(
          hospitalName(hospitalId),
        )} - ${tr("statutory.field.registration", "Registration")}: ${StatutoryFormats.escape(r.clinicRegistration ?: r.registrationNumber)}</p>
        <table>
          <tr><th>${tr(
          "statutory.field.form_registration_no",
          "Form / registration no.",
        )}</th><td>${StatutoryFormats.escape(r.formType)} / ${StatutoryFormats.escape(r.registrationNumber)}</td></tr>
          <tr><th>${tr("statutory.field.patient_name", "Patient name")}</th><td>${StatutoryFormats.escape(name)}</td></tr>
          <tr><th>${tr("statutory.field.age", "Age")}</th><td>${r.patientAge?.toString() ?: ""}</td></tr>
          <tr><th>${tr("statutory.field.spouse_father_name", "Spouse / father name")}</th><td>${StatutoryFormats.escape(r.spouseName ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.address", "Address")}</th><td>${StatutoryFormats.escape(r.address ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.referred_by_name", "Referred by (name)")}</th><td>${StatutoryFormats.escape(r.referringDoctor ?: "")}</td></tr>
          <tr><th>${tr(
          "statutory.field.referred_doctor_registration",
          "Referred doctor registration",
        )}</th><td>${StatutoryFormats.escape(r.referredDoctorRegistration ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.indication_for_procedure", "Indication for procedure")}</th><td>${StatutoryFormats.escape(r.indication ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.procedure", "Procedure")}</th><td>${StatutoryFormats.escape(r.procedureName)}</td></tr>
          <tr><th>${tr("statutory.field.gestational_weeks", "Gestational weeks")}</th><td>${r.gestationalWeeks?.toString() ?: ""}</td></tr>
          <tr><th>${tr(
          "statutory.field.prior_scan",
          "Prior scan",
        )}</th><td>${if (r.priorScan) tr("statutory.value.yes", "Yes") else tr("statutory.value.no", "No")}</td></tr>
          <tr><th>${tr("statutory.field.procedure_datetime", "Procedure date / time")}</th><td>${StatutoryFormats.formatInstant(r.performedAt)}</td></tr>
          <tr><th>${tr("statutory.field.radiology_order", "Radiology order / study")}</th><td>${StatutoryFormats.escape(
          r.radiologyOrderId?.toString() ?: "",
        )} ${StatutoryFormats.escape(r.studyId?.toString() ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.declared_by", "Declared by")}</th><td>${StatutoryFormats.escape(r.declaredBy ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.audit_status", "Audit status")}</th><td>${StatutoryFormats.escape(r.auditStatus)}</td></tr>
        </table>
        <p class="note">${tr(
          "statutory.form_f.declaration",
          "Declaration: The above procedure is not being performed for determination of sex of the foetus. I declare that the provisions of the Pre-conception and Pre-natal Diagnostic Techniques (Prohibition of Sex Selection) Act, 1994 and the Rules made thereunder have been complied with.",
        )}</p>
        <div class="sign">
          <div>${tr("statutory.field.date", "Date")}: ${StatutoryFormats.formatInstant(r.performedAt)}</div>
          <div>${tr("statutory.signatory.sonologist", "Signature of Registered Medical Practitioner / Sonologist")}</div>
        </div>
        """.trimIndent(),
    )
  }

  @Transactional(readOnly = true)
  fun pcpndtFormIiiHtml(
    id: UUID,
    hospitalId: UUID,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(hospitalId, lang, key, source)
    val r = pcpndtRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("PCPNDT_NOT_FOUND")
    val patient = r.patientId?.let { patientRecordRepository.findById(it).orElse(null) }
    val name = r.patientName?.ifBlank { null } ?: StatutoryFormats.patientName(patient)
    return StatutoryFormats.htmlDocument(
      title = tr("statutory.form_iii.title", "PCPNDT Form III"),
      lang = lang,
      body =
        """
        <h1>${tr("statutory.form_iii.heading", "FORM III - Declaration under the PCPNDT Act, 1994")}</h1>
        <p class="muted">${StatutoryFormats.escape(hospitalName(hospitalId))}</p>
        <table>
          <tr><th>${tr(
          "statutory.field.clinic_registration",
          "Clinic / centre registration",
        )}</th><td>${StatutoryFormats.escape(r.clinicRegistration ?: r.registrationNumber)}</td></tr>
          <tr><th>${tr("statutory.field.patient", "Patient")}</th><td>${StatutoryFormats.escape(name)}</td></tr>
          <tr><th>${tr("statutory.field.procedure", "Procedure")}</th><td>${StatutoryFormats.escape(r.procedureName)}</td></tr>
          <tr><th>${tr("statutory.field.indication", "Indication")}</th><td>${StatutoryFormats.escape(r.indication ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.referred_by", "Referred by")}</th><td>${StatutoryFormats.escape(
          r.referringDoctor ?: "",
        )} (${StatutoryFormats.escape(r.referredDoctorRegistration ?: tr("statutory.value.reg_not_recorded", "Reg. not recorded"))})</td></tr>
          <tr><th>${tr("statutory.field.date", "Date")}</th><td>${StatutoryFormats.formatInstant(r.performedAt)}</td></tr>
          <tr><th>${tr("statutory.field.declared_by", "Declared by")}</th><td>${StatutoryFormats.escape(r.declaredBy ?: "")}</td></tr>
        </table>
        <p class="note">${tr(
          "statutory.form_iii.declaration",
          "I, the undersigned, declare that the diagnostic procedure referred to above was conducted solely for the medical indication recorded and not for sex selection or determination. The records required under the Act and Rules are maintained at this facility.",
        )}</p>
        <div class="sign">
          <div>${tr("statutory.field.date", "Date")}: ${StatutoryFormats.formatInstant(Instant.now())}</div>
          <div>${tr("statutory.signatory.centre_incharge", "Registered Medical Practitioner / Centre In-charge")}</div>
        </div>
        """.trimIndent(),
    )
  }

  @Transactional(readOnly = true)
  fun mlcRegisterHtml(
    hospitalId: UUID,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(hospitalId, lang, key, source)
    val rows = mlcRepository.findAllForHospital(hospitalId)
    val body =
      buildString {
        append("<h1>${tr("statutory.mlc_register.heading", "Medico-Legal Case Register")}</h1>")
        append("<p class=\"muted\">${StatutoryFormats.escape(hospitalName(hospitalId))}</p>")
        append(
          "<table><tr><th>${tr(
            "statutory.field.case_no",
            "Case no.",
          )}</th><th>${tr(
            "statutory.field.patient",
            "Patient",
          )}</th><th>${tr(
            "statutory.field.police_station",
            "Police station",
          )}</th><th>${tr(
            "statutory.field.fir",
            "FIR",
          )}</th><th>${tr(
            "statutory.field.injury",
            "Injury",
          )}</th><th>${tr(
            "statutory.field.police_informed",
            "Police informed",
          )}</th><th>${tr("statutory.field.intimation_status", "Intimation status")}</th><th>${tr("statutory.field.status", "Status")}</th></tr>",
        )
        rows.forEach { m ->
          val p = patientRecordRepository.findById(m.patientId).orElse(null)
          append(
            "<tr><td>${StatutoryFormats.escape(
              m.caseNumber,
            )}</td><td>${StatutoryFormats.escape(StatutoryFormats.patientName(p))} (${StatutoryFormats.escape(p?.mrn ?: "")})</td>" +
              "<td>${StatutoryFormats.escape(
                m.policeStation,
              )}</td><td>${StatutoryFormats.escape(m.firNumber)}</td><td>${StatutoryFormats.escape(m.injuryType)}</td>" +
              "<td>${StatutoryFormats.formatInstant(
                m.informedPoliceAt,
              )}</td><td>${StatutoryFormats.escape(m.policeIntimationStatus)} ${StatutoryFormats.escape(m.policeIntimationRef ?: "")}</td>" +
              "<td>${StatutoryFormats.escape(m.status)}</td></tr>",
          )
        }
        append("</table>")
        append(
          "<div class=\"sign\"><div>${tr(
            "statutory.field.date",
            "Date",
          )}: ${StatutoryFormats.formatInstant(
            Instant.now(),
          )}</div><div>${tr("statutory.signatory.superintendent", "Medical Superintendent / Authorised Signatory")}</div></div>",
        )
      }
    return StatutoryFormats.htmlDocument(tr("statutory.mlc_register.title", "MLC Register"), body, lang)
  }

  @Transactional(readOnly = true)
  fun municipalBirthHtml(
    id: UUID,
    hospitalId: UUID,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(hospitalId, lang, key, source)
    val b = birthRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BIRTH_NOT_FOUND")
    val mother = patientRecordRepository.findById(b.motherPatientId).orElse(null)
    return StatutoryFormats.htmlDocument(
      title = tr("statutory.birth_report.title", "Birth Report to Municipal Registrar"),
      lang = lang,
      body =
        """
        <h1>${tr("statutory.birth_report.heading", "Birth Report for Municipal Registration")}</h1>
        <p class="muted">${StatutoryFormats.escape(
          hospitalName(hospitalId),
        )} (${tr("statutory.birth_report.act", "Reporting institution under Registration of Births and Deaths Act, 1969")})</p>
        <table>
          <tr><th>${tr(
          "statutory.field.hospital_registration_no",
          "Hospital registration no.",
        )}</th><td>${StatutoryFormats.escape(b.registrationNumber)}</td></tr>
          <tr><th>${tr(
          "statutory.field.municipal_registration_no",
          "Municipal registration no.",
        )}</th><td>${StatutoryFormats.escape(b.municipalRegistrationNo ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.child_name", "Child name")}</th><td>${StatutoryFormats.escape(b.babyName ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.sex", "Sex")}</th><td>${StatutoryFormats.escape(b.babySex.uppercase())}</td></tr>
          <tr><th>${tr("statutory.field.birth_datetime", "Date and time of birth")}</th><td>${StatutoryFormats.formatInstant(b.birthAt)}</td></tr>
          <tr><th>${tr(
          "statutory.field.place_of_birth",
          "Place of birth",
        )}</th><td>${StatutoryFormats.escape(b.placeOfBirth ?: hospitalName(hospitalId))}</td></tr>
          <tr><th>${tr("statutory.field.mother", "Mother")}</th><td>${StatutoryFormats.escape(b.motherName ?: StatutoryFormats.patientName(mother))}</td></tr>
          <tr><th>${tr("statutory.field.father", "Father")}</th><td>${StatutoryFormats.escape(b.fatherName ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.birth_weight", "Birth weight (g)")}</th><td>${b.weightGrams?.toString() ?: ""}</td></tr>
          <tr><th>${tr("statutory.field.informant", "Informant")}</th><td>${StatutoryFormats.escape(b.informant ?: "")}</td></tr>
          <tr><th>${tr(
          "statutory.field.reporting_status",
          "Reporting status",
        )}</th><td>${StatutoryFormats.escape(b.municipalStatus)} ${StatutoryFormats.formatInstant(b.municipalReportedAt)}</td></tr>
        </table>
        <div class="sign"><div>${tr(
          "statutory.field.date",
          "Date",
        )}: ${StatutoryFormats.formatInstant(Instant.now())}</div><div>${tr("statutory.signatory.registrar", "Medical Superintendent / Registrar")}</div></div>
        """.trimIndent(),
    )
  }

  @Transactional(readOnly = true)
  fun municipalDeathHtml(
    id: UUID,
    hospitalId: UUID,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(hospitalId, lang, key, source)
    val d = deathRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("DEATH_NOT_FOUND")
    val patient = patientRecordRepository.findById(d.patientId).orElse(null)
    return StatutoryFormats.htmlDocument(
      title = tr("statutory.death_report.title", "Death Report to Municipal Registrar"),
      lang = lang,
      body =
        """
        <h1>${tr("statutory.death_report.heading", "Death Report for Municipal Registration")}</h1>
        <p class="muted">${StatutoryFormats.escape(
          hospitalName(hospitalId),
        )} (${tr("statutory.birth_report.act", "Reporting institution under Registration of Births and Deaths Act, 1969")})</p>
        <table>
          <tr><th>${tr(
          "statutory.field.hospital_registration_no",
          "Hospital registration no.",
        )}</th><td>${StatutoryFormats.escape(d.registrationNumber)}</td></tr>
          <tr><th>${tr(
          "statutory.field.municipal_registration_no",
          "Municipal registration no.",
        )}</th><td>${StatutoryFormats.escape(d.municipalRegistrationNo ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.deceased", "Deceased")}</th><td>${StatutoryFormats.escape(
          StatutoryFormats.patientName(patient),
        )} (MRN ${StatutoryFormats.escape(patient?.mrn ?: "")})</td></tr>
          <tr><th>${tr("statutory.field.age", "Age")}</th><td>${StatutoryFormats.escape(d.ageAtDeath ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.sex", "Sex")}</th><td>${StatutoryFormats.escape(d.sex ?: patient?.gender ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.death_datetime", "Date and time of death")}</th><td>${StatutoryFormats.formatInstant(d.deathAt)}</td></tr>
          <tr><th>${tr(
          "statutory.field.place_of_death",
          "Place of death",
        )}</th><td>${StatutoryFormats.escape(d.placeOfDeath ?: hospitalName(hospitalId))}</td></tr>
          <tr><th>${tr("statutory.field.immediate_cause", "Immediate cause")}</th><td>${StatutoryFormats.escape(d.immediateCause)}</td></tr>
          <tr><th>${tr("statutory.field.antecedent_cause", "Antecedent cause")}</th><td>${StatutoryFormats.escape(d.antecedentCause ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.manner", "Manner")}</th><td>${StatutoryFormats.escape(d.manner ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.informant", "Informant")}</th><td>${StatutoryFormats.escape(d.informant ?: "")}</td></tr>
          <tr><th>${tr(
          "statutory.field.reporting_status",
          "Reporting status",
        )}</th><td>${StatutoryFormats.escape(d.municipalStatus)} ${StatutoryFormats.formatInstant(d.municipalReportedAt)}</td></tr>
        </table>
        <div class="sign"><div>${tr(
          "statutory.field.date",
          "Date",
        )}: ${StatutoryFormats.formatInstant(Instant.now())}</div><div>${tr("statutory.signatory.registrar", "Medical Superintendent / Registrar")}</div></div>
        """.trimIndent(),
    )
  }

  @Transactional(readOnly = true)
  fun aerbFormHtml(
    id: UUID,
    hospitalId: UUID,
    formType: String?,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(hospitalId, lang, key, source)
    val r = radiationRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("RADIATION_NOT_FOUND")
    val form = formType?.trim()?.uppercase()?.ifEmpty { null } ?: r.formType
    val heading =
      when (form) {
        "AERB_FORM_B" -> tr("statutory.aerb.form_b", "AERB Form B - Equipment & Quality Assurance Record")
        "AERB_FORM_C" -> tr("statutory.aerb.form_c", "AERB Form C - Radiation Exposure / Dose Record")
        else -> tr("statutory.aerb.form_a", "AERB Form A - Radiation Facility & Equipment Register")
      }
    return StatutoryFormats.htmlDocument(
      title = form,
      lang = lang,
      body =
        """
        <h1>$heading</h1>
        <p class="muted">${StatutoryFormats.escape(
          hospitalName(hospitalId),
        )} (${tr("statutory.aerb.compliance", "Atomic Energy (Radiation Protection) Rules compliance")})</p>
        <table>
          <tr><th>${tr(
          "statutory.field.aerb_licence_no",
          "AERB licence / registration no.",
        )}</th><td>${StatutoryFormats.escape(r.licenseNo ?: r.registrationNumber ?: "")}</td></tr>
          <tr><th>${tr(
          "statutory.field.equipment",
          "Equipment",
        )}</th><td>${StatutoryFormats.escape(r.equipmentName)} (${StatutoryFormats.escape(r.modality)})</td></tr>
          <tr><th>${tr("statutory.field.equipment_serial", "Equipment serial no.")}</th><td>${StatutoryFormats.escape(r.equipmentSerial ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.room_installation", "Room / installation")}</th><td>${StatutoryFormats.escape(r.roomNo ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.installation_date", "Installation date")}</th><td>${StatutoryFormats.formatDate(r.installationDate)}</td></tr>
          <tr><th>${tr(
          "statutory.field.shielded_room",
          "Shielded room",
        )}</th><td>${if (r.shieldedRoom) tr("statutory.value.yes", "Yes") else tr("statutory.value.no", "No")}</td></tr>
          <tr><th>${tr("statutory.field.operator", "Operator")}</th><td>${StatutoryFormats.escape(r.operatorName ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.last_qa_date", "Last QA / test date")}</th><td>${StatutoryFormats.formatDate(r.lastQaDate)}</td></tr>
          <tr><th>${tr("statutory.field.next_qa_due", "Next QA due")}</th><td>${StatutoryFormats.formatDate(r.nextQaDue)}</td></tr>
          <tr><th>${tr("statutory.field.qa_status", "QA status")}</th><td>${StatutoryFormats.escape(r.qaStatus ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.exposure_date", "Exposure date")}</th><td>${StatutoryFormats.formatDate(r.exposureDate)}</td></tr>
          <tr><th>${tr("statutory.field.dose", "Dose")}</th><td>${r.doseValue?.toPlainString() ?: ""} ${StatutoryFormats.escape(r.doseUnit ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.notes", "Notes")}</th><td>${StatutoryFormats.escape(r.notes ?: "")}</td></tr>
        </table>
        <div class="sign"><div>${tr(
          "statutory.field.date",
          "Date",
        )}: ${StatutoryFormats.formatInstant(
          Instant.now(),
        )}</div><div>${tr("statutory.signatory.radiation_safety_officer", "Radiation Safety Officer / Authorised Signatory")}</div></div>
        """.trimIndent(),
    )
  }

  @Transactional(readOnly = true)
  fun ndpsRegisterHtml(
    hospitalId: UUID,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(hospitalId, lang, key, source)
    val rows = ndpsRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val body =
      buildString {
        append("<h1>${tr("statutory.ndps_register.heading", "NDPS Register (Narcotic Drugs & Psychotropic Substances)")}</h1>")
        append("<p class=\"muted\">${StatutoryFormats.escape(hospitalName(hospitalId))}</p>")
        append(
          "<table><tr><th>${tr(
            "statutory.field.date",
            "Date",
          )}</th><th>${tr(
            "statutory.field.drug",
            "Drug",
          )}</th><th>${tr(
            "statutory.field.batch",
            "Batch",
          )}</th><th>${tr(
            "statutory.field.type",
            "Type",
          )}</th><th>${tr(
            "statutory.field.in",
            "In",
          )}</th><th>${tr(
            "statutory.field.out",
            "Out",
          )}</th><th>${tr(
            "statutory.field.balance",
            "Balance",
          )}</th><th>${tr(
            "statutory.field.patient",
            "Patient",
          )}</th><th>${tr(
            "statutory.field.prescriber",
            "Prescriber",
          )}</th><th>${tr("statutory.field.witness", "Witness")}</th><th>${tr("statutory.field.rx_disposal", "Rx / disposal")}</th></tr>",
        )
        rows.forEach { r ->
          append(
            "<tr><td>${StatutoryFormats.formatInstant(
              r.recordedAt,
            )}</td><td>${StatutoryFormats.escape(r.drugName)}</td><td>${StatutoryFormats.escape(r.batchNumber)}</td>" +
              "<td>${StatutoryFormats.escape(
                r.transactionType,
              )}</td><td>${r.quantityIn.toPlainString()}</td><td>${r.quantityOut.toPlainString()}</td><td>${r.balance.toPlainString()}</td>" +
              "<td>${StatutoryFormats.escape(r.patientName ?: r.patientId?.toString() ?: "")}</td><td>${StatutoryFormats.escape(r.prescriber)}</td>" +
              "<td>${StatutoryFormats.escape(
                r.witnessName,
              )} ${StatutoryFormats.escape(
                r.witnessDesignation ?: "",
              )}</td><td>${StatutoryFormats.escape(r.prescriptionNo ?: r.disposalMethod ?: "")}</td></tr>",
          )
        }
        append(
          "</table><div class=\"sign\"><div>${tr("statutory.field.date", "Date")}: ${StatutoryFormats.formatInstant(
            Instant.now(),
          )}</div><div>${tr("statutory.signatory.chief_pharmacist", "Chief Pharmacist / Medical Superintendent")}</div></div>",
        )
      }
    return StatutoryFormats.htmlDocument(tr("statutory.ndps_register.title", "NDPS Register"), body, lang)
  }

  @Transactional(readOnly = true)
  fun idspWeeklyRows(
    hospitalId: UUID,
    week: String?,
  ): Pair<String, List<IdspNotification>> {
    val targetWeek = week?.trim()?.ifEmpty { null } ?: StatutoryService.isoWeek(Instant.now())
    val rows =
      idspRepository.findByHospitalIdOrderByNotifiedAtDesc(hospitalId).filter {
        (it.reportingWeek ?: StatutoryService.isoWeek(it.notifiedAt)) == targetWeek
      }
    return targetWeek to rows
  }

  @Transactional(readOnly = true)
  fun idspWeeklyHtml(
    hospitalId: UUID,
    week: String?,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(hospitalId, lang, key, source)
    val (targetWeek, rows) = idspWeeklyRows(hospitalId, week)
    val body =
      buildString {
        append("<h1>${tr("statutory.idsp_weekly.heading", "IDSP Weekly Surveillance Report")}</h1>")
        append(
          "<p class=\"muted\">${StatutoryFormats.escape(
            hospitalName(hospitalId),
          )} - ${tr("statutory.field.reporting_week", "Reporting week")} ${StatutoryFormats.escape(targetWeek)}</p>",
        )
        append(
          "<table><tr><th>${tr(
            "statutory.field.disease_code",
            "Disease code",
          )}</th><th>${tr(
            "statutory.field.patient",
            "Patient",
          )}</th><th>${tr(
            "statutory.field.age_sex",
            "Age / sex",
          )}</th><th>${tr(
            "statutory.field.address",
            "Address",
          )}</th><th>${tr(
            "statutory.field.notified_at",
            "Notified at",
          )}</th><th>${tr(
            "statutory.field.facility_code",
            "Facility code",
          )}</th><th>${tr("statutory.field.portal_ref", "Portal ref")}</th><th>${tr("statutory.field.notes", "Notes")}</th></tr>",
        )
        rows.forEach { r ->
          append(
            "<tr><td>${StatutoryFormats.escape(r.diseaseCode)}</td><td>${StatutoryFormats.escape(r.patientName ?: r.patientId.toString())}</td>" +
              "<td>${StatutoryFormats.escape(listOfNotNull(r.age, r.sex).joinToString("/"))}</td><td>${StatutoryFormats.escape(r.address)}</td>" +
              "<td>${StatutoryFormats.formatInstant(r.notifiedAt)}</td><td>${StatutoryFormats.escape(r.facilityCode)}</td>" +
              "<td>${StatutoryFormats.escape(r.portalReference)}</td><td>${StatutoryFormats.escape(r.notes)}</td></tr>",
          )
        }
        append(
          "</table><p class=\"note\">${tr(
            "statutory.idsp_weekly.total",
            "Total notifications in week",
          )}: ${rows.size}. ${tr(
            "statutory.idsp_weekly.note",
            "Report submitted under Integrated Disease Surveillance Programme (IDSP) weekly reporting format.",
          )}</p>",
        )
        append(
          "<div class=\"sign\"><div>${tr(
            "statutory.field.date",
            "Date",
          )}: ${StatutoryFormats.formatInstant(
            Instant.now(),
          )}</div><div>${tr("statutory.signatory.nodal_officer", "Nodal Officer / Medical Superintendent")}</div></div>",
        )
      }
    return StatutoryFormats.htmlDocument("${tr("statutory.idsp_weekly.title", "IDSP Weekly Report")} $targetWeek", body, lang)
  }

  @Transactional(readOnly = true)
  fun idspWeeklyCsv(
    hospitalId: UUID,
    week: String?,
  ): Pair<String, String> {
    val (targetWeek, rows) = idspWeeklyRows(hospitalId, week)
    val csv =
      StatutoryFormats.csv(
        listOf("reportingWeek", "diseaseCode", "patientName", "age", "sex", "address", "notifiedAt", "facilityCode", "status", "portalReference"),
        rows.map {
          listOf(
            targetWeek,
            it.diseaseCode,
            it.patientName ?: it.patientId.toString(),
            it.age,
            it.sex,
            it.address,
            it.notifiedAt.toString(),
            it.facilityCode,
            it.status,
            it.portalReference,
          )
        },
      )
    return targetWeek to csv
  }

  @Transactional(readOnly = true)
  fun bmwAnnualReturn(
    hospitalId: UUID,
    year: Int,
  ): Map<String, Any?> {
    val logs = bmwRepository.findAllForHospital(hospitalId).filter { it.collectedAt.atZone(java.time.ZoneId.of("Asia/Kolkata")).year == year }
    val byCategory =
      logs
        .groupingBy { it.category }
        .eachCount()
        .toSortedMap()
        .mapValues { it.value.toLong() }
    val weightByCategory =
      logs.groupBy { it.category }.mapValues { (_, rows) -> rows.fold(BigDecimal.ZERO) { acc, row -> acc.add(row.weightKg) } }
    val totalWeight = weightByCategory.values.fold(BigDecimal.ZERO, BigDecimal::add)
    val manifests =
      bmwManifestRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId).filter {
        (it.periodFrom?.year == year) || (it.periodTo?.year == year) ||
          (it.periodFrom == null && it.generatedAt?.atZone(java.time.ZoneId.of("Asia/Kolkata"))?.year == year)
      }
    return mapOf(
      "hospitalId" to hospitalId,
      "hospitalName" to hospitalName(hospitalId),
      "year" to year,
      "generatedAt" to Instant.now().toString(),
      "totalCollections" to logs.size,
      "totalWeightKg" to totalWeight,
      "byCategory" to byCategory,
      "weightByCategory" to weightByCategory,
      "manifests" to manifests.size,
      "manifestsHandedOver" to manifests.count { it.status == "HANDED_OVER" },
      "bins" to bmwBinRepository.findByHospitalIdOrderByDepartmentAscBinCodeAsc(hospitalId).size,
      "collections" to bmwCollectionRepository.findByHospitalIdOrderByCollectedAtDesc(hospitalId).size,
      "transportTrips" to bmwTransportRepository.findByHospitalIdOrderByStartedAtDesc(hospitalId).size,
      "entries" to
        logs.map {
          mapOf(
            "category" to it.category,
            "binColor" to (it.binColor ?: StatutoryService.defaultBinColor(it.category)),
            "weightKg" to it.weightKg,
            "manifestNumber" to it.manifestNumber,
            "handedTo" to it.handedTo,
            "collectedAt" to it.collectedAt.toString(),
          )
        },
    )
  }

  @Transactional(readOnly = true)
  fun bmwAnnualReturnHtml(
    hospitalId: UUID,
    year: Int,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(hospitalId, lang, key, source)
    val data = bmwAnnualReturn(hospitalId, year)
    val logs = bmwRepository.findAllForHospital(hospitalId).filter { it.collectedAt.atZone(java.time.ZoneId.of("Asia/Kolkata")).year == year }
    val categorySummary =
      (data["byCategory"] as Map<*, *>).entries.joinToString(", ") { entry -> entry.key.toString() + ": " + entry.value.toString() }
    val body =
      buildString {
        append("<h1>${tr("statutory.bmw_annual.heading", "Bio-Medical Waste Annual Return")} - $year</h1>")
        append(
          "<p class=\"muted\">${StatutoryFormats.escape(
            hospitalName(hospitalId),
          )} (${tr("statutory.bmw_annual.rules", "Bio-Medical Waste Management Rules, 2016 - Form IV annual return")})</p>",
        )
        append("<table>")
        append("<tr><th>${tr("statutory.field.total_collections", "Total collections")}</th><td>${data["totalCollections"]}</td></tr>")
        append(
          "<tr><th>${tr("statutory.field.total_weight_kg", "Total weight (kg)")}</th><td>${(data["totalWeightKg"] as BigDecimal).toPlainString()}</td></tr>",
        )
        append("<tr><th>${tr("statutory.field.colour_wise_counts", "Colour-wise counts")}</th><td>${StatutoryFormats.escape(categorySummary)}</td></tr>")
        append(
          "<tr><th>${tr(
            "statutory.field.manifests",
            "Manifests",
          )}</th><td>${data["manifests"]} (${tr("statutory.field.handed_over", "handed over")}: ${data["manifestsHandedOver"]})</td></tr>",
        )
        append("</table>")
        append(
          "<h2>${tr(
            "statutory.bmw_annual.collection_log",
            "Collection log",
          )}</h2><table><tr><th>${tr(
            "statutory.field.date",
            "Date",
          )}</th><th>${tr(
            "statutory.field.category",
            "Category",
          )}</th><th>${tr(
            "statutory.field.bin_colour",
            "Bin colour",
          )}</th><th>${tr(
            "statutory.field.weight_kg",
            "Weight (kg)",
          )}</th><th>${tr(
            "statutory.field.manifest",
            "Manifest",
          )}</th><th>${tr("statutory.field.handed_to", "Handed to")}</th><th>${tr("statutory.field.department", "Department")}</th></tr>",
        )
        logs.forEach { l ->
          append(
            "<tr><td>${StatutoryFormats.formatInstant(
              l.collectedAt,
            )}</td><td>${StatutoryFormats.escape(
              l.category,
            )}</td><td>${StatutoryFormats.escape(l.binColor ?: StatutoryService.defaultBinColor(l.category))}</td>" +
              "<td>${l.weightKg.toPlainString()}</td><td>${StatutoryFormats.escape(
                l.manifestNumber,
              )}</td><td>${StatutoryFormats.escape(l.handedTo)}</td><td>${StatutoryFormats.escape(l.department)}</td></tr>",
          )
        }
        append(
          "</table><div class=\"sign\"><div>${tr("statutory.field.date", "Date")}: ${StatutoryFormats.formatInstant(
            Instant.now(),
          )}</div><div>${tr("statutory.signatory.bmw_nodal_officer", "Authorised Signatory / BMW Nodal Officer")}</div></div>",
        )
      }
    return StatutoryFormats.htmlDocument("${tr("statutory.bmw_annual.title", "BMW Annual Return")} $year", body, lang)
  }

  @Transactional(readOnly = true)
  fun bmwAnnualReturnCsv(
    hospitalId: UUID,
    year: Int,
  ): String {
    val logs = bmwRepository.findAllForHospital(hospitalId).filter { it.collectedAt.atZone(java.time.ZoneId.of("Asia/Kolkata")).year == year }
    return StatutoryFormats.csv(
      listOf("year", "collectedAt", "category", "binColor", "weightKg", "department", "manifestNumber", "handedTo"),
      logs.map {
        listOf(
          year.toString(),
          it.collectedAt.toString(),
          it.category,
          it.binColor ?: StatutoryService.defaultBinColor(it.category),
          it.weightKg.toPlainString(),
          it.department,
          it.manifestNumber,
          it.handedTo,
        )
      },
    )
  }

  // --- Inspection evidence pack ----------------------------------------------
  @Transactional(readOnly = true)
  fun inspectionEvidencePack(hospitalId: UUID): Map<String, Any?> {
    val licences = licences(hospitalId, null)
    val alerts = evaluateAlertsReadOnly(hospitalId)
    val mlc = mlcRepository.findAllForHospital(hospitalId)
    val births = birthRepository.findAllForHospital(hospitalId)
    val deaths = deathRepository.findAllForHospital(hospitalId)
    val bmw = bmwRepository.findAllForHospital(hospitalId)
    val idsp = idspRepository.findAllForHospital(hospitalId)
    val pcpndt = pcpndtRepository.findByHospitalIdOrderByPerformedAtDesc(hospitalId)
    val radiation = radiationRepository.findByHospitalIdOrderByExposureDateDesc(hospitalId)
    val ndps = ndpsRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val fire = fireRepository.findByHospitalIdOrderByPerformedOnDesc(hospitalId)
    val clinical = clinicalRepository.findByHospitalIdOrderByEntryDateDesc(hospitalId)
    val organ = organRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    val transplantLicences = transplantLicenceRepository.findByHospitalIdOrderByValidUntilAsc(hospitalId)
    val coordinators = transplantCoordinatorRepository.findByHospitalIdOrderByFullNameAsc(hospitalId)
    val manifests = bmwManifestRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId)
    val submissions = portalSubmissionRepository.findByHospitalIdOrderBySubmittedAtDesc(hospitalId)
    val auditEntries = auditLogRepository.findChainedByHospital(hospitalId).size.toLong()
    val checklist =
      listOf(
        mapOf(
          "item" to "Statutory licences recorded (Clinical Establishments, Fire NOC, AERB, Drug, PCPNDT, BMW)",
          "status" to if (licences.isNotEmpty()) "READY" else "GAP",
          "evidence" to licences.size,
        ),
        mapOf(
          "item" to "No expired statutory licence",
          "status" to if (licences.none { it.status == "EXPIRED" }) "READY" else "GAP",
          "evidence" to licences.count { it.status == "EXPIRED" },
        ),
        mapOf("item" to "MLC register maintained with police intimation", "status" to if (mlc.isNotEmpty()) "READY" else "GAP", "evidence" to mlc.size),
        mapOf(
          "item" to "Births and deaths reported to municipal registrar",
          "status" to
            if (births.isNotEmpty() &&
              deaths.isNotEmpty()
            ) {
              "READY"
            } else if (births.isNotEmpty() || deaths.isNotEmpty()) {
              "PARTIAL"
            } else {
              "GAP"
            },
          "evidence" to (births.size + deaths.size),
        ),
        mapOf(
          "item" to "BMW collections, bins and manifests maintained",
          "status" to
            if (bmw.isNotEmpty() && manifests.isNotEmpty()) {
              "READY"
            } else if (bmw.isNotEmpty()) {
              "PARTIAL"
            } else {
              "GAP"
            },
          "evidence" to bmw.size,
        ),
        mapOf(
          "item" to "PCPNDT Form F register audited",
          "status" to
            if (pcpndt.isNotEmpty() &&
              pcpndt.none { it.auditStatus == "PENDING" }
            ) {
              "READY"
            } else if (pcpndt.isNotEmpty()) {
              "PARTIAL"
            } else {
              "GAP"
            },
          "evidence" to pcpndt.size,
        ),
        mapOf("item" to "AERB radiation register and QA records", "status" to if (radiation.isNotEmpty()) "READY" else "GAP", "evidence" to radiation.size),
        mapOf("item" to "NDPS register maintained", "status" to if (ndps.isNotEmpty()) "READY" else "GAP", "evidence" to ndps.size),
        mapOf("item" to "IDSP weekly reporting", "status" to if (idsp.isNotEmpty()) "READY" else "GAP", "evidence" to idsp.size),
        mapOf("item" to "Fire safety checks and NOC", "status" to if (fire.isNotEmpty()) "READY" else "GAP", "evidence" to fire.size),
        mapOf("item" to "Clinical Establishments register", "status" to if (clinical.isNotEmpty()) "READY" else "GAP", "evidence" to clinical.size),
        mapOf(
          "item" to "Organ transplant licence and coordinator appointed",
          "status" to
            if (transplantLicences.isNotEmpty() &&
              coordinators.isNotEmpty()
            ) {
              "READY"
            } else if (transplantLicences.isNotEmpty() ||
              coordinators.isNotEmpty()
            ) {
              "PARTIAL"
            } else {
              "GAP"
            },
          "evidence" to (transplantLicences.size + coordinators.size),
        ),
        mapOf("item" to "Portal submissions logged", "status" to if (submissions.isNotEmpty()) "READY" else "PARTIAL", "evidence" to submissions.size),
        mapOf("item" to "Hash-chained audit trail entries", "status" to if (auditEntries > 0) "READY" else "GAP", "evidence" to auditEntries),
      )
    return mapOf(
      "hospitalId" to hospitalId,
      "hospitalName" to hospitalName(hospitalId),
      "generatedAt" to Instant.now().toString(),
      "licences" to licences,
      "expiryAlerts" to alerts,
      "counts" to
        mapOf(
          "mlc" to mlc.size,
          "births" to births.size,
          "deaths" to deaths.size,
          "bmwLogs" to bmw.size,
          "bmwBins" to bmwBinRepository.findByHospitalIdOrderByDepartmentAscBinCodeAsc(hospitalId).size,
          "bmwManifests" to manifests.size,
          "idsp" to idsp.size,
          "pcpndt" to pcpndt.size,
          "radiation" to radiation.size,
          "ndps" to ndps.size,
          "fireSafety" to fire.size,
          "clinicalEstablishment" to clinical.size,
          "organDonation" to organ.size,
          "transplantLicences" to transplantLicences.size,
          "transplantCoordinators" to coordinators.size,
          "portalSubmissions" to submissions.size,
          "auditEntries" to auditEntries,
        ),
      "checklist" to checklist,
      "ready" to checklist.count { it["status"] == "READY" },
      "gaps" to checklist.count { it["status"] != "READY" },
    )
  }

  @Transactional(readOnly = true)
  fun inspectionEvidencePackHtml(
    hospitalId: UUID,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(hospitalId, lang, key, source)
    val pack = inspectionEvidencePack(hospitalId)

    @Suppress("UNCHECKED_CAST")
    val checklist = pack["checklist"] as List<Map<String, Any?>>

    @Suppress("UNCHECKED_CAST")
    val counts = pack["counts"] as Map<String, Any?>
    val body =
      buildString {
        append("<h1>${tr("statutory.inspection_pack.heading", "Statutory Inspection Evidence Pack")}</h1>")
        append(
          "<p class=\"muted\">${StatutoryFormats.escape(
            pack["hospitalName"] as String? ?: "",
          )} - ${tr("statutory.inspection_pack.generated", "generated")} ${StatutoryFormats.formatInstant(Instant.now())}</p>",
        )
        append(
          "<table><tr><th>${tr(
            "statutory.field.ready",
            "Ready",
          )}</th><td>${pack["ready"]}</td></tr><tr><th>${tr("statutory.field.gaps_partial", "Gaps / partial")}</th><td>${pack["gaps"]}</td></tr>",
        )
        counts.forEach { (k, v) -> append("<tr><th>${StatutoryFormats.escape(k)}</th><td>${StatutoryFormats.escape(v.toString())}</td></tr>") }
        append("</table>")
        append(
          "<h2>${tr(
            "statutory.inspection_pack.checklist",
            "Inspection checklist",
          )}</h2><table><tr><th>${tr(
            "statutory.field.requirement",
            "Requirement",
          )}</th><th>${tr("statutory.field.status", "Status")}</th><th>${tr("statutory.field.evidence_count", "Evidence count")}</th></tr>",
        )
        checklist.forEach {
          append(
            "<tr><td>${StatutoryFormats.escape(
              it["item"] as String? ?: "",
            )}</td><td>${StatutoryFormats.escape(it["status"] as String? ?: "")}</td><td>${it["evidence"]}</td></tr>",
          )
        }
        append("</table>")
        append(
          "<h2>${tr(
            "statutory.inspection_pack.licences",
            "Licences",
          )}</h2><table><tr><th>${tr(
            "statutory.field.type",
            "Type",
          )}</th><th>${tr(
            "statutory.field.number",
            "Number",
          )}</th><th>${tr("statutory.field.valid_until", "Valid until")}</th><th>${tr("statutory.field.status", "Status")}</th></tr>",
        )
        (pack["licences"] as? List<*>)?.filterIsInstance<StatutoryLicence>().orEmpty().forEach {
          append(
            "<tr><td>${StatutoryFormats.escape(
              it.licenceType,
            )}</td><td>${StatutoryFormats.escape(
              it.licenceNumber,
            )}</td><td>${StatutoryFormats.formatDate(it.validUntil)}</td><td>${StatutoryFormats.escape(it.status)}</td></tr>",
          )
        }
        append(
          "</table><div class=\"sign\"><div>${tr("statutory.field.date", "Date")}: ${StatutoryFormats.formatInstant(
            Instant.now(),
          )}</div><div>${tr("statutory.signatory.compliance_officer", "Medical Superintendent / Compliance Officer")}</div></div>",
        )
      }
    return StatutoryFormats.htmlDocument(tr("statutory.inspection_pack.title", "Statutory Inspection Evidence Pack"), body, lang)
  }

  private fun evaluateAlertsReadOnly(hospitalId: UUID): List<Map<String, Any?>> {
    val today = LocalDate.now()
    return licences(hospitalId, null)
      .filter { it.validUntil != null }
      .mapNotNull { licence ->
        val days = ChronoUnit.DAYS.between(today, licence.validUntil!!)
        if (days > licence.reminderDaysBefore) return@mapNotNull null
        mapOf(
          "licenceId" to licence.id,
          "licenceType" to licence.licenceType,
          "licenceNumber" to licence.licenceNumber,
          "validUntil" to licence.validUntil,
          "daysRemaining" to days,
          "alertType" to
            if (days < 0) {
              "EXPIRED"
            } else if (days == 0L) {
              "EXPIRES_TODAY"
            } else {
              "EXPIRING_SOON"
            },
        )
      }
  }

  // --- Helpers ----------------------------------------------------------------
  private fun buildPortalPayload(
    hospitalId: UUID,
    registerType: String,
    dto: PortalSubmitDto,
  ): Map<String, Any?> {
    val recordId = dto.recordId
    return when (registerType) {
      "PCPNDT" -> {
        val r = recordId?.let { pcpndtRepository.findByIdAndHospitalId(it, hospitalId) } ?: throw IllegalArgumentException("PCPNDT_NOT_FOUND")
        mapOf(
          "formType" to r.formType,
          "registrationNumber" to r.registrationNumber,
          "clinicRegistration" to r.clinicRegistration,
          "patientName" to r.patientName,
          "patientAge" to r.patientAge,
          "spouseName" to r.spouseName,
          "address" to r.address,
          "referringDoctor" to r.referringDoctor,
          "referredDoctorRegistration" to r.referredDoctorRegistration,
          "indication" to r.indication,
          "procedureName" to r.procedureName,
          "gestationalWeeks" to r.gestationalWeeks,
          "performedAt" to r.performedAt.toString(),
          "declaredBy" to r.declaredBy,
          "auditStatus" to r.auditStatus,
        )
      }

      "MLC" -> {
        val r = recordId?.let { mlcRepository.findByIdAndHospitalId(it, hospitalId) } ?: throw IllegalArgumentException("MLC_NOT_FOUND")
        mapOf(
          "caseNumber" to r.caseNumber,
          "patientId" to r.patientId.toString(),
          "policeStation" to r.policeStation,
          "firNumber" to r.firNumber,
          "broughtBy" to r.broughtBy,
          "injuryType" to r.injuryType,
          "informedPoliceAt" to r.informedPoliceAt?.toString(),
          "department" to r.department,
          "notes" to r.notes,
        )
      }

      "BMW" -> {
        val manifest = recordId?.let { bmwManifestRepository.findByIdAndHospitalId(it, hospitalId) }
        if (manifest != null) {
          mapOf(
            "manifestNumber" to manifest.manifestNumber,
            "cbwtfName" to manifest.cbwtfName,
            "cbwtfAuthorizationNo" to manifest.cbwtfAuthorizationNo,
            "periodFrom" to manifest.periodFrom?.toString(),
            "periodTo" to manifest.periodTo?.toString(),
            "totalWeightKg" to manifest.totalWeightKg,
            "status" to manifest.status,
            "collections" to
              bmwCollectionRepository.findByHospitalIdAndManifestIdOrderByCollectedAtAsc(hospitalId, manifest.id!!).map {
                mapOf(
                  "binCode" to it.binCode,
                  "color" to it.color,
                  "category" to it.category,
                  "weightKg" to it.weightKg,
                  "collectedAt" to it.collectedAt.toString(),
                )
              },
          )
        } else {
          val log = recordId?.let { bmwRepository.findByIdAndHospitalId(it, hospitalId) } ?: throw IllegalArgumentException("BMW_RECORD_NOT_FOUND")
          mapOf(
            "category" to log.category,
            "binColor" to (log.binColor ?: StatutoryService.defaultBinColor(log.category)),
            "weightKg" to log.weightKg,
            "manifestNumber" to log.manifestNumber,
            "handedTo" to log.handedTo,
            "collectedAt" to log.collectedAt.toString(),
            "department" to log.department,
          )
        }
      }

      "AERB" -> {
        val r = recordId?.let { radiationRepository.findByIdAndHospitalId(it, hospitalId) } ?: throw IllegalArgumentException("RADIATION_NOT_FOUND")
        mapOf(
          "formType" to r.formType,
          "licenseNo" to r.licenseNo,
          "equipmentName" to r.equipmentName,
          "equipmentSerial" to r.equipmentSerial,
          "modality" to r.modality,
          "roomNo" to r.roomNo,
          "operatorName" to r.operatorName,
          "lastQaDate" to r.lastQaDate?.toString(),
          "nextQaDue" to r.nextQaDue?.toString(),
          "qaStatus" to r.qaStatus,
          "exposureDate" to r.exposureDate.toString(),
          "doseValue" to r.doseValue,
          "doseUnit" to r.doseUnit,
        )
      }

      "NDPS" -> {
        val r = recordId?.let { ndpsRepository.findByIdAndHospitalId(it, hospitalId) } ?: throw IllegalArgumentException("NDPS_NOT_FOUND")
        mapOf(
          "drugName" to r.drugName,
          "batchNumber" to r.batchNumber,
          "transactionType" to r.transactionType,
          "quantityIn" to r.quantityIn,
          "quantityOut" to r.quantityOut,
          "balance" to r.balance,
          "prescriptionNo" to r.prescriptionNo,
          "patientName" to r.patientName,
          "prescriber" to r.prescriber,
          "witnessName" to r.witnessName,
          "witnessDesignation" to r.witnessDesignation,
          "recordedAt" to r.recordedAt.toString(),
        )
      }

      "BIRTH" -> {
        val r = recordId?.let { birthRepository.findByIdAndHospitalId(it, hospitalId) } ?: throw IllegalArgumentException("BIRTH_NOT_FOUND")
        mapOf(
          "registrationNumber" to r.registrationNumber,
          "municipalRegistrationNo" to r.municipalRegistrationNo,
          "babyName" to r.babyName,
          "babySex" to r.babySex,
          "birthAt" to r.birthAt.toString(),
          "placeOfBirth" to r.placeOfBirth,
          "motherName" to r.motherName,
          "fatherName" to r.fatherName,
          "weightGrams" to r.weightGrams,
          "informant" to r.informant,
        )
      }

      "DEATH" -> {
        val r = recordId?.let { deathRepository.findByIdAndHospitalId(it, hospitalId) } ?: throw IllegalArgumentException("DEATH_NOT_FOUND")
        mapOf(
          "registrationNumber" to r.registrationNumber,
          "municipalRegistrationNo" to r.municipalRegistrationNo,
          "patientId" to r.patientId.toString(),
          "deathAt" to r.deathAt.toString(),
          "ageAtDeath" to r.ageAtDeath,
          "sex" to r.sex,
          "placeOfDeath" to r.placeOfDeath,
          "immediateCause" to r.immediateCause,
          "antecedentCause" to r.antecedentCause,
          "manner" to r.manner,
          "informant" to r.informant,
        )
      }

      "IDSP" -> {
        if (recordId != null) {
          val r = idspRepository.findByIdAndHospitalId(recordId, hospitalId) ?: throw IllegalArgumentException("IDSP_NOT_FOUND")
          mapOf(
            "reportingWeek" to (r.reportingWeek ?: StatutoryService.isoWeek(r.notifiedAt)),
            "diseaseCode" to r.diseaseCode,
            "patientName" to r.patientName,
            "age" to r.age,
            "sex" to r.sex,
            "address" to r.address,
            "notifiedAt" to r.notifiedAt.toString(),
            "facilityCode" to r.facilityCode,
            "notes" to r.notes,
          )
        } else {
          val (week, rows) = idspWeeklyRows(hospitalId, dto.reportingWeek)
          mapOf(
            "reportingWeek" to week,
            "facilityCode" to rows.firstOrNull()?.facilityCode,
            "totalNotifications" to rows.size,
            "notifications" to
              rows.map {
                mapOf(
                  "diseaseCode" to it.diseaseCode,
                  "patientName" to it.patientName,
                  "age" to it.age,
                  "sex" to it.sex,
                  "address" to it.address,
                  "notifiedAt" to it.notifiedAt.toString(),
                )
              },
          )
        }
      }

      else -> {
        throw IllegalArgumentException("PORTAL_REGISTER_TYPE_INVALID")
      }
    }
  }

  private fun applySubmissionToRegister(
    submission: StatutoryPortalSubmission,
    dto: PortalSubmitDto,
  ) {
    if (submission.status != "SUBMITTED" && submission.status != "SANDBOX_ACCEPTED") return
    val now = Instant.now()
    val recordId = dto.recordId
    when (submission.registerType) {
      "MLC" -> {
        recordId?.let { id ->
          mlcRepository.findByIdAndHospitalId(id, submission.hospitalId)?.let {
            it.policeIntimationStatus = "SUBMITTED"
            it.policeIntimationRef = submission.acknowledgementNo
            it.informedPoliceAt = it.informedPoliceAt ?: now
            it.updatedBy = submission.submittedBy
            mlcRepository.save(it)
          }
        }
      }

      "BIRTH" -> {
        recordId?.let { id ->
          birthRepository.findByIdAndHospitalId(id, submission.hospitalId)?.let {
            it.municipalStatus = "REPORTED"
            it.municipalRegistrationNo = it.municipalRegistrationNo ?: submission.acknowledgementNo
            it.municipalReportedAt = now
            it.updatedBy = submission.submittedBy
            birthRepository.save(it)
          }
        }
      }

      "DEATH" -> {
        recordId?.let { id ->
          deathRepository.findByIdAndHospitalId(id, submission.hospitalId)?.let {
            it.municipalStatus = "REPORTED"
            it.municipalRegistrationNo = it.municipalRegistrationNo ?: submission.acknowledgementNo
            it.municipalReportedAt = now
            it.updatedBy = submission.submittedBy
            deathRepository.save(it)
          }
        }
      }

      "IDSP" -> {
        if (recordId != null) {
          idspRepository.findByIdAndHospitalId(recordId, submission.hospitalId)?.let {
            it.status = "REPORTED"
            it.portalReference = submission.acknowledgementNo
            it.reportedToPortalAt = now
            it.updatedBy = submission.submittedBy
            idspRepository.save(it)
          }
        } else {
          val week = dto.reportingWeek?.trim()?.ifEmpty { null } ?: StatutoryService.isoWeek(Instant.now())
          idspRepository
            .findByHospitalIdOrderByNotifiedAtDesc(submission.hospitalId)
            .filter { (it.reportingWeek ?: StatutoryService.isoWeek(it.notifiedAt)) == week }
            .forEach {
              it.status = "REPORTED"
              it.portalReference = submission.acknowledgementNo
              it.reportedToPortalAt = now
              it.updatedBy = submission.submittedBy
              idspRepository.save(it)
            }
        }
      }

      "BMW" -> {
        recordId?.let { id ->
          bmwManifestRepository.findByIdAndHospitalId(id, submission.hospitalId)?.let {
            it.status = if (it.status == "DRAFT") "SUBMITTED" else it.status
            it.updatedBy = submission.submittedBy
            bmwManifestRepository.save(it)
          }
        }
      }

      else -> {
        Unit
      }
    }
  }

  private fun configuredEndpoint(registerType: String): String? {
    val base = portalBaseUrl.trim().trimEnd('/')
    if (base.isBlank()) return null
    return "$base/registers/${registerType.lowercase()}/submit"
  }

  private fun defaultPortalName(registerType: String): String =
    when (registerType) {
      "PCPNDT" -> "PCPNDT Online Portal"
      "MLC" -> "Police MLC Intimation Portal"
      "BMW" -> "BMW CPCB / SPCB Manifest Portal"
      "AERB" -> "AERB eLORA Portal"
      "NDPS" -> "NDPS State Excise / Narcotics Portal"
      "BIRTH" -> "CRS Municipal Birth Registration Portal"
      "DEATH" -> "CRS Municipal Death Registration Portal"
      "IDSP" -> "IDSP-IHIP Weekly Reporting Portal"
      else -> "Statutory Portal"
    }

  private fun normalizeLicenceStatus(raw: String): String {
    val next = raw.trim().uppercase()
    if (next !in setOf("ACTIVE", "EXPIRED", "SUSPENDED", "RENEWAL_DUE", "PENDING", "SURRENDERED", "INACTIVE")) {
      throw IllegalArgumentException("LICENCE_STATUS_INVALID")
    }
    return next
  }

  private fun hospitalName(hospitalId: UUID): String = hospitalRepository.findById(hospitalId).map { it.name }.orElse("Hospital")

  companion object {
    val REGISTER_TYPES = setOf("PCPNDT", "MLC", "BMW", "AERB", "NDPS", "BIRTH", "DEATH", "IDSP")
    val LICENCE_TYPES =
      setOf("CLINICAL_ESTABLISHMENT", "FIRE_NOC", "AERB", "DRUG_LICENCE", "PCPNDT_REGISTRATION", "BMW_AUTHORISATION")
  }
}

@Component
class StatutoryLicenceAlertScheduler(
  private val service: StatutoryComplianceService,
  private val licenceRepository: StatutoryLicenceRepository,
) {
  @Scheduled(cron = "\${STATUTORY_LICENCE_ALERT_CRON:0 0 8 * * *}")
  fun runDaily() {
    val hospitals =
      licenceRepository
        .findAll()
        .filter { it.status !in setOf("SURRENDERED", "INACTIVE") }
        .map { it.hospitalId }
        .distinct()
    hospitals.forEach { runCatching { service.evaluateAlerts(it) } }
  }
}
