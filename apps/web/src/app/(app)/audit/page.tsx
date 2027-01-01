'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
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
  t,
} from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { Can } from '@/components/can';
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { formatIndianDateTime } from '@/lib/format-inr';
import { statusLabel } from '@/lib/labels';
import { useApi } from '../../../lib/use-api';

interface AuditLogView {
  id: string;
  actorUserId?: string | null;
  actorEmail?: string | null;
  action: string;
  entityType: string;
  entityId?: string | null;
  method?: string | null;
  path?: string | null;
  responseStatus?: number | null;
  occurredAt?: string | null;
  ipAddress?: string | null;
  chainSeq?: number | null;
  previousHash?: string | null;
  rowHash?: string | null;
  deviceId?: string | null;
  beforeState?: string | null;
  afterState?: string | null;
}

interface AuditVerifyView {
  ok: boolean;
  checked: number;
  breachedTenants: number;
  legacyRows: number;
  breaches: { hospitalId: string; seq?: number | null; reason: string }[];
  verifiedAt: string;
}

export default function AuditPage() {
  const { apiFetch, isReady } = useApi();
  const [logs, setLogs] = useState<AuditLogView[]>([]);
  const [verify, setVerify] = useState<AuditVerifyView | null>(null);
  const [limit, setLimit] = useState('50');
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const data = await apiFetch<AuditLogView[]>(`/audit/logs?limit=${limit}`);
      setLogs(data ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load audit log');
    } finally {
      setLoading(false);
    }
  }, [apiFetch, limit]);

  useEffect(() => {
    if (isReady) void load();
  }, [isReady, load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['audit', 'governance'], load);

  const [evidence, setEvidence] = useState<{ controls?: Array<Record<string, unknown>>; satisfied?: number; partial?: number; missing?: number } | null>(null);

  // H4.3: the certification pack, assembled from the system's own records.
  async function runEvidence() {
    setBusy(true);
    try {
      setEvidence(await apiFetch('/audit/evidence-pack'));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Evidence pack failed');
    } finally {
      setBusy(false);
    }
  }

  async function runVerify() {
    setBusy(true);
    try {
      const data = await apiFetch<AuditVerifyView>('/audit/verify', { method: 'POST' });
      setVerify(data ?? null);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Chain verification failed');
    } finally {
      setBusy(false);
    }
  }

  async function runExport() {
    setBusy(true);
    try {
      const data = await apiFetch<{ exported: number; objectKey: string | null }>('/audit/export', { method: 'POST' });
      setNotice(`Exported ${data.exported} audit row(s)${data.objectKey ? ` to ${data.objectKey}` : ''}.`);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Audit export failed');
    } finally {
      setBusy(false);
    }
  }

  if (loading && logs.length === 0 && !verify && !evidence) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Audit Viewer')}
        description={t('Append-only audit trail, hash-chained per tenant (ADR-9). Verify integrity and review who did what, from which device.')}
        actions={
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <div style={{ width: 140 }}>
              <Select aria-label="Rows per page" value={limit} onChange={(e) => setLimit(e.target.value)}>
                {['25', '50', '100'].map((n) => (
                  <option key={n} value={n}>
                    {n} rows
                  </option>
                ))}
              </Select>
            </div>
            <Button size="sm" onClick={() => void runVerify()} loading={busy}>
              Verify chain
            </Button>
            <Button variant="outline" size="sm" onClick={() => void runEvidence()} loading={busy}>
              Evidence pack
            </Button>
            <Can anyOf="audit:export:audit">
              <Button variant="outline" size="sm" onClick={() => void runExport()} loading={busy}>
                Export now
              </Button>
            </Can>
            <Button variant="outline" size="sm" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
          </div>
        }
      />

      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Retry')}
          </Button>
        </div>
      ) : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        {evidence ? (
          <ContentPanel>
            <Stack gap={8}>
              <span style={{ fontSize: 13 }}>
                {String(evidence.satisfied ?? 0)} satisfied · {String(evidence.partial ?? 0)} partial · {String(evidence.missing ?? 0)} missing
              </span>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Control</TableHead>
                    <TableHead>Standard</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {(evidence.controls ?? []).map((control, index) => (
                    <TableRow key={index}>
                      <TableCell>{String(control.title ?? control.code ?? '')}</TableCell>
                      <TableCell>{String(control.standard ?? '')}</TableCell>
                      <TableCell>
                        <Badge variant={control.status === 'SATISFIED' ? 'success' : control.status === 'PARTIAL' ? 'warning' : 'critical'}>
                          {statusLabel(String(control.status ?? ''))}
                        </Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </Stack>
          </ContentPanel>
        ) : null}

        {verify ? (
          <ContentPanel>
            <Stack gap={8}>
              <Badge variant={verify.ok ? 'success' : 'critical'}>
                {verify.ok ? 'Chain intact' : 'Chain broken'}
              </Badge>
              <span style={{ fontSize: 13 }}>
                {verify.checked} rows verified · {verify.breachedTenants} breached tenant(s) · {verify.legacyRows} legacy (pre-chain) rows
              </span>
              {verify.breaches.length > 0 ? (
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Tenant</TableHead>
                      <TableHead>Seq</TableHead>
                      <TableHead>{t('Reason')}</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {verify.breaches.map((b, i) => (
                      <TableRow key={`${b.hospitalId}-${i}`}>
                        <TableCell style={{ fontFamily: 'monospace', fontSize: 12 }}>{b.hospitalId.slice(0, 8)}</TableCell>
                        <TableCell>{b.seq ?? '-'}</TableCell>
                        <TableCell style={{ fontFamily: 'monospace', fontSize: 12 }}>{b.reason}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              ) : null}
            </Stack>
          </ContentPanel>
        ) : null}

        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('When')}</TableHead>
                <TableHead>{t('Actor')}</TableHead>
                <TableHead>{t('Action')}</TableHead>
                <TableHead>Entity</TableHead>
                <TableHead>{t('Request')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>Chain</TableHead>
                <TableHead>Device</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {logs.length === 0 ? (
                <TableRow>
                  <TableCell>No audit rows found.</TableCell>
                </TableRow>
              ) : (
                logs.map((log) => (
                  <TableRow key={log.id}>
                    <TableCell style={{ fontSize: 12 }}>{log.occurredAt ? formatIndianDateTime(log.occurredAt) : '-'}</TableCell>
                    <TableCell style={{ fontSize: 12 }}>{log.actorEmail ?? log.actorUserId?.slice(0, 8) ?? 'system'}</TableCell>
                    <TableCell>
                      <Badge variant={log.responseStatus && log.responseStatus >= 400 ? 'critical' : 'information'}>{statusLabel(log.action)}</Badge>
                    </TableCell>
                    <TableCell style={{ fontSize: 12 }}>
                      {statusLabel(log.entityType)}
                      {log.entityId ? ` · ${log.entityId.slice(0, 8)}` : ''}
                    </TableCell>
                    <TableCell style={{ fontFamily: 'monospace', fontSize: 12 }}>
                      {log.method ?? ''} {log.path ?? ''}
                    </TableCell>
                    <TableCell>{log.responseStatus ?? '-'}</TableCell>
                    <TableCell style={{ fontFamily: 'monospace', fontSize: 12 }}>
                      {log.chainSeq != null ? `#${log.chainSeq} ${log.rowHash?.slice(0, 8) ?? ''}` : 'legacy'}
                    </TableCell>
                    <TableCell style={{ fontFamily: 'monospace', fontSize: 12 }}>{log.deviceId?.slice(0, 8) ?? '-'}</TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>
    </div>
  );
}
