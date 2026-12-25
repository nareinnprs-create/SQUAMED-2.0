package com.squamed.core.groupops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "inter_branch_transfer", schema = "groupops")
class InterBranchTransfer(
  @Column(name = "source_hospital_id", nullable = false)
  var sourceHospitalId: UUID,
  @Column(name = "target_hospital_id", nullable = false)
  var targetHospitalId: UUID,
  @Column(name = "transfer_number", nullable = false, length = 60)
  var transferNumber: String,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "reason", nullable = false, length = 600)
  var reason: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "notes", length = 1000)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "central_contract", schema = "groupops")
class CentralContract(
  @Column(name = "group_id", nullable = false)
  var groupId: UUID,
  @Column(name = "contract_number", nullable = false, length = 80)
  var contractNumber: String,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "vendor_name", nullable = false, length = 200)
  var vendorName: String,
  @Column(name = "category", length = 120)
  var category: String? = null,
  @Column(name = "value_inr", nullable = false, precision = 14, scale = 2)
  var valueInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "valid_from")
  var validFrom: LocalDate? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "shared_service_request", schema = "groupops")
class SharedServiceRequest(
  @Column(name = "group_id", nullable = false)
  var groupId: UUID,
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "service_type", nullable = false, length = 20)
  var serviceType: String,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "group_benchmark", schema = "groupops")
class GroupBenchmark(
  @Column(name = "group_id", nullable = false)
  var groupId: UUID,
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "metric_code", nullable = false, length = 80)
  var metricCode: String,
  @Column(name = "metric_name", nullable = false, length = 200)
  var metricName: String,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "value", nullable = false, precision = 18, scale = 4)
  var value: BigDecimal,
  @Column(name = "unit", length = 40)
  var unit: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()
