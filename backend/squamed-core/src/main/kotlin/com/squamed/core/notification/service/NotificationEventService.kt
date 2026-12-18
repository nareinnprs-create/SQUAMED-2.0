package com.squamed.core.notification.service

import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.notification.api.NotificationDispatchDto
import com.squamed.core.notification.api.NotificationRequestView
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

/**
 * Event-to-notification bridge: business services call [notifyPatient] after the state change.
 * Runs in a REQUIRES_NEW transaction and swallows failures so a notification problem can never
 * roll back or block an appointment, discharge, lab result or payment.
 */
@Service
class NotificationEventService(
  private val dispatchService: NotificationDispatchService,
  private val patientRecordRepository: PatientRecordRepository,
  private val hospitalRepository: HospitalRepository,
  transactionManager: PlatformTransactionManager,
) {
  private val logger = LoggerFactory.getLogger(javaClass)
  private val txTemplate =
    TransactionTemplate(transactionManager).apply {
      propagationBehavior = TransactionDefinition.PROPAGATION_REQUIRES_NEW
    }

  fun notifyPatient(
    patientId: UUID,
    hospitalId: UUID?,
    templateCode: String,
    variables: Map<String, String> = emptyMap(),
    actorId: UUID? = null,
    preferredChannel: String? = null,
  ): NotificationRequestView? {
    return try {
      val patient = patientRecordRepository.findById(patientId).orElse(null) ?: return null
      val hid = hospitalId ?: patient.hospitalId
      val channel = chooseChannel(patient, preferredChannel)
      val address = addressFor(patient, channel) ?: return null
      val vars = linkedMapOf<String, String>()
      vars["patientName"] = patientName(patient)
      vars["mrn"] = patient.mrn
      hid?.let { id ->
        hospitalRepository.findById(id).orElse(null)?.let { hospital -> vars["hospitalName"] = hospital.name }
      }
      variables.forEach { (key, value) -> vars[key] = value }
      val dto =
        NotificationDispatchDto(
          hospitalId = hid,
          patientId = patientId,
          recipientAddress = address,
          channel = channel,
          type = templateCode,
          templateCode = templateCode,
          variables = vars,
        )
      var result: NotificationRequestView? = null
      txTemplate.executeWithoutResult { result = dispatchService.dispatch(dto, actorId) }
      result
    } catch (e: Exception) {
      logger.warn("Notification {} for patient {} skipped: {}", templateCode, patientId, e.message)
      null
    }
  }

  private fun chooseChannel(
    patient: PatientRecord,
    preferred: String?,
  ): String {
    val candidate =
      preferred?.lowercase()?.ifEmpty { null } ?: when (patient.communicationPreference.lowercase()) {
        "email" -> "email"
        "whatsapp" -> "whatsapp"
        "sms" -> "sms"
        else -> "sms"
      }
    if (addressFor(patient, candidate) != null) return candidate
    return when (candidate) {
      "email" -> if (addressFor(patient, "sms") != null) "sms" else candidate
      else -> if (addressFor(patient, "email") != null) "email" else candidate
    }
  }

  private fun addressFor(
    patient: PatientRecord,
    channel: String,
  ): String? =
    when (channel) {
      "email" -> patient.email?.trim()?.ifEmpty { null }
      "sms", "whatsapp", "push" -> patient.phone?.trim()?.ifEmpty { null } ?: patient.alternatePhone?.trim()?.ifEmpty { null }
      else -> null
    }

  private fun patientName(patient: PatientRecord): String =
    listOfNotNull(patient.firstName, patient.lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { patient.mrn }
}
