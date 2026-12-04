import { describe, expect, it } from 'vitest';
import { TherapyWorkspace } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/allied/referrals') return [{ id: 'r1', patientId: 'p1', discipline: 'PHYSIO', reason: 'Mobilisation', status: 'in_progress', sessionsPlanned: 4, scheduledAt: null, outcome: null }];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MQ-1' };
  return {};
}

describe('TherapyWorkspace', () => {
  it('shows the referral with the patient name', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TherapyWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'PHYSIO')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    mounted.unmount();
  });
});
