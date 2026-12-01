package com.squamed.core.config.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal

// 08.05: a country is a profile plus the rules that hang off it. India is the second one, so the
// model is proven rather than asserted.
@Entity
@Table(name = "country_profile", schema = "country")
class CountryProfile(
  @Column(name = "code", nullable = false, length = 10)
  var code: String,
  @Column(name = "name", nullable = false, length = 80)
  var name: String,
  @Column(name = "currency", nullable = false, length = 10)
  var currency: String,
  @Column(name = "id_scheme", nullable = false, length = 40)
  var idScheme: String,
  @Column(name = "tax_model", nullable = false, length = 40)
  var taxModel: String,
  @Column(name = "phone_pattern", length = 40)
  var phonePattern: String? = null,
  @Column(name = "locale", nullable = false, length = 10)
  var locale: String = "en",
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "gst_slab", schema = "country")
class GstSlab(
  @Column(name = "country_code", nullable = false, length = 10)
  var countryCode: String,
  @Column(name = "slab_code", nullable = false, length = 20)
  var slabCode: String,
  @Column(name = "rate_percent", nullable = false, precision = 5, scale = 2)
  var ratePercent: BigDecimal,
  @Column(name = "description", length = 120)
  var description: String? = null,
) : BaseEntity()

// 08.05: the official GST state/UT codes. A tax split that compares free text is one typo away from the
// wrong tax head, so place of supply is resolved against this list before anything is computed.
@Entity
@Table(name = "gst_state", schema = "country")
class GstState(
  @Column(name = "country_code", nullable = false, length = 2)
  var countryCode: String,
  @Column(name = "code", nullable = false, length = 2)
  var code: String,
  @Column(name = "name", nullable = false, length = 80)
  var name: String,
) : BaseEntity()
