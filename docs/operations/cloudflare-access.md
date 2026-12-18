# Cloudflare Access for the Squamed web hostnames

Status checked via Cloudflare API: **blocked on account setup, not token permission**.

- `GET /accounts/4e15812ef9050c3973a906ff4dbc386a/access/apps` ->
  HTTP 403, code `9999`, `access.api.error.not_enabled: Access is not enabled. Visit the Access
  dashboard at https://dash.cloudflare.com/ and click the 'Enable Access' button.`
- `GET /accounts/4e15812ef9050c3973a906ff4dbc386a/access/organizations` -> same error.
- The ops account API token (`damp-bird-4b9c`, id `0cc2574b6f9f20a6de9280c6ba7ac95b`) has the
  required permission groups: `Access: Apps and Policies Write/Read`, `Access: Organizations
  Write/Read`, `Access: Apps Write/Read`, `Access: Policies Write/Read`. No Access permission is
  missing; the account just has never enabled Zero Trust / Access.
- No Access application or policy was created by this change (avoiding lockout / partial setup).

## Enablement (one-time, dashboard)

1. Open https://dash.cloudflare.com/4e15812ef9050c3973a906ff4dbc386a -> Zero Trust -> Settings
   (or Access) and click **Enable Access**.
2. Choose a team domain (e.g. `opraiz-squamed.cloudflareaccess.com`) and plan (Free covers up to
   50 users). This is account-wide; do not enable and create apps until the login method below is
   confirmed, because an Access app in front of the web hostnames will redirect every browser
   without an allowed policy to the Access login page.
3. Configure an identity provider (One-time PIN by email works with no external IdP) and note the
   IdP id if you want to pin `allowed_idps`.

## Create the Access application + policy (after enablement)

Protect the two web hostnames only. Do **not** put this app in front of
`api.squamed-2.opraiz.com` without a service token/bypass: the SPA calls the API with Bearer JWTs,
not an Access cookie, so protecting the API would break API calls from the browser.

Exact request body (one self-hosted app covering apex + www via `destinations`; replace the
allow rule with named emails or the actual email domain if different from `opraiz.com`):

```json
{
  "name": "Squamed 2.0 web",
  "domain": "squamed-2.opraiz.com",
  "type": "self_hosted",
  "session_duration": "24h",
  "destinations": [
    { "type": "public", "uri": "squamed-2.opraiz.com" },
    { "type": "public", "uri": "www.squamed-2.opraiz.com" }
  ],
  "policies": [
    {
      "name": "Allow Opraiz staff",
      "decision": "allow",
      "precedence": 1,
      "include": [
        { "email_domain": { "domain": "opraiz.com" } }
      ]
    }
  ]
}
```

```bash
ACCOUNT=4e15812ef9050c3973a906ff4dbc386a
# Token from your password manager / CLOUDFLARE_API_TOKEN env; never hardcode in git.
curl -sS -X POST "https://api.cloudflare.com/client/v4/accounts/$ACCOUNT/access/apps" \
  -H "Authorization: Bearer $CLOUDFLARE_API_TOKEN" \
  -H "Content-Type: application/json" \
  -d @- <<'JSON'
{
  "name": "Squamed 2.0 web",
  "domain": "squamed-2.opraiz.com",
  "type": "self_hosted",
  "session_duration": "24h",
  "destinations": [
    { "type": "public", "uri": "squamed-2.opraiz.com" },
    { "type": "public", "uri": "www.squamed-2.opraiz.com" }
  ],
  "policies": [
    {
      "name": "Allow Opraiz staff",
      "decision": "allow",
      "precedence": 1,
      "include": [ { "email_domain": { "domain": "opraiz.com" } } ]
    }
  ]
}
JSON
```

If you prefer separate apps per hostname, repeat the POST twice with one `domain` and one
`destinations` entry each (`www.squamed-2.opraiz.com` and `squamed-2.opraiz.com`).

Verify:

```bash
curl -sS "https://api.cloudflare.com/client/v4/accounts/$ACCOUNT/access/apps" \
  -H "Authorization: Bearer $CLOUDFLARE_API_TOKEN" | jq '.result[] | {id,name,domain,destinations}'
# Unauthenticated browser/curl should now redirect to cloudflareaccess.com:
curl -sSI https://squamed-2.opraiz.com | head -5
curl -sSI https://www.squamed-2.opraiz.com | head -5
```

If the app/policy was created wrong and locks users out, delete it immediately:

```bash
curl -sS -X DELETE "https://api.cloudflare.com/client/v4/accounts/$ACCOUNT/access/apps/<APP_ID>" \
  -H "Authorization: Bearer $CLOUDFLARE_API_TOKEN"
```

Note: `www.squamed-2.opraiz.com` currently 301-redirects to the apex; protecting both ensures the
redirect cannot be used to bypass Access on the apex.
