package com.squamed.core.masterdata.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal

@Entity
@Table(name = "drug", schema = "master_data")
class Drug(
  @Column(name = "code", nullable = false, length = 50)
  var code: String,
  @Column(name = "name", nullable = false, length = 255)
  var name: String,
  @Column(name = "generic_name", length = 255)
  var genericName: String? = null,
  @Column(name = "brand_name", length = 255)
  var brandName: String? = null,
  @Column(name = "category", length = 100)
  var category: String? = null,
  @Column(name = "form", length = 50)
  var form: String? = null,
  @Column(name = "strength", length = 100)
  var strength: String? = null,
  @Column(name = "unit", length = 30)
  var unit: String? = null,
  @Column(name = "route", length = 50)
  var route: String? = null,
  @Column(name = "schedule", length = 30)
  var schedule: String? = null,
  @Column(name = "is_controlled", nullable = false)
  var isControlled: Boolean = false,
  @Column(name = "is_antibiotic", nullable = false)
  var isAntibiotic: Boolean = false,
  @Column(name = "requires_prescription", nullable = false)
  var requiresPrescription: Boolean = true,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
  // 02.07 medication safety: ATC class + ingredient tokens (CSV) for allergy/interaction matching.
  @Column(name = "atc_code", length = 20)
  var atcCode: String? = null,
  @Column(name = "ingredients")
  var ingredients: String? = null,
  // Indian formulary: salt composition, manufacturer/brand mapping and Jan Aushadhi generic flag.
  @Column(name = "salt_composition", length = 500)
  var saltComposition: String? = null,
  @Column(name = "manufacturer", length = 200)
  var manufacturer: String? = null,
  @Column(name = "marketer", length = 200)
  var marketer: String? = null,
  @Column(name = "is_jan_aushadhi", nullable = false)
  var isJanAushadhi: Boolean = false,
  @Column(name = "jan_aushadhi_code", length = 60)
  var janAushadhiCode: String? = null,
  @Column(name = "hsn_code", length = 12)
  var hsnCode: String? = null,
  @Column(name = "gst_rate", nullable = false, precision = 5, scale = 2)
  var gstRate: BigDecimal = BigDecimal("5.00"),
  @Column(name = "barcode", length = 80)
  var barcode: String? = null,
) : BaseEntity()
