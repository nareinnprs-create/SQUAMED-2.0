package com.squamed.core.laboratory.service

import com.squamed.core.common.numbering.DocumentNumbering
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.laboratory.api.AmcRequest
import com.squamed.core.laboratory.api.AmcView
import com.squamed.core.laboratory.api.CollectionCenterRequest
import com.squamed.core.laboratory.api.CollectionCenterView
import com.squamed.core.laboratory.api.CriticalCloseRequest
import com.squamed.core.laboratory.api.CriticalCommunicationRequest
import com.squamed.core.laboratory.api.CriticalCommunicationView
import com.squamed.core.laboratory.api.CriticalResultView
import com.squamed.core.laboratory.api.EqasRequest
import com.squamed.core.laboratory.api.EqasView
import com.squamed.core.laboratory.api.LabReportPrintView
import com.squamed.core.laboratory.api.LabReportView
import com.squamed.core.laboratory.api.LabResultAmendmentView
import com.squamed.core.laboratory.api.LabTestRequestView
import com.squamed.core.laboratory.api.NablRequest
import com.squamed.core.laboratory.api.NablView
import com.squamed.core.laboratory.api.ReferralCreateRequest
import com.squamed.core.laboratory.api.ReferralReceiveRequest
import com.squamed.core.laboratory.api.ReferralView
import com.squamed.core.laboratory.api.SpecimenLabelView
import com.squamed.core.laboratory.api.SynopticReportRequest
import com.squamed.core.laboratory.api.SynopticReportView
import com.squamed.core.laboratory.api.SynopticTemplateRequest
import com.squamed.core.laboratory.api.SynopticTemplateView
import com.squamed.core.laboratory.api.TraceabilityRequest
import com.squamed.core.laboratory.api.TraceabilityView
import com.squamed.core.laboratory.domain.CriticalResultCommunication
import com.squamed.core.laboratory.domain.LabAmcRecord
import com.squamed.core.laboratory.domain.LabCollectionCenter
import com.squamed.core.laboratory.domain.LabEqasRecord
import com.squamed.core.laboratory.domain.LabNablRecord
import com.squamed.core.laboratory.domain.LabReferral
import com.squamed.core.laboratory.domain.LabSynopticReport
import com.squamed.core.laboratory.domain.LabSynopticTemplate
import com.squamed.core.laboratory.domain.LabTraceabilityRecord
import com.squamed.core.laboratory.repository.CriticalResultCommunicationRepository
import com.squamed.core.laboratory.repository.CriticalResultRepository
import com.squamed.core.laboratory.repository.LabAmcRepository
import com.squamed.core.laboratory.repository.LabCollectionCenterRepository
import com.squamed.core.laboratory.repository.LabEqasRepository
import com.squamed.core.laboratory.repository.LabNablRepository
import com.squamed.core.laboratory.repository.LabOrderRepository
import com.squamed.core.laboratory.repository.LabReferralRepository
import com.squamed.core.laboratory.repository.LabReportRepository
import com.squamed.core.laboratory.repository.LabResultAmendmentRepository
import com.squamed.core.laboratory.repository.LabSynopticReportRepository
import com.squamed.core.laboratory.repository.LabSynopticTemplateRepository
import com.squamed.core.laboratory.repository.LabTestRequestRepository
import com.squamed.core.laboratory.repository.LabTraceabilityRepository
import com.squamed.core.laboratory.repository.MicroCultureRepository
import com.squamed.core.laboratory.repository.PathSpecimenRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.Year
import java.util.UUID

