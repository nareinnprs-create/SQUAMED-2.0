package com.squamed.core.imaging.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.util.UUID

// 04.04: one vendor mnemonic -> one canonical vital field, per hospital.
@Entity
@Table(name = "device_code_map", schema = "imaging")
class DeviceCodeMap(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "vendor_code", nullable = false, length = 60)
  var vendorCode: String,
  @Column(name = "vital_field", nullable = false, length = 30)
  var vitalField: String,
) : BaseEntity()
