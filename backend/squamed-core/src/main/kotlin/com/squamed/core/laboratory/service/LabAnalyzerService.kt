package com.squamed.core.laboratory.service

import com.squamed.core.interop.hl7.Hl7Message
import com.squamed.core.interop.hl7.Hl7Messages
import com.squamed.core.laboratory.api.CreateLabOrderDto
import com.squamed.core.laboratory.api.LabTestInput
import com.squamed.core.laboratory.api.LabTestResultInput
import com.squamed.core.laboratory.repository.LabOrderRepository
import com.squamed.core.laboratory.repository.LabTestRequestRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/** HL7 v2 inbound analyzer lane: ORM^O01 creates lab orders, ORU^R01 imports results. */
@Service
class LabAnalyzerService(
  private val labService: LabService,
  private val labOrderRepository: LabOrderRepository,
  private val labTestRequestRepository: LabTestRequestRepository,
  private val patientRecordRepository: PatientRecordRepository,
  @Value("\${squamed.lab.hl7-inbound.enabled:true}") private val enabled: Boolean,
) {
  fun config(): Map<String, Any?> =
    mapOf(
      "enabled" to enabled,
      "supportedMessages" to listOf("ORM^O01", "ORU^R01"),
      "transport" to "HL7V2",
    )

  @Transactional
  fun receiveHl7(
    raw: String,
    hospitalId: UUID?,
    actorId: UUID?,
  ): Map<String, Any?> {
    if (!enabled) throw IllegalStateException("LAB_HL7_INBOUND_DISABLED")
    val message = Hl7Messages.parse(raw)
    require(message.segment("MSH") != null) { "INVALID_HL7_MESSAGE" }
    val type = message.messageType ?: throw IllegalArgumentException("LAB_HL7_MESSAGE_TYPE_REQUIRED")
    return when {
      type.startsWith("ORM", ignoreCase = true) -> importOrder(message, hospitalId, actorId)
      type.startsWith("ORU", ignoreCase = true) -> importResults(message, hospitalId, actorId)
      else -> throw IllegalArgumentException("LAB_HL7_MESSAGE_TYPE_UNSUPPORTED")
    }
  }

  private fun importOrder(
    message: Hl7Message,
    hospitalId: UUID?,
    actorId: UUID?,
  ): Map<String, Any?> {
    val pid = message.segment("PID") ?: throw IllegalArgumentException("LAB_HL7_PID_REQUIRED")
    val identifier = pid.component(3, 0)?.trim().orEmpty()
    if (identifier.isEmpty()) throw IllegalArgumentException("LAB_HL7_PATIENT_REQUIRED")
    val patient =
      patientRecordRepository.findByMrnIgnoreCase(identifier)
        ?: runCatching { UUID.fromString(identifier) }.getOrNull()?.let { patientRecordRepository.findById(it).orElse(null) }
        ?: throw IllegalArgumentException("LAB_HL7_PATIENT_NOT_FOUND")
    val targetHospital = hospitalId ?: patient.hospitalId ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")
    val tests =
      message.segments
        .filter { it.type == "OBR" }
        .mapNotNull { obr ->
          val code = obr.component(4, 0)?.trim().orEmpty()
          if (code.isEmpty()) return@mapNotNull null
          val name = obr.component(4, 1)?.trim()?.ifEmpty { null } ?: code
          LabTestInput(testCode = code, testName = name)
        }
    if (tests.isEmpty()) throw IllegalArgumentException("LAB_HL7_NO_ORDER_TESTS")
    val priorityRaw =
      message
        .segment("OBR")
        ?.field(5)
        ?.trim()
        ?.lowercase()
        .orEmpty()
    val priority =
      when (priorityRaw) {
        "stat", "s", "emergency" -> "emergency"
        "urgent", "u" -> "urgent"
        else -> "routine"
      }
    val detail =
      labService.createOrder(
        patientId = patient.id!!,
        encounterId = null,
        dto =
          CreateLabOrderDto(
            patientId = patient.id!!,
            tests = tests,
            priority = priority,
            orderedBy = actorId,
            hospitalId = targetHospital,
          ),
        hospitalId = targetHospital,
      )
    return mapOf(
      "status" to "ACCEPTED",
      "messageType" to message.messageType,
      "orderId" to detail.order.id,
      "orderNumber" to detail.order.orderNumber,
      "testsImported" to detail.tests.size,
    )
  }

  private fun importResults(
    message: Hl7Message,
    hospitalId: UUID?,
    actorId: UUID?,
  ): Map<String, Any?> {
    val obr = message.segment("OBR") ?: throw IllegalArgumentException("LAB_HL7_OBR_REQUIRED")
    val orderNumber =
      listOfNotNull(obr.component(2, 0), obr.component(3, 0), obr.field(2), obr.field(3))
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() }
        ?: throw IllegalArgumentException("LAB_HL7_ORDER_NUMBER_REQUIRED")
    val order = labOrderRepository.findByOrderNumber(orderNumber).orElseThrow { IllegalArgumentException("LAB_HL7_ORDER_NOT_FOUND") }
    if (hospitalId != null && order.hospitalId != hospitalId) throw IllegalArgumentException("LAB_HL7_ORDER_NOT_FOUND")
    val orderId = order.id!!
    when (order.status) {
      "ordered" -> {
        labService.collectSpecimen(orderId, actorId)
        labService.receiveSpecimen(orderId)
        labService.startProcessing(orderId)
      }

      "collected" -> {
        labService.receiveSpecimen(orderId)
        labService.startProcessing(orderId)
      }

      "received" -> {
        labService.startProcessing(orderId)
      }

      "processing" -> {
        Unit
      }

      else -> {
        throw IllegalArgumentException("LAB_ORDER_WRONG_STATUS")
      }
    }
    val requests = labTestRequestRepository.findByLabOrderId(orderId)
    val obxRows = message.segments.filter { it.type == "OBX" }
    if (obxRows.isEmpty()) throw IllegalArgumentException("LAB_HL7_NO_RESULTS")
    val inputs =
      obxRows.mapNotNull { obx ->
        val testCode = obx.component(3, 0)?.trim().orEmpty()
        val value = obx.field(5)?.trim().orEmpty()
        if (value.isEmpty()) return@mapNotNull null
        val request =
          requests.firstOrNull { it.testCode.equals(testCode, ignoreCase = true) }
            ?: requests.singleOrNull()
            ?: return@mapNotNull null
        LabTestResultInput(
          testRequestId = request.id!!,
          resultValue = value,
          unit = obx.component(6, 0)?.trim()?.ifEmpty { null },
          referenceRange = null,
          isAbnormal = null,
        )
      }
    if (inputs.isEmpty()) throw IllegalArgumentException("LAB_HL7_NO_RESULTS")
    val detail = labService.enterResults(orderId, inputs, enteredBy = actorId, enteredVia = "HL7")
    return mapOf(
      "status" to "ACCEPTED",
      "messageType" to message.messageType,
      "orderId" to orderId,
      "orderNumber" to detail.order.orderNumber,
      "resultsImported" to inputs.size,
    )
  }
}
