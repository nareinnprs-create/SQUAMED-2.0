'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, PageHeader, Select, Stack, StatusIndicator } from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';
import { Can } from '@/components/can';

type Row = Record<string, unknown>;

// Local calendar date: toISOString() is UTC and slips a day for IST evenings/mornings.
function localDate(date: Date): string {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

export function InsuranceWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [payers, setPayers] = useState<Row[]>([]);
  const [policies, setPolicies] = useState<Row[]>([]);
  const [preauth, setPreauth] = useState<Row[]>([]);
  const [claims, setClaims] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [payerList, policyList, preauthList, claimList, schemeList] = await Promise.all([
        apiFetch<Row[]>('/insurance/payers').catch(() => [] as Row[]),
        apiFetch<Row[]>('/insurance/policies').catch(() => [] as Row[]),
        apiFetch<Row[]>('/insurance/preauth').catch(() => [] as Row[]),
        apiFetch<Row[]>('/claims').catch(() => [] as Row[]),
        apiFetch<Row[]>('/billing/packages').catch(() => [] as Row[]),
      ]);
      setPayers(payerList ?? []);
      setPolicies(policyList ?? []);
      setPreauth(preauthList ?? []);
      setClaims(claimList ?? []);
      setSchemePackages((schemeList ?? []).filter((row) => row.scheme === 'PMJAY' || row.scheme === 'CGHS'));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load insurance');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['insurance', 'billing'], load);

  const [risk, setRisk] = useState<{ score: number; band: string; reasons: string[] } | null>(null);
  const [schemePackages, setSchemePackages] = useState<Row[]>([]);

  // H2.2: what the payer is likely to reject, before the claim is submitted.
  async function checkRisk() {
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<{ score: number; band: string; reasons: string[] }>(
        `/claims/denial-risk?policyId=${encodeURIComponent(claimForm.policyId)}&invoiceId=${encodeURIComponent(claimForm.invoiceId)}`,
      );
      setRisk(data);
    } catch (e) {
      setRisk(null);
      setError(e instanceof Error ? e.message : 'Could not score the claim');
    } finally {
      setBusy(false);
    }
  }

  async function post(path: string, body: unknown, done: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method: 'POST', body: JSON.stringify(body) });
      setNotice(done);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
    } finally {
      setBusy(false);
    }
  }

  const [payer, setPayer] = useState({ code: '', name: '', payerType: 'TPA' });
  const [policy, setPolicy] = useState({ patientId: '', payerId: '', policyNumber: '', validFrom: localDate(new Date()), coverageLimit: '50000' });
  const [preauthForm, setPreauthForm] = useState({ policyId: '', requestedAmount: '5000' });
  const [claimForm, setClaimForm] = useState({ policyId: '', invoiceId: '', encounterId: '' });

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Insurance"
        description="Payers, policies, pre-authorisation and claims."
        actions={
          <Button variant="outline" onClick={() => void load()}>
            Refresh
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        {/* H3.4: the published scheme rates a desk quotes against. */}
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Scheme packages (PM-JAY / CGHS)</h2>
          <DataTable rows={schemePackages} empty="No scheme packages loaded." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Payers</h2>
          <DataTable rows={payers} empty="No payers." />
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
            <div style={{ width: 120 }}>
              <Input label="Code" value={payer.code} onChange={(e) => setPayer({ ...payer, code: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 180 }}>
              <Input label="Name" value={payer.name} onChange={(e) => setPayer({ ...payer, name: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Select label="Type" value={payer.payerType} onChange={(e) => setPayer({ ...payer, payerType: e.target.value })}>
                <option value="TPA">TPA</option>
                <option value="CORPORATE">Corporate</option>
                <option value="GOVERNMENT">Government</option>
                <option value="PMJAY">PMJAY</option>
                <option value="CGHS">CGHS</option>
              </Select>
            </div>
            <Can anyOf="insurance:manage:claim">
              <Button variant="outline" disabled={busy || !payer.code || !payer.name} onClick={() => void post('/insurance/payers', payer, 'Payer added')}>
                Add payer
              </Button>
            </Can>
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Policies</h2>
          <DataTable rows={policies} empty="No policies." />
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
            <div style={{ width: 260 }}>
              <Input label="Patient id" value={policy.patientId} onChange={(e) => setPolicy({ ...policy, patientId: e.target.value })} />
            </div>
            <div style={{ width: 260 }}>
              <Input label="Payer id" value={policy.payerId} onChange={(e) => setPolicy({ ...policy, payerId: e.target.value })} />
            </div>
            <div style={{ width: 160 }}>
              <Input label="Policy number" value={policy.policyNumber} onChange={(e) => setPolicy({ ...policy, policyNumber: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Valid from" type="date" value={policy.validFrom} onChange={(e) => setPolicy({ ...policy, validFrom: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Cover limit" type="number" value={policy.coverageLimit} onChange={(e) => setPolicy({ ...policy, coverageLimit: e.target.value })} />
            </div>
            <Can anyOf="insurance:manage:claim">
              <Button
                variant="outline"
                disabled={busy || !policy.patientId || !policy.payerId || !policy.policyNumber || !policy.validFrom || !(Number(policy.coverageLimit) > 0)}
                onClick={() =>
                  void post(
                    '/insurance/policies',
                    {
                      patientId: policy.patientId,
                      payerId: policy.payerId,
                      policyNumber: policy.policyNumber,
                      validFrom: policy.validFrom,
                      coverageLimit: Number(policy.coverageLimit),
                    },
                    'Policy added',
                  )
                }
              >
                Add policy
              </Button>
            </Can>
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Pre-authorisation</h2>
          <DataTable rows={preauth} empty="No pre-authorisation requests." />
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
            <div style={{ width: 260 }}>
              <Input label="Policy id" value={preauthForm.policyId} onChange={(e) => setPreauthForm({ ...preauthForm, policyId: e.target.value })} />
            </div>
            <div style={{ width: 160 }}>
              <Input label="Amount" type="number" value={preauthForm.requestedAmount} onChange={(e) => setPreauthForm({ ...preauthForm, requestedAmount: e.target.value })} />
            </div>
            <Can anyOf="insurance:manage:claim">
              <Button
                variant="outline"
                disabled={busy || !preauthForm.policyId || !(Number(preauthForm.requestedAmount) > 0)}
                onClick={() => void post('/insurance/preauth', { policyId: preauthForm.policyId, requestedAmount: Number(preauthForm.requestedAmount) }, 'Pre-authorisation requested')}
              >
                Request
              </Button>
            </Can>
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Claims</h2>
          <DataTable rows={claims} empty="No claims." />
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
            <div style={{ width: 260 }}>
              <Input label="Policy id" value={claimForm.policyId} onChange={(e) => setClaimForm({ ...claimForm, policyId: e.target.value })} />
            </div>
            <div style={{ width: 260 }}>
              <Input label="Invoice id" value={claimForm.invoiceId} onChange={(e) => setClaimForm({ ...claimForm, invoiceId: e.target.value })} />
            </div>
            <div style={{ width: 260 }}>
              {/* H2.1: naming the encounter pulls the coder's ICD codes onto the claim. */}
              <Input
                label="Encounter id (optional)"
                value={claimForm.encounterId}
                onChange={(e) => setClaimForm({ ...claimForm, encounterId: e.target.value })}
              />
            </div>
            <Can anyOf="insurance:manage:claim">
              <Button
                variant="outline"
                disabled={busy || !claimForm.policyId || !claimForm.invoiceId}
                onClick={() =>
                  void post(
                    '/claims/assemble',
                    {
                      policyId: claimForm.policyId,
                      invoiceId: claimForm.invoiceId,
                      encounterId: claimForm.encounterId || undefined,
                    },
                    'Claim assembled',
                  )
                }
              >
                Assemble claim
              </Button>
            </Can>
            <Button
              variant="outline"
              disabled={busy || !claimForm.policyId || !claimForm.invoiceId}
              onClick={() => void checkRisk()}
            >
              Check denial risk
            </Button>
          </div>
          {risk ? (
            <StatusIndicator
              tone={risk.band === 'high' ? 'critical' : risk.band === 'medium' ? 'warning' : 'success'}
              label={`Denial risk ${risk.score}/100 (${risk.band})${risk.reasons.length ? `: ${risk.reasons.join('; ')}` : ''}`}
            />
          ) : null}
        </ContentPanel>
      </Stack>
    </div>
  );
}
