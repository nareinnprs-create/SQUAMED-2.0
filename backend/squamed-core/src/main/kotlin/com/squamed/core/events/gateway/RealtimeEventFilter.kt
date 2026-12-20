package com.squamed.core.events.gateway

/** Per-session realtime subscription: eventType prefixes and allowed location/department codes. */
data class RealtimeSubscription(
  val topics: Set<String>,
  val locations: Set<String>,
  val permissions: Set<String> = emptySet(),
)

object RealtimeEventFilter {
  /** Event topic prefix -> permission required to receive events of that topic. */
  val TOPIC_PERMISSIONS: Map<String, String> =
    mapOf(
      "emergency" to "emergency:read:emergency",
      "pharmacy" to "pharmacy:read:stock",
      "billing" to "billing:read:invoice",
      "laboratory" to "laboratory:read:lab",
      "radiology" to "radiology:read:worklist",
      "ipd" to "ipd:read:admission",
      "surgery" to "surgery:read:surgery",
    )

  fun topicFor(eventType: String): String = eventType.substringBefore('.').lowercase()

  fun permissionForTopic(topic: String): String? = TOPIC_PERMISSIONS[topic.lowercase()]

  fun topicPermission(topic: String): String? = permissionForTopic(topic)

  fun permissionForEventType(eventType: String): String? = permissionForTopic(topicFor(eventType))

  fun matchesTopic(
    eventType: String,
    topic: String,
  ): Boolean {
    val type = eventType.lowercase()
    val prefix = topic.lowercase()
    return type == prefix || type.startsWith("$prefix.")
  }

  fun hasPermission(
    granted: Set<String>,
    required: String,
  ): Boolean = granted.any { matchPermission(it, required) }

  /** No subscription keeps the legacy hospital-scope-only behaviour. */
  fun allows(
    subscription: RealtimeSubscription?,
    permissions: Set<String>,
    eventType: String?,
    eventPayload: Map<String, Any?>?,
  ): Boolean {
    if (subscription == null) return true
    if (subscription.topics.isEmpty() && subscription.locations.isEmpty()) return true
    if (subscription.topics.isNotEmpty()) {
      if (eventType == null) return false
      if (subscription.topics.none { matchesTopic(eventType, it) }) return false
    }
    if (eventType != null) {
      val required = permissionForEventType(eventType)
      if (required != null && permissions.isNotEmpty() && !hasPermission(permissions, required)) return false
    }
    // Handoff tasks are routed to both source and target seats; their target location is not the
    // subscriber's own stock location, so location filtering is skipped for handoff.* events.
    if (eventType?.startsWith("handoff.") != true && subscription.locations.isNotEmpty() && eventPayload != null) {
      val location = locationOf(eventPayload)
      if (location != null && subscription.locations.none { it.equals(location, ignoreCase = true) }) return false
    }
    return true
  }

  fun locationOf(payload: Map<String, Any?>): String? =
    sequenceOf("location", "locationCode", "department", "departmentCode")
      .mapNotNull { payload[it]?.toString()?.trim()?.takeIf { value -> value.isNotEmpty() } }
      .firstOrNull()

  private fun matchPermission(
    granted: String,
    required: String,
  ): Boolean {
    if (granted == required) return true
    val grantedParts = granted.split(":")
    val requiredParts = required.split(":")
    if (grantedParts.size < 2 || requiredParts.size < 2) return false
    if (grantedParts[0] != "*" && grantedParts[0] != requiredParts[0]) return false
    if (grantedParts[1] != "*" && grantedParts[1] != requiredParts[1]) return false
    if (grantedParts.size > 2 && requiredParts.size > 2 && grantedParts[2] != "*" && grantedParts[2] != requiredParts[2]) {
      return false
    }
    return true
  }
}
