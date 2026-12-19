package com.squamed.core.onboarding.service

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.onboarding.api.ImportJobDetailView
import com.squamed.core.onboarding.api.ImportJobRequest
import com.squamed.core.onboarding.api.ImportJobView
import com.squamed.core.onboarding.api.ImportRowView
import com.squamed.core.onboarding.api.ImportTemplateView
import com.squamed.core.onboarding.api.ReconciliationReport
import com.squamed.core.onboarding.domain.OnboardingImportJob
import com.squamed.core.onboarding.domain.OnboardingImportRow
import com.squamed.core.onboarding.repository.OnboardingImportJobRepository
import com.squamed.core.onboarding.repository.OnboardingImportRowRepository
import com.squamed.core.patient.api.PatientCreateDto
import com.squamed.core.patient.service.PatientService
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

private val importEntities = setOf("PATIENT", "MASTER", "TARIFF", "STOCK", "VENDOR")
private val masterTypes = setOf("DRUG", "LAB_TEST", "CHARGE_ITEM", "DIAGNOSIS_CODE", "PROCEDURE_CODE", "IMAGING_PROCEDURE")

private fun rowText(
  row: Map<String, Any?>,
  key: String,
): String? = row[key]?.toString()?.trim()?.takeIf { it.isNotEmpty() }

private fun requireText(
  row: Map<String, Any?>,
  key: String,
): String = rowText(row, key) ?: throw IllegalArgumentException("$key required")

private fun rowDecimal(
  row: Map<String, Any?>,
  key: String,
): BigDecimal? {
  val raw = rowText(row, key) ?: return null
  return runCatching { BigDecimal(raw) }.getOrElse { throw IllegalArgumentException("$key must be a number") }
}

private fun requireDecimal(
  row: Map<String, Any?>,
  key: String,
): BigDecimal = rowDecimal(row, key) ?: throw IllegalArgumentException("$key required")

private fun rowInt(
  row: Map<String, Any?>,
  key: String,
): Int? {
  val raw = rowText(row, key) ?: return null
  return raw.toIntOrNull() ?: throw IllegalArgumentException("$key must be an integer")
}

private fun rowBool(
  row: Map<String, Any?>,
  key: String,
  default: Boolean,
): Boolean {
  val value = row[key] ?: return default
  if (value is Boolean) return value
  val text = value.toString().trim().lowercase()
  if (text.isEmpty()) return default
  return when (text) {
    "true", "1", "yes", "y" -> true
    "false", "0", "no", "n" -> false
    else -> throw IllegalArgumentException("$key must be true or false")
  }
}

private fun rowDate(
  row: Map<String, Any?>,
  key: String,
): LocalDate? {
  val raw = rowText(row, key) ?: return null
  return runCatching { LocalDate.parse(raw) }.getOrElse { throw IllegalArgumentException("$key must be ISO yyyy-MM-dd") }
}

data class RowImportResult(
  val targetId: UUID?,
  val duplicate: Boolean = false,
)

