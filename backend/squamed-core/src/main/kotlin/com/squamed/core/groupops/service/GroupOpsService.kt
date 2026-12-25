package com.squamed.core.groupops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.groupops.api.BenchmarkUpsertDto
import com.squamed.core.groupops.api.BenchmarkView
import com.squamed.core.groupops.api.ContractCreateDto
import com.squamed.core.groupops.api.ContractStatusDto
import com.squamed.core.groupops.api.ContractView
import com.squamed.core.groupops.api.GroupOpsSummaryView
import com.squamed.core.groupops.api.SharedServiceCreateDto
import com.squamed.core.groupops.api.SharedServiceStatusDto
import com.squamed.core.groupops.api.SharedServiceView
import com.squamed.core.groupops.api.TransferCreateDto
import com.squamed.core.groupops.api.TransferStatusDto
import com.squamed.core.groupops.api.TransferView
import com.squamed.core.groupops.domain.CentralContract
import com.squamed.core.groupops.domain.GroupBenchmark
import com.squamed.core.groupops.domain.InterBranchTransfer
import com.squamed.core.groupops.domain.SharedServiceRequest
import com.squamed.core.groupops.repository.CentralContractRepository
import com.squamed.core.groupops.repository.GroupBenchmarkRepository
import com.squamed.core.groupops.repository.InterBranchTransferRepository
import com.squamed.core.groupops.repository.SharedServiceRequestRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

