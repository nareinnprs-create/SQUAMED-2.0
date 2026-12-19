package com.squamed.core.identity.api

import com.squamed.core.identity.service.AuthService
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.util.UUID

data class RegisterDto(
  @field:Email
  @field:NotBlank
  val email: String,
  @field:NotBlank
  @field:Size(min = 8, max = 128)
  val password: String,
  @field:NotBlank
  @field:Size(max = 100)
  val firstName: String,
  @field:NotBlank
  @field:Size(max = 100)
  val lastName: String,
  @field:Pattern(regexp = "^[+0-9 ()-]{7,20}$")
  val phone: String? = null,
  val roles: List<String> = emptyList(),
  val hospitalId: String? = null,
) {
  fun toRequest() =
    AuthService.RegisterRequest(
      email = email,
      password = password,
      firstName = firstName,
      lastName = lastName,
      phone = phone,
      roles = roles,
      hospitalId = hospitalId?.let(UUID::fromString),
    )
}

data class LoginDto(
  @field:NotBlank
  val username: String,
  @field:NotBlank
  val password: String,
  val hospitalId: String? = null,
)

data class MfaVerifyDto(
  @field:NotBlank
  val mfaToken: String,
  @field:NotBlank
  @field:Pattern(regexp = "^(\\d{6}|[A-Za-z0-9]{4}-[A-Za-z0-9]{4})$")
  val code: String,
)

data class MfaEnrollBeginDto(
  @field:NotBlank
  val mfaToken: String,
)

data class MfaEnrollConfirmDto(
  @field:NotBlank
  val mfaToken: String,
  @field:NotBlank
  @field:Pattern(regexp = "^\\d{6}$")
  val code: String,
)

data class MfaRecoveryCodesView(
  val remaining: Int,
  val codes: List<String>? = null,
)

data class RefreshDto(
  @field:NotBlank
  val refreshToken: String,
)

data class LogoutDto(
  val accessToken: String? = null,
  val sessionId: String? = null,
)

data class SetupMfaDto(
  @field:NotBlank
  @field:Pattern(regexp = "^\\d{6}$")
  val verificationCode: String,
)
