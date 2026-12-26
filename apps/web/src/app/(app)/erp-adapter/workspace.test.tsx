import { describe, expect, it } from 'vitest';
import { ErpAdapterWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/erp-adapter/connections' && method === 'GET') {
    return [
      {
        id: 'conn1',
        erpName: 'TALLY',
        endpointUrl: 'https://erp.example.test/hook',
        credentialRef: 'vault:tally',
        status: 'ACTIVE',
        createdAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/erp-adapter/connections' && method === 'POST') return { id: 'conn2' };
  if (path === '/erp-adapter/connections/conn1/status') return { id: 'conn1', status: 'INACTIVE' };
  if (path === '/erp-adapter/export-batches') {
    return method === 'GET'
      ? [
          {
            id: 'b1',
            connectionId: 'conn1',
            batchCode: 'GL-2026-01',
            exportType: 'GL',
            payloadJson: null,
            status: 'QUEUED',
            exportedAt: null,
          },
        ]
      : { id: 'b2' };
  }
  if (path.startsWith('/erp-adapter/export-batches/')) return { id: 'b1', status: 'EXPORTED' };
  if (path === '/erp-adapter/gst-submissions') {
    return method === 'GET'
      ? [
          {
            id: 'g1',
            invoiceRef: 'INV-1001',
            hsnSac: '999312',
            taxableInr: 1000,
            gstInr: 180,
            irn: null,
            status: 'PENDING',
            submittedAt: null,
          },
        ]
      : { id: 'g2' };
  }
  if (path.startsWith('/erp-adapter/gst-submissions/')) return { id: 'g1', status: 'ACCEPTED' };
  if (path === '/erp-adapter/irp-attempts') {
    return method === 'GET'
      ? [
          {
            id: 'i1',
            gstSubmissionId: 'g1',
            attemptNo: 1,
            responseJson: null,
            status: 'PENDING',
            attemptedAt: '2026-01-01T10:05:00Z',
          },
        ]
      : { id: 'i2' };
  }
  if (path.startsWith('/erp-adapter/irp-attempts/')) return { id: 'i1', status: 'SUCCESS' };
  if (path === '/erp-adapter/tds-submissions') {
    return method === 'GET'
      ? [
          {
            id: 't1',
            quarter: 'Q1-2026',
            deducteeCount: 12,
            tdsInr: 5400,
            challanRef: 'CH-001',
            status: 'PENDING',
            filedAt: null,
          },
        ]
      : { id: 't2' };
  }
  if (path.startsWith('/erp-adapter/tds-submissions/')) return { id: 't1', status: 'FILED' };
  if (path === '/erp-adapter/filing-attempts') {
    return method === 'GET'
      ? [
          {
            id: 'f1',
            filingType: 'GSTR1',
            referenceRef: 'RET-001',
            responseJson: null,
            status: 'PENDING',
            attemptedAt: '2026-01-01T10:10:00Z',
          },
        ]
      : { id: 'f2' };
  }
  if (path.startsWith('/erp-adapter/filing-attempts/')) return { id: 'f1', status: 'SUCCESS' };
  if (path === '/erp-adapter/reconciliations') {
    return method === 'GET'
      ? [
          {
            id: 'r1',
            connectionId: 'conn1',
            period: '2026-01',
            sentCount: 10,
            receivedCount: 9,
            mismatchCount: 1,
            status: 'PENDING',
            reconciledAt: null,
          },
        ]
      : { id: 'r2' };
  }
  if (path.startsWith('/erp-adapter/reconciliations/')) return { id: 'r1', status: 'RECONCILED' };
  if (path === '/erp-adapter/summary') {
    return {
      connections: 1,
      activeConnections: 1,
      exportBatches: 1,
      queuedBatches: 1,
      gstSubmissions: 1,
      acceptedGst: 0,
      irpAttempts: 1,
      tdsSubmissions: 1,
      filedTds: 0,
      filingAttempts: 1,
      reconciliations: 1,
      mismatches: 0,
    };
  }
  return {};
}

describe('ErpAdapterWorkspace', () => {
  it('renders summary, connections and GST submissions', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ErpAdapterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'ERP, GST & TDS Adapters')).toBe(true);
    expect(textIncludes(mounted.container, 'Active connections')).toBe(true);
    expect(textIncludes(mounted.container, 'Accepted GST')).toBe(true);
    expect(textIncludes(mounted.container, 'vault:tally')).toBe(true);

    await clickButton(mounted.container, 'GST submissions');
    await flush();
    expect(textIncludes(mounted.container, 'INV-1001')).toBe(true);

    await clickButton(mounted.container, 'TDS submissions');
    await flush();
    expect(textIncludes(mounted.container, 'Q1-2026')).toBe(true);

    await clickButton(mounted.container, 'Reconciliations');
    await flush();
    expect(textIncludes(mounted.container, '2026-01')).toBe(true);
    mounted.unmount();
  });

  it('creates an ERP connection', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ErpAdapterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Endpoint URL', 'https://erp.example.test/hook');
    await typeInto(mounted.container, 'Credential reference', 'vault:zoho');
    await clickButton(mounted.container, 'Create connection');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/erp-adapter/connections' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      erpName: 'TALLY',
      endpointUrl: 'https://erp.example.test/hook',
      credentialRef: 'vault:zoho',
    });
    mounted.unmount();
  });

  it('submits a GST invoice to the IRP', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ErpAdapterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'GST submissions');
    await flush();
    await clickButton(mounted.container, 'Submit to IRP');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/erp-adapter/gst-submissions/g1/status');
    expect(call).toBeTruthy();
    expect(call?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'SUBMITTED' });
    mounted.unmount();
  });
});
