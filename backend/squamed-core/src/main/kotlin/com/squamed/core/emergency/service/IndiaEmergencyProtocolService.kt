package com.squamed.core.emergency.service

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.emergency.api.IndiaProtocolApplicationView
import com.squamed.core.emergency.api.IndiaProtocolApplyDto
import com.squamed.core.emergency.api.IndiaProtocolStepDto
import com.squamed.core.emergency.api.IndiaProtocolStepUpdateDto
import com.squamed.core.emergency.api.IndiaProtocolTemplateView
import com.squamed.core.emergency.domain.IndiaProtocolApplication
import com.squamed.core.emergency.domain.IndiaProtocolTemplate
import com.squamed.core.emergency.repository.EmergencyRegistrationRepository
import com.squamed.core.emergency.repository.IndiaProtocolApplicationRepository
import com.squamed.core.emergency.repository.IndiaProtocolTemplateRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class IndiaEmergencyProtocolService(
  private val templateRepository: IndiaProtocolTemplateRepository,
  private val applicationRepository: IndiaProtocolApplicationRepository,
  private val registrationRepository: EmergencyRegistrationRepository,
  private val eventPublisher: DomainEventPublisher,
  private val objectMapper: ObjectMapper,
) {
  @Transactional(readOnly = true)
  fun listProtocols(category: String?): List<IndiaProtocolTemplateView> =
    templateRepository.findActive(category?.trim()?.lowercase()?.ifEmpty { null }).map { toTemplateView(it) }

  @Transactional(readOnly = true)
  fun getProtocol(code: String): IndiaProtocolTemplateView = toTemplateView(findTemplate(code))

  @Transactional
  fun applyProtocol(
    code: String,
    dto: IndiaProtocolApplyDto,
    principal: SquamedPrincipal,
    hospitalId: UUID,
  ): IndiaProtocolApplicationView {
    val template = findTemplate(code)
    if (dto.registrationId == null && dto.patientId == null) {
      throw IllegalArgumentException("EMERGENCY_PROTOCOL_PATIENT_REQUIRED")
    }
    val registration =
      dto.registrationId?.let { id ->
        val reg = registrationRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_REGISTRATION_NOT_FOUND") }
        requireSameHospital(hospitalId, reg.hospitalId)
        reg
      }
    val patientId = dto.patientId ?: registration?.patientId
    val now = Instant.now()
    val row =
      applicationRepository.save(
        IndiaProtocolApplication(
          hospitalId = hospitalId,
          registrationId = registration?.id ?: dto.registrationId,
          patientId = patientId,
          protocolCode = template.code,
          status = STATUS_ACTIVE,
          appliedBy = principal.userId,
          appliedAt = now,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = principal.userId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "emergency.protocol_applied",
        occurredAt = now,
        source = "emergency-service",
        entityType = "emergency_protocol_application",
        entityId = row.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "protocolCode" to template.code,
            "applicationId" to row.id,
            "registrationId" to row.registrationId,
            "patientId" to row.patientId,
            "location" to "EMERGENCY",
          ),
      ),
    )
    return toApplicationView(row, template)
  }

  @Transactional(readOnly = true)
  fun listApplications(
    registrationId: UUID?,
    patientId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<IndiaProtocolApplicationView> {
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in STATUSES) {
      throw IllegalArgumentException("EMERGENCY_PROTOCOL_STATUS_INVALID")
    }
    val templates = templateRepository.findAll().associateBy { it.code }
    val rows =
      if (hospitalId != null) {
        applicationRepository.findByHospitalIdOrderByAppliedAtDesc(hospitalId)
      } else {
        applicationRepository.findAll().sortedByDescending { it.appliedAt }
      }
    return rows
      .filter { registrationId == null || it.registrationId == registrationId }
      .filter { patientId == null || it.patientId == patientId }
      .filter { normalizedStatus == null || it.status == normalizedStatus }
      .map { row ->
        val template = templates[row.protocolCode]
        toApplicationView(row, template)
      }
  }

  @Transactional
  fun updateStep(
    id: UUID,
    dto: IndiaProtocolStepUpdateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): IndiaProtocolApplicationView {
    val row = findApplication(id, hospitalId)
    if (row.status == STATUS_CANCELLED) throw IllegalStateException("EMERGENCY_PROTOCOL_APPLICATION_CANCELLED")
    val template = findTemplate(row.protocolCode)
    val steps = toSteps(template)
    val step = dto.step ?: throw IllegalArgumentException("EMERGENCY_PROTOCOL_STEP_REQUIRED")
    if (steps.none { it.step == step }) throw IllegalArgumentException("EMERGENCY_PROTOCOL_STEP_INVALID")
    val completed = toStepNumbers(row).toMutableSet()
    val shouldComplete = dto.completed ?: (step !in completed)
    if (shouldComplete) completed += step else completed -= step
    row.stepsCompleted = objectMapper.valueToTree(completed.sorted())
    val allDone = steps.isNotEmpty() && steps.all { it.step in completed }
    row.status = if (allDone) STATUS_COMPLETED else STATUS_ACTIVE
    row.completedAt = if (allDone) (row.completedAt ?: Instant.now()) else null
    row.updatedBy = actorId
    return toApplicationView(applicationRepository.save(row), template)
  }

  @Transactional
  fun completeApplication(
    id: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): IndiaProtocolApplicationView {
    val row = findApplication(id, hospitalId)
    if (row.status == STATUS_CANCELLED) throw IllegalStateException("EMERGENCY_PROTOCOL_APPLICATION_CANCELLED")
    val template = findTemplate(row.protocolCode)
    val allSteps = toSteps(template).map { it.step }.sorted()
    row.stepsCompleted = objectMapper.valueToTree(allSteps)
    row.status = STATUS_COMPLETED
    row.completedAt = row.completedAt ?: Instant.now()
    row.updatedBy = actorId
    return toApplicationView(applicationRepository.save(row), template)
  }

  @Transactional
  fun cancelApplication(
    id: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): IndiaProtocolApplicationView {
    val row = findApplication(id, hospitalId)
    if (row.status == STATUS_COMPLETED) throw IllegalStateException("EMERGENCY_PROTOCOL_APPLICATION_COMPLETED")
    row.status = STATUS_CANCELLED
    row.updatedBy = actorId
    val template = templateRepository.findById(row.protocolCode).orElse(null)
    return toApplicationView(applicationRepository.save(row), template)
  }

  private fun findTemplate(code: String): IndiaProtocolTemplate {
    val normalized = code.trim().uppercase()
    val template =
      templateRepository.findById(normalized).orElseThrow { IllegalArgumentException("EMERGENCY_PROTOCOL_NOT_FOUND") }
    if (!template.isActive) throw IllegalArgumentException("EMERGENCY_PROTOCOL_NOT_FOUND")
    return template
  }

  private fun findApplication(
    id: UUID,
    hospitalId: UUID?,
  ): IndiaProtocolApplication {
    val row = applicationRepository.findById(id).orElseThrow { IllegalArgumentException("EMERGENCY_PROTOCOL_APPLICATION_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    return row
  }

  private fun toTemplateView(t: IndiaProtocolTemplate): IndiaProtocolTemplateView =
    IndiaProtocolTemplateView.from(
      t,
      steps = toSteps(t),
      drugs = parseList(t.firstLineDrugs, object : TypeReference<List<String>>() {}),
    )

  private fun toApplicationView(
    row: IndiaProtocolApplication,
    template: IndiaProtocolTemplate?,
  ): IndiaProtocolApplicationView =
    IndiaProtocolApplicationView.from(
      row,
      stepsCompleted = toStepNumbers(row),
      template = template?.let { toTemplateView(it) },
    )

  private fun toSteps(t: IndiaProtocolTemplate): List<IndiaProtocolStepDto> = parseList(t.steps, object : TypeReference<List<IndiaProtocolStepDto>>() {})

  private fun toStepNumbers(row: IndiaProtocolApplication): List<Int> =
    parseList(row.stepsCompleted, object : TypeReference<List<Int>>() {}).distinct().sorted()

  private fun <T> parseList(
    node: com.fasterxml.jackson.databind.JsonNode,
    type: TypeReference<List<T>>,
  ): List<T> = runCatching { objectMapper.convertValue<List<T>>(node, type) }.getOrDefault(emptyList())

  companion object {
    private const val STATUS_ACTIVE = "ACTIVE"
    private const val STATUS_COMPLETED = "COMPLETED"
    private const val STATUS_CANCELLED = "CANCELLED"
    private val STATUSES = setOf(STATUS_ACTIVE, STATUS_COMPLETED, STATUS_CANCELLED)
  }
}
