package com.squamed.core.worklists.service

import com.squamed.core.identity.security.SquamedPermissionEvaluator
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.worklists.api.PickerOptionView
import com.squamed.core.worklists.api.WorklistItemView
import com.squamed.core.worklists.api.WorklistSummaryItem
import com.squamed.core.worklists.api.WorklistSummaryView
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Date
import java.util.UUID

/**
 * Role-specific worklists backed by the operational tables the owning modules already write.
 * Every query is pinned to the caller's hospital; the controller enforces the module read right.
 */
@Service
@Transactional(readOnly = true)
class WorklistService {
  @PersistenceContext
  private lateinit var entityManager: EntityManager

  private fun dayWindow(): Pair<Instant, Instant> {
    val zone = ZoneId.systemDefault()
    val start = LocalDate.now(zone).atStartOfDay(zone).toInstant()
    val end =
      LocalDate
        .now(zone)
        .plusDays(1)
        .atStartOfDay(zone)
        .toInstant()
    return start to end
  }

  @Suppress("UNCHECKED_CAST")
  private fun rows(
    sql: String,
    params: Map<String, Any?>,
  ): List<Array<Any?>> {
    val query = entityManager.createNativeQuery(sql)
    params.forEach { (name, value) -> query.setParameter(name, value) }
    return query.resultList as List<Array<Any?>>
  }

  private fun uuid(value: Any?): UUID? =
    when (value) {
      is UUID -> value
      is String -> runCatching { UUID.fromString(value) }.getOrNull()
      else -> null
    }

  private fun str(value: Any?): String? = value?.toString()?.takeIf { it.isNotBlank() }

  private fun instant(value: Any?): Instant? =
    when (value) {
      is Instant -> value
      is OffsetDateTime -> value.toInstant()
      is ZonedDateTime -> value.toInstant()
      is Timestamp -> value.toInstant()
      is Date -> value.toInstant()
      else -> null
    }

  private fun decimal(value: Any?): BigDecimal? =
    when (value) {
      is BigDecimal -> value
      is Number -> BigDecimal.valueOf(value.toDouble())
      else -> null
    }

  private fun count(
    sql: String,
    params: Map<String, Any?>,
  ): Long {
    val query = entityManager.createNativeQuery(sql)
    params.forEach { (name, value) -> query.setParameter(name, value) }
    return (query.singleResult as? Number)?.toLong() ?: 0L
  }

  // -- doctor OPD -------------------------------------------------------------------------

  fun doctorOpd(
    hospitalId: UUID,
    doctorId: UUID?,
  ): List<WorklistItemView> {
    val doctorClause = if (doctorId != null) " AND e.doctor_id = :doctorId" else ""
    val sql =
      """
      SELECT e.id, e.patient_id, p.mrn,
             coalesce(nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''), p.mrn, 'Unknown patient'),
             e.encounter_type, e.status, e.reason, e.chief_complaint, e.started_at,
             v.visit_number, v.status
      FROM clinical.encounter e
      LEFT JOIN patient.patient_record p ON p.id = e.patient_id
      LEFT JOIN reception.visit_registration v ON v.id = e.visit_id
      WHERE e.hospital_id = :hid
        AND e.status = 'in-progress'
        AND lower(coalesce(e.encounter_type, 'outpatient')) NOT IN ('inpatient', 'ipd')
        $doctorClause
      ORDER BY e.started_at ASC NULLS LAST
      LIMIT 200
      """.trimIndent()
    val params = mutableMapOf<String, Any?>("hid" to hospitalId)
    if (doctorId != null) params["doctorId"] = doctorId
    return rows(sql, params).map { r ->
      val patientId = uuid(r[1])
      WorklistItemView(
        id = str(r[0]) ?: "",
        kind = "doctor-opd",
        title = str(r[3]) ?: "Unknown patient",
        subtitle = listOfNotNull(str(r[9])?.let { "Visit: $it" }, str(r[4]), str(r[6])).joinToString(" | "),
        detail =
          listOfNotNull(str(r[7])?.let { "Complaint: $it" }, str(r[8])?.let { "Started: $it" })
            .joinToString(" | ")
            .takeIf { it.isNotBlank() },
        patientId = patientId,
        patientName = str(r[3]),
        mrn = str(r[2]),
        status = str(r[5]),
        reference = str(r[9]) ?: str(r[2]),
        location = str(r[4]),
        dueAt = instant(r[8]),
        createdAt = instant(r[8]),
        deepLink = "/consult",
      )
    }
  }

