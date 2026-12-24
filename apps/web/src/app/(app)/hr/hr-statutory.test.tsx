import { describe, expect, it } from 'vitest';
import { HrIndiaStatutoryPayrollPanel } from './HrIndiaStatutoryPayrollPanel';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

async function settle() {
  await flush();
  await flush();
  await flush();
  await flush();
}

describe('HrIndiaStatutoryPayrollPanel', () => {
  it('calculates statutory payroll, generates returns and marks a return filed', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/hr/statutory/payroll' && (!options?.method || options.method === 'GET')) {
        return [
          {
            id: 'run1',
            employeeName: 'Asha Rao',
            periodMonth: 11,
            periodYear: 2026,
            grossInr: '50000.00',
            pfEmployeeInr: '6000.00',
            pfEmployerInr: '6000.00',
            esiEmployeeInr: '0.00',
            esiEmployerInr: '0.00',
            ptInr: '200.00',
            tdsInr: '0.00',
            gratuityProvisionInr: '2405.00',
            netPayInr: '43800.00',
            status: 'DRAFT',
          },
        ];
      }
      if (path === '/hr/statutory/payroll/calculate') {
        return {
          id: 'run2',
          employeeName: 'Asha Rao',
          periodMonth: 12,
          periodYear: 2026,
          grossInr: '19000.00',
          pfWagesInr: '17000.00',
          pfEmployeeInr: '2040.00',
          pfEmployerInr: '2040.00',
          esiEmployeeInr: '142.50',
          esiEmployerInr: '332.50',
          ptInr: '200.00',
          tdsInr: '0.00',
          gratuityProvisionInr: '817.70',
          bonusInr: '0.00',
          netPayInr: '16617.50',
          status: 'DRAFT',
        };
      }
      if (path === '/hr/statutory/returns' && (!options?.method || options.method === 'GET')) {
        return [
          {
            id: 'ret1',
            returnType: 'PF',
            periodMonth: 11,
            periodYear: 2026,
            employeeCount: 1,
            totalEmployeeInr: '6000.00',
            totalEmployerInr: '6000.00',
            totalTaxInr: '0.00',
            status: 'GENERATED',
            fileReference: null,
          },
        ];
      }
      if (path === '/hr/statutory/returns/generate') {
        return { id: 'ret2', returnType: 'TDS', periodMonth: 12, periodYear: 2026, status: 'GENERATED' };
      }
      if (path.startsWith('/hr/statutory/returns/') && path.endsWith('/file')) {
        return { id: 'ret1', returnType: 'PF', periodMonth: 11, periodYear: 2026, status: 'FILED', fileReference: 'ACK-123' };
      }
      if (path.endsWith('/finalize')) {
        return { id: 'run1', status: 'FINALIZED' };
      }
      return [];
    });

    const mounted = mount(<HrIndiaStatutoryPayrollPanel apiFetch={fixture.apiFetch} employees={[{ id: 'e1', name: 'Asha Rao', code: 'E-001' }]} />);
    await settle();
    expect(textIncludes(mounted.container, 'India statutory payroll calculator')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'No statutory returns generated yet.')).toBe(false);

    await chooseOption(mounted.container, 'Employee (optional)', 'e1');
    await typeInto(mounted.container, 'Period month', '12');
    await typeInto(mounted.container, 'Period year', '2026');
    await typeInto(mounted.container, 'Basic (INR)', '15000');
    await typeInto(mounted.container, 'DA (INR)', '2000');
    await typeInto(mounted.container, 'HRA (INR)', '2000');
    await chooseOption(mounted.container, 'PT state', 'KARNATAKA');
    await clickButton(mounted.container, 'Calculate payroll');
    await settle();

    const calcCall = fixture.calls.find((call) => call.path === '/hr/statutory/payroll/calculate');
    expect(calcCall).toBeTruthy();
    const calcBody = JSON.parse(String(calcCall?.options?.body));
    expect(calcBody).toMatchObject({
      periodMonth: 12,
      periodYear: 2026,
      employeeId: 'e1',
      employeeName: 'Asha Rao',
      basicInr: 15000,
      daInr: 2000,
      hraInr: 2000,
      pfApplicable: true,
      esiApplicable: true,
      ptState: 'KARNATAKA',
      regime: 'NEW',
    });
    expect(textIncludes(mounted.container, 'Net pay: 16617.50')).toBe(true);
    expect(textIncludes(mounted.container, 'Gratuity provision: 817.70')).toBe(true);

    await chooseOption(mounted.container, 'Return type', 'TDS');
    await typeInto(mounted.container, 'Return month', '12');
    await typeInto(mounted.container, 'Return year', '2026');
    await clickButton(mounted.container, 'Generate return');
    await settle();
    const generateCall = fixture.calls.find((call) => call.path === '/hr/statutory/returns/generate');
    expect(generateCall).toBeTruthy();
    expect(JSON.parse(String(generateCall?.options?.body))).toEqual({ returnType: 'TDS', periodMonth: 12, periodYear: 2026 });

    await typeInto(mounted.container, 'Filing reference', 'ACK-123');
    await clickButton(mounted.container, 'Mark filed');
    await settle();
    const fileCall = fixture.calls.find((call) => call.path === '/hr/statutory/returns/ret1/file');
    expect(fileCall).toBeTruthy();
    expect(fileCall?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(fileCall?.options?.body))).toEqual({ fileReference: 'ACK-123' });

    mounted.unmount();
  });
});
