import { describe, expect, it } from 'vitest';
import { ClinicalPathwaysWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/clinical-path/pathways' && method === 'GET') {
    return [
      {
        id: 'p1',
        pathwayCode: 'SEPSIS-01',
        name: 'Sepsis six pathway',
        specialty: 'Critical Care',
        version: '1.0',
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/clinical-path/pathways' && method === 'POST') return { id: 'p2' };
  if (path === '/clinical-path/pathways/p1/status' && method === 'PATCH') return { id: 'p1', status: 'ACTIVE' };
  if (path === '/clinical-path/pathway-steps') return [];
  if (path === '/clinical-path/order-sets') return [];
  if (path === '/clinical-path/order-set-lines') return [];
  if (path === '/clinical-path/cds-rules') return [];
  if (path === '/clinical-path/cds-overrides') return [];
  if (path === '/clinical-path/safety-cases') return [];
  if (path === '/clinical-path/hazards') {
    return [
      {
        id: 'h1',
        hazardCode: 'HZ-01',
        description: 'Allergy alert missed on override',
        severity: 'HIGH',
        likelihood: 'POSSIBLE',
        riskScore: 12,
        status: 'OPEN',
      },
    ];
  }
  if (path === '/clinical-path/pms') return [];
  if (path === '/clinical-path/note-templates') return [];
  if (path === '/clinical-path/summary') {
    return {
      activePathways: 2,
      activeOrderSets: 1,
      activeCdsRules: 3,
      loggedOverrides: 4,
      approvedSafetyCases: 1,
      openHazards: 1,
      submittedPms: 0,
      activeNoteTemplates: 2,
    };
  }
  return {};
}

describe('ClinicalPathwaysWorkspace', () => {
  it('renders summary, pathways and hazards across tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ClinicalPathwaysWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Active pathways')).toBe(true);
    expect(textIncludes(mounted.container, 'Logged overrides')).toBe(true);
    expect(textIncludes(mounted.container, 'SEPSIS-01')).toBe(true);
    await clickButton(mounted.container, 'Hazards');
    await flush();
    expect(textIncludes(mounted.container, 'Allergy alert missed on override')).toBe(true);
    mounted.unmount();
  });

  it('creates a pathway', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ClinicalPathwaysWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Pathway code', 'ACS-02');
    await typeInto(mounted.container, 'Pathway name', 'Acute coronary syndrome');
    await clickButton(mounted.container, 'Create pathway');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/clinical-path/pathways' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      pathwayCode: 'ACS-02',
      name: 'Acute coronary syndrome',
    });
    mounted.unmount();
  });

  it('activates a draft pathway', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ClinicalPathwaysWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Activate');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/clinical-path/pathways/p1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'ACTIVE' });
    mounted.unmount();
  });
});
