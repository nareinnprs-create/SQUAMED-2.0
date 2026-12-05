import { describe, expect, it } from 'vitest';
import { ImagingAiWorkspace } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/imaging/ai/routes') return [{ id: 'r1', modality: 'DX', destinationAe: 'AI', status: 'active' }];
  if (path === '/imaging/ai/dispatches') return [{ id: 'd1', radOrderId: 'order-1', status: 'completed', detail: 'ok' }];
  return {};
}

describe('ImagingAiWorkspace', () => {
  it('shows routes and dispatches', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ImagingAiWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'DX')).toBe(true);
    expect(textIncludes(mounted.container, 'order-1')).toBe(true);
    mounted.unmount();
  });
});
