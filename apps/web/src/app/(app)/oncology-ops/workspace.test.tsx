import { describe, expect, it } from 'vitest';
import { OncologyOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const protocol = {
  code: 'CHOP',
  name: 'CHOP',
  cancerType: 'Non-Hodgkin lymphoma',
  regimen: 'Cyclophosphamide + Doxorubicin + Vincristine + Prednisone',
  drugs: [{ drug: 'Cyclophosphamide', dose: '750 mg/m2', day: 'D1' }],
  cycles: 6,
  cycleDays: 21,
  emetogenicLevel: 'HIGH',
  extravasationRisk: 'VESICANT',
  isActive: true,
  sortOrder: 1,
};

const cycle = {
  id: 'cy1',
  patientId: 'p1',
  protocolCode: 'CHOP',
  cycleNumber: 1,
  plannedDate: '2026-12-28',
  administeredDate: null,
  status: 'PLANNED',
  bsa: 1.6,
  doseModificationReason: null,
  premedicationGiven: false,
  notes: null,
};

const registryCase = {
  id: 'rg1',
  patientId: 'p1',
  registryType: 'HBCR',
  cancerSite: 'Breast',
  icdCode: 'C50.9',
  histology: 'Invasive ductal carcinoma',
  stage: 'IIB',
  diagnosisDate: '2026-11-01',
  treatmentStatus: 'On treatment',
  followUpDate: '2027-01-15',
  notified: false,
  notes: null,
};

function fixtures(path: string): unknown {
  if (path === '/oncology-ops/summary') {
    return {
      cyclesPlanned: 1,
      cyclesAdministered: 0,
      openExtravasations: 0,
      tumourBoardsScheduled: 0,
      registryCases: 1,
      hbcrNotified: 0,
      ncrpNotified: 0,
    };
  }
  if (path === '/oncology-ops/protocols') return [protocol];
  if (path === '/oncology-ops/cycles') return [cycle];
  if (path === '/oncology-ops/extravasations') return [];
  if (path === '/oncology-ops/tumor-boards') return [];
  if (path === '/oncology-ops/registry') return [registryCase];
  if (path === '/oncology-ops/palliative') return [];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MRN-1' };
  return {};
}

describe('OncologyOpsWorkspace', () => {
  it('renders summary cards and seeded protocols', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OncologyOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Cycles planned')).toBe(true);
    expect(textIncludes(mounted.container, 'Open extravasations')).toBe(true);
    expect(textIncludes(mounted.container, 'HBCR/NCRP notified')).toBe(true);
    expect(textIncludes(mounted.container, 'CHOP')).toBe(true);
    expect(textIncludes(mounted.container, 'Non-Hodgkin lymphoma')).toBe(true);
    expect(textIncludes(mounted.container, 'VESICANT')).toBe(true);
    mounted.unmount();
  });

  it('creates a chemo cycle through the API', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/oncology-ops/cycles' && options?.method === 'POST') {
        return { ...cycle, id: 'cy2' };
      }
      return fixtures(path);
    });
    const mounted = mount(<OncologyOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Chemo cycles');
    await flush();
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);

    await typeInto(mounted.container, 'Patient ID', 'p2');
    await typeInto(mounted.container, 'Cycle number', '2');
    await clickButton(mounted.container, 'Create cycle');
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/oncology-ops/cycles' && entry.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: 'p2',
      protocolCode: 'CHOP',
      cycleNumber: 2,
    });
    mounted.unmount();
  });

  it('notifies a cancer registry case from the registry tab', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/oncology-ops/registry/rg1/notify' && options?.method === 'POST') {
        return { ...registryCase, notified: true };
      }
      return fixtures(path);
    });
    const mounted = mount(<OncologyOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Cancer registry');
    await flush();
    expect(textIncludes(mounted.container, 'Breast')).toBe(true);

    await clickButton(mounted.container, 'Notify registry');
    await flush();
    expect(
      fixture.calls.some(
        (entry) => entry.path === '/oncology-ops/registry/rg1/notify' && entry.options?.method === 'POST',
      ),
    ).toBe(true);
    mounted.unmount();
  });
});
