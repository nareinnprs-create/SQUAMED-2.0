import { describe, expect, it } from 'vitest';
import { ScanOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/scan-ops/scanners' && method === 'GET') {
    return [
      {
        id: 's1',
        deviceCode: 'SCN-01',
        location: 'Ward A',
        scannerType: 'BCMA',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/scan-ops/scans' && method === 'GET') {
    return [
      {
        id: 'sn1',
        scannerId: 's1',
        patientId: '11111111-1111-1111-1111-111111111111',
        scanType: 'WRISTBAND',
        scannedCode: 'BAND-001',
        result: 'MISMATCH',
        status: 'RECORDED',
        scannedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/scan-ops/label-templates' && method === 'GET') {
    return [
      {
        id: 't1',
        templateCode: 'WB-STD',
        name: 'Wristband Standard',
        labelType: 'WRISTBAND',
        format: 'ZPL',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/scan-ops/print-jobs' && method === 'GET') {
    return [
      {
        id: 'pj1',
        templateId: 't1',
        patientId: '11111111-1111-1111-1111-111111111111',
        referenceRef: 'ADM-1',
        copies: 1,
        status: 'QUEUED',
        printedAt: null,
      },
    ];
  }
  if (path === '/scan-ops/wristbands' && method === 'GET') {
    return [
      {
        id: 'w1',
        patientId: '11111111-1111-1111-1111-111111111111',
        bandCode: 'BAND-001',
        status: 'PRINTED',
        printedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/scan-ops/specimen-labels' && method === 'GET') {
    return [
      {
        id: 'sp1',
        patientId: '11111111-1111-1111-1111-111111111111',
        specimenRef: 'SPEC-1',
        barcode: 'BC-1',
        status: 'PRINTED',
        printedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/scan-ops/statutory-prints' && method === 'GET') {
    return [
      {
        id: 'st1',
        printType: 'MLC',
        referenceRef: 'MLC-9',
        status: 'QUEUED',
        printedAt: null,
      },
    ];
  }
  if (path === '/scan-ops/summary') {
    return {
      activeScanners: 2,
      recordedScans: 3,
      mismatchedScans: 1,
      activeTemplates: 4,
      queuedPrintJobs: 5,
      printedWristbands: 6,
      printedSpecimenLabels: 7,
      queuedStatutoryPrints: 8,
    };
  }
  if (method === 'POST') return { id: 'new-1' };
  if (method === 'PATCH') return { id: 'patched' };
  return {};
}

describe('ScanOpsWorkspace', () => {
  it('renders summary, scanners and scans mismatch result', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ScanOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active scanners')).toBe(true);
    expect(textIncludes(mounted.container, 'Queued statutory prints')).toBe(true);
    expect(textIncludes(mounted.container, 'SCN-01')).toBe(true);
    await clickButton(mounted.container, 'Scans');
    await flush();
    expect(textIncludes(mounted.container, 'BAND-001')).toBe(true);
    expect(textIncludes(mounted.container, 'MISMATCH')).toBe(true);
    mounted.unmount();
  });

  it('records a barcode scan', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ScanOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Scans');
    await flush();
    await typeInto(mounted.container, 'Scan patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'Scanned code', 'BAND-002');
    await clickButton(mounted.container, 'Record scan');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/scan-ops/scans' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      scanType: 'WRISTBAND',
      scannedCode: 'BAND-002',
    });
    mounted.unmount();
  });

  it('updates scanner and print job statuses', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ScanOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Deactivate');
    await flush();
    const scannerCall = fixture.calls.find((c) => c.path === '/scan-ops/scanners/s1/status' && c.options?.method === 'PATCH');
    expect(scannerCall).toBeTruthy();
    expect(JSON.parse(String(scannerCall?.options?.body))).toEqual({ status: 'INACTIVE' });

    await clickButton(mounted.container, 'Print jobs');
    await flush();
    await clickButton(mounted.container, 'Mark printed');
    await flush();
    const jobCall = fixture.calls.find((c) => c.path === '/scan-ops/print-jobs/pj1/status' && c.options?.method === 'PATCH');
    expect(jobCall).toBeTruthy();
    expect(JSON.parse(String(jobCall?.options?.body))).toEqual({ status: 'PRINTED' });
    mounted.unmount();
  });
});
