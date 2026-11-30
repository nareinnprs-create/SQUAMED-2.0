# @squamed/sdk

Third-party client for the Squamed API, generated from `docs/contracts/openapi-v1.json`.

## Why generated

A hand-maintained client drifts from the API silently: a path changes, the SDK keeps compiling, and a
developer finds out at runtime. This package is regenerated from the committed contract snapshot and
its test fails if the two ever differ.

## Usage

```ts
import { SquamedSdk, ApiError } from '@squamed/sdk';

const sdk = new SquamedSdk({
  baseURL: 'https://squamed.example.com',
  getAccessToken: async () => session.accessToken,
  onUnauthorized: () => session.clear(),
});

// Path parameters, query parameters and the body are passed separately; the SDK builds the URL.
const patients = await sdk.call('GET /api/v1/patients', {
  query: { status: 'active', page: 1 },
});

const created = await sdk.call('POST /api/v1/patients', {
  body: { firstName: 'Noura', lastName: 'Al-Mansoori' },
});
```

`call` returns the parsed response body. Most endpoints wrap their payload in `{ "data": ... }`; the
SDK returns it as-is rather than guessing at the envelope.

## Operations

Every operation is keyed by `METHOD path`:

```ts
import { operations } from '@squamed/sdk';

Object.keys(operations).filter((id) => id.includes('/intercompany'));
// ['GET /api/v1/group/{groupId}/intercompany', 'POST /api/v1/group/{groupId}/intercompany']
```

Keys are method + path rather than Spring's generated `operationId` (`create_1`), so renaming a
controller method never breaks a caller.

## Errors

Non-2xx responses throw `ApiError` with `status`, the platform's `code` (for example
`FX_RATE_NOT_FOUND`), `message` and the raw `body`. A 401 also invokes `onUnauthorized`.

## Regenerating

```bash
npm run codegen --workspace @squamed/sdk   # rewrites src/generated/operations.ts
npm test --workspace @squamed/sdk          # fails if the committed file is stale
```

Regenerate whenever `docs/contracts/openapi-v1.json` changes. CI runs the same test, so a stale SDK
cannot merge.
