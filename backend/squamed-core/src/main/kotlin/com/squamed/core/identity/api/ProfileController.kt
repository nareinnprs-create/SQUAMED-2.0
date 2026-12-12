package com.squamed.core.identity.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.identity.repository.UserProfileRepository
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

data class ProfileCredentialsDto(
  // India: the council registration number and qualification print on every prescription.
  val registrationNumber: String? = null,
  val qualification: String? = null,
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
  @PatchMapping("/me")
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
    profileRepository.save(profile)
    return ApiResponse.ok(ProfileCredentialsDto(profile.registrationNumber, profile.qualification))
  }
}
