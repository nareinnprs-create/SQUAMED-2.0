import { describe, expect, it } from 'vitest';
import { TransfusionWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

const donors = [
  {
    id: 'd1',
    donorCode: 'D-2026-0001',
    name: 'Asha Rao',
    phone: '9876543210',
    bloodGroup: 'O',
    rhFactor: 'NEGATIVE',
    dateOfBirth: null,
    gender: null,
    lastDonationDate: null,
    status: 'ACTIVE',
    notes: null,
  },
];

const donations = [
  {
    id: 'dn1',
    donorId: 'd1',
    donationNumber: 'DN-2026-0001',
    bloodGroup: 'O',
    componentType: 'PRBC',
    collectionDate: '2026-12-25',
    expiryDate: '2027-02-05',
    status: 'COLLECTED',
    screeningResults: null,
    notes: null,
  },
];

const components = [
  {
    id: 'cu1',
    donationId: 'dn1',
    unitNumber: 'CU-2026-0001',
    componentType: 'PRBC',
    bloodGroup: 'O',
    rhFactor: 'NEGATIVE',
    expiryDate: '2027-02-05',
    status: 'AVAILABLE',
    storageLocation: 'Fridge 1',
    notes: null,
  },
];

const crossmatches = [
  {
    id: 'x1',
    patientId: 'p1',
    encounterId: null,
    componentUnitId: 'cu1',
    requestedBy: null,
    urgency: 'URGENT',
    status: 'PENDING',
    crossmatchResult: 'PENDING',
    requestedAt: '2026-12-25T10:00:00Z',
    issuedAt: null,
    notes: null,
  },
];

const reactions = [
  {
    id: 'r1',
    patientId: 'p1',
    componentUnitId: 'cu1',
    reactionType: 'FEBRILE',
    severity: 'MILD',
    symptoms: 'Chills',
    actionTaken: 'Slow infusion',
    reportedAt: '2026-12-25T10:30:00Z',
    status: 'OPEN',
    notes: null,
  },
];

async function settle() {
  await flush();
  await flush();
  await flush();
}

function fixtures(path: string, options?: RequestInit): unknown {
  const method = options?.method ?? 'GET';
  if (path === '/transfusion/summary') {
    return {
      donorsActive: 1,
      availableUnits: 1,
      pendingCrossmatch: 1,
      reactionsOpen: 1,
      expiringWithin7Days: 0,
    };
  }
  if (path === '/transfusion/donors' && method === 'POST') {
    return { ...donors[0], id: 'd2', donorCode: 'D-2026-0002', name: 'Vikram Shah' };
  }
  if (path.startsWith('/transfusion/donors') && method === 'GET') return donors;
  if (path.startsWith('/transfusion/donations') && method === 'GET') return donations;
  if (path.startsWith('/transfusion/components') && method === 'GET') return components;
  if (path.startsWith('/transfusion/crossmatch') && method === 'GET') return crossmatches;
  if (path.startsWith('/transfusion/reactions') && method === 'GET') return reactions;
  return {};
}

describe('TransfusionWorkspace', () => {
  it('renders donors and the summary cards', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TransfusionWorkspace apiFetch={fixture.apiFetch} />);
    await settle();

    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'D-2026-0001')).toBe(true);
    expect(textIncludes(mounted.container, 'Active donors')).toBe(true);
    expect(textIncludes(mounted.container, 'Available units')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending crossmatch')).toBe(true);
    expect(textIncludes(mounted.container, 'Open reactions')).toBe(true);
    expect(textIncludes(mounted.container, 'Expiring in 7 days')).toBe(true);
    mounted.unmount();
  });

  it('registers a donor through the API', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<TransfusionWorkspace apiFetch={fixture.apiFetch} />);
    await settle();

    await clickButton(mounted.container, 'New donor');
    await flush();
    await typeInto(document.body, 'Name', 'Vikram Shah');
    await clickButton(document.body, 'Create donor');
    await settle();

    const call = fixture.calls.find((entry) => entry.path === '/transfusion/donors' && entry.options?.method === 'POST');
    expect(call).toBeTruthy();
    const body = JSON.parse(String(call?.options?.body));
    expect(body.name).toBe('Vikram Shah');
    expect(body.bloodGroup).toBe('A');
    expect(body.rhFactor).toBe('POSITIVE');
    mounted.unmount();
  });
});
