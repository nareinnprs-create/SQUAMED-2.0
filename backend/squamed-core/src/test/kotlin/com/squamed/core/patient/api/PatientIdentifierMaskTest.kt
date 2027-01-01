package com.squamed.core.patient.api

import com.squamed.core.patient.domain.PatientIdentifier
import com.squamed.core.patient.domain.PatientRecord
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class PatientIdentifierMaskTest {
  private fun patient() =
    PatientRecord(
      hospitalId = UUID.randomUUID(),
      mrn = "MRN-1",
      firstName = "Asha",
      lastName = "Rao",
      dateOfBirth = LocalDate.of(1990, 1, 1),
      gender = "female",
      idType = "AADHAAR",
      idNumber = "123456781234",
    )

  @Test
  fun `identifier DTO masks aadhaar value and keeps identifier type`() {
    val entity =
      PatientIdentifier(
        patientId = UUID.randomUUID(),
        idType = "AADHAAR",
        idValue = "1234 5678 1234",
      )
    val dto = PatientIdentifierDto.from(entity)
    assertEquals("AADHAAR", dto.idType)
    assertEquals("XXXX-XXXX-1234", dto.idValue)
  }

  @Test
  fun `non aadhaar identifiers are returned unchanged`() {
    val entity =
      PatientIdentifier(
        patientId = UUID.randomUUID(),
        idType = "ABHA",
        idValue = "12345678901234",
      )
    assertEquals("12345678901234", PatientIdentifierDto.from(entity).idValue)
  }

  @Test
  fun `patient detail masks legacy id number and identifier list`() {
    val detail =
      PatientDetailDto.from(
        entity = patient(),
        identifiers =
          listOf(
            PatientIdentifierDto(idType = "AADHAAR", idValue = "123456781234"),
            PatientIdentifierDto(idType = "MRN", idValue = "MRN-1"),
          ),
        contactPoints = emptyList(),
        addresses = emptyList(),
        allergies = emptyList(),
        conditions = emptyList(),
        notes = emptyList(),
      )
    assertEquals("AADHAAR", detail.idType)
    assertEquals("XXXX-XXXX-1234", detail.idNumber)
    assertEquals("XXXX-XXXX-1234", detail.identifiers[0].idValue)
    assertEquals("AADHAAR", detail.identifiers[0].idType)
    assertEquals("MRN-1", detail.identifiers[1].idValue)
  }

  @Test
  fun `null aadhaar value stays null`() {
    assertNull(PatientIdentifierDto(idType = "AADHAAR", idValue = null).masked().idValue)
  }
}
