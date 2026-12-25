import { describe, expect, it } from 'vitest';
import { OtOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const checklist = {
  id: 'c1',
  patientId: 'p1',
  surgeryId: 's1',
  checklistItems: ['Consent signed', 'NPO confirmed'],
  status: 'PENDING',
  completedAt: null,
  notes: null,
};

const cycle = {
  id: 'cy1',
  cycleNumber: 'CSSD-101',
  loadType: 'Instruments',
  items: ['Tray A'],
  sterilizer: 'Autoclave 1',
  cycleStartedAt: '2026-12-25T08:00:00Z',
  cycleCompletedAt: null,
  biologicalIndicator: 'PENDING',
  status: 'IN_PROGRESS',
  releasedBy: null,
  notes: null,
};

function fixtures(path: string): unknown {
  if (path === '/ot-ops/summary') {
    return {
      pendingPreopChecklists: 1,
      anesthesiaInProgress: 0,
      unbilledImplants: 0,
      inRecovery: 0,
      cssdInProgress: 1,
      cssdQuarantined: 0,
    };
  }
  if (path === '/ot-ops/checklists') return [checklist];
  if (path === '/ot-ops/anesthesia') return [];
  if (path === '/ot-ops/implants') return [];
  if (path === '/ot-ops/recovery') return [];
  if (path === '/ot-ops/cssd') return [cycle];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MRN-1' };
  return {};
}

describe('OtOpsWorkspace', () => {
  it('renders the summary, checklist and patient name', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OtOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Pending pre-op')).toBe(true);
    expect(textIncludes(mounted.container, 'CSSD in progress')).toBe(true);
    expect(textIncludes(mounted.container, 'Consent signed')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    mounted.unmount();
  });

  it('creates a pre-op checklist through the API', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/ot-ops/checklists' && options?.method === 'POST') {
        return { ...checklist, id: 'c2' };
      }
      return fixtures(path);
    });
    const mounted = mount(<OtOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Patient ID', 'p2');
    await typeInto(mounted.container, 'Checklist items', 'Consent signed, NPO confirmed');
    await clickButton(mounted.container, 'Save checklist');
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/ot-ops/checklists' && entry.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: 'p2',
      checklistItems: ['Consent signed', 'NPO confirmed'],
    });
    mounted.unmount();
  });

  it('releases a CSSD cycle from the CSSD tab', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/ot-ops/cssd/cy1/status' && options?.method === 'PATCH') {
        return { ...cycle, status: 'RELEASED', biologicalIndicator: 'PASS' };
      }
      return fixtures(path);
    });
    const mounted = mount(<OtOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'CSSD');
    await flush();
    expect(textIncludes(mounted.container, 'CSSD-101')).toBe(true);

    await clickButton(mounted.container, 'Release');
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/ot-ops/cssd/cy1/status' && entry.options?.method === 'PATCH',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      status: 'RELEASED',
      biologicalIndicator: 'PASS',
    });
    mounted.unmount();
  });
});
