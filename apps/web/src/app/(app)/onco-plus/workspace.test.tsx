import { describe, expect, it } from 'vitest';
import { OncoPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/onco-plus/radiotherapy' && method === 'GET') {
    return [
      {
        id: 'rt1',
        patientId: '11111111-1111-1111-1111-111111111111',
        site: 'Chest wall',
        doseGy: 50,
        fractions: 25,
        status: 'PLANNED',
        approvedBy: null,
        approvedAt: null,
      },
    ];
  }
  if (path === '/onco-plus/radiotherapy' && method === 'POST') return { id: 'rt2' };
  if (path === '/onco-plus/radiotherapy/rt1/status' && method === 'PATCH') return { id: 'rt1', status: 'APPROVED' };
  if (path === '/onco-plus/nuclear-medicine') return [];
  if (path === '/onco-plus/tumour-board') return [];
  if (path === '/onco-plus/cancer-registry') return [];
  if (path === '/onco-plus/survivorship') return [];
  if (path === '/onco-plus/clinical-trials') return [];
  if (path === '/onco-plus/nutrition') return [];
  if (path === '/onco-plus/chemo-cycles') return [];
  if (path === '/onco-plus/transplant-workup') return [];
  if (path === '/onco-plus/notto') return [];
  if (path === '/onco-plus/brain-death') return [];
  if (path === '/onco-plus/immunosuppression') return [];
  if (path === '/onco-plus/stemi' && method === 'GET') {
    return [
      {
        id: 'st1',
        patientId: '22222222-2222-2222-2222-222222222222',
        doorToBalloonMin: 45,
        status: 'ARRIVED',
        activatedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/onco-plus/cath-recovery') return [];
  if (path === '/onco-plus/summary') {
    return {
      activeRadiotherapy: 1,
      pendingNuclearScans: 2,
      tumourBoardScheduled: 1,
      pendingRegistrySubmissions: 0,
      survivorshipPlanned: 0,
      activeTrials: 1,
      activeChemoCycles: 1,
      pendingWorkups: 0,
      pendingNotto: 0,
      pendingBrainDeath: 0,
      overdueImmunosuppression: 0,
      activeStemiCases: 1,
      cathRecoveryObservation: 0,
    };
  }
  return {};
}

describe('OncoPlusWorkspace', () => {
  it('renders summary, radiotherapy rows and STEMI tab', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OncoPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Oncology, Transplant & Cath Lab Plus')).toBe(true);
    expect(textIncludes(mounted.container, 'Active radiotherapy')).toBe(true);
    expect(textIncludes(mounted.container, 'Active STEMI cases')).toBe(true);
    expect(textIncludes(mounted.container, 'Chest wall')).toBe(true);
    await clickButton(mounted.container, 'STEMI');
    await flush();
    expect(textIncludes(mounted.container, '45')).toBe(true);
    mounted.unmount();
  });

  it('creates a radiotherapy plan', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OncoPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Radiotherapy patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'Radiotherapy site', 'Left breast');
    await typeInto(mounted.container, 'Dose (Gy)', '40');
    await typeInto(mounted.container, 'Fractions', '15');
    await clickButton(mounted.container, 'Create radiotherapy plan');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/onco-plus/radiotherapy' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      site: 'Left breast',
      doseGy: 40,
      fractions: 15,
    });
    mounted.unmount();
  });

  it('approves a radiotherapy plan', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<OncoPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Approve');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/onco-plus/radiotherapy/rt1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'APPROVED' });
    mounted.unmount();
  });
});
