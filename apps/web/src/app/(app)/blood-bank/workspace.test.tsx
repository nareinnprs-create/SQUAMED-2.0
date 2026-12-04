import { describe, expect, it } from 'vitest';
import { BloodBankWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

const units = [
  {
    id: 'u1',
    unitNumber: 'BU-1',
    bloodGroup: 'O-',
    component: 'prbc',
    expiryDate: '2027-01-01',
    status: 'available',
    screeningStatus: 'CLEARED',
  },
];

function fixtures(path: string): unknown {
  if (path === '/blood-bank/units') return units;
  if (path === '/blood-bank/donors') return [{ id: 'd1', donorNumber: 'D-1', fullName: 'Khalid Al-Mansoori', bloodGroup: 'O-', phone: null, status: 'active' }];
  if (path === '/blood-bank/crossmatch') return [];
  if (path === '/blood-bank/issues') return [];
  if (path === '/blood-bank/transfusions') return [];
  if (path.startsWith('/patients')) return [];
  return {};
}

describe('BloodBankWorkspace', () => {
  it('shows the stock and the donor', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<BloodBankWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'BU-1')).toBe(true);
    expect(textIncludes(mounted.container, 'Khalid Al-Mansoori')).toBe(true);
    mounted.unmount();
  });

  it('opens the issue dialog with the bedside identifiers', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<BloodBankWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Issue a unit');
    expect(textIncludes(document.body, 'Patient barcode (MRN)')).toBe(true);
    expect(textIncludes(document.body, 'Confirm patient name')).toBe(true);
    mounted.unmount();
  });
});
