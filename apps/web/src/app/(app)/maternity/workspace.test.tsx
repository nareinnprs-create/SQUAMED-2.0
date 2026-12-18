import { describe, expect, it } from 'vitest';
import { MaternityWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes } from '@/test-support/react-dom-test';

const registration = {
  id: 'r1',
  patientId: 'p1',
  gravida: 2,
  para: 1,
  lmpDate: '2026-04-01',
  eddDate: '2027-01-06',
  riskFactors: 'Previous caesarean',
  highRisk: true,
  status: 'active',
};

const labour = {
  id: 'l1',
  patientId: 'p1',
  registrationId: 'r1',
  admittedAt: '2026-12-19T08:00:00Z',
  gestationWeeks: 36,
  cervicalDilationCm: 4,
  station: '-2',
  status: 'in_labour',
};

const delivery = {
  id: 'd1',
  patientId: 'p1',
  labourAdmissionId: 'l1',
  deliveredAt: '2026-12-19T12:00:00Z',
  deliveryMode: 'normal',
  outcome: 'live_birth',
  bloodLossMl: 250,
  apgar1: 8,
  apgar5: 9,
  complications: null,
};

function fixtures(path: string): unknown {
  if (path === '/maternity/anc-registrations') return [registration];
  if (path === '/maternity/labour-admissions') return [labour];
  if (path === '/maternity/deliveries') return [delivery];
  if (path === '/maternity/newborns') return [];
  if (path === '/maternity/postnatal-care') return [];
  if (path === '/maternity/discharges') return [];
  if (path === '/maternity/nicu-admissions') return [];
  if (path.endsWith('/partogram')) return [];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MQ-0001' };
  if (path.startsWith('/patients?')) return [];
  return {};
}

describe('MaternityWorkspace', () => {
  it('shows ANC registrations and the labour patient name', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MaternityWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'G2 P1')).toBe(true);
    expect(textIncludes(mounted.container, 'high risk')).toBe(true);
    mounted.unmount();
  });

  it('opens the partogram and loads its entries', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MaternityWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Labour & Delivery');
    await flush();
    await clickButton(mounted.container, 'Partogram');
    await flush();

    expect(fixture.calls.some((call) => call.path === '/maternity/labour-admissions/l1/partogram')).toBe(true);
    expect(textIncludes(document.body, 'Record partogram entry')).toBe(true);
    mounted.unmount();
  });

  it('records a partogram entry through the API', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MaternityWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Labour & Delivery');
    await flush();
    await clickButton(mounted.container, 'Partogram');
    await flush();
    await clickButton(document.body, 'Record partogram entry');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/maternity/labour-admissions/l1/partogram' && entry.options?.method === 'POST');
    expect(call).toBeTruthy();
    mounted.unmount();
  });
});