  fun doctorIdFor(
    principal: SquamedPrincipal,
    evaluator: SquamedPermissionEvaluator,
  ): UUID? {
    val isAdmin = evaluator.hasRole(principal, "SYSTEM_ADMIN") || evaluator.hasRole(principal, "HOSPITAL_ADMIN")
    if (isAdmin) return null
    return if (DOCTOR_ROLES.any { evaluator.hasRole(principal, it) }) principal.userId else null
  }

  // -- front desk -------------------------------------------------------------------------

  fun frontDesk(hospitalId: UUID): List<WorklistItemView> {
    val (from, to) = dayWindow()
    val today = LocalDate.now(ZoneId.systemDefault())
    val sql =
      """
      SELECT v.id, v.patient_id, p.mrn,
             coalesce(nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''), p.mrn, 'Unknown patient'),
             v.visit_number, v.visit_type, v.status, v.priority, v.reason, v.registration_started_at,
             q.token_number, q.status, q.service_point_name
      FROM reception.visit_registration v
      LEFT JOIN patient.patient_record p ON p.id = v.patient_id
      LEFT JOIN LATERAL (
        SELECT qe.token_number, qe.status, qe.service_point_name
        FROM queue.queue_entry qe
        WHERE qe.visit_id = v.id AND qe.queue_date = :today
        ORDER BY qe.created_at DESC
        LIMIT 1
      ) q ON TRUE
      WHERE v.hospital_id = :hid AND v.registration_started_at >= :from AND v.registration_started_at < :to
      ORDER BY CASE v.status WHEN 'registered' THEN 0 WHEN 'checked-in' THEN 1 ELSE 2 END,
               v.registration_started_at ASC
      LIMIT 200
      """.trimIndent()
    return rows(sql, mapOf("hid" to hospitalId, "from" to from, "to" to to, "today" to today)).map { r ->
      val visitType = str(r[5])
      val reason = str(r[8])
      WorklistItemView(
        id = str(r[0]) ?: "",
        kind = "front-desk",
        title = str(r[3]) ?: "Unknown patient",
        subtitle = listOfNotNull(str(r[4]), visitType, reason).joinToString(" | "),
        detail = listOfNotNull(str(r[12])?.let { "Counter: $it" }, str(r[10])?.let { "Token: $it" }).joinToString(" | "),
        patientId = uuid(r[1]),
        patientName = str(r[3]),
        mrn = str(r[2]),
        status = str(r[6]),
        priority = str(r[7]),
        reference = str(r[4]),
        token = str(r[10]),
        location = str(r[12]),
        dueAt = instant(r[9]),
        createdAt = instant(r[9]),
        deepLink = "/reception",
      )
    }
  }

  // -- billing counter --------------------------------------------------------------------

  fun billing(hospitalId: UUID): List<WorklistItemView> {
    val sql =
      """
      SELECT i.id, i.patient_id, p.mrn,
             coalesce(nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''), p.mrn, 'Unknown patient'),
             i.invoice_number, i.invoice_type, i.status, i.payer_class,
             i.total_qar, i.amount_due_qar, i.issued_at
      FROM billing.invoice i
      LEFT JOIN patient.patient_record p ON p.id = i.patient_id
      WHERE i.hospital_id = :hid AND i.status IN ('unpaid', 'issued', 'partially_paid', 'partial')
      ORDER BY i.issued_at ASC
      LIMIT 200
      """.trimIndent()
    return rows(sql, mapOf("hid" to hospitalId)).map { r ->
      val due = decimal(r[9])
      WorklistItemView(
        id = str(r[0]) ?: "",
        kind = "billing",
        title = str(r[3]) ?: "Unknown patient",
        subtitle = listOfNotNull(str(r[4]), str(r[5]), str(r[7])).joinToString(" | "),
        patientId = uuid(r[1]),
        patientName = str(r[3]),
        mrn = str(r[2]),
        status = str(r[6]),
        priority = if (due != null && due > BigDecimal.ZERO) "due" else null,
        reference = str(r[4]),
        amountInr = decimal(r[8]),
        amountDueInr = due,
        dueAt = instant(r[10]),
        createdAt = instant(r[10]),
        deepLink = "/billing",
      )
    }
  }

