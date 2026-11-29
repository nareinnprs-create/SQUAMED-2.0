A backend that mints short-lived tokens instead of holding a long-lived key.

## What is built (`V130`)

| Deliverable | How |
|---|---|
| Client registration | `POST /developer/apps/{id}/oauth-clients {redirectUris}` → `client_id` (`soc_…`) + secret **shown once**; redirect URIs validated as absolute http(s) at registration |
| Token endpoint | `POST /api/v1/oauth/token {grantType, clientId, clientSecret}` — public by definition; `client_credentials` returns `Bearer` with `expires_in: 3600` |
| One gate, not two | **The token is an `api_credential` row with an expiry**, so it travels the same filter and the same `PERM_<scope>` check as an API key |

That last row is the design decision: a second token type would mean a second authentication path to keep correct. Reusing the credential path means scopes, revocation, rate limits and analytics all apply to OAuth tokens for free.

## Tests

`oauthClientCredentialsCoverage`:

1. Invalid redirect URI → 400 at registration.
2. Wrong secret → 400.
3. `authorization_code` → 400 `OAUTH_GRANT_UNSUPPORTED` (refused, not silently downgraded).
4. Valid exchange → `Bearer`, 3600 s, and the token authenticates a scoped read (200).
5. The token is refused a write outside the app's scopes (403) — it inherits exactly the app's rights, no more.

## What this does not include

**`authorization_code`.** It needs a consent screen for a human to approve the grant; issuing a code with nobody to approve it would be theatre. That belongs with the portal, as do SDK generation and the UI itself.

Full chain: see CI on this PR.
