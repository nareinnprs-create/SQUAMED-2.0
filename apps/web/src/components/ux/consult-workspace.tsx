'use client';

import { useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, Stack, StatusIndicator, Textarea } from '@squamed/ui';
import { Can } from '@/components/can';

export interface ConsultVisit {
  id: string;
  patientId: string;
  doctorId: string | null;
  visitDate: string;
  tokenNo: string | null;
  chiefComplaint: string | null;
  status: string;
  startedAt: string | null;
  completedAt: string | null;
}

export interface ConsultNote {
  id: string;
  visitId: string | null;
  patientId: string | null;
  subjective: string | null;
  objective: string | null;
  assessment: string | null;
  plan: string | null;
  languageCode: string;
  status: string;
  signedBy: string | null;
  signedAt: string | null;
}

export interface ConsultOrder {
  id: string;
  visitId: string | null;
  patientId: string | null;
  orderType: string;
  itemName: string;
  details: string | null;
  status: string;
  orderedAt: string | null;
}

export interface ConsultResultLink {
  id: string;
  visitId: string | null;
  orderId: string | null;
  resultSummary: string | null;
  status: string;
  reviewedBy: string | null;
  reviewedAt: string | null;
}

export interface ConsultPrescription {
  id: string;
  visitId: string | null;
  patientId: string | null;
  drugName: string;
  dose: string | null;
  frequency: string | null;
  durationDays: number | null;
  languageCode: string;
  status: string;
  issuedAt: string | null;
}

const ORDER_TYPES = ['LAB', 'RADIOLOGY', 'DRUG', 'PROCEDURE', 'REFERRAL'];
const SOAP_STEPS = [
  { key: 'subjective', label: 'Subjective' },
  { key: 'objective', label: 'Objective' },
  { key: 'assessment', label: 'Assessment' },
  { key: 'plan', label: 'Plan' },
] as const;