@Service
class GroupOpsService(
  private val transferRepository: InterBranchTransferRepository,
  private val contractRepository: CentralContractRepository,
  private val sharedServiceRepository: SharedServiceRequestRepository,
  private val benchmarkRepository: GroupBenchmarkRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  private val transferStatuses = setOf("REQUESTED", "APPROVED", "IN_TRANSIT", "COMPLETED", "CANCELLED")
  private val contractStatuses = setOf("DRAFT", "ACTIVE", "EXPIRED", "CANCELLED")
  private val sharedServiceTypes = setOf("FINANCE", "HR", "IT", "PROCUREMENT", "BIOMEDICAL", "OTHER")
  private val sharedServiceStatuses = setOf("OPEN", "IN_PROGRESS", "COMPLETED", "CANCELLED")

  private fun String?.trimOrNull(): String? = this?.trim()?.ifEmpty { null }

  private fun generatedNumber(prefix: String): String =
    "$prefix-${LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)}-${UUID.randomUUID().toString().take(6).uppercase()}"

  private fun publishGroupEvent(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "group-ops-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = null,
        payload = payload + ("location" to "GROUP"),
      ),
    )
  }

  // --- inter-branch transfers ------------------------------------------------
  @Transactional(readOnly = true)
  fun listTransfers(
    status: String?,
    sourceHospitalId: UUID?,
    targetHospitalId: UUID?,
  ): List<TransferView> {
    val wanted = status.trimOrNull()?.uppercase()
    return transferRepository
      .findAllByOrderByRequestedAtDesc()
      .filter { wanted == null || it.status.equals(wanted, ignoreCase = true) }
      .filter { sourceHospitalId == null || it.sourceHospitalId == sourceHospitalId }
      .filter { targetHospitalId == null || it.targetHospitalId == targetHospitalId }
      .map(TransferView::from)
  }

  @Transactional
  fun createTransfer(
    dto: TransferCreateDto,
    actorId: UUID?,
  ): TransferView {
    val sourceId = dto.sourceHospitalId ?: throw IllegalArgumentException("TRANSFER_SOURCE_REQUIRED")
    val targetId = dto.targetHospitalId ?: throw IllegalArgumentException("TRANSFER_TARGET_REQUIRED")
    if (sourceId == targetId) throw IllegalArgumentException("TRANSFER_SAME_HOSPITAL")
    val patientId = dto.patientId ?: throw IllegalArgumentException("TRANSFER_PATIENT_REQUIRED")
    val reason = dto.reason.trimOrNull() ?: throw IllegalArgumentException("TRANSFER_REASON_REQUIRED")
    val saved =
      transferRepository.save(
        InterBranchTransfer(
          sourceHospitalId = sourceId,
          targetHospitalId = targetId,
          transferNumber = generatedNumber("IBT"),
          patientId = patientId,
          reason = reason,
          status = "REQUESTED",
          requestedAt = Instant.now(),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    publishGroupEvent(
      eventType = "groupops.transfer_requested",
      entityType = "inter_branch_transfer",
      entityId = saved.id,
      payload =
        mapOf(
          "transferId" to saved.id,
          "transferNumber" to saved.transferNumber,
          "sourceHospitalId" to saved.sourceHospitalId,
          "targetHospitalId" to saved.targetHospitalId,
          "patientId" to saved.patientId,
          "reason" to saved.reason,
          "status" to saved.status,
        ),
    )
    return TransferView.from(saved)
  }

  @Transactional
  fun updateTransferStatus(
    id: UUID,
    dto: TransferStatusDto,
    actorId: UUID?,
  ): TransferView {
    val transfer =
      transferRepository.findById(id).orElseThrow { IllegalArgumentException("TRANSFER_NOT_FOUND") }
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("TRANSFER_STATUS_REQUIRED")
    if (next !in transferStatuses) throw IllegalArgumentException("TRANSFER_STATUS_INVALID")
    val allowed =
      when (transfer.status) {
        "REQUESTED" -> setOf("APPROVED", "CANCELLED")
        "APPROVED" -> setOf("IN_TRANSIT", "CANCELLED")
        "IN_TRANSIT" -> setOf("COMPLETED", "CANCELLED")
        else -> emptySet()
      }
    if (next !in allowed) throw IllegalStateException("TRANSFER_TRANSITION_INVALID")
    transfer.status = next
    if (next == "APPROVED" && transfer.approvedAt == null) transfer.approvedAt = Instant.now()
    if (next == "COMPLETED" && transfer.completedAt == null) transfer.completedAt = Instant.now()
    dto.notes.trimOrNull()?.let { transfer.notes = it }
    transfer.updatedBy = actorId
    return TransferView.from(transferRepository.save(transfer))
  }

  // --- central contracts -----------------------------------------------------
  @Transactional(readOnly = true)
  fun listContracts(
    status: String?,
    groupId: UUID?,
  ): List<ContractView> {
    val wanted = status.trimOrNull()?.uppercase()
    val rows = if (groupId != null) contractRepository.findByGroupIdOrderByCreatedAtDesc(groupId) else contractRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { wanted == null || it.status.equals(wanted, ignoreCase = true) }
      .map(ContractView::from)
  }

  @Transactional
  fun createContract(
    dto: ContractCreateDto,
    actorId: UUID?,
  ): ContractView {
    val groupId = dto.groupId ?: throw IllegalArgumentException("CONTRACT_GROUP_REQUIRED")
    val title = dto.title.trimOrNull() ?: throw IllegalArgumentException("CONTRACT_TITLE_REQUIRED")
    val vendorName = dto.vendorName.trimOrNull() ?: throw IllegalArgumentException("CONTRACT_VENDOR_REQUIRED")
    val contractNumber = dto.contractNumber.trimOrNull() ?: generatedNumber("CC")
    val value = dto.valueInr ?: BigDecimal.ZERO
    if (value.signum() < 0) throw IllegalArgumentException("CONTRACT_VALUE_INVALID")
    val status = dto.status.trimOrNull()?.uppercase() ?: "DRAFT"
    if (status !in contractStatuses) throw IllegalArgumentException("CONTRACT_STATUS_INVALID")
    if (dto.validFrom != null && dto.validUntil != null && dto.validUntil.isBefore(dto.validFrom)) {
      throw IllegalArgumentException("CONTRACT_DATES_INVALID")
    }
    val saved =
      contractRepository.save(
        CentralContract(
          groupId = groupId,
          contractNumber = contractNumber,
          title = title,
          vendorName = vendorName,
          category = dto.category.trimOrNull(),
          valueInr = value,
          status = status,
          validFrom = dto.validFrom,
          validUntil = dto.validUntil,
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    if (saved.status == "ACTIVE") publishContractActivated(saved)
    return ContractView.from(saved)
  }

  @Transactional
  fun updateContractStatus(
    id: UUID,
    dto: ContractStatusDto,
    actorId: UUID?,
  ): ContractView {
    val contract =
      contractRepository.findById(id).orElseThrow { IllegalArgumentException("CONTRACT_NOT_FOUND") }
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("CONTRACT_STATUS_REQUIRED")
    if (next !in contractStatuses) throw IllegalArgumentException("CONTRACT_STATUS_INVALID")
    val wasActive = contract.status == "ACTIVE"
    contract.status = next
    contract.updatedBy = actorId
    val saved = contractRepository.save(contract)
    if (next == "ACTIVE" && !wasActive) publishContractActivated(saved)
    return ContractView.from(saved)
  }

  private fun publishContractActivated(contract: CentralContract) {
    publishGroupEvent(
      eventType = "groupops.contract_activated",
      entityType = "central_contract",
      entityId = contract.id,
      payload =
        mapOf(
          "contractId" to contract.id,
          "contractNumber" to contract.contractNumber,
          "groupId" to contract.groupId,
          "title" to contract.title,
          "vendorName" to contract.vendorName,
          "valueInr" to contract.valueInr,
          "status" to contract.status,
        ),
    )
  }

  // --- shared-service requests ----------------------------------------------
  @Transactional(readOnly = true)
  fun listSharedServices(
    status: String?,
    hospitalId: UUID?,
    groupId: UUID?,
  ): List<SharedServiceView> {
    val wanted = status.trimOrNull()?.uppercase()
    val rows =
      if (groupId !=
        null
      ) {
        sharedServiceRepository.findByGroupIdOrderByRequestedAtDesc(groupId)
      } else {
        sharedServiceRepository.findAllByOrderByRequestedAtDesc()
      }
    return rows
      .filter { wanted == null || it.status.equals(wanted, ignoreCase = true) }
      .filter { hospitalId == null || it.hospitalId == hospitalId }
      .map(SharedServiceView::from)
  }

  @Transactional
  fun createSharedService(
    dto: SharedServiceCreateDto,
    actorId: UUID?,
  ): SharedServiceView {
    val groupId = dto.groupId ?: throw IllegalArgumentException("SHARED_SERVICE_GROUP_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("SHARED_SERVICE_HOSPITAL_REQUIRED")
    val serviceType =
      dto.serviceType.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("SHARED_SERVICE_TYPE_REQUIRED")
    if (serviceType !in sharedServiceTypes) throw IllegalArgumentException("SHARED_SERVICE_TYPE_INVALID")
    val title = dto.title.trimOrNull() ?: throw IllegalArgumentException("SHARED_SERVICE_TITLE_REQUIRED")
    val saved =
      sharedServiceRepository.save(
        SharedServiceRequest(
          groupId = groupId,
          hospitalId = hospitalId,
          serviceType = serviceType,
          title = title,
          requestedBy = actorId,
          status = "OPEN",
          requestedAt = Instant.now(),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return SharedServiceView.from(saved)
  }

  @Transactional
  fun updateSharedServiceStatus(
    id: UUID,
    dto: SharedServiceStatusDto,
    actorId: UUID?,
  ): SharedServiceView {
    val request =
      sharedServiceRepository.findById(id).orElseThrow { IllegalArgumentException("SHARED_SERVICE_NOT_FOUND") }
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("SHARED_SERVICE_STATUS_REQUIRED")
    if (next !in sharedServiceStatuses) throw IllegalArgumentException("SHARED_SERVICE_STATUS_INVALID")
    request.status = next
    if (next == "COMPLETED" && request.completedAt == null) request.completedAt = Instant.now()
    dto.notes.trimOrNull()?.let { request.notes = it }
    request.updatedBy = actorId
    return SharedServiceView.from(sharedServiceRepository.save(request))
  }

  // --- group benchmarks ------------------------------------------------------
  @Transactional(readOnly = true)
  fun listBenchmarks(
    metricCode: String?,
    hospitalId: UUID?,
    groupId: UUID?,
  ): List<BenchmarkView> {
    val wantedCode = metricCode.trimOrNull()?.uppercase()
    val rows = if (groupId != null) benchmarkRepository.findByGroupIdOrderByCreatedAtDesc(groupId) else benchmarkRepository.findAllByOrderByCreatedAtDesc()
    return rows
      .filter { wantedCode == null || it.metricCode.equals(wantedCode, ignoreCase = true) }
      .filter { hospitalId == null || it.hospitalId == hospitalId }
      .map(BenchmarkView::from)
  }

  @Transactional
  fun upsertBenchmark(
    dto: BenchmarkUpsertDto,
    actorId: UUID?,
  ): BenchmarkView {
    val groupId = dto.groupId ?: throw IllegalArgumentException("BENCHMARK_GROUP_REQUIRED")
    val hospitalId = dto.hospitalId ?: throw IllegalArgumentException("BENCHMARK_HOSPITAL_REQUIRED")
    val metricCode = dto.metricCode.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("BENCHMARK_METRIC_CODE_REQUIRED")
    val metricName = dto.metricName.trimOrNull() ?: throw IllegalArgumentException("BENCHMARK_METRIC_NAME_REQUIRED")
    val period = dto.period.trimOrNull() ?: throw IllegalArgumentException("BENCHMARK_PERIOD_REQUIRED")
    val value = dto.value ?: throw IllegalArgumentException("BENCHMARK_VALUE_REQUIRED")
    val existing = benchmarkRepository.findByGroupIdAndHospitalIdAndMetricCodeAndPeriod(groupId, hospitalId, metricCode, period)
    val saved =
      if (existing != null) {
        existing.metricName = metricName
        existing.value = value
        existing.unit = dto.unit.trimOrNull()
        existing.notes = dto.notes.trimOrNull()
        existing.updatedBy = actorId
        benchmarkRepository.save(existing)
      } else {
        benchmarkRepository.save(
          GroupBenchmark(
            groupId = groupId,
            hospitalId = hospitalId,
            metricCode = metricCode,
            metricName = metricName,
            period = period,
            value = value,
            unit = dto.unit.trimOrNull(),
            notes = dto.notes.trimOrNull(),
          ).also { it.createdBy = actorId },
        )
      }
    return BenchmarkView.from(saved)
  }

  // --- summary ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(): GroupOpsSummaryView {
    val openTransferStatuses = setOf("REQUESTED", "APPROVED", "IN_TRANSIT")
    val openSharedStatuses = setOf("OPEN", "IN_PROGRESS")
    val transfers = transferRepository.findAll()
    val contracts = contractRepository.findAll()
    val sharedServices = sharedServiceRepository.findAll()
    val activeValue =
      contracts
        .filter { it.status == "ACTIVE" }
        .fold(BigDecimal.ZERO) { acc, contract -> acc.add(contract.valueInr) }
        .setScale(2, RoundingMode.HALF_UP)
    return GroupOpsSummaryView(
      openTransfers = transfers.count { it.status in openTransferStatuses }.toLong(),
      activeContractsValueInr = activeValue,
      openSharedServiceRequests = sharedServices.count { it.status in openSharedStatuses }.toLong(),
      benchmarkCount = benchmarkRepository.count(),
    )
  }
}
