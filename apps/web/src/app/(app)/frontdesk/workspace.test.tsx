import { beforeEach, describe, expect, it } from 'vitest';
import { FrontDeskWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';
import { useShellStore } from '@/lib/shell-store';
import { selectPickerOption } from './picker-test-helper';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path.startsWith('/patients')) {
    return [
      {
        id: '11111111-1111-1111-1111-111111111111',
        mrn: 'MRN-1001',
        firstName: 'Asha',
        lastName: 'Rao',
        phone: '9876543210',
      },
    ];
  }
  if (path === '/front-desk/sessions' && method === 'GET') {
    return [
      {
        id: 's1',
        counterCode: 'C-01',
        staffId: null,
        openedAt: '2026-01-01T09:00:00Z',
        closedAt: null,
        status: 'OPEN',
      },
    ];
  }
  if (path === '/front-desk/sessions' && method === 'POST') return { id: 's2' };
  if (path.startsWith('/front-desk/sessions/') && method === 'PATCH') return { id: 's1', status: 'CLOSED' };
  if (path === '/front-desk/search-log' && method === 'GET') {
    return [
      {
        id: 'sl1',
        queryText: '9876543210',
        queryType: 'PHONE',
        resultCount: 1,
        status: 'SEARCHED',
        searchedAt: '2026-01-01T09:05:00Z',
      },
    ];
  }
  if (path === '/front-desk/search-log' && method === 'POST') return { id: 'sl2' };
  if (path === '/front-desk/registration-drafts' && method === 'GET') {
    return [
      {
        id: 'd1',
        fullName: 'Ravi Kumar',
        phone: '9123456780',
        abhaAddress: null,
        gender: 'MALE',
        ageYears: 42,
        address: null,
        status: 'DRAFT',
        patientId: null,
      },
    ];
  }
  if (path === '/front-desk/registration-drafts' && method === 'POST') return { id: 'd2' };
  if (path.startsWith('/front-desk/registration-drafts/') && method === 'PATCH') return { id: 'd1', status: 'REGISTERED' };
  if (path === '/front-desk/tokens' && method === 'GET') {
    return [
      {
        id: 't1',
        patientId: null,
        department: 'General Medicine',
        tokenNo: 'GM-12',
        counterCode: 'C-01',
        status: 'ISSUED',
        issuedAt: '2026-01-01T09:10:00Z',
        calledAt: null,
      },
    ];
  }
  if (path === '/front-desk/tokens' && method === 'POST') return { id: 't2' };
  if (path.startsWith('/front-desk/tokens/') && method === 'PATCH') return { id: 't1', status: 'CALLED' };
  if (path === '/front-desk/advances' && method === 'GET') return [];
  if (path === '/front-desk/advances' && method === 'POST') return { id: 'a1' };
  if (path === '/front-desk/prints' && method === 'GET') return [];
  if (path === '/front-desk/prints' && method === 'POST') return { id: 'p1' };
  if (path === '/front-desk/summary') {
    return {
      openSessions: 1,
      searchLogs: 1,
      draftRegistrations: 1,
      activeTokens: 1,
      collectedAdvances: 0,
      queuedPrints: 0,
    };
  }
  return {};
}

beforeEach(() => {
  window.localStorage.clear();
  window.sessionStorage.clear();
  useShellStore.setState({ locale: 'en', hospitalId: null, activePatient: null, activeVisit: null });
});

