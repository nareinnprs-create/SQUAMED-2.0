package com.squamed.core.otdepthops.api

import com.squamed.core.otdepthops.domain.OtDepthAnesthesiaRecord
import com.squamed.core.otdepthops.domain.OtDepthCssdInstrumentCycle
import com.squamed.core.otdepthops.domain.OtDepthImplantTrace
import com.squamed.core.otdepthops.domain.OtDepthPacAssessment
import com.squamed.core.otdepthops.domain.OtDepthPacuRecord
import com.squamed.core.otdepthops.domain.OtDepthSchedule
import com.squamed.core.otdepthops.domain.OtDepthWhoChecklist
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class OtDepthScheduleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val theatre: String,
  val procedureName: String,
  val surgeonName: String?,
  val anaesthetistName: String?,
  val scheduledStart: Instant,
  val scheduledEnd: Instant,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OtDepthSchedule) =
      OtDepthScheduleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        theatre = entity.theatre,
        procedureName = entity.procedureName,
        surgeonName = entity.surgeonName,
        anaesthetistName = entity.anaesthetistName,
        scheduledStart = entity.scheduledStart,
        scheduledEnd = entity.scheduledEnd,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OtDepthScheduleRequest(
  val patientId: UUID? = null,
  val theatre: String? = null,
  val procedureName: String? = null,
  val surgeonName: String? = null,
  val anaesthetistName: String? = null,
  val scheduledStart: Instant? = null,
  val scheduledEnd: Instant? = null,
)

data class OtDepthStatusRequest(
  val status: String? = null,
)

data class OtDepthPacDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val asaGrade: String?,
  val airwayAssessment: String?,
  val anaesthesiaPlan: String?,
  val risks: String?,
  val status: String,
  val assessedBy: UUID?,
  val assessedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OtDepthPacAssessment) =
      OtDepthPacDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        asaGrade = entity.asaGrade,
        airwayAssessment = entity.airwayAssessment,
        anaesthesiaPlan = entity.anaesthesiaPlan,
        risks = entity.risks,
        status = entity.status,
        assessedBy = entity.assessedBy,
        assessedAt = entity.assessedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OtDepthPacRequest(
  val patientId: UUID? = null,
  val asaGrade: String? = null,
  val airwayAssessment: String? = null,
  val anaesthesiaPlan: String? = null,
  val risks: String? = null,
)

data class OtDepthPacStatusRequest(
  val status: String? = null,
  val assessedBy: UUID? = null,
)

data class OtDepthChecklistDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val otScheduleId: UUID?,
  val signIn: Boolean,
  val timeOut: Boolean,
  val signOut: Boolean,
  val teamMembers: String?,
  val notes: String?,
  val status: String,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OtDepthWhoChecklist) =
      OtDepthChecklistDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        otScheduleId = entity.otScheduleId,
        signIn = entity.signIn,
        timeOut = entity.timeOut,
        signOut = entity.signOut,
        teamMembers = entity.teamMembers,
        notes = entity.notes,
        status = entity.status,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OtDepthChecklistRequest(
  val patientId: UUID? = null,
  val otScheduleId: UUID? = null,
  val signIn: Boolean? = null,
  val timeOut: Boolean? = null,
  val signOut: Boolean? = null,
  val teamMembers: String? = null,
  val notes: String? = null,
)

data class OtDepthChecklistStatusRequest(
  val status: String? = null,
  val signIn: Boolean? = null,
  val timeOut: Boolean? = null,
  val signOut: Boolean? = null,
  val teamMembers: String? = null,
  val notes: String? = null,
)

data class OtDepthAnesthesiaDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val otScheduleId: UUID?,
  val anaesthesiaType: String,
  val agents: String?,
  val airwayDevice: String?,
  val monitoring: String?,
  val complications: String?,
  val status: String,
  val startedAt: Instant,
  val endedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OtDepthAnesthesiaRecord) =
      OtDepthAnesthesiaDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        otScheduleId = entity.otScheduleId,
        anaesthesiaType = entity.anaesthesiaType,
        agents = entity.agents,
        airwayDevice = entity.airwayDevice,
        monitoring = entity.monitoring,
        complications = entity.complications,
        status = entity.status,
        startedAt = entity.startedAt,
        endedAt = entity.endedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OtDepthAnesthesiaRequest(
  val patientId: UUID? = null,
  val otScheduleId: UUID? = null,
  val anaesthesiaType: String? = null,
  val agents: String? = null,
  val airwayDevice: String? = null,
  val monitoring: String? = null,
  val complications: String? = null,
  val startedAt: Instant? = null,
)

data class OtDepthAnesthesiaStatusRequest(
  val status: String? = null,
  val complications: String? = null,
  val endedAt: Instant? = null,
)

data class OtDepthPacuDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val otScheduleId: UUID?,
  val aldreteScore: Int?,
  val painScore: Int?,
  val nausea: Boolean,
  val dischargeCriteriaMet: Boolean,
  val status: String,
  val admittedAt: Instant,
  val dischargedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OtDepthPacuRecord) =
      OtDepthPacuDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        otScheduleId = entity.otScheduleId,
        aldreteScore = entity.aldreteScore,
        painScore = entity.painScore,
        nausea = entity.nausea,
        dischargeCriteriaMet = entity.dischargeCriteriaMet,
        status = entity.status,
        admittedAt = entity.admittedAt,
        dischargedAt = entity.dischargedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OtDepthPacuRequest(
  val patientId: UUID? = null,
  val otScheduleId: UUID? = null,
  val aldreteScore: Int? = null,
  val painScore: Int? = null,
  val nausea: Boolean? = null,
  val dischargeCriteriaMet: Boolean? = null,
  val admittedAt: Instant? = null,
)

data class OtDepthPacuStatusRequest(
  val status: String? = null,
  val aldreteScore: Int? = null,
  val painScore: Int? = null,
  val nausea: Boolean? = null,
  val dischargeCriteriaMet: Boolean? = null,
  val dischargedAt: Instant? = null,
)

data class OtDepthImplantDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val otScheduleId: UUID?,
  val implantCode: String,
  val serialNumber: String?,
  val lotNumber: String?,
  val manufacturer: String?,
  val expiryDate: LocalDate?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OtDepthImplantTrace) =
      OtDepthImplantDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        otScheduleId = entity.otScheduleId,
        implantCode = entity.implantCode,
        serialNumber = entity.serialNumber,
        lotNumber = entity.lotNumber,
        manufacturer = entity.manufacturer,
        expiryDate = entity.expiryDate,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OtDepthImplantRequest(
  val patientId: UUID? = null,
  val otScheduleId: UUID? = null,
  val implantCode: String? = null,
  val serialNumber: String? = null,
  val lotNumber: String? = null,
  val manufacturer: String? = null,
  val expiryDate: LocalDate? = null,
)

data class OtDepthCssdDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val setCode: String,
  val setName: String,
  val washerCycle: String?,
  val sterilizerCode: String?,
  val biologicalIndicator: String?,
  val status: String,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OtDepthCssdInstrumentCycle) =
      OtDepthCssdDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        setCode = entity.setCode,
        setName = entity.setName,
        washerCycle = entity.washerCycle,
        sterilizerCode = entity.sterilizerCode,
        biologicalIndicator = entity.biologicalIndicator,
        status = entity.status,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OtDepthCssdRequest(
  val setCode: String? = null,
  val setName: String? = null,
  val washerCycle: String? = null,
  val sterilizerCode: String? = null,
  val biologicalIndicator: String? = null,
)

data class OtDepthCssdStatusRequest(
  val status: String? = null,
  val washerCycle: String? = null,
  val sterilizerCode: String? = null,
  val biologicalIndicator: String? = null,
  val completedAt: Instant? = null,
)
