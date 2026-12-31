package com.squamed.core.identity.api

import com.squamed.core.commandcentre.api.CommandCentreController
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.workspace.api.WorkspaceController
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.springframework.security.access.prepost.PreAuthorize

class PermissionCoverageTest {
  private fun method(
    type: Class<*>,
    name: String,
  ) = type.declaredMethods.first { it.name == name }

  private fun assertAuthenticated(
    type: Class<*>,
    vararg methods: String,
  ) {
    methods.forEach { name ->
      val annotation = method(type, name).getAnnotation(PreAuthorize::class.java)
      assertNotNull(annotation, "${type.simpleName}.$name must require authentication")
      assertEquals("isAuthenticated()", annotation!!.value)
    }
  }

  @Test
  fun `command centre endpoints require report read permission`() {
    listOf("overview", "alerts").forEach { name ->
      val permission = method(CommandCentreController::class.java, name).getAnnotation(RequiresPermission::class.java)
      assertNotNull(permission, "CommandCentreController.$name must require a permission")
      assertEquals("report:read:report", permission!!.value)
    }
  }

  @Test
  fun `self-scoped controllers require an authenticated caller`() {
    assertAuthenticated(WorkspaceController::class.java, "cockpit")
    assertAuthenticated(ProfileController::class.java, "mine", "updateMine")
    assertAuthenticated(DeviceController::class.java, "listDevices", "revokeDevice")
  }

  @Test
  fun `public auth entry points stay unannotated and authenticated auth endpoints require a session`() {
    listOf("login", "refresh", "verifyMfa", "beginEnrollment", "confirmEnrollment").forEach { name ->
      assertNull(method(AuthController::class.java, name).getAnnotation(RequiresPermission::class.java), "AuthController.$name must stay public")
      assertNull(method(AuthController::class.java, name).getAnnotation(PreAuthorize::class.java), "AuthController.$name must stay public")
    }
    assertAuthenticated(AuthController::class.java, "me", "logout", "setupMfa", "beginMfaSetup", "recoveryCodes", "regenerateRecoveryCodes")
  }
}
