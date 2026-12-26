import { describe, expect, it } from 'vitest';
import { ConsentCenterWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/consent-center/templates' && method === 'GET') {
    return [
      {
        id: 'tpl1',
        templateCode: 'PROC-GEN',
        title: 'General Surgery Consent',
        procedureOrPurpose: 'General surgery',
        languageCode: 'en',
        body: 'I consent to the procedure.',
        version: 'v1',
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/consent-center/templates' && method === 'POST') return { id: 'tpl2' };
  if (path === '/consent-center/consents') {
    return [
      {
        id: 'con1',
        patientId: '11111111-1111-1111-1111-111111111111',
        templateId: 'tpl1',
        consentType: 'PROCEDURE',
        languageCode: 'en',
        status: 'PENDING',
        signedBy: null,
        relationship: 'SELF',
        witnessName: null,
        interpreterName: null,
        signedAt: null,
        expiresAt: null,
      },
    ];
  }
  if (path === '/consent-center/evidence') return [];
  if (path === '/consent-center/withdrawals') return [];
  if (path === '/consent-center/requirements') {
    return [
      {
        id: 'req1',
        procedureOrPurpose: 'Blood transfusion',
        consentType: 'BLOOD_TRANSFUSION',
        templateCode: 'BLOOD-01',
        mandatory: true,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/consent-center/audit') {
    return [
      {
        id: 'aud1',
        consentId: 'con1',
        action: 'CONSENT_SIGNED',
        actorId: null,
        notes: 'Signed by patient',
        occurredAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/consent-center/summary') {
    return {
      activeTemplates: 1,
      pendingConsents: 1,
      signedConsents: 2,
      withdrawnConsents: 0,
      verifiedEvidence: 1,
      pendingWithdrawals: 0,
      activeRequirements: 1,
    };
  }
  return {};
}

describe('ConsentCenterWorkspace', () => {
  it('renders summary, templates, requirements and audit tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ConsentCenterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Consent Center & Evidence')).toBe(true);
    expect(textIncludes(mounted.container, 'Active templates')).toBe(true);
    expect(textIncludes(mounted.container, 'General Surgery Consent')).toBe(true);

    await clickButton(mounted.container, 'Requirements');
    await flush();
    expect(textIncludes(mounted.container, 'Blood transfusion')).toBe(true);

    await clickButton(mounted.container, 'Audit');
    await flush();
    expect(textIncludes(mounted.container, 'CONSENT_SIGNED')).toBe(true);
    mounted.unmount();
  });

  it('creates a consent template', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ConsentCenterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Template code', 'TELE-01');
    await typeInto(mounted.container, 'Template title', 'Telemedicine Consent');
    await typeInto(mounted.container, 'Template language', 'hi');
    await clickButton(mounted.container, 'Create template');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/consent-center/templates' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      templateCode: 'TELE-01',
      title: 'Telemedicine Consent',
      languageCode: 'hi',
    });
    mounted.unmount();
  });

  it('signs a pending consent with a signer name', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ConsentCenterWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Consents');
    await flush();
    await typeInto(mounted.container, 'Signer name', 'Asha Rao');
    await clickButton(mounted.container, 'Mark signed');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/consent-center/consents/con1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'SIGNED', signedBy: 'Asha Rao' });
    mounted.unmount();
  });
});
