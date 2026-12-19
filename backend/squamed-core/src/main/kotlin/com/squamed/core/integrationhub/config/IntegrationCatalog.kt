package com.squamed.core.integrationhub.config

data class IntegrationSpec(
  val code: String,
  val name: String,
  val category: String,
  val provider: String,
  val envPrefix: String,
  val transport: String,
  val healthPath: String?,
  val requiredConfig: List<String>,
  val envVars: List<String>,
  val samplePayload: Map<String, Any?>,
  val docs: String,
)

/** Registry of Indian healthcare and platform integrations with sandbox fallback metadata. */
object IntegrationCatalog {
  val specs: List<IntegrationSpec> =
    listOf(
      IntegrationSpec(
        code = "ABDM",
        name = "ABDM Gateway (HIP/HIU)",
        category = "GOVERNMENT",
        provider = "National Health Authority",
        envPrefix = "ABDM",
        transport = "HTTP",
        healthPath = "/v0.5/health",
        requiredConfig = listOf("baseUrl", "clientId", "clientSecret"),
        envVars =
          listOf(
            "ABDM_MODE",
            "ABDM_BASE_URL",
            "ABDM_CLIENT_ID",
            "ABDM_CLIENT_SECRET",
            "ABDM_HIP_ID",
            "ABDM_DEFAULT_HIU_URL",
          ),
        samplePayload =
          mapOf(
            "type" to "HIP",
            "consentRequest" to
              mapOf(
                "patientAbha" to "12345678901234",
                "hiTypes" to listOf("OPConsultation", "DiagnosticReport"),
                "dateRange" to mapOf("from" to "2026-01-01", "to" to "2026-12-31"),
              ),
          ),
        docs =
          "Consent artefacts, ABHA verify/link and care-context FHIR push are served by /api/v1/abdm. " +
            "Live mode requires ABDM sandbox/production HIP/HIU credentials and callback URL registration.",
      ),
      IntegrationSpec(
        code = "ABHA",
        name = "ABHA (Ayushman Bharat Health Account)",
        category = "GOVERNMENT",
        provider = "National Health Authority",
        envPrefix = "ABHA",
        transport = "HTTP",
        healthPath = "/v0.5/health",
        requiredConfig = listOf("baseUrl", "clientId", "clientSecret"),
        envVars = listOf("ABHA_MODE", "ABHA_BASE_URL", "ABHA_CLIENT_ID", "ABHA_CLIENT_SECRET"),
        samplePayload = mapOf("abhaNumber" to "12345678901234", "abhaAddress" to "patient@abdm", "otp" to "123456"),
        docs = "ABHA verify/link uses /api/v1/abdm/abha/*; sandbox simulates OTP verification until live credentials are configured.",
      ),
      IntegrationSpec(
        code = "HFR",
        name = "Health Facility Registry (HFR)",
        category = "GOVERNMENT",
        provider = "National Health Authority",
        envPrefix = "HFR",
        transport = "HTTP",
        healthPath = "/api/v1/health",
        requiredConfig = listOf("baseUrl", "clientId", "clientSecret"),
        envVars = listOf("HFR_MODE", "HFR_BASE_URL", "HFR_CLIENT_ID", "HFR_CLIENT_SECRET", "HFR_FACILITY_ID"),
        samplePayload = mapOf("facilityId" to "IN2910000123", "facilityName" to "Demo Hospital", "ownership" to "PRIVATE"),
        docs = "Facility registry lookup/sync adapter. Store the HFR facility id in config and configure HFR credentials.",
      ),
      IntegrationSpec(
        code = "HPR",
        name = "Healthcare Professionals Registry (HPR)",
        category = "GOVERNMENT",
        provider = "National Health Authority",
        envPrefix = "HPR",
        transport = "HTTP",
        healthPath = "/api/v1/health",
        requiredConfig = listOf("baseUrl", "clientId", "clientSecret"),
        envVars = listOf("HPR_MODE", "HPR_BASE_URL", "HPR_CLIENT_ID", "HPR_CLIENT_SECRET"),
        samplePayload =
          mapOf(
            "hprId" to "91-1234567890",
            "registrationNumber" to "MH-12345",
            "council" to "Maharashtra Medical Council",
          ),
        docs = "Practitioner registry lookup for prescriber registration/qualification verification.",
      ),
      IntegrationSpec(
        code = "NHCX",
        name = "NHCX Claims Exchange",
        category = "INSURANCE",
        provider = "National Health Authority",
        envPrefix = "NHCX",
        transport = "HTTP",
        healthPath = "/api/v1/health",
        requiredConfig = listOf("baseUrl", "clientId", "clientSecret"),
        envVars =
          listOf(
            "NHCX_MODE",
            "NHCX_BASE_URL",
            "NHCX_CLIENT_ID",
            "NHCX_CLIENT_SECRET",
            "NHCX_PARTICIPANT_CODE",
          ),
        samplePayload =
          mapOf(
            "bundleType" to "claim",
            "claimId" to "CLM-0001",
            "payerCode" to "PMJAY",
            "amountInr" to 25000,
            "items" to listOf(mapOf("code" to "PROC-1", "amount" to 25000)),
          ),
        docs =
          "Claim bundles are generated at GET /api/v1/nhcx/claims/{id}/bundle. " +
            "Live submission requires NHCX participant registration and credentials.",
      ),
      IntegrationSpec(
        code = "ESANJEEVANI",
        name = "eSanjeevani Teleconsultation",
        category = "TELEMEDICINE",
        provider = "Ministry of Health & Family Welfare",
        envPrefix = "ESANJEEVANI",
        transport = "HTTP",
        healthPath = "/api/v1/health",
        requiredConfig = listOf("baseUrl", "clientId", "clientSecret"),
        envVars =
          listOf(
            "ESANJEEVANI_MODE",
            "ESANJEEVANI_URL",
            "ESANJEEVANI_CLIENT_ID",
            "ESANJEEVANI_CLIENT_SECRET",
          ),
        samplePayload =
          mapOf(
            "referralId" to "ESJ-0001",
            "patient" to mapOf("name" to "Patient", "age" to 42, "gender" to "M"),
            "specialty" to "General Medicine",
          ),
        docs =
          "Referrals are sent via POST /api/v1/telemedicine/esanjeevani/{id}/send. " +
            "Institutional onboarding is required for the national API.",
      ),
      IntegrationSpec(
        code = "IRP",
        name = "IRP / GSTN e-Invoice",
        category = "TAX",
        provider = "GSTN / GSP",
        envPrefix = "IRP",
        transport = "HTTP",
        healthPath = "/api/v1/health",
        requiredConfig = listOf("baseUrl", "username", "password"),
        envVars =
          listOf(
            "IRP_MODE",
            "IRP_BASE_URL",
            "IRP_USERNAME",
            "IRP_PASSWORD",
            "IRP_CLIENT_ID",
            "IRP_CLIENT_SECRET",
            "SQUAMED_IRP_URL",
          ),
        samplePayload =
          mapOf(
            "Version" to "1.1",
            "TranDtls" to mapOf("TaxSch" to "GST", "SupTyp" to "B2C"),
            "DocDtls" to mapOf("Typ" to "INV", "No" to "INV-0001", "Dt" to "01/01/2026"),
            "ValDtls" to mapOf("TotInvVal" to 1000),
          ),
        docs =
          "Invoice payload is generated by EInvoiceService and submitted via " +
            "/api/v1/billing/e-invoices/{id}/send?mode=irp. Live requires GSP credentials and signing.",
      ),
      IntegrationSpec(
        code = "UPI",
        name = "UPI / PSP Collections",
        category = "PAYMENTS",
        provider = "NPCI / PSP",
        envPrefix = "UPI",
        transport = "HTTP",
        healthPath = "/api/v1/health",
        requiredConfig = listOf("baseUrl", "apiKey"),
        envVars = listOf("UPI_MODE", "UPI_BASE_URL", "UPI_API_KEY", "UPI_VPA", "UPI_MERCHANT_ID"),
        samplePayload =
          mapOf(
            "vpa" to "hospital@upi",
            "amountInr" to "500.00",
            "currency" to "INR",
            "transactionRef" to "RCP-0001",
            "callbackUrl" to "https://api.example.in/api/v1/billing/upi/callback",
          ),
        docs =
          "UPI collect/status adapter. Cashier collects through existing billing payment modes; " +
            "live PSP API keys are required for automated status.",
      ),
      IntegrationSpec(
        code = "SMS",
        name = "SMS Gateway (DLT/Twilio/HTTP)",
        category = "MESSAGING",
        provider = "Telecom/DLT",
        envPrefix = "SMS",
        transport = "CHANNEL",
        healthPath = null,
        requiredConfig = listOf("provider", "apiKey"),
        envVars =
          listOf(
            "SMS_MODE",
            "SMS_PROVIDER",
            "SMS_URL",
            "SMS_API_KEY",
            "TWILIO_ACCOUNT_SID",
            "TWILIO_AUTH_TOKEN",
            "TWILIO_FROM_NUMBER",
          ),
        samplePayload =
          mapOf(
            "channel" to "sms",
            "to" to "+919999999999",
            "senderId" to "SQHOSP",
            "templateId" to "1707160000000000000",
            "message" to "Appointment confirmed",
          ),
        docs =
          "Outbound SMS is dispatched by NotificationProviderService (provider_config). " +
            "Live requires DLT-registered header/template and provider credentials.",
      ),
      IntegrationSpec(
        code = "WHATSAPP",
        name = "WhatsApp Cloud API",
        category = "MESSAGING",
        provider = "Meta / BSP",
        envPrefix = "WHATSAPP",
        transport = "CHANNEL",
        healthPath = null,
        requiredConfig = listOf("provider", "apiKey"),
        envVars =
          listOf(
            "WHATSAPP_MODE",
            "WHATSAPP_PROVIDER",
            "WHATSAPP_URL",
            "WHATSAPP_TOKEN",
            "WHATSAPP_CLOUD_ACCESS_TOKEN",
            "WHATSAPP_CLOUD_PHONE_NUMBER_ID",
          ),
        samplePayload =
          mapOf(
            "channel" to "whatsapp",
            "to" to "+919999999999",
            "template" to "appointment_confirmation",
            "language" to "en",
            "variables" to mapOf("patientName" to "Patient"),
          ),
        docs =
          "Outbound WhatsApp uses NotificationProviderService (whatsapp_cloud or generic_http). " +
            "Live requires WABA sender and approved templates.",
      ),
      IntegrationSpec(
        code = "EMAIL",
        name = "SMTP Email",
        category = "MESSAGING",
        provider = "SMTP provider",
        envPrefix = "EMAIL",
        transport = "CHANNEL",
        healthPath = null,
        requiredConfig = listOf("provider", "host"),
        envVars =
          listOf(
            "EMAIL_MODE",
            "EMAIL_PROVIDER",
            "SPRING_MAIL_HOST",
            "SPRING_MAIL_PORT",
            "SPRING_MAIL_USERNAME",
            "SPRING_MAIL_PASSWORD",
          ),
        samplePayload =
          mapOf(
            "channel" to "email",
            "to" to "patient@example.in",
            "subject" to "Discharge summary ready",
            "body" to "Your discharge summary is ready.",
          ),
        docs = "Email is dispatched via NotificationProviderService (SMTP/sandbox). Live requires SMTP host and credentials.",
      ),
      IntegrationSpec(
        code = "PACS",
        name = "PACS / DICOMweb",
        category = "IMAGING",
        provider = "Orthanc/DICOM",
        envPrefix = "PACS",
        transport = "HTTP",
        healthPath = "/system",
        requiredConfig = listOf("baseUrl"),
        envVars = listOf("PACS_MODE", "PACS_BASE_URL", "PACS_USERNAME", "PACS_PASSWORD", "PACS_DICOMWEB_URL"),
        samplePayload =
          mapOf(
            "studyInstanceUid" to "1.2.826.0.1.3680043.8.498.1",
            "modality" to "CR",
            "patientId" to "MRN-000001",
            "worklist" to mapOf("accession" to "RAD-0001", "scheduledStationAet" to "CR1"),
          ),
        docs =
          "DICOM study storage and modality worklist adapter. " +
            "Live probe calls the Orthanc /system endpoint with optional basic auth.",
      ),
      IntegrationSpec(
        code = "LIS",
        name = "Laboratory Information System (HL7 MLLP)",
        category = "LAB",
        provider = "LIS/HL7",
        envPrefix = "LIS",
        transport = "TCP",
        healthPath = null,
        requiredConfig = listOf("baseUrl"),
        envVars = listOf("LIS_MODE", "LIS_BASE_URL", "LIS_HOST", "LIS_PORT", "LIS_AE_TITLE"),
        samplePayload =
          mapOf(
            "messageType" to "ORM^O01",
            "patient" to mapOf("mrn" to "MRN-000001", "name" to "Patient"),
            "order" to mapOf("code" to "CBC", "priority" to "R"),
          ),
        docs =
          "Analyzer/LIS interface uses HL7 MLLP (host:port in baseUrl) and the existing /api/v1/hl7 endpoints; " +
            "live probe opens a TCP connection.",
      ),
    )

  private val byCode = specs.associateBy { it.code.uppercase() }

  fun find(code: String): IntegrationSpec? = byCode[code.trim().uppercase()]

  fun codes(): List<String> = specs.map { it.code }
}
