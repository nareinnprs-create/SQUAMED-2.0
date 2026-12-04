import { describe, expect, it } from 'vitest';
import { NursingWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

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
});
