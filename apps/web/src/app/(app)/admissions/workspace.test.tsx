import { describe, expect, it } from 'vitest';
import { AdmissionsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/adt-ops/admissions' && method === 'GET') {
    return [
      {
        id: 'adm1',
        patientId: '11111111-1111-1111-1111-111111111111',
        encounterId: null,
        admissionType: 'ELECTIVE',
        ward: 'Ward A',
        bedCode: 'A-101',
        admittingDoctor: 'Dr Rao',
        reason: 'Surgery',
        status: 'ADMITTED',
        admittedAt: '2026-01-01T10:00:00Z',
        expectedDischargeAt: null,
        dischargedAt: null,
      },
    ];
  }
  if (path === '/adt-ops/admissions' && method === 'POST') return { id: 'adm2' };
  if (path === '/adt-ops/transfers') {
    return [
      {
        id: 'tr1',
        patientId: '11111111-1111-1111-1111-111111111111',
        fromWard: 'Ward A',
        fromBed: 'A-101',
        toWard: 'ICU',
        toBed: 'ICU-2',
        reason: 'Deteriorating',
        status: 'REQUESTED',
        requestedAt: '2026-01-01T11:00:00Z',
        completedAt: null,
      },
    ];
  }
  if (path === '/adt-ops/birth-death') {
    return [
      {
        id: 'bd1',
        patientId: null,
        recordType: 'BIRTH',
        eventAt: '2026-01-01T12:00:00Z',
        certificateNo: null,
        informant: 'Mother',
        municipalReported: false,
        status: 'PENDING',
      },
    ];
  }
  if (path === '/adt-ops/summary') {
    return {
      activeAdmissions: 1,
      activeReservations: 2,
      pendingTransfers: 1,
      pendingDischargePlans: 0,
      draftSummaries: 0,
      pendingBirthDeath: 1,
    };
  }
  return {};
}

describe('AdmissionsWorkspace', () => {
  it('renders summary, admissions, transfers and birth/death tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AdmissionsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active admissions')).toBe(true);
    expect(textIncludes(mounted.container, 'A-101')).toBe(true);
    await clickButton(mounted.container, 'Transfers');
    await flush();
    expect(textIncludes(mounted.container, 'ICU-2')).toBe(true);
    await clickButton(mounted.container, 'Birth/Death');
    await flush();
    expect(textIncludes(mounted.container, 'Mother')).toBe(true);
    mounted.unmount();
  });

  it('creates an admission', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AdmissionsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Admission patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'Admission ward', 'Ward B');
    await typeInto(mounted.container, 'Admission bed code', 'B-202');
    await clickButton(mounted.container, 'Admit patient');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/adt-ops/admissions' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      admissionType: 'ELECTIVE',
      ward: 'Ward B',
      bedCode: 'B-202',
    });
    mounted.unmount();
  });
});
