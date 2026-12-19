package com.squamed.core.receptionqueue.service

import com.squamed.core.receptionqueue.api.OpdFeeQuoteDto
import com.squamed.core.receptionqueue.api.OpdFeeRuleCreateDto
import com.squamed.core.receptionqueue.api.OpdFeeRuleDto
import com.squamed.core.receptionqueue.domain.OpdFeeRule
import com.squamed.core.receptionqueue.domain.VisitRegistration
import com.squamed.core.receptionqueue.repository.OpdFeeRuleRepository
import com.squamed.core.receptionqueue.repository.VisitRegistrationRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import java.util.UUID

/** India OPD fee logic: new-case vs old-case/case-paper fee, department/doctor rules and follow-up waivers. */
@Service
class OpdFeeService(
  private val opdFeeRuleRepository: OpdFeeRuleRepository,
  private val visitRegistrationRepository: VisitRegistrationRepository,
) {
  companion object {
    val CASE_TYPES = setOf("new_case", "old_case", "follow_up")
    private const val DEFAULT_FREE_FOLLOW_UP_DAYS = 7
    private const val OLD_CASE_WINDOW_DAYS = 30
  }

  @Transactional(readOnly = true)
  fun list(hospitalId: UUID): List<OpdFeeRuleDto> =
    opdFeeRuleRepository.findByHospitalIdOrderByCaseTypeAscCreatedAtAsc(hospitalId).map { OpdFeeRuleDto.from(it) }

  @Transactional
  fun create(
    dto: OpdFeeRuleCreateDto,
    hospitalId: UUID,
    actorId: UUID?,
  ): OpdFeeRuleDto {
    val caseType = normalizeCaseType(dto.caseType ?: "new_case")
    val consultation = dto.consultationFeeInr ?: BigDecimal.ZERO
    val casePaper = dto.casePaperFeeInr ?: BigDecimal.ZERO
    validateFees(caseType, consultation, casePaper, dto.freeFollowUpDays)
    val rule =
      OpdFeeRule(
        hospitalId = hospitalId,
        departmentId = dto.departmentId,
        doctorId = dto.doctorId,
        caseType = caseType,
        consultationFeeInr = consultation,
        casePaperFeeInr = casePaper,
        freeFollowUpDays = dto.freeFollowUpDays,
        active = dto.active ?: true,
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    return OpdFeeRuleDto.from(opdFeeRuleRepository.save(rule))
  }

  @Transactional
  fun update(
    id: UUID,
    dto: OpdFeeRuleCreateDto,
    hospitalId: UUID,
    actorId: UUID?,
  ): OpdFeeRuleDto {
    val rule =
      opdFeeRuleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OPD_FEE_RULE_NOT_FOUND")
    val caseType = dto.caseType?.let { normalizeCaseType(it) } ?: rule.caseType
    val consultation = dto.consultationFeeInr ?: rule.consultationFeeInr
    val casePaper = dto.casePaperFeeInr ?: rule.casePaperFeeInr
    val freeDays = if (dto.freeFollowUpDays != null) dto.freeFollowUpDays else rule.freeFollowUpDays
    validateFees(caseType, consultation, casePaper, freeDays)
    rule.departmentId = dto.departmentId ?: rule.departmentId
    rule.doctorId = dto.doctorId ?: rule.doctorId
    rule.caseType = caseType
    rule.consultationFeeInr = consultation
    rule.casePaperFeeInr = casePaper
    rule.freeFollowUpDays = freeDays
    dto.active?.let { rule.active = it }
    rule.updatedBy = actorId
    return OpdFeeRuleDto.from(opdFeeRuleRepository.save(rule))
  }

  @Transactional
  fun deactivate(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): OpdFeeRuleDto {
    val rule =
      opdFeeRuleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OPD_FEE_RULE_NOT_FOUND")
    rule.active = false
    rule.updatedBy = actorId
    return OpdFeeRuleDto.from(opdFeeRuleRepository.save(rule))
  }

  @Transactional(readOnly = true)
  fun quote(
    patientId: UUID?,
    hospitalId: UUID,
    departmentId: UUID?,
    doctorId: UUID?,
    visitType: String?,
    requestedCaseType: String?,
    now: Instant = Instant.now(),
  ): OpdFeeQuoteDto {
    val priorVisit = patientId?.let { latestPriorVisit(hospitalId, it, departmentId, doctorId, now) }
    val requested = requestedCaseType?.trim()?.takeIf { it.isNotEmpty() }?.let { normalizeCaseType(it) }
    val normalizedVisitType = visitType?.trim()?.lowercase()?.replace("-", "_")
    val caseType =
      requested ?: when {
        normalizedVisitType == "follow_up" || normalizedVisitType == "followup" -> "follow_up"
        priorVisit != null && isWithin(priorVisit.createdAt, now, OLD_CASE_WINDOW_DAYS) -> "old_case"
        else -> "new_case"
      }
    val rule =
      findRule(hospitalId, departmentId, doctorId, caseType)
        ?: if (caseType != "new_case") findRule(hospitalId, departmentId, doctorId, "new_case") else null
    val freeDays = rule?.freeFollowUpDays ?: DEFAULT_FREE_FOLLOW_UP_DAYS
    val feeWaived =
      (caseType == "old_case" || caseType == "follow_up") &&
        freeDays > 0 &&
        priorVisit != null &&
        isWithin(priorVisit.createdAt, now, freeDays)
    val consultation = if (feeWaived) BigDecimal.ZERO else rule?.consultationFeeInr ?: BigDecimal.ZERO
    val casePaper = if (feeWaived) BigDecimal.ZERO else rule?.casePaperFeeInr ?: BigDecimal.ZERO
    val followUpOf = if (caseType == "old_case" || caseType == "follow_up") priorVisit?.id else null
    return OpdFeeQuoteDto(
      caseType = caseType,
      consultationFeeInr = consultation,
      casePaperFeeInr = casePaper,
      totalFeeInr = consultation.add(casePaper),
      feeWaived = feeWaived,
      freeFollowUpDays = freeDays,
      feeRuleId = rule?.id,
      followUpOf = followUpOf,
      priorVisitNumber = priorVisit?.visitNumber,
      priorVisitAt = priorVisit?.createdAt,
    )
  }

  private fun latestPriorVisit(
    hospitalId: UUID,
    patientId: UUID,
    departmentId: UUID?,
    doctorId: UUID?,
    now: Instant,
  ): VisitRegistration? =
    visitRegistrationRepository
      .findByPatientId(hospitalId, patientId)
      .asSequence()
      .filter { it.status != "cancelled" }
      .filter { departmentId == null || it.departmentId == null || it.departmentId == departmentId }
      .filter { doctorId == null || it.doctorId == null || it.doctorId == doctorId }
      .mapNotNull { visit ->
        val createdAt = visit.createdAt ?: return@mapNotNull null
        if (createdAt.isAfter(now)) return@mapNotNull null
        visit to createdAt
      }.maxByOrNull { it.second }
      ?.first

  private fun findRule(
    hospitalId: UUID,
    departmentId: UUID?,
    doctorId: UUID?,
    caseType: String,
  ): OpdFeeRule? =
    opdFeeRuleRepository
      .findByHospitalIdAndActiveTrue(hospitalId)
      .filter { it.caseType == caseType }
      .mapNotNull { rule ->
        val deptMatch = rule.departmentId == null || rule.departmentId == departmentId
        val doctorMatch = rule.doctorId == null || rule.doctorId == doctorId
        if (!deptMatch || !doctorMatch) return@mapNotNull null
        var score = 0
        if (rule.departmentId != null) score += 1
        if (rule.doctorId != null) score += 2
        rule to score
      }.sortedWith(compareByDescending<Pair<OpdFeeRule, Int>> { it.second }.thenByDescending { it.first.createdAt ?: Instant.EPOCH })
      .firstOrNull()
      ?.first

  private fun isWithin(
    createdAt: Instant?,
    now: Instant,
    days: Int,
  ): Boolean = createdAt != null && !createdAt.isBefore(now.minus(Duration.ofDays(days.toLong())))

  private fun normalizeCaseType(value: String): String {
    val normalized =
      value
        .trim()
        .lowercase()
        .replace("-", "_")
        .replace(" ", "_")
        .let {
          when (it) {
            "new", "new_case", "newcase" -> "new_case"
            "old", "old_case", "oldcase", "case_paper", "casepaper" -> "old_case"
            "follow_up", "followup", "follow" -> "follow_up"
            else -> it
          }
        }
    if (normalized !in CASE_TYPES) throw IllegalArgumentException("OPD_CASE_TYPE_INVALID")
    return normalized
  }

  private fun validateFees(
    caseType: String,
    consultation: BigDecimal,
    casePaper: BigDecimal,
    freeDays: Int?,
  ) {
    if (caseType !in CASE_TYPES) throw IllegalArgumentException("OPD_CASE_TYPE_INVALID")
    if (consultation < BigDecimal.ZERO || casePaper < BigDecimal.ZERO) {
      throw IllegalArgumentException("OPD_FEE_NEGATIVE")
    }
    if (freeDays != null && freeDays < 0) throw IllegalArgumentException("OPD_FREE_FOLLOW_UP_DAYS_INVALID")
  }
}
