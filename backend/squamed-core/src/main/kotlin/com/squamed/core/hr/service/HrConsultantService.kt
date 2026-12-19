package com.squamed.core.hr.service

import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.hr.api.ConsultantOnboardingItemView
import com.squamed.core.hr.api.ConsultantOnboardingUpdateDto
import com.squamed.core.hr.api.ConsultantPayoutCreateDto
import com.squamed.core.hr.api.ConsultantPayoutStatementView
import com.squamed.core.hr.api.ConsultantPayoutView
import com.squamed.core.hr.api.ConsultantSessionDto
import com.squamed.core.hr.api.ConsultantSessionView
import com.squamed.core.hr.api.ConsultantUpsertDto
import com.squamed.core.hr.api.ConsultantView
import com.squamed.core.hr.domain.Consultant
import com.squamed.core.hr.domain.ConsultantOnboardingItem
import com.squamed.core.hr.domain.ConsultantPayout
import com.squamed.core.hr.domain.ConsultantSession
import com.squamed.core.hr.repository.ConsultantOnboardingItemRepository
import com.squamed.core.hr.repository.ConsultantPayoutRepository
import com.squamed.core.hr.repository.ConsultantRepository
import com.squamed.core.hr.repository.ConsultantSessionRepository
import com.squamed.core.masterdata.repository.EmployeeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class HrConsultantService(
  private val consultantRepository: ConsultantRepository,
  private val sessionRepository: ConsultantSessionRepository,
  private val onboardingRepository: ConsultantOnboardingItemRepository,
  private val payoutRepository: ConsultantPayoutRepository,
  private val employeeRepository: EmployeeRepository,
  private val hospitalRepository: HospitalRepository,
) {
  private val defaultOnboarding =
    listOf(
      "LICENSE_VERIFICATION" to "Council registration / licence verification",
      "DEGREE_VERIFICATION" to "Qualification and degree verification",
      "INDEMNITY_INSURANCE" to "Professional indemnity insurance certificate",
      "NABH_ORIENTATION" to "NABH / hospital orientation",
      "IT_ACCESS" to "EMR / IT access and confidentiality undertaking",
      "CREDENTIALING_COMMITTEE" to "Credentialing committee approval",
    )

  private fun requireConsultant(
    hospitalId: UUID,
    id: UUID,
  ): Consultant = consultantRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("CONSULTANT_NOT_FOUND")

  private fun onboardingViews(
    hospitalId: UUID,
    consultantId: UUID,
  ): List<ConsultantOnboardingItemView> =
    onboardingRepository.findByHospitalIdAndConsultantIdOrderByItemCodeAsc(hospitalId, consultantId).map(ConsultantOnboardingItemView::from)

  private fun view(consultant: Consultant): ConsultantView = ConsultantView.from(consultant, onboardingViews(consultant.hospitalId, consultant.id!!))

  private fun validatePercent(
    name: String,
    value: BigDecimal?,
  ) {
    if (value != null && (value.signum() < 0 || value > BigDecimal("100"))) throw IllegalArgumentException("${name}_INVALID")
  }

  @Transactional(readOnly = true)
  fun list(hospitalId: UUID): List<ConsultantView> = consultantRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map(::view)

  @Transactional(readOnly = true)
  fun get(
    id: UUID,
    hospitalId: UUID,
  ): ConsultantView = view(requireConsultant(hospitalId, id))

  @Transactional
  fun create(
    hospitalId: UUID,
    dto: ConsultantUpsertDto,
    actorId: UUID?,
  ): ConsultantView {
    val name = dto.doctorName?.trim()?.takeIf { it.isNotEmpty() } ?: throw IllegalArgumentException("CONSULTANT_NAME_REQUIRED")
    val employee = dto.employeeId?.let { employeeRepository.findById(it).orElseThrow { IllegalArgumentException("EMPLOYEE_NOT_FOUND") } }
    if (employee != null && employee.hospitalId != hospitalId) throw IllegalArgumentException("EMPLOYEE_HOSPITAL_MISMATCH")
    validatePercent("SHARE_PCT", dto.consultationSharePct)
    validatePercent("TDS_PCT", dto.tdsPct)
    if (dto.sessionFee != null && dto.sessionFee.signum() < 0) throw IllegalArgumentException("SESSION_FEE_INVALID")
    val contractStart = dto.contractStart
    val contractEnd = dto.contractEnd
    if (contractStart != null && contractEnd != null && contractEnd.isBefore(contractStart)) {
      throw IllegalArgumentException("CONTRACT_DATES_INVALID")
    }
    val consultant =
      Consultant(
        hospitalId = hospitalId,
        employeeId = dto.employeeId,
        userId = dto.userId ?: employee?.userId,
        doctorName = name,
        registrationNumber = dto.registrationNumber?.trim()?.ifEmpty { null } ?: employee?.licenseNumber,
        qualification = dto.qualification?.trim()?.ifEmpty { null } ?: employee?.qualification,
        specialty = dto.specialty?.trim()?.ifEmpty { null },
        department = dto.department?.trim()?.ifEmpty { null } ?: employee?.department,
        departmentId = dto.departmentId,
        consultantType =
          dto.consultantType
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "VISITING",
        opdDays = dto.opdDays?.trim()?.ifEmpty { null },
        sessionsPerWeek = (dto.sessionsPerWeek ?: 2).coerceAtLeast(1),
        sessionFee = HrStatutoryMath.scale2(dto.sessionFee ?: BigDecimal.ZERO),
        consultationSharePct = HrStatutoryMath.scale2(dto.consultationSharePct ?: BigDecimal.ZERO),
        tdsPct = HrStatutoryMath.scale2(dto.tdsPct ?: BigDecimal("10.00")),
        tdsSection =
          dto.tdsSection
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "194J",
        billingServiceCode = dto.billingServiceCode?.trim()?.ifEmpty { null },
        scheduleTemplateId = dto.scheduleTemplateId,
        schedulingVisitingConsultantId = dto.schedulingVisitingConsultantId,
        contractRef = dto.contractRef?.trim()?.ifEmpty { null },
        contractStart = dto.contractStart,
        contractEnd = dto.contractEnd,
        onboardingStatus = "PENDING",
        pan =
          dto.pan
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null },
        bankAccountNumber = dto.bankAccountNumber?.trim()?.ifEmpty { null },
        bankIfsc =
          dto.bankIfsc
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null },
        bankName = dto.bankName?.trim()?.ifEmpty { null },
        phone = dto.phone?.trim()?.ifEmpty { null } ?: employee?.phone,
        email = dto.email?.trim()?.ifEmpty { null } ?: employee?.email,
        status =
          dto.status
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "ACTIVE",
        notes = dto.notes,
      ).also { it.createdBy = actorId }
    val saved = consultantRepository.save(consultant)
    defaultOnboarding.forEach { (code, title) ->
      if (onboardingRepository.findByHospitalIdAndConsultantIdAndItemCode(hospitalId, saved.id!!, code) == null) {
        onboardingRepository.save(
          ConsultantOnboardingItem(
            hospitalId = hospitalId,
            consultantId = saved.id!!,
            itemCode = code,
            itemName = title,
            dueOn = saved.contractStart?.plusDays(7),
          ).also { it.createdBy = actorId },
        )
      }
    }
    return view(saved)
  }

  @Transactional
  fun update(
    id: UUID,
    hospitalId: UUID,
    dto: ConsultantUpsertDto,
    actorId: UUID?,
  ): ConsultantView {
    val c = requireConsultant(hospitalId, id)
    validatePercent("SHARE_PCT", dto.consultationSharePct)
    validatePercent("TDS_PCT", dto.tdsPct)
    if (dto.sessionFee != null && dto.sessionFee.signum() < 0) throw IllegalArgumentException("SESSION_FEE_INVALID")
    if (dto.employeeId != null) {
      val employee = employeeRepository.findById(dto.employeeId).orElseThrow { IllegalArgumentException("EMPLOYEE_NOT_FOUND") }
      if (employee.hospitalId != hospitalId) throw IllegalArgumentException("EMPLOYEE_HOSPITAL_MISMATCH")
      c.employeeId = dto.employeeId
      if (c.userId == null) c.userId = employee.userId
    }
    dto.userId?.let { c.userId = it }
    dto.doctorName
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
      ?.let { c.doctorName = it }
    dto.registrationNumber?.let { c.registrationNumber = it.trim().ifEmpty { null } }
    dto.qualification?.let { c.qualification = it.trim().ifEmpty { null } }
    dto.specialty?.let { c.specialty = it.trim().ifEmpty { null } }
    dto.department?.let { c.department = it.trim().ifEmpty { null } }
    dto.departmentId?.let { c.departmentId = it }
    dto.consultantType
      ?.trim()
      ?.uppercase()
      ?.takeIf { it.isNotEmpty() }
      ?.let { c.consultantType = it }
    dto.opdDays?.let { c.opdDays = it.trim().ifEmpty { null } }
    dto.sessionsPerWeek?.let { c.sessionsPerWeek = it.coerceAtLeast(1) }
    dto.sessionFee?.let { c.sessionFee = HrStatutoryMath.scale2(it) }
    dto.consultationSharePct?.let { c.consultationSharePct = HrStatutoryMath.scale2(it) }
    dto.tdsPct?.let { c.tdsPct = HrStatutoryMath.scale2(it) }
    dto.tdsSection
      ?.trim()
      ?.uppercase()
      ?.takeIf { it.isNotEmpty() }
      ?.let { c.tdsSection = it }
    dto.billingServiceCode?.let { c.billingServiceCode = it.trim().ifEmpty { null } }
    dto.scheduleTemplateId?.let { c.scheduleTemplateId = it }
    dto.schedulingVisitingConsultantId?.let { c.schedulingVisitingConsultantId = it }
    dto.contractRef?.let { c.contractRef = it.trim().ifEmpty { null } }
    dto.contractStart?.let { c.contractStart = it }
    dto.contractEnd?.let { c.contractEnd = it }
    val start = c.contractStart
    val end = c.contractEnd
    if (start != null && end != null && end.isBefore(start)) {
      throw IllegalArgumentException("CONTRACT_DATES_INVALID")
    }
    dto.pan?.let { c.pan = it.trim().uppercase().ifEmpty { null } }
    dto.bankAccountNumber?.let { c.bankAccountNumber = it.trim().ifEmpty { null } }
    dto.bankIfsc?.let { c.bankIfsc = it.trim().uppercase().ifEmpty { null } }
    dto.bankName?.let { c.bankName = it.trim().ifEmpty { null } }
    dto.phone?.let { c.phone = it.trim().ifEmpty { null } }
    dto.email?.let { c.email = it.trim().ifEmpty { null } }
    dto.status
      ?.trim()
      ?.uppercase()
      ?.takeIf { it.isNotEmpty() }
      ?.let { c.status = it }
    dto.notes?.let { c.notes = it }
    c.updatedBy = actorId
    return view(consultantRepository.save(c))
  }

  @Transactional(readOnly = true)
  fun sessions(
    consultantId: UUID,
    hospitalId: UUID,
    from: LocalDate?,
    to: LocalDate?,
  ): List<ConsultantSessionView> {
    requireConsultant(hospitalId, consultantId)
    val rows =
      if (from != null && to != null) {
        if (to.isBefore(from)) throw IllegalArgumentException("SESSION_RANGE_INVALID")
        sessionRepository.findByHospitalIdAndConsultantIdAndSessionDateBetweenOrderBySessionDateAscStartTimeAsc(
          hospitalId,
          consultantId,
          from,
          to,
        )
      } else {
        sessionRepository.findByHospitalIdAndConsultantIdOrderBySessionDateDescStartTimeDesc(hospitalId, consultantId)
      }
    return rows.map(ConsultantSessionView::from)
  }

  @Transactional
  fun createSession(
    consultantId: UUID,
    hospitalId: UUID,
    dto: ConsultantSessionDto,
    actorId: UUID?,
  ): ConsultantSessionView {
    val consultant = requireConsultant(hospitalId, consultantId)
    if (!dto.endTime.isAfter(dto.startTime)) throw IllegalArgumentException("SESSION_TIME_INVALID")
    if ((dto.tokenCap ?: 30) <= 0) throw IllegalArgumentException("SESSION_TOKEN_CAP_INVALID")
    val saved =
      sessionRepository.save(
        ConsultantSession(
          hospitalId = hospitalId,
          consultantId = consultantId,
          scheduleTemplateId = dto.scheduleTemplateId ?: consultant.scheduleTemplateId,
          opdSessionId = dto.opdSessionId,
          departmentId = dto.departmentId ?: consultant.departmentId,
          sessionDate = dto.sessionDate,
          weekday = dto.sessionDate.dayOfWeek.value,
          startTime = dto.startTime,
          endTime = dto.endTime,
          sessionType =
            dto.sessionType
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "OPD",
          room = dto.room?.trim()?.ifEmpty { null },
          tokenCap = dto.tokenCap ?: 30,
          feeAmount = HrStatutoryMath.scale2(dto.feeAmount ?: consultant.sessionFee),
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return ConsultantSessionView.from(saved)
  }

  @Transactional
  fun updateSessionStatus(
    sessionId: UUID,
    hospitalId: UUID,
    status: String,
    actorId: UUID?,
  ): ConsultantSessionView {
    val session = sessionRepository.findByIdAndHospitalId(sessionId, hospitalId) ?: throw IllegalArgumentException("CONSULTANT_SESSION_NOT_FOUND")
    val next = status.trim().uppercase()
    if (next !in setOf("SCHEDULED", "COMPLETED", "CANCELLED")) throw IllegalArgumentException("CONSULTANT_SESSION_STATUS_INVALID")
    session.status = next
    session.updatedBy = actorId
    return ConsultantSessionView.from(sessionRepository.save(session))
  }

  @Transactional
  fun updateOnboardingItem(
    consultantId: UUID,
    itemId: UUID,
    hospitalId: UUID,
    dto: ConsultantOnboardingUpdateDto,
    actorId: UUID?,
  ): ConsultantView {
    val consultant = requireConsultant(hospitalId, consultantId)
    val item =
      onboardingRepository.findByIdAndHospitalId(itemId, hospitalId)?.takeIf { it.consultantId == consultantId }
        ?: throw IllegalArgumentException("ONBOARDING_ITEM_NOT_FOUND")
    dto.status?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.let { status ->
      if (status !in setOf("PENDING", "IN_PROGRESS", "COMPLETED")) throw IllegalArgumentException("ONBOARDING_STATUS_INVALID")
      item.status = status
      if (status == "COMPLETED") {
        item.completedOn = LocalDate.now()
        item.verifiedBy = actorId
      } else {
        item.completedOn = null
        item.verifiedBy = null
      }
    }
    dto.documentRef?.let { item.documentRef = it.trim().ifEmpty { null } }
    dto.notes?.let { item.notes = it }
    item.updatedBy = actorId
    onboardingRepository.save(item)
    val items = onboardingRepository.findByHospitalIdAndConsultantIdOrderByItemCodeAsc(hospitalId, consultantId)
    val mandatory = items.filter { it.mandatory }
    consultant.onboardingStatus =
      when {
        mandatory.isNotEmpty() && mandatory.all { it.status == "COMPLETED" } -> "COMPLETE"
        items.any { it.status != "PENDING" } -> "IN_PROGRESS"
        else -> "PENDING"
      }
    consultant.updatedBy = actorId
    return view(consultantRepository.save(consultant))
  }

  @Transactional(readOnly = true)
  fun payouts(
    hospitalId: UUID,
    consultantId: UUID?,
  ): List<ConsultantPayoutView> {
    val consultants = consultantRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).associateBy { it.id }
    val rows =
      if (consultantId != null) {
        payoutRepository.findByHospitalIdAndConsultantIdOrderByPeriodStartDesc(hospitalId, consultantId)
      } else {
        payoutRepository.findByHospitalIdOrderByPeriodStartDesc(hospitalId)
      }
    return rows.map { payout -> ConsultantPayoutView.from(payout, consultants[payout.consultantId]?.doctorName) }
  }

  @Transactional
  fun createPayout(
    consultantId: UUID,
    hospitalId: UUID,
    dto: ConsultantPayoutCreateDto,
    actorId: UUID?,
  ): ConsultantPayoutView {
    val consultant = requireConsultant(hospitalId, consultantId)
    if (dto.periodEnd.isBefore(dto.periodStart)) throw IllegalArgumentException("PAYOUT_PERIOD_INVALID")
    if ((dto.consultationGross ?: BigDecimal.ZERO).signum() < 0) throw IllegalArgumentException("CONSULTATION_GROSS_INVALID")
    if ((dto.otherDeductions ?: BigDecimal.ZERO).signum() < 0) throw IllegalArgumentException("OTHER_DEDUCTIONS_INVALID")
    val sessions =
      sessionRepository
        .findByHospitalIdAndConsultantIdAndSessionDateBetweenOrderBySessionDateAscStartTimeAsc(
          hospitalId,
          consultantId,
          dto.periodStart,
          dto.periodEnd,
        ).filter { it.status != "CANCELLED" }
    val count = dto.sessionsCount ?: sessions.size
    if (count < 0) throw IllegalArgumentException("SESSIONS_COUNT_INVALID")
    val sessionFeeTotal =
      if (sessions.isNotEmpty() && dto.sessionsCount == null) {
        HrStatutoryMath.scale2(sessions.fold(BigDecimal.ZERO) { acc, session -> acc.add(session.feeAmount) })
      } else {
        HrStatutoryMath.scale2(consultant.sessionFee.multiply(BigDecimal.valueOf(count.toLong())))
      }
    val consultationGross = HrStatutoryMath.scale2(dto.consultationGross ?: BigDecimal.ZERO)
    val shareAmount =
      HrStatutoryMath.scale2(
        consultationGross.multiply(consultant.consultationSharePct).divide(BigDecimal("100"), 4, java.math.RoundingMode.HALF_UP),
      )
    val professionalFees = HrStatutoryMath.scale2(sessionFeeTotal.add(shareAmount))
    val tdsRate = if (consultant.pan.isNullOrBlank()) BigDecimal("20.00") else consultant.tdsPct
    val tdsAmount = HrStatutoryMath.tds194j(professionalFees, consultant.pan, consultant.tdsPct)
    val other = HrStatutoryMath.scale2(dto.otherDeductions ?: BigDecimal.ZERO)
    val net = HrStatutoryMath.scale2(professionalFees.subtract(tdsAmount).subtract(other))
    val saved =
      payoutRepository.save(
        ConsultantPayout(
          hospitalId = hospitalId,
          consultantId = consultantId,
          periodStart = dto.periodStart,
          periodEnd = dto.periodEnd,
          sessionsCount = count,
          sessionFeeTotal = sessionFeeTotal,
          consultationGross = consultationGross,
          consultationShareAmount = shareAmount,
          tdsSection = consultant.tdsSection,
          tdsRate = tdsRate,
          tdsAmount = tdsAmount,
          otherDeductions = other,
          netPayout = net,
          invoiceRef = dto.invoiceRef?.trim()?.ifEmpty { null },
          billingRef = dto.billingRef,
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return ConsultantPayoutView.from(saved, consultant.doctorName)
  }

  @Transactional
  fun approvePayout(
    payoutId: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): ConsultantPayoutView {
    val payout = payoutRepository.findByIdAndHospitalId(payoutId, hospitalId) ?: throw IllegalArgumentException("PAYOUT_NOT_FOUND")
    if (payout.status != "DRAFT") throw IllegalStateException("PAYOUT_NOT_DRAFT")
    payout.status = "APPROVED"
    payout.approvedBy = actorId
    payout.approvedAt = Instant.now()
    payout.updatedBy = actorId
    val consultant = consultantRepository.findByIdAndHospitalId(payout.consultantId, hospitalId)
    return ConsultantPayoutView.from(payoutRepository.save(payout), consultant?.doctorName)
  }

  @Transactional
  fun payPayout(
    payoutId: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): ConsultantPayoutView {
    val payout = payoutRepository.findByIdAndHospitalId(payoutId, hospitalId) ?: throw IllegalArgumentException("PAYOUT_NOT_FOUND")
    if (payout.status != "APPROVED") throw IllegalStateException("PAYOUT_NOT_APPROVED")
    payout.status = "PAID"
    payout.paidAt = Instant.now()
    payout.updatedBy = actorId
    val consultant = consultantRepository.findByIdAndHospitalId(payout.consultantId, hospitalId)
    return ConsultantPayoutView.from(payoutRepository.save(payout), consultant?.doctorName)
  }

  @Transactional(readOnly = true)
  fun payoutStatement(
    payoutId: UUID,
    hospitalId: UUID,
  ): ConsultantPayoutStatementView {
    val payout = payoutRepository.findByIdAndHospitalId(payoutId, hospitalId) ?: throw IllegalArgumentException("PAYOUT_NOT_FOUND")
    val consultant = requireConsultant(hospitalId, payout.consultantId)
    val sessions =
      sessionRepository
        .findByHospitalIdAndConsultantIdAndSessionDateBetweenOrderBySessionDateAscStartTimeAsc(
          hospitalId,
          consultant.id!!,
          payout.periodStart,
          payout.periodEnd,
        ).map(ConsultantSessionView::from)
    val hospitalName = hospitalRepository.findById(hospitalId).orElse(null)?.name
    return ConsultantPayoutStatementView(
      hospitalName = hospitalName,
      payout = ConsultantPayoutView.from(payout, consultant.doctorName),
      consultant = view(consultant),
      sessions = sessions,
    )
  }
}
