import { describe, expect, it } from 'vitest';
import { GroupOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/group-ops/summary') {
    return {
      openTransfers: 2,
      activeContractsValueInr: 1250000,
      openSharedServiceRequests: 1,
      benchmarkCount: 3,
    };
  }
  if (path === '/group-ops/transfers' && method === 'GET') {
    return [
      {
        id: 't1',
        sourceHospitalId: 'h1',
        targetHospitalId: 'h2',
        transferNumber: 'IBT-20261225-ABC123',
        patientId: 'p1',
        reason: 'ICU bed availability',
        status: 'REQUESTED',
        requestedAt: '2026-12-25T08:00:00Z',
      },
    ];
  }
  if (path === '/group-ops/transfers' && method === 'POST') {
    return {
      id: 't2',
      sourceHospitalId: 'h1',
      targetHospitalId: 'h2',
      transferNumber: 'IBT-20261225-DEF456',
      patientId: 'p1',
      reason: 'Cardiac cath lab',
      status: 'REQUESTED',
    };
  }
  if (path === '/group-ops/contracts' && method === 'GET') {
    return [
      {
        id: 'c1',
        groupId: 'g1',
        contractNumber: 'CC-2026-001',
        title: 'Central oxygen supply',
        vendorName: 'Linde India',
        category: 'Medical gases',
        valueInr: 1250000,
        status: 'DRAFT',
        validUntil: '2027-03-31',
      },
    ];
  }
  if (path === '/group-ops/contracts' && method === 'POST') {
    return { id: 'c2', groupId: 'g1', contractNumber: 'CC-2026-002', title: 'Lab reagents', vendorName: 'Roche', valueInr: 500000, status: 'DRAFT' };
  }
  if (path === '/group-ops/shared-services' && method === 'GET') {
    return [
      {
        id: 's1',
        groupId: 'g1',
        hospitalId: 'h1',
        serviceType: 'BIOMEDICAL',
        title: 'MRI preventive maintenance',
        status: 'OPEN',
        requestedAt: '2026-12-25T09:00:00Z',
      },
    ];
  }
  if (path === '/group-ops/shared-services' && method === 'POST') {
    return { id: 's2', groupId: 'g1', hospitalId: 'h1', serviceType: 'IT', title: 'PACS upgrade', status: 'OPEN' };
  }
  if (path === '/group-ops/benchmarks' && method === 'GET') {
    return [
      {
        id: 'b1',
        groupId: 'g1',
        hospitalId: 'h1',
        metricCode: 'OCCUPANCY',
        metricName: 'Bed occupancy',
        period: '2026-11',
        value: 78.5,
        unit: '%',
      },
    ];
  }
  if (path === '/group-ops/benchmarks' && method === 'POST') {
    return { id: 'b2', groupId: 'g1', hospitalId: 'h2', metricCode: 'ALOS', metricName: 'Average length of stay', period: '2026-11', value: 4.2, unit: 'days' };
  }
  if (path.includes('/status') && method === 'PATCH') {
    return { id: 'c1', status: 'ACTIVE' };
  }
  return {};
}

describe('GroupOpsWorkspace', () => {
  it('renders summary and transfer data and creates a transfer', async () => {
    const api = fixtureApi(fixtures);
    const mounted = mount(<GroupOpsWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Open transfers')).toBe(true);
    expect(textIncludes(mounted.container, '₹12,50,000.00')).toBe(true);
    expect(textIncludes(mounted.container, 'IBT-20261225-ABC123')).toBe(true);
    expect(textIncludes(mounted.container, 'ICU bed availability')).toBe(true);

    await clickButton(mounted.container, 'New transfer');
    await flush();
    await typeInto(document.body, 'Source hospital ID', 'h1');
    await typeInto(document.body, 'Target hospital ID', 'h2');
    await typeInto(document.body, 'Patient ID', 'p1');
    await typeInto(document.body, 'Reason', 'Cardiac cath lab');
    await clickButton(document.body, 'Save transfer');
    await flush();
    await flush();

    const createCall = api.calls.find(
      (entry) => entry.path === '/group-ops/transfers' && entry.options?.method === 'POST',
    );
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      sourceHospitalId: 'h1',
      targetHospitalId: 'h2',
      patientId: 'p1',
      reason: 'Cardiac cath lab',
    });
    expect(textIncludes(mounted.container, 'Transfer requested')).toBe(true);

    await clickButton(mounted.container, 'Central contracts');
    await flush();
    expect(textIncludes(mounted.container, 'Central oxygen supply')).toBe(true);
    await clickButton(mounted.container, 'Activate');
    await flush();
    const statusCall = api.calls.find(
      (entry) => entry.path === '/group-ops/contracts/c1/status' && entry.options?.method === 'PATCH',
    );
    expect(JSON.parse(String(statusCall?.options?.body))).toEqual({ status: 'ACTIVE' });

    mounted.unmount();
  }, 20000);
});