  // -- ward nurse handover ----------------------------------------------------------------

  fun wardNurse(hospitalId: UUID): List<WorklistItemView> {
    val sql =
      """
      SELECT a.id, a.patient_id, p.mrn,
             coalesce(nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''), p.mrn, 'Unknown patient'),
             a.status, a.admission_type, a.admission_diagnosis, a.admitted_at, a.expected_discharge_at,
             a.isolation_type, b.label, w.name,
             (SELECT count(*) FROM nursing.medication_administration_record m
              WHERE m.admission_id = a.id AND m.status = 'scheduled')
      FROM ipd.admission a
      LEFT JOIN patient.patient_record p ON p.id = a.patient_id
      LEFT JOIN hospital_config.bed b ON b.id = a.bed_id
      LEFT JOIN hospital_config.ward w ON w.id = a.ward_id
      WHERE a.hospital_id = :hid AND a.status = 'admitted'
      ORDER BY coalesce(w.name, ''), coalesce(b.label, ''), a.admitted_at ASC
      LIMIT 200
      """.trimIndent()
    return rows(sql, mapOf("hid" to hospitalId)).map { r ->
      val isolation = str(r[9])
      val pendingMeds = (r[12] as? Number)?.toLong() ?: 0L
      WorklistItemView(
        id = str(r[0]) ?: "",
        kind = "ward-nurse",
        title = str(r[3]) ?: "Unknown patient",
        subtitle = str(r[6]) ?: str(r[5]),
        detail =
          listOfNotNull(
            str(r[11])?.let { "Ward: $it" },
            str(r[10])?.let { "Bed: $it" },
            "Pending meds: $pendingMeds",
            isolation?.takeIf { it != "NONE" }?.let { "Isolation: $it" },
          ).joinToString(" | "),
        patientId = uuid(r[1]),
        patientName = str(r[3]),
        mrn = str(r[2]),
        status = str(r[4]),
        priority = isolation?.takeIf { it != "NONE" },
        reference = str(r[2]),
        location = listOfNotNull(str(r[11]), str(r[10])).joinToString(" / ").ifBlank { null },
        dueAt = instant(r[8]),
        createdAt = instant(r[7]),
        deepLink = "/nursing",
      )
    }
  }

  // -- OT list ----------------------------------------------------------------------------

  fun otList(hospitalId: UUID): List<WorklistItemView> {
    val (from, to) = dayWindow()
    val sql =
      """
      SELECT s.id, s.patient_id, p.mrn,
             coalesce(nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''), p.mrn, 'Unknown patient'),
             s.procedure_name, s.status, s.scheduled_start_at, s.scheduled_end_at, s.specialty,
             s.booking_number, s.consent_id, r.name, r.code
      FROM surgery.surgery_schedule s
      LEFT JOIN patient.patient_record p ON p.id = s.patient_id
      LEFT JOIN LATERAL (
        SELECT oa.ot_room_id
        FROM surgery.ot_allocation oa
        WHERE oa.surgery_schedule_id = s.id AND oa.status <> 'cancelled'
        ORDER BY oa.start_time DESC
        LIMIT 1
      ) alloc ON TRUE
      LEFT JOIN surgery.ot_room r ON r.id = alloc.ot_room_id
      WHERE s.hospital_id = :hid AND s.scheduled_start_at >= :from AND s.scheduled_start_at < :to
      ORDER BY s.scheduled_start_at ASC
      LIMIT 200
      """.trimIndent()
    return rows(sql, mapOf("hid" to hospitalId, "from" to from, "to" to to)).map { r ->
      val room = listOfNotNull(str(r[11]), str(r[12])).joinToString(" ")
      WorklistItemView(
        id = str(r[0]) ?: "",
        kind = "ot",
        title = str(r[4]) ?: "Procedure",
        subtitle = listOfNotNull(str(r[3]), str(r[8])).joinToString(" | "),
        detail =
          listOfNotNull(
            str(r[9])?.let { "Booking: $it" },
            if (r[10] == null) "Consent pending" else "Consent attached",
          ).joinToString(" | "),
        patientId = uuid(r[1]),
        patientName = str(r[3]),
        mrn = str(r[2]),
        status = str(r[5]),
        priority = if (r[10] == null) "consent-pending" else null,
        reference = str(r[9]),
        location = room.ifBlank { null },
        dueAt = instant(r[6]),
        createdAt = instant(r[6]),
        deepLink = "/surgery",
      )
    }
  }

