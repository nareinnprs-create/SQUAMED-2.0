package com.squamed.core.ecosystem.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.ecosystem.service.OAuthService
import com.squamed.core.ecosystem.service.TokenResponse
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

data class TokenRequest(
  val grantType: String,
  val clientId: String,
  val clientSecret: String,
  // authorization_code only.
  val code: String? = null,
  val redirectUri: String? = null,
)

data class AuthorizeRequest(
  val clientId: String,
  val redirectUri: String,
  val scopes: List<String> = emptyList(),
  val state: String? = null,
)

// 08.01: `/token` is public by definition - the client authenticates with its own secret, not with a
// session. `/authorize` and its preview are the opposite: a human must be signed in to approve.
@RestController
@RequestMapping("/api/v1/oauth")
class OAuthController(
  private val oauthService: OAuthService,
) {
  @PostMapping("/token")
  fun token(
    @RequestBody req: TokenRequest,
  ): ApiResponse<TokenResponse> =
    ApiResponse.ok(
      when (req.grantType) {
        "authorization_code" -> {
          oauthService.exchangeCode(
            req.clientId,
            req.clientSecret,
            req.code ?: throw IllegalArgumentException("OAUTH_CODE_REQUIRED"),
            req.redirectUri ?: throw IllegalArgumentException("OAUTH_REDIRECT_URI_REQUIRED"),
          )
        }

        else -> {
          oauthService.token(req.clientId, req.clientSecret, req.grantType)
        }
      },
    )

  @GetMapping("/authorize/preview")
  fun preview(
    @RequestParam clientId: String,
    @RequestParam(required = false) scopes: List<String>? = null,
  ): ApiResponse<OAuthService.AuthorizePreview> = ApiResponse.ok(oauthService.preview(clientId, scopes ?: emptyList()))

  @PostMapping("/authorize")
  fun authorize(
    @RequestBody req: AuthorizeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OAuthService.AuthorizedCode> =
    ApiResponse.ok(
      oauthService.authorize(
        req.clientId,
        req.redirectUri,
        req.scopes,
        req.state,
        principal.userId,
      ),
    )
}
