package com.squamed.core.patientengage.repository

import com.squamed.core.patientengage.domain.EngagementCampaign
import com.squamed.core.patientengage.domain.EngagementMessage
import com.squamed.core.patientengage.domain.FeedbackResponse
import com.squamed.core.patientengage.domain.MessageTemplate
import com.squamed.core.patientengage.domain.PatientPreference
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface MessageTemplateRepository : JpaRepository<MessageTemplate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MessageTemplate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MessageTemplate?

  fun findByHospitalIdAndTemplateKeyAndLanguageCode(
    hospitalId: UUID,
    templateKey: String,
    languageCode: String,
  ): MessageTemplate?

  fun findByHospitalIdAndTemplateKeyOrderByIsActiveDescLanguageCodeAsc(
    hospitalId: UUID,
    templateKey: String,
  ): List<MessageTemplate>
}

interface EngagementCampaignRepository : JpaRepository<EngagementCampaign, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EngagementCampaign>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EngagementCampaign?
}

interface EngagementMessageRepository : JpaRepository<EngagementMessage, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EngagementMessage>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EngagementMessage?

  fun countByHospitalIdAndStatus(
    hospitalId: UUID,
    status: String,
  ): Long
}

interface PatientPreferenceRepository : JpaRepository<PatientPreference, UUID> {
  fun findByHospitalIdOrderByUpdatedAtDesc(hospitalId: UUID): List<PatientPreference>

  fun findByHospitalIdAndPatientId(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientPreference?
}

interface FeedbackResponseRepository : JpaRepository<FeedbackResponse, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<FeedbackResponse>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): FeedbackResponse?
}
