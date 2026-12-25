import { describe, expect, it } from 'vitest';
import { PharmacyOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const adr = [
  {
    id: 'adr1',
    patientId: 'p1',
    drugName: 'Amoxicillin',
    batchNumber: 'B-101',
    reactionDescription: 'Rash',
    severity: 'MODERATE',
    seriousness: 'NON_SERIOUS',
    reporterName: 'Dr. Rao',
    status: 'SUBMITTED',
    pvpiReference: 'PVPI-2026-001',
    reportedAt: null,
    notes: null,
  },
];

async function settle() {
  await flush();
  await flush();
  await flush();
}

function fixtures(path: string, options?: RequestInit): unknown {
  const method = options?.method ?? 'GET';
  if (path === '/pharmacy-ops/summary') {
    return {
      openAdr: 2,
      openRecalls: 1,
      quarantinedQuantity: 14,
      controlledAuditsWithVariance: 1,
      pendingSubstitutions: 3,
      coldChainExcursions: 1,
    };
  }
  if (path === '/pharmacy-ops/adr' && method === 'GET') return adr;
  if (path === '/pharmacy-ops/recalls' && method === 'POST') {
    return { id: 'rec2', drugName: 'Ranitidine', recallClass: 'CLASS_II', status: 'OPEN' };
  }
  if (path === '/pharmacy-ops/recalls' && method === 'GET') return [];
  if (path === '/pharmacy-ops/quarantine' && method === 'GET') return [];
  if (path === '/pharmacy-ops/controlled-audits' && method === 'GET') return [];
  if (path === '/pharmacy-ops/substitutions' && method === 'GET') return [];
  if (path === '/pharmacy-ops/cold-chain' && method === 'GET') return [];
  return {};
}

describe('PharmacyOpsWorkspace', () => {
  it('renders the ADR list and summary cards', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PharmacyOpsWorkspace apiFetch={fixture.apiFetch} />);
    await settle();

    expect(textIncludes(mounted.container, 'Amoxicillin')).toBe(true);
    expect(textIncludes(mounted.container, 'PVPI-2026-001')).toBe(true);
    expect(textIncludes(mounted.container, 'Open ADRs')).toBe(true);
    expect(textIncludes(mounted.container, 'Cold-chain excursions')).toBe(true);
    mounted.unmount();
  });

  it('creates a drug recall through the API', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PharmacyOpsWorkspace apiFetch={fixture.apiFetch} />);
    await settle();

    await clickButton(mounted.container, 'Recalls');
    await flush();
    await clickButton(mounted.container, 'New recall');
    await flush();
    await typeInto(document.body, 'Drug name', 'Ranitidine');
    await typeInto(document.body, 'Batch number', 'B-202');
    await clickButton(document.body, 'Create recall');
    await settle();

    const call = fixture.calls.find((entry) => entry.path === '/pharmacy-ops/recalls' && entry.options?.method === 'POST');
    expect(call).toBeTruthy();
    const body = JSON.parse(String(call?.options?.body));
    expect(body.drugName).toBe('Ranitidine');
    expect(body.batchNumber).toBe('B-202');
    expect(body.recallClass).toBe('CLASS_II');
    mounted.unmount();
  });
});
