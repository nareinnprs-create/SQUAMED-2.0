import { describe, expect, it } from 'vitest';
import { PaediatricsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

const visit = {
  id: 'v1',
  patientId: 'c1',
  visitDate: '2026-12-18',
  ageMonths: 24,
  weightKg: 11.5,
  heightCm: 86,
  headCircumferenceCm: 48,
  bmi: 15.5,
  weightForAgePercentile: 35,
  heightForAgePercentile: 42,
  bmiPercentile: 40,
  growthStatus: 'normal',
  immunisationSummary: '2 of 34 doses administered, 5 overdue',
  chiefComplaint: 'Fever and cough',
  diagnosis: 'Acute upper respiratory tract infection',
  treatmentPlan: 'Paracetamol PRN',
};

const vaccine = {
  id: 'i1',
  patientId: 'c1',
  vaccineCode: 'MR',
  vaccineName: 'Measles-rubella',
  scheduleType: 'IAP',
  doseNumber: 1,
  dueDate: '2026-09-01',
  administeredDate: null,
  batchNumber: null,
  site: null,
  route: null,
  status: 'overdue',
};

function fixtures(path: string): unknown {
  if (path === '/paediatrics/opd-visits') return [visit];
  if (path === '/paediatrics/immunisation') return [vaccine];
  if (path === '/paediatrics/admissions') return [];
  if (path === '/paediatrics/newborn-followups') return [];
  if (path.startsWith('/patients/')) return { id: 'c1', firstName: 'Aarav', lastName: 'Sharma', mrn: 'MQ-0002' };
  if (path.startsWith('/patients?')) return [];
  return {};
}

describe('PaediatricsWorkspace', () => {
  it('shows the paediatric visit with growth and immunisation summary', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PaediatricsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Aarav Sharma')).toBe(true);
    expect(textIncludes(mounted.container, 'Acute upper respiratory tract infection')).toBe(true);
    expect(textIncludes(mounted.container, '2 of 34 doses administered, 5 overdue')).toBe(true);
    mounted.unmount();
  });

  it('administers an overdue vaccine through the API', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PaediatricsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Immunisation');
    await flush();
    expect(textIncludes(mounted.container, 'overdue')).toBe(true);
    await clickButton(mounted.container, 'Administer');
    await flush();
    await clickButton(document.body, 'Save administration');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/paediatrics/immunisation/i1/administer');
    expect(call?.options?.method).toBe('POST');
    mounted.unmount();
  });
});
