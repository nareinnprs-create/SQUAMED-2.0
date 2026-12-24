package com.squamed.core.configstudio.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "template", schema = "config")
class ConfigTemplate(
  hospitalId: UUID,
  @Column(name = "template_key", nullable = false, length = 80)
  var templateKey: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "category", nullable = false, length = 30)
  var category: String,
  // Named templateVersion: BaseEntity.version is the optimistic-lock @Version column.
  @Column(name = "template_version", nullable = false)
  var templateVersion: Int,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "definition", columnDefinition = "jsonb", nullable = false)
  var definition: JsonNode,
  @Column(name = "description", length = 400)
  var description: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "published_at")
  var publishedAt: Instant? = null,
  @Column(name = "published_by")
  var publishedBy: UUID? = null,
) : HospitalScopedEntity(hospitalId)
