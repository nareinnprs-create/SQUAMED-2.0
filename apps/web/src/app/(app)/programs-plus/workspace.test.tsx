import { describe, expect, it } from 'vitest';
import { ProgramsPlusWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/programs-plus/hiv-ictc' && method === 'GET') {
    return [
      {
        id: 'hiv1',
        patientId: '11111111-1111-1111-1111-111111111111',
        testType: 'RAPID',
        result: 'REACTIVE',
        linkageStatus: null,
        status: 'TESTED',
        testedAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/programs-plus/hiv-ictc' && method === 'POST') return { id: 'hiv2' };
  if (path === '/programs-plus/hiv-ictc/hiv1/status' && method === 'PATCH') return { id: 'hiv1', status: 'LINKED_TO_CARE' };
  if (path === '/programs-plus/vector-borne' && method === 'GET') {
    return [
      {
        id: 'vec1',
        patientId: '11111111-1111-1111-1111-111111111111',
        disease: 'DENGUE',
        confirmation: 'NS1 positive',
        status: 'CONFIRMED',
        reportedToIdsp: false,
      },
    ];
  }
  if (path === '/programs-plus/vector-borne') return { id: 'vec2' };
  if (path === '/programs-plus/rabies') return method === 'GET' ? [] : { id: 'rab2' };
  if (path === '/programs-plus/hepatitis') return method === 'GET' ? [] : { id: 'hep2' };
  if (path === '/programs-plus/sti') return method === 'GET' ? [] : { id: 'sti2' };
  if (path === '/programs-plus/aefi') return method === 'GET' ? [] : { id: 'aefi2' };
  if (path === '/programs-plus/nppcd') return method === 'GET' ? [] : { id: 'np2' };
  if (path === '/programs-plus/rare-disease') return method === 'GET' ? [] : { id: 'rd2' };
  if (path === '/programs-plus/hwc-visits') return method === 'GET' ? [] : { id: 'hw2' };
  if (path === '/programs-plus/nikshay') return method === 'GET' ? [] : { id: 'nik2' };
  if (path === '/programs-plus/telemanas-followup') return method === 'GET' ? [] : { id: 'tel2' };
  if (path === '/programs-plus/outbreak-alerts' && method === 'GET') {
    return [
      {
        id: 'out1',
        disease: 'DENGUE',
        location: 'Ward 4',
        casesCount: 12,
        status: 'OPEN',
        reportedAt: '2026-01-02T10:00:00Z',
      },
    ];
  }
  if (path === '/programs-plus/outbreak-alerts') return { id: 'out2' };
  if (path === '/programs-plus/summary') {
    return {
      hivReactive: 1,
      hivLinkedToCare: 0,
      vectorConfirmed: 1,
      vectorReportedIdsp: 0,
      rabiesTreating: 0,
      hepatitisConfirmed: 0,
      stiFollowUp: 0,
      aefiOpen: 0,
      nppcdReferred: 0,
      rareEnrolled: 0,
      hwcCompleted: 0,
      nikshayPending: 2,
      telemanasPlanned: 0,
      openOutbreakAlerts: 1,
    };
  }
  return {};
}

describe('ProgramsPlusWorkspace', () => {
  it('renders summary, HIV/ICTC and vector-borne tabs', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ProgramsPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'National Health Programs Plus')).toBe(true);
    expect(textIncludes(mounted.container, 'HIV reactive')).toBe(true);
    expect(textIncludes(mounted.container, 'Nikshay pending')).toBe(true);
    expect(textIncludes(mounted.container, 'RAPID')).toBe(true);
    await clickButton(mounted.container, 'Vector-borne');
    await flush();
    expect(textIncludes(mounted.container, 'NS1 positive')).toBe(true);
    await clickButton(mounted.container, 'Outbreak alerts');
    await flush();
    expect(textIncludes(mounted.container, 'Ward 4')).toBe(true);
    mounted.unmount();
  });

  it('records an HIV/ICTC test', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ProgramsPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'HIV patient ID', '11111111-1111-1111-1111-111111111111');
    await typeInto(mounted.container, 'HIV test type', 'ELISA');
    await clickButton(mounted.container, 'Record HIV test');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/programs-plus/hiv-ictc' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      testType: 'ELISA',
      result: 'REACTIVE',
    });
    mounted.unmount();
  });

  it('links an HIV/ICTC test to care', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<ProgramsPlusWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Link to care');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/programs-plus/hiv-ictc/hiv1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ status: 'LINKED_TO_CARE', linkageStatus: 'LINKED' });
    mounted.unmount();
  });
});
