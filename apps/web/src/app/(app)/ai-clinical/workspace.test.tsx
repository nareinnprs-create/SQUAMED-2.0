import { describe, expect, it } from 'vitest';
import { AiClinicalWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/ai-clinical/summary') {
    return {
      totalDrafts: 1,
      draftsByStatus: { DRAFT: 1, PENDING_REVIEW: 0, APPROVED: 0, REJECTED: 0 },
      approvedRate: 0,
      totalEvaluations: 1,
      evaluationsPassCount: 1,
      auditEvents: 2,
    };
  }
  if (path === '/ai-clinical/drafts' && method === 'GET') {
    return [
      {
        id: 'd1',
        hospitalId: 'h1',
        patientId: 'p1',
        draftType: 'AMBIENT_NOTE',
        status: 'DRAFT',
        modelName: 'rules-engine-v1',
        confidence: 0.7,
        phiRedacted: true,
        createdAt: '2026-12-25T08:00:00Z',
      },
    ];
  }
  if (path === '/ai-clinical/drafts/generate' && method === 'POST') {
    return {
      id: 'd2',
      hospitalId: 'h1',
      patientId: 'p2',
      draftType: 'DISCHARGE_SUMMARY',
      status: 'DRAFT',
      modelName: 'rules-engine-v1',
      confidence: 0.7,
      phiRedacted: false,
    };
  }
  if (path === '/ai-clinical/evaluations' && method === 'GET') return [];
  if (path === '/ai-clinical/audit' && method === 'GET') return [];
  return {};
}

describe('AiClinicalWorkspace', () => {
  it('renders summary and drafts and generates a draft', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiClinicalWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Total drafts')).toBe(true);
    expect(textIncludes(mounted.container, 'Ambient note')).toBe(true);
    expect(textIncludes(mounted.container, 'Redacted')).toBe(true);

    await clickButton(mounted.container, 'Generate');
    await flush();
    expect(textIncludes(mounted.container, 'Source text')).toBe(true);

    await chooseOption(mounted.container, 'Draft type', 'DISCHARGE_SUMMARY');
    await typeInto(mounted.container, 'Patient ID', 'p2');
    await clickButton(mounted.container, 'Generate draft');
    await flush();
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/ai-clinical/drafts/generate' && entry.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      draftType: 'DISCHARGE_SUMMARY',
      patientId: 'p2',
    });
    expect(textIncludes(mounted.container, 'Draft generated')).toBe(true);
    mounted.unmount();
  });
});
