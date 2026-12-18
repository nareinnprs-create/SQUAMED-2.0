package com.squamed.core.oncology.repository

import com.squamed.core.oncology.domain.ChemoOrder
import com.squamed.core.oncology.domain.ChemoOrderDrug
import com.squamed.core.oncology.domain.DaycareAdmission
import com.squamed.core.oncology.domain.InfusionRecord
import com.squamed.core.oncology.domain.OncologyDiagnosis
import com.squamed.core.oncology.domain.OncologyFollowUp
import com.squamed.core.oncology.domain.PreChemoChecklist
import com.squamed.core.oncology.domain.SupportiveMedication
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface OncologyDiagnosisRepository : JpaRepository<OncologyDiagnosis, UUID> {
  @Query("select d from OncologyDiagnosis d where (:hid is null or d.hospitalId = :hid)")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<OncologyDiagnosis>
}

interface ChemoOrderRepository : JpaRepository<ChemoOrder, UUID> {
  @Query("select o from ChemoOrder o where (:hid is null or o.hospitalId = :hid)")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<ChemoOrder>
}

interface ChemoOrderDrugRepository : JpaRepository<ChemoOrderDrug, UUID> {
  fun findByOrderIdOrderByCreatedAtAsc(orderId: UUID): List<ChemoOrderDrug>
}

interface PreChemoChecklistRepository : JpaRepository<PreChemoChecklist, UUID> {
  fun findByOrderIdOrderByCreatedAtAsc(orderId: UUID): List<PreChemoChecklist>
}

interface DaycareAdmissionRepository : JpaRepository<DaycareAdmission, UUID> {
  @Query("select a from DaycareAdmission a where (:hid is null or a.hospitalId = :hid)")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<DaycareAdmission>
}

interface InfusionRecordRepository : JpaRepository<InfusionRecord, UUID> {
  @Query("select i from InfusionRecord i where (:hid is null or i.hospitalId = :hid)")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<InfusionRecord>
}

interface SupportiveMedicationRepository : JpaRepository<SupportiveMedication, UUID> {
  @Query("select m from SupportiveMedication m where (:hid is null or m.hospitalId = :hid)")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<SupportiveMedication>
}

interface OncologyFollowUpRepository : JpaRepository<OncologyFollowUp, UUID> {
  @Query("select f from OncologyFollowUp f where (:hid is null or f.hospitalId = :hid)")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<OncologyFollowUp>
}
