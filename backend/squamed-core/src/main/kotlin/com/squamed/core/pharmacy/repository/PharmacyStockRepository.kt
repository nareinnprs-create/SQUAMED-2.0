package com.squamed.core.pharmacy.repository

import com.squamed.core.pharmacy.domain.PharmacyStock
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.Optional
import java.util.UUID

interface PharmacyStockRepository : JpaRepository<PharmacyStock, UUID> {
  // 00.04 tenant sweep: null-safe hospital scope (U9) — admin callers pass null.
  @Query("select s from PharmacyStock s where (:hid is null or s.hospitalId = :hid) and lower(s.drugName) like lower(concat('%', :drugName, '%'))")
  fun findByDrugNameContainingIgnoreCase(
    @Param("hid") hospitalId: UUID?,
    @Param("drugName") drugName: String,
  ): List<PharmacyStock>

  @Query("select s from PharmacyStock s where (:hid is null or s.hospitalId = :hid) and s.isActive = true")
  fun findByIsActiveTrue(
    @Param("hid") hospitalId: UUID?,
  ): List<PharmacyStock>

  @Query("select s from PharmacyStock s where (:hid is null or s.hospitalId = :hid)")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<PharmacyStock>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PharmacyStock?

  fun findByDrugId(drugId: UUID): List<PharmacyStock>

  // Row locks serialize stock decrements for dispense and OPD sale (prevents oversell).
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from PharmacyStock s where s.id = :id")
  fun findByIdForUpdate(
    @Param("id") id: UUID,
  ): Optional<PharmacyStock>

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from PharmacyStock s where s.id = :id and s.hospitalId = :hospitalId")
  fun findByIdAndHospitalIdForUpdate(
    @Param("id") id: UUID,
    @Param("hospitalId") hospitalId: UUID,
  ): PharmacyStock?

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from PharmacyStock s where s.drugId = :drugId")
  fun findByDrugIdForUpdate(
    @Param("drugId") drugId: UUID,
  ): List<PharmacyStock>

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from PharmacyStock s where (:hid is null or s.hospitalId = :hid) and s.isActive = true and s.barcode = :barcode")
  fun findByBarcodeForUpdate(
    @Param("hid") hospitalId: UUID?,
    @Param("barcode") barcode: String,
  ): List<PharmacyStock>

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from PharmacyStock s where s.hospitalId = :hospitalId and s.isActive = true and s.barcode = :barcode")
  fun findByHospitalIdAndBarcodeForUpdate(
    @Param("hospitalId") hospitalId: UUID,
    @Param("barcode") barcode: String,
  ): List<PharmacyStock>
}
