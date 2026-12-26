import { describe, expect, it } from 'vitest';
import { DialysisPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/dialysis-plus/pmndp-claims' && method === 'GET') {
    return [
      {
        id: 'c1',
        patientId: '11111111-1111-1111-1111-111111111111',
        sessionDate: '2026-01-05',
        packageCode: 'PMNDP-HD',
        amountInr: 1500,
        status: 'DRAFT',
        submittedAt: null,
        settledAt: null,
      },
    ];
  }
  if (path === '/dialysis-plus/pmndp-claims' && method === 'POST') return { id: 'c2' };
  if (path.startsWith('/dialysis-plus/pmndp-claims/') && method === 'PATCH') return { id: 'c1', status: 'SUBMITTED' };
  if (path === '/dialysis-plus/dialyzer-reuse') {
    return [
      {
        id: 'r1',
        patientId: null,
        dialyzerCode: 'FX80',
        reuseNo: 3,
        status: 'IN_USE',
        lastUsedAt: '2026-01-05T10:00:00Z',
      },
    ];
  }
  if (path === '/dialysis-plus/water-quality') {
    return [
      {
        id: 'w1',
        location: 'RO Loop A',
        testType: 'TOC',
        result: '12 ppb',
        status: 'PASS',
        testedAt: '2026-01-05T10:00:00Z',
      },
    ];
  }
  if (path === '/dialysis-plus/hepatitis-isolation') {
    return [
      {
        id: 'i1',
        patientId: '22222222-2222-2222-2222-222222222222',
        machineCode: 'HD-04',
        isolationType: 'HBSAG',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/dialysis-plus/vascular-access') {
    return [
      {
        id: 'a1',
        patientId: '33333333-3333-3333-3333-333333333333',
        accessType: 'AV_FISTULA',
        site: 'Left forearm',
        status: 'FUNCTIONAL',
      },
    ];
  }
  if (path === '/dialysis-plus/anemia') {
    return [
      {
        id: 'an1',
        patientId: '44444444-4444-4444-4444-444444444444',
        hemoglobinGdl: 9.4,
        esaDose: '4000 IU',
        ironStatus: 'LOW',
        status: 'PLANNED',
      },
    ];
  }
  if (path === '/dialysis-plus/peritoneal') {
    return [
      {
        id: 'p1',
        patientId: '55555555-5555-5555-5555-555555555555',
        exchangeType: 'CAPD',
        cyclesPerDay: 4,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/dialysis-plus/home-visits') {
    return [
      {
        id: 'v1',
        patientId: '66666666-6666-6666-6666-666666666666',
        visitDate: '2026-01-08',
        status: 'PLANNED',
        notes: null,
      },
    ];
  }
  if (path === '/dialysis-plus/summary') {
    return {
      pmndpDraft: 1,
      pmndpSubmitted: 2,
      pmndpSettled: 3,
      reuseInUse: 1,
      waterFail: 0,
      isolationActive: 1,
      accessFunctional: 1,
      anemiaPlanned: 1,
      pdActive: 1,
      homeVisitsPlanned: 1,
    };
  }
  return [];
}

describe('DialysisPlusWorkspace', () => {
  it('renders summary, tabs and PMNDP claims', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DialysisPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Dialysis Plus')).toBe(true);
    expect(textIncludes(mounted.container, 'PMNDP draft')).toBe(true);
    expect(textIncludes(mounted.container, 'Water failures')).toBe(true);
    expect(textIncludes(mounted.container, 'PMNDP-HD')).toBe(true);
    await clickButton(mounted.container, 'Water quality');
    await flush();
    expect(textIncludes(mounted.container, 'RO Loop A')).toBe(true);
    await clickButton(mounted.container, 'Hepatitis isolation');
    await flush();
    expect(textIncludes(mounted.container, 'HD-04')).toBe(true);
    await clickButton(mounted.container, 'Home visits');
    await flush();
    expect(textIncludes(mounted.container, '2026-01-08')).toBe(true);
    mounted.unmount();
  });

  it('creates a PMNDP claim', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DialysisPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'PMNDP patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'Session date', '2026-01-06');
    await typeInto(mounted.container, 'Package code', 'PMNDP-HD');
    await typeInto(mounted.container, 'Amount (INR)', '1500');
    await clickButton(mounted.container, 'Create PMNDP claim');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/dialysis-plus/pmndp-claims' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      sessionDate: '2026-01-06',
      packageCode: 'PMNDP-HD',
      amountInr: 1500,
    });
    mounted.unmount();
  });

  it('submits a draft PMNDP claim', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DialysisPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Submit');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/dialysis-plus/pmndp-claims/c1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'SUBMITTED' });
    mounted.unmount();
  });
});
