import { beforeEach, describe, expect, it } from 'vitest';
import { LabWorklistWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { useShellStore } from '@/lib/shell-store';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

beforeEach(() => {
  window.localStorage.clear();
  window.sessionStorage.clear();
  useShellStore.setState({ locale: 'en', hospitalId: null, activePatient: null, activeVisit: null });
});

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients')) {
    return [
      {
        id: '11111111-1111-1111-1111-111111111111',
        mrn: 'MRN-1001',
        firstName: 'Asha',
        lastName: 'Rao',
        phone: '9876543210',
      },
    ];
  }
  if (path.startsWith('/identity/directory')) {
    return [{ id: '22222222-2222-2222-2222-222222222222', firstName: 'Nisha', lastName: 'Sharma' }];
  }
  if (path === '/lab-flow/rounds' && method === 'GET') {
    return [
      {
        id: 'round1',
        ward: 'ICU',
        collectorId: '22222222-2222-2222-2222-222222222222',
        roundDate: '2026-02-01',
        status: 'PLANNED',
        startedAt: null,
        completedAt: null,
      },
    ];
  }
  if (path === '/lab-flow/rounds' && method === 'POST') return { id: 'round2' };
  if (path.startsWith('/lab-flow/rounds/') && method === 'PATCH') return { id: 'round1' };
  if (path === '/lab-flow/collection-tasks' && method === 'GET') {
    return [
      {
        id: 'task1',
        roundId: 'round1',
        patientId: null,
        orderRef: 'ORD-1001',
        sampleType: 'BLOOD',
        barcode: 'BC-1001',
        status: 'PENDING',
        collectedAt: null,
      },
    ];
  }
  if (path === '/lab-flow/collection-tasks' && method === 'POST') return { id: 'task2' };
  if (path.startsWith('/lab-flow/collection-tasks/') && method === 'PATCH') return { id: 'task1' };
  if (path === '/lab-flow/accessions' && method === 'GET') {
    return [
      {
        id: 'acc1',
        patientId: null,
        barcode: 'BC-2001',
        sampleType: 'SERUM',
        status: 'ACCESSIONED',
        accessionedAt: '2026-02-01T09:00:00Z',
      },
    ];
  }
  if (path === '/lab-flow/accessions' && method === 'POST') return { id: 'acc2' };
  if (path.startsWith('/lab-flow/accessions/') && method === 'PATCH') return { id: 'acc1' };
  if (path === '/lab-flow/results' && method === 'GET') {
    return [
      {
        id: 'res1',
        accessionId: 'acc1',
        patientId: null,
        testName: 'Potassium',
        resultValue: '6.8',
        unit: 'mmol/L',
        flag: 'CRITICAL',
        status: 'DRAFT',
        enteredBy: null,
        enteredAt: '2026-02-01T09:30:00Z',
      },
    ];
  }
  if (path === '/lab-flow/results' && method === 'POST') return { id: 'res2' };
  if (path.startsWith('/lab-flow/results/') && method === 'PATCH') return { id: 'res1' };
  if (path === '/lab-flow/critical-callbacks' && method === 'GET') {
    return [
      {
        id: 'cb1',
        resultId: 'res1',
        patientId: null,
        calledTo: 'Dr Rao',
        readBackBy: null,
        status: 'PENDING',
        calledAt: null,
      },
    ];
  }
  if (path === '/lab-flow/critical-callbacks' && method === 'POST') return { id: 'cb2' };
  if (path.startsWith('/lab-flow/critical-callbacks/') && method === 'PATCH') return { id: 'cb1' };
  if (path === '/lab-flow/reports' && method === 'GET') {
    return [
      {
        id: 'rep1',
        accessionId: 'acc1',
        patientId: null,
        reportRef: 'RPT-3001',
        status: 'PENDING',
        releasedBy: null,
        releasedAt: null,
      },
    ];
  }
  if (path === '/lab-flow/reports' && method === 'POST') return { id: 'rep2' };
  if (path.startsWith('/lab-flow/reports/') && method === 'PATCH') return { id: 'rep1' };
  if (path === '/lab-flow/summary') {
    return {
      plannedRounds: 1,
      activeRounds: 0,
      pendingTasks: 1,
      collectedTasks: 0,
      accessionedSamples: 1,
      criticalResults: 1,
      pendingCallbacks: 1,
      releasedReports: 0,
    };
  }
  return {};
}

describe('LabWorklistWorkspace', () => {
  it('renders title, summary, rounds, tasks and critical results', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<LabWorklistWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Lab Worklist & Collection')).toBe(true);
    expect(textIncludes(mounted.container, 'Planned rounds')).toBe(true);
    expect(textIncludes(mounted.container, 'Critical results')).toBe(true);
    expect(textIncludes(mounted.container, 'ICU')).toBe(true);
    expect(textIncludes(mounted.container, 'Start round')).toBe(true);

    await clickButton(mounted.container, 'Tasks');
    await flush();
    expect(textIncludes(mounted.container, 'BC-1001')).toBe(true);

    await clickButton(mounted.container, 'Accessions');
    await flush();
    expect(textIncludes(mounted.container, 'BC-2001')).toBe(true);

    await clickButton(mounted.container, 'Results');
    await flush();
    expect(textIncludes(mounted.container, 'Potassium')).toBe(true);
    expect(textIncludes(mounted.container, 'CRITICAL')).toBe(true);

    await clickButton(mounted.container, 'Critical callbacks');
    await flush();
    expect(textIncludes(mounted.container, 'Dr Rao')).toBe(true);

    await clickButton(mounted.container, 'Reports');
    await flush();
    expect(textIncludes(mounted.container, 'RPT-3001')).toBe(true);
    mounted.unmount();
  });

  it('creates a collection round', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<LabWorklistWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Ward', 'Ward 4');
    await typeInto(mounted.container, 'Round date', '2026-02-02');
    await clickButton(mounted.container, 'Create round');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/lab-flow/rounds' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      ward: 'Ward 4',
      roundDate: '2026-02-02',
    });
    mounted.unmount();
  });

  it('starts a round, verifies a result, marks callback called and releases a report', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<LabWorklistWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Start round');
    await flush();
    let call = fixture.calls.find((c) => c.path === '/lab-flow/rounds/round1/status');
    expect(call?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'IN_PROGRESS' });

    await clickButton(mounted.container, 'Results');
    await flush();
    await clickButton(mounted.container, 'Verify');
    await flush();
    call = fixture.calls.find((c) => c.path === '/lab-flow/results/res1/status');
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'VERIFIED' });

    await clickButton(mounted.container, 'Critical callbacks');
    await flush();
    await clickButton(mounted.container, 'Mark called');
    await flush();
    call = fixture.calls.find((c) => c.path === '/lab-flow/critical-callbacks/cb1/status');
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'CALLED' });

    await clickButton(mounted.container, 'Reports');
    await flush();
    await clickButton(mounted.container, 'Release report');
    await flush();
    call = fixture.calls.find((c) => c.path === '/lab-flow/reports/rep1/status');
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'RELEASED' });
    mounted.unmount();
  });

  it('accessions a sample for a patient selected from the picker', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<LabWorklistWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Accessions');
    await flush();
    await selectPickerOption(mounted.container, 'Accession patient', 'Asha', 'Asha Rao');
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    await typeInto(mounted.container, 'Accession barcode', 'BC-3003');
    await clickButton(mounted.container, 'Create accession');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/lab-flow/accessions' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      barcode: 'BC-3003',
    });
    mounted.unmount();
  });
});
