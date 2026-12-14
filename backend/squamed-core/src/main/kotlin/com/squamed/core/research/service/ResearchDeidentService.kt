package com.squamed.core.research.service

import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.time.LocalDate
import java.util.UUID

data class DeidentifiedPatient(
  /** Stable within this hospital + salt, meaningless outside it. */
  val pseudonym: String,
  val ageBand: String,
  val gender: String,
  val birthYear: Int,
  val encounters: Int,
  val admissions: Int,
)

data class DeidentifiedCohortView(
  val hospitalId: UUID,
  val salt: String,
  val size: Int,
  val patients: List<DeidentifiedPatient>,
)

/**
 * H4.4: a research-grade extract. Direct identifiers never leave the database - no name, MRN, phone,
 * address or exact date of birth - and the patient key is a salted hash, so two extracts can be joined
 * only by whoever holds the salt.
 */
@Service
class ResearchDeidentService(
  private val patientRepository: PatientRecordRepository,
  private val encounterRepository: EncounterRepository,
  private val admissionRepository: AdmissionRepository,
  @Value("\${squamed.research.salt:local-dev-salt}") private val salt: String,
) {
  @Transactional(readOnly = true)
  fun cohort(
    hospitalId: UUID,
    limit: Int,
  ): DeidentifiedCohortView {
    val capped = limit.coerceIn(1, 500)
    val rows =
      patientRepository
        .findAll()
        .asSequence()
        .filter { it.hospitalId == hospitalId }
        .take(capped)
        .map { patient ->
          val id = patient.id!!
          val age = LocalDate.now().year - patient.dateOfBirth.year
          DeidentifiedPatient(
            pseudonym = pseudonym(id),
            ageBand = band(age),
            gender = patient.gender,
            birthYear = patient.dateOfBirth.year,
            encounters = encounterRepository.findByPatientId(id).size,
            admissions = admissionRepository.findByPatientId(id, hospitalId).size,
          )
        }.toList()
    return DeidentifiedCohortView(
      hospitalId = hospitalId,
      salt = "salted-sha256",
      size = rows.size,
      patients = rows,
    )
  }

  private fun pseudonym(id: UUID): String {
    val digest = MessageDigest.getInstance("SHA-256").digest("$salt:$id".toByteArray())
    return digest.take(8).joinToString("") { "%02x".format(it) }
  }

  private fun band(age: Int): String {
    if (age < 0) return "unknown"
    val lower = (age / 10) * 10
    return "$lower-${lower + 9}"
  }
}
