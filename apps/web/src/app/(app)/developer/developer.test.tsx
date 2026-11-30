import { describe, expect, it } from 'vitest';
import { DeveloperWorkspace, buildAppPayload, credentialBadge, parseList, type AppDto, type CredentialDto, type DeveloperDto } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, inputByLabel, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';


const developer: DeveloperDto = {
  id: 'dev-1',
  name: 'Northwind Labs',
  email: 'dev@northwind.test',
  organization: 'Northwind',
  status: 'ACTIVE',
};

const app: AppDto = {
  id: 'app-1',
  developerId: 'dev-1',
  hospitalId: null,
  name: 'Ward board',
  description: 'Reads bed status',
  scopes: ['patient:read', 'bed:read'],
  status: 'ACTIVE',
};

const credential: CredentialDto = {
  id: 'cred-1',
  appId: 'app-1',
  keyPrefix: 'sqk_live_ab',
  scopes: ['patient:read'],
  status: 'ACTIVE',
  expiresAt: null,
  lastUsedAt: null,
};

describe('parseList', () => {
  it('splits on commas, semicolons and whitespace', () => {
    expect(parseList('patient:read, bed:read;order:write')).toEqual([
      'patient:read',
      'bed:read',
      'order:write',
    ]);
  });

  it('drops blanks and duplicates while keeping the first spelling', () => {
    expect(parseList(' patient:read ,, patient:read  bed:read ')).toEqual(['patient:read', 'bed:read']);
  });

  it('returns nothing for an empty line', () => {
    expect(parseList('   ')).toEqual([]);
  });
});

describe('buildAppPayload', () => {
  it('trims and omits an empty description', () => {
    expect(
      buildAppPayload({ developerId: 'dev-1', name: ' Ward board ', description: '  ', scopes: 'patient:read' }),
    ).toEqual({ developerId: 'dev-1', name: 'Ward board', scopes: ['patient:read'] });
  });

  it('keeps a description that has content', () => {
    expect(
      buildAppPayload({ developerId: 'dev-1', name: 'Ward board', description: ' Reads beds ', scopes: 'bed:read' }),
    ).toEqual({ developerId: 'dev-1', name: 'Ward board', description: 'Reads beds', scopes: ['bed:read'] });
  });
});

describe('credentialBadge', () => {
  it('maps the states a key can be in', () => {
    expect(credentialBadge('ACTIVE')).toEqual({ tone: 'success', label: 'Active' });
    expect(credentialBadge('REVOKED')).toEqual({ tone: 'critical', label: 'Revoked' });
    expect(credentialBadge('EXPIRED')).toEqual({ tone: 'warning', label: 'Expired' });
  });

  it('passes an unknown state through instead of inventing a label', () => {
    expect(credentialBadge('PENDING')).toEqual({ tone: 'neutral', label: 'PENDING' });
  });
});

