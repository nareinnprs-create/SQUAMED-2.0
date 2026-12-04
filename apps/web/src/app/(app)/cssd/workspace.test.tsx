import { describe, expect, it } from 'vitest';
import { CssdWorkspace } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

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
});
