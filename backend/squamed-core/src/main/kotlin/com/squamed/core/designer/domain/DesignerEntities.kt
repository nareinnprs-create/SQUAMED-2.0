package com.squamed.core.designer.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EntityListeners
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.MappedSuperclass
import jakarta.persistence.Table
import jakarta.persistence.Version
import org.hibernate.annotations.UuidGenerator
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant
import java.util.UUID

/** Audit base where `version` is both the artifact version and the optimistic lock, matching designer.* tables. */
@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class DesignerVersionedEntity(
  @Column(name = "hospital_id", nullable = false)
  open var hospitalId: UUID,
  @Version
  @Column(name = "version", nullable = false)
  open var version: Int = 1,
) {
  @Id
  @GeneratedValue
  @UuidGenerator
  @Column(name = "id", updatable = false, nullable = false)
  open var id: UUID? = null

  @CreatedDate
  @Column(name = "created_at", nullable = false, updatable = false)
  open var createdAt: Instant? = null

  @LastModifiedDate
  @Column(name = "updated_at", nullable = false)
  open var updatedAt: Instant? = null

  @CreatedBy
  @Column(name = "created_by", updatable = false)
  open var createdBy: UUID? = null

  @LastModifiedBy
  @Column(name = "updated_by")
  open var updatedBy: UUID? = null
}

@Entity
@Table(name = "form_design", schema = "designer")
class DesignerFormDesign(
  hospitalId: UUID,
  @Column(name = "form_code", nullable = false, length = 80)
  var formCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "layout_json", columnDefinition = "text")
  var layoutJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  version: Int = 1,
) : DesignerVersionedEntity(hospitalId, version)

@Entity
@Table(name = "form_field", schema = "designer")
class DesignerFormField(
  hospitalId: UUID,
  @Column(name = "form_id")
  var formId: UUID? = null,
  @Column(name = "field_key", nullable = false, length = 80)
  var fieldKey: String,
  @Column(name = "label", nullable = false, length = 200)
  var label: String,
  @Column(name = "field_type", nullable = false, length = 40)
  var fieldType: String,
  @Column(name = "required", nullable = false)
  var required: Boolean = false,
  @Column(name = "position", nullable = false)
  var position: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  version: Int = 1,
) : DesignerVersionedEntity(hospitalId, version)

@Entity
@Table(name = "rule_design", schema = "designer")
class DesignerRuleDesign(
  hospitalId: UUID,
  @Column(name = "rule_code", nullable = false, length = 80)
  var ruleCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "expression", columnDefinition = "text")
  var expression: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  version: Int = 1,
) : DesignerVersionedEntity(hospitalId, version)

@Entity
@Table(name = "print_layout", schema = "designer")
class DesignerPrintLayout(
  hospitalId: UUID,
  @Column(name = "layout_code", nullable = false, length = 80)
  var layoutCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "html_template", columnDefinition = "text")
  var htmlTemplate: String? = null,
  @Column(name = "paper_size", nullable = false, length = 20)
  var paperSize: String = "A4",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  version: Int = 1,
) : DesignerVersionedEntity(hospitalId, version)

@Entity
@Table(name = "workflow_graph", schema = "designer")
class DesignerWorkflowGraph(
  hospitalId: UUID,
  @Column(name = "graph_code", nullable = false, length = 80)
  var graphCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "nodes_json", columnDefinition = "text")
  var nodesJson: String? = null,
  @Column(name = "edges_json", columnDefinition = "text")
  var edgesJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  version: Int = 1,
) : DesignerVersionedEntity(hospitalId, version)

@Entity
@Table(name = "designer_version", schema = "designer")
class DesignerVersion(
  hospitalId: UUID,
  @Column(name = "artifact_type", nullable = false, length = 40)
  var artifactType: String,
  @Column(name = "artifact_code", nullable = false, length = 80)
  var artifactCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "published_by")
  var publishedBy: UUID? = null,
  @Column(name = "published_at")
  var publishedAt: Instant? = null,
  version: Int = 1,
) : DesignerVersionedEntity(hospitalId, version)

@Entity
@Table(name = "preview_run", schema = "designer")
class DesignerPreviewRun(
  hospitalId: UUID,
  @Column(name = "artifact_type", nullable = false, length = 40)
  var artifactType: String,
  @Column(name = "artifact_code", nullable = false, length = 80)
  var artifactCode: String,
  @Column(name = "input_json", columnDefinition = "text")
  var inputJson: String? = null,
  @Column(name = "output_json", columnDefinition = "text")
  var outputJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "ran_at", nullable = false)
  var ranAt: Instant = Instant.now(),
  version: Int = 1,
) : DesignerVersionedEntity(hospitalId, version)

@Entity
@Table(name = "publish_history", schema = "designer")
class DesignerPublishHistory(
  hospitalId: UUID,
  @Column(name = "artifact_type", nullable = false, length = 40)
  var artifactType: String,
  @Column(name = "artifact_code", nullable = false, length = 80)
  var artifactCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PUBLISHED",
  @Column(name = "published_by")
  var publishedBy: UUID? = null,
  @Column(name = "published_at", nullable = false)
  var publishedAt: Instant = Instant.now(),
  version: Int = 1,
) : DesignerVersionedEntity(hospitalId, version)

@Entity
@Table(name = "rollback_history", schema = "designer")
class DesignerRollbackHistory(
  hospitalId: UUID,
  @Column(name = "artifact_type", nullable = false, length = 40)
  var artifactType: String,
  @Column(name = "artifact_code", nullable = false, length = 80)
  var artifactCode: String,
  @Column(name = "from_version", nullable = false)
  var fromVersion: Int,
  @Column(name = "to_version", nullable = false)
  var toVersion: Int,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ROLLED_BACK",
  @Column(name = "rolled_back_by")
  var rolledBackBy: UUID? = null,
  @Column(name = "rolled_back_at", nullable = false)
  var rolledBackAt: Instant = Instant.now(),
  version: Int = 1,
) : DesignerVersionedEntity(hospitalId, version)
