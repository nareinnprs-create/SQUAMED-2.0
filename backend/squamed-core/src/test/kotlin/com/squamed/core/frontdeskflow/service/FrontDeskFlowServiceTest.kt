package com.squamed.core.frontdeskflow.service

import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.frontdeskflow.api.FrontDeskFlowRegistrationStatusRequest
import com.squamed.core.frontdeskflow.domain.FrontDeskFlowRegistrationDraft
import com.squamed.core.frontdeskflow.repository.FrontDeskFlowAdvanceCollectionRepository
import com.squamed.core.frontdeskflow.repository.FrontDeskFlowCounterPrintJobRepository
import com.squamed.core.frontdeskflow.repository.FrontDeskFlowCounterSessionRepository
import com.squamed.core.frontdeskflow.repository.FrontDeskFlowPatientSearchLogRepository
import com.squamed.core.frontdeskflow.repository.FrontDeskFlowRegistrationDraftRepository
import com.squamed.core.frontdeskflow.repository.FrontDeskFlowTokenIssueRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.Optional
import java.util.UUID

class FrontDeskFlowServiceTest {
  private val sessionRepository = mockk<FrontDeskFlowCounterSessionRepository>(relaxed = true)
  private val searchLogRepository = mockk<FrontDeskFlowPatientSearchLogRepository>(relaxed = true)
  private val draftRepository = mockk<FrontDeskFlowRegistrationDraftRepository>()
  private val tokenRepository = mockk<FrontDeskFlowTokenIssueRepository>(relaxed = true)
  private val advanceRepository = mockk<FrontDeskFlowAdvanceCollectionRepository>(relaxed = true)
  private val printRepository = mockk<FrontDeskFlowCounterPrintJobRepository>(relaxed = true)
  private val patientRecordRepository = mockk<PatientRecordRepository>()
  private val domainEventPublisher = mockk<DomainEventPublisher>(relaxed = true)
  private val service =
    FrontDeskFlowService(
      sessionRepository,
      searchLogRepository,
      draftRepository,
      tokenRepository,
      advanceRepository,
      printRepository,
      patientRecordRepository,
      domainEventPublisher,
    )
  private val hospitalId = UUID.randomUUID()
  private val draftId = UUID.randomUUID()

  @BeforeEach
  fun setUp() {
    val draft = FrontDeskFlowRegistrationDraft(hospitalId = hospitalId, fullName = "Asha Rao")
    draft.id = draftId
    every { draftRepository.findByIdAndHospitalId(draftId, hospitalId) } returns draft
    every { draftRepository.save(any()) } answers { firstArg<FrontDeskFlowRegistrationDraft>() }
  }

  @Test
  fun `marking a draft registered without a patient is rejected`() {
    val error =
      assertThrows(IllegalArgumentException::class.java) {
        service.updateRegistrationDraftStatus(
          draftId,
          hospitalId,
          FrontDeskFlowRegistrationStatusRequest(status = "REGISTERED", patientId = null),
        )
      }
    assertEquals("FRONTDESKFLOW_PATIENT_REQUIRED", error.message)
  }

  @Test
  fun `marking a draft registered requires an existing patient in the hospital`() {
    val patientId = UUID.randomUUID()
    every { patientRecordRepository.findById(patientId) } returns Optional.empty()
    val error =
      assertThrows(IllegalArgumentException::class.java) {
        service.updateRegistrationDraftStatus(
          draftId,
          hospitalId,
          FrontDeskFlowRegistrationStatusRequest(status = "REGISTERED", patientId = patientId),
        )
      }
    assertEquals("FRONTDESKFLOW_PATIENT_NOT_FOUND", error.message)
  }

  @Test
  fun `marking a draft registered with a valid patient links the patient and publishes the event`() {
    val patientId = UUID.randomUUID()
    val patient =
      PatientRecord(
        hospitalId = hospitalId,
        mrn = "MRN-1",
        firstName = "Asha",
        lastName = "Rao",
        dateOfBirth = LocalDate.of(1990, 1, 1),
        gender = "female",
      )
    every { patientRecordRepository.findById(patientId) } returns Optional.of(patient)

    val result =
      service.updateRegistrationDraftStatus(
        draftId,
        hospitalId,
        FrontDeskFlowRegistrationStatusRequest(status = "REGISTERED", patientId = patientId),
      )

    assertEquals("REGISTERED", result.status)
    assertEquals(patientId, result.patientId)
    verify(exactly = 1) { domainEventPublisher.publish(any()) }
  }
}
