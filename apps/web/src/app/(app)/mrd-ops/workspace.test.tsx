import { describe, expect, it } from 'vitest';
import { MrdOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function visibleDialog(): HTMLElement {
  const dialog = Array.from(document.querySelectorAll<HTMLElement>('[role="dialog"]')).find(
    (element) => (element.parentElement as HTMLElement | null)?.style.display !== 'none',
  );
  if (!dialog) throw new Error('No visible dialog');
  return dialog;
}

const chart = {
  id: 'ch1',
  patientId: 'p1',
  mrNumber: 'MR-2026-0001',
  status: 'ACTIVE',
  location: 'MRD Rack A',
  receivedAt: '2026-12-01T10:00:00Z',
  archivedAt: null,
  notes: null,
};

function fixtures(path: string): unknown {
  if (path === '/mrd-ops/summary') {
    return {
      activeCharts: 1,
      pendingReleases: 2,
      certificatesIssued: 3,
      openCourtSummons: 1,
      signedConsents: 4,
      pendingConsents: 2,
    };
  }
  if (path === '/mrd-ops/charts') return [chart];
  if (path === '/mrd-ops/releases') return [];
  if (path === '/mrd-ops/certificates') return [];
  if (path === '/mrd-ops/court-summons') return [];
  if (path === '/mrd-ops/consents') return [];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MQ-0001' };
  return {};
}

describe('MrdOpsWorkspace', () => {
  it('renders summary cards and the medical record chart register', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MrdOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Active charts')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending releases')).toBe(true);
    expect(textIncludes(mounted.container, 'Open court summons')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'MR-2026-0001')).toBe(true);
    expect(textIncludes(mounted.container, 'MRD Rack A')).toBe(true);
    mounted.unmount();
  });

  it('creates a medical record chart through the API', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/mrd-ops/charts' && options?.method === 'POST') {
        return { ...chart, id: 'ch2', patientId: 'p2', mrNumber: 'MR-2026-0002' };
      }
      return fixtures(path);
    });
    const mounted = mount(<MrdOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'New chart');
    const dialog = visibleDialog();
    await typeInto(dialog, 'Patient ID', 'p2');
    await typeInto(dialog, 'MR number', 'MR-2026-0002');
    await typeInto(dialog, 'Location', 'MRD Rack B');
    await clickButton(dialog, 'Save chart');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/mrd-ops/charts' && entry.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: 'p2',
      mrNumber: 'MR-2026-0002',
      location: 'MRD Rack B',
    });
    mounted.unmount();
  });
});
