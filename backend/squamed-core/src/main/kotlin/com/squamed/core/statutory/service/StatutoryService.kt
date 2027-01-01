package com.squamed.core.statutory.service

import com.squamed.core.contenti18n.service.ContentI18nService
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.insurance.repository.ClaimRepository
import com.squamed.core.laboratory.repository.CriticalResultRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.pharmacy.repository.DispensationRepository
import com.squamed.core.pharmacy.repository.PharmacyStockRepository
import com.squamed.core.statutory.api.BirthCreateDto
import com.squamed.core.statutory.api.BirthView
import com.squamed.core.statutory.api.BmwCreateDto
import com.squamed.core.statutory.api.BmwView
import com.squamed.core.statutory.api.DeathCreateDto
import com.squamed.core.statutory.api.DeathView
import com.squamed.core.statutory.api.IdspCreateDto
import com.squamed.core.statutory.api.IdspView
import com.squamed.core.statutory.api.MlcCreateDto
import com.squamed.core.statutory.api.MlcView
import com.squamed.core.statutory.api.ScheduleHRegisterRow
import com.squamed.core.statutory.api.StatutoryIndicator
import com.squamed.core.statutory.domain.BirthRegister
import com.squamed.core.statutory.domain.BmwLog
import com.squamed.core.statutory.domain.DeathRegister
import com.squamed.core.statutory.domain.IdspNotification
import com.squamed.core.statutory.domain.MlcCase
import com.squamed.core.statutory.repository.BirthRegisterRepository
import com.squamed.core.statutory.repository.BmwLogRepository
import com.squamed.core.statutory.repository.DeathRegisterRepository
import com.squamed.core.statutory.repository.IdspNotificationRepository
import com.squamed.core.statutory.repository.MlcCaseRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * H2.5: the registers an Indian hospital is legally required to keep. Each write names the patient it
 * concerns and the person who filed it; each read is tenant-scoped. Nothing here is inferred - a
 * register entry is a record of a human decision.
 */
