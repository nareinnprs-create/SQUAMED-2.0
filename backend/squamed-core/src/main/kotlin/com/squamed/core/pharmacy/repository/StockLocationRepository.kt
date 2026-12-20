package com.squamed.core.pharmacy.repository

import com.squamed.core.pharmacy.domain.StockLocation
import org.springframework.data.jpa.repository.JpaRepository

interface StockLocationRepository : JpaRepository<StockLocation, String> {
  fun findAllByOrderBySortOrderAscCodeAsc(): List<StockLocation>
}
