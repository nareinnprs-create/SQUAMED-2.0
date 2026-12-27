package com.squamed.core.tableops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "table_view", schema = "tableops")
class TableOpsView(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "table_code", nullable = false, length = 80)
  var tableCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "filters_json", columnDefinition = "text")
  var filtersJson: String? = null,
  @Column(name = "sort_json", columnDefinition = "text")
  var sortJson: String? = null,
  @Column(name = "columns_json", columnDefinition = "text")
  var columnsJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "table_preference", schema = "tableops")
class TableOpsPreference(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "table_code", nullable = false, length = 80)
  var tableCode: String,
  @Column(name = "density", nullable = false, length = 20)
  var density: String = "comfortable",
  @Column(name = "page_size", nullable = false)
  var pageSize: Int = 25,
  @Column(name = "columns_json", columnDefinition = "text")
  var columnsJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "bulk_action_job", schema = "tableops")
class TableOpsBulkActionJob(
  hospitalId: UUID,
  @Column(name = "table_code", nullable = false, length = 80)
  var tableCode: String,
  @Column(name = "action_code", nullable = false, length = 80)
  var actionCode: String,
  @Column(name = "record_ids_json", columnDefinition = "text")
  var recordIdsJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "result_json", columnDefinition = "text")
  var resultJson: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "export_job", schema = "tableops")
class TableOpsExportJob(
  hospitalId: UUID,
  @Column(name = "table_code", nullable = false, length = 80)
  var tableCode: String,
  @Column(name = "format", nullable = false, length = 10)
  var format: String,
  @Column(name = "filters_json", columnDefinition = "text")
  var filtersJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "file_ref", length = 300)
  var fileRef: String? = null,
) : HospitalScopedEntity(hospitalId)
