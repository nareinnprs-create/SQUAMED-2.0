package com.squamed.core.admissionrcm.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.admissionrcm.domain.AdmissionBillingLink
import com.squamed.core.admissionrcm.domain.AdmissionConsent
import com.squamed.core.admissionrcm.domain.AdmissionDepositLink
import com.squamed.core.admissionrcm.domain.AdmissionEstimate
import com.squamed.core.admissionrcm.domain.AdmissionPackageLink
import com.squamed.core.admissionrcm.domain.CreditLedgerEntry
import com.squamed.core.admissionrcm.domain.CreditPatient
import com.squamed.core.admissionrcm.domain.TreatingTeamMember
import com.squamed.core.admissionrcm.repository.AdmissionBillingLinkRepository
import com.squamed.core.admissionrcm.repository.AdmissionConsentRepository
import com.squamed.core.admissionrcm.repository.AdmissionDepositRepository
import com.squamed.core.admissionrcm.repository.AdmissionEstimateRepository
import com.squamed.core.admissionrcm.repository.AdmissionPackageRepository
import com.squamed.core.admissionrcm.repository.CreditLedgerEntryRepository
import com.squamed.core.admissionrcm.repository.CreditPatientRepository
import com.squamed.core.admissionrcm.repository.TreatingTeamRepository
import com.squamed.core.billing.api.DepositRequestDto
import com.squamed.core.billing.api.EstimateItemDto
import com.squamed.core.billing.api.EstimateRequestDto
import com.squamed.core.billing.api.PostChargeDto
import com.squamed.core.billing.repository.BillingPackageRepository
import com.squamed.core.billing.repository.ChargeRepository
import com.squamed.core.billing.repository.PackageVersionRepository
import com.squamed.core.billing.service.BillingService
import com.squamed.core.common.numbering.DocumentNumbering
import com.squamed.core.hospitalconfig.repository.RoomRepository
import com.squamed.core.identity.repository.UserAccountRepository
import com.squamed.core.identity.repository.UserProfileRepository
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.ipd.api.AdmissionCreateDto
import com.squamed.core.ipd.domain.Admission
import com.squamed.core.ipd.repository.AdmissionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class AdmissionSetupService(
  private val billingService: BillingService,
  private val billingPackageRepository: BillingPackageRepository,
  private val packageVersionRepository: PackageVersionRepository,
  private val chargeRepository: ChargeRepository,
  private val admissionRepository: AdmissionRepository,
  private val admissionConsentRepository: AdmissionConsentRepository,
  private val admissionPackageRepository: AdmissionPackageRepository,
  private val admissionDepositRepository: AdmissionDepositRepository,
  private val creditPatientRepository: CreditPatientRepository,
  private val creditLedgerEntryRepository: CreditLedgerEntryRepository,
  private val treatingTeamRepository: TreatingTeamRepository,
  private val admissionBillingLinkRepository: AdmissionBillingLinkRepository,
  private val admissionEstimateRepository: AdmissionEstimateRepository,
  private val roomRepository: RoomRepository,
  private val userProfileRepository: UserProfileRepository,
  private val userAccountRepository: UserAccountRepository,
  private val documentNumbering: DocumentNumbering,
  private val objectMapper: ObjectMapper,
) {
  @Transactional
  fun applyAdmissionSetup(
    admission: Admission,
    dto: AdmissionCreateDto,
    actorId: UUID,
    principal: SquamedPrincipal?,
  ) {
    val admissionId = admission.id ?: throw IllegalStateException("ADMISSION_ID_MISSING")
    if (dto.admissionConsentSigned == true || !dto.admissionConsentByName.isNullOrBlank() || !dto.admissionConsentWitness.isNullOrBlank()) {
      val signed = dto.admissionConsentSigned == true
      if (signed) {
        val signedAt = admission.admissionConsentAt ?: Instant.now()
        admission.admissionConsentSigned = true
        admission.admissionConsentAt = signedAt
        admission.admissionConsentByName = dto.admissionConsentByName?.trim()?.ifBlank { null }
        admissionConsentRepository.save(
          AdmissionConsent(
            hospitalId = admission.hospitalId,
            admissionId = admissionId,
            patientId = admission.patientId,
            consentType = "admission",
            language = dto.admissionConsentLanguage?.trim()?.ifBlank { null } ?: "en",
            signedByName = admission.admissionConsentByName,
            relationship = dto.admissionConsentRelationship?.trim()?.ifBlank { null },
            witnessName = dto.admissionConsentWitness?.trim()?.ifBlank { null },
            signedAt = signedAt,
          ).also { it.createdBy = actorId },
        )
      }
    }
    val admitting = admission.admittingConsultantId ?: admission.attendingDoctorId
    val treating = admission.treatingConsultantId ?: admitting
    if (admitting != null) ensureTeamMember(admission, admitting, "ADMITTING_CONSULTANT", null, null, actorId)
    if (treating != null) ensureTeamMember(admission, treating, "TREATING_CONSULTANT", null, null, actorId)
    if (admission.creditLimit.signum() > 0 || admission.payerType == "credit") {
      val credit = upsertCreditPatient(admission.hospitalId, admission.patientId, admission.creditLimit, "ACTIVE", null, actorId)
      if (
        admission.payerType == "credit" &&
        admission.estimatedCost.signum() > 0 &&
        credit.creditLimit.signum() > 0 &&
        admission.estimatedCost > credit.creditLimit
      ) {
        throw IllegalArgumentException("CREDIT_LIMIT_EXCEEDED")
      }
    }
    if (dto.packageId != null || !dto.packageCode.isNullOrBlank() || dto.packageVersionId != null) {
      selectPackage(
        admission = admission,
        packageId = dto.packageId,
        packageCode = dto.packageCode,
        packageVersionId = dto.packageVersionId,
        packageDays = dto.packageDays,
        roomCategory = dto.roomCategory,
        allowedRoomCategories = dto.allowedRoomCategories,
        notes = null,
        actorId = actorId,
        postCharge = true,
      )
    }
    val advance = dto.advanceDeposit ?: BigDecimal.ZERO
    if (advance.signum() > 0) {
      admission.advanceDeposit = BigDecimal.ZERO
      recordDeposit(
        admission = admission,
        amount = advance,
        method = dto.advanceDepositMethod ?: "cash",
        reference = dto.advanceDepositReference,
        notes = "Advance deposit at admission",
        actorId = actorId,
        principal = principal,
      )
    }
    val pkg = activePackage(admissionId)
    val roomTariff = admission.roomId?.let { roomRepository.findById(it).orElse(null)?.tariffPerDay } ?: BigDecimal.ZERO
    val packageAmount = pkg?.packagePrice ?: BigDecimal.ZERO
    val roomDays = pkg?.packageDays?.takeIf { it > 0 } ?: 1
    val roomAmount = roomTariff.multiply(BigDecimal.valueOf(roomDays.toLong()))
    val estimated = admission.estimatedCost
    if (estimated.signum() > 0 || packageAmount.signum() > 0 || roomAmount.signum() > 0) {
      val total = if (estimated.signum() > 0) estimated else packageAmount.add(roomAmount)
      val other = (total.subtract(packageAmount).subtract(roomAmount)).coerceAtLeast(BigDecimal.ZERO)
      generateEstimate(admission, packageAmount, roomAmount, BigDecimal.ZERO, other, total, "Estimate at admission", actorId, principal, 7)
    }
    admissionRepository.save(admission)
  }

  @Transactional
  fun selectPackage(
    admission: Admission,
    packageId: UUID?,
    packageCode: String?,
    packageVersionId: UUID?,
    packageDays: Int?,
    roomCategory: String?,
    allowedRoomCategories: String?,
    notes: String?,
    actorId: UUID,
    postCharge: Boolean,
  ): AdmissionPackageLink {
    val admissionId = admission.id ?: throw IllegalStateException("ADMISSION_ID_MISSING")
    val pkg =
      when {
        packageId != null -> {
          billingPackageRepository.findById(packageId).orElseThrow { IllegalArgumentException("PACKAGE_NOT_FOUND") }
        }

        !packageCode.isNullOrBlank() -> {
          billingPackageRepository.findByCode(packageCode.trim()) ?: throw IllegalArgumentException("PACKAGE_NOT_FOUND")
        }

        packageVersionId != null -> {
          val version = packageVersionRepository.findById(packageVersionId).orElseThrow { IllegalArgumentException("PACKAGE_VERSION_NOT_FOUND") }
          billingPackageRepository.findById(version.packageId).orElseThrow { IllegalArgumentException("PACKAGE_NOT_FOUND") }
        }

        else -> {
          throw IllegalArgumentException("PACKAGE_REQUIRED")
        }
      }
    if (!pkg.isActive) throw IllegalArgumentException("PACKAGE_INACTIVE")
    if (pkg.hospitalId != null && pkg.hospitalId != admission.hospitalId) throw IllegalArgumentException("PACKAGE_NOT_FOUND")
    val inclusionTokens =
      com.squamed.core.billing.service.PackageBillingRules
        .normalizeList(pkg.inclusions)
    val exclusionTokens =
      com.squamed.core.billing.service.PackageBillingRules
        .normalizeList(pkg.exclusions)
    if (inclusionTokens.any { it in exclusionTokens }) throw IllegalArgumentException("PACKAGE_INCLUSION_EXCLUSION_CONFLICT")
    val pkgId = pkg.id ?: throw IllegalStateException("PACKAGE_ID_MISSING")
    val versions = packageVersionRepository.findByPackageIdOrderByPackageVersionDesc(pkgId)
    val version =
      if (packageVersionId != null) {
        packageVersionRepository.findById(packageVersionId).orElseThrow { IllegalArgumentException("PACKAGE_VERSION_NOT_FOUND") }.also {
          if (it.packageId != pkgId) throw IllegalArgumentException("PACKAGE_VERSION_MISMATCH")
          if (!it.isActive) throw IllegalArgumentException("PACKAGE_VERSION_INACTIVE")
        }
      } else {
        versions.firstOrNull { it.isActive } ?: throw IllegalArgumentException("PACKAGE_VERSION_NOT_FOUND")
      }
    val days =
      packageDays
        ?: Regex("(\\d+)\\s*day", RegexOption.IGNORE_CASE)
          .find(pkg.name)
          ?.groupValues
          ?.getOrNull(1)
          ?.toIntOrNull()
        ?: Regex("(\\d+)\\s*day", RegexOption.IGNORE_CASE)
          .find(pkg.code)
          ?.groupValues
          ?.getOrNull(1)
          ?.toIntOrNull()
        ?: 0
    if (days < 0) throw IllegalArgumentException("PACKAGE_DAYS_INVALID")
    val normalizedAllowed =
      allowedRoomCategories
        ?.trim()
        ?.lowercase()
        ?.split(",")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.joinToString(",")
        ?.ifBlank { null }
    val selectedRoom = roomCategory?.trim()?.lowercase()?.ifBlank { null } ?: admission.roomCategory?.trim()?.lowercase()
    if (!normalizedAllowed.isNullOrBlank() && !selectedRoom.isNullOrBlank() && selectedRoom !in normalizedAllowed.split(",")) {
      throw IllegalArgumentException("PACKAGE_ROOM_CATEGORY_MISMATCH")
    }
    admissionPackageRepository.findByAdmissionIdOrderBySelectedAtDesc(admissionId).filter { it.status == "ACTIVE" }.forEach {
      it.status = "CLOSED"
      it.updatedBy = actorId
      admissionPackageRepository.save(it)
    }
    val saved =
      admissionPackageRepository.save(
        AdmissionPackageLink(
          hospitalId = admission.hospitalId,
          admissionId = admissionId,
          packageId = pkgId,
          packageVersionId = version.id,
          packageCode = pkg.code,
          packageName = pkg.name,
          packageType = pkg.packageType,
          scheme = pkg.scheme,
          packagePrice = version.priceInr,
          packageDays = days,
          inclusions = pkg.inclusions,
          exclusions = pkg.exclusions,
          roomCategory = selectedRoom,
          allowedRoomCategories = normalizedAllowed,
          status = "ACTIVE",
          selectedBy = actorId,
          selectedAt = Instant.now(),
          notes = notes?.trim()?.ifBlank { null },
        ).also { it.createdBy = actorId },
      )
    admission.packageId = pkgId
    admission.packageVersionId = version.id
    admission.packageCode = pkg.code
    if (selectedRoom != null) admission.roomCategory = selectedRoom
    admission.updatedBy = actorId
    admissionRepository.save(admission)
    if (postCharge && saved.packagePrice.signum() > 0) postPackageCharge(admission, saved, version.id, versions.firstOrNull { it.isActive }?.id, actorId)
    return saved
  }

  private fun postPackageCharge(
    admission: Admission,
    link: AdmissionPackageLink,
    versionId: UUID?,
    latestActiveVersionId: UUID?,
    actorId: UUID,
  ) {
    val admissionId = admission.id ?: return
    val sourceId = UUID.nameUUIDFromBytes("package-charge:$admissionId:$versionId".toByteArray())
    val existing = chargeRepository.findBySourceEventId(sourceId)
    val chargeId =
      existing?.id
        ?: billingService
          .postCharge(
            PostChargeDto(
              patientId = admission.patientId,
              hospitalId = admission.hospitalId,
              admissionId = admissionId,
              chargeCode = "PACKAGE-${link.packageCode}",
              chargeName = "Package: ${link.packageName}",
              category = "package",
              quantity = 1,
              unitPriceInr = link.packagePrice,
              reason = "Admission package ${link.packageCode}",
              packageCode = if (latestActiveVersionId == versionId) link.packageCode else null,
              sourceEventId = sourceId,
            ),
            actorId,
            admission.hospitalId,
          ).id
        ?: throw IllegalStateException("CHARGE_ID_MISSING")
    if (admissionBillingLinkRepository.findByChargeId(chargeId).isEmpty()) {
      admissionBillingLinkRepository.save(
        AdmissionBillingLink(
          hospitalId = admission.hospitalId,
          admissionId = admissionId,
          patientId = admission.patientId,
          chargeId = chargeId,
          packageVersionId = versionId,
          category = "package",
          description = "Package: ${link.packageName}",
          amount = link.packagePrice,
          includedInPackage = false,
          deviation = false,
        ).also { it.createdBy = actorId },
      )
    }
  }

  @Transactional
  fun recordDeposit(
    admission: Admission,
    amount: BigDecimal,
    method: String,
    reference: String?,
    notes: String?,
    actorId: UUID,
    principal: SquamedPrincipal?,
  ): AdmissionDepositLink {
    val admissionId = admission.id ?: throw IllegalStateException("ADMISSION_ID_MISSING")
    if (amount.signum() <= 0) throw IllegalArgumentException("DEPOSIT_AMOUNT_INVALID")
    val normalizedMethod = method.trim().lowercase().ifBlank { "cash" }
    val effectivePrincipal = principal ?: SquamedPrincipal(actorId, UUID(0, 0), admission.hospitalId, "admission")
    val deposit =
      billingService.takeDeposit(
        DepositRequestDto(
          patientId = admission.patientId,
          hospitalId = admission.hospitalId,
          amountInr = amount,
          method = normalizedMethod,
          reference = reference?.trim()?.ifBlank { null },
        ),
        effectivePrincipal,
        admission.hospitalId,
      )
    val sequence = documentNumbering.next(admission.hospitalId, "ADMISSION_DEPOSIT")
    val saved =
      admissionDepositRepository.save(
        AdmissionDepositLink(
          hospitalId = admission.hospitalId,
          admissionId = admissionId,
          patientId = admission.patientId,
          depositId = deposit.id,
          receiptNumber = "DR-" + String.format("%05d", sequence),
          amount = amount,
          method = normalizedMethod,
          reference = reference?.trim()?.ifBlank { null },
          status = "HELD",
          receivedBy = actorId,
          receivedAt = deposit.receivedAt,
          notes = notes?.trim()?.ifBlank { null },
        ).also { it.createdBy = actorId },
      )
    admission.advanceDeposit = admission.advanceDeposit.add(amount)
    admission.updatedBy = actorId
    admissionRepository.save(admission)
    return saved
  }

  @Transactional
  fun upsertCreditPatient(
    hospitalId: UUID,
    patientId: UUID,
    creditLimit: BigDecimal?,
    status: String?,
    notes: String?,
    actorId: UUID,
  ): CreditPatient {
    if (creditLimit != null && creditLimit.signum() < 0) throw IllegalArgumentException("CREDIT_LIMIT_INVALID")
    val existing = creditPatientRepository.findByHospitalIdAndPatientId(hospitalId, patientId)
    val credit = existing ?: CreditPatient(hospitalId = hospitalId, patientId = patientId).also { it.createdBy = actorId }
    if (creditLimit != null) credit.creditLimit = creditLimit
    if (status != null) {
      val normalized = status.trim().uppercase()
      if (normalized !in setOf("ACTIVE", "BLOCKED", "SUSPENDED", "CLOSED")) throw IllegalArgumentException("CREDIT_STATUS_INVALID")
      credit.status = normalized
    }
    if (notes != null) credit.notes = notes.trim().ifBlank { null }
    credit.updatedBy = actorId
    if (credit.approvedBy == null) {
      credit.approvedBy = actorId
      credit.approvedAt = Instant.now()
    }
    return creditPatientRepository.save(credit)
  }

  @Transactional
  fun recordCreditEntry(
    hospitalId: UUID,
    patientId: UUID,
    admissionId: UUID?,
    entryTypeRaw: String,
    amount: BigDecimal,
    reference: String?,
    note: String?,
    actorId: UUID,
    enforceLimit: Boolean = true,
  ): CreditLedgerEntry {
    if (amount.signum() <= 0) throw IllegalArgumentException("CREDIT_AMOUNT_INVALID")
    val entryType = entryTypeRaw.trim().uppercase()
    if (entryType !in setOf("CHARGE", "PAYMENT", "ADJUSTMENT", "REFUND")) throw IllegalArgumentException("CREDIT_ENTRY_TYPE_INVALID")
    val credit = creditPatientRepository.findByHospitalIdAndPatientId(hospitalId, patientId) ?: throw IllegalArgumentException("CREDIT_PATIENT_NOT_FOUND")
    if (entryType == "CHARGE" && credit.status != "ACTIVE") throw IllegalStateException("CREDIT_PATIENT_NOT_ACTIVE")
    val delta = if (entryType == "CHARGE") amount else amount.negate()
    val next = credit.outstanding.add(delta).coerceAtLeast(BigDecimal.ZERO)
    if (enforceLimit && entryType == "CHARGE") {
      if (credit.creditLimit.signum() <= 0) throw IllegalStateException("CREDIT_LIMIT_NOT_CONFIGURED")
      if (next > credit.creditLimit) throw IllegalStateException("CREDIT_LIMIT_EXCEEDED")
    }
    credit.outstanding = next
    credit.updatedBy = actorId
    creditPatientRepository.save(credit)
    return creditLedgerEntryRepository.save(
      CreditLedgerEntry(
        hospitalId = hospitalId,
        creditPatientId = credit.id ?: throw IllegalStateException("CREDIT_PATIENT_ID_MISSING"),
        patientId = patientId,
        admissionId = admissionId,
        entryType = entryType,
        amount = amount,
        balanceAfter = next,
        reference = reference?.trim()?.ifBlank { null },
        note = note?.trim()?.ifBlank { null },
        recordedBy = actorId,
        recordedAt = Instant.now(),
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun generateEstimate(
    admission: Admission,
    packageAmount: BigDecimal,
    roomAmount: BigDecimal,
    doctorAmount: BigDecimal,
    otherAmount: BigDecimal,
    total: BigDecimal,
    notes: String?,
    actorId: UUID,
    principal: SquamedPrincipal?,
    expiresInDays: Int = 7,
  ): AdmissionEstimate {
    val admissionId = admission.id ?: throw IllegalStateException("ADMISSION_ID_MISSING")
    val items =
      buildList {
        if (packageAmount.signum() > 0) add(EstimateItemDto(code = "PACKAGE", name = "Package charges", quantity = 1, unitPriceInr = packageAmount))
        if (roomAmount.signum() > 0) add(EstimateItemDto(code = "ROOM", name = "Room rent estimate", quantity = 1, unitPriceInr = roomAmount))
        if (doctorAmount.signum() > 0) add(EstimateItemDto(code = "DOCTOR", name = "Consultant visits", quantity = 1, unitPriceInr = doctorAmount))
        if (otherAmount.signum() > 0) add(EstimateItemDto(code = "OTHER", name = "Other estimated charges", quantity = 1, unitPriceInr = otherAmount))
      }
    if (items.isEmpty()) throw IllegalArgumentException("ESTIMATE_ITEMS_REQUIRED")
    val effectivePrincipal = principal ?: SquamedPrincipal(actorId, UUID(0, 0), admission.hospitalId, "admission")
    val estimate =
      billingService.createEstimate(
        EstimateRequestDto(
          patientId = admission.patientId,
          hospitalId = admission.hospitalId,
          items = items,
          expiresInDays = expiresInDays,
        ),
        effectivePrincipal,
        admission.hospitalId,
      )
    admission.estimatedCost = total
    admission.updatedBy = actorId
    admissionRepository.save(admission)
    return admissionEstimateRepository.save(
      AdmissionEstimate(
        hospitalId = admission.hospitalId,
        admissionId = admissionId,
        patientId = admission.patientId,
        estimateNumber = estimate.estimateNumber,
        packageAmount = packageAmount,
        roomAmount = roomAmount,
        doctorAmount = doctorAmount,
        otherAmount = otherAmount,
        total = total,
        itemsJson = objectMapper.writeValueAsString(items),
        notes = notes?.trim()?.ifBlank { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun ensureTeamMember(
    admission: Admission,
    doctorId: UUID,
    role: String,
    department: String?,
    referralFrom: String?,
    actorId: UUID,
  ): TreatingTeamMember {
    val admissionId = admission.id ?: throw IllegalStateException("ADMISSION_ID_MISSING")
    val existing = treatingTeamRepository.findFirstByAdmissionIdAndDoctorIdAndRoleAndActiveTrue(admissionId, doctorId, role)
    if (existing != null) return existing
    return treatingTeamRepository.save(
      TreatingTeamMember(
        hospitalId = admission.hospitalId,
        admissionId = admissionId,
        doctorId = doctorId,
        doctorName = doctorName(doctorId),
        role = role,
        department = department?.trim()?.ifBlank { null },
        referralFrom = referralFrom?.trim()?.ifBlank { null },
        referralReason = null,
        active = true,
        addedBy = actorId,
        addedAt = Instant.now(),
      ).also { it.createdBy = actorId },
    )
  }

  fun doctorName(doctorId: UUID?): String? {
    if (doctorId == null) return null
    return userProfileRepository.findByUserId(doctorId).orElse(null)?.effectiveDisplayName
      ?: userAccountRepository.findById(doctorId).orElse(null)?.email
  }

  fun activePackage(admissionId: UUID): AdmissionPackageLink? =
    admissionPackageRepository.findFirstByAdmissionIdAndStatusOrderBySelectedAtDesc(admissionId, "ACTIVE")
}