describe('DeveloperWorkspace', () => {
  it('lists accounts and apps, then loads the keys of the chosen app', async () => {
    const { apiFetch, calls } = fixtureApi((path) => {
      if (path === '/developer/accounts') return [developer];
      if (path === '/developer/apps') return [app];
      if (path === '/developer/apps/app-1/credentials') return [credential];
      if (path === '/developer/apps/app-1/webhooks') return [];
      if (path.startsWith('/developer/agents')) return [];
      return null;
    });
    const view = mount(<DeveloperWorkspace apiFetch={apiFetch} />);
    await flush();

    expect(textIncludes(view.container, 'Northwind Labs')).toBe(true);
    expect(textIncludes(view.container, 'Ward board')).toBe(true);
    expect(textIncludes(view.container, 'patient:read, bed:read')).toBe(true);

    await clickButton(view.container, 'Manage keys');
    await flush();
    expect(calls.some((call) => call.path === '/developer/apps/app-1/credentials')).toBe(true);
    expect(textIncludes(view.container, 'sqk_live_ab…')).toBe(true);
    view.unmount();
  });

  it('registers an app with parsed scopes', async () => {
    const { apiFetch, calls } = fixtureApi((path) => {
      if (path === '/developer/accounts') return [developer];
      if (path === '/developer/apps') return [];
      return null;
    });
    const view = mount(<DeveloperWorkspace apiFetch={apiFetch} />);
    await flush();

    await clickButton(view.container, 'New app');
    await flush();
    // Modals render through a portal into document.body and stay mounted when closed, so scope every
    // query to the dialog by its title.
    const appDialog = dialog('Register app');
    await chooseOption(appDialog, 'Developer', 'dev-1');
    await typeInto(appDialog, 'Name', 'Ward board');
    await typeInto(appDialog, 'Scopes', 'patient:read, bed:read');
    await clickButton(appDialog, 'Register');
    await flush();

    const post = calls.find((call) => call.path === '/developer/apps' && call.options?.method === 'POST');
    expect(post).toBeDefined();
    expect(JSON.parse(String(post?.options?.body))).toEqual({
      developerId: 'dev-1',
      name: 'Ward board',
      scopes: ['patient:read', 'bed:read'],
    });
    view.unmount();
  });

  it('shows a newly issued secret once and offers to revoke the key', async () => {
    const { apiFetch, calls } = fixtureApi((path, options) => {
      if (path === '/developer/accounts') return [developer];
      if (path === '/developer/apps') return [app];
      if (path === '/developer/apps/app-1/credentials' && options?.method === 'POST') {
        return { credential, secret: 'sqk_live_abcdef' };
      }
      if (path === '/developer/apps/app-1/credentials') return [credential];
      if (path === '/developer/apps/app-1/webhooks') return [];
      if (path.startsWith('/developer/agents')) return [];
      return null;
    });
    const view = mount(<DeveloperWorkspace apiFetch={apiFetch} />);
    await flush();

    await clickButton(view.container, 'Manage keys');
    await flush();
    await clickButton(view.container, 'Issue key');
    await flush();
    expect(inputByLabel(dialog('Key issued'), 'Secret').value).toBe('sqk_live_abcdef');
    expect(textIncludes(dialog('Key issued'), 'shown once')).toBe(true);

    await clickButton(dialog('Key issued'), 'I have stored it');
    await flush();
    expect(document.body.textContent?.includes('sqk_live_abcdef')).toBe(false);

    await clickButton(view.container, 'Revoke');
    await flush();
    expect(calls.some((call) => call.path === '/developer/credentials/cred-1/revoke')).toBe(true);
    view.unmount();
  });
});

