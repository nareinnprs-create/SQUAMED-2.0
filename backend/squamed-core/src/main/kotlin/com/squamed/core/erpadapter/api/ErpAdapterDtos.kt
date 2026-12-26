package com.squamed.core.erpadapter.api

import com.squamed.core.erpadapter.domain.ErpAdapterConnection
import com.squamed.core.erpadapter.domain.ErpAdapterExportBatch
import com.squamed.core.erpadapter.domain.ErpAdapterFilingAttempt
import com.squamed.core.erpadapter.domain.ErpAdapterGstSubmission
import com.squamed.core.erpadapter.domain.ErpAdapterIrpAttempt
import com.squamed.core.erpadapter.domain.ErpAdapterReconciliation
import com.squamed.core.erpadapter.domain.ErpAdapterTdsSubmission
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class ErpConnectionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val erpName: String,
  val endpointUrl: String?,
  val credentialRef: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ErpAdapterConnection) =
      ErpConnectionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        erpName = entity.erpName,
        endpointUrl = entity.endpointUrl,
        credentialRef = entity.credentialRef,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ErpConnectionRequest(
  val erpName: String? = null,
  val endpointUrl: String? = null,
  val credentialRef: String? = null,
  val status: String? = null,
)

data class ErpConnectionStatusRequest(
  val status: String? = null,
)

data class ExportBatchDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val connectionId: UUID?,
  val batchCode: String,
  val exportType: String,
  val payloadJson: String?,
  val status: String,
  val exportedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ErpAdapterExportBatch) =
      ExportBatchDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        connectionId = entity.connectionId,
        batchCode = entity.batchCode,
        exportType = entity.exportType,
        payloadJson = entity.payloadJson,
        status = entity.status,
        exportedAt = entity.exportedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ExportBatchRequest(
  val connectionId: UUID? = null,
  val batchCode: String? = null,
  val exportType: String? = null,
  val payloadJson: String? = null,
)

data class ExportBatchStatusRequest(
  val status: String? = null,
  val payloadJson: String? = null,
)

data class GstSubmissionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val invoiceRef: String,
  val hsnSac: String?,
  val taxableInr: BigDecimal,
  val gstInr: BigDecimal,
  val irn: String?,
  val status: String,
  val submittedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ErpAdapterGstSubmission) =
      GstSubmissionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        invoiceRef = entity.invoiceRef,
        hsnSac = entity.hsnSac,
        taxableInr = entity.taxableInr,
        gstInr = entity.gstInr,
        irn = entity.irn,
        status = entity.status,
        submittedAt = entity.submittedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class GstSubmissionRequest(
  val invoiceRef: String? = null,
  val hsnSac: String? = null,
  val taxableInr: BigDecimal? = null,
  val gstInr: BigDecimal? = null,
  val irn: String? = null,
)

data class GstSubmissionStatusRequest(
  val status: String? = null,
  val irn: String? = null,
)

data class IrpAttemptDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val gstSubmissionId: UUID?,
  val attemptNo: Int,
  val responseJson: String?,
  val status: String,
  val attemptedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ErpAdapterIrpAttempt) =
      IrpAttemptDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        gstSubmissionId = entity.gstSubmissionId,
        attemptNo = entity.attemptNo,
        responseJson = entity.responseJson,
        status = entity.status,
        attemptedAt = entity.attemptedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class IrpAttemptRequest(
  val gstSubmissionId: UUID? = null,
  val attemptNo: Int? = null,
  val responseJson: String? = null,
  val status: String? = null,
)

data class IrpAttemptStatusRequest(
  val status: String? = null,
  val responseJson: String? = null,
)

data class TdsSubmissionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val quarter: String,
  val deducteeCount: Int,
  val tdsInr: BigDecimal,
  val challanRef: String?,
  val status: String,
  val filedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ErpAdapterTdsSubmission) =
      TdsSubmissionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        quarter = entity.quarter,
        deducteeCount = entity.deducteeCount,
        tdsInr = entity.tdsInr,
        challanRef = entity.challanRef,
        status = entity.status,
        filedAt = entity.filedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TdsSubmissionRequest(
  val quarter: String? = null,
  val deducteeCount: Int? = null,
  val tdsInr: BigDecimal? = null,
  val challanRef: String? = null,
)

data class TdsSubmissionStatusRequest(
  val status: String? = null,
  val challanRef: String? = null,
)

data class FilingAttemptDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val filingType: String,
  val referenceRef: String?,
  val responseJson: String?,
  val status: String,
  val attemptedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ErpAdapterFilingAttempt) =
      FilingAttemptDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        filingType = entity.filingType,
        referenceRef = entity.referenceRef,
        responseJson = entity.responseJson,
        status = entity.status,
        attemptedAt = entity.attemptedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FilingAttemptRequest(
  val filingType: String? = null,
  val referenceRef: String? = null,
  val responseJson: String? = null,
  val status: String? = null,
)

data class FilingAttemptStatusRequest(
  val status: String? = null,
  val responseJson: String? = null,
)

data class ReconciliationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val connectionId: UUID?,
  val period: String,
  val sentCount: Int,
  val receivedCount: Int,
  val mismatchCount: Int,
  val status: String,
  val reconciledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ErpAdapterReconciliation) =
      ReconciliationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        connectionId = entity.connectionId,
        period = entity.period,
        sentCount = entity.sentCount,
        receivedCount = entity.receivedCount,
        mismatchCount = entity.mismatchCount,
        status = entity.status,
        reconciledAt = entity.reconciledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ReconciliationRequest(
  val connectionId: UUID? = null,
  val period: String? = null,
  val sentCount: Int? = null,
  val receivedCount: Int? = null,
  val mismatchCount: Int? = null,
)

data class ReconciliationStatusRequest(
  val status: String? = null,
  val mismatchCount: Int? = null,
)
