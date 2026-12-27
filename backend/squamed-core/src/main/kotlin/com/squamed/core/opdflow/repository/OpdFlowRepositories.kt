package com.squamed.core.opdflow.repository

import com.squamed.core.opdflow.domain.OpdFollowup
import com.squamed.core.opdflow.domain.OpdNote
import com.squamed.core.opdflow.domain.OpdOrder
import com.squamed.core.opdflow.domain.OpdPrescription
import com.squamed.core.opdflow.domain.OpdResultLink
import com.squamed.core.opdflow.domain.OpdVisit
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface OpdVisitRepository : JpaRepository<OpdVisit, UUID> {
  fun findByHospitalIdOrderByVisitDateDescCreatedAtDesc(hospitalId: UUID): List<OpdVisit>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpdVisit?
}

interface OpdNoteRepository : JpaRepository<OpdNote, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OpdNote>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpdNote?
}

interface OpdOrderRepository : JpaRepository<OpdOrder, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OpdOrder>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpdOrder?
}

interface OpdResultLinkRepository : JpaRepository<OpdResultLink, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OpdResultLink>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpdResultLink?
}

interface OpdPrescriptionRepository : JpaRepository<OpdPrescription, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OpdPrescription>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpdPrescription?
}

interface OpdFollowupRepository : JpaRepository<OpdFollowup, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OpdFollowup>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OpdFollowup?
}