describe('FrontDeskWorkspace', () => {
  it('renders summary, sessions and search log tab', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FrontDeskWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Front Desk Counter')).toBe(true);
    expect(textIncludes(mounted.container, 'Open sessions')).toBe(true);
    expect(textIncludes(mounted.container, 'C-01')).toBe(true);
    await clickButton(mounted.container, 'Search log');
    await flush();
    expect(textIncludes(mounted.container, '9876543210')).toBe(true);
    mounted.unmount();
  });

  it('opens a counter session', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FrontDeskWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Counter code', 'C-02');
    await clickButton(mounted.container, 'Open session');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/front-desk/sessions' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({ counterCode: 'C-02' });
    mounted.unmount();
  });

  it('searches a patient, logs the search and opens registration tab', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FrontDeskWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Patient search', '9876543210');
    await clickButton(mounted.container, 'Search');
    await flush();
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    const logCall = fixture.calls.find((c) => c.path === '/front-desk/search-log' && c.options?.method === 'POST');
    expect(logCall).toBeTruthy();
    expect(JSON.parse(String(logCall?.options?.body))).toMatchObject({
      queryText: '9876543210',
      queryType: 'PHONE',
      resultCount: 1,
    });

    await clickButton(mounted.container, 'Register new patient');
    await flush();
    expect(textIncludes(mounted.container, 'New registration draft')).toBe(true);
    mounted.unmount();
  });

  it('creates a registration draft and marks it registered', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FrontDeskWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Registration');
    await flush();
    expect(textIncludes(mounted.container, 'Ravi Kumar')).toBe(true);
    await typeInto(mounted.container, 'Full name', 'Meera Nair');
    await typeInto(mounted.container, 'Phone', '9000012345');
    await clickButton(mounted.container, 'Save draft');
    await flush();
    const createCall = fixture.calls.find((c) => c.path === '/front-desk/registration-drafts' && c.options?.method === 'POST');
    expect(createCall).toBeTruthy();
    expect(JSON.parse(String(createCall?.options?.body))).toMatchObject({
      fullName: 'Meera Nair',
      phone: '9000012345',
    });

    await clickButton(mounted.container, 'Mark registered');
    await flush();
    const patchCall = fixture.calls.find(
      (c) => c.path === '/front-desk/registration-drafts/d1/status' && c.options?.method === 'PATCH',
    );
    expect(patchCall).toBeTruthy();
    expect(JSON.parse(String(patchCall?.options?.body))).toMatchObject({ status: 'REGISTERED' });
    mounted.unmount();
  });

  it('calls a token and collects an advance', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FrontDeskWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Tokens');
    await flush();
    expect(textIncludes(mounted.container, 'GM-12')).toBe(true);
    await clickButton(mounted.container, 'Call token');
    await flush();
    const tokenCall = fixture.calls.find((c) => c.path === '/front-desk/tokens/t1/status' && c.options?.method === 'PATCH');
    expect(tokenCall).toBeTruthy();
    expect(JSON.parse(String(tokenCall?.options?.body))).toMatchObject({ status: 'CALLED' });

    await clickButton(mounted.container, 'Advances');
    await flush();
    await typeInto(mounted.container, 'Amount (INR)', '500');
    await typeInto(mounted.container, 'Cash (INR)', '500');
    await typeInto(mounted.container, 'Receipt ref', 'RCPT-9');
    await clickButton(mounted.container, 'Collect advance');
    await flush();
    const advanceCall = fixture.calls.find((c) => c.path === '/front-desk/advances' && c.options?.method === 'POST');
    expect(advanceCall).toBeTruthy();
    expect(JSON.parse(String(advanceCall?.options?.body))).toMatchObject({
      amountInr: 500,
      cashInr: 500,
      upiInr: 0,
      cardInr: 0,
      receiptRef: 'RCPT-9',
    });
    mounted.unmount();
  });

  it('issues a token for a patient selected from the picker', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<FrontDeskWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await clickButton(mounted.container, 'Tokens');
    await flush();
    await selectPickerOption(mounted.container, 'Token patient', 'Asha', 'Asha Rao');
    expect(textIncludes(mounted.container, 'Asha Rao')).toBe(true);
    expect(textIncludes(mounted.container, '11111111-1111-1111-1111-111111111111')).toBe(true);
    await typeInto(mounted.container, 'Department', 'General Medicine');
    await typeInto(mounted.container, 'Token no', 'GM-13');
    await clickButton(mounted.container, 'Issue token');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/front-desk/tokens' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      patientId: '11111111-1111-1111-1111-111111111111',
      department: 'General Medicine',
      tokenNo: 'GM-13',
    });
    mounted.unmount();
  });
});
