package com.squamed.core.edflow.repository

import com.squamed.core.edflow.domain.EdFlowAssessment
import com.squamed.core.edflow.domain.EdFlowBoardEntry
import com.squamed.core.edflow.domain.EdFlowCrashCartItem
import com.squamed.core.edflow.domain.EdFlowDispositionAction
import com.squamed.core.edflow.domain.EdFlowEmsHandover
import com.squamed.core.edflow.domain.EdFlowMlcDetail
import com.squamed.core.edflow.domain.EdFlowOrder
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface EdFlowBoardEntryRepository : JpaRepository<EdFlowBoardEntry, UUID> {
  fun findByHospitalIdOrderByArrivedAtAsc(hospitalId: UUID): List<EdFlowBoardEntry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EdFlowBoardEntry?
}

interface EdFlowAssessmentRepository : JpaRepository<EdFlowAssessment, UUID> {
  fun findByHospitalIdOrderByAssessedAtDesc(hospitalId: UUID): List<EdFlowAssessment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EdFlowAssessment?
}

interface EdFlowOrderRepository : JpaRepository<EdFlowOrder, UUID> {
  fun findByHospitalIdOrderByOrderedAtDesc(hospitalId: UUID): List<EdFlowOrder>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EdFlowOrder?
}

interface EdFlowDispositionActionRepository : JpaRepository<EdFlowDispositionAction, UUID> {
  fun findByHospitalIdOrderByDecidedAtDesc(hospitalId: UUID): List<EdFlowDispositionAction>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EdFlowDispositionAction?
}

interface EdFlowCrashCartItemRepository : JpaRepository<EdFlowCrashCartItem, UUID> {
  fun findByHospitalIdOrderByCheckedAtDesc(hospitalId: UUID): List<EdFlowCrashCartItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EdFlowCrashCartItem?
}

interface EdFlowMlcDetailRepository : JpaRepository<EdFlowMlcDetail, UUID> {
  fun findByHospitalIdOrderByReportedAtDesc(hospitalId: UUID): List<EdFlowMlcDetail>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EdFlowMlcDetail?
}

interface EdFlowEmsHandoverRepository : JpaRepository<EdFlowEmsHandover, UUID> {
  fun findByHospitalIdOrderByHandoverAtDesc(hospitalId: UUID): List<EdFlowEmsHandover>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EdFlowEmsHandover?
}
