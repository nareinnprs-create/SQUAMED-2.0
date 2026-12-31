package com.squamed.core.statutory.service

import com.squamed.core.statutory.domain.ClinicalEstablishmentRegister
import com.squamed.core.statutory.domain.FireSafetyRegister
import com.squamed.core.statutory.domain.NdpsRegister
import com.squamed.core.statutory.domain.OrganDonationRegister
import com.squamed.core.statutory.domain.PcpndtRegister
import com.squamed.core.statutory.domain.RadiationRegister
import com.squamed.core.statutory.repository.ClinicalEstablishmentRegisterRepository
import com.squamed.core.statutory.repository.FireSafetyRegisterRepository
import com.squamed.core.statutory.repository.OrganDonationRegisterRepository
import com.squamed.core.statutory.repository.PcpndtRegisterRepository
import com.squamed.core.statutory.repository.RadiationRegisterRepository
import com.squamed.core.statutory.repository.StatutoryNdpsRegisterRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class PcpndtCreateDto(
  val formType: String? = null,
  val registrationNumber: String? = null,
  val patientId: UUID? = null,
  val patientName: String? = null,
  val referringDoctor: String? = null,
  val procedureName: String? = null,
  val gestationalWeeks: Int? = null,
  val performedAt: Instant? = null,
  val declaredBy: String? = null,
  val notes: String? = null,
  val patientAge: Int? = null,
  val spouseName: String? = null,
  val address: String? = null,
  val indication: String? = null,
  val referredDoctorRegistration: String? = null,
  val clinicRegistration: String? = null,
  val priorScan: Boolean? = null,
  val radiologyOrderId: UUID? = null,
  val studyId: UUID? = null,
)

data class RadiationCreateDto(
  val equipmentName: String? = null,
  val registrationNumber: String? = null,
  val modality: String? = null,
  val operatorName: String? = null,
  val patientId: UUID? = null,
  val exposureDate: LocalDate? = null,
  val doseValue: BigDecimal? = null,
  val doseUnit: String? = null,
  val notes: String? = null,
  val licenseNo: String? = null,
  val equipmentSerial: String? = null,
  val roomNo: String? = null,
  val installationDate: LocalDate? = null,
  val lastQaDate: LocalDate? = null,
  val nextQaDue: LocalDate? = null,
  val qaStatus: String? = null,
  val shieldedRoom: Boolean? = null,
  val formType: String? = null,
)

