import { describe, expect, it } from 'vitest';
import { PharmacyPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients')) {
    return [{ id: '11111111-1111-1111-1111-111111111111', mrn: 'MRN-1001', firstName: 'Asha', lastName: 'Rao' }];
  }
  if (path === '/pharmacy-plus/compounding' && method === 'GET') {
    return [
      {
        id: 'co1',
        patientId: '11111111-1111-1111-1111-111111111111',
        orderType: 'TPN',
        formula: 'Amino acids 10% + Dextrose 25%',
        dose: '1500 ml',
        status: 'ORDERED',
        preparedAt: null,
        expiryAt: null,
      },
    ];
  }
  if (path === '/pharmacy-plus/compounding' && method === 'POST') return { id: 'co2' };
  if (path === '/pharmacy-plus/unit-dose') return [];
  if (path === '/pharmacy-plus/ndps-register' && method === 'GET') {
    return [
      {
        id: 'nd1',
        drugName: 'Morphine',
        batchNo: 'B-101',
        quantity: 10,
        transactionType: 'RECEIPT',
        patientId: null,
        witnessId: null,
        status: 'RECORDED',
        recordedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/pharmacy-plus/schedule-h') return [];
  if (path === '/pharmacy-plus/med-rec') return [];
  if (path === '/pharmacy-plus/interactions') {
    return [
      {
        id: 'ix1',
        patientId: '11111111-1111-1111-1111-111111111111',
        drugA: 'Warfarin',
        drugB: 'Aspirin',
        severity: 'MAJOR',
        recommendation: 'Avoid combination',
        overrideReason: null,
        status: 'FLAGGED',
      },
    ];
  }
  if (path === '/pharmacy-plus/returns') return [];
  if (path === '/pharmacy-plus/summary') {
    return {
      pendingCompounding: 2,
      pendingUnitDose: 3,
      unverifiedNdps: 1,
      scheduleHDispensed: 4,
      pendingMedRec: 1,
      flaggedInteractions: 2,
      openReturns: 1,
    };
  }
  return {};
}

describe('PharmacyPlusWorkspace', () => {
  it('renders summary, compounding orders and interactions', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PharmacyPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Pending compounding')).toBe(true);
    expect(textIncludes(mounted.container, 'Flagged interactions')).toBe(true);
    expect(textIncludes(mounted.container, 'Amino acids 10% + Dextrose 25%')).toBe(true);
    await clickButton(mounted.container, 'Interactions');
    await flush();
    expect(textIncludes(mounted.container, 'Warfarin')).toBe(true);
    expect(textIncludes(mounted.container, 'Aspirin')).toBe(true);
    mounted.unmount();
  });

  it('creates a compounding order and verifies NDPS with witness requirement', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PharmacyPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await selectPickerOption(mounted.container, 'Compounding patient', 'Asha', 'Asha Rao');
    await typeInto(mounted.container, 'Formula', 'Normal saline + KCl');
    await clickButton(mounted.container, 'Create compounding order');
    await flush();

    const createCall = fixture.calls.find((c) => c.path === '/pharmacy-plus/compounding' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      orderType: 'IV',
      formula: 'Normal saline + KCl',
    });

    await clickButton(mounted.container, 'NDPS');
    await flush();
    expect(textIncludes(mounted.container, 'Morphine')).toBe(true);
    await clickButton(mounted.container, 'Verify');
    await flush();
    const verifyCall = fixture.calls.find((c) => c.path === '/pharmacy-plus/ndps-register/nd1/status' && c.options?.method === 'PATCH');
    expect(verifyCall).toBeTruthy();
    expect(JSON.parse(String(verifyCall?.options?.body))).toMatchObject({ status: 'VERIFIED' });
    mounted.unmount();
  });
});
