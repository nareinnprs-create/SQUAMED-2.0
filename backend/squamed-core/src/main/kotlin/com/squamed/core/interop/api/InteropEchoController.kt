package com.squamed.core.interop.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.identity.security.RequiresPermission
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * A receiver for outbound-integration tests: it answers like a peer endpoint and reports what it got,
 * so an ABDM push or an eSanjeevani referral can be proven end to end before the real gateway is
 * registered. It is deliberately public (the peer has no hospital session), stores nothing, and
 * returns only a byte count.
 */
@RestController
@RequestMapping("/api/v1/interop")
class InteropEchoController {
  @PostMapping("/echo", "/echo/**", consumes = [MediaType.ALL_VALUE])
  fun echo(
    @RequestBody(required = false) body: String?,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      mapOf(
        "receivedBytes" to (body?.length ?: 0),
        "accepted" to true,
      ),
    )
}
