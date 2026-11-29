package com.squamed.core.platform.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "setting", schema = "platform")
class PlatformSetting(
  @Column(name = "setting_key", nullable = false, length = 60)
  var settingKey: String,
  @Column(name = "setting_value", nullable = false, length = 200)
  var settingValue: String,
) : BaseEntity()

// 08.04: the entitlement an on-prem or sovereign installation runs under. Key issuance is external;
// the platform enforces what the key says.
@Entity
@Table(name = "license", schema = "platform")
class PlatformLicense(
  @Column(name = "tenant_name", nullable = false, length = 200)
  var tenantName: String,
  @Column(name = "max_hospitals", nullable = false)
  var maxHospitals: Int,
  @Column(name = "expires_at", nullable = false)
  var expiresAt: Instant,
) : BaseEntity()
