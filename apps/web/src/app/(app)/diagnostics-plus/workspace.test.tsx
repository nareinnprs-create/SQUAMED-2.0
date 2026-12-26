import { describe, expect, it } from 'vitest';
import { DiagnosticsPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const histopath = {
  id: 'hp1',
  patientId: '11111111-1111-1111-1111-111111111111',
  specimenType: 'Breast biopsy',
  accessionNo: 'HP-2026-001',
  grossFinding: 'Tan white tissue',
  microscopy: null,
  diagnosis: 'Fibroadenoma',
  status: 'RECEIVED',
  reportedBy: null,
  reportedAt: null,
};

const micro = {
  id: 'm1',
  patientId: '11111111-1111-1111-1111-111111111111',
  specimenType: 'Blood culture',
  organism: null,
  sensitivity: null,
  status: 'INCUBATING',
  resultAt: null,
};

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/diagnostics-plus/histopath' && method === 'GET') return [histopath];
  if (path === '/diagnostics-plus/histopath' && method === 'POST') return { ...histopath, id: 'hp2' };
  if (path === '/diagnostics-plus/histopath/hp1/status' && method === 'PATCH') {
    return { ...histopath, status: 'PROCESSED' };
  }
  if (path === '/diagnostics-plus/micro' && method === 'GET') return [micro];
  if (path === '/diagnostics-plus/molecular') return [];
  if (path === '/diagnostics-plus/phlebotomy') return [];
  if (path === '/diagnostics-plus/teleradiology') return [];
  if (path === '/diagnostics-plus/radiation-dose') return [];
  if (path === '/diagnostics-plus/contrast-consents') return [];
  if (path === '/diagnostics-plus/dicom-links') return [];
  if (path === '/diagnostics-plus/summary') {
    return {
      pendingHistopath: 1,
      activeMicro: 2,
      pendingMolecular: 3,
      scheduledPhlebotomy: 4,
      openTeleradiology: 5,
      radiationDoseRecords: 6,
      pendingContrastConsents: 7,
      linkedDicomStudies: 8,
    };
  }
  return {};
}

describe('DiagnosticsPlusWorkspace', () => {
  it('renders summary cards, histopath rows and microbiology tab', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DiagnosticsPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Pending histopath')).toBe(true);
    expect(textIncludes(mounted.container, 'Active microbiology')).toBe(true);
    expect(textIncludes(mounted.container, 'Linked DICOM studies')).toBe(true);
    expect(textIncludes(mounted.container, 'HP-2026-001')).toBe(true);
    expect(textIncludes(mounted.container, 'Fibroadenoma')).toBe(true);

    await clickButton(mounted.container, 'Microbiology');
    await flush();
    expect(textIncludes(mounted.container, 'Blood culture')).toBe(true);
    expect(textIncludes(mounted.container, 'INCUBATING')).toBe(true);
    mounted.unmount();
  });

  it('creates a histopathology case through the API', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DiagnosticsPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Histopath patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'Specimen type', 'Liver biopsy');
    await typeInto(mounted.container, 'Accession number', 'HP-2026-002');
    await clickButton(mounted.container, 'Create histopath case');
    await flush();

    const call = fixture.calls.find(
      (c) => c.path === '/diagnostics-plus/histopath' && c.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      specimenType: 'Liver biopsy',
      accessionNo: 'HP-2026-002',
    });
    mounted.unmount();
  });

  it('updates histopathology status', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DiagnosticsPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Mark processed');
    await flush();

    const call = fixture.calls.find(
      (c) => c.path === '/diagnostics-plus/histopath/hp1/status' && c.options?.method === 'PATCH',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'PROCESSED' });
    mounted.unmount();
  });
});