data class ClinicalEstablishmentCreateDto(
  val registerType: String? = null,
  val title: String? = null,
  val referenceNo: String? = null,
  val authority: String? = null,
  val entryDate: LocalDate? = null,
  val validUntil: LocalDate? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class NdpsCreateDto(
  val drugName: String? = null,
  val batchNumber: String? = null,
  val transactionType: String? = null,
  val quantityIn: BigDecimal? = null,
  val quantityOut: BigDecimal? = null,
  val patientId: UUID? = null,
  val prescriber: String? = null,
  val witnessName: String? = null,
  val recordedAt: Instant? = null,
  val notes: String? = null,
  val prescriptionNo: String? = null,
  val patientName: String? = null,
  val witnessDesignation: String? = null,
  val disposalMethod: String? = null,
)

data class FireSafetyCreateDto(
  val checkType: String? = null,
  val performedOn: LocalDate? = null,
  val nextDueOn: LocalDate? = null,
  val performedBy: String? = null,
  val status: String? = null,
  val observations: String? = null,
  val notes: String? = null,
  val nocNumber: String? = null,
  val nocValidUntil: LocalDate? = null,
  val agency: String? = null,
)

data class OrganDonationCreateDto(
  val donorPatientId: UUID? = null,
  val donorName: String? = null,
  val recipientRef: String? = null,
  val organ: String? = null,
  val consentRef: String? = null,
  val authorizedBy: String? = null,
  val status: String? = null,
  val occurredAt: Instant? = null,
  val notes: String? = null,
  val donorAge: Int? = null,
  val donorSex: String? = null,
  val donorAddress: String? = null,
  val nextOfKin: String? = null,
  val nextOfKinRelation: String? = null,
  val brainStemDeathCertifiedAt: Instant? = null,
  val certifiedBy: String? = null,
  val transplantLicenceId: UUID? = null,
  val coordinatorId: UUID? = null,
  val authorizationNo: String? = null,
)

data class PcpndtAuditDto(
  val auditStatus: String? = null,
  val auditNotes: String? = null,
)

@Service
class StatutoryExtraService(
  private val pcpndtRepository: PcpndtRegisterRepository,
  private val radiationRepository: RadiationRegisterRepository,
  private val clinicalRepository: ClinicalEstablishmentRegisterRepository,
  private val ndpsRepository: StatutoryNdpsRegisterRepository,
  private val fireRepository: FireSafetyRegisterRepository,
  private val organRepository: OrganDonationRegisterRepository,
  private val radOrderRepository: com.squamed.core.radiology.repository.RadOrderRepository,
  private val radiologyStudyRepository: com.squamed.core.radiology.repository.RadiologyStudyRepository,
) {
  @Transactional
  fun filePcpndt(
    hospitalId: UUID,
    dto: PcpndtCreateDto,
    actorId: UUID?,
  ): PcpndtRegister {
    val procedure = dto.procedureName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("PCPNDT_PROCEDURE_REQUIRED")
    val indication = dto.indication?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("PCPNDT_INDICATION_REQUIRED")
    val referringDoctor = dto.referringDoctor?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("PCPNDT_REFERRING_DOCTOR_REQUIRED")
    val study =
      dto.studyId?.let { id ->
        radiologyStudyRepository
          .findById(id)
          .orElseThrow { IllegalArgumentException("PCPNDT_STUDY_NOT_FOUND") }
          .also { if (it.hospitalId != hospitalId) throw IllegalArgumentException("PCPNDT_STUDY_NOT_FOUND") }
      }
    val radiologyOrderId = dto.radiologyOrderId ?: study?.orderId
    val order =
      radiologyOrderId?.let { id ->
        radOrderRepository
          .findById(id)
          .orElseThrow { IllegalArgumentException("PCPNDT_ORDER_NOT_FOUND") }
          .also { if (it.hospitalId != hospitalId) throw IllegalArgumentException("PCPNDT_ORDER_NOT_FOUND") }
      }
    if (study != null && order != null && study.orderId != order.id) throw IllegalArgumentException("PCPNDT_STUDY_ORDER_MISMATCH")
    val requiresFormF = PcpndtFormFRules.requiresFormF(order?.modality, procedure)
    val formType = PcpndtFormFRules.normalizeFormType(dto.formType, requiresFormF)
    val registration =
      dto.registrationNumber?.trim()?.ifEmpty { null } ?: (
        "PCPNDT-" +
          UUID
            .randomUUID()
            .toString()
            .take(8)
            .uppercase()
      )
    return pcpndtRepository.save(
      PcpndtRegister(
        hospitalId = hospitalId,
        formType = formType,
        registrationNumber = registration,
        patientId = dto.patientId,
        patientName = dto.patientName?.trim()?.ifEmpty { null },
        referringDoctor = referringDoctor,
        procedureName = procedure,
        gestationalWeeks = dto.gestationalWeeks,
        performedAt = dto.performedAt ?: Instant.now(),
        declaredBy = dto.declaredBy?.trim()?.ifEmpty { null },
        notes = dto.notes?.trim()?.ifEmpty { null },
        patientAge = dto.patientAge,
        spouseName = dto.spouseName?.trim()?.ifEmpty { null },
        address = dto.address?.trim()?.ifEmpty { null },
        indication = indication,
        referredDoctorRegistration = dto.referredDoctorRegistration?.trim()?.ifEmpty { null },
        clinicRegistration = dto.clinicRegistration?.trim()?.ifEmpty { null },
        priorScan = dto.priorScan ?: false,
        auditStatus = "PENDING",
        radiologyOrderId = radiologyOrderId,
        studyId = study?.id,
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun pcpndt(hospitalId: UUID): List<PcpndtRegister> = pcpndtRepository.findByHospitalIdOrderByPerformedAtDesc(hospitalId)

  @Transactional(readOnly = true)
  fun pcpndtForOrder(
    hospitalId: UUID,
    radiologyOrderId: UUID,
  ): List<PcpndtRegister> = pcpndtRepository.findByHospitalIdAndRadiologyOrderIdOrderByPerformedAtDesc(hospitalId, radiologyOrderId)

  @Transactional
  fun fileRadiation(
    hospitalId: UUID,
    dto: RadiationCreateDto,
    actorId: UUID?,
  ): RadiationRegister {
    val equipment = dto.equipmentName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("RADIATION_EQUIPMENT_REQUIRED")
    return radiationRepository.save(
      RadiationRegister(
        hospitalId = hospitalId,
        equipmentName = equipment,
        registrationNumber = dto.registrationNumber?.trim()?.ifEmpty { null },
        modality =
          dto.modality
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "XRAY",
        operatorName = dto.operatorName?.trim()?.ifEmpty { null },
        patientId = dto.patientId,
        exposureDate = dto.exposureDate ?: LocalDate.now(),
        doseValue = dto.doseValue,
        doseUnit = dto.doseUnit?.trim()?.ifEmpty { null } ?: "mGy",
        notes = dto.notes?.trim()?.ifEmpty { null },
        licenseNo = dto.licenseNo?.trim()?.ifEmpty { null },
        equipmentSerial = dto.equipmentSerial?.trim()?.ifEmpty { null },
        roomNo = dto.roomNo?.trim()?.ifEmpty { null },
        installationDate = dto.installationDate,
        lastQaDate = dto.lastQaDate,
        nextQaDue = dto.nextQaDue,
        qaStatus =
          dto.qaStatus
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null },
        shieldedRoom = dto.shieldedRoom ?: true,
        formType =
          dto.formType
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "AERB_FORM_A",
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun radiation(hospitalId: UUID): List<RadiationRegister> = radiationRepository.findByHospitalIdOrderByExposureDateDesc(hospitalId)

  @Transactional
  fun fileClinicalEstablishment(
    hospitalId: UUID,
    dto: ClinicalEstablishmentCreateDto,
    actorId: UUID?,
  ): ClinicalEstablishmentRegister {
    val type =
      dto.registerType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("CLINICAL_EST_REGISTER_TYPE_REQUIRED")
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CLINICAL_EST_TITLE_REQUIRED")
    return clinicalRepository.save(
      ClinicalEstablishmentRegister(
        hospitalId = hospitalId,
        registerType = type,
        title = title,
        referenceNo = dto.referenceNo?.trim()?.ifEmpty { null },
        authority = dto.authority?.trim()?.ifEmpty { null },
        entryDate = dto.entryDate ?: LocalDate.now(),
        validUntil = dto.validUntil,
        status =
          dto.status
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "ACTIVE",
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun clinicalEstablishment(hospitalId: UUID): List<ClinicalEstablishmentRegister> = clinicalRepository.findByHospitalIdOrderByEntryDateDesc(hospitalId)

  @Transactional
  fun fileNdps(
    hospitalId: UUID,
    dto: NdpsCreateDto,
    actorId: UUID?,
  ): NdpsRegister {
    val drug = dto.drugName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("NDPS_DRUG_REQUIRED")
    val type =
      dto.transactionType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "RECEIPT"
    if (type !in setOf("RECEIPT", "DISPENSING", "DESTRUCTION", "RETURN", "TRANSFER")) {
      throw IllegalArgumentException("NDPS_TRANSACTION_TYPE_INVALID")
    }
    val qtyIn = dto.quantityIn ?: BigDecimal.ZERO
    val qtyOut = dto.quantityOut ?: BigDecimal.ZERO
    if (qtyIn.signum() < 0 || qtyOut.signum() < 0) throw IllegalArgumentException("NDPS_QUANTITY_INVALID")
    val balance = dto.quantityIn?.let { it.subtract(qtyOut) } ?: qtyOut.negate()
    return ndpsRepository.save(
      NdpsRegister(
        hospitalId = hospitalId,
        drugName = drug,
        batchNumber = dto.batchNumber?.trim()?.ifEmpty { null },
        transactionType = type,
        quantityIn = qtyIn,
        quantityOut = qtyOut,
        balance = balance,
        patientId = dto.patientId,
        prescriber = dto.prescriber?.trim()?.ifEmpty { null },
        witnessName = dto.witnessName?.trim()?.ifEmpty { null },
        recordedAt = dto.recordedAt ?: Instant.now(),
        notes = dto.notes?.trim()?.ifEmpty { null },
        prescriptionNo = dto.prescriptionNo?.trim()?.ifEmpty { null },
        patientName = dto.patientName?.trim()?.ifEmpty { null },
        witnessDesignation = dto.witnessDesignation?.trim()?.ifEmpty { null },
        disposalMethod = dto.disposalMethod?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun ndps(hospitalId: UUID): List<NdpsRegister> = ndpsRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)

  @Transactional
  fun fileFireSafety(
    hospitalId: UUID,
    dto: FireSafetyCreateDto,
    actorId: UUID?,
  ): FireSafetyRegister {
    val checkType =
      dto.checkType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "INSPECTION"
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "COMPLIANT"
    return fireRepository.save(
      FireSafetyRegister(
        hospitalId = hospitalId,
        checkType = checkType,
        performedOn = dto.performedOn ?: LocalDate.now(),
        nextDueOn = dto.nextDueOn,
        performedBy = dto.performedBy?.trim()?.ifEmpty { null },
        status = status,
        observations = dto.observations?.trim()?.ifEmpty { null },
        notes = dto.notes?.trim()?.ifEmpty { null },
        nocNumber = dto.nocNumber?.trim()?.ifEmpty { null },
        nocValidUntil = dto.nocValidUntil,
        agency = dto.agency?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun fireSafety(hospitalId: UUID): List<FireSafetyRegister> = fireRepository.findByHospitalIdOrderByPerformedOnDesc(hospitalId)

  @Transactional
  fun fileOrganDonation(
    hospitalId: UUID,
    dto: OrganDonationCreateDto,
    actorId: UUID?,
  ): OrganDonationRegister {
    val organ =
      dto.organ
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("ORGAN_REQUIRED")
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PLEDGE"
    if (status !in setOf("PLEDGE", "CONSENTED", "RETRIEVED", "TRANSPLANTED", "DECLINED")) {
      throw IllegalArgumentException("ORGAN_STATUS_INVALID")
    }
    return organRepository.save(
      OrganDonationRegister(
        hospitalId = hospitalId,
        donorPatientId = dto.donorPatientId,
        donorName = dto.donorName?.trim()?.ifEmpty { null },
        recipientRef = dto.recipientRef?.trim()?.ifEmpty { null },
        organ = organ,
        consentRef = dto.consentRef?.trim()?.ifEmpty { null },
        authorizedBy = dto.authorizedBy?.trim()?.ifEmpty { null },
        status = status,
        occurredAt = dto.occurredAt ?: Instant.now(),
        notes = dto.notes?.trim()?.ifEmpty { null },
        donorAge = dto.donorAge,
        donorSex = dto.donorSex?.trim()?.ifEmpty { null },
        donorAddress = dto.donorAddress?.trim()?.ifEmpty { null },
        nextOfKin = dto.nextOfKin?.trim()?.ifEmpty { null },
        nextOfKinRelation = dto.nextOfKinRelation?.trim()?.ifEmpty { null },
        brainStemDeathCertifiedAt = dto.brainStemDeathCertifiedAt,
        certifiedBy = dto.certifiedBy?.trim()?.ifEmpty { null },
        transplantLicenceId = dto.transplantLicenceId,
        coordinatorId = dto.coordinatorId,
        authorizationNo = dto.authorizationNo?.trim()?.ifEmpty { null },
        workflowStatus = status,
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun organDonation(hospitalId: UUID): List<OrganDonationRegister> = organRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
}
