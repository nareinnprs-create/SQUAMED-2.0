package com.squamed.core.oncoplus.repository

import com.squamed.core.oncoplus.domain.OncoPlusBrainDeathCertification
import com.squamed.core.oncoplus.domain.OncoPlusCancerRegistrySubmission
import com.squamed.core.oncoplus.domain.OncoPlusCathPostRecovery
import com.squamed.core.oncoplus.domain.OncoPlusCathStemiCase
import com.squamed.core.oncoplus.domain.OncoPlusChemoCycle
import com.squamed.core.oncoplus.domain.OncoPlusClinicalTrialPatient
import com.squamed.core.oncoplus.domain.OncoPlusImmunosuppressionFollowup
import com.squamed.core.oncoplus.domain.OncoPlusNottoApproval
import com.squamed.core.oncoplus.domain.OncoPlusNuclearMedicineScan
import com.squamed.core.oncoplus.domain.OncoPlusNutritionPlan
import com.squamed.core.oncoplus.domain.OncoPlusRadiotherapyPlan
import com.squamed.core.oncoplus.domain.OncoPlusSurvivorshipFollowup
import com.squamed.core.oncoplus.domain.OncoPlusTransplantWorkup
import com.squamed.core.oncoplus.domain.OncoPlusTumourBoardCase
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface OncoPlusRadiotherapyPlanRepository : JpaRepository<OncoPlusRadiotherapyPlan, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OncoPlusRadiotherapyPlan>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusRadiotherapyPlan?
}

interface OncoPlusNuclearMedicineScanRepository : JpaRepository<OncoPlusNuclearMedicineScan, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OncoPlusNuclearMedicineScan>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusNuclearMedicineScan?
}

interface OncoPlusTumourBoardCaseRepository : JpaRepository<OncoPlusTumourBoardCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OncoPlusTumourBoardCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusTumourBoardCase?
}

interface OncoPlusCancerRegistrySubmissionRepository : JpaRepository<OncoPlusCancerRegistrySubmission, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OncoPlusCancerRegistrySubmission>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusCancerRegistrySubmission?
}

interface OncoPlusSurvivorshipFollowupRepository : JpaRepository<OncoPlusSurvivorshipFollowup, UUID> {
  fun findByHospitalIdOrderByVisitDateDesc(hospitalId: UUID): List<OncoPlusSurvivorshipFollowup>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusSurvivorshipFollowup?
}

interface OncoPlusClinicalTrialPatientRepository : JpaRepository<OncoPlusClinicalTrialPatient, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OncoPlusClinicalTrialPatient>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusClinicalTrialPatient?
}

interface OncoPlusNutritionPlanRepository : JpaRepository<OncoPlusNutritionPlan, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OncoPlusNutritionPlan>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusNutritionPlan?
}

interface OncoPlusChemoCycleRepository : JpaRepository<OncoPlusChemoCycle, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OncoPlusChemoCycle>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusChemoCycle?
}

interface OncoPlusTransplantWorkupRepository : JpaRepository<OncoPlusTransplantWorkup, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OncoPlusTransplantWorkup>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusTransplantWorkup?
}

interface OncoPlusNottoApprovalRepository : JpaRepository<OncoPlusNottoApproval, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OncoPlusNottoApproval>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusNottoApproval?
}

interface OncoPlusBrainDeathCertificationRepository : JpaRepository<OncoPlusBrainDeathCertification, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OncoPlusBrainDeathCertification>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusBrainDeathCertification?
}

interface OncoPlusImmunosuppressionFollowupRepository : JpaRepository<OncoPlusImmunosuppressionFollowup, UUID> {
  fun findByHospitalIdOrderByVisitDateDesc(hospitalId: UUID): List<OncoPlusImmunosuppressionFollowup>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusImmunosuppressionFollowup?
}

interface OncoPlusCathStemiCaseRepository : JpaRepository<OncoPlusCathStemiCase, UUID> {
  fun findByHospitalIdOrderByActivatedAtDesc(hospitalId: UUID): List<OncoPlusCathStemiCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusCathStemiCase?
}

interface OncoPlusCathPostRecoveryRepository : JpaRepository<OncoPlusCathPostRecovery, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OncoPlusCathPostRecovery>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OncoPlusCathPostRecovery?
}
