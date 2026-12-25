package com.squamed.core.communityops.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.communityops.api.CampCreateDto
import com.squamed.core.communityops.api.CampStatusDto
import com.squamed.core.communityops.api.CampView
import com.squamed.core.communityops.api.CommunityOpsSummaryView
import com.squamed.core.communityops.api.HomeVisitCreateDto
import com.squamed.core.communityops.api.HomeVisitStatusDto
import com.squamed.core.communityops.api.HomeVisitView
import com.squamed.core.communityops.api.PartnerCreateDto
import com.squamed.core.communityops.api.PartnerStatusDto
import com.squamed.core.communityops.api.PartnerView
import com.squamed.core.communityops.api.ReferralCreateDto
import com.squamed.core.communityops.api.ReferralStatusDto
import com.squamed.core.communityops.api.ReferralView
import com.squamed.core.communityops.api.ScreeningCreateDto
import com.squamed.core.communityops.api.ScreeningView
import com.squamed.core.communityops.domain.HomeCareVisit
import com.squamed.core.communityops.domain.OutreachCamp
import com.squamed.core.communityops.domain.ReferralPartner
import com.squamed.core.communityops.domain.ReferralTracking
import com.squamed.core.communityops.domain.ScreeningRecord
import com.squamed.core.communityops.repository.HomeCareVisitRepository
import com.squamed.core.communityops.repository.OutreachCampRepository
import com.squamed.core.communityops.repository.ReferralPartnerRepository
import com.squamed.core.communityops.repository.ReferralTrackingRepository
import com.squamed.core.communityops.repository.ScreeningRecordRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

