import { describe, expect, it } from 'vitest';
import { DischargeWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/adt-ops/discharge-plans' && method === 'GET') {
    return [
      {
        id: 'plan1',
        patientId: '11111111-1111-1111-1111-111111111111',
        admissionId: 'adm1',
        plannedDate: '2026-01-05',
        dischargeType: 'ROUTINE',
        summary: 'Recovered well',
        medications: null,
        followUpDate: '2026-01-12',
        status: 'DRAFT',
        approvedBy: null,
        approvedAt: null,
      },
    ];
  }
  if (path === '/adt-ops/discharge-plans' && method === 'POST') return { id: 'plan2' };
  if (path === '/adt-ops/discharge-summaries') {
    return [
      {
        id: 'sum1',
        patientId: '11111111-1111-1111-1111-111111111111',
        admissionId: 'adm1',
        diagnosis: 'Pneumonia',
        course: 'Treated with antibiotics',
        dischargeCondition: 'Stable',
        languageCode: 'en',
        status: 'DRAFT',
        finalizedBy: null,
        finalizedAt: null,
      },
    ];
  }
  if (path === '/adt-ops/tto-items') {
    return [
      {
        id: 'tto1',
        dischargePlanId: 'plan1',
        drugName: 'Amoxicillin',
        dose: '500mg',
        frequency: 'TDS',
        durationDays: 5,
        instructions: 'After food',
      },
    ];
  }
  if (path.endsWith('/status') || path.endsWith('/finalize')) return { id: 'x' };
  return {};
}

describe('DischargeWorkspace', () => {
  it('renders plans, summaries and TTO tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DischargeWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, '2026-01-05')).toBe(true);
    await clickButton(mounted.container, 'Summaries');
    await flush();
    expect(textIncludes(mounted.container, 'Pneumonia')).toBe(true);
    await clickButton(mounted.container, 'TTO');
    await flush();
    expect(textIncludes(mounted.container, 'Amoxicillin')).toBe(true);
    mounted.unmount();
  });

  it('creates a discharge plan', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DischargeWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Plan patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'Planned date', '2026-01-06');
    await clickButton(mounted.container, 'Create plan');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/adt-ops/discharge-plans' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      plannedDate: '2026-01-06',
      dischargeType: 'ROUTINE',
    });
    mounted.unmount();
  });
});
