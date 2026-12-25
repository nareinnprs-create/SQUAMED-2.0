package com.squamed.core.transfusion.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.transfusion.api.ComponentCreateDto
import com.squamed.core.transfusion.api.ComponentStatusDto
import com.squamed.core.transfusion.api.ComponentUnitView
import com.squamed.core.transfusion.api.CrossmatchCreateDto
import com.squamed.core.transfusion.api.CrossmatchResultDto
import com.squamed.core.transfusion.api.CrossmatchView
import com.squamed.core.transfusion.api.DonationCreateDto
import com.squamed.core.transfusion.api.DonationStatusDto
import com.squamed.core.transfusion.api.DonationView
import com.squamed.core.transfusion.api.DonorCreateDto
import com.squamed.core.transfusion.api.DonorStatusDto
import com.squamed.core.transfusion.api.DonorView
import com.squamed.core.transfusion.api.ReactionCreateDto
import com.squamed.core.transfusion.api.ReactionStatusDto
import com.squamed.core.transfusion.api.ReactionView
import com.squamed.core.transfusion.api.TransfusionSummaryView
import com.squamed.core.transfusion.domain.ComponentUnit
import com.squamed.core.transfusion.domain.CrossmatchRequest
import com.squamed.core.transfusion.domain.Donation
import com.squamed.core.transfusion.domain.Donor
import com.squamed.core.transfusion.domain.HemovigilanceReaction
import com.squamed.core.transfusion.repository.ComponentUnitRepository
import com.squamed.core.transfusion.repository.CrossmatchRequestRepository
import com.squamed.core.transfusion.repository.DonationRepository
import com.squamed.core.transfusion.repository.DonorRepository
import com.squamed.core.transfusion.repository.HemovigilanceReactionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.util.UUID