@Service
class CommunityOpsService(
  private val campRepository: OutreachCampRepository,
  private val screeningRepository: ScreeningRecordRepository,
  private val homeVisitRepository: HomeCareVisitRepository,
  private val partnerRepository: ReferralPartnerRepository,
  private val referralRepository: ReferralTrackingRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  @Transactional(readOnly = true)
  fun listCamps(
    status: String?,
    campType: String?,
    hospitalId: UUID?,
  ): List<CampView> {
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in CAMP_STATUSES) throw IllegalArgumentException("COMMUNITYOPS_CAMP_STATUS_INVALID")
    val normalizedType = campType?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedType != null && normalizedType !in CAMP_TYPES) throw IllegalArgumentException("COMMUNITYOPS_CAMP_TYPE_INVALID")
    return campRepository.search(hospitalId, normalizedStatus, normalizedType).map { CampView.from(it) }
  }

  @Transactional
  fun createCamp(
    dto: CampCreateDto,
    actorId: UUID?,
  ): CampView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("COMMUNITYOPS_HOSPITAL_REQUIRED")
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("COMMUNITYOPS_CAMP_TITLE_REQUIRED")
    val campType =
      dto.campType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("COMMUNITYOPS_CAMP_TYPE_REQUIRED")
    if (campType !in CAMP_TYPES) throw IllegalArgumentException("COMMUNITYOPS_CAMP_TYPE_INVALID")
    dto.expectedBeneficiaries?.let { if (it < 0) throw IllegalArgumentException("COMMUNITYOPS_BENEFICIARIES_INVALID") }
    val campCode =
      dto.campCode
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: generateCampCode(hospitalId, dto.plannedDate)
    if (campRepository.existsByHospitalIdAndCampCode(hospitalId, campCode)) {
      throw IllegalArgumentException("COMMUNITYOPS_CAMP_CODE_DUPLICATE")
    }
    val row =
      campRepository.save(
        OutreachCamp(
          hospitalId = hospitalId,
          campCode = campCode,
          title = title,
          campType = campType,
          location = dto.location?.trim()?.ifEmpty { null },
          villageOrWard = dto.villageOrWard?.trim()?.ifEmpty { null },
          plannedDate = dto.plannedDate,
          status = "PLANNED",
          expectedBeneficiaries = dto.expectedBeneficiaries,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return CampView.from(row)
  }

  @Transactional
  fun updateCampStatus(
    id: UUID,
    dto: CampStatusDto,
    actorId: UUID?,
    hospitalId: UUID?,
  ): CampView {
    val row = campRepository.findById(id).orElseThrow { IllegalArgumentException("COMMUNITYOPS_CAMP_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("COMMUNITYOPS_CAMP_STATUS_REQUIRED")
    if (status !in CAMP_STATUSES) throw IllegalArgumentException("COMMUNITYOPS_CAMP_STATUS_INVALID")
    dto.actualBeneficiaries?.let {
      if (it < 0) throw IllegalArgumentException("COMMUNITYOPS_BENEFICIARIES_INVALID")
      row.actualBeneficiaries = it
    }
    val wasCompleted = row.status == "COMPLETED"
    row.status = status
    row.updatedBy = actorId
    campRepository.save(row)
    if (status == "COMPLETED" && !wasCompleted) {
      publish(
        hospitalId = row.hospitalId,
        eventType = "communityops.camp_completed",
        entityType = "outreach_camp",
        entityId = row.id,
        actorId = actorId,
        payload =
          mapOf(
            "campCode" to row.campCode,
            "title" to row.title,
            "campType" to row.campType,
            "actualBeneficiaries" to row.actualBeneficiaries,
            "location" to "COMMUNITY",
          ),
      )
    }
    return CampView.from(row)
  }

  @Transactional(readOnly = true)
  fun listScreenings(
    campId: UUID?,
    riskLevel: String?,
    referred: Boolean?,
    hospitalId: UUID?,
  ): List<ScreeningView> {
    val normalizedRisk = riskLevel?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedRisk != null && normalizedRisk !in RISK_LEVELS) throw IllegalArgumentException("COMMUNITYOPS_RISK_LEVEL_INVALID")
    return screeningRepository.search(hospitalId, campId, normalizedRisk, referred).map { ScreeningView.from(it) }
  }

  @Transactional
  fun createScreening(
    dto: ScreeningCreateDto,
    actorId: UUID?,
  ): ScreeningView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("COMMUNITYOPS_HOSPITAL_REQUIRED")
    val name = dto.name?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("COMMUNITYOPS_SCREENING_NAME_REQUIRED")
    val screeningType =
      dto.screeningType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("COMMUNITYOPS_SCREENING_TYPE_REQUIRED")
    if (screeningType !in SCREENING_TYPES) throw IllegalArgumentException("COMMUNITYOPS_SCREENING_TYPE_INVALID")
    val riskLevel =
      (
        dto.riskLevel
          ?.trim()
          ?.uppercase()
          ?.ifEmpty { null }
      ) ?: "LOW"
    if (riskLevel !in RISK_LEVELS) throw IllegalArgumentException("COMMUNITYOPS_RISK_LEVEL_INVALID")
    dto.age?.let { if (it !in 0..130) throw IllegalArgumentException("COMMUNITYOPS_AGE_INVALID") }
    dto.campId?.let { campId ->
      val camp = campRepository.findById(campId).orElseThrow { IllegalArgumentException("COMMUNITYOPS_CAMP_NOT_FOUND") }
      requireSameHospital(hospitalId, camp.hospitalId)
    }
    dto.referralId?.let { referralId ->
      val referral = referralRepository.findById(referralId).orElseThrow { IllegalArgumentException("COMMUNITYOPS_REFERRAL_NOT_FOUND") }
      requireSameHospital(hospitalId, referral.hospitalId)
    }
    val row =
      screeningRepository.save(
        ScreeningRecord(
          hospitalId = hospitalId,
          campId = dto.campId,
          patientId = dto.patientId,
          name = name,
          age = dto.age,
          gender = dto.gender?.trim()?.ifEmpty { null },
          phone = dto.phone?.trim()?.ifEmpty { null },
          screeningType = screeningType,
          findings = dto.findings?.trim()?.ifEmpty { null },
          riskLevel = riskLevel,
          referred = dto.referred ?: false,
          referralId = dto.referralId,
          screenedAt = dto.screenedAt ?: Instant.now(),
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ScreeningView.from(row)
  }

  @Transactional(readOnly = true)
  fun listHomeVisits(
    patientId: UUID?,
    status: String?,
    from: LocalDate?,
    to: LocalDate?,
    hospitalId: UUID?,
  ): List<HomeVisitView> {
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in HOME_VISIT_STATUSES) {
      throw IllegalArgumentException("COMMUNITYOPS_HOME_VISIT_STATUS_INVALID")
    }
    if (from != null && to != null && from > to) throw IllegalArgumentException("COMMUNITYOPS_DATE_RANGE_INVALID")
    return homeVisitRepository.search(hospitalId, patientId, normalizedStatus, from, to).map { HomeVisitView.from(it) }
  }

  @Transactional
  fun createHomeVisit(
    dto: HomeVisitCreateDto,
    actorId: UUID?,
  ): HomeVisitView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("COMMUNITYOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("COMMUNITYOPS_PATIENT_REQUIRED")
    val careType =
      dto.careType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("COMMUNITYOPS_CARE_TYPE_REQUIRED")
    if (careType !in CARE_TYPES) throw IllegalArgumentException("COMMUNITYOPS_CARE_TYPE_INVALID")
    val vitals: JsonNode = dto.vitals ?: JsonNodeFactory.instance.objectNode()
    val row =
      homeVisitRepository.save(
        HomeCareVisit(
          hospitalId = hospitalId,
          patientId = patientId,
          visitDate = dto.visitDate ?: LocalDate.now(),
          careType = careType,
          caregiverName = dto.caregiverName?.trim()?.ifEmpty { null },
          vitals = vitals,
          servicesProvided = dto.servicesProvided?.trim()?.ifEmpty { null },
          status = "SCHEDULED",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return HomeVisitView.from(row)
  }

  @Transactional
  fun updateHomeVisitStatus(
    id: UUID,
    dto: HomeVisitStatusDto,
    actorId: UUID?,
    hospitalId: UUID?,
  ): HomeVisitView {
    val row = homeVisitRepository.findById(id).orElseThrow { IllegalArgumentException("COMMUNITYOPS_HOME_VISIT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("COMMUNITYOPS_HOME_VISIT_STATUS_REQUIRED")
    if (status !in HOME_VISIT_STATUSES) throw IllegalArgumentException("COMMUNITYOPS_HOME_VISIT_STATUS_INVALID")
    row.status = status
    row.updatedBy = actorId
    homeVisitRepository.save(row)
    return HomeVisitView.from(row)
  }

  @Transactional(readOnly = true)
  fun listPartners(
    status: String?,
    partnerType: String?,
    hospitalId: UUID?,
  ): List<PartnerView> {
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in PARTNER_STATUSES) throw IllegalArgumentException("COMMUNITYOPS_PARTNER_STATUS_INVALID")
    val normalizedType = partnerType?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedType != null && normalizedType !in PARTNER_TYPES) throw IllegalArgumentException("COMMUNITYOPS_PARTNER_TYPE_INVALID")
    return partnerRepository.search(hospitalId, normalizedStatus, normalizedType).map { PartnerView.from(it) }
  }

  @Transactional
  fun createPartner(
    dto: PartnerCreateDto,
    actorId: UUID?,
  ): PartnerView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("COMMUNITYOPS_HOSPITAL_REQUIRED")
    val name = dto.name?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("COMMUNITYOPS_PARTNER_NAME_REQUIRED")
    val partnerType =
      dto.partnerType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("COMMUNITYOPS_PARTNER_TYPE_REQUIRED")
    if (partnerType !in PARTNER_TYPES) throw IllegalArgumentException("COMMUNITYOPS_PARTNER_TYPE_INVALID")
    val row =
      partnerRepository.save(
        ReferralPartner(
          hospitalId = hospitalId,
          name = name,
          partnerType = partnerType,
          contactPerson = dto.contactPerson?.trim()?.ifEmpty { null },
          phone = dto.phone?.trim()?.ifEmpty { null },
          address = dto.address?.trim()?.ifEmpty { null },
          city = dto.city?.trim()?.ifEmpty { null },
          status = "ACTIVE",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return PartnerView.from(row)
  }

  @Transactional
  fun updatePartnerStatus(
    id: UUID,
    dto: PartnerStatusDto,
    actorId: UUID?,
    hospitalId: UUID?,
  ): PartnerView {
    val row = partnerRepository.findById(id).orElseThrow { IllegalArgumentException("COMMUNITYOPS_PARTNER_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("COMMUNITYOPS_PARTNER_STATUS_REQUIRED")
    if (status !in PARTNER_STATUSES) throw IllegalArgumentException("COMMUNITYOPS_PARTNER_STATUS_INVALID")
    row.status = status
    row.updatedBy = actorId
    partnerRepository.save(row)
    return PartnerView.from(row)
  }

  @Transactional(readOnly = true)
  fun listReferrals(
    status: String?,
    direction: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<ReferralView> {
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in REFERRAL_STATUSES) throw IllegalArgumentException("COMMUNITYOPS_REFERRAL_STATUS_INVALID")
    val normalizedDirection = direction?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedDirection != null && normalizedDirection !in REFERRAL_DIRECTIONS) {
      throw IllegalArgumentException("COMMUNITYOPS_REFERRAL_DIRECTION_INVALID")
    }
    return referralRepository.search(hospitalId, normalizedStatus, normalizedDirection, patientId).map { ReferralView.from(it) }
  }

  @Transactional
  fun createReferral(
    dto: ReferralCreateDto,
    actorId: UUID?,
  ): ReferralView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("COMMUNITYOPS_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("COMMUNITYOPS_PATIENT_REQUIRED")
    val direction =
      dto.direction
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("COMMUNITYOPS_REFERRAL_DIRECTION_REQUIRED")
    if (direction !in REFERRAL_DIRECTIONS) throw IllegalArgumentException("COMMUNITYOPS_REFERRAL_DIRECTION_INVALID")
    dto.partnerId?.let { partnerId ->
      val partner = partnerRepository.findById(partnerId).orElseThrow { IllegalArgumentException("COMMUNITYOPS_PARTNER_NOT_FOUND") }
      requireSameHospital(hospitalId, partner.hospitalId)
    }
    val row =
      referralRepository.save(
        ReferralTracking(
          hospitalId = hospitalId,
          patientId = patientId,
          partnerId = dto.partnerId,
          direction = direction,
          reason = dto.reason?.trim()?.ifEmpty { null },
          status = "CREATED",
          referredAt = Instant.now(),
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ReferralView.from(row)
  }

  @Transactional
  fun updateReferralStatus(
    id: UUID,
    dto: ReferralStatusDto,
    actorId: UUID?,
    hospitalId: UUID?,
  ): ReferralView {
    val row = referralRepository.findById(id).orElseThrow { IllegalArgumentException("COMMUNITYOPS_REFERRAL_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("COMMUNITYOPS_REFERRAL_STATUS_REQUIRED")
    if (status !in REFERRAL_STATUSES) throw IllegalArgumentException("COMMUNITYOPS_REFERRAL_STATUS_INVALID")
    val wasAccepted = row.status == "ACCEPTED"
    row.status = status
    if (status == "ACCEPTED" && row.acceptedAt == null) row.acceptedAt = Instant.now()
    if (status == "COMPLETED" && row.completedAt == null) row.completedAt = Instant.now()
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    referralRepository.save(row)
    if (status == "ACCEPTED" && !wasAccepted) {
      publish(
        hospitalId = row.hospitalId,
        eventType = "communityops.referral_accepted",
        entityType = "referral_tracking",
        entityId = row.id,
        actorId = actorId,
        payload =
          mapOf(
            "patientId" to row.patientId.toString(),
            "partnerId" to row.partnerId?.toString(),
            "direction" to row.direction,
            "status" to row.status,
            "location" to "COMMUNITY",
          ),
      )
    }
    return ReferralView.from(row)
  }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): CommunityOpsSummaryView =
    CommunityOpsSummaryView(
      plannedCamps = campRepository.countByStatus(hospitalId, "PLANNED"),
      ongoingCamps = campRepository.countByStatus(hospitalId, "ONGOING"),
      screeningsTotal = screeningRepository.countAllForHospital(hospitalId),
      highRiskReferred = screeningRepository.countHighRiskReferred(hospitalId),
      homeVisitsScheduled = homeVisitRepository.countScheduled(hospitalId),
      activePartners = partnerRepository.countActive(hospitalId),
      openReferrals = referralRepository.countOpen(hospitalId),
    )

  private fun generateCampCode(
    hospitalId: UUID,
    plannedDate: LocalDate?,
  ): String {
    val datePart = (plannedDate ?: LocalDate.now()).format(DateTimeFormatter.BASIC_ISO_DATE)
    repeat(5) {
      val code = "CAMP-$datePart-${UUID.randomUUID().toString().take(4).uppercase()}"
      if (!campRepository.existsByHospitalIdAndCampCode(hospitalId, code)) return code
    }
    return "CAMP-$datePart-${UUID.randomUUID().toString().replace("-", "").take(8).uppercase()}"
  }

  private fun publish(
    hospitalId: UUID,
    eventType: String,
    entityType: String,
    entityId: UUID?,
    actorId: UUID?,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "community-ops-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
        actorType = "user",
        actorId = actorId,
      ),
    )
  }

  companion object {
    val CAMP_TYPES = setOf("SCREENING", "HEALTH_CAMP", "VACCINATION", "SCHOOL", "EMPLOYEE", "AWARENESS")
    val CAMP_STATUSES = setOf("PLANNED", "ONGOING", "COMPLETED", "CANCELLED")
    val SCREENING_TYPES = setOf("BP", "DIABETES", "CANCER", "TB", "EYE", "OTHER")
    val RISK_LEVELS = setOf("LOW", "MEDIUM", "HIGH")
    val CARE_TYPES = setOf("NURSING", "PHYSIO", "PALLIATIVE", "POST_OP", "MATERNAL", "OTHER")
    val HOME_VISIT_STATUSES = setOf("SCHEDULED", "COMPLETED", "CANCELLED")
    val PARTNER_TYPES = setOf("HOSPITAL", "CLINIC", "DIAGNOSTIC", "AMBULANCE", "ASHA", "PHC", "CHC")
    val PARTNER_STATUSES = setOf("ACTIVE", "INACTIVE")
    val REFERRAL_DIRECTIONS = setOf("INBOUND", "OUTBOUND")
    val REFERRAL_STATUSES = setOf("CREATED", "SENT", "ACCEPTED", "COMPLETED", "CANCELLED")
  }
}
