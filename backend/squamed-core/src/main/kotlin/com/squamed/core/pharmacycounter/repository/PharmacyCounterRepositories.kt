package com.squamed.core.pharmacycounter.repository

import com.squamed.core.pharmacycounter.domain.PharmacyCounterBillLink
import com.squamed.core.pharmacycounter.domain.PharmacyCounterDispenseItem
import com.squamed.core.pharmacycounter.domain.PharmacyCounterFefoAllocation
import com.squamed.core.pharmacycounter.domain.PharmacyCounterLabelPrintJob
import com.squamed.core.pharmacycounter.domain.PharmacyCounterNdpsLog
import com.squamed.core.pharmacycounter.domain.PharmacyCounterQueueItem
import com.squamed.core.pharmacycounter.domain.PharmacyCounterSubstitutionPrompt
import com.squamed.core.pharmacycounter.domain.PharmacyCounterWardIndent
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PharmacyCounterQueueItemRepository : JpaRepository<PharmacyCounterQueueItem, UUID> {
  fun findByHospitalIdOrderByQueuedAtDesc(hospitalId: UUID): List<PharmacyCounterQueueItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyCounterQueueItem?
}

interface PharmacyCounterDispenseItemRepository : JpaRepository<PharmacyCounterDispenseItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PharmacyCounterDispenseItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyCounterDispenseItem?
}

interface PharmacyCounterFefoAllocationRepository : JpaRepository<PharmacyCounterFefoAllocation, UUID> {
  fun findByHospitalIdOrderByExpiryDateAsc(hospitalId: UUID): List<PharmacyCounterFefoAllocation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyCounterFefoAllocation?
}

interface PharmacyCounterSubstitutionPromptRepository : JpaRepository<PharmacyCounterSubstitutionPrompt, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PharmacyCounterSubstitutionPrompt>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyCounterSubstitutionPrompt?
}

interface PharmacyCounterLabelPrintJobRepository : JpaRepository<PharmacyCounterLabelPrintJob, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PharmacyCounterLabelPrintJob>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyCounterLabelPrintJob?
}

interface PharmacyCounterBillLinkRepository : JpaRepository<PharmacyCounterBillLink, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PharmacyCounterBillLink>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyCounterBillLink?
}

interface PharmacyCounterWardIndentRepository : JpaRepository<PharmacyCounterWardIndent, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PharmacyCounterWardIndent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyCounterWardIndent?
}

interface PharmacyCounterNdpsLogRepository : JpaRepository<PharmacyCounterNdpsLog, UUID> {
  fun findByHospitalIdOrderByDispensedAtDesc(hospitalId: UUID): List<PharmacyCounterNdpsLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyCounterNdpsLog?
}
