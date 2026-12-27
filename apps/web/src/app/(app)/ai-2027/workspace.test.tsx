import { describe, expect, it } from 'vitest';
import { Ai2027Workspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { selectPickerOption } from '../frontdesk/picker-test-helper';

const PATIENT_ID = '11111111-1111-1111-1111-111111111111';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients')) {
    return [{ id: PATIENT_ID, mrn: 'MRN-1001', firstName: 'Asha', lastName: 'Rao' }];
  }
  if (path === '/ai-2027/ambient-sessions' && method === 'GET') {
    return [
      {
        id: 'amb1',
        patientId: PATIENT_ID,
        encounterId: null,
        languageCode: 'en',
        status: 'RECORDING',
        transcript: 'Patient reports chest discomfort.',
        clinicianAttested: false,
        attestedBy: null,
        attestedAt: null,
      },
    ];
  }
  if (path === '/ai-2027/ambient-sessions' && method === 'POST') return { id: 'amb2' };
  if (path.startsWith('/ai-2027/ambient-sessions/') && method === 'PATCH') return { id: 'amb1' };
  if (path === '/ai-2027/copilot-queries' && method === 'GET') {
    return [
      {
        id: 'q1',
        patientId: PATIENT_ID,
        question: 'Sepsis bundle steps?',
        answer: 'Rule-based suggestion: follow the sepsis bundle.',
        citations: 'Sepsis Bundle Protocol',
        status: 'ANSWERED',
      },
    ];
  }
  if (path === '/ai-2027/handover-summaries' && method === 'GET') {
    return [
      {
        id: 'h1',
        patientId: PATIENT_ID,
        ward: 'ICU',
        shift: 'NIGHT',
        summary: 'Watch pending lactate.',
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/ai-2027/triage-predictions' && method === 'GET') {
    return [
      {
        id: 't1',
        patientId: PATIENT_ID,
        inputSummary: 'Chest pain',
        predictedLevel: 'EMERGENCY',
        confidence: 92,
        status: 'SUGGESTED',
      },
    ];
  }
  if (path === '/ai-2027/sepsis-scores' && method === 'GET') {
    return [{ id: 's1', patientId: PATIENT_ID, score: 9, risk: 'HIGH', status: 'COMPUTED' }];
  }
  if (path === '/ai-2027/letter-drafts' && method === 'GET') {
    return [
      {
        id: 'l1',
        patientId: PATIENT_ID,
        letterType: 'DISCHARGE',
        languageCode: 'en',
        content: 'Discharge draft',
        status: 'DRAFT',
      },
    ];
  }
  if (path === '/ai-2027/engagement-runs' && method === 'GET') {
    return [
      {
        id: 'e1',
        patientId: PATIENT_ID,
        campaignType: 'FOLLOW_UP',
        channel: 'WHATSAPP',
        languageCode: 'en',
        status: 'QUEUED',
        scheduledAt: null,
      },
    ];
  }
  if (path === '/ai-2027/trial-matches' && method === 'GET') {
    return [
      {
        id: 'tr1',
        patientId: PATIENT_ID,
        trialCode: 'TRIAL-001',
        criteriaSummary: 'Eligible',
        matchScore: 80,
        status: 'SUGGESTED',
      },
    ];
  }
  if (path === '/ai-2027/imaging-routes' && method === 'GET') {
    return [
      {
        id: 'i1',
        patientId: PATIENT_ID,
        studyUid: '1.2.3.4',
        priority: 'STAT',
        modelCode: 'AI2027-STAT-TRIAGE',
        status: 'QUEUED',
        routedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/ai-2027/summary') {
    return {
      ambientSessions: 1,
      attestedSessions: 0,
      copilotQueries: 1,
      escalatedQueries: 0,
      handoverDrafts: 1,
      approvedHandovers: 0,
      triageSuggestions: 1,
      sepsisComputed: 1,
      sepsisEscalated: 0,
      letterDrafts: 1,
      approvedLetters: 0,
      engagementQueued: 1,
      trialMatches: 1,
      imagingQueued: 1,
    };
  }
  return {};
}

describe('Ai2027Workspace', () => {
  it('renders summary cards and all tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<Ai2027Workspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    expect(textIncludes(mounted.container, 'AI 2027 Clinical & Automation')).toBe(true);
    expect(textIncludes(mounted.container, 'Ambient sessions')).toBe(true);
    expect(textIncludes(mounted.container, 'Imaging queued')).toBe(true);
    expect(textIncludes(mounted.container, 'RECORDING')).toBe(true);

    const tabs: Array<[string, string]> = [
      ['Copilot', 'Sepsis bundle steps?'],
      ['Handover', 'Watch pending lactate.'],
      ['Triage', 'EMERGENCY'],
      ['Sepsis', 'HIGH'],
      ['Letters', 'Discharge draft'],
      ['Engagement', 'FOLLOW_UP'],
      ['Trials', 'TRIAL-001'],
      ['Imaging routes', '1.2.3.4'],
    ];
    for (const [tab, expected] of tabs) {
      await clickButton(mounted.container, tab);
      await flush();
      expect(textIncludes(mounted.container, expected)).toBe(true);
    }
    mounted.unmount();
  });

  it('creates an ambient session', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<Ai2027Workspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await selectPickerOption(mounted.container, 'Ambient patient', 'Asha', 'Asha Rao');
    await clickButton(mounted.container, 'Start ambient session');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ai-2027/ambient-sessions' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: PATIENT_ID,
      languageCode: 'en',
    });
    mounted.unmount();
  });

  it('attests an ambient session with clinician attestation', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<Ai2027Workspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Attested by user ID', PATIENT_ID);
    await clickButton(mounted.container, 'Attest');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/ai-2027/ambient-sessions/amb1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({
      status: 'ATTESTED',
      clinicianAttested: true,
      attestedBy: PATIENT_ID,
    });
    mounted.unmount();
  });
});
