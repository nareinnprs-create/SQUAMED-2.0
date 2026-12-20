package com.squamed.core.events.gateway

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RealtimeEventFilterTest {
  private val subscription = RealtimeSubscription(topics = setOf("emergency", "pharmacy"), locations = setOf("EMERGENCY"))

  @Test
  fun `no subscription preserves legacy behaviour`() {
    assertTrue(RealtimeEventFilter.allows(null, emptySet(), "billing.invoice.paid", mapOf("location" to "OT")))
  }

  @Test
  fun `topic prefix matches event type`() {
    assertTrue(RealtimeEventFilter.matchesTopic("emergency.visit.created", "emergency"))
    assertTrue(RealtimeEventFilter.matchesTopic("emergency", "emergency"))
    assertFalse(RealtimeEventFilter.matchesTopic("emergencyx.visit", "emergency"))
  }

  @Test
  fun `subscription rejects other topics`() {
    assertFalse(RealtimeEventFilter.allows(subscription, emptySet(), "billing.invoice.paid", emptyMap()))
    assertTrue(RealtimeEventFilter.allows(subscription, emptySet(), "pharmacy.stock.low", emptyMap()))
  }

  @Test
  fun `location filter only applies when payload carries a location`() {
    assertTrue(RealtimeEventFilter.allows(subscription, emptySet(), "emergency.visit.created", mapOf("location" to "EMERGENCY")))
    assertFalse(RealtimeEventFilter.allows(subscription, emptySet(), "emergency.visit.created", mapOf("department" to "OT")))
    assertTrue(RealtimeEventFilter.allows(subscription, emptySet(), "emergency.visit.created", emptyMap()))
  }

  @Test
  fun `mapped topic requires permission when permissions are known`() {
    val emergencySub = RealtimeSubscription(topics = setOf("emergency"), locations = emptySet())
    assertFalse(RealtimeEventFilter.allows(emergencySub, setOf("patient:read:patient"), "emergency.visit.created", null))
    assertTrue(RealtimeEventFilter.allows(emergencySub, setOf("emergency:read:emergency"), "emergency.visit.created", null))
    assertTrue(RealtimeEventFilter.allows(emergencySub, setOf("emergency:*:*"), "emergency.visit.created", null))
    assertTrue(RealtimeEventFilter.allows(emergencySub, emptySet(), "emergency.visit.created", null))
  }

  @Test
  fun `topic permission map covers scoped modules`() {
    assertNull(RealtimeEventFilter.permissionForTopic("worklist"))
    assertTrue(RealtimeEventFilter.permissionForEventType("ipd.admission.created") == "ipd:read:admission")
    assertTrue(RealtimeEventFilter.permissionForEventType("surgery.case.started") == "surgery:read:surgery")
  }
}
