import { describe, expect, it } from 'vitest';
import { GroupWorkspace } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/group/groups') return [{ id: 'g1', code: 'SHG', name: 'Squamed Health Group' }];
  if (path.includes('/consolidation')) return { totalRevenue: 25000, totalExpenses: 5000, totalNet: 20000, hospitals: [{ hospitalName: 'Squamed Demo Hospital', revenue: 25000 }] };
  if (path.includes('/intercompany')) return [];
  if (path === '/group/referrals') return [];
  if (path.includes('/directory')) return [];
  return {};
}

describe('GroupWorkspace', () => {
  it('shows the consolidated revenue and the hospital', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<GroupWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();
    expect(textIncludes(mounted.container, '25000.00 QAR')).toBe(true);
    expect(textIncludes(mounted.container, 'Squamed Demo Hospital')).toBe(true);
    mounted.unmount();
  });
});
