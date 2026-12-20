package com.squamed.core.events.gateway

import io.micrometer.core.instrument.MeterRegistry
import org.springframework.stereotype.Component
import org.springframework.web.socket.WebSocketSession
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

@Component
class RealtimeSessionRegistry(
  private val meterRegistry: MeterRegistry,
) {
  private val sessionsByUser = ConcurrentHashMap<UUID, CopyOnWriteArrayList<WebSocketSession>>()
  private val subscriptions = ConcurrentHashMap<String, RealtimeSubscription>()
  private val permissionsBySession = ConcurrentHashMap<String, Set<String>>()

  init {
    meterRegistry.gauge("squamed.ws.sessions", this) { it.connectedCount().toDouble() }
  }

  fun add(
    userId: UUID,
    session: WebSocketSession,
    permissions: Set<String> = emptySet(),
  ) {
    if (permissions.isNotEmpty()) permissionsBySession[session.id] = permissions
    sessionsByUser.computeIfAbsent(userId) { CopyOnWriteArrayList() }.add(session)
  }

  fun remove(session: WebSocketSession) {
    subscriptions.remove(session.id)
    permissionsBySession.remove(session.id)
    val owner = sessionsByUser.entries.firstOrNull { it.value.contains(session) }?.key ?: return
    sessionsByUser[owner]?.remove(session)
    sessionsByUser[owner]?.takeIf { it.isEmpty() }?.let { sessionsByUser.remove(owner) }
  }

  fun subscribe(
    session: WebSocketSession,
    topics: Collection<String>,
    locations: Collection<String>,
  ) {
    subscriptions[session.id] =
      RealtimeSubscription(
        topics = topics.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet(),
        locations = locations.map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet(),
        permissions = permissionsFor(session),
      )
  }

  fun subscriptionFor(session: WebSocketSession): RealtimeSubscription? = subscriptions[session.id]

  fun permissionsFor(session: WebSocketSession): Set<String> =
    permissionsBySession[session.id]
      ?: (session.attributes[PERMISSIONS_ATTR] as? Set<*>)?.mapNotNull { it as? String }?.toSet()
      ?: emptySet()

  /**
   * `hospitalId` narrows to the sessions opened with that hospital's token (session attribute set
   * by the handler from the JWT `hp` claim); null returns all of the user's sessions.
   */
  fun sessionsFor(
    userId: UUID,
    hospitalId: UUID? = null,
  ): List<WebSocketSession> {
    val sessions = sessionsByUser[userId] ?: emptyList()
    if (hospitalId == null) return sessions.toList()
    return sessions.filter { it.attributes[HOSPITAL_ATTR] == hospitalId }
  }

  fun allSessions(hospitalId: UUID? = null): List<WebSocketSession> {
    val all = sessionsByUser.values.flatten()
    if (hospitalId == null) return all.toList()
    return all.filter { it.attributes[HOSPITAL_ATTR] == hospitalId }
  }

  fun connectedCount(): Int = sessionsByUser.values.sumOf { it.size }

  companion object {
    const val HOSPITAL_ATTR = "hospitalId"
    const val PERMISSIONS_ATTR = "permissions"
  }
}
