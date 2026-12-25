package com.squamed.core.groupops.repository

import com.squamed.core.groupops.domain.CentralContract
import com.squamed.core.groupops.domain.GroupBenchmark
import com.squamed.core.groupops.domain.InterBranchTransfer
import com.squamed.core.groupops.domain.SharedServiceRequest
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface InterBranchTransferRepository : JpaRepository<InterBranchTransfer, UUID> {
  fun findAllByOrderByRequestedAtDesc(): List<InterBranchTransfer>
}

interface CentralContractRepository : JpaRepository<CentralContract, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<CentralContract>

  fun findByGroupIdOrderByCreatedAtDesc(groupId: UUID): List<CentralContract>
}

interface SharedServiceRequestRepository : JpaRepository<SharedServiceRequest, UUID> {
  fun findAllByOrderByRequestedAtDesc(): List<SharedServiceRequest>

  fun findByGroupIdOrderByRequestedAtDesc(groupId: UUID): List<SharedServiceRequest>
}

interface GroupBenchmarkRepository : JpaRepository<GroupBenchmark, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<GroupBenchmark>

  fun findByGroupIdOrderByCreatedAtDesc(groupId: UUID): List<GroupBenchmark>

  fun findByGroupIdAndHospitalIdAndMetricCodeAndPeriod(
    groupId: UUID,
    hospitalId: UUID,
    metricCode: String,
    period: String,
  ): GroupBenchmark?
}
