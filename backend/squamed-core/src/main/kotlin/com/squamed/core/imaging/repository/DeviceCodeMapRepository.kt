package com.squamed.core.imaging.repository

import com.squamed.core.imaging.domain.DeviceCodeMap
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DeviceCodeMapRepository : JpaRepository<DeviceCodeMap, UUID> {
  fun findByHospitalIdOrderByVendorCodeAsc(hospitalId: UUID): List<DeviceCodeMap>

  fun findByHospitalIdAndVendorCode(
    hospitalId: UUID,
    vendorCode: String,
  ): DeviceCodeMap?
}
