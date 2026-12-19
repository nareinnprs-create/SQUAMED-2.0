import { describe, expect, it } from 'vitest';
import { EmergencyWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function visibleDialog(): HTMLElement {
  const dialog = Array.from(document.querySelectorAll<HTMLElement>('[role="dialog"]')).find(
    (element) => (element.parentElement as HTMLElement | null)?.style.display !== 'none',
  );
  if (!dialog) throw new Error('No visible dialog');
  return dialog;
}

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

  it('creates a bay and frees an occupied bay', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/ops/ed/bays' && options?.method === 'POST') return { id: 'b2', code: 'B2', name: 'Bay 2', type: 'acute', status: 'AVAILABLE' };
      if (path === '/ops/ed/bays/b1/free') return { id: 'b1', code: 'B1', name: 'Bay 1', type: 'acute', status: 'AVAILABLE' };
      if (path === '/ops/ed/bays') {
        return [{ id: 'b1', code: 'B1', name: 'Bay 1', type: 'acute', status: 'OCCUPIED' }];
      }
      return fixtures(path);
    });
    const mounted = mount(<EmergencyWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Free');
    await flush();
    expect(fixture.calls.some((call) => call.path === '/ops/ed/bays/b1/free' && call.options?.method === 'POST')).toBe(true);

    await clickButton(mounted.container, 'Add bay');
    await typeInto(document.body, 'Bay code', 'B2');
    await typeInto(document.body, 'Bay name', 'Bay 2');
    await clickButton(document.body, 'Save bay');
    await flush();
    const create = fixture.calls.find((call) => call.path === '/ops/ed/bays' && call.options?.method === 'POST');
    expect(JSON.parse(String(create?.options?.body))).toEqual({ code: 'B2', name: 'Bay 2', type: 'acute' });
    mounted.unmount();
  });

  it('captures EMS handover details on arrival registration', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path.startsWith('/patients?')) return [{ id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'M-1' }];
      if (path === '/emergency/registrations' && options?.method === 'POST') return {};
      return fixtures(path);
    });
    const mounted = mount(<EmergencyWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Register arrival');
    const arrivalDialog = visibleDialog();
    await typeInto(arrivalDialog, 'Patient search', 'Asha');
    await clickButton(arrivalDialog, 'Search');
    await flush();
    await clickButton(arrivalDialog, 'Asha Rao · M-1');
    await chooseOption(arrivalDialog, 'Arrival mode', 'ambulance');
    await typeInto(arrivalDialog, 'EMS agency', 'Hamad EMS');
    await typeInto(arrivalDialog, 'EMS unit / call sign', 'A-12');
    await typeInto(arrivalDialog, 'Presenting complaint', 'Chest pain');
    await clickButton(arrivalDialog, 'Register');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/emergency/registrations' && entry.options?.method === 'POST');
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: 'p1',
      arrivalMode: 'ambulance',
      emsAgency: 'Hamad EMS',
      emsUnit: 'A-12',
    });
    mounted.unmount();
  });

  it('updates MLC / police intimation on a registration', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/emergency/registrations/r1/mlc' && options?.method === 'PATCH') return {};
      return fixtures(path);
    });
    const mounted = mount(<EmergencyWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'MLC');
    const mlcDialog = visibleDialog();
    await typeInto(mlcDialog, 'MLC / police notes', 'Brought by police, station 4');
    await clickButton(mlcDialog, 'Save');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/emergency/registrations/r1/mlc');
    expect(call?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ mlcNotes: 'Brought by police, station 4' });
    mounted.unmount();
  });
});
