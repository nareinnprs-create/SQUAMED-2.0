package com.squamed.core.configstudio.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.configstudio.domain.ConfigTemplate
import java.time.Instant
import java.util.UUID

data class ConfigTemplateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val templateKey: String,
  val name: String,
  val category: String,
  val version: Int,
  val status: String,
  val definition: JsonNode,
  val description: String?,
  val publishedAt: Instant?,
  val publishedBy: UUID?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConfigTemplate) =
      ConfigTemplateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        templateKey = entity.templateKey,
        name = entity.name,
        category = entity.category,
        version = entity.templateVersion,
        status = entity.status,
        definition = entity.definition,
        description = entity.description,
        publishedAt = entity.publishedAt,
        publishedBy = entity.publishedBy,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CreateConfigTemplateRequest(
  val templateKey: String? = null,
  val name: String? = null,
  val category: String? = null,
  val definition: JsonNode? = null,
  val description: String? = null,
)

data class UpdateConfigTemplateRequest(
  val name: String? = null,
  val description: String? = null,
  val definition: JsonNode? = null,
)
