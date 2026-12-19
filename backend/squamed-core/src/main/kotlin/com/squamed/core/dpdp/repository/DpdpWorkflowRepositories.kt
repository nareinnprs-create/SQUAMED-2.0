package com.squamed.core.dpdp.repository

import com.squamed.core.dpdp.service.DpdpBreach
import com.squamed.core.dpdp.service.DpdpDpia
import com.squamed.core.dpdp.service.DpdpNotice
import com.squamed.core.dpdp.service.DpdpNoticeAcknowledgement
import com.squamed.core.dpdp.service.DpdpRetentionRule
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DpdpNoticeRepository : JpaRepository<DpdpNotice, UUID> {
  fun findByHospitalIdOrderByCodeAscNoticeVersionDesc(hospitalId: UUID): List<DpdpNotice>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DpdpNotice?
}

interface DpdpNoticeAcknowledgementRepository : JpaRepository<DpdpNoticeAcknowledgement, UUID> {
  fun findByHospitalIdOrderByAcknowledgedAtDesc(hospitalId: UUID): List<DpdpNoticeAcknowledgement>

  fun findByHospitalIdAndPatientIdOrderByAcknowledgedAtDesc(
    hospitalId: UUID,
    patientId: UUID,
  ): List<DpdpNoticeAcknowledgement>
}

interface DpdpBreachRepository : JpaRepository<DpdpBreach, UUID> {
  fun findByHospitalIdOrderByDiscoveredAtDesc(hospitalId: UUID): List<DpdpBreach>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DpdpBreach?
}

interface DpdpRetentionRuleRepository : JpaRepository<DpdpRetentionRule, UUID> {
  fun findByHospitalIdOrderByRecordTypeAsc(hospitalId: UUID): List<DpdpRetentionRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DpdpRetentionRule?
}

interface DpdpDpiaRepository : JpaRepository<DpdpDpia, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DpdpDpia>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DpdpDpia?
}
