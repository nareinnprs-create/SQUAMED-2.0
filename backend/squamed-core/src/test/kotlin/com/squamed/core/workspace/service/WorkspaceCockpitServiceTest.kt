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
    assertTrue(ids.containsAll(listOf("home", "pharmacy", "procurement", "master-data", "patients", "billing")))
    assertFalse(ids.contains("emergency"))
    assertFalse(ids.contains("settings"))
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
    assertTrue(ids.containsAll(listOf("home", "nursing", "emergency")))
    assertFalse(ids.contains("billing"))
    assertFalse(ids.contains("settings"))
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
    assertTrue(ids.containsAll(listOf("home", "patients", "laboratory", "audit")))
    assertFalse(ids.contains("developer"))
    assertFalse(ids.contains("platform-ops"))
    assertFalse(ids.contains("settings"))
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
    assertTrue(ids.containsAll(listOf("home", "emergency", "consult", "worklists")))
    assertEquals("Emergency", view.department)
    assertTrue(view.scope.locations.contains("EMERGENCY"))
  }

  @Test
  fun `no accessible modules falls back to dashboard landing path`() {
    val view = service.cockpit(userId, hospitalId)

    assertTrue(view.modules.isEmpty())
    assertEquals("/dashboard", view.landingPath)
  }

  @Test
  fun `every V443 seeded role is mapped to canonical modules and never exposes settings`() {
    val v443Roles =
      listOf(
        "AI_GOVERNANCE_OFFICER",
        "AMBULANCE_EMT",
        "ASHA",
        "BIOMEDICAL_ENGINEER",
        "BLOOD_BANK_TECHNICIAN",
        "CISO",
        "COMMUNITY_HEALTH_WORKER",
        "DIALYSIS_TECHNICIAN",
        "DIETITIAN",
        "DOCTOR",
        "DPO",
        "EMERGENCY_NURSE",
        "EMERGENCY_PHYSICIAN",
        "FINANCE_MANAGER",
        "FRONT_DESK",
        "HOUSEKEEPING_SUPERVISOR",
        "HR_ADMIN",
        "ICU_MANAGER",
        "ICU_NURSE",
        "ICU_PHYSICIAN",
        "IT_ADMIN",
        "KITCHEN_STAFF",
        "LABOUR_ROOM_NURSE",
        "NABH",
        "NABH_COORDINATOR",
        "NEONATOLOGIST",
        "NEPHROLOGIST",
        "NURSE",
        "OBSTETRICIAN",
        "ONCOLOGIST",
        "ONCOLOGY_NURSE",
        "OT_NURSE",
        "PAEDIATRICIAN",
        "PROGRAM_COORDINATOR",
        "PROGRAM_MANAGER",
        "QMS_OFFICER",
        "QUALITY_HEAD",
        "RECEPTIONIST",
        "SECURITY_OFFICER",
        "TRANSPLANT_COORDINATOR",
        "WARD_MANAGER",
        "WARD_NURSE",
      )
    v443Roles.forEach { role ->
      every { userAccessService.accessFor(userId) } returns UserAccess(setOf(role), setOf("*:*:*"))
      val view = service.cockpit(userId, hospitalId)
      val ids = view.modules.map { it.id }
      assertTrue(ids.contains("home"), "$role should get home")
      assertFalse(ids.contains("settings"), "$role must not expose settings")
      assertFalse(ids.contains("announcements"), "$role must not expose dead announcements")
      assertTrue(ids.size < 150, "$role fell back to the full module catalog (${ids.size})")
    }
  }

  @Test
  fun `admin retains settings module`() {
    every { userAccessService.accessFor(userId) } returns UserAccess(setOf("HOSPITAL_ADMIN"), setOf("*:*:*"))
    val ids = service.cockpit(userId, hospitalId).modules.map { it.id }
    assertTrue(ids.contains("settings"))
    assertFalse(ids.contains("platform-ops"))
  }
}
