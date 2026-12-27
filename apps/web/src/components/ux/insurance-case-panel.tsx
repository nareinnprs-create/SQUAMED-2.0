'use client';

import { useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, t } from '@squamed/ui';
import { Can } from '@/components/can';

export interface InsuranceChecklistItem {
  id: string;
  caseId: string | null;
  documentName: string;
  mandatory: boolean;
  status: string;
}

export interface InsurancePreauth {
  id: string;
  referenceNo: string | null;
  requestedAmountInr: number;
  approvedAmountInr: number | null;
  status: string;
  createdAt?: string | null;
}

export interface InsuranceClaim {
  id: string;
  claimNo: string | null;
  claimedInr: number;
  settledInr: number | null;
  status: string;
  createdAt?: string | null;
}

export interface InsuranceDenial {
  id: string;
  claimId: string | null;
  denialCode: string | null;
  reason: string | null;
  status: string;
}

const PAYERS = ['PMJAY', 'CGHS', 'ESI', 'STATE_SCHEME', 'PRIVATE_TPA', 'CORPORATE'];
const PACKAGES = ['GENERAL_MEDICINE', 'SURGERY', 'MATERNITY', 'CARDIOLOGY', 'ONCOLOGY', 'ICU'];

function tone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['APPROVED', 'VERIFIED', 'SETTLED', 'RESOLVED', 'CLOSED'].includes(upper)) return 'success';
  if (['REJECTED', 'UPHELD'].includes(upper)) return 'critical';
  if (['OPEN', 'PENDING', 'DRAFT', 'SUBMITTED', 'PARTIAL', 'APPEALED', 'QUERY'].includes(upper)) return 'warning';
  return 'neutral';
}

