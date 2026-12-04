import { describe, expect, it } from 'vitest';
import { CodingWorkspace } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/him/coding-queue') return [{ encounterId: 'e1', patientId: 'p1', diagnosisCount: 2, assigned: false }];
  if (path === '/him/coding-assignments') return [];
  if (path === '/him/queries') return [{ id: 'q1', encounterId: 'e1', question: 'Confirm diagnosis', status: 'open', answer: null }];
  return {};
}

describe('CodingWorkspace', () => {
  it('shows the coding queue and the open query', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CodingWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Confirm diagnosis')).toBe(true);
    expect(textIncludes(mounted.container, 'e1')).toBe(true);
    mounted.unmount();
  });
});
