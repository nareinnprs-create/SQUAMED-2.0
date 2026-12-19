'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Stack } from '@squamed/ui';
import { Can } from '@/components/can';
import { DataTable, FormRow, Notice, Panel, RowActions, SelectField, TextField, errorMessage, formatDate, toNumber, type ApiFetch } from '../shared';

interface SupportTicket {
  id: string;
  ticketRef: string;
  subject: string;
  priority: string;
  status: string;
  slaResponseDueAt: string | null;
  slaResolveDueAt: string | null;
  slaResponseBreached: boolean;
  slaResolveBreached: boolean;
}

interface ChecklistItem {
  id: string;
  itemKey: string;
  title: string;
  status: string;
  owner: string | null;
  dueDate: string | null;
}

interface SandboxConfig {
  id: string;
  name: string;
  baseUrl: string | null;
  dataResetCron: string | null;
  enabled: boolean;
}

interface Partner {
  id: string;
  name: string;
  contactEmail: string | null;
  status: string;
  tier: string | null;
  onboardingStatus: string;
  portalUrl: string | null;
}

interface Billing {
  id: string;
  listingCode: string;
  periodStart: string;
  periodEnd: string;
  grossAmount: number | string;
  revSharePercent: number | string;
  platformFee: number | string;
  netPayout: number | string;
  currency: string;
  status: string;
  invoiceRef: string | null;
}

