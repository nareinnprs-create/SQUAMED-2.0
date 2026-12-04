import { describe, expect, it } from 'vitest';
import { KitchenWorkspace } from './workspace';
import { fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

function fixtures(path: string): unknown {
  if (path.startsWith('/kitchen/menu-items')) return [{ id: 'm1', dietType: 'regular', meal: 'lunch', name: 'Chicken biryani', allergens: null }];
  if (path.startsWith('/kitchen/production')) return [{ id: 'p1', meal: 'lunch', productionDate: '2026-12-04', status: 'ready', portions: 40 }];
  if (path.startsWith('/kitchen/trays')) return [];
  if (path === '/beds/dietary/manifest') return [{ admissionId: 'a1', patientName: 'Fatima Al-Sulaiti', dietType: 'regular', restrictions: null }];
  return {};
}

describe('KitchenWorkspace', () => {
  it('shows the menu, production and diet manifest', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<KitchenWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Chicken biryani')).toBe(true);
    expect(textIncludes(mounted.container, 'Fatima Al-Sulaiti')).toBe(true);
    mounted.unmount();
  });
});
