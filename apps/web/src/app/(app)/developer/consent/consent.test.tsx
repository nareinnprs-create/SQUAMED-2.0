import { describe, expect, it } from 'vitest';
import { ConsentView, readQuery } from './consent-view';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function setQuery(search: string): void {
  window.history.replaceState({}, '', `/developer/consent${search}`);
}

describe('readQuery', () => {
  it('reads the client, redirect, repeated scopes and state', () => {
    setQuery('?client_id=soc_1&redirect_uri=https%3A%2F%2Fpartner.test%2Fcb&scope=patient:read&scope=bed:read&state=xyz');
    expect(readQuery()).toEqual({
      clientId: 'soc_1',
      redirectUri: 'https://partner.test/cb',
      scopes: ['patient:read', 'bed:read'],
      state: 'xyz',
    });
  });

  it('returns empty values when nothing is present', () => {
    setQuery('');
    expect(readQuery()).toEqual({ clientId: '', redirectUri: '', scopes: [], state: null });
  });
});

describe('ConsentPage', () => {
  it('shows the app and the scopes it is asking for', async () => {
    setQuery('?client_id=soc_1&redirect_uri=https%3A%2F%2Fpartner.test%2Fcb&scope=patient:read&state=xyz');
    const { apiFetch, calls } = fixtureApi((path) => {
      if (path.startsWith('/oauth/authorize/preview')) {
        return { appName: 'Partner App', clientId: 'soc_1', scopes: ['patient:read'] };
      }
      return null;
    });
    const view = mount(<ConsentView apiFetch={apiFetch} navigate={() => undefined} />);
    // The page waits for the session before it asks for a preview.
    await flush();
    expect(calls.some((call) => call.path.startsWith('/oauth/authorize/preview'))).toBe(true);
    expect(textIncludes(view.container, 'Partner App')).toBe(true);
    expect(textIncludes(view.container, 'patient:read')).toBe(true);
    expect(textIncludes(view.container, 'partner.test')).toBe(true);
    view.unmount();
  });

  it('posts the approval and navigates to the returned redirect', async () => {
    setQuery('?client_id=soc_1&redirect_uri=https%3A%2F%2Fpartner.test%2Fcb&scope=patient:read&state=xyz');
    const navigated: string[] = [];
    const { apiFetch, calls } = fixtureApi((path) => {
      if (path.startsWith('/oauth/authorize/preview')) {
        return { appName: 'Partner App', clientId: 'soc_1', scopes: ['patient:read'] };
      }
      if (path === '/oauth/authorize') {
        return { code: 'abc', redirectTo: 'https://partner.test/cb?code=abc&state=xyz', state: 'xyz' };
      }
      return null;
    });
    const view = mount(<ConsentView apiFetch={apiFetch} navigate={(url) => navigated.push(url)} />);
    await flush();
    await clickButton(view.container, 'Approve');
    await flush();

    const post = calls.find((call) => call.path === '/oauth/authorize');
    expect(post?.options?.method).toBe('POST');
    expect(JSON.parse(String(post?.options?.body))).toEqual({
      clientId: 'soc_1',
      redirectUri: 'https://partner.test/cb',
      scopes: ['patient:read'],
      state: 'xyz',
    });
    expect(navigated).toEqual(['https://partner.test/cb?code=abc&state=xyz']);
    view.unmount();
  });

  it('sends the user back with access_denied when they refuse', async () => {
    setQuery('?client_id=soc_1&redirect_uri=https%3A%2F%2Fpartner.test%2Fcb&scope=patient:read&state=xyz');
    const navigated: string[] = [];
    const { apiFetch } = fixtureApi((path) => {
      if (path.startsWith('/oauth/authorize/preview')) {
        return { appName: 'Partner App', clientId: 'soc_1', scopes: ['patient:read'] };
      }
      return null;
    });
    const view = mount(<ConsentView apiFetch={apiFetch} navigate={(url) => navigated.push(url)} />);
    await flush();
    await clickButton(view.container, 'Deny');
    await flush();
    expect(navigated).toEqual(['https://partner.test/cb?error=access_denied&state=xyz']);
    view.unmount();
  });
});
