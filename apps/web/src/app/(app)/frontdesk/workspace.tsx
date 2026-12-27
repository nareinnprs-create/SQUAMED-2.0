'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Button,
  ContentPanel,
  Input,
  PageHeader,
  Select,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { PatientSearchBox } from '@/components/ux/patient-search-box';
import { EntityPicker } from '@/components/ux/entity-picker';
import type { PickerOption } from '@/components/pickers/types';
import { useShellStore } from '@/lib/shell-store';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { EntityField, PatientContextBanner, StatusBadge, type StatusVariant } from './journey-ui';

const PRINT_TYPES = ['TOKEN', 'REGISTRATION', 'ADVANCE_RECEIPT', 'PASS'];
const WRITE_PERM = 'frontdeskflow:write:counter';
const SESSION_PERM = 'frontdeskflow:manage:session';

interface CounterSession {
  id: string;
  counterCode: string;
  staffId: string | null;
  openedAt: string | null;
  closedAt: string | null;
  status: string;
}

interface SearchLog {
  id: string;
  queryText: string;
  queryType: string;
  resultCount: number;
  status: string;
  searchedAt: string | null;
}

interface RegistrationDraft {
  id: string;
  fullName: string;
  phone: string | null;
  abhaAddress: string | null;
  gender: string | null;
  ageYears: number | null;
  address: string | null;
  status: string;
  patientId: string | null;
}

interface TokenIssue {
  id: string;
  patientId: string | null;
  department: string;
  tokenNo: string;
  counterCode: string | null;
  status: string;
  issuedAt: string | null;
  calledAt: string | null;
}

interface AdvanceCollection {
  id: string;
  patientId: string | null;
  amountInr: number;
  cashInr: number;
  upiInr: number;
  cardInr: number;
  receiptRef: string | null;
  status: string;
  collectedAt: string | null;
}

interface PrintJob {
  id: string;
  printType: string;
  referenceRef: string | null;
  status: string;
  printedAt: string | null;
}

interface Summary {
  openSessions: number;
  searchLogs: number;
  draftRegistrations: number;
  activeTokens: number;
  collectedAdvances: number;
  queuedPrints: number;
}

const emptySessionForm = { counterCode: '', staffId: '' };
const emptyDraftForm = { fullName: '', phone: '', abhaAddress: '', gender: '', ageYears: '', address: '' };
const emptyTokenForm = { patientId: '', department: '', tokenNo: '', counterCode: '' };
const emptyAdvanceForm = { patientId: '', amountInr: '', cashInr: '', upiInr: '', cardInr: '', receiptRef: '' };
const emptyPrintForm = { printType: 'TOKEN', referenceRef: '' };

function statusTone(status: string): StatusVariant {
  const upper = status.toUpperCase();
  if (['OPEN', 'REGISTERED', 'CALLED', 'COMPLETED', 'COLLECTED', 'PRINTED'].includes(upper)) return 'success';
  if (['CLOSED', 'ABANDONED', 'CANCELLED', 'REFUNDED', 'FAILED'].includes(upper)) return 'critical';
  if (['DRAFT', 'ISSUED', 'QUEUED'].includes(upper)) return 'warning';
  if (['SEARCHED'].includes(upper)) return 'information';
  return 'neutral';
}

