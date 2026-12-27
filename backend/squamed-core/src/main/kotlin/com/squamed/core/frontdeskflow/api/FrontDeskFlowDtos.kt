package com.squamed.core.frontdeskflow.api

import com.squamed.core.frontdeskflow.domain.FrontDeskFlowAdvanceCollection
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowCounterPrintJob
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowCounterSession
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowPatientSearchLog
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowRegistrationDraft
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowTokenIssue
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class FrontDeskFlowSessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val counterCode: String,
  val staffId: UUID?,
  val openedAt: Instant?,
  val closedAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FrontDeskFlowCounterSession) =
      FrontDeskFlowSessionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        counterCode = entity.counterCode,
        staffId = entity.staffId,
        openedAt = entity.openedAt,
        closedAt = entity.closedAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FrontDeskFlowSessionRequest(
  val counterCode: String? = null,
  val staffId: UUID? = null,
)

data class FrontDeskFlowStatusRequest(
  val status: String? = null,
)

data class FrontDeskFlowSearchLogDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val queryText: String,
  val queryType: String,
  val resultCount: Int,
  val status: String,
  val searchedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FrontDeskFlowPatientSearchLog) =
      FrontDeskFlowSearchLogDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        queryText = entity.queryText,
        queryType = entity.queryType,
        resultCount = entity.resultCount,
        status = entity.status,
        searchedAt = entity.searchedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FrontDeskFlowSearchLogRequest(
  val queryText: String? = null,
  val queryType: String? = null,
  val resultCount: Int? = null,
  val status: String? = null,
)

data class FrontDeskFlowRegistrationDraftDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val fullName: String,
  val phone: String?,
  val abhaAddress: String?,
  val gender: String?,
  val ageYears: Int?,
  val address: String?,
  val status: String,
  val patientId: UUID?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FrontDeskFlowRegistrationDraft) =
      FrontDeskFlowRegistrationDraftDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        fullName = entity.fullName,
        phone = entity.phone,
        abhaAddress = entity.abhaAddress,
        gender = entity.gender,
        ageYears = entity.ageYears,
        address = entity.address,
        status = entity.status,
        patientId = entity.patientId,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FrontDeskFlowRegistrationDraftRequest(
  val fullName: String? = null,
  val phone: String? = null,
  val abhaAddress: String? = null,
  val gender: String? = null,
  val ageYears: Int? = null,
  val address: String? = null,
)

data class FrontDeskFlowRegistrationStatusRequest(
  val status: String? = null,
  val patientId: UUID? = null,
)

data class FrontDeskFlowTokenDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val department: String,
  val tokenNo: String,
  val counterCode: String?,
  val status: String,
  val issuedAt: Instant?,
  val calledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FrontDeskFlowTokenIssue) =
      FrontDeskFlowTokenDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        department = entity.department,
        tokenNo = entity.tokenNo,
        counterCode = entity.counterCode,
        status = entity.status,
        issuedAt = entity.issuedAt,
        calledAt = entity.calledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FrontDeskFlowTokenRequest(
  val patientId: UUID? = null,
  val department: String? = null,
  val tokenNo: String? = null,
  val counterCode: String? = null,
)

data class FrontDeskFlowAdvanceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val amountInr: BigDecimal,
  val cashInr: BigDecimal,
  val upiInr: BigDecimal,
  val cardInr: BigDecimal,
  val receiptRef: String?,
  val status: String,
  val collectedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FrontDeskFlowAdvanceCollection) =
      FrontDeskFlowAdvanceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        amountInr = entity.amountInr,
        cashInr = entity.cashInr,
        upiInr = entity.upiInr,
        cardInr = entity.cardInr,
        receiptRef = entity.receiptRef,
        status = entity.status,
        collectedAt = entity.collectedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FrontDeskFlowAdvanceRequest(
  val patientId: UUID? = null,
  val amountInr: BigDecimal? = null,
  val cashInr: BigDecimal? = null,
  val upiInr: BigDecimal? = null,
  val cardInr: BigDecimal? = null,
  val receiptRef: String? = null,
)

data class FrontDeskFlowPrintDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val printType: String,
  val referenceRef: String?,
  val status: String,
  val printedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FrontDeskFlowCounterPrintJob) =
      FrontDeskFlowPrintDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        printType = entity.printType,
        referenceRef = entity.referenceRef,
        status = entity.status,
        printedAt = entity.printedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FrontDeskFlowPrintRequest(
  val printType: String? = null,
  val referenceRef: String? = null,
)
