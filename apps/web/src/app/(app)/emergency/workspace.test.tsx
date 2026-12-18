import { describe, expect, it } from 'vitest';
import { EmergencyWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

const registration = {
  id: 'r1',
  patientId: 'p1',
  arrivalMode: 'walk_in',
  arrivalAt: '2026-12-04T09:00:00Z',
  presentingComplaint: 'Chest pain',
  status: 'registered',
  triageEsi: null,
  priority: 'routine',
  admittedAdmissionId: null,
};

function fixtures(path: string): unknown {
  if (path === '/ops/ed/dashboard') {
    return { waiting: 1, inTreatment: 0, resus: 0, admitted: 0, discharged: 2, byTriage: {} };
  }
  if (path === '/emergency/registrations') return [registration];
  if (path === '/ops/ed/encounters') return [];
  if (path === '/ops/ed/bays') return [{ id: 'b1', code: 'B1', name: 'Bay 1', type: 'acute', status: 'available' }];
  if (path === '/ops/ed/mass-casualty') return [];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'M-1' };
  if (path.startsWith('/patients?')) return [];
  return {};
}

describe('EmergencyWorkspace', () => {
  it('shows the arrivals with the patient name and complaint', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EmergencyWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Chest pain')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    mounted.unmount();
  });

  it('saves an ESI level and opens the ED encounter the board works on', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<EmergencyWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Triage');
    expect(textIncludes(document.body, 'Triage assessment')).toBe(true);

    await chooseOption(document.body, 'ESI level', '2');
    await clickButton(document.body, 'Save triage');
    await flush();

    const triage = fixture.calls.find((call) => call.path === '/emergency/registrations/r1/triage');
    expect(triage).toBeTruthy();
    expect(JSON.parse(String(triage?.options?.body)).esiLevel).toBe(2);
    expect(fixture.calls.some((call) => call.path === '/ops/ed/encounters' && call.options?.method === 'POST')).toBe(true);

    mounted.unmount();
  });

  it('treats an ACTIVE mass casualty as active so it can be stood down', async () => {
    const fixture = fixtureApi((path) => {
      if (path === '/ops/ed/mass-casualty') return [{ id: 'mc1', status: 'ACTIVE', declaredAt: '2026-12-04T09:00:00Z' }];
      if (path === '/ops/ed/mass-casualty/mc1/stand-down') return { id: 'mc1', status: 'STOOD_DOWN' };
      return fixtures(path);
    });
    const mounted = mount(<EmergencyWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Mass casualty active')).toBe(true);
    await clickButton(mounted.container, 'Stand down');
    await flush();

    expect(fixture.calls.some((call) => call.path === '/ops/ed/mass-casualty/mc1/stand-down')).toBe(true);
    mounted.unmount();
  });
});
