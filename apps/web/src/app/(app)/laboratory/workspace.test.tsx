import { describe, expect, it } from 'vitest';
import { LaboratoryWorkspace } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path.startsWith('/lab/orders')) {
    return [
      {
        id: 'o1',
        orderNumber: 'LO-2026-0001',
        patientId: 'p1',
        priority: 'routine',
        status: 'resulted',
        resultStatus: 'verified',
        orderedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path.startsWith('/master-data/lab-tests')) return [];
  if (path === '/lab/analyzer/config') return { enabled: true, supportedMessages: ['ORM^O01', 'ORU^R01'] };
  return {};
}

describe('LaboratoryWorkspace', () => {
  it('renders orders with result status filter and result status badge', async () => {
    const api = fixtureApi(fixtures);
    const mounted = mount(<LaboratoryWorkspace apiFetch={api.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'LO-2026-0001')).toBe(true);
    expect(textIncludes(mounted.container, 'Verified')).toBe(true);
    expect(textIncludes(mounted.container, 'Result status')).toBe(true);
    mounted.unmount();
  });
});
