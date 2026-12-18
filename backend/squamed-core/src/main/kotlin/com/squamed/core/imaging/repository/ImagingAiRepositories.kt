package com.squamed.core.imaging.repository

import com.squamed.core.imaging.domain.ImagingAiDispatch
import com.squamed.core.imaging.domain.ImagingAiRoute
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ImagingAiRouteRepository : JpaRepository<ImagingAiRoute, UUID> {
  fun findByHospitalIdAndModalityAndActiveTrue(
    hospitalId: UUID,
    modality: String,
  ): List<ImagingAiRoute>

  fun findByHospitalIdAndModalityAndListingId(
    hospitalId: UUID,
    modality: String,
    listingId: UUID,
  ): ImagingAiRoute?

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ImagingAiRoute>
}

interface ImagingAiDispatchRepository : JpaRepository<ImagingAiDispatch, UUID> {
  fun findByRadOrderId(radOrderId: UUID): ImagingAiDispatch?

  fun findByHospitalIdAndStatusOrderByCreatedAtAsc(
    hospitalId: UUID,
    status: String,
  ): List<ImagingAiDispatch>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ImagingAiDispatch>
}

interface ImagingAiFindingRepository : JpaRepository<com.squamed.core.imaging.domain.ImagingAiFinding, UUID> {
  fun findByDispatchIdOrderByCreatedAtDesc(dispatchId: UUID): List<com.squamed.core.imaging.domain.ImagingAiFinding>

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<com.squamed.core.imaging.domain.ImagingAiFinding>
}
