package com.squamed.core.pharmacy.repository

import com.squamed.core.pharmacy.domain.ScheduleHRegisterEntry
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ScheduleHRegisterRepository : JpaRepository<ScheduleHRegisterEntry, UUID> {
  fun findByHospitalIdOrderByDispensedAtDesc(hospitalId: UUID): List<ScheduleHRegisterEntry>

  fun findBySaleId(saleId: UUID): List<ScheduleHRegisterEntry>
}
