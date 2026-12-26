package com.squamed.core.emergproto.repository

import com.squamed.core.emergproto.domain.EmergProtoAntivenomRecord
import com.squamed.core.emergproto.domain.EmergProtoCase
import com.squamed.core.emergproto.domain.EmergProtoDisasterActivation
import com.squamed.core.emergproto.domain.EmergProtoMlcRecord
import com.squamed.core.emergproto.domain.EmergProtoObservationChart
import com.squamed.core.emergproto.domain.EmergProtoStepLog
import com.squamed.core.emergproto.domain.EmergProtoTriageRecord
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface EmergProtoCaseRepository : JpaRepository<EmergProtoCase, UUID> {
  fun findByHospitalIdOrderByStartedAtDesc(hospitalId: UUID): List<EmergProtoCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergProtoCase?
}

interface EmergProtoStepLogRepository : JpaRepository<EmergProtoStepLog, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EmergProtoStepLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergProtoStepLog?
}

interface EmergProtoAntivenomRepository : JpaRepository<EmergProtoAntivenomRecord, UUID> {
  fun findByHospitalIdOrderByAdministeredAtDesc(hospitalId: UUID): List<EmergProtoAntivenomRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergProtoAntivenomRecord?
}

interface EmergProtoTriageRepository : JpaRepository<EmergProtoTriageRecord, UUID> {
  fun findByHospitalIdOrderByTriagedAtDesc(hospitalId: UUID): List<EmergProtoTriageRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergProtoTriageRecord?
}

interface EmergProtoObservationRepository : JpaRepository<EmergProtoObservationChart, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<EmergProtoObservationChart>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergProtoObservationChart?
}

interface EmergProtoDisasterRepository : JpaRepository<EmergProtoDisasterActivation, UUID> {
  fun findByHospitalIdOrderByDeclaredAtDesc(hospitalId: UUID): List<EmergProtoDisasterActivation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergProtoDisasterActivation?
}

interface EmergProtoMlcRepository : JpaRepository<EmergProtoMlcRecord, UUID> {
  fun findByHospitalIdOrderByReportedAtDesc(hospitalId: UUID): List<EmergProtoMlcRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergProtoMlcRecord?
}
