import { describe, expect, it } from 'vitest';
import { PublicHealthWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/public-health/diseases') {
    return [
      { code: 'DENGUE', name: 'Dengue', category: 'VECTOR_BORNE', authority: 'IDSP / NVBDCP' },
      { code: 'TB', name: 'Tuberculosis', category: 'NOTIFIABLE_INFECTION', authority: 'NTEP / RNTCP' },
    ];
  }
  if (path === '/public-health/cases/summary') {
    return {
      total: 2,
      byDiseaseCode: { DENGUE: 1, TB: 1 },
      byStatus: { REPORTED: 1, NOTIFIED: 1 },
      byNotificationStatus: { PENDING: 1, NOTIFIED: 1 },
    };
  }
  if (path === '/public-health/cases') {
    return [
      {
        id: 'c1',
        patientId: 'P-1001',
        diseaseCode: 'DENGUE',
        diseaseName: 'Dengue',
        severity: 'MODERATE',
        status: 'REPORTED',
        notificationStatus: 'PENDING',
        authority: 'IDSP / NVBDCP',
        createdAt: '2026-12-20T10:00:00Z',
      },
    ];
  }
  if (path === '/public-health/outbreaks') {
    return [
      {
        id: 'o1',
        diseaseCode: 'DENGUE',
        title: 'Dengue cluster in Ward 4',
        area: 'Ward 4',
        casesCount: 12,
        status: 'OPEN',
        detectedAt: '2026-12-19T10:00:00Z',
      },
    ];
  }
  if (path === '/public-health/programs') {
    return [{ code: 'NTEP', name: 'National Tuberculosis Elimination Programme', authority: 'MoHFW / NTEP' }];
  }
  if (path === '/public-health/enrollments') {
    return [
      {
        id: 'e1',
        patientId: 'P-2002',
        programCode: 'NTEP',
        programName: 'National Tuberculosis Elimination Programme',
        enrollmentNumber: 'ENR-1001',
        status: 'ACTIVE',
        startDate: '2026-12-01',
      },
    ];
  }
  return [];
}

describe('PublicHealthWorkspace', () => {
  it('shows notifiable cases, outbreaks and national program enrollments', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PublicHealthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Total cases')).toBe(true);
    expect(textIncludes(mounted.container, 'P-1001')).toBe(true);
    expect(textIncludes(mounted.container, 'Dengue')).toBe(true);
    expect(textIncludes(mounted.container, 'Reported')).toBe(true);

    await clickButton(mounted.container, 'Outbreaks');
    await flush();
    expect(textIncludes(mounted.container, 'Dengue cluster in Ward 4')).toBe(true);
    expect(textIncludes(mounted.container, 'Ward 4')).toBe(true);

    await clickButton(mounted.container, 'National programs');
    await flush();
    expect(textIncludes(mounted.container, 'ENR-1001')).toBe(true);
    expect(textIncludes(mounted.container, 'P-2002')).toBe(true);

    mounted.unmount();
  });
});
