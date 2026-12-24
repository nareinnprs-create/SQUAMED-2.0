package com.squamed.core.configstudio.repository

import com.squamed.core.configstudio.domain.ConfigTemplate
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ConfigTemplateRepository : JpaRepository<ConfigTemplate, UUID> {
  fun findByHospitalIdOrderByTemplateKeyAscTemplateVersionDesc(hospitalId: UUID): List<ConfigTemplate>

  fun findByHospitalIdAndTemplateKeyOrderByTemplateVersionDesc(
    hospitalId: UUID,
    templateKey: String,
  ): List<ConfigTemplate>

  fun findFirstByHospitalIdAndTemplateKeyOrderByTemplateVersionDesc(
    hospitalId: UUID,
    templateKey: String,
  ): ConfigTemplate?

  fun findByHospitalIdAndTemplateKeyAndStatus(
    hospitalId: UUID,
    templateKey: String,
    status: String,
  ): List<ConfigTemplate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ConfigTemplate?
}
