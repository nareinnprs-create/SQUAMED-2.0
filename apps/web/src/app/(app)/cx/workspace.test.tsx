import { describe, expect, it } from 'vitest';
import { CxWorkspace } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/cx/feedback') return [{ id: 'f1', patientId: 'p1', score: 9, category: 'care', comment: 'Great care', status: 'open' }];
  if (path === '/cx/feedback/summary') return { average: 9, count: 1 };
  if (path === '/cx/interactions') return [];
  if (path === '/cx/intl-cases') return [];
  return {};
}

describe('CxWorkspace', () => {
  it('shows the feedback and the summary', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CxWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Great care')).toBe(true);
    expect(textIncludes(mounted.container, 'average')).toBe(true);
    mounted.unmount();
  });
});
