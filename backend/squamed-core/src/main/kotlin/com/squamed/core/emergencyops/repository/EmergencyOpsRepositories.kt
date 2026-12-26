package com.squamed.core.emergencyops.repository

import com.squamed.core.emergencyops.domain.EmergencyOpsCrashCartCheck
import com.squamed.core.emergencyops.domain.EmergencyOpsEdDisposition
import com.squamed.core.emergencyops.domain.EmergencyOpsEdObservation
import com.squamed.core.emergencyops.domain.EmergencyOpsEdTriageRecord
import com.squamed.core.emergencyops.domain.EmergencyOpsEmsDispatch
import com.squamed.core.emergencyops.domain.EmergencyOpsMassCasualtyActivation
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface EmergencyOpsEmsDispatchRepository : JpaRepository<EmergencyOpsEmsDispatch, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EmergencyOpsEmsDispatch>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergencyOpsEmsDispatch?
}

interface EmergencyOpsMassCasualtyActivationRepository : JpaRepository<EmergencyOpsMassCasualtyActivation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EmergencyOpsMassCasualtyActivation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergencyOpsMassCasualtyActivation?
}

interface EmergencyOpsEdObservationRepository : JpaRepository<EmergencyOpsEdObservation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EmergencyOpsEdObservation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergencyOpsEdObservation?
}

interface EmergencyOpsCrashCartCheckRepository : JpaRepository<EmergencyOpsCrashCartCheck, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EmergencyOpsCrashCartCheck>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergencyOpsCrashCartCheck?
}

interface EmergencyOpsEdTriageRecordRepository : JpaRepository<EmergencyOpsEdTriageRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EmergencyOpsEdTriageRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergencyOpsEdTriageRecord?
}

interface EmergencyOpsEdDispositionRepository : JpaRepository<EmergencyOpsEdDisposition, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EmergencyOpsEdDisposition>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EmergencyOpsEdDisposition?
}