export function FrontDeskWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('counter');
  const [sessions, setSessions] = useState<CounterSession[]>([]);
  const [searchLogs, setSearchLogs] = useState<SearchLog[]>([]);
  const [drafts, setDrafts] = useState<RegistrationDraft[]>([]);
  const [tokens, setTokens] = useState<TokenIssue[]>([]);
  const [advances, setAdvances] = useState<AdvanceCollection[]>([]);
  const [prints, setPrints] = useState<PrintJob[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [sessionForm, setSessionForm] = useState(emptySessionForm);
  const [draftForm, setDraftForm] = useState(emptyDraftForm);
  const [tokenForm, setTokenForm] = useState(emptyTokenForm);
  const [advanceForm, setAdvanceForm] = useState(emptyAdvanceForm);
  const [printForm, setPrintForm] = useState(emptyPrintForm);
  const [selectedPatient, setSelectedPatient] = useState<PickerOption | null>(null);
  const [tokenPatient, setTokenPatient] = useState<PickerOption | null>(null);
  const [advancePatient, setAdvancePatient] = useState<PickerOption | null>(null);
  const setActivePatient = useShellStore((state) => state.setPatient);

  const load = useCallback(async () => {
    try {
      const [se, sl, dr, tk, ad, pr, sum] = await Promise.all([
        apiFetch<CounterSession[]>('/front-desk/sessions').catch(() => [] as CounterSession[]),
        apiFetch<SearchLog[]>('/front-desk/search-log').catch(() => [] as SearchLog[]),
        apiFetch<RegistrationDraft[]>('/front-desk/registration-drafts').catch(() => [] as RegistrationDraft[]),
        apiFetch<TokenIssue[]>('/front-desk/tokens').catch(() => [] as TokenIssue[]),
        apiFetch<AdvanceCollection[]>('/front-desk/advances').catch(() => [] as AdvanceCollection[]),
        apiFetch<PrintJob[]>('/front-desk/prints').catch(() => [] as PrintJob[]),
        apiFetch<Summary>('/front-desk/summary').catch(() => null),
      ]);
      setSessions(Array.isArray(se) ? se : []);
      setSearchLogs(Array.isArray(sl) ? sl : []);
      setDrafts(Array.isArray(dr) ? dr : []);
      setTokens(Array.isArray(tk) ? tk : []);
      setAdvances(Array.isArray(ad) ? ad : []);
      setPrints(Array.isArray(pr) ? pr : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load front desk workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['frontdeskflow'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST') {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function createSession() {
    const ok = await act('/front-desk/sessions', 'session', {
      counterCode: sessionForm.counterCode,
      staffId: sessionForm.staffId || null,
    });
    if (ok) {
      setSessionForm(emptySessionForm);
      setNotice('Counter session opened.');
    }
  }

  async function createDraft() {
    const ok = await act('/front-desk/registration-drafts', 'draft', {
      fullName: draftForm.fullName,
      phone: draftForm.phone || null,
      abhaAddress: draftForm.abhaAddress || null,
      gender: draftForm.gender || null,
      ageYears: draftForm.ageYears ? Number(draftForm.ageYears) : null,
      address: draftForm.address || null,
    });
    if (ok) {
      setDraftForm(emptyDraftForm);
      setNotice('Registration draft saved.');
    }
  }

  async function createToken() {
    const ok = await act('/front-desk/tokens', 'token', {
      patientId: tokenForm.patientId || null,
      department: tokenForm.department,
      tokenNo: tokenForm.tokenNo,
      counterCode: tokenForm.counterCode || null,
    });
    if (ok) {
      setTokenForm(emptyTokenForm);
      setTokenPatient(null);
      setNotice('Token issued.');
    }
  }

  async function createAdvance() {
    const cash = Number(advanceForm.cashInr || 0);
    const upi = Number(advanceForm.upiInr || 0);
    const card = Number(advanceForm.cardInr || 0);
    const amount = advanceForm.amountInr ? Number(advanceForm.amountInr) : cash + upi + card;
    const ok = await act('/front-desk/advances', 'advance', {
      patientId: advanceForm.patientId || null,
      amountInr: amount,
      cashInr: cash,
      upiInr: upi,
      cardInr: card,
      receiptRef: advanceForm.receiptRef || null,
    });
    if (ok) {
      setAdvanceForm(emptyAdvanceForm);
      setAdvancePatient(null);
      setNotice('Advance collected.');
    }
  }

  async function createPrint() {
    const ok = await act('/front-desk/prints', 'print', {
      printType: printForm.printType,
      referenceRef: printForm.referenceRef || null,
    });
    if (ok) {
      setPrintForm(emptyPrintForm);
      setNotice('Print job queued.');
    }
  }

  async function logSearch(entry: { queryText: string; queryType: string; resultCount: number }) {
    await apiFetch('/front-desk/search-log', {
      method: 'POST',
      body: JSON.stringify({ queryText: entry.queryText, queryType: entry.queryType, resultCount: entry.resultCount }),
    }).catch(() => undefined);
    await load();
  }

  const cards = summary
    ? [
        { label: 'Open sessions', value: String(summary.openSessions ?? 0) },
        { label: 'Searches logged', value: String(summary.searchLogs ?? 0) },
        { label: 'Draft registrations', value: String(summary.draftRegistrations ?? 0) },
        { label: 'Active tokens', value: String(summary.activeTokens ?? 0) },
        { label: 'Collected advances', value: String(summary.collectedAdvances ?? 0) },
        { label: 'Queued prints', value: String(summary.queuedPrints ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Front Desk Counter')}
        description="Counter session, patient search, registration, token issue, advance collection and print jobs."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <PatientContextBanner />
        {summary ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 10 }}>
            {cards.map((card) => (
              <ContentPanel key={card.label}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{card.label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{card.value}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="counter">Counter</TabsTrigger>
            <TabsTrigger value="search-log">Search log</TabsTrigger>
            <TabsTrigger value="registration">Registration</TabsTrigger>
            <TabsTrigger value="tokens">Tokens</TabsTrigger>
            <TabsTrigger value="advances">Advances</TabsTrigger>
            <TabsTrigger value="prints">Prints</TabsTrigger>
          </TabsList>

          <TabsContent value="counter">
            <Stack gap={16}>
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Patient search</h2>
                <PatientSearchBox
                  apiFetch={apiFetch}
                  onSelect={(patient) => {
                    const option: PickerOption = {
                      id: patient.id,
                      label: patient.displayName ?? patient.id,
                      subtitle: patient.mrn ? `MRN ${patient.mrn}` : null,
                    };
                    setSelectedPatient(option);
                    setTokenPatient(option);
                    setAdvancePatient(option);
                    setTokenForm((f) => ({ ...f, patientId: patient.id }));
                    setAdvanceForm((f) => ({ ...f, patientId: patient.id }));
                    setActivePatient({ id: patient.id, name: option.label, mrn: patient.mrn ?? '' });
                    setNotice(`Selected ${option.label}.`);
                  }}
                  onRegisterNew={(query) => {
                    setDraftForm((f) => ({ ...f, fullName: query }));
                    setTab('registration');
                  }}
                  onSearchLogged={(entry) => void logSearch(entry)}
                />
                {selectedPatient ? (
                  <div style={{ marginTop: 8, fontSize: 13 }}>
                    Selected patient: <strong>{selectedPatient.label}</strong>
                    <span style={{ color: 'var(--sq-fg-muted)' }}> ({selectedPatient.id})</span>
                  </div>
                ) : null}
              </ContentPanel>

              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Counter</TableHead>
                      <TableHead>Staff</TableHead>
                      <TableHead>Opened</TableHead>
                      <TableHead>Closed</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {sessions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No counter sessions yet — open the first session below.</TableCell>
                      </TableRow>
                    ) : null}
                    {sessions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.counterCode}</TableCell>
                        <TableCell>{row.staffId ? row.staffId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.openedAt ?? '-'}</TableCell>
                        <TableCell>{row.closedAt ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf={SESSION_PERM}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'OPEN' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `session-${row.id}`}
                                  onClick={() =>
                                    void act(`/front-desk/sessions/${row.id}/status`, `session-${row.id}`, { status: 'CLOSED' }, 'PATCH')
                                  }
                                >
                                  Close session
                                </Button>
                              ) : null}
                              {row.status === 'CLOSED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `session-${row.id}`}
                                  onClick={() =>
                                    void act(`/front-desk/sessions/${row.id}/status`, `session-${row.id}`, { status: 'OPEN' }, 'PATCH')
                                  }
                                >
                                  Reopen session
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf={SESSION_PERM}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Open counter session</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Counter code"
                        value={sessionForm.counterCode}
                        onChange={(e) => setSessionForm({ ...sessionForm, counterCode: e.target.value })}
                      />
                      <EntityField
                        apiFetch={apiFetch}
                        kind="staff"
                        label="Staff"
                        value={sessionForm.staffId}
                        onChange={(staffId) => setSessionForm({ ...sessionForm, staffId })}
                      />
                    </div>
                    <div>
                      <Button disabled={busy === 'session' || !sessionForm.counterCode.trim()} onClick={() => void createSession()}>
                        Open session
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="search-log">
            <ContentPanel>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Query</TableHead>
                    <TableHead>Type</TableHead>
                    <TableHead>Results</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Searched at</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {searchLogs.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={5}>No searches logged yet — search for a patient from the Counter tab.</TableCell>
                    </TableRow>
                  ) : null}
                  {searchLogs.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.queryText}</TableCell>
                      <TableCell>{row.queryType}</TableCell>
                      <TableCell>{row.resultCount}</TableCell>
                      <TableCell>
                        <StatusBadge status={row.status} variant={statusTone(row.status)} />
                      </TableCell>
                      <TableCell>{row.searchedAt ?? '-'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </TabsContent>

          <TabsContent value="registration">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Name</TableHead>
                      <TableHead>Phone</TableHead>
                      <TableHead>ABHA address</TableHead>
                      <TableHead>Gender</TableHead>
                      <TableHead>Age</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {drafts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No registration drafts yet — create the first draft below.</TableCell>
                      </TableRow>
                    ) : null}
                    {drafts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.fullName}</TableCell>
                        <TableCell>{row.phone ?? '-'}</TableCell>
                        <TableCell>{row.abhaAddress ?? '-'}</TableCell>
                        <TableCell>{row.gender ?? '-'}</TableCell>
                        <TableCell>{row.ageYears ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `draft-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/front-desk/registration-drafts/${row.id}/status`,
                                        `draft-${row.id}`,
                                        { status: 'REGISTERED' },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Mark registered
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `draft-${row.id}`}
                                    onClick={() =>
                                      void act(
                                        `/front-desk/registration-drafts/${row.id}/status`,
                                        `draft-${row.id}`,
                                        { status: 'ABANDONED' },
                                        'PATCH',
                                      )
                                    }
                                  >
                                    Abandon
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf={WRITE_PERM}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New registration draft</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Full name"
                        value={draftForm.fullName}
                        onChange={(e) => setDraftForm({ ...draftForm, fullName: e.target.value })}
                      />
                      <Input
                        label="Phone"
                        value={draftForm.phone}
                        onChange={(e) => setDraftForm({ ...draftForm, phone: e.target.value })}
                      />
                      <Input
                        label="ABHA address"
                        value={draftForm.abhaAddress}
                        onChange={(e) => setDraftForm({ ...draftForm, abhaAddress: e.target.value })}
                      />
                      <Select
                        label="Gender"
                        value={draftForm.gender}
                        onChange={(e) => setDraftForm({ ...draftForm, gender: e.target.value })}
                      >
                        <option value="">Select</option>
                        <option value="MALE">MALE</option>
                        <option value="FEMALE">FEMALE</option>
                        <option value="OTHER">OTHER</option>
                      </Select>
                      <Input
                        label="Age (years)"
                        value={draftForm.ageYears}
                        onChange={(e) => setDraftForm({ ...draftForm, ageYears: e.target.value })}
                      />
                    </div>
                    <Textarea
                      label="Address"
                      value={draftForm.address}
                      onChange={(e) => setDraftForm({ ...draftForm, address: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'draft' || !draftForm.fullName.trim()} onClick={() => void createDraft()}>
                        Save draft
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="tokens">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Token</TableHead>
                      <TableHead>Department</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Counter</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Issued at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {tokens.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No tokens issued yet — issue the first token below.</TableCell>
                      </TableRow>
                    ) : null}
                    {tokens.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.tokenNo}</TableCell>
                        <TableCell>{row.department}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.counterCode ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.issuedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ISSUED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `token-${row.id}`}
                                  onClick={() =>
                                    void act(`/front-desk/tokens/${row.id}/status`, `token-${row.id}`, { status: 'CALLED' }, 'PATCH')
                                  }
                                >
                                  Call token
                                </Button>
                              ) : null}
                              {row.status === 'CALLED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `token-${row.id}`}
                                  onClick={() =>
                                    void act(`/front-desk/tokens/${row.id}/status`, `token-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                  }
                                >
                                  Complete token
                                </Button>
                              ) : null}
                              {['ISSUED', 'CALLED'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `token-${row.id}`}
                                  onClick={() =>
                                    void act(`/front-desk/tokens/${row.id}/status`, `token-${row.id}`, { status: 'CANCELLED' }, 'PATCH')
                                  }
                                >
                                  Cancel token
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf={WRITE_PERM}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Issue token</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <EntityPicker
                        apiFetch={apiFetch}
                        kind="patients"
                        label="Token patient"
                        value={tokenPatient}
                        onChange={(option) => {
                          setTokenPatient(option);
                          setTokenForm({ ...tokenForm, patientId: option?.id ?? '' });
                          if (option) setActivePatient({ id: option.id, name: option.label, mrn: option.subtitle?.replace(/^MRN\s+/i, '') ?? '' });
                        }}
                      />
                      <Input
                        label="Department"
                        value={tokenForm.department}
                        onChange={(e) => setTokenForm({ ...tokenForm, department: e.target.value })}
                      />
                      <Input
                        label="Token no"
                        value={tokenForm.tokenNo}
                        onChange={(e) => setTokenForm({ ...tokenForm, tokenNo: e.target.value })}
                      />
                      <Input
                        label="Token counter code"
                        value={tokenForm.counterCode}
                        onChange={(e) => setTokenForm({ ...tokenForm, counterCode: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'token' || !tokenForm.department.trim() || !tokenForm.tokenNo.trim()}
                        onClick={() => void createToken()}
                      >
                        Issue token
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="advances">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Amount (INR)</TableHead>
                      <TableHead>Cash</TableHead>
                      <TableHead>UPI</TableHead>
                      <TableHead>Card</TableHead>
                      <TableHead>Receipt</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {advances.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No advances collected yet — collect the first advance below.</TableCell>
                      </TableRow>
                    ) : null}
                    {advances.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.amountInr}</TableCell>
                        <TableCell>{row.cashInr}</TableCell>
                        <TableCell>{row.upiInr}</TableCell>
                        <TableCell>{row.cardInr}</TableCell>
                        <TableCell>{row.receiptRef ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>
                          <Can anyOf={WRITE_PERM}>
                            {row.status === 'COLLECTED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `advance-${row.id}`}
                                onClick={() =>
                                  void act(`/front-desk/advances/${row.id}/status`, `advance-${row.id}`, { status: 'REFUNDED' }, 'PATCH')
                                }
                              >
                                Refund advance
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf={WRITE_PERM}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Collect advance</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <EntityPicker
                        apiFetch={apiFetch}
                        kind="patients"
                        label="Advance patient"
                        value={advancePatient}
                        onChange={(option) => {
                          setAdvancePatient(option);
                          setAdvanceForm({ ...advanceForm, patientId: option?.id ?? '' });
                          if (option) setActivePatient({ id: option.id, name: option.label, mrn: option.subtitle?.replace(/^MRN\s+/i, '') ?? '' });
                        }}
                      />
                      <Input
                        label="Amount (INR)"
                        value={advanceForm.amountInr}
                        onChange={(e) => setAdvanceForm({ ...advanceForm, amountInr: e.target.value })}
                      />
                      <Input
                        label="Cash (INR)"
                        value={advanceForm.cashInr}
                        onChange={(e) => setAdvanceForm({ ...advanceForm, cashInr: e.target.value })}
                      />
                      <Input
                        label="UPI (INR)"
                        value={advanceForm.upiInr}
                        onChange={(e) => setAdvanceForm({ ...advanceForm, upiInr: e.target.value })}
                      />
                      <Input
                        label="Card (INR)"
                        value={advanceForm.cardInr}
                        onChange={(e) => setAdvanceForm({ ...advanceForm, cardInr: e.target.value })}
                      />
                      <Input
                        label="Receipt ref"
                        value={advanceForm.receiptRef}
                        onChange={(e) => setAdvanceForm({ ...advanceForm, receiptRef: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'advance' ||
                          !(Number(advanceForm.amountInr || 0) > 0 || Number(advanceForm.cashInr || 0) + Number(advanceForm.upiInr || 0) + Number(advanceForm.cardInr || 0) > 0)
                        }
                        onClick={() => void createAdvance()}
                      >
                        Collect advance
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="prints">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Type</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Printed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {prints.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No print jobs yet — queue the first print below.</TableCell>
                      </TableRow>
                    ) : null}
                    {prints.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.printType}</TableCell>
                        <TableCell>{row.referenceRef ?? '-'}</TableCell>
                        <TableCell>
                          <StatusBadge status={row.status} variant={statusTone(row.status)} />
                        </TableCell>
                        <TableCell>{row.printedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'QUEUED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `print-${row.id}`}
                                    onClick={() =>
                                      void act(`/front-desk/prints/${row.id}/status`, `print-${row.id}`, { status: 'PRINTED' }, 'PATCH')
                                    }
                                  >
                                    Mark printed
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `print-${row.id}`}
                                    onClick={() =>
                                      void act(`/front-desk/prints/${row.id}/status`, `print-${row.id}`, { status: 'FAILED' }, 'PATCH')
                                    }
                                  >
                                    Mark failed
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf={WRITE_PERM}>
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Queue print job</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select
                        label="Print type"
                        value={printForm.printType}
                        onChange={(e) => setPrintForm({ ...printForm, printType: e.target.value })}
                      >
                        {PRINT_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Print reference"
                        value={printForm.referenceRef}
                        onChange={(e) => setPrintForm({ ...printForm, referenceRef: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button disabled={busy === 'print'} onClick={() => void createPrint()}>
                        Queue print
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
