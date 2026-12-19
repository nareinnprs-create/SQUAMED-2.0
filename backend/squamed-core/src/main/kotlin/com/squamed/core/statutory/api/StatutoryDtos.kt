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
  val broughtAt: Instant? = null,
  val department: String? = null,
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
  val policeIntimationStatus: String = "PENDING",
  val policeIntimationRef: String? = null,
  val broughtAt: Instant? = null,
  val department: String? = null,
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
        e.policeIntimationStatus,
        e.policeIntimationRef,
        e.broughtAt,
        e.department,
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
  val babyName: String? = null,
  val motherName: String? = null,
  val fatherName: String? = null,
  val placeOfBirth: String? = null,
  val municipalRegistrationNo: String? = null,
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
  val babyName: String? = null,
  val motherName: String? = null,
  val fatherName: String? = null,
  val placeOfBirth: String? = null,
  val municipalRegistrationNo: String? = null,
  val municipalStatus: String = "PENDING",
  val municipalReportedAt: Instant? = null,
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
        e.babyName,
        e.motherName,
        e.fatherName,
        e.placeOfBirth,
        e.municipalRegistrationNo,
        e.municipalStatus,
        e.municipalReportedAt,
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
  val ageAtDeath: String? = null,
  val sex: String? = null,
  val placeOfDeath: String? = null,
  val municipalRegistrationNo: String? = null,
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
  val ageAtDeath: String? = null,
  val sex: String? = null,
  val placeOfDeath: String? = null,
  val municipalRegistrationNo: String? = null,
  val municipalStatus: String = "PENDING",
  val municipalReportedAt: Instant? = null,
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
        e.ageAtDeath,
        e.sex,
        e.placeOfDeath,
        e.municipalRegistrationNo,
        e.municipalStatus,
        e.municipalReportedAt,
      )
  }
}

data class BmwCreateDto(
  val category: String? = null,
  val weightKg: BigDecimal? = null,
  val manifestNumber: String? = null,
  val handedTo: String? = null,
  val collectedAt: Instant? = null,
  val binColor: String? = null,
  val department: String? = null,
  val barcode: String? = null,
  val cbmOperator: String? = null,
  val transportVehicle: String? = null,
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
  val binColor: String? = null,
  val department: String? = null,
  val barcode: String? = null,
  val cbmOperator: String? = null,
  val transportVehicle: String? = null,
  val manifestStatus: String = "OPEN",
  val manifestId: UUID? = null,
) {
  companion object {
    fun from(e: BmwLog) =
      BmwView(
        e.id,
        e.hospitalId,
        e.category,
        e.weightKg,
        e.manifestNumber,
        e.handedTo,
        e.collectedAt,
        e.createdAt,
        e.binColor,
        e.department,
        e.barcode,
        e.cbmOperator,
        e.transportVehicle,
        e.manifestStatus,
        e.manifestId,
      )
  }
}

data class IdspCreateDto(
  val patientId: UUID? = null,
  val diseaseCode: String? = null,
  val notifiedAt: Instant? = null,
  val notes: String? = null,
  val patientName: String? = null,
  val age: String? = null,
  val sex: String? = null,
  val address: String? = null,
  val reportingWeek: String? = null,
  val facilityCode: String? = null,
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
  val patientName: String? = null,
  val age: String? = null,
  val sex: String? = null,
  val address: String? = null,
  val reportingWeek: String? = null,
  val facilityCode: String? = null,
  val portalReference: String? = null,
  val reportedToPortalAt: Instant? = null,
) {
  companion object {
    fun from(e: IdspNotification) =
      IdspView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.diseaseCode,
        e.notifiedAt,
        e.status.uppercase(),
        e.notes,
        e.createdAt,
        e.patientName,
        e.age,
        e.sex,
        e.address,
        e.reportingWeek,
        e.facilityCode,
        e.portalReference,
        e.reportedToPortalAt,
      )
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
