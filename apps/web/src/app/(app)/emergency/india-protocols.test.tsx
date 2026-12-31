import { describe, expect, it } from 'vitest';
import { IndiaEmergencyProtocolsPanel } from './IndiaEmergencyProtocolsPanel';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

const template = {
  code: 'SNAKE_BITE',
  name: 'Snake Bite / Envenomation',
  category: 'toxinology',
  description: 'Immobilise and give ASV early when indicated.',
  steps: [
    { step: 1, title: 'Immobilise and assess', detail: 'ABCDE and remove constrictions.', critical: true },
    { step: 2, title: 'Give anti-snake venom', detail: 'ASV 10 vials IV over 1 hour.', critical: true },
  ],
  firstLineDrugs: ['Anti-snake venom (ASV) 10 vials IV', 'Adrenaline 0.5 mg IM'],
  escalation: 'ICU for respiratory failure.',
  isActive: true,
  sortOrder: 10,
};

const application = {
  id: 'a1',
  hospitalId: 'h1',
  registrationId: 'r1',
  patientId: 'p1',
  protocolCode: 'SNAKE_BITE',
  status: 'ACTIVE',
  stepsCompleted: [1],
  appliedBy: 'u1',
  appliedAt: '2026-12-24T09:00:00Z',
  completedAt: null,
  notes: 'Bitten on right foot',
  template,
};

function fixtures(path: string) {
  if (path.startsWith('/patients?')) return [{ id: 'p1', mrn: 'M-1', firstName: 'Asha', lastName: 'Rao' }];
  if (path === '/emergency/india/protocols') return [template];
  if (path === '/emergency/india/applications') return [application];
  return {};
}

describe('IndiaEmergencyProtocolsPanel', () => {
  it('renders protocols grouped by category with steps, drugs and applications', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<IndiaEmergencyProtocolsPanel apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Toxinology')).toBe(true);
    expect(textIncludes(mounted.container, 'Snake Bite / Envenomation')).toBe(true);
    expect(textIncludes(mounted.container, 'Immobilise and assess')).toBe(true);
    expect(textIncludes(mounted.container, 'Anti-snake venom (ASV) 10 vials IV')).toBe(true);
    expect(textIncludes(mounted.container, 'ICU for respiratory failure.')).toBe(true);
    expect(textIncludes(mounted.container, 'Bitten on right foot')).toBe(true);
    expect(textIncludes(mounted.container, 'Active')).toBe(true);
    mounted.unmount();
  });

  it('applies a protocol with registration, patient and notes', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/emergency/india/protocols/SNAKE_BITE/apply' && options?.method === 'POST') return application;
      return fixtures(path);
    });
    const mounted = mount(<IndiaEmergencyProtocolsPanel apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await chooseOption(mounted.container, 'Protocol', 'SNAKE_BITE');
    await typeInto(mounted.container, 'Registration ID', 'r1');
    await selectPickerOption(mounted.container, 'Patient', 'Asha', 'Asha Rao');
    await typeInto(mounted.container, 'Application notes', 'Bitten on right foot');
    await clickButton(mounted.container, 'Apply protocol');
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/emergency/india/protocols/SNAKE_BITE/apply' && entry.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({
      registrationId: 'r1',
      patientId: 'p1',
      notes: 'Bitten on right foot',
    });
    mounted.unmount();
  });

  it('completes an active protocol application', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/emergency/india/applications/a1/complete' && options?.method === 'POST') {
        return { ...application, status: 'COMPLETED' };
      }
      return fixtures(path);
    });
    const mounted = mount(<IndiaEmergencyProtocolsPanel apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Complete');
    await flush();

    expect(
      fixture.calls.some(
        (entry) => entry.path === '/emergency/india/applications/a1/complete' && entry.options?.method === 'POST',
      ),
    ).toBe(true);
    mounted.unmount();
  });
});