  // -- pharmacy queue ---------------------------------------------------------------------

  fun pharmacyQueue(hospitalId: UUID): List<WorklistItemView> {
    val sql =
      """
      SELECT x.id, x.patient_id, x.mrn, x.patient_name, x.title, x.detail, x.status, x.reference,
             x.created_at, x.amount, x.source
      FROM (
        SELECT d.id, d.patient_id, p.mrn,
               coalesce(nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''), p.mrn, 'Unknown patient') AS patient_name,
               d.drug_name AS title,
               concat_ws(' | ', NULLIF(d.batch_number, ''), NULLIF(d.notes, '')) AS detail,
               d.status, d.prescription_id::text AS reference, d.created_at, d.total_price AS amount, 'OP' AS source
        FROM pharmacy.dispensation d
        LEFT JOIN patient.patient_record p ON p.id = d.patient_id
        WHERE d.hospital_id = :hid AND d.status IN ('pending', 'prepared')
        UNION ALL
        SELECT m.id, m.patient_id, p.mrn,
               coalesce(nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''), p.mrn, 'Unknown patient'),
               m.drug_name,
               concat_ws(' | ', NULLIF(m.dose, ''), NULLIF(m.route, ''), NULLIF(m.frequency, '')),
               m.status, m.admission_id::text, m.created_at, NULL::numeric, 'IPD'
        FROM pharmacy.ipd_medication_order m
        LEFT JOIN patient.patient_record p ON p.id = m.patient_id
        WHERE m.hospital_id = :hid AND m.status IN ('PRESCRIBED', 'VERIFIED')
      ) x
      ORDER BY x.created_at ASC
      LIMIT 200
      """.trimIndent()
    return rows(sql, mapOf("hid" to hospitalId)).map { r ->
      val source = str(r[10]) ?: "OP"
      WorklistItemView(
        id = str(r[0]) ?: "",
        kind = "pharmacy",
        title = str(r[4]) ?: "Medication",
        subtitle = listOfNotNull(str(r[3]), source).joinToString(" | "),
        detail = str(r[5]),
        patientId = uuid(r[1]),
        patientName = str(r[3]),
        mrn = str(r[2]),
        status = str(r[6]),
        reference = str(r[7]),
        amountInr = decimal(r[9]),
        createdAt = instant(r[8]),
        dueAt = instant(r[8]),
        deepLink = "/pharmacy",
      )
    }
  }

  // -- TPA / insurance desk ---------------------------------------------------------------

