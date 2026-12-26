import { describe, expect, it } from 'vitest';
import { AiExecutionWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (method !== 'GET') return { id: 'new' };
  if (path === '/ai-execution/providers') {
    return [
      {
        id: 'pv1',
        providerCode: 'local-llm',
        providerType: 'LOCAL',
        endpointUrl: null,
        modelName: 'qwen-local',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/ai-execution/runs') {
    return [
      {
        id: 'run1',
        providerId: 'pv1',
        runType: 'PROMPT',
        inputRef: 'discharge-summary',
        inputText: 'Summarize discharge medications',
        outputText: 'Deterministic summary: Summarize discharge medications',
        status: 'COMPLETED',
        latencyMs: 4,
        tokens: 4,
      },
    ];
  }
  if (path === '/ai-execution/rag-documents') {
    return [
      {
        id: 'doc1',
        docCode: 'SEPSIS-BUNDLE',
        title: 'Sepsis bundle guideline',
        sourceRef: 'protocols/sepsis.pdf',
        status: 'INDEXED',
      },
    ];
  }
  if (path === '/ai-execution/rag-chunks') {
    return [
      {
        id: 'ch1',
        documentId: 'doc1',
        chunkNo: 1,
        chunkText: 'Measure lactate and start antibiotics within one hour.',
        tokenCount: 9,
        status: 'INDEXED',
      },
    ];
  }
  if (path === '/ai-execution/retrievals') {
    return [
      {
        id: 'rt1',
        runId: 'run1',
        chunkId: 'ch1',
        score: 0.5,
        status: 'RETRIEVED',
      },
    ];
  }
  if (path === '/ai-execution/asr-jobs') {
    return [
      {
        id: 'asr1',
        runId: null,
        patientId: '11111111-1111-1111-1111-111111111111',
        languageCode: 'en',
        audioRef: 'audio/visit-1.wav',
        transcript: 'Deterministic transcript placeholder',
        status: 'TRANSCRIBED',
      },
    ];
  }
  if (path === '/ai-execution/audit') {
    return [
      {
        id: 'au1',
        runId: 'run1',
        action: 'RUN_COMPLETED',
        actorId: null,
        detail: 'runType=PROMPT tokens=4',
        occurredAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/ai-execution/summary') {
    return {
      providers: 1,
      activeProviders: 1,
      runs: 1,
      completedRuns: 1,
      failedRuns: 0,
      indexedDocuments: 1,
      indexedChunks: 1,
      retrievals: 1,
      asrJobs: 1,
      transcribedAsr: 1,
      auditEvents: 1,
    };
  }
  return [];
}

describe('AiExecutionWorkspace', () => {
  it('renders summary cards and tab records', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiExecutionWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'AI Execution Runtime')).toBe(true);
    expect(textIncludes(mounted.container, 'Active providers')).toBe(true);
    expect(textIncludes(mounted.container, 'Transcribed ASR')).toBe(true);
    expect(textIncludes(mounted.container, 'local-llm')).toBe(true);

    await clickButton(mounted.container, 'Runs');
    await flush();
    expect(textIncludes(mounted.container, 'discharge-summary')).toBe(true);

    await clickButton(mounted.container, 'RAG documents');
    await flush();
    expect(textIncludes(mounted.container, 'Sepsis bundle guideline')).toBe(true);

    await clickButton(mounted.container, 'RAG chunks');
    await flush();
    expect(textIncludes(mounted.container, 'Measure lactate')).toBe(true);

    await clickButton(mounted.container, 'Retrievals');
    await flush();
    expect(textIncludes(mounted.container, '0.5')).toBe(true);

    await clickButton(mounted.container, 'ASR jobs');
    await flush();
    expect(textIncludes(mounted.container, 'audio/visit-1.wav')).toBe(true);

    await clickButton(mounted.container, 'Audit');
    await flush();
    expect(textIncludes(mounted.container, 'RUN_COMPLETED')).toBe(true);
    mounted.unmount();
  });

  it('creates an execution run', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiExecutionWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Runs');
    await flush();
    await typeInto(mounted.container, 'Run input ref', 'triage-note');
    await typeInto(mounted.container, 'Run input text', 'Summarize triage note');
    await clickButton(mounted.container, 'Create run');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ai-execution/runs' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      runType: 'PROMPT',
      inputRef: 'triage-note',
      inputText: 'Summarize triage note',
    });
    mounted.unmount();
  });
});
