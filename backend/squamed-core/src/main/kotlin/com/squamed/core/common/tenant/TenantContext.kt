package com.squamed.core.common.tenant

import java.util.UUID

/**
 * Request-scoped tenant identity used to configure Postgres RLS session variables on borrowed
 * connections. Background jobs and tests without an HTTP principal leave the context inactive so
 * the RLS policies' absent-setting escape hatch keeps legacy/system callers working.
 */
object TenantContext {
  private val hospital = ThreadLocal<UUID?>()
  private val user = ThreadLocal<UUID?>()
  private val bypass = ThreadLocal<Boolean>()
  private val active = ThreadLocal<Boolean>()

  fun set(
    hospitalId: UUID?,
    userId: UUID? = null,
    bypassRls: Boolean = hospitalId == null,
  ) {
    hospital.set(hospitalId)
    user.set(userId)
    bypass.set(bypassRls)
    active.set(true)
  }

  fun clear() {
    hospital.remove()
    user.remove()
    bypass.remove()
    active.remove()
  }

  fun isActive(): Boolean = active.get() == true

  fun hospitalId(): UUID? = hospital.get()

  fun userId(): UUID? = user.get()

  fun bypassRls(): Boolean = bypass.get() ?: true
}
