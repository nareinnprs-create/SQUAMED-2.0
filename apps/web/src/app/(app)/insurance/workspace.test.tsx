import { act } from 'react';
import { describe, expect, it } from 'vitest';
import { InsuranceWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/insurance/payers') return [{ id: 'pay1', code: 'QIC', name: 'Qatar Insurance Company', payerType: 'CORPORATE' }];
  if (path === '/insurance/policies' && method === 'GET') {
    return [{ id: 'pol1', patientId: 'p1', payerId: 'pay1', policyNumber: 'POL-1', coverageLimit: 10000, remainingCoverage: 10000, status: 'ACTIVE' }];
  }
  if (path === '/insurance/preauth') {
    return [{ id: 'pre1', policyId: 'pol1', patientId: 'p1', requestedAmount: 5000, status: 'REQUESTED' }];
  }
  if (path === '/claims' && method === 'GET') {
    return [{ id: 'claim1', claimNumber: 'CLM-1', status: 'ASSEMBLED', totalAmount: 1000, denialRisk: 20 }];
  }
  if (path === '/billing/packages') {
    return [
      { code: 'PMJAY-HBP-MED-01', name: 'PM-JAY HBP: Medical management', scheme: 'PMJAY', versions: [{ packageVersion: 1, priceInr: 4500 }] },
      { code: 'CGHS-OPD-CONSULT', name: 'CGHS OPD', scheme: 'CGHS', versions: [{ packageVersion: 1, priceInr: 500 }] },
    ];
  }
  if (path === '/billing/invoices') {
    return [{ id: 'inv1', patientId: 'p1', invoiceNumber: 'INV-1', totalInr: 1000, amountDueInr: 1000, status: 'unpaid' }];
  }
  if (path.startsWith('/patients?')) return [{ id: 'p1', mrn: 'MRN1', firstName: 'Test', lastName: 'Patient' }];
  if (path.startsWith('/encounters/patient-context/')) return { patientId: 'p1', openEncounterId: null };
  if (path === '/insurance/policies' && method === 'POST') return { id: 'pol2' };
  if (path === '/insurance/preauth/pre1/decide') return { id: 'pre1', status: 'REJECTED' };
  if (path === '/claims/assemble') return { id: 'claim2', status: 'ASSEMBLED' };
  if (path.startsWith('/claims/denial-risk')) return { score: 45, band: 'medium', reasons: ['No ICD codes'] };
  if (path === '/claims/claim1/status') return { id: 'claim1', status: 'REJECTED' };
  if (path === '/claims/claim1/appeal') return { id: 'claim1', status: 'SUBMITTED' };
  if (path === '/claims/claim1/submit') return { id: 'claim1', status: 'SUBMITTED' };
  if (path === '/nhcx/claims/claim1/bundle') return { bundleType: 'claim', version: '1.0', claim: { claimNumber: 'CLM-1' } };
  return {};
}