@Service
class StatutoryService(
  private val mlcRepository: MlcCaseRepository,
  private val birthRepository: BirthRegisterRepository,
  private val deathRepository: DeathRegisterRepository,
  private val bmwRepository: BmwLogRepository,
  private val idspRepository: IdspNotificationRepository,
  private val dispensationRepository: DispensationRepository,
  private val stockRepository: PharmacyStockRepository,
  private val criticalResultRepository: CriticalResultRepository,
  private val claimRepository: ClaimRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val hospitalRepository: HospitalRepository,
  private val contentI18nService: ContentI18nService,
) {
  // --- MLC -------------------------------------------------------------------
  @Transactional
  fun fileMlc(
    hospitalId: UUID,
    dto: MlcCreateDto,
    actorId: UUID?,
  ): MlcView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("MLC_PATIENT_REQUIRED")
    val saved =
      mlcRepository.save(
        MlcCase(
          hospitalId = hospitalId,
          patientId = patientId,
          caseNumber =
            dto.caseNumber?.trim()?.ifEmpty { null } ?: "MLC-" +
              UUID
                .randomUUID()
                .toString()
                .take(8)
                .uppercase(),
          policeStation = dto.policeStation,
          firNumber = dto.firNumber,
          broughtBy = dto.broughtBy,
          injuryType = dto.injuryType,
          informedPoliceAt = dto.informedPoliceAt,
          notes = dto.notes,
          registeredBy = actorId,
          broughtAt = dto.broughtAt,
          department = dto.department?.trim()?.ifEmpty { null },
          policeIntimationStatus = if (dto.informedPoliceAt != null) "INFORMED" else "PENDING",
        ).also { it.createdBy = actorId },
      )
    return MlcView.from(saved)
  }

  @Transactional(readOnly = true)
  fun mlcCases(hospitalId: UUID?): List<MlcView> = mlcRepository.findAllForHospital(hospitalId).map(MlcView::from)

  // --- Birth -----------------------------------------------------------------
  @Transactional
  fun fileBirth(
    hospitalId: UUID,
    dto: BirthCreateDto,
    actorId: UUID?,
  ): BirthView {
    val motherId = dto.motherPatientId ?: throw IllegalArgumentException("BIRTH_MOTHER_REQUIRED")
    val saved =
      birthRepository.save(
        BirthRegister(
          hospitalId = hospitalId,
          motherPatientId = motherId,
          registrationNumber =
            dto.registrationNumber?.trim()?.ifEmpty { null } ?: "BR-" +
              UUID
                .randomUUID()
                .toString()
                .take(8)
                .uppercase(),
          babySex = (dto.babySex ?: throw IllegalArgumentException("BIRTH_SEX_REQUIRED")).uppercase(),
          birthAt = dto.birthAt ?: Instant.now(),
          weightGrams = dto.weightGrams,
          deliveryType = dto.deliveryType,
          informant = dto.informant,
          registeredBy = actorId,
          babyName = dto.babyName?.trim()?.ifEmpty { null },
          motherName = dto.motherName?.trim()?.ifEmpty { null },
          fatherName = dto.fatherName?.trim()?.ifEmpty { null },
          placeOfBirth = dto.placeOfBirth?.trim()?.ifEmpty { null },
          municipalRegistrationNo = dto.municipalRegistrationNo?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return BirthView.from(saved)
  }

  @Transactional(readOnly = true)
  fun births(hospitalId: UUID?): List<BirthView> = birthRepository.findAllForHospital(hospitalId).map(BirthView::from)

  // --- Death -----------------------------------------------------------------
  @Transactional
  fun fileDeath(
    hospitalId: UUID,
    dto: DeathCreateDto,
    actorId: UUID?,
  ): DeathView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("DEATH_PATIENT_REQUIRED")
    val cause = dto.immediateCause?.trim()
    if (cause.isNullOrEmpty()) throw IllegalArgumentException("DEATH_CAUSE_REQUIRED")
    val saved =
      deathRepository.save(
        DeathRegister(
          hospitalId = hospitalId,
          patientId = patientId,
          registrationNumber =
            dto.registrationNumber?.trim()?.ifEmpty { null } ?: "DR-" +
              UUID
                .randomUUID()
                .toString()
                .take(8)
                .uppercase(),
          deathAt = dto.deathAt ?: Instant.now(),
          immediateCause = cause,
          antecedentCause = dto.antecedentCause,
          manner = dto.manner,
          informant = dto.informant,
          registeredBy = actorId,
          ageAtDeath = dto.ageAtDeath?.trim()?.ifEmpty { null },
          sex = dto.sex?.trim()?.ifEmpty { null },
          placeOfDeath = dto.placeOfDeath?.trim()?.ifEmpty { null },
          municipalRegistrationNo = dto.municipalRegistrationNo?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return DeathView.from(saved)
  }

  @Transactional(readOnly = true)
  fun deaths(hospitalId: UUID?): List<DeathView> = deathRepository.findAllForHospital(hospitalId).map(DeathView::from)

  // --- BMW -------------------------------------------------------------------
  @Transactional
  fun logBmw(
    hospitalId: UUID,
    dto: BmwCreateDto,
    actorId: UUID?,
  ): BmwView {
    val category = (dto.category ?: throw IllegalArgumentException("BMW_CATEGORY_REQUIRED")).uppercase()
    if (category !in BMW_CATEGORIES) throw IllegalArgumentException("BMW_CATEGORY_INVALID")
    val weight = dto.weightKg ?: throw IllegalArgumentException("BMW_WEIGHT_REQUIRED")
    if (weight.signum() <= 0) throw IllegalArgumentException("BMW_WEIGHT_INVALID")
    val saved =
      bmwRepository.save(
        BmwLog(
          hospitalId = hospitalId,
          category = category,
          weightKg = weight,
          manifestNumber = dto.manifestNumber,
          handedTo = dto.handedTo,
          collectedAt = dto.collectedAt ?: Instant.now(),
          recordedBy = actorId,
          binColor =
            dto.binColor
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: defaultBinColor(category),
          department = dto.department?.trim()?.ifEmpty { null },
          barcode = dto.barcode?.trim()?.ifEmpty { null },
          cbmOperator = dto.cbmOperator?.trim()?.ifEmpty { null },
          transportVehicle = dto.transportVehicle?.trim()?.ifEmpty { null },
          manifestStatus = if (dto.manifestNumber.isNullOrBlank()) "OPEN" else "GENERATED",
        ).also { it.createdBy = actorId },
      )
    return BmwView.from(saved)
  }

  @Transactional(readOnly = true)
  fun bmwLogs(hospitalId: UUID?): List<BmwView> = bmwRepository.findAllForHospital(hospitalId).map(BmwView::from)

  // --- IDSP ------------------------------------------------------------------
  @Transactional
  fun notifyIdsp(
    hospitalId: UUID,
    dto: IdspCreateDto,
    actorId: UUID?,
  ): IdspView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("IDSP_PATIENT_REQUIRED")
    val disease = dto.diseaseCode?.trim()
    if (disease.isNullOrEmpty()) throw IllegalArgumentException("IDSP_DISEASE_REQUIRED")
    val saved =
      idspRepository.save(
        IdspNotification(
          hospitalId = hospitalId,
          patientId = patientId,
          diseaseCode = disease.uppercase(),
          notifiedAt = dto.notifiedAt ?: Instant.now(),
          notes = dto.notes,
          registeredBy = actorId,
          patientName = dto.patientName?.trim()?.ifEmpty { null },
          age = dto.age?.trim()?.ifEmpty { null },
          sex = dto.sex?.trim()?.ifEmpty { null },
          address = dto.address?.trim()?.ifEmpty { null },
          reportingWeek = dto.reportingWeek?.trim()?.ifEmpty { null } ?: isoWeek((dto.notifiedAt ?: Instant.now())),
          facilityCode = dto.facilityCode?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return IdspView.from(saved)
  }

  @Transactional(readOnly = true)
  fun idspNotifications(hospitalId: UUID?): List<IdspView> = idspRepository.findAllForHospital(hospitalId).map(IdspView::from)

  // --- Schedule H ------------------------------------------------------------

  /** Dispensations of Schedule H / H1 / X drugs, with the schedule the stock master carries. */
  @Transactional(readOnly = true)
  fun scheduleHRegister(hospitalId: UUID): List<ScheduleHRegisterRow> {
    val scheduleByDrug =
      stockRepository.findAllForHospital(hospitalId).groupBy { it.drugName.trim().lowercase() }.mapValues { (_, rows) ->
        rows.map { it.schedule }.firstOrNull { it.uppercase() in SCHEDULED }
      }
    return dispensationRepository
      .findAllForHospital(hospitalId)
      .mapNotNull { dispensation ->
        val schedule = scheduleByDrug[dispensation.drugName.trim().lowercase()] ?: return@mapNotNull null
        ScheduleHRegisterRow(
          dispensationId = dispensation.id,
          patientId = dispensation.patientId,
          drugName = dispensation.drugName,
          schedule = schedule.uppercase(),
          quantity = dispensation.quantity,
          dispensedAt = dispensation.dispensedAt,
          dispensedBy = dispensation.dispensedBy,
        )
      }
  }

  // --- NABH / quality indicators --------------------------------------------
  @Transactional(readOnly = true)
  fun indicators(hospitalId: UUID): List<StatutoryIndicator> {
    val critical = criticalResultRepository.findAllForHospital(hospitalId)
    val acked = critical.filter { it.status == "ACKNOWLEDGED" }
    val withinSla =
      acked.count { result ->
        val ackedAt = result.ackedAt ?: return@count false
        val createdAt = result.createdAt ?: return@count false
        java.time.Duration
          .between(createdAt, ackedAt)
          .toMinutes() <= result.slaMinutes
      }
    val claims = claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val decided = claims.filter { it.status in setOf("DENIED", "SETTLED", "SUBMITTED", "QUERIED") }
    val denied = claims.count { it.status == "DENIED" }
    return listOf(
      StatutoryIndicator(
        code = "CRITICAL_ACK_WITHIN_SLA",
        label = "Critical results acknowledged within SLA",
        value =
          if (acked.isEmpty()) {
            BigDecimal.ZERO
          } else {
            BigDecimal
              .valueOf(withinSla.toLong() * 100)
              .divide(BigDecimal.valueOf(acked.size.toLong()), 1, RoundingMode.HALF_UP)
          },
        unit = "%",
        basis = "$withinSla of ${acked.size} acknowledged results met the ${if (acked.isEmpty()) "-" else "test"} SLA",
      ),
      StatutoryIndicator(
        code = "CRITICAL_OPEN",
        label = "Critical results still open",
        value = BigDecimal.valueOf(critical.count { it.status == "OPEN" }.toLong()),
        unit = "count",
        basis = "${critical.size} critical results recorded",
      ),
      StatutoryIndicator(
        code = "CLAIM_DENIAL_RATE",
        label = "Payer denial rate",
        value =
          if (decided.isEmpty()) {
            BigDecimal.ZERO
          } else {
            BigDecimal
              .valueOf(denied.toLong() * 100)
              .divide(BigDecimal.valueOf(decided.size.toLong()), 1, RoundingMode.HALF_UP)
          },
        unit = "%",
        basis = "$denied denied of ${decided.size} decided claims",
      ),
    )
  }

  // --- Printable outputs + exports --------------------------------------------

  @Transactional(readOnly = true)
  fun mlcIntimationHtml(
    id: UUID,
    hospitalId: UUID,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(hospitalId, lang, key, source)
    val mlc = mlcRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("MLC_NOT_FOUND")
    val patient = patientRecordRepository.findById(mlc.patientId).orElse(null)
    return htmlDocument(
      title = tr("statutory.mlc_intimation.title", "MLC Intimation to Police"),
      lang = lang,
      body =
        """
        <h1>${tr("statutory.mlc_intimation.heading", "Medico-Legal Case Intimation to Police")}</h1>
        <p class="muted">${escape(hospitalName(hospitalId))}</p>
        <table>
          <tr><th>${tr("statutory.field.mlc_case_number", "MLC case number")}</th><td>${escape(mlc.caseNumber)}</td></tr>
          <tr><th>${tr("statutory.field.patient", "Patient")}</th><td>${escape(patientName(patient))}</td></tr>
          <tr><th>${tr("statutory.field.mrn", "MRN")}</th><td>${escape(patient?.mrn ?: mlc.patientId.toString())}</td></tr>
          <tr><th>${tr("statutory.field.police_station", "Police station")}</th><td>${escape(mlc.policeStation ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.fir_number", "FIR number")}</th><td>${escape(mlc.firNumber ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.brought_by", "Brought by")}</th><td>${escape(mlc.broughtBy ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.injury_type", "Injury type")}</th><td>${escape(mlc.injuryType ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.police_informed_at", "Police informed at")}</th><td>${formatInstant(mlc.informedPoliceAt)}</td></tr>
          <tr><th>${tr("statutory.field.status", "Status")}</th><td>${escape(mlc.status.uppercase())}</td></tr>
          <tr><th>${tr("statutory.field.notes", "Notes")}</th><td>${escape(mlc.notes ?: "")}</td></tr>
        </table>
        <p>${tr(
          "statutory.mlc_intimation.body",
          "This is to intimate that the above medico-legal case has been registered at",
        )} ${escape(hospitalName(hospitalId))} ${tr("statutory.mlc_intimation.body_suffix", "and is being treated/observed as per hospital protocol.")}</p>
        <div class="sign">
          <div>${tr("statutory.field.date", "Date")}: ${formatInstant(Instant.now())}</div>
          <div>${tr("statutory.signatory.medical_officer", "Medical Officer / Authorised Signatory")}</div>
        </div>
        """.trimIndent(),
    )
  }

  @Transactional(readOnly = true)
  fun birthCertificateHtml(
    id: UUID,
    hospitalId: UUID,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(hospitalId, lang, key, source)
    val birth = birthRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BIRTH_NOT_FOUND")
    val mother = patientRecordRepository.findById(birth.motherPatientId).orElse(null)
    return htmlDocument(
      title = tr("statutory.birth_certificate.title", "Birth Register Certificate"),
      lang = lang,
      body =
        """
        <h1>${tr("statutory.birth_certificate.heading", "Birth Register Extract")}</h1>
        <p class="muted">${escape(hospitalName(hospitalId))}</p>
        <table>
          <tr><th>${tr("statutory.field.registration_number", "Registration number")}</th><td>${escape(birth.registrationNumber)}</td></tr>
          <tr><th>${tr("statutory.field.baby_sex", "Baby sex")}</th><td>${escape(birth.babySex.uppercase())}</td></tr>
          <tr><th>${tr("statutory.field.birth_datetime", "Date and time of birth")}</th><td>${formatInstant(birth.birthAt)}</td></tr>
          <tr><th>${tr("statutory.field.weight_grams", "Weight (grams)")}</th><td>${birth.weightGrams?.toString() ?: ""}</td></tr>
          <tr><th>${tr("statutory.field.delivery_type", "Delivery type")}</th><td>${escape(birth.deliveryType ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.mother", "Mother")}</th><td>${escape(patientName(mother))}</td></tr>
          <tr><th>${tr("statutory.field.mother_mrn", "Mother MRN")}</th><td>${escape(mother?.mrn ?: birth.motherPatientId.toString())}</td></tr>
          <tr><th>${tr("statutory.field.informant", "Informant")}</th><td>${escape(birth.informant ?: "")}</td></tr>
        </table>
        <p>${tr(
          "statutory.birth_certificate.body",
          "Certified extract from the hospital birth register maintained under the Registration of Births and Deaths Act.",
        )}</p>
        <div class="sign">
          <div>${tr("statutory.field.date", "Date")}: ${formatInstant(Instant.now())}</div>
          <div>${tr("statutory.signatory.superintendent", "Medical Superintendent / Authorised Signatory")}</div>
        </div>
        """.trimIndent(),
    )
  }

  @Transactional(readOnly = true)
  fun deathCertificateHtml(
    id: UUID,
    hospitalId: UUID,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(hospitalId, lang, key, source)
    val death = deathRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("DEATH_NOT_FOUND")
    val patient = patientRecordRepository.findById(death.patientId).orElse(null)
    return htmlDocument(
      title = tr("statutory.death_certificate.title", "Death Register Certificate"),
      lang = lang,
      body =
        """
        <h1>${tr("statutory.death_certificate.heading", "Death Register Extract")}</h1>
        <p class="muted">${escape(hospitalName(hospitalId))}</p>
        <table>
          <tr><th>${tr("statutory.field.registration_number", "Registration number")}</th><td>${escape(death.registrationNumber)}</td></tr>
          <tr><th>${tr("statutory.field.deceased", "Deceased")}</th><td>${escape(patientName(patient))}</td></tr>
          <tr><th>${tr("statutory.field.mrn", "MRN")}</th><td>${escape(patient?.mrn ?: death.patientId.toString())}</td></tr>
          <tr><th>${tr("statutory.field.death_datetime", "Date and time of death")}</th><td>${formatInstant(death.deathAt)}</td></tr>
          <tr><th>${tr("statutory.field.immediate_cause", "Immediate cause")}</th><td>${escape(death.immediateCause)}</td></tr>
          <tr><th>${tr("statutory.field.antecedent_cause", "Antecedent cause")}</th><td>${escape(death.antecedentCause ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.manner", "Manner")}</th><td>${escape(death.manner ?: "")}</td></tr>
          <tr><th>${tr("statutory.field.informant", "Informant")}</th><td>${escape(death.informant ?: "")}</td></tr>
        </table>
        <p>${tr(
          "statutory.death_certificate.body",
          "Certified extract from the hospital death register maintained under the Registration of Births and Deaths Act.",
        )}</p>
        <div class="sign">
          <div>${tr("statutory.field.date", "Date")}: ${formatInstant(Instant.now())}</div>
          <div>${tr("statutory.signatory.superintendent", "Medical Superintendent / Authorised Signatory")}</div>
        </div>
        """.trimIndent(),
    )
  }

  @Transactional(readOnly = true)
  fun mlcCsv(hospitalId: UUID?): String =
    csv(
      listOf(
        "caseNumber",
        "patientId",
        "policeStation",
        "firNumber",
        "broughtBy",
        "injuryType",
        "informedPoliceAt",
        "policeIntimationStatus",
        "policeIntimationRef",
        "department",
        "status",
        "notes",
        "createdAt",
      ),
      mlcRepository.findAllForHospital(hospitalId).map {
        listOf(
          it.caseNumber,
          it.patientId.toString(),
          it.policeStation,
          it.firNumber,
          it.broughtBy,
          it.injuryType,
          it.informedPoliceAt?.toString(),
          it.policeIntimationStatus,
          it.policeIntimationRef,
          it.department,
          it.status.uppercase(),
          it.notes,
          it.createdAt?.toString(),
        )
      },
    )

  @Transactional(readOnly = true)
  fun birthsCsv(hospitalId: UUID?): String =
    csv(
      listOf(
        "registrationNumber",
        "motherPatientId",
        "babyName",
        "babySex",
        "birthAt",
        "placeOfBirth",
        "motherName",
        "fatherName",
        "weightGrams",
        "deliveryType",
        "informant",
        "municipalRegistrationNo",
        "municipalStatus",
        "createdAt",
      ),
      birthRepository.findAllForHospital(hospitalId).map {
        listOf(
          it.registrationNumber,
          it.motherPatientId.toString(),
          it.babyName,
          it.babySex,
          it.birthAt.toString(),
          it.placeOfBirth,
          it.motherName,
          it.fatherName,
          it.weightGrams?.toString(),
          it.deliveryType,
          it.informant,
          it.municipalRegistrationNo,
          it.municipalStatus,
          it.createdAt?.toString(),
        )
      },
    )

  @Transactional(readOnly = true)
  fun deathsCsv(hospitalId: UUID?): String =
    csv(
      listOf(
        "registrationNumber",
        "patientId",
        "deathAt",
        "ageAtDeath",
        "sex",
        "placeOfDeath",
        "immediateCause",
        "antecedentCause",
        "manner",
        "informant",
        "municipalRegistrationNo",
        "municipalStatus",
        "createdAt",
      ),
      deathRepository.findAllForHospital(hospitalId).map {
        listOf(
          it.registrationNumber,
          it.patientId.toString(),
          it.deathAt.toString(),
          it.ageAtDeath,
          it.sex,
          it.placeOfDeath,
          it.immediateCause,
          it.antecedentCause,
          it.manner,
          it.informant,
          it.municipalRegistrationNo,
          it.municipalStatus,
          it.createdAt?.toString(),
        )
      },
    )

  @Transactional(readOnly = true)
  fun bmwCsv(hospitalId: UUID?): String =
    csv(
      listOf("category", "binColor", "department", "weightKg", "manifestNumber", "manifestStatus", "handedTo", "barcode", "collectedAt", "createdAt"),
      bmwRepository.findAllForHospital(hospitalId).map {
        listOf(
          it.category,
          it.binColor,
          it.department,
          it.weightKg.toPlainString(),
          it.manifestNumber,
          it.manifestStatus,
          it.handedTo,
          it.barcode,
          it.collectedAt.toString(),
          it.createdAt?.toString(),
        )
      },
    )

  @Transactional(readOnly = true)
  fun idspCsv(hospitalId: UUID?): String =
    csv(
      listOf(
        "diseaseCode",
        "patientId",
        "patientName",
        "age",
        "sex",
        "address",
        "reportingWeek",
        "facilityCode",
        "portalReference",
        "notifiedAt",
        "status",
        "notes",
        "createdAt",
      ),
      idspRepository.findAllForHospital(hospitalId).map {
        listOf(
          it.diseaseCode,
          it.patientId.toString(),
          it.patientName,
          it.age,
          it.sex,
          it.address,
          it.reportingWeek,
          it.facilityCode,
          it.portalReference,
          it.notifiedAt.toString(),
          it.status.uppercase(),
          it.notes,
          it.createdAt?.toString(),
        )
      },
    )

  @Transactional(readOnly = true)
  fun scheduleHCsv(hospitalId: UUID): String =
    csv(
      listOf("dispensationId", "patientId", "drugName", "schedule", "quantity", "dispensedAt", "dispensedBy"),
      scheduleHRegister(hospitalId).map {
        listOf(
          it.dispensationId?.toString(),
          it.patientId.toString(),
          it.drugName,
          it.schedule,
          it.quantity.toString(),
          it.dispensedAt?.toString(),
          it.dispensedBy?.toString(),
        )
      },
    )

  private fun hospitalName(hospitalId: UUID): String = hospitalRepository.findById(hospitalId).map { it.name }.orElse("Hospital")

  private fun patientName(patient: PatientRecord?): String =
    patient?.let { listOf(it.title, it.firstName, it.middleName, it.lastName).filterNotNull().filter { part -> part.isNotBlank() }.joinToString(" ") } ?: ""

  private fun formatInstant(value: Instant?): String =
    value?.let { DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm").withZone(ZoneId.systemDefault()).format(it) } ?: ""

  private fun htmlDocument(
    title: String,
    body: String,
    lang: String = "en",
  ): String =
    """
    <!doctype html>
    <html lang="${escape(lang)}">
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

  private fun escape(value: String?): String =
    (value ?: "")
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")

  private fun csv(
    headers: List<String>,
    rows: List<List<String?>>,
  ): String =
    buildString {
      appendLine(headers.joinToString(",") { csvCell(it) })
      rows.forEach { row -> appendLine(row.joinToString(",") { csvCell(it) }) }
    }

  private fun csvCell(value: String?): String {
    val text = value ?: ""
    return if (text.contains(',') || text.contains('"') || text.contains('\n') || text.contains('\r')) {
      "\"" + text.replace("\"", "\"\"") + "\""
    } else {
      text
    }
  }

  companion object {
    private val BMW_CATEGORIES = setOf("YELLOW", "RED", "WHITE", "BLUE", "GENERAL")
    private val SCHEDULED = setOf("H", "H1", "X")

    fun defaultBinColor(category: String): String =
      when (category.uppercase()) {
        "YELLOW", "RED", "WHITE", "BLUE" -> category.uppercase()
        else -> "BLACK"
      }

    fun isoWeek(instant: Instant): String {
      val date = instant.atZone(ZoneId.of("Asia/Kolkata")).toLocalDate()
      val week =
        java.time.temporal.WeekFields.ISO
          .weekOfWeekBasedYear()
      val year =
        date.get(
          java.time.temporal.WeekFields.ISO
            .weekBasedYear(),
        )
      return "$year-W" + date.get(week).toString().padStart(2, '0')
    }
  }
}
