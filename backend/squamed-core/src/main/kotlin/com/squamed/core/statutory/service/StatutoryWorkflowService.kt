package com.squamed.core.statutory.service

import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.statutory.domain.BmwBin
import com.squamed.core.statutory.domain.BmwCollection
import com.squamed.core.statutory.domain.BmwLog
import com.squamed.core.statutory.domain.BmwManifest
import com.squamed.core.statutory.domain.BmwTransport
import com.squamed.core.statutory.domain.OrganDonationRegister
import com.squamed.core.statutory.domain.TransplantCoordinator
import com.squamed.core.statutory.domain.TransplantLicence
import com.squamed.core.statutory.repository.BmwBinRepository
import com.squamed.core.statutory.repository.BmwCollectionRepository
import com.squamed.core.statutory.repository.BmwLogRepository
import com.squamed.core.statutory.repository.BmwManifestRepository
import com.squamed.core.statutory.repository.BmwTransportRepository
import com.squamed.core.statutory.repository.OrganDonationRegisterRepository
import com.squamed.core.statutory.repository.TransplantCoordinatorRepository
import com.squamed.core.statutory.repository.TransplantLicenceRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class BmwBinDto(
  val binCode: String? = null,
  val color: String? = null,
  val category: String? = null,
  val department: String? = null,
  val location: String? = null,
  val capacityKg: BigDecimal? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class BmwCollectionDto(
  val binId: UUID? = null,
  val color: String? = null,
  val category: String? = null,
  val weightKg: BigDecimal? = null,
  val collectedAt: Instant? = null,
  val collectedBy: String? = null,
  val barcode: String? = null,
  val manifestId: UUID? = null,
  val department: String? = null,
  val notes: String? = null,
)

data class BmwManifestDto(
  val manifestNumber: String? = null,
  val cbwtfName: String? = null,
  val cbwtfAuthorizationNo: String? = null,
  val periodFrom: LocalDate? = null,
  val periodTo: LocalDate? = null,
  val notes: String? = null,
)

data class BmwTransportDto(
  val manifestId: UUID? = null,
  val vehicleNumber: String? = null,
  val driverName: String? = null,
  val transporterName: String? = null,
  val destinationCbwtf: String? = null,
  val startedAt: Instant? = null,
  val weightKg: BigDecimal? = null,
  val notes: String? = null,
)

data class BmwTransportCompleteDto(
  val receivedBy: String? = null,
  val reachedAt: Instant? = null,
  val notes: String? = null,
)

data class TransplantLicenceDto(
  val licenceNumber: String? = null,
  val licenceType: String? = null,
  val authority: String? = null,
  val validFrom: LocalDate? = null,
  val validUntil: LocalDate? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class TransplantCoordinatorDto(
  val fullName: String? = null,
  val role: String? = null,
  val registrationNo: String? = null,
  val contactPhone: String? = null,
  val email: String? = null,
  val trainingCompletedOn: LocalDate? = null,
  val appointmentOrderNo: String? = null,
  val validUntil: LocalDate? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class OrganWorkflowAdvanceDto(
  val status: String? = null,
  val recipientRef: String? = null,
  val consentRef: String? = null,
  val authorizedBy: String? = null,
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
  val notes: String? = null,
)

@Service
class StatutoryWorkflowService(
  private val binRepository: BmwBinRepository,
  private val collectionRepository: BmwCollectionRepository,
  private val manifestRepository: BmwManifestRepository,
  private val transportRepository: BmwTransportRepository,
  private val bmwLogRepository: BmwLogRepository,
  private val transplantLicenceRepository: TransplantLicenceRepository,
  private val transplantCoordinatorRepository: TransplantCoordinatorRepository,
  private val organRepository: OrganDonationRegisterRepository,
  private val hospitalRepository: HospitalRepository,
) {
  // --- BMW colour-bin, collection, transport and manifest workflow -----------
  @Transactional
  fun createBin(
    hospitalId: UUID,
    dto: BmwBinDto,
    actorId: UUID?,
  ): BmwBin {
    val code = dto.binCode?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("BMW_BIN_CODE_REQUIRED")
    val color = (dto.color ?: throw IllegalArgumentException("BMW_BIN_COLOR_REQUIRED")).trim().uppercase()
    if (color !in BIN_COLORS) throw IllegalArgumentException("BMW_BIN_COLOR_INVALID")
    val category = dto.category?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("BMW_BIN_CATEGORY_REQUIRED")
    if (binRepository.findByHospitalIdAndBinCode(hospitalId, code) != null) throw IllegalStateException("BMW_BIN_CODE_EXISTS")
    return binRepository.save(
      BmwBin(
        hospitalId = hospitalId,
        binCode = code,
        color = color,
        category = category,
        department = dto.department?.trim()?.ifEmpty { null },
        location = dto.location?.trim()?.ifEmpty { null },
        capacityKg = dto.capacityKg,
        status = normalizeBinStatus(dto.status ?: "ACTIVE"),
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun updateBin(
    id: UUID,
    hospitalId: UUID,
    dto: BmwBinDto,
    actorId: UUID?,
  ): BmwBin {
    val bin = binRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BMW_BIN_NOT_FOUND")
    dto.color?.let {
      val color = it.trim().uppercase()
      if (color !in BIN_COLORS) throw IllegalArgumentException("BMW_BIN_COLOR_INVALID")
      bin.color = color
    }
    dto.category?.let { bin.category = it.trim().ifEmpty { throw IllegalArgumentException("BMW_BIN_CATEGORY_REQUIRED") } }
    dto.department?.let { bin.department = it.trim().ifEmpty { null } }
    dto.location?.let { bin.location = it.trim().ifEmpty { null } }
    dto.capacityKg?.let { bin.capacityKg = it }
    dto.status?.let { bin.status = normalizeBinStatus(it) }
    dto.notes?.let { bin.notes = it.trim().ifEmpty { null } }
    bin.updatedBy = actorId
    return binRepository.save(bin)
  }

  @Transactional(readOnly = true)
  fun bins(hospitalId: UUID): List<BmwBin> = binRepository.findByHospitalIdOrderByDepartmentAscBinCodeAsc(hospitalId)

  @Transactional
  fun logCollection(
    hospitalId: UUID,
    dto: BmwCollectionDto,
    actorId: UUID?,
  ): BmwCollection {
    val bin = dto.binId?.let { binRepository.findByIdAndHospitalId(it, hospitalId) ?: throw IllegalArgumentException("BMW_BIN_NOT_FOUND") }
    if (bin != null && bin.status != "ACTIVE") throw IllegalStateException("BMW_BIN_INACTIVE")
    val weight = dto.weightKg ?: throw IllegalArgumentException("BMW_COLLECTION_WEIGHT_REQUIRED")
    if (weight.signum() <= 0) throw IllegalArgumentException("BMW_COLLECTION_WEIGHT_INVALID")
    val color =
      (
        bin?.color ?: dto.color
          ?.trim()
          ?.uppercase()
          ?.ifEmpty { null } ?: throw IllegalArgumentException("BMW_COLLECTION_COLOR_REQUIRED")
      ).uppercase()
    if (color !in BIN_COLORS) throw IllegalArgumentException("BMW_COLLECTION_COLOR_INVALID")
    val category = bin?.category ?: dto.category?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("BMW_COLLECTION_CATEGORY_REQUIRED")
    val collectedAt = dto.collectedAt ?: Instant.now()
    val barcode =
      dto.barcode?.trim()?.ifEmpty { null } ?: "BMW-" +
        UUID
          .randomUUID()
          .toString()
          .take(8)
          .uppercase()
    val manifest = dto.manifestId?.let { manifestRepository.findByIdAndHospitalId(it, hospitalId) ?: throw IllegalArgumentException("BMW_MANIFEST_NOT_FOUND") }
    if (manifest != null && manifest.status == "HANDED_OVER") throw IllegalStateException("BMW_MANIFEST_ALREADY_HANDED_OVER")
    val collection =
      collectionRepository.save(
        BmwCollection(
          hospitalId = hospitalId,
          binId = bin?.id,
          binCode = bin?.binCode,
          department = bin?.department ?: dto.department?.trim()?.ifEmpty { null },
          color = color,
          category = category,
          weightKg = weight,
          collectedAt = collectedAt,
          collectedBy = dto.collectedBy?.trim()?.ifEmpty { null },
          barcode = barcode,
          manifestId = manifest?.id,
          status = "COLLECTED",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    if (bin != null) {
      bin.lastCollectedAt = collectedAt
      bin.updatedBy = actorId
      binRepository.save(bin)
    }
    bmwLogRepository.save(
      BmwLog(
        hospitalId = hospitalId,
        category = category,
        weightKg = weight,
        manifestNumber = manifest?.manifestNumber,
        handedTo = null,
        collectedAt = collectedAt,
        recordedBy = actorId,
        binColor = color,
        department = collection.department,
        barcode = barcode,
        cbmOperator = dto.collectedBy?.trim()?.ifEmpty { null },
        manifestStatus = if (manifest == null) "OPEN" else "GENERATED",
        manifestId = manifest?.id,
      ).also { it.createdBy = actorId },
    )
    if (manifest != null) recalculateManifest(manifest)
    return collection
  }

  @Transactional(readOnly = true)
  fun collections(hospitalId: UUID): List<BmwCollection> = collectionRepository.findByHospitalIdOrderByCollectedAtDesc(hospitalId)

  @Transactional
  fun createManifest(
    hospitalId: UUID,
    dto: BmwManifestDto,
    actorId: UUID?,
  ): BmwManifest {
    val cbwtf = dto.cbwtfName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("BMW_CBWTF_REQUIRED")
    if (dto.periodFrom != null && dto.periodTo != null && dto.periodTo.isBefore(dto.periodFrom)) {
      throw IllegalArgumentException("BMW_MANIFEST_PERIOD_INVALID")
    }
    val number =
      dto.manifestNumber?.trim()?.ifEmpty { null } ?: "BMW-MAN-" + LocalDate.now().year + "-" +
        UUID
          .randomUUID()
          .toString()
          .take(6)
          .uppercase()
    if (manifestRepository.findByHospitalIdAndManifestNumber(hospitalId, number) != null) throw IllegalStateException("BMW_MANIFEST_EXISTS")
    return manifestRepository.save(
      BmwManifest(
        hospitalId = hospitalId,
        manifestNumber = number,
        cbwtfName = cbwtf,
        cbwtfAuthorizationNo = dto.cbwtfAuthorizationNo?.trim()?.ifEmpty { null },
        periodFrom = dto.periodFrom,
        periodTo = dto.periodTo,
        status = "DRAFT",
        generatedAt = Instant.now(),
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun manifests(hospitalId: UUID): List<BmwManifest> = manifestRepository.findByHospitalIdOrderByGeneratedAtDesc(hospitalId)

  @Transactional(readOnly = true)
  fun manifestDetail(
    id: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> {
    val manifest = manifestRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BMW_MANIFEST_NOT_FOUND")
    return mapOf(
      "manifest" to manifest,
      "collections" to collectionRepository.findByHospitalIdAndManifestIdOrderByCollectedAtAsc(hospitalId, id),
      "transport" to transportRepository.findByHospitalIdAndManifestIdOrderByStartedAtDesc(hospitalId, id),
    )
  }

  @Transactional
  fun assignCollectionToManifest(
    manifestId: UUID,
    collectionId: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): BmwManifest {
    val manifest = manifestRepository.findByIdAndHospitalId(manifestId, hospitalId) ?: throw IllegalArgumentException("BMW_MANIFEST_NOT_FOUND")
    if (manifest.status == "HANDED_OVER") throw IllegalStateException("BMW_MANIFEST_ALREADY_HANDED_OVER")
    val collection = collectionRepository.findByIdAndHospitalId(collectionId, hospitalId) ?: throw IllegalArgumentException("BMW_COLLECTION_NOT_FOUND")
    if (collection.manifestId != null && collection.manifestId != manifestId) throw IllegalStateException("BMW_COLLECTION_ALREADY_ASSIGNED")
    collection.manifestId = manifestId
    collection.updatedBy = actorId
    collectionRepository.save(collection)
    bmwLogRepository.findAllForHospital(hospitalId).filter { it.barcode != null && it.barcode == collection.barcode }.forEach {
      it.manifestId = manifestId
      it.manifestNumber = manifest.manifestNumber
      it.manifestStatus = "GENERATED"
      it.updatedBy = actorId
      bmwLogRepository.save(it)
    }
    recalculateManifest(manifest)
    manifest.updatedBy = actorId
    return manifestRepository.save(manifest)
  }

  @Transactional
  fun startTransport(
    hospitalId: UUID,
    dto: BmwTransportDto,
    actorId: UUID?,
  ): BmwTransport {
    val manifestId = dto.manifestId ?: throw IllegalArgumentException("BMW_MANIFEST_REQUIRED")
    val manifest = manifestRepository.findByIdAndHospitalId(manifestId, hospitalId) ?: throw IllegalArgumentException("BMW_MANIFEST_NOT_FOUND")
    if (manifest.status == "HANDED_OVER") throw IllegalStateException("BMW_MANIFEST_ALREADY_HANDED_OVER")
    val vehicle = dto.vehicleNumber?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("BMW_TRANSPORT_VEHICLE_REQUIRED")
    val transport =
      transportRepository.save(
        BmwTransport(
          hospitalId = hospitalId,
          manifestId = manifestId,
          vehicleNumber = vehicle,
          driverName = dto.driverName?.trim()?.ifEmpty { null },
          transporterName = dto.transporterName?.trim()?.ifEmpty { null },
          destinationCbwtf = dto.destinationCbwtf?.trim()?.ifEmpty { null } ?: manifest.cbwtfName,
          startedAt = dto.startedAt ?: Instant.now(),
          weightKg = dto.weightKg ?: manifest.totalWeightKg,
          status = "IN_TRANSIT",
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    manifest.status = "IN_TRANSIT"
    manifest.updatedBy = actorId
    manifestRepository.save(manifest)
    return transport
  }

  @Transactional
  fun completeTransport(
    id: UUID,
    hospitalId: UUID,
    dto: BmwTransportCompleteDto,
    actorId: UUID?,
  ): BmwTransport {
    val transport = transportRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BMW_TRANSPORT_NOT_FOUND")
    if (transport.status == "DELIVERED") throw IllegalStateException("BMW_TRANSPORT_ALREADY_DELIVERED")
    val manifest = manifestRepository.findByIdAndHospitalId(transport.manifestId, hospitalId) ?: throw IllegalArgumentException("BMW_MANIFEST_NOT_FOUND")
    transport.status = "DELIVERED"
    transport.reachedAt = dto.reachedAt ?: Instant.now()
    dto.notes?.let { transport.notes = it.trim().ifEmpty { null } }
    transport.updatedBy = actorId
    val saved = transportRepository.save(transport)
    manifest.status = "HANDED_OVER"
    manifest.handedOverAt = saved.reachedAt
    manifest.receivedBy = dto.receivedBy?.trim()?.ifEmpty { null }
    manifest.updatedBy = actorId
    manifestRepository.save(manifest)
    bmwLogRepository.findAllForHospital(hospitalId).filter { it.manifestId == manifest.id }.forEach {
      it.handedTo = manifest.receivedBy ?: manifest.cbwtfName
      it.manifestStatus = "HANDED_OVER"
      it.updatedBy = actorId
      bmwLogRepository.save(it)
    }
    return saved
  }

  @Transactional(readOnly = true)
  fun bmwTransports(hospitalId: UUID): List<BmwTransport> = transportRepository.findByHospitalIdOrderByStartedAtDesc(hospitalId)

  @Transactional(readOnly = true)
  fun bmwManifestHtml(
    id: UUID,
    hospitalId: UUID,
  ): String {
    val manifest = manifestRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("BMW_MANIFEST_NOT_FOUND")
    val collections = collectionRepository.findByHospitalIdAndManifestIdOrderByCollectedAtAsc(hospitalId, id)
    val transports = transportRepository.findByHospitalIdAndManifestIdOrderByStartedAtDesc(hospitalId, id)
    val body =
      buildString {
        append("<h1>Bio-Medical Waste Manifest</h1>")
        append(
          "<p class=\"muted\">${StatutoryFormats.escape(
            hospitalName(hospitalId),
          )} - Manifest ${StatutoryFormats.escape(manifest.manifestNumber)} (Form II, BMW Management Rules 2016)</p>",
        )
        append("<table>")
        append(
          "<tr><th>CBWTF</th><td>${StatutoryFormats.escape(manifest.cbwtfName)} (${StatutoryFormats.escape(manifest.cbwtfAuthorizationNo ?: "")})</td></tr>",
        )
        append("<tr><th>Period</th><td>${StatutoryFormats.formatDate(manifest.periodFrom)} to ${StatutoryFormats.formatDate(manifest.periodTo)}</td></tr>")
        append("<tr><th>Total weight (kg)</th><td>${manifest.totalWeightKg.toPlainString()}</td></tr>")
        append("<tr><th>Status</th><td>${StatutoryFormats.escape(manifest.status)}</td></tr>")
        append(
          "<tr><th>Handed over</th><td>${StatutoryFormats.formatInstant(
            manifest.handedOverAt,
          )} - received by ${StatutoryFormats.escape(manifest.receivedBy ?: "")}</td></tr>",
        )
        append("</table>")
        append(
          "<h2>Collections</h2><table><tr><th>Date</th><th>Bin</th><th>Colour</th><th>Category</th><th>Weight (kg)</th><th>Barcode</th><th>Collected by</th></tr>",
        )
        collections.forEach {
          append(
            "<tr><td>${StatutoryFormats.formatInstant(
              it.collectedAt,
            )}</td><td>${StatutoryFormats.escape(it.binCode)}</td><td>${StatutoryFormats.escape(it.color)}</td>" +
              "<td>${StatutoryFormats.escape(
                it.category,
              )}</td><td>${it.weightKg.toPlainString()}</td><td>${StatutoryFormats.escape(
                it.barcode,
              )}</td><td>${StatutoryFormats.escape(it.collectedBy)}</td></tr>",
          )
        }
        append(
          "</table><h2>Transport</h2><table><tr><th>Vehicle</th><th>Driver</th><th>Transporter</th><th>Destination</th><th>Started</th><th>Reached</th><th>Status</th></tr>",
        )
        transports.forEach {
          append(
            "<tr><td>${StatutoryFormats.escape(
              it.vehicleNumber,
            )}</td><td>${StatutoryFormats.escape(it.driverName)}</td><td>${StatutoryFormats.escape(it.transporterName)}</td>" +
              "<td>${StatutoryFormats.escape(
                it.destinationCbwtf,
              )}</td><td>${StatutoryFormats.formatInstant(
                it.startedAt,
              )}</td><td>${StatutoryFormats.formatInstant(it.reachedAt)}</td><td>${StatutoryFormats.escape(it.status)}</td></tr>",
          )
        }
        append(
          "</table><div class=\"sign\"><div>Date: ${StatutoryFormats.formatInstant(
            Instant.now(),
          )}</div><div>Hospital BMW Nodal Officer / CBWTF Representative</div></div>",
        )
      }
    return StatutoryFormats.htmlDocument("BMW Manifest ${manifest.manifestNumber}", body)
  }

  // --- Organ transplant licence, coordinator and workflow --------------------
  @Transactional
  fun createTransplantLicence(
    hospitalId: UUID,
    dto: TransplantLicenceDto,
    actorId: UUID?,
  ): TransplantLicence {
    val number = dto.licenceNumber?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("TRANSPLANT_LICENCE_NUMBER_REQUIRED")
    if (dto.validFrom != null && dto.validUntil != null && dto.validUntil.isBefore(dto.validFrom)) {
      throw IllegalArgumentException("TRANSPLANT_LICENCE_PERIOD_INVALID")
    }
    return transplantLicenceRepository.save(
      TransplantLicence(
        hospitalId = hospitalId,
        licenceNumber = number,
        licenceType =
          dto.licenceType
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "TRANSPLANT_CENTRE",
        authority = dto.authority?.trim()?.ifEmpty { null },
        validFrom = dto.validFrom,
        validUntil = dto.validUntil,
        status = normalizeTransplantStatus(dto.status ?: "ACTIVE"),
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun updateTransplantLicence(
    id: UUID,
    hospitalId: UUID,
    dto: TransplantLicenceDto,
    actorId: UUID?,
  ): TransplantLicence {
    val licence = transplantLicenceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("TRANSPLANT_LICENCE_NOT_FOUND")
    dto.licenceNumber?.let { licence.licenceNumber = it.trim().ifEmpty { throw IllegalArgumentException("TRANSPLANT_LICENCE_NUMBER_REQUIRED") } }
    dto.licenceType?.let { licence.licenceType = it.trim().uppercase().ifEmpty { "TRANSPLANT_CENTRE" } }
    dto.authority?.let { licence.authority = it.trim().ifEmpty { null } }
    dto.validFrom?.let { licence.validFrom = it }
    dto.validUntil?.let { licence.validUntil = it }
    if (licence.validFrom != null && licence.validUntil != null && licence.validUntil!!.isBefore(licence.validFrom)) {
      throw IllegalArgumentException("TRANSPLANT_LICENCE_PERIOD_INVALID")
    }
    dto.status?.let { licence.status = normalizeTransplantStatus(it) }
    dto.notes?.let { licence.notes = it.trim().ifEmpty { null } }
    licence.updatedBy = actorId
    return transplantLicenceRepository.save(licence)
  }

  @Transactional(readOnly = true)
  fun transplantLicences(hospitalId: UUID): List<TransplantLicence> = transplantLicenceRepository.findByHospitalIdOrderByValidUntilAsc(hospitalId)

  @Transactional
  fun createCoordinator(
    hospitalId: UUID,
    dto: TransplantCoordinatorDto,
    actorId: UUID?,
  ): TransplantCoordinator {
    val name = dto.fullName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("TRANSPLANT_COORDINATOR_NAME_REQUIRED")
    return transplantCoordinatorRepository.save(
      TransplantCoordinator(
        hospitalId = hospitalId,
        fullName = name,
        role =
          dto.role
            ?.trim()
            ?.uppercase()
            ?.ifEmpty { null } ?: "TRANSPLANT_COORDINATOR",
        registrationNo = dto.registrationNo?.trim()?.ifEmpty { null },
        contactPhone = dto.contactPhone?.trim()?.ifEmpty { null },
        email = dto.email?.trim()?.ifEmpty { null },
        trainingCompletedOn = dto.trainingCompletedOn,
        appointmentOrderNo = dto.appointmentOrderNo?.trim()?.ifEmpty { null },
        validUntil = dto.validUntil,
        status = normalizeTransplantStatus(dto.status ?: "ACTIVE"),
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun updateCoordinator(
    id: UUID,
    hospitalId: UUID,
    dto: TransplantCoordinatorDto,
    actorId: UUID?,
  ): TransplantCoordinator {
    val coordinator =
      transplantCoordinatorRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("TRANSPLANT_COORDINATOR_NOT_FOUND")
    dto.fullName?.let { coordinator.fullName = it.trim().ifEmpty { throw IllegalArgumentException("TRANSPLANT_COORDINATOR_NAME_REQUIRED") } }
    dto.role?.let { coordinator.role = it.trim().uppercase().ifEmpty { "TRANSPLANT_COORDINATOR" } }
    dto.registrationNo?.let { coordinator.registrationNo = it.trim().ifEmpty { null } }
    dto.contactPhone?.let { coordinator.contactPhone = it.trim().ifEmpty { null } }
    dto.email?.let { coordinator.email = it.trim().ifEmpty { null } }
    dto.trainingCompletedOn?.let { coordinator.trainingCompletedOn = it }
    dto.appointmentOrderNo?.let { coordinator.appointmentOrderNo = it.trim().ifEmpty { null } }
    dto.validUntil?.let { coordinator.validUntil = it }
    dto.status?.let { coordinator.status = normalizeTransplantStatus(it) }
    dto.notes?.let { coordinator.notes = it.trim().ifEmpty { null } }
    coordinator.updatedBy = actorId
    return transplantCoordinatorRepository.save(coordinator)
  }

  @Transactional(readOnly = true)
  fun transplantCoordinators(hospitalId: UUID): List<TransplantCoordinator> = transplantCoordinatorRepository.findByHospitalIdOrderByFullNameAsc(hospitalId)

  @Transactional
  fun advanceOrganWorkflow(
    organId: UUID,
    hospitalId: UUID,
    dto: OrganWorkflowAdvanceDto,
    actorId: UUID?,
  ): OrganDonationRegister {
    val record = organRepository.findByIdAndHospitalId(organId, hospitalId) ?: throw IllegalArgumentException("ORGAN_RECORD_NOT_FOUND")
    val target = (dto.status ?: throw IllegalArgumentException("ORGAN_WORKFLOW_STATUS_REQUIRED")).trim().uppercase()
    if (target !in WORKFLOW_STATUSES) throw IllegalArgumentException("ORGAN_WORKFLOW_STATUS_INVALID")
    val current = record.workflowStatus.uppercase()
    val allowed =
      when (current) {
        "PLEDGE" -> setOf("NOTIFIED", "CONSENTED", "DECLINED", "CLOSED")
        "NOTIFIED" -> setOf("CONSENTED", "DECLINED", "CLOSED")
        "CONSENTED" -> setOf("RETRIEVED", "DECLINED", "CLOSED")
        "RETRIEVED" -> setOf("TRANSPLANTED", "CLOSED")
        "TRANSPLANTED" -> setOf("CLOSED")
        "DECLINED" -> setOf("CLOSED")
        else -> emptySet()
      }
    if (target != current && target !in allowed) throw IllegalStateException("ORGAN_WORKFLOW_TRANSITION_INVALID: $current -> $target")
    dto.recipientRef?.let { record.recipientRef = it.trim().ifEmpty { null } }
    dto.consentRef?.let { record.consentRef = it.trim().ifEmpty { null } }
    dto.authorizedBy?.let { record.authorizedBy = it.trim().ifEmpty { null } }
    dto.donorAge?.let { record.donorAge = it }
    dto.donorSex?.let { record.donorSex = it.trim().ifEmpty { null } }
    dto.donorAddress?.let { record.donorAddress = it.trim().ifEmpty { null } }
    dto.nextOfKin?.let { record.nextOfKin = it.trim().ifEmpty { null } }
    dto.nextOfKinRelation?.let { record.nextOfKinRelation = it.trim().ifEmpty { null } }
    dto.brainStemDeathCertifiedAt?.let { record.brainStemDeathCertifiedAt = it }
    dto.certifiedBy?.let { record.certifiedBy = it.trim().ifEmpty { null } }
    dto.transplantLicenceId?.let { record.transplantLicenceId = it }
    dto.coordinatorId?.let { record.coordinatorId = it }
    dto.authorizationNo?.let { record.authorizationNo = it.trim().ifEmpty { null } }
    dto.notes?.let { record.notes = it.trim().ifEmpty { null } }
    val today = LocalDate.now()
    if (target in setOf("CONSENTED", "RETRIEVED", "TRANSPLANTED")) {
      if (record.consentRef.isNullOrBlank()) throw IllegalArgumentException("ORGAN_CONSENT_REF_REQUIRED")
      val licenceId = record.transplantLicenceId ?: throw IllegalArgumentException("TRANSPLANT_LICENCE_REQUIRED")
      val licence = transplantLicenceRepository.findByIdAndHospitalId(licenceId, hospitalId) ?: throw IllegalArgumentException("TRANSPLANT_LICENCE_NOT_FOUND")
      if (licence.status != "ACTIVE") throw IllegalStateException("TRANSPLANT_LICENCE_NOT_ACTIVE")
      if (licence.validUntil != null && licence.validUntil!!.isBefore(today)) throw IllegalStateException("TRANSPLANT_LICENCE_EXPIRED")
    }
    if (target in setOf("RETRIEVED", "TRANSPLANTED")) {
      val coordinatorId = record.coordinatorId ?: throw IllegalArgumentException("TRANSPLANT_COORDINATOR_REQUIRED")
      val coordinator =
        transplantCoordinatorRepository.findByIdAndHospitalId(coordinatorId, hospitalId)
          ?: throw IllegalArgumentException("TRANSPLANT_COORDINATOR_NOT_FOUND")
      if (coordinator.status != "ACTIVE") throw IllegalStateException("TRANSPLANT_COORDINATOR_NOT_ACTIVE")
      if (coordinator.validUntil != null && coordinator.validUntil!!.isBefore(today)) throw IllegalStateException("TRANSPLANT_COORDINATOR_EXPIRED")
    }
    if (target == "TRANSPLANTED" && record.authorizationNo.isNullOrBlank()) throw IllegalArgumentException("ORGAN_AUTHORIZATION_NO_REQUIRED")
    if (record.brainStemDeathCertifiedAt != null && record.certifiedBy.isNullOrBlank()) throw IllegalArgumentException("ORGAN_CERTIFYING_DOCTOR_REQUIRED")
    record.workflowStatus = target
    record.status = target
    record.updatedBy = actorId
    return organRepository.save(record)
  }

  @Transactional(readOnly = true)
  fun organAuthorizationHtml(
    id: UUID,
    hospitalId: UUID,
  ): String {
    val r = organRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("ORGAN_RECORD_NOT_FOUND")
    val licence = r.transplantLicenceId?.let { transplantLicenceRepository.findByIdAndHospitalId(it, hospitalId) }
    val coordinator = r.coordinatorId?.let { transplantCoordinatorRepository.findByIdAndHospitalId(it, hospitalId) }
    return StatutoryFormats.htmlDocument(
      title = "Organ Donation / Retrieval Authorisation",
      body =
        """
        <h1>Organ Donation / Retrieval Record</h1>
        <p class="muted">${StatutoryFormats.escape(hospitalName(hospitalId))} (Transplantation of Human Organs and Tissues Act, 1994)</p>
        <table>
          <tr><th>Donor</th><td>${StatutoryFormats.escape(r.donorName ?: r.donorPatientId?.toString() ?: "")}</td></tr>
          <tr><th>Age / sex</th><td>${r.donorAge?.toString() ?: ""} / ${StatutoryFormats.escape(r.donorSex ?: "")}</td></tr>
          <tr><th>Next of kin</th><td>${StatutoryFormats.escape(r.nextOfKin ?: "")} (${StatutoryFormats.escape(r.nextOfKinRelation ?: "")})</td></tr>
          <tr><th>Organ</th><td>${StatutoryFormats.escape(r.organ)}</td></tr>
          <tr><th>Workflow status</th><td>${StatutoryFormats.escape(r.workflowStatus)}</td></tr>
          <tr><th>Consent reference</th><td>${StatutoryFormats.escape(r.consentRef ?: "")}</td></tr>
          <tr><th>Transplant licence</th><td>${StatutoryFormats.escape(
          licence?.licenceNumber ?: "",
        )} (${StatutoryFormats.escape(licence?.authority ?: "")})</td></tr>
          <tr><th>Coordinator</th><td>${StatutoryFormats.escape(
          coordinator?.fullName ?: "",
        )} (${StatutoryFormats.escape(coordinator?.registrationNo ?: "")})</td></tr>
          <tr><th>Brain-stem death certified</th><td>${StatutoryFormats.formatInstant(
          r.brainStemDeathCertifiedAt,
        )} by ${StatutoryFormats.escape(r.certifiedBy ?: "")}</td></tr>
          <tr><th>Authorisation no.</th><td>${StatutoryFormats.escape(r.authorizationNo ?: "")}</td></tr>
          <tr><th>Recipient reference</th><td>${StatutoryFormats.escape(r.recipientRef ?: "")}</td></tr>
          <tr><th>Authorised by</th><td>${StatutoryFormats.escape(r.authorizedBy ?: "")}</td></tr>
        </table>
        <div class="sign"><div>Date: ${StatutoryFormats.formatInstant(r.occurredAt)}</div><div>Transplant Coordinator / Authorised Authority</div></div>
        """.trimIndent(),
    )
  }

  private fun recalculateManifest(manifest: BmwManifest) {
    val items = collectionRepository.findByHospitalIdAndManifestIdOrderByCollectedAtAsc(manifest.hospitalId, manifest.id!!)
    manifest.totalWeightKg = items.fold(BigDecimal.ZERO) { acc, row -> acc.add(row.weightKg) }
    if (manifest.status == "DRAFT" && items.isNotEmpty()) manifest.status = "GENERATED"
    manifestRepository.save(manifest)
  }

  private fun normalizeBinStatus(raw: String): String {
    val next = raw.trim().uppercase()
    if (next !in setOf("ACTIVE", "INACTIVE", "RETIRED")) throw IllegalArgumentException("BMW_BIN_STATUS_INVALID")
    return next
  }

  private fun normalizeTransplantStatus(raw: String): String {
    val next = raw.trim().uppercase()
    if (next !in setOf("ACTIVE", "SUSPENDED", "EXPIRED", "INACTIVE")) throw IllegalArgumentException("TRANSPLANT_STATUS_INVALID")
    return next
  }

  private fun hospitalName(hospitalId: UUID): String = hospitalRepository.findById(hospitalId).map { it.name }.orElse("Hospital")

  companion object {
    private val BIN_COLORS = setOf("YELLOW", "RED", "WHITE", "BLUE")
    private val WORKFLOW_STATUSES = setOf("PLEDGE", "NOTIFIED", "CONSENTED", "RETRIEVED", "TRANSPLANTED", "DECLINED", "CLOSED")
  }
}