@Service
class LabIndiaService(
  private val collectionCenterRepository: LabCollectionCenterRepository,
  private val referralRepository: LabReferralRepository,
  private val nablRepository: LabNablRepository,
  private val eqasRepository: LabEqasRepository,
  private val amcRepository: LabAmcRepository,
  private val traceabilityRepository: LabTraceabilityRepository,
  private val synopticTemplateRepository: LabSynopticTemplateRepository,
  private val synopticReportRepository: LabSynopticReportRepository,
  private val criticalResultRepository: CriticalResultRepository,
  private val criticalCommunicationRepository: CriticalResultCommunicationRepository,
  private val labOrderRepository: LabOrderRepository,
  private val labTestRequestRepository: LabTestRequestRepository,
  private val labReportRepository: LabReportRepository,
  private val labResultAmendmentRepository: LabResultAmendmentRepository,
  private val specimenRepository: PathSpecimenRepository,
  private val cultureRepository: MicroCultureRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val hospitalRepository: HospitalRepository,
  private val labService: LabService,
  private val numbering: DocumentNumbering,
) {
  // -- collection centres ---------------------------------------------------

  @Transactional(readOnly = true)
  fun collectionCenters(hospitalId: UUID): List<CollectionCenterView> =
    collectionCenterRepository.findByHospitalIdOrderByNameAsc(hospitalId).map { CollectionCenterView.from(it) }

  @Transactional
  fun createCollectionCenter(
    hospitalId: UUID,
    dto: CollectionCenterRequest,
    actorId: UUID?,
  ): CollectionCenterView {
    val code = dto.code.trim().uppercase()
    val name = dto.name.trim()
    if (code.isEmpty()) throw IllegalArgumentException("COLLECTION_CENTER_CODE_REQUIRED")
    if (name.isEmpty()) throw IllegalArgumentException("COLLECTION_CENTER_NAME_REQUIRED")
    if (collectionCenterRepository.findByHospitalIdAndCodeIgnoreCase(hospitalId, code) != null) {
      throw IllegalStateException("COLLECTION_CENTER_EXISTS")
    }
    val saved =
      collectionCenterRepository.save(
        LabCollectionCenter(
          hospitalId = hospitalId,
          code = code,
          name = name,
          address = dto.address?.trim()?.ifEmpty { null },
          city = dto.city?.trim()?.ifEmpty { null },
          pincode = dto.pincode?.trim()?.ifEmpty { null },
          phone = dto.phone?.trim()?.ifEmpty { null },
          contactPerson = dto.contactPerson?.trim()?.ifEmpty { null },
          isActive = dto.isActive,
        ).also { it.createdBy = actorId },
      )
    return CollectionCenterView.from(saved)
  }

  @Transactional
  fun updateCollectionCenter(
    id: UUID,
    hospitalId: UUID,
    dto: CollectionCenterRequest,
    actorId: UUID?,
  ): CollectionCenterView {
    val center =
      collectionCenterRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("COLLECTION_CENTER_NOT_FOUND")
    val code = dto.code.trim().uppercase()
    val name = dto.name.trim()
    if (code.isEmpty() || name.isEmpty()) throw IllegalArgumentException("COLLECTION_CENTER_CODE_NAME_REQUIRED")
    val duplicate = collectionCenterRepository.findByHospitalIdAndCodeIgnoreCase(hospitalId, code)
    if (duplicate != null && duplicate.id != center.id) throw IllegalStateException("COLLECTION_CENTER_EXISTS")
    center.code = code
    center.name = name
    center.address = dto.address?.trim()?.ifEmpty { null }
    center.city = dto.city?.trim()?.ifEmpty { null }
    center.pincode = dto.pincode?.trim()?.ifEmpty { null }
    center.phone = dto.phone?.trim()?.ifEmpty { null }
    center.contactPerson = dto.contactPerson?.trim()?.ifEmpty { null }
    center.isActive = dto.isActive
    center.updatedBy = actorId
    return CollectionCenterView.from(collectionCenterRepository.save(center))
  }

  // -- specimen labels ------------------------------------------------------

  @Transactional
  fun specimenLabels(
    orderId: UUID,
    hospitalId: UUID?,
    markPrinted: Boolean,
    actorId: UUID?,
  ): List<SpecimenLabelView> {
    val order =
      labOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("LAB_ORDER_NOT_FOUND") }
    requireSameHospital(hospitalId, order.hospitalId)
    val patient = patientRecordRepository.findById(order.patientId).orElse(null)
    val patientName =
      patient?.let { listOfNotNull(it.firstName, it.lastName).joinToString(" ").ifBlank { it.mrn } } ?: order.patientId.toString()
    val tests = labTestRequestRepository.findByLabOrderId(orderId)
    val barcode = order.barcodeId ?: order.orderNumber
    val labels =
      if (tests.isEmpty()) {
        listOf(
          SpecimenLabelView(
            orderId = orderId,
            orderNumber = order.orderNumber,
            barcode = barcode,
            patientId = order.patientId,
            patientName = patientName,
            patientMrn = patient?.mrn,
            testCode = null,
            testName = null,
            specimenType = order.collectionMode,
            priority = order.priority,
            collectionMode = order.collectionMode,
            collectionCenterName = order.collectionCenterName,
            homeCollectionAddress = order.homeCollectionAddress,
            homeCollectionAt = order.homeCollectionAt,
            orderedAt = order.orderedAt,
            printedAt = order.labelPrintedAt,
          ),
        )
      } else {
        tests.map { test ->
          SpecimenLabelView(
            orderId = orderId,
            orderNumber = order.orderNumber,
            barcode = if (tests.size > 1) "$barcode-${test.testCode}" else barcode,
            patientId = order.patientId,
            patientName = patientName,
            patientMrn = patient?.mrn,
            testCode = test.testCode,
            testName = test.testName,
            specimenType = order.collectionMode,
            priority = order.priority,
            collectionMode = order.collectionMode,
            collectionCenterName = order.collectionCenterName,
            homeCollectionAddress = order.homeCollectionAddress,
            homeCollectionAt = order.homeCollectionAt,
            orderedAt = order.orderedAt,
            printedAt = order.labelPrintedAt,
          )
        }
      }
    if (markPrinted) {
      val now = Instant.now()
      order.labelPrintedAt = now
      order.updatedBy = actorId
      labOrderRepository.save(order)
      return labels.map { it.copy(printedAt = now) }
    }
    return labels
  }

  // -- outsourced referrals -------------------------------------------------

  @Transactional(readOnly = true)
  fun referrals(
    hospitalId: UUID?,
    status: String?,
  ): List<ReferralView> {
    val normalized = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalized != null && normalized !in REFERRAL_STATUSES) throw IllegalArgumentException("LAB_REFERRAL_STATUS_INVALID")
    return referralRepository.findAllForHospital(hospitalId, normalized).map { referral ->
      val orderNumber = labOrderRepository.findById(referral.labOrderId).orElse(null)?.orderNumber
      ReferralView.from(referral, orderNumber)
    }
  }

  @Transactional
  fun createReferral(
    orderId: UUID,
    hospitalId: UUID?,
    dto: ReferralCreateRequest,
    actorId: UUID?,
  ): ReferralView {
    val order = labOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("LAB_ORDER_NOT_FOUND") }
    requireSameHospital(hospitalId, order.hospitalId)
    if (order.status == "rejected" || order.resultStatus == "released") throw IllegalStateException("LAB_ORDER_NOT_REFERRABLE")
    val targetHospital = order.hospitalId ?: throw IllegalStateException("LAB_ORDER_HOSPITAL_REQUIRED")
    val labName = dto.externalLabName.trim()
    if (labName.isEmpty()) throw IllegalArgumentException("LAB_REFERRAL_EXTERNAL_LAB_REQUIRED")
    if (dto.costInr != null && dto.costInr < java.math.BigDecimal.ZERO) throw IllegalArgumentException("LAB_REFERRAL_COST_INVALID")
    val referralNo = String.format("REF-%d-%04d", Year.now().value, numbering.next(targetHospital, "LAB_REFERRAL"))
    val saved =
      referralRepository.save(
        LabReferral(
          hospitalId = targetHospital,
          labOrderId = orderId,
          referralNo = referralNo,
          externalLabName = labName,
          externalLabCode = dto.externalLabCode?.trim()?.ifEmpty { null },
          externalLabNabl = dto.externalLabNabl?.trim()?.ifEmpty { null },
          reason =
            dto.reason
              ?.trim()
              ?.take(400)
              ?.ifEmpty { null },
          status = "CREATED",
          trackingNo = dto.trackingNo?.trim()?.ifEmpty { null },
          costInr = dto.costInr,
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    order.outsourced = true
    order.outsourcedLabName = labName
    order.updatedBy = actorId
    labOrderRepository.save(order)
    return ReferralView.from(saved, order.orderNumber)
  }

  @Transactional
  fun sendReferral(
    id: UUID,
    hospitalId: UUID?,
    trackingNo: String?,
    actorId: UUID?,
  ): ReferralView {
    val referral = findReferral(id, hospitalId)
    if (referral.status != "CREATED") throw IllegalStateException("LAB_REFERRAL_WRONG_STATUS")
    referral.status = "SENT"
    referral.sentAt = Instant.now()
    if (!trackingNo.isNullOrBlank()) referral.trackingNo = trackingNo.trim().take(100)
    referral.updatedBy = actorId
    val saved = referralRepository.save(referral)
    val order = labOrderRepository.findById(saved.labOrderId).orElse(null)
    return ReferralView.from(saved, order?.orderNumber)
  }

  @Transactional
  fun receiveReferral(
    id: UUID,
    hospitalId: UUID?,
    dto: ReferralReceiveRequest,
    actorId: UUID?,
  ): ReferralView {
    val referral = findReferral(id, hospitalId)
    if (referral.status != "SENT") throw IllegalStateException("LAB_REFERRAL_WRONG_STATUS")
    if (dto.resultSummary.isNullOrBlank() && dto.results.isEmpty()) {
      throw IllegalArgumentException("LAB_REFERRAL_RESULT_REQUIRED")
    }
    val order = labOrderRepository.findById(referral.labOrderId).orElseThrow { IllegalArgumentException("LAB_ORDER_NOT_FOUND") }
    if (dto.results.isNotEmpty()) {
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
          throw IllegalStateException("LAB_ORDER_WRONG_STATUS")
        }
      }
      labService.enterResults(orderId, dto.results, enteredBy = actorId, enteredVia = "OUTSOURCED")
    }
    referral.status = "RECEIVED"
    referral.receivedAt = Instant.now()
    referral.resultSummary = dto.resultSummary
      ?.trim()
      ?.take(4000)
      ?.ifEmpty { null } ?: referral.resultSummary
    if (!dto.trackingNo.isNullOrBlank()) referral.trackingNo = dto.trackingNo.trim().take(100)
    if (!dto.notes.isNullOrBlank()) referral.notes = dto.notes.trim().take(600)
    referral.updatedBy = actorId
    val saved = referralRepository.save(referral)
    return ReferralView.from(saved, order.orderNumber)
  }

  @Transactional
  fun cancelReferral(
    id: UUID,
    hospitalId: UUID?,
    reason: String?,
    actorId: UUID?,
  ): ReferralView {
    val referral = findReferral(id, hospitalId)
    if (referral.status !in setOf("CREATED", "SENT")) throw IllegalStateException("LAB_REFERRAL_WRONG_STATUS")
    referral.status = "CANCELLED"
    if (!reason.isNullOrBlank()) referral.notes = reason.trim().take(600)
    referral.updatedBy = actorId
    val saved = referralRepository.save(referral)
    val order = labOrderRepository.findById(saved.labOrderId).orElse(null)
    return ReferralView.from(saved, order?.orderNumber)
  }

  private fun findReferral(
    id: UUID,
    hospitalId: UUID?,
  ): LabReferral {
    val referral = referralRepository.findById(id).orElseThrow { IllegalArgumentException("LAB_REFERRAL_NOT_FOUND") }
    requireSameHospital(hospitalId, referral.hospitalId)
    return referral
  }

  // -- NABL / EQAS / AMC / traceability ------------------------------------

  @Transactional(readOnly = true)
  fun nablRecords(hospitalId: UUID): List<NablView> = nablRepository.findByHospitalIdOrderByValidUntilDesc(hospitalId).map { NablView.from(it) }

  @Transactional
  fun createNabl(
    hospitalId: UUID,
    dto: NablRequest,
    actorId: UUID?,
  ): NablView {
    val cert = dto.certificateNo.trim()
    if (cert.isEmpty()) throw IllegalArgumentException("NABL_CERTIFICATE_REQUIRED")
    if (dto.issuedOn != null && dto.validUntil != null && dto.validUntil.isBefore(dto.issuedOn)) {
      throw IllegalArgumentException("NABL_VALIDITY_INVALID")
    }
    val status = (
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    )
    if (status !in setOf("ACTIVE", "EXPIRED", "SUSPENDED", "PENDING")) throw IllegalArgumentException("NABL_STATUS_INVALID")
    if (nablRepository.findByHospitalIdAndCertificateNoIgnoreCase(hospitalId, cert) != null) {
      throw IllegalStateException("NABL_CERTIFICATE_EXISTS")
    }
    return NablView.from(
      nablRepository.save(
        LabNablRecord(
          hospitalId = hospitalId,
          certificateNo = cert,
          scope =
            dto.scope
              ?.trim()
              ?.take(400)
              ?.ifEmpty { null },
          issuedOn = dto.issuedOn,
          validUntil = dto.validUntil,
          status = status,
          documentRef =
            dto.documentRef
              ?.trim()
              ?.take(300)
              ?.ifEmpty { null },
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      ),
    )
  }

  @Transactional(readOnly = true)
  fun eqasRecords(hospitalId: UUID): List<EqasView> = eqasRepository.findByHospitalIdOrderByReportedAtDesc(hospitalId).map { EqasView.from(it) }

  @Transactional
  fun createEqas(
    hospitalId: UUID,
    dto: EqasRequest,
    actorId: UUID?,
  ): EqasView {
    val testCode = dto.testCode.trim().uppercase()
    val programme = dto.programme.trim()
    val cycle = dto.cycle.trim()
    if (testCode.isEmpty() || programme.isEmpty() || cycle.isEmpty()) {
      throw IllegalArgumentException("EQAS_FIELDS_REQUIRED")
    }
    val result = (
      dto.result
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    )
    if (result !in setOf("ACCEPTABLE", "UNACCEPTABLE", "PENDING")) throw IllegalArgumentException("EQAS_RESULT_INVALID")
    if (dto.score != null && dto.score < 0.0) throw IllegalArgumentException("EQAS_SCORE_INVALID")
    return EqasView.from(
      eqasRepository.save(
        LabEqasRecord(
          hospitalId = hospitalId,
          testCode = testCode,
          programme = programme.take(120),
          cycle = cycle.take(60),
          instrument =
            dto.instrument
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          reportedAt = dto.reportedAt ?: Instant.now(),
          targetValue = dto.targetValue,
          observedValue = dto.observedValue,
          score = dto.score,
          result = result,
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      ),
    )
  }

  @Transactional(readOnly = true)
  fun amcRecords(hospitalId: UUID): List<AmcView> = amcRepository.findByHospitalIdOrderByEndDateDesc(hospitalId).map { AmcView.from(it) }

  @Transactional
  fun createAmc(
    hospitalId: UUID,
    dto: AmcRequest,
    actorId: UUID?,
  ): AmcView {
    val equipment = dto.equipmentName.trim()
    val vendor = dto.vendor.trim()
    val contractNo = dto.contractNo.trim()
    if (equipment.isEmpty() || vendor.isEmpty() || contractNo.isEmpty()) throw IllegalArgumentException("AMC_FIELDS_REQUIRED")
    if (dto.endDate.isBefore(dto.startDate)) throw IllegalArgumentException("AMC_DATES_INVALID")
    if (dto.costInr != null && dto.costInr < java.math.BigDecimal.ZERO) throw IllegalArgumentException("AMC_COST_INVALID")
    val status = (
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    )
    if (status !in setOf("ACTIVE", "EXPIRED", "CANCELLED")) throw IllegalArgumentException("AMC_STATUS_INVALID")
    if (amcRepository.findByHospitalIdAndContractNoIgnoreCase(hospitalId, contractNo) != null) {
      throw IllegalStateException("AMC_CONTRACT_EXISTS")
    }
    return AmcView.from(
      amcRepository.save(
        LabAmcRecord(
          hospitalId = hospitalId,
          equipmentName = equipment.take(150),
          vendor = vendor.take(150),
          contractNo = contractNo.take(100),
          startDate = dto.startDate,
          endDate = dto.endDate,
          costInr = dto.costInr,
          serviceSchedule =
            dto.serviceSchedule
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = status,
          lastServiceAt = dto.lastServiceAt,
          nextServiceAt = dto.nextServiceAt,
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      ),
    )
  }

  @Transactional(readOnly = true)
  fun traceabilityRecords(
    hospitalId: UUID,
    orderId: UUID?,
  ): List<TraceabilityView> = traceabilityRepository.findAllForHospital(hospitalId, orderId).map { TraceabilityView.from(it) }

  @Transactional
  fun createTraceability(
    hospitalId: UUID,
    dto: TraceabilityRequest,
    actorId: UUID?,
  ): TraceabilityView {
    val order = labOrderRepository.findById(dto.labOrderId).orElseThrow { IllegalArgumentException("LAB_ORDER_NOT_FOUND") }
    requireSameHospital(hospitalId, order.hospitalId)
    if (dto.labTestRequestId != null) {
      val test =
        labTestRequestRepository.findById(dto.labTestRequestId).orElseThrow { IllegalArgumentException("LAB_TEST_REQUEST_NOT_FOUND") }
      if (test.labOrderId != dto.labOrderId) throw IllegalArgumentException("LAB_TEST_REQUEST_NOT_FOUND")
    }
    return TraceabilityView.from(
      traceabilityRepository.save(
        LabTraceabilityRecord(
          hospitalId = hospitalId,
          labOrderId = dto.labOrderId,
          labTestRequestId = dto.labTestRequestId,
          barcode =
            dto.barcode
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null } ?: order.barcodeId ?: order.orderNumber,
          specimenType =
            dto.specimenType
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          instrument =
            dto.instrument
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          reagentLot =
            dto.reagentLot
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          calibratorLot =
            dto.calibratorLot
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          qcRunId = dto.qcRunId,
          performedBy = dto.performedBy ?: actorId,
          performedAt = dto.performedAt ?: Instant.now(),
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      ),
    )
  }

  // -- synoptic reporting ---------------------------------------------------

  @Transactional(readOnly = true)
  fun synopticTemplates(
    hospitalId: UUID?,
    subjectType: String?,
  ): List<SynopticTemplateView> {
    val normalized = subjectType?.trim()?.uppercase()?.ifEmpty { null }
    if (normalized != null && normalized !in setOf("HISTO", "MICRO")) throw IllegalArgumentException("SYNOPTIC_SUBJECT_TYPE_INVALID")
    return synopticTemplateRepository.findActiveForHospital(hospitalId, normalized).map { SynopticTemplateView.from(it) }
  }

  @Transactional
  fun createSynopticTemplate(
    hospitalId: UUID,
    dto: SynopticTemplateRequest,
    actorId: UUID?,
  ): SynopticTemplateView {
    val code = dto.code.trim().uppercase()
    val name = dto.name.trim()
    val subjectType = dto.subjectType.trim().uppercase()
    if (code.isEmpty() || name.isEmpty()) throw IllegalArgumentException("SYNOPTIC_TEMPLATE_FIELDS_REQUIRED")
    if (subjectType !in setOf("HISTO", "MICRO")) throw IllegalArgumentException("SYNOPTIC_SUBJECT_TYPE_INVALID")
    if (dto.schemaJson.isEmpty()) throw IllegalArgumentException("SYNOPTIC_SCHEMA_REQUIRED")
    validateSchema(dto.schemaJson)
    val existing = synopticTemplateRepository.findActiveForHospital(hospitalId, null).filter { it.code == code && it.hospitalId == hospitalId }
    val nextVersion = (existing.maxOfOrNull { it.templateVersion } ?: 0) + 1
    return SynopticTemplateView.from(
      synopticTemplateRepository.save(
        LabSynopticTemplate(
          hospitalId = hospitalId,
          code = code,
          name = name.take(200),
          subjectType = subjectType,
          cancerSite =
            dto.cancerSite
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          templateVersion = nextVersion,
          schemaJson = dto.schemaJson,
          isActive = dto.isActive,
        ).also { it.createdBy = actorId },
      ),
    )
  }

  private fun validateSchema(schema: List<Map<String, Any?>>) {
    val keys = mutableSetOf<String>()
    schema.forEach { field ->
      val key = field["key"]?.toString()?.trim().orEmpty()
      val label = field["label"]?.toString()?.trim().orEmpty()
      val type =
        field["type"]
          ?.toString()
          ?.trim()
          ?.lowercase()
          .orEmpty()
      if (key.isEmpty() || label.isEmpty()) throw IllegalArgumentException("SYNOPTIC_SCHEMA_FIELD_REQUIRED")
      if (!keys.add(key)) throw IllegalArgumentException("SYNOPTIC_SCHEMA_DUPLICATE_KEY")
      if (type !in setOf("text", "textarea", "number", "select", "date", "boolean")) {
        throw IllegalArgumentException("SYNOPTIC_SCHEMA_FIELD_TYPE_INVALID")
      }
      if (type == "select" && (field["options"] as? Collection<*>)?.isEmpty() != false) {
        throw IllegalArgumentException("SYNOPTIC_SCHEMA_OPTIONS_REQUIRED")
      }
    }
  }

  @Transactional(readOnly = true)
  fun synopticReports(
    hospitalId: UUID,
    subjectType: String?,
    status: String?,
  ): List<SynopticReportView> {
    val normalizedType = subjectType?.trim()?.uppercase()?.ifEmpty { null }
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedType != null && normalizedType !in setOf("HISTO", "MICRO")) throw IllegalArgumentException("SYNOPTIC_SUBJECT_TYPE_INVALID")
    if (normalizedStatus != null && normalizedStatus !in setOf("DRAFT", "FINAL")) throw IllegalArgumentException("SYNOPTIC_STATUS_INVALID")
    return synopticReportRepository.findAllForHospital(hospitalId, normalizedType, normalizedStatus).map { SynopticReportView.from(it) }
  }

  @Transactional
  fun createSynopticReport(
    hospitalId: UUID,
    dto: SynopticReportRequest,
    actorId: UUID?,
  ): SynopticReportView {
    val template = findSynopticTemplate(hospitalId, dto.templateCode.trim().uppercase(), dto.subjectType)
    val data = dto.data
    validateData(template, data, requireRequired = false)
    val (patientId, labOrderId) = resolveSynopticLinks(hospitalId, template, dto)
    val saved =
      synopticReportRepository.save(
        LabSynopticReport(
          hospitalId = hospitalId,
          templateCode = template.code,
          templateName = template.name,
          subjectType = template.subjectType,
          pathSpecimenId = dto.pathSpecimenId,
          microCultureId = dto.microCultureId,
          labOrderId = labOrderId,
          patientId = patientId,
          data = data,
          status = "DRAFT",
        ).also { it.createdBy = actorId },
      )
    return SynopticReportView.from(saved)
  }

  @Transactional
  fun updateSynopticReport(
    id: UUID,
    hospitalId: UUID,
    dto: SynopticReportRequest,
    actorId: UUID?,
  ): SynopticReportView {
    val report =
      synopticReportRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SYNOPTIC_REPORT_NOT_FOUND")
    if (report.status == "FINAL") throw IllegalStateException("SYNOPTIC_REPORT_FINALIZED")
    val template = findSynopticTemplate(hospitalId, report.templateCode, report.subjectType)
    validateData(template, dto.data, requireRequired = false)
    report.data = dto.data
    report.updatedBy = actorId
    return SynopticReportView.from(synopticReportRepository.save(report))
  }

  @Transactional
  fun finalizeSynopticReport(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): SynopticReportView {
    val report =
      synopticReportRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SYNOPTIC_REPORT_NOT_FOUND")
    if (report.status == "FINAL") throw IllegalStateException("SYNOPTIC_REPORT_ALREADY_FINAL")
    val template = findSynopticTemplate(hospitalId, report.templateCode, report.subjectType)
    validateData(template, report.data, requireRequired = true)
    report.status = "FINAL"
    report.signedBy = actorId
    report.signedAt = Instant.now()
    report.updatedBy = actorId
    return SynopticReportView.from(synopticReportRepository.save(report))
  }

  private fun findSynopticTemplate(
    hospitalId: UUID,
    code: String,
    subjectType: String?,
  ): LabSynopticTemplate {
    if (code.isEmpty()) throw IllegalArgumentException("SYNOPTIC_TEMPLATE_CODE_REQUIRED")
    val normalizedType = subjectType?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedType != null && normalizedType !in setOf("HISTO", "MICRO")) throw IllegalArgumentException("SYNOPTIC_SUBJECT_TYPE_INVALID")
    val matches =
      synopticTemplateRepository.findActiveForHospital(hospitalId, normalizedType).filter { it.code == code }
    val template =
      matches.maxWithOrNull(compareBy<LabSynopticTemplate> { it.hospitalId != null }.thenBy { it.templateVersion })
        ?: throw IllegalArgumentException("SYNOPTIC_TEMPLATE_NOT_FOUND")
    if (normalizedType != null && template.subjectType != normalizedType) throw IllegalArgumentException("SYNOPTIC_TEMPLATE_SUBJECT_MISMATCH")
    return template
  }

  private fun validateData(
    template: LabSynopticTemplate,
    data: Map<String, Any?>,
    requireRequired: Boolean,
  ) {
    template.schemaJson.forEach { field ->
      val key = field["key"]?.toString() ?: return@forEach
      val required = field["required"] == true
      val value = data[key]
      val blank = value == null || (value is String && value.isBlank())
      if (required && requireRequired && blank) throw IllegalArgumentException("SYNOPTIC_REQUIRED_FIELD_MISSING: $key")
      if (value == null || blank) return@forEach
      val type = field["type"]?.toString()?.lowercase()
      if (type == "number" && value !is Number && value.toString().trim().toDoubleOrNull() == null) {
        throw IllegalArgumentException("SYNOPTIC_NUMBER_INVALID: $key")
      }
      if (type == "select") {
        val options = (field["options"] as? Collection<*>)?.map { it.toString() } ?: emptyList()
        if (options.isNotEmpty() && value.toString() !in options) throw IllegalArgumentException("SYNOPTIC_OPTION_INVALID: $key")
      }
    }
  }

  private fun resolveSynopticLinks(
    hospitalId: UUID,
    template: LabSynopticTemplate,
    dto: SynopticReportRequest,
  ): Pair<UUID?, UUID?> {
    var patientId = dto.patientId
    var labOrderId = dto.labOrderId
    if (template.subjectType == "HISTO") {
      val specimenId = dto.pathSpecimenId ?: throw IllegalArgumentException("SYNOPTIC_SPECIMEN_REQUIRED")
      val specimen =
        specimenRepository.findByIdAndHospitalId(specimenId, hospitalId)
          ?: throw IllegalArgumentException("PATH_SPECIMEN_NOT_FOUND")
      patientId = specimen.patientId
    } else {
      val cultureId = dto.microCultureId ?: throw IllegalArgumentException("SYNOPTIC_CULTURE_REQUIRED")
      val culture =
        cultureRepository.findByIdAndHospitalId(cultureId, hospitalId)
          ?: throw IllegalArgumentException("MICRO_CULTURE_NOT_FOUND")
      labOrderId = culture.labOrderId
      val order = labOrderRepository.findById(culture.labOrderId).orElseThrow { IllegalArgumentException("LAB_ORDER_NOT_FOUND") }
      requireSameHospital(hospitalId, order.hospitalId)
      patientId = order.patientId
    }
    if (labOrderId != null) {
      val order = labOrderRepository.findById(labOrderId).orElseThrow { IllegalArgumentException("LAB_ORDER_NOT_FOUND") }
      requireSameHospital(hospitalId, order.hospitalId)
      if (order.patientId != patientId) throw IllegalArgumentException("SYNOPTIC_PATIENT_MISMATCH")
      patientId = order.patientId
    }
    return patientId to labOrderId
  }

  // -- closed-loop critical results ----------------------------------------

  @Transactional(readOnly = true)
  fun criticalCommunications(
    criticalResultId: UUID,
    hospitalId: UUID?,
  ): List<CriticalCommunicationView> {
    val critical = findCritical(criticalResultId, hospitalId)
    return criticalCommunicationRepository.findByCriticalResultIdOrderByAttemptedAtDesc(critical.id!!).map { CriticalCommunicationView.from(it) }
  }

  @Transactional
  fun addCriticalCommunication(
    criticalResultId: UUID,
    hospitalId: UUID?,
    dto: CriticalCommunicationRequest,
    actorId: UUID?,
  ): CriticalCommunicationView {
    val critical = findCritical(criticalResultId, hospitalId)
    val recipientType = dto.recipientType.trim().uppercase()
    if (recipientType !in setOf("CONSULTANT", "PATIENT", "HOD", "CMO", "OTHER")) throw IllegalArgumentException("CRITICAL_RECIPIENT_TYPE_INVALID")
    val channel = dto.channel.trim().uppercase()
    if (channel !in setOf("PHONE", "SMS", "WHATSAPP", "EMAIL", "IN_APP", "PORTAL")) throw IllegalArgumentException("CRITICAL_CHANNEL_INVALID")
    val status = (
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "NOTIFIED"
    )
    if (status !in setOf("NOTIFIED", "ACKNOWLEDGED", "FAILED")) throw IllegalArgumentException("CRITICAL_COMM_STATUS_INVALID")
    if (dto.treatingConsultantId != null) critical.treatingConsultantId = dto.treatingConsultantId
    if (recipientType == "CONSULTANT" && dto.recipientId != null && critical.treatingConsultantId == null) {
      critical.treatingConsultantId = dto.recipientId
    }
    val now = Instant.now()
    if (recipientType == "CONSULTANT" && status != "FAILED" && critical.consultantNotifiedAt == null) {
      critical.consultantNotifiedAt = now
    }
    if (recipientType == "PATIENT" && status != "FAILED" && critical.patientInformedAt == null) {
      critical.patientInformedAt = now
    }
    criticalResultRepository.save(critical)
    val saved =
      criticalCommunicationRepository.save(
        CriticalResultCommunication(
          hospitalId = critical.hospitalId,
          criticalResultId = critical.id!!,
          recipientType = recipientType,
          recipientId = dto.recipientId,
          recipientName =
            dto.recipientName
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          channel = channel,
          status = status,
          message =
            dto.message
              ?.trim()
              ?.take(1000)
              ?.ifEmpty { null },
          attemptedBy = actorId,
          attemptedAt = now,
          acknowledgedAt = if (status == "ACKNOWLEDGED") now else null,
          acknowledgedBy = if (status == "ACKNOWLEDGED") actorId else null,
          notes =
            dto.notes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return CriticalCommunicationView.from(saved)
  }

  @Transactional
  fun closeCriticalResult(
    criticalResultId: UUID,
    hospitalId: UUID?,
    dto: CriticalCloseRequest,
    actorId: UUID?,
  ): CriticalResultView {
    val critical = findCritical(criticalResultId, hospitalId)
    if (critical.status != "ACKNOWLEDGED") throw IllegalStateException("CRITICAL_RESULT_NOT_ACKNOWLEDGED")
    val note = dto.documentationNote.trim()
    if (note.isEmpty()) throw IllegalArgumentException("CRITICAL_DOCUMENTATION_REQUIRED")
    val comms = criticalCommunicationRepository.findByCriticalResultIdOrderByAttemptedAtDesc(critical.id!!)
    val consultantNotified = comms.any { it.recipientType == "CONSULTANT" && it.status in setOf("NOTIFIED", "ACKNOWLEDGED") }
    val patientNotified = comms.any { it.recipientType == "PATIENT" && it.status in setOf("NOTIFIED", "ACKNOWLEDGED") }
    if (!consultantNotified) throw IllegalStateException("CRITICAL_CONSULTANT_NOT_NOTIFIED")
    if (!patientNotified) throw IllegalStateException("CRITICAL_PATIENT_NOT_INFORMED")
    if (critical.closedAt != null) throw IllegalStateException("CRITICAL_RESULT_ALREADY_CLOSED")
    critical.closedAt = Instant.now()
    critical.closedBy = actorId
    critical.documentationNote = note.take(1000)
    critical.updatedBy = actorId
    criticalResultRepository.save(critical)
    return CriticalResultView.from(critical)
  }

  private fun findCritical(
    id: UUID,
    hospitalId: UUID?,
  ) = criticalResultRepository.findById(id).orElseThrow { IllegalArgumentException("CRITICAL_RESULT_NOT_FOUND") }.also {
    requireSameHospital(hospitalId, it.hospitalId)
  }

  // -- lab report print view (local language) ------------------------------

  @Transactional(readOnly = true)
  fun reportPrintView(
    orderId: UUID,
    hospitalId: UUID?,
    language: String,
  ): LabReportPrintView {
    val order = labOrderRepository.findById(orderId).orElseThrow { IllegalArgumentException("LAB_ORDER_NOT_FOUND") }
    requireSameHospital(hospitalId, order.hospitalId)
    val lang = language.trim().lowercase().ifEmpty { "en" }
    val labels = REPORT_LABELS[lang] ?: throw IllegalArgumentException("LAB_REPORT_LANGUAGE_UNSUPPORTED")
    val patient = patientRecordRepository.findById(order.patientId).orElse(null)
    val hospitalName = order.hospitalId?.let { hospitalRepository.findById(it).orElse(null)?.name } ?: ""
    val patientName = patient?.let { listOfNotNull(it.firstName, it.lastName).joinToString(" ").ifBlank { it.mrn } } ?: order.patientId.toString()
    val tests = labTestRequestRepository.findByLabOrderId(orderId).map { LabTestRequestView.from(it) }
    val amendments = labResultAmendmentRepository.findByLabOrderIdOrderByAmendedAtAsc(orderId).map { LabResultAmendmentView.from(it) }
    val reports = labReportRepository.findAllByLabOrderIdOrderByReportVersionDesc(orderId).map { LabReportView.from(it) }
    return LabReportPrintView(
      orderId = orderId,
      orderNumber = order.orderNumber,
      hospitalName = hospitalName,
      patientName = patientName,
      patientMrn = patient?.mrn,
      patientDob = patient?.dateOfBirth?.toString(),
      patientGender = patient?.gender,
      patientPhone = patient?.phone,
      orderedAt = order.orderedAt,
      releasedAt = order.releasedAt,
      language = lang,
      labels = labels,
      tests = tests,
      amendments = amendments,
      reports = reports,
      footer = "${labels.getValue("report")} - ${order.orderNumber} - ${labels.getValue("reportFooter")}",
    )
  }

  companion object {
    private val REFERRAL_STATUSES = setOf("CREATED", "SENT", "RECEIVED", "CANCELLED")

    private val REPORT_LABELS =
      mapOf(
        "en" to
          mapOf(
            "report" to "LABORATORY REPORT",
            "reportFooter" to "Squamed LIS",
            "patient" to "Patient",
            "mrn" to "MRN",
            "dob" to "DOB",
            "sex" to "Sex",
            "phone" to "Phone",
            "ordered" to "Ordered",
            "released" to "Released",
            "test" to "Test",
            "result" to "Result",
            "unit" to "Unit",
            "reference" to "Reference",
            "flag" to "Flag",
            "abnormal" to "ABNORMAL",
            "amendments" to "Amendments",
            "signature" to "Verified by pathologist",
          ),
        "hi" to
          mapOf(
            "report" to "प्रयोगशाला रिपोर्ट",
            "reportFooter" to "स्क्वामेड एलआईएस",
            "patient" to "रोगी",
            "mrn" to "एमआरएन",
            "dob" to "जन्म तिथि",
            "sex" to "लिंग",
            "phone" to "फोन",
            "ordered" to "आदेश दिया गया",
            "released" to "जारी किया गया",
            "test" to "जांच",
            "result" to "परिणाम",
            "unit" to "इकाई",
            "reference" to "संदर्भ",
            "flag" to "चिह्न",
            "abnormal" to "असामान्य",
            "amendments" to "संशोधन",
            "signature" to "पैथोलॉजिस्ट द्वारा सत्यापित",
          ),
        "ta" to
          mapOf(
            "report" to "ஆய்வக அறிக்கை",
            "reportFooter" to "ஸ்குவாமெட் எல்ஐஎஸ்",
            "patient" to "நோயாளி",
            "mrn" to "எம்ஆர்என்",
            "dob" to "பிறந்த தேதி",
            "sex" to "பாலினம்",
            "phone" to "தொலைபேசி",
            "ordered" to "ஆர்டர் செய்யப்பட்டது",
            "released" to "வெளியிடப்பட்டது",
            "test" to "பரிசோதனை",
            "result" to "முடிவு",
            "unit" to "அளவு",
            "reference" to "துணை",
            "flag" to "குறி",
            "abnormal" to "அசாதாரணம்",
            "amendments" to "திருத்தங்கள்",
            "signature" to "நோயியல் நிபுணரால் சரிபார்க்கப்பட்டது",
          ),
      )
  }
}
