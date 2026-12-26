import { describe, expect, it } from 'vitest';
import { PatientAccessWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/patient-access/abha' && method === 'GET') {
    return [
      {
        id: 'ab1',
        patientId: '11111111-1111-1111-1111-111111111111',
        abhaNumber: '12345678901234',
        abhaAddress: 'patient@abdm',
        linkStatus: 'LINKED',
        linkedAt: '2026-01-01T10:00:00Z',
        notes: null,
      },
    ];
  }
  if (path === '/patient-access/abha' && method === 'POST') return { id: 'ab2' };
  if (path === '/patient-access/appointments') return [];
  if (path === '/patient-access/payments') return [];
  if (path === '/patient-access/caregivers') return [];
  if (path === '/patient-access/grievances') {
    return [
      {
        id: 'g1',
        patientId: null,
        category: 'BILLING',
        subject: 'Double charged',
        description: 'Invoice duplicated',
        priority: 'HIGH',
        status: 'OPEN',
        assignedTo: null,
        resolvedAt: null,
        resolutionNotes: null,
      },
    ];
  }
  if (path === '/patient-access/documents') return [];
  if (path === '/patient-access/preferences') return [];
  if (path === '/patient-access/summary') {
    return {
      linkedAbha: 1,
      confirmedAppointments: 2,
      pendingPayments: 3,
      activeCaregivers: 1,
      openGrievances: 1,
      availableDocuments: 4,
    };
  }
  return {};
}

describe('PatientAccessWorkspace', () => {
  it('renders summary, ABHA links and grievances', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PatientAccessWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Linked ABHA')).toBe(true);
    expect(textIncludes(mounted.container, 'Pending payments')).toBe(true);
    expect(textIncludes(mounted.container, '12345678901234')).toBe(true);
    await clickButton(mounted.container, 'Grievances');
    await flush();
    expect(textIncludes(mounted.container, 'Double charged')).toBe(true);
    mounted.unmount();
  });

  it('creates an ABHA link', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<PatientAccessWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'ABHA patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'ABHA number', '99998888777766');
    await typeInto(mounted.container, 'ABHA address', 'newpatient@abdm');
    await clickButton(mounted.container, 'Create ABHA link');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/patient-access/abha' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      abhaNumber: '99998888777766',
      abhaAddress: 'newpatient@abdm',
    });
    mounted.unmount();
  });
});