  fun insuranceDesk(hospitalId: UUID): List<WorklistItemView> {
    val sql =
      """
      SELECT x.id, x.patient_id, p.mrn,
             coalesce(nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''), p.mrn, 'Unknown patient'),
             x.title, x.subtitle, x.status, x.amount, x.created_at, x.reference, x.source
      FROM (
        SELECT pa.id, pa.patient_id, pa.status, pa.requested_amount AS amount, pa.requested_at AS created_at,
               'PREAUTH' AS source, po.policy_number AS reference,
               concat('Pre-auth ', po.policy_number) AS title,
               concat_ws(' | ', NULLIF(pa.reason, ''), pay.name) AS subtitle
        FROM insurance.preauth pa
        JOIN insurance.policy po ON po.id = pa.policy_id
        LEFT JOIN insurance.payer pay ON pay.id = po.payer_id
        WHERE pa.hospital_id = :hid AND pa.status IN ('REQUESTED', 'QUERIED')
        UNION ALL
        SELECT c.id, c.patient_id, c.status, c.total_amount, c.created_at,
               'CLAIM', c.claim_number,
               concat('Claim ', c.claim_number),
               concat_ws(' | ', pay.name, concat('Denial risk ', c.denial_risk::text))
        FROM insurance.claim c
        LEFT JOIN insurance.payer pay ON pay.id = c.payer_id
        WHERE c.hospital_id = :hid AND c.status IN ('ASSEMBLED', 'SUBMITTED', 'DENIED', 'QUERIED')
      ) x
      LEFT JOIN patient.patient_record p ON p.id = x.patient_id
      ORDER BY x.created_at ASC
      LIMIT 200
      """.trimIndent()
    return rows(sql, mapOf("hid" to hospitalId)).map { r ->
      val source = str(r[10]) ?: "PREAUTH"
      WorklistItemView(
        id = str(r[0]) ?: "",
        kind = "insurance",
        title = str(r[4]) ?: "Insurance item",
        subtitle = listOfNotNull(str(r[3]), str(r[5])).joinToString(" | "),
        detail = if (source == "CLAIM") "Claim" else "Pre-authorisation",
        patientId = uuid(r[1]),
        patientName = str(r[3]),
        mrn = str(r[2]),
        status = str(r[6]),
        priority = if (source == "PREAUTH") "preauth" else null,
        reference = str(r[9]),
        amountInr = decimal(r[7]),
        dueAt = instant(r[8]),
        createdAt = instant(r[8]),
        deepLink = "/insurance",
      )
    }
  }

  // -- MRD pending coding -----------------------------------------------------------------

  fun mrdPending(hospitalId: UUID): List<WorklistItemView> {
    val sql =
      """
      SELECT e.id, e.patient_id, p.mrn,
             coalesce(nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''), p.mrn, 'Unknown patient'),
             e.encounter_type, e.status, e.reason, e.started_at, e.ended_at,
             (SELECT count(*) FROM clinical.diagnosis d WHERE d.encounter_id = e.id)
      FROM clinical.encounter e
      LEFT JOIN patient.patient_record p ON p.id = e.patient_id
      LEFT JOIN him.coding_assignment ca ON ca.encounter_id = e.id
      WHERE e.hospital_id = :hid AND e.status = 'completed' AND ca.id IS NULL
      ORDER BY coalesce(e.ended_at, e.started_at) DESC NULLS LAST
      LIMIT 200
      """.trimIndent()
    return rows(sql, mapOf("hid" to hospitalId)).map { r ->
      val diagnosisCount = (r[9] as? Number)?.toLong() ?: 0L
      WorklistItemView(
        id = str(r[0]) ?: "",
        kind = "mrd",
        title = str(r[3]) ?: "Unknown patient",
        subtitle = listOfNotNull(str(r[4]), str(r[6])).joinToString(" | "),
        detail = "Diagnoses documented: $diagnosisCount",
        patientId = uuid(r[1]),
        patientName = str(r[3]),
        mrn = str(r[2]),
        status = "coding-pending",
        reference = str(r[0]),
        dueAt = instant(r[8]),
        createdAt = instant(r[7]),
        deepLink = "/coding",
      )
    }
  }

  // -- laboratory worklist ----------------------------------------------------------------

  fun laboratory(hospitalId: UUID): List<WorklistItemView> {
    val sql =
      """
      SELECT o.id, o.patient_id, p.mrn,
             coalesce(nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''), p.mrn, 'Unknown patient'),
             o.order_number, o.priority, o.status, o.result_status, o.barcode_id, o.accession_id,
             o.ordered_at, o.specimen_taken_at, o.clinical_note
      FROM laboratory.lab_order o
      LEFT JOIN patient.patient_record p ON p.id = o.patient_id
      WHERE o.hospital_id = :hid AND o.status <> 'rejected' AND o.result_status <> 'released'
      ORDER BY CASE lower(o.priority) WHEN 'stat' THEN 0 WHEN 'emergency' THEN 0 WHEN 'urgent' THEN 1 ELSE 2 END,
               o.ordered_at ASC
      LIMIT 200
      """.trimIndent()
    return rows(sql, mapOf("hid" to hospitalId)).map { r ->
      WorklistItemView(
        id = str(r[0]) ?: "",
        kind = "laboratory",
        title = str(r[3]) ?: "Unknown patient",
        subtitle = listOfNotNull(str(r[4]), str(r[12])).joinToString(" | "),
        detail =
          listOfNotNull(
            str(r[6])?.let { "Order: $it" },
            str(r[7])?.let { "Result: $it" },
            str(r[9])?.let { "Accession: $it" } ?: str(r[8])?.let { "Barcode: $it" },
          ).joinToString(" | "),
        patientId = uuid(r[1]),
        patientName = str(r[3]),
        mrn = str(r[2]),
        status = str(r[6]),
        priority = str(r[5]),
        reference = str(r[4]),
        location = str(r[9]) ?: str(r[8]),
        dueAt = instant(r[10]),
        createdAt = instant(r[10]),
        deepLink = "/laboratory",
      )
    }
  }

