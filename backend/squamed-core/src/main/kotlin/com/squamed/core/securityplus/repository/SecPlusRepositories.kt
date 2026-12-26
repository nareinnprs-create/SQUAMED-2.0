package com.squamed.core.securityplus.repository

import com.squamed.core.securityplus.domain.SecPlusBreachNotification
import com.squamed.core.securityplus.domain.SecPlusChaosExperiment
import com.squamed.core.securityplus.domain.SecPlusImmutableBackup
import com.squamed.core.securityplus.domain.SecPlusIncidentResponseCase
import com.squamed.core.securityplus.domain.SecPlusKeyCustodyRecord
import com.squamed.core.securityplus.domain.SecPlusLoadTestRun
import com.squamed.core.securityplus.domain.SecPlusPamCredential
import com.squamed.core.securityplus.domain.SecPlusRestoreDrill
import com.squamed.core.securityplus.domain.SecPlusSbomComponent
import com.squamed.core.securityplus.domain.SecPlusSiemEvent
import com.squamed.core.securityplus.domain.SecPlusSocIncident
import com.squamed.core.securityplus.domain.SecPlusVaptEngagement
import com.squamed.core.securityplus.domain.SecPlusWafRule
import com.squamed.core.securityplus.domain.SecPlusZeroTrustPolicy
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SecPlusZeroTrustPolicyRepository : JpaRepository<SecPlusZeroTrustPolicy, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecPlusZeroTrustPolicy>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusZeroTrustPolicy?
}

interface SecPlusSiemEventRepository : JpaRepository<SecPlusSiemEvent, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<SecPlusSiemEvent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusSiemEvent?
}

interface SecPlusSocIncidentRepository : JpaRepository<SecPlusSocIncident, UUID> {
  fun findByHospitalIdOrderByOpenedAtDesc(hospitalId: UUID): List<SecPlusSocIncident>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusSocIncident?
}

interface SecPlusWafRuleRepository : JpaRepository<SecPlusWafRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecPlusWafRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusWafRule?
}

interface SecPlusPamCredentialRepository : JpaRepository<SecPlusPamCredential, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecPlusPamCredential>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusPamCredential?
}

interface SecPlusImmutableBackupRepository : JpaRepository<SecPlusImmutableBackup, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecPlusImmutableBackup>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusImmutableBackup?
}

interface SecPlusRestoreDrillRepository : JpaRepository<SecPlusRestoreDrill, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecPlusRestoreDrill>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusRestoreDrill?
}

interface SecPlusLoadTestRunRepository : JpaRepository<SecPlusLoadTestRun, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecPlusLoadTestRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusLoadTestRun?
}

interface SecPlusChaosExperimentRepository : JpaRepository<SecPlusChaosExperiment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecPlusChaosExperiment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusChaosExperiment?
}

interface SecPlusIncidentResponseCaseRepository : JpaRepository<SecPlusIncidentResponseCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecPlusIncidentResponseCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusIncidentResponseCase?
}

interface SecPlusBreachNotificationRepository : JpaRepository<SecPlusBreachNotification, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecPlusBreachNotification>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusBreachNotification?
}

interface SecPlusVaptEngagementRepository : JpaRepository<SecPlusVaptEngagement, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecPlusVaptEngagement>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusVaptEngagement?
}

interface SecPlusSbomComponentRepository : JpaRepository<SecPlusSbomComponent, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecPlusSbomComponent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusSbomComponent?
}

interface SecPlusKeyCustodyRecordRepository : JpaRepository<SecPlusKeyCustodyRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SecPlusKeyCustodyRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SecPlusKeyCustodyRecord?
}
