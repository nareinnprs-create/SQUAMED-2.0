package com.squamed.core.patient360plus.repository

import com.squamed.core.patient360plus.domain.Patient360PlusCareGap
import com.squamed.core.patient360plus.domain.Patient360PlusSectionView
import com.squamed.core.patient360plus.domain.Patient360PlusSummaryCache
import com.squamed.core.patient360plus.domain.Patient360PlusTimelineEvent
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface Patient360PlusSectionViewRepository : JpaRepository<Patient360PlusSectionView, UUID> {
  fun findByHospitalIdOrderByLastViewedAtDesc(hospitalId: UUID): List<Patient360PlusSectionView>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Patient360PlusSectionView?
}

interface Patient360PlusCareGapRepository : JpaRepository<Patient360PlusCareGap, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<Patient360PlusCareGap>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Patient360PlusCareGap?
}

interface Patient360PlusSummaryCacheRepository : JpaRepository<Patient360PlusSummaryCache, UUID> {
  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<Patient360PlusSummaryCache>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Patient360PlusSummaryCache?
}

interface Patient360PlusTimelineEventRepository : JpaRepository<Patient360PlusTimelineEvent, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<Patient360PlusTimelineEvent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): Patient360PlusTimelineEvent?
}
