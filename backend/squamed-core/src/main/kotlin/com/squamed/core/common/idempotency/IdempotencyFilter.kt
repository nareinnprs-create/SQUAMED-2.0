package com.squamed.core.common.idempotency

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.common.api.GlobalExceptionHandler
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.security.SecurityProperties
import org.springframework.boot.web.servlet.filter.OrderedFilter
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.util.ContentCachingResponseWrapper
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant

private const val HEADER = "Idempotency-Key"
private const val MAX_KEY_LENGTH = 255
private const val MAX_CAPTURE_BYTES = 1024 * 1024
private val WRITE_METHODS = setOf("POST", "PUT", "PATCH", "DELETE")

private val log = LoggerFactory.getLogger(IdempotencyFilter::class.java)

/**
 * 00.02 contract foundation - Idempotency-Key middleware (gate 1 named content).
 *
 * Semantics: for POST/PUT/PATCH/DELETE with an `Idempotency-Key` header and a JSON body, the first
 * completed execution is stored and every retry with the same key+method+endpoint+payload replays
 * the stored response byte-for-byte; a different payload under the same key is a 409. The filter
 * runs after the security chain (SecurityProperties.DEFAULT_FILTER_ORDER + 1) so a replay can never
 * bypass authentication.
 *
 * 00.02 concurrency: the key is **reserved before the request executes**, not after. A row with a null
 * response status is a reservation; a concurrent duplicate is answered 409 `IDEMPOTENCY_IN_PROGRESS`
 * instead of running the handler a second time. A reservation older than the lease is taken over, so a
 * replica that died mid-request cannot block its key forever.
 *
 * Still out of scope: responses >1MB and non-JSON requests bypass storage and re-execute on retry.
 */
