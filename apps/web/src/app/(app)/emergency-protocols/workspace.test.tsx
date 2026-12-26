import { describe, expect, it } from 'vitest';
import { EmergencyProtocolsWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/emergency-protocols/cases' && method === 'GET') {
    return [
      {
        id: 'pc1',
        patientId: '11111111-1111-1111-1111-111111111111',
        protocolCode: 'SNAKE_BITE',
        severity: 'HIGH',
        status: 'ACTIVE',
        startedAt: '2026-01-01T10:00:00Z',
        closedAt: null,
      },
    ];
  }
  if (path === '/emergency-protocols/cases' && method === 'POST') return { id: 'pc2' };
  if (path.startsWith('/emergency-protocols/cases/') && method === 'PATCH') return { id: 'pc1', status: 'CLOSED' };
  if (path === '/emergency-protocols/steps') {
    return [
      {
        id: 'st1',
        protocolCaseId: 'pc1',
        stepCode: 'ASV_FIRST_DOSE',
        stepName: 'ASV first dose',
        status: 'PENDING',
        performedAt: null,
        notes: null,
      },
    ];
  }
  if (path === '/emergency-protocols/antivenom') {
    return [
      {
        id: 'av1',
        protocolCaseId: 'pc1',
        patientId: '11111111-1111-1111-1111-111111111111',
        productType: 'ASV',
        dose: '10 vials',
        batchNo: 'B-101',
        administeredAt: '2026-01-01T10:30:00Z',
        status: 'GIVEN',
      },
    ];
  }
  if (path === '/emergency-protocols/triage') return [];
  if (path === '/emergency-protocols/observations') return [];
  if (path === '/emergency-protocols/disasters') {
    return [
      {
        id: 'd1',
        activationCode: 'CODE-BLUE',
        incidentType: 'Mass casualty',
        declaredAt: '2026-01-01T11:00:00Z',
        status: 'ACTIVE',
        deactivatedAt: null,
      },
    ];
  }
  if (path === '/emergency-protocols/mlc') {
    return [
      {
        id: 'm1',
        patientId: null,
        mlcNo: 'MLC-2026-001',
        policeStation: 'MG Road',
        firNo: 'FIR-12',
        injuryType: 'Road traffic accident',
        status: 'REGISTERED',
        reportedAt: '2026-01-01T12:00:00Z',
      },
    ];
  }
  if (path === '/emergency-protocols/summary') {
    return {
      activeCases: 1,
      pendingSteps: 2,
      antivenomGiven: 3,
      triagedPatients: 4,
      observingPatients: 5,
      activeDisasters: 1,
      openMlc: 1,
    };
  }
  return {};
}

describe('EmergencyProtocolsWorkspace', () => {
  it('renders summary, protocol cases, MLC and disasters', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EmergencyProtocolsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'India Emergency Protocols')).toBe(true);
    expect(textIncludes(mounted.container, 'Active protocol cases')).toBe(true);
    expect(textIncludes(mounted.container, 'SNAKE_BITE')).toBe(true);

    await clickButton(mounted.container, 'MLC');
    await flush();
    expect(textIncludes(mounted.container, 'MLC-2026-001')).toBe(true);

    await clickButton(mounted.container, 'Disasters');
    await flush();
    expect(textIncludes(mounted.container, 'CODE-BLUE')).toBe(true);
    mounted.unmount();
  });

  it('starts a protocol case and closes an existing case', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EmergencyProtocolsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Case patient ID', '11111111-1111-1111-1111-111111111111');
    await chooseOption(mounted.container, 'Protocol code', 'STEMI');
    await typeInto(mounted.container, 'Severity', 'CRITICAL');
    await clickButton(mounted.container, 'Start protocol case');
    await flush();

    const create = fixture.calls.find((c) => c.path === '/emergency-protocols/cases' && c.options?.method === 'POST');
    expect(create).toBeTruthy();
    expect(JSON.parse(String(create?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      protocolCode: 'STEMI',
      severity: 'CRITICAL',
    });

    await clickButton(mounted.container, 'Close case');
    await flush();
    const patch = fixture.calls.find(
      (c) => c.path === '/emergency-protocols/cases/pc1/status' && c.options?.method === 'PATCH',
    );
    expect(patch).toBeTruthy();
    expect(JSON.parse(String(patch?.options?.body))).toMatchObject({ status: 'CLOSED' });
    mounted.unmount();
  });
});
