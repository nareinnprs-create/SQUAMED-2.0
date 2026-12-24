'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Grid,
  GridItem,
  PageHeader,
  Spinner,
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
import type { BadgeVariant } from '@squamed/ui';
import { formatInr } from '@/lib/format-inr';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

export interface CommandCentreAlert {
  id: string;
  severity: string;
  area: string;
  title: string;
  detail: string;
  count: number;
  link: string;
}

export interface CommandCentreOverview {
  generatedAt: string;
  hospitalId: string;
  beds: { total: number; occupied: number; available: number; occupancyPct: number };
  emergency: { activeRegistrations: number; triagePending: number; criticalEsi: number };
  ot: { todayCases: number; scheduled: number; inProgress: number };
  handoffs: {
    pending: number;
    accepted: number;
    overdue: number;
    byTargetDepartment: Record<string, number>;
  };
  pharmacy: {
    stockAlerts: number;
    expiringSoon: number;
    satelliteLocations: number;
    satelliteStockValue: number | string;
  };
  billing: {
    invoicesToday: number;
    collectedToday: number | string;
    outstandingInvoices: number;
    unpaidAmount: number | string;
  };
  quality: { openIncidents: number; openCapa: number };
  worklists: { total: number };
  alerts: CommandCentreAlert[];
  notes?: string[];
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

function severityTone(severity: string): BadgeVariant {
  if (severity === 'critical') return 'critical';
  if (severity === 'warning') return 'warning';
  return 'information';
}

function KpiCard({
  label,
  value,
  lines,
}: {
  label: string;
  value: string | number;
  lines: string[];
}) {
  return (
    <ContentPanel>
      <Stack gap={6}>
        <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{label}</span>
        <strong style={{ fontSize: 24, lineHeight: 1.2 }}>{value}</strong>
        {lines.map((line) => (
          <span key={line} style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            {line}
          </span>
        ))}
      </Stack>
    </ContentPanel>
  );
}

export function CommandCentreWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [data, setData] = useState<CommandCentreOverview | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const overview = await apiFetch<CommandCentreOverview>('/command-centre/overview');
      setData(overview);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the command centre');
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(
    ['emergency', 'handoff', 'pharmacy', 'billing', 'admission', 'ipd', 'surgery', 'laboratory', 'radiology'],
    load,
  );

  if (loading && !data) {
    return (
      <div style={{ padding: 24, display: 'flex', alignItems: 'center', gap: 12 }}>
        <Spinner size="sm" />
        <span style={{ fontSize: 14, color: 'var(--sq-fg-muted)' }}>Loading command centre…</span>
      </div>
    );
  }

  if (error && !data) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Hospital Command Centre')}
          description={t('Real-time hospital digital twin across beds, ED, OT, handoffs, pharmacy, billing and quality.')}
          actions={
            <Button size="sm" variant="outline" onClick={() => void load()}>
              {t('Retry')}
            </Button>
          }
        />
        <StatusIndicator tone="critical" label={error} />
      </div>
    );
  }

  if (!data) {
    return (
      <div style={{ padding: 24 }}>
        <StatusIndicator tone="critical" label="No command centre data available." />
      </div>
    );
  }

  const departmentRows = Object.entries(data.handoffs.byTargetDepartment ?? {}).sort((a, b) => b[1] - a[1]);

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Hospital Command Centre')}
        description={t('Real-time hospital digital twin across beds, ED, OT, handoffs, pharmacy, billing and quality.')}
        actions={
          <Button size="sm" variant="outline" onClick={() => void load()} loading={loading}>
            {t('Refresh')}
          </Button>
        }
      />
      <Stack gap={16}>
        {error ? <StatusIndicator tone="critical" label={error} /> : null}
        {(data.notes ?? []).length > 0 ? (
          <StatusIndicator tone="warning" label={`Partial data: ${(data.notes ?? []).join(', ')}`} />
        ) : null}

        <Grid cols={4} gap={16}>
          <GridItem span={1}>
            <KpiCard
              label="Bed occupancy"
              value={`${data.beds.occupancyPct}%`}
              lines={[
                `${data.beds.occupied} occupied · ${data.beds.available} available`,
                `${data.beds.total} total beds`,
              ]}
            />
          </GridItem>
          <GridItem span={1}>
            <KpiCard
              label="Emergency active"
              value={data.emergency.activeRegistrations}
              lines={[
                `${data.emergency.triagePending} triage pending`,
                `${data.emergency.criticalEsi} critical ESI`,
              ]}
            />
          </GridItem>
          <GridItem span={1}>
            <KpiCard
              label="OT cases today"
              value={data.ot.todayCases}
              lines={[`${data.ot.scheduled} scheduled`, `${data.ot.inProgress} in progress`]}
            />
          </GridItem>
          <GridItem span={1}>
            <KpiCard
              label="Handoffs pending"
              value={data.handoffs.pending}
              lines={[`${data.handoffs.accepted} accepted`, `${data.handoffs.overdue} overdue`]}
            />
          </GridItem>
          <GridItem span={1}>
            <KpiCard
              label="Pharmacy stock alerts"
              value={data.pharmacy.stockAlerts}
              lines={[
                `${data.pharmacy.expiringSoon} expiring soon`,
                `${data.pharmacy.satelliteLocations} satellite locations`,
                `Satellite stock ${formatInr(data.pharmacy.satelliteStockValue)}`,
              ]}
            />
          </GridItem>
          <GridItem span={1}>
            <KpiCard
              label="Collected today"
              value={formatInr(data.billing.collectedToday)}
              lines={[`${data.billing.invoicesToday} invoices today`]}
            />
          </GridItem>
          <GridItem span={1}>
            <KpiCard
              label="Outstanding"
              value={formatInr(data.billing.unpaidAmount)}
              lines={[`${data.billing.outstandingInvoices} unpaid invoices`]}
            />
          </GridItem>
          <GridItem span={1}>
            <KpiCard
              label="Quality & worklists"
              value={data.quality.openIncidents}
              lines={[
                `${data.quality.openCapa} open CAPA`,
                `${data.worklists.total} open worklist items`,
              ]}
            />
          </GridItem>
        </Grid>

        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>Prioritised alerts</h3>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Severity</TableHead>
                <TableHead>Area</TableHead>
                <TableHead>Alert</TableHead>
                <TableHead>Count</TableHead>
                <TableHead>Link</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {data.alerts.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No active alerts.</TableCell>
                </TableRow>
              ) : (
                data.alerts.map((alert) => (
                  <TableRow key={alert.id}>
                    <TableCell>
                      <Badge variant={severityTone(alert.severity)}>{alert.severity}</Badge>
                    </TableCell>
                    <TableCell>{alert.area}</TableCell>
                    <TableCell>
                      <div style={{ fontWeight: 600 }}>{alert.title}</div>
                      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{alert.detail}</div>
                    </TableCell>
                    <TableCell>{alert.count}</TableCell>
                    <TableCell>
                      <a href={alert.link}>{alert.link}</a>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h3 style={{ marginTop: 0 }}>Department handoff workload</h3>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Target department</TableHead>
                <TableHead>Open handoffs</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {departmentRows.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={2}>No open handoffs by department.</TableCell>
                </TableRow>
              ) : (
                departmentRows.map(([department, count]) => (
                  <TableRow key={department}>
                    <TableCell>{department}</TableCell>
                    <TableCell>{count}</TableCell>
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