export function ConsultWorkspace({
  apiFetch,
  visit,
  notes,
  orders,
  results,
  prescriptions,
  signedBy,
  onRefresh,
  onNextPatient,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  visit: ConsultVisit;
  notes: ConsultNote[];
  orders: ConsultOrder[];
  results: ConsultResultLink[];
  prescriptions: ConsultPrescription[];
  signedBy: string;
  onRefresh: () => void | Promise<void>;
  onNextPatient?: () => void;
}) {
  const [step, setStep] = useState(0);
  const [soap, setSoap] = useState({ subjective: '', objective: '', assessment: '', plan: '' });
  const [language, setLanguage] = useState('en');
  const [orderForm, setOrderForm] = useState({ orderType: 'LAB', itemName: '', details: '' });
  const [rxForm, setRxForm] = useState({ drugName: '', dose: '', frequency: '', durationDays: '' });
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const visitNotes = notes.filter((n) => n.visitId === visit.id);
  const visitOrders = orders.filter((o) => o.visitId === visit.id);
  const visitResults = results.filter((r) => r.visitId === visit.id || visitOrders.some((o) => o.id === r.orderId));
  const visitPrescriptions = prescriptions.filter((p) => p.visitId === visit.id);

  async function act(key: string, fn: () => Promise<unknown>, success: string) {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await fn();
      await onRefresh();
      setNotice(success);
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function quickAddOrder() {
    const ok = await act(
      'order',
      () =>
        apiFetch('/opd-flow/orders', {
          method: 'POST',
          body: JSON.stringify({
            visitId: visit.id,
            patientId: visit.patientId,
            orderType: orderForm.orderType,
            itemName: orderForm.itemName,
            details: orderForm.details || null,
          }),
        }),
      'Order added.',
    );
    if (ok) setOrderForm({ orderType: 'LAB', itemName: '', details: '' });
  }

  async function addPrescription() {
    const ok = await act(
      'rx',
      () =>
        apiFetch('/opd-flow/prescriptions', {
          method: 'POST',
          body: JSON.stringify({
            visitId: visit.id,
            patientId: visit.patientId,
            drugName: rxForm.drugName,
            dose: rxForm.dose || null,
            frequency: rxForm.frequency || null,
            durationDays: rxForm.durationDays ? Number(rxForm.durationDays) : null,
            languageCode: language,
          }),
        }),
      'Prescription issued.',
    );
    if (ok) setRxForm({ drugName: '', dose: '', frequency: '', durationDays: '' });
  }

  async function reviewResult(id: string, status: 'REVIEWED' | 'ESCALATED') {
    await act(
      `result-${id}`,
      () =>
        apiFetch(`/opd-flow/results/${id}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status, reviewedBy: signedBy }),
        }),
      status === 'ESCALATED' ? 'Result escalated.' : 'Result reviewed.',
    );
  }

  async function signAndNext() {
    const ok = await act(
      'sign',
      async () => {
        const note = await apiFetch<ConsultNote>('/opd-flow/notes', {
          method: 'POST',
          body: JSON.stringify({
            visitId: visit.id,
            patientId: visit.patientId,
            subjective: soap.subjective || null,
            objective: soap.objective || null,
            assessment: soap.assessment || null,
            plan: soap.plan || null,
            languageCode: language,
          }),
        });
        await apiFetch(`/opd-flow/notes/${note.id}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status: 'SIGNED', signedBy }),
        });
        await apiFetch(`/opd-flow/visits/${visit.id}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status: 'COMPLETED' }),
        });
      },
      'Note signed.',
    );
    if (ok) {
      setSoap({ subjective: '', objective: '', assessment: '', plan: '' });
      setStep(0);
      onNextPatient?.();
    }
  }

  const activeStep = SOAP_STEPS[step];

  return (
    <ContentPanel>
      <Stack gap={12}>
        <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 8 }}>
          <div>
            <h2 style={{ margin: 0, fontSize: 16 }}>Consultation workspace</h2>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
              Patient {visit.patientId.slice(0, 8)} · Token {visit.tokenNo ?? '-'} · {visit.visitDate}
            </div>
          </div>
          <Badge variant={visit.status === 'COMPLETED' ? 'success' : 'information'}>{visit.status}</Badge>
        </div>
        {visit.chiefComplaint ? <div style={{ fontSize: 13 }}>Chief complaint: {visit.chiefComplaint}</div> : null}

        {error ? <StatusIndicator tone="critical" label={error} /> : null}
        {notice ? <StatusIndicator tone="success" label={notice} /> : null}

        <div>
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 8 }}>
            {SOAP_STEPS.map((s, index) => (
              <Button key={s.key} size="sm" variant={index === step ? 'primary' : 'outline'} onClick={() => setStep(index)}>
                {index + 1}. {s.label}
              </Button>
            ))}
          </div>
          <Textarea
            aria-label={`SOAP ${activeStep.label}`}
            rows={3}
            value={soap[activeStep.key]}
            onChange={(e) => setSoap({ ...soap, [activeStep.key]: e.target.value })}
          />
          <div style={{ display: 'flex', gap: 8, marginTop: 8, alignItems: 'flex-end' }}>
            <Input label="Note language" value={language} onChange={(e) => setLanguage(e.target.value)} />
            {step < SOAP_STEPS.length - 1 ? (
              <Button size="sm" variant="outline" onClick={() => setStep(step + 1)}>
                Next step
              </Button>
            ) : null}
          </div>
        </div>

        <Can anyOf="opdflow:write:opd">
          <div>
            <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Order quick-add</h3>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 8 }}>
              <Select label="Order type" value={orderForm.orderType} onChange={(e) => setOrderForm({ ...orderForm, orderType: e.target.value })}>
                {ORDER_TYPES.map((type) => (
                  <option key={type} value={type}>
                    {type}
                  </option>
                ))}
              </Select>
              <Input label="Order item" value={orderForm.itemName} onChange={(e) => setOrderForm({ ...orderForm, itemName: e.target.value })} />
              <Input label="Order details" value={orderForm.details} onChange={(e) => setOrderForm({ ...orderForm, details: e.target.value })} />
            </div>
            <div style={{ marginTop: 8 }}>
              <Button
                size="sm"
                disabled={busy === 'order' || !orderForm.itemName.trim()}
                onClick={() => void quickAddOrder()}
              >
                Add order
              </Button>
            </div>
            {visitOrders.length > 0 ? (
              <div style={{ marginTop: 6, fontSize: 12 }}>
                {visitOrders.map((o) => (
                  <div key={o.id}>
                    {o.orderType}: {o.itemName} ({o.status})
                  </div>
                ))}
              </div>
            ) : null}
          </div>
        </Can>

        <div>
          <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Result review</h3>
          {visitResults.length === 0 ? <div style={{ fontSize: 12 }}>No results linked to this visit.</div> : null}
          {visitResults.map((r) => (
            <div key={r.id} style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 4 }}>
              <Badge variant={r.status === 'ESCALATED' ? 'critical' : r.status === 'REVIEWED' ? 'success' : 'warning'}>{r.status}</Badge>
              <span style={{ fontSize: 12 }}>{r.resultSummary ?? 'Result pending'}</span>
              <Can anyOf="opdflow:write:opd">
                {r.status === 'PENDING' ? (
                  <>
                    <Button size="sm" disabled={busy === `result-${r.id}`} onClick={() => void reviewResult(r.id, 'REVIEWED')}>
                      Review result
                    </Button>
                    <Button size="sm" variant="outline" disabled={busy === `result-${r.id}`} onClick={() => void reviewResult(r.id, 'ESCALATED')}>
                      Escalate result
                    </Button>
                  </>
                ) : null}
              </Can>
            </div>
          ))}
        </div>

        <Can anyOf="opdflow:write:opd">
          <div>
            <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Rx builder</h3>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 8 }}>
              <Input label="Rx drug" value={rxForm.drugName} onChange={(e) => setRxForm({ ...rxForm, drugName: e.target.value })} />
              <Input label="Rx dose" value={rxForm.dose} onChange={(e) => setRxForm({ ...rxForm, dose: e.target.value })} />
              <Input label="Rx frequency" value={rxForm.frequency} onChange={(e) => setRxForm({ ...rxForm, frequency: e.target.value })} />
              <Input label="Rx duration days" value={rxForm.durationDays} onChange={(e) => setRxForm({ ...rxForm, durationDays: e.target.value })} />
            </div>
            <div style={{ marginTop: 8 }}>
              <Button
                size="sm"
                disabled={busy === 'rx' || !rxForm.drugName.trim()}
                onClick={() => void addPrescription()}
              >
                Add prescription
              </Button>
            </div>
            {visitPrescriptions.length > 0 ? (
              <div style={{ marginTop: 6, fontSize: 12 }}>
                {visitPrescriptions.map((p) => (
                  <div key={p.id}>
                    {p.drugName} {p.dose ?? ''} {p.frequency ?? ''} ({p.status})
                  </div>
                ))}
              </div>
            ) : null}
          </div>
        </Can>

        <div style={{ fontSize: 12 }}>
          Existing notes: {visitNotes.length === 0 ? 'None' : visitNotes.map((n) => n.status).join(', ')}
        </div>

        <Can anyOf="opdflow:sign:note">
          <div>
            <Button disabled={busy === 'sign'} onClick={() => void signAndNext()}>
              Sign &amp; next patient
            </Button>
          </div>
        </Can>
      </Stack>
    </ContentPanel>
  );
}
