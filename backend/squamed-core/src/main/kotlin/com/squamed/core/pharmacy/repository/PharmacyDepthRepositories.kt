package com.squamed.core.pharmacy.repository

import com.squamed.core.pharmacy.domain.AutoReorderRule
import com.squamed.core.pharmacy.domain.ColdChainLog
import com.squamed.core.pharmacy.domain.IpdMedicationOrder
import com.squamed.core.pharmacy.domain.IvAdmixture
import com.squamed.core.pharmacy.domain.NdpsRegisterEntry
import com.squamed.core.pharmacy.domain.PrescriptionAudit
import com.squamed.core.pharmacy.domain.SubstitutionRule
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface IpdMedicationOrderRepository : JpaRepository<IpdMedicationOrder, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<IpdMedicationOrder>

  fun findByHospitalIdAndStatusOrderByCreatedAtDesc(
    hospitalId: UUID,
    status: String,
  ): List<IpdMedicationOrder>

  fun findByHospitalIdAndAdmissionIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    admissionId: UUID,
  ): List<IpdMedicationOrder>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IpdMedicationOrder?
}

interface IvAdmixtureRepository : JpaRepository<IvAdmixture, UUID> {
  fun findByHospitalIdOrderByPreparedAtDesc(hospitalId: UUID): List<IvAdmixture>

  fun findByHospitalIdAndStatusOrderByPreparedAtDesc(
    hospitalId: UUID,
    status: String,
  ): List<IvAdmixture>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IvAdmixture?
}

interface NdpsRegisterRepository : JpaRepository<NdpsRegisterEntry, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<NdpsRegisterEntry>

  fun findByHospitalIdAndDrugNameIgnoreCaseOrderByOccurredAtDesc(
    hospitalId: UUID,
    drugName: String,
  ): List<NdpsRegisterEntry>

  fun findFirstByHospitalIdAndDrugNameIgnoreCaseOrderByOccurredAtDescIdDesc(
    hospitalId: UUID,
    drugName: String,
  ): NdpsRegisterEntry?
}

interface ColdChainLogRepository : JpaRepository<ColdChainLog, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<ColdChainLog>

  fun findByHospitalIdAndStatusOrderByRecordedAtDesc(
    hospitalId: UUID,
    status: String,
  ): List<ColdChainLog>
}

interface AutoReorderRuleRepository : JpaRepository<AutoReorderRule, UUID> {
  fun findByHospitalIdOrderByDrugNameAsc(hospitalId: UUID): List<AutoReorderRule>

  fun findByHospitalIdAndEnabledTrue(hospitalId: UUID): List<AutoReorderRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AutoReorderRule?
}

interface SubstitutionRuleRepository : JpaRepository<SubstitutionRule, UUID> {
  fun findByHospitalIdOrderByFromDrugNameAsc(hospitalId: UUID): List<SubstitutionRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SubstitutionRule?
}

interface PrescriptionAuditRepository : JpaRepository<PrescriptionAudit, UUID> {
  fun findByHospitalIdOrderByAuditedAtDesc(hospitalId: UUID): List<PrescriptionAudit>

  fun findByHospitalIdAndStatusOrderByAuditedAtDesc(
    hospitalId: UUID,
    status: String,
  ): List<PrescriptionAudit>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PrescriptionAudit?
}
