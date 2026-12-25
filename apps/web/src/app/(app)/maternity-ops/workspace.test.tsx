import { describe, expect, it } from 'vitest';
import { MaternityOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function visibleDialog(): HTMLElement {
  const dialog = Array.from(document.querySelectorAll<HTMLElement>('[role="dialog"]')).find(
    (element) => (element.parentElement as HTMLElement | null)?.style.display !== 'none',
  );
  if (!dialog) throw new Error('No visible dialog');
  return dialog;
}

const pregnancy = {
  id: 'hr1',
  patientId: 'p1',
  gravida: 2,
  para: 1,
  lmp: '2026-04-01',
  edd: '2027-01-06',
  riskFactors: ['PIH', 'Previous caesarean'],
  riskLevel: 'HIGH',
  status: 'ACTIVE',
  notes: null,
};

function fixtures(path: string): unknown {
  if (path === '/maternity-ops/summary') {
    return { activeHighRisk: 1, deliveriesToday: 2, mtpCount: 1, nicuAdmitted: 3 };
  }
  if (path === '/maternity-ops/pregnancies') return [pregnancy];
  if (path === '/maternity-ops/partogram') return [];
  if (path === '/maternity-ops/deliveries') return [];
  if (path === '/maternity-ops/mtp') return [];
  if (path === '/maternity-ops/nicu') return [];
  if (path.startsWith('/patients/')) return { id: 'p1', firstName: 'Asha', lastName: 'Rao', mrn: 'MQ-0001' };
  return {};
}

describe('MaternityOpsWorkspace', () => {
  it('renders summary cards and the high-risk pregnancy register', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<MaternityOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'Active high-risk')).toBe(true);
    expect(textIncludes(mounted.container, 'Deliveries today')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, 'PIH, Previous caesarean')).toBe(true);
    expect(textIncludes(mounted.container, 'G2 P1')).toBe(true);
    mounted.unmount();
  });

  it('creates a high-risk pregnancy through the API', async () => {
    const fixture = fixtureApi((path, options) => {
      if (path === '/maternity-ops/pregnancies' && options?.method === 'POST') {
        return { ...pregnancy, id: 'hr2', patientId: 'p2' };
      }
      return fixtures(path);
    });
    const mounted = mount(<MaternityOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'New high-risk pregnancy');
    const dialog = visibleDialog();
    await typeInto(dialog, 'Patient ID', 'p2');
    await typeInto(dialog, 'Gravida', '3');
    await typeInto(dialog, 'Para', '2');
    await typeInto(dialog, 'Risk factors', 'PIH, Anaemia');
    await clickButton(dialog, 'Save pregnancy');
    await flush();

    const call = fixture.calls.find((entry) => entry.path === '/maternity-ops/pregnancies' && entry.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: 'p2',
      gravida: 3,
      para: 2,
      riskLevel: 'HIGH',
      riskFactors: ['PIH', 'Anaemia'],
    });
    mounted.unmount();
  });
});
