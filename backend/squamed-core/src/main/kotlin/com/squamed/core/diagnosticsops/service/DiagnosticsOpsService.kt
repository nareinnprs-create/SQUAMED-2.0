package com.squamed.core.diagnosticsops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.diagnosticsops.api.AnalyzerAmcCreateDto
import com.squamed.core.diagnosticsops.api.AnalyzerAmcStatusDto
import com.squamed.core.diagnosticsops.api.AnalyzerAmcView
import com.squamed.core.diagnosticsops.api.CriticalClosureCreateDto
import com.squamed.core.diagnosticsops.api.CriticalClosureStatusDto
import com.squamed.core.diagnosticsops.api.CriticalClosureView
import com.squamed.core.diagnosticsops.api.DiagnosticsOpsSummaryView
import com.squamed.core.diagnosticsops.api.EqasCreateDto
import com.squamed.core.diagnosticsops.api.EqasStatusDto
import com.squamed.core.diagnosticsops.api.EqasView
import com.squamed.core.diagnosticsops.api.HomeCollectionCreateDto
import com.squamed.core.diagnosticsops.api.HomeCollectionStatusDto
import com.squamed.core.diagnosticsops.api.HomeCollectionView
import com.squamed.core.diagnosticsops.api.OutsourcedLabCreateDto
import com.squamed.core.diagnosticsops.api.OutsourcedLabStatusDto
import com.squamed.core.diagnosticsops.api.OutsourcedLabView
import com.squamed.core.diagnosticsops.api.SampleTraceabilityCreateDto
import com.squamed.core.diagnosticsops.api.SampleTraceabilityStatusDto
import com.squamed.core.diagnosticsops.api.SampleTraceabilityView
import com.squamed.core.diagnosticsops.domain.AnalyzerAmc
import com.squamed.core.diagnosticsops.domain.CriticalResultClosure
import com.squamed.core.diagnosticsops.domain.EqasRecord
import com.squamed.core.diagnosticsops.domain.HomeCollection
import com.squamed.core.diagnosticsops.domain.OutsourcedLab
import com.squamed.core.diagnosticsops.domain.SampleTraceability
import com.squamed.core.diagnosticsops.repository.AnalyzerAmcRepository
import com.squamed.core.diagnosticsops.repository.CriticalResultClosureRepository
import com.squamed.core.diagnosticsops.repository.EqasRecordRepository
import com.squamed.core.diagnosticsops.repository.HomeCollectionRepository
import com.squamed.core.diagnosticsops.repository.OutsourcedLabRepository
import com.squamed.core.diagnosticsops.repository.SampleTraceabilityRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class DiagnosticsOpsService(
  private val eqasRepository: EqasRecordRepository,
  private val homeCollectionRepository: HomeCollectionRepository,
  private val outsourcedLabRepository: OutsourcedLabRepository,
  private val analyzerAmcRepository: AnalyzerAmcRepository,
  private val traceabilityRepository: SampleTraceabilityRepository,
  private val criticalClosureRepository: CriticalResultClosureRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  // -- EQAS --

  @Transactional(readOnly = true)
  fun listEqas(
    status: String?,
    labSection: String?,
    hospitalId: UUID?,
  ): List<EqasView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in EQAS_STATUSES) {
      throw IllegalArgumentException("DIAGNOSTICS_OPS_EQAS_STATUS_INVALID")
    }
    val section = clean(labSection)?.lowercase()
    return eqasRepository
      .findAll()
      .filter { hospitalId == null || it.hospitalId == hospitalId }
      .filter { normalizedStatus == null || it.status == normalizedStatus }
      .filter { section == null || it.labSection.lowercase() == section }
      .sortedByDescending { it.createdAt }
      .map { EqasView.from(it) }
  }

  @Transactional
  fun createEqas(
    dto: EqasCreateDto,
    actorId: UUID,
  ): EqasView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_HOSPITAL_REQUIRED")
    val labSection = clean(dto.labSection) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_LAB_SECTION_REQUIRED")
    val analyte = clean(dto.analyte) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_ANALYTE_REQUIRED")
    val cyclePeriod = clean(dto.cyclePeriod) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_CYCLE_REQUIRED")
    val status = norm(dto.status) ?: "PENDING"
    if (status !in EQAS_STATUSES) throw IllegalArgumentException("DIAGNOSTICS_OPS_EQAS_STATUS_INVALID")
    val deviationPct =
      dto.deviationPct ?: run {
        val target = dto.targetValue
        val result = dto.resultValue
        if (target != null && result != null && target != 0.0) ((result - target) / target) * 100.0 else null
      }
    val row =
      eqasRepository.save(
        EqasRecord(
          hospitalId = hospitalId,
          labSection = labSection,
          analyte = analyte,
          cyclePeriod = cyclePeriod,
          resultValue = dto.resultValue,
          targetValue = dto.targetValue,
          deviationPct = deviationPct,
          status = status,
          notes = clean(dto.notes),
        ).also { it.createdBy = actorId },
      )
    if (status == "UNACCEPTABLE") publishEqasUnacceptable(row)
    return EqasView.from(row)
  }

  @Transactional
  fun updateEqasStatus(
    id: UUID,
    dto: EqasStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): EqasView {
    val row = eqasRepository.findById(id).orElseThrow { IllegalArgumentException("DIAGNOSTICS_OPS_EQAS_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_EQAS_STATUS_REQUIRED")
    if (status !in EQAS_STATUSES) throw IllegalArgumentException("DIAGNOSTICS_OPS_EQAS_STATUS_INVALID")
    val previous = row.status
    row.status = status
    if (dto.reviewedBy != null) {
      row.reviewedBy = dto.reviewedBy
      row.reviewedAt = Instant.now()
    } else if (status != "PENDING" && row.reviewedAt == null) {
      row.reviewedAt = Instant.now()
    }
    dto.notes?.let { row.notes = clean(it) }
    row.updatedBy = actorId
    val saved = eqasRepository.save(row)
    if (status == "UNACCEPTABLE" && previous != "UNACCEPTABLE") publishEqasUnacceptable(saved)
    return EqasView.from(saved)
  }

  private fun publishEqasUnacceptable(row: EqasRecord) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "diagnosticsops.eqas_unacceptable",
        occurredAt = Instant.now(),
        source = "diagnostics-ops-service",
        entityType = "eqas_record",
        entityId = row.id,
        hospitalId = row.hospitalId,
        payload =
          mapOf(
            "eqasId" to row.id,
            "labSection" to row.labSection,
            "analyte" to row.analyte,
            "cyclePeriod" to row.cyclePeriod,
            "status" to row.status,
            "location" to "DIAGNOSTICS",
          ),
      ),
    )
  }

  // -- Home collection --

  @Transactional(readOnly = true)
  fun listHomeCollections(
    status: String?,
    patientId: UUID?,
    from: Instant?,
    to: Instant?,
    hospitalId: UUID?,
  ): List<HomeCollectionView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in HOME_COLLECTION_STATUSES) {
      throw IllegalArgumentException("DIAGNOSTICS_OPS_HOME_COLLECTION_STATUS_INVALID")
    }
    if (from != null && to != null && to.isBefore(from)) throw IllegalArgumentException("DIAGNOSTICS_OPS_DATE_RANGE_INVALID")
    return homeCollectionRepository
      .findAll()
      .filter { hospitalId == null || it.hospitalId == hospitalId }
      .filter { normalizedStatus == null || it.status == normalizedStatus }
      .filter { patientId == null || it.patientId == patientId }
      .filter { from == null || it.scheduledAt == null || !it.scheduledAt!!.isBefore(from) }
      .filter { to == null || it.scheduledAt == null || !it.scheduledAt!!.isAfter(to) }
      .sortedByDescending { it.createdAt }
      .map { HomeCollectionView.from(it) }
  }

  @Transactional
  fun createHomeCollection(
    dto: HomeCollectionCreateDto,
    actorId: UUID,
  ): HomeCollectionView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_PATIENT_REQUIRED")
    val collectorName = clean(dto.collectorName) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_COLLECTOR_REQUIRED")
    val status = norm(dto.status) ?: "SCHEDULED"
    if (status !in HOME_COLLECTION_STATUSES) throw IllegalArgumentException("DIAGNOSTICS_OPS_HOME_COLLECTION_STATUS_INVALID")
    dto.specimenCount?.let { if (it < 0) throw IllegalArgumentException("DIAGNOSTICS_OPS_SPECIMEN_COUNT_INVALID") }
    val row =
      homeCollectionRepository.save(
        HomeCollection(
          hospitalId = hospitalId,
          patientId = patientId,
          orderId = dto.orderId,
          collectorName = collectorName,
          address = clean(dto.address),
          city = clean(dto.city),
          pincode = clean(dto.pincode),
          scheduledAt = dto.scheduledAt,
          status = status,
          specimenCount = dto.specimenCount,
          notes = clean(dto.notes),
        ).also { it.createdBy = actorId },
      )
    return HomeCollectionView.from(row)
  }

  @Transactional
  fun updateHomeCollectionStatus(
    id: UUID,
    dto: HomeCollectionStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): HomeCollectionView {
    val row = homeCollectionRepository.findById(id).orElseThrow { IllegalArgumentException("DIAGNOSTICS_OPS_HOME_COLLECTION_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_HOME_COLLECTION_STATUS_REQUIRED")
    if (status !in HOME_COLLECTION_STATUSES) throw IllegalArgumentException("DIAGNOSTICS_OPS_HOME_COLLECTION_STATUS_INVALID")
    dto.specimenCount?.let { if (it < 0) throw IllegalArgumentException("DIAGNOSTICS_OPS_SPECIMEN_COUNT_INVALID") }
    row.status = status
    dto.collectedAt?.let { row.collectedAt = it }
    if (status == "COLLECTED" && row.collectedAt == null) row.collectedAt = Instant.now()
    dto.specimenCount?.let { row.specimenCount = it }
    row.updatedBy = actorId
    return HomeCollectionView.from(homeCollectionRepository.save(row))
  }

  // -- Outsourced lab --

  @Transactional(readOnly = true)
  fun listOutsourced(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<OutsourcedLabView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in OUTSOURCED_STATUSES) {
      throw IllegalArgumentException("DIAGNOSTICS_OPS_OUTSOURCED_STATUS_INVALID")
    }
    return outsourcedLabRepository.search(hospitalId, normalizedStatus, patientId).map { OutsourcedLabView.from(it) }
  }

  @Transactional
  fun createOutsourced(
    dto: OutsourcedLabCreateDto,
    actorId: UUID,
  ): OutsourcedLabView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_PATIENT_REQUIRED")
    val partnerLabName = clean(dto.partnerLabName) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_PARTNER_LAB_REQUIRED")
    val testName = clean(dto.testName) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_TEST_NAME_REQUIRED")
    val status = norm(dto.status) ?: "SENT"
    if (status !in OUTSOURCED_STATUSES) throw IllegalArgumentException("DIAGNOSTICS_OPS_OUTSOURCED_STATUS_INVALID")
    dto.costInr?.let { if (it < 0.0) throw IllegalArgumentException("DIAGNOSTICS_OPS_COST_INVALID") }
    val row =
      outsourcedLabRepository.save(
        OutsourcedLab(
          hospitalId = hospitalId,
          patientId = patientId,
          orderId = dto.orderId,
          partnerLabName = partnerLabName,
          testName = testName,
          sentAt = dto.sentAt ?: Instant.now(),
          expectedAt = dto.expectedAt,
          status = status,
          reportReference = clean(dto.reportReference),
          costInr = dto.costInr,
          notes = clean(dto.notes),
        ).also { it.createdBy = actorId },
      )
    return OutsourcedLabView.from(row)
  }

  @Transactional
  fun updateOutsourcedStatus(
    id: UUID,
    dto: OutsourcedLabStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): OutsourcedLabView {
    val row = outsourcedLabRepository.findById(id).orElseThrow { IllegalArgumentException("DIAGNOSTICS_OPS_OUTSOURCED_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_OUTSOURCED_STATUS_REQUIRED")
    if (status !in OUTSOURCED_STATUSES) throw IllegalArgumentException("DIAGNOSTICS_OPS_OUTSOURCED_STATUS_INVALID")
    row.status = status
    dto.receivedAt?.let { row.receivedAt = it }
    if (status == "RECEIVED" && row.receivedAt == null) row.receivedAt = Instant.now()
    dto.reportReference?.let { row.reportReference = clean(it) }
    row.updatedBy = actorId
    return OutsourcedLabView.from(outsourcedLabRepository.save(row))
  }

  // -- Analyzer AMC --

  @Transactional(readOnly = true)
  fun listAmc(
    status: String?,
    hospitalId: UUID?,
  ): List<AnalyzerAmcView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in AMC_STATUSES) {
      throw IllegalArgumentException("DIAGNOSTICS_OPS_AMC_STATUS_INVALID")
    }
    return analyzerAmcRepository.search(hospitalId, normalizedStatus).map { AnalyzerAmcView.from(it) }
  }

  @Transactional
  fun createAmc(
    dto: AnalyzerAmcCreateDto,
    actorId: UUID,
  ): AnalyzerAmcView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_HOSPITAL_REQUIRED")
    val analyzerName = clean(dto.analyzerName) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_ANALYZER_NAME_REQUIRED")
    val vendorName = clean(dto.vendorName) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_VENDOR_NAME_REQUIRED")
    val status = norm(dto.status) ?: "ACTIVE"
    if (status !in AMC_STATUSES) throw IllegalArgumentException("DIAGNOSTICS_OPS_AMC_STATUS_INVALID")
    if (dto.amcStart != null && dto.amcEnd != null && dto.amcEnd.isBefore(dto.amcStart)) {
      throw IllegalArgumentException("DIAGNOSTICS_OPS_AMC_DATE_RANGE_INVALID")
    }
    val row =
      analyzerAmcRepository.save(
        AnalyzerAmc(
          hospitalId = hospitalId,
          analyzerName = analyzerName,
          serialNumber = clean(dto.serialNumber),
          vendorName = vendorName,
          amcStart = dto.amcStart,
          amcEnd = dto.amcEnd,
          status = status,
          lastPmDate = dto.lastPmDate,
          nextPmDate = dto.nextPmDate,
          notes = clean(dto.notes),
        ).also { it.createdBy = actorId },
      )
    return AnalyzerAmcView.from(row)
  }

  @Transactional
  fun updateAmcStatus(
    id: UUID,
    dto: AnalyzerAmcStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AnalyzerAmcView {
    val row = analyzerAmcRepository.findById(id).orElseThrow { IllegalArgumentException("DIAGNOSTICS_OPS_AMC_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_AMC_STATUS_REQUIRED")
    if (status !in AMC_STATUSES) throw IllegalArgumentException("DIAGNOSTICS_OPS_AMC_STATUS_INVALID")
    row.status = status
    row.updatedBy = actorId
    return AnalyzerAmcView.from(analyzerAmcRepository.save(row))
  }

  // -- Sample traceability --

  @Transactional(readOnly = true)
  fun listTraceability(
    status: String?,
    barcode: String?,
    orderId: UUID?,
    hospitalId: UUID?,
  ): List<SampleTraceabilityView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in TRACEABILITY_STATUSES) {
      throw IllegalArgumentException("DIAGNOSTICS_OPS_TRACEABILITY_STATUS_INVALID")
    }
    val normalizedBarcode = clean(barcode)?.lowercase()
    return traceabilityRepository
      .findAll()
      .filter { hospitalId == null || it.hospitalId == hospitalId }
      .filter { normalizedStatus == null || it.status == normalizedStatus }
      .filter { normalizedBarcode == null || it.barcode.lowercase() == normalizedBarcode }
      .filter { orderId == null || it.orderId == orderId }
      .sortedByDescending { it.createdAt }
      .map { SampleTraceabilityView.from(it) }
  }

  @Transactional
  fun createTraceability(
    dto: SampleTraceabilityCreateDto,
    actorId: UUID,
  ): SampleTraceabilityView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_HOSPITAL_REQUIRED")
    val barcode = clean(dto.barcode) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_BARCODE_REQUIRED")
    val status = norm(dto.status) ?: "COLLECTED"
    if (status !in TRACEABILITY_STATUSES) throw IllegalArgumentException("DIAGNOSTICS_OPS_TRACEABILITY_STATUS_INVALID")
    val row =
      traceabilityRepository.save(
        SampleTraceability(
          hospitalId = hospitalId,
          barcode = barcode,
          orderId = dto.orderId,
          specimenType = clean(dto.specimenType),
          collectedBy = clean(dto.collectedBy),
          collectedAt = dto.collectedAt ?: Instant.now(),
          status = status,
          notes = clean(dto.notes),
        ).also { it.createdBy = actorId },
      )
    return SampleTraceabilityView.from(row)
  }

  @Transactional
  fun updateTraceabilityStatus(
    id: UUID,
    dto: SampleTraceabilityStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): SampleTraceabilityView {
    val row = traceabilityRepository.findById(id).orElseThrow { IllegalArgumentException("DIAGNOSTICS_OPS_TRACEABILITY_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_TRACEABILITY_STATUS_REQUIRED")
    if (status !in TRACEABILITY_STATUSES) throw IllegalArgumentException("DIAGNOSTICS_OPS_TRACEABILITY_STATUS_INVALID")
    val now = Instant.now()
    row.status = status
    when (status) {
      "RECEIVED" -> if (row.receivedAt == null) row.receivedAt = now
      "PROCESSED" -> if (row.processedAt == null) row.processedAt = now
      "REPORTED" -> if (row.reportedAt == null) row.reportedAt = now
    }
    row.updatedBy = actorId
    return SampleTraceabilityView.from(traceabilityRepository.save(row))
  }

  // -- Critical result closure --

  @Transactional(readOnly = true)
  fun listCriticalClosures(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<CriticalClosureView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in CRITICAL_STATUSES) {
      throw IllegalArgumentException("DIAGNOSTICS_OPS_CRITICAL_STATUS_INVALID")
    }
    return criticalClosureRepository.search(hospitalId, normalizedStatus, patientId).map { CriticalClosureView.from(it) }
  }

  @Transactional
  fun createCriticalClosure(
    dto: CriticalClosureCreateDto,
    actorId: UUID,
  ): CriticalClosureView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_PATIENT_REQUIRED")
    val testName = clean(dto.testName) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_TEST_NAME_REQUIRED")
    val status = norm(dto.status) ?: "OPEN"
    if (status !in CRITICAL_STATUSES) throw IllegalArgumentException("DIAGNOSTICS_OPS_CRITICAL_STATUS_INVALID")
    val row =
      criticalClosureRepository.save(
        CriticalResultClosure(
          hospitalId = hospitalId,
          patientId = patientId,
          orderId = dto.orderId,
          testName = testName,
          resultValue = clean(dto.resultValue),
          criticalFlag = dto.criticalFlag ?: false,
          status = status,
          notes = clean(dto.notes),
        ).also { it.createdBy = actorId },
      )
    if (status == "CALLED") publishCriticalCalled(row)
    return CriticalClosureView.from(row)
  }

  @Transactional
  fun updateCriticalClosureStatus(
    id: UUID,
    dto: CriticalClosureStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): CriticalClosureView {
    val row = criticalClosureRepository.findById(id).orElseThrow { IllegalArgumentException("DIAGNOSTICS_OPS_CRITICAL_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("DIAGNOSTICS_OPS_CRITICAL_STATUS_REQUIRED")
    if (status !in CRITICAL_STATUSES) throw IllegalArgumentException("DIAGNOSTICS_OPS_CRITICAL_STATUS_INVALID")
    val previous = row.status
    row.status = status
    dto.calledTo?.let { row.calledTo = clean(it) }
    dto.calledAt?.let { row.calledAt = it }
    if (status == "CALLED" && row.calledAt == null) row.calledAt = Instant.now()
    dto.acknowledgedBy?.let { row.acknowledgedBy = clean(it) }
    dto.acknowledgedAt?.let { row.acknowledgedAt = it }
    if (status == "ACKNOWLEDGED" && row.acknowledgedAt == null) row.acknowledgedAt = Instant.now()
    row.updatedBy = actorId
    val saved = criticalClosureRepository.save(row)
    if (status == "CALLED" && previous != "CALLED") publishCriticalCalled(saved)
    return CriticalClosureView.from(saved)
  }

  private fun publishCriticalCalled(row: CriticalResultClosure) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "diagnosticsops.critical_result_called",
        occurredAt = Instant.now(),
        source = "diagnostics-ops-service",
        entityType = "critical_result_closure",
        entityId = row.id,
        hospitalId = row.hospitalId,
        payload =
          mapOf(
            "closureId" to row.id,
            "patientId" to row.patientId,
            "testName" to row.testName,
            "resultValue" to row.resultValue,
            "calledTo" to row.calledTo,
            "status" to row.status,
            "location" to "DIAGNOSTICS",
          ),
      ),
    )
  }

  // -- Summary --

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): DiagnosticsOpsSummaryView =
    DiagnosticsOpsSummaryView(
      pendingEqas = eqasRepository.countPending(hospitalId),
      homeCollectionsScheduled = homeCollectionRepository.countScheduled(hospitalId),
      outsourcedPending = outsourcedLabRepository.countPending(hospitalId),
      amcExpiring = analyzerAmcRepository.countExpiring(hospitalId),
      criticalResultsOpen = criticalClosureRepository.countOpen(hospitalId),
    )

  private fun clean(value: String?): String? = value?.trim()?.ifEmpty { null }

  private fun norm(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  companion object {
    val EQAS_STATUSES = setOf("ACCEPTABLE", "UNACCEPTABLE", "PENDING")
    val HOME_COLLECTION_STATUSES = setOf("SCHEDULED", "COLLECTED", "CANCELLED")
    val OUTSOURCED_STATUSES = setOf("SENT", "IN_TRANSIT", "RECEIVED", "CANCELLED")
    val AMC_STATUSES = setOf("ACTIVE", "EXPIRING", "EXPIRED")
    val TRACEABILITY_STATUSES = setOf("COLLECTED", "RECEIVED", "PROCESSED", "REPORTED", "REJECTED")
    val CRITICAL_STATUSES = setOf("OPEN", "CALLED", "ACKNOWLEDGED", "CLOSED")
  }
}
