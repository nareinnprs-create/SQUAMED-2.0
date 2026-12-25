package com.squamed.core.transfusion.repository

import com.squamed.core.transfusion.domain.ComponentUnit
import com.squamed.core.transfusion.domain.CrossmatchRequest
import com.squamed.core.transfusion.domain.Donation
import com.squamed.core.transfusion.domain.Donor
import com.squamed.core.transfusion.domain.HemovigilanceReaction
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface DonorRepository : JpaRepository<Donor, UUID> {
  @Query(
    "select d from Donor d where (:hid is null or d.hospitalId = :hid) " +
      "and (:status is null or d.status = :status) and (:bloodGroup is null or d.bloodGroup = :bloodGroup) " +
      "order by d.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String?,
    @Param("bloodGroup") bloodGroup: String?,
  ): List<Donor>

  fun findTopByHospitalIdAndDonorCodeStartingWithOrderByDonorCodeDesc(
    hospitalId: UUID,
    prefix: String,
  ): Donor?
}

interface DonationRepository : JpaRepository<Donation, UUID> {
  @Query(
    "select d from Donation d where (:hid is null or d.hospitalId = :hid) " +
      "and (:status is null or d.status = :status) and (:componentType is null or d.componentType = :componentType) " +
      "order by d.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String?,
    @Param("componentType") componentType: String?,
  ): List<Donation>

  fun findTopByHospitalIdAndDonationNumberStartingWithOrderByDonationNumberDesc(
    hospitalId: UUID,
    prefix: String,
  ): Donation?
}

interface ComponentUnitRepository : JpaRepository<ComponentUnit, UUID> {
  @Query(
    "select c from ComponentUnit c where (:hid is null or c.hospitalId = :hid) " +
      "and (:status is null or c.status = :status) and (:bloodGroup is null or c.bloodGroup = :bloodGroup) " +
      "and (:componentType is null or c.componentType = :componentType) order by c.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String?,
    @Param("bloodGroup") bloodGroup: String?,
    @Param("componentType") componentType: String?,
  ): List<ComponentUnit>

  fun findTopByHospitalIdAndUnitNumberStartingWithOrderByUnitNumberDesc(
    hospitalId: UUID,
    prefix: String,
  ): ComponentUnit?
}

interface CrossmatchRequestRepository : JpaRepository<CrossmatchRequest, UUID> {
  @Query(
    "select c from CrossmatchRequest c where (:hid is null or c.hospitalId = :hid) " +
      "and (:status is null or c.status = :status) and (:patientId is null or c.patientId = :patientId) " +
      "order by c.requestedAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
  ): List<CrossmatchRequest>
}

interface HemovigilanceReactionRepository : JpaRepository<HemovigilanceReaction, UUID> {
  @Query(
    "select r from HemovigilanceReaction r where (:hid is null or r.hospitalId = :hid) " +
      "and (:status is null or r.status = :status) and (:patientId is null or r.patientId = :patientId) " +
      "order by r.reportedAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
  ): List<HemovigilanceReaction>
}
