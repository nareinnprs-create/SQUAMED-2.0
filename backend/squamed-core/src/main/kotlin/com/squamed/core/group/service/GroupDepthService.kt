package com.squamed.core.group.service

import com.squamed.core.group.domain.GroupClinicianCredential
import com.squamed.core.group.domain.GroupSharedService
import com.squamed.core.group.domain.InterHospitalTransfer
import com.squamed.core.group.repository.GroupClinicianCredentialRepository
import com.squamed.core.group.repository.GroupSharedServiceRepository
import com.squamed.core.group.repository.HospitalGroupRepository
import com.squamed.core.group.repository.InterHospitalTransferRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

data class SharedServiceCreateDto(
  val name: String? = null,
  val serviceType: String? = null,
  val hospitalId: UUID? = null,
  val leadHospitalId: UUID? = null,
  val slaHours: Int? = null,
  val description: String? = null,
  val status: String? = null,
)

data class SharedServiceUpdateDto(
  val name: String? = null,
  val serviceType: String? = null,
  val leadHospitalId: UUID? = null,
  val slaHours: Int? = null,
  val description: String? = null,
  val status: String? = null,
)

data class CredentialCreateDto(
  val hospitalId: UUID? = null,
  val staffUserId: UUID? = null,
  val staffName: String? = null,
  val credentialType: String? = null,
  val registrationNo: String? = null,
  val issuingBody: String? = null,
  val issuedOn: LocalDate? = null,
  val expiresOn: LocalDate? = null,
  val privileges: String? = null,
  val notes: String? = null,
)

data class CredentialUpdateDto(
  val status: String? = null,
  val expiresOn: LocalDate? = null,
  val privileges: String? = null,
  val notes: String? = null,
  val verify: Boolean? = null,
)

data class TransferCreateDto(
  val patientId: UUID? = null,
  val fromHospitalId: UUID? = null,
  val toHospitalId: UUID? = null,
  val transferType: String? = null,
  val reason: String? = null,
  val clinicalSummary: String? = null,
  val notes: String? = null,
)

data class TransferStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

