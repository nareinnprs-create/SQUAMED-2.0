package com.squamed.core.pharmacy.service

/** Schedule H / H1 / X / NDPS OPD register rules. */
object OpdSaleComplianceRules {
  val REGISTER_SCHEDULES = setOf("H", "H1", "X", "NDPS")
  val CONTROLLED_SCHEDULES = setOf("X", "NDPS")

  fun requiresRegister(schedule: String): Boolean = schedule.trim().uppercase() in REGISTER_SCHEDULES

  fun requiresSecondAuthorizer(schedules: Collection<String>): Boolean = schedules.any { it.trim().uppercase() in CONTROLLED_SCHEDULES }

  fun requiresPrescription(schedule: String): Boolean = schedule.trim().uppercase() in REGISTER_SCHEDULES
}
