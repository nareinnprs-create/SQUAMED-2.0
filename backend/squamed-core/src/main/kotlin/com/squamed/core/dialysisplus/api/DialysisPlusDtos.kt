package com.squamed.core.dialysisplus.api

import com.squamed.core.dialysisplus.domain.DialysisPlusAnemiaProtocol
import com.squamed.core.dialysisplus.domain.DialysisPlusDialyzerReuse
import com.squamed.core.dialysisplus.domain.DialysisPlusHepatitisIsolation
import com.squamed.core.dialysisplus.domain.DialysisPlusHomeDialysisVisit
import com.squamed.core.dialysisplus.domain.DialysisPlusPeritonealDialysis
import com.squamed.core.dialysisplus.domain.DialysisPlusPmndpClaim
import com.squamed.core.dialysisplus.domain.DialysisPlusVascularAccess
import com.squamed.core.dialysisplus.domain.DialysisPlusWaterQualityLog
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class DialysisPlusPmndpClaimDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val sessionDate: LocalDate,
  val packageCode: String?,
  val amountInr: BigDecimal,
  val status: String,
  val submittedAt: Instant?,
  val settledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DialysisPlusPmndpClaim) =
      DialysisPlusPmndpClaimDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        sessionDate = entity.sessionDate,
        packageCode = entity.packageCode,
        amountInr = entity.amountInr,
        status = entity.status,
        submittedAt = entity.submittedAt,
        settledAt = entity.settledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DialysisPlusPmndpClaimRequest(
  val patientId: UUID? = null,
  val sessionDate: LocalDate? = null,
  val packageCode: String? = null,
  val amountInr: BigDecimal? = null,
)

data class DialysisPlusPmndpStatusRequest(
  val status: String? = null,
  val settledAt: Instant? = null,
)

data class DialysisPlusDialyzerReuseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val dialyzerCode: String,
  val reuseNo: Int,
  val status: String,
  val lastUsedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DialysisPlusDialyzerReuse) =
      DialysisPlusDialyzerReuseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        dialyzerCode = entity.dialyzerCode,
        reuseNo = entity.reuseNo,
        status = entity.status,
        lastUsedAt = entity.lastUsedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DialysisPlusDialyzerReuseRequest(
  val patientId: UUID? = null,
  val dialyzerCode: String? = null,
  val reuseNo: Int? = null,
)

data class DialysisPlusDialyzerReuseStatusRequest(
  val status: String? = null,
)

data class DialysisPlusWaterQualityDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val location: String,
  val testType: String,
  val result: String?,
  val status: String,
  val testedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DialysisPlusWaterQualityLog) =
      DialysisPlusWaterQualityDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        location = entity.location,
        testType = entity.testType,
        result = entity.result,
        status = entity.status,
        testedAt = entity.testedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DialysisPlusWaterQualityRequest(
  val location: String? = null,
  val testType: String? = null,
  val result: String? = null,
  val status: String? = null,
  val testedAt: Instant? = null,
)

data class DialysisPlusWaterQualityStatusRequest(
  val status: String? = null,
  val result: String? = null,
)

data class DialysisPlusHepatitisIsolationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val machineCode: String,
  val isolationType: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DialysisPlusHepatitisIsolation) =
      DialysisPlusHepatitisIsolationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        machineCode = entity.machineCode,
        isolationType = entity.isolationType,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DialysisPlusHepatitisIsolationRequest(
  val patientId: UUID? = null,
  val machineCode: String? = null,
  val isolationType: String? = null,
)

data class DialysisPlusHepatitisIsolationStatusRequest(
  val status: String? = null,
)

data class DialysisPlusVascularAccessDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val accessType: String,
  val site: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DialysisPlusVascularAccess) =
      DialysisPlusVascularAccessDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        accessType = entity.accessType,
        site = entity.site,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DialysisPlusVascularAccessRequest(
  val patientId: UUID? = null,
  val accessType: String? = null,
  val site: String? = null,
)

data class DialysisPlusVascularAccessStatusRequest(
  val status: String? = null,
)

data class DialysisPlusAnemiaDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val hemoglobinGdl: BigDecimal,
  val esaDose: String?,
  val ironStatus: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DialysisPlusAnemiaProtocol) =
      DialysisPlusAnemiaDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        hemoglobinGdl = entity.hemoglobinGdl,
        esaDose = entity.esaDose,
        ironStatus = entity.ironStatus,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DialysisPlusAnemiaRequest(
  val patientId: UUID? = null,
  val hemoglobinGdl: BigDecimal? = null,
  val esaDose: String? = null,
  val ironStatus: String? = null,
)

data class DialysisPlusAnemiaStatusRequest(
  val status: String? = null,
)

data class DialysisPlusPeritonealDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val exchangeType: String,
  val cyclesPerDay: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DialysisPlusPeritonealDialysis) =
      DialysisPlusPeritonealDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        exchangeType = entity.exchangeType,
        cyclesPerDay = entity.cyclesPerDay,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DialysisPlusPeritonealRequest(
  val patientId: UUID? = null,
  val exchangeType: String? = null,
  val cyclesPerDay: Int? = null,
)

data class DialysisPlusPeritonealStatusRequest(
  val status: String? = null,
)

data class DialysisPlusHomeVisitDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val visitDate: LocalDate,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DialysisPlusHomeDialysisVisit) =
      DialysisPlusHomeVisitDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        visitDate = entity.visitDate,
        status = entity.status,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DialysisPlusHomeVisitRequest(
  val patientId: UUID? = null,
  val visitDate: LocalDate? = null,
  val notes: String? = null,
)

data class DialysisPlusHomeVisitStatusRequest(
  val status: String? = null,
  val notes: String? = null,
)