  // -- radiology worklist -----------------------------------------------------------------

  fun radiology(hospitalId: UUID): List<WorklistItemView> {
    val sql =
      """
      SELECT o.id, o.patient_id, p.mrn,
             coalesce(nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''), p.mrn, 'Unknown patient'),
             o.accession, o.modality, o.body_part, o.priority, o.status, o.clinical_note,
             o.ordered_at, o.scheduled_at,
             (SELECT count(*) FROM radiology.report r WHERE r.order_id = o.id AND r.status = 'draft'),
             (SELECT count(*) FROM radiology.report r WHERE r.order_id = o.id AND r.status = 'signed')
      FROM radiology.rad_order o
      LEFT JOIN patient.patient_record p ON p.id = o.patient_id
      WHERE o.hospital_id = :hid AND o.status NOT IN ('reported', 'signed', 'cancelled')
      ORDER BY CASE lower(o.priority) WHEN 'stat' THEN 0 WHEN 'emergency' THEN 0 WHEN 'urgent' THEN 1 ELSE 2 END,
               o.ordered_at ASC
      LIMIT 200
      """.trimIndent()
    return rows(sql, mapOf("hid" to hospitalId)).map { r ->
      val drafts = (r[12] as? Number)?.toLong() ?: 0L
      val signed = (r[13] as? Number)?.toLong() ?: 0L
      WorklistItemView(
        id = str(r[0]) ?: "",
        kind = "radiology",
        title = str(r[3]) ?: "Unknown patient",
        subtitle = listOfNotNull(str(r[4]), str(r[5]), str(r[6])).joinToString(" | "),
        detail =
          listOfNotNull(
            str(r[9]),
            "Draft reports: $drafts",
            "Signed reports: $signed",
          ).joinToString(" | "),
        patientId = uuid(r[1]),
        patientName = str(r[3]),
        mrn = str(r[2]),
        status = str(r[8]),
        priority = str(r[7]),
        reference = str(r[4]),
        location = str(r[5]),
        dueAt = instant(r[11]) ?: instant(r[10]),
        createdAt = instant(r[10]),
        deepLink = "/radiology",
      )
    }
  }

  // -- summary ----------------------------------------------------------------------------

