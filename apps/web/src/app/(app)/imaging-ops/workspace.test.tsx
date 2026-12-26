import { describe, expect, it } from 'vitest';
import { ImagingOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/imaging-ops/pacs-connections' && method === 'GET') {
    return [
      {
        id: 'p1',
        pacsName: 'Main PACS',
        aeTitle: 'MAINPACS',
        host: 'pacs.local',
        port: 11112,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/imaging-ops/pacs-connections' && method === 'POST') return { id: 'p2' };
  if (path === '/imaging-ops/ris-worklist') {
    return [
      {
        id: 'w1',
        patientId: '11111111-1111-1111-1111-111111111111',
        modality: 'CT',
        studyType: 'CT Chest',
        priority: 'URGENT',
        accessionNo: 'ACC-1001',
        status: 'SCHEDULED',
        scheduledAt: null,
      },
    ];
  }
  if (path === '/imaging-ops/viewer-sessions') return [];
  if (path === '/imaging-ops/reports' && method === 'GET') {
    return [
      {
        id: 'r1',
        patientId: '11111111-1111-1111-1111-111111111111',
        studyUid: '1.2.3.4',
        accessionNo: 'ACC-1001',
        findings: 'No acute findings',
        impression: 'Normal chest CT',
        radiologistName: 'Dr Rao',
        status: 'DRAFT',
        signedBy: null,
        signedAt: null,
      },
    ];
  }
  if (path === '/imaging-ops/reports' && method === 'POST') return { id: 'r2' };
  if (path === '/imaging-ops/teleradiology') return [];
  if (path === '/imaging-ops/dose-records') return [];
  if (path === '/imaging-ops/contrast-consents') return [];
  if (path === '/imaging-ops/ai-routes') return [];
  if (path === '/imaging-ops/summary') {
    return {
      activePacs: 1,
      scheduledWorklist: 2,
      openViewerSessions: 3,
      draftReports: 1,
      pendingTeleradiology: 0,
      doseRecords: 4,
      pendingContrastConsents: 0,
      queuedAiRoutes: 1,
    };
  }
  return {};
}

describe('ImagingOpsWorkspace', () => {
  it('renders summary, PACS connections and RIS worklist', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ImagingOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active PACS')).toBe(true);
    expect(textIncludes(mounted.container, 'Scheduled worklist')).toBe(true);
    expect(textIncludes(mounted.container, 'Main PACS')).toBe(true);
    await clickButton(mounted.container, 'RIS worklist');
    await flush();
    expect(textIncludes(mounted.container, 'ACC-1001')).toBe(true);
    mounted.unmount();
  });

  it('creates a PACS connection', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ImagingOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'PACS name', 'Archive PACS');
    await typeInto(mounted.container, 'AE title', 'ARCHPACS');
    await clickButton(mounted.container, 'Save PACS connection');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/imaging-ops/pacs-connections' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      pacsName: 'Archive PACS',
      aeTitle: 'ARCHPACS',
    });
    mounted.unmount();
  });

  it('signs a radiology report with signer', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ImagingOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await clickButton(mounted.container, 'Reports');
    await flush();
    expect(textIncludes(mounted.container, 'Normal chest CT')).toBe(true);
    await typeInto(mounted.container, 'Signer user ID', '22222222-2222-2222-2222-222222222222');
    await clickButton(mounted.container, 'Sign report');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/imaging-ops/reports/r1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      status: 'SIGNED',
      signedBy: '22222222-2222-2222-2222-222222222222',
    });
    mounted.unmount();
  });
});
