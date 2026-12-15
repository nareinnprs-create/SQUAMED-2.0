package com.squamed.core.abdm.repository

import com.squamed.core.abdm.domain.ConsentPush
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface ConsentPushRepository : JpaRepository<ConsentPush, UUID> {
  @Query("select p from ConsentPush p where (:hid is null or p.hospitalId = :hid) order by p.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<ConsentPush>

  fun findByConsentIdOrderByCreatedAtDesc(consentId: UUID): List<ConsentPush>
}
