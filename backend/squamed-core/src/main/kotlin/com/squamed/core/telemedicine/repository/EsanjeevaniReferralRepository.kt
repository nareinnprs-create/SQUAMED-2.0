package com.squamed.core.telemedicine.repository

import com.squamed.core.telemedicine.domain.EsanjeevaniReferral
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface EsanjeevaniReferralRepository : JpaRepository<EsanjeevaniReferral, UUID> {
  @Query("select r from EsanjeevaniReferral r where (:hid is null or r.hospitalId = :hid) order by r.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<EsanjeevaniReferral>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EsanjeevaniReferral?
}
