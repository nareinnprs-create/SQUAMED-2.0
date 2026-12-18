import { describe, expect, it } from 'vitest';
import { CssdWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/ops/cssd/trays') return [{ id: 't1', code: 'TRAY-1', name: 'Laparotomy set', status: 'sterile' }];
  if (path === '/ops/cssd/traceability') return [];
  return {};
}

describe('CssdWorkspace', () => {
  it('shows the trays and their status', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CssdWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'TRAY-1')).toBe(true);
    expect(textIncludes(mounted.container, 'Laparotomy set')).toBe(true);
    mounted.unmount();
  });

  it('issues a sterile tray linked to a surgery case', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/ops/cssd/trays' && options?.method === 'POST') return {};
      if (path === '/ops/cssd/trays') return [{ id: 't1', code: 'TRAY-1', name: 'Laparotomy set', status: 'AVAILABLE' }];
      if (path === '/ops/cssd/traceability') return { tray: { id: 't1', code: 'TRAY-1', name: 'Laparotomy set', status: 'AVAILABLE' }, cycles: [] };
      if (path === '/surgery/schedules') return [{ id: 's1', procedureName: 'Appendectomy', status: 'scheduled', scheduledStartAt: null }];
      return {};
    });
    const mounted = mount(<CssdWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Issue');
    await flush();
    await chooseOption(document.body, 'Surgery case', 's1');
    await clickButton(document.body, 'Issue tray');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/ops/cssd/trays/t1/issue');
    expect(call?.options?.method).toBe('POST');
    expect(JSON.parse(String(call?.options?.body))).toEqual({ surgeryScheduleId: 's1' });
    mounted.unmount();
  });
});