/** Each imported row commits or rolls back on its own, so one bad row cannot poison the batch. */
@Component
class OnboardingRowImporter(
  private val jdbc: JdbcTemplate,
  private val patientService: PatientService,
) {
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  fun importRow(
    entityType: String,
    row: Map<String, Any?>,
    hospitalId: UUID,
    actorId: UUID?,
  ): RowImportResult =
    when (entityType) {
      "PATIENT" -> importPatient(row, hospitalId)
      "MASTER" -> RowImportResult(importMaster(row, actorId))
      "TARIFF" -> RowImportResult(importTariff(row, hospitalId, actorId))
      "STOCK" -> RowImportResult(importStock(row, hospitalId, actorId))
      "VENDOR" -> RowImportResult(importVendor(row, hospitalId, actorId))
      else -> throw IllegalArgumentException("IMPORT_ENTITY_INVALID")
    }

  private fun importPatient(
    row: Map<String, Any?>,
    hospitalId: UUID,
  ): RowImportResult {
    val externalId = rowText(row, "externalId")
    if (externalId != null) {
      val existing =
        jdbc
          .queryForList(
            "SELECT id FROM patient.patient_record WHERE hospital_id = ? AND external_id = ? LIMIT 1",
            UUID::class.java,
            hospitalId,
            externalId,
          ).firstOrNull()
      if (existing != null) return RowImportResult(existing, duplicate = true)
    }
    val created =
      patientService.create(
        PatientCreateDto(
          hospitalId = hospitalId,
          externalId = externalId,
          firstName = requireText(row, "firstName"),
          middleName = rowText(row, "middleName"),
          lastName = requireText(row, "lastName"),
          gender = requireText(row, "gender").lowercase(),
          dateOfBirth = rowDate(row, "dateOfBirth"),
          phone = rowText(row, "phone"),
          email = rowText(row, "email"),
          nationality = rowText(row, "nationality"),
        ),
      )
    return RowImportResult(created.id)
  }

  private fun importMaster(
    row: Map<String, Any?>,
    actorId: UUID?,
  ): UUID {
    val masterType = requireText(row, "masterType").uppercase()
    val code = requireText(row, "code")
    val name = requireText(row, "name")
    val active = rowBool(row, "isActive", true)
    return when (masterType) {
      "DRUG" -> {
        upsert(
          """
          INSERT INTO master_data.drug
            (code, name, generic_name, brand_name, category, form, strength, unit, route, schedule,
             is_controlled, is_antibiotic, requires_prescription, is_active, created_by, updated_by)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT (code) DO UPDATE SET
            name = EXCLUDED.name, generic_name = EXCLUDED.generic_name, brand_name = EXCLUDED.brand_name,
            category = EXCLUDED.category, form = EXCLUDED.form, strength = EXCLUDED.strength,
            unit = EXCLUDED.unit, route = EXCLUDED.route, schedule = EXCLUDED.schedule,
            is_controlled = EXCLUDED.is_controlled, is_antibiotic = EXCLUDED.is_antibiotic,
            requires_prescription = EXCLUDED.requires_prescription, is_active = EXCLUDED.is_active,
            updated_at = NOW(), updated_by = EXCLUDED.updated_by
          RETURNING id
          """.trimIndent(),
          code,
          name,
          rowText(row, "genericName"),
          rowText(row, "brandName"),
          rowText(row, "category"),
          rowText(row, "form"),
          rowText(row, "strength"),
          rowText(row, "unit"),
          rowText(row, "route"),
          rowText(row, "schedule"),
          rowBool(row, "isControlled", false),
          rowBool(row, "isAntibiotic", false),
          rowBool(row, "requiresPrescription", true),
          active,
          actorId,
          actorId,
        )
      }

      "LAB_TEST" -> {
        upsert(
          """
          INSERT INTO master_data.lab_test
            (code, name, category, specimen_type, unit, reference_range, is_urgent, is_active, created_by, updated_by)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT (code) DO UPDATE SET
            name = EXCLUDED.name, category = EXCLUDED.category, specimen_type = EXCLUDED.specimen_type,
            unit = EXCLUDED.unit, reference_range = EXCLUDED.reference_range,
            is_urgent = EXCLUDED.is_urgent, is_active = EXCLUDED.is_active,
            updated_at = NOW(), updated_by = EXCLUDED.updated_by
          RETURNING id
          """.trimIndent(),
          code,
          name,
          rowText(row, "category"),
          rowText(row, "specimenType"),
          rowText(row, "unit"),
          rowText(row, "referenceRange"),
          rowBool(row, "isUrgent", false),
          active,
          actorId,
          actorId,
        )
      }

      "IMAGING_PROCEDURE" -> {
        upsert(
          """
          INSERT INTO master_data.imaging_procedure
            (code, name, modality, body_part, preparation, price_qar, is_active, created_by, updated_by)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT (code) DO UPDATE SET
            name = EXCLUDED.name, modality = EXCLUDED.modality, body_part = EXCLUDED.body_part,
            preparation = EXCLUDED.preparation, price_qar = EXCLUDED.price_qar,
            is_active = EXCLUDED.is_active, updated_at = NOW(), updated_by = EXCLUDED.updated_by
          RETURNING id
          """.trimIndent(),
          code,
          name,
          rowText(row, "modality"),
          rowText(row, "bodyPart"),
          rowText(row, "preparation"),
          rowDecimal(row, "priceQar") ?: BigDecimal.ZERO,
          active,
          actorId,
          actorId,
        )
      }

      "PROCEDURE_CODE" -> {
        upsert(
          """
          INSERT INTO master_data.procedure_code (code, name, system, category, is_active, created_by, updated_by)
          VALUES (?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT (code) DO UPDATE SET
            name = EXCLUDED.name, system = EXCLUDED.system, category = EXCLUDED.category,
            is_active = EXCLUDED.is_active, updated_at = NOW(), updated_by = EXCLUDED.updated_by
          RETURNING id
          """.trimIndent(),
          code,
          name,
          rowText(row, "system") ?: "LOCAL",
          rowText(row, "category"),
          active,
          actorId,
          actorId,
        )
      }

      "DIAGNOSIS_CODE" -> {
        upsert(
          """
          INSERT INTO master_data.diagnosis_code (code, name, system, chapter, is_active, created_by, updated_by)
          VALUES (?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT (code) DO UPDATE SET
            name = EXCLUDED.name, system = EXCLUDED.system, chapter = EXCLUDED.chapter,
            is_active = EXCLUDED.is_active, updated_at = NOW(), updated_by = EXCLUDED.updated_by
          RETURNING id
          """.trimIndent(),
          code,
          name,
          rowText(row, "system") ?: "ICD-10",
          rowText(row, "chapter"),
          active,
          actorId,
          actorId,
        )
      }

      "CHARGE_ITEM" -> {
        upsert(
          """
          INSERT INTO master_data.charge_item (code, name, category, price_qar, tax_rate, is_active, created_by, updated_by)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT (code) DO UPDATE SET
            name = EXCLUDED.name, category = EXCLUDED.category, price_qar = EXCLUDED.price_qar,
            tax_rate = EXCLUDED.tax_rate, is_active = EXCLUDED.is_active,
            updated_at = NOW(), updated_by = EXCLUDED.updated_by
          RETURNING id
          """.trimIndent(),
          code,
          name,
          rowText(row, "category"),
          rowDecimal(row, "priceQar") ?: BigDecimal.ZERO,
          rowDecimal(row, "taxRate") ?: BigDecimal.ZERO,
          active,
          actorId,
          actorId,
        )
      }

      else -> {
        throw IllegalArgumentException("MASTER_TYPE_INVALID")
      }
    }
  }

  private fun importTariff(
    row: Map<String, Any?>,
    hospitalId: UUID,
    actorId: UUID?,
  ): UUID {
    val code = requireText(row, "code")
    val name = requireText(row, "name")
    val category = rowText(row, "category")
    val price = requireDecimal(row, "priceQar")
    val insuranceApplicable = rowBool(row, "insuranceApplicable", true)
    val existing =
      jdbc
        .queryForList(
          "SELECT id FROM billing.tariff_item WHERE hospital_id = ? AND code = ? LIMIT 1",
          UUID::class.java,
          hospitalId,
          code,
        ).firstOrNull()
    if (existing != null) {
      jdbc.update(
        """
        UPDATE billing.tariff_item
        SET name = ?, category = ?, price_qar = ?, insurance_applicable = ?,
            updated_at = NOW(), updated_by = ?
        WHERE id = ?
        """.trimIndent(),
        name,
        category,
        price,
        insuranceApplicable,
        actorId,
        existing,
      )
      return existing
    }
    return upsert(
      """
      INSERT INTO billing.tariff_item
        (hospital_id, code, name, category, price_qar, insurance_applicable, is_active, created_by, updated_by)
      VALUES (?, ?, ?, ?, ?, ?, TRUE, ?, ?)
      RETURNING id
      """.trimIndent(),
      hospitalId,
      code,
      name,
      category,
      price,
      insuranceApplicable,
      actorId,
      actorId,
    )
  }

  private fun importStock(
    row: Map<String, Any?>,
    hospitalId: UUID,
    actorId: UUID?,
  ): UUID {
    val drugName = requireText(row, "drugName")
    val drugCode = rowText(row, "drugCode")
    val batchNumber = rowText(row, "batchNumber")
    val expiryDate = rowDate(row, "expiryDate")
    val quantity = rowInt(row, "quantityOnHand") ?: throw IllegalArgumentException("quantityOnHand required")
    val reorder = rowInt(row, "reorderLevel") ?: 10
    val unitPrice = rowDecimal(row, "unitPrice") ?: BigDecimal.ZERO
    val location = rowText(row, "location")
    val schedule = (rowText(row, "schedule") ?: "OTC").uppercase()
    val existing =
      jdbc
        .queryForList(
          """
          SELECT id FROM pharmacy.pharmacy_stock
          WHERE hospital_id = ? AND drug_name = ? AND COALESCE(batch_number, '') = ?
          LIMIT 1
          """.trimIndent(),
          UUID::class.java,
          hospitalId,
          drugName,
          batchNumber ?: "",
        ).firstOrNull()
    if (existing != null) {
      jdbc.update(
        """
        UPDATE pharmacy.pharmacy_stock
        SET drug_code = ?, expiry_date = ?, quantity_on_hand = ?, reorder_level = ?,
            unit_price = ?, location = ?, schedule = ?, is_active = TRUE,
            updated_at = NOW(), updated_by = ?
        WHERE id = ?
        """.trimIndent(),
        drugCode,
        expiryDate,
        quantity,
        reorder,
        unitPrice,
        location,
        schedule,
        actorId,
        existing,
      )
      return existing
    }
    return upsert(
      """
      INSERT INTO pharmacy.pharmacy_stock
        (hospital_id, drug_code, drug_name, batch_number, expiry_date, quantity_on_hand,
         reorder_level, unit_price, location, schedule, is_active, created_by, updated_by)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE, ?, ?)
      RETURNING id
      """.trimIndent(),
      hospitalId,
      drugCode,
      drugName,
      batchNumber,
      expiryDate,
      quantity,
      reorder,
      unitPrice,
      location,
      schedule,
      actorId,
      actorId,
    )
  }

  private fun importVendor(
    row: Map<String, Any?>,
    hospitalId: UUID,
    actorId: UUID?,
  ): UUID =
    upsert(
      """
      INSERT INTO master_data.vendor
        (hospital_id, code, name, contact_person, phone, email, address, tax_id, is_active, created_by, updated_by)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, TRUE, ?, ?)
      ON CONFLICT (hospital_id, code) DO UPDATE SET
        name = EXCLUDED.name, contact_person = EXCLUDED.contact_person, phone = EXCLUDED.phone,
        email = EXCLUDED.email, address = EXCLUDED.address, tax_id = EXCLUDED.tax_id,
        is_active = TRUE, updated_at = NOW(), updated_by = EXCLUDED.updated_by
      RETURNING id
      """.trimIndent(),
      hospitalId,
      requireText(row, "code"),
      requireText(row, "name"),
      rowText(row, "contactPerson"),
      rowText(row, "phone"),
      rowText(row, "email"),
      rowText(row, "address"),
      rowText(row, "taxId"),
      actorId,
      actorId,
    )

  private fun upsert(
    sql: String,
    vararg args: Any?,
  ): UUID =
    jdbc.queryForList(sql, UUID::class.java, *args).firstOrNull()
      ?: throw IllegalStateException("IMPORT_TARGET_ID_MISSING")
}

