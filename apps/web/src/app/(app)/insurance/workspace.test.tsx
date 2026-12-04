import { describe, expect, it } from 'vitest';
import { InsuranceWorkspace } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/insurance/payers') return [{ id: 'p1', code: 'QIC', name: 'Qatar Insurance Company', payerType: 'CORPORATE' }];
  if (path === '/insurance/policies') return [];
  if (path === '/insurance/preauth') return [];
  if (path === '/insurance/claims') return [];
  return {};
}

describe('InsuranceWorkspace', () => {
  it('shows the payer register', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<InsuranceWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Qatar Insurance Company')).toBe(true);
    mounted.unmount();
  });
});
