package com.squamed.core.formkit.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "form_draft", schema = "formkit")
class FormKitDraft(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "form_code", nullable = false, length = 80)
  var formCode: String,
  @Column(name = "entity_ref", length = 160)
  var entityRef: String? = null,
  @Column(name = "payload_json", columnDefinition = "text")
  var payloadJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "validation_rule", schema = "formkit")
class FormKitValidationRule(
  hospitalId: UUID,
  @Column(name = "form_code", nullable = false, length = 80)
  var formCode: String,
  @Column(name = "field_key", nullable = false, length = 120)
  var fieldKey: String,
  @Column(name = "rule_type", nullable = false, length = 20)
  var ruleType: String,
  @Column(name = "rule_value", columnDefinition = "text")
  var ruleValue: String? = null,
  @Column(name = "message", length = 300)
  var message: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "wizard_definition", schema = "formkit")
class FormKitWizardDefinition(
  hospitalId: UUID,
  @Column(name = "wizard_code", nullable = false, length = 80)
  var wizardCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "steps_json", columnDefinition = "text")
  var stepsJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "wizard_run", schema = "formkit")
class FormKitWizardRun(
  hospitalId: UUID,
  @Column(name = "wizard_code", nullable = false, length = 80)
  var wizardCode: String,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "entity_ref", length = 160)
  var entityRef: String? = null,
  @Column(name = "current_step", nullable = false)
  var currentStep: Int = 1,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IN_PROGRESS",
  @Column(name = "payload_json", columnDefinition = "text")
  var payloadJson: String? = null,
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "picker_registry", schema = "formkit")
class FormKitPickerRegistry(
  hospitalId: UUID,
  @Column(name = "picker_code", nullable = false, length = 80)
  var pickerCode: String,
  @Column(name = "label", nullable = false, length = 160)
  var label: String,
  @Column(name = "source_url", length = 240)
  var sourceUrl: String? = null,
  @Column(name = "search_fields", length = 300)
  var searchFields: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "unsaved_guard_log", schema = "formkit")
class FormKitUnsavedGuardLog(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "form_code", nullable = false, length = 80)
  var formCode: String,
  @Column(name = "action", nullable = false, length = 80)
  var action: String,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "LOGGED",
) : HospitalScopedEntity(hospitalId)
