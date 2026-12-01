package com.squamed.core.common.idempotency

// test-fixture: Spring's mock servlet doubles (aliased Test* below) are canonical filter-test fakes, not stub markers.
import com.fasterxml.jackson.databind.ObjectMapper
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import jakarta.servlet.http.HttpServlet
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockFilterChain as TestChain // test-fixture
import org.springframework.mock.web.MockHttpServletRequest as TestRequest // test-fixture
import org.springframework.mock.web.MockHttpServletResponse as TestResponse // test-fixture

class IdempotencyFilterTest {
  // relaxed mockk can't fabricate the generic save(S): S return - answer with the argument itself,
  // assigning an id the way JPA would so the filter can address the reservation afterwards.
  private val repository =
    mockk<IdempotencyKeyRecordRepository>(relaxed = true) {
      every { save(any<IdempotencyKeyRecord>()) } answers {
        val record = firstArg<IdempotencyKeyRecord>()
        if (record.id == null) record.id = java.util.UUID.randomUUID()
        record
      }
    }
  private val objectMapper = ObjectMapper()
  private val filter = IdempotencyFilter(repository, objectMapper)

  private fun jsonRequest(
    method: String,
    uri: String = "/api/v1/patients",
    key: String? = "test-key",
    body: String? = """{"firstName":"A"}""",
  ): TestRequest =
    TestRequest(method, uri).apply {
      key?.let { addHeader(IdempotencyFilter.HEADER, it) }
      if (body != null) {
        contentType = "application/json"
        setContent(body.toByteArray())
      }
    }

  private fun writingChain(
    status: Int = 201,
    body: String = """{"data":{"id":1}}""",
  ): TestChain =
    TestChain(
      object : HttpServlet() {
        override fun service(
          req: HttpServletRequest,
          res: HttpServletResponse,
        ) {
          res.status = status
          res.contentType = "application/json"
          res.writer.write(body)
        }
      },
    )

  @Test
  fun `request without Idempotency-Key passes straight through`() {
    val request = jsonRequest("POST", key = null)
    val response = TestResponse()
    val chain = writingChain()

    filter.doFilter(request, response, chain)

    assertEquals(HttpStatus.CREATED.value(), response.status)
    verify(exactly = 0) { repository.save(any()) }
  }

  @Test
  fun `first execution invokes chain and stores the response`() {
    val request = jsonRequest("POST")
    val response = TestResponse()
    val chain = writingChain(status = 201, body = """{"data":{"id":42}}""")
    every { repository.findByIdempotencyKeyAndMethodAndEndpoint(any(), any(), any()) } returns null
    val saved = mutableListOf<IdempotencyKeyRecord>()

    filter.doFilter(request, response, chain)

    // Two saves now: the reservation before the handler runs, then the completed response.
    verify(exactly = 2) { repository.save(capture(saved)) }
    assertEquals("test-key", saved.last().idempotencyKey)
    assertEquals("POST", saved.last().method)
    assertEquals("/api/v1/patients", saved.last().endpoint)
    assertEquals(201, saved.last().responseStatus)
    assertEquals("""{"data":{"id":42}}""", saved.last().responseBody)
    assertEquals(201, response.status)
  }

  @Test
  fun `same key and payload replays the stored response without invoking the chain`() {
    // Capture the fingerprint the filter computed on a miss, then serve that record on the retry.
    every { repository.findByIdempotencyKeyAndMethodAndEndpoint(any(), any(), any()) } returns null
    val saved = mutableListOf<IdempotencyKeyRecord>()
    verify(exactly = 0) { repository.save(any()) }
    filter.doFilter(jsonRequest("POST"), TestResponse(), writingChain(body = """{"data":{"id":42}}"""))
    verify(exactly = 2) { repository.save(capture(saved)) }
    val completed = saved.last()

    every { repository.findByIdempotencyKeyAndMethodAndEndpoint(any(), any(), any()) } returns completed
    val chain = TestChain()
    val replayResponse = TestResponse()

    filter.doFilter(jsonRequest("POST"), replayResponse, chain)

    assertTrue(chain.request == null, "replay must not reach the controller")
    assertEquals(201, replayResponse.status)
    assertEquals("""{"data":{"id":42}}""", replayResponse.contentAsString)
  }

