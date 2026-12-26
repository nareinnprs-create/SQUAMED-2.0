import { describe, expect, it } from 'vitest';
import { MaternalChildWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const patientId = '11111111-1111-1111-1111-111111111111';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/maternal-child/high-risk' && method === 'GET') {
    return [
      {
        id: 'hr1',
        patientId,
        gravida: 2,
        para: 1,
        riskFactors: 'Previous LSCS',
        riskLevel: 'HIGH',
        edd: '2026-06-01',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/maternal-child/high-risk' && method === 'POST') return { id: 'hr2' };
  if (path === '/maternal-child/ctg' && method === 'GET') {
    return [
      {
        id: 'ctg1',
        patientId,
        traceSummary: 'Late decelerations',
        category: 'CATEGORY_III',
        status: 'RECORDED',
      },
    ];
  }
  if (path === '/maternal-child/ctg' && method === 'POST') return { id: 'ctg2' };
  if (path === '/maternal-child/mtp' && method === 'GET') {
    return [{ id: 'mtp1', patientId, gestationWeeks: 8, approvalRef: null, status: 'PENDING' }];
  }
  if (path === '/maternal-child/mtp/mtp1/status' && method === 'PATCH') return { id: 'mtp1', status: 'APPROVED' };
  if (path === '/maternal-child/summary') {
    return {
      activeHighRisk: 1,
      recordedPartograms: 0,
      ctgCategoryIII: 1,
      deliveriesCompleted: 0,
      pendingMtp: 1,
      pcpndtSubmitted: 0,
      nicuAdmitted: 0,
      kmcActive: 0,
      mcpPending: 0,
      transportRequested: 0,
      imnciReferred: 0,
      malnutritionEnrolled: 0,
      uipDue: 0,
      growthEntries: 0,
      doseChecks: 0,
    };
  }
  if (method === 'GET') return [];
  return { id: 'created' };
}

describe('MaternalChildWorkspace', () => {
  it('renders summary, high-risk rows and all tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MaternalChildWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Maternal, Newborn & Child Health')).toBe(true);
    expect(textIncludes(mounted.container, 'Active high-risk')).toBe(true);
    expect(textIncludes(mounted.container, 'CTG category III')).toBe(true);
    expect(textIncludes(mounted.container, 'HIGH')).toBe(true);
    for (const label of [
      'High-risk pregnancy',
      'Partogram',
      'CTG',
      'Deliveries',
      'MTP',
      'PCPNDT',
      'NICU',
      'KMC',
      'MCP card',
      'Referral transport',
      'IMNCI',
      'Malnutrition',
      'UIP',
      'Growth',
      'Paediatric dose',
    ]) {
      expect(textIncludes(mounted.container, label)).toBe(true);
    }
    mounted.unmount();
  });

  it('creates a high-risk pregnancy record', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MaternalChildWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'High-risk patient ID', patientId);
    await typeInto(mounted.container, 'Risk level', 'HIGH');
    await typeInto(mounted.container, 'Gravida', '3');
    await clickButton(mounted.container, 'Create high-risk pregnancy record');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/maternal-child/high-risk' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId,
      riskLevel: 'HIGH',
      gravida: 3,
    });
    mounted.unmount();
  });

  it('creates a category III CTG record', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MaternalChildWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'CTG');
    await flush();
    expect(textIncludes(mounted.container, 'Late decelerations')).toBe(true);
    await typeInto(mounted.container, 'CTG patient ID', patientId);
    await chooseOption(mounted.container, 'CTG category', 'CATEGORY_III');
    await clickButton(mounted.container, 'Create ctg record');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/maternal-child/ctg' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId,
      category: 'CATEGORY_III',
    });
    mounted.unmount();
  });

  it('approves an MTP case with approver', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MaternalChildWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'MTP');
    await flush();
    await typeInto(mounted.container, 'MTP approver user ID', '22222222-2222-2222-2222-222222222222');
    await clickButton(mounted.container, 'Approve');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/maternal-child/mtp/mtp1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({
      status: 'APPROVED',
      approvedBy: '22222222-2222-2222-2222-222222222222',
    });
    mounted.unmount();
  });
});
