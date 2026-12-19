package com.squamed.core.clinicalsafety.repository

import com.squamed.core.clinicalsafety.domain.ClinicalSafetyAudit
import com.squamed.core.clinicalsafety.domain.CriticalResultEscalation
import com.squamed.core.clinicalsafety.domain.OrderSetItem
import com.squamed.core.clinicalsafety.domain.OrderSetTemplate
import com.squamed.core.clinicalsafety.domain.PathwayTemplate
import com.squamed.core.clinicalsafety.domain.PatientHistoryEntry
import com.squamed.core.clinicalsafety.domain.ProblemListEntry
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface ProblemListRepository : JpaRepository<ProblemListEntry, UUID> {
  @Query(
    "select p from ProblemListEntry p where p.patientId = :patientId and (:hid is null or p.hospitalId = :hid) order by p.recordedAt desc",
  )
  fun listForPatient(
    @Param("patientId") patientId: UUID,
    @Param("hid") hid: UUID?,
  ): List<ProblemListEntry>
}

interface PatientHistoryEntryRepository : JpaRepository<PatientHistoryEntry, UUID> {
  @Query(
    "select h from PatientHistoryEntry h where h.patientId = :patientId and (:hid is null or h.hospitalId = :hid) order by h.recordedAt desc",
  )
  fun listForPatient(
    @Param("patientId") patientId: UUID,
    @Param("hid") hid: UUID?,
  ): List<PatientHistoryEntry>
}

interface OrderSetTemplateRepository : JpaRepository<OrderSetTemplate, UUID> {
  @Query(
    "select t from OrderSetTemplate t where t.isActive = true and (t.hospitalId is null or t.hospitalId = :hid) order by t.name asc",
  )
  fun listActive(
    @Param("hid") hid: UUID?,
  ): List<OrderSetTemplate>
}

interface OrderSetItemRepository : JpaRepository<OrderSetItem, UUID> {
  fun findByTemplateIdOrderBySortOrderAsc(templateId: UUID): List<OrderSetItem>
}

interface PathwayTemplateRepository : JpaRepository<PathwayTemplate, UUID> {
  @Query(
    "select p from PathwayTemplate p where p.isActive = true and (p.hospitalId is null or p.hospitalId = :hid) order by p.name asc",
  )
  fun listActive(
    @Param("hid") hid: UUID?,
  ): List<PathwayTemplate>
}

interface ClinicalSafetyAuditRepository : JpaRepository<ClinicalSafetyAudit, UUID> {
  @Query(
    "select a from ClinicalSafetyAudit a where (:hid is null or a.hospitalId = :hid) order by a.createdAt desc",
  )
  fun listForHospital(
    @Param("hid") hid: UUID?,
  ): List<ClinicalSafetyAudit>
}

interface CriticalResultEscalationRepository : JpaRepository<CriticalResultEscalation, UUID> {
  fun findByCriticalResultIdOrderByOccurredAtDesc(criticalResultId: UUID): List<CriticalResultEscalation>

  @Query(
    "select e from CriticalResultEscalation e where e.hospitalId = :hid order by e.occurredAt desc",
  )
  fun listForHospital(
    @Param("hid") hid: UUID,
  ): List<CriticalResultEscalation>
}
