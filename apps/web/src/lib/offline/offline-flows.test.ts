import { afterEach, describe, expect, it, vi } from 'vitest';
import { isWriteAllowed, resetOfflineWriteRules } from './write-whitelist';
import { registerOfflineFlows } from './offline-flows';
import { enqueueOfflineWrite, flushOutbox, pendingOfflineWrites } from './outbox';

afterEach(() => {
  resetOfflineWriteRules();
  localStorage.clear();
  vi.restoreAllMocks();
});

describe('H3.2 offline flows', () => {
  it('queues only the three clinical flows', () => {
    registerOfflineFlows();
    expect(isWriteAllowed('POST', '/nursing/mar/m1/administer')).toBe(true);
    expect(isWriteAllowed('POST', '/encounters/e1/notes')).toBe(true);
    expect(isWriteAllowed('POST', '/encounters/notes/n1/sign')).toBe(true);
    expect(isWriteAllowed('PATCH', '/queue/entries/consult/C-01/call')).toBe(true);
    // Not queued: money and prescriptions are online-only.
    expect(isWriteAllowed('POST', '/billing/invoices')).toBe(false);
    expect(isWriteAllowed('POST', '/encounters/e1/prescriptions')).toBe(false);
  });

  it('keeps the write with its idempotency key and replays it once', async () => {
    registerOfflineFlows();
    const queued = enqueueOfflineWrite('POST', '/nursing/mar/m1/administer', { dose: '500 mg' });
    expect(queued.accepted).toBe(true);
    expect(pendingOfflineWrites()).toHaveLength(1);
    const key = pendingOfflineWrites()[0].idempotencyKey;

    const fetchImpl = vi.fn().mockResolvedValue(new Response('{}', { status: 200 }));
    const result = await flushOutbox({ fetchImpl: fetchImpl as unknown as typeof fetch, baseUrl: 'https://api.test' });

    expect(result.sent).toBe(1);
    expect(pendingOfflineWrites()).toHaveLength(0);
    const [url, init] = fetchImpl.mock.calls[0];
    expect(url).toBe('https://api.test/nursing/mar/m1/administer');
    expect((init as RequestInit).headers).toMatchObject({ 'Idempotency-Key': key });
  });

  it('replays against the API base, not the web origin', async () => {
    registerOfflineFlows();
    enqueueOfflineWrite('POST', '/nursing/mar/m1/administer', { dose: '500 mg' });
    const fetchImpl = vi.fn().mockResolvedValue(new Response('{}', { status: 200 }));
    await flushOutbox({ fetchImpl: fetchImpl as unknown as typeof fetch, baseUrl: 'https://api.example.com/api/v1' });
    const [url] = fetchImpl.mock.calls[0];
    expect(String(url).startsWith('https://api.example.com/api/v1/')).toBe(true);
  });

  it('holds the queue when the network is still down', async () => {
    registerOfflineFlows();
    enqueueOfflineWrite('POST', '/encounters/e1/notes', { subjective: 'fever' });
    const fetchImpl = vi.fn().mockRejectedValue(new Error('offline'));
    const result = await flushOutbox({ fetchImpl: fetchImpl as unknown as typeof fetch });
    expect(result.remaining).toBe(1);
    expect(pendingOfflineWrites()).toHaveLength(1);
  });
});
