import { describe, expect, it } from 'vitest';
import { DiagnosticsOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const eqas = {
  id: 'e1',
  labSection: 'Biochemistry',
  analyte: 'Glucose',
  cyclePeriod: '2026-Q4',
  resultValue: 102.4,
  targetValue: 100,
  deviationPct: 2.4,
  status: 'PENDING',
  reviewedBy: null,
  reviewedAt: null,
  notes: null,
};

function fixtures(path: string): unknown {
  if (path === '/diagnostics-ops/summary') {
    return {
      pendingEqas: 1,
      homeCollectionsScheduled: 2,
      outsourcedPending: 3,
      amcExpiring: 4,
      criticalResultsOpen: 5,
    };
  }
  if (path === '/diagnostics-ops/eqas') return [eqas];
  if (path === '/diagnostics-ops/home-collections') return [];
  if (path === '/diagnostics-ops/outsourced') return [];
  if (path === '/diagnostics-ops/amc') return [];
  if (path === '/diagnostics-ops/traceability') return [];
  if (path === '/diagnostics-ops/critical-closures') return [];
  return {};
}

describe('DiagnosticsOpsWorkspace', () => {
  it('renders summary cards and EQAS row', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DiagnosticsOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Pending EQAS')).toBe(true);
    expect(textIncludes(mounted.container, 'Home collections scheduled')).toBe(true);
    expect(textIncludes(mounted.container, 'Outsourced pending')).toBe(true);
    expect(textIncludes(mounted.container, 'AMC expiring')).toBe(true);
    expect(textIncludes(mounted.container, 'Critical results open')).toBe(true);
    expect(textIncludes(mounted.container, 'Biochemistry')).toBe(true);
    expect(textIncludes(mounted.container, 'Glucose')).toBe(true);
    expect(textIncludes(mounted.container, 'PENDING')).toBe(true);
    mounted.unmount();
  });

  it('creates an EQAS record through the API', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/diagnostics-ops/eqas' && options?.method === 'POST') {
        return { ...eqas, id: 'e2' };
      }
      return fixtures(path);
    });
    const mounted = mount(<DiagnosticsOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Lab section', 'Haematology');
    await typeInto(mounted.container, 'Analyte', 'Haemoglobin');
    await typeInto(mounted.container, 'Cycle period', '2026-Q4');
    await typeInto(mounted.container, 'Result value', '12.8');
    await typeInto(mounted.container, 'Target value', '13.0');
    await clickButton(mounted.container, 'Save EQAS');
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/diagnostics-ops/eqas' && entry.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      labSection: 'Haematology',
      analyte: 'Haemoglobin',
      cyclePeriod: '2026-Q4',
      resultValue: 12.8,
      targetValue: 13.0,
    });
    mounted.unmount();
  });
});
