package com.squamed.core.imaging.service

import com.squamed.core.imaging.domain.DeviceCodeMap
import com.squamed.core.imaging.repository.DeviceCodeMapRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

data class CodeMapView(
  val vendorCode: String,
  val vitalField: String,
)

/**
 * 04.04: a monitor's own mnemonics become data. The gateway asks this service first and falls back
 * to the built-in LOINC/mnemonic table, so adding a vendor is a row rather than a release.
 */
@Service
class DeviceCodeMapService(
  private val repository: DeviceCodeMapRepository,
) {
  companion object {
    val FIELDS = setOf("HEART_RATE", "SYSTOLIC", "DIASTOLIC", "SPO2", "RESP_RATE", "TEMPERATURE", "ETCO2")
  }

  fun maps(hospitalId: UUID): List<CodeMapView> = repository.findByHospitalIdOrderByVendorCodeAsc(hospitalId).map { CodeMapView(it.vendorCode, it.vitalField) }

  @Transactional
  fun upsert(
    hospitalId: UUID,
    vendorCode: String,
    vitalField: String,
    actorId: UUID?,
  ): CodeMapView {
    val code = vendorCode.trim().uppercase()
    val field = vitalField.trim().uppercase()
    require(code.isNotBlank()) { "DEVICE_CODE_REQUIRED" }
    require(field in FIELDS) { "DEVICE_CODE_FIELD_INVALID: $field" }
    val existing = repository.findByHospitalIdAndVendorCode(hospitalId, code)
    val map =
      existing ?: DeviceCodeMap(hospitalId = hospitalId, vendorCode = code, vitalField = field).also {
        it.createdBy = actorId
      }
    map.vitalField = field
    map.updatedBy = actorId
    repository.save(map)
    return CodeMapView(code, field)
  }

  /** The hospital's own map wins; null means "not mapped here", so the caller can use its defaults. */
  fun resolve(
    hospitalId: UUID,
    vendorCode: String,
  ): String? = repository.findByHospitalIdAndVendorCode(hospitalId, vendorCode.trim().uppercase())?.vitalField
}