@Service
class GroupDepthService(
  private val groupRepository: HospitalGroupRepository,
  private val hospitalRepository: HospitalRepository,
  private val sharedServiceRepository: GroupSharedServiceRepository,
  private val credentialRepository: GroupClinicianCredentialRepository,
  private val transferRepository: InterHospitalTransferRepository,
  private val intelligence: GroupIntelligenceService,
  private val jdbcTemplate: JdbcTemplate,
) {
  private fun requireGroup(groupId: UUID) {
    groupRepository.findById(groupId).orElseThrow { IllegalArgumentException("GROUP_NOT_FOUND") }
  }

  private fun requireHospitalInGroup(
    groupId: UUID,
    hospitalId: UUID?,
  ): UUID {
    val id = hospitalId ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")
    val hospital = hospitalRepository.findById(id).orElseThrow { IllegalArgumentException("HOSPITAL_NOT_FOUND") }
    if (hospital.groupId != groupId) throw IllegalArgumentException("HOSPITAL_NOT_IN_GROUP")
    return id
  }

  // --- consolidated finance / procurement / formulary (read models) ---------
  @Transactional(readOnly = true)
  fun consolidatedFinance(groupId: UUID): List<Map<String, Any?>> {
    requireGroup(groupId)
    return jdbcTemplate
      .queryForList(
        """
        SELECT h.id AS hospital_id, h.name AS hospital_name,
               COUNT(i.id) AS invoice_count,
               COALESCE(SUM(i.total_qar), 0) AS invoiced_total,
               COALESCE(SUM(i.amount_paid_qar), 0) AS collected_total,
               COALESCE(SUM(i.amount_due_qar), 0) AS outstanding_total
        FROM hospital_config.hospital h
        LEFT JOIN billing.invoice i ON i.hospital_id = h.id
        WHERE h.group_id = ?
        GROUP BY h.id, h.name
        ORDER BY h.name
        """.trimIndent(),
        groupId,
      ).map { it.toMap() }
  }

  @Transactional(readOnly = true)
  fun consolidatedProcurement(
    groupId: UUID,
    from: LocalDate,
    to: LocalDate,
  ): List<Map<String, Any?>> {
    requireGroup(groupId)
    if (to.isBefore(from)) throw IllegalArgumentException("PROCUREMENT_PERIOD_INVALID")
    val start = Timestamp.from(from.atStartOfDay(ZoneId.systemDefault()).toInstant())
    val end = Timestamp.from(to.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant())
    return jdbcTemplate
      .queryForList(
        """
        SELECT h.id AS hospital_id, h.name AS hospital_name,
               COUNT(po.id) AS purchase_order_count,
               COALESCE(SUM(po.total_qar), 0) AS purchase_order_total
        FROM hospital_config.hospital h
        LEFT JOIN ops.purchase_order po
               ON po.hospital_id = h.id AND po.issued_at >= ? AND po.issued_at < ?
        WHERE h.group_id = ?
        GROUP BY h.id, h.name
        ORDER BY h.name
        """.trimIndent(),
        start,
        end,
        groupId,
      ).map { it.toMap() }
  }

  @Transactional(readOnly = true)
  fun consolidatedFormulary(groupId: UUID): List<Map<String, Any?>> {
    requireGroup(groupId)
    return jdbcTemplate
      .queryForList(
        """
        SELECT h.id AS hospital_id, h.name AS hospital_name,
               d.id AS drug_id, d.code AS drug_code, d.name AS drug_name,
               d.generic_name, d.category, fe.is_active, fe.notes
        FROM hospital_config.hospital h
        JOIN pharmacy.formulary_entry fe ON fe.hospital_id = h.id
        JOIN master_data.drug d ON d.id = fe.drug_id
        WHERE h.group_id = ?
        ORDER BY d.name, h.name
        """.trimIndent(),
        groupId,
      ).map { it.toMap() }
  }

  // --- shared services -------------------------------------------------------
  @Transactional(readOnly = true)
  fun sharedServices(groupId: UUID): List<GroupSharedService> {
    requireGroup(groupId)
    return sharedServiceRepository.findByGroupIdOrderByCreatedAtDesc(groupId)
  }

  @Transactional
  fun createSharedService(
    groupId: UUID,
    dto: SharedServiceCreateDto,
    actorId: UUID?,
  ): GroupSharedService {
    requireGroup(groupId)
    val name = dto.name?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("SHARED_SERVICE_NAME_REQUIRED")
    dto.hospitalId?.let { requireHospitalInGroup(groupId, it) }
    dto.leadHospitalId?.let { requireHospitalInGroup(groupId, it) }
    if ((dto.slaHours ?: 0) < 0) throw IllegalArgumentException("SHARED_SERVICE_SLA_INVALID")
    val status = (
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    )
    if (status !in setOf("ACTIVE", "INACTIVE", "PLANNED")) throw IllegalArgumentException("SHARED_SERVICE_STATUS_INVALID")
    return sharedServiceRepository.save(
      GroupSharedService(
        groupId = groupId,
        hospitalId = dto.hospitalId,
        name = name,
        serviceType =
          dto.serviceType
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "CLINICAL",
        leadHospitalId = dto.leadHospitalId,
        slaHours = dto.slaHours,
        description = dto.description?.trim()?.ifEmpty { null },
        status = status,
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun updateSharedService(
    groupId: UUID,
    id: UUID,
    dto: SharedServiceUpdateDto,
    actorId: UUID?,
  ): GroupSharedService {
    requireGroup(groupId)
    val service = sharedServiceRepository.findByIdAndGroupId(id, groupId) ?: throw IllegalArgumentException("SHARED_SERVICE_NOT_FOUND")
    dto.name?.let { service.name = it.trim().ifEmpty { throw IllegalArgumentException("SHARED_SERVICE_NAME_REQUIRED") } }
    dto.serviceType?.let { service.serviceType = it.trim().uppercase().ifEmpty { "CLINICAL" } }
    dto.leadHospitalId?.let {
      requireHospitalInGroup(groupId, it)
      service.leadHospitalId = it
    }
    dto.slaHours?.let {
      if (it < 0) throw IllegalArgumentException("SHARED_SERVICE_SLA_INVALID")
      service.slaHours = it
    }
    dto.description?.let { service.description = it.trim().ifEmpty { null } }
    dto.status?.let {
      val next = it.trim().uppercase()
      if (next !in setOf("ACTIVE", "INACTIVE", "PLANNED")) throw IllegalArgumentException("SHARED_SERVICE_STATUS_INVALID")
      service.status = next
    }
    service.updatedBy = actorId
    return sharedServiceRepository.save(service)
  }

  // --- group credentialing ---------------------------------------------------
  @Transactional(readOnly = true)
  fun credentials(
    groupId: UUID,
    status: String?,
    hospitalId: UUID?,
  ): List<GroupClinicianCredential> {
    requireGroup(groupId)
    return credentialRepository
      .findByGroupIdOrderByStaffNameAsc(groupId)
      .filter { status.isNullOrBlank() || it.status.equals(status.trim(), ignoreCase = true) }
      .filter { hospitalId == null || it.hospitalId == hospitalId }
  }

  @Transactional
  fun createCredential(
    groupId: UUID,
    dto: CredentialCreateDto,
    actorId: UUID?,
  ): GroupClinicianCredential {
    requireGroup(groupId)
    val staffName = dto.staffName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CREDENTIAL_STAFF_REQUIRED")
    val type =
      dto.credentialType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("CREDENTIAL_TYPE_REQUIRED")
    dto.hospitalId?.let { requireHospitalInGroup(groupId, it) }
    val issuedOn = dto.issuedOn
    val expiresOn = dto.expiresOn
    if (issuedOn != null && expiresOn != null && expiresOn.isBefore(issuedOn)) {
      throw IllegalArgumentException("CREDENTIAL_DATES_INVALID")
    }
    return credentialRepository.save(
      GroupClinicianCredential(
        groupId = groupId,
        hospitalId = dto.hospitalId,
        staffUserId = dto.staffUserId,
        staffName = staffName,
        credentialType = type,
        registrationNo = dto.registrationNo?.trim()?.ifEmpty { null },
        issuingBody = dto.issuingBody?.trim()?.ifEmpty { null },
        issuedOn = dto.issuedOn,
        expiresOn = dto.expiresOn,
        privileges = dto.privileges?.trim()?.ifEmpty { null },
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun updateCredential(
    groupId: UUID,
    id: UUID,
    dto: CredentialUpdateDto,
    actorId: UUID?,
  ): GroupClinicianCredential {
    requireGroup(groupId)
    val credential = credentialRepository.findByIdAndGroupId(id, groupId) ?: throw IllegalArgumentException("CREDENTIAL_NOT_FOUND")
    dto.expiresOn?.let { credential.expiresOn = it }
    dto.privileges?.let { credential.privileges = it.trim().ifEmpty { null } }
    dto.notes?.let { credential.notes = it.trim().ifEmpty { null } }
    dto.status?.let {
      val next = it.trim().uppercase()
      if (next !in setOf("ACTIVE", "SUSPENDED", "EXPIRED", "REVOKED")) throw IllegalArgumentException("CREDENTIAL_STATUS_INVALID")
      credential.status = next
    }
    if (dto.verify == true) {
      credential.verifiedBy = actorId
      credential.verifiedAt = Instant.now()
      if (credential.status == "PENDING") credential.status = "ACTIVE"
    }
    credential.updatedBy = actorId
    return credentialRepository.save(credential)
  }

  // --- inter-hospital transfers ---------------------------------------------
  @Transactional(readOnly = true)
  fun transfers(
    groupId: UUID,
    status: String?,
  ): List<InterHospitalTransfer> {
    requireGroup(groupId)
    return transferRepository
      .findByGroupIdOrderByCreatedAtDesc(groupId)
      .filter { status.isNullOrBlank() || it.status.equals(status.trim(), ignoreCase = true) }
  }

  @Transactional
  fun createTransfer(
    groupId: UUID,
    dto: TransferCreateDto,
    actorId: UUID?,
  ): InterHospitalTransfer {
    requireGroup(groupId)
    val patientId = dto.patientId ?: throw IllegalArgumentException("TRANSFER_PATIENT_REQUIRED")
    val fromId = requireHospitalInGroup(groupId, dto.fromHospitalId)
    val toId = requireHospitalInGroup(groupId, dto.toHospitalId)
    if (fromId == toId) throw IllegalArgumentException("TRANSFER_SAME_HOSPITAL")
    val reason = dto.reason?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("TRANSFER_REASON_REQUIRED")
    val type =
      dto.transferType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "IPD"
    if (type !in setOf("OPD", "IPD", "EMERGENCY", "DIAGNOSTIC", "REHAB")) throw IllegalArgumentException("TRANSFER_TYPE_INVALID")
    return transferRepository.save(
      InterHospitalTransfer(
        groupId = groupId,
        patientId = patientId,
        fromHospitalId = fromId,
        toHospitalId = toId,
        transferType = type,
        reason = reason,
        clinicalSummary = dto.clinicalSummary?.trim()?.ifEmpty { null },
        notes = dto.notes?.trim()?.ifEmpty { null },
        requestedBy = actorId,
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun updateTransferStatus(
    groupId: UUID,
    id: UUID,
    dto: TransferStatusDto,
    actorId: UUID?,
  ): InterHospitalTransfer {
    requireGroup(groupId)
    val transfer = transferRepository.findByIdAndGroupId(id, groupId) ?: throw IllegalArgumentException("TRANSFER_NOT_FOUND")
    val next =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("TRANSFER_STATUS_REQUIRED")
    val allowed =
      when (transfer.status) {
        "REQUESTED" -> setOf("ACCEPTED", "CANCELLED")
        "ACCEPTED" -> setOf("IN_TRANSIT", "COMPLETED", "CANCELLED")
        "IN_TRANSIT" -> setOf("COMPLETED", "CANCELLED")
        else -> emptySet()
      }
    if (next !in allowed) throw IllegalStateException("TRANSFER_TRANSITION_INVALID")
    transfer.status = next
    if (next == "ACCEPTED") {
      transfer.acceptedBy = actorId
      transfer.acceptedAt = Instant.now()
    }
    if (next == "COMPLETED") transfer.completedAt = Instant.now()
    dto.notes?.let { transfer.notes = it.trim().ifEmpty { null } }
    transfer.updatedBy = actorId
    return transferRepository.save(transfer)
  }

  // --- network overview ------------------------------------------------------
  @Transactional(readOnly = true)
  fun networkOverview(groupId: UUID): Map<String, Any?> {
    requireGroup(groupId)
    val today = LocalDate.now()
    val monthStart = today.withDayOfMonth(1)
    return mapOf(
      "groupId" to groupId,
      "finance" to consolidatedFinance(groupId),
      "procurement" to consolidatedProcurement(groupId, monthStart, today),
      "formulary" to consolidatedFormulary(groupId),
      "sharedServices" to sharedServices(groupId),
      "credentials" to credentials(groupId, null, null),
      "transfers" to transfers(groupId, null),
      "capacity" to intelligence.intelligence(groupId),
      "transferRecommendations" to intelligence.transferRecommendations(groupId, null),
    )
  }
}
