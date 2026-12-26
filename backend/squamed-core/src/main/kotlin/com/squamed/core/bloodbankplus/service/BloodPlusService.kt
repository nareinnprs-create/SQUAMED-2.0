package com.squamed.core.bloodbankplus.service

import com.squamed.core.bloodbankplus.api.BloodPlusAppointmentDto
import com.squamed.core.bloodbankplus.api.BloodPlusAppointmentRequest
import com.squamed.core.bloodbankplus.api.BloodPlusAppointmentStatusRequest
import com.squamed.core.bloodbankplus.api.BloodPlusCampDto
import com.squamed.core.bloodbankplus.api.BloodPlusCampRequest
import com.squamed.core.bloodbankplus.api.BloodPlusCampStatusRequest
import com.squamed.core.bloodbankplus.api.BloodPlusComponentDto
import com.squamed.core.bloodbankplus.api.BloodPlusComponentRequest
import com.squamed.core.bloodbankplus.api.BloodPlusComponentStatusRequest
import com.squamed.core.bloodbankplus.api.BloodPlusCrossmatchDto
import com.squamed.core.bloodbankplus.api.BloodPlusCrossmatchRequest
import com.squamed.core.bloodbankplus.api.BloodPlusCrossmatchStatusRequest
import com.squamed.core.bloodbankplus.api.BloodPlusEraktkoshDto
import com.squamed.core.bloodbankplus.api.BloodPlusEraktkoshRequest
import com.squamed.core.bloodbankplus.api.BloodPlusEraktkoshStatusRequest
import com.squamed.core.bloodbankplus.api.BloodPlusHemovigilanceDto
import com.squamed.core.bloodbankplus.api.BloodPlusHemovigilanceRequest
import com.squamed.core.bloodbankplus.api.BloodPlusHemovigilanceStatusRequest
import com.squamed.core.bloodbankplus.api.BloodPlusIssueDto
import com.squamed.core.bloodbankplus.api.BloodPlusIssueRequest
import com.squamed.core.bloodbankplus.api.BloodPlusIssueStatusRequest
import com.squamed.core.bloodbankplus.api.BloodPlusLicenceDto
import com.squamed.core.bloodbankplus.api.BloodPlusLicenceRequest
import com.squamed.core.bloodbankplus.api.BloodPlusLicenceStatusRequest
import com.squamed.core.bloodbankplus.api.BloodPlusNatTestDto
import com.squamed.core.bloodbankplus.api.BloodPlusNatTestRequest
import com.squamed.core.bloodbankplus.api.BloodPlusNatTestStatusRequest
import com.squamed.core.bloodbankplus.api.BloodPlusReactionDto
import com.squamed.core.bloodbankplus.api.BloodPlusReactionRequest
import com.squamed.core.bloodbankplus.api.BloodPlusReactionStatusRequest
import com.squamed.core.bloodbankplus.api.BloodPlusReturnDto
import com.squamed.core.bloodbankplus.api.BloodPlusReturnRequest
import com.squamed.core.bloodbankplus.api.BloodPlusReturnStatusRequest
import com.squamed.core.bloodbankplus.domain.BloodPlusComponent
import com.squamed.core.bloodbankplus.domain.BloodPlusCrossmatch
import com.squamed.core.bloodbankplus.domain.BloodPlusDonorAppointment
import com.squamed.core.bloodbankplus.domain.BloodPlusDonorCamp
import com.squamed.core.bloodbankplus.domain.BloodPlusEraktkoshSubmission
import com.squamed.core.bloodbankplus.domain.BloodPlusHemovigilanceReport
import com.squamed.core.bloodbankplus.domain.BloodPlusIssue
import com.squamed.core.bloodbankplus.domain.BloodPlusLicenceRegister
import com.squamed.core.bloodbankplus.domain.BloodPlusNatTest
import com.squamed.core.bloodbankplus.domain.BloodPlusReactionReport
import com.squamed.core.bloodbankplus.domain.BloodPlusReturn
import com.squamed.core.bloodbankplus.repository.BloodPlusComponentRepository
import com.squamed.core.bloodbankplus.repository.BloodPlusCrossmatchRepository
import com.squamed.core.bloodbankplus.repository.BloodPlusDonorAppointmentRepository
import com.squamed.core.bloodbankplus.repository.BloodPlusDonorCampRepository
import com.squamed.core.bloodbankplus.repository.BloodPlusEraktkoshSubmissionRepository
import com.squamed.core.bloodbankplus.repository.BloodPlusHemovigilanceReportRepository
import com.squamed.core.bloodbankplus.repository.BloodPlusIssueRepository
import com.squamed.core.bloodbankplus.repository.BloodPlusLicenceRegisterRepository
import com.squamed.core.bloodbankplus.repository.BloodPlusNatTestRepository
import com.squamed.core.bloodbankplus.repository.BloodPlusReactionReportRepository
import com.squamed.core.bloodbankplus.repository.BloodPlusReturnRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class BloodPlusService(
  private val campRepository: BloodPlusDonorCampRepository,
  private val appointmentRepository: BloodPlusDonorAppointmentRepository,
  private val componentRepository: BloodPlusComponentRepository,
  private val natTestRepository: BloodPlusNatTestRepository,
  private val crossmatchRepository: BloodPlusCrossmatchRepository,
  private val issueRepository: BloodPlusIssueRepository,
  private val returnRepository: BloodPlusReturnRepository,
  private val reactionRepository: BloodPlusReactionReportRepository,
  private val hemovigilanceRepository: BloodPlusHemovigilanceReportRepository,
  private val eraktkoshRepository: BloodPlusEraktkoshSubmissionRepository,
  private val licenceRepository: BloodPlusLicenceRegisterRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val CAMP_STATUSES = setOf("PLANNED", "ACTIVE", "COMPLETED", "CANCELLED")
    val APPOINTMENT_STATUSES = setOf("BOOKED", "DONATED", "CANCELLED", "NO_SHOW")
    val COMPONENT_STATUSES = setOf("AVAILABLE", "RESERVED", "ISSUED", "EXPIRED", "DISCARDED")
    val COMPONENT_TYPES = setOf("PRBC", "FFP", "PLATELETS", "CRYO")
    val NAT_TEST_TYPES = setOf("HIV", "HBV", "HCV", "MALARIA", "SYPHILIS")
    val NAT_RESULTS = setOf("NON_REACTIVE", "REACTIVE")
    val NAT_STATUSES = setOf("PENDING", "NON_REACTIVE", "REACTIVE")
    val CROSSMATCH_COMPATIBILITY = setOf("COMPATIBLE", "INCOMPATIBLE")
    val CROSSMATCH_STATUSES = setOf("PENDING", "COMPATIBLE", "INCOMPATIBLE")
    val ISSUE_STATUSES = setOf("ISSUED", "TRANSFUSED", "RETURNED")
    val RETURN_STATUSES = setOf("REQUESTED", "ACCEPTED", "REJECTED")
    val REACTION_STATUSES = setOf("REPORTED", "UNDER_REVIEW", "CLOSED")
    val HEMOVIGILANCE_STATUSES = setOf("DRAFT", "SUBMITTED", "ACCEPTED")
    val ERAKTKOSH_STATUSES = setOf("PENDING", "SUBMITTED", "ACCEPTED")
    val LICENCE_STATUSES = setOf("VALID", "EXPIRING", "EXPIRED")

    private fun String?.trimOrNull(): String? = this?.trim()?.ifEmpty { null }

    private fun String?.normalizedStatus(): String = this?.trim()?.uppercase().orEmpty()
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "blood-plus-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("BLOODPLUS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "BLOODPLUS_PATIENT_NOT_FOUND" }
  }

  private fun findComponent(
    hospitalId: UUID,
    componentId: UUID,
  ): BloodPlusComponent =
    componentRepository.findByIdAndHospitalId(componentId, hospitalId)
      ?: throw IllegalArgumentException("BLOODPLUS_COMPONENT_NOT_FOUND")

  // --- Camps ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun camps(
    hospitalId: UUID,
    status: String?,
  ): List<BloodPlusCampDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in CAMP_STATUSES) { "BLOODPLUS_CAMP_STATUS_INVALID" }
    return campRepository
      .findByHospitalIdOrderByCampDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { BloodPlusCampDto.from(it) }
  }

  @Transactional
  fun createCamp(
    hospitalId: UUID,
    req: BloodPlusCampRequest,
  ): BloodPlusCampDto {
    val name = req.campName.trimOrNull() ?: throw IllegalArgumentException("BLOODPLUS_CAMP_NAME_REQUIRED")
    require(name.length <= 200) { "BLOODPLUS_CAMP_NAME_INVALID" }
    val date = req.campDate ?: throw IllegalArgumentException("BLOODPLUS_CAMP_DATE_REQUIRED")
    val location = req.location.trimOrNull()
    require(location == null || location.length <= 255) { "BLOODPLUS_CAMP_LOCATION_INVALID" }
    val organizer = req.organizer.trimOrNull()
    require(organizer == null || organizer.length <= 200) { "BLOODPLUS_CAMP_ORGANIZER_INVALID" }
    req.targetUnits?.let { require(it >= 0) { "BLOODPLUS_CAMP_TARGET_INVALID" } }
    val collected = req.collectedUnits ?: 0
    require(collected >= 0) { "BLOODPLUS_CAMP_COLLECTED_INVALID" }
    val status = (req.status.trimOrNull()?.uppercase()) ?: "PLANNED"
    require(status in CAMP_STATUSES) { "BLOODPLUS_CAMP_STATUS_INVALID" }
    val saved =
      campRepository.save(
        BloodPlusDonorCamp(
          hospitalId = hospitalId,
          campName = name,
          location = location,
          campDate = date,
          organizer = organizer,
          targetUnits = req.targetUnits,
          collectedUnits = collected,
          status = status,
        ),
      )
    return BloodPlusCampDto.from(saved)
  }

  @Transactional
  fun updateCampStatus(
    id: UUID,
    hospitalId: UUID,
    req: BloodPlusCampStatusRequest,
  ): BloodPlusCampDto {
    val status = req.status.normalizedStatus()
    require(status in CAMP_STATUSES) { "BLOODPLUS_CAMP_STATUS_INVALID" }
    val camp =
      campRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_CAMP_NOT_FOUND")
    req.collectedUnits?.let {
      require(it >= 0) { "BLOODPLUS_CAMP_COLLECTED_INVALID" }
      camp.collectedUnits = it
    }
    camp.status = status
    return BloodPlusCampDto.from(campRepository.save(camp))
  }

  // --- Donor appointments --------------------------------------------------
  @Transactional(readOnly = true)
  fun appointments(
    hospitalId: UUID,
    status: String?,
  ): List<BloodPlusAppointmentDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in APPOINTMENT_STATUSES) { "BLOODPLUS_APPOINTMENT_STATUS_INVALID" }
    return appointmentRepository
      .findByHospitalIdOrderByAppointmentAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { BloodPlusAppointmentDto.from(it) }
  }

  @Transactional
  fun createAppointment(
    hospitalId: UUID,
    req: BloodPlusAppointmentRequest,
  ): BloodPlusAppointmentDto {
    val name = req.donorName.trimOrNull() ?: throw IllegalArgumentException("BLOODPLUS_DONOR_NAME_REQUIRED")
    require(name.length <= 160) { "BLOODPLUS_DONOR_NAME_INVALID" }
    val bloodGroup = req.bloodGroup.trimOrNull() ?: throw IllegalArgumentException("BLOODPLUS_BLOOD_GROUP_REQUIRED")
    require(bloodGroup.length <= 10) { "BLOODPLUS_BLOOD_GROUP_INVALID" }
    val phone = req.phone.trimOrNull()
    require(phone == null || phone.length <= 20) { "BLOODPLUS_PHONE_INVALID" }
    val at = req.appointmentAt ?: throw IllegalArgumentException("BLOODPLUS_APPOINTMENT_AT_REQUIRED")
    req.campId?.let {
      campRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_CAMP_NOT_FOUND")
    }
    val status = (req.status.trimOrNull()?.uppercase()) ?: "BOOKED"
    require(status in APPOINTMENT_STATUSES) { "BLOODPLUS_APPOINTMENT_STATUS_INVALID" }
    val saved =
      appointmentRepository.save(
        BloodPlusDonorAppointment(
          hospitalId = hospitalId,
          campId = req.campId,
          donorName = name,
          bloodGroup = bloodGroup,
          phone = phone,
          appointmentAt = at,
          status = status,
        ),
      )
    return BloodPlusAppointmentDto.from(saved)
  }

  @Transactional
  fun updateAppointmentStatus(
    id: UUID,
    hospitalId: UUID,
    req: BloodPlusAppointmentStatusRequest,
  ): BloodPlusAppointmentDto {
    val status = req.status.normalizedStatus()
    require(status in APPOINTMENT_STATUSES) { "BLOODPLUS_APPOINTMENT_STATUS_INVALID" }
    val appointment =
      appointmentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_APPOINTMENT_NOT_FOUND")
    appointment.status = status
    return BloodPlusAppointmentDto.from(appointmentRepository.save(appointment))
  }

  // --- Components ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun components(
    hospitalId: UUID,
    status: String?,
  ): List<BloodPlusComponentDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in COMPONENT_STATUSES) { "BLOODPLUS_COMPONENT_STATUS_INVALID" }
    return componentRepository
      .findByHospitalIdOrderByExpiryDateAsc(hospitalId)
      .filter { st == null || it.status == st }
      .map { BloodPlusComponentDto.from(it) }
  }

  @Transactional
  fun createComponent(
    hospitalId: UUID,
    req: BloodPlusComponentRequest,
  ): BloodPlusComponentDto {
    val code = req.componentCode.trimOrNull() ?: throw IllegalArgumentException("BLOODPLUS_COMPONENT_CODE_REQUIRED")
    require(code.length <= 80) { "BLOODPLUS_COMPONENT_CODE_INVALID" }
    val bloodGroup = req.bloodGroup.trimOrNull() ?: throw IllegalArgumentException("BLOODPLUS_BLOOD_GROUP_REQUIRED")
    require(bloodGroup.length <= 10) { "BLOODPLUS_BLOOD_GROUP_INVALID" }
    val type = req.componentType.normalizedStatus()
    require(type in COMPONENT_TYPES) { "BLOODPLUS_COMPONENT_TYPE_INVALID" }
    val expiry = req.expiryDate ?: throw IllegalArgumentException("BLOODPLUS_COMPONENT_EXPIRY_REQUIRED")
    val location = req.storageLocation.trimOrNull()
    require(location == null || location.length <= 120) { "BLOODPLUS_STORAGE_LOCATION_INVALID" }
    val status = (req.status.trimOrNull()?.uppercase()) ?: "AVAILABLE"
    require(status in COMPONENT_STATUSES) { "BLOODPLUS_COMPONENT_STATUS_INVALID" }
    val saved =
      componentRepository.save(
        BloodPlusComponent(
          hospitalId = hospitalId,
          componentCode = code,
          bloodGroup = bloodGroup,
          componentType = type,
          expiryDate = expiry,
          storageLocation = location,
          status = status,
        ),
      )
    return BloodPlusComponentDto.from(saved)
  }

  @Transactional
  fun updateComponentStatus(
    id: UUID,
    hospitalId: UUID,
    req: BloodPlusComponentStatusRequest,
  ): BloodPlusComponentDto {
    val status = req.status.normalizedStatus()
    require(status in COMPONENT_STATUSES) { "BLOODPLUS_COMPONENT_STATUS_INVALID" }
    val component =
      componentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_COMPONENT_NOT_FOUND")
    req.storageLocation?.let {
      val value = it.trimOrNull()
      require(value == null || value.length <= 120) { "BLOODPLUS_STORAGE_LOCATION_INVALID" }
      component.storageLocation = value
    }
    component.status = status
    return BloodPlusComponentDto.from(componentRepository.save(component))
  }

  // --- NAT tests -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun natTests(
    hospitalId: UUID,
    status: String?,
  ): List<BloodPlusNatTestDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in NAT_STATUSES) { "BLOODPLUS_NAT_STATUS_INVALID" }
    return natTestRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { BloodPlusNatTestDto.from(it) }
  }

  @Transactional
  fun createNatTest(
    hospitalId: UUID,
    req: BloodPlusNatTestRequest,
  ): BloodPlusNatTestDto {
    val testType = req.testType.normalizedStatus()
    require(testType in NAT_TEST_TYPES) { "BLOODPLUS_NAT_TEST_TYPE_INVALID" }
    val result = req.result.normalizedStatus()
    require(result in NAT_RESULTS) { "BLOODPLUS_NAT_RESULT_INVALID" }
    val status = (req.status.trimOrNull()?.uppercase()) ?: if (result == "REACTIVE") "REACTIVE" else "PENDING"
    require(status in NAT_STATUSES) { "BLOODPLUS_NAT_STATUS_INVALID" }
    req.componentId?.let { findComponent(hospitalId, it) }
    val saved =
      natTestRepository.save(
        BloodPlusNatTest(
          hospitalId = hospitalId,
          componentId = req.componentId,
          testType = testType,
          result = result,
          status = status,
          testedAt = req.testedAt ?: if (status != "PENDING") Instant.now() else null,
        ),
      )
    if (saved.status == "REACTIVE") applyReactiveNat(saved)
    return BloodPlusNatTestDto.from(saved)
  }

  @Transactional
  fun updateNatTestStatus(
    id: UUID,
    hospitalId: UUID,
    req: BloodPlusNatTestStatusRequest,
  ): BloodPlusNatTestDto {
    val status = req.status.normalizedStatus()
    require(status in NAT_STATUSES) { "BLOODPLUS_NAT_STATUS_INVALID" }
    val nat =
      natTestRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_NAT_NOT_FOUND")
    req.result?.let {
      val result = it.trim().uppercase()
      require(result in NAT_RESULTS) { "BLOODPLUS_NAT_RESULT_INVALID" }
      nat.result = result
    }
    val wasReactive = nat.status == "REACTIVE"
    nat.status = status
    nat.testedAt = req.testedAt ?: if (status != "PENDING") (nat.testedAt ?: Instant.now()) else nat.testedAt
    val saved = natTestRepository.save(nat)
    if (status == "REACTIVE" && !wasReactive) applyReactiveNat(saved)
    return BloodPlusNatTestDto.from(saved)
  }

  private fun applyReactiveNat(nat: BloodPlusNatTest) {
    val componentId = nat.componentId
    if (componentId != null) {
      componentRepository.findByIdAndHospitalId(componentId, nat.hospitalId)?.let {
        it.status = "DISCARDED"
        componentRepository.save(it)
      }
    }
    publish(
      eventType = "bloodplus.nat_reactive",
      entityType = "nat_test",
      entityId = nat.id,
      hospitalId = nat.hospitalId,
      payload =
        mapOf(
          "natTestId" to nat.id,
          "componentId" to componentId,
          "testType" to nat.testType,
          "result" to nat.result,
          "status" to nat.status,
          "location" to "BLOOD_BANK",
        ),
    )
  }

  // --- Crossmatch ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun crossmatches(
    hospitalId: UUID,
    status: String?,
  ): List<BloodPlusCrossmatchDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in CROSSMATCH_STATUSES) { "BLOODPLUS_CROSSMATCH_STATUS_INVALID" }
    return crossmatchRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { BloodPlusCrossmatchDto.from(it) }
  }

  @Transactional
  fun createCrossmatch(
    hospitalId: UUID,
    req: BloodPlusCrossmatchRequest,
    actorId: UUID?,
  ): BloodPlusCrossmatchDto {
    val compatibility = req.compatibility.normalizedStatus()
    require(compatibility in CROSSMATCH_COMPATIBILITY) { "BLOODPLUS_CROSSMATCH_COMPATIBILITY_INVALID" }
    val status = (req.status.trimOrNull()?.uppercase()) ?: "PENDING"
    require(status in CROSSMATCH_STATUSES) { "BLOODPLUS_CROSSMATCH_STATUS_INVALID" }
    req.patientId?.let { findPatient(hospitalId, it) }
    req.componentId?.let { findComponent(hospitalId, it) }
    val saved =
      crossmatchRepository.save(
        BloodPlusCrossmatch(
          hospitalId = hospitalId,
          patientId = req.patientId,
          componentId = req.componentId,
          compatibility = compatibility,
          status = status,
          performedBy = req.performedBy ?: if (status != "PENDING") actorId else null,
          performedAt = req.performedAt ?: if (status != "PENDING") Instant.now() else null,
        ),
      )
    return BloodPlusCrossmatchDto.from(saved)
  }

  @Transactional
  fun updateCrossmatchStatus(
    id: UUID,
    hospitalId: UUID,
    req: BloodPlusCrossmatchStatusRequest,
    actorId: UUID?,
  ): BloodPlusCrossmatchDto {
    val status = req.status.normalizedStatus()
    require(status in CROSSMATCH_STATUSES) { "BLOODPLUS_CROSSMATCH_STATUS_INVALID" }
    val crossmatch =
      crossmatchRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_CROSSMATCH_NOT_FOUND")
    req.compatibility?.let {
      val value = it.trim().uppercase()
      require(value in CROSSMATCH_COMPATIBILITY) { "BLOODPLUS_CROSSMATCH_COMPATIBILITY_INVALID" }
      crossmatch.compatibility = value
    }
    crossmatch.status = status
    if (status != "PENDING") {
      crossmatch.performedBy = req.performedBy ?: crossmatch.performedBy ?: actorId
      crossmatch.performedAt = req.performedAt ?: crossmatch.performedAt ?: Instant.now()
    } else {
      req.performedBy?.let { crossmatch.performedBy = it }
      req.performedAt?.let { crossmatch.performedAt = it }
    }
    return BloodPlusCrossmatchDto.from(crossmatchRepository.save(crossmatch))
  }

  // --- Issues --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun issues(
    hospitalId: UUID,
    status: String?,
  ): List<BloodPlusIssueDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in ISSUE_STATUSES) { "BLOODPLUS_ISSUE_STATUS_INVALID" }
    return issueRepository
      .findByHospitalIdOrderByIssuedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { BloodPlusIssueDto.from(it) }
  }

  @Transactional
  fun createIssue(
    hospitalId: UUID,
    req: BloodPlusIssueRequest,
    actorId: UUID?,
  ): BloodPlusIssueDto {
    val status = (req.status.trimOrNull()?.uppercase()) ?: "ISSUED"
    require(status in ISSUE_STATUSES) { "BLOODPLUS_ISSUE_STATUS_INVALID" }
    req.patientId?.let { findPatient(hospitalId, it) }
    val component = req.componentId?.let { findComponent(hospitalId, it) }
    if (req.crossmatchId != null) {
      val crossmatch =
        crossmatchRepository.findByIdAndHospitalId(req.crossmatchId, hospitalId)
          ?: throw IllegalArgumentException("BLOODPLUS_CROSSMATCH_NOT_FOUND")
      require(crossmatch.status != "INCOMPATIBLE" && crossmatch.compatibility != "INCOMPATIBLE") {
        "BLOODPLUS_CROSSMATCH_INCOMPATIBLE"
      }
    }
    val saved =
      issueRepository.save(
        BloodPlusIssue(
          hospitalId = hospitalId,
          patientId = req.patientId,
          componentId = req.componentId,
          crossmatchId = req.crossmatchId,
          issuedBy = req.issuedBy ?: actorId,
          issuedAt = req.issuedAt ?: Instant.now(),
          status = status,
        ),
      )
    if (component != null) {
      component.status = "ISSUED"
      componentRepository.save(component)
    }
    publish(
      eventType = "bloodplus.component_issued",
      entityType = "blood_issue",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "issueId" to saved.id,
          "componentId" to saved.componentId,
          "componentCode" to component?.componentCode,
          "patientId" to saved.patientId,
          "crossmatchId" to saved.crossmatchId,
          "status" to saved.status,
          "location" to "BLOOD_BANK",
        ),
    )
    return BloodPlusIssueDto.from(saved)
  }

  @Transactional
  fun updateIssueStatus(
    id: UUID,
    hospitalId: UUID,
    req: BloodPlusIssueStatusRequest,
  ): BloodPlusIssueDto {
    val status = req.status.normalizedStatus()
    require(status in ISSUE_STATUSES) { "BLOODPLUS_ISSUE_STATUS_INVALID" }
    val issue =
      issueRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_ISSUE_NOT_FOUND")
    issue.status = status
    return BloodPlusIssueDto.from(issueRepository.save(issue))
  }

  // --- Returns -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun returns(
    hospitalId: UUID,
    status: String?,
  ): List<BloodPlusReturnDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in RETURN_STATUSES) { "BLOODPLUS_RETURN_STATUS_INVALID" }
    return returnRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { BloodPlusReturnDto.from(it) }
  }

  @Transactional
  fun createReturn(
    hospitalId: UUID,
    req: BloodPlusReturnRequest,
  ): BloodPlusReturnDto {
    val reason = req.reason.trimOrNull()
    require(reason == null || reason.length <= 300) { "BLOODPLUS_RETURN_REASON_INVALID" }
    req.issueId?.let {
      issueRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_ISSUE_NOT_FOUND")
    }
    val status = (req.status.trimOrNull()?.uppercase()) ?: "REQUESTED"
    require(status in RETURN_STATUSES) { "BLOODPLUS_RETURN_STATUS_INVALID" }
    val saved =
      returnRepository.save(
        BloodPlusReturn(
          hospitalId = hospitalId,
          issueId = req.issueId,
          reason = reason,
          status = status,
          receivedAt = req.receivedAt ?: if (status == "ACCEPTED") Instant.now() else null,
        ),
      )
    return BloodPlusReturnDto.from(saved)
  }

  @Transactional
  fun updateReturnStatus(
    id: UUID,
    hospitalId: UUID,
    req: BloodPlusReturnStatusRequest,
  ): BloodPlusReturnDto {
    val status = req.status.normalizedStatus()
    require(status in RETURN_STATUSES) { "BLOODPLUS_RETURN_STATUS_INVALID" }
    val ret =
      returnRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_RETURN_NOT_FOUND")
    ret.status = status
    if (status == "ACCEPTED") {
      ret.receivedAt = req.receivedAt ?: ret.receivedAt ?: Instant.now()
    } else {
      req.receivedAt?.let { ret.receivedAt = it }
    }
    return BloodPlusReturnDto.from(returnRepository.save(ret))
  }

  // --- Reactions -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun reactions(
    hospitalId: UUID,
    status: String?,
  ): List<BloodPlusReactionDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in REACTION_STATUSES) { "BLOODPLUS_REACTION_STATUS_INVALID" }
    return reactionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { BloodPlusReactionDto.from(it) }
  }

  @Transactional
  fun createReaction(
    hospitalId: UUID,
    req: BloodPlusReactionRequest,
  ): BloodPlusReactionDto {
    val severity = req.severity.trimOrNull() ?: throw IllegalArgumentException("BLOODPLUS_REACTION_SEVERITY_REQUIRED")
    require(severity.length <= 20) { "BLOODPLUS_REACTION_SEVERITY_INVALID" }
    val reactionType = req.reactionType.trimOrNull()
    require(reactionType == null || reactionType.length <= 120) { "BLOODPLUS_REACTION_TYPE_INVALID" }
    req.patientId?.let { findPatient(hospitalId, it) }
    req.issueId?.let {
      issueRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_ISSUE_NOT_FOUND")
    }
    val status = (req.status.trimOrNull()?.uppercase()) ?: "REPORTED"
    require(status in REACTION_STATUSES) { "BLOODPLUS_REACTION_STATUS_INVALID" }
    val saved =
      reactionRepository.save(
        BloodPlusReactionReport(
          hospitalId = hospitalId,
          patientId = req.patientId,
          issueId = req.issueId,
          reactionType = reactionType,
          severity = severity,
          description = req.description.trimOrNull(),
          status = status,
        ),
      )
    publish(
      eventType = "bloodplus.reaction_reported",
      entityType = "transfusion_reaction_report",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "reactionId" to saved.id,
          "patientId" to saved.patientId,
          "issueId" to saved.issueId,
          "reactionType" to saved.reactionType,
          "severity" to saved.severity,
          "status" to saved.status,
          "location" to "BLOOD_BANK",
        ),
    )
    return BloodPlusReactionDto.from(saved)
  }

  @Transactional
  fun updateReactionStatus(
    id: UUID,
    hospitalId: UUID,
    req: BloodPlusReactionStatusRequest,
    actorId: UUID?,
  ): BloodPlusReactionDto {
    val status = req.status.normalizedStatus()
    require(status in REACTION_STATUSES) { "BLOODPLUS_REACTION_STATUS_INVALID" }
    val reaction =
      reactionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_REACTION_NOT_FOUND")
    req.description?.let { reaction.description = it.trimOrNull() }
    reaction.status = status
    if (status != "REPORTED") {
      reaction.reviewedBy = req.reviewedBy ?: reaction.reviewedBy ?: actorId
      reaction.reviewedAt = reaction.reviewedAt ?: Instant.now()
    } else {
      req.reviewedBy?.let { reaction.reviewedBy = it }
    }
    return BloodPlusReactionDto.from(reactionRepository.save(reaction))
  }

  // --- Hemovigilance -------------------------------------------------------
  @Transactional(readOnly = true)
  fun hemovigilance(
    hospitalId: UUID,
    status: String?,
  ): List<BloodPlusHemovigilanceDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in HEMOVIGILANCE_STATUSES) { "BLOODPLUS_HEMOVIGILANCE_STATUS_INVALID" }
    return hemovigilanceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { BloodPlusHemovigilanceDto.from(it) }
  }

  @Transactional
  fun createHemovigilance(
    hospitalId: UUID,
    req: BloodPlusHemovigilanceRequest,
  ): BloodPlusHemovigilanceDto {
    val authorityRef = req.authorityRef.trimOrNull()
    require(authorityRef == null || authorityRef.length <= 120) { "BLOODPLUS_AUTHORITY_REF_INVALID" }
    req.reactionId?.let {
      reactionRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_REACTION_NOT_FOUND")
    }
    val status = (req.status.trimOrNull()?.uppercase()) ?: "DRAFT"
    require(status in HEMOVIGILANCE_STATUSES) { "BLOODPLUS_HEMOVIGILANCE_STATUS_INVALID" }
    val saved =
      hemovigilanceRepository.save(
        BloodPlusHemovigilanceReport(
          hospitalId = hospitalId,
          reactionId = req.reactionId,
          authorityRef = authorityRef,
          status = status,
          submittedAt = if (status == "SUBMITTED" || status == "ACCEPTED") Instant.now() else null,
        ),
      )
    if (status == "SUBMITTED") publishHemovigilanceSubmitted(saved)
    return BloodPlusHemovigilanceDto.from(saved)
  }

  @Transactional
  fun updateHemovigilanceStatus(
    id: UUID,
    hospitalId: UUID,
    req: BloodPlusHemovigilanceStatusRequest,
  ): BloodPlusHemovigilanceDto {
    val status = req.status.normalizedStatus()
    require(status in HEMOVIGILANCE_STATUSES) { "BLOODPLUS_HEMOVIGILANCE_STATUS_INVALID" }
    val report =
      hemovigilanceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_HEMOVIGILANCE_NOT_FOUND")
    req.authorityRef?.let {
      val value = it.trimOrNull()
      require(value == null || value.length <= 120) { "BLOODPLUS_AUTHORITY_REF_INVALID" }
      report.authorityRef = value
    }
    val wasSubmitted = report.status == "SUBMITTED" || report.status == "ACCEPTED"
    report.status = status
    if (status == "SUBMITTED" || status == "ACCEPTED") {
      report.submittedAt = req.submittedAt ?: report.submittedAt ?: Instant.now()
    } else {
      req.submittedAt?.let { report.submittedAt = it }
    }
    val saved = hemovigilanceRepository.save(report)
    if (status == "SUBMITTED" && !wasSubmitted) publishHemovigilanceSubmitted(saved)
    return BloodPlusHemovigilanceDto.from(saved)
  }

  private fun publishHemovigilanceSubmitted(report: BloodPlusHemovigilanceReport) {
    publish(
      eventType = "bloodplus.hemovigilance_submitted",
      entityType = "hemovigilance_report",
      entityId = report.id,
      hospitalId = report.hospitalId,
      payload =
        mapOf(
          "hemovigilanceReportId" to report.id,
          "reactionId" to report.reactionId,
          "authorityRef" to report.authorityRef,
          "status" to report.status,
          "location" to "BLOOD_BANK",
        ),
    )
  }

  // --- e-RaktKosh ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun eraktkosh(
    hospitalId: UUID,
    status: String?,
  ): List<BloodPlusEraktkoshDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in ERAKTKOSH_STATUSES) { "BLOODPLUS_ERAKTKOSH_STATUS_INVALID" }
    return eraktkoshRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { BloodPlusEraktkoshDto.from(it) }
  }

  @Transactional
  fun createEraktkosh(
    hospitalId: UUID,
    req: BloodPlusEraktkoshRequest,
  ): BloodPlusEraktkoshDto {
    val type = req.submissionType.trimOrNull() ?: throw IllegalArgumentException("BLOODPLUS_ERAKTKOSH_TYPE_REQUIRED")
    require(type.length <= 80) { "BLOODPLUS_ERAKTKOSH_TYPE_INVALID" }
    val period = req.period.trimOrNull() ?: throw IllegalArgumentException("BLOODPLUS_ERAKTKOSH_PERIOD_REQUIRED")
    require(period.length <= 40) { "BLOODPLUS_ERAKTKOSH_PERIOD_INVALID" }
    val units = req.unitsCount ?: 0
    require(units >= 0) { "BLOODPLUS_ERAKTKOSH_UNITS_INVALID" }
    val status = (req.status.trimOrNull()?.uppercase()) ?: "PENDING"
    require(status in ERAKTKOSH_STATUSES) { "BLOODPLUS_ERAKTKOSH_STATUS_INVALID" }
    val saved =
      eraktkoshRepository.save(
        BloodPlusEraktkoshSubmission(
          hospitalId = hospitalId,
          submissionType = type,
          period = period,
          unitsCount = units,
          status = status,
          submittedAt = if (status != "PENDING") Instant.now() else null,
        ),
      )
    return BloodPlusEraktkoshDto.from(saved)
  }

  @Transactional
  fun updateEraktkoshStatus(
    id: UUID,
    hospitalId: UUID,
    req: BloodPlusEraktkoshStatusRequest,
  ): BloodPlusEraktkoshDto {
    val status = req.status.normalizedStatus()
    require(status in ERAKTKOSH_STATUSES) { "BLOODPLUS_ERAKTKOSH_STATUS_INVALID" }
    val submission =
      eraktkoshRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_ERAKTKOSH_NOT_FOUND")
    submission.status = status
    if (status != "PENDING") {
      submission.submittedAt = req.submittedAt ?: submission.submittedAt ?: Instant.now()
    } else {
      req.submittedAt?.let { submission.submittedAt = it }
    }
    return BloodPlusEraktkoshDto.from(eraktkoshRepository.save(submission))
  }

  // --- Licence register ----------------------------------------------------
  @Transactional(readOnly = true)
  fun licences(
    hospitalId: UUID,
    status: String?,
  ): List<BloodPlusLicenceDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in LICENCE_STATUSES) { "BLOODPLUS_LICENCE_STATUS_INVALID" }
    return licenceRepository
      .findByHospitalIdOrderByValidUntilAsc(hospitalId)
      .filter { st == null || it.status == st }
      .map { BloodPlusLicenceDto.from(it) }
  }

  @Transactional
  fun createLicence(
    hospitalId: UUID,
    req: BloodPlusLicenceRequest,
  ): BloodPlusLicenceDto {
    val licenceNo = req.licenceNo.trimOrNull() ?: throw IllegalArgumentException("BLOODPLUS_LICENCE_NO_REQUIRED")
    require(licenceNo.length <= 120) { "BLOODPLUS_LICENCE_NO_INVALID" }
    val validUntil = req.validUntil ?: throw IllegalArgumentException("BLOODPLUS_LICENCE_VALID_UNTIL_REQUIRED")
    val status = (req.status.trimOrNull()?.uppercase()) ?: "VALID"
    require(status in LICENCE_STATUSES) { "BLOODPLUS_LICENCE_STATUS_INVALID" }
    val saved =
      licenceRepository.save(
        BloodPlusLicenceRegister(
          hospitalId = hospitalId,
          licenceNo = licenceNo,
          validUntil = validUntil,
          status = status,
        ),
      )
    return BloodPlusLicenceDto.from(saved)
  }

  @Transactional
  fun updateLicenceStatus(
    id: UUID,
    hospitalId: UUID,
    req: BloodPlusLicenceStatusRequest,
  ): BloodPlusLicenceDto {
    val status = req.status.normalizedStatus()
    require(status in LICENCE_STATUSES) { "BLOODPLUS_LICENCE_STATUS_INVALID" }
    val licence =
      licenceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("BLOODPLUS_LICENCE_NOT_FOUND")
    req.validUntil?.let { licence.validUntil = it }
    licence.status = status
    return BloodPlusLicenceDto.from(licenceRepository.save(licence))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val camps = campRepository.findByHospitalIdOrderByCampDateDesc(hospitalId)
    val appointments = appointmentRepository.findByHospitalIdOrderByAppointmentAtDesc(hospitalId)
    val components = componentRepository.findByHospitalIdOrderByExpiryDateAsc(hospitalId)
    val natTests = natTestRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val crossmatches = crossmatchRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val issues = issueRepository.findByHospitalIdOrderByIssuedAtDesc(hospitalId)
    val returns = returnRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val reactions = reactionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val hemovigilanceReports = hemovigilanceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val eraktkoshSubmissions = eraktkoshRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val licences = licenceRepository.findByHospitalIdOrderByValidUntilAsc(hospitalId)
    return mapOf(
      "activeCamps" to camps.count { it.status == "ACTIVE" || it.status == "PLANNED" },
      "bookedAppointments" to appointments.count { it.status == "BOOKED" },
      "availableComponents" to components.count { it.status == "AVAILABLE" },
      "pendingNatTests" to natTests.count { it.status == "PENDING" },
      "pendingCrossmatches" to crossmatches.count { it.status == "PENDING" },
      "openIssues" to issues.count { it.status == "ISSUED" },
      "pendingReturns" to returns.count { it.status == "REQUESTED" },
      "openReactions" to reactions.count { it.status == "REPORTED" || it.status == "UNDER_REVIEW" },
      "pendingHemovigilance" to hemovigilanceReports.count { it.status == "DRAFT" },
      "pendingEraktkosh" to eraktkoshSubmissions.count { it.status == "PENDING" },
      "validLicences" to licences.count { it.status == "VALID" || it.status == "EXPIRING" },
    )
  }
}
