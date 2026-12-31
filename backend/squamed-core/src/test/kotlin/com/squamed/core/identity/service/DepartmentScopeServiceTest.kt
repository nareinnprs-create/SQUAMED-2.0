package com.squamed.core.identity.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.hospitalconfig.domain.Department
import com.squamed.core.hospitalconfig.repository.DepartmentRepository
import com.squamed.core.identity.domain.Role
import com.squamed.core.identity.domain.UserRole
import com.squamed.core.identity.repository.UserRoleRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class DepartmentScopeServiceTest {
  private val userRoleRepository = mockk<UserRoleRepository>()
  private val departmentRepository = mockk<DepartmentRepository>(relaxed = true)
  private val service = DepartmentScopeService(userRoleRepository, departmentRepository)
  private val userId = UUID.randomUUID()
  private val hospitalId = UUID.randomUUID()
  private val mapper = ObjectMapper()

  private fun role(name: String) = Role(name = name, displayName = name, isSystem = true)

  private fun assignment(
    roleName: String,
    departmentId: UUID? = null,
    scopeJson: String? = null,
  ): UserRole =
    UserRole(
      userId = userId,
      role = role(roleName),
      hospitalId = hospitalId,
      departmentId = departmentId,
      scope = scopeJson?.let { mapper.readTree(it) },
    )

  @Test
  fun `admin roles bypass department and location checks`() {
    every { userRoleRepository.findActiveRolesForUser(userId) } returns listOf(assignment("HOSPITAL_ADMIN"))
    assertTrue(service.canAccessDepartment(userId, "RADIOLOGY", hospitalId))
    assertTrue(service.canAccessLocation(userId, "ONCOLOGY_DAYCARE"))
    assertEquals(DepartmentScopeService.ALL_PHARMACY_LOCATIONS, service.allowedLocations(userId))
  }

  @Test
  fun `explicit department assignment allows its code and denies another department`() {
    val department =
      Department(hospitalId = hospitalId, name = "Emergency", code = "EMER", type = "emergency").apply {
        id = UUID.randomUUID()
      }
    every { userRoleRepository.findActiveRolesForUser(userId) } returns
      listOf(assignment("EMERGENCY_PHYSICIAN", departmentId = department.id))
    every { departmentRepository.findAllById(setOf(department.id!!)) } returns listOf(department)

    assertTrue(service.canAccessDepartment(userId, "EMER", hospitalId))
    assertTrue(service.canAccessDepartment(userId, "Emergency", hospitalId))
    assertFalse(service.canAccessDepartment(userId, "RADIOLOGY", hospitalId))
    assertTrue(service.canAccessLocation(userId, "EMERGENCY"))
    assertFalse(service.canAccessLocation(userId, "MAIN"))
  }

  @Test
  fun `unscoped legacy user keeps hospital-wide department access`() {
    every { userRoleRepository.findActiveRolesForUser(userId) } returns listOf(assignment("DOCTOR"))
    assertTrue(service.canAccessDepartment(userId, "IPD", hospitalId))
    assertTrue(service.canAccessDepartment(userId, "PHARMACY", hospitalId))
  }

  @Test
  fun `scope json locations override role default locations`() {
    every { userRoleRepository.findActiveRolesForUser(userId) } returns
      listOf(assignment("PHARMACIST", scopeJson = """{"locations":["EMERGENCY","OT"]}"""))

    assertEquals(setOf("EMERGENCY", "OT"), service.allowedLocations(userId))
    assertTrue(service.canAccessLocation(userId, "emergency"))
    assertFalse(service.canAccessLocation(userId, "MAIN"))
  }

  @Test
  fun `pharmacist role maps to every satellite location`() {
    every { userRoleRepository.findActiveRolesForUser(userId) } returns listOf(assignment("PHARMACIST"))
    val locations = service.allowedLocations(userId)
    assertTrue(locations.containsAll(DepartmentScopeService.ALL_PHARMACY_LOCATIONS))
    assertTrue(service.canAccessLocation(userId, "ONCOLOGY_DAYCARE"))
  }

  @Test
  fun `role based locations stay narrow for theatre and emergency seats`() {
    every { userRoleRepository.findActiveRolesForUser(userId) } returns listOf(assignment("SURGEON"))
    assertTrue(service.canAccessLocation(userId, "OT"))
    assertFalse(service.canAccessLocation(userId, "EMERGENCY"))

    every { userRoleRepository.findActiveRolesForUser(userId) } returns listOf(assignment("AMBULANCE_EMT"))
    assertTrue(service.canAccessLocation(userId, "EMERGENCY"))
    assertFalse(service.canAccessLocation(userId, "OT"))
  }
}
