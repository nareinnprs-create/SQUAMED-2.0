package com.squamed.core.statutory.service

import com.squamed.core.insurance.repository.ClaimRepository
import com.squamed.core.laboratory.repository.CriticalResultRepository
import com.squamed.core.pharmacy.repository.DispensationRepository
import com.squamed.core.pharmacy.repository.PharmacyStockRepository
import com.squamed.core.statutory.api.BirthCreateDto
import com.squamed.core.statutory.api.BirthView
import com.squamed.core.statutory.api.BmwCreateDto
import com.squamed.core.statutory.api.BmwView
import com.squamed.core.statutory.api.DeathCreateDto
import com.squamed.core.statutory.api.DeathView
import com.squamed.core.statutory.api.IdspCreateDto
import com.squamed.core.statutory.api.IdspView
import com.squamed.core.statutory.api.MlcCreateDto
import com.squamed.core.statutory.api.MlcView
import com.squamed.core.statutory.api.ScheduleHRegisterRow
import com.squamed.core.statutory.api.StatutoryIndicator
import com.squamed.core.statutory.domain.BirthRegister
import com.squamed.core.statutory.domain.BmwLog
import com.squamed.core.statutory.domain.DeathRegister
import com.squamed.core.statutory.domain.IdspNotification
import com.squamed.core.statutory.domain.MlcCase
import com.squamed.core.statutory.repository.BirthRegisterRepository
import com.squamed.core.statutory.repository.BmwLogRepository
import com.squamed.core.statutory.repository.DeathRegisterRepository
import com.squamed.core.statutory.repository.IdspNotificationRepository
import com.squamed.core.statutory.repository.MlcCaseRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

/**
 * H2.5: the registers an Indian hospital is legally required to keep. Each write names the patient it
 * concerns and the person who filed it; each read is tenant-scoped. Nothing here is inferred - a
 * register entry is a record of a human decision.
 */
