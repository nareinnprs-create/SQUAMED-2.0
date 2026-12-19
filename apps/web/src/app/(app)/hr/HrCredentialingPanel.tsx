'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
import { Badge, Button, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { HrSearchSelect } from './HrSearchSelect';
import { asArray, dayOffset, staffOptions, type HrApiFetch, type HrRow } from './HrShared';

export function HrCredentialingPanel({ apiFetch, employees }: { apiFetch: HrApiFetch; employees: HrRow[] }) {
  const [policy, setPolicy] = useState<HrRow | null>(null);
  const [logs, setLogs] = useState<HrRow[]>([]);
  const [privileges, setPrivileges] = useState<HrRow[]>([]);
  const [checkResult, setCheckResult] = useState<HrRow | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [policyForm, setPolicyForm] = useState({
    enforceScheduling: 'yes',
    enforcePrescribing: 'yes',
    enforceOtBooking: 'yes',
    strictMode: 'no',
    graceDays: '0',
  });
  const [checkForm, setCheckForm] = useState({ userId: '', action: 'PRESCRIBE', contextRef: '' });
  const [extendForm, setExtendForm] = useState({ privilegeId: '', expiresOn: dayOffset(365), notes: '' });

  const load = useCallback(async () => {
    try {
      const [p, l, priv] = await Promise.all([
        apiFetch<HrRow>('/credentialing/policy'),
        apiFetch<HrRow[]>('/credentialing/enforcement-log?limit=100').catch(() => [] as HrRow[]),
        apiFetch<HrRow[]>('/hr/privileges').catch(() => [] as HrRow[]),
      ]);
      setPolicy(p && typeof p === 'object' && !Array.isArray(p) ? p : null);
      setLogs(asArray(l));
      setPrivileges(asArray(priv));
      if (p && typeof p === 'object' && !Array.isArray(p)) {
        setPolicyForm({
          enforceScheduling: p.enforceScheduling ? 'yes' : 'no',
          enforcePrescribing: p.enforcePrescribing ? 'yes' : 'no',
          enforceOtBooking: p.enforceOtBooking ? 'yes' : 'no',
          strictMode: p.strictMode ? 'yes' : 'no',
          graceDays: String(p.graceDays ?? 0),
        });
      }
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load credentialing');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError(null);
    try {
      await action();
      setNotice(message);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Action failed');
    } finally {
      setBusy(false);
    }
  }

  const privilegeOptions = useMemo(
    () =>
      privileges.map((p) => ({
        value: String(p.id ?? ''),
        label: `${String(p.privilegeName ?? p.privilegeCode ?? '')} (${String(p.status ?? '')})`,
        hint: `${String(p.employeeId ?? '').slice(0, 8)} / expires ${String(p.expiresOn ?? 'no expiry')}`,
      })),
    [privileges],
  );

  const userOptions = useMemo(() => {
    const rows = employees
      .filter((e) => e.userId)
      .map((e) => ({
        value: String(e.userId),
        label: String(e.name ?? e.code ?? ''),
        hint: [e.code, e.designation, e.department].filter(Boolean).join(' / '),
      }));
    return rows.length > 0 ? rows : staffOptions(employees);
  }, [employees]);

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'flex', gap: 8 }}>
        <Button variant="outline" loading={busy} onClick={() => void load()}>
          Refresh
        </Button>
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Enforcement policy</h3>
        <p style={{ margin: '0 0 8px', fontSize: 12, color: 'var(--sq-fg-muted)' }}>
          Hooks run on POST /appointments, schedule template writes, POST /encounters/{'{id}'}/prescriptions and
          POST /surgery/schedules (plus OT allocation). Active privileges allow; revoked/expired privileges block. Strict
          mode also requires an explicit privilege when none is recorded.
        </p>
        <Can anyOf="credentialing:write:credentialing">
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
            <div style={{ width: 120 }}>
              <Select label="Scheduling" value={policyForm.enforceScheduling} onChange={(e) => setPolicyForm({ ...policyForm, enforceScheduling: e.target.value })}>
                <option value="yes">Enforce</option>
                <option value="no">Off</option>
              </Select>
            </div>
            <div style={{ width: 120 }}>
              <Select label="Prescribing" value={policyForm.enforcePrescribing} onChange={(e) => setPolicyForm({ ...policyForm, enforcePrescribing: e.target.value })}>
                <option value="yes">Enforce</option>
                <option value="no">Off</option>
              </Select>
            </div>
            <div style={{ width: 120 }}>
              <Select label="OT booking" value={policyForm.enforceOtBooking} onChange={(e) => setPolicyForm({ ...policyForm, enforceOtBooking: e.target.value })}>
                <option value="yes">Enforce</option>
                <option value="no">Off</option>
              </Select>
            </div>
            <div style={{ width: 120 }}>
              <Select label="Strict mode" value={policyForm.strictMode} onChange={(e) => setPolicyForm({ ...policyForm, strictMode: e.target.value })}>
                <option value="no">No</option>
                <option value="yes">Yes</option>
              </Select>
            </div>
            <div style={{ width: 120 }}>
              <Input label="Grace days" type="number" value={policyForm.graceDays} onChange={(e) => setPolicyForm({ ...policyForm, graceDays: e.target.value })} />
            </div>
            <Button
              loading={busy}
              onClick={() =>
                void run(
                  () =>
                    apiFetch('/credentialing/policy', {
                      method: 'PUT',
                      body: JSON.stringify({
                        enforceScheduling: policyForm.enforceScheduling === 'yes',
                        enforcePrescribing: policyForm.enforcePrescribing === 'yes',
                        enforceOtBooking: policyForm.enforceOtBooking === 'yes',
                        strictMode: policyForm.strictMode === 'yes',
                        graceDays: Number(policyForm.graceDays) || 0,
                      }),
                    }),
                  'Credentialing policy saved',
                )
              }
            >
              Save policy
            </Button>
          </div>
        </Can>
        {policy ? (
          <div style={{ marginTop: 8, fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            Current: scheduling {policy.enforceScheduling ? 'enforced' : 'off'} / prescribing {policy.enforcePrescribing ? 'enforced' : 'off'} / OT{' '}
            {policy.enforceOtBooking ? 'enforced' : 'off'} / strict {policy.strictMode ? 'on' : 'off'} / grace {String(policy.graceDays ?? 0)} days
          </div>
        ) : null}
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Check a clinician</h3>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
          <div style={{ width: 260 }}>
            <HrSearchSelect label="Clinician" value={checkForm.userId} onChange={(value) => setCheckForm({ ...checkForm, userId: value })} options={userOptions} />
          </div>
          <div style={{ width: 170 }}>
            <Select label="Action" value={checkForm.action} onChange={(e) => setCheckForm({ ...checkForm, action: e.target.value })}>
              <option value="SCHEDULE_OPD">SCHEDULE_OPD</option>
              <option value="PRESCRIBE">PRESCRIBE</option>
              <option value="BOOK_OT">BOOK_OT</option>
            </Select>
          </div>
          <div style={{ width: 200 }}>
            <Input label="Context ref" value={checkForm.contextRef} onChange={(e) => setCheckForm({ ...checkForm, contextRef: e.target.value })} />
          </div>
          <Button
            variant="outline"
            loading={busy}
            disabled={!checkForm.userId}
            onClick={() =>
              void run(async () => {
                const result = await apiFetch<HrRow>('/credentialing/assert', {
                  method: 'POST',
                  body: JSON.stringify({
                    userId: checkForm.userId,
                    action: checkForm.action,
                    contextRef: checkForm.contextRef || undefined,
                  }),
                });
                setCheckResult(result);
              }, 'Credentialing check recorded')
            }
          >
            Run check
          </Button>
        </div>
        {checkResult ? (
          <div style={{ marginTop: 8 }}>
            <Badge variant={checkResult.allowed ? 'success' : 'critical'}>{checkResult.allowed ? 'ALLOWED' : 'DENIED'}</Badge>{' '}
            <span style={{ fontSize: 13 }}>
              {String(checkResult.reason ?? '')} {checkResult.privilegeId ? `(privilege ${String(checkResult.privilegeId)})` : ''}{' '}
              {checkResult.credentialId ? `(credential ${String(checkResult.credentialId)})` : ''}
            </span>
          </div>
        ) : null}
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Extend a privilege</h3>
        <Can anyOf="credentialing:write:credentialing">
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
            <div style={{ width: 300 }}>
              <HrSearchSelect
                label="Privilege"
                value={extendForm.privilegeId}
                onChange={(value) => setExtendForm({ ...extendForm, privilegeId: value })}
                options={privilegeOptions}
              />
            </div>
            <div style={{ width: 160 }}>
              <Input label="New expiry" type="date" value={extendForm.expiresOn} onChange={(e) => setExtendForm({ ...extendForm, expiresOn: e.target.value })} />
            </div>
            <div style={{ width: 220 }}>
              <Input label="Notes" value={extendForm.notes} onChange={(e) => setExtendForm({ ...extendForm, notes: e.target.value })} />
            </div>
            <Button
              loading={busy}
              disabled={!extendForm.privilegeId || !extendForm.expiresOn}
              onClick={() =>
                void run(
                  () =>
                    apiFetch(`/credentialing/privileges/${extendForm.privilegeId}/extend`, {
                      method: 'POST',
                      body: JSON.stringify({ expiresOn: extendForm.expiresOn, notes: extendForm.notes || undefined }),
                    }),
                  'Privilege extended',
                )
              }
            >
              Extend privilege
            </Button>
          </div>
        </Can>
      </div>

      <h3 style={{ margin: '8px 0 0', fontSize: 14 }}>Enforcement audit log</h3>
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>When</TableHead>
            <TableHead>Action</TableHead>
            <TableHead>Endpoint</TableHead>
            <TableHead>Subject</TableHead>
            <TableHead>Decision</TableHead>
            <TableHead>Reason</TableHead>
            <TableHead>Reference</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {logs.length === 0 ? (
            <TableRow>
              <TableCell colSpan={7}>No enforcement checks recorded yet.</TableCell>
            </TableRow>
          ) : (
            logs.map((row) => (
              <TableRow key={String(row.id)}>
                <TableCell>{row.occurredAt ? new Date(String(row.occurredAt)).toLocaleString() : '-'}</TableCell>
                <TableCell>{String(row.action ?? '')}</TableCell>
                <TableCell>{String(row.endpoint ?? '-')}</TableCell>
                <TableCell>{String(row.subjectUserId ?? '-').slice(0, 8)}</TableCell>
                <TableCell>
                  <Badge variant={row.allowed ? 'success' : 'critical'}>{row.allowed ? 'ALLOWED' : 'DENIED'}</Badge>
                </TableCell>
                <TableCell>{String(row.reason ?? '')}</TableCell>
                <TableCell>{String(row.contextRef ?? row.privilegeId ?? row.credentialId ?? '-')}</TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>
    </Stack>
  );
}
