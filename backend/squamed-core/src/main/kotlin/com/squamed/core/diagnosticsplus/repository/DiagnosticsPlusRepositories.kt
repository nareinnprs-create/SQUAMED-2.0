package com.squamed.core.diagnosticsplus.repository

import com.squamed.core.diagnosticsplus.domain.DiagPlusContrastConsent
import com.squamed.core.diagnosticsplus.domain.DiagPlusDicomStudyLink
import com.squamed.core.diagnosticsplus.domain.DiagPlusHistopathCase
import com.squamed.core.diagnosticsplus.domain.DiagPlusMicroCulture
import com.squamed.core.diagnosticsplus.domain.DiagPlusMolecularTest
import com.squamed.core.diagnosticsplus.domain.DiagPlusPhlebotomyRound
import com.squamed.core.diagnosticsplus.domain.DiagPlusRadiationDoseRecord
import com.squamed.core.diagnosticsplus.domain.DiagPlusTeleradiologyCase
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DiagPlusHistopathCaseRepository : JpaRepository<DiagPlusHistopathCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DiagPlusHistopathCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DiagPlusHistopathCase?
}

interface DiagPlusMicroCultureRepository : JpaRepository<DiagPlusMicroCulture, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DiagPlusMicroCulture>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DiagPlusMicroCulture?
}

interface DiagPlusMolecularTestRepository : JpaRepository<DiagPlusMolecularTest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DiagPlusMolecularTest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DiagPlusMolecularTest?
}

interface DiagPlusPhlebotomyRoundRepository : JpaRepository<DiagPlusPhlebotomyRound, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DiagPlusPhlebotomyRound>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DiagPlusPhlebotomyRound?
}

interface DiagPlusTeleradiologyCaseRepository : JpaRepository<DiagPlusTeleradiologyCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DiagPlusTeleradiologyCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DiagPlusTeleradiologyCase?
}

interface DiagPlusRadiationDoseRecordRepository : JpaRepository<DiagPlusRadiationDoseRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DiagPlusRadiationDoseRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DiagPlusRadiationDoseRecord?
}

interface DiagPlusContrastConsentRepository : JpaRepository<DiagPlusContrastConsent, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DiagPlusContrastConsent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DiagPlusContrastConsent?
}

interface DiagPlusDicomStudyLinkRepository : JpaRepository<DiagPlusDicomStudyLink, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DiagPlusDicomStudyLink>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DiagPlusDicomStudyLink?
}
