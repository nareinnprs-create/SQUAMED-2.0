import { describe, expect, it } from 'vitest';
import { KitchenWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, inputByLabel, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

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

  it('keeps the menu item text when the add request fails', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/kitchen/menu-items' && options?.method === 'POST') throw new Error('menu write failed');
      return fixtures(path);
    });
    const mounted = mount(<KitchenWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Item', 'Dal fry');
    await clickButton(mounted.container, 'Add item');
    await flush();

    expect(inputByLabel(mounted.container, 'Item').value).toBe('Dal fry');
    mounted.unmount();
  });

  it('prepares a tray from an active diet order', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/beds/dietary/manifest') {
        return [{ admissionId: 'a1', patientId: 'p1', dietOrderId: 'do1', patientName: 'Fatima Al-Sulaiti', dietType: 'regular', restrictions: null }];
      }
      if (path === '/kitchen/trays' && options?.method === 'POST') return {};
      return fixtures(path);
    });
    const mounted = mount(<KitchenWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'New tray');
    await chooseOption(document.body, 'Diet order', 'do1');
    await clickButton(document.body, 'Save tray');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/kitchen/trays' && entry.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ dietOrderId: 'do1', meal: 'lunch' });
    mounted.unmount();
  });
});
