import { describe, expect, it } from 'vitest';
import { AiProductionWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (method !== 'GET') return { id: 'new' };
  if (path === '/ai-production/asr-sessions') {
    return [
      {
        id: 'asr1',
        patientId: '11111111-1111-1111-1111-111111111111',
        languageCode: 'en',
        audioRef: 'audio/visit-1.wav',
        status: 'QUEUED',
        startedAt: '2026-01-01T10:00:00Z',
        completedAt: null,
      },
    ];
  }
  if (path === '/ai-production/rag-queries') {
    return [
      {
        id: 'rq1',
        patientId: null,
        query: 'What is the sepsis bundle?',
        answer: 'Lactate and antibiotics within one hour.',
        status: 'ANSWERED',
        askedBy: null,
        askedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/ai-production/drift-metrics') {
    return [
      {
        id: 'd1',
        modelCode: 'triage-v2',
        metricName: 'auc',
        baselineValue: 0.91,
        currentValue: 0.72,
        status: 'WARN',
        measuredAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/ai-production/deployment-targets') {
    return [
      {
        id: 'dep1',
        targetName: 'Delhi edge node',
        deploymentMode: 'EDGE',
        endpointUrl: 'https://edge.local',
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/ai-production/summary') {
    return {
      asrSessions: 1,
      transcribedAsr: 0,
      ragQueries: 1,
      escalatedRag: 0,
      activeDatasets: 2,
      failingEvals: 1,
      criticalDrift: 0,
      runningShadow: 1,
      recordedFeedback: 3,
      activePrompts: 1,
      activeDeployments: 0,
      runningAgents: 0,
      rollbacks: 1,
    };
  }
  return [];
}

describe('AiProductionWorkspace', () => {
  it('renders summary cards and tab records', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiProductionWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'AI Production & MLOps')).toBe(true);
    expect(textIncludes(mounted.container, 'ASR sessions')).toBe(true);
    expect(textIncludes(mounted.container, 'Critical drift')).toBe(true);
    expect(textIncludes(mounted.container, 'audio/visit-1.wav')).toBe(true);

    await clickButton(mounted.container, 'RAG');
    await flush();
    expect(textIncludes(mounted.container, 'What is the sepsis bundle?')).toBe(true);

    await clickButton(mounted.container, 'Drift');
    await flush();
    expect(textIncludes(mounted.container, 'triage-v2')).toBe(true);

    await clickButton(mounted.container, 'Deployment');
    await flush();
    expect(textIncludes(mounted.container, 'Delhi edge node')).toBe(true);
    mounted.unmount();
  });

  it('creates a RAG query', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiProductionWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'RAG');
    await flush();
    await typeInto(mounted.container, 'RAG query', 'Summarize discharge medications');
    await clickButton(mounted.container, 'Create rag record');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ai-production/rag-queries' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ query: 'Summarize discharge medications' });
    mounted.unmount();
  });

  it('marks a drift metric critical', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiProductionWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Drift');
    await flush();
    await clickButton(mounted.container, 'Mark drift critical');
    await flush();

    const call = fixture.calls.find(
      (c) => c.path === '/ai-production/drift-metrics/d1/status' && c.options?.method === 'PATCH',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'CRITICAL' });
    mounted.unmount();
  });
});
