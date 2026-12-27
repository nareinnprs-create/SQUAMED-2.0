package com.squamed.core.ipdflow.repository

import com.squamed.core.ipdflow.domain.IpdFlowAdmissionCase
import com.squamed.core.ipdflow.domain.IpdFlowBedTransferEvent
import com.squamed.core.ipdflow.domain.IpdFlowDischargeWorkflow
import com.squamed.core.ipdflow.domain.IpdFlowEmarDose
import com.squamed.core.ipdflow.domain.IpdFlowNursingTaskItem
import com.squamed.core.ipdflow.domain.IpdFlowWardRoundNote
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface IpdFlowAdmissionCaseRepository : JpaRepository<IpdFlowAdmissionCase, UUID> {
  fun findByHospitalIdOrderByAdmittedAtDesc(hospitalId: UUID): List<IpdFlowAdmissionCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IpdFlowAdmissionCase?
}

interface IpdFlowNursingTaskItemRepository : JpaRepository<IpdFlowNursingTaskItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<IpdFlowNursingTaskItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IpdFlowNursingTaskItem?
}

interface IpdFlowEmarDoseRepository : JpaRepository<IpdFlowEmarDose, UUID> {
  fun findByHospitalIdOrderByDueAtAsc(hospitalId: UUID): List<IpdFlowEmarDose>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IpdFlowEmarDose?
}

interface IpdFlowDischargeWorkflowRepository : JpaRepository<IpdFlowDischargeWorkflow, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<IpdFlowDischargeWorkflow>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IpdFlowDischargeWorkflow?
}

interface IpdFlowBedTransferEventRepository : JpaRepository<IpdFlowBedTransferEvent, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<IpdFlowBedTransferEvent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IpdFlowBedTransferEvent?
}

interface IpdFlowWardRoundNoteRepository : JpaRepository<IpdFlowWardRoundNote, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<IpdFlowWardRoundNote>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IpdFlowWardRoundNote?
}
