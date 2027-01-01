package com.squamed.core.kiosk.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.kiosk.service.KioskOtpService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.util.UUID

data class KioskOtpRequest(
  val identifierType: String,
  val identifier: String,
)

data class KioskOtpRequestResponse(
  val challengeId: UUID,
  val expiresAt: Instant,
  /** Only populated when squamed.kiosk.otp.expose-demo-otp=true (demo/sandbox). */
  val demoOtp: String? = null,
)

data class KioskOtpVerifyRequest(
  val challengeId: UUID,
  val otp: String,
)

data class KioskOtpVerifyResponse(
  val verificationToken: String,
  val expiresAt: Instant,
  val patientId: UUID,
)

@RestController
@RequestMapping("/api/v1/kiosk/otp")
class KioskOtpController(
  private val otpService: KioskOtpService,
) {
  @PostMapping("/request")
  @RequiresPermission("kiosk:write:kiosk")
  fun request(
    @RequestBody dto: KioskOtpRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<KioskOtpRequestResponse> =
    ApiResponse.ok(
      otpService.request(
        dto,
        principal.hospitalId ?: throw IllegalArgumentException("HOSPITAL_CONTEXT_REQUIRED"),
      ),
    )

  @PostMapping("/verify")
  @RequiresPermission("kiosk:write:kiosk")
  fun verify(
    @RequestBody dto: KioskOtpVerifyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<KioskOtpVerifyResponse> =
    ApiResponse.ok(
      otpService.verify(
        dto,
        principal.hospitalId ?: throw IllegalArgumentException("HOSPITAL_CONTEXT_REQUIRED"),
      ),
    )
}
