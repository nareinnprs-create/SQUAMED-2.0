import { describe, expect, it } from 'vitest';
import { A11yOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/a11y-ops/preferences' && method === 'GET') {
    return [
      {
        id: 'p1',
        userId: '11111111-1111-1111-1111-111111111111',
        fontScale: 1.25,
        highContrast: true,
        reduceMotion: false,
        keyboardOnly: true,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/a11y-ops/preferences' && method === 'POST') return { id: 'p2' };
  if (path.startsWith('/a11y-ops/preferences/') && method === 'PATCH') return { id: 'p1', status: 'INACTIVE' };
  if (path === '/a11y-ops/issues' && method === 'GET') {
    return [
      {
        id: 'i1',
        pageRef: '/patients',
        ruleCode: 'WCAG_1_4_3',
        severity: 'HIGH',
        description: 'Low contrast table header',
        status: 'OPEN',
        fixedBy: null,
        fixedAt: null,
      },
    ];
  }
  if (path === '/a11y-ops/issues' && method === 'POST') return { id: 'i2' };
  if (path.startsWith('/a11y-ops/issues/') && method === 'PATCH') return { id: 'i1', status: 'FIXED' };
  if (path === '/a11y-ops/shortcuts') {
    return [
      {
        id: 's1',
        shortcutCode: 'OPEN_HELP',
        keys: '?',
        actionLabel: 'Open keyboard help',
        routePath: null,
        roleScope: null,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/a11y-ops/focus-rules') {
    return [{ id: 'f1', pageRef: '/patients', selector: '#search', orderIndex: 1, status: 'ACTIVE' }];
  }
  if (path === '/a11y-ops/sr-labels') {
    return [
      {
        id: 'sr1',
        pageRef: '/patients',
        elementSelector: '#search',
        ariaLabel: 'Search patients',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/a11y-ops/themes') {
    return [
      {
        id: 't1',
        themeCode: 'HIGH_CONTRAST',
        foreground: '#ffffff',
        background: '#000000',
        ratio: 21,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/a11y-ops/summary') {
    return {
      activePreferences: 1,
      openIssues: 1,
      fixedIssues: 2,
      verifiedIssues: 3,
      activeShortcuts: 1,
      activeFocusRules: 1,
      activeSrLabels: 1,
      activeThemes: 1,
    };
  }
  return {};
}

describe('A11yOpsWorkspace', () => {
  it('renders summary, preferences and audit issues across tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<A11yOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Active preferences')).toBe(true);
    expect(textIncludes(mounted.container, 'Open issues')).toBe(true);
    expect(textIncludes(mounted.container, 'Fixed issues')).toBe(true);
    expect(textIncludes(mounted.container, '1.25')).toBe(true);
    expect(textIncludes(mounted.container, 'Default')).toBe(false);

    await clickButton(mounted.container, 'Issues');
    await flush();
    expect(textIncludes(mounted.container, 'Low contrast table header')).toBe(true);
    expect(textIncludes(mounted.container, 'WCAG_1_4_3')).toBe(true);

    await clickButton(mounted.container, 'Shortcuts');
    await flush();
    expect(textIncludes(mounted.container, 'Open keyboard help')).toBe(true);

    await clickButton(mounted.container, 'Screen reader labels');
    await flush();
    expect(textIncludes(mounted.container, 'Search patients')).toBe(true);

    await clickButton(mounted.container, 'Contrast themes');
    await flush();
    expect(textIncludes(mounted.container, 'HIGH_CONTRAST')).toBe(true);
    mounted.unmount();
  });

  it('saves an accessibility preference', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<A11yOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Preference user ID', '22222222-2222-2222-2222-222222222222');
    await typeInto(mounted.container, 'Font scale', '1.5');
    await clickButton(mounted.container, 'Save preference');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/a11y-ops/preferences' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      userId: '22222222-2222-2222-2222-222222222222',
      fontScale: 1.5,
      highContrast: false,
      reduceMotion: false,
      keyboardOnly: false,
    });
    mounted.unmount();
  });

  it('marks an issue fixed', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<A11yOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Issues');
    await flush();
    await clickButton(mounted.container, 'Mark fixed');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/a11y-ops/issues/i1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'FIXED' });
    mounted.unmount();
  });
});
