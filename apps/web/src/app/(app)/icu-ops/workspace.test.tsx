import { describe, expect, it } from 'vitest';
import { IcuOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

const PATIENT_ID = '11111111-1111-1111-1111-111111111111';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients')) {
    return [{ id: PATIENT_ID, mrn: 'MRN-1001', firstName: 'Asha', lastName: 'Rao' }];
  }
  if (path === '/icu-ops/flowsheets' && method === 'GET') {
    return [
      {
        id: 'f1',
        patientId: PATIENT_ID,
        admissionId: null,
        shift: 'DAY',
        gcs: 14,
        mapMmhg: 72,
        urineMl: 40,
        fluidBalanceMl: -250,
        notes: 'Stable neuro obs',
        status: 'RECORDED',
        recordedAt: '2026-01-01T08:00:00Z',
      },
    ];
  }
  if (path === '/icu-ops/flowsheets' && method === 'POST') return { id: 'f2' };
  if (path === '/icu-ops/vent-weaning' && method === 'GET') {
    return [
      {
        id: 'v1',
        patientId: PATIENT_ID,
        mode: 'SIMV',
        fio2Pct: 40,
        peepCmh2o: 8,
        tidalVolumeMl: 420,
        rsbi: 62.5,
        weaningReadiness: 'IN_PROGRESS',
        status: 'IN_PROGRESS',
        assessedAt: '2026-01-01T09:00:00Z',
      },
    ];
  }
  if (path === '/icu-ops/vent-weaning' && method === 'POST') return { id: 'v2' };
  if (path === '/icu-ops/infusions' && method === 'GET') {
    return [
      {
        id: 'i1',
        patientId: PATIENT_ID,
        drugName: 'Noradrenaline',
        rateMlHr: 6.5,
        dose: '0.08 mcg/kg/min',
        pumpCode: 'PMP-01',
        status: 'RUNNING',
        startedAt: '2026-01-01T07:00:00Z',
        stoppedAt: null,
      },
    ];
  }
  if (path === '/icu-ops/infusions' && method === 'POST') return { id: 'i2' };
  if (path === '/icu-ops/news-scores' && method === 'GET') {
    return [
      {
        id: 'n1',
        patientId: PATIENT_ID,
        score: 6,
        riskLevel: 'MEDIUM',
        respiration: 24,
        spo2: 92,
        bpSys: 100,
        pulse: 110,
        temperature: 38.2,
        consciousness: 'Confused',
        escalated: true,
        recordedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/icu-ops/news-scores' && method === 'POST') return { id: 'n2' };
  if (path === '/icu-ops/code-blue' && method === 'GET') {
    return [
      {
        id: 'cb1',
        patientId: null,
        location: 'ICU Bed 4',
        calledAt: '2026-01-01T11:00:00Z',
        teamLead: null,
        outcome: null,
        status: 'ACTIVE',
        endedAt: null,
        notes: null,
      },
    ];
  }
  if (path === '/icu-ops/code-blue' && method === 'POST') return { id: 'cb2' };
  if (path === '/icu-ops/tele-icu' && method === 'GET') {
    return [
      {
        id: 't1',
        patientId: PATIENT_ID,
        requestingHospital: 'District Hospital',
        specialistName: 'Dr Rao',
        reason: 'Refractory shock',
        status: 'REQUESTED',
        requestedAt: '2026-01-01T12:00:00Z',
        respondedAt: null,
        notes: null,
      },
    ];
  }
  if (path === '/icu-ops/tele-icu' && method === 'POST') return { id: 't2' };
  if (path === '/icu-ops/devices' && method === 'GET') {
    return [
      {
        id: 'd1',
        patientId: PATIENT_ID,
        deviceCode: 'PMP-01',
        deviceType: 'INFUSION_PUMP',
        metricName: 'pressure',
        metricValue: 12.5,
        unit: 'mmHg',
        status: 'ALARM',
        recordedAt: '2026-01-01T12:30:00Z',
      },
    ];
  }
  if (path === '/icu-ops/devices' && method === 'POST') return { id: 'd2' };
  if (path === '/icu-ops/summary') {
    return {
      flowsheets: 1,
      activeVentilations: 1,
      runningInfusions: 1,
      escalatedNews: 1,
      activeCodeBlue: 1,
      pendingTeleIcu: 1,
      deviceAlarms: 1,
    };
  }
  return {};
}

describe('IcuOpsWorkspace', () => {
  it('renders summary, flowsheets and NEWS-MEWS scores', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<IcuOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Flowsheets')).toBe(true);
    expect(textIncludes(mounted.container, 'Active ventilations')).toBe(true);
    expect(textIncludes(mounted.container, 'Stable neuro obs')).toBe(true);
    await clickButton(mounted.container, 'NEWS-MEWS');
    await flush();
    expect(textIncludes(mounted.container, 'MEDIUM')).toBe(true);
    await clickButton(mounted.container, 'Tele-ICU');
    await flush();
    expect(textIncludes(mounted.container, 'Dr Rao')).toBe(true);
    mounted.unmount();
  });

  it('creates an HDU flowsheet', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<IcuOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await selectPickerOption(mounted.container, 'Flowsheet patient', 'Asha', 'Asha Rao');
    await typeInto(mounted.container, 'Shift', 'NIGHT');
    await typeInto(mounted.container, 'GCS', '13');
    await typeInto(mounted.container, 'Flowsheet notes', 'Post-op observation');
    await clickButton(mounted.container, 'Create flowsheet');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/icu-ops/flowsheets' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: PATIENT_ID,
      shift: 'NIGHT',
      gcs: 13,
      notes: 'Post-op observation',
    });
    mounted.unmount();
  });

  it('pauses a running infusion', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<IcuOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Infusions');
    await flush();
    await clickButton(mounted.container, 'Pause');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/icu-ops/infusions/i1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'PAUSED' });
    mounted.unmount();
  });
});
