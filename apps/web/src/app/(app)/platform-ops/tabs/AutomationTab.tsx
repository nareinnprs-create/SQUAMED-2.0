'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Stack } from '@squamed/ui';
import { Can } from '@/components/can';
import { DataTable, FormRow, Notice, Panel, SelectField, TextField, errorMessage, formatDate, toNumber, type ApiFetch } from '../shared';

interface Runbook {
  id: string;
  alertCode: string;
  title: string;
  steps: string;
  owner: string | null;
  escalationContact: string | null;
  lastReviewedAt: string | null;
}

interface CostRecord {
  id: string;
  category: string;
  provider: string | null;
  periodStart: string;
  periodEnd: string;
  amount: number | string;
  currency: string;
}

interface CostSummary {
  totalAmount: number | string;
  currency: string;
  byCategory: Record<string, number | string>;
  records: number;
}

interface ChecklistItem {
  id: string;
  itemKey: string;
  title: string;
  status: string;
  category: string | null;
  targetRps: number | null;
  durationMinutes: number | null;
}

export function AutomationTab({ apiFetch }: { apiFetch: ApiFetch }) {
  const [runbooks, setRunbooks] = useState<Runbook[]>([]);
  const [costs, setCosts] = useState<CostRecord[]>([]);
  const [summary, setSummary] = useState<CostSummary | null>(null);
  const [loadChaos, setLoadChaos] = useState<ChecklistItem[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [runbookForm, setRunbookForm] = useState({ alertCode: '', title: '', steps: '', owner: '', escalationContact: '' });
  const [costForm, setCostForm] = useState({ category: 'COMPUTE', provider: 'cloud', amount: '0', currency: 'USD', periodStart: '', periodEnd: '' });

  const load = useCallback(async () => {
    try {
      const [runbookData, costData, summaryData, chaosData] = await Promise.all([
        apiFetch<Runbook[]>('/platform-ops/automation/runbooks'),
        apiFetch<CostRecord[]>('/platform-ops/automation/costs'),
        apiFetch<CostSummary>('/platform-ops/automation/costs/summary'),
        apiFetch<ChecklistItem[]>('/platform-ops/automation/load-chaos'),
      ]);
      setRunbooks(runbookData);
      setCosts(costData);
      setSummary(summaryData);
      setLoadChaos(chaosData);
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load automation data'));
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

  function today(): string {
    return new Date().toISOString().slice(0, 10);
  }

  return (
    <Stack gap={16}>
      <Notice error={error} notice={notice} />

      <Panel title="Alert runbooks" description="On-call runbook steps attached to alert codes.">
        <DataTable
          headers={['Alert code', 'Title', 'Steps', 'Owner', 'Escalation', 'Reviewed']}
          rows={runbooks.map((row) => [
            row.alertCode,
            row.title,
            row.steps,
            row.owner ?? '-',
            row.escalationContact ?? '-',
            formatDate(row.lastReviewedAt),
          ])}
          empty="No runbooks yet."
        />
        <Can anyOf="platform-ops:manage:automation">
          <FormRow>
            <TextField label="Alert code" value={runbookForm.alertCode} onChange={(value) => setRunbookForm({ ...runbookForm, alertCode: value })} />
            <TextField label="Title" value={runbookForm.title} onChange={(value) => setRunbookForm({ ...runbookForm, title: value })} />
            <TextField label="Steps" value={runbookForm.steps} onChange={(value) => setRunbookForm({ ...runbookForm, steps: value })} />
            <TextField label="Owner" value={runbookForm.owner} onChange={(value) => setRunbookForm({ ...runbookForm, owner: value })} />
            <TextField
              label="Escalation contact"
              value={runbookForm.escalationContact}
              onChange={(value) => setRunbookForm({ ...runbookForm, escalationContact: value })}
            />
          </FormRow>
          <Button
            loading={busy}
            disabled={!runbookForm.alertCode.trim() || !runbookForm.title.trim() || !runbookForm.steps.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/automation/runbooks', {
                    method: 'POST',
                    body: JSON.stringify({
                      alertCode: runbookForm.alertCode,
                      title: runbookForm.title,
                      steps: runbookForm.steps,
                      owner: runbookForm.owner || undefined,
                      escalationContact: runbookForm.escalationContact || undefined,
                    }),
                  });
                  setRunbookForm({ alertCode: '', title: '', steps: '', owner: '', escalationContact: '' });
                },
                'Runbook saved.',
                'Failed to save runbook',
              )
            }
          >
            Save runbook
          </Button>
        </Can>
      </Panel>

      <Panel title="Cost visibility" description="Infrastructure and AI cost records with category totals.">
        {summary ? (
          <div style={{ fontSize: 13 }}>
            Total: <strong>{summary.totalAmount} {summary.currency}</strong> across {summary.records} record(s) ·{' '}
            {Object.entries(summary.byCategory)
              .map(([category, amount]) => `${category}: ${amount}`)
              .join(' · ') || 'no categories yet'}
          </div>
        ) : null}
        <DataTable
          headers={['Category', 'Provider', 'Period', 'Amount', 'Currency']}
          rows={costs.map((row) => [row.category, row.provider ?? '-', `${row.periodStart} → ${row.periodEnd}`, String(row.amount), row.currency])}
          empty="No cost records yet."
        />
        <Can anyOf="platform-ops:manage:automation">
          <FormRow>
            <SelectField
              label="Category"
              value={costForm.category}
              onChange={(value) => setCostForm({ ...costForm, category: value })}
              options={[
                { value: 'COMPUTE', label: 'Compute' },
                { value: 'STORAGE', label: 'Storage' },
                { value: 'LLM', label: 'LLM / AI' },
                { value: 'EGRESS', label: 'Egress' },
                { value: 'LICENSES', label: 'Licenses' },
                { value: 'OTHER', label: 'Other' },
              ]}
            />
            <TextField label="Provider" value={costForm.provider} onChange={(value) => setCostForm({ ...costForm, provider: value })} />
            <TextField label="Amount" value={costForm.amount} onChange={(value) => setCostForm({ ...costForm, amount: value })} />
            <TextField label="Currency" value={costForm.currency} onChange={(value) => setCostForm({ ...costForm, currency: value })} />
            <TextField label="Period start" type="date" value={costForm.periodStart} onChange={(value) => setCostForm({ ...costForm, periodStart: value })} />
            <TextField label="Period end" type="date" value={costForm.periodEnd} onChange={(value) => setCostForm({ ...costForm, periodEnd: value })} />
          </FormRow>
          <Button
            loading={busy}
            onClick={() =>
              void run(
                async () => {
                  const start = costForm.periodStart || today();
                  const end = costForm.periodEnd || today();
                  await apiFetch('/platform-ops/automation/costs', {
                    method: 'POST',
                    body: JSON.stringify({
                      category: costForm.category,
                      provider: costForm.provider || undefined,
                      periodStart: start,
                      periodEnd: end,
                      amount: toNumber(costForm.amount),
                      currency: costForm.currency,
                    }),
                  });
                },
                'Cost record saved.',
                'Failed to save cost record',
              )
            }
          >
            Add cost record
          </Button>
        </Can>
      </Panel>

      <Panel title="Load and chaos test checklist" description="Repeatable load and chaos scenarios with pass/fail tracking.">
        <DataTable
          headers={['Category', 'Key', 'Scenario', 'Target RPS', 'Duration min', 'Status', 'Actions']}
          rows={loadChaos.map((row) => [
            row.category ?? '-',
            row.itemKey,
            row.title,
            row.targetRps ?? '-',
            row.durationMinutes ?? '-',
            <Badge key={row.id} variant={row.status === 'PASSED' ? 'success' : row.status === 'FAILED' ? 'critical' : 'warning'}>
              {row.status}
            </Badge>,
            <Can key={`${row.id}-actions`} anyOf="platform-ops:manage:automation">
              <div style={{ display: 'flex', gap: 6 }}>
                <Button
                  size="sm"
                  loading={busy}
                  onClick={() =>
                    void run(
                      async () => {
                        await apiFetch(`/platform-ops/automation/load-chaos/${row.id}`, {
                          method: 'PATCH',
                          body: JSON.stringify({ status: 'PASSED' }),
                        });
                      },
                      'Scenario marked passed.',
                      'Failed to update scenario',
                    )
                  }
                >
                  Passed
                </Button>
                <Button
                  size="sm"
                  variant="danger"
                  loading={busy}
                  onClick={() =>
                    void run(
                      async () => {
                        await apiFetch(`/platform-ops/automation/load-chaos/${row.id}`, {
                          method: 'PATCH',
                          body: JSON.stringify({ status: 'FAILED' }),
                        });
                      },
                      'Scenario marked failed.',
                      'Failed to update scenario',
                    )
                  }
                >
                  Failed
                </Button>
              </div>
            </Can>,
          ])}
          empty="No load/chaos scenarios."
        />
      </Panel>
    </Stack>
  );
}
