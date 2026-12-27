import { describe, expect, it } from 'vitest';
import { RcmWorkbenchWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients?')) {
    return [{ id: '11111111-1111-1111-1111-111111111111', mrn: 'MRN-1001', firstName: 'Asha', lastName: 'Rao' }];
  }
  if (path === '/rcm-ops/summary') {
    return {
      pendingPreauths: 2,
      submittedClaims: 3,
      deniedAmountInr: 45000,
      arOutstandingByBucket: { '0_30': 10000, '31_60': 0, '61_90': 0, '90_PLUS': 5000 },
      collectionRate: 0.85,
      arOutstandingTotalInr: 15000,
    };
  }
  if (path === '/rcm-ops/schemes') {
    return [
      {
        code: 'PM_JAY',
        name: 'Ayushman Bharat PM-JAY',
        authority: 'National Health Authority',
        packageCode: 'PMJAY-HBP-MED-01',
        packageName: 'Medical management package',
        ceilingInr: 50000,
        preauthRequired: true,
        isActive: true,
        sortOrder: 1,
      },
    ];
  }
  if (path === '/rcm-ops/preauths' && method === 'GET') {
    return [{ id: 'pa1', patientId: 'p1', schemeCode: 'PM_JAY', status: 'SUBMITTED', estimatedCostInr: 25000 }];
  }
  if (path === '/rcm-ops/preauths' && method === 'POST') return { id: 'pa2', status: 'DRAFT' };
  if (path === '/rcm-ops/claims') {
    return [{ id: 'c1', claimNumber: 'CLM-1', schemeCode: 'PM_JAY', status: 'REJECTED', claimAmountInr: 50000 }];
  }
  if (path === '/rcm-ops/appeals') return [];
  if (path === '/rcm-ops/ar') return [];
  return {};
}

describe('RcmWorkbenchWorkspace', () => {
  it('renders summary cards and scheme programmes', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RcmWorkbenchWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Ayushman Bharat PM-JAY')).toBe(true);
    expect(textIncludes(mounted.container, '₹45,000.00')).toBe(true);
    expect(textIncludes(mounted.container, '85.0%')).toBe(true);
    mounted.unmount();
  });

  it('creates a preauth request', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RcmWorkbenchWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Preauth');
    await selectPickerOption(mounted.container, 'Patient', 'Asha', 'Asha Rao');
    await chooseOption(mounted.container, 'Scheme', 'PM_JAY');
    await typeInto(mounted.container, 'Estimated cost (₹)', '25000');
    await clickButton(mounted.container, 'Create preauth');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/rcm-ops/preauths' && entry.options?.method === 'POST');
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      schemeCode: 'PM_JAY',
      estimatedCostInr: 25000,
    });
    mounted.unmount();
  });
});
