package com.squamed.core.chargeengine.repository

import com.squamed.core.chargeengine.domain.ChargeEngineBillableEventType
import com.squamed.core.chargeengine.domain.ChargeEngineChargeEvent
import com.squamed.core.chargeengine.domain.ChargeEngineChargePosting
import com.squamed.core.chargeengine.domain.ChargeEngineChargeReconciliation
import com.squamed.core.chargeengine.domain.ChargeEngineChargeReversal
import com.squamed.core.chargeengine.domain.ChargeEngineChargeRule
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ChargeEngineBillableEventTypeRepository : JpaRepository<ChargeEngineBillableEventType, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ChargeEngineBillableEventType>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ChargeEngineBillableEventType?
}

interface ChargeEngineChargeEventRepository : JpaRepository<ChargeEngineChargeEvent, UUID> {
  fun findByHospitalIdOrderByCapturedAtDesc(hospitalId: UUID): List<ChargeEngineChargeEvent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ChargeEngineChargeEvent?
}

interface ChargeEngineChargePostingRepository : JpaRepository<ChargeEngineChargePosting, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ChargeEngineChargePosting>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ChargeEngineChargePosting?
}

interface ChargeEngineChargeReversalRepository : JpaRepository<ChargeEngineChargeReversal, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ChargeEngineChargeReversal>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ChargeEngineChargeReversal?
}

interface ChargeEngineChargeRuleRepository : JpaRepository<ChargeEngineChargeRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ChargeEngineChargeRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ChargeEngineChargeRule?
}

interface ChargeEngineChargeReconciliationRepository : JpaRepository<ChargeEngineChargeReconciliation, UUID> {
  fun findByHospitalIdOrderByBusinessDateDesc(hospitalId: UUID): List<ChargeEngineChargeReconciliation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ChargeEngineChargeReconciliation?
}
