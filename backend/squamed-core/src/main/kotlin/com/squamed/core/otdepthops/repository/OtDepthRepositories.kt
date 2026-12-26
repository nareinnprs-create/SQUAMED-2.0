package com.squamed.core.otdepthops.repository

import com.squamed.core.otdepthops.domain.OtDepthAnesthesiaRecord
import com.squamed.core.otdepthops.domain.OtDepthCssdInstrumentCycle
import com.squamed.core.otdepthops.domain.OtDepthImplantTrace
import com.squamed.core.otdepthops.domain.OtDepthPacAssessment
import com.squamed.core.otdepthops.domain.OtDepthPacuRecord
import com.squamed.core.otdepthops.domain.OtDepthSchedule
import com.squamed.core.otdepthops.domain.OtDepthWhoChecklist
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface OtDepthScheduleRepository : JpaRepository<OtDepthSchedule, UUID> {
  fun findByHospitalIdOrderByScheduledStartDesc(hospitalId: UUID): List<OtDepthSchedule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtDepthSchedule?
}

interface OtDepthPacAssessmentRepository : JpaRepository<OtDepthPacAssessment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OtDepthPacAssessment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtDepthPacAssessment?
}

interface OtDepthWhoChecklistRepository : JpaRepository<OtDepthWhoChecklist, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OtDepthWhoChecklist>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtDepthWhoChecklist?
}

interface OtDepthAnesthesiaRecordRepository : JpaRepository<OtDepthAnesthesiaRecord, UUID> {
  fun findByHospitalIdOrderByStartedAtDesc(hospitalId: UUID): List<OtDepthAnesthesiaRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtDepthAnesthesiaRecord?
}

interface OtDepthPacuRecordRepository : JpaRepository<OtDepthPacuRecord, UUID> {
  fun findByHospitalIdOrderByAdmittedAtDesc(hospitalId: UUID): List<OtDepthPacuRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtDepthPacuRecord?
}

interface OtDepthImplantTraceRepository : JpaRepository<OtDepthImplantTrace, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OtDepthImplantTrace>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtDepthImplantTrace?
}

interface OtDepthCssdInstrumentCycleRepository : JpaRepository<OtDepthCssdInstrumentCycle, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OtDepthCssdInstrumentCycle>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtDepthCssdInstrumentCycle?
}
