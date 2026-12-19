package com.squamed.core.masterdata.repository

import com.squamed.core.masterdata.domain.Drug
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.util.UUID

interface DrugRepository : JpaRepository<Drug, UUID> {
  fun findByIsActiveTrue(): List<Drug>

  fun findByIsActive(
    isActive: Boolean,
    pageable: Pageable,
  ): Page<Drug>

  fun findByCode(code: String): List<Drug>

  // 02.07 safety engine: exact-master lookup for free-text prescriptions (name -> generic -> brand).
  fun findFirstByCodeIgnoreCaseAndIsActiveTrue(code: String): Drug?

  fun findFirstByGenericNameIgnoreCaseAndIsActiveTrue(genericName: String): Drug?

  fun findFirstByBrandNameIgnoreCaseAndIsActiveTrue(brandName: String): Drug?

  fun findByNameContainingIgnoreCase(name: String): List<Drug>

  @Query(
    "select d from Drug d where lower(d.name) like lower(:name) or lower(d.code) like lower(:code) " +
      "or lower(coalesce(d.saltComposition, '')) like lower(:name) or lower(coalesce(d.manufacturer, '')) like lower(:name) " +
      "or lower(coalesce(d.brandName, '')) like lower(:name)",
  )
  fun search(
    name: String,
    code: String,
    pageable: Pageable,
  ): Page<Drug>

  @Query(
    "select d from Drug d where (lower(d.name) like lower(:name) or lower(d.code) like lower(:code) " +
      "or lower(coalesce(d.saltComposition, '')) like lower(:name) or lower(coalesce(d.manufacturer, '')) like lower(:name) " +
      "or lower(coalesce(d.brandName, '')) like lower(:name)) and d.isActive = :isActive",
  )
  fun search(
    name: String,
    code: String,
    isActive: Boolean,
    pageable: Pageable,
  ): Page<Drug>
}
