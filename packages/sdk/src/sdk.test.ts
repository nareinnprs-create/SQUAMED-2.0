import { readFileSync } from 'node:fs';
import { describe, expect, it, vi } from 'vitest';
import { ApiError, SquamedSdk, operations } from './index';
import { render } from '../scripts/render.mjs';

const BASE = 'https://squamed.test';

function sdkWith(response: Response, token: string | null = 'tok') {
  const fetchImpl = vi.fn().mockResolvedValue(response) as unknown as typeof fetch;
  const sdk = new SquamedSdk({ baseURL: BASE, getAccessToken: () => token, fetchImpl });
  return { sdk, fetchImpl };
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
    const { sdk, fetchImpl } = sdkWith(new Response('{"data":{}}', { status: 200 }));
    await sdk.call('GET /api/v1/patients/{id}', {
      pathParams: { id: 'a b/c' },
      query: { status: 'active', tag: ['x', 'y'], skip: undefined, gone: null },
    });
    const [url, init] = (fetchImpl as unknown as ReturnType<typeof vi.fn>).mock.calls[0];
    expect(url).toBe(`${BASE}/api/v1/patients/a%20b%2Fc?status=active&tag=x&tag=y`);
    expect((init as RequestInit).method).toBe('GET');
    expect((init as RequestInit).body).toBeUndefined();
  });

  it('sends the bearer token and a JSON body', async () => {
    const { sdk, fetchImpl } = sdkWith(new Response('{"data":{"id":"1"}}', { status: 201 }));
    const result = await sdk.call<{ data: { id: string } }>('POST /api/v1/patients', {
      body: { firstName: 'A' },
    });
    const [, init] = (fetchImpl as unknown as ReturnType<typeof vi.fn>).mock.calls[0];
    const request = init as RequestInit;
    expect(request.method).toBe('POST');
    expect(request.body).toBe('{"firstName":"A"}');
    expect((request.headers as Record<string, string>).Authorization).toBe('Bearer tok');
    expect(result.data.id).toBe('1');
  });

  it('refuses to call an operation with a missing path parameter', async () => {
    const { sdk } = sdkWith(new Response('{}', { status: 200 }));
    await expect(sdk.call('GET /api/v1/patients/{id}')).rejects.toThrow('MISSING_PATH_PARAM: id');
  });

  it('maps an error envelope to ApiError and reports 401', async () => {
    const onUnauthorized = vi.fn();
    const fetchImpl = vi
      .fn()
      .mockResolvedValue(
        new Response('{"error":{"code":"FX_RATE_NOT_FOUND","message":"no rate"},"timestamp":"t"}', {
          status: 400,
        }),
      ) as unknown as typeof fetch;
    const sdk = new SquamedSdk({ baseURL: BASE, getAccessToken: () => 'tok', fetchImpl, onUnauthorized });
    const failure = (await sdk
      .call('GET /api/v1/group/{groupId}/consolidation', { pathParams: { groupId: 'g' } })
      .catch((e) => e)) as ApiError;
    expect(failure).toBeInstanceOf(ApiError);
    expect(failure.status).toBe(400);
    expect(failure.code).toBe('FX_RATE_NOT_FOUND');
    expect(failure.message).toBe('no rate');
    expect(onUnauthorized).not.toHaveBeenCalled();
  });

  it('returns undefined for 204 and clears the session on 401', async () => {
    const onUnauthorized = vi.fn();
    const fetchImpl = vi
      .fn()
      .mockResolvedValueOnce(new Response(null, { status: 204 }))
      .mockResolvedValueOnce(new Response('{}', { status: 401 })) as unknown as typeof fetch;
    const sdk = new SquamedSdk({ baseURL: BASE, fetchImpl, onUnauthorized });
    await expect(sdk.call('DELETE /api/v1/ai/models/{id}', { pathParams: { id: 'm' } })).resolves.toBeUndefined();
    await sdk.call('DELETE /api/v1/ai/models/{id}', { pathParams: { id: 'm' } }).catch(() => undefined);
    expect(onUnauthorized).toHaveBeenCalledTimes(1);
  });
});
