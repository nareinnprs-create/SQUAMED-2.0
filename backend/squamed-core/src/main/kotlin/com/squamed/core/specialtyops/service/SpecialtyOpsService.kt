package com.squamed.core.specialtyops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.specialtyops.api.SpecialtyCarePlanDto
import com.squamed.core.specialtyops.api.SpecialtyCarePlanRequest
import com.squamed.core.specialtyops.api.SpecialtyCarePlanStatusRequest
import com.squamed.core.specialtyops.api.SpecialtyClinicDto
import com.squamed.core.specialtyops.api.SpecialtyClinicRequest
import com.squamed.core.specialtyops.api.SpecialtyClinicStatusRequest
import com.squamed.core.specialtyops.api.SpecialtyOpsSummaryDto
import com.squamed.core.specialtyops.api.SpecialtyProtocolDto
import com.squamed.core.specialtyops.api.SpecialtyProtocolRequest
import com.squamed.core.specialtyops.api.SpecialtyProtocolStatusRequest
import com.squamed.core.specialtyops.api.SpecialtyReferralDto
import com.squamed.core.specialtyops.api.SpecialtyReferralRequest
import com.squamed.core.specialtyops.api.SpecialtyReferralStatusRequest
import com.squamed.core.specialtyops.api.SpecialtyRegistryEntryDto
import com.squamed.core.specialtyops.api.SpecialtyRegistryEntryRequest
import com.squamed.core.specialtyops.api.SpecialtyRegistryStatusRequest
import com.squamed.core.specialtyops.api.SpecialtyVisitDto
import com.squamed.core.specialtyops.api.SpecialtyVisitRequest
import com.squamed.core.specialtyops.domain.SpecialtyChronicCarePlan
import com.squamed.core.specialtyops.domain.SpecialtyClinic
import com.squamed.core.specialtyops.domain.SpecialtyProtocol
import com.squamed.core.specialtyops.domain.SpecialtyReferral
import com.squamed.core.specialtyops.domain.SpecialtyRegistryEntry
import com.squamed.core.specialtyops.domain.SpecialtyVisit
import com.squamed.core.specialtyops.repository.SpecialtyChronicCarePlanRepository
import com.squamed.core.specialtyops.repository.SpecialtyClinicRepository
import com.squamed.core.specialtyops.repository.SpecialtyProtocolRepository
import com.squamed.core.specialtyops.repository.SpecialtyReferralRepository
import com.squamed.core.specialtyops.repository.SpecialtyRegistryEntryRepository
import com.squamed.core.specialtyops.repository.SpecialtyVisitRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class SpecialtyOpsService(
  private val clinicRepository: SpecialtyClinicRepository,
  private val referralRepository: SpecialtyReferralRepository,
  private val protocolRepository: SpecialtyProtocolRepository,
  private val visitRepository: SpecialtyVisitRepository,
  private val carePlanRepository: SpecialtyChronicCarePlanRepository,
  private val registryRepository: SpecialtyRegistryEntryRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val REFERRAL_PRIORITIES = setOf("ROUTINE", "URGENT", "STAT")
    val REFERRAL_STATUSES = setOf("REFERRED", "ACCEPTED", "SCHEDULED", "COMPLETED", "CANCELLED")
    val PROTOCOL_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val VISIT_STATUSES = setOf("COMPLETED", "FOLLOW_UP", "REFERRED")
    val CARE_PLAN_STATUSES = setOf("ACTIVE", "ON_HOLD", "CLOSED")
    val REGISTRY_STATUSES = setOf("ENROLLED", "FOLLOW_UP", "CLOSED")

    private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

    private fun clean(
      value: String?,
      max: Int,
    ): String? = value?.trim()?.take(max)?.ifEmpty { null }
  }

  // --- Clinics -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun clinics(
    hospitalId: UUID,
    active: Boolean?,
  ): List<SpecialtyClinicDto> =
    clinicRepository
      .findByHospitalIdOrderByCodeAsc(hospitalId)
      .filter { active == null || it.active == active }
      .map { SpecialtyClinicDto.from(it) }

  @Transactional
  fun createClinic(
    hospitalId: UUID,
    req: SpecialtyClinicRequest,
  ): SpecialtyClinicDto {
    val code = normalize(req.code) ?: throw IllegalArgumentException("SPECIALTYOPS_CLINIC_CODE_REQUIRED")
    require(code.length <= 60) { "SPECIALTYOPS_CLINIC_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "SPECIALTYOPS_CLINIC_NAME_INVALID" }
    val department = req.department?.trim().orEmpty()
    require(department.isNotEmpty() && department.length <= 120) { "SPECIALTYOPS_CLINIC_DEPARTMENT_INVALID" }
    require(clinicRepository.findByHospitalIdAndCode(hospitalId, code) == null) { "SPECIALTYOPS_CLINIC_CODE_DUPLICATE" }
    val saved =
      clinicRepository.save(
        SpecialtyClinic(
          hospitalId = hospitalId,
          code = code,
          name = name,
          department = department,
          headDoctor = clean(req.headDoctor, 160),
          room = clean(req.room, 80),
          scheduleSummary = clean(req.scheduleSummary, 200),
          active = req.active ?: true,
        ),
      )
    return SpecialtyClinicDto.from(saved)
  }

  @Transactional
  fun updateClinicStatus(
    id: UUID,
    hospitalId: UUID,
    req: SpecialtyClinicStatusRequest,
  ): SpecialtyClinicDto {
    val active = req.active ?: throw IllegalArgumentException("SPECIALTYOPS_CLINIC_STATUS_REQUIRED")
    val clinic =
      clinicRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SPECIALTYOPS_CLINIC_NOT_FOUND")
    clinic.active = active
    return SpecialtyClinicDto.from(clinicRepository.save(clinic))
  }

  // --- Referrals -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun referrals(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    toSpecialty: String?,
  ): List<SpecialtyReferralDto> {
    val st = normalize(status)
    if (st != null) require(st in REFERRAL_STATUSES) { "SPECIALTYOPS_REFERRAL_STATUS_INVALID" }
    val spec = normalize(toSpecialty)
    return referralRepository
      .findByHospitalIdOrderByReferredAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { spec == null || it.toSpecialty == spec }
      .map { SpecialtyReferralDto.from(it) }
  }

  @Transactional
  fun createReferral(
    hospitalId: UUID,
    req: SpecialtyReferralRequest,
    actorId: UUID?,
  ): SpecialtyReferralDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("SPECIALTYOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val toSpecialty = normalize(req.toSpecialty) ?: throw IllegalArgumentException("SPECIALTYOPS_REFERRAL_SPECIALTY_REQUIRED")
    require(toSpecialty.length <= 120) { "SPECIALTYOPS_REFERRAL_SPECIALTY_INVALID" }
    val priority = normalize(req.priority) ?: "ROUTINE"
    require(priority in REFERRAL_PRIORITIES) { "SPECIALTYOPS_REFERRAL_PRIORITY_INVALID" }
    val saved =
      referralRepository.save(
        SpecialtyReferral(
          hospitalId = hospitalId,
          patientId = patientId,
          fromDepartment = clean(req.fromDepartment, 120),
          toSpecialty = toSpecialty,
          reason = req.reason?.trim()?.ifEmpty { null },
          priority = priority,
          status = "REFERRED",
          referredBy = actorId,
          referredAt = Instant.now(),
        ),
      )
    return SpecialtyReferralDto.from(saved)
  }

  @Transactional
  fun updateReferralStatus(
    id: UUID,
    hospitalId: UUID,
    req: SpecialtyReferralStatusRequest,
    actorId: UUID?,
  ): SpecialtyReferralDto {
    val status = normalize(req.status).orEmpty()
    require(status in REFERRAL_STATUSES) { "SPECIALTYOPS_REFERRAL_STATUS_INVALID" }
    val referral =
      referralRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SPECIALTYOPS_REFERRAL_NOT_FOUND")
    val wasAccepted = referral.status == "ACCEPTED"
    referral.status = status
    if (status == "ACCEPTED") {
      if (referral.acceptedAt == null) referral.acceptedAt = Instant.now()
      if (referral.acceptedBy == null) referral.acceptedBy = actorId
    }
    val saved = referralRepository.save(referral)
    if (status == "ACCEPTED" && !wasAccepted) {
      publish(
        eventType = "specialtyops.referral_accepted",
        entityType = "specialty_referral",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "referralId" to saved.id,
            "patientId" to saved.patientId,
            "toSpecialty" to saved.toSpecialty,
            "priority" to saved.priority,
            "status" to saved.status,
          ),
      )
    }
    return SpecialtyReferralDto.from(saved)
  }

  // --- Protocols -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun protocols(
    hospitalId: UUID,
    specialtyCode: String?,
    status: String?,
  ): List<SpecialtyProtocolDto> {
    val st = normalize(status)
    if (st != null) require(st in PROTOCOL_STATUSES) { "SPECIALTYOPS_PROTOCOL_STATUS_INVALID" }
    val spec = normalize(specialtyCode)
    return protocolRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { spec == null || it.specialtyCode == spec }
      .filter { st == null || it.status == st }
      .map { SpecialtyProtocolDto.from(it) }
  }

  @Transactional
  fun createProtocol(
    hospitalId: UUID,
    req: SpecialtyProtocolRequest,
  ): SpecialtyProtocolDto {
    val specialtyCode = normalize(req.specialtyCode) ?: throw IllegalArgumentException("SPECIALTYOPS_PROTOCOL_SPECIALTY_REQUIRED")
    require(specialtyCode.length <= 60) { "SPECIALTYOPS_PROTOCOL_SPECIALTY_INVALID" }
    val protocolCode = normalize(req.protocolCode) ?: throw IllegalArgumentException("SPECIALTYOPS_PROTOCOL_CODE_REQUIRED")
    require(protocolCode.length <= 80) { "SPECIALTYOPS_PROTOCOL_CODE_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "SPECIALTYOPS_PROTOCOL_TITLE_INVALID" }
    val version = req.version?.trim().orEmpty()
    require(version.isNotEmpty() && version.length <= 40) { "SPECIALTYOPS_PROTOCOL_VERSION_INVALID" }
    val saved =
      protocolRepository.save(
        SpecialtyProtocol(
          hospitalId = hospitalId,
          specialtyCode = specialtyCode,
          protocolCode = protocolCode,
          title = title,
          protocolVersion = version,
          summary = req.summary?.trim()?.ifEmpty { null },
          status = "DRAFT",
        ),
      )
    return SpecialtyProtocolDto.from(saved)
  }

  @Transactional
  fun updateProtocolStatus(
    id: UUID,
    hospitalId: UUID,
    req: SpecialtyProtocolStatusRequest,
    actorId: UUID?,
  ): SpecialtyProtocolDto {
    val status = normalize(req.status).orEmpty()
    require(status in PROTOCOL_STATUSES) { "SPECIALTYOPS_PROTOCOL_STATUS_INVALID" }
    val protocol =
      protocolRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SPECIALTYOPS_PROTOCOL_NOT_FOUND")
    val wasActive = protocol.status == "ACTIVE"
    protocol.status = status
    if (status == "ACTIVE") {
      if (protocol.approvedAt == null) protocol.approvedAt = Instant.now()
      if (protocol.approvedBy == null) protocol.approvedBy = actorId
    }
    val saved = protocolRepository.save(protocol)
    if (status == "ACTIVE" && !wasActive) {
      publish(
        eventType = "specialtyops.protocol_activated",
        entityType = "specialty_protocol",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "protocolId" to saved.id,
            "specialtyCode" to saved.specialtyCode,
            "protocolCode" to saved.protocolCode,
            "version" to saved.protocolVersion,
            "status" to saved.status,
          ),
      )
    }
    return SpecialtyProtocolDto.from(saved)
  }

  // --- Visits --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun visits(
    hospitalId: UUID,
    patientId: UUID?,
    specialtyCode: String?,
    status: String?,
    from: LocalDate?,
    to: LocalDate?,
  ): List<SpecialtyVisitDto> {
    val st = normalize(status)
    if (st != null) require(st in VISIT_STATUSES) { "SPECIALTYOPS_VISIT_STATUS_INVALID" }
    val spec = normalize(specialtyCode)
    return visitRepository
      .findByHospitalIdOrderByVisitDateDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { spec == null || it.specialtyCode == spec }
      .filter { st == null || it.status == st }
      .filter { from == null || !it.visitDate.isBefore(from) }
      .filter { to == null || !it.visitDate.isAfter(to) }
      .map { SpecialtyVisitDto.from(it) }
  }

  @Transactional
  fun createVisit(
    hospitalId: UUID,
    req: SpecialtyVisitRequest,
    actorId: UUID?,
  ): SpecialtyVisitDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("SPECIALTYOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val specialtyCode = normalize(req.specialtyCode) ?: throw IllegalArgumentException("SPECIALTYOPS_VISIT_SPECIALTY_REQUIRED")
    require(specialtyCode.length <= 60) { "SPECIALTYOPS_VISIT_SPECIALTY_INVALID" }
    val visitDate = req.visitDate ?: throw IllegalArgumentException("SPECIALTYOPS_VISIT_DATE_REQUIRED")
    val status = normalize(req.status) ?: "COMPLETED"
    require(status in VISIT_STATUSES) { "SPECIALTYOPS_VISIT_STATUS_INVALID" }
    req.clinicId?.let {
      require(clinicRepository.findByIdAndHospitalId(it, hospitalId) != null) { "SPECIALTYOPS_CLINIC_NOT_FOUND" }
    }
    val saved =
      visitRepository.save(
        SpecialtyVisit(
          hospitalId = hospitalId,
          patientId = patientId,
          clinicId = req.clinicId,
          specialtyCode = specialtyCode,
          visitDate = visitDate,
          chiefComplaint = req.chiefComplaint?.trim()?.ifEmpty { null },
          assessment = req.assessment?.trim()?.ifEmpty { null },
          plan = req.plan?.trim()?.ifEmpty { null },
          followUpDate = req.followUpDate,
          status = status,
          doctorId = req.doctorId ?: actorId,
        ),
      )
    return SpecialtyVisitDto.from(saved)
  }

  // --- Care plans ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun carePlans(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<SpecialtyCarePlanDto> {
    val st = normalize(status)
    if (st != null) require(st in CARE_PLAN_STATUSES) { "SPECIALTYOPS_CARE_PLAN_STATUS_INVALID" }
    return carePlanRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { SpecialtyCarePlanDto.from(it) }
  }

  @Transactional
  fun createCarePlan(
    hospitalId: UUID,
    req: SpecialtyCarePlanRequest,
  ): SpecialtyCarePlanDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("SPECIALTYOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val conditionName = req.conditionName?.trim().orEmpty()
    require(conditionName.isNotEmpty() && conditionName.length <= 160) { "SPECIALTYOPS_CARE_PLAN_CONDITION_INVALID" }
    val saved =
      carePlanRepository.save(
        SpecialtyChronicCarePlan(
          hospitalId = hospitalId,
          patientId = patientId,
          conditionName = conditionName,
          goals = req.goals?.trim()?.ifEmpty { null },
          medications = req.medications?.trim()?.ifEmpty { null },
          monitoringPlan = req.monitoringPlan?.trim()?.ifEmpty { null },
          nextReviewDate = req.nextReviewDate,
          status = "ACTIVE",
        ),
      )
    publish(
      eventType = "specialtyops.care_plan_created",
      entityType = "chronic_care_plan",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "carePlanId" to saved.id,
          "patientId" to saved.patientId,
          "conditionName" to saved.conditionName,
          "status" to saved.status,
        ),
    )
    return SpecialtyCarePlanDto.from(saved)
  }

  @Transactional
  fun updateCarePlanStatus(
    id: UUID,
    hospitalId: UUID,
    req: SpecialtyCarePlanStatusRequest,
  ): SpecialtyCarePlanDto {
    val status = normalize(req.status).orEmpty()
    require(status in CARE_PLAN_STATUSES) { "SPECIALTYOPS_CARE_PLAN_STATUS_INVALID" }
    val plan =
      carePlanRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SPECIALTYOPS_CARE_PLAN_NOT_FOUND")
    plan.status = status
    return SpecialtyCarePlanDto.from(carePlanRepository.save(plan))
  }

  // --- Registry ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun registry(
    hospitalId: UUID,
    patientId: UUID?,
    registryCode: String?,
    status: String?,
  ): List<SpecialtyRegistryEntryDto> {
    val st = normalize(status)
    if (st != null) require(st in REGISTRY_STATUSES) { "SPECIALTYOPS_REGISTRY_STATUS_INVALID" }
    val code = normalize(registryCode)
    return registryRepository
      .findByHospitalIdOrderByEnrollmentDateDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { code == null || it.registryCode == code }
      .filter { st == null || it.status == st }
      .map { SpecialtyRegistryEntryDto.from(it) }
  }

  @Transactional
  fun createRegistryEntry(
    hospitalId: UUID,
    req: SpecialtyRegistryEntryRequest,
  ): SpecialtyRegistryEntryDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("SPECIALTYOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val registryCode = normalize(req.registryCode) ?: throw IllegalArgumentException("SPECIALTYOPS_REGISTRY_CODE_REQUIRED")
    require(registryCode.length <= 80) { "SPECIALTYOPS_REGISTRY_CODE_INVALID" }
    val enrollmentDate = req.enrollmentDate ?: LocalDate.now()
    val saved =
      registryRepository.save(
        SpecialtyRegistryEntry(
          hospitalId = hospitalId,
          patientId = patientId,
          registryCode = registryCode,
          specialtyCode = clean(normalize(req.specialtyCode), 60),
          enrollmentDate = enrollmentDate,
          dataSummary = req.dataSummary?.trim()?.ifEmpty { null },
          status = "ENROLLED",
        ),
      )
    return SpecialtyRegistryEntryDto.from(saved)
  }

  @Transactional
  fun updateRegistryStatus(
    id: UUID,
    hospitalId: UUID,
    req: SpecialtyRegistryStatusRequest,
  ): SpecialtyRegistryEntryDto {
    val status = normalize(req.status).orEmpty()
    require(status in REGISTRY_STATUSES) { "SPECIALTYOPS_REGISTRY_STATUS_INVALID" }
    val entry =
      registryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SPECIALTYOPS_REGISTRY_NOT_FOUND")
    entry.status = status
    return SpecialtyRegistryEntryDto.from(registryRepository.save(entry))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): SpecialtyOpsSummaryDto {
    val clinics = clinicRepository.findByHospitalIdOrderByCodeAsc(hospitalId)
    val referrals = referralRepository.findByHospitalIdOrderByReferredAtDesc(hospitalId)
    val protocols = protocolRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val visits = visitRepository.findByHospitalIdOrderByVisitDateDesc(hospitalId)
    val carePlans = carePlanRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val registry = registryRepository.findByHospitalIdOrderByEnrollmentDateDesc(hospitalId)
    return SpecialtyOpsSummaryDto(
      activeClinics = clinics.count { it.active },
      pendingReferrals = referrals.count { it.status == "REFERRED" || it.status == "ACCEPTED" || it.status == "SCHEDULED" },
      activeProtocols = protocols.count { it.status == "ACTIVE" },
      completedVisits = visits.count { it.status == "COMPLETED" },
      activeCarePlans = carePlans.count { it.status == "ACTIVE" },
      enrolledRegistries = registry.count { it.status == "ENROLLED" || it.status == "FOLLOW_UP" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("SPECIALTYOPS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "SPECIALTYOPS_PATIENT_NOT_FOUND" }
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
        source = "specialtyops",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "SPECIALTY_OPS"),
      ),
    )
  }
}