@Service
class StatutoryService(
  private val mlcRepository: MlcCaseRepository,
  private val birthRepository: BirthRegisterRepository,
  private val deathRepository: DeathRegisterRepository,
  private val bmwRepository: BmwLogRepository,
  private val idspRepository: IdspNotificationRepository,
  private val dispensationRepository: DispensationRepository,
  private val stockRepository: PharmacyStockRepository,
  private val criticalResultRepository: CriticalResultRepository,
  private val claimRepository: ClaimRepository,
) {
  // --- MLC -------------------------------------------------------------------
  @Transactional
  fun fileMlc(
    hospitalId: UUID,
    dto: MlcCreateDto,
    actorId: UUID?,
  ): MlcView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("MLC_PATIENT_REQUIRED")
    val saved =
      mlcRepository.save(
        MlcCase(
          hospitalId = hospitalId,
          patientId = patientId,
          caseNumber =
            dto.caseNumber?.trim()?.ifEmpty { null } ?: "MLC-" +
              UUID
                .randomUUID()
                .toString()
                .take(8)
                .uppercase(),
          policeStation = dto.policeStation,
          firNumber = dto.firNumber,
          broughtBy = dto.broughtBy,
          injuryType = dto.injuryType,
          informedPoliceAt = dto.informedPoliceAt,
          notes = dto.notes,
          registeredBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return MlcView.from(saved)
  }

  @Transactional(readOnly = true)
  fun mlcCases(hospitalId: UUID?): List<MlcView> = mlcRepository.findAllForHospital(hospitalId).map(MlcView::from)

  // --- Birth -----------------------------------------------------------------
  @Transactional
  fun fileBirth(
    hospitalId: UUID,
    dto: BirthCreateDto,
    actorId: UUID?,
  ): BirthView {
    val motherId = dto.motherPatientId ?: throw IllegalArgumentException("BIRTH_MOTHER_REQUIRED")
    val saved =
      birthRepository.save(
        BirthRegister(
          hospitalId = hospitalId,
          motherPatientId = motherId,
          registrationNumber =
            dto.registrationNumber?.trim()?.ifEmpty { null } ?: "BR-" +
              UUID
                .randomUUID()
                .toString()
                .take(8)
                .uppercase(),
          babySex = (dto.babySex ?: throw IllegalArgumentException("BIRTH_SEX_REQUIRED")).uppercase(),
          birthAt = dto.birthAt ?: Instant.now(),
          weightGrams = dto.weightGrams,
          deliveryType = dto.deliveryType,
          informant = dto.informant,
          registeredBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return BirthView.from(saved)
  }

  @Transactional(readOnly = true)
  fun births(hospitalId: UUID?): List<BirthView> = birthRepository.findAllForHospital(hospitalId).map(BirthView::from)

  // --- Death -----------------------------------------------------------------
  @Transactional
  fun fileDeath(
    hospitalId: UUID,
    dto: DeathCreateDto,
    actorId: UUID?,
  ): DeathView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("DEATH_PATIENT_REQUIRED")
    val cause = dto.immediateCause?.trim()
    if (cause.isNullOrEmpty()) throw IllegalArgumentException("DEATH_CAUSE_REQUIRED")
    val saved =
      deathRepository.save(
        DeathRegister(
          hospitalId = hospitalId,
          patientId = patientId,
          registrationNumber =
            dto.registrationNumber?.trim()?.ifEmpty { null } ?: "DR-" +
              UUID
                .randomUUID()
                .toString()
                .take(8)
                .uppercase(),
          deathAt = dto.deathAt ?: Instant.now(),
          immediateCause = cause,
          antecedentCause = dto.antecedentCause,
          manner = dto.manner,
          informant = dto.informant,
          registeredBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return DeathView.from(saved)
  }

  @Transactional(readOnly = true)
  fun deaths(hospitalId: UUID?): List<DeathView> = deathRepository.findAllForHospital(hospitalId).map(DeathView::from)

  // --- BMW -------------------------------------------------------------------
  @Transactional
  fun logBmw(
    hospitalId: UUID,
    dto: BmwCreateDto,
    actorId: UUID?,
  ): BmwView {
    val category = (dto.category ?: throw IllegalArgumentException("BMW_CATEGORY_REQUIRED")).uppercase()
    if (category !in BMW_CATEGORIES) throw IllegalArgumentException("BMW_CATEGORY_INVALID")
    val weight = dto.weightKg ?: throw IllegalArgumentException("BMW_WEIGHT_REQUIRED")
    if (weight.signum() <= 0) throw IllegalArgumentException("BMW_WEIGHT_INVALID")
    val saved =
      bmwRepository.save(
        BmwLog(
          hospitalId = hospitalId,
          category = category,
          weightKg = weight,
          manifestNumber = dto.manifestNumber,
          handedTo = dto.handedTo,
          collectedAt = dto.collectedAt ?: Instant.now(),
          recordedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return BmwView.from(saved)
  }

  @Transactional(readOnly = true)
  fun bmwLogs(hospitalId: UUID?): List<BmwView> = bmwRepository.findAllForHospital(hospitalId).map(BmwView::from)

  // --- IDSP ------------------------------------------------------------------
  @Transactional
  fun notifyIdsp(
    hospitalId: UUID,
    dto: IdspCreateDto,
    actorId: UUID?,
  ): IdspView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("IDSP_PATIENT_REQUIRED")
    val disease = dto.diseaseCode?.trim()
    if (disease.isNullOrEmpty()) throw IllegalArgumentException("IDSP_DISEASE_REQUIRED")
    val saved =
      idspRepository.save(
        IdspNotification(
          hospitalId = hospitalId,
          patientId = patientId,
          diseaseCode = disease.uppercase(),
          notifiedAt = dto.notifiedAt ?: Instant.now(),
          notes = dto.notes,
          registeredBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return IdspView.from(saved)
  }

  @Transactional(readOnly = true)
  fun idspNotifications(hospitalId: UUID?): List<IdspView> = idspRepository.findAllForHospital(hospitalId).map(IdspView::from)

  // --- Schedule H ------------------------------------------------------------

  /** Dispensations of Schedule H / H1 / X drugs, with the schedule the stock master carries. */
  @Transactional(readOnly = true)
  fun scheduleHRegister(hospitalId: UUID): List<ScheduleHRegisterRow> {
    val scheduleByDrug =
      stockRepository.findAllForHospital(hospitalId).groupBy { it.drugName.trim().lowercase() }.mapValues { (_, rows) ->
        rows.map { it.schedule }.firstOrNull { it.uppercase() in SCHEDULED }
      }
    return dispensationRepository
      .findAllForHospital(hospitalId)
      .mapNotNull { dispensation ->
        val schedule = scheduleByDrug[dispensation.drugName.trim().lowercase()] ?: return@mapNotNull null
        ScheduleHRegisterRow(
          dispensationId = dispensation.id,
          patientId = dispensation.patientId,
          drugName = dispensation.drugName,
          schedule = schedule.uppercase(),
          quantity = dispensation.quantity,
          dispensedAt = dispensation.dispensedAt,
          dispensedBy = dispensation.dispensedBy,
        )
      }
  }

  // --- NABH / quality indicators --------------------------------------------
  @Transactional(readOnly = true)
  fun indicators(hospitalId: UUID): List<StatutoryIndicator> {
    val critical = criticalResultRepository.findAllForHospital(hospitalId)
    val acked = critical.filter { it.status == "ACKNOWLEDGED" }
    val withinSla =
      acked.count { result ->
        val ackedAt = result.ackedAt ?: return@count false
        val createdAt = result.createdAt ?: return@count false
        java.time.Duration
          .between(createdAt, ackedAt)
          .toMinutes() <= result.slaMinutes
      }
    val claims = claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val decided = claims.filter { it.status in setOf("DENIED", "SETTLED", "SUBMITTED", "QUERIED") }
    val denied = claims.count { it.status == "DENIED" }
    return listOf(
      StatutoryIndicator(
        code = "CRITICAL_ACK_WITHIN_SLA",
        label = "Critical results acknowledged within SLA",
        value =
          if (acked.isEmpty()) {
            BigDecimal.ZERO
          } else {
            BigDecimal
              .valueOf(withinSla.toLong() * 100)
              .divide(BigDecimal.valueOf(acked.size.toLong()), 1, RoundingMode.HALF_UP)
          },
        unit = "%",
        basis = "$withinSla of ${acked.size} acknowledged results met the ${if (acked.isEmpty()) "-" else "test"} SLA",
      ),
      StatutoryIndicator(
        code = "CRITICAL_OPEN",
        label = "Critical results still open",
        value = BigDecimal.valueOf(critical.count { it.status == "OPEN" }.toLong()),
        unit = "count",
        basis = "${critical.size} critical results recorded",
      ),
      StatutoryIndicator(
        code = "CLAIM_DENIAL_RATE",
        label = "Payer denial rate",
        value =
          if (decided.isEmpty()) {
            BigDecimal.ZERO
          } else {
            BigDecimal
              .valueOf(denied.toLong() * 100)
              .divide(BigDecimal.valueOf(decided.size.toLong()), 1, RoundingMode.HALF_UP)
          },
        unit = "%",
        basis = "$denied denied of ${decided.size} decided claims",
      ),
    )
  }

  companion object {
    private val BMW_CATEGORIES = setOf("YELLOW", "RED", "WHITE", "BLUE", "GENERAL")
    private val SCHEDULED = setOf("H", "H1", "X")
  }
}
