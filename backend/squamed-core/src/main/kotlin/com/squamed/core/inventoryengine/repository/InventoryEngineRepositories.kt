package com.squamed.core.inventoryengine.repository

import com.squamed.core.inventoryengine.domain.InventoryEngineExpiryQuarantine
import com.squamed.core.inventoryengine.domain.InventoryEngineFefoLine
import com.squamed.core.inventoryengine.domain.InventoryEngineFefoRun
import com.squamed.core.inventoryengine.domain.InventoryEngineReorderSuggestion
import com.squamed.core.inventoryengine.domain.InventoryEngineStockBillingRecon
import com.squamed.core.inventoryengine.domain.InventoryEngineStockItem
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface InventoryEngineStockItemRepository : JpaRepository<InventoryEngineStockItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InventoryEngineStockItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InventoryEngineStockItem?
}

interface InventoryEngineFefoRunRepository : JpaRepository<InventoryEngineFefoRun, UUID> {
  fun findByHospitalIdOrderByRanAtDesc(hospitalId: UUID): List<InventoryEngineFefoRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InventoryEngineFefoRun?
}

interface InventoryEngineFefoLineRepository : JpaRepository<InventoryEngineFefoLine, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InventoryEngineFefoLine>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InventoryEngineFefoLine?
}

interface InventoryEngineReorderSuggestionRepository : JpaRepository<InventoryEngineReorderSuggestion, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InventoryEngineReorderSuggestion>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InventoryEngineReorderSuggestion?
}

interface InventoryEngineExpiryQuarantineRepository : JpaRepository<InventoryEngineExpiryQuarantine, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InventoryEngineExpiryQuarantine>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InventoryEngineExpiryQuarantine?
}

interface InventoryEngineStockBillingReconRepository : JpaRepository<InventoryEngineStockBillingRecon, UUID> {
  fun findByHospitalIdOrderByBusinessDateDesc(hospitalId: UUID): List<InventoryEngineStockBillingRecon>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InventoryEngineStockBillingRecon?
}