describe('InsuranceWorkspace', () => {
  it('shows the payer register', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<InsuranceWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Qatar Insurance Company')).toBe(true);
    mounted.unmount();
  });

  it('uses selectable patient/payer/policy/invoice pickers and runs preauth, claim, NHCX and scheme flows', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<InsuranceWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Find patient', 'Test');
    await clickButton(mounted.container, 'Search patient');
    await flush();
    const patientButton = Array.from(mounted.container.querySelectorAll('button')).find((entry) => entry.textContent?.includes('Test Patient'));
    await act(async () => {
      patientButton?.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));
    });
    await chooseOption(mounted.container, 'Payer', 'pay1');
    await typeInto(mounted.container, 'Policy number', 'POL-2');
    await typeInto(mounted.container, 'Cover limit (₹)', '100000');
    await clickButton(mounted.container, 'Add policy');
    await flush();
    const policyCall = fixture.calls.find((call) => call.path === '/insurance/policies' && call.options?.method === 'POST');
    expect(JSON.parse(String(policyCall?.options?.body))).toMatchObject({ patientId: 'p1', payerId: 'pay1', policyNumber: 'POL-2' });

    await chooseOption(mounted.container, 'Pre-authorisation', 'pre1');
    await chooseOption(mounted.container, 'Decision', 'REJECTED');
    await typeInto(mounted.container, 'Decision reason', 'missing documents');
    await clickButton(mounted.container, 'Record decision');
    await flush();
    const decisionCall = fixture.calls.find((call) => call.path === '/insurance/preauth/pre1/decide' && call.options?.method === 'POST');
    expect(JSON.parse(String(decisionCall?.options?.body))).toMatchObject({ status: 'REJECTED', reason: 'missing documents' });

    await chooseOption(mounted.container, 'Claim policy', 'pol1');
    await flush();
    await chooseOption(mounted.container, 'Invoice', 'inv1');
    await clickButton(mounted.container, 'Assemble claim');
    await flush();
    const assembleCall = fixture.calls.find((call) => call.path === '/claims/assemble' && call.options?.method === 'POST');
    expect(JSON.parse(String(assembleCall?.options?.body))).toMatchObject({ policyId: 'pol1', invoiceId: 'inv1' });
    await clickButton(mounted.container, 'Check denial risk');
    await flush();
    expect(textIncludes(mounted.container, 'Denial risk 45/100')).toBe(true);

    await chooseOption(mounted.container, 'Claim', 'claim1');
    await chooseOption(mounted.container, 'New status', 'REJECTED');
    await typeInto(mounted.container, 'Denial code', 'PAY-01');
    await typeInto(mounted.container, 'Denial reason', 'missing pre-auth');
    await clickButton(mounted.container, 'Record claim status');
    await flush();
    const statusCall = fixture.calls.find((call) => call.path === '/claims/claim1/status' && call.options?.method === 'POST');
    expect(JSON.parse(String(statusCall?.options?.body))).toMatchObject({ status: 'REJECTED', denialCode: 'PAY-01', denialReason: 'missing pre-auth' });

    await typeInto(mounted.container, 'Appeal / rework note', 'Resubmitting with pre-auth');
    await clickButton(mounted.container, 'Appeal / rework claim');
    await flush();
    const appealCall = fixture.calls.find((call) => call.path === '/claims/claim1/appeal' && call.options?.method === 'POST');
    expect(JSON.parse(String(appealCall?.options?.body))).toEqual({ note: 'Resubmitting with pre-auth' });

    await clickButton(mounted.container, 'Submit claim');
    await flush();
    expect(fixture.calls.some((call) => call.path === '/claims/claim1/submit' && call.options?.method === 'POST')).toBe(true);

    await clickButton(mounted.container, 'Load NHCX bundle');
    await flush();
    expect(fixture.calls.some((call) => call.path === '/nhcx/claims/claim1/bundle')).toBe(true);
    expect(textIncludes(mounted.container, '"bundleType": "claim"')).toBe(true);

    await chooseOption(mounted.container, 'Scheme', 'PMJAY');
    await chooseOption(mounted.container, 'Package', 'PMJAY-HBP-MED-01');
    expect(textIncludes(mounted.container, '₹4,500.00')).toBe(true);

    mounted.unmount();
  }, 20000);

  it('loads and submits an assembled admission claim packet', async () => {
    const fixture = fixtureApi((path, options) => {
      const method = (options?.method ?? 'GET').toUpperCase();
      if (path === '/insurance/admissions') {
        return [{ id: 'a1', patientId: 'p1', patientName: 'Asha Rao', admissionType: 'IPD', status: 'admitted' }];
      }
      if (path === '/admissions/a1/claim-packet' && method === 'GET') {
        return { packetNumber: 'PKT-9', status: 'ASSEMBLED', insurerShare: 800, patientShare: 200 };
      }
      if (path === '/admissions/a1/claim-packet/submit' && method === 'POST') {
        return { packetNumber: 'PKT-9', status: 'SUBMITTED', insurerShare: 800, patientShare: 200, submittedAt: '2026-12-28T10:00:00Z' };
      }
      if (path === '/insurance/payers') return [];
      if (path === '/claims') return [];
      if (path === '/billing/invoices') return [];
      if (path === '/billing/packages') return [];
      if (path === '/insurance/policies') return [];
      if (path === '/insurance/preauth') return [];
      return {};
    });
    const mounted = mount(<InsuranceWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await chooseOption(mounted.container, 'Claim admission', 'a1');
    await clickButton(mounted.container, 'Load admission claim packet');
    await flush();
    expect(textIncludes(mounted.container, 'PKT-9')).toBe(true);

    await clickButton(mounted.container, 'Submit admission claim packet');
    await flush();
    const submit = fixture.calls.find((call) => call.path === '/admissions/a1/claim-packet/submit');
    expect(submit?.options?.method).toBe('POST');
    expect(textIncludes(mounted.container, 'Submitted')).toBe(true);
    mounted.unmount();
  });
});
