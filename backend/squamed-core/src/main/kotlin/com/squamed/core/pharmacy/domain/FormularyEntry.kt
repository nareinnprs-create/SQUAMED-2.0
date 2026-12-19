package com.squamed.core.pharmacy.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.util.UUID

/** Per-hospital approved-drug list; drugId must reference an active master_data.drug row. */
@Entity
@Table(name = "formulary_entry", schema = "pharmacy")
class FormularyEntry(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "drug_id", nullable = false)
  var drugId: UUID,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
  @Column(name = "is_generic_substitute_allowed", nullable = false)
  var isGenericSubstituteAllowed: Boolean = true,
  @Column(name = "jan_aushadhi_available", nullable = false)
  var janAushadhiAvailable: Boolean = false,
  @Column(name = "substitution_requires_doctor_approval", nullable = false)
  var substitutionRequiresDoctorApproval: Boolean = true,
  @Column(name = "brand_preferred", length = 200)
  var brandPreferred: String? = null,
) : BaseEntity()
