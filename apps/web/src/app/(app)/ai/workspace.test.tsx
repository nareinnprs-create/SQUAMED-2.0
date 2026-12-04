import { describe, expect, it } from 'vitest';
import { AiWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path === '/ai/chat') return { reply: 'Two patients are waiting.', modelName: 'demo', intent: 'query', tokensUsed: 12, redacted: true };
  if (path === '/ai/actions') return [{ id: 'a1', actionType: 'plan_discharge', summary: 'Plan discharge', status: 'draft' }];
  if (path === '/agent-sdk/agents') return [];
  if (path === '/ai/voice/commands') return [];
  return {};
}

describe('AiWorkspace', () => {
  it('sends a message and shows the assistant reply', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiWorkspace apiFetch={fixture.apiFetch} />);
    await flush();

    await typeInto(mounted.container, 'Message', 'how many patients are waiting?');
    await clickButton(mounted.container, 'Send');
    await flush();
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/ai/chat');
    expect(call?.options?.method).toBe('POST');
    expect(textIncludes(mounted.container, 'Two patients are waiting.')).toBe(true);
    mounted.unmount();
  });

  it('lists a draft action for approval', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await clickButton(mounted.container, 'Approvals');
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Plan discharge')).toBe(true);
    mounted.unmount();
  });
});
