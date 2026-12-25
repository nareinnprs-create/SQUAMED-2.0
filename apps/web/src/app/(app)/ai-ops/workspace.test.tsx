import { describe, expect, it } from 'vitest';
import { AiOpsWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

const insight = {
  id: 'i1',
  hospitalId: 'h1',
  insightType: 'DENIAL_RISK',
  entityType: 'CLAIM',
  entityId: null,
  riskScore: 78.5,
  confidence: 0.82,
  recommendation: 'Pre-authorise and attach supporting clinical documentation before submitting claim.',
  factors: { claimAmount: 250000, denialHistory: 2 },
  status: 'OPEN',
  modelName: 'aiops-rules-v1',
  generatedAt: '2026-12-25T08:00:00Z',
};

const run = {
  id: 'r1',
  hospitalId: 'h1',
  agentCode: 'DENIAL_RISK',
  triggerType: 'MANUAL',
  status: 'COMPLETED',
  startedAt: '2026-12-25T08:00:00Z',
  completedAt: '2026-12-25T08:00:01Z',
  insightsCreated: 1,
  notes: null,
};

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/ai-ops/summary') {
    return {
      openInsights: 1,
      openInsightsByType: { DENIAL_RISK: 1 },
      highRiskCount: 1,
      runsCompleted: 1,
      actedCount: 0,
      totalInsights: 1,
      totalRuns: 1,
    };
  }
  if (path === '/ai-ops/insights' && method === 'GET') return [insight];
  if (path === '/ai-ops/runs' && method === 'GET') return [run];
  if (path === '/ai-ops/audit' && method === 'GET') {
    return [
      {
        id: 'a1',
        hospitalId: 'h1',
        runId: 'r1',
        insightId: 'i1',
        action: 'GENERATED',
        actorId: 'u1',
        details: { agentCode: 'DENIAL_RISK' },
        occurredAt: '2026-12-25T08:00:00Z',
      },
    ];
  }
  if (path === '/ai-ops/agents/run' && method === 'POST') return { run, insights: [insight] };
  if (path === '/ai-ops/insights/i1/status' && method === 'PATCH') return { ...insight, status: 'ACTED' };
  return {};
}

describe('AiOpsWorkspace', () => {
  it('renders summary and insights, then runs an agent', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Open insights')).toBe(true);
    expect(textIncludes(mounted.container, 'High risk')).toBe(true);
    expect(textIncludes(mounted.container, 'Denial risk')).toBe(true);
    expect(textIncludes(mounted.container, 'Pre-authorise and attach supporting clinical documentation')).toBe(true);

    await clickButton(mounted.container, 'Run agents');
    await flush();
    expect(textIncludes(mounted.container, 'Input JSON')).toBe(true);
    await chooseOption(mounted.container, 'Agent code', 'NO_SHOW');
    await clickButton(mounted.container, 'Run agent');
    await flush();
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/ai-ops/agents/run' && entry.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ agentCode: 'NO_SHOW', input: {} });
    expect(textIncludes(mounted.container, 'Agent run completed')).toBe(true);
    mounted.unmount();
  });

  it('acknowledges and acts on an insight, and renders runs and audit tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();

    await clickButton(mounted.container, 'Acknowledge');
    await flush();
    await flush();
    const ack = fixture.calls.find(
      (entry) => entry.path === '/ai-ops/insights/i1/status' && entry.options?.method === 'PATCH',
    );
    expect(JSON.parse(String(ack?.options?.body))).toEqual({ status: 'ACKNOWLEDGED' });

    await clickButton(mounted.container, 'Runs');
    await flush();
    expect(textIncludes(mounted.container, 'Insights created')).toBe(true);
    expect(textIncludes(mounted.container, 'Completed')).toBe(true);

    await clickButton(mounted.container, 'Audit');
    await flush();
    expect(textIncludes(mounted.container, 'Generated')).toBe(true);
    mounted.unmount();
  });
});
