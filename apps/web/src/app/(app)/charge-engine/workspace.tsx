'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import type { PickerOption } from '@/components/pickers/types';
import { EntityPicker } from '@/components/ux/entity-picker';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface EventType {
  id: string;
  eventCode: string;
  name: string;
  defaultPriceInr: number | null;
  taxPct: number;
  status: string;
}

interface ChargeEvent {
  id: string;
  patientId: string;
  encounterId: string | null;
  eventCode: string;
  sourceRef: string | null;
  quantity: number;
  unitPriceInr: number;
  totalInr: number;
  status: string;
  capturedAt: string | null;
}

interface Posting {
  id: string;
  chargeEventId: string | null;
  invoiceRef: string | null;
  status: string;
  postedAt: string | null;
}

interface Reversal {
  id: string;
  chargeEventId: string | null;
  reason: string | null;
  status: string;
  reversedAt: string | null;
}

interface ChargeRule {
  id: string;
  eventCode: string;
  payerCode: string | null;
  priceInr: number;
  status: string;
}

interface Reconciliation {
  id: string;
  businessDate: string;
  totalChargesInr: number;
  totalBilledInr: number;
  varianceInr: number;
  status: string;
  reconciledAt: string | null;
}

interface Summary {
  activeEventTypes: number;
  capturedEvents: number;
  postedEvents: number;
  reversedEvents: number;
  postedPostings: number;
  failedPostings: number;
  postedReversals: number;
  activeRules: number;
  openReconciliations: number;
  varianceReconciliations: number;
}

const emptyEventTypeForm = { eventCode: '', name: '', defaultPriceInr: '', taxPct: '0' };
const emptyEventForm = { patientId: '', encounterId: '', eventCode: '', sourceRef: '', quantity: '1', unitPriceInr: '' };
const emptyPostingForm = { chargeEventId: '', invoiceRef: '' };
const emptyReversalForm = { chargeEventId: '', reason: '' };
const emptyRuleForm = { eventCode: '', payerCode: '', priceInr: '' };
const emptyRecForm = { businessDate: '', totalChargesInr: '', totalBilledInr: '' };

function PatientPickerField({
  apiFetch,
  label,
  value,
  onChange,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  label: string;
  value: string;
  onChange: (id: string) => void;
}) {
  const [selected, setSelected] = useState<PickerOption | null>(null);
  return (
    <EntityPicker
      apiFetch={apiFetch}
      kind="patients"
      label={label}
      value={selected && selected.id === value ? selected : null}
      onChange={(option) => {
        setSelected(option);
        onChange(option?.id ?? '');
      }}
    />
  );
}

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'POSTED', 'RECONCILED'].includes(upper)) return 'success';
  if (['FAILED', 'REVERSED', 'VARIANCE'].includes(upper)) return 'critical';
  if (['CAPTURED', 'OPEN'].includes(upper)) return 'warning';
  if (['INACTIVE'].includes(upper)) return 'neutral';
  return 'neutral';
}

