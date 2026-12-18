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

  it('renders KPI rows, dashboard metrics and group intelligence from the SQL-backed API', async () => {
    const fixture = fixtureApi((path) => {
      if (path === '/auth/me') return { userId: 'u1', roles: ['CEO'] };
      if (path.startsWith('/bi/kpis')) {
        return {
          period: '2026-12',
          kpis: [
            { code: 'ADMISSIONS', name: 'Admissions in period', unit: 'count', value: 12 },
            { code: 'BED_OCCUPANCY_PCT', name: 'Bed occupancy', unit: '%', value: 75.5 },
          ],
        };
      }
      if (path.startsWith('/bi/dashboards')) {
        return { role: 'CEO', period: '2026-12', metrics: [{ code: 'ADMISSIONS', name: 'Admissions in period', unit: 'count', value: 12 }] };
      }
      if (path.startsWith('/bi/reconcile')) return { period: '2026-12', reconciled: true, mismatches: [], note: 'SQL KPI snapshot vs live operational figures' };
      if (path === '/bi/group-intelligence') {
        return {
          available: true,
          hospitals: [{ hospitalId: 'h1', name: 'Squamed Demo Hospital', bedsFree: 8, bedsTotal: 20, occupancyPct: 60, edWaiting: 2, admissions: 5, transferScore: 42 }],
          totals: { bedsTotal: 20, bedsFree: 8 },
          benchmarks: { OCCUPANCY: { metric: 'OCCUPANCY', optedIn: 1, rows: [{ label: 'Hospital 1', metric: 'OCCUPANCY', value: 60, rank: 1 }] } },
        };
      }
      if (path === '/bi/operations-twin') return null;
      return {};
    });
    const mounted = mount(<BiWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Admissions in period')).toBe(true);
    expect(textIncludes(mounted.container, '75.5')).toBe(true);
    expect(textIncludes(mounted.container, 'Squamed Demo Hospital')).toBe(true);
    expect(textIncludes(mounted.container, 'Hospital 1')).toBe(true);
    mounted.unmount();
  });
});
