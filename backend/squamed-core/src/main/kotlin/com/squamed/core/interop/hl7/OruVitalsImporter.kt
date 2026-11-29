package com.squamed.core.interop.hl7

import com.squamed.core.encounter.domain.VitalSign
import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.encounter.repository.VitalSignRepository
import com.squamed.core.interop.repository.Hl7MessageLogRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

/**
 * 04.04: monitor / ventilator gateway. An ORU^R01 carries OBX observations; the ones this gateway
 * recognises are recorded as one vital-sign row, and the sending application (MSH-3) is kept as the
 * source device so a reading can be traced back to the machine that produced it.
 *
 * What is standard here: MLLP, ORU^R01, OBX, and the LOINC codes for the observations below.
 * What needs exp:E7: each vendor's own mnemonic codes and the 24 h / 8-bed soak on real hardware.
 */
@Service
class OruVitalsImporter(
  private val patientRepository: PatientRecordRepository,
  private val encounterRepository: EncounterRepository,
  private val vitalSignRepository: VitalSignRepository,
  private val messageLogRepository: Hl7MessageLogRepository,
  private val codeMapService: com.squamed.core.imaging.service.DeviceCodeMapService,
) {
  companion object {
    // LOINC observation identifiers first, then the mnemonics device vendors commonly emit.
    private val HEART_RATE = setOf("8867-4", "HR", "HEART RATE", "PULSE", "HEART_RATE")
    private val SYSTOLIC = setOf("8480-6", "NIBPSYS", "SYS", "SBP", "SYSTOLIC")
    private val DIASTOLIC = setOf("8462-4", "NIBPDIA", "DIA", "DBP", "DIASTOLIC")
    private val SPO2 = setOf("2708-6", "SPO2", "SAO2")
    private val RESP_RATE = setOf("9279-1", "RR", "RESP", "RESP_RATE")
    private val TEMPERATURE = setOf("8310-5", "TEMP", "T1", "TEMPERATURE")
    private val ETCO2 = setOf("19880-6", "ETCO2")
  }

  data class Result(
    val imported: Int,
    val patientId: UUID?,
    val encounterId: UUID?,
    val duplicate: Boolean = false,
  )

  // Own transaction: a rejected ORU must not mark the receive path rollback-only, because the
  // message log still has to record the failure (the same trap the eval harness hit).
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  fun import(
    message: Hl7Message,
    hospitalId: UUID,
  ): Result {
    // Idempotent by MSH-10: a retried device message must not double-chart a patient.
    if (messageLogRepository.existsByControlIdAndDirection(message.controlId, "INBOUND")) {
      return Result(0, null, null, duplicate = true)
    }
    val mrn =
      message
        .segment("PID")
        ?.component(3, 0)
        ?.trim()
        .orEmpty()
    require(mrn.isNotEmpty()) { "ORU_PATIENT_MRN_MISSING" }
    val patient =
      patientRepository.findByHospitalIdAndMrnIgnoreCase(hospitalId, mrn)
        ?: throw IllegalArgumentException("ORU_PATIENT_NOT_FOUND: $mrn")
    val encounter =
      encounterRepository.findByPatientId(patient.id!!).firstOrNull { it.status == "in-progress" && it.hospitalId == hospitalId }
        ?: throw IllegalStateException("ORU_NO_OPEN_ENCOUNTER: $mrn")

    val device =
      message
        .segment("MSH")
        ?.field(3)
        ?.trim()
        ?.take(80)
        ?.ifBlank { null }
    val reading = Observation()
    message.segments.filter { it.type == "OBX" }.forEach { obx ->
      val code =
        obx
          .component(3, 0)
          ?.trim()
          ?.uppercase()
          .orEmpty()
      val value = obx.field(5)?.trim().orEmpty()
      if (code.isEmpty() || value.isEmpty()) return@forEach
      reading.accept(codeMapService.resolve(hospitalId, code) ?: code, value)
    }
    require(reading.any()) { "ORU_NO_RECOGNISED_VITALS" }
    vitalSignRepository.save(
      VitalSign(
        patientId = patient.id!!,
        encounterId = encounter.id,
        recordedAt = Instant.now(),
        bloodPressureSystolic = reading.systolic,
        bloodPressureDiastolic = reading.diastolic,
        heartRate = reading.heartRate,
        respiratoryRate = reading.respiratoryRate,
        temperatureC = reading.temperatureC,
        spo2Percent = reading.spo2,
        sourceDevice = device,
        notes = "ORU^R01 ${message.controlId}",
      ),
    )
    return Result(reading.count, patient.id, encounter.id)
  }

  private class Observation {
    var heartRate: Int? = null
    var systolic: Int? = null
    var diastolic: Int? = null
    var spo2: Int? = null
    var respiratoryRate: Int? = null
    var temperatureC: BigDecimal? = null
    var etco2: Int? = null
    var count: Int = 0

    fun any(): Boolean = count > 0

    fun accept(
      // The field name is already canonical here: a hospital map or the built-in table resolved it.
      code: String,
      value: String,
    ) {
      val number = value.toBigDecimalOrNull() ?: return
      when (code) {
        in HEART_RATE -> heartRate = number.toInt()
        in SYSTOLIC -> systolic = number.toInt()
        in DIASTOLIC -> diastolic = number.toInt()
        in SPO2 -> spo2 = number.toInt()
        in RESP_RATE -> respiratoryRate = number.toInt()
        in TEMPERATURE -> temperatureC = number
        in ETCO2 -> etco2 = number.toInt()
        else -> return
      }
      count++
    }
  }
}
