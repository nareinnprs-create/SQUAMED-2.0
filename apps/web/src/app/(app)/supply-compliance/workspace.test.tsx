import { describe, expect, it } from 'vitest';
import { SupplyComplianceWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/supply-compliance/summary') {
    return {
      validLicences: 1,
      expiringLicences: 1,
      expiredLicences: 0,
      openTenders: 1,
      openColdChainExcursions: 1,
      unbilledIssuedImplantsValueInr: 45000,
    };
  }
  if (path === '/supply-compliance/licences') {
    return [
      {
        id: 'l1',
        vendorName: 'Acme Medical',
        licenceType: 'DRUG_LICENCE',
        licenceNumber: 'DL-2026-001',
        issuingAuthority: 'CDSCO',
        validUntil: '2027-06-30',
        status: 'VALID',
        verifiedAt: null,
      },
    ];
  }
  if (path === '/supply-compliance/tenders') return [];
  if (path === '/supply-compliance/cold-chain') return [];
  if (path === '/supply-compliance/implants') return [];
  return {};
}

describe('SupplyComplianceWorkspace', () => {
  it('renders licences and creates and verifies a licence', async () => {
    const api = fixtureApi(fixtures);
    const mounted = mount(<SupplyComplianceWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Valid licences')).toBe(true);
    expect(textIncludes(mounted.container, 'Acme Medical')).toBe(true);
    expect(textIncludes(mounted.container, 'DL-2026-001')).toBe(true);

    await clickButton(mounted.container, 'New licence');
    await typeInto(document.body, 'Vendor name', 'Beta Pharma');
    await typeInto(document.body, 'Licence number', 'DL-2026-777');
    await typeInto(document.body, 'Valid until', '2027-03-31');
    await clickButton(document.body, 'Save licence');
    await flush();

    const createCall = api.calls.find(
      (entry) => entry.path === '/supply-compliance/licences' && entry.options?.method === 'POST',
    );
    expect(createCall).toBeTruthy();
    const body = JSON.parse(String(createCall?.options?.body));
    expect(body.vendorName).toBe('Beta Pharma');
    expect(body.licenceNumber).toBe('DL-2026-777');
    expect(body.validUntil).toBe('2027-03-31');

    await flush();
    await clickButton(mounted.container, 'Verify');
    await flush();
    const verifyCall = api.calls.find(
      (entry) => entry.path === '/supply-compliance/licences/l1/verify' && entry.options?.method === 'PATCH',
    );
    expect(verifyCall).toBeTruthy();

    mounted.unmount();
  });
});
