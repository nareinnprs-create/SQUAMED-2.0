import { describe, expect, it } from 'vitest';
import { EmergencyOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/emergency-ops/ems-dispatches' && method === 'GET') {
    return [
      {
        id: 'ems1',
        patientName: 'Ravi Kumar',
        patientId: null,
        callerPhone: '9999000011',
        location: 'MG Road',
        complaint: 'Chest pain',
        priority: 'HIGH',
        ambulanceCode: 'AMB-01',
        status: 'DISPATCHED',
        dispatchedAt: '2026-01-01T10:00:00Z',
        prearrivalAt: null,
        handoverAt: null,
      },
    ];
  }
  if (path === '/emergency-ops/ems-dispatches' && method === 'POST') return { id: 'ems2' };
  if (path.startsWith('/emergency-ops/ems-dispatches/') && method === 'PATCH') return { id: 'ems1', status: 'EN_ROUTE' };
  if (path === '/emergency-ops/mass-casualty' && method === 'GET') {
    return [
      {
        id: 'mc1',
        activationCode: 'MCI-001',
        incidentType: 'FIRE',
        location: 'Market',
        declaredAt: '2026-01-01T10:00:00Z',
        totalCasualties: 4,
        redCount: 1,
        yellowCount: 1,
        greenCount: 1,
        blackCount: 1,
        status: 'ACTIVE',
        deactivatedAt: null,
      },
    ];
  }
  if (path === '/emergency-ops/mass-casualty' && method === 'POST') return { id: 'mc2' };
  if (path === '/emergency-ops/observations') return [];
  if (path === '/emergency-ops/crash-cart-checks') {
    return [
      {
        id: 'cc1',
        cartCode: 'CC-01',
        location: 'ED Bay 1',
        checkedBy: null,
        checkedAt: '2026-01-01T10:00:00Z',
        sealIntact: true,
        defibrillatorOk: false,
        airwayOk: true,
        drugsOk: true,
        findings: 'Defib battery low',
        status: 'FAIL',
      },
    ];
  }
  if (path === '/emergency-ops/triage') return [];
  if (path === '/emergency-ops/dispositions') return [];
  if (path === '/emergency-ops/summary') {
    return {
      activeDispatches: 1,
      activeMassCasualty: 1,
      observingPatients: 0,
      failedCrashCarts: 1,
      activeTriage: 0,
      plannedDispositions: 0,
    };
  }
  return {};
}

describe('EmergencyOpsWorkspace', () => {
  it('renders summary, EMS dispatches and crash cart checks', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EmergencyOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Emergency Depth Operations')).toBe(true);
    expect(textIncludes(mounted.container, 'Active dispatches')).toBe(true);
    expect(textIncludes(mounted.container, 'Failed crash carts')).toBe(true);
    expect(textIncludes(mounted.container, 'Ravi Kumar')).toBe(true);
    await clickButton(mounted.container, 'Crash carts');
    await flush();
    expect(textIncludes(mounted.container, 'CC-01')).toBe(true);
    mounted.unmount();
  });

  it('creates an EMS dispatch', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EmergencyOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'EMS patient name', 'New Patient');
    await typeInto(mounted.container, 'EMS location', 'Station Road');
    await clickButton(mounted.container, 'Dispatch EMS');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/emergency-ops/ems-dispatches' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientName: 'New Patient',
      location: 'Station Road',
    });
    mounted.unmount();
  });

  it('activates a mass casualty event', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EmergencyOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Mass casualty');
    await flush();
    await typeInto(mounted.container, 'Activation code', 'MCI-002');
    await typeInto(mounted.container, 'Incident type', 'COLLAPSE');
    await clickButton(mounted.container, 'Activate mass casualty');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/emergency-ops/mass-casualty' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      activationCode: 'MCI-002',
      incidentType: 'COLLAPSE',
    });
    mounted.unmount();
  });
});
