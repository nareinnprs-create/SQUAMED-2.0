package com.squamed.core.pharmacy.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "stock_location", schema = "pharmacy")
class StockLocation(
  @Id
  @Column(name = "code", length = 40)
  var code: String,
  @Column(name = "name", nullable = false, length = 150)
  var name: String,
  @Column(name = "department", length = 120)
  var department: String? = null,
  @Column(name = "parent_code", length = 40)
  var parentCode: String? = null,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
  @Column(name = "sort_order", nullable = false)
  var sortOrder: Int = 0,
  @Column(name = "created_at", nullable = false)
  var createdAt: Instant? = null,
)
