import { act } from 'react';
import { describe, expect, it } from 'vitest';
import { NursingWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function visibleDialog(): HTMLElement {
  const dialog = Array.from(document.querySelectorAll<HTMLElement>('[role="dialog"]')).find(
    (element) => (element.parentElement as HTMLElement | null)?.style.display !== 'none',
  );
  if (!dialog) throw new Error('No visible dialog');
  return dialog;
}

const mar = [
  {
    id: 'm1',
    patientId: 'p1',
    admissionId: null,
    medicationName: 'Amoxicillin',
    dose: '500 mg',
    route: 'oral',
    scheduledAt: '2026-12-04T10:00:00Z',
    administeredAt: null,
    status: 'scheduled',
    drugCode: 'DRUG-AMOX-500',
    isPrn: false,
    highAlert: false,
  },
];

function fixtures(path: string): unknown {
  if (path === '/nursing/mar') return mar;
  if (path === '/nursing/vitals') return [];
  if (path === '/nursing/handovers') return [];
  if (path === '/nursing/assessments') return [];
  if (path === '/nursing/careplans') return [];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MQ-0001' };
  return {};
}

describe('NursingWorkspace', () => {
  it('shows the medication round with the scheduled dose', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<NursingWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Amoxicillin')).toBe(true);
    expect(textIncludes(mounted.container, 'scheduled')).toBe(true);
    mounted.unmount();
  });

  it('administers with both barcodes and the safety check', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<NursingWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Administer');
    await typeInto(document.body, 'Scan patient wristband (MRN)', 'MQ-0001');
    await typeInto(document.body, 'Scan medicine barcode', 'DRUG-AMOX-500');
    await clickButton(document.body, 'Confirm administration');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/nursing/mar/m1/administer');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({
      patientBarcode: 'MQ-0001',
      drugBarcode: 'DRUG-AMOX-500',
    });
    mounted.unmount();
  });

  it('schedules eMAR from an active prescription and admission', async () => {
    const fixture = fixtureApi((path, options) => {
      const method = (options?.method ?? 'GET').toUpperCase();
      if (path === '/patient360/p1') {
        return {
          encounters: [
            {
              prescriptions: [
                { id: 'rx1', drugName: 'Amoxicillin', dose: '500 mg', frequencyCode: 'TID', status: 'prescribed' },
              ],
            },
          ],
        };
      }
      if (path.startsWith('/patients?')) return [{ id: 'p1', mrn: 'MQ-0001', firstName: 'Asha', lastName: 'Rao' }];
      if (path.startsWith('/admissions?')) return [{ id: 'adm1' }];
      if (path === '/nursing/mar/schedule' && method === 'POST') {
        return [{ id: 'm2', patientId: 'p1', medicationName: 'Amoxicillin', status: 'scheduled' }];
      }
      return fixtures(path);
    });
    const mounted = mount(<NursingWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Schedule eMAR from prescription');
    const dialog = visibleDialog();
    await typeInto(dialog, 'Patient for eMAR schedule', 'Asha');
    await clickButton(dialog, 'Search');
    await flush();
    const option = Array.from(dialog.querySelectorAll('button')).find((entry) => entry.textContent?.includes('Asha Rao'));
    await act(async () => {
      option?.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));
    });
    await flush();
    await flush();

    expect(textIncludes(dialog, 'Amoxicillin')).toBe(true);
    await clickButton(dialog, 'Schedule eMAR');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/nursing/mar/schedule');
    expect(call?.options?.method).toBe('POST');
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      prescriptionId: 'rx1',
      admissionId: 'adm1',
      doses: 1,
    });
    expect(textIncludes(mounted.container, 'eMAR scheduled (1 dose)')).toBe(true);
    mounted.unmount();
  });
});
