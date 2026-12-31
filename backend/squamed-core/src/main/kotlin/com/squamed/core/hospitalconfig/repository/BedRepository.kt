package com.squamed.core.hospitalconfig.repository

import com.squamed.core.hospitalconfig.domain.Bed
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.Optional
import java.util.UUID

interface BedRepository : JpaRepository<Bed, UUID> {
  fun findByHospitalId(hospitalId: UUID): List<Bed>

  fun findByWardId(wardId: UUID): List<Bed>

  fun findByRoomId(roomId: UUID): List<Bed>

  fun findByStatus(status: String): List<Bed>

  // Row lock serializes concurrent bed allocation so two admissions cannot claim one bed.
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select b from Bed b where b.id = :id")
  fun findByIdForUpdate(
    @Param("id") id: UUID,
  ): Optional<Bed>

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select b from Bed b where b.hospitalId = :hospitalId and b.status = :status order by b.label asc")
  fun findByHospitalIdAndStatusForUpdate(
    @Param("hospitalId") hospitalId: UUID,
    @Param("status") status: String,
  ): List<Bed>
}
