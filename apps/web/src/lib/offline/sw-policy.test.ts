import { readFileSync } from 'node:fs';
import path from 'node:path';
import { describe, expect, it } from 'vitest';

const source = readFileSync(path.resolve(process.cwd(), 'public/sw.js'), 'utf8');

describe('service worker offline privacy policy', () => {
  it('never caches API responses', () => {
    expect(source).not.toMatch(/OFFLINE_READ/);
    expect(source).not.toMatch(/API_CACHE/);
    expect(source).not.toMatch(/\/api\/v1\/portal/);
    expect(source).toContain("url.pathname.startsWith('/api')");
  });

  it('clears caches on activate and on CLEAR_USER_CACHES messages', () => {
    expect(source).toContain('caches.delete(key)');
    expect(source).toContain("data.type !== 'CLEAR_USER_CACHES'");
    expect(source).toContain('USER_CACHES_CLEARED');
    expect(source).toContain('postMessage');
  });
});
