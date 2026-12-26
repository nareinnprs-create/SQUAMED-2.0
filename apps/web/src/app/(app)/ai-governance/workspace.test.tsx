import { describe, expect, it } from 'vitest';
import { AiGovernanceWorkspace } from './workspace';
import { clickButton, chooseOption, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const model = {
  id: 'm1',
  hospitalId: 'h1',
  modelCode: 'TRIAGE_LLM',
  name: 'Triage Assistant',
  provider: 'Internal',
  modelType: 'LLM',
  version: '1.0.0',
  status: 'SHADOW',
  dataRegion: 'IN',
  riskLevel: 'MEDIUM',
  approvedForClinical: false,
  approvedBy: null,
  approvedAt: null,
  notes: null,
};

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/ai-governance/summary') {
    return {
      activeModels: 1,
      failedEvaluations: 1,
      openIncidents: 2,
      activeKillSwitches: 1,
      costCapExceeded: 0,
      activeConsentPolicies: 1,
    };
  }
  if (path === '/ai-governance/models' && method === 'GET') return [model];
  if (path === '/ai-governance/models' && method === 'POST') return { ...model, id: 'm2', modelCode: 'CODING_LLM' };
  if (path === '/ai-governance/evaluations' && method === 'GET') return [];
  if (path === '/ai-governance/bias-checks' && method === 'GET') return [];
  if (path === '/ai-governance/incidents' && method === 'GET') return [];
  if (path === '/ai-governance/consent-policies' && method === 'GET') return [];
  if (path === '/ai-governance/kill-switches' && method === 'GET') return [];
  if (path === '/ai-governance/cost-caps' && method === 'GET') return [];
  if (path === '/ai-governance/models/m1/status' && method === 'PATCH') return { ...model, status: 'BLOCKED' };
  return {};
}

describe('AiGovernanceWorkspace', () => {
  it('renders summary and models, then creates a model', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiGovernanceWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Active models')).toBe(true);
    expect(textIncludes(mounted.container, 'Failed evaluations')).toBe(true);
    expect(textIncludes(mounted.container, 'TRIAGE_LLM')).toBe(true);
    expect(textIncludes(mounted.container, 'Triage Assistant')).toBe(true);

    await typeInto(mounted.container, 'Model code', 'CODING_LLM');
    await typeInto(mounted.container, 'Name', 'Coding Assistant');
    await typeInto(mounted.container, 'Provider', 'Internal');
    await chooseOption(mounted.container, 'Model type', 'RULES');
    await clickButton(mounted.container, 'Create model');
    await flush();
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/ai-governance/models' && entry.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({
      modelCode: 'CODING_LLM',
      name: 'Coding Assistant',
      provider: 'Internal',
      modelType: 'RULES',
      version: '1.0.0',
      dataRegion: 'IN',
      riskLevel: 'MEDIUM',
    });
    expect(textIncludes(mounted.container, 'Model registered')).toBe(true);
    mounted.unmount();
  });

  it('blocks a model and switches tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<AiGovernanceWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await flush();

    await clickButton(mounted.container, 'Block');
    await flush();
    await flush();
    const patch = fixture.calls.find(
      (entry) => entry.path === '/ai-governance/models/m1/status' && entry.options?.method === 'PATCH',
    );
    expect(JSON.parse(String(patch?.options?.body))).toEqual({ status: 'BLOCKED' });

    await clickButton(mounted.container, 'Kill switches');
    await flush();
    expect(textIncludes(mounted.container, 'Target code')).toBe(true);
    mounted.unmount();
  });
});
