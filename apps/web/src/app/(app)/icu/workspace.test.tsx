import { describe, expect, it } from 'vitest';
import { IcuWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

const alert = {
  id: 'al1',
  patientId: 'p1',
  kind: 'desaturation',
  message: 'SpO2 88% on FiO2 50%',
  status: 'open',
  raisedAt: '2026-12-04T10:00:00Z',
};

function fixtures(path: string): unknown {
  if (path === '/icu/alerts') return [alert];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MQ-0001' };
  if (path.startsWith('/patients?')) return [];
  if (path.includes('/flowsheet')) return [];
  return {};
}

describe('IcuWorkspace', () => {
  it('shows the critical alert with the patient name', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<IcuWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'desaturation')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    mounted.unmount();
  });

  it('acknowledges an open alert', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<IcuWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Acknowledge');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/icu/alerts/al1/acknowledge');
    expect(call?.options?.method).toBe('PATCH');
    mounted.unmount();
  });
});
