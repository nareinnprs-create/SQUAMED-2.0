package com.squamed.core.emergency.domain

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
import java.util.UUID

@Entity
@Table(name = "india_protocol_template", schema = "emergency")
class IndiaProtocolTemplate(
  @Id
  @Column(name = "code", length = 60)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "category", nullable = false, length = 80)
  var category: String,
  @Column(name = "description")
  var description: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "steps", columnDefinition = "jsonb", nullable = false)
  var steps: JsonNode = JsonNodeFactory.instance.arrayNode(),
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "first_line_drugs", columnDefinition = "jsonb", nullable = false)
  var firstLineDrugs: JsonNode = JsonNodeFactory.instance.arrayNode(),
  @Column(name = "escalation", length = 400)
  var escalation: String? = null,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
  @Column(name = "sort_order", nullable = false)
  var sortOrder: Int = 0,
)

@Entity
@Table(name = "india_protocol_application", schema = "emergency")
class IndiaProtocolApplication(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "registration_id")
  var registrationId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "protocol_code", length = 60)
  var protocolCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "steps_completed", columnDefinition = "jsonb", nullable = false)
  var stepsCompleted: JsonNode = JsonNodeFactory.instance.arrayNode(),
  @Column(name = "applied_by")
  var appliedBy: UUID? = null,
  @Column(name = "applied_at", nullable = false)
  var appliedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()
