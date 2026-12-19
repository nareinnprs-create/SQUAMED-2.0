package com.squamed.core.patientdocs.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.notification.service.NotificationEventService
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.patientdocs.api.DpdpRequestCreateDto
import com.squamed.core.patientdocs.api.DpdpRespondDto
import com.squamed.core.patientdocs.api.GrievanceActionDto
import com.squamed.core.patientdocs.api.GrievanceCreateDto
import com.squamed.core.patientdocs.api.MedicalRecordsRequestCreateDto
import com.squamed.core.patientdocs.api.MedicalRecordsUpdateDto
import com.squamed.core.patientdocs.api.PrintDocumentView
import com.squamed.core.patientdocs.api.PrintRow
import com.squamed.core.patientdocs.api.PrintSection
import com.squamed.core.patientdocs.api.VisitorPassIssueRequest
import com.squamed.core.patientdocs.api.VisitorPassScanDto
import com.squamed.core.patientdocs.api.VisitorPassScanView
import com.squamed.core.portal.domain.PortalAccount
import com.squamed.core.portal.repository.PortalAccountRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.sql.Timestamp
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Patient/attendant documents and rights workflows: printable local-language discharge
 * instructions, medication schedules, visitor pass QR, payment receipts, rights charter,
 * grievance SLA, medical-records requests with fees, DPDP requests and attendant gate logs.
 */