  fun summary(
    hospitalId: UUID,
    principal: SquamedPrincipal,
    evaluator: SquamedPermissionEvaluator,
  ): WorklistSummaryView {
    val (from, to) = dayWindow()
    val base = mapOf("hid" to hospitalId)
    val windowed = mapOf("hid" to hospitalId, "from" to from, "to" to to)
    val doctorId = doctorIdFor(principal, evaluator)
    val doctorClause = if (doctorId != null) " AND e.doctor_id = :doctorId" else ""
    val doctorParams = if (doctorId != null) base + ("doctorId" to doctorId) else base
    val candidates =
      listOf(
        SummaryCandidate("doctor-opd", "Doctor OPD", "encounter:read:encounter", "/worklists?tab=doctor-opd") {
          count(
            "SELECT count(*) FROM clinical.encounter e WHERE e.hospital_id = :hid AND e.status = 'in-progress' AND lower(coalesce(e.encounter_type, 'outpatient')) NOT IN ('inpatient', 'ipd')$doctorClause",
            doctorParams,
          )
        },
        SummaryCandidate("front-desk", "Front desk today", "reception:read:visit", "/worklists?tab=front-desk") {
          count(
            "SELECT count(*) FROM reception.visit_registration v WHERE v.hospital_id = :hid AND v.registration_started_at >= :from AND v.registration_started_at < :to",
            windowed,
          )
        },
        SummaryCandidate("billing", "Billing counter", "billing:read:invoice", "/worklists?tab=billing") {
          count(
            "SELECT count(*) FROM billing.invoice i WHERE i.hospital_id = :hid AND i.status IN ('unpaid', 'issued', 'partially_paid', 'partial')",
            base,
          )
        },
        SummaryCandidate("ward-nurse", "Ward nurse handover", "nursing:read:nursing", "/worklists?tab=ward-nurse") {
          count("SELECT count(*) FROM ipd.admission a WHERE a.hospital_id = :hid AND a.status = 'admitted'", base)
        },
        SummaryCandidate("ot", "OT list", "surgery:read:surgery", "/worklists?tab=ot") {
          count(
            "SELECT count(*) FROM surgery.surgery_schedule s WHERE s.hospital_id = :hid AND s.scheduled_start_at >= :from AND s.scheduled_start_at < :to",
            windowed,
          )
        },
        SummaryCandidate("pharmacy", "Pharmacy queue", "pharmacy:read:stock", "/worklists?tab=pharmacy") {
          count(
            "SELECT (SELECT count(*) FROM pharmacy.dispensation d WHERE d.hospital_id = :hid AND d.status IN ('pending', 'prepared')) + (SELECT count(*) FROM pharmacy.ipd_medication_order m WHERE m.hospital_id = :hid AND m.status IN ('PRESCRIBED', 'VERIFIED'))",
            base,
          )
        },
        SummaryCandidate("insurance", "TPA / insurance desk", "insurance:read:claim", "/worklists?tab=insurance") {
          count(
            "SELECT (SELECT count(*) FROM insurance.preauth pa WHERE pa.hospital_id = :hid AND pa.status IN ('REQUESTED', 'QUERIED')) + (SELECT count(*) FROM insurance.claim c WHERE c.hospital_id = :hid AND c.status IN ('ASSEMBLED', 'SUBMITTED', 'DENIED', 'QUERIED'))",
            base,
          )
        },
        SummaryCandidate("mrd", "MRD pending coding", "him:read:coding", "/worklists?tab=mrd") {
          count(
            "SELECT count(*) FROM clinical.encounter e LEFT JOIN him.coding_assignment ca ON ca.encounter_id = e.id WHERE e.hospital_id = :hid AND e.status = 'completed' AND ca.id IS NULL",
            base,
          )
        },
        SummaryCandidate("laboratory", "Laboratory worklist", "laboratory:read:lab", "/worklists?tab=laboratory") {
          count(
            "SELECT count(*) FROM laboratory.lab_order o WHERE o.hospital_id = :hid AND o.status <> 'rejected' AND o.result_status <> 'released'",
            base,
          )
        },
        SummaryCandidate("radiology", "Radiology worklist", "radiology:read:worklist", "/worklists?tab=radiology") {
          count(
            "SELECT count(*) FROM radiology.rad_order o WHERE o.hospital_id = :hid AND o.status NOT IN ('reported', 'signed', 'cancelled')",
            base,
          )
        },
      )
    val items =
      candidates
        .filter { evaluator.check(principal, it.permission) }
        .sortedBy { if (doctorId != null && it.kind == "doctor-opd") 0 else 1 }
        .map { WorklistSummaryItem(it.kind, it.label, it.count(), it.href, it.permission) }
    return WorklistSummaryView(generatedAt = Instant.now(), worklists = items)
  }

  companion object {
    private val DOCTOR_ROLES =
      setOf(
        "DOCTOR",
        "SURGEON",
        "ANAESTHESIOLOGIST",
        "RMO",
        "RESIDENT_DOCTOR",
        "VISITING_CONSULTANT",
        "EMERGENCY_PHYSICIAN",
        "ICU_PHYSICIAN",
        "PAEDIATRICIAN",
        "OBSTETRICIAN",
        "NEONATOLOGIST",
        "ONCOLOGIST",
        "NEPHROLOGIST",
      )
  }

  private class SummaryCandidate(
    val kind: String,
    val label: String,
    val permission: String,
    val href: String,
    val count: () -> Long,
  )

