import { describe, expect, it } from 'vitest';
import { ProgramOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const immunization = {
  id: 'im1',
  patientId: '11111111-1111-4111-8111-111111111111',
  vaccineCode: 'BCG',
  vaccineName: 'BCG',
  doseNumber: 1,
  administeredDate: null,
  batchNumber: null,
  administeredBy: null,
  nextDueDate: '2026-12-30',
  status: 'DUE',
  notes: null,
};

function fixtures(path: string): unknown {
  if (path === '/program-ops/summary') {
    return {
      immunizationsDue: 1,
      openFollowupTasks: 0,
      ntepOnTreatment: 0,
      ncdHighRisk: 0,
      teleManasOpen: 0,
      sickleThalUnstable: 0,
    };
  }
  if (path === '/program-ops/immunizations') return [immunization];
  if (path === '/program-ops/followups') return [];
  if (path === '/program-ops/ntep') return [];
  if (path === '/program-ops/ncd') return [];
  if (path === '/program-ops/tele-manas') return [];
  if (path === '/program-ops/sickle-thal') return [];
  return {};
}

describe('ProgramOpsWorkspace', () => {
  it('renders summary cards and seeded immunization records', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ProgramOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Immunizations due')).toBe(true);
    expect(textIncludes(mounted.container, 'Open follow-up tasks')).toBe(true);
    expect(textIncludes(mounted.container, 'Tele-MANAS referrals open')).toBe(true);
    expect(textIncludes(mounted.container, 'Sickle/Thal unstable')).toBe(true);
    expect(textIncludes(mounted.container, 'BCG')).toBe(true);
    expect(textIncludes(mounted.container, 'DUE')).toBe(true);
    mounted.unmount();
  });

  it('creates an immunization record through the API', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/program-ops/immunizations' && options?.method === 'POST') {
        return { ...immunization, id: 'im2', vaccineCode: 'OPV', vaccineName: 'Polio' };
      }
      return fixtures(path);
    });
    const mounted = mount(<ProgramOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Patient ID', '22222222-2222-4222-8222-222222222222');
    await typeInto(mounted.container, 'Vaccine code', 'OPV');
    await typeInto(mounted.container, 'Vaccine name', 'Polio');
    await clickButton(mounted.container, 'Record immunization');
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/program-ops/immunizations' && entry.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '22222222-2222-4222-8222-222222222222',
      vaccineCode: 'OPV',
      vaccineName: 'Polio',
      doseNumber: 1,
    });
    mounted.unmount();
  });
});
