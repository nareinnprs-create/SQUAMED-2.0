import { describe, expect, it } from 'vitest';
import { ClinicalChartWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const PATIENT_ID = '11111111-1111-1111-1111-111111111111';
const SIGNER_ID = '22222222-2222-2222-2222-222222222222';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  const base = path.split('?')[0];
  if (base === '/clinical-chart/notes' && method === 'GET') {
    return [
      {
        id: 'n1',
        patientId: PATIENT_ID,
        encounterId: null,
        noteType: 'PROGRESS',
        specialty: 'Cardiology',
        content: 'Patient stable after review',
        languageCode: 'en',
        status: 'DRAFT',
        signedBy: null,
        signedAt: null,
      },
    ];
  }
  if (base === '/clinical-chart/notes' && method === 'POST') return { id: 'n2' };
  if (path === '/clinical-chart/notes/n1/status' && method === 'PATCH') return { id: 'n1', status: 'SIGNED' };
  if (base === '/clinical-chart/orders' && method === 'GET') {
    return [
      {
        id: 'o1',
        patientId: PATIENT_ID,
        encounterId: null,
        orderType: 'LAB',
        itemName: 'Serum creatinine',
        details: null,
        priority: 'ROUTINE',
        status: 'ORDERED',
        orderedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (base === '/clinical-chart/alerts' && method === 'GET') {
    return [
      {
        id: 'a1',
        patientId: PATIENT_ID,
        alertType: 'ALLERGY',
        severity: 'HIGH',
        description: 'Penicillin allergy',
        status: 'ACTIVE',
      },
    ];
  }
  if (base === '/clinical-chart/care-team' && method === 'GET') {
    return [
      {
        id: 'ct1',
        patientId: PATIENT_ID,
        staffId: null,
        staffName: 'Dr Rao',
        roleCode: 'DOCTOR',
        specialty: 'Cardiology',
        status: 'ACTIVE',
      },
    ];
  }
  if (base === '/clinical-chart/documents' && method === 'GET') {
    return [
      {
        id: 'd1',
        patientId: PATIENT_ID,
        documentType: 'REPORT',
        title: 'ECG report',
        referenceRef: 'REF-1',
        languageCode: 'en',
        status: 'AVAILABLE',
      },
    ];
  }
  if (base === '/clinical-chart/discharge-checklist' && method === 'GET') {
    return [
      {
        id: 'cl1',
        patientId: PATIENT_ID,
        admissionId: null,
        itemName: 'Discharge summary',
        completed: false,
        status: 'PENDING',
        completedAt: null,
      },
    ];
  }
  if (base === '/clinical-chart/referral-letters' && method === 'GET') {
    return [
      {
        id: 'rf1',
        patientId: PATIENT_ID,
        referredTo: 'Tertiary cardiac centre',
        reason: 'CABG evaluation',
        languageCode: 'en',
        status: 'DRAFT',
        approvedBy: null,
        approvedAt: null,
      },
    ];
  }
  if (path === `/clinical-chart/patient/${PATIENT_ID}/timeline`) {
    return [
      {
        kind: 'NOTE',
        id: 'n1',
        patientId: PATIENT_ID,
        title: 'PROGRESS note',
        detail: 'Patient stable after review',
        status: 'DRAFT',
        createdAt: '2026-01-02T10:00:00Z',
      },
      {
        kind: 'ORDER',
        id: 'o1',
        patientId: PATIENT_ID,
        title: 'LAB: Serum creatinine',
        detail: null,
        status: 'ORDERED',
        createdAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/clinical-chart/summary') {
    return {
      draftNotes: 1,
      signedNotes: 2,
      openOrders: 1,
      activeAlerts: 1,
      activeCareTeam: 1,
      availableDocuments: 1,
      pendingChecklist: 1,
      pendingReferrals: 1,
    };
  }
  return {};
}

describe('ClinicalChartWorkspace', () => {
  it('renders summary, notes and other tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ClinicalChartWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Clinical Chart & Patient 360')).toBe(true);
    expect(textIncludes(mounted.container, 'Draft notes')).toBe(true);
    expect(textIncludes(mounted.container, 'Signed notes')).toBe(true);
    expect(textIncludes(mounted.container, 'Patient stable after review')).toBe(true);
    await clickButton(mounted.container, 'Orders');
    await flush();
    expect(textIncludes(mounted.container, 'Serum creatinine')).toBe(true);
    await clickButton(mounted.container, 'Alerts');
    await flush();
    expect(textIncludes(mounted.container, 'Penicillin allergy')).toBe(true);
    await clickButton(mounted.container, 'Referral letters');
    await flush();
    expect(textIncludes(mounted.container, 'Tertiary cardiac centre')).toBe(true);
    mounted.unmount();
  });

  it('creates a chart note', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ClinicalChartWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Note patient ID', PATIENT_ID);
    await typeInto(mounted.container, 'Note specialty', 'Cardiology');
    await clickButton(mounted.container, 'Create note');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/clinical-chart/notes' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: PATIENT_ID,
      noteType: 'PROGRESS',
      specialty: 'Cardiology',
      languageCode: 'en',
    });
    mounted.unmount();
  });

  it('signs a chart note and loads the patient timeline', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ClinicalChartWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Signer user ID', SIGNER_ID);
    await clickButton(mounted.container, 'Sign');
    await flush();

    const signCall = fixture.calls.find((c) => c.path === '/clinical-chart/notes/n1/status' && c.options?.method === 'PATCH');
    expect(signCall).toBeTruthy();
    expect(JSON.parse(String(signCall?.options?.body))).toMatchObject({
      status: 'SIGNED',
      signedBy: SIGNER_ID,
    });

    await typeInto(mounted.container, 'Patient selector', PATIENT_ID);
    await flush();
    await flush();
    await clickButton(mounted.container, 'Timeline');
    await flush();
    expect(textIncludes(mounted.container, 'PROGRESS note')).toBe(true);
    expect(textIncludes(mounted.container, 'LAB: Serum creatinine')).toBe(true);
    mounted.unmount();
  });
});
