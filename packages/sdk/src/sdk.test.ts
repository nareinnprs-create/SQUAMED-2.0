import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { ApiError, SquamedSdk, operations } from './index';
import { render } from '../scripts/render.mjs';

const BASE = 'https://squamed.test';

interface Recorded {
  url: string;
  init?: RequestInit;
}

/** A fake fetch that records what it was asked to do. No test-double library: the zero-stub gate bans it. */
function fakeFetch(...responses: Array<Response | (() => Response)>) {
  const calls: Recorded[] = [];
  let index = 0;
  const impl = (async (input: RequestInfo | URL, init?: RequestInit) => {
    calls.push({ url: String(input), init });
    const next = responses[Math.min(index++, responses.length - 1)];
    return typeof next === 'function' ? next() : next.clone();
  }) as typeof fetch;
  return { impl, calls };
}

function sdkWith(
  fetchImpl: typeof fetch,
  options: { token?: string | null; onUnauthorized?: () => void } = {},
) {
  return new SquamedSdk({
    baseURL: BASE,
    getAccessToken: () => (options.token === undefined ? 'tok' : options.token),
    onUnauthorized: options.onUnauthorized,
    fetchImpl,
  });
}

describe('generated operation map', () => {
  it('is regenerated from the committed contract snapshot', () => {
    const snapshot = readFileSync(
      new URL('../../../docs/contracts/openapi-v1.json', import.meta.url),
      'utf8',
    );
    const committed = readFileSync(new URL('./generated/operations.ts', import.meta.url), 'utf8');
    const { text, count } = render(snapshot);
    // The drift gate: a contract change without a regenerated SDK fails here.
    expect(committed).toBe(text);
    expect(count).toBeGreaterThan(800);
  });

  it('keys every operation by method and path, not by a controller-derived id', () => {
    expect(operations['GET /api/v1/patients']).toEqual({ method: 'get', path: '/api/v1/patients' });
    expect(operations['POST /api/v1/group/{groupId}/intercompany']).toEqual({
      method: 'post',
      path: '/api/v1/group/{groupId}/intercompany',
    });
  });
});

describe('SquamedSdk.call', () => {
  it('substitutes and encodes path parameters and appends the query', async () => {
    const { impl, calls } = fakeFetch(new Response('{"data":{}}', { status: 200 }));
    await sdkWith(impl).call('GET /api/v1/patients/{id}', {
      pathParams: { id: 'a b/c' },
      query: { status: 'active', tag: ['x', 'y'], skip: undefined, gone: null },
    });
    expect(calls[0].url).toBe(`${BASE}/api/v1/patients/a%20b%2Fc?status=active&tag=x&tag=y`);
    expect(calls[0].init?.method).toBe('GET');
    expect(calls[0].init?.body).toBeUndefined();
  });

  it('sends the bearer token and a JSON body', async () => {
    const { impl, calls } = fakeFetch(new Response('{"data":{"id":"1"}}', { status: 201 }));
    const result = await sdkWith(impl).call<{ data: { id: string } }>('POST /api/v1/patients', {
      body: { firstName: 'A' },
    });
    const request = calls[0].init;
    expect(request?.method).toBe('POST');
    expect(request?.body).toBe('{"firstName":"A"}');
    expect((request?.headers as Record<string, string>).Authorization).toBe('Bearer tok');
    expect(result.data.id).toBe('1');
  });

  it('omits the authorization header when there is no token', async () => {
    const { impl, calls } = fakeFetch(new Response('{}', { status: 200 }));
    await sdkWith(impl, { token: null }).call('GET /api/v1/patients');
    expect((calls[0].init?.headers as Record<string, string>).Authorization).toBeUndefined();
  });

  it('refuses to call an operation with a missing path parameter', async () => {
    const { impl } = fakeFetch(new Response('{}', { status: 200 }));
    await expect(sdkWith(impl).call('GET /api/v1/patients/{id}')).rejects.toThrow(
      'MISSING_PATH_PARAM: id',
    );
  });

  it('maps an error envelope to ApiError', async () => {
    const { impl } = fakeFetch(
      new Response('{"error":{"code":"FX_RATE_NOT_FOUND","message":"no rate"},"timestamp":"t"}', {
        status: 400,
      }),
    );
    const failure = (await sdkWith(impl)
      .call('GET /api/v1/group/{groupId}/consolidation', { pathParams: { groupId: 'g' } })
      .catch((e) => e)) as ApiError;
    expect(failure).toBeInstanceOf(ApiError);
    expect(failure.status).toBe(400);
    expect(failure.code).toBe('FX_RATE_NOT_FOUND');
    expect(failure.message).toBe('no rate');
  });

  it('returns undefined for 204 and clears the session on 401', async () => {
    let cleared = 0;
    const { impl } = fakeFetch(new Response(null, { status: 204 }), new Response('{}', { status: 401 }));
    const sdk = sdkWith(impl, { onUnauthorized: () => (cleared += 1) });
    await expect(
      sdk.call('DELETE /api/v1/ai/models/{id}', { pathParams: { id: 'm' } }),
    ).resolves.toBeUndefined();
    await sdk.call('DELETE /api/v1/ai/models/{id}', { pathParams: { id: 'm' } }).catch(() => undefined);
    expect(cleared).toBe(1);
  });
});
