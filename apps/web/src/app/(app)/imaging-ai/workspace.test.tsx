import { describe, expect, it } from 'vitest';
import { ImagingAiWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function dialog(title: string): HTMLElement {
  const found = Array.from(document.querySelectorAll<HTMLElement>('[role="dialog"]')).find((element) =>
    element.textContent?.includes(title),
  );
  if (!found) throw new Error(`No dialog titled "${title}"`);
  return found;
}

const route = {
  id: 'r1',
  listingId: 'l1',
  modality: 'CT',
  destinationAe: 'VISION_AI',
  destinationHost: '10.0.0.50',
  destinationPort: 11112,
  active: true,
};

const listing = {
  id: 'l1',
  code: 'VISION',
  name: 'Vision AI',
  listingType: 'IMAGING_AI',
  version: '1.0.0',
  status: 'PUBLISHED',
};

const install = { id: 'i1', listingId: 'l1', status: 'ACTIVE' };

const order = { id: 'order-1', accession: 'RAD-20261201-0001', modality: 'CT', bodyPart: 'Chest', priority: 'routine' };

function fixtures(path: string): unknown {
  if (path === '/imaging/ai/routes' || path.startsWith('/imaging/ai/routes?')) return [route];
  if (path === '/imaging/ai/dispatches' || path.startsWith('/imaging/ai/dispatches?')) return [{ id: 'd1', radOrderId: 'order-1', status: 'QUEUED', detail: null }];
  if (path === '/marketplace/listings?type=IMAGING_AI') return [listing];
  if (path.startsWith('/marketplace/installs')) return [install];
  if (path === '/radiology/worklist') return [order];
  return {};
}

describe('ImagingAiWorkspace', () => {
  it('shows routes and dispatches with readable statuses and organization names', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ImagingAiWorkspace apiFetch={fixture.apiFetch} hospitalId="h-1" />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Vision AI v1.0.0')).toBe(true);
    expect(textIncludes(mounted.container, 'CT')).toBe(true);
    expect(textIncludes(mounted.container, 'Active')).toBe(true);
    expect(textIncludes(mounted.container, 'Queued')).toBe(true);
    expect(textIncludes(mounted.container, 'order-1')).toBe(true);
    mounted.unmount();
  });

  it('configures a route with modality, organization and target', async () => {
    const { apiFetch, calls } = fixtureApi((path, options) => {
      if (path.startsWith('/imaging/ai/routes') && options?.method === 'POST') return route;
      return fixtures(path);
    });
    const mounted = mount(<ImagingAiWorkspace apiFetch={apiFetch} hospitalId="h-1" />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Configure route');
    await flush();
    const routeDialog = dialog('Configure AI route');
    await chooseOption(routeDialog, 'Modality', 'CT');
    await chooseOption(routeDialog, 'Organization', 'l1');
    await typeInto(routeDialog, 'Destination AE title', 'VISION_AI');
    await typeInto(routeDialog, 'Destination host', '10.0.0.50');
    await typeInto(routeDialog, 'Destination port', '11112');
    await clickButton(routeDialog, 'Save route');
    await flush();
    await flush();

    const post = calls.find((call) => call.path.startsWith('/imaging/ai/routes') && call.options?.method === 'POST');
    expect(post).toBeDefined();
    expect(JSON.parse(String(post?.options?.body))).toEqual({
      listingId: 'l1',
      modality: 'CT',
      destinationAe: 'VISION_AI',
      destinationHost: '10.0.0.50',
      destinationPort: 11112,
    });
    mounted.unmount();
  });

  it('shows a duplicate-route conflict inside the modal instead of failing the page', async () => {
    const { apiFetch } = fixtureApi((path, options) => {
      if (path.startsWith('/imaging/ai/routes') && options?.method === 'POST') {
        throw new Error('IMAGING_AI_ROUTE_EXISTS');
      }
      return fixtures(path);
    });
    const mounted = mount(<ImagingAiWorkspace apiFetch={apiFetch} hospitalId="h-1" />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Configure route');
    await flush();
    const routeDialog = dialog('Configure AI route');
    await chooseOption(routeDialog, 'Organization', 'l1');
    await typeInto(routeDialog, 'Destination AE title', 'VISION_AI');
    await typeInto(routeDialog, 'Destination host', '10.0.0.50');
    await clickButton(routeDialog, 'Save route');
    await flush();

    expect(textIncludes(routeDialog, 'already exists')).toBe(true);
    mounted.unmount();
  });

  it('records the connector result so the study reaches Sent, then records a finding', async () => {
    let status = 'QUEUED';
    const findings: Array<Record<string, unknown>> = [];
    const { apiFetch, calls } = fixtureApi((path, options) => {
      if (path.startsWith('/imaging/ai/dispatches/d1/result') && options?.method === 'POST') {
        status = 'SENT';
        return { id: 'd1', radOrderId: 'order-1', status: 'SENT' };
      }
      if (path === '/imaging/ai/dispatches' || path.startsWith('/imaging/ai/dispatches?')) {
        return [{ id: 'd1', radOrderId: 'order-1', status, detail: status === 'SENT' ? 'accepted' : null }];
      }
      if (path.startsWith('/imaging/ai/dispatches/d1/findings') && options?.method === 'POST') {
        const body = JSON.parse(String(options.body));
        const saved = { id: `f${findings.length + 1}`, ...body };
        findings.push(saved);
        return saved;
      }
      if (path.startsWith('/imaging/ai/dispatches/d1/findings')) return findings;
      return fixtures(path);
    });
    const mounted = mount(<ImagingAiWorkspace apiFetch={apiFetch} hospitalId="h-1" />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Record result');
    await flush();
    const resultDialog = dialog('Record connector result');
    await chooseOption(resultDialog, 'Status', 'SENT');
    await typeInto(resultDialog, 'Detail', 'C-STORE accepted');
    await clickButton(resultDialog, 'Save result');
    await flush();
    await flush();
    const resultCall = calls.find((call) => call.path.startsWith('/imaging/ai/dispatches/d1/result'));
    expect(JSON.parse(String(resultCall?.options?.body))).toEqual({
      status: 'SENT',
      detail: 'C-STORE accepted',
    });
    expect(textIncludes(mounted.container, 'Sent')).toBe(true);

    await clickButton(mounted.container, 'Findings');
    await flush();
    const findingsDialog = dialog('AI findings');
    await typeInto(findingsDialog, 'Finding', 'No acute abnormality.');
    await typeInto(findingsDialog, 'Confidence (0-1)', '0.93');
    await clickButton(findingsDialog, 'Add finding');
    await flush();
    await flush();
    const findingCall = calls.find((call) => call.path.startsWith('/imaging/ai/dispatches/d1/findings') && call.options?.method === 'POST');
    expect(JSON.parse(String(findingCall?.options?.body))).toEqual({
      summary: 'No acute abnormality.',
      critical: false,
      confidence: 0.93,
    });
    expect(textIncludes(findingsDialog, 'No acute abnormality.')).toBe(true);
    mounted.unmount();
  });
});
