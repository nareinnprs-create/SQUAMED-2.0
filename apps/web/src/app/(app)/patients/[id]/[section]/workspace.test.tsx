import { describe, expect, it } from 'vitest';
import { Patient360PlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

const PATIENT_ID = '11111111-1111-1111-1111-111111111111';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === `/patient-360/patient/${PATIENT_ID}/overview`) {
    return {
      patientId: PATIENT_ID,
      summary: {
        id: 'sum1',
        patientId: PATIENT_ID,
        summaryJson: '{"risk":"low"}',
        generatedAt: '2026-01-02T10:00:00Z',
        status: 'FRESH',
      },
      careGaps: [
        {
          id: 'g1',
          patientId: PATIENT_ID,
          gapType: 'SCREENING',
          description: 'HbA1c overdue',
          dueDate: '2026-01-10',
          status: 'OPEN',
          resolvedAt: null,
        },
      ],
      timelineEvents: [
        {
          id: 'ev1',
          patientId: PATIENT_ID,
          eventType: 'ENCOUNTER',
          title: 'OPD visit',
          detail: null,
          occurredAt: '2026-01-01T10:00:00Z',
          status: 'ACTIVE',
        },
      ],
    };
  }
  if (path === '/patient-360/summary') {
    return { sectionViews: 2, openCareGaps: 1, resolvedCareGaps: 0, freshSummaries: 1, activeTimelineEvents: 1 };
  }
  if (path === `/clinical-chart/notes?patientId=${PATIENT_ID}`) {
    return [
      {
        id: 'n1',
        noteType: 'PROGRESS',
        specialty: 'General Medicine',
        content: 'Patient stable on follow-up',
        status: 'SIGNED',
        signedAt: '2026-01-01T11:00:00Z',
      },
    ];
  }
  if (path === `/patient-360/care-gaps/${'g1'}/status` && method === 'PATCH') return { id: 'g1', status: 'RESOLVED' };
  if (path === '/patient-360/care-gaps' && method === 'POST') return { id: 'g2' };
  if (path === '/patient-360/summaries' && method === 'POST') return { id: 'sum2' };
  if (path === '/patient-360/section-views' && method === 'POST') return { id: 'sv1' };
  if (path === `/patient360/${PATIENT_ID}`) return {};
  if (path.startsWith('/clinical-chart/')) return [];
  if (path.startsWith('/patient-access/')) return [];
  return {};
}

describe('Patient360PlusWorkspace', () => {
  it('renders care gaps and resolves one', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<Patient360PlusWorkspace apiFetch={fixture.apiFetch} patientId={PATIENT_ID} section="care-gaps" />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'HbA1c overdue')).toBe(true);
    expect(textIncludes(mounted.container, 'OPEN')).toBe(true);
    await clickButton(mounted.container, 'Resolve');
    await flush();
    const call = fixture.calls.find((c) => c.path === '/patient-360/care-gaps/g1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'RESOLVED' });
    mounted.unmount();
  });

  it('renders summary cache and generates a summary', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<Patient360PlusWorkspace apiFetch={fixture.apiFetch} patientId={PATIENT_ID} section="summary" />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, '{"risk":"low"}')).toBe(true);
    expect(textIncludes(mounted.container, 'FRESH')).toBe(true);
    await clickButton(mounted.container, 'Generate summary');
    await flush();
    const call = fixture.calls.find((c) => c.path === '/patient-360/summaries' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ patientId: PATIENT_ID });
    mounted.unmount();
  });

  it('renders notes for the notes section', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<Patient360PlusWorkspace apiFetch={fixture.apiFetch} patientId={PATIENT_ID} section="notes" />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Patient stable on follow-up')).toBe(true);
    expect(textIncludes(mounted.container, 'SIGNED')).toBe(true);
    mounted.unmount();
  });

  it('renders empty state for unknown sections', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<Patient360PlusWorkspace apiFetch={fixture.apiFetch} patientId={PATIENT_ID} section="unknown" />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Unknown patient 360 section')).toBe(true);
    mounted.unmount();
  });
});
