import { describe, expect, it, vi } from 'vitest';
import { OncologyWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

const authState = vi.hoisted(() => ({ permissions: [] as string[] }));
vi.mock('@squamed/auth', () => ({
  useOptionalAuth: () => ({ user: { permissions: authState.permissions } }),
}));

const diagnosis = {
  id: 'dg1',
  patientId: 'p1',
  cancerType: 'Carcinoma breast',
  primarySite: 'Left breast',
  histology: 'Invasive ductal carcinoma',
  icdCode: 'C50.9',
  stagingSystem: 'TNM',
  tnmT: 'T2',
  tnmN: 'N1',
  tnmM: 'M0',
  overallStage: 'Stage IIB',
  grade: 'G2',
  diagnosisDate: '2026-11-01',
  oncologistName: 'Dr Iyer',
  status: 'active',
  notes: null,
};

const order = {
  id: 'co1',
  patientId: 'p1',
  diagnosisId: 'dg1',
  regimenName: 'AC (Doxorubicin + Cyclophosphamide)',
  regimenCode: 'AC-21',
  cycleNumber: 1,
  totalCycles: 4,
  heightCm: 158,
  weightKg: 56,
  bsaM2: 1.568,
  plannedDate: '2026-12-20',
  status: 'planned',
  orderedByName: 'Dr Iyer',
  notes: null,
  drugs: [
    {
      id: 'd1',
      drugName: 'Doxorubicin',
      dosePerM2: 60,
      doseMg: 94.08,
      doseUnit: 'mg',
      route: 'IV',
      infusionDurationMin: 30,
      dayNumber: 1,
      notes: null,
    },
  ],
};

const checklist = [
  {
    id: 'ck1',
    orderId: 'co1',
    itemCode: 'cbc',
    itemName: 'CBC — Hb, WBC, platelets',
    category: 'lab',
    required: true,
    checked: false,
    resultValue: null,
    notes: null,
    checkedAt: null,
  },
];

function fixtures(path: string): unknown {
  if (path === '/oncology/diagnoses') return [diagnosis];
  if (path === '/oncology/orders') return [order];
  if (path === '/oncology/daycare/admissions') return [];
  if (path === '/oncology/follow-ups') return [];
  if (path === '/oncology/orders/co1/checklist') return checklist;
  if (path.startsWith('/oncology/infusions')) return [];
  if (path.startsWith('/oncology/supportive-meds')) return [];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MQ-0001' };
  if (path.startsWith('/patients?')) return [];
  return {};
}

describe('OncologyWorkspace', () => {
  it('shows the diagnosis, chemotherapy order with BSA and title-cased status', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OncologyWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'Carcinoma breast')).toBe(true);
    expect(textIncludes(mounted.container, 'Stage IIB')).toBe(true);
    expect(textIncludes(mounted.container, 'AC (Doxorubicin + Cyclophosphamide)')).toBe(true);
    expect(textIncludes(mounted.container, 'BSA 1.568 m²')).toBe(true);
    expect(textIncludes(mounted.container, 'Planned')).toBe(true);
    mounted.unmount();
  });

  it('clears a planned chemotherapy order through the API', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OncologyWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Clear order');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/oncology/orders/co1/status');
    expect(call?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'cleared' });
    mounted.unmount();
  });

  it('hides write actions for a read-only seat', async () => {
    authState.permissions = ['oncology:read:oncology'];
    try {
      const fixture = fixtureApi(fixtures);
      const mounted = mount(<OncologyWorkspace apiFetch={fixture.apiFetch} />);
      await flush();
      await flush();

      expect(textIncludes(mounted.container, 'New diagnosis')).toBe(false);
      expect(textIncludes(mounted.container, 'New chemo order')).toBe(false);
      expect(textIncludes(mounted.container, 'Clear order')).toBe(false);
      expect(textIncludes(mounted.container, 'Checklist')).toBe(true);
      expect(textIncludes(mounted.container, 'Infusion')).toBe(true);
      mounted.unmount();
    } finally {
      authState.permissions = [];
    }
  });

  it('shows an in-modal error when checklist clearance fails', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/oncology/orders/co1/checklist/ck1/check' && options?.method === 'PATCH') {
        throw new Error('ONCOLOGY_CHECKLIST_ITEM_NOT_FOUND');
      }
      return fixtures(path);
    });
    const mounted = mount(<OncologyWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Checklist');
    await flush();
    await clickButton(document.body, 'Mark checked');
    await flush();

    expect(textIncludes(document.body, 'ONCOLOGY_CHECKLIST_ITEM_NOT_FOUND')).toBe(true);
    mounted.unmount();
  });
});
