package com.squamed.core.programsplus.repository

import com.squamed.core.programsplus.domain.ProgPlusAefiRecord
import com.squamed.core.programsplus.domain.ProgPlusHepatitisCase
import com.squamed.core.programsplus.domain.ProgPlusHivIctcRecord
import com.squamed.core.programsplus.domain.ProgPlusHwcVisit
import com.squamed.core.programsplus.domain.ProgPlusNikshaySubmission
import com.squamed.core.programsplus.domain.ProgPlusNppcdScreening
import com.squamed.core.programsplus.domain.ProgPlusOutbreakAlert
import com.squamed.core.programsplus.domain.ProgPlusRabiesCase
import com.squamed.core.programsplus.domain.ProgPlusRareDiseaseCase
import com.squamed.core.programsplus.domain.ProgPlusStiCase
import com.squamed.core.programsplus.domain.ProgPlusTelemanasFollowup
import com.squamed.core.programsplus.domain.ProgPlusVectorBorneCase
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ProgPlusHivIctcRepository : JpaRepository<ProgPlusHivIctcRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ProgPlusHivIctcRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProgPlusHivIctcRecord?
}

interface ProgPlusVectorBorneRepository : JpaRepository<ProgPlusVectorBorneCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ProgPlusVectorBorneCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProgPlusVectorBorneCase?
}

interface ProgPlusRabiesRepository : JpaRepository<ProgPlusRabiesCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ProgPlusRabiesCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProgPlusRabiesCase?
}

interface ProgPlusHepatitisRepository : JpaRepository<ProgPlusHepatitisCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ProgPlusHepatitisCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProgPlusHepatitisCase?
}

interface ProgPlusStiRepository : JpaRepository<ProgPlusStiCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ProgPlusStiCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProgPlusStiCase?
}

interface ProgPlusAefiRepository : JpaRepository<ProgPlusAefiRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ProgPlusAefiRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProgPlusAefiRecord?
}

interface ProgPlusNppcdRepository : JpaRepository<ProgPlusNppcdScreening, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ProgPlusNppcdScreening>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProgPlusNppcdScreening?
}

interface ProgPlusRareDiseaseRepository : JpaRepository<ProgPlusRareDiseaseCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ProgPlusRareDiseaseCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProgPlusRareDiseaseCase?
}

interface ProgPlusHwcVisitRepository : JpaRepository<ProgPlusHwcVisit, UUID> {
  fun findByHospitalIdOrderByVisitDateDesc(hospitalId: UUID): List<ProgPlusHwcVisit>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProgPlusHwcVisit?
}

interface ProgPlusNikshayRepository : JpaRepository<ProgPlusNikshaySubmission, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ProgPlusNikshaySubmission>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProgPlusNikshaySubmission?
}

interface ProgPlusTelemanasRepository : JpaRepository<ProgPlusTelemanasFollowup, UUID> {
  fun findByHospitalIdOrderByContactDateDesc(hospitalId: UUID): List<ProgPlusTelemanasFollowup>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProgPlusTelemanasFollowup?
}

interface ProgPlusOutbreakAlertRepository : JpaRepository<ProgPlusOutbreakAlert, UUID> {
  fun findByHospitalIdOrderByReportedAtDesc(hospitalId: UUID): List<ProgPlusOutbreakAlert>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProgPlusOutbreakAlert?
}
