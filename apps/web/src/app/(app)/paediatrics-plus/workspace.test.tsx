import { describe, expect, it } from 'vitest';
import { PaedPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/paediatrics-plus/picu' && method === 'GET') {
    return [
      {
        id: 'p1',
        patientId: '11111111-1111-1111-1111-111111111111',
        weightKg: 12.5,
        picuLevel: 'PICU',
        status: 'ADMITTED',
        admittedAt: '2026-01-01T10:00:00Z',
        dischargedAt: null,
      },
    ];
  }
  if (path === '/paediatrics-plus/picu' && method === 'POST') return { id: 'p2' };
  if (path === '/paediatrics-plus/aefi' && method === 'GET') {
    return [
      {
        id: 'a1',
        patientId: '22222222-2222-2222-2222-222222222222',
        vaccineCode: 'BCG',
        reaction: 'Fever',
        severity: 'MILD',
        status: 'REPORTED',
        reviewedBy: null,
        reviewedAt: null,
      },
    ];
  }
  if (path === '/paediatrics-plus/aefi' && method === 'POST') return { id: 'a2' };
  if (path === '/paediatrics-plus/summary') {
    return {
      activePicu: 1,
      referredImnci: 2,
      enrolledMalnutrition: 3,
      orsZincGiven: 4,
      vitaminADue: 5,
      uipDue: 6,
      openAefi: 1,
      growthRecorded: 7,
      doseOrdersChecked: 8,
      schoolReferred: 2,
    };
  }
  return [];
}

describe('PaedPlusWorkspace', () => {
  it('renders summary, PICU admissions and AEFI reports', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PaedPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active PICU')).toBe(true);
    expect(textIncludes(mounted.container, 'UIP due')).toBe(true);
    expect(textIncludes(mounted.container, 'PICU')).toBe(true);
    expect(textIncludes(mounted.container, '12.5')).toBe(true);
    await clickButton(mounted.container, 'AEFI');
    await flush();
    expect(textIncludes(mounted.container, 'Fever')).toBe(true);
    mounted.unmount();
  });

  it('creates a PICU admission', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PaedPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'PICU patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'PICU weight kg', '9.4');
    await clickButton(mounted.container, 'Admit patient');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/paediatrics-plus/picu' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      weightKg: 9.4,
      picuLevel: 'PICU',
    });
    mounted.unmount();
  });

  it('creates an AEFI report', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PaedPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'AEFI');
    await flush();
    await typeInto(mounted.container, 'AEFI patient ID', '22222222-2222-2222-2222-222222222222');
    await typeInto(mounted.container, 'AEFI vaccine code', 'OPV');
    await typeInto(mounted.container, 'AEFI reaction', 'Rash');
    await clickButton(mounted.container, 'Report AEFI');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/paediatrics-plus/aefi' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '22222222-2222-2222-2222-222222222222',
      vaccineCode: 'OPV',
      reaction: 'Rash',
    });
    mounted.unmount();
  });
});
