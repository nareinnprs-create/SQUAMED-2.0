'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Stack } from '@squamed/ui';
import { Can } from '@/components/can';
import { DataTable, FormRow, Notice, Panel, RowActions, TextField, errorMessage, formatDate, type ApiFetch } from '../shared';
import { AssurancePanels, IncidentsPanel, KmsHookPanel, VaptPanel } from './AssurancePanels';

interface BreakGlass {
  id: string;
  requesterId: string;
  approverId: string | null;
  reason: string;
  scope: string;
  status: string;
  requestedAt: string;
  expiresAt: string | null;
  active: boolean;
}

interface KmsRotation {
  id: string;
  keyAlias: string;
  provider: string;
  keyVersion: number;
  status: string;
  rotatedAt: string;
  nextRotationAt: string | null;
}

interface WormCheck {
  hospitalId: string | null;
  checkedAt: string;
  verdict: string;
  auditRows: number;
  chainedRows: number;
  unchainedRows: number;
  chainHeads: number;
  exportCursorLastAt: string | null;
  retentionYears: number;
  detail: string;
}

interface IsolationCheck {
  hospitalId: string | null;
  checkedAt: string;
  verdict: string;
  checks: Array<{ name: string; passed: boolean; detail: string }>;
}

export function SecurityTab({ apiFetch }: { apiFetch: ApiFetch }) {
  const [requests, setRequests] = useState<BreakGlass[]>([]);
  const [rotations, setRotations] = useState<KmsRotation[]>([]);
  const [worm, setWorm] = useState<WormCheck | null>(null);
  const [isolation, setIsolation] = useState<IsolationCheck | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [breakForm, setBreakForm] = useState({ reason: '', scope: '' });
  const [kmsForm, setKmsForm] = useState({ keyAlias: '', provider: 'LOCAL_KMS', keyVersion: '1' });

  const load = useCallback(async () => {
    try {
      const [breakData, kmsData] = await Promise.all([
        apiFetch<BreakGlass[]>('/platform-ops/security/break-glass'),
        apiFetch<KmsRotation[]>('/platform-ops/security/kms-rotations'),
      ]);
      setRequests(breakData);
      setRotations(kmsData);
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load security controls'));
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(action: () => Promise<void>, success: string, failure: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await action();
      setNotice(success);
      await load();
    } catch (e) {
      setError(errorMessage(e, failure));
    } finally {
      setBusy(false);
    }
  }

  async function loadWorm() {
    setBusy(true);
    setError(null);
    try {
      setWorm(await apiFetch<WormCheck>('/platform-ops/security/worm-check'));
    } catch (e) {
      setError(errorMessage(e, 'Failed to run WORM metadata check'));
    } finally {
      setBusy(false);
    }
  }

  async function loadIsolation() {
    setBusy(true);
    setError(null);
    try {
      setIsolation(await apiFetch<IsolationCheck>('/platform-ops/security/tenant-isolation-check'));
    } catch (e) {
      setError(errorMessage(e, 'Failed to run tenant isolation check'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={16}>
      <Notice error={error} notice={notice} />

      <Panel title="Break-glass access" description="Least-privilege emergency access requests with independent approval (self-approval blocked).">
        <DataTable
          headers={['Scope', 'Reason', 'Status', 'Requested', 'Expires', 'Active', 'Actions']}
          rows={requests.map((row) => [
            row.scope,
            row.reason,
            <Badge key={row.id} variant={row.status === 'APPROVED' ? 'success' : row.status === 'PENDING' ? 'warning' : 'neutral'}>
              {row.status}
            </Badge>,
            formatDate(row.requestedAt),
            formatDate(row.expiresAt),
            row.active ? 'Yes' : 'No',
            <RowActions key={`${row.id}-actions`}>
              <Can anyOf="platform-ops:approve:security">
                {row.status === 'PENDING' ? (
                  <>
                    <Button
                      size="sm"
                      loading={busy}
                      onClick={() =>
                        void run(
                          async () => {
                            await apiFetch(`/platform-ops/security/break-glass/${row.id}/approve`, {
                              method: 'POST',
                              body: JSON.stringify({ note: 'Approved from platform ops' }),
                            });
                          },
                          'Break-glass request approved.',
                          'Failed to approve request',
                        )
                      }
                    >
                      Approve
                    </Button>
                    <Button
                      size="sm"
                      variant="danger"
                      loading={busy}
                      onClick={() =>
                        void run(
                          async () => {
                            await apiFetch(`/platform-ops/security/break-glass/${row.id}/reject`, {
                              method: 'POST',
                              body: JSON.stringify({ note: 'Rejected from platform ops' }),
                            });
                          },
                          'Break-glass request rejected.',
                          'Failed to reject request',
                        )
                      }
                    >
                      Reject
                    </Button>
                  </>
                ) : null}
              </Can>
              <Can anyOf="platform-ops:manage:security">
                {row.status === 'APPROVED' || row.status === 'PENDING' ? (
                  <Button
                    size="sm"
                    variant="outline"
                    loading={busy}
                    onClick={() =>
                      void run(
                        async () => {
                          await apiFetch(`/platform-ops/security/break-glass/${row.id}/revoke`, {
                            method: 'POST',
                            body: JSON.stringify({}),
                          });
                        },
                        'Break-glass request revoked.',
                        'Failed to revoke request',
                      )
                    }
                  >
                    Revoke
                  </Button>
                ) : null}
              </Can>
            </RowActions>,
          ])}
          empty="No break-glass requests."
        />
        <Can anyOf="platform-ops:manage:security">
          <FormRow>
            <TextField label="Reason" value={breakForm.reason} onChange={(value) => setBreakForm({ ...breakForm, reason: value })} />
            <TextField label="Scope" value={breakForm.scope} onChange={(value) => setBreakForm({ ...breakForm, scope: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!breakForm.reason.trim() || !breakForm.scope.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/security/break-glass', {
                    method: 'POST',
                    body: JSON.stringify({ reason: breakForm.reason, scope: breakForm.scope }),
                  });
                  setBreakForm({ reason: '', scope: '' });
                },
                'Break-glass request submitted.',
                'Failed to request break-glass access',
              )
            }
          >
            Request break-glass access
          </Button>
        </Can>
      </Panel>

      <Panel title="KMS / encryption key rotations" description="Rotation history for encryption keys; the previous active key for an alias is marked ROTATED.">
        <DataTable
          headers={['Key alias', 'Provider', 'Version', 'Status', 'Rotated', 'Next rotation']}
          rows={rotations.map((row) => [row.keyAlias, row.provider, row.keyVersion, row.status, formatDate(row.rotatedAt), formatDate(row.nextRotationAt)])}
          empty="No key rotation records."
        />
        <Can anyOf="platform-ops:manage:security">
          <FormRow>
            <TextField label="Key alias" value={kmsForm.keyAlias} onChange={(value) => setKmsForm({ ...kmsForm, keyAlias: value })} />
            <TextField label="Provider" value={kmsForm.provider} onChange={(value) => setKmsForm({ ...kmsForm, provider: value })} />
            <TextField label="Key version" value={kmsForm.keyVersion} onChange={(value) => setKmsForm({ ...kmsForm, keyVersion: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!kmsForm.keyAlias.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/security/kms-rotations', {
                    method: 'POST',
                    body: JSON.stringify({
                      keyAlias: kmsForm.keyAlias,
                      provider: kmsForm.provider,
                      keyVersion: Number(kmsForm.keyVersion) || 1,
                    }),
                  });
                  setKmsForm({ ...kmsForm, keyAlias: '', keyVersion: '1' });
                },
                'Key rotation recorded.',
                'Failed to record key rotation',
              )
            }
          >
            Record rotation
          </Button>
        </Can>
      </Panel>

      <Panel
        title="WORM audit retention check"
        description="Verifies hash-chained audit rows, chain heads, export cursor and 10-year retention metadata."
        actions={
          <Button size="sm" variant="outline" loading={busy} onClick={() => void loadWorm()}>
            Run WORM check
          </Button>
        }
      >
        {worm ? (
          <div style={{ fontSize: 13, display: 'grid', gap: 4 }}>
            <div>
              Verdict: <Badge variant={worm.verdict === 'PASS' ? 'success' : worm.verdict === 'PARTIAL' ? 'warning' : 'critical'}>{worm.verdict}</Badge>
            </div>
            <div>{worm.detail}</div>
            <div>
              Audit rows: {worm.auditRows} · chained: {worm.chainedRows} · unchained: {worm.unchainedRows} · chain heads: {worm.chainHeads}
            </div>
            <div>
              Export cursor: {formatDate(worm.exportCursorLastAt)} · retention: {worm.retentionYears} years · checked {formatDate(worm.checkedAt)}
            </div>
          </div>
        ) : (
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Run the check to inspect WORM retention metadata.</div>
        )}
      </Panel>

      <Panel
        title="Tenant isolation verification"
        description="Confirms hospital scope and zero cross-tenant rows for patient, encounter and audit reads."
        actions={
          <Button size="sm" variant="outline" loading={busy} onClick={() => void loadIsolation()}>
            Run isolation check
          </Button>
        }
      >
        {isolation ? (
          <Stack gap={8}>
            <div>
              Verdict: <Badge variant={isolation.verdict === 'PASS' ? 'success' : 'critical'}>{isolation.verdict}</Badge> · hospital {isolation.hospitalId}
            </div>
            <DataTable
              headers={['Check', 'Passed', 'Detail']}
              rows={isolation.checks.map((check) => [check.name, check.passed ? 'Yes' : 'No', check.detail])}
              empty="No checks ran."
            />
          </Stack>
        ) : (
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Run the check to verify tenant isolation.</div>
        )}
      </Panel>

      <AssurancePanels apiFetch={apiFetch} />

      <Panel title="VAPT, SAST, DAST and checklist" description="Security testing findings, remediation status and seeded VAPT checklist.">
        <VaptPanel apiFetch={apiFetch} />
      </Panel>

      <Panel title="Incident response" description="Declare, track and resolve security incidents with a response checklist and timeline.">
        <IncidentsPanel apiFetch={apiFetch} />
      </Panel>

      <Panel title="KMS integration hook and key rotation" description="Rotate keys through the configured KMS endpoint or sandbox fallback.">
        <KmsHookPanel apiFetch={apiFetch} />
      </Panel>
    </Stack>
  );
}
