The contract was stable; the client was not. This adds `packages/sdk` — a third-party client generated from the committed OpenAPI snapshot.

## What is built

| Deliverable | How |
|---|---|
| Generated operation map | `scripts/render.mjs` (pure) + `scripts/generate.mjs` (CLI) → `src/generated/operations.ts`, 881 operations |
| Stable keys | `METHOD path`, not Spring's `operationId` (`create_1`) — a controller rename cannot break a caller |
| Drift gate | The test renders in memory and compares with the committed file; a contract change without regeneration fails CI |
| Runtime | `SquamedSdk.call(id, { pathParams, query, body, headers })` — path substitution with encoding, query serialisation (arrays repeated, null/undefined skipped), bearer token, `ApiError` with the platform's `code`, `onUnauthorized` on 401, `undefined` on 204 |
| Dependencies | None at runtime, deliberately |
| Docs | `packages/sdk/README.md` with usage and the regeneration command |

## The bug this slice caught in itself

The first version imported the CLI from the test. The CLI writes the file before the comparison, so the drift gate could never fail — it was testing that the generator had just run. Split into a pure renderer and a thin CLI; I verified the gate fails by appending a line to the generated file and watching the test go red, then restored it.

## Tests

7 in `packages/sdk/src/sdk.test.ts`: drift, path/query building with encoding, JSON body + bearer header, missing path parameter, error-envelope → `ApiError`, 204, 401.

Frontend gates (typecheck + lint + test) run the package through turbo; `package-lock.json` is updated so `npm ci` resolves the new workspace.

## What this does not include

The developer portal UI, and OAuth `authorization_code` — which needs a consent screen, i.e. the portal.
