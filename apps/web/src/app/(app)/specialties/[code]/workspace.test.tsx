import { describe, expect, it } from 'vitest';
import { SpecialtyDeepLinkWorkspace } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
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
  if (path === '/specialty-clinics/visits?specialtyCode=cardiology') {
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
  if (path === '/specialty-clinics/scores?specialtyCode=cardiology') {
    return [
      {
        id: 's1',
        patientId: '11111111-1111-1111-1111-111111111111',
        specialtyCode: 'cardiology',
        scoreType: 'GRACE',
        scoreValue: 120,
        riskLevel: 'MODERATE',
        status: 'RECORDED',
        recordedAt: '2026-01-10T10:00:00Z',
      },
    ];
  }
  if (path === '/specialty-clinics/screenings?specialtyCode=cardiology') {
    return [
      {
        id: 'sn1',
        patientId: '11111111-1111-1111-1111-111111111111',
        specialtyCode: 'cardiology',
        screeningType: 'NUTRITION',
        result: 'Normal',
        status: 'SCREENED',
        screenedAt: '2026-01-10T11:00:00Z',
      },
    ];
  }
  return [];
}

describe('SpecialtyDeepLinkWorkspace', () => {
  it('renders page details and specialty tables', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SpecialtyDeepLinkWorkspace code="cardiology" apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Cardiology Clinic')).toBe(true);
    expect(textIncludes(mounted.container, 'Heart care')).toBe(true);
    expect(textIncludes(mounted.container, 'Conditions')).toBe(true);
    expect(textIncludes(mounted.container, 'Chest pain')).toBe(true);
    expect(textIncludes(mounted.container, 'GRACE')).toBe(true);
    expect(textIncludes(mounted.container, 'NUTRITION')).toBe(true);
    expect(fixture.calls.some((c) => c.path === '/specialty-clinics/visits?specialtyCode=cardiology')).toBe(true);
    expect(fixture.calls.some((c) => c.path === '/specialty-clinics/scores?specialtyCode=cardiology')).toBe(true);
    expect(fixture.calls.some((c) => c.path === '/specialty-clinics/screenings?specialtyCode=cardiology')).toBe(true);
    expect(mounted.container.querySelector('a[href="/specialty-clinics"]')).toBeTruthy();
    mounted.unmount();
  });

  it('shows fallback for unknown specialty code', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SpecialtyDeepLinkWorkspace code="unknown-specialty" apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'No specialty clinic page is configured')).toBe(true);
    mounted.unmount();
  });
});
