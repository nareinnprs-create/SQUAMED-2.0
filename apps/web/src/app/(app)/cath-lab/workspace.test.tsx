import { describe, expect, it } from 'vitest';
import { CathLabWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function visibleDialog(): HTMLElement {
  const dialog = Array.from(document.querySelectorAll<HTMLElement>('[role="dialog"]')).find(
    (element) => (element.parentElement as HTMLElement | null)?.style.display !== 'none',
  );
  if (!dialog) throw new Error('No visible dialog');
  return dialog;
}

const cathCase = {
  id: 'c1',
  hospitalId: 'h1',
  patientId: 'p1',
  encounterId: null,
  caseNumber: 'CATH-2026-0001',
  procedureCode: 'PTCA',
  procedureName: 'Primary PCI',
  priority: 'STEMI',
  status: 'SCHEDULED',
  scheduledAt: '2026-12-25T09:00:00Z',
  startedAt: null,
  completedAt: null,
  operatorName: 'Dr. Menon',
  assistantName: null,
  accessSite: null,
  diagnosis: 'Anterior STEMI',
  findings: null,
  complication: null,
  notes: null,
};

const consent = {
  id: 'cc1',
  hospitalId: 'h1',
  cathCaseId: 'c1',
  patientId: 'p1',
  consentStatus: 'PENDING',
  consentedBy: 'Asha Rao',
  witnessName: 'Nurse Lin',
  egfr: 62,
  allergyHistory: null,
  contrastType: 'Iohexol',
  contrastVolumeMl: 80,
  signedAt: null,
  notes: null,
};

const consumable = {
  id: 'u1',
  hospitalId: 'h1',
  cathCaseId: 'c1',
  itemCode: 'DES',
  itemName: 'Drug-eluting stent 3.0 x 18 mm',
  batchNumber: 'B-1',
  serialNumber: 'S-1',
  quantity: 1,
  unitPriceInr: 42000,
  gstRate: 12,
  billed: false,
  chargeId: null,
  usedAt: '2026-12-25T09:30:00Z',
  notes: null,
};

function fixtures(path: string): unknown {
  if (path === '/cath-lab/summary') {
    return {
      totalCases: 1,
      byStatus: { SCHEDULED: 1, IN_PROGRESS: 0, COMPLETED: 0, CANCELLED: 0 },
      byPriority: { ROUTINE: 0, URGENT: 0, EMERGENCY: 0, STEMI: 1 },
      pendingConsents: 1,
      unbilledConsumablesCount: 1,
      unbilledConsumablesValue: 42000,
    };
  }
  if (path === '/cath-lab/cases') return [cathCase];
  if (path === '/cath-lab/protocols') {
    return [
      {
        code: 'STEMI',
        name: 'STEMI Primary PCI Pathway',
        category: 'coronary',
        steps: [{ step: 1, title: 'Door-to-ECG and activation', detail: 'ECG within 10 minutes', critical: true }],
        firstLineDrugs: ['Aspirin 325 mg PO loading'],
        isActive: true,
        sortOrder: 10,
      },
    ];
  }
  if (path === '/cath-lab/consents') return [consent];
  if (path === '/cath-lab/consumables') return [consumable];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MRN-1' };
  return {};
}

describe('CathLabWorkspace', () => {
  it('shows the cath lab case, summary and patient name', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CathLabWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'CATH-2026-0001')).toBe(true);
    expect(textIncludes(mounted.container, 'Primary PCI')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending consents')).toBe(true);
    mounted.unmount();
  });

  it('creates a cath lab case through the API', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/cath-lab/cases' && options?.method === 'POST') return { ...cathCase, id: 'c2', caseNumber: 'CATH-2026-0002' };
      return fixtures(path);
    });
    const mounted = mount(<CathLabWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'New case');
    const dialog = visibleDialog();
    await typeInto(dialog, 'Patient ID', 'p2');
    await typeInto(dialog, 'Procedure name', 'Coronary angiography');
    await typeInto(dialog, 'Procedure code', 'CATH');
    await chooseOption(dialog, 'Priority', 'STEMI');
    await clickButton(dialog, 'Create case');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/cath-lab/cases' && entry.options?.method === 'POST');
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: 'p2',
      procedureName: 'Coronary angiography',
      procedureCode: 'CATH',
      priority: 'STEMI',
    });
    mounted.unmount();
  });

  it('shows protocol cards and signs a pending contrast consent', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/cath-lab/consents/cc1/sign' && options?.method === 'PATCH') return { ...consent, consentStatus: 'SIGNED' };
      return fixtures(path);
    });
    const mounted = mount(<CathLabWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Protocols');
    expect(textIncludes(mounted.container, 'STEMI Primary PCI Pathway')).toBe(true);
    expect(textIncludes(mounted.container, 'Aspirin 325 mg PO loading')).toBe(true);

    await clickButton(mounted.container, 'Consents');
    await clickButton(mounted.container, 'Sign');
    await flush();

    expect(
      fixture.calls.some((entry) => entry.path === '/cath-lab/consents/cc1/sign' && entry.options?.method === 'PATCH'),
    ).toBe(true);
    mounted.unmount();
  });
});
