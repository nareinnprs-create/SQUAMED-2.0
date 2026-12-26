package com.squamed.core.icuops.repository

import com.squamed.core.icuops.domain.IcuOpsCodeBlueEvent
import com.squamed.core.icuops.domain.IcuOpsDeviceTelemetry
import com.squamed.core.icuops.domain.IcuOpsHduFlowSheet
import com.squamed.core.icuops.domain.IcuOpsInfusionPump
import com.squamed.core.icuops.domain.IcuOpsNewsMewsScore
import com.squamed.core.icuops.domain.IcuOpsTeleIcuConsult
import com.squamed.core.icuops.domain.IcuOpsVentWeaning
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface IcuOpsHduFlowSheetRepository : JpaRepository<IcuOpsHduFlowSheet, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<IcuOpsHduFlowSheet>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IcuOpsHduFlowSheet?
}

interface IcuOpsVentWeaningRepository : JpaRepository<IcuOpsVentWeaning, UUID> {
  fun findByHospitalIdOrderByAssessedAtDesc(hospitalId: UUID): List<IcuOpsVentWeaning>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IcuOpsVentWeaning?
}

interface IcuOpsInfusionPumpRepository : JpaRepository<IcuOpsInfusionPump, UUID> {
  fun findByHospitalIdOrderByStartedAtDesc(hospitalId: UUID): List<IcuOpsInfusionPump>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IcuOpsInfusionPump?
}

interface IcuOpsNewsMewsScoreRepository : JpaRepository<IcuOpsNewsMewsScore, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<IcuOpsNewsMewsScore>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IcuOpsNewsMewsScore?
}

interface IcuOpsCodeBlueEventRepository : JpaRepository<IcuOpsCodeBlueEvent, UUID> {
  fun findByHospitalIdOrderByCalledAtDesc(hospitalId: UUID): List<IcuOpsCodeBlueEvent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IcuOpsCodeBlueEvent?
}

interface IcuOpsTeleIcuConsultRepository : JpaRepository<IcuOpsTeleIcuConsult, UUID> {
  fun findByHospitalIdOrderByRequestedAtDesc(hospitalId: UUID): List<IcuOpsTeleIcuConsult>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IcuOpsTeleIcuConsult?
}

interface IcuOpsDeviceTelemetryRepository : JpaRepository<IcuOpsDeviceTelemetry, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<IcuOpsDeviceTelemetry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IcuOpsDeviceTelemetry?
}
