import { describe, expect, it } from 'vitest';
import { InfectionOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const hai = {
  id: 'h1',
  patientId: 'p1',
  admissionId: null,
  infectionType: 'CAUTI',
  organism: 'E. coli',
  specimenDate: '2026-12-25',
  status: 'SUSPECTED',
  isolationRequired: true,
  notes: null,
};

function fixtures(path: string): unknown {
  if (path === '/infection-ops/summary') {
    return {
      confirmedHai: 1,
      activeIsolations: 2,
      openAmrReviews: 3,
      bmwWeightTotal: 12.5,
      openNeedleStick: 1,
      failedAudits: 0,
    };
  }
  if (path === '/infection-ops/hai') return [hai];
  if (path === '/infection-ops/isolation') return [];
  if (path === '/infection-ops/amr') return [];
  if (path === '/infection-ops/bmw') return [];
  if (path === '/infection-ops/needle-stick') return [];
  if (path === '/infection-ops/disinfection-audits') return [];
  return {};
}

describe('InfectionOpsWorkspace', () => {
  it('renders the summary cards and HAI row', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<InfectionOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Confirmed HAI')).toBe(true);
    expect(textIncludes(mounted.container, 'Active isolations')).toBe(true);
    expect(textIncludes(mounted.container, 'Open AMR reviews')).toBe(true);
    expect(textIncludes(mounted.container, 'BMW weight total (kg)')).toBe(true);
    expect(textIncludes(mounted.container, 'Open needle-stick')).toBe(true);
    expect(textIncludes(mounted.container, 'Failed audits')).toBe(true);
    expect(textIncludes(mounted.container, 'CAUTI')).toBe(true);
    expect(textIncludes(mounted.container, 'E. coli')).toBe(true);
    expect(textIncludes(mounted.container, 'SUSPECTED')).toBe(true);
    mounted.unmount();
  });

  it('creates a HAI surveillance record through the API', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/infection-ops/hai' && options?.method === 'POST') {
        return { ...hai, id: 'h2' };
      }
      return fixtures(path);
    });
    const mounted = mount(<InfectionOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Patient ID', 'p2');
    await typeInto(mounted.container, 'Organism', 'Klebsiella');
    await clickButton(mounted.container, 'Save HAI');
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/infection-ops/hai' && entry.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: 'p2',
      infectionType: 'CAUTI',
      organism: 'Klebsiella',
      isolationRequired: false,
    });
    mounted.unmount();
  });
});
