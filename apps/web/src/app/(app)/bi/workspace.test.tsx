import { describe, expect, it } from 'vitest';
import { BiWorkspace } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/auth/me') return { userId: 'u1', roles: ['CEO'] };
  if (path.startsWith('/bi/kpis')) return { revenue: 25000, occupancy: 0.72 };
  if (path.startsWith('/bi/dashboards')) return { admissions: 10 };
  if (path.startsWith('/bi/reconcile')) return { balanced: true };
  if (path.startsWith('/bi/exports')) return [];
  return {};
}

describe('BiWorkspace', () => {
  it('shows the KPI table for the period', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<BiWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'revenue')).toBe(true);
    mounted.unmount();
  });
});
