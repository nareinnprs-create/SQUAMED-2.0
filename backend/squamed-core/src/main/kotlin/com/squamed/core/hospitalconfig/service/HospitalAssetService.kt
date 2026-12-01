package com.squamed.core.hospitalconfig.service

import com.squamed.core.hospitalconfig.domain.HospitalAsset
import com.squamed.core.hospitalconfig.repository.HospitalAssetRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.util.UUID

data class AssetView(
  val contentType: String,
  val sizeBytes: Int,
  val checksum: String,
)

data class StoredAsset(
  val contentType: String,
  val bytes: ByteArray,
)

/**
 * 01.10: the hospital's logo. The brand payload could only carry identity text because there was nowhere
 * to put an image; this is that place, with the limits a receipt logo actually needs.
 */
@Service
class HospitalAssetService(
  private val assetRepository: HospitalAssetRepository,
  private val hospitalRepository: HospitalRepository,
) {
  companion object {
    const val LOGO = "LOGO"
    private const val MAX_BYTES = 256 * 1024
    private val ALLOWED = setOf("image/png", "image/jpeg")
    private val PNG_SIGNATURE = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
  }

  @Transactional
  fun putLogo(
    hospitalId: UUID,
    contentType: String?,
    bytes: ByteArray,
    actorId: UUID?,
  ): AssetView {
    hospitalRepository.findById(hospitalId).orElseThrow { IllegalArgumentException("HOSPITAL_NOT_FOUND") }
    val type = contentType?.trim()?.lowercase() ?: throw IllegalArgumentException("HOSPITAL_ASSET_TYPE_REQUIRED")
    require(type in ALLOWED) { "HOSPITAL_ASSET_TYPE_UNSUPPORTED: $type" }
    require(bytes.isNotEmpty()) { "HOSPITAL_ASSET_EMPTY" }
    require(bytes.size <= MAX_BYTES) { "HOSPITAL_ASSET_TOO_LARGE" }
    // The declared type must match the bytes: a text file labelled image/png is not a logo.
    require(looksLike(type, bytes)) { "HOSPITAL_ASSET_CONTENT_MISMATCH" }
    val existing = assetRepository.findByHospitalIdAndKind(hospitalId, LOGO)
    val asset =
      (existing ?: HospitalAsset(hospitalId = hospitalId, kind = LOGO, contentType = type, sizeBytes = 0, checksum = "", bytes = ByteArray(0)))
        .also {
          it.contentType = type
          it.bytes = bytes
          it.sizeBytes = bytes.size
          it.checksum = sha256(bytes)
          it.updatedBy = actorId
          if (existing == null) it.createdBy = actorId
        }
    val saved = assetRepository.save(asset)
    return AssetView(saved.contentType, saved.sizeBytes, saved.checksum)
  }

  @Transactional(readOnly = true)
  fun logo(hospitalId: UUID): StoredAsset? = assetRepository.findByHospitalIdAndKind(hospitalId, LOGO)?.let { StoredAsset(it.contentType, it.bytes) }

  @Transactional
  fun deleteLogo(
    hospitalId: UUID,
    actorId: UUID?,
  ) {
    assetRepository.deleteByHospitalIdAndKind(hospitalId, LOGO)
    hospitalRepository.findById(hospitalId).orElseThrow { IllegalArgumentException("HOSPITAL_NOT_FOUND") }.updatedBy = actorId
  }

  @Transactional(readOnly = true)
  fun hasLogo(hospitalId: UUID): Boolean = assetRepository.findByHospitalIdAndKind(hospitalId, LOGO) != null

  private fun looksLike(
    type: String,
    bytes: ByteArray,
  ): Boolean =
    when (type) {
      "image/png" -> bytes.size >= 8 && bytes.copyOfRange(0, 8).contentEquals(PNG_SIGNATURE)
      "image/jpeg" -> bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
      else -> false
    }

  private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
