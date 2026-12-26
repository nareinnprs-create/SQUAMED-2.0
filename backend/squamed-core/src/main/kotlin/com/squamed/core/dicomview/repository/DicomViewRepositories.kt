package com.squamed.core.dicomview.repository

import com.squamed.core.dicomview.domain.DicomViewAnnotation
import com.squamed.core.dicomview.domain.DicomViewInstance
import com.squamed.core.dicomview.domain.DicomViewLayout
import com.squamed.core.dicomview.domain.DicomViewSeries
import com.squamed.core.dicomview.domain.DicomViewSessionEvent
import com.squamed.core.dicomview.domain.DicomViewWindowPreset
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DicomViewSeriesRepository : JpaRepository<DicomViewSeries, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DicomViewSeries>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DicomViewSeries?
}

interface DicomViewInstanceRepository : JpaRepository<DicomViewInstance, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DicomViewInstance>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DicomViewInstance?
}

interface DicomViewWindowPresetRepository : JpaRepository<DicomViewWindowPreset, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DicomViewWindowPreset>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DicomViewWindowPreset?
}

interface DicomViewAnnotationRepository : JpaRepository<DicomViewAnnotation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DicomViewAnnotation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DicomViewAnnotation?
}

interface DicomViewLayoutRepository : JpaRepository<DicomViewLayout, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DicomViewLayout>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DicomViewLayout?
}

interface DicomViewSessionEventRepository : JpaRepository<DicomViewSessionEvent, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<DicomViewSessionEvent>
}
