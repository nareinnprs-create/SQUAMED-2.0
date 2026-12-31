package com.squamed.core.handoff.service

import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.handoff.api.HandoffRejectDto
import com.squamed.core.handoff.domain.HandoffTask
import com.squamed.core.handoff.repository.HandoffTaskRepository
import com.squamed.core.identity.service.DepartmentScopeService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.security.access.AccessDeniedException
import java.util.UUID

class HandoffServiceScopeTest {
  private val repository = mockk<HandoffTaskRepository>()
  private val eventPublisher = mockk<DomainEventPublisher>(relaxed = true)
  private val departmentScopeService = mockk<DepartmentScopeService>()
  private val service = HandoffService(repository, eventPublisher, departmentScopeService)
  private val hospitalId = UUID.randomUUID()
  private val actorId = UUID.randomUUID()
  private val handoffId = UUID.randomUUID()
  private val patientId = UUID.randomUUID()

  private fun pendingTask(): HandoffTask =
    HandoffTask(
      hospitalId = hospitalId,
      patientId = patientId,
      sourceDepartment = "EMERGENCY",
      targetDepartment = "RADIOLOGY",
      title = "CT head handoff",
      status = "PENDING",
    ).apply {
      id = handoffId
    }

  @Test
  fun `accept rejects a target department outside the actor scope`() {
    every { repository.findByIdAndHospitalId(handoffId, hospitalId) } returns pendingTask()
    every { departmentScopeService.canAccessDepartment(actorId, "RADIOLOGY", hospitalId) } returns false

    assertThrows(AccessDeniedException::class.java) { service.accept(handoffId, hospitalId, actorId) }
    verify(exactly = 0) { repository.saveAndFlush(any()) }
  }

  @Test
  fun `reject and complete also enforce the target department guard`() {
    every { repository.findByIdAndHospitalId(handoffId, hospitalId) } returns pendingTask()
    every { departmentScopeService.canAccessDepartment(actorId, "RADIOLOGY", hospitalId) } returns false

    assertThrows(AccessDeniedException::class.java) {
      service.reject(handoffId, hospitalId, actorId, HandoffRejectDto(reason = "not mine"))
    }
    val accepted = pendingTask().also { it.status = "ACCEPTED" }
    every { repository.findByIdAndHospitalId(handoffId, hospitalId) } returns accepted
    assertThrows(AccessDeniedException::class.java) { service.complete(handoffId, hospitalId, actorId) }
  }

  @Test
  fun `accept proceeds when actor scope allows the target department`() {
    val task = pendingTask()
    every { repository.findByIdAndHospitalId(handoffId, hospitalId) } returns task
    every { departmentScopeService.canAccessDepartment(actorId, "RADIOLOGY", hospitalId) } returns true
    every { repository.saveAndFlush(any()) } answers { firstArg() }

    val view = service.accept(handoffId, hospitalId, actorId)

    assertEquals("ACCEPTED", view.status)
    assertEquals(actorId, view.acceptedBy)
  }
}
