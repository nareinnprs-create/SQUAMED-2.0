import { describe, expect, it } from 'vitest';
import { BloodBankWorkspace } from './workspace';
import { chooseOption, clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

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
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Transfuse', lastName: 'Patient', mrn: 'M-1' };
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

  it('records TTI/NAT screening for a unit', async () => {
    const fixture = fixtureApi((path) => {
      if (path === '/blood-bank/units/u1/screening') return {};
      return fixtures(path);
    });
    const mounted = mount(<BloodBankWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Screen');
    await chooseOption(document.body, 'TTI result', 'CLEARED');
    await chooseOption(document.body, 'NAT result', 'CLEARED');
    await clickButton(document.body, 'Save screening');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/blood-bank/units/u1/screening');
    expect(call?.options?.method).toBe('POST');
    expect(JSON.parse(String(call?.options?.body))).toEqual({ ttiResult: 'CLEARED', natResult: 'CLEARED' });
    mounted.unmount();
  });

  it('records a compatible crossmatch result', async () => {
    const fixture = fixtureApi((path) => {
      if (path === '/blood-bank/crossmatch') {
        return [{ id: 'c1', patientId: 'p1', unitId: 'u1', technique: 'gel', compatibility: 'equivocal' }];
      }
      if (path === '/blood-bank/crossmatch/c1/result') return {};
      return fixtures(path);
    });
    const mounted = mount(<BloodBankWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Record result');
    await chooseOption(document.body, 'Compatibility', 'compatible');
    await clickButton(document.body, 'Save result');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/blood-bank/crossmatch/c1/result');
    expect(call?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ compatibility: 'compatible' });
    mounted.unmount();
  });

  it('completes a transfusion and resolves a reported reaction', async () => {
    const fixture = fixtureApi((path) => {
      if (path === '/blood-bank/transfusions') {
        return [{ id: 't1', patientId: 'p1', unitId: 'u1', startedAt: '2026-12-04T09:00:00Z', volumeMl: 280, status: 'in_progress' }];
      }
      if (path === '/blood-bank/transfusions/t1/reactions') {
        return [
          {
            id: 'r1',
            patientId: 'p1',
            transfusionRecordId: 't1',
            reactionType: 'febrile',
            severity: 'mild',
            symptoms: 'rigors',
            resolution: null,
            resolvedAt: null,
          },
        ];
      }
      if (path === '/blood-bank/transfusions/t1/status') return {};
      if (path === '/blood-bank/transfusions/t1/reactions/r1/resolve') return {};
      return fixtures(path);
    });
    const mounted = mount(<BloodBankWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Complete');
    await flush();
    const statusCall = fixture.calls.find((entry) => entry.path === '/blood-bank/transfusions/t1/status');
    expect(statusCall?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(statusCall?.options?.body))).toEqual({ status: 'completed' });

    await clickButton(mounted.container, 'Resolve');
    await typeInto(document.body, 'Resolution notes', 'Symptoms settled with paracetamol');
    await clickButton(document.body, 'Save resolution');
    await flush();
    const resolveCall = fixture.calls.find((entry) => entry.path === '/blood-bank/transfusions/t1/reactions/r1/resolve');
    expect(resolveCall?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(resolveCall?.options?.body))).toEqual({ resolution: 'Symptoms settled with paracetamol' });
    mounted.unmount();
  });
});