@Service
class OnboardingImportService(
  private val jobRepository: OnboardingImportJobRepository,
  private val rowRepository: OnboardingImportRowRepository,
  private val rowImporter: OnboardingRowImporter,
  private val jdbc: JdbcTemplate,
  private val objectMapper: ObjectMapper,
) {
  @Transactional
  fun createJob(
    hospitalId: UUID,
    dto: ImportJobRequest,
    actorId: UUID?,
  ): ImportJobDetailView {
    val entityType = (dto.entityType ?: "").trim().uppercase()
    if (entityType !in importEntities) throw IllegalArgumentException("IMPORT_ENTITY_INVALID")
    if (dto.rows.isEmpty()) throw IllegalArgumentException("IMPORT_ROWS_REQUIRED")
    val job =
      jobRepository.save(
        OnboardingImportJob(
          hospitalId = hospitalId,
          entityType = entityType,
          sourceName = dto.sourceName?.trim()?.ifEmpty { null },
          totalRows = dto.rows.size,
        ).also { it.createdBy = actorId },
      )
    val jobId = checkNotNull(job.id)
    var valid = 0
    var errors = 0
    dto.rows.forEachIndexed { index, row ->
      val error = validateRow(entityType, row)
      rowRepository.save(
        OnboardingImportRow(
          hospitalId = hospitalId,
          jobId = jobId,
          rowNo = index + 1,
          payload = objectMapper.valueToTree(row),
          status = if (error == null) "VALID" else "ERROR",
          errorMessage = error,
        ).also { it.createdBy = actorId },
      )
      if (error == null) valid++ else errors++
    }
    job.validRows = valid
    job.errorRows = errors
    job.status = "VALIDATED"
    job.updatedBy = actorId
    jobRepository.save(job)
    return detail(jobId, hospitalId)
  }

  @Transactional
  fun importJob(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): ImportJobDetailView {
    val job = find(id, hospitalId)
    if (job.status == "IMPORTED") throw IllegalStateException("IMPORT_ALREADY_IMPORTED")
    if (job.status != "VALIDATED" && job.status != "FAILED") throw IllegalStateException("IMPORT_NOT_VALIDATED")
    var imported = 0
    var duplicates = 0
    val mapType = object : TypeReference<Map<String, Any?>>() {}
    rowRepository.findByJobIdOrderByRowNoAsc(id).filter { it.status == "VALID" }.forEach { row ->
      val map = objectMapper.convertValue(row.payload, mapType)
      try {
        val result = rowImporter.importRow(job.entityType, map, hospitalId, actorId)
        row.targetId = result.targetId
        row.status = if (result.duplicate) "DUPLICATE" else "IMPORTED"
        row.errorMessage = if (result.duplicate) "Existing record matched on externalId" else null
        row.updatedBy = actorId
        rowRepository.save(row)
        if (result.duplicate) duplicates++ else imported++
      } catch (ex: RuntimeException) {
        row.status = "ERROR"
        row.errorMessage = ex.message?.take(400) ?: "IMPORT_FAILED"
        row.updatedBy = actorId
        rowRepository.save(row)
      }
    }
    job.importedRows = imported
    job.errorRows = rowRepository.findByJobIdOrderByRowNoAsc(id).count { it.status == "ERROR" }
    job.status = if (imported + duplicates > 0) "IMPORTED" else "FAILED"
    job.importedAt = if (job.status == "IMPORTED") Instant.now() else null
    job.updatedBy = actorId
    jobRepository.save(job)
    return detail(id, hospitalId)
  }

  @Transactional(readOnly = true)
  fun jobs(hospitalId: UUID): List<ImportJobView> = jobRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map(ImportJobView::from)

  @Transactional(readOnly = true)
  fun detail(
    id: UUID,
    hospitalId: UUID,
  ): ImportJobDetailView {
    val job = find(id, hospitalId)
    return ImportJobDetailView(
      job = ImportJobView.from(job),
      rows = rowRepository.findByJobIdOrderByRowNoAsc(id).map(ImportRowView::from),
    )
  }

  @Transactional(readOnly = true)
  fun reconciliation(
    id: UUID,
    hospitalId: UUID,
  ): ReconciliationReport {
    val job = find(id, hospitalId)
    val rows = rowRepository.findByJobIdOrderByRowNoAsc(id)
    val (targetTable, targetCount) = targetCount(job.entityType, hospitalId)
    return ReconciliationReport(
      jobId = job.id,
      entityType = job.entityType,
      status = job.status,
      totalRows = job.totalRows,
      validRows = job.validRows,
      errorRows = job.errorRows,
      importedRows = job.importedRows,
      targetTable = targetTable,
      targetCountForHospital = targetCount,
      errors = rows.filter { it.status == "ERROR" }.map(ImportRowView::from),
      generatedAt = Instant.now(),
    )
  }

  fun templates(): List<ImportTemplateView> = importEntities.map { template(it) }

  fun template(entityType: String): ImportTemplateView {
    val type = entityType.trim().uppercase()
    if (type !in importEntities) throw IllegalArgumentException("IMPORT_ENTITY_INVALID")
    return when (type) {
      "PATIENT" -> {
        ImportTemplateView(
          entityType = type,
          columns = listOf("firstName", "middleName", "lastName", "gender", "dateOfBirth", "phone", "email", "nationality", "externalId"),
          sampleCsv =
            "firstName,middleName,lastName,gender,dateOfBirth,phone,email,nationality,externalId\n" +
              "Asha,,Rao,female,1988-04-12,+919876543210,asha@example.com,Indian,LEGACY-001",
          notes = "gender must be male/female/other; dateOfBirth is ISO yyyy-MM-dd; externalId prevents duplicate imports.",
        )
      }

      "MASTER" -> {
        ImportTemplateView(
          entityType = type,
          columns = listOf("masterType", "code", "name", "category", "priceQar", "system", "isActive"),
          sampleCsv =
            "masterType,code,name,category,priceQar,system,isActive\n" +
              "CHARGE_ITEM,CONS-GEN,General consultation,consultation,500,,true\n" +
              "DRUG,PARA-500,Paracetamol 500mg,analgesic,,,true",
          notes = "masterType is DRUG, LAB_TEST, CHARGE_ITEM, DIAGNOSIS_CODE, PROCEDURE_CODE or IMAGING_PROCEDURE; extra columns for each type are optional.",
        )
      }

      "TARIFF" -> {
        ImportTemplateView(
          entityType = type,
          columns = listOf("code", "name", "category", "priceQar", "insuranceApplicable"),
          sampleCsv = "code,name,category,priceQar,insuranceApplicable\nOPD-001,OPD consultation,consultation,500,true",
          notes = "Rows update the hospital tariff when code already exists.",
        )
      }

      "STOCK" -> {
        ImportTemplateView(
          entityType = type,
          columns = listOf("drugCode", "drugName", "batchNumber", "expiryDate", "quantityOnHand", "reorderLevel", "unitPrice", "location", "schedule"),
          sampleCsv =
            "drugCode,drugName,batchNumber,expiryDate,quantityOnHand,reorderLevel,unitPrice,location,schedule\n" +
              "PARA-500,Paracetamol 500mg,PB-01,2027-12-31,240,40,2.50,Main pharmacy,OTC",
          notes = "quantityOnHand is required; expiryDate is ISO yyyy-MM-dd; schedule is OTC/H/H1/X.",
        )
      }

      else -> {
        ImportTemplateView(
          entityType = type,
          columns = listOf("code", "name", "contactPerson", "phone", "email", "address", "taxId"),
          sampleCsv =
            "code,name,contactPerson,phone,email,address,taxId\n" +
              "V-001,MedSupply Co,Ravi,+919876543210,sales@medsupply.example,Industrial Area,GSTIN123",
          notes = "Rows update the vendor when hospital + code already exists.",
        )
      }
    }
  }

  private fun validateRow(
    entityType: String,
    row: Map<String, Any?>,
  ): String? =
    try {
      when (entityType) {
        "PATIENT" -> {
          requireText(row, "firstName")
          requireText(row, "lastName")
          val gender = requireText(row, "gender").lowercase()
          if (gender !in setOf("male", "female", "other")) throw IllegalArgumentException("gender must be male/female/other")
          rowDate(row, "dateOfBirth") ?: throw IllegalArgumentException("dateOfBirth required")
        }

        "MASTER" -> {
          val masterType = requireText(row, "masterType").uppercase()
          if (masterType !in masterTypes) throw IllegalArgumentException("masterType invalid")
          requireText(row, "code")
          requireText(row, "name")
          rowDecimal(row, "priceQar")?.let { if (it.signum() < 0) throw IllegalArgumentException("priceQar must be >= 0") }
          rowDecimal(row, "taxRate")?.let { if (it.signum() < 0) throw IllegalArgumentException("taxRate must be >= 0") }
          listOf("isActive", "isControlled", "isAntibiotic", "requiresPrescription", "isUrgent").forEach { rowBool(row, it, false) }
        }

        "TARIFF" -> {
          requireText(row, "code")
          requireText(row, "name")
          val price = requireDecimal(row, "priceQar")
          if (price.signum() < 0) throw IllegalArgumentException("priceQar must be >= 0")
          rowBool(row, "insuranceApplicable", true)
        }

        "STOCK" -> {
          requireText(row, "drugName")
          val qty = rowInt(row, "quantityOnHand") ?: throw IllegalArgumentException("quantityOnHand required")
          if (qty < 0) throw IllegalArgumentException("quantityOnHand must be >= 0")
          val reorder = rowInt(row, "reorderLevel") ?: 10
          if (reorder < 0) throw IllegalArgumentException("reorderLevel must be >= 0")
          val price = rowDecimal(row, "unitPrice") ?: BigDecimal.ZERO
          if (price.signum() < 0) throw IllegalArgumentException("unitPrice must be >= 0")
          rowDate(row, "expiryDate")
        }

        else -> {
          requireText(row, "code")
          requireText(row, "name")
        }
      }
      null
    } catch (ex: IllegalArgumentException) {
      ex.message?.take(400) ?: "INVALID_ROW"
    } catch (ex: RuntimeException) {
      ex.message?.take(400) ?: "INVALID_ROW"
    }

  private fun targetCount(
    entityType: String,
    hospitalId: UUID,
  ): Pair<String, Long> =
    when (entityType) {
      "PATIENT" -> {
        "patient.patient_record" to
          count(
            "SELECT COUNT(*) FROM patient.patient_record WHERE hospital_id = ? AND records_status <> 'duplicate'",
            hospitalId,
          )
      }

      "MASTER" -> {
        "master_data.*" to
          (
            count("SELECT COUNT(*) FROM master_data.drug") +
              count("SELECT COUNT(*) FROM master_data.lab_test") +
              count("SELECT COUNT(*) FROM master_data.imaging_procedure") +
              count("SELECT COUNT(*) FROM master_data.procedure_code") +
              count("SELECT COUNT(*) FROM master_data.diagnosis_code") +
              count("SELECT COUNT(*) FROM master_data.charge_item")
          )
      }

      "TARIFF" -> {
        "billing.tariff_item" to
          count("SELECT COUNT(*) FROM billing.tariff_item WHERE hospital_id = ?", hospitalId)
      }

      "STOCK" -> {
        "pharmacy.pharmacy_stock" to
          count("SELECT COUNT(*) FROM pharmacy.pharmacy_stock WHERE hospital_id = ?", hospitalId)
      }

      else -> {
        "master_data.vendor" to
          count("SELECT COUNT(*) FROM master_data.vendor WHERE hospital_id = ?", hospitalId)
      }
    }

  private fun count(
    sql: String,
    vararg args: Any?,
  ): Long = jdbc.queryForObject(sql, Long::class.java, *args) ?: 0L

  private fun find(
    id: UUID,
    hospitalId: UUID,
  ): OnboardingImportJob =
    jobRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("IMPORT_JOB_NOT_FOUND")
}
