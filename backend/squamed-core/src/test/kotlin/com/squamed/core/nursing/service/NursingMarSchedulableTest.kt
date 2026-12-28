package com.squamed.core.nursing.service

import com.squamed.core.encounter.domain.Prescription
import com.squamed.core.encounter.repository.PrescriptionRepository
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.ipd.domain.Admission
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.masterdata.repository.DrugRepository
import com.squamed.core.nursing.repository.AssessmentTemplateRepository
import com.squamed.core.nursing.repository.CarePlanTemplateRepository
import com.squamed.core.nursing.repository.DeteriorationBundleRepository
import com.squamed.core.nursing.repository.EarlyWarningScoreRepository
import com.squamed.core.nursing.repository.InfusionPumpRecordRepository
import com.squamed.core.nursing.repository.MedicationAdministrationRecordRepository
import com.squamed.core.nursing.repository.NursingAssessmentRepository
import com.squamed.core.nursing.repository.NursingCarePlanRepository
import com.squamed.core.nursing.repository.NursingHandoverRepository
import com.squamed.core.nursing.repository.NursingNoteRepository
import com.squamed.core.nursing.repository.RiskAssessmentRepository
import com.squamed.core.nursing.repository.RiskScaleRepository
import com.squamed.core.nursing.repository.VitalsEntryRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.task.service.TaskService
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.Optional
import java.util.UUID

class NursingMarSchedulableTest {
  private val prescriptionRepository = mockk<PrescriptionRepository>()
  private val patientRecordRepository = mockk<PatientRecordRepository>()
  private val admissionRepository = mockk<AdmissionRepository>()
  private val service =
    NursingService(
      mockk<NursingAssessmentRepository>(relaxed = true),
      mockk<NursingCarePlanRepository>(relaxed = true),
      mockk<NursingNoteRepository>(relaxed = true),
      mockk<NursingHandoverRepository>(relaxed = true),
      mockk<VitalsEntryRepository>(relaxed = true),
      mockk<MedicationAdministrationRecordRepository>(relaxed = true),
      mockk<RiskAssessmentRepository>(relaxed = true),
      mockk<AssessmentTemplateRepository>(relaxed = true),
      mockk<CarePlanTemplateRepository>(relaxed = true),
      mockk<RiskScaleRepository>(relaxed = true),
      prescriptionRepository,
      mockk<DrugRepository>(relaxed = true),
      patientRecordRepository,
      mockk<TaskService>(relaxed = true),
      mockk<DomainEventPublisher>(relaxed = true),
      mockk<InfusionPumpRecordRepository>(relaxed = true),
      mockk<EarlyWarningScoreRepository>(relaxed = true),
      mockk<DeteriorationBundleRepository>(relaxed = true),
      admissionRepository,
    )
  private val hospitalId = UUID.randomUUID()
  private val patientId = UUID.randomUUID()

  @Test
  fun `lists only active prescriptions with scheduling metadata for a patient`() {
    val patient =
      PatientRecord(
        hospitalId = hospitalId,
        mrn = "MRN-1",
        firstName = "Asha",
        lastName = "Rao",
        dateOfBirth = LocalDate.of(1990, 1, 1),
        gender = "female",
      )
    val active = Prescription(patientId = patientId, drugName = "Paracetamol", dose = "500 mg", route = "PO", frequency = "BD", status = "prescribed")
    val stopped = Prescription(patientId = patientId, drugName = "Old drug", status = "stopped")
    every { patientRecordRepository.findById(patientId) } returns Optional.of(patient)
    every { prescriptionRepository.findByPatientId(patientId) } returns listOf(active, stopped)

    val rows = service.schedulablePrescriptions(patientId, null, hospitalId)

    assertEquals(1, rows.size)
    val row = rows.single()
    assertEquals("Paracetamol", row.drugName)
    assertEquals(12L, row.intervalHours)
    assertFalse(row.isPrn)
    assertTrue(row.status == "prescribed")
  }

  @Test
  fun `resolves patient from admission when admissionId is supplied`() {
    val admissionId = UUID.randomUUID()
    val admission = Admission(hospitalId = hospitalId, patientId = patientId)
    admission.id = admissionId
    val patient =
      PatientRecord(
        hospitalId = hospitalId,
        mrn = "MRN-2",
        firstName = "Ravi",
        lastName = "Kumar",
        dateOfBirth = LocalDate.of(1985, 6, 1),
        gender = "male",
      )
    val prn = Prescription(patientId = patientId, drugName = "Morphine", isPrn = true, status = "active")
    every { admissionRepository.findById(admissionId) } returns Optional.of(admission)
    every { patientRecordRepository.findById(patientId) } returns Optional.of(patient)
    every { prescriptionRepository.findByPatientId(patientId) } returns listOf(prn)

    val rows = service.schedulablePrescriptions(null, admissionId, hospitalId)

    assertEquals(1, rows.size)
    assertTrue(rows.single().isPrn)
    assertEquals(null, rows.single().intervalHours)
  }
}
