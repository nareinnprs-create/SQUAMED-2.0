package com.squamed.core.medsafety.repository

import com.squamed.core.medsafety.domain.DrugAlias
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DrugAliasRepository : JpaRepository<DrugAlias, UUID> {
  fun findByIsActiveTrue(): List<DrugAlias>

  fun findFirstByAliasIgnoreCaseAndIsActiveTrue(alias: String): DrugAlias?

  fun findByDrugCodeIgnoreCaseAndIsActiveTrue(drugCode: String): List<DrugAlias>
}
