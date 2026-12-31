import { describe, expect, it } from 'vitest';
import { WardWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

const board = [
  {
    bedId: 'b1',
    label: 'B-01',
    wardId: 'w1',
    status: 'occupied',
    isolationType: 'NONE',
    admissionId: 'a1',
    patientId: 'p1',
    admittedAt: '2026-12-04T08:00:00Z',
  },
  {
    bedId: 'b2',
    label: 'B-02',
    wardId: 'w1',
    status: 'available',
    isolationType: 'NONE',
    admissionId: null,
    patientId: null,
    admittedAt: null,
  },
];

const admissions = [
  {
    id: 'a1',
    patientId: 'p1',
    admissionType: 'elective',
    status: 'admitted',
    bedId: 'b1',
    wardId: 'w1',
    admissionDiagnosis: 'Pneumonia',
    admittedAt: '2026-12-04T08:00:00Z',
  },
];

const requests = [{ id: 'r1', patientId: 'p2', reason: 'IV antibiotics', priority: 'routine', status: 'requested', createdAt: null }];

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/beds/board') return board;
  if (path === '/admissions?status=admitted') return admissions;
  if (path === '/admissions/requests?status=requested') return requests;
  if (path === '/admissions/a1/claim-packet') {
    return { packetNumber: 'PKT-1', status: 'ASSEMBLED', grossAmount: 1000, insurerShare: 800, patientShare: 200 };
  }
  if (path === '/admissions/a1/claim-packet/submit' && method === 'POST') {
    return {
      packetNumber: 'PKT-1',
      status: 'SUBMITTED',
      grossAmount: 1000,
      insurerShare: 800,
      patientShare: 200,
      submittedAt: '2026-12-04T10:00:00Z',
    };
  }
  if (path === '/admissions/a1/final-bill/reconciliation') return null;
  if (path === '/admissions/a1/discharge-exception') return null;
  if (path.startsWith('/billing/invoices?')) return [];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'M-1' };
  if (path.startsWith('/patients?')) return [];
  return {};
}

describe('WardWorkspace', () => {
  it('shows an error with retry when the ward fails to load, then recovers', async () => {
    let fail = true;
    const fixture = fixtureApi((path, options) => {
      if (path === '/beds/board' && fail) throw new Error('WARD_DOWN');
      return fixtures(path, options);
    });
    const mounted = mount(<WardWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'WARD_DOWN')).toBe(true);
    fail = false;
    await clickButton(mounted.container, 'Retry');
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'B-01')).toBe(true);
    mounted.unmount();
  });

  it('shows the bed board with the occupant and the admission', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<WardWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'B-01')).toBe(true);
    expect(textIncludes(mounted.container, 'B-02')).toBe(true);
    expect(textIncludes(mounted.container, 'Pneumonia')).toBe(true);
    expect(textIncludes(mounted.container, 'Occupied')).toBe(true);
    expect(textIncludes(mounted.container, 'Available')).toBe(true);
    mounted.unmount();
  });

  it('completes an admission request through the API', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<WardWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Admit');
    await flush();

    const complete = fixture.calls.find((call) => call.path === '/admissions/requests/r1/complete');
    expect(complete).toBeTruthy();
    expect(complete?.options?.method).toBe('POST');
    mounted.unmount();
  });

  it('submits an assembled claim packet from the discharge modal', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<WardWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Discharge');
    await flush();
    await flush();
    expect(textIncludes(document.body, 'PKT-1')).toBe(true);

    await clickButton(document.body, 'Submit claim packet');
    await flush();

    const submit = fixture.calls.find((call) => call.path === '/admissions/a1/claim-packet/submit');
    expect(submit?.options?.method).toBe('POST');
    expect(textIncludes(document.body, 'Submitted')).toBe(true);
    mounted.unmount();
  });
});
