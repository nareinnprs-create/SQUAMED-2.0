package com.squamed.core.patientplus.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.patientplus.api.PatientPlusAttendantPassDto
import com.squamed.core.patientplus.api.PatientPlusAttendantPassRequest
import com.squamed.core.patientplus.api.PatientPlusAttendantPassStatusRequest
import com.squamed.core.patientplus.api.PatientPlusEducationRequest
import com.squamed.core.patientplus.api.PatientPlusEducationStatusRequest
import com.squamed.core.patientplus.api.PatientPlusHomeCareCreateRequest
import com.squamed.core.patientplus.api.PatientPlusHomeCareRequestDto
import com.squamed.core.patientplus.api.PatientPlusHomeCareStatusRequest
import com.squamed.core.patientplus.api.PatientPlusInternationalDeskCaseDto
import com.squamed.core.patientplus.api.PatientPlusInternationalDeskRequest
import com.squamed.core.patientplus.api.PatientPlusInternationalDeskStatusRequest
import com.squamed.core.patientplus.api.PatientPlusPatientEducationItemDto
import com.squamed.core.patientplus.api.PatientPlusPriceTransparencyItemDto
import com.squamed.core.patientplus.api.PatientPlusPriceTransparencyRequest
import com.squamed.core.patientplus.api.PatientPlusPriceTransparencyStatusRequest
import com.squamed.core.patientplus.api.PatientPlusQueueWaitCommunicationDto
import com.squamed.core.patientplus.api.PatientPlusQueueWaitRequest
import com.squamed.core.patientplus.api.PatientPlusQueueWaitStatusRequest
import com.squamed.core.patientplus.domain.PatientPlusAttendantPass
import com.squamed.core.patientplus.domain.PatientPlusHomeCareRequest
import com.squamed.core.patientplus.domain.PatientPlusInternationalDeskCase
import com.squamed.core.patientplus.domain.PatientPlusPatientEducationItem
import com.squamed.core.patientplus.domain.PatientPlusPriceTransparencyItem
import com.squamed.core.patientplus.domain.PatientPlusQueueWaitCommunication
import com.squamed.core.patientplus.repository.PatientPlusAttendantPassRepository
import com.squamed.core.patientplus.repository.PatientPlusHomeCareRequestRepository
import com.squamed.core.patientplus.repository.PatientPlusInternationalDeskCaseRepository
import com.squamed.core.patientplus.repository.PatientPlusPatientEducationItemRepository
import com.squamed.core.patientplus.repository.PatientPlusPriceTransparencyItemRepository
import com.squamed.core.patientplus.repository.PatientPlusQueueWaitCommunicationRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class PatientPlusService(
  private val attendantPassRepository: PatientPlusAttendantPassRepository,
  private val internationalDeskCaseRepository: PatientPlusInternationalDeskCaseRepository,
  private val priceTransparencyItemRepository: PatientPlusPriceTransparencyItemRepository,
  private val queueWaitCommunicationRepository: PatientPlusQueueWaitCommunicationRepository,
  private val patientEducationItemRepository: PatientPlusPatientEducationItemRepository,
  private val homeCareRequestRepository: PatientPlusHomeCareRequestRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PASS_STATUSES = setOf("ISSUED", "ACTIVE", "EXPIRED", "REVOKED")
    val INTERNATIONAL_STATUSES = setOf("OPEN", "IN_PROGRESS", "CLOSED")
    val PRICE_STATUSES = setOf("PUBLISHED", "UNPUBLISHED")
    val QUEUE_CHANNELS = setOf("DISPLAY", "SMS", "WHATSAPP", "APP", "IVR")
    val QUEUE_STATUSES = setOf("QUEUED", "NOTIFIED", "CALLED", "COMPLETED")
    val EDUCATION_CHANNELS = setOf("PORTAL", "SMS", "WHATSAPP", "EMAIL", "PRINT")
    val EDUCATION_STATUSES = setOf("SENT", "DELIVERED", "ACKNOWLEDGED")
    val HOME_CARE_SERVICE_TYPES = setOf("HOME_COLLECTION", "HOME_CARE", "MEDICINE_DELIVERY", "AMBULANCE")
    val HOME_CARE_STATUSES = setOf("REQUESTED", "ASSIGNED", "COMPLETED", "CANCELLED")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- Attendant passes ----------------------------------------------------
  @Transactional(readOnly = true)
  fun attendantPasses(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatientPlusAttendantPassDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PASS_STATUSES) { "PATIENTPLUS_PASS_STATUS_INVALID" }
    return attendantPassRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatientPlusAttendantPassDto.from(it) }
  }

  @Transactional
  fun createAttendantPass(
    hospitalId: UUID,
    req: PatientPlusAttendantPassRequest,
  ): PatientPlusAttendantPassDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATIENTPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val name = req.attendantName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "PATIENTPLUS_PASS_NAME_INVALID" }
    val passCode = req.passCode?.trim()?.ifEmpty { null } ?: "AP-${UUID.randomUUID().toString().take(8).uppercase()}"
    require(passCode.length <= 60) { "PATIENTPLUS_PASS_CODE_INVALID" }
    val validFrom = req.validFrom ?: Instant.now()
    val validUntil = req.validUntil ?: throw IllegalArgumentException("PATIENTPLUS_PASS_VALID_UNTIL_REQUIRED")
    require(validUntil.isAfter(validFrom)) { "PATIENTPLUS_PASS_WINDOW_INVALID" }
    val saved =
      attendantPassRepository.save(
        PatientPlusAttendantPass(
          hospitalId = hospitalId,
          patientId = patientId,
          attendantName = name,
          relation =
            req.relation
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          phone =
            req.phone
              ?.trim()
              ?.take(20)
              ?.ifEmpty { null },
          passCode = passCode,
          ward =
            req.ward
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          validFrom = validFrom,
          validUntil = validUntil,
          status = "ISSUED",
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "patientplus.pass_issued",
        occurredAt = Instant.now(),
        source = "patientplus",
        entityType = "attendant_pass",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "passId" to saved.id,
            "patientId" to saved.patientId,
            "attendantName" to saved.attendantName,
            "passCode" to saved.passCode,
            "status" to saved.status,
            "location" to "PATIENT_PLUS",
          ),
      ),
    )
    return PatientPlusAttendantPassDto.from(saved)
  }

  @Transactional
  fun updateAttendantPassStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientPlusAttendantPassStatusRequest,
  ): PatientPlusAttendantPassDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PASS_STATUSES) { "PATIENTPLUS_PASS_STATUS_INVALID" }
    val pass =
      attendantPassRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTPLUS_PASS_NOT_FOUND")
    pass.status = status
    return PatientPlusAttendantPassDto.from(attendantPassRepository.save(pass))
  }

  // --- International desk --------------------------------------------------
  @Transactional(readOnly = true)
  fun internationalCases(
    hospitalId: UUID,
    status: String?,
    country: String?,
  ): List<PatientPlusInternationalDeskCaseDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in INTERNATIONAL_STATUSES) { "PATIENTPLUS_INTERNATIONAL_STATUS_INVALID" }
    val countryFilter = country?.trim()?.ifEmpty { null }
    return internationalDeskCaseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { countryFilter == null || it.country.equals(countryFilter, ignoreCase = true) }
      .map { PatientPlusInternationalDeskCaseDto.from(it) }
  }

  @Transactional
  fun createInternationalCase(
    hospitalId: UUID,
    req: PatientPlusInternationalDeskRequest,
  ): PatientPlusInternationalDeskCaseDto {
    val patientName = req.patientName?.trim().orEmpty()
    require(patientName.isNotEmpty() && patientName.length <= 160) { "PATIENTPLUS_INTERNATIONAL_PATIENT_NAME_INVALID" }
    val country = req.country?.trim().orEmpty()
    require(country.isNotEmpty() && country.length <= 80) { "PATIENTPLUS_INTERNATIONAL_COUNTRY_INVALID" }
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "PATIENTPLUS_LANGUAGE_INVALID" }
    val saved =
      internationalDeskCaseRepository.save(
        PatientPlusInternationalDeskCase(
          hospitalId = hospitalId,
          patientName = patientName,
          country = country,
          passportNo =
            req.passportNo
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          languageCode = language,
          serviceRequested =
            req.serviceRequested
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          coordinatorId = req.coordinatorId,
          status = "OPEN",
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "patientplus.international_case_opened",
        occurredAt = Instant.now(),
        source = "patientplus",
        entityType = "international_desk_case",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "caseId" to saved.id,
            "patientName" to saved.patientName,
            "country" to saved.country,
            "languageCode" to saved.languageCode,
            "status" to saved.status,
            "location" to "PATIENT_PLUS",
          ),
      ),
    )
    return PatientPlusInternationalDeskCaseDto.from(saved)
  }

  @Transactional
  fun updateInternationalCaseStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientPlusInternationalDeskStatusRequest,
  ): PatientPlusInternationalDeskCaseDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in INTERNATIONAL_STATUSES) { "PATIENTPLUS_INTERNATIONAL_STATUS_INVALID" }
    val case =
      internationalDeskCaseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTPLUS_INTERNATIONAL_NOT_FOUND")
    case.status = status
    req.coordinatorId?.let { case.coordinatorId = it }
    return PatientPlusInternationalDeskCaseDto.from(internationalDeskCaseRepository.save(case))
  }

  // --- Price transparency --------------------------------------------------
  @Transactional(readOnly = true)
  fun priceItems(
    hospitalId: UUID,
    status: String?,
    category: String?,
  ): List<PatientPlusPriceTransparencyItemDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PRICE_STATUSES) { "PATIENTPLUS_PRICE_STATUS_INVALID" }
    val cat = category?.trim()?.ifEmpty { null }
    return priceTransparencyItemRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { cat == null || it.category.equals(cat, ignoreCase = true) }
      .map { PatientPlusPriceTransparencyItemDto.from(it) }
  }

  @Transactional
  fun createPriceItem(
    hospitalId: UUID,
    req: PatientPlusPriceTransparencyRequest,
  ): PatientPlusPriceTransparencyItemDto {
    val item = req.itemOrPackage?.trim().orEmpty()
    require(item.isNotEmpty() && item.length <= 200) { "PATIENTPLUS_PRICE_ITEM_INVALID" }
    val price = req.indicativePriceInr ?: throw IllegalArgumentException("PATIENTPLUS_PRICE_AMOUNT_REQUIRED")
    require(price >= BigDecimal.ZERO) { "PATIENTPLUS_PRICE_AMOUNT_INVALID" }
    val saved =
      priceTransparencyItemRepository.save(
        PatientPlusPriceTransparencyItem(
          hospitalId = hospitalId,
          itemOrPackage = item,
          category =
            req.category
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          indicativePriceInr = price,
          notes = req.notes?.trim()?.ifEmpty { null },
          status = "PUBLISHED",
        ),
      )
    return PatientPlusPriceTransparencyItemDto.from(saved)
  }

  @Transactional
  fun updatePriceItemStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientPlusPriceTransparencyStatusRequest,
  ): PatientPlusPriceTransparencyItemDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PRICE_STATUSES) { "PATIENTPLUS_PRICE_STATUS_INVALID" }
    val item =
      priceTransparencyItemRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTPLUS_PRICE_NOT_FOUND")
    item.status = status
    return PatientPlusPriceTransparencyItemDto.from(priceTransparencyItemRepository.save(item))
  }

  // --- Queue wait ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun queueWaits(
    hospitalId: UUID,
    status: String?,
    department: String?,
  ): List<PatientPlusQueueWaitCommunicationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in QUEUE_STATUSES) { "PATIENTPLUS_QUEUE_STATUS_INVALID" }
    val dept = department?.trim()?.ifEmpty { null }
    return queueWaitCommunicationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { dept == null || it.department.equals(dept, ignoreCase = true) }
      .map { PatientPlusQueueWaitCommunicationDto.from(it) }
  }

  @Transactional
  fun createQueueWait(
    hospitalId: UUID,
    req: PatientPlusQueueWaitRequest,
  ): PatientPlusQueueWaitCommunicationDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val department = req.department?.trim().orEmpty()
    require(department.isNotEmpty() && department.length <= 120) { "PATIENTPLUS_QUEUE_DEPARTMENT_INVALID" }
    val wait = req.estimatedWaitMinutes ?: throw IllegalArgumentException("PATIENTPLUS_QUEUE_WAIT_REQUIRED")
    require(wait >= 0) { "PATIENTPLUS_QUEUE_WAIT_INVALID" }
    val channel =
      req.channel
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DISPLAY"
    require(channel in QUEUE_CHANNELS) { "PATIENTPLUS_QUEUE_CHANNEL_INVALID" }
    val saved =
      queueWaitCommunicationRepository.save(
        PatientPlusQueueWaitCommunication(
          hospitalId = hospitalId,
          patientId = req.patientId,
          tokenNo =
            req.tokenNo
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          department = department,
          estimatedWaitMinutes = wait,
          channel = channel,
          status = "QUEUED",
        ),
      )
    return PatientPlusQueueWaitCommunicationDto.from(saved)
  }

  @Transactional
  fun updateQueueWaitStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientPlusQueueWaitStatusRequest,
  ): PatientPlusQueueWaitCommunicationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in QUEUE_STATUSES) { "PATIENTPLUS_QUEUE_STATUS_INVALID" }
    val row =
      queueWaitCommunicationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTPLUS_QUEUE_NOT_FOUND")
    row.status = status
    when {
      status == "NOTIFIED" -> row.notifiedAt = req.notifiedAt ?: row.notifiedAt ?: Instant.now()
      req.notifiedAt != null -> row.notifiedAt = req.notifiedAt
    }
    return PatientPlusQueueWaitCommunicationDto.from(queueWaitCommunicationRepository.save(row))
  }

  // --- Education -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun educationItems(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    languageCode: String?,
  ): List<PatientPlusPatientEducationItemDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in EDUCATION_STATUSES) { "PATIENTPLUS_EDUCATION_STATUS_INVALID" }
    val lang = languageCode?.trim()?.lowercase()?.ifEmpty { null }
    return patientEducationItemRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { lang == null || it.languageCode.equals(lang, ignoreCase = true) }
      .map { PatientPlusPatientEducationItemDto.from(it) }
  }

  @Transactional
  fun createEducationItem(
    hospitalId: UUID,
    req: PatientPlusEducationRequest,
  ): PatientPlusPatientEducationItemDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val topic = req.topic?.trim().orEmpty()
    require(topic.isNotEmpty() && topic.length <= 200) { "PATIENTPLUS_EDUCATION_TOPIC_INVALID" }
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "PATIENTPLUS_LANGUAGE_INVALID" }
    val channel =
      req.channel
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PORTAL"
    require(channel in EDUCATION_CHANNELS) { "PATIENTPLUS_EDUCATION_CHANNEL_INVALID" }
    val saved =
      patientEducationItemRepository.save(
        PatientPlusPatientEducationItem(
          hospitalId = hospitalId,
          patientId = req.patientId,
          topic = topic,
          languageCode = language,
          channel = channel,
          status = "SENT",
          sentAt = Instant.now(),
        ),
      )
    return PatientPlusPatientEducationItemDto.from(saved)
  }

  @Transactional
  fun updateEducationStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientPlusEducationStatusRequest,
  ): PatientPlusPatientEducationItemDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in EDUCATION_STATUSES) { "PATIENTPLUS_EDUCATION_STATUS_INVALID" }
    val item =
      patientEducationItemRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTPLUS_EDUCATION_NOT_FOUND")
    item.status = status
    return PatientPlusPatientEducationItemDto.from(patientEducationItemRepository.save(item))
  }

  // --- Home care -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun homeCareRequests(
    hospitalId: UUID,
    status: String?,
    serviceType: String?,
  ): List<PatientPlusHomeCareRequestDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in HOME_CARE_STATUSES) { "PATIENTPLUS_HOMECARE_STATUS_INVALID" }
    val type = serviceType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in HOME_CARE_SERVICE_TYPES) { "PATIENTPLUS_HOMECARE_SERVICE_TYPE_INVALID" }
    return homeCareRequestRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.serviceType == type }
      .map { PatientPlusHomeCareRequestDto.from(it) }
  }

  @Transactional
  fun createHomeCareRequest(
    hospitalId: UUID,
    req: PatientPlusHomeCareCreateRequest,
  ): PatientPlusHomeCareRequestDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATIENTPLUS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val serviceType =
      req.serviceType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(serviceType in HOME_CARE_SERVICE_TYPES) { "PATIENTPLUS_HOMECARE_SERVICE_TYPE_INVALID" }
    val saved =
      homeCareRequestRepository.save(
        PatientPlusHomeCareRequest(
          hospitalId = hospitalId,
          patientId = patientId,
          serviceType = serviceType,
          address = req.address?.trim()?.ifEmpty { null },
          requestedAt = Instant.now(),
          status = "REQUESTED",
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "patientplus.home_care_requested",
        occurredAt = Instant.now(),
        source = "patientplus",
        entityType = "home_care_request",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "requestId" to saved.id,
            "patientId" to saved.patientId,
            "serviceType" to saved.serviceType,
            "status" to saved.status,
            "location" to "PATIENT_PLUS",
          ),
      ),
    )
    return PatientPlusHomeCareRequestDto.from(saved)
  }

  @Transactional
  fun updateHomeCareStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientPlusHomeCareStatusRequest,
  ): PatientPlusHomeCareRequestDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in HOME_CARE_STATUSES) { "PATIENTPLUS_HOMECARE_STATUS_INVALID" }
    val row =
      homeCareRequestRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTPLUS_HOMECARE_NOT_FOUND")
    row.status = status
    req.assignedTo?.let { row.assignedTo = it }
    when {
      status == "COMPLETED" -> row.completedAt = req.completedAt ?: row.completedAt ?: Instant.now()
      req.completedAt != null -> row.completedAt = req.completedAt
    }
    return PatientPlusHomeCareRequestDto.from(homeCareRequestRepository.save(row))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val passes = attendantPassRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val international = internationalDeskCaseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val prices = priceTransparencyItemRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val queues = queueWaitCommunicationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val education = patientEducationItemRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val homeCare = homeCareRequestRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activePasses" to passes.count { it.status == "ACTIVE" },
      "openInternationalCases" to international.count { it.status == "OPEN" || it.status == "IN_PROGRESS" },
      "publishedPriceItems" to prices.count { it.status == "PUBLISHED" },
      "queuedWaits" to queues.count { it.status == "QUEUED" || it.status == "NOTIFIED" },
      "educationCompleted" to education.count { it.status == "DELIVERED" || it.status == "ACKNOWLEDGED" },
      "openHomeCareRequests" to homeCare.count { it.status == "REQUESTED" || it.status == "ASSIGNED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("PATIENTPLUS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "PATIENTPLUS_PATIENT_NOT_FOUND" }
    return patient
  }
}