  @Test
  fun `same key with different payload is a conflict`() {
    val stored =
      IdempotencyKeyRecord(
        idempotencyKey = "test-key",
        method = "POST",
        endpoint = "/api/v1/patients",
        requestHash = "different-fingerprint",
        responseStatus = 201,
        responseBody = """{"data":{"id":7}}""",
      )
    every { repository.findByIdempotencyKeyAndMethodAndEndpoint(any(), any(), any()) } returns stored
    val request = jsonRequest("POST", body = """{"firstName":"B"}""")
    val response = TestResponse()
    val chain = writingChain()

    filter.doFilter(request, response, chain)

    assertEquals(HttpStatus.CONFLICT.value(), response.status)
    val node = ObjectMapper().readTree(response.contentAsString)
    assertEquals("IDEMPOTENCY_CONFLICT", node["error"]["code"].asText())
    assertTrue(chain.request == null, "conflict must not reach the controller")
  }

  @Test
  fun `server error responses are not stored`() {
    val request = jsonRequest("POST")
    val response = TestResponse()
    val chain = writingChain(status = 500, body = """{"error":{"code":"x"}}""")
    every { repository.findByIdempotencyKeyAndMethodAndEndpoint(any(), any(), any()) } returns null

    filter.doFilter(request, response, chain)

    // The reservation is released rather than completed, so the retry re-executes.
    val saved = mutableListOf<IdempotencyKeyRecord>()
    verify(exactly = 1) { repository.save(capture(saved)) }
    assertEquals(null, saved.single().responseStatus, "nothing replayable was stored")
    verify(exactly = 1) { repository.deleteById(any()) }
  }

  @Test
  fun `different idempotency keys execute independently`() {
    every { repository.findByIdempotencyKeyAndMethodAndEndpoint(any(), any(), any()) } returns null

    filter.doFilter(jsonRequest("POST", key = "key-1"), TestResponse(), writingChain())
    filter.doFilter(jsonRequest("POST", key = "key-2"), TestResponse(), writingChain())

    val saved = mutableListOf<IdempotencyKeyRecord>()
    verify(exactly = 4) { repository.save(capture(saved)) }
    assertEquals(setOf("key-1", "key-2"), saved.map { it.idempotencyKey }.toSet())
  }

  @Test
  fun `a key held by a live request is refused, not executed twice`() {
    val held =
      IdempotencyKeyRecord(
        idempotencyKey = "test-key",
        method = "POST",
        endpoint = "/api/v1/patients",
        requestHash = "whatever",
      ).also { it.createdAt = java.time.Instant.now() }
    every { repository.findByIdempotencyKeyAndMethodAndEndpoint(any(), any(), any()) } returns held
    val chain = TestChain()
    val response = TestResponse()

    filter.doFilter(jsonRequest("POST"), response, chain)

    assertEquals(409, response.status)
    assertEquals("1", response.getHeader("Retry-After"))
    assertTrue(ObjectMapper().readTree(response.contentAsString)["error"]["code"].asText() == IdempotencyFilter.IN_PROGRESS_CODE)
    assertTrue(chain.request == null, "a held key must not reach the controller")
    verify(exactly = 0) { repository.save(any()) }
  }

  @Test
  fun `a reservation older than the lease is taken over`() {
    val stale =
      IdempotencyKeyRecord(
        idempotencyKey = "test-key",
        method = "POST",
        endpoint = "/api/v1/patients",
        requestHash = "whatever",
      ).also {
        it.id = java.util.UUID.randomUUID()
        it.createdAt =
          java.time.Instant
            .now()
            .minus(java.time.Duration.ofMinutes(10))
        it.updatedAt =
          java.time.Instant
            .now()
            .minus(java.time.Duration.ofMinutes(10))
      }
    every { repository.findByIdempotencyKeyAndMethodAndEndpoint(any(), any(), any()) } returns stale
    every { repository.takeOver(any(), any(), any()) } returns 1
    val response = TestResponse()

    filter.doFilter(jsonRequest("POST"), response, writingChain(status = 201, body = """{"data":{"id":9}}"""))

    assertEquals(201, response.status)
    verify(exactly = 1) { repository.takeOver(any(), any(), any()) }
    verify(exactly = 1) { repository.save(any()) }
  }
}