export function ChargeEngineWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('event-types');
  const [eventTypes, setEventTypes] = useState<EventType[]>([]);
  const [events, setEvents] = useState<ChargeEvent[]>([]);
  const [postings, setPostings] = useState<Posting[]>([]);
  const [reversals, setReversals] = useState<Reversal[]>([]);
  const [rules, setRules] = useState<ChargeRule[]>([]);
  const [reconciliations, setReconciliations] = useState<Reconciliation[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [eventTypeForm, setEventTypeForm] = useState(emptyEventTypeForm);
  const [eventForm, setEventForm] = useState(emptyEventForm);
  const [postingForm, setPostingForm] = useState(emptyPostingForm);
  const [reversalForm, setReversalForm] = useState(emptyReversalForm);
  const [ruleForm, setRuleForm] = useState(emptyRuleForm);
  const [recForm, setRecForm] = useState(emptyRecForm);

  const load = useCallback(async () => {
    try {
      const [types, evs, posts, revs, rls, recs, sum] = await Promise.all([
        apiFetch<EventType[]>('/charge-engine/event-types').catch(() => [] as EventType[]),
        apiFetch<ChargeEvent[]>('/charge-engine/events').catch(() => [] as ChargeEvent[]),
        apiFetch<Posting[]>('/charge-engine/postings').catch(() => [] as Posting[]),
        apiFetch<Reversal[]>('/charge-engine/reversals').catch(() => [] as Reversal[]),
        apiFetch<ChargeRule[]>('/charge-engine/charge-rules').catch(() => [] as ChargeRule[]),
        apiFetch<Reconciliation[]>('/charge-engine/reconciliation').catch(() => [] as Reconciliation[]),
        apiFetch<Summary>('/charge-engine/summary').catch(() => null),
      ]);
      setEventTypes(Array.isArray(types) ? types : []);
      setEvents(Array.isArray(evs) ? evs : []);
      setPostings(Array.isArray(posts) ? posts : []);
      setReversals(Array.isArray(revs) ? revs : []);
      setRules(Array.isArray(rls) ? rls : []);
      setReconciliations(Array.isArray(recs) ? recs : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load charge capture engine');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['chargeengine'], load);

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

  async function createEventType() {
    const ok = await act('/charge-engine/event-types', 'event-type', {
      eventCode: eventTypeForm.eventCode,
      name: eventTypeForm.name,
      defaultPriceInr: eventTypeForm.defaultPriceInr.trim() ? Number(eventTypeForm.defaultPriceInr) : null,
      taxPct: Number(eventTypeForm.taxPct || '0'),
    });
    if (ok) {
      setEventTypeForm(emptyEventTypeForm);
      setNotice('Event type saved.');
    }
  }

  async function createEvent() {
    const ok = await act('/charge-engine/events', 'event', {
      patientId: eventForm.patientId,
      encounterId: eventForm.encounterId.trim() || null,
      eventCode: eventForm.eventCode,
      sourceRef: eventForm.sourceRef.trim() || null,
      quantity: Number(eventForm.quantity || '1'),
      unitPriceInr: Number(eventForm.unitPriceInr),
    });
    if (ok) {
      setEventForm(emptyEventForm);
      setNotice('Charge event captured.');
    }
  }

  async function createPosting() {
    const ok = await act('/charge-engine/postings', 'posting', {
      chargeEventId: postingForm.chargeEventId.trim() || null,
      invoiceRef: postingForm.invoiceRef.trim() || null,
    });
    if (ok) {
      setPostingForm(emptyPostingForm);
      setNotice('Posting recorded.');
    }
  }

  async function createReversal() {
    const ok = await act('/charge-engine/reversals', 'reversal', {
      chargeEventId: reversalForm.chargeEventId.trim() || null,
      reason: reversalForm.reason.trim() || null,
    });
    if (ok) {
      setReversalForm(emptyReversalForm);
      setNotice('Reversal recorded.');
    }
  }

  async function createRule() {
    const ok = await act('/charge-engine/charge-rules', 'rule', {
      eventCode: ruleForm.eventCode,
      payerCode: ruleForm.payerCode.trim() || null,
      priceInr: Number(ruleForm.priceInr),
    });
    if (ok) {
      setRuleForm(emptyRuleForm);
      setNotice('Charge rule saved.');
    }
  }

  async function createReconciliation() {
    const ok = await act('/charge-engine/reconciliation', 'reconciliation', {
      businessDate: recForm.businessDate,
      totalChargesInr: Number(recForm.totalChargesInr || '0'),
      totalBilledInr: Number(recForm.totalBilledInr || '0'),
    });
    if (ok) {
      setRecForm(emptyRecForm);
      setNotice('Reconciliation created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active event types', value: String(summary.activeEventTypes ?? 0) },
        { label: 'Captured events', value: String(summary.capturedEvents ?? 0) },
        { label: 'Posted events', value: String(summary.postedEvents ?? 0) },
        { label: 'Reversed events', value: String(summary.reversedEvents ?? 0) },
        { label: 'Active rules', value: String(summary.activeRules ?? 0) },
        { label: 'Open reconciliations', value: String(summary.openReconciliations ?? 0) },
        { label: 'Variance reconciliations', value: String(summary.varianceReconciliations ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Charge Capture Engine')}
        description="Billable event catalogue, charge capture, postings, reversals, payer rules and daily reconciliation."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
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
            <TabsTrigger value="event-types">Event types</TabsTrigger>
            <TabsTrigger value="events">Charge events</TabsTrigger>
            <TabsTrigger value="postings">Postings</TabsTrigger>
            <TabsTrigger value="reversals">Reversals</TabsTrigger>
            <TabsTrigger value="charge-rules">Charge rules</TabsTrigger>
            <TabsTrigger value="reconciliation">Reconciliation</TabsTrigger>
          </TabsList>

          <TabsContent value="event-types">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Default price (INR)</TableHead>
                      <TableHead>Tax %</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {eventTypes.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No event types configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {eventTypes.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.eventCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.defaultPriceInr ?? '-'}</TableCell>
                        <TableCell>{row.taxPct}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="chargeengine:write:charge">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `et-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/charge-engine/event-types/${row.id}/status`,
                                  `et-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="chargeengine:write:charge">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New event type</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Event code" value={eventTypeForm.eventCode} onChange={(e) => setEventTypeForm({ ...eventTypeForm, eventCode: e.target.value })} />
                      <Input label="Event type name" value={eventTypeForm.name} onChange={(e) => setEventTypeForm({ ...eventTypeForm, name: e.target.value })} />
                      <Input label="Default price (INR)" value={eventTypeForm.defaultPriceInr} onChange={(e) => setEventTypeForm({ ...eventTypeForm, defaultPriceInr: e.target.value })} />
                      <Input label="Tax %" value={eventTypeForm.taxPct} onChange={(e) => setEventTypeForm({ ...eventTypeForm, taxPct: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'event-type' || !eventTypeForm.eventCode.trim() || !eventTypeForm.name.trim()}
                        onClick={() => void createEventType()}
                      >
                        Create event type
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="events">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Event code</TableHead>
                      <TableHead>Source ref</TableHead>
                      <TableHead>Qty</TableHead>
                      <TableHead>Unit price (INR)</TableHead>
                      <TableHead>Total (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {events.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No charge events captured.</TableCell>
                      </TableRow>
                    ) : null}
                    {events.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.eventCode}</TableCell>
                        <TableCell>{row.sourceRef ?? '-'}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell>{row.unitPriceInr}</TableCell>
                        <TableCell>{row.totalInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="chargeengine:write:charge">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'CAPTURED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `ev-${row.id}`}
                                  onClick={() => void act(`/charge-engine/events/${row.id}/status`, `ev-${row.id}`, { status: 'POSTED' }, 'PATCH')}
                                >
                                  Mark posted
                                </Button>
                              ) : null}
                              {row.status !== 'REVERSED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `ev-${row.id}`}
                                  onClick={() => void act(`/charge-engine/events/${row.id}/status`, `ev-${row.id}`, { status: 'REVERSED' }, 'PATCH')}
                                >
                                  Mark reversed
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

              <Can anyOf="chargeengine:write:charge">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Capture charge event</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPickerField
                        apiFetch={apiFetch}
                        label="Charge patient"
                        value={eventForm.patientId}
                        onChange={(patientId) => setEventForm((f) => ({ ...f, patientId }))}
                      />
                      <Input label="Encounter ID" value={eventForm.encounterId} onChange={(e) => setEventForm({ ...eventForm, encounterId: e.target.value })} />
                      <Input label="Charge event code" value={eventForm.eventCode} onChange={(e) => setEventForm({ ...eventForm, eventCode: e.target.value })} />
                      <Input label="Source reference" value={eventForm.sourceRef} onChange={(e) => setEventForm({ ...eventForm, sourceRef: e.target.value })} />
                      <Input label="Quantity" value={eventForm.quantity} onChange={(e) => setEventForm({ ...eventForm, quantity: e.target.value })} />
                      <Input label="Unit price (INR)" value={eventForm.unitPriceInr} onChange={(e) => setEventForm({ ...eventForm, unitPriceInr: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={
                          busy === 'event' ||
                          !eventForm.patientId.trim() ||
                          !eventForm.eventCode.trim() ||
                          !eventForm.unitPriceInr.trim()
                        }
                        onClick={() => void createEvent()}
                      >
                        Capture charge
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="postings">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Charge event</TableHead>
                      <TableHead>Invoice ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Posted at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {postings.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No postings recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {postings.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.chargeEventId ? row.chargeEventId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.invoiceRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.postedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="chargeengine:write:charge">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `post-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/charge-engine/postings/${row.id}/status`,
                                  `post-${row.id}`,
                                  { status: row.status === 'POSTED' ? 'FAILED' : 'POSTED' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'POSTED' ? 'Mark failed' : 'Mark posted'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="chargeengine:write:charge">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record posting</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Posting charge event ID" value={postingForm.chargeEventId} onChange={(e) => setPostingForm({ ...postingForm, chargeEventId: e.target.value })} />
                      <Input label="Invoice reference" value={postingForm.invoiceRef} onChange={(e) => setPostingForm({ ...postingForm, invoiceRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'posting' || !postingForm.invoiceRef.trim()} onClick={() => void createPosting()}>
                        Create posting
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reversals">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Charge event</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reversed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reversals.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No reversals recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {reversals.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.chargeEventId ? row.chargeEventId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.reversedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="chargeengine:reverse:charge">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `rev-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/charge-engine/reversals/${row.id}/status`,
                                  `rev-${row.id}`,
                                  { status: row.status === 'POSTED' ? 'FAILED' : 'POSTED' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'POSTED' ? 'Mark failed' : 'Mark posted'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="chargeengine:reverse:charge">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record reversal</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Reversal charge event ID" value={reversalForm.chargeEventId} onChange={(e) => setReversalForm({ ...reversalForm, chargeEventId: e.target.value })} />
                      <Input label="Reversal reason" value={reversalForm.reason} onChange={(e) => setReversalForm({ ...reversalForm, reason: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'reversal' || !reversalForm.chargeEventId.trim()} onClick={() => void createReversal()}>
                        Create reversal
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="charge-rules">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Event code</TableHead>
                      <TableHead>Payer</TableHead>
                      <TableHead>Price (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No charge rules configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {rules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.eventCode}</TableCell>
                        <TableCell>{row.payerCode ?? '-'}</TableCell>
                        <TableCell>{row.priceInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="chargeengine:write:charge">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `rule-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/charge-engine/charge-rules/${row.id}/status`,
                                  `rule-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="chargeengine:write:charge">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New charge rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Rule event code" value={ruleForm.eventCode} onChange={(e) => setRuleForm({ ...ruleForm, eventCode: e.target.value })} />
                      <Input label="Payer code" value={ruleForm.payerCode} onChange={(e) => setRuleForm({ ...ruleForm, payerCode: e.target.value })} />
                      <Input label="Rule price (INR)" value={ruleForm.priceInr} onChange={(e) => setRuleForm({ ...ruleForm, priceInr: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'rule' || !ruleForm.eventCode.trim() || !ruleForm.priceInr.trim()} onClick={() => void createRule()}>
                        Create charge rule
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reconciliation">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Business date</TableHead>
                      <TableHead>Charges (INR)</TableHead>
                      <TableHead>Billed (INR)</TableHead>
                      <TableHead>Variance (INR)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reconciliations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No reconciliations recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {reconciliations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.businessDate}</TableCell>
                        <TableCell>{row.totalChargesInr}</TableCell>
                        <TableCell>{row.totalBilledInr}</TableCell>
                        <TableCell>{row.varianceInr}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="chargeengine:write:charge">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'RECONCILED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `rec-${row.id}`}
                                  onClick={() => void act(`/charge-engine/reconciliation/${row.id}/status`, `rec-${row.id}`, { status: 'RECONCILED' }, 'PATCH')}
                                >
                                  Mark reconciled
                                </Button>
                              ) : null}
                              {row.status !== 'VARIANCE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `rec-${row.id}`}
                                  onClick={() => void act(`/charge-engine/reconciliation/${row.id}/status`, `rec-${row.id}`, { status: 'VARIANCE' }, 'PATCH')}
                                >
                                  Flag variance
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

              <Can anyOf="chargeengine:write:charge">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New reconciliation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Business date" type="date" value={recForm.businessDate} onChange={(e) => setRecForm({ ...recForm, businessDate: e.target.value })} />
                      <Input label="Total charges (INR)" value={recForm.totalChargesInr} onChange={(e) => setRecForm({ ...recForm, totalChargesInr: e.target.value })} />
                      <Input label="Total billed (INR)" value={recForm.totalBilledInr} onChange={(e) => setRecForm({ ...recForm, totalBilledInr: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'reconciliation' || !recForm.businessDate} onClick={() => void createReconciliation()}>
                        Create reconciliation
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
