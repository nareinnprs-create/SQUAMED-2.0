package com.squamed.core.ecosystem.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.ecosystem.service.OAuthService
import com.squamed.core.ecosystem.service.TokenResponse
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

data class TokenRequest(
  val grantType: String,
  val clientId: String,
  val clientSecret: String,
)

// 08.01: public by definition - the client authenticates with its own secret, not with a session.
@RestController
@RequestMapping("/api/v1/oauth")
class OAuthController(
  private val oauthService: OAuthService,
) {
  @PostMapping("/token")
  fun token(
    @RequestBody req: TokenRequest,
  ): ApiResponse<TokenResponse> = ApiResponse.ok(oauthService.token(req.clientId, req.clientSecret, req.grantType))
}
