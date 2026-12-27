package com.squamed.core.uxops.repository

import com.squamed.core.uxops.domain.UxOpsFavoriteModule
import com.squamed.core.uxops.domain.UxOpsNavGroup
import com.squamed.core.uxops.domain.UxOpsNavGroupItem
import com.squamed.core.uxops.domain.UxOpsRecentModule
import com.squamed.core.uxops.domain.UxOpsRoleHomeConfig
import com.squamed.core.uxops.domain.UxOpsRoleHomeWidget
import com.squamed.core.uxops.domain.UxOpsUserUiPreference
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface UxOpsNavGroupRepository : JpaRepository<UxOpsNavGroup, UUID> {
  fun findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId: UUID): List<UxOpsNavGroup>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): UxOpsNavGroup?
}

interface UxOpsNavGroupItemRepository : JpaRepository<UxOpsNavGroupItem, UUID> {
  fun findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId: UUID): List<UxOpsNavGroupItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): UxOpsNavGroupItem?
}

interface UxOpsRoleHomeConfigRepository : JpaRepository<UxOpsRoleHomeConfig, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<UxOpsRoleHomeConfig>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): UxOpsRoleHomeConfig?
}

interface UxOpsRoleHomeWidgetRepository : JpaRepository<UxOpsRoleHomeWidget, UUID> {
  fun findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId: UUID): List<UxOpsRoleHomeWidget>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): UxOpsRoleHomeWidget?
}

interface UxOpsUserUiPreferenceRepository : JpaRepository<UxOpsUserUiPreference, UUID> {
  fun findByHospitalIdOrderByUpdatedAtDesc(hospitalId: UUID): List<UxOpsUserUiPreference>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): UxOpsUserUiPreference?
}

interface UxOpsRecentModuleRepository : JpaRepository<UxOpsRecentModule, UUID> {
  fun findByHospitalIdOrderByLastUsedAtDesc(hospitalId: UUID): List<UxOpsRecentModule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): UxOpsRecentModule?
}

interface UxOpsFavoriteModuleRepository : JpaRepository<UxOpsFavoriteModule, UUID> {
  fun findByHospitalIdOrderByPositionAscCreatedAtAsc(hospitalId: UUID): List<UxOpsFavoriteModule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): UxOpsFavoriteModule?
}
