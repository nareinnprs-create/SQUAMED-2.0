package com.squamed.core.notification.service

import com.squamed.core.notification.api.NotificationTemplateUpsertDto
import com.squamed.core.notification.api.NotificationTemplateView
import com.squamed.core.notification.domain.NotificationTemplate
import com.squamed.core.notification.repository.NotificationTemplateRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

data class RenderedTemplate(
  val code: String,
  val title: String,
  val body: String,
)

private data class DefaultTemplate(
  val code: String,
  val name: String,
  val subject: String,
  val body: String,
)

/**
 * Notification templates (V225): five seeded defaults, overridable per hospital. Placeholders use
 * {{variable}} and unresolved placeholders render empty rather than leaking braces to a patient.
 */
@Service
class NotificationTemplateService(
  private val repository: NotificationTemplateRepository,
) {
  companion object {
    private val DEFAULTS =
      listOf(
        DefaultTemplate(
          "appointment_confirmation",
          "Appointment confirmation",
          "Appointment confirmed",
          "Dear {{patientName}}, your appointment at {{hospitalName}} is confirmed for {{appointmentTime}}. Reference: {{appointmentId}}.",
        ),
        DefaultTemplate(
          "visit_token",
          "Visit / token",
          "Visit token {{tokenNumber}}",
          "Dear {{patientName}}, your visit at {{hospitalName}} is registered. Token: {{tokenNumber}}. Reference: {{visitNumber}}.",
        ),
        DefaultTemplate(
          "discharge_summary",
          "Discharge summary",
          "Discharge summary ready",
          "Dear {{patientName}}, you were discharged from {{hospitalName}} on {{dischargeDate}}. {{summary}} Follow-up: {{followUpPlan}}. Instructions: {{instructions}}.",
        ),
        DefaultTemplate(
          "critical_lab_alert",
          "Critical lab alert",
          "Urgent lab result",
          "Dear {{patientName}}, an urgent laboratory result ({{testName}}: {{resultValue}}) needs attention. Please contact {{hospitalName}} immediately.",
        ),
        DefaultTemplate(
          "payment_receipt",
          "Payment receipt",
          "Payment receipt {{invoiceNumber}}",
          "Dear {{patientName}}, we received {{amountPaid}} against invoice {{invoiceNumber}} at {{hospitalName}}. Outstanding balance: {{amountDue}}.",
        ),
      )

    private val PLACEHOLDER = Regex("\\{\\{\\s*([A-Za-z0-9_]+)\\s*\\}\\}")

    fun renderText(
      template: String,
      variables: Map<String, String>,
    ): String = PLACEHOLDER.replace(template) { match -> variables[match.groupValues[1]] ?: "" }
  }

  @Transactional(readOnly = true)
  fun list(hospitalId: UUID?): List<NotificationTemplateView> {
    val overrides = hospitalId?.let { repository.findByHospitalIdOrderByCodeAsc(it) }?.associateBy { it.code } ?: emptyMap()
    val globals = repository.findByHospitalIdIsNullOrderByCodeAsc().associateBy { it.code }
    val codes = (DEFAULTS.map { it.code } + globals.keys + overrides.keys).distinct().sorted()
    return codes.map { code ->
      val override = overrides[code]
      val global = globals[code]
      val default = DEFAULTS.firstOrNull { it.code == code }
      when {
        override != null -> {
          NotificationTemplateView(override.id, override.code, override.name, override.subject, override.body, override.enabled, true)
        }

        global != null -> {
          NotificationTemplateView(global.id, global.code, global.name, global.subject, global.body, global.enabled, false)
        }

        default != null -> {
          NotificationTemplateView(null, default.code, default.name, default.subject, default.body, true, false)
        }

        else -> {
          error("unreachable template code $code")
        }
      }
    }
  }

  @Transactional
  fun upsert(
    hospitalId: UUID,
    code: String,
    dto: NotificationTemplateUpsertDto,
    actorId: UUID?,
  ): NotificationTemplateView {
    val normalized = code.trim().lowercase()
    if (normalized.isBlank()) throw IllegalArgumentException("NOTIFICATION_TEMPLATE_CODE_REQUIRED")
    val existing = repository.findFirstByCodeAndHospitalId(normalized, hospitalId)
    val fallback = existing ?: repository.findFirstByCodeAndHospitalIdIsNull(normalized)
    val default = DEFAULTS.firstOrNull { it.code == normalized }
    val entity =
      existing?.also {
        dto.name
          ?.trim()
          ?.takeIf { name -> name.isNotEmpty() }
          ?.let { name -> it.name = name }
        dto.subject?.let { subject -> it.subject = subject.trim().ifEmpty { null } }
        dto.body?.let { body -> if (body.isNotBlank()) it.body = body }
        dto.enabled?.let { enabled -> it.enabled = enabled }
        it.updatedBy = actorId
      } ?: NotificationTemplate(
        hospitalId = hospitalId,
        code = normalized,
        name = dto.name?.trim()?.ifEmpty { null } ?: fallback?.name ?: default?.name ?: normalized,
        subject = dto.subject?.trim()?.ifEmpty { null } ?: fallback?.subject ?: default?.subject,
        body =
          dto.body?.takeIf { it.isNotBlank() } ?: fallback?.body ?: default?.body
            ?: throw IllegalArgumentException("NOTIFICATION_TEMPLATE_BODY_REQUIRED"),
        enabled = dto.enabled ?: true,
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    val saved = repository.save(entity)
    return NotificationTemplateView(saved.id, saved.code, saved.name, saved.subject, saved.body, saved.enabled, true)
  }

  @Transactional(readOnly = true)
  fun render(
    hospitalId: UUID?,
    code: String,
    variables: Map<String, String>,
  ): RenderedTemplate {
    val normalized = code.trim().lowercase()
    val template = resolve(hospitalId, normalized) ?: throw IllegalArgumentException("NOTIFICATION_TEMPLATE_NOT_FOUND: $normalized")
    if (!template.enabled) throw IllegalArgumentException("NOTIFICATION_TEMPLATE_DISABLED: $normalized")
    return RenderedTemplate(
      code = normalized,
      title = renderText(template.subject?.ifBlank { template.name } ?: template.name, variables),
      body = renderText(template.body, variables),
    )
  }

  @Transactional(readOnly = true)
  fun preview(
    hospitalId: UUID?,
    code: String,
    variables: Map<String, String>,
  ): RenderedTemplate {
    val normalized = code.trim().lowercase()
    val template = resolve(hospitalId, normalized) ?: throw IllegalArgumentException("NOTIFICATION_TEMPLATE_NOT_FOUND: $normalized")
    return RenderedTemplate(
      code = normalized,
      title = renderText(template.subject?.ifBlank { template.name } ?: template.name, variables),
      body = renderText(template.body, variables),
    )
  }

  /** Removes a hospital override so the global/default template applies again. */
  @Transactional
  fun resetOverride(
    hospitalId: UUID,
    code: String,
  ): Boolean {
    val normalized = code.trim().lowercase()
    val override = repository.findFirstByCodeAndHospitalId(normalized, hospitalId) ?: return false
    repository.delete(override)
    return true
  }

  private data class ResolvedTemplate(
    val subject: String?,
    val body: String,
    val enabled: Boolean,
    val name: String,
  )

  private fun resolve(
    hospitalId: UUID?,
    code: String,
  ): ResolvedTemplate? {
    val override = hospitalId?.let { repository.findFirstByCodeAndHospitalId(code, it) }
    if (override != null) return ResolvedTemplate(override.subject, override.body, override.enabled, override.name)
    val global = repository.findFirstByCodeAndHospitalIdIsNull(code)
    if (global != null) return ResolvedTemplate(global.subject, global.body, global.enabled, global.name)
    return DEFAULTS.firstOrNull { it.code == code }?.let { ResolvedTemplate(it.subject, it.body, true, it.name) }
  }
}
