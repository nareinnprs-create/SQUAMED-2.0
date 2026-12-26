import { describe, expect, it } from 'vitest';
import { QualityOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const indicator = {
  id: 'i1',
  indicatorCode: 'NABH-01',
  indicatorName: 'Hand hygiene compliance',
  category: 'INFECTION',
  targetValue: 90,
  unit: '%',
  frequency: 'MONTHLY',
  isActive: true,
  notes: null,
};

function fixtures(path: string): unknown {
  if (path === '/quality-ops/summary') {
    return {
      activeIndicators: 4,
      offTargetValues: 2,
      openCapa: 3,
      followUpSurveys: 1,
      openSafetyEvents: 5,
      sentinelEvents: 0,
    };
  }
  if (path === '/quality-ops/indicators') return [indicator];
  if (path === '/quality-ops/values') return [];
  if (path === '/quality-ops/audits') return [];
  if (path === '/quality-ops/capa') return [];
  if (path === '/quality-ops/mock-surveys') return [];
  if (path === '/quality-ops/safety-events') return [];
  return {};
}

describe('QualityOpsWorkspace', () => {
  it('renders the summary cards and indicator row', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<QualityOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Active indicators')).toBe(true);
    expect(textIncludes(mounted.container, 'Off-target values')).toBe(true);
    expect(textIncludes(mounted.container, 'Open CAPA')).toBe(true);
    expect(textIncludes(mounted.container, 'Mock surveys follow-up')).toBe(true);
    expect(textIncludes(mounted.container, 'Open safety events')).toBe(true);
    expect(textIncludes(mounted.container, 'Sentinel events')).toBe(true);
    expect(textIncludes(mounted.container, 'NABH-01')).toBe(true);
    expect(textIncludes(mounted.container, 'Hand hygiene compliance')).toBe(true);
    expect(textIncludes(mounted.container, 'INFECTION')).toBe(true);
    mounted.unmount();
  });

  it('creates a quality indicator through the API', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/quality-ops/indicators' && options?.method === 'POST') {
        return { ...indicator, id: 'i2', indicatorCode: 'NABH-02' };
      }
      return fixtures(path);
    });
    const mounted = mount(<QualityOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Indicator code', 'NABH-02');
    await typeInto(mounted.container, 'Indicator name', 'Surgical site infection rate');
    await typeInto(mounted.container, 'Target value', '2');
    await typeInto(mounted.container, 'Unit', '%');
    await clickButton(mounted.container, 'Save indicator');
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/quality-ops/indicators' && entry.options?.method === 'POST',
    );
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      indicatorCode: 'NABH-02',
      indicatorName: 'Surgical site infection rate',
      category: 'CLINICAL',
      targetValue: 2,
      unit: '%',
      frequency: 'MONTHLY',
    });
    mounted.unmount();
  });
});
