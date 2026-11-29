package com.squamed.core.config.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.config.service.CountryService
import com.squamed.core.config.service.CountryView
import com.squamed.core.config.service.GstQuote
import com.squamed.core.config.service.GstSlabView
import com.squamed.core.identity.security.RequiresPermission
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal

data class GstQuoteRequest(
  val slabCode: String,
  val taxableAmount: BigDecimal,
  val supplierState: String,
  val placeOfSupply: String,
)

data class AbhaValidateRequest(
  val abha: String,
)

data class AbhaValidateResponse(
  val valid: Boolean,
)

@RestController
@RequestMapping("/api/v1/country")
class CountryController(
  private val countryService: CountryService,
) {
  @GetMapping("/profiles")
  @RequiresPermission("country:read:profile")
  fun profiles(): ApiResponse<List<CountryView>> = ApiResponse.ok(countryService.countries())

  @GetMapping("/profiles/{code}")
  @RequiresPermission("country:read:profile")
  fun profile(
    @PathVariable code: String,
  ): ApiResponse<CountryView> = ApiResponse.ok(countryService.country(code))

  @GetMapping("/india/gst-slabs")
  @RequiresPermission("country:read:profile")
  fun gstSlabs(): ApiResponse<List<GstSlabView>> = ApiResponse.ok(countryService.gstSlabs())

  @PostMapping("/india/gst-quote")
  @RequiresPermission("country:read:profile")
  fun gstQuote(
    @RequestBody req: GstQuoteRequest,
  ): ApiResponse<GstQuote> = ApiResponse.ok(countryService.gstQuote(req.slabCode, req.taxableAmount, req.supplierState, req.placeOfSupply))

  @PostMapping("/india/validate-abha")
  @RequiresPermission("country:read:profile")
  fun validateAbha(
    @RequestBody req: AbhaValidateRequest,
  ): ApiResponse<AbhaValidateResponse> = ApiResponse.ok(AbhaValidateResponse(countryService.validateAbha(req.abha)))
}
