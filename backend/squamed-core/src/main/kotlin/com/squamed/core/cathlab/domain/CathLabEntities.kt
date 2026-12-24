package com.squamed.core.cathlab.domain

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "cath_case", schema = "cathlab")
class CathCase(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "case_number", nullable = false, length = 40) var caseNumber: String,
  @Column(name = "procedure_code", length = 60) var procedureCode: String? = null,
  @Column(name = "procedure_name", nullable = false, length = 255) var procedureName: String,
  @Column(name = "priority", nullable = false, length = 20) var priority: String = "ROUTINE",
  @Column(name = "status", nullable = false, length = 20) var status: String = "SCHEDULED",
  @Column(name = "scheduled_at") var scheduledAt: Instant? = null,
  @Column(name = "started_at") var startedAt: Instant? = null,
  @Column(name = "completed_at") var completedAt: Instant? = null,
  @Column(name = "operator_name", length = 200) var operatorName: String? = null,
  @Column(name = "assistant_name", length = 200) var assistantName: String? = null,
  @Column(name = "access_site", length = 20) var accessSite: String? = null,
  @Column(name = "diagnosis") var diagnosis: String? = null,
  @Column(name = "findings") var findings: String? = null,
  @Column(name = "complication") var complication: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity(name = "CathLabContrastConsent")
@Table(name = "contrast_consent", schema = "cathlab")
class ContrastConsent(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "cath_case_id") var cathCaseId: UUID? = null,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "consent_status", nullable = false, length = 20) var consentStatus: String = "PENDING",
  @Column(name = "consented_by", length = 200) var consentedBy: String? = null,
  @Column(name = "witness_name", length = 200) var witnessName: String? = null,
  @Column(name = "egfr", precision = 6, scale = 2) var egfr: BigDecimal? = null,
  @Column(name = "allergy_history") var allergyHistory: String? = null,
  @Column(name = "contrast_type", length = 120) var contrastType: String? = null,
  @Column(name = "contrast_volume_ml") var contrastVolumeMl: Int? = null,
  @Column(name = "signed_at") var signedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "cath_consumable_use", schema = "cathlab")
class CathConsumableUse(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "cath_case_id", nullable = false) var cathCaseId: UUID,
  @Column(name = "item_code", length = 60) var itemCode: String? = null,
  @Column(name = "item_name", nullable = false, length = 255) var itemName: String,
  @Column(name = "batch_number", length = 80) var batchNumber: String? = null,
  @Column(name = "serial_number", length = 80) var serialNumber: String? = null,
  @Column(name = "quantity", nullable = false) var quantity: Int = 1,
  @Column(name = "unit_price_inr", nullable = false, precision = 12, scale = 2) var unitPriceInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "gst_rate", nullable = false, precision = 5, scale = 2) var gstRate: BigDecimal = BigDecimal.ZERO,
  @Column(name = "billed", nullable = false) var billed: Boolean = false,
  @Column(name = "charge_id") var chargeId: UUID? = null,
  @Column(name = "used_at", nullable = false) var usedAt: Instant = Instant.now(),
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "cath_protocol", schema = "cathlab")
class CathProtocol(
  @Id
  @Column(name = "code", length = 60)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "category", nullable = false, length = 80)
  var category: String,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "steps", columnDefinition = "jsonb", nullable = false)
  var steps: JsonNode = JsonNodeFactory.instance.arrayNode(),
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "first_line_drugs", columnDefinition = "jsonb", nullable = false)
  var firstLineDrugs: JsonNode = JsonNodeFactory.instance.arrayNode(),
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
  @Column(name = "sort_order", nullable = false)
  var sortOrder: Int = 0,
)
