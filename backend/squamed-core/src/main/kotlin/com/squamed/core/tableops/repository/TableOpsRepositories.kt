package com.squamed.core.tableops.repository

import com.squamed.core.tableops.domain.TableOpsBulkActionJob
import com.squamed.core.tableops.domain.TableOpsExportJob
import com.squamed.core.tableops.domain.TableOpsPreference
import com.squamed.core.tableops.domain.TableOpsView
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface TableOpsViewRepository : JpaRepository<TableOpsView, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<TableOpsView>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TableOpsView?
}

interface TableOpsPreferenceRepository : JpaRepository<TableOpsPreference, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<TableOpsPreference>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TableOpsPreference?
}

interface TableOpsBulkActionJobRepository : JpaRepository<TableOpsBulkActionJob, UUID> {
  fun findByHospitalIdOrderByRequestedAtDesc(hospitalId: UUID): List<TableOpsBulkActionJob>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TableOpsBulkActionJob?
}

interface TableOpsExportJobRepository : JpaRepository<TableOpsExportJob, UUID> {
  fun findByHospitalIdOrderByRequestedAtDesc(hospitalId: UUID): List<TableOpsExportJob>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TableOpsExportJob?
}
