# India integration hub (G2)

Backend package: `com.squamed.core.integrationhub`. Migration: `V292__integrationhub_residency.sql`.
Registry tables: `integration_hub.ih_integration`, `integration_hub.ih_probe_log`.
UI: `/integrations` → **India integration hub** tab; catalog/payload viewer included.

## Endpoints

| Method | Path | Permission | Purpose |
|---|---|---|---|
| GET | `/api/v1/integration-hub/integrations` | `integrationhub:read:integration` | List all adapters with effective mode/status/missing config |
| GET | `/api/v1/integration-hub/integrations/{code}` | `integrationhub:read:integration` | One adapter |
| POST | `/api/v1/integration-hub/integrations` | `integrationhub:manage:integration` | Upsert tenant/global config (secrets masked on read) |
| POST | `/api/v1/integration-hub/integrations/{code}/probe` | `integrationhub:probe:integration` | Live probe or sandbox readiness check |
| POST | `/api/v1/integration-hub/probe-all` | `integrationhub:probe:integration` | Probe every adapter |
| GET | `/api/v1/integration-hub/health` | `integrationhub:read:integration` | Health summary (`READY`, `READY_WITH_SANDBOX`, `DEGRADED`) |
| GET | `/api/v1/integration-hub/probes?code=` | `integrationhub:read:integration` | Probe history |
| GET | `/api/v1/integration-hub/catalog` | `integrationhub:read:integration` | Adapter catalog, env vars, required config, payload docs |
| GET | `/api/v1/integration-hub/catalog/{code}/payload` | `integrationhub:read:integration` | Documented sample payload |

## Adapters and environment configuration

Each adapter runs in `SANDBOX` by default (no external call; probe returns `SANDBOX_OK`).
Set `<PREFIX>_MODE=LIVE` (or `SQUAMED_<PREFIX>_MODE=LIVE` / `SQUAMED_<PREFIX>_MODE` env) and the
required config to enable live probing. If live is requested but required values are missing,
the adapter falls back to sandbox and reports the missing keys.

| Code | Transport | Required config | Environment variables | Sample payload / docs |
|---|---|---|---|---|
| `ABDM` | HTTP | `baseUrl`, `clientId`, `clientSecret` | `ABDM_MODE`, `ABDM_BASE_URL`, `ABDM_CLIENT_ID`, `ABDM_CLIENT_SECRET`, `ABDM_HIP_ID`, `ABDM_DEFAULT_HIU_URL` | Consent request + HI types; live HIP/HIU API at `/api/v1/abdm` |
| `ABHA` | HTTP | `baseUrl`, `clientId`, `clientSecret` | `ABHA_MODE`, `ABHA_BASE_URL`, `ABHA_CLIENT_ID`, `ABHA_CLIENT_SECRET` | `abhaNumber`, `abhaAddress`, `otp`; `/api/v1/abdm/abha/*` |
| `HFR` | HTTP | `baseUrl`, `clientId`, `clientSecret` | `HFR_MODE`, `HFR_BASE_URL`, `HFR_CLIENT_ID`, `HFR_CLIENT_SECRET`, `HFR_FACILITY_ID` | Facility lookup/sync |
| `HPR` | HTTP | `baseUrl`, `clientId`, `clientSecret` | `HPR_MODE`, `HPR_BASE_URL`, `HPR_CLIENT_ID`, `HPR_CLIENT_SECRET` | Practitioner registry lookup |
| `NHCX` | HTTP | `baseUrl`, `clientId`, `clientSecret` | `NHCX_MODE`, `NHCX_BASE_URL`, `NHCX_CLIENT_ID`, `NHCX_CLIENT_SECRET`, `NHCX_PARTICIPANT_CODE` | Claim bundle exchange; `/api/v1/nhcx/claims/{id}/bundle` |
| `ESANJEEVANI` | HTTP | `baseUrl`, `clientId`, `clientSecret` | `ESANJEEVANI_MODE`, `ESANJEEVANI_URL`, `ESANJEEVANI_CLIENT_ID`, `ESANJEEVANI_CLIENT_SECRET` | Referral send; `/api/v1/telemedicine/esanjeevani/{id}/send` |
| `IRP` | HTTP | `baseUrl`, `username`, `password` | `IRP_MODE`, `IRP_BASE_URL`, `IRP_USERNAME`, `IRP_PASSWORD`, `IRP_CLIENT_ID`, `IRP_CLIENT_SECRET`, `SQUAMED_IRP_URL`, `SQUAMED_IRP_USERNAME`, `SQUAMED_IRP_PASSWORD` | GST e-invoice JSON (Version 1.1); billing e-invoice send `mode=irp` |
| `UPI` | HTTP | `baseUrl`, `apiKey` | `UPI_MODE`, `UPI_BASE_URL`, `UPI_API_KEY`, `UPI_VPA`, `UPI_MERCHANT_ID` | Collect payload (`vpa`, `amountInr`, `transactionRef`) |
| `SMS` | CHANNEL | `provider`, `apiKey` | `SMS_MODE`, `SMS_PROVIDER`, `SMS_URL`, `SMS_API_KEY`, `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_FROM_NUMBER` | DLT header/template SMS; dispatched via `NotificationProviderService` |
| `WHATSAPP` | CHANNEL | `provider`, `apiKey` | `WHATSAPP_MODE`, `WHATSAPP_PROVIDER`, `WHATSAPP_URL`, `WHATSAPP_TOKEN`, `WHATSAPP_CLOUD_ACCESS_TOKEN`, `WHATSAPP_CLOUD_PHONE_NUMBER_ID` | WABA template message; `whatsapp_cloud` or `generic_http` |
| `EMAIL` | CHANNEL | `provider`, `host` | `EMAIL_MODE`, `EMAIL_PROVIDER`, `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | SMTP email |
| `PACS` | HTTP | `baseUrl` | `PACS_MODE`, `PACS_BASE_URL`, `PACS_USERNAME`, `PACS_PASSWORD`, `PACS_DICOMWEB_URL` | DICOMweb/Orthanc `/system` probe; study/worklist payload |
| `LIS` | TCP | `baseUrl` (host:port) | `LIS_MODE`, `LIS_BASE_URL`, `LIS_HOST`, `LIS_PORT`, `LIS_AE_TITLE` | HL7 MLLP `ORM^O01`; `/api/v1/hl7/*` |

Notification channels also read per-hospital provider config from
`notifications.provider_config` (managed in `/integrations` or notification provider admin).

## Probe behaviour

- `SANDBOX`: never makes an external call; returns `SANDBOX_OK` with missing live config.
- `LIVE` HTTP: `GET <baseUrl><healthPath>` (default per adapter) with bearer/`x-api-key` or basic
  auth; `2xx/3xx` = `HEALTHY`, otherwise `DEGRADED`.
- `LIVE` TCP (LIS): TCP connect to `host:port` (default 2575).
- `LIVE` channel: SMTP socket check or configured HTTP endpoint; provider credentials present
  without a safe probe URL returns `READY`.
- Every probe is persisted in `integration_hub.ih_probe_log` and updates the adapter row.

## External actions still required

Live credentials/registrations cannot be created from code: ABDM/HFR/HPR/NHCX sandbox or
production onboarding, eSanjeevani institutional onboarding, IRP/GSP credentials and signing,
UPI PSP merchant account, DLT/WABA/SMTP accounts. Until configured, adapters operate in sandbox
mode and the status/readiness API reports exactly which values are missing.
