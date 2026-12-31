package com.squamed.core.identity.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.identity.repository.UserProfileRepository
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

data class ProfileCredentialsDto(
  // India: the council registration number and qualification print on every prescription.
  val registrationNumber: String? = null,
  val qualification: String? = null,
  val languagePreference: String? = null,
)

/**
 * A clinician maintains the credentials that appear on their prescriptions. Kept self-service so a
 * doctor does not need the platform administrator to correct their own registration number.
 */
@RestController
@RequestMapping("/api/v1/identity/profile")
class ProfileController(
  private val profileRepository: UserProfileRepository,
) {
  @GetMapping("/me")
  @PreAuthorize("isAuthenticated()")
  @Transactional(readOnly = true)
  fun mine(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProfileCredentialsDto> {
    val profile = profileRepository.findByUserId(principal.userId).orElse(null)
    return ApiResponse.ok(
      ProfileCredentialsDto(
        registrationNumber = profile?.registrationNumber,
        qualification = profile?.qualification,
        languagePreference = profile?.languagePreference ?: "en",
      ),
    )
  }

  @PatchMapping("/me")
  @PreAuthorize("isAuthenticated()")
  @Transactional
  fun updateMine(
    @RequestBody dto: ProfileCredentialsDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProfileCredentialsDto> {
    val profile =
      profileRepository.findByUserId(principal.userId).orElseThrow {
        IllegalArgumentException("PROFILE_NOT_FOUND")
      }
    dto.registrationNumber?.let { profile.registrationNumber = it.trim().ifEmpty { null } }
    dto.qualification?.let { profile.qualification = it.trim().ifEmpty { null } }
    dto.languagePreference?.let { value ->
      val normalized = value.trim().lowercase()
      if (normalized in setOf("en", "hi", "ta")) profile.languagePreference = normalized
    }
    profileRepository.save(profile)
    return ApiResponse.ok(ProfileCredentialsDto(profile.registrationNumber, profile.qualification, profile.languagePreference))
  }
}
