package com.squamed.core.supplycompliance.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.pharmacy.service.BillingLinkService
import com.squamed.core.supplycompliance.api.AwardTenderDto
import com.squamed.core.supplycompliance.api.ColdChainCloseDto
import com.squamed.core.supplycompliance.api.ColdChainCreateDto
import com.squamed.core.supplycompliance.api.ColdChainExcursionView
import com.squamed.core.supplycompliance.api.ComplianceSummaryView
import com.squamed.core.supplycompliance.api.ConsignmentImplantCreateDto
import com.squamed.core.supplycompliance.api.ConsignmentImplantView
import com.squamed.core.supplycompliance.api.GemTenderCreateDto
import com.squamed.core.supplycompliance.api.GemTenderView
import com.squamed.core.supplycompliance.api.ImplantIssueDto
import com.squamed.core.supplycompliance.api.TenderBidCreateDto
import com.squamed.core.supplycompliance.api.TenderBidView
import com.squamed.core.supplycompliance.api.TenderStatusDto
import com.squamed.core.supplycompliance.api.VendorLicenceCreateDto
import com.squamed.core.supplycompliance.api.VendorLicenceStatusDto
import com.squamed.core.supplycompliance.api.VendorLicenceView
import com.squamed.core.supplycompliance.domain.ColdChainExcursion
import com.squamed.core.supplycompliance.domain.ConsignmentImplant
import com.squamed.core.supplycompliance.domain.GemTender
import com.squamed.core.supplycompliance.domain.TenderBid
import com.squamed.core.supplycompliance.domain.VendorLicence
import com.squamed.core.supplycompliance.repository.ColdChainExcursionRepository
import com.squamed.core.supplycompliance.repository.ConsignmentImplantRepository
import com.squamed.core.supplycompliance.repository.GemTenderRepository
import com.squamed.core.supplycompliance.repository.SupplyComplianceTenderBidRepository
import com.squamed.core.supplycompliance.repository.VendorLicenceRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class SupplyComplianceService(
  private val licenceRepository: VendorLicenceRepository,
  private val tenderRepository: GemTenderRepository,
  private val bidRepository: SupplyComplianceTenderBidRepository,
  private val coldChainRepository: ColdChainExcursionRepository,
  private val implantRepository: ConsignmentImplantRepository,
  private val billingLinkService: BillingLinkService,
  private val eventPublisher: DomainEventPublisher,
) {
  private val licenceTypes = setOf("DRUG_LICENCE", "GSTIN", "FSSAI", "CDSCO", "OTHER")
  private val licenceStatuses = setOf("VALID", "EXPIRING", "EXPIRED", "SUSPENDED")
  private val tenderStatuses = setOf("DRAFT", "PUBLISHED", "EVALUATION", "AWARDED", "CANCELLED")
  private val bidStatuses = setOf("SUBMITTED", "TECHNICALLY_QUALIFIED", "REJECTED", "AWARDED")

  private fun String?.trimOrNull(): String? = this?.trim()?.ifEmpty { null }

  private fun licenceStatusFor(validUntil: LocalDate): String {
    val today = LocalDate.now()
    return when {
      validUntil.isBefore(today) -> "EXPIRED"
      !validUntil.isAfter(today.plusDays(30)) -> "EXPIRING"
      else -> "VALID"
    }
  }

  @Transactional(readOnly = true)
  fun listLicences(
    hospitalId: UUID,
    status: String?,
    vendorId: UUID?,
  ): List<VendorLicenceView> {
    val wanted = status.trimOrNull()?.uppercase()
    return licenceRepository
      .findByHospitalIdOrderByValidUntilAsc(hospitalId)
      .filter { wanted == null || it.status.equals(wanted, ignoreCase = true) }
      .filter { vendorId == null || it.vendorId == vendorId }
      .map(VendorLicenceView::from)
  }

  @Transactional
  fun createLicence(
    hospitalId: UUID,
    dto: VendorLicenceCreateDto,
    actorId: UUID?,
  ): VendorLicenceView {
    val vendorName = dto.vendorName.trimOrNull() ?: throw IllegalArgumentException("LICENCE_VENDOR_REQUIRED")
    val licenceType =
      dto.licenceType.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("LICENCE_TYPE_REQUIRED")
    if (licenceType !in licenceTypes) throw IllegalArgumentException("LICENCE_TYPE_INVALID")
    val licenceNumber = dto.licenceNumber.trimOrNull() ?: throw IllegalArgumentException("LICENCE_NUMBER_REQUIRED")
    val validUntil = dto.validUntil ?: throw IllegalArgumentException("LICENCE_VALID_UNTIL_REQUIRED")
    if (dto.validFrom != null && dto.validFrom.isAfter(validUntil)) {
      throw IllegalArgumentException("LICENCE_DATE_RANGE_INVALID")
    }
    val saved =
      licenceRepository.save(
        VendorLicence(
          hospitalId = hospitalId,
          vendorId = dto.vendorId,
          vendorName = vendorName,
          licenceType = licenceType,
          licenceNumber = licenceNumber,
          issuingAuthority = dto.issuingAuthority.trimOrNull(),
          validFrom = dto.validFrom,
          validUntil = validUntil,
          status = licenceStatusFor(validUntil),
          documentReference = dto.documentReference.trimOrNull(),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return VendorLicenceView.from(saved)
  }

  @Transactional
  fun verifyLicence(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): VendorLicenceView {
    val licence =
      licenceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LICENCE_NOT_FOUND")
    val validUntil = licence.validUntil ?: throw IllegalArgumentException("LICENCE_VALID_UNTIL_REQUIRED")
    licence.status = licenceStatusFor(validUntil)
    licence.verifiedBy = actorId
    licence.verifiedAt = Instant.now()
    licence.updatedBy = actorId
    val saved = licenceRepository.save(licence)
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "supply.licence_verified",
        occurredAt = Instant.now(),
        source = "supply-compliance-service",
        entityType = "vendor_licence",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "licenceId" to saved.id,
            "vendorId" to saved.vendorId,
            "vendorName" to saved.vendorName,
            "licenceType" to saved.licenceType,
            "licenceNumber" to saved.licenceNumber,
            "status" to saved.status,
            "validUntil" to saved.validUntil,
          ),
      ),
    )
    return VendorLicenceView.from(saved)
  }

  @Transactional
  fun updateLicenceStatus(
    id: UUID,
    hospitalId: UUID,
    dto: VendorLicenceStatusDto,
    actorId: UUID?,
  ): VendorLicenceView {
    val status = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("LICENCE_STATUS_REQUIRED")
    if (status !in licenceStatuses) throw IllegalArgumentException("LICENCE_STATUS_INVALID")
    val licence =
      licenceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LICENCE_NOT_FOUND")
    licence.status = status
    licence.updatedBy = actorId
    return VendorLicenceView.from(licenceRepository.save(licence))
  }

  @Transactional(readOnly = true)
  fun listTenders(
    hospitalId: UUID,
    status: String?,
  ): List<GemTenderView> {
    val wanted = status.trimOrNull()?.uppercase()
    return tenderRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { wanted == null || it.status.equals(wanted, ignoreCase = true) }
      .map { tender ->
        val bids = tender.id?.let { bidRepository.findByHospitalIdAndTenderIdOrderByBidAmountInrAsc(hospitalId, it) } ?: emptyList()
        GemTenderView.from(tender, bids)
      }
  }

  @Transactional
  fun createTender(
    hospitalId: UUID,
    dto: GemTenderCreateDto,
    actorId: UUID?,
  ): GemTenderView {
    val tenderNumber = dto.tenderNumber.trimOrNull() ?: throw IllegalArgumentException("TENDER_NUMBER_REQUIRED")
    val title = dto.title.trimOrNull() ?: throw IllegalArgumentException("TENDER_TITLE_REQUIRED")
    val estimatedValue = dto.estimatedValueInr ?: BigDecimal.ZERO
    if (estimatedValue.signum() < 0) throw IllegalArgumentException("TENDER_VALUE_INVALID")
    val status = dto.status.trimOrNull()?.uppercase() ?: "DRAFT"
    if (status !in tenderStatuses) throw IllegalArgumentException("TENDER_STATUS_INVALID")
    val saved =
      tenderRepository.save(
        GemTender(
          hospitalId = hospitalId,
          tenderNumber = tenderNumber,
          title = title,
          department = dto.department.trimOrNull(),
          itemCategory = dto.itemCategory.trimOrNull(),
          estimatedValueInr = estimatedValue,
          status = status,
          publishedAt = dto.publishedAt ?: if (status == "PUBLISHED") Instant.now() else null,
          closingAt = dto.closingAt,
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return GemTenderView.from(saved)
  }

  @Transactional
  fun updateTenderStatus(
    id: UUID,
    hospitalId: UUID,
    dto: TenderStatusDto,
    actorId: UUID?,
  ): GemTenderView {
    val status = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("TENDER_STATUS_REQUIRED")
    if (status !in tenderStatuses) throw IllegalArgumentException("TENDER_STATUS_INVALID")
    val tender =
      tenderRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TENDER_NOT_FOUND")
    tender.status = status
    if (status == "PUBLISHED" && tender.publishedAt == null) tender.publishedAt = Instant.now()
    dto.notes.trimOrNull()?.let { tender.notes = it }
    tender.updatedBy = actorId
    val saved = tenderRepository.save(tender)
    val bids = saved.id?.let { bidRepository.findByHospitalIdAndTenderIdOrderByBidAmountInrAsc(hospitalId, it) } ?: emptyList()
    return GemTenderView.from(saved, bids)
  }

  @Transactional
  fun addBid(
    tenderId: UUID,
    hospitalId: UUID,
    dto: TenderBidCreateDto,
    actorId: UUID?,
  ): TenderBidView {
    val tender =
      tenderRepository.findByIdAndHospitalId(tenderId, hospitalId)
        ?: throw IllegalArgumentException("TENDER_NOT_FOUND")
    if (tender.status == "AWARDED" || tender.status == "CANCELLED") {
      throw IllegalArgumentException("TENDER_NOT_OPEN_FOR_BIDS")
    }
    val vendorName = dto.vendorName.trimOrNull() ?: throw IllegalArgumentException("BID_VENDOR_REQUIRED")
    val amount = dto.bidAmountInr ?: throw IllegalArgumentException("BID_AMOUNT_REQUIRED")
    if (amount.signum() <= 0) throw IllegalArgumentException("BID_AMOUNT_INVALID")
    val status = dto.status.trimOrNull()?.uppercase() ?: "SUBMITTED"
    if (status !in setOf("SUBMITTED", "TECHNICALLY_QUALIFIED")) {
      throw IllegalArgumentException("BID_STATUS_INVALID")
    }
    val saved =
      bidRepository.save(
        TenderBid(
          hospitalId = hospitalId,
          tenderId = tenderId,
          vendorName = vendorName,
          bidAmountInr = amount,
          gstin = dto.gstin.trimOrNull(),
          drugLicenceNumber = dto.drugLicenceNumber.trimOrNull(),
          technicalScore = dto.technicalScore,
          status = status,
          submittedAt = dto.submittedAt ?: Instant.now(),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return TenderBidView.from(saved)
  }

  @Transactional
  fun awardTender(
    tenderId: UUID,
    hospitalId: UUID,
    dto: AwardTenderDto,
    actorId: UUID?,
  ): GemTenderView {
    val tender =
      tenderRepository.findByIdAndHospitalId(tenderId, hospitalId)
        ?: throw IllegalArgumentException("TENDER_NOT_FOUND")
    if (tender.status == "AWARDED") throw IllegalArgumentException("TENDER_ALREADY_AWARDED")
    if (tender.status == "CANCELLED") throw IllegalArgumentException("TENDER_CANCELLED")
    val bids = bidRepository.findByHospitalIdAndTenderIdOrderByBidAmountInrAsc(hospitalId, tenderId)
    val chosen =
      if (dto.bidId != null) {
        bids.firstOrNull { it.id == dto.bidId } ?: throw IllegalArgumentException("TENDER_BID_NOT_FOUND")
      } else {
        val qualified = bids.filter { it.status == "TECHNICALLY_QUALIFIED" }
        val pool = qualified.ifEmpty { bids.filter { it.status == "SUBMITTED" } }
        pool.minByOrNull { it.bidAmountInr } ?: throw IllegalArgumentException("TENDER_NO_QUALIFIED_BID")
      }
    bids.forEach { bid ->
      if (bid.id == chosen.id) {
        bid.status = "AWARDED"
      } else if (bid.status != "AWARDED") {
        bid.status = "REJECTED"
      }
      bid.updatedBy = actorId
      bidRepository.save(bid)
    }
    tender.status = "AWARDED"
    tender.awardedVendorName = chosen.vendorName
    tender.awardedValueInr = chosen.bidAmountInr
    tender.awardedAt = Instant.now()
    tender.updatedBy = actorId
    val saved = tenderRepository.save(tender)
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "supply.tender_awarded",
        occurredAt = Instant.now(),
        source = "supply-compliance-service",
        entityType = "gem_tender",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "tenderId" to saved.id,
            "tenderNumber" to saved.tenderNumber,
            "bidId" to chosen.id,
            "vendorName" to chosen.vendorName,
            "awardedValueInr" to chosen.bidAmountInr,
            "status" to saved.status,
          ),
      ),
    )
    return GemTenderView.from(saved, bids)
  }

  @Transactional(readOnly = true)
  fun listColdChain(
    hospitalId: UUID,
    status: String?,
  ): List<ColdChainExcursionView> {
    val wanted = status.trimOrNull()?.uppercase()
    return coldChainRepository
      .findByHospitalIdOrderByStartedAtDesc(hospitalId)
      .filter { wanted == null || it.status.equals(wanted, ignoreCase = true) }
      .map(ColdChainExcursionView::from)
  }

  @Transactional
  fun createColdChain(
    hospitalId: UUID,
    dto: ColdChainCreateDto,
    actorId: UUID?,
  ): ColdChainExcursionView {
    val locationCode = dto.locationCode.trimOrNull() ?: throw IllegalArgumentException("COLD_CHAIN_LOCATION_REQUIRED")
    val equipmentName = dto.equipmentName.trimOrNull() ?: throw IllegalArgumentException("COLD_CHAIN_EQUIPMENT_REQUIRED")
    val itemName = dto.itemName.trimOrNull() ?: throw IllegalArgumentException("COLD_CHAIN_ITEM_REQUIRED")
    val observed = dto.observedTempC ?: throw IllegalArgumentException("COLD_CHAIN_TEMPERATURE_REQUIRED")
    val startedAt = dto.startedAt ?: Instant.now()
    if (dto.endedAt != null && dto.endedAt.isBefore(startedAt)) {
      throw IllegalArgumentException("COLD_CHAIN_TIME_INVALID")
    }
    val duration =
      dto.durationMinutes ?: dto.endedAt?.let { Duration.between(startedAt, it).toMinutes().toInt() }
    if (duration != null && duration < 0) throw IllegalArgumentException("COLD_CHAIN_DURATION_INVALID")
    val saved =
      coldChainRepository.save(
        ColdChainExcursion(
          hospitalId = hospitalId,
          locationCode = locationCode,
          equipmentName = equipmentName,
          itemName = itemName,
          batchNumber = dto.batchNumber.trimOrNull(),
          minTempC = dto.minTempC,
          maxTempC = dto.maxTempC,
          observedTempC = observed,
          startedAt = startedAt,
          endedAt = dto.endedAt,
          durationMinutes = duration,
          status = "OPEN",
          actionTaken = dto.actionTaken.trimOrNull(),
          reportedBy = actorId,
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return ColdChainExcursionView.from(saved)
  }

  @Transactional
  fun closeColdChain(
    id: UUID,
    hospitalId: UUID,
    dto: ColdChainCloseDto,
    actorId: UUID?,
  ): ColdChainExcursionView {
    val excursion =
      coldChainRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("COLD_CHAIN_NOT_FOUND")
    val actionTaken = dto.actionTaken.trimOrNull() ?: throw IllegalArgumentException("COLD_CHAIN_ACTION_REQUIRED")
    excursion.actionTaken = actionTaken
    dto.notes.trimOrNull()?.let { excursion.notes = it }
    excursion.status = "CLOSED"
    if (excursion.closedAt == null) excursion.closedAt = Instant.now()
    excursion.updatedBy = actorId
    return ColdChainExcursionView.from(coldChainRepository.save(excursion))
  }

  @Transactional(readOnly = true)
  fun listImplants(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<ConsignmentImplantView> {
    val wanted = status.trimOrNull()?.uppercase()
    return implantRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { wanted == null || it.status.equals(wanted, ignoreCase = true) }
      .filter { patientId == null || it.patientId == patientId }
      .map(ConsignmentImplantView::from)
  }

  @Transactional
  fun createImplant(
    hospitalId: UUID,
    dto: ConsignmentImplantCreateDto,
    actorId: UUID?,
  ): ConsignmentImplantView {
    val itemCode = dto.itemCode.trimOrNull() ?: throw IllegalArgumentException("IMPLANT_ITEM_CODE_REQUIRED")
    val itemName = dto.itemName.trimOrNull() ?: throw IllegalArgumentException("IMPLANT_ITEM_NAME_REQUIRED")
    val price = dto.unitPriceInr ?: BigDecimal.ZERO
    if (price.signum() < 0) throw IllegalArgumentException("IMPLANT_PRICE_INVALID")
    val gstRate = dto.gstRate ?: BigDecimal("5.00")
    if (gstRate.signum() < 0) throw IllegalArgumentException("IMPLANT_GST_INVALID")
    val saved =
      implantRepository.save(
        ConsignmentImplant(
          hospitalId = hospitalId,
          vendorId = dto.vendorId,
          vendorName = dto.vendorName.trimOrNull(),
          itemCode = itemCode,
          itemName = itemName,
          batchNumber = dto.batchNumber.trimOrNull(),
          serialNumber = dto.serialNumber.trimOrNull(),
          status = "CONSIGNMENT",
          receivedAt = dto.receivedAt ?: Instant.now(),
          unitPriceInr = price,
          gstRate = gstRate,
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return ConsignmentImplantView.from(saved)
  }

  @Transactional
  fun issueImplant(
    id: UUID,
    hospitalId: UUID,
    dto: ImplantIssueDto,
    actorId: UUID?,
  ): ConsignmentImplantView {
    val implant =
      implantRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IMPLANT_NOT_FOUND")
    if (implant.status != "CONSIGNMENT") throw IllegalArgumentException("IMPLANT_NOT_IN_CONSIGNMENT")
    val patientId = dto.patientId ?: throw IllegalArgumentException("IMPLANT_PATIENT_REQUIRED")
    implant.patientId = patientId
    implant.encounterId = dto.encounterId
    implant.status = "ISSUED"
    implant.issuedAt = Instant.now()
    implant.updatedBy = actorId
    return ConsignmentImplantView.from(implantRepository.save(implant))
  }

  @Transactional
  fun billImplant(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): ConsignmentImplantView {
    val implant =
      implantRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IMPLANT_NOT_FOUND")
    if (implant.billed || implant.status == "BILLED") throw IllegalArgumentException("IMPLANT_ALREADY_BILLED")
    if (implant.status != "ISSUED") throw IllegalArgumentException("IMPLANT_NOT_ISSUED")
    val patientId = implant.patientId ?: throw IllegalArgumentException("IMPLANT_PATIENT_REQUIRED")
    val taxCategory = if (implant.gstRate >= BigDecimal("12")) "GOODS_GST_12" else "GOODS_GST_5"
    val result =
      billingLinkService.postCharge(
        hospitalId = hospitalId,
        patientId = patientId,
        encounterId = implant.encounterId,
        chargeCode = implant.itemCode,
        chargeName = implant.itemName,
        category = "IMPLANT",
        quantity = 1,
        unitPrice = implant.unitPriceInr,
        taxCategory = taxCategory,
        hsnCode = "9018",
        referenceType = "consignment_implant",
        referenceId = implant.id!!,
        actorId = actorId,
        sourceEventId = implant.id,
      )
    implant.status = "BILLED"
    implant.billed = true
    implant.chargeId = result.chargeId
    implant.updatedBy = actorId
    return ConsignmentImplantView.from(implantRepository.save(implant))
  }

  @Transactional
  fun returnImplant(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): ConsignmentImplantView {
    val implant =
      implantRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IMPLANT_NOT_FOUND")
    if (implant.status == "RETURNED") throw IllegalArgumentException("IMPLANT_ALREADY_RETURNED")
    implant.status = "RETURNED"
    implant.updatedBy = actorId
    return ConsignmentImplantView.from(implantRepository.save(implant))
  }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): ComplianceSummaryView {
    val licences = licenceRepository.findByHospitalIdOrderByValidUntilAsc(hospitalId)
    val tenders = tenderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val excursions = coldChainRepository.findByHospitalIdOrderByStartedAtDesc(hospitalId)
    val implants = implantRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val unbilledValue =
      implants
        .filter { it.status == "ISSUED" && !it.billed }
        .fold(BigDecimal.ZERO) { acc, implant -> acc.add(implant.unitPriceInr) }
        .setScale(2, RoundingMode.HALF_UP)
    return ComplianceSummaryView(
      validLicences = licences.count { it.status == "VALID" },
      expiringLicences = licences.count { it.status == "EXPIRING" },
      expiredLicences = licences.count { it.status == "EXPIRED" },
      openTenders = tenders.count { it.status == "PUBLISHED" || it.status == "EVALUATION" },
      openColdChainExcursions = excursions.count { it.status != "CLOSED" },
      unbilledIssuedImplantsValueInr = unbilledValue,
    )
  }
}
