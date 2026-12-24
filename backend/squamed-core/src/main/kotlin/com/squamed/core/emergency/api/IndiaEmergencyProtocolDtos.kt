package com.squamed.core.emergency.api

import com.squamed.core.emergency.domain.IndiaProtocolApplication
import com.squamed.core.emergency.domain.IndiaProtocolTemplate
import java.time.Instant
import java.util.UUID

data class IndiaProtocolStepDto(
  val step: Int,
  val title: String,
  val detail: String,
  val critical: Boolean = false,
)

data class IndiaProtocolTemplateView(
  val code: String,
  val name: String,
  val category: String,
  val description: String?,
  val steps: List<IndiaProtocolStepDto>,
  val firstLineDrugs: List<String>,
  val escalation: String?,
  val isActive: Boolean,
  val sortOrder: Int,
) {
  companion object {
    fun from(
      e: IndiaProtocolTemplate,
      steps: List<IndiaProtocolStepDto>,
      drugs: List<String>,
    ) = IndiaProtocolTemplateView(
      e.code,
      e.name,
      e.category,
      e.description,
      steps,
      drugs,
      e.escalation,
      e.isActive,
      e.sortOrder,
    )
  }
}

data class IndiaProtocolApplyDto(
  val registrationId: UUID? = null,
  val patientId: UUID? = null,
  val notes: String? = null,
)

data class IndiaProtocolStepUpdateDto(
  val step: Int? = null,
  val completed: Boolean? = null,
)

data class IndiaProtocolApplicationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val registrationId: UUID?,
  val patientId: UUID?,
  val protocolCode: String,
  val status: String,
  val stepsCompleted: List<Int>,
  val appliedBy: UUID?,
  val appliedAt: Instant?,
  val completedAt: Instant?,
  val notes: String?,
  val template: IndiaProtocolTemplateView?,
) {
  companion object {
    fun from(
      e: IndiaProtocolApplication,
      stepsCompleted: List<Int>,
      template: IndiaProtocolTemplateView?,
    ) = IndiaProtocolApplicationView(
      e.id,
      e.hospitalId,
      e.registrationId,
      e.patientId,
      e.protocolCode,
      e.status,
      stepsCompleted,
      e.appliedBy,
      e.appliedAt,
      e.completedAt,
      e.notes,
      template,
    )
  }
}
