import { describe, expect, it } from 'vitest';
import { CommandCentreWorkspace, type CommandCentreOverview } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

const overview: CommandCentreOverview = {
  generatedAt: '2026-12-24T09:00:00Z',
  hospitalId: 'h1',
  beds: { total: 100, occupied: 82, available: 18, occupancyPct: 82 },
  emergency: { activeRegistrations: 9, triagePending: 4, criticalEsi: 2 },
  ot: { todayCases: 7, scheduled: 5, inProgress: 2 },
  handoffs: { pending: 6, accepted: 3, overdue: 1, byTargetDepartment: { IPD: 4, OT: 2 } },
  pharmacy: {
    stockAlerts: 3,
    expiringSoon: 5,
    satelliteLocations: 11,
    satelliteStockValue: 12345.5,
  },
  billing: {
    invoicesToday: 14,
    collectedToday: 98765.43,
    outstandingInvoices: 8,
    unpaidAmount: 43210.5,
  },
  quality: { openIncidents: 1, openCapa: 2 },
  worklists: { total: 37 },
  alerts: [
    {
      id: 'ed-critical-esi',
      severity: 'critical',
      area: 'emergency',
      title: 'Critical ESI patients in ED',
      detail: '2 ESI 1-2 patient(s) active in emergency',
      count: 2,
      link: '/emergency',
    },
    {
      id: 'beds-occupancy',
      severity: 'warning',
      area: 'beds',
      title: 'Bed occupancy high',
      detail: '82 of 100 beds occupied (82%)',
      count: 82,
      link: '/ward',
    },
  ],
};

describe('CommandCentreWorkspace', () => {
  it('renders KPIs, alerts and department handoff workload', async () => {
    const fixture = fixtureApi((path) => {
      if (path === '/command-centre/overview') return overview;
      return {};
    });
    const mounted = mount(<CommandCentreWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(fixture.calls[0]?.path).toBe('/command-centre/overview');
    expect(textIncludes(mounted.container, '82%')).toBe(true);
    expect(textIncludes(mounted.container, '82 occupied')).toBe(true);
    expect(textIncludes(mounted.container, 'Critical ESI patients in ED')).toBe(true);
    expect(textIncludes(mounted.container, 'Bed occupancy high')).toBe(true);
    expect(textIncludes(mounted.container, '4 triage pending')).toBe(true);
    expect(textIncludes(mounted.container, '11 satellite locations')).toBe(true);
    expect(textIncludes(mounted.container, '98,765.43')).toBe(true);
    expect(textIncludes(mounted.container, '43,210.50')).toBe(true);
    expect(textIncludes(mounted.container, '37 open worklist items')).toBe(true);
    expect(textIncludes(mounted.container, 'IPD')).toBe(true);
    expect(textIncludes(mounted.container, 'OT')).toBe(true);
    mounted.unmount();
  });

  it('shows an error state when the overview fails to load', async () => {
    const fixture = fixtureApi(() => {
      throw new Error('Command centre unavailable');
    });
    const mounted = mount(<CommandCentreWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Command centre unavailable')).toBe(true);
    mounted.unmount();
  });
});
