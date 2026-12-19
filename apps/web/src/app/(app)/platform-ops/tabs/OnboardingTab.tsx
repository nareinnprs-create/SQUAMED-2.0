'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Stack } from '@squamed/ui';
import { Can } from '@/components/can';
import { DataTable, FormRow, Notice, Panel, RowActions, SelectField, TextField, errorMessage, formatDate, toNumber, type ApiFetch } from '../shared';

interface Onboarding {
  id: string;
  tenantName: string;
  status: string;
  currentStep: string | null;
  owner: string | null;
  goLiveDate: string | null;
}

interface FeatureFlag {
  id: string;
  hospitalId: string | null;
  flagKey: string;
  name: string;
  enabled: boolean;
  rolloutPercent: number;
}

interface UsageMeter {
  id: string;
  metricKey: string;
  quantity: number | string;
  unit: string;
  periodStart: string;
  periodEnd: string;
}

interface SubscriptionRecord {
  id: string;
  planCode: string;
  status: string;
  billingCycle: string;
  amount: number | string;
  currency: string;
  startedAt: string;
  renewsAt: string | null;
}

interface DataRequest {
  id: string;
  requestType: string;
  subjectType: string;
  subjectRef: string;
  status: string;
  reason: string | null;
  completedAt: string | null;
}

