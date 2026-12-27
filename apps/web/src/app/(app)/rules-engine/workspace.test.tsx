import { describe, expect, it } from 'vitest';
import { RulesEngineWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/rules-engine/sets' && method === 'GET') {
    return [
      {
        id: 's1',
        setCode: 'TARIFF_STD',
        name: 'Standard Tariff',
        domain: 'TARIFF',
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/rules-engine/sets' && method === 'POST') return { id: 's2' };
  if (path.startsWith('/rules-engine/sets/') && method === 'PATCH') return { id: 's1', status: 'ACTIVE' };
  if (path === '/rules-engine/rules' && method === 'GET') {
    return [
      {
        id: 'r1',
        setId: 's1',
        ruleCode: 'GST_WAIVER',
        conditionJson: '{"field":"amount","op":"gt","value":1000}',
        actionJson: '{"gst":0}',
        priority: 10,
        version: 1,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/rules-engine/rules' && method === 'POST') return { id: 'r2' };
  if (path === '/rules-engine/evaluations' && method === 'GET') {
    return [
      {
        id: 'e1',
        setCode: 'TARIFF_STD',
        inputJson: '{"amount":2000}',
        outputJson: '{"gst":0}',
        status: 'EVALUATED',
        evaluatedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/rules-engine/evaluations' && method === 'POST') return { id: 'e2' };
  if (path === '/rules-engine/versions') return [];
  if (path === '/rules-engine/test-cases' && method === 'GET') {
    return [
      {
        id: 'c1',
        setId: 's1',
        inputJson: '{"amount":2000}',
        expectedJson: '{"gst":0}',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/rules-engine/test-cases' && method === 'POST') return { id: 'c2' };
  if (path.startsWith('/rules-engine/test-cases/') && method === 'PATCH') return { id: 'c1', status: 'INACTIVE' };
  if (path === '/rules-engine/test-results') return [];
  if (path === '/rules-engine/summary') {
    return {
      activeSets: 1,
      activeRules: 2,
      evaluations: 3,
      publishedVersions: 1,
      activeTestCases: 4,
      passingTestResults: 5,
    };
  }
  return {};
}

describe('RulesEngineWorkspace', () => {
  it('renders summary, rule sets and rules', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RulesEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Rules & Calculation Engine')).toBe(true);
    expect(textIncludes(mounted.container, 'Active sets')).toBe(true);
    expect(textIncludes(mounted.container, 'Published versions')).toBe(true);
    expect(textIncludes(mounted.container, 'TARIFF_STD')).toBe(true);
    await clickButton(mounted.container, 'Rules');
    await flush();
    expect(textIncludes(mounted.container, 'GST_WAIVER')).toBe(true);
    await clickButton(mounted.container, 'Evaluations');
    await flush();
    expect(textIncludes(mounted.container, '{"gst":0}')).toBe(true);
    mounted.unmount();
  });

  it('creates a rule set and activates an existing one', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RulesEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Set code', 'PACKAGE_SURG');
    await typeInto(mounted.container, 'Set name', 'Surgical Package');
    await clickButton(mounted.container, 'Create rule set');
    await flush();

    const createCall = fixture.calls.find((c) => c.path === '/rules-engine/sets' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      setCode: 'PACKAGE_SURG',
      name: 'Surgical Package',
      domain: 'TARIFF',
    });

    await clickButton(mounted.container, 'Activate');
    await flush();
    const statusCall = fixture.calls.find((c) => c.path === '/rules-engine/sets/s1/status' && c.options?.method === 'PATCH');
    expect(statusCall).toBeTruthy();
    expect(JSON.parse(String(statusCall?.options?.body))).toMatchObject({ status: 'ACTIVE' });
    mounted.unmount();
  });

  it('runs an evaluation and toggles a test case', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<RulesEngineWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Evaluations');
    await flush();
    await typeInto(mounted.container, 'Evaluation set code', 'TARIFF_STD');
    await clickButton(mounted.container, 'Evaluate rules');
    await flush();
    const evalCall = fixture.calls.find((c) => c.path === '/rules-engine/evaluations' && c.options?.method === 'POST');
    expect(evalCall).toBeTruthy();
    expect(JSON.parse(String(evalCall?.options?.body))).toMatchObject({
      setCode: 'TARIFF_STD',
      inputJson: '{}',
    });

    await clickButton(mounted.container, 'Test cases');
    await flush();
    await clickButton(mounted.container, 'Deactivate');
    await flush();
    const caseCall = fixture.calls.find((c) => c.path === '/rules-engine/test-cases/c1/status' && c.options?.method === 'PATCH');
    expect(caseCall).toBeTruthy();
    expect(JSON.parse(String(caseCall?.options?.body))).toMatchObject({ status: 'INACTIVE' });
    mounted.unmount();
  });
});
