import { describe, expect, it } from 'vitest';
import { HrPayrollWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/hr-payroll/payroll-runs' && method === 'GET') {
    return [
      {
        id: 'run1',
        periodMonth: '2026-03',
        totalGrossInr: 1250000,
        totalPfInr: 60000,
        totalEsiInr: 12000,
        totalPtInr: 5000,
        totalTdsInr: 90000,
        totalGratuityInr: 25000,
        totalBonusInr: 10000,
        status: 'DRAFT',
        approvedBy: null,
        approvedAt: null,
        paidAt: null,
      },
    ];
  }
  if (path === '/hr-payroll/payroll-runs' && method === 'POST') return { id: 'run2' };
  if (path.startsWith('/hr-payroll/payroll-runs/') && method === 'PATCH') return { id: 'run1', status: 'APPROVED' };
  if (path === '/hr-payroll/payslips') {
    return [
      {
        id: 'ps1',
        payrollRunId: 'run1',
        staffName: 'Dr Asha Rao',
        grossInr: 180000,
        pfInr: 12000,
        esiInr: 0,
        ptInr: 200,
        tdsInr: 15000,
        netInr: 152800,
        status: 'COMPUTED',
      },
    ];
  }
  if (path === '/hr-payroll/biometric-devices') return [];
  if (path === '/hr-payroll/attendance') return [];
  if (path === '/hr-payroll/credentials') {
    return [
      {
        id: 'cred1',
        staffName: 'Dr Asha Rao',
        councilRegNo: 'MCI-12345',
        specialty: 'Cardiology',
        privileges: 'Cath lab',
        validUntil: '2027-01-01',
        status: 'PENDING',
        verifiedBy: null,
        verifiedAt: null,
      },
    ];
  }
  if (path === '/hr-payroll/visiting-consultants') return [];
  if (path === '/hr-payroll/openings') return [];
  if (path === '/hr-payroll/applications') return [];
  if (path === '/hr-payroll/training') return [];
  if (path === '/hr-payroll/summary') {
    return {
      payrollRuns: 1,
      paidPayrollRuns: 0,
      totalGrossInr: 1250000,
      payslips: 1,
      activeBiometricDevices: 2,
      presentAttendance: 5,
      pendingCredentials: 1,
      activeConsultants: 1,
      openOpenings: 1,
      activeApplications: 1,
      pendingTraining: 1,
    };
  }
  return {};
}

describe('HrPayrollWorkspace', () => {
  it('renders summary, payroll runs and credentials', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<HrPayrollWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'HR Payroll & Workforce')).toBe(true);
    expect(textIncludes(mounted.container, 'Total gross (INR)')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending credentials')).toBe(true);
    expect(textIncludes(mounted.container, '2026-03')).toBe(true);
    await clickButton(mounted.container, 'Credentials');
    await flush();
    expect(textIncludes(mounted.container, 'MCI-12345')).toBe(true);
    await clickButton(mounted.container, 'Payslips');
    await flush();
    expect(textIncludes(mounted.container, 'Dr Asha Rao')).toBe(true);
    mounted.unmount();
  });

  it('creates a payroll run', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<HrPayrollWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Payroll period', '2026-04');
    await typeInto(mounted.container, 'Total gross (INR)', '1300000');
    await typeInto(mounted.container, 'Total PF (INR)', '65000');
    await clickButton(mounted.container, 'Create payroll run');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/hr-payroll/payroll-runs' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      periodMonth: '2026-04',
      totalGrossInr: 1300000,
      totalPfInr: 65000,
    });
    mounted.unmount();
  });

  it('approves a payroll run with an approver', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<HrPayrollWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Approver ID', '22222222-2222-2222-2222-222222222222');
    await clickButton(mounted.container, 'Approve');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/hr-payroll/payroll-runs/run1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      status: 'APPROVED',
      approvedBy: '22222222-2222-2222-2222-222222222222',
    });
    mounted.unmount();
  });
});