export function CommercialTab({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tickets, setTickets] = useState<SupportTicket[]>([]);
  const [training, setTraining] = useState<ChecklistItem[]>([]);
  const [sandbox, setSandbox] = useState<SandboxConfig[]>([]);
  const [partners, setPartners] = useState<Partner[]>([]);
  const [billing, setBilling] = useState<Billing[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [ticketForm, setTicketForm] = useState({ subject: '', description: '', priority: 'P3' });
  const [trainingForm, setTrainingForm] = useState({ itemKey: '', title: '', owner: '' });
  const [sandboxForm, setSandboxForm] = useState({ name: '', baseUrl: '', dataResetCron: '0 0 3 * * *' });
  const [partnerForm, setPartnerForm] = useState({ name: '', contactEmail: '', tier: 'GOLD', region: 'IN' });
  const [billingForm, setBillingForm] = useState({ listingCode: '', grossAmount: '0', revSharePercent: '20', currency: 'USD' });

  const load = useCallback(async () => {
    try {
      const [ticketData, trainingData, sandboxData, partnerData, billingData] = await Promise.all([
        apiFetch<SupportTicket[]>('/platform-ops/commercial/support-tickets'),
        apiFetch<ChecklistItem[]>('/platform-ops/commercial/training'),
        apiFetch<SandboxConfig[]>('/platform-ops/commercial/sandbox-config'),
        apiFetch<Partner[]>('/platform-ops/commercial/partners'),
        apiFetch<Billing[]>('/platform-ops/commercial/marketplace-billing'),
      ]);
      setTickets(ticketData);
      setTraining(trainingData);
      setSandbox(sandboxData);
      setPartners(partnerData);
      setBilling(billingData);
      setError(null);
    } catch (e) {
      setError(errorMessage(e, 'Failed to load commercial data'));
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

      <Panel title="Support SLA tickets" description="Priority-based response and resolution clocks with breach flags.">
        <DataTable
          headers={['Ref', 'Subject', 'Priority', 'Status', 'Response due', 'Resolve due', 'Breached', 'Actions']}
          rows={tickets.map((row) => [
            row.ticketRef,
            row.subject,
            row.priority,
            row.status,
            formatDate(row.slaResponseDueAt),
            formatDate(row.slaResolveDueAt),
            row.slaResponseBreached || row.slaResolveBreached ? 'Yes' : 'No',
            <Can key={`${row.id}-actions`} anyOf="platform-ops:manage:commercial">
              {row.status !== 'RESOLVED' && row.status !== 'CLOSED' ? (
                <RowActions>
                  <Button
                    size="sm"
                    variant="outline"
                    loading={busy}
                    onClick={() =>
                      void run(
                        async () => {
                          await apiFetch(`/platform-ops/commercial/support-tickets/${row.id}`, {
                            method: 'PATCH',
                            body: JSON.stringify({ status: 'IN_PROGRESS' }),
                          });
                        },
                        'Ticket moved to in progress.',
                        'Failed to update ticket',
                      )
                    }
                  >
                    Start
                  </Button>
                  <Button
                    size="sm"
                    loading={busy}
                    onClick={() =>
                      void run(
                        async () => {
                          await apiFetch(`/platform-ops/commercial/support-tickets/${row.id}`, {
                            method: 'PATCH',
                            body: JSON.stringify({ status: 'RESOLVED', resolution: 'Resolved from platform ops' }),
                          });
                        },
                        'Ticket resolved.',
                        'Failed to resolve ticket',
                      )
                    }
                  >
                    Resolve
                  </Button>
                </RowActions>
              ) : null}
            </Can>,
          ])}
          empty="No support tickets."
        />
        <Can anyOf="platform-ops:manage:commercial">
          <FormRow>
            <TextField label="Subject" value={ticketForm.subject} onChange={(value) => setTicketForm({ ...ticketForm, subject: value })} />
            <TextField label="Description" value={ticketForm.description} onChange={(value) => setTicketForm({ ...ticketForm, description: value })} />
            <SelectField
              label="Priority"
              value={ticketForm.priority}
              onChange={(value) => setTicketForm({ ...ticketForm, priority: value })}
              options={[
                { value: 'P1', label: 'P1 - critical' },
                { value: 'P2', label: 'P2 - high' },
                { value: 'P3', label: 'P3 - normal' },
                { value: 'P4', label: 'P4 - low' },
              ]}
            />
          </FormRow>
          <Button
            loading={busy}
            disabled={!ticketForm.subject.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/commercial/support-tickets', {
                    method: 'POST',
                    body: JSON.stringify({
                      subject: ticketForm.subject,
                      description: ticketForm.description || undefined,
                      priority: ticketForm.priority,
                    }),
                  });
                  setTicketForm({ subject: '', description: '', priority: 'P3' });
                },
                'Support ticket created.',
                'Failed to create support ticket',
              )
            }
          >
            Create ticket
          </Button>
        </Can>
      </Panel>

      <Panel title="Onboarding / training checklist" description="Role-based onboarding and training items for hospital teams.">
        <DataTable
          headers={['Key', 'Title', 'Status', 'Owner', 'Due', 'Actions']}
          rows={training.map((row) => [
            row.itemKey,
            row.title,
            row.status,
            row.owner ?? '-',
            row.dueDate ?? '-',
            <Can key={`${row.id}-actions`} anyOf="platform-ops:manage:commercial">
              {row.status !== 'DONE' ? (
                <Button
                  size="sm"
                  loading={busy}
                  onClick={() =>
                    void run(
                      async () => {
                        await apiFetch(`/platform-ops/commercial/training/${row.id}`, {
                          method: 'PATCH',
                          body: JSON.stringify({ status: 'DONE' }),
                        });
                      },
                      'Training item completed.',
                      'Failed to update training item',
                    )
                  }
                >
                  Complete
                </Button>
              ) : null}
            </Can>,
          ])}
          empty="No training items yet."
        />
        <Can anyOf="platform-ops:manage:commercial">
          <FormRow>
            <TextField label="Item key" value={trainingForm.itemKey} onChange={(value) => setTrainingForm({ ...trainingForm, itemKey: value })} />
            <TextField label="Title" value={trainingForm.title} onChange={(value) => setTrainingForm({ ...trainingForm, title: value })} />
            <TextField label="Owner" value={trainingForm.owner} onChange={(value) => setTrainingForm({ ...trainingForm, owner: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!trainingForm.itemKey.trim() || !trainingForm.title.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/commercial/training', {
                    method: 'POST',
                    body: JSON.stringify({
                      checklistType: 'TRAINING',
                      itemKey: trainingForm.itemKey,
                      title: trainingForm.title,
                      owner: trainingForm.owner || undefined,
                    }),
                  });
                  setTrainingForm({ itemKey: '', title: '', owner: '' });
                },
                'Training item added.',
                'Failed to add training item',
              )
            }
          >
            Add training item
          </Button>
        </Can>
      </Panel>

      <Panel title="Sandbox configuration" description="Synthetic sandbox environment details and data reset schedule.">
        <DataTable
          headers={['Name', 'Base URL', 'Reset cron', 'Enabled']}
          rows={sandbox.map((row) => [row.name, row.baseUrl ?? '-', row.dataResetCron ?? '-', row.enabled ? 'Yes' : 'No'])}
          empty="No sandbox configuration."
        />
        <Can anyOf="platform-ops:manage:commercial">
          <FormRow>
            <TextField label="Name" value={sandboxForm.name} onChange={(value) => setSandboxForm({ ...sandboxForm, name: value })} />
            <TextField label="Base URL" value={sandboxForm.baseUrl} onChange={(value) => setSandboxForm({ ...sandboxForm, baseUrl: value })} />
            <TextField label="Data reset cron" value={sandboxForm.dataResetCron} onChange={(value) => setSandboxForm({ ...sandboxForm, dataResetCron: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!sandboxForm.name.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/commercial/sandbox-config', {
                    method: 'POST',
                    body: JSON.stringify({
                      name: sandboxForm.name,
                      baseUrl: sandboxForm.baseUrl || undefined,
                      dataResetCron: sandboxForm.dataResetCron || undefined,
                    }),
                  });
                },
                'Sandbox configuration saved.',
                'Failed to save sandbox configuration',
              )
            }
          >
            Save sandbox config
          </Button>
        </Can>
      </Panel>

      <Panel title="Partners and portal onboarding" description="Partner directory with onboarding status and portal metadata.">
        <DataTable
          headers={['Name', 'Contact', 'Tier', 'Status', 'Onboarding', 'Portal URL', 'Actions']}
          rows={partners.map((row) => [
            row.name,
            row.contactEmail ?? '-',
            row.tier ?? '-',
            row.status,
            <Badge key={row.id} variant={row.onboardingStatus === 'ONBOARDED' ? 'success' : 'warning'}>
              {row.onboardingStatus}
            </Badge>,
            row.portalUrl ?? '-',
            <Can key={`${row.id}-actions`} anyOf="platform-ops:manage:commercial">
              {row.onboardingStatus !== 'ONBOARDED' ? (
                <Button
                  size="sm"
                  loading={busy}
                  onClick={() =>
                    void run(
                      async () => {
                        await apiFetch(`/platform-ops/commercial/partners/${row.id}/onboarding`, {
                          method: 'POST',
                          body: JSON.stringify({ onboardingStatus: 'ONBOARDED' }),
                        });
                      },
                      'Partner onboarded.',
                      'Failed to update partner onboarding',
                    )
                  }
                >
                  Mark onboarded
                </Button>
              ) : null}
            </Can>,
          ])}
          empty="No partners yet."
        />
        <Can anyOf="platform-ops:manage:commercial">
          <FormRow>
            <TextField label="Partner name" value={partnerForm.name} onChange={(value) => setPartnerForm({ ...partnerForm, name: value })} />
            <TextField label="Contact email" value={partnerForm.contactEmail} onChange={(value) => setPartnerForm({ ...partnerForm, contactEmail: value })} />
            <TextField label="Tier" value={partnerForm.tier} onChange={(value) => setPartnerForm({ ...partnerForm, tier: value })} />
            <TextField label="Region" value={partnerForm.region} onChange={(value) => setPartnerForm({ ...partnerForm, region: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!partnerForm.name.trim()}
            onClick={() =>
              void run(
                async () => {
                  await apiFetch('/platform-ops/commercial/partners', {
                    method: 'POST',
                    body: JSON.stringify({
                      name: partnerForm.name,
                      contactEmail: partnerForm.contactEmail || undefined,
                      tier: partnerForm.tier || undefined,
                      region: partnerForm.region || undefined,
                    }),
                  });
                  setPartnerForm({ name: '', contactEmail: '', tier: 'GOLD', region: 'IN' });
                },
                'Partner created.',
                'Failed to create partner',
              )
            }
          >
            Create partner
          </Button>
        </Can>
      </Panel>

      <Panel title="Marketplace billing" description="Revenue-share billing records; platform fee and net payout are computed server-side.">
        <DataTable
          headers={['Listing', 'Period', 'Gross', 'Rev share %', 'Platform fee', 'Net payout', 'Currency', 'Status', 'Actions']}
          rows={billing.map((row) => [
            row.listingCode,
            `${row.periodStart} → ${row.periodEnd}`,
            String(row.grossAmount),
            `${row.revSharePercent}%`,
            String(row.platformFee),
            String(row.netPayout),
            row.currency,
            row.status,
            <Can key={`${row.id}-actions`} anyOf="platform-ops:manage:commercial">
              {row.status !== 'PAID' ? (
                <Button
                  size="sm"
                  loading={busy}
                  onClick={() =>
                    void run(
                      async () => {
                        await apiFetch(`/platform-ops/commercial/marketplace-billing/${row.id}/status`, {
                          method: 'PATCH',
                          body: JSON.stringify({ status: 'PAID', invoiceRef: `INV-${row.listingCode}` }),
                        });
                      },
                      'Billing record marked paid.',
                      'Failed to update billing record',
                    )
                  }
                >
                  Mark paid
                </Button>
              ) : null}
            </Can>,
          ])}
          empty="No marketplace billing records."
        />
        <Can anyOf="platform-ops:manage:commercial">
          <FormRow>
            <TextField label="Listing code" value={billingForm.listingCode} onChange={(value) => setBillingForm({ ...billingForm, listingCode: value })} />
            <TextField label="Gross amount" value={billingForm.grossAmount} onChange={(value) => setBillingForm({ ...billingForm, grossAmount: value })} />
            <TextField label="Rev share %" value={billingForm.revSharePercent} onChange={(value) => setBillingForm({ ...billingForm, revSharePercent: value })} />
            <TextField label="Currency" value={billingForm.currency} onChange={(value) => setBillingForm({ ...billingForm, currency: value })} />
          </FormRow>
          <Button
            loading={busy}
            disabled={!billingForm.listingCode.trim()}
            onClick={() =>
              void run(
                async () => {
                  const start = today();
                  const end = new Date(Date.now() + 30 * 24 * 3600 * 1000).toISOString().slice(0, 10);
                  await apiFetch('/platform-ops/commercial/marketplace-billing', {
                    method: 'POST',
                    body: JSON.stringify({
                      listingCode: billingForm.listingCode,
                      periodStart: start,
                      periodEnd: end,
                      grossAmount: toNumber(billingForm.grossAmount),
                      revSharePercent: toNumber(billingForm.revSharePercent, 20),
                      currency: billingForm.currency,
                    }),
                  });
                },
                'Billing record created.',
                'Failed to create billing record',
              )
            }
          >
            Create billing record
          </Button>
        </Can>
      </Panel>
    </Stack>
  );
}
