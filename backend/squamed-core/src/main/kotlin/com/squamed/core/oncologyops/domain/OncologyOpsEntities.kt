package com.squamed.core.oncologyops.domain

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "chemo_protocol", schema = "oncologyops")
class ChemoProtocol(
  @Id
  @Column(name = "code", length = 60, nullable = false)
  var code: String,
  @Column(name = "name", nullable = false, length = 255)
  var name: String,
  @Column(name = "cancer_type", length = 150)
  var cancerType: String? = null,
  @Column(name = "regimen", length = 255)
  var regimen: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "drugs", columnDefinition = "jsonb", nullable = false)
  var drugs: JsonNode = JsonNodeFactory.instance.arrayNode(),
  @Column(name = "cycles")
  var cycles: Int? = null,
  @Column(name = "cycle_days")
  var cycleDays: Int? = null,
  @Column(name = "emetogenic_level", length = 20)
  var emetogenicLevel: String? = null,
  @Column(name = "extravasation_risk", length = 20)
  var extravasationRisk: String? = null,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
  @Column(name = "sort_order", nullable = false)
  var sortOrder: Int = 0,
)

@Entity
@Table(name = "chemo_cycle", schema = "oncologyops")
class ChemoCycle(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "protocol_code", nullable = false, length = 60) var protocolCode: String,
  @Column(name = "cycle_number", nullable = false) var cycleNumber: Int,
  @Column(name = "planned_date") var plannedDate: LocalDate? = null,
  @Column(name = "administered_date") var administeredDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "PLANNED",
  @Column(name = "bsa") var bsa: Double? = null,
  @Column(name = "dose_modification_reason") var doseModificationReason: String? = null,
  @Column(name = "premedication_given", nullable = false) var premedicationGiven: Boolean = false,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "extravasation_event", schema = "oncologyops")
class ExtravasationEvent(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "chemo_cycle_id") var chemoCycleId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 255) var drugName: String,
  @Column(name = "site", length = 120) var site: String? = null,
  @Column(name = "severity", nullable = false, length = 20) var severity: String = "MILD",
  @Column(name = "symptoms") var symptoms: String? = null,
  @Column(name = "antidote_given", nullable = false) var antidoteGiven: Boolean = false,
  @Column(name = "action_taken") var actionTaken: String? = null,
  @Column(name = "reported_at", nullable = false) var reportedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "tumor_board", schema = "oncologyops")
class TumorBoard(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "meeting_date", nullable = false) var meetingDate: LocalDate = LocalDate.now(),
  @Column(name = "diagnosis") var diagnosis: String? = null,
  @Column(name = "staging", length = 120) var staging: String? = null,
  @Column(name = "attendees") var attendees: String? = null,
  @Column(name = "recommendation") var recommendation: String? = null,
  @Column(name = "decision") var decision: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "SCHEDULED",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "cancer_registry", schema = "oncologyops")
class CancerRegistry(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "registry_type", nullable = false, length = 20) var registryType: String = "HOSPITAL",
  @Column(name = "cancer_site", nullable = false, length = 255) var cancerSite: String,
  @Column(name = "icd_code", length = 20) var icdCode: String? = null,
  @Column(name = "histology", length = 255) var histology: String? = null,
  @Column(name = "stage", length = 60) var stage: String? = null,
  @Column(name = "diagnosis_date") var diagnosisDate: LocalDate? = null,
  @Column(name = "treatment_status", length = 120) var treatmentStatus: String? = null,
  @Column(name = "follow_up_date") var followUpDate: LocalDate? = null,
  @Column(name = "notified", nullable = false) var notified: Boolean = false,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "palliative_visit", schema = "oncologyops")
class PalliativeVisit(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "visit_date", nullable = false) var visitDate: LocalDate = LocalDate.now(),
  @Column(name = "pain_score") var painScore: Int? = null,
  @Column(name = "symptoms") var symptoms: String? = null,
  @Column(name = "performance_status", length = 40) var performanceStatus: String? = null,
  @Column(name = "plan") var plan: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
