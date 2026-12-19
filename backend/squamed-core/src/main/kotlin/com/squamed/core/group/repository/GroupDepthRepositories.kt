package com.squamed.core.group.repository

import com.squamed.core.group.domain.GroupClinicianCredential
import com.squamed.core.group.domain.GroupSharedService
import com.squamed.core.group.domain.InterHospitalTransfer
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface GroupSharedServiceRepository : JpaRepository<GroupSharedService, UUID> {
  fun findByGroupIdOrderByCreatedAtDesc(groupId: UUID): List<GroupSharedService>

  fun findByIdAndGroupId(
    id: UUID,
    groupId: UUID,
  ): GroupSharedService?
}

interface GroupClinicianCredentialRepository : JpaRepository<GroupClinicianCredential, UUID> {
  fun findByGroupIdOrderByStaffNameAsc(groupId: UUID): List<GroupClinicianCredential>

  fun findByIdAndGroupId(
    id: UUID,
    groupId: UUID,
  ): GroupClinicianCredential?
}

interface InterHospitalTransferRepository : JpaRepository<InterHospitalTransfer, UUID> {
  fun findByGroupIdOrderByCreatedAtDesc(groupId: UUID): List<InterHospitalTransfer>

  fun findByIdAndGroupId(
    id: UUID,
    groupId: UUID,
  ): InterHospitalTransfer?
}
