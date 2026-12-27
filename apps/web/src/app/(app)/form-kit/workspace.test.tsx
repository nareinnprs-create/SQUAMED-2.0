import { describe, expect, it } from 'vitest';
import { FormKitWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/form-kit/drafts' && method === 'GET') {
    return [
      {
        id: 'd1',
        userId: null,
        formCode: 'OPD_INTAKE',
        entityRef: 'patient-1',
        payloadJson: '{"name":"Asha"}',
        status: 'DRAFT',
        updatedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/form-kit/drafts' && method === 'POST') return { id: 'd2' };
  if (path === '/form-kit/validation-rules' && method === 'GET') {
    return [
      {
        id: 'r1',
        formCode: 'OPD_INTAKE',
        fieldKey: 'phone',
        ruleType: 'REGEX',
        ruleValue: '^[0-9]{10}$',
        message: 'Enter a 10-digit phone',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/form-kit/wizards' && method === 'GET') {
    return [{ id: 'w1', wizardCode: 'ADMISSION', name: 'Admission wizard', stepsJson: '[]', status: 'ACTIVE' }];
  }
  if (path === '/form-kit/wizard-runs' && method === 'GET') {
    return [
      {
        id: 'wr1',
        wizardCode: 'ADMISSION',
        userId: null,
        entityRef: 'patient-1',
        currentStep: 2,
        status: 'IN_PROGRESS',
        payloadJson: null,
        startedAt: '2026-01-01T10:00:00Z',
        completedAt: null,
      },
    ];
  }
  if (path === '/form-kit/pickers' && method === 'GET') {
    return [
      {
        id: 'p1',
        pickerCode: 'PATIENT',
        label: 'Patient picker',
        sourceUrl: '/patients',
        searchFields: 'name,mrn',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/form-kit/unsaved-guard' && method === 'GET') {
    return [
      {
        id: 'g1',
        userId: null,
        formCode: 'OPD_INTAKE',
        action: 'UNLOAD_BLOCKED',
        occurredAt: '2026-01-01T10:00:00Z',
        status: 'LOGGED',
      },
    ];
  }
  if (path === '/form-kit/summary') {
    return {
      activeDrafts: 1,
      submittedDrafts: 2,
      activeRules: 3,
      activeWizards: 1,
      inProgressRuns: 1,
      completedRuns: 4,
      activePickers: 2,
      unsavedGuardEvents: 5,
    };
  }
  if (method !== 'GET') return { id: 'ok' };
  return [];
}

describe('FormKitWorkspace', () => {
  it('renders summary, drafts and all module tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FormKitWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Form Kit & Wizards')).toBe(true);
    expect(textIncludes(mounted.container, 'Active drafts')).toBe(true);
    expect(textIncludes(mounted.container, 'Guard events')).toBe(true);
    expect(textIncludes(mounted.container, 'OPD_INTAKE')).toBe(true);

    await clickButton(mounted.container, 'Validation rules');
    await flush();
    expect(textIncludes(mounted.container, 'Enter a 10-digit phone')).toBe(true);

    await clickButton(mounted.container, 'Wizards');
    await flush();
    expect(textIncludes(mounted.container, 'Admission wizard')).toBe(true);

    await clickButton(mounted.container, 'Wizard runs');
    await flush();
    expect(textIncludes(mounted.container, 'IN_PROGRESS')).toBe(true);

    await clickButton(mounted.container, 'Pickers');
    await flush();
    expect(textIncludes(mounted.container, 'Patient picker')).toBe(true);

    await clickButton(mounted.container, 'Unsaved guard');
    await flush();
    expect(textIncludes(mounted.container, 'UNLOAD_BLOCKED')).toBe(true);
    mounted.unmount();
  });

  it('validates and creates a draft via SmartForm', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FormKitWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Save draft');
    await flush();
    expect(textIncludes(mounted.container, 'Form code is required.')).toBe(true);
    expect(fixture.calls.some((c) => c.path === '/form-kit/drafts' && c.options?.method === 'POST')).toBe(false);

    await typeInto(mounted.container, 'Form code', 'DISCHARGE');
    await typeInto(mounted.container, 'Entity ref', 'patient-9');
    await clickButton(mounted.container, 'Save draft');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/form-kit/drafts' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      formCode: 'DISCHARGE',
      entityRef: 'patient-9',
    });
    mounted.unmount();
  });

  it('updates draft and wizard run statuses', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FormKitWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Submit');
    await flush();
    const draftCall = fixture.calls.find((c) => c.path === '/form-kit/drafts/d1/status');
    expect(draftCall?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(draftCall?.options?.body))).toEqual({ status: 'SUBMITTED' });

    await clickButton(mounted.container, 'Wizard runs');
    await flush();
    await clickButton(mounted.container, 'Complete');
    await flush();
    const runCall = fixture.calls.find((c) => c.path === '/form-kit/wizard-runs/wr1/status');
    expect(runCall?.options?.method).toBe('PATCH');
    expect(JSON.parse(String(runCall?.options?.body))).toEqual({ status: 'COMPLETED' });
    mounted.unmount();
  });
});
