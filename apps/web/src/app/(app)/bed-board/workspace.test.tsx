import { describe, expect, it } from 'vitest';
import { BedBoardWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/adt-ops/bed-board') {
    return [
      {
        ward: 'Ward A',
        bedCode: 'A-101',
        status: 'OCCUPIED',
        patientId: '11111111-1111-1111-1111-111111111111',
        admissionId: 'adm1',
        reservationId: null,
        reservedFor: null,
        startsAt: null,
        endsAt: null,
      },
      {
        ward: 'Ward A',
        bedCode: 'A-102',
        status: 'RESERVED',
        patientId: null,
        admissionId: null,
        reservationId: 'res1',
        reservedFor: 'Post-op patient',
        startsAt: '2026-01-01T10:00:00Z',
        endsAt: null,
      },
    ];
  }
  if (path === '/adt-ops/reservations' && method === 'GET') {
    return [
      {
        id: 'res1',
        bedCode: 'A-102',
        ward: 'Ward A',
        patientId: null,
        reservedFor: 'Post-op patient',
        status: 'HELD',
        startsAt: '2026-01-01T10:00:00Z',
        endsAt: null,
      },
    ];
  }
  if (path === '/adt-ops/reservations' && method === 'POST') return { id: 'res2' };
  if (path.endsWith('/status') && method === 'PATCH') return { id: 'res1' };
  return {};
}

describe('BedBoardWorkspace', () => {
  it('renders bed board and reservations tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<BedBoardWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'OCCUPIED')).toBe(true);
    expect(textIncludes(mounted.container, 'A-102')).toBe(true);
    await clickButton(mounted.container, 'Reservations');
    await flush();
    expect(textIncludes(mounted.container, 'Post-op patient')).toBe(true);
    mounted.unmount();
  });

  it('holds a bed', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<BedBoardWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await clickButton(mounted.container, 'Reservations');
    await flush();

    await typeInto(mounted.container, 'Reservation ward', 'Ward B');
    await typeInto(mounted.container, 'Reservation bed code', 'B-201');
    await typeInto(mounted.container, 'Reserved for', 'New admission');
    await clickButton(mounted.container, 'Hold bed');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/adt-ops/reservations' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      ward: 'Ward B',
      bedCode: 'B-201',
      reservedFor: 'New admission',
    });
    mounted.unmount();
  });
});
