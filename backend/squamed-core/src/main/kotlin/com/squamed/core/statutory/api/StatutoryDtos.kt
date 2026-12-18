package com.squamed.core.statutory.api

import com.squamed.core.statutory.domain.BirthRegister
import com.squamed.core.statutory.domain.BmwLog
import com.squamed.core.statutory.domain.DeathRegister
import com.squamed.core.statutory.domain.IdspNotification
import com.squamed.core.statutory.domain.MlcCase
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class MlcCreateDto(
  val patientId: UUID? = null,
  val caseNumber: String? = null,
  val policeStation: String? = null,
  val firNumber: String? = null,
  val broughtBy: String? = null,
  val injuryType: String? = null,
  val informedPoliceAt: Instant? = null,
  val notes: String? = null,
)

data class MlcView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val caseNumber: String,
  val policeStation: String?,
  val firNumber: String?,
  val broughtBy: String?,
  val injuryType: String?,
  val informedPoliceAt: Instant?,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: MlcCase) =
      MlcView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.caseNumber,
        e.policeStation,
        e.firNumber,
        e.broughtBy,
        e.injuryType,
        e.informedPoliceAt,
        e.status.uppercase(),
        e.notes,
        e.createdAt,
      )
  }
}

data class BirthCreateDto(
  val motherPatientId: UUID? = null,
  val registrationNumber: String? = null,
  val babySex: String? = null,
  val birthAt: Instant? = null,
  val weightGrams: Int? = null,
  val deliveryType: String? = null,
  val informant: String? = null,
)

data class BirthView(
  val id: UUID?,
  val hospitalId: UUID,
  val motherPatientId: UUID,
  val registrationNumber: String,
  val babySex: String,
  val birthAt: Instant,
  val weightGrams: Int?,
  val deliveryType: String?,
  val informant: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: BirthRegister) =
      BirthView(
        e.id,
        e.hospitalId,
        e.motherPatientId,
        e.registrationNumber,
        e.babySex,
        e.birthAt,
        e.weightGrams,
        e.deliveryType,
        e.informant,
        e.createdAt,
      )
  }
}

data class DeathCreateDto(
  val patientId: UUID? = null,
  val registrationNumber: String? = null,
  val deathAt: Instant? = null,
  val immediateCause: String? = null,
  val antecedentCause: String? = null,
  val manner: String? = null,
  val informant: String? = null,
)

data class DeathView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val registrationNumber: String,
  val deathAt: Instant,
  val immediateCause: String,
  val antecedentCause: String?,
  val manner: String?,
  val informant: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: DeathRegister) =
      DeathView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.registrationNumber,
        e.deathAt,
        e.immediateCause,
        e.antecedentCause,
        e.manner,
        e.informant,
        e.createdAt,
      )
  }
}

data class BmwCreateDto(
  val category: String? = null,
  val weightKg: BigDecimal? = null,
  val manifestNumber: String? = null,
  val handedTo: String? = null,
  val collectedAt: Instant? = null,
)

data class BmwView(
  val id: UUID?,
  val hospitalId: UUID,
  val category: String,
  val weightKg: BigDecimal,
  val manifestNumber: String?,
  val handedTo: String?,
  val collectedAt: Instant,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: BmwLog) = BmwView(e.id, e.hospitalId, e.category, e.weightKg, e.manifestNumber, e.handedTo, e.collectedAt, e.createdAt)
  }
}

data class IdspCreateDto(
  val patientId: UUID? = null,
  val diseaseCode: String? = null,
  val notifiedAt: Instant? = null,
  val notes: String? = null,
)

data class IdspView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val diseaseCode: String,
  val notifiedAt: Instant,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: IdspNotification) = IdspView(e.id, e.hospitalId, e.patientId, e.diseaseCode, e.notifiedAt, e.status.uppercase(), e.notes, e.createdAt)
  }
}

/** Schedule H / H1 / X dispensing register, derived from dispensations joined to the drug schedule. */
data class ScheduleHRegisterRow(
  val dispensationId: UUID?,
  val patientId: UUID,
  val drugName: String,
  val schedule: String,
  val quantity: Int,
  val dispensedAt: Instant?,
  val dispensedBy: UUID?,
)

data class StatutoryIndicator(
  val code: String,
  val label: String,
  val value: BigDecimal,
  val unit: String,
  val basis: String,
)