  // -- picker sources ---------------------------------------------------------------------

  fun pickerDoctors(
    hospitalId: UUID,
    query: String?,
  ): List<PickerOptionView> {
    val q = query?.trim()?.lowercase().orEmpty()
    val sql =
      """
      SELECT u.id,
             coalesce(nullif(trim(concat_ws(' ', up.first_name, up.last_name)), ''), u.email),
             u.email
      FROM identity."user" u
      LEFT JOIN identity.user_profile up ON up.user_id = u.id
      WHERE u.status = 'ACTIVE'
        AND EXISTS (
          SELECT 1
          FROM identity.user_role ur
          JOIN identity.role r ON r.id = ur.role_id
          WHERE ur.user_id = u.id
            AND (ur.hospital_id = :hid OR ur.hospital_id IS NULL)
            AND r.name IN ('DOCTOR', 'SURGEON', 'ANAESTHESIOLOGIST', 'RADIOLOGIST', 'PATHOLOGIST', 'CMO')
        )
        AND (
          :q = ''
          OR lower(coalesce(up.first_name, '') || ' ' || coalesce(up.last_name, '')) LIKE :pattern
          OR lower(u.email) LIKE :pattern
        )
      ORDER BY 2
      LIMIT 50
      """.trimIndent()
    return rows(sql, mapOf("hid" to hospitalId, "q" to q, "pattern" to "%$q%")).mapNotNull { r ->
      val id = uuid(r[0]) ?: return@mapNotNull null
      PickerOptionView(id = id, label = str(r[1]) ?: "Doctor", subtitle = str(r[2]))
    }
  }

  fun pickerDepartments(
    hospitalId: UUID,
    query: String?,
  ): List<PickerOptionView> {
    val q = query?.trim()?.lowercase().orEmpty()
    val sql =
      """
      SELECT d.id, d.name, concat_ws(' | ', d.code, d.type)
      FROM hospital_config.department d
      WHERE d.hospital_id = :hid AND d.status = 'active'
        AND (:q = '' OR lower(d.name) LIKE :pattern OR lower(d.code) LIKE :pattern)
      ORDER BY d.name
      LIMIT 50
      """.trimIndent()
    return rows(sql, mapOf("hid" to hospitalId, "q" to q, "pattern" to "%$q%")).mapNotNull { r ->
      val id = uuid(r[0]) ?: return@mapNotNull null
      PickerOptionView(id = id, label = str(r[1]) ?: "Department", subtitle = str(r[2]))
    }
  }

  fun pickerEncounters(
    hospitalId: UUID,
    patientId: UUID?,
    query: String?,
  ): List<PickerOptionView> {
    val q = query?.trim()?.lowercase().orEmpty()
    val sql =
      StringBuilder(
        """
        SELECT e.id,
               coalesce(nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''), p.mrn, 'Unknown patient')
                 || ' | ' || e.encounter_type || ' | ' || e.status,
               coalesce(p.mrn, '') || ' | ' || coalesce(to_char(e.started_at AT TIME ZONE 'UTC', 'DD Mon YYYY HH24:MI'), '')
        FROM clinical.encounter e
        LEFT JOIN patient.patient_record p ON p.id = e.patient_id
        WHERE e.hospital_id = :hid
        """.trimIndent(),
      )
    if (patientId != null) sql.append(" AND e.patient_id = :patientId")
    sql.append(
      " AND (:q = '' OR lower(coalesce(p.mrn, '') || ' ' || coalesce(p.first_name, '') || ' ' || coalesce(p.last_name, '') || ' ' || e.encounter_type) LIKE :pattern)",
    )
    sql.append(" ORDER BY e.started_at DESC NULLS LAST LIMIT 50")
    val params = mutableMapOf<String, Any?>("hid" to hospitalId, "q" to q, "pattern" to "%$q%")
    if (patientId != null) params["patientId"] = patientId
    return rows(sql.toString(), params).mapNotNull { r ->
      val id = uuid(r[0]) ?: return@mapNotNull null
      PickerOptionView(id = id, label = str(r[1]) ?: "Encounter", subtitle = str(r[2]))
    }
  }
}
