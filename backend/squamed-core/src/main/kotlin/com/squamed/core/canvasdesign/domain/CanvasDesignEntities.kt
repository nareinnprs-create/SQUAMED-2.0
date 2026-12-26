package com.squamed.core.canvasdesign.domain

import com.squamed.core.common.domain.HospitalScopedEntity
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

/** Audit base where `version` is both the artifact version and the optimistic lock, matching canvasdesign.* tables. */
@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class CanvasDesignVersionedEntity(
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
@Table(name = "canvas_project", schema = "canvasdesign")
class CanvasDesignProject(
  hospitalId: UUID,
  @Column(name = "project_code", nullable = false, length = 80)
  var projectCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "artifact_type", nullable = false, length = 20)
  var artifactType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "canvas_node", schema = "canvasdesign")
class CanvasDesignNode(
  hospitalId: UUID,
  @Column(name = "project_id")
  var projectId: UUID? = null,
  @Column(name = "node_key", nullable = false, length = 80)
  var nodeKey: String,
  @Column(name = "node_type", nullable = false, length = 40)
  var nodeType: String,
  @Column(name = "label", nullable = false, length = 200)
  var label: String,
  @Column(name = "config_json", columnDefinition = "text")
  var configJson: String? = null,
  @Column(name = "x", nullable = false)
  var x: Int = 0,
  @Column(name = "y", nullable = false)
  var y: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "canvas_edge", schema = "canvasdesign")
class CanvasDesignEdge(
  hospitalId: UUID,
  @Column(name = "project_id")
  var projectId: UUID? = null,
  @Column(name = "source_key", nullable = false, length = 80)
  var sourceKey: String,
  @Column(name = "target_key", nullable = false, length = 80)
  var targetKey: String,
  @Column(name = "condition_json", columnDefinition = "text")
  var conditionJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "canvas_validation", schema = "canvasdesign")
class CanvasDesignValidation(
  hospitalId: UUID,
  @Column(name = "project_id")
  var projectId: UUID? = null,
  @Column(name = "result", nullable = false, length = 10)
  var result: String,
  @Column(name = "errors_json", columnDefinition = "text")
  var errorsJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "ran_at", nullable = false)
  var ranAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "canvas_snapshot", schema = "canvasdesign")
class CanvasDesignSnapshot(
  hospitalId: UUID,
  @Column(name = "project_id")
  var projectId: UUID? = null,
  @Column(name = "snapshot_json", columnDefinition = "text")
  var snapshotJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CREATED",
  version: Int = 1,
) : CanvasDesignVersionedEntity(hospitalId, version)

@Entity
@Table(name = "canvas_publish", schema = "canvasdesign")
class CanvasDesignPublish(
  hospitalId: UUID,
  @Column(name = "project_id")
  var projectId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PUBLISHED",
  @Column(name = "published_by")
  var publishedBy: UUID? = null,
  @Column(name = "published_at", nullable = false)
  var publishedAt: Instant = Instant.now(),
  version: Int = 1,
) : CanvasDesignVersionedEntity(hospitalId, version)
