import { describe, expect, it } from 'vitest';
import { ConfigStudioWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const templates = [
  {
    id: 't1',
    templateKey: 'opd-intake-form',
    name: 'OPD Intake Form',
    category: 'FORM',
    version: 2,
    status: 'DRAFT',
    definition: { fields: ['name', 'age'] },
    description: 'Initial OPD intake',
    publishedAt: null,
    createdAt: '2026-01-01T10:00:00Z',
  },
  {
    id: 't2',
    templateKey: 'cbc-order-set',
    name: 'CBC Order Set',
    category: 'ORDER_SET',
    version: 1,
    status: 'PUBLISHED',
    definition: { tests: ['CBC'] },
    description: null,
    publishedAt: '2026-01-02T10:00:00Z',
    createdAt: '2026-01-01T10:00:00Z',
  },
];

const history = [
  templates[0],
  { ...templates[0], id: 't0', version: 1, status: 'PUBLISHED', publishedAt: '2026-01-01T11:00:00Z' },
];

function fixtures(path: string): unknown {
  if (path.endsWith('/history')) return history;
  if (path.startsWith('/config-studio/templates')) return templates;
  return {};
}

describe('ConfigStudioWorkspace', () => {
  it('renders templates and opens version history', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ConfigStudioWorkspace apiFetch={fixture.apiFetch} />);
    await flush();

    expect(textIncludes(mounted.container, 'OPD Intake Form')).toBe(true);
    expect(textIncludes(mounted.container, 'v2')).toBe(true);
    expect(textIncludes(mounted.container, 'PUBLISHED')).toBe(true);

    await clickButton(mounted.container, 'History');
    await flush();
    await flush();

    const historyCall = fixture.calls.find((call) => call.path === '/config-studio/templates/opd-intake-form/history');
    expect(historyCall).toBeTruthy();
    expect(textIncludes(document.body, 'History: opd-intake-form')).toBe(true);
    expect(textIncludes(document.body, 'Clone as draft')).toBe(true);
    mounted.unmount();
  });

  it('creates a draft template with a JSON object definition', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/config-studio/templates' && options?.method === 'POST') {
        return { ...templates[0], id: 't3', templateKey: 'discharge-rule', name: 'Discharge Rule', category: 'RULE', version: 1 };
      }
      return fixtures(path);
    });
    const mounted = mount(<ConfigStudioWorkspace apiFetch={fixture.apiFetch} />);
    await flush();

    await clickButton(mounted.container, 'New template');
    await flush();
    await typeInto(document.body, 'Template key', 'discharge-rule');
    await typeInto(document.body, 'Name', 'Discharge Rule');
    await chooseOption(document.body, 'Category', 'RULE');
    await clickButton(document.body, 'Create');
    await flush();
    await flush();

    const createCall = fixture.calls.find(
      (call) => call.path === '/config-studio/templates' && call.options?.method === 'POST',
    );
    expect(createCall).toBeTruthy();
    const body = JSON.parse(String(createCall?.options?.body)) as Record<string, unknown>;
    expect(body.templateKey).toBe('discharge-rule');
    expect(body.name).toBe('Discharge Rule');
    expect(body.category).toBe('RULE');
    expect(body.definition).toEqual({});
    expect(textIncludes(document.body, 'Template draft created.')).toBe(true);
    mounted.unmount();
  });
});