export function InsuranceCasePanel({
  apiFetch,
  caseId,
  patientId,
  payerCode,
  schemePackage,
  checklist = [],
  preauths = [],
  claims = [],
  denials = [],
  onChanged,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  caseId?: string;
  patientId?: string;
  payerCode?: string;
  schemePackage?: string | null;
  checklist?: InsuranceChecklistItem[];
  preauths?: InsurancePreauth[];
  claims?: InsuranceClaim[];
  denials?: InsuranceDenial[];
  onChanged?: () => void | Promise<void>;
}) {
  const [patient, setPatient] = useState(patientId ?? '');
  const [payer, setPayer] = useState(payerCode ?? PAYERS[0]);
  const [pkg, setPkg] = useState(schemePackage ?? PACKAGES[0]);
  const [docName, setDocName] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  async function run(key: string, path: string, method: string, body: Record<string, unknown>) {
    setBusy(key);
    setError(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await onChanged?.();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function saveScheme() {
    if (caseId) {
      await run('scheme', `/insurance-counter/cases/${caseId}/status`, 'PATCH', {
        status: 'SUBMITTED',
        payerCode: payer,
        schemePackage: pkg,
      });
    } else {
      await run('scheme', '/insurance-counter/cases', 'POST', {
        patientId: patient,
        payerCode: payer,
        schemePackage: pkg,
        estimatedAmountInr: 0,
      });
    }
  }

  async function addDocument() {
    const ok = await run('doc-add', '/insurance-counter/checklists', 'POST', {
      caseId: caseId ?? null,
      documentName: docName,
    });
    if (ok) setDocName('');
  }

  const timeline = [
    ...preauths.map((p) => ({ key: `preauth-${p.id}`, label: `Preauth ${p.referenceNo ?? p.id.slice(0, 8)}`, status: p.status })),
    ...claims.map((c) => ({ key: `claim-${c.id}`, label: `Claim ${c.claimNo ?? c.id.slice(0, 8)}`, status: c.status })),
  ];

  return (
    <ContentPanel>
      <div style={{ display: 'grid', gap: 14 }}>
        <h2 style={{ margin: 0, fontSize: 16 }}>{t('Insurance case panel')}</h2>
        {error ? <div style={{ color: 'var(--sq-critical)' }}>{error}</div> : null}

        <section>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>{t('Scheme & package')}</h3>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
            {!caseId ? (
              <Input label="Case patient ID" value={patient} onChange={(e) => setPatient(e.target.value)} />
            ) : null}
            <Select label="Scheme payer" value={payer} onChange={(e) => setPayer(e.target.value)}>
              {PAYERS.map((p) => (
                <option key={p} value={p}>
                  {p}
                </option>
              ))}
            </Select>
            <Select label="Scheme package" value={pkg} onChange={(e) => setPkg(e.target.value)}>
              {PACKAGES.map((p) => (
                <option key={p} value={p}>
                  {p}
                </option>
              ))}
            </Select>
          </div>
          <div style={{ marginTop: 8 }}>
            <Can anyOf="inscounter:write:case">
              <Button size="sm" disabled={busy === 'scheme' || (!caseId && !patient.trim())} onClick={() => void saveScheme()}>
                Save scheme
              </Button>
            </Can>
          </div>
        </section>

        <section>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>{t('Document checklist')}</h3>
          {checklist.length === 0 ? <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No checklist items.</div> : null}
          <div style={{ display: 'grid', gap: 6 }}>
            {checklist.map((item) => (
              <div key={item.id} style={{ display: 'flex', alignItems: 'center', gap: 8, justifyContent: 'space-between' }}>
                <span>
                  {item.documentName} {item.mandatory ? '*' : ''}
                </span>
                <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <Badge variant={tone(item.status)}>{item.status}</Badge>
                  <Can anyOf="inscounter:write:case">
                    {item.status !== 'VERIFIED' ? (
                      <Button
                        size="sm"
                        disabled={busy === `doc-${item.id}`}
                        onClick={() => void run(`doc-${item.id}`, `/insurance-counter/checklists/${item.id}/status`, 'PATCH', { status: 'VERIFIED' })}
                      >
                        Verify
                      </Button>
                    ) : null}
                    {item.status !== 'REJECTED' ? (
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={busy === `doc-${item.id}`}
                        onClick={() => void run(`doc-${item.id}`, `/insurance-counter/checklists/${item.id}/status`, 'PATCH', { status: 'REJECTED' })}
                      >
                        Reject
                      </Button>
                    ) : null}
                  </Can>
                </span>
              </div>
            ))}
          </div>
          <Can anyOf="inscounter:write:case">
            <div style={{ display: 'flex', gap: 8, marginTop: 8, alignItems: 'flex-end' }}>
              <Input label="Checklist document name" value={docName} onChange={(e) => setDocName(e.target.value)} />
              <Button size="sm" disabled={busy === 'doc-add' || !docName.trim()} onClick={() => void addDocument()}>
                Add document
              </Button>
            </div>
          </Can>
        </section>

        <section>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>{t('Preauth & claim timeline')}</h3>
          {timeline.length === 0 ? <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No preauth or claim activity.</div> : null}
          <div style={{ display: 'grid', gap: 6 }}>
            {timeline.map((entry) => (
              <div key={entry.key} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <span>{entry.label}</span>
                <Badge variant={tone(entry.status)}>{entry.status}</Badge>
              </div>
            ))}
          </div>
        </section>

        <section>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>{t('Denial action')}</h3>
          {denials.length === 0 ? <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No denials recorded.</div> : null}
          <div style={{ display: 'grid', gap: 6 }}>
            {denials.map((d) => (
              <div key={d.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                <span>
                  {d.denialCode ?? 'DENIAL'} — {d.reason ?? '-'}
                </span>
                <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <Badge variant={tone(d.status)}>{d.status}</Badge>
                  <Can anyOf="inscounter:manage:approval">
                    {d.status === 'OPEN' ? (
                      <Button
                        size="sm"
                        disabled={busy === `denial-${d.id}`}
                        onClick={() =>
                          void run(`denial-${d.id}`, `/insurance-counter/denials/${d.id}/status`, 'PATCH', {
                            status: 'APPEALED',
                            appealNotes: 'Appeal submitted from counter',
                          })
                        }
                      >
                        Appeal denial
                      </Button>
                    ) : null}
                  </Can>
                </span>
              </div>
            ))}
          </div>
        </section>
      </div>
    </ContentPanel>
  );
}
