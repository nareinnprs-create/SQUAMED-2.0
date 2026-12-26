import { describe, expect, it } from 'vitest';
import { CompliancePlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (method !== 'GET') return { id: 'ok' };
  if (path === '/compliance-plus/nabh-evidence') {
    return [
      {
        id: 'n1',
        standardCode: 'NABH-CS-01',
        chapter: 'Care Standards',
        period: '2026-Q1',
        evidenceRef: 'EVID-001',
        status: 'DRAFT',
        submittedAt: null,
      },
    ];
  }
  if (path === '/compliance-plus/calendar') {
    return [
      {
        id: 'c1',
        complianceCode: 'BMW-ANNUAL',
        title: 'Biomedical waste annual return',
        dueDate: '2026-03-31',
        owner: 'Infection Control',
        status: 'PENDING',
        completedAt: null,
      },
    ];
  }
  if (path === '/compliance-plus/mm-cases') {
    return [
      {
        id: 'm1',
        patientId: null,
        caseDate: '2026-01-10',
        diagnosis: 'Post-op sepsis',
        discussionSummary: 'Reviewed',
        actionItems: 'Audit bundle',
        status: 'OPEN',
        closedAt: null,
      },
    ];
  }
  if (path === '/compliance-plus/outcome-registry') {
    return [
      {
        id: 'r1',
        registryCode: 'TOTAL_KNEE',
        patientId: null,
        procedureOrCondition: 'Total knee replacement',
        outcome: 'Improved',
        recordedAt: '2026-01-12T10:00:00Z',
        status: 'ENROLLED',
      },
    ];
  }
  if (path === '/compliance-plus/pv-events') {
    return [
      {
        id: 'p1',
        patientId: null,
        drugOrDevice: 'Ceftriaxone',
        eventType: 'ADR',
        severity: 'MODERATE',
        description: 'Rash',
        status: 'REPORTED',
        reportedToAuthority: false,
      },
    ];
  }
  if (path === '/compliance-plus/rule-versions') {
    return [
      {
        id: 'rv1',
        ruleCode: 'PCPNDT',
        title: 'PCPNDT Amendment',
        effectiveFrom: '2026-01-01',
        effectiveTo: null,
        status: 'ACTIVE',
      },
    ];
  }
  if (path === '/compliance-plus/alerts') {
    return [
      {
        id: 'a1',
        ruleCode: 'PCPNDT',
        title: 'New PCPNDT reporting window',
        impactAssessment: 'Update form F',
        status: 'OPEN',
        acknowledgedBy: null,
        acknowledgedAt: null,
      },
    ];
  }
  if (path === '/compliance-plus/statutory-submissions') {
    return [
      {
        id: 's1',
        submissionType: 'BMW',
        period: '2026-01',
        status: 'PENDING',
        submittedAt: null,
        referenceNo: null,
      },
    ];
  }
  if (path === '/compliance-plus/pcpndt-forms') {
    return [
      {
        id: 'pc1',
        patientId: null,
        formType: 'F',
        registrationNo: 'REG-001',
        status: 'DRAFT',
        submittedAt: null,
      },
    ];
  }
  if (path === '/compliance-plus/mtp-records') {
    return [
      {
        id: 'mtp1',
        patientId: null,
        gestationWeeks: 8,
        approvalRef: 'MTP-APP-1',
        status: 'PENDING',
        approvedBy: null,
        approvedAt: null,
      },
    ];
  }
  if (path === '/compliance-plus/birth-death-reports') {
    return [
      {
        id: 'bd1',
        patientId: null,
        reportType: 'BIRTH',
        municipalRef: 'MUN-001',
        status: 'PENDING',
        reportedAt: null,
      },
    ];
  }
  if (path === '/compliance-plus/inspection-evidence') {
    return [
      {
        id: 'i1',
        licenceType: 'AERB',
        evidenceRef: 'AERB-2026',
        validUntil: '2026-12-31',
        status: 'VALID',
      },
    ];
  }
  if (path === '/compliance-plus/summary') {
    return {
      pendingNabhEvidence: 2,
      openCalendarItems: 1,
      openMmCases: 1,
      activeRegistryEntries: 3,
      openPvEvents: 1,
      activeRuleVersions: 2,
      openAlerts: 1,
      pendingSubmissions: 1,
      pendingPcpndtForms: 1,
      pendingMtpRecords: 1,
      pendingBirthDeathReports: 1,
      expiringLicences: 1,
    };
  }
  return [];
}

describe('CompliancePlusWorkspace', () => {
  it('renders summary, NABH evidence and other tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CompliancePlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Pending NABH evidence')).toBe(true);
    expect(textIncludes(mounted.container, 'Expiring licences')).toBe(true);
    expect(textIncludes(mounted.container, 'NABH-CS-01')).toBe(true);
    await clickButton(mounted.container, 'Calendar');
    await flush();
    expect(textIncludes(mounted.container, 'Biomedical waste annual return')).toBe(true);
    await clickButton(mounted.container, 'PV & device vigilance');
    await flush();
    expect(textIncludes(mounted.container, 'Ceftriaxone')).toBe(true);
    mounted.unmount();
  });

  it('creates NABH evidence and submits it', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CompliancePlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Standard code', 'NABH-IPC-02');
    await typeInto(mounted.container, 'Period', '2026-Q2');
    await typeInto(mounted.container, 'Evidence ref', 'EVID-009');
    await clickButton(mounted.container, 'Create NABH evidence');
    await flush();

    const create = fixture.calls.find((c) => c.path === '/compliance-plus/nabh-evidence' && c.options?.method === 'POST');
    expect(create).toBeTruthy();
    expect(JSON.parse(String(create?.options?.body))).toMatchObject({
      standardCode: 'NABH-IPC-02',
      period: '2026-Q2',
      evidenceRef: 'EVID-009',
    });

    await clickButton(mounted.container, 'Submit');
    await flush();
    const submit = fixture.calls.find(
      (c) => c.path === '/compliance-plus/nabh-evidence/n1/status' && c.options?.method === 'PATCH',
    );
    expect(submit).toBeTruthy();
    expect(JSON.parse(String(submit?.options?.body))).toEqual({ status: 'SUBMITTED' });
    mounted.unmount();
  });

  it('acknowledges a regulatory alert', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<CompliancePlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Alerts');
    await flush();
    expect(textIncludes(mounted.container, 'New PCPNDT reporting window')).toBe(true);
    await clickButton(mounted.container, 'Acknowledge');
    await flush();

    const ack = fixture.calls.find((c) => c.path === '/compliance-plus/alerts/a1/status' && c.options?.method === 'PATCH');
    expect(ack).toBeTruthy();
    expect(JSON.parse(String(ack?.options?.body))).toEqual({ status: 'ACKNOWLEDGED' });
    mounted.unmount();
  });
});
