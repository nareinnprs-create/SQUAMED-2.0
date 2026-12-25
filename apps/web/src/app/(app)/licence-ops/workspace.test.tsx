import { describe, expect, it } from 'vitest';
import { LicenceOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/licence-ops/summary') {
    return {
      validLicences: 4,
      expiringLicences: 1,
      expiredLicences: 1,
      openInspections: 2,
      openActionsLow: 1,
      openActionsMedium: 2,
      openActionsHigh: 1,
      openActionsCritical: 0,
      expiredEvidence: 1,
    };
  }
  if (path === '/licence-ops/licences' && method === 'GET') {
    return [
      {
        id: 'l1',
        hospitalId: 'h1',
        licenceType: 'CLINICAL_ESTABLISHMENT',
        licenceNumber: 'CE-2026-001',
        issuingAuthority: 'State Health Authority',
        validFrom: '2026-01-01',
        validUntil: '2027-03-31',
        status: 'VALID',
      },
    ];
  }
  if (path === '/licence-ops/licences' && method === 'POST') {
    return {
      id: 'l2',
      hospitalId: 'h1',
      licenceType: 'FIRE',
      licenceNumber: 'FIRE-2026-014',
      issuingAuthority: 'State Fire Services',
      status: 'VALID',
    };
  }
  if (path === '/licence-ops/licences/l1/verify' && method === 'PATCH') {
    return { id: 'l1', status: 'EXPIRING' };
  }
  if (path === '/licence-ops/inspections' && method === 'GET') {
    return [
      {
        id: 'i1',
        hospitalId: 'h1',
        inspectionType: 'NABH',
        scheduledDate: '2026-12-20',
        inspectorName: 'Dr Rao',
        status: 'SCHEDULED',
      },
    ];
  }
  if (path === '/licence-ops/actions' && method === 'GET') {
    return [
      {
        id: 'a1',
        hospitalId: 'h1',
        inspectionId: 'i1',
        finding: 'Fire exit signage missing',
        severity: 'HIGH',
        status: 'OPEN',
      },
    ];
  }
  if (path === '/licence-ops/evidence' && method === 'GET') {
    return [
      {
        id: 'e1',
        hospitalId: 'h1',
        evidenceType: 'Fire NOC',
        title: 'Fire NOC 2026',
        status: 'VALID',
        validUntil: '2027-01-31',
      },
    ];
  }
  return {};
}

describe('LicenceOpsWorkspace', () => {
  it('renders summary and licences, creates a licence and verifies one', async () => {
    const api = fixtureApi(fixtures);
    const mounted = mount(<LicenceOpsWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Valid licences')).toBe(true);
    expect(textIncludes(mounted.container, 'Open actions')).toBe(true);
    expect(textIncludes(mounted.container, 'CE-2026-001')).toBe(true);
    expect(textIncludes(mounted.container, 'State Health Authority')).toBe(true);

    await clickButton(mounted.container, 'New licence');
    await flush();
    await typeInto(document.body, 'Licence number', 'FIRE-2026-014');
    await typeInto(document.body, 'Issuing authority', 'State Fire Services');
    await clickButton(document.body, 'Save licence');
    await flush();
    await flush();

    const createCall = api.calls.find(
      (entry) => entry.path === '/licence-ops/licences' && entry.options?.method === 'POST',
    );
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      licenceType: 'CLINICAL_ESTABLISHMENT',
      licenceNumber: 'FIRE-2026-014',
      issuingAuthority: 'State Fire Services',
    });
    expect(textIncludes(mounted.container, 'Licence recorded')).toBe(true);

    await clickButton(mounted.container, 'Verify');
    await flush();
    const verifyCall = api.calls.find(
      (entry) => entry.path === '/licence-ops/licences/l1/verify' && entry.options?.method === 'PATCH',
    );
    expect(verifyCall).toBeTruthy();

    await clickButton(mounted.container, 'Inspections');
    await flush();
    expect(textIncludes(mounted.container, 'Dr Rao')).toBe(true);
    await clickButton(mounted.container, 'Corrective actions');
    await flush();
    expect(textIncludes(mounted.container, 'Fire exit signage missing')).toBe(true);
    await clickButton(mounted.container, 'Evidence');
    await flush();
    expect(textIncludes(mounted.container, 'Fire NOC 2026')).toBe(true);

    mounted.unmount();
  }, 20000);
});
