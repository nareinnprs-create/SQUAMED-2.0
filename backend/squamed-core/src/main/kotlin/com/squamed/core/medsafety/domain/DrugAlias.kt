package com.squamed.core.medsafety.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

/** Indian brand/generic alias for a master drug (e.g. Dolo 650 -> PARACETAMOL). */
@Entity
@Table(name = "drug_alias", schema = "medication")
class DrugAlias(
  @Column(name = "drug_code", nullable = false, length = 50) var drugCode: String,
  @Column(name = "alias", nullable = false, length = 200) var alias: String,
  @Column(name = "alias_type", nullable = false, length = 20) var aliasType: String = "BRAND",
  @Column(name = "is_active", nullable = false) var isActive: Boolean = true,
  @Column(name = "note", length = 300) var note: String? = null,
) : BaseEntity()
