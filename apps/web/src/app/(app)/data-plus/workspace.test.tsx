import { describe, expect, it } from 'vitest';
import { DataPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/data-plus/lineage' && method === 'GET') {
    return [
      {
        id: 'l1',
        sourceEntity: 'encounter.visit',
        targetEntity: 'warehouse.fact_visit',
        transformRule: 'normalize department',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/data-plus/lineage' && method === 'POST') return { id: 'l2' };
  if (path === '/data-plus/dq-rules') {
    return [
      {
        id: 'r1',
        ruleCode: 'DQ-001',
        dataset: 'warehouse.fact_visit',
        ruleSql: 'select 1',
        severity: 'HIGH',
        active: true,
      },
    ];
  }
  if (path === '/data-plus/dq-runs') {
    return [
      {
        id: 'run1',
        ruleId: 'r1',
        dataset: 'warehouse.fact_visit',
        passedRows: 120,
        failedRows: 3,
        status: 'WARN',
        ranAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/data-plus/population-metrics') {
    return [
      {
        id: 'm1',
        metricCode: 'DIABETES_PREVALENCE',
        district: 'Pune',
        period: '2026-Q1',
        value: 7.4,
        unit: '%',
        status: 'PUBLISHED',
      },
    ];
  }
  if (path === '/data-plus/research-extracts') {
    return [
      {
        id: 're1',
        studyCode: 'STUDY-01',
        title: 'Diabetes cohort',
        consentRequired: true,
        deidentified: true,
        status: 'REQUESTED',
        approvedBy: null,
        approvedAt: null,
      },
    ];
  }
  if (path === '/data-plus/registry-exports') {
    return [
      {
        id: 'rg1',
        registryCode: 'CANCER_REG',
        period: '2026-01',
        rowCount: 42,
        status: 'DRAFT',
        exportedAt: null,
      },
    ];
  }
  if (path === '/data-plus/empi-candidates') {
    return [
      {
        id: 'e1',
        leftPatientId: '11111111-1111-1111-1111-111111111111',
        rightPatientId: '22222222-2222-2222-2222-222222222222',
        matchScore: 92.5,
        status: 'PENDING',
        reviewedBy: null,
        reviewedAt: null,
      },
    ];
  }
  if (path === '/data-plus/tenant-checks') {
    return [
      {
        id: 't1',
        checkName: 'Cross-tenant query guard',
        result: 'PASS',
        details: 'No leaks',
        checkedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/data-plus/summary') {
    return {
      activeLineage: 1,
      activeDqRules: 2,
      failedDqRuns: 3,
      publishedMetrics: 4,
      pendingResearch: 1,
      draftRegistryExports: 2,
      pendingEmpiCandidates: 1,
      failedTenantChecks: 0,
    };
  }
  if (path.endsWith('/status') && method === 'PATCH') return { id: 'x' };
  return {};
}

describe('DataPlusWorkspace', () => {
  it('renders summary, lineage and DQ rules', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DataPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Data Platform Plus')).toBe(true);
    expect(textIncludes(mounted.container, 'Active lineage')).toBe(true);
    expect(textIncludes(mounted.container, 'Failed DQ runs')).toBe(true);
    expect(textIncludes(mounted.container, 'warehouse.fact_visit')).toBe(true);
    await clickButton(mounted.container, 'DQ rules');
    await flush();
    expect(textIncludes(mounted.container, 'DQ-001')).toBe(true);
    mounted.unmount();
  });

  it('creates a lineage edge', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DataPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Source entity', 'lab.result');
    await typeInto(mounted.container, 'Target entity', 'warehouse.fact_lab');
    await clickButton(mounted.container, 'Create lineage edge');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/data-plus/lineage' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      sourceEntity: 'lab.result',
      targetEntity: 'warehouse.fact_lab',
    });
    mounted.unmount();
  });

  it('approves a research extract', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DataPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Research');
    await flush();
    expect(textIncludes(mounted.container, 'STUDY-01')).toBe(true);
    await clickButton(mounted.container, 'Approve');
    await flush();

    const call = fixture.calls.find(
      (c) => c.path === '/data-plus/research-extracts/re1/status' && c.options?.method === 'PATCH',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'APPROVED' });
    mounted.unmount();
  });
});
