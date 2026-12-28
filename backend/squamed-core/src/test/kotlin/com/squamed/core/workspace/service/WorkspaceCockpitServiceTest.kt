package com.squamed.core.workspace.service

import com.squamed.core.identity.service.UserAccess
import com.squamed.core.identity.service.UserAccessService
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.UUID

class WorkspaceCockpitServiceTest {
  private val userAccessService = mockk<UserAccessService>()
  private val service = WorkspaceCockpitService(userAccessService)
  private val userId = UUID.randomUUID()
  private val hospitalId = UUID.randomUUID()

  @BeforeEach
  fun setUp() {
    every { userAccessService.accessFor(userId) } returns UserAccess(emptySet(), emptySet())
  }

  @Test
  fun `pharmacist sees only allowed modules and gets pharmacy scope`() {
    every { userAccessService.accessFor(userId) } returns
      UserAccess(
        roles = setOf("PHARMACIST"),
        permissions =
          setOf(
            "pharmacy:read:stock",
            "ops:read:ops",
            "master-data:read:catalog",
            "patient:read:patient",
            "billing:read:invoice",
          ),
      )

    val view = service.cockpit(userId, hospitalId)

    val ids = view.modules.map { it.id }
    assertTrue(ids.containsAll(listOf("pharmacy", "procurement", "master-data", "patients", "billing")))
    assertFalse(ids.contains("emergency"))
    assertEquals("Pharmacy", view.department)
    assertTrue(view.scope.locations.contains("MAIN"))
    assertTrue(view.scope.locations.size > 1)
    assertEquals(hospitalId, view.hospitalId)
  }

  @Test
  fun `permission filters module inside role allowlist`() {
    every { userAccessService.accessFor(userId) } returns
      UserAccess(
        roles = setOf("NURSE"),
        permissions = setOf("nursing:read:nursing", "emergency:read:emergency", "billing:read:invoice"),
      )

    val view = service.cockpit(userId, hospitalId)

    val ids = view.modules.map { it.id }
    assertTrue(ids.containsAll(listOf("nursing", "emergency")))
    assertFalse(ids.contains("billing"))
    assertEquals("Nursing", view.department)
  }

  @Test
  fun `read only viewer gets read modules only`() {
    every { userAccessService.accessFor(userId) } returns
      UserAccess(
        roles = setOf("READ_ONLY_VIEWER"),
        permissions = setOf("patient:read:patient", "laboratory:read:lab", "audit:read:audit"),
      )

    val view = service.cockpit(userId, hospitalId)

    val ids = view.modules.map { it.id }
    assertTrue(ids.containsAll(listOf("patients", "laboratory", "audit")))
    assertFalse(ids.contains("developer"))
    assertFalse(ids.contains("platform-ops"))
  }

  @Test
  fun `unknown role falls back to permission filtering and landing path skips hidden dashboard`() {
    every { userAccessService.accessFor(userId) } returns
      UserAccess(
        roles = setOf("CUSTOM_ROLE"),
        permissions = setOf("emergency:read:emergency"),
      )

    val view = service.cockpit(userId, hospitalId)

    val ids = view.modules.map { it.id }
    assertTrue(ids.contains("emergency"))
    assertFalse(ids.contains("pharmacy"))
    assertEquals("/emergency", view.landingPath)
    assertEquals("CUSTOM_ROLE", view.roleCodes.single())
  }

  @Test
  fun `seeded front desk and emergency roles get a role home department`() {
    every { userAccessService.accessFor(userId) } returns
      UserAccess(
        roles = setOf("EMERGENCY_PHYSICIAN"),
        permissions = setOf("emergency:read:emergency", "encounter:read:encounter", "worklist:read:worklist"),
      )

    val view = service.cockpit(userId, hospitalId)

    val ids = view.modules.map { it.id }
    assertTrue(ids.containsAll(listOf("emergency", "consult", "worklists")))
    assertEquals("Emergency", view.department)
    assertTrue(view.scope.locations.contains("EMERGENCY"))
  }

  @Test
  fun `no accessible modules falls back to dashboard landing path`() {
    val view = service.cockpit(userId, hospitalId)

    assertTrue(view.modules.isEmpty())
    assertEquals("/dashboard", view.landingPath)
  }
}
