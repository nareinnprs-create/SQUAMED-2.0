package com.squamed.core.common.tenant

import java.io.PrintWriter
import java.sql.Connection
import java.util.logging.Logger
import javax.sql.DataSource

/**
 * Wraps the application DataSource so every borrowed connection carries the current request's
 * Postgres RLS session settings. Session-level set_config is overwritten on every borrow (including
 * clearing when no request context is active), so pooled connections cannot leak a previous tenant.
 */
class TenantAwareDataSource(
  private val delegate: DataSource,
) : DataSource,
  AutoCloseable {
  override fun getConnection(): Connection = configure(delegate.connection)

  override fun getConnection(
    username: String?,
    password: String?,
  ): Connection = configure(delegate.getConnection(username, password))

  private fun configure(connection: Connection): Connection {
    val hospital = if (TenantContext.isActive() && !TenantContext.bypassRls()) TenantContext.hospitalId()?.toString().orEmpty() else ""
    val bypass = if (TenantContext.isActive() && TenantContext.bypassRls()) "on" else "off"
    connection
      .prepareStatement("SELECT set_config('app.hospital_id', ?, false), set_config('app.bypass_rls', ?, false)")
      .use { statement ->
        statement.setString(1, hospital)
        statement.setString(2, bypass)
        statement.execute()
      }
    return connection
  }

  override fun getLogWriter(): PrintWriter? = delegate.logWriter

  override fun setLogWriter(out: PrintWriter?) {
    delegate.logWriter = out
  }

  override fun setLoginTimeout(seconds: Int) {
    delegate.loginTimeout = seconds
  }

  override fun getLoginTimeout(): Int = delegate.loginTimeout

  override fun getParentLogger(): Logger = delegate.parentLogger

  override fun <T : Any?> unwrap(iface: Class<T>?): T = delegate.unwrap(iface)

  override fun isWrapperFor(iface: Class<*>?): Boolean = delegate.isWrapperFor(iface)

  override fun close() {
    (delegate as? AutoCloseable)?.close()
  }
}