export function OnboardingTab({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tenants, setTenants] = useState<Onboarding[]>([]);
  const [flags, setFlags] = useState<FeatureFlag[]>([]);
  const [usage, setUsage] = useState<UsageMeter[]>([]);
  const [subscriptions, setSubscriptions] = useState<SubscriptionRecord[]>([]);
  const [requests, setRequests] = useState<DataRequest[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [tenantForm, setTenantForm] = useState({ tenantName: '', status: 'IN_PROGRESS', currentStep: 'KICKOFF', owner: '', goLiveDate: '' });
  const [flagForm, setFlagForm] = useState({ flagKey: '', name: '', enabled: true, rolloutPercent: '100' });
  const [usageForm, setUsageForm] = useState({ metricKey: 'active_users', quantity: '1', unit: 'count', periodStart: '', periodEnd: '' });
  const [subForm, setSubForm] = useState({ planCode: 'STANDARD', billingCycle: 'MONTHLY', amount: '0', currency: 'INR' });
  const [requestForm, setRequestForm] = useState({ requestType: 'EXPORT', subjectType: 'PATIENT', subjectRef: '', reason: '' });

  const load = useCallback(async () => {
    try {
      const [tenantData, flagData, usageData, subData, requestData] = await Promise.all([
        apiFetch<Onboarding[]>('/platform-ops/onboarding/tenants'),
        apiFetch<FeatureFlag[]>('/platform-ops/onboarding/feature-flags'),
        apiFetch<UsageMeter[]>('/platform-ops/onboarding/usage'),
        apiFetch<SubscriptionRecord[]>('/platform-ops/onboarding/subscriptions'),
        apiFetch<DataRequest[]>('/platform-ops/onboarding/data-requests'),
      ]);
      setTenants(tenantData);
      setFlags(flagData);
      setUsage(usageData);
      setSubscriptions(subData);
      setRequests(requestData);
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load onboarding data'));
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

      <Panel title="Tenant onboarding" description="Onboarding status and go-live checklist for each hospital.">
        <DataTable
          headers={['Tenant', 'Status', 'Current step', 'Owner', 'Go-live', 'Notes']}
          rows={tenants.map((row) => [row.tenantName, row.status, row.currentStep ?? '-', row.owner ?? '-', row.goLiveDate ?? '-', ''])}
          empty="No onboarding records yet."
        />
        <Can anyOf="platform-ops:manage:onboarding">
          <FormRow>
            <TextField label="Tenant name" value={tenantForm.tenantName} onChange={(value) => setTenantForm({ ...tenantForm, tenantName: value })} />
            <SelectField
              label="Status"
              value={tenantForm.status}
              onChange={(value) => setTenantForm({ ...tenantForm, status: value })}
              options={[
                { value: 'IN_PROGRESS', label: 'In progress' },
                { value: 'BLOCKED', label: 'Blocked' },
                { value: 'LIVE', label: 'Live' },
                { value: 'PAUSED', label: 'Paused' },
              ]}
            />
            <TextField label="Current step" value={tenantForm.currentStep} onChange={(value) => setTenantForm({ ...tenantForm, currentStep: value })} />
            <TextField label="Owner" value={tenantForm.owner} onChange={(value) => setTenantForm({ ...tenantForm, owner: value })} />
            <TextField label="Go-live date" type="date" value={tenantForm.goLiveDate} onChange={(value) => setTenantForm({ ...tenantForm, goLiveDate: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!tenantForm.tenantName.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/onboarding/tenants', {
                    method: 'POST',
                    body: JSON.stringify({
                      tenantName: tenantForm.tenantName,
                      status: tenantForm.status,
                      currentStep: tenantForm.currentStep || undefined,
                      owner: tenantForm.owner || undefined,
                      goLiveDate: tenantForm.goLiveDate || undefined,
                    }),
                  });
                },
                'Onboarding saved.',
                'Failed to save onboarding',
              )
            }
          >
            Save onboarding
          </Button>
        </Can>
      </Panel>

      <Panel title="Feature flags / entitlements" description="Tenant overrides win over global flags; rollout must be above 0% to evaluate enabled.">
        <DataTable
          headers={['Flag key', 'Name', 'Scope', 'Enabled', 'Rollout %']}
          rows={flags.map((row) => [row.flagKey, row.name, row.hospitalId ? 'TENANT' : 'GLOBAL', row.enabled ? 'Yes' : 'No', `${row.rolloutPercent}%`])}
          empty="No feature flags configured."
        />
        <Can anyOf="platform-ops:manage:onboarding">
          <FormRow>
            <TextField label="Flag key" value={flagForm.flagKey} onChange={(value) => setFlagForm({ ...flagForm, flagKey: value })} />
            <TextField label="Name" value={flagForm.name} onChange={(value) => setFlagForm({ ...flagForm, name: value })} />
            <SelectField
              label="Enabled"
              value={flagForm.enabled ? 'true' : 'false'}
              onChange={(value) => setFlagForm({ ...flagForm, enabled: value === 'true' })}
              options={[
                { value: 'true', label: 'Enabled' },
                { value: 'false', label: 'Disabled' },
              ]}
            />
            <TextField label="Rollout %" value={flagForm.rolloutPercent} onChange={(value) => setFlagForm({ ...flagForm, rolloutPercent: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!flagForm.flagKey.trim() || !flagForm.name.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/onboarding/feature-flags', {
                    method: 'POST',
                    body: JSON.stringify({
                      flagKey: flagForm.flagKey,
                      name: flagForm.name,
                      enabled: flagForm.enabled,
                      rolloutPercent: toNumber(flagForm.rolloutPercent, 100),
                    }),
                  });
                },
                'Feature flag saved.',
                'Failed to save feature flag',
              )
            }
          >
            Save feature flag
          </Button>
        </Can>
      </Panel>

      <Panel title="Usage metering" description="Metered usage records feeding subscription and billing reviews.">
        <DataTable
          headers={['Metric', 'Quantity', 'Unit', 'Period start', 'Period end']}
          rows={usage.map((row) => [row.metricKey, String(row.quantity), row.unit, row.periodStart, row.periodEnd])}
          empty="No usage recorded yet."
        />
        <Can anyOf="platform-ops:manage:onboarding">
          <FormRow>
            <TextField label="Metric key" value={usageForm.metricKey} onChange={(value) => setUsageForm({ ...usageForm, metricKey: value })} />
            <TextField label="Quantity" value={usageForm.quantity} onChange={(value) => setUsageForm({ ...usageForm, quantity: value })} />
            <TextField label="Unit" value={usageForm.unit} onChange={(value) => setUsageForm({ ...usageForm, unit: value })} />
            <TextField label="Period start" type="date" value={usageForm.periodStart} onChange={(value) => setUsageForm({ ...usageForm, periodStart: value })} />
            <TextField label="Period end" type="date" value={usageForm.periodEnd} onChange={(value) => setUsageForm({ ...usageForm, periodEnd: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!usageForm.metricKey.trim() || !usageForm.periodStart || !usageForm.periodEnd}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/onboarding/usage', {
                    method: 'POST',
                    body: JSON.stringify({
                      metricKey: usageForm.metricKey,
                      quantity: toNumber(usageForm.quantity),
                      unit: usageForm.unit || 'count',
                      periodStart: usageForm.periodStart,
                      periodEnd: usageForm.periodEnd,
                    }),
                  });
                },
                'Usage recorded.',
                'Failed to record usage',
              )
            }
          >
            Record usage
          </Button>
        </Can>
      </Panel>

      <Panel title="Subscription records" description="Commercial plan records kept alongside the entitlement engine.">
        <DataTable
          headers={['Plan', 'Status', 'Cycle', 'Amount', 'Currency', 'Started', 'Renews']}
          rows={subscriptions.map((row) => [row.planCode, row.status, row.billingCycle, String(row.amount), row.currency, row.startedAt, row.renewsAt ?? '-'])}
          empty="No subscription records yet."
        />
        <Can anyOf="platform-ops:manage:onboarding">
          <FormRow>
            <TextField label="Plan code" value={subForm.planCode} onChange={(value) => setSubForm({ ...subForm, planCode: value })} />
            <SelectField
              label="Billing cycle"
              value={subForm.billingCycle}
              onChange={(value) => setSubForm({ ...subForm, billingCycle: value })}
              options={[
                { value: 'MONTHLY', label: 'Monthly' },
                { value: 'QUARTERLY', label: 'Quarterly' },
                { value: 'ANNUAL', label: 'Annual' },
              ]}
            />
            <TextField label="Amount" value={subForm.amount} onChange={(value) => setSubForm({ ...subForm, amount: value })} />
            <TextField label="Currency" value={subForm.currency} onChange={(value) => setSubForm({ ...subForm, currency: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!subForm.planCode.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/onboarding/subscriptions', {
                    method: 'POST',
                    body: JSON.stringify({
                      planCode: subForm.planCode,
                      billingCycle: subForm.billingCycle,
                      amount: toNumber(subForm.amount),
                      currency: subForm.currency,
                      startedAt: today(),
                    }),
                  });
                },
                'Subscription record created.',
                'Failed to create subscription record',
              )
            }
          >
            Create subscription
          </Button>
        </Can>
      </Panel>

      <Panel title="Data export / deletion requests" description="Track subject data export and deletion requests through completion.">
        <DataTable
          headers={['Type', 'Subject', 'Status', 'Reason', 'Completed', 'Actions']}
          rows={requests.map((row) => [
            row.requestType,
            `${row.subjectType}: ${row.subjectRef}`,
            <Badge key={row.id} variant={row.status === 'COMPLETED' ? 'success' : row.status === 'REJECTED' ? 'critical' : 'warning'}>
              {row.status}
            </Badge>,
            row.reason ?? '-',
            formatDate(row.completedAt),
            <Can key={`${row.id}-action`} anyOf="platform-ops:manage:onboarding">
              <RowActions>
                {row.status !== 'COMPLETED' && row.status !== 'REJECTED' ? (
                  <>
                    <Button
                      size="sm"
                      variant="outline"
                      loading={busy}
                      onClick={() =>
                        void run(
                          async () => {
                            await apiFetch(`/platform-ops/onboarding/data-requests/${row.id}/status`, {
                              method: 'POST',
                              body: JSON.stringify({ status: 'PROCESSING' }),
                            });
                          },
                          'Request marked processing.',
                          'Failed to update request',
                        )
                      }
                    >
                      Processing
                    </Button>
                    <Button
                      size="sm"
                      loading={busy}
                      onClick={() =>
                        void run(
                          async () => {
                            await apiFetch(`/platform-ops/onboarding/data-requests/${row.id}/status`, {
                              method: 'POST',
                              body: JSON.stringify({ status: 'COMPLETED', resolution: 'Completed from platform ops console' }),
                            });
                          },
                          'Request completed.',
                          'Failed to complete request',
                        )
                      }
                    >
                      Complete
                    </Button>
                  </>
                ) : null}
              </RowActions>
            </Can>,
          ])}
          empty="No data requests yet."
        />
        <Can anyOf="platform-ops:manage:onboarding">
          <FormRow>
            <SelectField
              label="Request type"
              value={requestForm.requestType}
              onChange={(value) => setRequestForm({ ...requestForm, requestType: value })}
              options={[
                { value: 'EXPORT', label: 'Export' },
                { value: 'DELETION', label: 'Deletion' },
              ]}
            />
            <TextField label="Subject type" value={requestForm.subjectType} onChange={(value) => setRequestForm({ ...requestForm, subjectType: value })} />
            <TextField label="Subject reference" value={requestForm.subjectRef} onChange={(value) => setRequestForm({ ...requestForm, subjectRef: value })} />
            <TextField label="Reason" value={requestForm.reason} onChange={(value) => setRequestForm({ ...requestForm, reason: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!requestForm.subjectType.trim() || !requestForm.subjectRef.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/onboarding/data-requests', {
                    method: 'POST',
                    body: JSON.stringify({
                      requestType: requestForm.requestType,
                      subjectType: requestForm.subjectType,
                      subjectRef: requestForm.subjectRef,
                      reason: requestForm.reason || undefined,
                    }),
                  });
                },
                'Data request created.',
                'Failed to create data request',
              )
            }
          >
            Create data request
          </Button>
        </Can>
      </Panel>
    </Stack>
  );
}
