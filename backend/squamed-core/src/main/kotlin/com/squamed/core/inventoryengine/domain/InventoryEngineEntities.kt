package com.squamed.core.inventoryengine.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "stock_item", schema = "inventoryengine")
class InventoryEngineStockItem(
  hospitalId: UUID,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "location", nullable = false, length = 120)
  var location: String,
  @Column(name = "batch_no", length = 80)
  var batchNo: String? = null,
  @Column(name = "expiry_date")
  var expiryDate: LocalDate? = null,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "reorder_level", nullable = false, precision = 12, scale = 2)
  var reorderLevel: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "fefo_allocation_run", schema = "inventoryengine")
class InventoryEngineFefoRun(
  hospitalId: UUID,
  @Column(name = "request_ref", nullable = false, length = 120)
  var requestRef: String,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "requested_qty", nullable = false, precision = 12, scale = 2)
  var requestedQty: BigDecimal,
  @Column(name = "allocated_qty", nullable = false, precision = 12, scale = 2)
  var allocatedQty: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "ran_at", nullable = false)
  var ranAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "fefo_allocation_line", schema = "inventoryengine")
class InventoryEngineFefoLine(
  hospitalId: UUID,
  @Column(name = "run_id")
  var runId: UUID? = null,
  @Column(name = "stock_item_id")
  var stockItemId: UUID? = null,
  @Column(name = "batch_no", length = 80)
  var batchNo: String? = null,
  @Column(name = "expiry_date")
  var expiryDate: LocalDate? = null,
  @Column(name = "qty", nullable = false, precision = 12, scale = 2)
  var qty: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ALLOCATED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "reorder_suggestion", schema = "inventoryengine")
class InventoryEngineReorderSuggestion(
  hospitalId: UUID,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "location", nullable = false, length = 120)
  var location: String,
  @Column(name = "current_qty", nullable = false, precision = 12, scale = 2)
  var currentQty: BigDecimal,
  @Column(name = "reorder_level", nullable = false, precision = 12, scale = 2)
  var reorderLevel: BigDecimal,
  @Column(name = "suggested_qty", nullable = false, precision = 12, scale = 2)
  var suggestedQty: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "expiry_quarantine", schema = "inventoryengine")
class InventoryEngineExpiryQuarantine(
  hospitalId: UUID,
  @Column(name = "stock_item_id")
  var stockItemId: UUID? = null,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "expiry_date", nullable = false)
  var expiryDate: LocalDate,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUARANTINED",
  @Column(name = "actioned_by")
  var actionedBy: UUID? = null,
  @Column(name = "actioned_at")
  var actionedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "stock_billing_recon", schema = "inventoryengine")
class InventoryEngineStockBillingRecon(
  hospitalId: UUID,
  @Column(name = "business_date", nullable = false)
  var businessDate: LocalDate,
  @Column(name = "stock_issued_value_inr", nullable = false, precision = 14, scale = 2)
  var stockIssuedValueInr: BigDecimal,
  @Column(name = "billed_value_inr", nullable = false, precision = 14, scale = 2)
  var billedValueInr: BigDecimal,
  @Column(name = "variance_inr", nullable = false, precision = 14, scale = 2)
  var varianceInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "reconciled_at")
  var reconciledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
