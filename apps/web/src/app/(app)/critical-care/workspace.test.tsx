import { describe, expect, it } from 'vitest';
import { CriticalCareWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const flowsheet = {
  id: 'f1',
  patientId: 'p1',
  shift: 'MORNING',
  recordedAt: '2026-12-25T08:00:00Z',
  gcs: 14,
  mapMmhg: 78,
  heartRate: 92,
  spo2: 97,
  respiratoryRate: 18,
  temperatureC: 37.2,
  urineOutputMl: 40,
  fluidBalanceMl: -120,
  notes: null,
};

const news = {
  id: 'n1',
  patientId: 'p1',
  score: 8,
  riskLevel: 'HIGH',
  triggers: ['SpO2 low', 'HR high'],
  recordedAt: '2026-12-25T08:10:00Z',
  acknowledged: false,
  notes: null,
};

function fixtures(path: string): unknown {
  if (path === '/critical-care/summary') {
    return {
      flowsheetsToday: 1,
      highNewsOpen: 1,
      runningInfusions: 0,
      codeBlueEventsToday: 0,
      ventilatorRecordsToday: 0,
    };
  }
  if (path === '/critical-care/flowsheets') return [flowsheet];
  if (path === '/critical-care/ventilators') return [];
  if (path === '/critical-care/infusions') return [];
  if (path === '/critical-care/news') return [news];
  if (path === '/critical-care/code-blue') return [];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MRN-1' };
  return {};
}

describe('CriticalCareWorkspace', () => {
  it('renders the summary, flowsheet and patient name', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CriticalCareWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Flowsheets today')).toBe(true);
    expect(textIncludes(mounted.container, 'High NEWS open')).toBe(true);
    expect(textIncludes(mounted.container, 'MORNING')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    mounted.unmount();
  });

  it('creates a flowsheet through the API', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/critical-care/flowsheets' && options?.method === 'POST') {
        return { ...flowsheet, id: 'f2' };
      }
      return fixtures(path);
    });
    const mounted = mount(<CriticalCareWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Patient ID', 'p2');
    await typeInto(mounted.container, 'GCS', '15');
    await clickButton(mounted.container, 'Save flowsheet');
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/critical-care/flowsheets' && entry.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: 'p2',
      shift: 'MORNING',
      gcs: 15,
    });
    mounted.unmount();
  });

  it('acknowledges a NEWS score from the NEWS/MEWS tab', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/critical-care/news/n1/acknowledge' && options?.method === 'PATCH') {
        return { ...news, acknowledged: true };
      }
      return fixtures(path);
    });
    const mounted = mount(<CriticalCareWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'NEWS/MEWS');
    await flush();
    expect(textIncludes(mounted.container, 'SpO2 low')).toBe(true);

    await clickButton(mounted.container, 'Acknowledge');
    await flush();
    expect(
      fixture.calls.some(
        (entry) => entry.path === '/critical-care/news/n1/acknowledge' && entry.options?.method === 'PATCH',
      ),
    ).toBe(true);
    mounted.unmount();
  });
});
