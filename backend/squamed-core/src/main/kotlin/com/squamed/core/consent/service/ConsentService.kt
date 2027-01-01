package com.squamed.core.consent.service

import com.squamed.core.consent.api.ConsentCaptureDto
import com.squamed.core.consent.api.ConsentHistoryView
import com.squamed.core.consent.api.ConsentRevokeDto
import com.squamed.core.consent.api.ConsentSignDto
import com.squamed.core.consent.api.ConsentTemplateCreateDto
import com.squamed.core.consent.api.ConsentTemplateView
import com.squamed.core.consent.api.ConsentView
import com.squamed.core.consent.api.ConsentWitnessDto
import com.squamed.core.consent.domain.Consent
import com.squamed.core.consent.domain.ConsentChannelOptIn
import com.squamed.core.consent.domain.ConsentHistory
import com.squamed.core.consent.domain.ConsentTemplate
import com.squamed.core.consent.repository.ConsentChannelOptInRepository
import com.squamed.core.consent.repository.ConsentHistoryRepository
import com.squamed.core.consent.repository.ConsentRepository
import com.squamed.core.consent.repository.ConsentTemplateRepository
import com.squamed.core.contenti18n.service.ContentI18nService
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID

@Service
class ConsentService(
  private val consentRepository: ConsentRepository,
  private val optInRepository: ConsentChannelOptInRepository,
  private val eventPublisher: DomainEventPublisher,
  private val templateRepository: ConsentTemplateRepository,
  private val historyRepository: ConsentHistoryRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val hospitalRepository: HospitalRepository,
  private val contentI18nService: ContentI18nService,
) {
  // --- G8: templates ---------------------------------------------------------
  @Transactional
  fun createTemplate(
    dto: ConsentTemplateCreateDto,
    actorId: UUID?,
  ): ConsentTemplateView {
    val code =
      dto.code
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("CONSENT_TEMPLATE_CODE_REQUIRED")
    val name = dto.name?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CONSENT_TEMPLATE_NAME_REQUIRED")
    val type = dto.consentType?.trim()?.lowercase() ?: throw IllegalArgumentException("CONSENT_TEMPLATE_TYPE_REQUIRED")
    if (type !in Consent.TYPES) throw IllegalArgumentException("CONSENT_TEMPLATE_TYPE_INVALID: $type")
    val title = dto.title?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CONSENT_TEMPLATE_TITLE_REQUIRED")
    val body = dto.body?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CONSENT_TEMPLATE_BODY_REQUIRED")
    val language =
      (
        dto.language
          ?.trim()
          ?.lowercase()
          ?.ifEmpty { null } ?: "en"
      ).take(10)
    val existing = templateRepository.findByCodeOrderByTemplateVersionDesc(code)
    val version = dto.templateVersion ?: ((existing.maxOfOrNull { it.templateVersion } ?: 0) + 1)
    if (version <= 0) throw IllegalArgumentException("CONSENT_TEMPLATE_VERSION_INVALID")
    if (existing.any { it.templateVersion == version && it.language == language && it.hospitalId == dto.hospitalId }) {
      throw IllegalStateException("CONSENT_TEMPLATE_VERSION_EXISTS")
    }
    val saved =
      templateRepository.save(
        ConsentTemplate(
          hospitalId = dto.hospitalId,
          code = code,
          name = name,
          consentType = type,
          templateVersion = version,
          language = language,
          title = title,
          body = body,
          requiresWitness = dto.requiresWitness ?: false,
          requiresSignature = dto.requiresSignature ?: true,
          statutoryFormCode =
            dto.statutoryFormCode
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null },
        ).also { it.createdBy = actorId },
      )
    return ConsentTemplateView.from(saved)
  }

  @Transactional(readOnly = true)
  fun templates(
    hospitalId: UUID?,
    consentType: String?,
    language: String?,
    activeOnly: Boolean,
  ): List<ConsentTemplateView> {
    val rows =
      if (hospitalId == null) {
        templateRepository.findAll()
      } else {
        templateRepository.findByHospitalIdIsNullOrHospitalIdOrderByCodeAscTemplateVersionDesc(hospitalId)
      }
    return rows
      .asSequence()
      .filter { !activeOnly || it.active }
      .filter { consentType.isNullOrBlank() || it.consentType.equals(consentType.trim(), ignoreCase = true) }
      .filter { language.isNullOrBlank() || it.language.equals(language.trim(), ignoreCase = true) }
      .sortedWith(compareBy<ConsentTemplate> { it.code }.thenByDescending { it.templateVersion })
      .map(ConsentTemplateView::from)
      .toList()
  }

  @Transactional(readOnly = true)
  fun template(
    id: UUID,
    hospitalId: UUID?,
  ): ConsentTemplateView {
    val template = templateRepository.findById(id).orElseThrow { IllegalArgumentException("CONSENT_TEMPLATE_NOT_FOUND") }
    if (template.hospitalId != null && hospitalId != null && template.hospitalId != hospitalId) {
      throw IllegalArgumentException("CONSENT_TEMPLATE_NOT_FOUND")
    }
    return ConsentTemplateView.from(template)
  }

  // --- capture / lifecycle ---------------------------------------------------
  @Transactional
  fun capture(
    dto: ConsentCaptureDto,
    actorId: UUID,
  ): ConsentView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("CONSENT_PATIENT_REQUIRED")
    val purpose = dto.purpose?.lowercase() ?: throw IllegalArgumentException("CONSENT_PURPOSE_REQUIRED")
    if (purpose !in Consent.PURPOSES) {
      throw IllegalArgumentException("CONSENT_INVALID_PURPOSE: $purpose")
    }
    val template =
      dto.templateId?.let { templateId ->
        templateRepository.findById(templateId).orElseThrow { IllegalArgumentException("CONSENT_TEMPLATE_NOT_FOUND") }.also {
          if (it.hospitalId != null && dto.hospitalId != null && it.hospitalId != dto.hospitalId) {
            throw IllegalArgumentException("CONSENT_TEMPLATE_NOT_FOUND")
          }
          if (!it.active) throw IllegalArgumentException("CONSENT_TEMPLATE_INACTIVE")
        }
      }
    val consentType = (
      dto.consentType
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: template?.consentType
    )
    if (consentType != null && consentType !in Consent.TYPES) throw IllegalArgumentException("CONSENT_INVALID_TYPE: $consentType")
    if (template != null && consentType != null && template.consentType != consentType) {
      throw IllegalArgumentException("CONSENT_TEMPLATE_TYPE_MISMATCH")
    }
    val signature = dto.signatureData?.trim()?.ifEmpty { null }
    val witness = dto.witnessName?.trim()?.ifEmpty { null }
    val witnessIdNumber = dto.witnessIdNumber?.trim()?.ifEmpty { null }
    val witnessComplete = witness != null && witnessIdNumber != null
    val requiresSignature = template?.requiresSignature ?: false
    val requiresWitness = template?.requiresWitness ?: false
    val status =
      when {
        requiresSignature && signature == null -> "pending"
        requiresWitness && !witnessComplete -> "pending_witness"
        else -> "granted"
      }
    val now = Instant.now()
    val consent =
      consentRepository
        .save(
          Consent(
            hospitalId = dto.hospitalId,
            patientId = patientId,
            purpose = purpose,
            status = status,
            scope = dto.scope,
            signatureData = signature,
            signedByName = dto.signedByName,
            signedAt = if (signature != null) now else null,
            expiresAt = dto.expiresAt,
            encounterId = dto.encounterId,
            consentType = consentType,
            templateId = template?.id,
            templateVersion = template?.templateVersion,
            language =
              (
                dto.language
                  ?.trim()
                  ?.lowercase()
                  ?.ifEmpty { null } ?: template?.language ?: "en"
              ).take(10),
            witnessName = witness,
            witnessRelation = dto.witnessRelation?.trim()?.ifEmpty { null },
            witnessSignedAt = if (witnessComplete) now else null,
            signatureMethod = dto.signatureMethod ?: if (signature != null) "handwriting" else null,
            signatureHash = signature?.let(::sha256),
            witnessIdType = dto.witnessIdType?.trim()?.ifEmpty { null },
            witnessIdNumber = witnessIdNumber,
            witnessPhotoData = dto.witnessPhotoData?.trim()?.ifEmpty { null },
            witnessPhotoHash =
              dto.witnessPhotoData
                ?.trim()
                ?.ifEmpty { null }
                ?.let(::sha256),
            statutoryFormCode =
              dto.statutoryFormCode
                ?.trim()
                ?.uppercase()
                ?.ifEmpty { null } ?: template?.statutoryFormCode,
            procedureCode = dto.procedureCode?.trim()?.ifEmpty { null },
            procedureName = dto.procedureName?.trim()?.ifEmpty { null },
          ).also { it.createdBy = actorId },
        )
    val consentId = consent.id ?: throw IllegalStateException("CONSENT_ID_MISSING")
    (dto.channelOptIns ?: emptyList())
      .filter { it.channel != null }
      .distinctBy { it.channel }
      .forEach { optIn ->
        val channel = optIn.channel!!.lowercase()
        require(channel in ConsentChannelOptIn.CHANNELS) { "CONSENT_INVALID_CHANNEL: $channel" }
        optInRepository.save(
          ConsentChannelOptIn(
            hospitalId = dto.hospitalId,
            consentId = consentId,
            channel = channel,
            optedIn = optIn.optedIn ?: true,
          ),
        )
      }
    recordHistory(consent, "created", actorId, dto.scope)
    publish("consent.captured", consent, mapOf("purpose" to purpose, "patientId" to patientId.toString()), consent.signedByName)
    return view(consentId)
  }

  @Transactional
  fun sign(
    id: UUID,
    dto: ConsentSignDto,
    actorId: UUID?,
    hospitalId: UUID?,
  ): ConsentView {
    val consent = resolveConsent(id, hospitalId)
    val effective = Consent.effectiveStatus(consent.status, consent.expiresAt, consent.withdrawnAt, Instant.now(), consent.revokedAt)
    if (effective == "revoked" || effective == "withdrawn" || effective == "expired") {
      throw IllegalStateException("CONSENT_NOT_SIGNABLE")
    }
    val signature = dto.signatureData?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CONSENT_SIGNATURE_REQUIRED")
    consent.signatureData = signature
    consent.signatureHash = sha256(signature)
    consent.signedByName = dto.signedByName?.trim()?.ifEmpty { null } ?: consent.signedByName
    consent.signatureMethod = dto.signatureMethod?.trim()?.ifEmpty { null } ?: "handwriting"
    consent.signedAt = Instant.now()
    val template = consent.templateId?.let { templateRepository.findById(it).orElse(null) }
    consent.status =
      if (template?.requiresWitness == true && (consent.witnessName.isNullOrBlank() || consent.witnessIdNumber.isNullOrBlank())) {
        "pending_witness"
      } else {
        "granted"
      }
    consent.updatedBy = actorId
    consentRepository.save(consent)
    recordHistory(consent, "signed", actorId, null)
    publish("consent.signed", consent, mapOf("purpose" to consent.purpose, "patientId" to consent.patientId.toString()), consent.signedByName)
    return view(id)
  }

  @Transactional
  fun witness(
    id: UUID,
    dto: ConsentWitnessDto,
    actorId: UUID?,
    hospitalId: UUID?,
  ): ConsentView {
    val consent = resolveConsent(id, hospitalId)
    val effective = Consent.effectiveStatus(consent.status, consent.expiresAt, consent.withdrawnAt, Instant.now(), consent.revokedAt)
    if (effective == "revoked" || effective == "withdrawn" || effective == "expired") {
      throw IllegalStateException("CONSENT_NOT_WITNESSABLE")
    }
    val witnessName = dto.witnessName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CONSENT_WITNESS_REQUIRED")
    val witnessIdNumber = dto.witnessIdNumber?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("CONSENT_WITNESS_ID_REQUIRED")
    consent.witnessName = witnessName
    consent.witnessRelation = dto.witnessRelation?.trim()?.ifEmpty { null }
    consent.witnessIdType = dto.witnessIdType?.trim()?.ifEmpty { null } ?: consent.witnessIdType
    consent.witnessIdNumber = witnessIdNumber
    dto.witnessPhotoData?.trim()?.ifEmpty { null }?.let {
      consent.witnessPhotoData = it
      consent.witnessPhotoHash = sha256(it)
    }
    consent.witnessSignedAt = Instant.now()
    val template = consent.templateId?.let { templateRepository.findById(it).orElse(null) }
    val needsSignature = template?.requiresSignature ?: false
    if (consent.status == "pending_witness" && (!needsSignature || !consent.signatureData.isNullOrBlank())) {
      consent.status = "granted"
    }
    consent.updatedBy = actorId
    consentRepository.save(consent)
    recordHistory(consent, "witnessed", actorId, null)
    return view(id)
  }

  @Transactional
  fun revoke(
    id: UUID,
    dto: ConsentRevokeDto,
    actorId: UUID?,
    hospitalId: UUID?,
  ): ConsentView {
    val consent = resolveConsent(id, hospitalId)
    val effective = Consent.effectiveStatus(consent.status, consent.expiresAt, consent.withdrawnAt, Instant.now(), consent.revokedAt)
    if (effective == "revoked" || effective == "withdrawn") throw IllegalStateException("CONSENT_NOT_ACTIVE")
    val now = Instant.now()
    consent.status = "revoked"
    consent.revokedAt = now
    consent.revocationReason = dto.reason?.trim()?.ifEmpty { null }
    consent.withdrawnAt = now
    consent.withdrawnBy = actorId
    consent.updatedBy = actorId
    consentRepository.save(consent)
    recordHistory(consent, "revoked", actorId, dto.reason)
    publish(
      "consent.revoked",
      consent,
      mapOf("purpose" to consent.purpose, "patientId" to consent.patientId.toString(), "reason" to (dto.reason ?: "REVOKED")),
      consent.signedByName,
    )
    return view(id)
  }

  @Transactional(readOnly = true)
  fun history(
    id: UUID,
    hospitalId: UUID?,
  ): List<ConsentHistoryView> {
    resolveConsent(id, hospitalId)
    return historyRepository.findByConsentIdOrderByVersionNoAsc(id).map(ConsentHistoryView::from)
  }

  @Transactional(readOnly = true)
  fun listForEncounter(
    encounterId: UUID,
    hospitalId: UUID?,
  ): List<ConsentView> {
    val now = Instant.now()
    return consentRepository.findByEncounter(encounterId, hospitalId).map { ConsentView.from(it, optInRepository.findByConsentId(it.id!!), now) }
  }

  @Transactional(readOnly = true)
  fun listForPatient(
    patientId: UUID,
    hospitalId: UUID?,
  ): List<ConsentView> {
    val now = Instant.now()
    return consentRepository
      .findByPatient(patientId, hospitalId)
      .map { ConsentView.from(it, optInRepository.findByConsentId(it.id!!), now) }
  }

  @Transactional(readOnly = true)
  fun getConsent(
    id: UUID,
    hospitalId: UUID?,
  ): ConsentView {
    val consent = resolveConsent(id, hospitalId)
    return ConsentView.from(consent, optInRepository.findByConsentId(id), Instant.now())
  }

  @Transactional
  fun withdraw(
    id: UUID,
    actorId: UUID,
    reason: String?,
    hospitalId: UUID?,
  ): ConsentView {
    val consent = resolveConsent(id, hospitalId)
    if (Consent.effectiveStatus(consent.status, consent.expiresAt, consent.withdrawnAt, Instant.now(), consent.revokedAt) != "granted") {
      throw IllegalArgumentException("CONSENT_NOT_ACTIVE")
    }
    consent.status = "withdrawn"
    consent.withdrawnAt = Instant.now()
    consent.withdrawnBy = actorId
    consent.updatedBy = actorId
    consentRepository.save(consent)
    recordHistory(consent, "withdrawn", actorId, reason)
    publish(
      "consent.withdrawn",
      consent,
      mapOf("purpose" to consent.purpose, "patientId" to consent.patientId.toString(), "reason" to (reason ?: "WITHDRAWN")),
      consent.signedByName,
    )
    return view(id)
  }

  /**
   * Per-channel consent check (chunk item 12): the patient holds an active COMMUNICATIONS consent
   * (granted, not withdrawn, not expired) with that channel opted in.
   */
  @Transactional(readOnly = true)
  fun channelAllowed(
    patientId: UUID,
    channel: String,
    hospitalId: UUID?,
  ): Boolean {
    val now = Instant.now()
    return consentRepository
      .findByPatient(patientId, hospitalId)
      .filter { Consent.effectiveStatus(it.status, it.expiresAt, it.withdrawnAt, now, it.revokedAt) == "granted" }
      .any { consent ->
        consent.purpose == "communications" &&
          optInRepository.findByConsentId(consent.id!!).any { it.channel == channel && it.optedIn }
      }
  }

  /** Printable signed copy: template body, signature, witness ID/photo and the immutable lifecycle trail. */
  @Transactional
  fun signedCopyHtml(
    id: UUID,
    hospitalId: UUID?,
    locale: String? = null,
  ): String {
    val lang = ContentI18nService.requestLocale(locale)
    val consent = resolveConsent(id, hospitalId)
    val tenantId = hospitalId ?: consent.hospitalId

    fun tr(
      key: String,
      source: String,
    ): String = contentI18nService.translate(tenantId, lang, key, source)
    val patient = patientRecordRepository.findById(consent.patientId).orElse(null)
    val template = consent.templateId?.let { templateRepository.findById(it).orElse(null) }
    val hospitalName = consent.hospitalId?.let { hospitalRepository.findById(it).map { h -> h.name }.orElse("Hospital") } ?: "Hospital"
    val history = historyRepository.findByConsentIdOrderByVersionNoAsc(id)
    consent.printCount += 1
    consent.lastPrintedAt = Instant.now()
    consentRepository.save(consent)
    val effective = Consent.effectiveStatus(consent.status, consent.expiresAt, consent.withdrawnAt, Instant.now(), consent.revokedAt)
    val patientName =
      patient?.let { listOf(it.title, it.firstName, it.middleName, it.lastName).filterNotNull().filter { p -> p.isNotBlank() }.joinToString(" ") } ?: ""
    val title = template?.title ?: tr("consent.record_title", "Consent record")
    val body = (template?.body ?: consent.scope ?: "").replace("\n", "<br/>")
    val signatureBlock =
      when {
        consent.signatureData.isNullOrBlank() -> "<p>${tr("consent.no_signature", "No signature captured.")}</p>"

        consent.signatureData!!.startsWith(
          "data:image",
        ) -> "<img alt=\"Signature\" src=\"${escape(consent.signatureData)}\" style=\"max-width:320px;max-height:120px;border:1px solid #999;\" />"

        else -> "<p>${escape(consent.signatureData)}</p>"
      }
    val witnessPhoto =
      if (!consent.witnessPhotoData.isNullOrBlank() && consent.witnessPhotoData!!.startsWith("data:image")) {
        "<img alt=\"Witness photo\" src=\"${escape(consent.witnessPhotoData)}\" style=\"max-width:140px;max-height:140px;border:1px solid #999;\" />"
      } else {
        ""
      }
    val historyRows =
      history.joinToString("") {
        "<tr><td>${it.versionNo}</td><td>${escape(it.eventType)}</td><td>${escape(it.status)}</td>" +
          "<td>${escape(it.witnessName ?: "")}</td><td>${escape(it.signatureHash?.take(16) ?: "")}</td>" +
          "<td>${formatInstant(it.occurredAt)}</td></tr>"
      }
    val lblConsentId = tr("consent.consent_id", "Consent ID")
    val lblPatient = tr("consent.patient", "Patient")
    val lblTypePurpose = tr("consent.type_purpose", "Consent type / purpose")
    val lblProcedure = tr("consent.procedure", "Procedure")
    val lblLanguage = tr("consent.language", "Language")
    val lblStatus = tr("consent.status", "Status")
    val lblTemplateVersion = tr("consent.template_version", "Template version")
    val lblScope = tr("consent.scope", "Scope")
    val lblExpiresAt = tr("consent.expires_at", "Expires at")
    val lblPatientSignature = tr("consent.patient_signature", "Patient / representative signature")
    val lblSignedBy = tr("consent.signed_by", "Signed by")
    val lblSignedAt = tr("consent.signed_at", "Signed at")
    val lblSignatureMethod = tr("consent.signature_method", "Signature method")
    val lblSignatureHash = tr("consent.signature_hash", "Signature hash (SHA-256)")
    val lblWitness = tr("consent.witness", "Witness")
    val lblWitnessName = tr("consent.witness_name", "Witness name")
    val lblRelation = tr("consent.relation", "Relation")
    val lblIdTypeNumber = tr("consent.id_type_number", "ID type / number")
    val lblWitnessedAt = tr("consent.witnessed_at", "Witnessed at")
    val lblWitnessPhotoHash = tr("consent.witness_photo_hash", "Witness photo hash")
    val lblLifecycleTrail = tr("consent.lifecycle_trail", "Consent lifecycle trail")
    val lblVersion = tr("consent.version", "Version")
    val lblEvent = tr("consent.event", "Event")
    val lblAt = tr("consent.at", "At")
    val lblPrintedCopy = tr("consent.printed_copy_generated", "Printed copy generated")
    val lblPrintNumber = tr("consent.print_number", "print #")
    val lblWitnessSignature = tr("consent.witness_signature", "Witness signature")
    val lblClinicianSignature = tr("consent.clinician_signature", "Clinician / authorised signatory")
    val lblStatutoryFormat = tr("consent.statutory_format", "Statutory format")
    val statutorySuffix = consent.statutoryFormCode?.let { " - $lblStatutoryFormat: ${escape(it)}" } ?: ""
    return """
      <!doctype html>
      <html lang="${escape(lang)}">
      <head>
        <meta charset="utf-8" />
        <title>${escape(title)}</title>
        <style>
          body { font-family: Georgia, 'Times New Roman', serif; color: #111; margin: 32px; }
          h1 { font-size: 20px; margin: 0 0 4px; }
          h2 { font-size: 15px; margin: 20px 0 6px; }
          .muted { color: #555; margin: 0 0 18px; }
          table { width: 100%; border-collapse: collapse; margin: 12px 0; }
          th, td { border: 1px solid #999; padding: 8px 10px; text-align: left; vertical-align: top; font-size: 14px; }
          th { width: 30%; background: #f5f5f5; font-weight: 600; }
          .body-box { border: 1px solid #999; padding: 12px; margin: 10px 0; font-size: 14px; line-height: 1.5; }
          .sign { display: flex; gap: 32px; margin-top: 28px; }
          .sign > div { flex: 1; border-top: 1px solid #999; padding-top: 6px; font-size: 13px; }
          @media print { body { margin: 12mm; } }
        </style>
      </head>
      <body>
        <h1>${escape(title)}</h1>
        <p class="muted">${escape(hospitalName)}$statutorySuffix</p>
        <table>
          <tr><th>$lblConsentId</th><td>${escape(consent.id?.toString() ?: "")}</td></tr>
          <tr><th>$lblPatient</th><td>${escape(patientName)} (MRN ${escape(patient?.mrn ?: "")})</td></tr>
          <tr><th>$lblTypePurpose</th><td>${escape(consent.consentType ?: "general")} / ${escape(consent.purpose)}</td></tr>
          <tr><th>$lblProcedure</th><td>${escape(consent.procedureName ?: "")} ${escape(consent.procedureCode?.let { "($it)" } ?: "")}</td></tr>
          <tr><th>$lblLanguage</th><td>${escape(consent.language)}</td></tr>
          <tr><th>$lblStatus</th><td>${escape(effective)}</td></tr>
          <tr><th>$lblTemplateVersion</th><td>${escape(consent.templateVersion?.toString() ?: "")}</td></tr>
          <tr><th>$lblScope</th><td>${escape(consent.scope ?: "")}</td></tr>
          <tr><th>$lblExpiresAt</th><td>${formatInstant(consent.expiresAt)}</td></tr>
        </table>
        <div class="body-box">$body</div>
        <h2>$lblPatientSignature</h2>
        <table>
          <tr><th>$lblSignedBy</th><td>${escape(consent.signedByName ?: "")}</td></tr>
          <tr><th>$lblSignedAt</th><td>${formatInstant(consent.signedAt)}</td></tr>
          <tr><th>$lblSignatureMethod</th><td>${escape(consent.signatureMethod ?: "")}</td></tr>
          <tr><th>$lblSignatureHash</th><td>${escape(consent.signatureHash ?: "")}</td></tr>
        </table>
        $signatureBlock
        <h2>$lblWitness</h2>
        <table>
          <tr><th>$lblWitnessName</th><td>${escape(consent.witnessName ?: "")}</td></tr>
          <tr><th>$lblRelation</th><td>${escape(consent.witnessRelation ?: "")}</td></tr>
          <tr><th>$lblIdTypeNumber</th><td>${escape(consent.witnessIdType ?: "")} / ${escape(consent.witnessIdNumber ?: "")}</td></tr>
          <tr><th>$lblWitnessedAt</th><td>${formatInstant(consent.witnessSignedAt)}</td></tr>
          <tr><th>$lblWitnessPhotoHash</th><td>${escape(consent.witnessPhotoHash ?: "")}</td></tr>
        </table>
        $witnessPhoto
        <h2>$lblLifecycleTrail</h2>
        <table>
          <tr><th>$lblVersion</th><th>$lblEvent</th><th>$lblStatus</th><th>$lblWitness</th><th>$lblSignatureHash</th><th>$lblAt</th></tr>
          $historyRows
        </table>
        <p class="muted">$lblPrintedCopy ${formatInstant(Instant.now())} ($lblPrintNumber${consent.printCount}).</p>
        <div class="sign">
          <div>$lblPatientSignature</div>
          <div>$lblWitnessSignature</div>
          <div>$lblClinicianSignature</div>
        </div>
        <script>window.onload = function () { window.print(); };</script>
      </body>
      </html>
      """.trimIndent()
  }

  private fun formatInstant(value: Instant?): String =
    value?.let {
      java.time.format.DateTimeFormatter
        .ofPattern("dd MMM yyyy HH:mm")
        .withZone(java.time.ZoneId.of("Asia/Kolkata"))
        .format(it)
    } ?: ""

  private fun escape(value: String?): String =
    (value ?: "")
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")

  private fun resolveConsent(
    id: UUID,
    hospitalId: UUID?,
  ): Consent =
    if (hospitalId == null) {
      consentRepository.findById(id).orElseThrow { IllegalArgumentException("CONSENT_NOT_FOUND") }
    } else {
      val consent = consentRepository.findById(id).orElse(null)
      if (consent == null || consent.hospitalId != hospitalId) throw IllegalArgumentException("CONSENT_NOT_FOUND") else consent
    }

  private fun view(id: UUID): ConsentView {
    val consent = consentRepository.findById(id).orElseThrow { IllegalStateException("CONSENT_ID_MISSING") }
    return ConsentView.from(consent, optInRepository.findByConsentId(id), Instant.now())
  }

  private fun recordHistory(
    consent: Consent,
    eventType: String,
    actorId: UUID?,
    note: String?,
  ) {
    val consentId = consent.id ?: return
    val nextVersion = (historyRepository.countByConsentId(consentId) + 1).toInt()
    historyRepository.save(
      ConsentHistory(
        hospitalId = consent.hospitalId,
        consentId = consentId,
        versionNo = nextVersion,
        eventType = eventType,
        status = consent.status,
        language = consent.language,
        scope = consent.scope,
        signatureHash = consent.signatureHash,
        witnessName = consent.witnessName,
        note = note?.take(400),
        actorId = actorId,
        occurredAt = Instant.now(),
      ).also { it.createdBy = actorId },
    )
  }

  private fun sha256(value: String): String =
    MessageDigest
      .getInstance("SHA-256")
      .digest(value.toByteArray())
      .joinToString("") { "%02x".format(it) }

  private fun publish(
    eventType: String,
    consent: Consent,
    payload: Map<String, Any?>,
    signedByName: String?,
  ) {
    // Fan-out to the capturing clinician so the fabric records the consent journey in-app too.
    val recipients = listOfNotNull(consent.createdBy, consent.withdrawnBy).distinct()
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "consent-service",
        entityType = "consent",
        entityId = consent.id ?: throw IllegalStateException("CONSENT_ID_MISSING"),
        hospitalId = consent.hospitalId,
        payload = payload + mapOf("signedBy" to signedByName),
        recipientIds = recipients,
      ),
    )
  }
}
