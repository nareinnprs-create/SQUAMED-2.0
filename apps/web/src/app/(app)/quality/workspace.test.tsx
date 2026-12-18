import { describe, expect, it } from 'vitest';
import { QualityWorkspace } from './workspace';
import { chooseOption, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/statutory/indicators') return [];
  if (path === '/qms/indicators/dashboard') return { rows: [], total: 0, onTrack: 0, offTrack: 0 };
  if (path === '/statutory/mlc') {
    return [{ id: 'm1', caseNumber: 'MLC-1001', policeStation: 'Central', injuryType: 'Assault', status: 'OPEN' }];
  }
  if (path === '/qms/incidents') {
    return [{ id: 'i1', code: 'INC-1001', title: 'Fall in ward', incidentType: 'Patient safety', severity: 'HIGH', status: 'OPEN' }];
  }
  if (path === '/qms/capa') return [];
  if (path === '/qms/audits') return [];
  if (path === '/qms/meetings') return [];
  if (path === '/qms/risks') return [];
  if (path.startsWith('/dpdp')) return [];
  return [];
}

describe('QualityWorkspace', () => {
  it('shows statutory register rows and switches to incident workflow', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<QualityWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'MLC-1001')).toBe(true);
    expect(textIncludes(mounted.container, 'Central')).toBe(true);

    await chooseOption(mounted.container, 'Module', 'incidents');
    await flush();
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Fall in ward')).toBe(true);
    expect(textIncludes(mounted.container, 'HIGH')).toBe(true);
    mounted.unmount();
  });
});
