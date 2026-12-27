package com.squamed.core.frontdeskflow.repository

import com.squamed.core.frontdeskflow.domain.FrontDeskFlowAdvanceCollection
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowCounterPrintJob
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowCounterSession
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowPatientSearchLog
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowRegistrationDraft
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowTokenIssue
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface FrontDeskFlowCounterSessionRepository : JpaRepository<FrontDeskFlowCounterSession, UUID> {
  fun findByHospitalIdOrderByOpenedAtDesc(hospitalId: UUID): List<FrontDeskFlowCounterSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FrontDeskFlowCounterSession?
}

interface FrontDeskFlowPatientSearchLogRepository : JpaRepository<FrontDeskFlowPatientSearchLog, UUID> {
  fun findByHospitalIdOrderBySearchedAtDesc(hospitalId: UUID): List<FrontDeskFlowPatientSearchLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FrontDeskFlowPatientSearchLog?
}

interface FrontDeskFlowRegistrationDraftRepository : JpaRepository<FrontDeskFlowRegistrationDraft, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FrontDeskFlowRegistrationDraft>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FrontDeskFlowRegistrationDraft?
}

interface FrontDeskFlowTokenIssueRepository : JpaRepository<FrontDeskFlowTokenIssue, UUID> {
  fun findByHospitalIdOrderByIssuedAtDesc(hospitalId: UUID): List<FrontDeskFlowTokenIssue>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FrontDeskFlowTokenIssue?
}

interface FrontDeskFlowAdvanceCollectionRepository : JpaRepository<FrontDeskFlowAdvanceCollection, UUID> {
  fun findByHospitalIdOrderByCollectedAtDesc(hospitalId: UUID): List<FrontDeskFlowAdvanceCollection>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FrontDeskFlowAdvanceCollection?
}

interface FrontDeskFlowCounterPrintJobRepository : JpaRepository<FrontDeskFlowCounterPrintJob, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FrontDeskFlowCounterPrintJob>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FrontDeskFlowCounterPrintJob?
}
