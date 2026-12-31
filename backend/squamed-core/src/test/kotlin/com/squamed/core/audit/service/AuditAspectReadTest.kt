package com.squamed.core.audit.service

import com.fasterxml.jackson.databind.ObjectMapper
import io.mockk.every
import io.mockk.mockk
import org.aspectj.lang.ProceedingJoinPoint
import org.aspectj.lang.reflect.MethodSignature
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes

class AuditAspectReadTest {
  private val recorder = mockk<AuditRecorder>(relaxed = true)
  private val aspect = AuditAspect(recorder, ObjectMapper())
  private val recorded = mutableListOf<List<Any?>>()

  @AfterEach
  fun tearDown() {
    RequestContextHolder.resetRequestAttributes()
  }

  private fun joinPoint(
    methodName: String,
    args: Array<Any> = emptyArray(),
  ): ProceedingJoinPoint {
    val signature = mockk<MethodSignature>()
    every { signature.declaringType } returns PatientController::class.java
    every { signature.name } returns methodName
    val point = mockk<ProceedingJoinPoint>()
    every { point.signature } returns signature
    every { point.args } returns args
    every { point.proceed() } returns mapOf("ok" to true)
    return point
  }

  private fun bind(
    method: String,
    path: String,
  ) {
    val request = MockHttpServletRequest(method, path)
    request.remoteAddr = "10.0.0.5"
    RequestContextHolder.setRequestAttributes(ServletRequestAttributes(request, MockHttpServletResponse()))
  }

  private fun captureRecord() {
    every {
      recorder.record(
        any(),
        any(),
        any(),
        any(),
        any(),
        any(),
        any(),
        any(),
        any(),
        any(),
        any(),
        any(),
        any(),
      )
    } answers {
      recorded.add(invocation.args.toList())
      Unit
    }
  }

  @Test
  fun `sensitive GET read is audited with actor path and entity id`() {
    captureRecord()
    bind("GET", "/api/v1/patients/123e4567-e89b-12d3-a456-426614174000")
    aspect.audit(joinPoint("get"))
    assertEquals(1, recorded.size)
    val args = recorded.single()
    assertEquals("read", args[0])
    assertEquals("Patient", args[1])
    assertEquals("123e4567-e89b-12d3-a456-426614174000", args[2])
    assertEquals("GET", args[8])
    assertEquals("/api/v1/patients/123e4567-e89b-12d3-a456-426614174000", args[9])
    assertEquals(null, args[10])
    assertEquals(null, args[12])
  }

  @Test
  fun `health docs and non-sensitive GET paths are not audited`() {
    captureRecord()
    listOf("/health", "/v3/api-docs", "/api/v1/workspace/cockpit", "/api/v1/notifications").forEach { path ->
      bind("GET", path)
      aspect.audit(joinPoint("list"))
    }
    assertTrue(recorded.isEmpty())
  }

  @Test
  fun `write audit still records method and payload`() {
    captureRecord()
    bind("POST", "/api/v1/patients")
    aspect.audit(joinPoint("create"))
    assertEquals(1, recorded.size)
    val args = recorded.single()
    assertEquals("create", args[0])
    assertEquals("POST", args[8])
  }

  private class PatientController

  @Test
  fun `path policy classifies sensitive prefixes only`() {
    assertTrue(SensitiveReadAudit.isSensitiveRead("GET", "/api/v1/pharmacy/stock"))
    assertTrue(SensitiveReadAudit.isSensitiveRead("get", "/api/v1/lab/orders/123e4567-e89b-12d3-a456-426614174000"))
    assertFalse(SensitiveReadAudit.isSensitiveRead("POST", "/api/v1/patients"))
    assertFalse(SensitiveReadAudit.isSensitiveRead("GET", "/api/v1/patients-health"))
    assertFalse(SensitiveReadAudit.isSensitiveRead("GET", "/api/v1/health"))
    assertEquals("RadiologyOrder", SensitiveReadAudit.entityType("/api/v1/radiology/orders"))
    assertEquals("123e4567-e89b-12d3-a456-426614174000", SensitiveReadAudit.entityId("/api/v1/billing/invoices/123e4567-e89b-12d3-a456-426614174000"))
  }
}
