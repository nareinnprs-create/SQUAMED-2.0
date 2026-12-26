import { describe, expect, it } from 'vitest';
import { SupportOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const asset = {
  id: 'a1',
  assetCode: 'AST-001',
  name: 'Ventilator 1',
  category: 'ICU',
  location: 'ICU Bay 2',
  status: 'DOWN',
  nextPmDate: '2026-12-30',
};

function fixtures(path: string): unknown {
  if (path === '/support-ops/summary') {
    return {
      assetsDown: 2,
      calibrationDue: 1,
      openWorkOrders: 3,
      housekeepingOpen: 4,
      transportPending: 1,
      mortuaryBodiesIn: 0,
      dietOrdersPending: 5,
    };
  }
  if (path === '/support-ops/assets') return [asset];
  if (path === '/support-ops/work-orders') {
    return [{ id: 'w1', assetName: 'Ventilator 1', issueType: 'BREAKDOWN', priority: 'CRITICAL', status: 'OPEN', assignedTo: null }];
  }
  if (path === '/support-ops/housekeeping') return [];
  if (path === '/support-ops/transport') return [];
  if (path === '/support-ops/mortuary') return [];
  if (path === '/support-ops/diet-orders') return [];
  return {};
}

describe('SupportOpsWorkspace', () => {
  it('renders the summary cards and biomedical assets', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SupportOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Assets down')).toBe(true);
    expect(textIncludes(mounted.container, 'Calibration due')).toBe(true);
    expect(textIncludes(mounted.container, 'Ventilator 1')).toBe(true);
    expect(textIncludes(mounted.container, 'AST-001')).toBe(true);
    mounted.unmount();
  });

  it('creates a biomedical asset through the API', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/support-ops/assets' && options?.method === 'POST') {
        return { ...asset, id: 'a2', assetCode: 'AST-002', name: 'MRI Scanner', status: 'ACTIVE' };
      }
      return fixtures(path);
    });
    const mounted = mount(<SupportOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Asset code', 'AST-002');
    await typeInto(mounted.container, 'Asset name', 'MRI Scanner');
    await clickButton(mounted.container, 'Add asset');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/support-ops/assets' && entry.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      assetCode: 'AST-002',
      name: 'MRI Scanner',
      category: 'OTHER',
    });
    mounted.unmount();
  });

  it('shows work orders on the work orders tab', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SupportOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Work orders');
    await flush();
    expect(textIncludes(mounted.container, 'Breakdown')).toBe(true);
    mounted.unmount();
  });
});
