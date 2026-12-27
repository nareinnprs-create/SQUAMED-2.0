import { describe, expect, it } from 'vitest';
import { TransplantWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

const cases = [
  {
    id: 'tc1',
    patientId: 'p1',
    donorPatientId: null,
    caseNumber: 'TXP-2026-0001',
    organType: 'KIDNEY',
    caseType: 'LIVING_DONOR',
    status: 'WORKUP',
    nottoReference: null,
    brainDeathCertified: false,
    brainDeathCertifiedAt: null,
    transplantDate: null,
    surgeonName: 'Dr. Rao',
    coordinatorName: null,
    hlaMatching: null,
    crossmatchResult: null,
    notes: null,
  },
];

const workup = [
  {
    id: 'w1',
    transplantCaseId: 'tc1',
    stepCode: 'ID_VERIFICATION',
    stepName: 'ID verification',
    status: 'PENDING',
    completedAt: null,
    notes: null,
  },
];

async function settle() {
  await flush();
  await flush();
  await flush();
}

function fixtures(path: string, options?: RequestInit): unknown {
  const method = options?.method ?? 'GET';
  if (path.startsWith('/patients?')) return [{ id: 'p9', mrn: 'MRN-9', firstName: 'Asha', lastName: 'Rao' }];
  if (path === '/transplant/summary') {
    return {
      totalCases: 1,
      byStatus: { WORKUP: 1 },
      byOrgan: { KIDNEY: 1 },
      activeImmunosuppression: 2,
      pendingWorkup: 8,
    };
  }
  if (path.startsWith('/transplant/cases') && path.endsWith('/cases') && method === 'POST') {
    return { ...cases[0], id: 'tc2', patientId: 'p9', caseNumber: 'TXP-2026-0002' };
  }
  if (path.startsWith('/transplant/cases') && method === 'GET') return cases;
  if (path.startsWith('/transplant/workup') && method === 'GET') return workup;
  if (path.startsWith('/transplant/plans') && method === 'GET') return [];
  if (path.startsWith('/transplant/followups') && method === 'GET') return [];
  return {};
}

describe('TransplantWorkspace', () => {
  it('renders the case list and summary cards', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TransplantWorkspace apiFetch={fixture.apiFetch} />);
    await settle();

    expect(textIncludes(mounted.container, 'TXP-2026-0001')).toBe(true);
    expect(textIncludes(mounted.container, 'KIDNEY')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending workup')).toBe(true);
    expect(textIncludes(mounted.container, 'Active immunosuppression')).toBe(true);
    mounted.unmount();
  });

  it('creates a transplant case through the API', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TransplantWorkspace apiFetch={fixture.apiFetch} />);
    await settle();

    await clickButton(mounted.container, 'New case');
    await flush();
    await selectPickerOption(document.body, 'Patient', 'Asha', 'Asha Rao');
    await clickButton(document.body, 'Create case');
    await settle();

    const call = fixture.calls.find((entry) => entry.path === '/transplant/cases' && entry.options?.method === 'POST');
    expect(call).toBeTruthy();
    const body = JSON.parse(String(call?.options?.body));
    expect(body.patientId).toBe('p9');
    expect(body.organType).toBe('KIDNEY');
    expect(body.caseType).toBe('LIVING_DONOR');
    mounted.unmount();
  });
});
