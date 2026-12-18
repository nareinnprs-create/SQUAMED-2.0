package com.squamed.core.notification.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NotificationTemplatesTest {
  @Test
  fun `template placeholders are substituted and missing variables render empty`() {
    val rendered =
      NotificationTemplateService.renderText(
        "Dear {{patientName}}, token {{ tokenNumber }} at {{hospitalName}}.",
        mapOf("patientName" to "Asha", "tokenNumber" to "A-12"),
      )
    assertEquals("Dear Asha, token A-12 at .", rendered)
  }

  @Test
  fun `secret config keys are detected without masking non-secret identifiers`() {
    assertTrue(NotificationProviderService.isSecretKey("authToken"))
    assertTrue(NotificationProviderService.isSecretKey("accessToken"))
    assertTrue(NotificationProviderService.isSecretKey("apiKey"))
    assertTrue(NotificationProviderService.isSecretKey("password"))
    assertFalse(NotificationProviderService.isSecretKey("accountSid"))
    assertFalse(NotificationProviderService.isSecretKey("phoneNumberId"))
    assertFalse(NotificationProviderService.isSecretKey("fromNumber"))
  }

  @Test
  fun `provider choices cover sms whatsapp email and push`() {
    assertEquals(listOf("sandbox", "twilio", "generic_http"), NotificationProviderService.supportedProviders("sms"))
    assertEquals(listOf("sandbox", "whatsapp_cloud", "generic_http"), NotificationProviderService.supportedProviders("whatsapp"))
    assertEquals(listOf("sandbox", "smtp"), NotificationProviderService.supportedProviders("email"))
    assertEquals(listOf("sandbox", "generic_http"), NotificationProviderService.supportedProviders("push"))
  }
}