/** A dialog is mounted even while closed, so find it by its title rather than by visibility. */
function dialog(title: string): HTMLElement {
  const found = Array.from(document.querySelectorAll<HTMLElement>('[role="dialog"]')).find((element) =>
    element.textContent?.includes(title),
  );
  if (!found) throw new Error(`No dialog titled "${title}"`);
  return found;
}
describe('DeveloperWorkspace webhooks and agents', () => {
  it('lists endpoints and shows their deliveries', async () => {
    const { apiFetch, calls } = fixtureApi((path) => {
      if (path === '/developer/accounts') return [developer];
      if (path === '/developer/apps') return [app];
      if (path === '/developer/apps/app-1/credentials') return [credential];
      if (path === '/developer/apps/app-1/webhooks') {
        return [{ id: 'hook-1', appId: 'app-1', url: 'https://partner.test/hook', eventTypes: ['patient.created'], status: 'ACTIVE' }];
      }
      if (path.startsWith('/developer/agents')) return [];
      if (path === '/developer/webhooks/hook-1/deliveries') {
        return [{ id: 'd-1', eventId: 'e-1', eventType: 'patient.created', status: 'FAILED', attempts: 3, lastError: 'timeout' }];
      }
      return null;
    });
    const view = mount(<DeveloperWorkspace apiFetch={apiFetch} />);
    await flush();
    await clickButton(view.container, 'Manage keys');
    await flush();
    expect(textIncludes(view.container, 'https://partner.test/hook')).toBe(true);
    expect(textIncludes(view.container, 'patient.created')).toBe(true);

    await clickButton(view.container, 'Show');
    await flush();
    expect(calls.some((call) => call.path === '/developer/webhooks/hook-1/deliveries')).toBe(true);
    expect(textIncludes(view.container, 'FAILED')).toBe(true);
    expect(textIncludes(view.container, 'timeout')).toBe(true);
    view.unmount();
  });

  it('registers an endpoint with parsed event types', async () => {
    const { apiFetch, calls } = fixtureApi((path) => {
      if (path === '/developer/accounts') return [developer];
      if (path === '/developer/apps') return [app];
      if (path === '/developer/apps/app-1/credentials') return [];
      if (path === '/developer/apps/app-1/webhooks') return [];
      if (path.startsWith('/developer/agents')) return [];
      return null;
    });
    const view = mount(<DeveloperWorkspace apiFetch={apiFetch} />);
    await flush();
    await clickButton(view.container, 'Manage keys');
    await flush();

    await clickButton(view.container, 'Add endpoint');
    await flush();
    const dialogEl = dialog('Add webhook endpoint');
    await typeInto(dialogEl, 'URL', 'https://partner.test/hook');
    await typeInto(dialogEl, 'Event types', 'patient.created, admission.admitted');
    await clickButton(dialogEl, 'Add');
    await flush();

    const post = calls.find((call) => call.path === '/developer/apps/app-1/webhooks' && call.options?.method === 'POST');
    expect(JSON.parse(String(post?.options?.body))).toEqual({
      url: 'https://partner.test/hook',
      eventTypes: ['patient.created', 'admission.admitted'],
    });
    view.unmount();
  });

  it('registers an agent with tools, events and a cost cap', async () => {
    const { apiFetch, calls } = fixtureApi((path) => {
      if (path === '/developer/accounts') return [developer];
      if (path === '/developer/apps') return [app];
      if (path === '/developer/apps/app-1/credentials') return [];
      if (path === '/developer/apps/app-1/webhooks') return [];
      if (path.startsWith('/developer/agents')) return [];
      return null;
    });
    const view = mount(<DeveloperWorkspace apiFetch={apiFetch} />);
    await flush();
    await clickButton(view.container, 'Manage keys');
    await flush();

    await clickButton(view.container, 'New agent');
    await flush();
    const dialogEl = dialog('Register agent');
    await typeInto(dialogEl, 'Code', 'ward-watch');
    await typeInto(dialogEl, 'Name', 'Ward watcher');
    await typeInto(dialogEl, 'Tools', 'ping, bed-status');
    await typeInto(dialogEl, 'Events', 'admission.admitted');
    await typeInto(dialogEl, 'Daily cost cap (USD)', '2.5');
    await clickButton(dialogEl, 'Register');
    await flush();

    const post = calls.find((call) => call.path === '/developer/agents' && call.options?.method === 'POST');
    expect(JSON.parse(String(post?.options?.body))).toEqual({
      appId: 'app-1',
      code: 'ward-watch',
      name: 'Ward watcher',
      tools: ['ping', 'bed-status'],
      events: ['admission.admitted'],
      dailyCostCapUsd: 2.5,
    });
    view.unmount();
  });

  it('suspends an active agent and activates a suspended one', async () => {
    const agents = [
      { id: 'a-1', appId: 'app-1', code: 'live', name: 'Live', status: 'ACTIVE', tools: ['ping'], events: [], dailyCostCapUsd: 1, suspendedReason: null },
      { id: 'a-2', appId: 'app-1', code: 'paused', name: 'Paused', status: 'SUSPENDED', tools: ['ping'], events: [], dailyCostCapUsd: 1, suspendedReason: 'manual' },
    ];
    const { apiFetch, calls } = fixtureApi((path) => {
      if (path === '/developer/accounts') return [developer];
      if (path === '/developer/apps') return [app];
      if (path === '/developer/apps/app-1/credentials') return [];
      if (path === '/developer/apps/app-1/webhooks') return [];
      if (path.startsWith('/developer/agents')) return agents;
      return null;
    });
    const view = mount(<DeveloperWorkspace apiFetch={apiFetch} />);
    await flush();
    await clickButton(view.container, 'Manage keys');
    await flush();

    await clickButton(view.container, 'Suspend');
    await flush();
    await clickButton(view.container, 'Activate');
    await flush();
    expect(calls.some((call) => call.path === '/developer/agents/a-1/suspend')).toBe(true);
    expect(calls.some((call) => call.path === '/developer/agents/a-2/activate')).toBe(true);
    view.unmount();
  });
});