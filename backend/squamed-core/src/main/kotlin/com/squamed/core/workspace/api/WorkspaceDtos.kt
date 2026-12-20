package com.squamed.core.workspace.api

import java.util.UUID

data class CockpitModuleView(
  val id: String,
  val label: String,
  val path: String,
  val permission: String? = null,
)

data class CockpitActionView(
  val id: String,
  val label: String,
  val path: String,
  val permission: String? = null,
)

data class CockpitScopeView(
  val hospitalId: UUID?,
  val department: String,
  val locations: List<String>,
)

data class CockpitView(
  val roleCodes: List<String>,
  val hospitalId: UUID?,
  val department: String,
  val landingPath: String,
  val modules: List<CockpitModuleView>,
  val actions: List<CockpitActionView>,
  val scope: CockpitScopeView,
)
