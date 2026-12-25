import { describe, expect, it } from 'vitest';
import { MigrationOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/migration-ops/summary') {
    return {
      openBatches: 2,
      openRowErrors: 3,
      dualRunVariances: 1,
      cutoverBlocked: 1,
      cutoverPending: 4,
      approvedRollbackPlans: 1,
    };
  }
  if (path === '/migration-ops/mappings' && method === 'GET') {
    return [
      {
        id: 'm1',
        hospitalId: 'h1',
        sourceSystem: 'APOLLO_HIS',
        entityType: 'PATIENT',
        sourceField: 'PAT_ID',
        targetField: 'external_id',
        transformRule: 'trim',
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/migration-ops/mappings' && method === 'POST') {
    return {
      id: 'm2',
      hospitalId: 'h1',
      sourceSystem: 'APOLLO_HIS',
      entityType: 'PATIENT',
      sourceField: 'MRN',
      targetField: 'mrn',
      status: 'DRAFT',
    };
  }
  if (path === '/migration-ops/mappings/m1/status' && method === 'PATCH') {
    return { id: 'm1', status: 'APPROVED' };
  }
  if (path === '/migration-ops/batches' && method === 'GET') {
    return [
      {
        id: 'b1',
        hospitalId: 'h1',
        batchNumber: 'BATCH-001',
        sourceSystem: 'APOLLO_HIS',
        entityType: 'PATIENT',
        totalRows: 100,
        processedRows: 40,
        succeededRows: 38,
        failedRows: 2,
        status: 'RUNNING',
      },
    ];
  }
  if (path === '/migration-ops/errors' && method === 'GET') {
    return [
      {
        id: 'e1',
        hospitalId: 'h1',
        batchId: 'b1',
        rowNumber: 12,
        sourceKey: 'P-12',
        errorMessage: 'Invalid gender code',
        status: 'OPEN',
      },
    ];
  }
  if (path === '/migration-ops/dual-run' && method === 'GET') {
    return [
      {
        id: 'd1',
        hospitalId: 'h1',
        comparisonDate: '2026-12-20',
        module: 'OPD',
        sourceTotal: 120,
        targetTotal: 118,
        variance: -2,
        status: 'VARIANCE',
      },
    ];
  }
  if (path === '/migration-ops/cutover' && method === 'GET') {
    return [
      {
        id: 'c1',
        hospitalId: 'h1',
        itemCode: 'DATA-01',
        itemName: 'Patient master reconciliation',
        category: 'DATA',
        status: 'BLOCKED',
        owner: 'Migration lead',
      },
    ];
  }
  if (path === '/migration-ops/rollback-plans' && method === 'GET') {
    return [
      {
        id: 'r1',
        hospitalId: 'h1',
        planName: 'Apollo HIS rollback',
        triggerCondition: 'Variance above 5%',
        status: 'DRAFT',
      },
    ];
  }
  return {};
}

describe('MigrationOpsWorkspace', () => {
  it('renders summary and mappings, creates a mapping and approves one', async () => {
    const api = fixtureApi(fixtures);
    const mounted = mount(<MigrationOpsWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Open batches')).toBe(true);
    expect(textIncludes(mounted.container, 'Dual-run variances')).toBe(true);
    expect(textIncludes(mounted.container, 'APOLLO_HIS')).toBe(true);
    expect(textIncludes(mounted.container, 'PAT_ID')).toBe(true);

    await clickButton(mounted.container, 'New source mapping');
    await flush();
    await typeInto(document.body, 'Source system', 'APOLLO_HIS');
    await typeInto(document.body, 'Source field', 'MRN');
    await typeInto(document.body, 'Target field', 'mrn');
    await clickButton(document.body, 'Save mapping');
    await flush();
    await flush();

    const createCall = api.calls.find(
      (entry) => entry.path === '/migration-ops/mappings' && entry.options?.method === 'POST',
    );
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      sourceSystem: 'APOLLO_HIS',
      entityType: 'PATIENT',
      sourceField: 'MRN',
      targetField: 'mrn',
    });
    expect(textIncludes(mounted.container, 'Source mapping created')).toBe(true);

    await clickButton(mounted.container, 'Approve');
    await flush();
    const approveCall = api.calls.find(
      (entry) => entry.path === '/migration-ops/mappings/m1/status' && entry.options?.method === 'PATCH',
    );
    expect(approveCall).toBeTruthy();

    await clickButton(mounted.container, 'Batches');
    await flush();
    expect(textIncludes(mounted.container, 'BATCH-001')).toBe(true);
    await clickButton(mounted.container, 'Row errors');
    await flush();
    expect(textIncludes(mounted.container, 'Invalid gender code')).toBe(true);
    await clickButton(mounted.container, 'Dual-run comparison');
    await flush();
    expect(textIncludes(mounted.container, 'OPD')).toBe(true);
    await clickButton(mounted.container, 'Cutover checklist');
    await flush();
    expect(textIncludes(mounted.container, 'Patient master reconciliation')).toBe(true);
    await clickButton(mounted.container, 'Rollback plans');
    await flush();
    expect(textIncludes(mounted.container, 'Apollo HIS rollback')).toBe(true);

    mounted.unmount();
  }, 20000);
});
