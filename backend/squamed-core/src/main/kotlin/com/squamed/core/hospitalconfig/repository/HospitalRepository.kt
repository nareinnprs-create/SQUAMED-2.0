package com.squamed.core.hospitalconfig.repository

import com.squamed.core.hospitalconfig.domain.Hospital
import com.squamed.core.hospitalconfig.domain.HospitalAsset
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface HospitalRepository : JpaRepository<Hospital, UUID> {
  fun findFirstByOrderByCreatedAtAsc(): Hospital?

  fun findByGroupId(groupId: UUID): List<Hospital>
}

interface HospitalAssetRepository : JpaRepository<HospitalAsset, UUID> {
  fun findByHospitalIdAndKind(
    hospitalId: UUID,
    kind: String,
  ): HospitalAsset?

  fun deleteByHospitalIdAndKind(
    hospitalId: UUID,
    kind: String,
  )
}