@Service
class PatientDocsService(
  private val jdbc: JdbcTemplate,
  private val objectMapper: ObjectMapper,
  private val patientRecordRepository: PatientRecordRepository,
  private val accountRepository: PortalAccountRepository,
  private val notificationEventService: NotificationEventService,
) {
  companion object {
    private val SUPPORTED_LOCALES = setOf("en", "hi", "ta", "mr", "bn", "te", "kn", "ml", "gu")
    private val GRIEVANCE_SEVERITIES = setOf("CRITICAL", "HIGH", "NORMAL", "LOW")
    private val DELIVERY_MODES = setOf("PICKUP", "EMAIL", "COURIER")
    private val RECORD_STATUSES = setOf("REQUESTED", "APPROVED", "FULFILLED", "REJECTED")
    private val PAYMENT_STATUSES = setOf("PENDING", "PAID", "WAIVED")
    private val DPDP_TYPES = setOf("ACCESS", "CORRECTION", "ERASURE", "NOMINATION", "CONSENT_WITHDRAWAL", "GRIEVANCE")
    private val DPDP_STATUSES = setOf("RECEIVED", "IN_PROGRESS", "COMPLETED", "REJECTED")
    private val PRINT_DATE: DateTimeFormatter =
      DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm").withZone(ZoneId.of("Asia/Kolkata"))

    private val ENGLISH_LABELS =
      mapOf(
        "dischargeTitle" to "Discharge instructions",
        "medicationTitle" to "Medication schedule",
        "visitorPassTitle" to "Attendant / visitor pass",
        "receiptTitle" to "Payment receipt",
        "rightsTitle" to "Patient rights and responsibilities",
        "patient" to "Patient",
        "mrn" to "MRN",
        "hospital" to "Hospital",
        "admission" to "Admission",
        "dischargedOn" to "Discharged on",
        "summary" to "Discharge summary",
        "medications" to "Medications",
        "followUp" to "Follow-up plan",
        "instructions" to "Instructions",
        "medicine" to "Medicine",
        "dose" to "Dose",
        "frequency" to "Frequency",
        "route" to "Route",
        "duration" to "Duration",
        "issuedOn" to "Issued on",
        "validFrom" to "Valid from",
        "validUntil" to "Valid until",
        "passNumber" to "Pass number",
        "visitorName" to "Visitor name",
        "relation" to "Relation",
        "status" to "Status",
        "invoice" to "Invoice",
        "amountPaid" to "Amount paid",
        "paymentMethod" to "Payment method",
        "reference" to "Reference",
        "receivedOn" to "Received on",
        "total" to "Total",
        "due" to "Balance due",
        "generatedOn" to "Generated on",
        "signature" to "Authorised signature",
        "emergency" to "Emergency contact",
        "grievanceTitle" to "Grievance / feedback",
        "recordsTitle" to "Medical records request",
        "dpdpTitle" to "DPDP privacy rights",
        "takeAsPrescribed" to "Take medicines exactly as prescribed. Do not stop or change doses without asking your doctor.",
        "followUpPrompt" to "Please attend your follow-up visit or call the hospital if you cannot come.",
        "emergencyPrompt" to "In an emergency, return to the nearest hospital or call the emergency number.",
        "thankYou" to "Thank you for choosing our hospital.",
        "validOnlyFor" to "Valid only for the named visitor and time window.",
        "gateEntry" to "Entry",
        "gateExit" to "Exit",
        "recordRequested" to "Records requested",
        "paymentStatus" to "Payment status",
        "fee" to "Fee",
        "purpose" to "Purpose",
        "deliveryMode" to "Delivery mode",
        "consentTitle" to "Consent",
      )
  }

  // ---------------------------------------------------------------------------
  // Printable / localized documents
  // ---------------------------------------------------------------------------
  @Transactional(readOnly = true)
  fun dischargeDocument(
    hospitalId: UUID?,
    admissionId: UUID,
    lang: String?,
  ): PrintDocumentView {
    val admission =
      jdbc
        .queryForList(
          """
          select a.id, a.hospital_id, a.patient_id, a.admitted_at, a.discharged_at, a.status,
                 p.first_name, p.last_name, p.mrn
          from ipd.admission a
          join patient.patient_record p on p.id = a.patient_id
          where a.id = ?
          """.trimIndent(),
          admissionId,
        ).firstOrNull() ?: throw IllegalArgumentException("ADMISSION_NOT_FOUND")
    val rowHospital = admission["hospital_id"] as? UUID
    if (hospitalId != null && rowHospital != hospitalId) throw AccessDeniedException("TENANT_FORBIDDEN")
    val patientId = admission["patient_id"] as UUID
    return buildDischargeDocument(rowHospital, patientId, admission, lang)
  }

  @Transactional(readOnly = true)
  fun portalDischargeDocuments(
    userId: UUID,
    lang: String?,
  ): List<PrintDocumentView> {
    val account = accountFor(userId)
    val admissions =
      jdbc.queryForList(
        """
        select a.id, a.hospital_id, a.patient_id, a.admitted_at, a.discharged_at, a.status,
               p.first_name, p.last_name, p.mrn
        from ipd.admission a
        join patient.patient_record p on p.id = a.patient_id
        where a.patient_id = ? and a.hospital_id = ?
        order by a.admitted_at desc nulls last
        limit 50
        """.trimIndent(),
        account.patientId,
        account.hospitalId,
      )
    return admissions.map { row ->
      buildDischargeDocument(account.hospitalId, account.patientId, row, lang)
    }
  }

  @Transactional(readOnly = true)
  fun portalDischargeDocument(
    userId: UUID,
    admissionId: UUID,
    lang: String?,
  ): PrintDocumentView {
    val account = accountFor(userId)
    val doc = dischargeDocument(account.hospitalId, admissionId, lang)
    if (doc.meta["patientId"]?.toString() != account.patientId.toString()) {
      throw AccessDeniedException("PORTAL_ACCESS_DENIED")
    }
    return doc
  }

  private fun buildDischargeDocument(
    hospitalId: UUID?,
    patientId: UUID,
    admission: Map<String, Any?>,
    lang: String?,
  ): PrintDocumentView {
    val (locale, labels) = labelsFor(lang)
    val patient = patientInfo(patientId)
    val hospital = hospitalName(hospitalId)
    val summary =
      jdbc
        .queryForList(
          """
          select summary_text, follow_up_plan, medications_at_discharge, instructions, status, signed_at
          from ipd.discharge_summary where admission_id = ?
          """.trimIndent(),
          admission["id"],
        ).firstOrNull()
    val prescriptions =
      jdbc.queryForList(
        """
        select drug_name, dose, frequency, route, duration, instructions
        from clinical.prescription
        where patient_id = ? and lower(coalesce(status, 'prescribed')) <> 'cancelled'
        order by prescribed_at desc
        limit 60
        """.trimIndent(),
        patientId,
      )
    val admissionFirst = admission["first_name"]?.toString().orEmpty()
    val admissionLast = admission["last_name"]?.toString().orEmpty()
    val patientName = patient["name"] as? String ?: "$admissionFirst $admissionLast".trim()
    val mrn = patient["mrn"] as? String ?: admission["mrn"] as? String
    val sections = mutableListOf<PrintSection>()
    sections +=
      PrintSection(
        key = "patient",
        title = labels["patient"] ?: "Patient",
        rows =
          listOf(
            PrintRow(labels["patient"] ?: "Patient", patientName.ifBlank { "-" }),
            PrintRow(labels["mrn"] ?: "MRN", mrn ?: "-"),
            PrintRow(labels["hospital"] ?: "Hospital", hospital ?: "-"),
            PrintRow(labels["admission"] ?: "Admission", admission["id"].toString()),
            PrintRow(
              labels["dischargedOn"] ?: "Discharged on",
              formatInstant(admission["discharged_at"].asInstant()),
            ),
          ),
      )
    val summaryText = summary?.get("summary_text") as? String
    if (!summaryText.isNullOrBlank()) {
      sections +=
        PrintSection(
          key = "summary",
          title = labels["summary"] ?: "Discharge summary",
          paragraphs = summaryText.lines().map { it.trim() }.filter { it.isNotEmpty() },
        )
    }
    if (prescriptions.isNotEmpty()) {
      sections +=
        PrintSection(
          key = "medications",
          title = labels["medications"] ?: "Medications",
          tableHeaders =
            listOf(
              labels["medicine"] ?: "Medicine",
              labels["dose"] ?: "Dose",
              labels["frequency"] ?: "Frequency",
              labels["route"] ?: "Route",
              labels["duration"] ?: "Duration",
            ),
          tableRows =
            prescriptions.map { row ->
              listOf(
                row["drug_name"]?.toString() ?: "-",
                row["dose"]?.toString() ?: "-",
                row["frequency"]?.toString() ?: "-",
                row["route"]?.toString() ?: "-",
                row["duration"]?.toString() ?: "-",
              )
            },
        )
    } else {
      val dischargeMeds = summary?.get("medications_at_discharge") as? String
      if (!dischargeMeds.isNullOrBlank()) {
        sections +=
          PrintSection(
            key = "medications",
            title = labels["medications"] ?: "Medications",
            paragraphs = dischargeMeds.lines().map { it.trim() }.filter { it.isNotEmpty() },
          )
      }
    }
    val followUp = summary?.get("follow_up_plan") as? String
    if (!followUp.isNullOrBlank()) {
      sections +=
        PrintSection(
          key = "followUp",
          title = labels["followUp"] ?: "Follow-up plan",
          paragraphs = followUp.lines().map { it.trim() }.filter { it.isNotEmpty() },
        )
    }
    val instructions = summary?.get("instructions") as? String
    val instructionLines = mutableListOf<String>()
    if (!instructions.isNullOrBlank()) instructionLines += instructions.lines().map { it.trim() }.filter { it.isNotEmpty() }
    instructionLines +=
      listOfNotNull(
        labels["takeAsPrescribed"],
        labels["followUpPrompt"],
        labels["emergencyPrompt"],
      )
    sections +=
      PrintSection(
        key = "instructions",
        title = labels["instructions"] ?: "Instructions",
        paragraphs = instructionLines,
      )
    return PrintDocumentView(
      documentType = "DISCHARGE_INSTRUCTIONS",
      locale = locale,
      title = labels["dischargeTitle"] ?: "Discharge instructions",
      hospitalName = hospital,
      patientName = patientName.ifBlank { null },
      mrn = mrn,
      generatedAt = Instant.now(),
      labels = labels,
      sections = sections,
      meta =
        mapOf(
          "admissionId" to admission["id"],
          "patientId" to patientId,
          "summaryStatus" to summary?.get("status"),
          "signedAt" to (summary?.get("signed_at")).asInstant(),
        ),
    )
  }

  @Transactional(readOnly = true)
  fun medicationSchedule(
    hospitalId: UUID?,
    patientId: UUID,
    lang: String?,
  ): PrintDocumentView {
    val patient = patientInfo(patientId)
    val patientHospital = patient["hospitalId"] as? UUID
    if (hospitalId != null && patientHospital != hospitalId) throw AccessDeniedException("TENANT_FORBIDDEN")
    return buildMedicationDocument(patientHospital ?: hospitalId, patientId, lang)
  }

  @Transactional(readOnly = true)
  fun portalMedicationSchedule(
    userId: UUID,
    lang: String?,
  ): PrintDocumentView {
    val account = accountFor(userId)
    return buildMedicationDocument(account.hospitalId, account.patientId, lang)
  }

  private fun buildMedicationDocument(
    hospitalId: UUID?,
    patientId: UUID,
    lang: String?,
  ): PrintDocumentView {
    val (locale, labels) = labelsFor(lang)
    val patient = patientInfo(patientId)
    val rows =
      jdbc.queryForList(
        """
        select drug_name, strength, form, dose, frequency, route, duration, instructions, prescribed_at
        from clinical.prescription
        where patient_id = ? and lower(coalesce(status, 'prescribed')) <> 'cancelled'
        order by prescribed_at desc
        limit 100
        """.trimIndent(),
        patientId,
      )
    val sections = mutableListOf<PrintSection>()
    sections +=
      PrintSection(
        key = "patient",
        title = labels["patient"] ?: "Patient",
        rows =
          listOf(
            PrintRow(labels["patient"] ?: "Patient", patient["name"] as? String ?: "-"),
            PrintRow(labels["mrn"] ?: "MRN", patient["mrn"] as? String ?: "-"),
            PrintRow(labels["hospital"] ?: "Hospital", hospitalName(hospitalId) ?: "-"),
          ),
      )
    sections +=
      PrintSection(
        key = "medications",
        title = labels["medicationTitle"] ?: "Medication schedule",
        tableHeaders =
          listOf(
            labels["medicine"] ?: "Medicine",
            labels["dose"] ?: "Dose",
            labels["frequency"] ?: "Frequency",
            labels["route"] ?: "Route",
            labels["duration"] ?: "Duration",
          ),
        tableRows =
          rows.map { row ->
            val medicine =
              listOfNotNull(row["drug_name"]?.toString(), row["strength"]?.toString(), row["form"]?.toString())
                .filter { it.isNotBlank() }
                .joinToString(" ")
            listOf(
              medicine.ifBlank { "-" },
              row["dose"]?.toString() ?: "-",
              row["frequency"]?.toString() ?: "-",
              row["route"]?.toString() ?: "-",
              row["duration"]?.toString() ?: "-",
            )
          },
        paragraphs =
          if (rows.isEmpty()) listOf(labels["medications"] ?: "Medications") else emptyList(),
      )
    val extraInstructions = rows.mapNotNull { it["instructions"]?.toString()?.trim()?.ifEmpty { null } }.distinct()
    if (extraInstructions.isNotEmpty()) {
      sections +=
        PrintSection(
          key = "instructions",
          title = labels["instructions"] ?: "Instructions",
          paragraphs = extraInstructions + listOfNotNull(labels["takeAsPrescribed"]),
        )
    } else {
      sections +=
        PrintSection(
          key = "instructions",
          title = labels["instructions"] ?: "Instructions",
          paragraphs = listOfNotNull(labels["takeAsPrescribed"], labels["followUpPrompt"]),
        )
    }
    return PrintDocumentView(
      documentType = "MEDICATION_SCHEDULE",
      locale = locale,
      title = labels["medicationTitle"] ?: "Medication schedule",
      hospitalName = hospitalName(hospitalId),
      patientName = patient["name"] as? String,
      mrn = patient["mrn"] as? String,
      generatedAt = Instant.now(),
      labels = labels,
      sections = sections,
      meta = mapOf("patientId" to patientId),
    )
  }

  @Transactional(readOnly = true)
  fun paymentReceipt(
    hospitalId: UUID?,
    paymentId: UUID,
    lang: String?,
    portalAccount: PortalAccount? = null,
  ): PrintDocumentView {
    val row =
      jdbc
        .queryForList(
          """
          select p.id, p.amount_qar, p.method, p.reference, p.status, p.received_at,
                 i.invoice_number, i.total_qar, i.amount_due_qar, i.patient_id, i.hospital_id,
                 pr.first_name, pr.last_name, pr.mrn
          from billing.payment p
          join billing.invoice i on i.id = p.invoice_id
          join patient.patient_record pr on pr.id = i.patient_id
          where p.id = ?
          """.trimIndent(),
          paymentId,
        ).firstOrNull() ?: throw IllegalArgumentException("PAYMENT_NOT_FOUND")
    val rowHospital = row["hospital_id"] as? UUID
    val rowPatient = row["patient_id"] as? UUID
    if (portalAccount != null) {
      if (rowPatient != portalAccount.patientId || (rowHospital != null && rowHospital != portalAccount.hospitalId)) {
        throw AccessDeniedException("PORTAL_ACCESS_DENIED")
      }
    } else if (hospitalId != null && rowHospital != hospitalId) {
      throw AccessDeniedException("TENANT_FORBIDDEN")
    }
    val (locale, labels) = labelsFor(lang)
    val rowFirst = row["first_name"]?.toString().orEmpty()
    val rowLast = row["last_name"]?.toString().orEmpty()
    val patientName = "$rowFirst $rowLast".trim()
    val sections =
      listOf(
        PrintSection(
          key = "patient",
          title = labels["patient"] ?: "Patient",
          rows =
            listOf(
              PrintRow(labels["patient"] ?: "Patient", patientName.ifBlank { "-" }),
              PrintRow(labels["mrn"] ?: "MRN", row["mrn"]?.toString() ?: "-"),
              PrintRow(labels["hospital"] ?: "Hospital", hospitalName(rowHospital) ?: "-"),
            ),
        ),
        PrintSection(
          key = "payment",
          title = labels["receiptTitle"] ?: "Payment receipt",
          rows =
            listOf(
              PrintRow(labels["invoice"] ?: "Invoice", row["invoice_number"]?.toString() ?: "-"),
              PrintRow(labels["amountPaid"] ?: "Amount paid", formatMoney(row["amount_qar"])),
              PrintRow(labels["paymentMethod"] ?: "Payment method", row["method"]?.toString() ?: "-"),
              PrintRow(labels["reference"] ?: "Reference", row["reference"]?.toString() ?: "-"),
              PrintRow(labels["receivedOn"] ?: "Received on", formatInstant(row["received_at"].asInstant())),
              PrintRow(labels["total"] ?: "Total", formatMoney(row["total_qar"])),
              PrintRow(labels["due"] ?: "Balance due", formatMoney(row["amount_due_qar"])),
              PrintRow(labels["status"] ?: "Status", row["status"]?.toString() ?: "-"),
            ),
          paragraphs = listOf(labels["thankYou"] ?: "Thank you for choosing our hospital."),
        ),
      )
    return PrintDocumentView(
      documentType = "PAYMENT_RECEIPT",
      locale = locale,
      title = labels["receiptTitle"] ?: "Payment receipt",
      hospitalName = hospitalName(rowHospital),
      patientName = patientName.ifBlank { null },
      mrn = row["mrn"]?.toString(),
      generatedAt = Instant.now(),
      labels = labels,
      sections = sections,
      meta =
        mapOf(
          "paymentId" to paymentId,
          "invoiceNumber" to row["invoice_number"],
          "amountPaid" to row["amount_qar"],
        ),
    )
  }

  @Transactional(readOnly = true)
  fun portalPaymentReceipt(
    userId: UUID,
    paymentId: UUID,
    lang: String?,
  ): PrintDocumentView = paymentReceipt(null, paymentId, lang, accountFor(userId))

  @Transactional(readOnly = true)
  fun passDocument(
    hospitalId: UUID?,
    passId: UUID,
    lang: String?,
    portalAccount: PortalAccount? = null,
  ): PrintDocumentView {
    val row = passRow(passId) ?: throw IllegalArgumentException("VISITOR_PASS_NOT_FOUND")
    val rowHospital = row["hospital_id"] as? UUID
    val rowPatient = row["patient_id"] as? UUID
    if (portalAccount != null) {
      if (rowPatient != portalAccount.patientId || rowHospital != portalAccount.hospitalId) {
        throw AccessDeniedException("PORTAL_ACCESS_DENIED")
      }
    } else if (hospitalId != null && rowHospital != hospitalId) {
      throw AccessDeniedException("TENANT_FORBIDDEN")
    }
    return buildPassDocument(row, lang)
  }

  @Transactional(readOnly = true)
  fun portalPassDocument(
    userId: UUID,
    passId: UUID,
    lang: String?,
  ): PrintDocumentView = passDocument(null, passId, lang, accountFor(userId))

  private fun buildPassDocument(
    row: Map<String, Any?>,
    lang: String?,
  ): PrintDocumentView {
    val (locale, labels) = labelsFor(lang)
    val effective = effectivePassStatus(row)
    val sections =
      listOf(
        PrintSection(
          key = "pass",
          title = labels["visitorPassTitle"] ?: "Attendant / visitor pass",
          rows =
            listOf(
              PrintRow(labels["passNumber"] ?: "Pass number", row["pass_number"]?.toString() ?: "-"),
              PrintRow(labels["visitorName"] ?: "Visitor name", row["visitor_name"]?.toString() ?: "-"),
              PrintRow(labels["relation"] ?: "Relation", row["relation"]?.toString() ?: "-"),
              PrintRow(labels["patient"] ?: "Patient", patientName(row["patient_id"] as? UUID) ?: "-"),
              PrintRow(labels["status"] ?: "Status", effective),
              PrintRow(labels["issuedOn"] ?: "Issued on", formatInstant(row["created_at"].asInstant())),
              PrintRow(labels["validFrom"] ?: "Valid from", formatInstant(row["valid_from"].asInstant())),
              PrintRow(labels["validUntil"] ?: "Valid until", formatInstant(row["valid_until"].asInstant())),
              PrintRow(labels["purpose"] ?: "Purpose", row["purpose"]?.toString() ?: "-"),
            ),
          paragraphs = listOf(labels["validOnlyFor"] ?: "Valid only for the named visitor and time window."),
        ),
      )
    return PrintDocumentView(
      documentType = "VISITOR_PASS",
      locale = locale,
      title = labels["visitorPassTitle"] ?: "Attendant / visitor pass",
      hospitalName = hospitalName(row["hospital_id"] as? UUID),
      patientName = patientName(row["patient_id"] as? UUID),
      mrn = null,
      generatedAt = Instant.now(),
      labels = labels,
      sections = sections,
      meta =
        mapOf(
          "passId" to row["id"],
          "passNumber" to row["pass_number"],
          "visitorName" to row["visitor_name"],
          "qrToken" to row["qr_token"],
          "status" to effective,
          "validFrom" to row["valid_from"].asInstant(),
          "validUntil" to row["valid_until"].asInstant(),
        ),
    )
  }

  @Transactional(readOnly = true)
  fun portalRightsCharter(
    userId: UUID,
    lang: String?,
  ): PrintDocumentView = rightsCharter(accountFor(userId).hospitalId, lang)

  @Transactional(readOnly = true)
  fun rightsCharter(
    hospitalId: UUID?,
    lang: String?,
  ): PrintDocumentView {
    val (locale, labels) = labelsFor(lang)
    val charter =
      if (hospitalId != null) {
        jdbc
          .queryForList(
            """
            select * from patientdocs.rights_charter
            where hospital_id = ? and locale = ? and active = true
            order by updated_at desc limit 1
            """.trimIndent(),
            hospitalId,
            locale,
          ).firstOrNull()
      } else {
        null
      } ?: jdbc
        .queryForList(
          """
          select * from patientdocs.rights_charter
          where hospital_id is null and locale = ? and active = true
          order by updated_at desc limit 1
          """.trimIndent(),
          locale,
        ).firstOrNull()
        ?: jdbc
          .queryForList(
            """
            select * from patientdocs.rights_charter
            where hospital_id is null and locale = 'en' and active = true
            order by updated_at desc limit 1
            """.trimIndent(),
          ).firstOrNull()
        ?: throw IllegalStateException("RIGHTS_CHARTER_NOT_CONFIGURED")
    val sections = mutableListOf<PrintSection>()
    val preamble = charter["preamble"]?.toString().orEmpty()
    if (preamble.isNotBlank()) {
      sections +=
        PrintSection(
          key = "preamble",
          title = labels["purpose"] ?: "Purpose",
          paragraphs = listOf(preamble),
        )
    }
    parseJson(charter["sections"]).forEachIndexed { index, node ->
      val title = node.path("title").asText("")
      val body = node.path("body").asText("")
      if (title.isNotBlank() || body.isNotBlank()) {
        sections +=
          PrintSection(
            key = "section-${index + 1}",
            title = title.ifBlank { labels["rightsTitle"] ?: "Patient rights" },
            paragraphs = listOf(body).filter { it.isNotBlank() },
          )
      }
    }
    return PrintDocumentView(
      documentType = "PATIENT_RIGHTS_CHARTER",
      locale = locale,
      title = charter["title"]?.toString() ?: (labels["rightsTitle"] ?: "Patient rights"),
      hospitalName = hospitalName(hospitalId),
      patientName = null,
      mrn = null,
      generatedAt = Instant.now(),
      labels = labels,
      sections = sections,
      meta = mapOf("version" to charter["version"], "locale" to locale),
    )
  }

  // ---------------------------------------------------------------------------
  // Attendant / visitor passes and gate movement log
  // ---------------------------------------------------------------------------
  @Transactional(readOnly = true)
  fun portalVisitorPasses(userId: UUID): List<Map<String, Any?>> {
    val account = accountFor(userId)
    return jdbc
      .queryForList(
        """
        select * from patient.visitor_pass
        where hospital_id = ? and patient_id = ?
        order by created_at desc limit 100
        """.trimIndent(),
        account.hospitalId,
        account.patientId,
      ).map { it.toPassView() }
  }

  @Transactional(readOnly = true)
  fun listPasses(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<Map<String, Any?>> {
    val wanted = status?.trim()?.lowercase()?.ifEmpty { null }
    return jdbc
      .queryForList(
        """
        select * from patient.visitor_pass
        where hospital_id = ?
          and (cast(? as uuid) is null or patient_id = ?)
        order by created_at desc limit 200
        """.trimIndent(),
        hospitalId,
        patientId,
        patientId,
      ).map { it.toPassView() }
      .filter { wanted == null || (it["status"] as? String)?.lowercase() == wanted }
  }

  @Transactional
  fun issueVisitorPass(
    hospitalId: UUID,
    dto: VisitorPassIssueRequest,
    actorId: UUID?,
  ): Map<String, Any?> {
    val patient = patientRecordRepository.findById(dto.patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    if (patient.hospitalId != null && patient.hospitalId != hospitalId) throw AccessDeniedException("TENANT_FORBIDDEN")
    val visitorName = dto.visitorName.trim()
    if (visitorName.isEmpty()) throw IllegalArgumentException("VISITOR_NAME_REQUIRED")
    if (dto.validMinutes <= 0 || dto.validMinutes > 10080) throw IllegalArgumentException("VISITOR_PASS_VALIDITY_INVALID")
    val lastPass =
      jdbc
        .queryForList(
          "select pass_number from patient.visitor_pass where hospital_id = ? order by created_at desc limit 1",
          hospitalId,
        ).firstOrNull()
        ?.get("pass_number")
        ?.toString()
    val sequence = lastPass?.substringAfterLast('-')?.toIntOrNull() ?: 0
    val passNumber = String.format("VP-%04d", sequence + 1)
    val now = Instant.now()
    val validUntil = now.plusSeconds(dto.validMinutes * 60L)
    val id =
      jdbc.queryForObject(
        """
        insert into patient.visitor_pass
          (hospital_id, patient_id, visit_id, pass_number, visitor_name, relation, phone, id_reference,
           purpose, host_name, qr_token, status, valid_from, valid_until, issued_by, created_by, updated_by)
        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'active', ?, ?, ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        hospitalId,
        dto.patientId,
        dto.visitId,
        passNumber,
        visitorName.take(120),
        dto.relation
          .trim()
          .lowercase()
          .ifEmpty { "attendant" }
          .take(30),
        dto.phone
          ?.trim()
          ?.take(30)
          ?.ifEmpty { null },
        dto.idReference
          ?.trim()
          ?.take(60)
          ?.ifEmpty { null },
        dto.purpose
          ?.trim()
          ?.take(200)
          ?.ifEmpty { null },
        dto.hostName
          ?.trim()
          ?.take(160)
          ?.ifEmpty { null },
        UUID.randomUUID().toString(),
        Timestamp.from(now),
        Timestamp.from(validUntil),
        actorId,
        actorId,
        actorId,
      )!!
    notifyPatient(
      dto.patientId,
      hospitalId,
      "visitor_pass_issued",
      mapOf(
        "passNumber" to passNumber,
        "visitorName" to visitorName,
        "validUntil" to formatInstant(validUntil),
      ),
      actorId,
    )
    val row = passRow(id) ?: throw IllegalStateException("VISITOR_PASS_CREATE_FAILED")
    return row.toPassView()
  }

  @Transactional
  fun revokePass(
    hospitalId: UUID,
    passId: UUID,
    reason: String?,
    actorId: UUID?,
  ): Map<String, Any?> {
    val updated =
      jdbc.update(
        """
        update patient.visitor_pass
        set status = 'revoked', revoked_at = now(), revoke_reason = ?, updated_at = now(), updated_by = ?, version = version + 1
        where id = ? and hospital_id = ? and status = 'active'
        """.trimIndent(),
        reason?.trim()?.take(300)?.ifEmpty { "Revoked by staff" },
        actorId,
        passId,
        hospitalId,
      )
    if (updated == 0) throw IllegalArgumentException("VISITOR_PASS_NOT_ACTIVE")
    return (passRow(passId) ?: throw IllegalArgumentException("VISITOR_PASS_NOT_FOUND")).toPassView()
  }

  @Transactional
  fun returnPass(
    hospitalId: UUID,
    passId: UUID,
    actorId: UUID?,
  ): Map<String, Any?> {
    val updated =
      jdbc.update(
        """
        update patient.visitor_pass
        set status = 'returned', returned_at = now(), updated_at = now(), updated_by = ?, version = version + 1
        where id = ? and hospital_id = ? and status = 'active'
        """.trimIndent(),
        actorId,
        passId,
        hospitalId,
      )
    if (updated == 0) throw IllegalArgumentException("VISITOR_PASS_NOT_ACTIVE")
    return (passRow(passId) ?: throw IllegalArgumentException("VISITOR_PASS_NOT_FOUND")).toPassView()
  }

  @Transactional(readOnly = true)
  fun lookupPass(
    hospitalId: UUID,
    qrToken: String,
  ): Map<String, Any?> {
    val token = qrToken.trim()
    if (token.isEmpty()) throw IllegalArgumentException("PASS_TOKEN_REQUIRED")
    val row =
      jdbc
        .queryForList(
          "select * from patient.visitor_pass where hospital_id = ? and qr_token = ?",
          hospitalId,
          token,
        ).firstOrNull() ?: throw IllegalArgumentException("VISITOR_PASS_NOT_FOUND")
    return row.toPassView()
  }

  @Transactional
  fun scanPass(
    hospitalId: UUID,
    dto: VisitorPassScanDto,
    actorId: UUID?,
  ): VisitorPassScanView {
    val token = dto.qrToken.trim()
    if (token.isEmpty()) throw IllegalArgumentException("PASS_TOKEN_REQUIRED")
    val direction = dto.direction.trim().uppercase()
    if (direction !in setOf("ENTRY", "EXIT")) throw IllegalArgumentException("PASS_DIRECTION_INVALID")
    val gate =
      dto.gate
        .trim()
        .ifEmpty { "MAIN_GATE" }
        .take(80)
    val now = Instant.now()
    val row =
      jdbc
        .queryForList(
          "select * from patient.visitor_pass where hospital_id = ? and qr_token = ?",
          hospitalId,
          token,
        ).firstOrNull()
    if (row == null) {
      val movementId =
        jdbc.queryForObject(
          """
          insert into patientdocs.visitor_pass_movement
            (hospital_id, pass_id, pass_number, patient_id, qr_token, gate, direction, result, reason, scanned_by, scanned_at)
          values (?, null, null, null, ?, ?, ?, 'DENIED', 'PASS_NOT_FOUND', ?, ?)
          returning id
          """.trimIndent(),
          UUID::class.java,
          hospitalId,
          token.take(80),
          gate,
          direction,
          actorId,
          Timestamp.from(now),
        )!!
      return VisitorPassScanView(
        allowed = false,
        result = "DENIED",
        reason = "PASS_NOT_FOUND",
        movementId = movementId,
        scannedAt = now,
        passId = null,
        passNumber = null,
        visitorName = null,
        patientId = null,
        patientName = null,
        validUntil = null,
        direction = direction,
        gate = gate,
      )
    }
    val passId = row["id"] as UUID
    val effective = effectivePassStatus(row)
    var result = "ALLOWED"
    var reason: String? = null
    if (effective != "active") {
      result = "DENIED"
      reason = effective.uppercase()
    } else {
      val last =
        jdbc
          .queryForList(
            """
            select direction from patientdocs.visitor_pass_movement
            where pass_id = ? and hospital_id = ? and result = 'ALLOWED'
            order by scanned_at desc limit 1
            """.trimIndent(),
            passId,
            hospitalId,
          ).firstOrNull()
          ?.get("direction")
          ?.toString()
      if (direction == "ENTRY" && last == "ENTRY") {
        result = "DENIED"
        reason = "ALREADY_INSIDE"
      } else if (direction == "EXIT" && last != "ENTRY") {
        result = "DENIED"
        reason = "NOT_INSIDE"
      }
    }
    val movementId =
      jdbc.queryForObject(
        """
        insert into patientdocs.visitor_pass_movement
          (hospital_id, pass_id, pass_number, patient_id, qr_token, gate, direction, result, reason, scanned_by, scanned_at)
        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        hospitalId,
        passId,
        row["pass_number"],
        row["patient_id"],
        token,
        gate,
        direction,
        result,
        reason,
        actorId,
        Timestamp.from(now),
      )!!
    return VisitorPassScanView(
      allowed = result == "ALLOWED",
      result = result,
      reason = reason,
      movementId = movementId,
      scannedAt = now,
      passId = passId,
      passNumber = row["pass_number"]?.toString(),
      visitorName = row["visitor_name"]?.toString(),
      patientId = row["patient_id"] as? UUID,
      patientName = patientName(row["patient_id"] as? UUID),
      validUntil = row["valid_until"].asInstant(),
      direction = direction,
      gate = gate,
    )
  }

  @Transactional(readOnly = true)
  fun passMovements(
    hospitalId: UUID,
    passId: UUID?,
  ): List<Map<String, Any?>> =
    jdbc
      .queryForList(
        """
        select * from patientdocs.visitor_pass_movement
        where hospital_id = ? and (cast(? as uuid) is null or pass_id = ?)
        order by scanned_at desc limit 200
        """.trimIndent(),
        hospitalId,
        passId,
        passId,
      ).map { row ->
        mapOf(
          "id" to row["id"],
          "passId" to row["pass_id"],
          "passNumber" to row["pass_number"],
          "patientId" to row["patient_id"],
          "patientName" to patientName(row["patient_id"] as? UUID),
          "gate" to row["gate"],
          "direction" to row["direction"],
          "result" to row["result"],
          "reason" to row["reason"],
          "scannedBy" to row["scanned_by"],
          "scannedAt" to row["scanned_at"].asInstant(),
        )
      }

  // ---------------------------------------------------------------------------
  // Grievance SLA workflow
  // ---------------------------------------------------------------------------
  @Transactional
  fun createGrievanceForAccount(
    userId: UUID,
    dto: GrievanceCreateDto,
  ): Map<String, Any?> {
    val account = accountFor(userId)
    return createGrievance(account.hospitalId, account.patientId, dto, userId)
  }

  @Transactional
  fun createGrievance(
    hospitalId: UUID,
    patientId: UUID,
    dto: GrievanceCreateDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val subject = dto.subject.trim()
    if (subject.isEmpty()) throw IllegalArgumentException("GRIEVANCE_SUBJECT_REQUIRED")
    val severity =
      dto.severity
        .trim()
        .uppercase()
        .ifEmpty { "NORMAL" }
    if (severity !in GRIEVANCE_SEVERITIES) throw IllegalArgumentException("GRIEVANCE_SEVERITY_INVALID")
    val slaHours =
      when (severity) {
        "CRITICAL" -> 4
        "HIGH" -> 24
        "LOW" -> 72
        else -> 48
      }
    val now = Instant.now()
    val dueAt = now.plusSeconds(slaHours * 3600L)
    val number =
      "GR-" +
        UUID
          .randomUUID()
          .toString()
          .replace("-", "")
          .take(8)
          .uppercase()
    val id =
      jdbc.queryForObject(
        """
        insert into patientdocs.grievance
          (hospital_id, patient_id, grievance_number, category, subject, description, severity, status,
           sla_hours, sla_due_at, created_by, updated_by)
        values (?, ?, ?, ?, ?, ?, ?, 'OPEN', ?, ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        hospitalId,
        patientId,
        number,
        dto.category
          .trim()
          .lowercase()
          .ifEmpty { "general" }
          .take(40),
        subject.take(200),
        dto.description
          ?.trim()
          ?.take(4000)
          ?.ifEmpty { null },
        severity,
        slaHours,
        Timestamp.from(dueAt),
        actorId,
        actorId,
      )!!
    addGrievanceEvent(hospitalId, id, "CREATED", "Grievance registered with ${slaHours}h SLA", actorId)
    return grievanceView(id, hospitalId)
  }

  @Transactional
  fun listGrievances(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
    overdueOnly: Boolean,
  ): List<Map<String, Any?>> {
    autoEscalateOverdue(hospitalId)
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    return jdbc
      .queryForList(
        """
        select g.*, p.first_name, p.last_name, p.mrn
        from patientdocs.grievance g
        left join patient.patient_record p on p.id = g.patient_id
        where g.hospital_id = ?
          and (cast(? as varchar) is null or g.status = ?)
          and (cast(? as uuid) is null or g.patient_id = ?)
          and (cast(? as boolean) = false or (g.resolved_at is null and g.sla_due_at < now()))
        order by g.created_at desc limit 200
        """.trimIndent(),
        hospitalId,
        st,
        st,
        patientId,
        patientId,
        overdueOnly,
      ).map { it.toGrievanceView() }
  }

  @Transactional(readOnly = true)
  fun portalGrievances(userId: UUID): List<Map<String, Any?>> {
    val account = accountFor(userId)
    return jdbc
      .queryForList(
        """
        select g.*, p.first_name, p.last_name, p.mrn
        from patientdocs.grievance g
        left join patient.patient_record p on p.id = g.patient_id
        where g.hospital_id = ? and g.patient_id = ?
        order by g.created_at desc limit 100
        """.trimIndent(),
        account.hospitalId,
        account.patientId,
      ).map { it.toGrievanceView() }
  }

  @Transactional
  fun acknowledgeGrievance(
    hospitalId: UUID,
    grievanceId: UUID,
    dto: GrievanceActionDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val row = grievanceRow(grievanceId, hospitalId)
    if (row["status"] == "RESOLVED") throw IllegalStateException("GRIEVANCE_ALREADY_RESOLVED")
    jdbc.update(
      """
      update patientdocs.grievance
      set status = 'ACKNOWLEDGED', acknowledged_at = coalesce(acknowledged_at, now()), acknowledged_by = ?,
          assigned_to = coalesce(?, assigned_to), updated_at = now(), updated_by = ?, version = version + 1
      where id = ? and hospital_id = ?
      """.trimIndent(),
      actorId,
      dto.assignedTo,
      actorId,
      grievanceId,
      hospitalId,
    )
    addGrievanceEvent(hospitalId, grievanceId, "ACKNOWLEDGED", dto.notes?.trim()?.take(1000) ?: "Grievance acknowledged", actorId)
    val updated = grievanceRow(grievanceId, hospitalId)
    notifyPatient(
      updated["patient_id"] as UUID,
      hospitalId,
      "grievance_acknowledged",
      mapOf(
        "grievanceNumber" to (updated["grievance_number"]?.toString() ?: "-"),
        "slaDue" to formatInstant(updated["sla_due_at"].asInstant()),
      ),
      actorId,
    )
    return grievanceView(grievanceId, hospitalId)
  }

  @Transactional
  fun resolveGrievance(
    hospitalId: UUID,
    grievanceId: UUID,
    dto: GrievanceActionDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val resolution =
      dto.resolution
        ?.trim()
        .orEmpty()
        .ifEmpty { dto.notes?.trim().orEmpty() }
    if (resolution.isEmpty()) throw IllegalArgumentException("GRIEVANCE_RESOLUTION_REQUIRED")
    val row = grievanceRow(grievanceId, hospitalId)
    if (row["status"] == "RESOLVED") throw IllegalStateException("GRIEVANCE_ALREADY_RESOLVED")
    jdbc.update(
      """
      update patientdocs.grievance
      set status = 'RESOLVED', resolved_at = now(), resolved_by = ?, resolution = ?,
          updated_at = now(), updated_by = ?, version = version + 1
      where id = ? and hospital_id = ?
      """.trimIndent(),
      actorId,
      resolution.take(4000),
      actorId,
      grievanceId,
      hospitalId,
    )
    addGrievanceEvent(hospitalId, grievanceId, "RESOLVED", resolution.take(1000), actorId)
    notifyPatient(
      row["patient_id"] as UUID,
      hospitalId,
      "grievance_resolved",
      mapOf(
        "grievanceNumber" to (row["grievance_number"]?.toString() ?: "-"),
        "resolution" to resolution.take(400),
      ),
      actorId,
    )
    return grievanceView(grievanceId, hospitalId)
  }

  @Transactional
  fun escalateGrievance(
    hospitalId: UUID,
    grievanceId: UUID,
    dto: GrievanceActionDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val row = grievanceRow(grievanceId, hospitalId)
    if (row["status"] == "RESOLVED") throw IllegalStateException("GRIEVANCE_ALREADY_RESOLVED")
    val reason =
      dto.notes
        ?.trim()
        ?.take(400)
        ?.ifEmpty { null } ?: "Escalated for senior review"
    jdbc.update(
      """
      update patientdocs.grievance
      set status = 'ESCALATED', escalated_at = now(), escalation_reason = ?, assigned_to = coalesce(?, assigned_to),
          updated_at = now(), updated_by = ?, version = version + 1
      where id = ? and hospital_id = ?
      """.trimIndent(),
      reason,
      dto.assignedTo,
      actorId,
      grievanceId,
      hospitalId,
    )
    addGrievanceEvent(hospitalId, grievanceId, "ESCALATED", reason, actorId)
    return grievanceView(grievanceId, hospitalId)
  }

  @Transactional(readOnly = true)
  fun grievanceEvents(
    hospitalId: UUID,
    grievanceId: UUID,
  ): List<Map<String, Any?>> {
    grievanceRow(grievanceId, hospitalId)
    return jdbc
      .queryForList(
        "select * from patientdocs.grievance_event where grievance_id = ? and hospital_id = ? order by created_at asc",
        grievanceId,
        hospitalId,
      ).map { row ->
        mapOf(
          "id" to row["id"],
          "eventType" to row["event_type"],
          "notes" to row["notes"],
          "actorId" to row["actor_id"],
          "createdAt" to row["created_at"].asInstant(),
        )
      }
  }

  private fun autoEscalateOverdue(hospitalId: UUID) {
    val due =
      jdbc.queryForList(
        """
        select id from patientdocs.grievance
        where hospital_id = ? and status in ('OPEN', 'ACKNOWLEDGED') and sla_due_at < now()
        """.trimIndent(),
        hospitalId,
      )
    for (row in due) {
      val id = row["id"] as UUID
      val updated =
        jdbc.update(
          """
          update patientdocs.grievance
          set status = 'ESCALATED', escalated_at = now(), escalation_reason = coalesce(escalation_reason, 'SLA breached'),
              updated_at = now(), version = version + 1
          where id = ? and hospital_id = ? and status in ('OPEN', 'ACKNOWLEDGED')
          """.trimIndent(),
          id,
          hospitalId,
        )
      if (updated > 0) addGrievanceEvent(hospitalId, id, "SLA_BREACHED", "Automatically escalated after SLA breach", null)
    }
  }

  private fun addGrievanceEvent(
    hospitalId: UUID,
    grievanceId: UUID,
    eventType: String,
    notes: String?,
    actorId: UUID?,
  ) {
    jdbc.update(
      """
      insert into patientdocs.grievance_event (hospital_id, grievance_id, event_type, notes, actor_id)
      values (?, ?, ?, ?, ?)
      """.trimIndent(),
      hospitalId,
      grievanceId,
      eventType,
      notes?.take(1000),
      actorId,
    )
  }

  private fun grievanceRow(
    grievanceId: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> =
    jdbc
      .queryForList(
        "select * from patientdocs.grievance where id = ? and hospital_id = ?",
        grievanceId,
        hospitalId,
      ).firstOrNull() ?: throw IllegalArgumentException("GRIEVANCE_NOT_FOUND")

  private fun grievanceView(
    id: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> {
    val row =
      jdbc
        .queryForList(
          """
          select g.*, p.first_name, p.last_name, p.mrn
          from patientdocs.grievance g
          left join patient.patient_record p on p.id = g.patient_id
          where g.id = ? and g.hospital_id = ?
          """.trimIndent(),
          id,
          hospitalId,
        ).firstOrNull() ?: throw IllegalArgumentException("GRIEVANCE_NOT_FOUND")
    return row.toGrievanceView()
  }

  // ---------------------------------------------------------------------------
  // Medical records requests with fees
  // ---------------------------------------------------------------------------
  @Transactional
  fun createMedicalRecordsRequestForAccount(
    userId: UUID,
    dto: MedicalRecordsRequestCreateDto,
  ): Map<String, Any?> {
    val account = accountFor(userId)
    val records = dto.recordsRequested.trim()
    if (records.isEmpty()) throw IllegalArgumentException("MEDICAL_RECORDS_REQUIRED")
    if (records.length > 4000) throw IllegalArgumentException("MEDICAL_RECORDS_TOO_LONG")
    val deliveryMode =
      dto.deliveryMode
        .trim()
        .uppercase()
        .ifEmpty { "PICKUP" }
    if (deliveryMode !in DELIVERY_MODES) throw IllegalArgumentException("MEDICAL_RECORDS_DELIVERY_MODE_INVALID")
    val pageCount = dto.pageCount.coerceIn(1, 500)
    val fee = feeFor(pageCount, deliveryMode)
    val now = Instant.now()
    val requestNumber =
      "MR-" + now.atZone(ZoneId.of("Asia/Kolkata")).year + "-" +
        UUID
          .randomUUID()
          .toString()
          .replace("-", "")
          .take(6)
          .uppercase()
    val id =
      jdbc.queryForObject(
        """
        insert into patientdocs.medical_record_request
          (hospital_id, patient_id, request_number, records_requested, purpose, delivery_mode, page_count,
           fee_inr, payment_status, status, due_at, notes, created_by, updated_by)
        values (?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', 'REQUESTED', ?, ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        account.hospitalId,
        account.patientId,
        requestNumber,
        records.take(4000),
        dto.purpose
          ?.trim()
          ?.take(200)
          ?.ifEmpty { null },
        deliveryMode,
        pageCount,
        fee,
        Timestamp.from(now.plus(Duration.ofDays(7))),
        dto.notes
          ?.trim()
          ?.take(1000)
          ?.ifEmpty { null },
        userId,
        userId,
      )!!
    return medicalRecordsView(id, account.hospitalId)
  }

  @Transactional(readOnly = true)
  fun portalMedicalRecordsRequests(userId: UUID): List<Map<String, Any?>> {
    val account = accountFor(userId)
    return jdbc
      .queryForList(
        """
        select r.*, p.first_name, p.last_name, p.mrn
        from patientdocs.medical_record_request r
        left join patient.patient_record p on p.id = r.patient_id
        where r.hospital_id = ? and r.patient_id = ?
        order by r.created_at desc limit 100
        """.trimIndent(),
        account.hospitalId,
        account.patientId,
      ).map { it.toMedicalRecordsView() }
  }

  @Transactional(readOnly = true)
  fun listMedicalRecordsRequests(
    hospitalId: UUID,
    status: String?,
    paymentStatus: String?,
    patientId: UUID?,
  ): List<Map<String, Any?>> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    val pay = paymentStatus?.trim()?.uppercase()?.ifEmpty { null }
    return jdbc
      .queryForList(
        """
        select r.*, p.first_name, p.last_name, p.mrn
        from patientdocs.medical_record_request r
        left join patient.patient_record p on p.id = r.patient_id
        where r.hospital_id = ?
          and (cast(? as varchar) is null or r.status = ?)
          and (cast(? as varchar) is null or r.payment_status = ?)
          and (cast(? as uuid) is null or r.patient_id = ?)
        order by r.created_at desc limit 200
        """.trimIndent(),
        hospitalId,
        st,
        st,
        pay,
        pay,
        patientId,
        patientId,
      ).map { it.toMedicalRecordsView() }
  }

  @Transactional
  fun payMedicalRecordsRequest(
    userId: UUID,
    requestId: UUID,
  ): Map<String, Any?> {
    val account = accountFor(userId)
    val row = medicalRecordsRow(requestId, account.hospitalId)
    if (row["patient_id"] != account.patientId) throw AccessDeniedException("PORTAL_ACCESS_DENIED")
    if (row["status"] == "REJECTED") throw IllegalStateException("MEDICAL_RECORDS_REQUEST_REJECTED")
    if (row["payment_status"] == "PAID") throw IllegalStateException("MEDICAL_RECORDS_ALREADY_PAID")
    val reference =
      "MRPAY-" +
        UUID
          .randomUUID()
          .toString()
          .replace("-", "")
          .take(12)
          .uppercase()
    jdbc.update(
      """
      update patientdocs.medical_record_request
      set payment_status = 'PAID', payment_reference = ?, payment_received_at = now(),
          updated_at = now(), updated_by = ?, version = version + 1
      where id = ? and hospital_id = ?
      """.trimIndent(),
      reference,
      userId,
      requestId,
      account.hospitalId,
    )
    return medicalRecordsView(requestId, account.hospitalId)
  }

  @Transactional
  fun updateMedicalRecordsRequest(
    hospitalId: UUID,
    requestId: UUID,
    dto: MedicalRecordsUpdateDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val row = medicalRecordsRow(requestId, hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: (row["status"] as String)
    if (status !in RECORD_STATUSES) throw IllegalArgumentException("MEDICAL_RECORDS_STATUS_INVALID")
    val paymentStatus =
      dto.paymentStatus
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: (row["payment_status"] as String)
    if (paymentStatus !in PAYMENT_STATUSES) throw IllegalArgumentException("MEDICAL_RECORDS_PAYMENT_STATUS_INVALID")
    val paymentRef =
      dto.paymentReference
        ?.trim()
        ?.take(120)
        ?.ifEmpty { null } ?: (row["payment_reference"] as? String)
    val notes =
      dto.notes
        ?.trim()
        ?.take(1000)
        ?.ifEmpty { null } ?: (row["notes"] as? String)
    val rejection =
      dto.rejectionReason
        ?.trim()
        ?.take(400)
        ?.ifEmpty { null } ?: (row["rejection_reason"] as? String)
    if (status == "REJECTED" && rejection.isNullOrBlank()) throw IllegalArgumentException("MEDICAL_RECORDS_REJECTION_REASON_REQUIRED")
    val now = Instant.now()
    val fulfilledAt = if (status == "FULFILLED") Timestamp.from(now) else (row["fulfilled_at"] as? Timestamp)
    val paymentReceivedAt =
      if (paymentStatus == "PAID") {
        (row["payment_received_at"] as? Timestamp) ?: Timestamp.from(now)
      } else {
        row["payment_received_at"] as? Timestamp
      }
    jdbc.update(
      """
      update patientdocs.medical_record_request
      set status = ?, payment_status = ?, payment_reference = ?, payment_received_at = ?,
          fulfilled_at = ?, fulfilled_by = case when ? = 'FULFILLED' then ? else fulfilled_by end,
          rejection_reason = ?, notes = ?, updated_at = now(), updated_by = ?, version = version + 1
      where id = ? and hospital_id = ?
      """.trimIndent(),
      status,
      paymentStatus,
      paymentRef,
      paymentReceivedAt,
      fulfilledAt,
      status,
      actorId,
      rejection,
      notes,
      actorId,
      requestId,
      hospitalId,
    )
    if (status == "FULFILLED") {
      notifyPatient(
        row["patient_id"] as UUID,
        hospitalId,
        "medical_records_ready",
        mapOf(
          "requestNumber" to (row["request_number"]?.toString() ?: "-"),
          "fee" to formatMoney(row["fee_inr"]),
          "deliveryMode" to (row["delivery_mode"] as? String ?: "PICKUP"),
        ),
        actorId,
      )
    }
    return medicalRecordsView(requestId, hospitalId)
  }

  private fun medicalRecordsRow(
    requestId: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> =
    jdbc
      .queryForList(
        "select * from patientdocs.medical_record_request where id = ? and hospital_id = ?",
        requestId,
        hospitalId,
      ).firstOrNull() ?: throw IllegalArgumentException("MEDICAL_RECORDS_REQUEST_NOT_FOUND")

  private fun medicalRecordsView(
    id: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> {
    val row =
      jdbc
        .queryForList(
          """
          select r.*, p.first_name, p.last_name, p.mrn
          from patientdocs.medical_record_request r
          left join patient.patient_record p on p.id = r.patient_id
          where r.id = ? and r.hospital_id = ?
          """.trimIndent(),
          id,
          hospitalId,
        ).firstOrNull() ?: throw IllegalArgumentException("MEDICAL_RECORDS_REQUEST_NOT_FOUND")
    return row.toMedicalRecordsView()
  }

  private fun feeFor(
    pageCount: Int,
    deliveryMode: String,
  ): BigDecimal {
    var fee = 200 + pageCount * 10
    if (deliveryMode == "COURIER") fee += 100
    return BigDecimal.valueOf(fee.toLong())
  }

  // ---------------------------------------------------------------------------
  // DPDP privacy rights requests
  // ---------------------------------------------------------------------------
  @Transactional
  fun createDpdpRequestForAccount(
    userId: UUID,
    dto: DpdpRequestCreateDto,
  ): Map<String, Any?> {
    val account = accountFor(userId)
    val type = dto.requestType.trim().uppercase()
    if (type !in DPDP_TYPES) throw IllegalArgumentException("DPDP_REQUEST_TYPE_INVALID")
    val details = dto.details.trim()
    if (details.isEmpty()) throw IllegalArgumentException("DPDP_DETAILS_REQUIRED")
    val now = Instant.now()
    val dueAt = now.plus(Duration.ofDays(30))
    val id =
      jdbc.queryForObject(
        """
        insert into patientdocs.dpdp_request
          (hospital_id, patient_id, request_type, details, status, due_at, created_by, updated_by)
        values (?, ?, ?, ?, 'RECEIVED', ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        account.hospitalId,
        account.patientId,
        type,
        details.take(4000),
        Timestamp.from(dueAt),
        userId,
        userId,
      )!!
    notifyPatient(
      account.patientId,
      account.hospitalId,
      "dpdp_request_received",
      mapOf(
        "requestType" to type,
        "dueDate" to formatInstant(dueAt),
      ),
      userId,
    )
    return dpdpView(id, account.hospitalId)
  }

  @Transactional(readOnly = true)
  fun portalDpdpRequests(userId: UUID): List<Map<String, Any?>> {
    val account = accountFor(userId)
    return jdbc
      .queryForList(
        """
        select r.*, p.first_name, p.last_name, p.mrn
        from patientdocs.dpdp_request r
        left join patient.patient_record p on p.id = r.patient_id
        where r.hospital_id = ? and r.patient_id = ?
        order by r.created_at desc limit 100
        """.trimIndent(),
        account.hospitalId,
        account.patientId,
      ).map { it.toDpdpView() }
  }

  @Transactional
  fun listDpdpRequests(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<Map<String, Any?>> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    return jdbc
      .queryForList(
        """
        select r.*, p.first_name, p.last_name, p.mrn
        from patientdocs.dpdp_request r
        left join patient.patient_record p on p.id = r.patient_id
        where r.hospital_id = ?
          and (cast(? as varchar) is null or r.status = ?)
          and (cast(? as uuid) is null or r.patient_id = ?)
        order by r.created_at desc limit 200
        """.trimIndent(),
        hospitalId,
        st,
        st,
        patientId,
        patientId,
      ).map { it.toDpdpView() }
  }

  @Transactional
  fun respondDpdpRequest(
    hospitalId: UUID,
    requestId: UUID,
    dto: DpdpRespondDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    jdbc
      .queryForList(
        "select id from patientdocs.dpdp_request where id = ? and hospital_id = ?",
        requestId,
        hospitalId,
      ).firstOrNull() ?: throw IllegalArgumentException("DPDP_REQUEST_NOT_FOUND")
    val status = dto.status.trim().uppercase()
    if (status !in DPDP_STATUSES) throw IllegalArgumentException("DPDP_STATUS_INVALID")
    val response = dto.response.trim()
    if (response.isEmpty()) throw IllegalArgumentException("DPDP_RESPONSE_REQUIRED")
    val now = Instant.now()
    jdbc.update(
      """
      update patientdocs.dpdp_request
      set status = ?, response = ?, responded_at = ?, responded_by = ?, updated_at = now(), updated_by = ?, version = version + 1
      where id = ? and hospital_id = ?
      """.trimIndent(),
      status,
      response.take(4000),
      Timestamp.from(now),
      actorId,
      actorId,
      requestId,
      hospitalId,
    )
    return dpdpView(requestId, hospitalId)
  }

  private fun dpdpView(
    id: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> {
    val row =
      jdbc
        .queryForList(
          """
          select r.*, p.first_name, p.last_name, p.mrn
          from patientdocs.dpdp_request r
          left join patient.patient_record p on p.id = r.patient_id
          where r.id = ? and r.hospital_id = ?
          """.trimIndent(),
          id,
          hospitalId,
        ).firstOrNull() ?: throw IllegalArgumentException("DPDP_REQUEST_NOT_FOUND")
    return row.toDpdpView()
  }

  // ---------------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------------
  private fun accountFor(userId: UUID): PortalAccount {
    val account = accountRepository.findByUserId(userId) ?: throw AccessDeniedException("PORTAL_ACCOUNT_REQUIRED")
    if (account.status != "ACTIVE") throw AccessDeniedException("PORTAL_ACCOUNT_INACTIVE")
    return account
  }

  private fun labelsFor(lang: String?): Pair<String, Map<String, String>> {
    val locale = normalizeLocale(lang)
    var labels = readLabels(locale)
    if (labels.isEmpty() && locale != "en") {
      labels = readLabels("en")
    }
    if (labels.isEmpty()) labels = ENGLISH_LABELS
    return locale to labels
  }

  private fun readLabels(locale: String): Map<String, String> {
    val raw =
      jdbc
        .queryForList("select labels from patientdocs.print_locale where locale = ?", locale)
        .firstOrNull()
        ?.get("labels") ?: return emptyMap()
    val node = parseJson(raw)
    val out = linkedMapOf<String, String>()
    node.fields().forEach { (key, value) -> if (!value.isNull) out[key] = value.asText() }
    return out
  }

  private fun normalizeLocale(raw: String?): String {
    val code =
      raw
        ?.trim()
        ?.lowercase()
        ?.substringBefore('-')
        ?.ifEmpty { null } ?: "en"
    return if (code in SUPPORTED_LOCALES) code else "en"
  }

  private fun parseJson(raw: Any?): JsonNode {
    if (raw == null) return objectMapper.createObjectNode()
    val text =
      when (raw) {
        is String -> raw
        is JsonNode -> return raw
        else -> raw.toString()
      }
    return runCatching { objectMapper.readTree(text) }.getOrElse { objectMapper.createObjectNode() }
  }

  private fun patientInfo(patientId: UUID): Map<String, Any?> {
    val patient = patientRecordRepository.findById(patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    val name = listOfNotNull(patient.firstName, patient.lastName).filter { it.isNotBlank() }.joinToString(" ")
    return mapOf(
      "id" to patient.id,
      "name" to name.ifBlank { patient.mrn },
      "mrn" to patient.mrn,
      "phone" to patient.phone,
      "hospitalId" to patient.hospitalId,
    )
  }

  private fun patientName(patientId: UUID?): String? {
    if (patientId == null) return null
    return patientRecordRepository.findById(patientId).orElse(null)?.let { p ->
      listOfNotNull(p.firstName, p.lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { p.mrn }
    }
  }

  private fun hospitalName(hospitalId: UUID?): String? {
    if (hospitalId == null) return null
    return jdbc
      .queryForList("select name from hospital_config.hospital where id = ?", hospitalId)
      .firstOrNull()
      ?.get("name")
      ?.toString()
  }

  private fun passRow(passId: UUID): Map<String, Any?>? = jdbc.queryForList("select * from patient.visitor_pass where id = ?", passId).firstOrNull()

  private fun effectivePassStatus(row: Map<String, Any?>): String {
    val status = (row["status"] as? String ?: "active").lowercase()
    if (status != "active") return status
    val now = Instant.now()
    val from = row["valid_from"].asInstant()
    val until = row["valid_until"].asInstant()
    if (from != null && now.isBefore(from)) return "not_yet_valid"
    if (until != null && now.isAfter(until)) return "expired"
    return "active"
  }

  private fun Map<String, Any?>.toPassView(): Map<String, Any?> =
    mapOf(
      "id" to this["id"],
      "hospitalId" to this["hospital_id"],
      "patientId" to this["patient_id"],
      "patientName" to patientName(this["patient_id"] as? UUID),
      "visitId" to this["visit_id"],
      "passNumber" to this["pass_number"],
      "visitorName" to this["visitor_name"],
      "relation" to this["relation"],
      "phone" to this["phone"],
      "idReference" to this["id_reference"],
      "purpose" to this["purpose"],
      "hostName" to this["host_name"],
      "qrToken" to this["qr_token"],
      "status" to effectivePassStatus(this),
      "validFrom" to this["valid_from"].asInstant(),
      "validUntil" to this["valid_until"].asInstant(),
      "issuedBy" to this["issued_by"],
      "returnedAt" to this["returned_at"].asInstant(),
      "revokedAt" to this["revoked_at"].asInstant(),
      "revokeReason" to this["revoke_reason"],
      "createdAt" to this["created_at"].asInstant(),
    )

  private fun Map<String, Any?>.toGrievanceView(): Map<String, Any?> {
    val due = this["sla_due_at"].asInstant()
    val resolved = this["resolved_at"].asInstant()
    val first = this["first_name"]?.toString().orEmpty()
    val last = this["last_name"]?.toString().orEmpty()
    val patientName = "$first $last".trim().ifBlank { null }
    return mapOf(
      "id" to this["id"],
      "hospitalId" to this["hospital_id"],
      "patientId" to this["patient_id"],
      "patientName" to patientName,
      "mrn" to this["mrn"],
      "grievanceNumber" to this["grievance_number"],
      "category" to this["category"],
      "subject" to this["subject"],
      "description" to this["description"],
      "severity" to this["severity"],
      "status" to this["status"],
      "slaHours" to this["sla_hours"],
      "slaDueAt" to due,
      "overdue" to (resolved == null && due != null && due.isBefore(Instant.now())),
      "assignedTo" to this["assigned_to"],
      "acknowledgedAt" to this["acknowledged_at"].asInstant(),
      "escalatedAt" to this["escalated_at"].asInstant(),
      "escalationReason" to this["escalation_reason"],
      "resolvedAt" to resolved,
      "resolution" to this["resolution"],
      "createdAt" to this["created_at"].asInstant(),
    )
  }

  private fun Map<String, Any?>.toMedicalRecordsView(): Map<String, Any?> {
    val first = this["first_name"]?.toString().orEmpty()
    val last = this["last_name"]?.toString().orEmpty()
    val patientName = "$first $last".trim().ifBlank { null }
    return mapOf(
      "id" to this["id"],
      "hospitalId" to this["hospital_id"],
      "patientId" to this["patient_id"],
      "patientName" to patientName,
      "mrn" to this["mrn"],
      "requestNumber" to this["request_number"],
      "recordsRequested" to this["records_requested"],
      "purpose" to this["purpose"],
      "deliveryMode" to this["delivery_mode"],
      "pageCount" to this["page_count"],
      "feeInr" to this["fee_inr"],
      "paymentStatus" to this["payment_status"],
      "paymentReference" to this["payment_reference"],
      "paymentReceivedAt" to this["payment_received_at"].asInstant(),
      "status" to this["status"],
      "dueAt" to this["due_at"].asInstant(),
      "fulfilledAt" to this["fulfilled_at"].asInstant(),
      "rejectionReason" to this["rejection_reason"],
      "notes" to this["notes"],
      "createdAt" to this["created_at"].asInstant(),
    )
  }

  private fun Map<String, Any?>.toDpdpView(): Map<String, Any?> {
    val first = this["first_name"]?.toString().orEmpty()
    val last = this["last_name"]?.toString().orEmpty()
    val patientName = "$first $last".trim().ifBlank { null }
    val due = this["due_at"].asInstant()
    val responded = this["responded_at"].asInstant()
    return mapOf(
      "id" to this["id"],
      "hospitalId" to this["hospital_id"],
      "patientId" to this["patient_id"],
      "patientName" to patientName,
      "mrn" to this["mrn"],
      "requestType" to this["request_type"],
      "details" to this["details"],
      "status" to this["status"],
      "response" to this["response"],
      "dueAt" to due,
      "overdue" to (responded == null && due != null && due.isBefore(Instant.now())),
      "respondedAt" to responded,
      "createdAt" to this["created_at"].asInstant(),
    )
  }

  private fun notifyPatient(
    patientId: UUID,
    hospitalId: UUID?,
    templateCode: String,
    variables: Map<String, String>,
    actorId: UUID?,
  ) {
    runCatching {
      notificationEventService.notifyPatient(
        patientId = patientId,
        hospitalId = hospitalId,
        templateCode = templateCode,
        variables = variables,
        actorId = actorId,
      )
    }
  }

  private fun formatInstant(value: Instant?): String = value?.let { PRINT_DATE.format(it) } ?: "-"

  private fun formatMoney(value: Any?): String {
    val amount =
      when (value) {
        is BigDecimal -> value
        is Number -> BigDecimal.valueOf(value.toDouble())
        else -> BigDecimal.ZERO
      }
    return "INR " + amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()
  }

  private fun Any?.asInstant(): Instant? =
    when (this) {
      is Timestamp -> toInstant()
      is OffsetDateTime -> toInstant()
      is Instant -> this
      else -> null
    }
}