@Component
@org.springframework.core.annotation.Order(SecurityProperties.DEFAULT_FILTER_ORDER + 1)
class IdempotencyFilter(
  private val repository: IdempotencyKeyRecordRepository,
  private val objectMapper: ObjectMapper,
) : OncePerRequestFilter() {
  companion object {
    const val HEADER = "Idempotency-Key"
    const val IN_PROGRESS_CODE = "IDEMPOTENCY_IN_PROGRESS"
    private val LEASE = Duration.ofMinutes(2)
  }

  override fun shouldNotFilter(request: HttpServletRequest): Boolean {
    if (request.method !in WRITE_METHODS) return true
    val key = request.getHeader(HEADER) ?: return true
    if (key.isBlank() || key.length > MAX_KEY_LENGTH) return true
    if (request.contentLengthLong > MAX_CAPTURE_BYTES) return true // see note above
    val contentType = request.contentType
    // Only JSON bodies (and bodyless DELETE) are in scope; uploads/multipart bypass replay.
    if (contentType != null && !contentType.startsWith(MediaType.APPLICATION_JSON_VALUE)) return true
    return false
  }

  override fun doFilterInternal(
    request: HttpServletRequest,
    response: HttpServletResponse,
    filterChain: FilterChain,
  ) {
    val repeatable = RepeatableJsonRequest(request)
    val fingerprint = fingerprintOf(request, repeatable)
    val key = request.getHeader(HEADER)

    val existing = repository.findByIdempotencyKeyAndMethodAndEndpoint(key, request.method, request.requestURI)
    if (existing != null) {
      handleExisting(existing, fingerprint, request, repeatable, response, filterChain)
      return
    }

    // Reserve first: this insert is what stops a concurrent duplicate from executing.
    val reservation =
      try {
        repository.save(
          IdempotencyKeyRecord(
            idempotencyKey = key,
            method = request.method,
            endpoint = request.requestURI,
            requestHash = fingerprint,
          ),
        )
      } catch (e: DataIntegrityViolationException) {
        // Lost the race: whoever holds the key decides the answer.
        val winner = repository.findByIdempotencyKeyAndMethodAndEndpoint(key, request.method, request.requestURI)
        if (winner == null) {
          throw e
        }
        handleExisting(winner, fingerprint, request, repeatable, response, filterChain)
        return
      }

    execute(request, repeatable, response, filterChain, reservation, fingerprint)
  }

  private fun handleExisting(
    record: IdempotencyKeyRecord,
    fingerprint: String,
    request: HttpServletRequest,
    repeatable: RepeatableJsonRequest,
    response: HttpServletResponse,
    filterChain: FilterChain,
  ) {
    if (record.responseStatus != null) {
      if (record.requestHash == fingerprint) {
        replay(record, response)
      } else {
        conflict(response)
      }
      return
    }
    // A reservation: either someone is executing right now, or they died holding it.
    val age = record.createdAt?.let { Duration.between(it, Instant.now()) } ?: Duration.ZERO
    if (age < LEASE) {
      inProgress(response)
      return
    }
    if (repository.takeOver(record.id!!, record.updatedAt ?: record.createdAt, Instant.now()) == 0) {
      inProgress(response)
      return
    }
    execute(request, repeatable, response, filterChain, record, fingerprint)
  }

  private fun execute(
    request: HttpServletRequest,
    repeatable: RepeatableJsonRequest,
    response: HttpServletResponse,
    filterChain: FilterChain,
    reservation: IdempotencyKeyRecord,
    fingerprint: String,
  ) {
    val capturing = ContentCachingResponseWrapper(response)
    var failed = false
    try {
      filterChain.doFilter(repeatable, capturing)
    } catch (e: Exception) {
      failed = true
      throw e
    } finally {
      if (failed || capturing.status >= 500 || capturing.contentAsByteArray.size > MAX_CAPTURE_BYTES) {
        // Nothing replayable happened: release the key so the retry can execute.
        runCatching { repository.deleteById(reservation.id!!) }
      } else {
        complete(request, fingerprint, capturing, reservation)
      }
      capturing.copyBodyToResponse()
    }
  }

  private fun complete(
    request: HttpServletRequest,
    fingerprint: String,
    capturing: ContentCachingResponseWrapper,
    reservation: IdempotencyKeyRecord,
  ) {
    reservation.responseStatus = capturing.status
    reservation.responseBody = String(capturing.contentAsByteArray, Charsets.UTF_8)
    reservation.contentType = capturing.contentType
    reservation.requestHash = fingerprint
    runCatching { repository.save(reservation) }
      .onFailure { log.warn("Idempotency-Key {} could not be completed", request.getHeader(HEADER), it) }
  }

  private fun replay(
    record: IdempotencyKeyRecord,
    response: HttpServletResponse,
  ) {
    response.status = record.responseStatus ?: 200
    record.contentType?.let { response.contentType = it }
    record.responseBody?.let { response.outputStream.write(it.toByteArray(Charsets.UTF_8)) }
  }

  private fun conflict(response: HttpServletResponse) {
    writeError(response, "IDEMPOTENCY_CONFLICT", "This Idempotency-Key was already used with a different request payload")
  }

  private fun inProgress(response: HttpServletResponse) {
    response.setHeader("Retry-After", "1")
    writeError(response, IN_PROGRESS_CODE, "A request with this Idempotency-Key is still in progress")
  }

  private fun writeError(
    response: HttpServletResponse,
    code: String,
    message: String,
  ) {
    val body =
      GlobalExceptionHandler.ErrorBody(
        error = GlobalExceptionHandler.ErrorBody.ErrorInfo(code, message),
        timestamp = Instant.now().toString(),
      )
    response.status = 409
    response.contentType = MediaType.APPLICATION_JSON_VALUE
    response.outputStream.write(objectMapper.writeValueAsBytes(body))
  }

  private fun fingerprintOf(
    request: HttpServletRequest,
    repeatable: RepeatableJsonRequest,
  ): String {
    val digest = MessageDigest.getInstance("SHA-256")
    digest.update(request.method.toByteArray())
    digest.update(request.requestURI.toByteArray())
    digest.update((request.queryString ?: "").toByteArray())
    digest.update(repeatable.body)
    return digest.digest().joinToString("") { "%02x".format(it) }
  }
}

private class RepeatableJsonRequest(
  request: HttpServletRequest,
) : jakarta.servlet.http.HttpServletRequestWrapper(request) {
  val body: ByteArray = request.inputStream.readBytes()

  override fun getInputStream(): jakarta.servlet.ServletInputStream =
    object : jakarta.servlet.ServletInputStream() {
      private var pos = 0

      override fun read(): Int = if (pos < body.size) body[pos++].toInt() and 0xFF else -1

      override fun isFinished(): Boolean = pos >= body.size

      override fun isReady(): Boolean = true

      override fun setReadListener(listener: jakarta.servlet.ReadListener) = Unit
    }

  override fun getReader(): java.io.BufferedReader = java.io.BufferedReader(java.io.InputStreamReader(getInputStream(), Charsets.UTF_8))
}
