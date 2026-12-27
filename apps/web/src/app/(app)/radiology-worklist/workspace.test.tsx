import { beforeEach, describe, expect, it } from 'vitest';
import { RadiologyWorklistWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { useShellStore } from '@/lib/shell-store';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

beforeEach(() => {
  window.localStorage.clear();
  window.sessionStorage.clear();
  useShellStore.setState({ locale: 'en', hospitalId: null, activePatient: null, activeVisit: null });
});

const PATIENT_ID = '11111111-1111-1111-1111-111111111111';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients')) {
    return [
      {
        id: PATIENT_ID,
        mrn: 'MRN-1001',
        firstName: 'Asha',
        lastName: 'Rao',
        phone: '9876543210',
      },
    ];
  }
  if (path.startsWith('/worklists/pickers/doctors')) {
    return [{ id: '33333333-3333-3333-3333-333333333333', firstName: 'Meera', lastName: 'Rao' }];
  }
  if (path === '/radiology-flow/worklist' && method === 'GET') {
    return [
      {
        id: 'wl1',
        patientId: PATIENT_ID,
        modality: 'CT',
        studyType: 'CT Chest',
        priority: 'STAT',
        accessionNo: 'ACC-1001',
        status: 'SCHEDULED',
        scheduledAt: '2026-01-02T09:00:00Z',
      },
    ];
  }
  if (path === '/radiology-flow/worklist' && method === 'POST') return { id: 'wl2' };
  if (path === '/radiology-flow/worklist/wl1/status' && method === 'PATCH') return { id: 'wl1', status: 'ACQUIRED' };
  if (path === '/radiology-flow/acquisitions') {
    return method === 'POST'
      ? { id: 'acq2' }
      : [
          {
            id: 'acq1',
            worklistId: 'wl1',
            patientId: PATIENT_ID,
            studyUid: '1.2.3',
            imageCount: 120,
            status: 'PENDING',
            acquiredAt: null,
          },
        ];
  }
  if (path === '/radiology-flow/reading-sessions') {
    return method === 'POST'
      ? { id: 's2' }
      : [
          {
            id: 's1',
            worklistId: 'wl1',
            radiologistId: '22222222-2222-2222-2222-222222222222',
            startedAt: '2026-01-02T10:00:00Z',
            completedAt: null,
            status: 'IN_PROGRESS',
          },
        ];
  }
  if (path === '/radiology-flow/reports' && method === 'GET') {
    return [
      {
        id: 'r1',
        worklistId: 'wl1',
        patientId: PATIENT_ID,
        findings: 'No acute infiltrate',
        impression: 'Normal chest CT',
        status: 'DRAFT',
        signedBy: null,
        signedAt: null,
      },
    ];
  }
  if (path === '/radiology-flow/reports' && method === 'POST') return { id: 'r2' };
  if (path === '/radiology-flow/reports/r1/status' && method === 'PATCH') return { id: 'r1', status: 'SIGNED' };
  if (path === '/radiology-flow/dicom-links') {
    return method === 'POST'
      ? { id: 'd2' }
      : [
          {
            id: 'd1',
            worklistId: 'wl1',
            studyUid: '1.2.840.10008',
            viewerUrl: 'https://viewer.local/study/1',
            status: 'LINKED',
          },
        ];
  }
  if (path === '/radiology-flow/telerad') {
    return method === 'POST'
      ? { id: 't2' }
      : [
          {
            id: 't1',
            worklistId: 'wl1',
            remoteRadiologist: 'Dr Remote',
            status: 'SENT',
            sentAt: '2026-01-02T11:00:00Z',
            reportedAt: null,
          },
        ];
  }
  if (path === '/radiology-flow/summary') {
    return {
      worklistTotal: 1,
      scheduledWorklists: 1,
      acquiredWorklists: 0,
      readingWorklists: 0,
      reportedWorklists: 0,
      pendingAcquisitions: 1,
      completedAcquisitions: 0,
      activeReadingSessions: 1,
      draftReports: 1,
      signedReports: 0,
      linkedDicoms: 1,
      teleradSent: 1,
      teleradReported: 0,
    };
  }
  return [];
}

describe('RadiologyWorklistWorkspace', () => {
  it('renders summary, worklist board and tab data', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RadiologyWorklistWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Radiology Worklist & Reading')).toBe(true);
    expect(textIncludes(mounted.container, 'Scheduled worklists')).toBe(true);
    expect(textIncludes(mounted.container, 'ACC-1001')).toBe(true);
    expect(textIncludes(mounted.container, 'STAT')).toBe(true);

    await clickButton(mounted.container, 'Reports');
    await flush();
    expect(textIncludes(mounted.container, 'Normal chest CT')).toBe(true);
    await clickButton(mounted.container, 'Teleradiology');
    await flush();
    expect(textIncludes(mounted.container, 'Dr Remote')).toBe(true);
    mounted.unmount();
  });

  it('creates a worklist entry and quick-acquires from the board', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RadiologyWorklistWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await selectPickerOption(mounted.container, 'Worklist patient', 'Asha', 'Asha Rao');
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    await typeInto(mounted.container, 'Study type', 'MRI Brain');
    await typeInto(mounted.container, 'Accession number', 'ACC-2002');
    await clickButton(mounted.container, 'Schedule worklist entry');
    await flush();

    const createCall = fixture.calls.find((c) => c.path === '/radiology-flow/worklist' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      patientId: PATIENT_ID,
      modality: 'XRAY',
      studyType: 'MRI Brain',
      priority: 'ROUTINE',
      accessionNo: 'ACC-2002',
    });

    await clickButton(mounted.container, 'Acquire');
    await flush();
    const patchCall = fixture.calls.find(
      (c) => c.path === '/radiology-flow/worklist/wl1/status' && c.options?.method === 'PATCH',
    );
    expect(patchCall).toBeTruthy();
    expect(JSON.parse(String(patchCall?.options?.body))).toEqual({ status: 'ACQUIRED' });
    mounted.unmount();
  });

  it('signs a report with a signer id', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RadiologyWorklistWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Reports');
    await flush();
    await selectPickerOption(mounted.container, 'Signing radiologist', 'Meera', 'Meera Rao');
    await clickButton(mounted.container, 'Sign report');
    await flush();

    const call = fixture.calls.find(
      (c) => c.path === '/radiology-flow/reports/r1/status' && c.options?.method === 'PATCH',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({
      status: 'SIGNED',
      signedBy: '33333333-3333-3333-3333-333333333333',
    });
    mounted.unmount();
  });
});
