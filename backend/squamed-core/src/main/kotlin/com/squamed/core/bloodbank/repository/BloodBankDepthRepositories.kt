package com.squamed.core.bloodbank.repository

import com.squamed.core.bloodbank.domain.AntibodyScreen
import com.squamed.core.bloodbank.domain.ComponentSeparation
import com.squamed.core.bloodbank.domain.DonorCamp
import com.squamed.core.bloodbank.domain.DonorScreening
import com.squamed.core.bloodbank.domain.HemovigilanceReport
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface DonorCampRepository : JpaRepository<DonorCamp, UUID> {
  @Query("select c from DonorCamp c where (:hid is null or c.hospitalId = :hid) order by c.campDate desc, c.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<DonorCamp>

  fun findByHospitalIdAndCampCode(
    hospitalId: UUID,
    campCode: String,
  ): DonorCamp?
}

interface DonorScreeningRepository : JpaRepository<DonorScreening, UUID> {
  fun findByDonorIdOrderByScreeningDateDesc(donorId: UUID): List<DonorScreening>
}

interface ComponentSeparationRepository : JpaRepository<ComponentSeparation, UUID> {
  @Query("select c from ComponentSeparation c where (:hid is null or c.hospitalId = :hid) order by c.separatedAt desc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<ComponentSeparation>
}

interface AntibodyScreenRepository : JpaRepository<AntibodyScreen, UUID> {
  @Query(
    "select a from AntibodyScreen a where (:hid is null or a.hospitalId = :hid) and (:patientId is null or a.patientId = :patientId) order by a.screenDate desc",
  )
  fun search(
    @Param("hid") hid: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<AntibodyScreen>
}

interface HemovigilanceReportRepository : JpaRepository<HemovigilanceReport, UUID> {
  @Query("select h from HemovigilanceReport h where (:hid is null or h.hospitalId = :hid) order by h.reportDate desc, h.createdAt desc")
  fun findAllForHospital(
    @Param("hid") hid: UUID?,
  ): List<HemovigilanceReport>

  fun findByReactionId(reactionId: UUID): List<HemovigilanceReport>
}
