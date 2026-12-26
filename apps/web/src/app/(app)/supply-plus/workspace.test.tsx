import { describe, expect, it } from 'vitest';
import { SupplyPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/supply-plus/vendors' && method === 'GET') {
    return [
      {
        id: 'v1',
        vendorName: 'Apex Pharma',
        gstin: '27AABCA1234F1Z5',
        drugLicenceNo: 'DL-MH-20B-123',
        licenceValidUntil: '2027-12-31',
        status: 'PENDING',
        verifiedAt: null,
      },
    ];
  }
  if (path === '/supply-plus/vendors' && method === 'POST') return { id: 'v2' };
  if (path === '/supply-plus/tenders') return [];
  if (path === '/supply-plus/rate-contracts') return [];
  if (path === '/supply-plus/grns') {
    return [
      {
        id: 'g1',
        grnNo: 'GRN-001',
        poNo: 'PO-001',
        vendorName: 'Apex Pharma',
        receivedDate: '2026-01-05',
        totalValueInr: 12000,
        gstInr: 2160,
        status: 'RECEIVED',
      },
    ];
  }
  if (path === '/supply-plus/returns') return [];
  if (path === '/supply-plus/cold-chain') {
    return [
      {
        id: 'c1',
        location: 'Vaccine fridge 1',
        minTempC: 2,
        maxTempC: 8,
        recordedAt: '2026-01-05T10:00:00Z',
        excursion: false,
        actionTaken: null,
        status: 'OK',
      },
    ];
  }
  if (path === '/supply-plus/consignments') return [];
  if (path === '/supply-plus/itc-reconciliation') {
    return [
      {
        id: 'i1',
        period: '2026-01',
        booksTaxInr: 2160,
        portalTaxInr: 2000,
        status: 'PENDING',
        mismatchInr: null,
        reconciledAt: null,
      },
    ];
  }
  if (path === '/supply-plus/summary') {
    return {
      pendingVendors: 1,
      verifiedVendors: 2,
      openTenders: 1,
      activeRateContracts: 3,
      pendingGrns: 1,
      openReturns: 0,
      coldChainExcursions: 0,
      consignedImplants: 2,
      pendingItc: 1,
    };
  }
  return {};
}

describe('SupplyPlusWorkspace', () => {
  it('renders summary, vendors, GRNs and ITC records', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SupplyPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Pending vendors')).toBe(true);
    expect(textIncludes(mounted.container, 'Cold chain excursions')).toBe(true);
    expect(textIncludes(mounted.container, 'Apex Pharma')).toBe(true);
    await clickButton(mounted.container, 'GRNs');
    await flush();
    expect(textIncludes(mounted.container, 'GRN-001')).toBe(true);
    await clickButton(mounted.container, 'ITC');
    await flush();
    expect(textIncludes(mounted.container, '2026-01')).toBe(true);
    mounted.unmount();
  });

  it('creates a vendor qualification', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SupplyPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Vendor name', 'Zenith Surgical');
    await typeInto(mounted.container, 'GSTIN', '27AABCZ5678F1Z2');
    await typeInto(mounted.container, 'Drug licence no', 'DL-MH-21B-456');
    await clickButton(mounted.container, 'Create vendor');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/supply-plus/vendors' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      vendorName: 'Zenith Surgical',
      gstin: '27AABCZ5678F1Z2',
      drugLicenceNo: 'DL-MH-21B-456',
    });
    mounted.unmount();
  });

  it('verifies a pending vendor and resolves a cold-chain excursion', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<SupplyPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Verify');
    await flush();
    const verify = fixture.calls.find((c) => c.path === '/supply-plus/vendors/v1/status' && c.options?.method === 'PATCH');
    expect(JSON.parse(String(verify?.options?.body))).toEqual({ status: 'VERIFIED' });

    await clickButton(mounted.container, 'Cold chain');
    await flush();
    await clickButton(mounted.container, 'Flag excursion');
    await flush();
    const flag = fixture.calls.find((c) => c.path === '/supply-plus/cold-chain/c1/status');
    expect(JSON.parse(String(flag?.options?.body))).toEqual({ status: 'EXCURSION' });
    mounted.unmount();
  });
});
