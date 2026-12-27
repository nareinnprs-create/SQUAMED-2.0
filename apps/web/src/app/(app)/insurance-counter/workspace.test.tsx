import { beforeEach, describe, expect, it } from 'vitest';
import { InsuranceCounterWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { useShellStore } from '@/lib/shell-store';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

beforeEach(() => {
  window.localStorage.clear();
  window.sessionStorage.clear();
  useShellStore.setState({ locale: 'en', hospitalId: null, activePatient: null, activeVisit: null });
});

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients')) {
    return [
      {
        id: '22222222-2222-2222-2222-222222222222',
        mrn: 'MRN-2002',
        firstName: 'Asha',
        lastName: 'Rao',
        phone: '9876543210',
      },
    ];
  }
  if (path === '/insurance-counter/cases' && method === 'GET') {
    return [
      {
        id: 'case-1',
        patientId: '11111111-1111-1111-1111-111111111111',
        payerCode: 'PMJAY',
        schemePackage: 'SURGERY',
        estimatedAmountInr: 45000,
        status: 'OPEN',
      },
    ];
  }
  if (path === '/insurance-counter/cases' && method === 'POST') return { id: 'case-2' };
  if (path === '/insurance-counter/checklists') {
    return [
      { id: 'doc-1', caseId: 'case-1', documentName: 'Aadhaar card', mandatory: true, status: 'PENDING' },
    ];
  }
  if (path === '/insurance-counter/preauths') {
    return [
      {
        id: 'pa-1',
        caseId: 'case-1',
        patientId: '11111111-1111-1111-1111-111111111111',
        referenceNo: 'PA-1001',
        requestedAmountInr: 40000,
        approvedAmountInr: null,
        status: 'SUBMITTED',
      },
    ];
  }
  if (path === '/insurance-counter/claims') {
    return [
      {
        id: 'cl-1',
        caseId: 'case-1',
        preauthId: 'pa-1',
        claimNo: 'CLM-2001',
        claimedInr: 42000,
        settledInr: null,
        status: 'SUBMITTED',
      },
    ];
  }
  if (path === '/insurance-counter/denials') {
    return [
      {
        id: 'dn-1',
        claimId: 'cl-1',
        denialCode: 'DEN-01',
        reason: 'Missing discharge summary',
        status: 'OPEN',
        appealNotes: null,
      },
    ];
  }
  if (path === '/insurance-counter/settlements') {
    return [
      {
        id: 'st-1',
        claimId: 'cl-1',
        settlementRef: 'SET-3001',
        settledInr: 40000,
        tdsInr: 400,
        status: 'PENDING',
      },
    ];
  }
  if (path === '/insurance-counter/summary') {
    return {
      openCases: 2,
      pendingChecklists: 3,
      pendingPreauths: 1,
      openClaims: 2,
      openDenials: 1,
      pendingSettlements: 1,
    };
  }
  return {};
}

describe('InsuranceCounterWorkspace', () => {
  it('renders summary, cases and denial details', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<InsuranceCounterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Open cases')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending settlements')).toBe(true);
    expect(textIncludes(mounted.container, 'PMJAY')).toBe(true);
    await clickButton(mounted.container, 'Denials');
    await flush();
    expect(textIncludes(mounted.container, 'Missing discharge summary')).toBe(true);
    mounted.unmount();
  });

  it('creates an insurance case', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<InsuranceCounterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await selectPickerOption(mounted.container, 'Case patient', 'Asha', 'Asha Rao');
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    await chooseOption(mounted.container, 'Payer scheme', 'CGHS');
    await typeInto(mounted.container, 'Scheme package', 'CARDIOLOGY');
    await typeInto(mounted.container, 'Estimated amount INR', '75000');
    await clickButton(mounted.container, 'Create case');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/insurance-counter/cases' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '22222222-2222-2222-2222-222222222222',
      payerCode: 'CGHS',
      schemePackage: 'CARDIOLOGY',
      estimatedAmountInr: 75000,
    });
    mounted.unmount();
  });

  it('approves a submitted preauth', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<InsuranceCounterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Preauths');
    await flush();
    await clickButton(mounted.container, 'Approve');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/insurance-counter/preauths/pa-1/status');
    expect(call?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'APPROVED', approvedAmountInr: 40000 });
    mounted.unmount();
  });
});
