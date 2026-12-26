package com.squamed.core.deeplinks.repository

import com.squamed.core.deeplinks.domain.DeepLinksDepartmentShortcut
import com.squamed.core.deeplinks.domain.DeepLinksRoute
import com.squamed.core.deeplinks.domain.DeepLinksSpecialtyPageView
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DeepLinksRouteRepository : JpaRepository<DeepLinksRoute, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DeepLinksRoute>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DeepLinksRoute?
}

interface DeepLinksSpecialtyPageViewRepository : JpaRepository<DeepLinksSpecialtyPageView, UUID> {
  fun findByHospitalIdOrderByViewedAtDesc(hospitalId: UUID): List<DeepLinksSpecialtyPageView>
}

interface DeepLinksDepartmentShortcutRepository : JpaRepository<DeepLinksDepartmentShortcut, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DeepLinksDepartmentShortcut>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DeepLinksDepartmentShortcut?
}
