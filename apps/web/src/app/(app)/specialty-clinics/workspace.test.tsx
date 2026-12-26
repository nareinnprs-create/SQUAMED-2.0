import { describe, expect, it } from 'vitest';
import { SpecialtyClinicsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/specialty-clinics/visits' && method === 'GET') {
    return [
      {
        id: 'v1',
        patientId: '11111111-1111-1111-1111-111111111111',
        specialtyCode: 'cardiology',
        clinicCode: 'OPD-101',
        visitDate: '2026-01-10',
        chiefComplaint: 'Chest pain',
        assessment: 'Stable angina',
        plan: 'Stress test',
        followUpDate: '2026-02-10',
        status: 'COMPLETED',
      },
    ];
  }
  if (path === '/specialty-clinics/visits' && method === 'POST') return { id: 'v2' };
  if (path === '/specialty-clinics/scores') {
    return [
      {
        id: 's1',
        patientId: '11111111-1111-1111-1111-111111111111',
        specialtyCode: 'neurology',
        scoreType: 'NIHSS',
        scoreValue: 4,
        riskLevel: 'MODERATE',
        status: 'RECORDED',
        recordedAt: '2026-01-10T10:00:00Z',
      },
    ];
  }
  if (path === '/specialty-clinics/screenings') return [];
  if (path === '/specialty-clinics/procedures') return [];
  if (path === '/specialty-clinics/followups') return [];
  if (path === '/specialty-clinics/registry') {
    return [
      {
        id: 'r1',
        specialtyCode: 'cardiology',
        registryCode: 'HF-REGISTRY',
        patientId: '11111111-1111-1111-1111-111111111111',
        enrolledOn: '2026-01-10',
        status: 'ENROLLED',
      },
    ];
  }
  if (path === '/specialty-clinics/pages') {
    return [
      {
        id: 'p1',
        specialtyCode: 'cardiology',
        title: 'Cardiology Clinic',
        description: 'Heart care',
        sections: 'Services|Conditions|Tests|Team',
        active: true,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/specialty-clinics/summary') {
    return {
      completedVisits: 1,
      recordedScores: 2,
      referredScreenings: 0,
      plannedProcedures: 1,
      plannedFollowups: 1,
      enrolledRegistry: 1,
      activePages: 31,
    };
  }
  return {};
}

describe('SpecialtyClinicsWorkspace', () => {
  it('renders summary, visits and score tab', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SpecialtyClinicsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Specialty Clinics Depth')).toBe(true);
    expect(textIncludes(mounted.container, 'Completed visits')).toBe(true);
    expect(textIncludes(mounted.container, 'Chest pain')).toBe(true);
    await clickButton(mounted.container, 'Scores');
    await flush();
    expect(textIncludes(mounted.container, 'NIHSS')).toBe(true);
    mounted.unmount();
  });

  it('creates a specialty visit', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SpecialtyClinicsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Visit patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'Specialty code', 'cardiology');
    await typeInto(mounted.container, 'Visit date', '2026-01-12');
    await typeInto(mounted.container, 'Chief complaint', 'Palpitations');
    await clickButton(mounted.container, 'Create visit');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/specialty-clinics/visits' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      specialtyCode: 'cardiology',
      visitDate: '2026-01-12',
      chiefComplaint: 'Palpitations',
    });
    mounted.unmount();
  });
});
