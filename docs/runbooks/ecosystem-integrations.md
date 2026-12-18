# Ecosystem integrations: notifications, ABDM, eSanjeevani

All three integrations default to a working **sandbox/stub mode** when credentials are absent. No
external onboarding is claimed; live mode requires the environment below and fails honestly when
required values are missing.

## Outbound notifications

Providers are configured per hospital and channel (`sms`, `whatsapp`, `email`, `push`) in
`notifications.provider_config` through `PUT /api/v1/notifications/providers/{channel}`, or via env
fallbacks. Secrets are masked in every API response (`secretsConfigured` lists which keys are set).

| Provider | Env |
|---|---|
| Twilio SMS | `SMS_PROVIDER=twilio`, `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_FROM_NUMBER` |
| WhatsApp Cloud API | `WHATSAPP_PROVIDER=whatsapp_cloud`, `WHATSAPP_CLOUD_ACCESS_TOKEN`, `WHATSAPP_CLOUD_PHONE_NUMBER_ID`, optional `WHATSAPP_CLOUD_API_VERSION` |
| SMTP email | `EMAIL_PROVIDER=smtp`, `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `SPRING_MAIL_PROPERTIES_MAIL_SMTP_FROM` |
| Generic HTTP (legacy) | `SMS_URL` / `SMS_API_KEY` or `WHATSAPP_URL` / `WHATSAPP_TOKEN` or `PUSH_URL` |

With no credentials (or `provider=sandbox`), sends are simulated and recorded as `SENT` with
`provider=sandbox`. Outbound sends still pass the patient per-channel communications consent and
DND gates. Failed sends retry with exponential backoff (`NOTIFICATIONS_RETRY_MS`, default 60s) up to
`max_attempts`; manual retry is `POST /api/v1/notifications/requests/{id}/retry`.

Seeded templates: `appointment_confirmation`, `visit_token`, `discharge_summary`,
`critical_lab_alert`, `payment_receipt`. They are wired to appointment booking, visit registration,
critical lab result detection, inpatient discharge and invoice paid (full payment). Per-hospital
overrides are managed through `PUT /api/v1/notifications/templates/{code}`.

## ABDM gateway

| Env | Meaning |
|---|---|
| `ABDM_MODE` | `sandbox` (default) or `live` |
| `ABDM_BASE_URL` | Gateway base URL (required in live mode) |
| `ABDM_CLIENT_ID`, `ABDM_CLIENT_SECRET` | Client credentials (required in live mode; sent as `X-Client-Id` / `X-Client-Secret`) |
| `ABDM_HIP_ID` | HIP identifier forwarded as `X-HIP-Id` |
| `ABDM_DEFAULT_HIU_URL` | Optional default HIU URL for consented bundle push |

Sandbox: ABHA verify/link is simulated (format validation plus a stored `abdm.abha_link` row),
consent request/grant/deny/revoke/callback works locally, care-context FHIR bundles are generated
from the hospital record, and HIU push is simulated when no HIU URL is configured. To exercise a
real HTTP push before onboarding, set the requester URL (or default HIU URL) to the public echo
receiver `http://<host>:8080/api/v1/interop/echo`; the push targets `<url>/data-transfer`.

## eSanjeevani

| Env | Meaning |
|---|---|
| `ESANJEEVANI_MODE` | `sandbox` (default) or `live` |
| `ESANJEEVANI_URL` | Endpoint base URL (required in live mode; optional echo receiver in sandbox) |
| `ESANJEEVANI_CLIENT_ID`, `ESANJEEVANI_CLIENT_SECRET` | Forwarded as `X-Client-Id` / `X-Client-Secret` when set |

Sandbox with no URL records the referral as `SENT` with `externalRef=ESNJ-SBX-...` and
`endpointUrl=sandbox://esanjeevani`. With a URL configured (for example the echo receiver) the
referral is POSTed to `<url>/referral` and the attempt status/detail is recorded either way.
