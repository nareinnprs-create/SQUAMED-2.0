package com.squamed.core.dialysisplus.repository

import com.squamed.core.dialysisplus.domain.DialysisPlusAnemiaProtocol
import com.squamed.core.dialysisplus.domain.DialysisPlusDialyzerReuse
import com.squamed.core.dialysisplus.domain.DialysisPlusHepatitisIsolation
import com.squamed.core.dialysisplus.domain.DialysisPlusHomeDialysisVisit
import com.squamed.core.dialysisplus.domain.DialysisPlusPeritonealDialysis
import com.squamed.core.dialysisplus.domain.DialysisPlusPmndpClaim
import com.squamed.core.dialysisplus.domain.DialysisPlusVascularAccess
import com.squamed.core.dialysisplus.domain.DialysisPlusWaterQualityLog
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DialysisPlusPmndpClaimRepository : JpaRepository<DialysisPlusPmndpClaim, UUID> {
  fun findByHospitalIdOrderBySessionDateDesc(hospitalId: UUID): List<DialysisPlusPmndpClaim>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DialysisPlusPmndpClaim?
}

interface DialysisPlusDialyzerReuseRepository : JpaRepository<DialysisPlusDialyzerReuse, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DialysisPlusDialyzerReuse>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DialysisPlusDialyzerReuse?
}

interface DialysisPlusWaterQualityLogRepository : JpaRepository<DialysisPlusWaterQualityLog, UUID> {
  fun findByHospitalIdOrderByTestedAtDesc(hospitalId: UUID): List<DialysisPlusWaterQualityLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DialysisPlusWaterQualityLog?
}

interface DialysisPlusHepatitisIsolationRepository : JpaRepository<DialysisPlusHepatitisIsolation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DialysisPlusHepatitisIsolation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DialysisPlusHepatitisIsolation?
}

interface DialysisPlusVascularAccessRepository : JpaRepository<DialysisPlusVascularAccess, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DialysisPlusVascularAccess>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DialysisPlusVascularAccess?
}

interface DialysisPlusAnemiaProtocolRepository : JpaRepository<DialysisPlusAnemiaProtocol, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DialysisPlusAnemiaProtocol>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DialysisPlusAnemiaProtocol?
}

interface DialysisPlusPeritonealDialysisRepository : JpaRepository<DialysisPlusPeritonealDialysis, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DialysisPlusPeritonealDialysis>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DialysisPlusPeritonealDialysis?
}

interface DialysisPlusHomeDialysisVisitRepository : JpaRepository<DialysisPlusHomeDialysisVisit, UUID> {
  fun findByHospitalIdOrderByVisitDateDesc(hospitalId: UUID): List<DialysisPlusHomeDialysisVisit>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DialysisPlusHomeDialysisVisit?
}
