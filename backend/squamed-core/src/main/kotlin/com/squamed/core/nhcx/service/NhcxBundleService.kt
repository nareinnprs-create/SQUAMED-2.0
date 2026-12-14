package com.squamed.core.nhcx.service

import com.squamed.core.insurance.repository.ClaimLineRepository
import com.squamed.core.insurance.repository.ClaimRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

/**
 * H3.4: the claim payload an NHCX exchange would carry. The gateway (registration, signing, the
 * payer's endpoint) is external; the bundle is ours, so a hospital can see and validate exactly what
 * would leave before the connection is live.
 */
@Service
class NhcxBundleService(
  private val claimRepository: ClaimRepository,
  private val claimLineRepository: ClaimLineRepository,
  private val patientRepository: PatientRecordRepository,
) {
  @Transactional(readOnly = true)
  fun bundle(
    hospitalId: UUID,
    claimId: UUID,
  ): Map<String, Any?> {
    val claim =
      claimRepository.findByIdAndHospitalId(claimId, hospitalId)
        ?: throw IllegalArgumentException("NHCX_CLAIM_NOT_FOUND")
    val patient = patientRepository.findById(claim.patientId).orElse(null)
    val lines = claimLineRepository.findByClaimIdOrderByOrdinalAsc(claimId)
    return mapOf(
      "bundleType" to "claim",
      "version" to "1.0",
      "generatedAt" to Instant.now().toString(),
      "claim" to
        mapOf(
          "claimNumber" to claim.claimNumber,
          "invoiceId" to claim.invoiceId,
          "status" to claim.status,
          "totalAmount" to claim.totalAmount,
          "settledAmount" to claim.settledAmount,
          "icdCodes" to (claim.icdCodes?.split(",")?.map { it.trim() } ?: emptyList<String>()),
          "denialRisk" to claim.denialRisk,
        ),
      "patient" to
        mapOf(
          "id" to claim.patientId,
          "mrn" to patient?.mrn,
          "gender" to patient?.gender,
          "dateOfBirth" to patient?.dateOfBirth?.toString(),
        ),
      "payer" to mapOf("payerId" to claim.payerId),
      "provider" to mapOf("hospitalId" to hospitalId),
      "items" to
        lines.map {
          mapOf(
            "description" to it.description,
            "quantity" to it.quantity,
            "unitPrice" to it.unitPrice,
            "total" to it.totalAmount,
          )
        },
      "attachments" to
        listOf(
          mapOf("type" to "ClaimForm", "present" to true),
          mapOf("type" to "DischargeSummary", "present" to false),
        ),
    )
  }
}