@Service
class TransfusionService(
  private val donorRepository: DonorRepository,
  private val donationRepository: DonationRepository,
  private val componentRepository: ComponentUnitRepository,
  private val crossmatchRepository: CrossmatchRequestRepository,
  private val reactionRepository: HemovigilanceReactionRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  // -- donors --

  @Transactional(readOnly = true)
  fun listDonors(
    status: String?,
    bloodGroup: String?,
    hospitalId: UUID?,
  ): List<DonorView> {
    val normalizedStatus = norm(status)
    val normalizedGroup = norm(bloodGroup)
    if (normalizedStatus != null && normalizedStatus !in DONOR_STATUSES) throw IllegalArgumentException("TRANSFUSION_INVALID_DONOR_STATUS")
    if (normalizedGroup != null && normalizedGroup !in BLOOD_GROUPS) throw IllegalArgumentException("TRANSFUSION_INVALID_BLOOD_GROUP")
    return donorRepository.search(hospitalId, normalizedStatus, normalizedGroup).map { DonorView.from(it) }
  }

  @Transactional
  fun createDonor(
    dto: DonorCreateDto,
    actorId: UUID,
  ): DonorView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("TRANSFUSION_HOSPITAL_REQUIRED")
    val name = dto.name?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("TRANSFUSION_DONOR_NAME_REQUIRED")
    val bloodGroup = norm(dto.bloodGroup) ?: throw IllegalArgumentException("TRANSFUSION_BLOOD_GROUP_REQUIRED")
    if (bloodGroup !in BLOOD_GROUPS) throw IllegalArgumentException("TRANSFUSION_INVALID_BLOOD_GROUP")
    val rhFactor = norm(dto.rhFactor) ?: throw IllegalArgumentException("TRANSFUSION_RH_REQUIRED")
    if (rhFactor !in RH_FACTORS) throw IllegalArgumentException("TRANSFUSION_INVALID_RH_FACTOR")
    val donorCode = dto.donorCode?.trim()?.ifEmpty { null } ?: nextDonorCode(hospitalId)
    val donor =
      donorRepository.save(
        Donor(
          hospitalId = hospitalId,
          donorCode = donorCode,
          name = name,
          phone = dto.phone?.trim()?.ifEmpty { null },
          bloodGroup = bloodGroup,
          rhFactor = rhFactor,
          dateOfBirth = dto.dateOfBirth,
          gender = dto.gender?.trim()?.ifEmpty { null },
          lastDonationDate = dto.lastDonationDate,
          status = "ACTIVE",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return DonorView.from(donor)
  }

  @Transactional
  fun updateDonorStatus(
    id: UUID,
    dto: DonorStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DonorView {
    val donor = findDonor(id, hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("TRANSFUSION_DONOR_STATUS_REQUIRED")
    if (status !in DONOR_STATUSES) throw IllegalArgumentException("TRANSFUSION_INVALID_DONOR_STATUS")
    donor.status = status
    donor.updatedBy = actorId
    return DonorView.from(donorRepository.save(donor))
  }

  // -- donations --

  @Transactional(readOnly = true)
  fun listDonations(
    status: String?,
    componentType: String?,
    hospitalId: UUID?,
  ): List<DonationView> {
    val normalizedStatus = norm(status)
    val normalizedType = norm(componentType)
    if (normalizedStatus != null && normalizedStatus !in DONATION_STATUSES) throw IllegalArgumentException("TRANSFUSION_INVALID_DONATION_STATUS")
    if (normalizedType != null && normalizedType !in COMPONENT_TYPES) throw IllegalArgumentException("TRANSFUSION_INVALID_COMPONENT_TYPE")
    return donationRepository.search(hospitalId, normalizedStatus, normalizedType).map { DonationView.from(it) }
  }

  @Transactional
  fun createDonation(
    dto: DonationCreateDto,
    actorId: UUID,
  ): DonationView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("TRANSFUSION_HOSPITAL_REQUIRED")
    val componentType = norm(dto.componentType) ?: throw IllegalArgumentException("TRANSFUSION_COMPONENT_TYPE_REQUIRED")
    if (componentType !in COMPONENT_TYPES) throw IllegalArgumentException("TRANSFUSION_INVALID_COMPONENT_TYPE")
    val bloodGroup = norm(dto.bloodGroup) ?: throw IllegalArgumentException("TRANSFUSION_BLOOD_GROUP_REQUIRED")
    if (bloodGroup !in BLOOD_GROUPS) throw IllegalArgumentException("TRANSFUSION_INVALID_BLOOD_GROUP")
    val collectionDate = dto.collectionDate ?: LocalDate.now()
    val expiryDate = dto.expiryDate ?: throw IllegalArgumentException("TRANSFUSION_EXPIRY_REQUIRED")
    if (expiryDate.isBefore(collectionDate)) throw IllegalArgumentException("TRANSFUSION_INVALID_EXPIRY")
    dto.donorId?.let { donorId ->
      val donor = findDonor(donorId, hospitalId)
      if (donor.status == "DEFERRED") throw IllegalArgumentException("TRANSFUSION_DONOR_DEFERRED")
      if (donor.status != "ACTIVE") throw IllegalArgumentException("TRANSFUSION_DONOR_NOT_ACTIVE")
      donor.lastDonationDate = collectionDate
      donor.updatedBy = actorId
      donorRepository.save(donor)
    }
    val donationNumber = dto.donationNumber?.trim()?.ifEmpty { null } ?: nextDonationNumber(hospitalId)
    val donation =
      donationRepository.save(
        Donation(
          hospitalId = hospitalId,
          donorId = dto.donorId,
          donationNumber = donationNumber,
          bloodGroup = bloodGroup,
          componentType = componentType,
          collectionDate = collectionDate,
          expiryDate = expiryDate,
          status = "COLLECTED",
          screeningResults = dto.screeningResults?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "transfusion.donation_recorded",
        occurredAt = Instant.now(),
        source = "transfusion-service",
        entityType = "donation",
        entityId = donation.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "donationId" to donation.id,
            "donorId" to donation.donorId,
            "donationNumber" to donation.donationNumber,
            "componentType" to componentType,
            "bloodGroup" to bloodGroup,
            "location" to "BLOOD_BANK",
          ),
      ),
    )
    return DonationView.from(donation)
  }

  @Transactional
  fun updateDonationStatus(
    id: UUID,
    dto: DonationStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DonationView {
    val donation = findDonation(id, hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("TRANSFUSION_DONATION_STATUS_REQUIRED")
    if (status !in DONATION_STATUSES) throw IllegalArgumentException("TRANSFUSION_INVALID_DONATION_STATUS")
    donation.status = status
    donation.updatedBy = actorId
    return DonationView.from(donationRepository.save(donation))
  }

  // -- component inventory --

  @Transactional(readOnly = true)
  fun listComponents(
    status: String?,
    bloodGroup: String?,
    componentType: String?,
    hospitalId: UUID?,
  ): List<ComponentUnitView> {
    val normalizedStatus = norm(status)
    val normalizedGroup = norm(bloodGroup)
    val normalizedType = norm(componentType)
    if (normalizedStatus != null && normalizedStatus !in COMPONENT_STATUSES) throw IllegalArgumentException("TRANSFUSION_INVALID_COMPONENT_STATUS")
    if (normalizedGroup != null && normalizedGroup !in BLOOD_GROUPS) throw IllegalArgumentException("TRANSFUSION_INVALID_BLOOD_GROUP")
    if (normalizedType != null && normalizedType !in COMPONENT_TYPES) throw IllegalArgumentException("TRANSFUSION_INVALID_COMPONENT_TYPE")
    return componentRepository.search(hospitalId, normalizedStatus, normalizedGroup, normalizedType).map { ComponentUnitView.from(it) }
  }

  @Transactional
  fun createComponent(
    dto: ComponentCreateDto,
    actorId: UUID,
  ): ComponentUnitView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("TRANSFUSION_HOSPITAL_REQUIRED")
    val donationId = dto.donationId ?: throw IllegalArgumentException("TRANSFUSION_DONATION_REQUIRED")
    val donation = findDonation(donationId, hospitalId)
    val componentType = norm(dto.componentType) ?: donation.componentType
    if (componentType !in COMPONENT_TYPES) throw IllegalArgumentException("TRANSFUSION_INVALID_COMPONENT_TYPE")
    val bloodGroup = norm(dto.bloodGroup) ?: donation.bloodGroup
    if (bloodGroup !in BLOOD_GROUPS) throw IllegalArgumentException("TRANSFUSION_INVALID_BLOOD_GROUP")
    val rhFactor =
      norm(dto.rhFactor)
        ?: donation.donorId?.let { donorRepository.findById(it).orElse(null)?.rhFactor }
        ?: throw IllegalArgumentException("TRANSFUSION_RH_REQUIRED")
    if (rhFactor !in RH_FACTORS) throw IllegalArgumentException("TRANSFUSION_INVALID_RH_FACTOR")
    val expiryDate = dto.expiryDate ?: donation.expiryDate
    if (expiryDate.isBefore(donation.collectionDate)) throw IllegalArgumentException("TRANSFUSION_INVALID_EXPIRY")
    val unitNumber = dto.unitNumber?.trim()?.ifEmpty { null } ?: nextUnitNumber(hospitalId)
    val unit =
      componentRepository.save(
        ComponentUnit(
          hospitalId = hospitalId,
          donationId = donationId,
          unitNumber = unitNumber,
          componentType = componentType,
          bloodGroup = bloodGroup,
          rhFactor = rhFactor,
          expiryDate = expiryDate,
          status = "AVAILABLE",
          storageLocation = dto.storageLocation?.trim()?.ifEmpty { null },
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ComponentUnitView.from(unit)
  }

  @Transactional
  fun updateComponentStatus(
    id: UUID,
    dto: ComponentStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ComponentUnitView {
    val unit = findComponent(id, hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("TRANSFUSION_COMPONENT_STATUS_REQUIRED")
    if (status !in COMPONENT_STATUSES) throw IllegalArgumentException("TRANSFUSION_INVALID_COMPONENT_STATUS")
    if (unit.status == "ISSUED") throw IllegalArgumentException("TRANSFUSION_COMPONENT_ISSUED_LOCKED")
    if (status == "ISSUED") throw IllegalArgumentException("TRANSFUSION_COMPONENT_ISSUE_VIA_CROSSMATCH")
    unit.status = status
    unit.updatedBy = actorId
    return ComponentUnitView.from(componentRepository.save(unit))
  }

  // -- crossmatch & issue --

  @Transactional(readOnly = true)
  fun listCrossmatch(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<CrossmatchView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in CROSSMATCH_STATUSES) throw IllegalArgumentException("TRANSFUSION_INVALID_CROSSMATCH_STATUS")
    return crossmatchRepository.search(hospitalId, normalizedStatus, patientId).map { CrossmatchView.from(it) }
  }

  @Transactional
  fun createCrossmatch(
    dto: CrossmatchCreateDto,
    actorId: UUID,
  ): CrossmatchView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("TRANSFUSION_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("TRANSFUSION_PATIENT_REQUIRED")
    val urgency = norm(dto.urgency) ?: "ROUTINE"
    if (urgency !in URGENCIES) throw IllegalArgumentException("TRANSFUSION_INVALID_URGENCY")
    dto.componentUnitId?.let { componentId ->
      val unit = findComponent(componentId, hospitalId)
      if (unit.status !in setOf("AVAILABLE", "RESERVED")) throw IllegalArgumentException("TRANSFUSION_COMPONENT_NOT_AVAILABLE")
    }
    val request =
      crossmatchRepository.save(
        CrossmatchRequest(
          hospitalId = hospitalId,
          patientId = patientId,
          encounterId = dto.encounterId,
          componentUnitId = dto.componentUnitId,
          requestedBy = actorId,
          urgency = urgency,
          status = "PENDING",
          crossmatchResult = "PENDING",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return CrossmatchView.from(request)
  }

  @Transactional
  fun updateCrossmatchResult(
    id: UUID,
    dto: CrossmatchResultDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): CrossmatchView {
    val request = findCrossmatch(id, hospitalId)
    if (request.status == "ISSUED" || request.status == "CANCELLED") throw IllegalArgumentException("TRANSFUSION_CROSSMATCH_LOCKED")
    val result = norm(dto.crossmatchResult) ?: throw IllegalArgumentException("TRANSFUSION_CROSSMATCH_RESULT_REQUIRED")
    if (result !in CROSSMATCH_RESULTS) throw IllegalArgumentException("TRANSFUSION_INVALID_CROSSMATCH_RESULT")
    dto.componentUnitId?.let { componentId ->
      val unit = findComponent(componentId, hospitalId)
      if (unit.status !in setOf("AVAILABLE", "RESERVED")) throw IllegalArgumentException("TRANSFUSION_COMPONENT_NOT_AVAILABLE")
      request.componentUnitId = componentId
    }
    request.crossmatchResult = result
    // COMPATIBLE matches the unit; INCOMPATIBLE/PENDING stay open for another unit.
    request.status = if (result == "COMPATIBLE") "MATCHED" else "PENDING"
    dto.notes?.let { request.notes = it.trim().ifEmpty { null } }
    request.updatedBy = actorId
    return CrossmatchView.from(crossmatchRepository.save(request))
  }

  @Transactional
  fun issueCrossmatch(
    id: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): CrossmatchView {
    val request = findCrossmatch(id, hospitalId)
    if (request.status == "ISSUED") throw IllegalArgumentException("TRANSFUSION_CROSSMATCH_ALREADY_ISSUED")
    if (request.status != "MATCHED" || request.crossmatchResult != "COMPATIBLE") {
      throw IllegalArgumentException("TRANSFUSION_CROSSMATCH_NOT_COMPATIBLE")
    }
    val componentId = request.componentUnitId ?: throw IllegalArgumentException("TRANSFUSION_CROSSMATCH_COMPONENT_REQUIRED")
    val unit = findComponent(componentId, request.hospitalId)
    if (unit.status !in setOf("AVAILABLE", "RESERVED")) throw IllegalArgumentException("TRANSFUSION_COMPONENT_NOT_ISSUABLE")
    if (unit.expiryDate.isBefore(LocalDate.now())) throw IllegalArgumentException("TRANSFUSION_COMPONENT_EXPIRED")
    val now = Instant.now()
    unit.status = "ISSUED"
    unit.updatedBy = actorId
    componentRepository.save(unit)
    request.status = "ISSUED"
    request.issuedAt = now
    request.updatedBy = actorId
    crossmatchRepository.save(request)
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "transfusion.component_issued",
        occurredAt = now,
        source = "transfusion-service",
        entityType = "component_unit",
        entityId = unit.id,
        hospitalId = request.hospitalId,
        payload =
          mapOf(
            "crossmatchId" to request.id,
            "patientId" to request.patientId,
            "componentUnitId" to unit.id,
            "unitNumber" to unit.unitNumber,
            "componentType" to unit.componentType,
            "bloodGroup" to unit.bloodGroup,
            "location" to "BLOOD_BANK",
          ),
      ),
    )
    return CrossmatchView.from(request)
  }

  // -- hemovigilance reactions --

  @Transactional(readOnly = true)
  fun listReactions(
    status: String?,
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<ReactionView> {
    val normalizedStatus = norm(status)
    if (normalizedStatus != null && normalizedStatus !in REACTION_STATUSES) throw IllegalArgumentException("TRANSFUSION_INVALID_REACTION_STATUS")
    return reactionRepository.search(hospitalId, normalizedStatus, patientId).map { ReactionView.from(it) }
  }

  @Transactional
  fun createReaction(
    dto: ReactionCreateDto,
    actorId: UUID,
  ): ReactionView {
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("TRANSFUSION_HOSPITAL_REQUIRED")
    val patientId = dto.patientId ?: throw IllegalArgumentException("TRANSFUSION_PATIENT_REQUIRED")
    val reactionType = norm(dto.reactionType) ?: throw IllegalArgumentException("TRANSFUSION_REACTION_TYPE_REQUIRED")
    if (reactionType !in REACTION_TYPES) throw IllegalArgumentException("TRANSFUSION_INVALID_REACTION_TYPE")
    val severity = norm(dto.severity) ?: throw IllegalArgumentException("TRANSFUSION_REACTION_SEVERITY_REQUIRED")
    if (severity !in SEVERITIES) throw IllegalArgumentException("TRANSFUSION_INVALID_SEVERITY")
    dto.componentUnitId?.let { findComponent(it, hospitalId) }
    val now = Instant.now()
    val reaction =
      reactionRepository.save(
        HemovigilanceReaction(
          hospitalId = hospitalId,
          patientId = patientId,
          componentUnitId = dto.componentUnitId,
          reactionType = reactionType,
          severity = severity,
          symptoms = dto.symptoms?.trim()?.ifEmpty { null },
          actionTaken = dto.actionTaken?.trim()?.ifEmpty { null },
          reportedAt = now,
          status = "OPEN",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "transfusion.reaction_reported",
        occurredAt = now,
        source = "transfusion-service",
        entityType = "transfusion_reaction",
        entityId = reaction.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "patientId" to patientId,
            "componentUnitId" to reaction.componentUnitId,
            "reactionType" to reactionType,
            "severity" to severity,
            "location" to "BLOOD_BANK",
          ),
      ),
    )
    return ReactionView.from(reaction)
  }

  @Transactional
  fun updateReactionStatus(
    id: UUID,
    dto: ReactionStatusDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): ReactionView {
    val reaction = reactionRepository.findById(id).orElseThrow { IllegalArgumentException("TRANSFUSION_REACTION_NOT_FOUND") }
    requireSameHospital(hospitalId, reaction.hospitalId)
    val status = norm(dto.status) ?: throw IllegalArgumentException("TRANSFUSION_REACTION_STATUS_REQUIRED")
    if (status !in REACTION_STATUSES) throw IllegalArgumentException("TRANSFUSION_INVALID_REACTION_STATUS")
    reaction.status = status
    reaction.updatedBy = actorId
    return ReactionView.from(reactionRepository.save(reaction))
  }

  // -- summary --

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): TransfusionSummaryView {
    val today = LocalDate.now()
    val weekAhead = today.plusDays(7)
    val donors = donorRepository.search(hospitalId, null, null)
    val components = componentRepository.search(hospitalId, null, null, null)
    val crossmatches = crossmatchRepository.search(hospitalId, null, null)
    val reactions = reactionRepository.search(hospitalId, null, null)
    return TransfusionSummaryView(
      donorsActive = donors.count { it.status == "ACTIVE" },
      availableUnits = components.count { it.status == "AVAILABLE" },
      pendingCrossmatch = crossmatches.count { it.status == "PENDING" },
      reactionsOpen = reactions.count { it.status == "OPEN" },
      expiringWithin7Days =
        components.count {
          it.status == "AVAILABLE" && !it.expiryDate.isBefore(today) && !it.expiryDate.isAfter(weekAhead)
        },
    )
  }

  private fun findDonor(
    id: UUID,
    hospitalId: UUID?,
  ): Donor {
    val donor = donorRepository.findById(id).orElseThrow { IllegalArgumentException("TRANSFUSION_DONOR_NOT_FOUND") }
    requireSameHospital(hospitalId, donor.hospitalId)
    return donor
  }

  private fun findDonation(
    id: UUID,
    hospitalId: UUID?,
  ): Donation {
    val donation = donationRepository.findById(id).orElseThrow { IllegalArgumentException("TRANSFUSION_DONATION_NOT_FOUND") }
    requireSameHospital(hospitalId, donation.hospitalId)
    return donation
  }

  private fun findComponent(
    id: UUID,
    hospitalId: UUID?,
  ): ComponentUnit {
    val unit = componentRepository.findById(id).orElseThrow { IllegalArgumentException("TRANSFUSION_COMPONENT_NOT_FOUND") }
    requireSameHospital(hospitalId, unit.hospitalId)
    return unit
  }

  private fun findCrossmatch(
    id: UUID,
    hospitalId: UUID?,
  ): CrossmatchRequest {
    val request = crossmatchRepository.findById(id).orElseThrow { IllegalArgumentException("TRANSFUSION_CROSSMATCH_NOT_FOUND") }
    requireSameHospital(hospitalId, request.hospitalId)
    return request
  }

  // shortcut: max+1 numbering per hospital/year, move to a DB sequence if concurrent creates collide
  private fun nextDonorCode(hospitalId: UUID): String {
    val prefix = "D-${Year.now().value}-"
    val last = donorRepository.findTopByHospitalIdAndDonorCodeStartingWithOrderByDonorCodeDesc(hospitalId, prefix)
    val next = (last?.donorCode?.removePrefix(prefix)?.toIntOrNull() ?: 0) + 1
    return prefix + next.toString().padStart(4, '0')
  }

  private fun nextDonationNumber(hospitalId: UUID): String {
    val prefix = "DN-${Year.now().value}-"
    val last = donationRepository.findTopByHospitalIdAndDonationNumberStartingWithOrderByDonationNumberDesc(hospitalId, prefix)
    val next = (last?.donationNumber?.removePrefix(prefix)?.toIntOrNull() ?: 0) + 1
    return prefix + next.toString().padStart(4, '0')
  }

  private fun nextUnitNumber(hospitalId: UUID): String {
    val prefix = "CU-${Year.now().value}-"
    val last = componentRepository.findTopByHospitalIdAndUnitNumberStartingWithOrderByUnitNumberDesc(hospitalId, prefix)
    val next = (last?.unitNumber?.removePrefix(prefix)?.toIntOrNull() ?: 0) + 1
    return prefix + next.toString().padStart(4, '0')
  }

  private fun norm(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  companion object {
    val BLOOD_GROUPS = setOf("A", "B", "AB", "O")
    val RH_FACTORS = setOf("POSITIVE", "NEGATIVE")
    val COMPONENT_TYPES = setOf("WHOLE_BLOOD", "PRBC", "FFP", "PLATELETS", "CRYO")
    val DONOR_STATUSES = setOf("ACTIVE", "DEFERRED", "INACTIVE")
    val DONATION_STATUSES = setOf("COLLECTED", "TESTED", "QUARANTINED", "DISCARDED")
    val COMPONENT_STATUSES = setOf("AVAILABLE", "RESERVED", "ISSUED", "EXPIRED", "DISCARDED")
    val URGENCIES = setOf("ROUTINE", "URGENT", "EMERGENCY")
    val CROSSMATCH_STATUSES = setOf("PENDING", "MATCHED", "ISSUED", "CANCELLED")
    val CROSSMATCH_RESULTS = setOf("COMPATIBLE", "INCOMPATIBLE", "PENDING")
    val REACTION_TYPES = setOf("FEBRILE", "ALLERGIC", "HEMOLYTIC", "TACO", "TRALI", "OTHER")
    val SEVERITIES = setOf("MILD", "MODERATE", "SEVERE")
    val REACTION_STATUSES = setOf("OPEN", "REVIEWED", "CLOSED")
  }
}
