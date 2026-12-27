import { describe, expect, it } from 'vitest';
import { SatelliteStockPanel } from './SatelliteStockPanel';
import { clickButton, fixtureApi, flush, mount, selectByLabel, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

const locations = [
  { code: 'MAIN', name: 'Main Pharmacy', department: 'PHARMACY', parentCode: null, isActive: true },
  { code: 'EMERGENCY', name: 'ED Pharmacy', department: 'EMERGENCY', parentCode: 'MAIN', isActive: true },
];

const stock = [
  {
    id: 's1',
    drugId: 'd1',
    drugCode: 'PARA-500',
    drugName: 'Paracetamol',
    batchNumber: 'B1',
    expiryDate: '2027-01-01',
    quantityOnHand: 20,
    unitPrice: 2,
    location: 'EMERGENCY',
    ward: 'ED',
    binCode: 'ED-1',
    schedule: 'OTC',
    gstRate: 5,
  },
];

describe('SatelliteStockPanel', () => {
  it('shows ED stock and dispenses with the EMERGENCY location', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path.startsWith('/patients')) {
        return [{ id: 'p1', mrn: 'MRN-1001', firstName: 'Asha', lastName: 'Rao' }];
      }
      if (path === '/pharmacy/satellite/locations') return locations;
      if (path.startsWith('/pharmacy/satellite/stock')) return stock;
      if (path === '/pharmacy/satellite/dispense' && options?.method === 'POST') {
        return {
          dispensationId: 'disp1',
          drugName: 'Paracetamol',
          quantity: 2,
          unitPrice: 2,
          totalPrice: 4,
          batchNumber: 'B1',
          expiryDate: '2027-01-01',
          location: 'EMERGENCY',
          chargeId: 'charge-1',
          invoiceId: 'invoice-1',
          billed: true,
        };
      }
      return {};
    });

    const mounted = mount(<SatelliteStockPanel apiFetch={fixture.apiFetch} defaultLocation="EMERGENCY" />);
    await flush();
    await flush();

    expect(selectByLabel(mounted.container, 'Location').value).toBe('EMERGENCY');
    expect(textIncludes(mounted.container, 'Paracetamol')).toBe(true);
    expect(textIncludes(mounted.container, 'B1')).toBe(true);
    expect(textIncludes(mounted.container, 'ED-1')).toBe(true);

    await selectPickerOption(mounted.container, 'Patient', 'Asha', 'Asha Rao');
    await typeInto(mounted.container, 'Dispense drug name', 'Paracetamol');
    await typeInto(mounted.container, 'Dispense quantity', '2');
    await clickButton(mounted.container, 'Dispense');
    await flush();

    const call = fixture.calls.find(
      (entry) => entry.path === '/pharmacy/satellite/dispense' && entry.options?.method === 'POST',
    );
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: 'p1',
      drugName: 'Paracetamol',
      quantity: 2,
      location: 'EMERGENCY',
    });
    expect(textIncludes(mounted.container, 'charge-1')).toBe(true);
    expect(textIncludes(mounted.container, 'invoice-1')).toBe(true);
    mounted.unmount();
  });
});
