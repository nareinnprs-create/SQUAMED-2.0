import { describe, expect, it } from 'vitest';
import { VendorDepthWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/vendor-depth/vendors' && method === 'GET') {
    return [
      {
        id: 'v1',
        vendorName: 'MedSupply India',
        gstin: '29ABCDE1234F1Z5',
        drugLicenceNo: 'KA-B-1234',
        email: 'orders@medsupply.example',
        status: 'PENDING',
        approvedBy: null,
        approvedAt: null,
      },
    ];
  }
  if (path === '/vendor-depth/vendors' && method === 'POST') return { id: 'v2' };
  if (path === '/vendor-depth/vendors/v1/status' && method === 'PATCH') return { id: 'v1', status: 'APPROVED' };
  if (path === '/vendor-depth/gem-tenders' && method === 'GET') {
    return [
      {
        id: 't1',
        gemRef: 'GeM/2026/B/001',
        title: 'ICU consumables annual rate contract',
        category: 'Medical consumables',
        estimatedValueInr: 2500000,
        closingDate: '2026-12-31',
        status: 'DRAFT',
        awardedVendor: null,
      },
    ];
  }
  if (path === '/vendor-depth/purchase-orders' && method === 'GET') return [];
  if (path === '/vendor-depth/grns' && method === 'GET') return [];
  if (path === '/vendor-depth/returns' && method === 'GET') return [];
  if (path === '/vendor-depth/itc-claims' && method === 'GET') return [];
  if (path === '/vendor-depth/expiry-alerts' && method === 'GET') return [];
  if (path === '/vendor-depth/forecasts' && method === 'GET') return [];
  if (path === '/vendor-depth/cold-chain' && method === 'GET') {
    return [
      {
        id: 'c1',
        location: 'Pharmacy cold room',
        minTempC: 2.1,
        maxTempC: 9.4,
        actionTaken: null,
        status: 'OPEN',
        resolvedBy: null,
        resolvedAt: null,
      },
    ];
  }
  if (path === '/vendor-depth/summary') {
    return {
      pendingVendors: 1,
      publishedTenders: 0,
      pendingPurchaseOrders: 0,
      pendingGrns: 0,
      pendingReturns: 0,
      pendingItcClaims: 0,
      openExpiryAlerts: 0,
      generatedForecasts: 0,
      openColdChain: 1,
    };
  }
  return {};
}

describe('VendorDepthWorkspace', () => {
  it('renders summary, vendors, tenders and cold chain excursions', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<VendorDepthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Vendor Portal & Supply Depth')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending vendors')).toBe(true);
    expect(textIncludes(mounted.container, 'Open cold chain')).toBe(true);
    expect(textIncludes(mounted.container, 'MedSupply India')).toBe(true);
    await clickButton(mounted.container, 'GeM tenders');
    await flush();
    expect(textIncludes(mounted.container, 'ICU consumables annual rate contract')).toBe(true);
    await clickButton(mounted.container, 'Cold chain');
    await flush();
    expect(textIncludes(mounted.container, 'Pharmacy cold room')).toBe(true);
    mounted.unmount();
  });

  it('registers a vendor', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<VendorDepthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Vendor name', 'Apex Surgicals');
    await typeInto(mounted.container, 'GSTIN', '27AAECA1234B1Z9');
    await typeInto(mounted.container, 'Drug licence no', 'MH-B-5678');
    await typeInto(mounted.container, 'Vendor email', 'sales@apex.example');
    await clickButton(mounted.container, 'Create vendor');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/vendor-depth/vendors' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      vendorName: 'Apex Surgicals',
      gstin: '27AAECA1234B1Z9',
      drugLicenceNo: 'MH-B-5678',
      email: 'sales@apex.example',
    });
    mounted.unmount();
  });

  it('approves a vendor with an approver id', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<VendorDepthWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Approver user ID', '11111111-1111-1111-1111-111111111111');
    await clickButton(mounted.container, 'Approve');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/vendor-depth/vendors/v1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({
      status: 'APPROVED',
      approvedBy: '11111111-1111-1111-1111-111111111111',
    });
    mounted.unmount();
  });
});
