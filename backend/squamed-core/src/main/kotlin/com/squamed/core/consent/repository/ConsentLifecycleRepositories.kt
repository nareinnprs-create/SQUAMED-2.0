package com.squamed.core.consent.repository

import com.squamed.core.consent.domain.ConsentHistory
import com.squamed.core.consent.domain.ConsentTemplate
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ConsentTemplateRepository : JpaRepository<ConsentTemplate, UUID> {
  fun findByCodeAndTemplateVersionAndLanguage(
    code: String,
    templateVersion: Int,
    language: String,
  ): List<ConsentTemplate>

  fun findByCodeOrderByTemplateVersionDesc(code: String): List<ConsentTemplate>

  fun findByHospitalIdIsNullOrHospitalIdOrderByCodeAscTemplateVersionDesc(hospitalId: UUID): List<ConsentTemplate>
}

interface ConsentHistoryRepository : JpaRepository<ConsentHistory, UUID> {
  fun findByConsentIdOrderByVersionNoAsc(consentId: UUID): List<ConsentHistory>

  fun countByConsentId(consentId: UUID): Long
}
