package com.squamed.core.radiology.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.radiology.api.DicomConfigRequestDto
import com.squamed.core.radiology.api.DicomConfigView
import com.squamed.core.radiology.api.RadiationDoseRequestDto
import com.squamed.core.radiology.api.RadiationDoseSummaryView
import com.squamed.core.radiology.api.RadiationDoseView
import com.squamed.core.radiology.api.TeleradAssignmentRequestDto
import com.squamed.core.radiology.api.TeleradAssignmentView
import com.squamed.core.radiology.api.TeleradStatusRequestDto
import com.squamed.core.radiology.domain.DicomConfigRecord
import com.squamed.core.radiology.domain.RadiationDoseRecord
import com.squamed.core.radiology.domain.TeleradiologyAssignment
import com.squamed.core.radiology.repository.DicomConfigRepository
import com.squamed.core.radiology.repository.RadOrderRepository
import com.squamed.core.radiology.repository.RadiationDoseRepository
import com.squamed.core.radiology.repository.RadiologyStudyRepository
import com.squamed.core.radiology.repository.TeleradiologyAssignmentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class RadiologyDepthService(
  private val radOrderRepository: RadOrderRepository,
  private val studyRepository: RadiologyStudyRepository,
  private val doseRepository: RadiationDoseRepository,
  private val dicomConfigRepository: DicomConfigRepository,
  private val assignmentRepository: TeleradiologyAssignmentRepository,
  private val radiologyIndiaService: RadiologyIndiaService,
) {
  // -- radiation dose tracking ---------------------------------------------

  @Transactional
  fun recordDose(
    orderId: UUID,
    dto: RadiationDoseRequestDto,
    principal: SquamedPrincipal,
  ): RadiationDoseView {
    val order = radOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
    requireSameHospital(principal.hospitalId, order.hospitalId)
    radiologyIndiaService.requireAerbCompliance(order.hospitalId, order.modality)
    val metrics =
      listOf(
        dto.doseLengthProduct,
        dto.ctdiVol,
        dto.doseAreaProduct,
        dto.entranceSkinDose,
        dto.effectiveDose,
      )
    if (metrics.all { it == null }) throw IllegalArgumentException("DOSE_METRIC_REQUIRED")
    if (metrics.any { it != null && it < BigDecimal.ZERO }) throw IllegalArgumentException("DOSE_METRIC_INVALID")
    val exposures = dto.exposureCount ?: 1
    if (exposures < 0) throw IllegalArgumentException("DOSE_EXPOSURE_COUNT_INVALID")
    val study =
      dto.studyId?.let { studyId ->
        val found = studyRepository.findById(studyId).orElseThrow { IllegalArgumentException("RAD_STUDY_NOT_FOUND") }
        requireSameHospital(principal.hospitalId, found.hospitalId)
        if (found.orderId != orderId) throw IllegalArgumentException("RAD_STUDY_ORDER_MISMATCH")
        found
      } ?: studyRepository.findByOrderId(orderId)
    val saved =
      doseRepository.save(
        RadiationDoseRecord(
          hospitalId = order.hospitalId,
          orderId = orderId,
          studyId = study?.id,
          patientId = order.patientId,
          modality = order.modality,
          bodyPart = dto.bodyPart?.trim()?.ifEmpty { null } ?: order.bodyPart,
          doseLengthProduct = dto.doseLengthProduct,
          ctdiVol = dto.ctdiVol,
          doseAreaProduct = dto.doseAreaProduct,
          entranceSkinDose = dto.entranceSkinDose,
          effectiveDose = dto.effectiveDose,
          exposureCount = exposures,
          acquisitionDatetime = dto.acquisitionDatetime ?: Instant.now(),
          recordedBy = principal.userId,
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ).also { it.createdBy = principal.userId },
      )
    return RadiationDoseView.from(saved)
  }

  @Transactional(readOnly = true)
  fun doses(
    hospitalId: UUID?,
    orderId: UUID?,
  ): List<RadiationDoseView> {
    if (orderId != null) {
      val order = radOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
      requireSameHospital(hospitalId, order.hospitalId)
    }
    return doseRepository.findAllForHospital(hospitalId, orderId).map { RadiationDoseView.from(it) }
  }

  @Transactional(readOnly = true)
  fun doseSummary(
    hospitalId: UUID?,
    orderId: UUID?,
  ): RadiationDoseSummaryView {
    val rows = doses(hospitalId, orderId)

    fun sum(selector: (RadiationDoseView) -> BigDecimal?): BigDecimal = rows.fold(BigDecimal.ZERO) { acc, row -> acc + (selector(row) ?: BigDecimal.ZERO) }
    val effectiveValues = rows.mapNotNull { it.effectiveDose }
    return RadiationDoseSummaryView(
      orderId = orderId,
      records = rows.size,
      totalExposures = rows.sumOf { it.exposureCount },
      totalDoseLengthProduct = sum { it.doseLengthProduct },
      totalDoseAreaProduct = sum { it.doseAreaProduct },
      totalEffectiveDose = sum { it.effectiveDose },
      maxEffectiveDose = effectiveValues.maxOrNull() ?: BigDecimal.ZERO,
    )
  }

  // -- DICOM / PACS / MWL configuration records ----------------------------

  @Transactional(readOnly = true)
  fun dicomConfigs(
    hospitalId: UUID?,
    type: String?,
  ): List<DicomConfigView> {
    val normalizedType = type?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedType != null && normalizedType !in DICOM_CONFIG_TYPES) {
      throw IllegalArgumentException("DICOM_CONFIG_TYPE_INVALID")
    }
    return dicomConfigRepository.findAllForHospital(hospitalId, normalizedType).map { DicomConfigView.from(it) }
  }

  @Transactional
  fun createDicomConfig(
    hospitalId: UUID,
    dto: DicomConfigRequestDto,
    principal: SquamedPrincipal,
  ): DicomConfigView {
    val normalized = normalizeDicomConfig(dto)
    if (dicomConfigRepository.findByHospitalIdAndConfigTypeAndName(hospitalId, normalized.type, normalized.name) != null) {
      throw IllegalStateException("DICOM_CONFIG_EXISTS")
    }
    val saved =
      dicomConfigRepository.save(
        DicomConfigRecord(
          hospitalId = hospitalId,
          configType = normalized.type,
          name = normalized.name,
          aeTitle = normalized.aeTitle,
          host = normalized.host,
          port = normalized.port,
          tlsEnabled = dto.tlsEnabled,
          pacsUrl = normalized.pacsUrl,
          mwlEnabled = dto.mwlEnabled,
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
          isActive = dto.isActive,
        ).also { it.createdBy = principal.userId },
      )
    return DicomConfigView.from(saved)
  }

  @Transactional
  fun updateDicomConfig(
    id: UUID,
    dto: DicomConfigRequestDto,
    principal: SquamedPrincipal,
  ): DicomConfigView {
    val record =
      if (principal.hospitalId != null) {
        dicomConfigRepository.findByIdAndHospitalId(id, principal.hospitalId)
      } else {
        dicomConfigRepository.findById(id).orElse(null)
      } ?: throw IllegalArgumentException("DICOM_CONFIG_NOT_FOUND")
    requireSameHospital(principal.hospitalId, record.hospitalId)
    val normalized = normalizeDicomConfig(dto)
    val duplicate =
      dicomConfigRepository.findByHospitalIdAndConfigTypeAndName(record.hospitalId, normalized.type, normalized.name)
    if (duplicate != null && duplicate.id != record.id) throw IllegalStateException("DICOM_CONFIG_EXISTS")
    record.configType = normalized.type
    record.name = normalized.name
    record.aeTitle = normalized.aeTitle
    record.host = normalized.host
    record.port = normalized.port
    record.tlsEnabled = dto.tlsEnabled
    record.pacsUrl = normalized.pacsUrl
    record.mwlEnabled = dto.mwlEnabled
    record.notes =
      dto.notes
        ?.trim()
        ?.take(600)
        ?.ifEmpty { null }
    record.isActive = dto.isActive
    record.updatedBy = principal.userId
    return DicomConfigView.from(dicomConfigRepository.save(record))
  }

  private data class NormalizedDicomConfig(
    val type: String,
    val name: String,
    val aeTitle: String,
    val host: String,
    val port: Int,
    val pacsUrl: String?,
  )

  private fun normalizeDicomConfig(dto: DicomConfigRequestDto): NormalizedDicomConfig {
    val type = dto.configType.trim().uppercase()
    if (type !in DICOM_CONFIG_TYPES) throw IllegalArgumentException("DICOM_CONFIG_TYPE_INVALID")
    val name = dto.name.trim()
    if (name.isEmpty()) throw IllegalArgumentException("DICOM_CONFIG_NAME_REQUIRED")
    val aeTitle = dto.aeTitle.trim().uppercase()
    if (aeTitle.isEmpty() || aeTitle.length > 16) throw IllegalArgumentException("DICOM_AE_TITLE_INVALID")
    val host = dto.host.trim()
    if (host.isEmpty() || host.any { it.isWhitespace() }) throw IllegalArgumentException("DICOM_HOST_INVALID")
    if (dto.port !in 1..65535) throw IllegalArgumentException("DICOM_PORT_INVALID")
    val pacsUrl = dto.pacsUrl?.trim()?.ifEmpty { null }
    if (pacsUrl != null && !pacsUrl.startsWith("http://") && !pacsUrl.startsWith("https://")) {
      throw IllegalArgumentException("DICOM_PACS_URL_INVALID")
    }
    return NormalizedDicomConfig(type, name, aeTitle, host, dto.port, pacsUrl)
  }

  // -- teleradiology workflow / assignment ---------------------------------

  @Transactional(readOnly = true)
  fun assignments(
    hospitalId: UUID?,
    status: String?,
    orderId: UUID?,
  ): List<TeleradAssignmentView> {
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in TELERAD_STATUSES) {
      throw IllegalArgumentException("TELERAD_STATUS_INVALID")
    }
    if (orderId != null) {
      val order = radOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
      requireSameHospital(hospitalId, order.hospitalId)
    }
    return assignmentRepository.findAllForHospital(hospitalId, normalizedStatus, orderId).map { view(it) }
  }

  @Transactional
  fun assign(
    orderId: UUID,
    dto: TeleradAssignmentRequestDto,
    principal: SquamedPrincipal,
  ): TeleradAssignmentView {
    val order = radOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("RAD_ORDER_NOT_FOUND") }
    requireSameHospital(principal.hospitalId, order.hospitalId)
    radiologyIndiaService.requireActiveCredential(order.hospitalId, dto.assignedTo)
    if (assignmentRepository.countByOrderIdAndStatusNotIn(orderId, listOf("COMPLETED", "CANCELLED")) > 0) {
      throw IllegalStateException("TELERAD_ACTIVE_ASSIGNMENT_EXISTS")
    }
    val saved =
      assignmentRepository.save(
        TeleradiologyAssignment(
          hospitalId = order.hospitalId,
          orderId = orderId,
          assignedTo = dto.assignedTo,
          assignedBy = principal.userId,
          assignedAt = Instant.now(),
          status = "ASSIGNED",
          remoteOrganization =
            dto.remoteOrganization
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          dueAt = dto.dueAt,
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ).also { it.createdBy = principal.userId },
      )
    return view(saved, order.accession, order.modality)
  }

  @Transactional
  fun updateAssignmentStatus(
    id: UUID,
    dto: TeleradStatusRequestDto,
    principal: SquamedPrincipal,
  ): TeleradAssignmentView {
    val assignment =
      if (principal.hospitalId != null) {
        assignmentRepository.findByIdAndHospitalId(id, principal.hospitalId)
      } else {
        assignmentRepository.findById(id).orElse(null)
      } ?: throw IllegalArgumentException("TELERAD_ASSIGNMENT_NOT_FOUND")
    requireSameHospital(principal.hospitalId, assignment.hospitalId)
    val next = dto.status.trim().uppercase()
    if (next !in TELERAD_STATUSES) throw IllegalArgumentException("TELERAD_STATUS_INVALID")
    val allowed = TELERAD_TRANSITIONS[assignment.status] ?: emptySet()
    if (next !in allowed) throw IllegalStateException("TELERAD_TRANSITION_INVALID")
    val now = Instant.now()
    assignment.status = next
    when (next) {
      "ACCEPTED" -> assignment.acceptedAt = now
      "IN_PROGRESS" -> assignment.startedAt = now
      "COMPLETED" -> assignment.completedAt = now
    }
    assignment.statusNote =
      dto.note
        ?.trim()
        ?.take(400)
        ?.ifEmpty { null }
    assignment.updatedBy = principal.userId
    val saved = assignmentRepository.save(assignment)
    return view(saved)
  }

  private fun view(assignment: TeleradiologyAssignment): TeleradAssignmentView {
    val order = radOrderRepository.findById(assignment.orderId).orElse(null)
    return view(assignment, order?.accession, order?.modality)
  }

  private fun view(
    assignment: TeleradiologyAssignment,
    accession: String?,
    modality: String?,
  ): TeleradAssignmentView = TeleradAssignmentView.from(assignment, accession, modality)

  companion object {
    private val DICOM_CONFIG_TYPES = setOf("PACS", "MWL", "DICOM")
    private val TELERAD_STATUSES = setOf("ASSIGNED", "ACCEPTED", "IN_PROGRESS", "COMPLETED", "CANCELLED")
    private val TELERAD_TRANSITIONS =
      mapOf(
        "ASSIGNED" to setOf("ACCEPTED", "CANCELLED"),
        "ACCEPTED" to setOf("IN_PROGRESS", "CANCELLED"),
        "IN_PROGRESS" to setOf("COMPLETED", "CANCELLED"),
        "COMPLETED" to emptySet<String>(),
        "CANCELLED" to emptySet<String>(),
      )
  }
}
