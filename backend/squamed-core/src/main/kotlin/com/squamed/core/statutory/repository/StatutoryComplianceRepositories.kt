package com.squamed.core.statutory.repository

import com.squamed.core.statutory.domain.BmwBin
import com.squamed.core.statutory.domain.BmwCollection
import com.squamed.core.statutory.domain.BmwManifest
import com.squamed.core.statutory.domain.BmwTransport
import com.squamed.core.statutory.domain.StatutoryLicence
import com.squamed.core.statutory.domain.StatutoryLicenceAlert
import com.squamed.core.statutory.domain.StatutoryPortalSubmission
import com.squamed.core.statutory.domain.TransplantCoordinator
import com.squamed.core.statutory.domain.TransplantLicence
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface StatutoryPortalSubmissionRepository : JpaRepository<StatutoryPortalSubmission, UUID> {
  fun findByHospitalIdOrderBySubmittedAtDesc(hospitalId: UUID): List<StatutoryPortalSubmission>

  fun findByHospitalIdAndRegisterTypeOrderBySubmittedAtDesc(
    hospitalId: UUID,
    registerType: String,
  ): List<StatutoryPortalSubmission>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StatutoryPortalSubmission?
}

interface StatutoryLicenceRepository : JpaRepository<StatutoryLicence, UUID> {
  fun findByHospitalIdOrderByValidUntilAsc(hospitalId: UUID): List<StatutoryLicence>

  fun findByHospitalIdAndLicenceTypeOrderByValidUntilAsc(
    hospitalId: UUID,
    licenceType: String,
  ): List<StatutoryLicence>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StatutoryLicence?

  fun findAllByStatus(status: String): List<StatutoryLicence>
}

interface StatutoryLicenceAlertRepository : JpaRepository<StatutoryLicenceAlert, UUID> {
  fun findByHospitalIdOrderByDueOnAsc(hospitalId: UUID): List<StatutoryLicenceAlert>

  fun findByHospitalIdAndAcknowledgedFalseOrderByDueOnAsc(hospitalId: UUID): List<StatutoryLicenceAlert>

  fun findByHospitalIdAndLicenceIdAndAlertTypeAndDueOn(
    hospitalId: UUID,
    licenceId: UUID,
    alertType: String,
    dueOn: java.time.LocalDate?,
  ): StatutoryLicenceAlert?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StatutoryLicenceAlert?
}

interface TransplantLicenceRepository : JpaRepository<TransplantLicence, UUID> {
  fun findByHospitalIdOrderByValidUntilAsc(hospitalId: UUID): List<TransplantLicence>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TransplantLicence?
}

interface TransplantCoordinatorRepository : JpaRepository<TransplantCoordinator, UUID> {
  fun findByHospitalIdOrderByFullNameAsc(hospitalId: UUID): List<TransplantCoordinator>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): TransplantCoordinator?
}

interface BmwBinRepository : JpaRepository<BmwBin, UUID> {
  fun findByHospitalIdOrderByDepartmentAscBinCodeAsc(hospitalId: UUID): List<BmwBin>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BmwBin?

  fun findByHospitalIdAndBinCode(
    hospitalId: UUID,
    binCode: String,
  ): BmwBin?
}

interface BmwManifestRepository : JpaRepository<BmwManifest, UUID> {
  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<BmwManifest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BmwManifest?

  fun findByHospitalIdAndManifestNumber(
    hospitalId: UUID,
    manifestNumber: String,
  ): BmwManifest?
}

interface BmwCollectionRepository : JpaRepository<BmwCollection, UUID> {
  fun findByHospitalIdOrderByCollectedAtDesc(hospitalId: UUID): List<BmwCollection>

  fun findByHospitalIdAndManifestIdOrderByCollectedAtAsc(
    hospitalId: UUID,
    manifestId: UUID,
  ): List<BmwCollection>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BmwCollection?
}

interface BmwTransportRepository : JpaRepository<BmwTransport, UUID> {
  fun findByHospitalIdOrderByStartedAtDesc(hospitalId: UUID): List<BmwTransport>

  fun findByHospitalIdAndManifestIdOrderByStartedAtDesc(
    hospitalId: UUID,
    manifestId: UUID,
  ): List<BmwTransport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BmwTransport?
}
