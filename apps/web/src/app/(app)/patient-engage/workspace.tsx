'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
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
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { EntityPicker } from '@/components/ux/entity-picker';
import type { PickerOption } from '@/components/pickers/types';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

function PatientPicker({
  apiFetch,
  value,
  onChange,
}: {
  apiFetch: ApiFetch;
  value: string;
  onChange: (patientId: string) => void;
}) {
  const [selected, setSelected] = useState<PickerOption | null>(null);
  useEffect(() => {
    if (!value) setSelected(null);
  }, [value]);
  return (
    <EntityPicker
      apiFetch={apiFetch}
      kind="patients"
      label="Patient"
      value={selected}
      onChange={(option) => {
        setSelected(option);
        onChange(option?.id ?? '');
      }}
    />
  );
}

const CHANNELS = ['WHATSAPP', 'SMS', 'IVR', 'EMAIL'];
const CATEGORIES = ['APPOINTMENT', 'REMINDER', 'PAYMENT', 'REPORT', 'FEEDBACK', 'EDUCATION'];

interface Template {
  id: string;
  templateKey: string;
  name: string;
  channel: string;
  category: string;
  languageCode: string;
  dltTemplateId: string | null;
  body: string;
  variables: unknown;
  isActive: boolean;
}

interface Preference {
  id: string;
  patientId: string;
  preferredLanguage: string;
  preferredChannel: string;
  whatsappOptIn: boolean;
  smsOptIn: boolean;
  ivrOptIn: boolean;
  dnd: boolean;
}

interface Campaign {
  id: string;
  name: string;
  channel: string;
  category: string;
  templateKey: string;
  status: string;
  totalRecipients: number;
  sentCount: number;
  failedCount: number;
  scheduledAt: string | null;
  notes: string | null;
}

interface Message {
  id: string;
  campaignId: string | null;
  patientId: string;
  channel: string;
  recipientAddress: string | null;
  languageCode: string;
  templateKey: string | null;
  body: string;
  status: string;
  providerReference: string | null;
  errorMessage: string | null;
  createdAt: string | null;
}

interface Feedback {
  id: string;
  patientId: string | null;
  npsScore: number | null;
  rating: number | null;
  comments: string | null;
  category: string | null;
  status: string;
}

interface Summary {
  templates: number;
  activeTemplates: number;
  campaigns: number;
  queuedMessages: number;
  sentMessages: number;
  failedMessages: number;
  averageNps: number | null;
  averageRating: number | null;
  openFeedback: number;
}

const emptyTemplateForm = {
  id: '',
  templateKey: '',
  name: '',
  channel: 'WHATSAPP',
  category: 'APPOINTMENT',
  languageCode: 'en',
  dltTemplateId: '',
  body: '',
};

const emptyCampaignForm = {
  name: '',
  channel: 'WHATSAPP',
  category: 'REMINDER',
  templateKey: '',
  patientIds: '',
  scheduledAt: '',
  notes: '',
};

const emptyMessageForm = {
  patientId: '',
  channel: 'WHATSAPP',
  templateKey: '',
  languageCode: '',
  variables: '{}',
};

const emptyPreferenceForm = {
  patientId: '',
  preferredLanguage: 'en',
  preferredChannel: 'WHATSAPP',
  whatsappOptIn: true,
  smsOptIn: true,
  ivrOptIn: true,
  dnd: false,
};

const emptyFeedbackForm = {
  patientId: '',
  npsScore: '',
  rating: '',
  category: 'OPD',
  comments: '',
};

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['SENT', 'DELIVERED', 'READ', 'COMPLETED', 'CLOSED'].includes(upper)) return 'success';
  if (['FAILED', 'CANCELLED', 'OPTED_OUT'].includes(upper)) return 'critical';
  if (['QUEUED', 'NEW', 'SCHEDULED'].includes(upper)) return 'warning';
  if (['RUNNING', 'ACKNOWLEDGED'].includes(upper)) return 'information';
  return 'neutral';
}

function summaryCards(summary: Summary | null) {
  if (!summary) return [];
  return [
    { label: 'Templates', value: `${summary.activeTemplates ?? 0} / ${summary.templates ?? 0}` },
    { label: 'Campaigns', value: String(summary.campaigns ?? 0) },
    { label: 'Queued', value: String(summary.queuedMessages ?? 0) },
    { label: 'Sent', value: String(summary.sentMessages ?? 0) },
    { label: 'Failed', value: String(summary.failedMessages ?? 0) },
    { label: 'Avg NPS', value: summary.averageNps == null ? '-' : String(summary.averageNps) },
    { label: 'Avg rating', value: summary.averageRating == null ? '-' : String(summary.averageRating) },
    { label: 'Open feedback', value: String(summary.openFeedback ?? 0) },
  ];
}

export function PatientEngageWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('templates');
  const [templates, setTemplates] = useState<Template[]>([]);
  const [preferences, setPreferences] = useState<Preference[]>([]);
  const [campaigns, setCampaigns] = useState<Campaign[]>([]);
  const [messages, setMessages] = useState<Message[]>([]);
  const [feedback, setFeedback] = useState<Feedback[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [templateForm, setTemplateForm] = useState(emptyTemplateForm);
  const [prefForm, setPrefForm] = useState(emptyPreferenceForm);
  const [campaignForm, setCampaignForm] = useState(emptyCampaignForm);
  const [msgForm, setMsgForm] = useState(emptyMessageForm);
  const [fbForm, setFbForm] = useState(emptyFeedbackForm);

  const load = useCallback(async () => {
    try {
      const [tpl, pref, camp, msg, fb, sum] = await Promise.all([
        apiFetch<Template[]>('/patient-engage/templates').catch(() => [] as Template[]),
        apiFetch<Preference[]>('/patient-engage/preferences').catch(() => [] as Preference[]),
        apiFetch<Campaign[]>('/patient-engage/campaigns').catch(() => [] as Campaign[]),
        apiFetch<Message[]>('/patient-engage/messages').catch(() => [] as Message[]),
        apiFetch<Feedback[]>('/patient-engage/feedback').catch(() => [] as Feedback[]),
        apiFetch<Summary>('/patient-engage/summary').catch(() => null),
      ]);
      setTemplates(Array.isArray(tpl) ? tpl : []);
      setPreferences(Array.isArray(pref) ? pref : []);
      setCampaigns(Array.isArray(camp) ? camp : []);
      setMessages(Array.isArray(msg) ? msg : []);
      setFeedback(Array.isArray(fb) ? fb : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load patient engagement hub');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['patientengage'], load);

  async function act(path: string, key: string, body: Record<string, unknown> = {}, method = 'POST') {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: JSON.stringify(body) });
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
      return false;
    } finally {
      setBusy(null);
    }
  }

  async function saveTemplate() {
    const payload = {
      templateKey: templateForm.templateKey,
      name: templateForm.name,
      channel: templateForm.channel,
      category: templateForm.category,
      languageCode: templateForm.languageCode,
      dltTemplateId: templateForm.dltTemplateId || null,
      body: templateForm.body,
      variables: ['patientName'],
    };
    const ok = templateForm.id
      ? await act(`/patient-engage/templates/${templateForm.id}`, 'template', payload, 'PUT')
      : await act('/patient-engage/templates', 'template', payload, 'POST');
    if (ok) {
      setTemplateForm(emptyTemplateForm);
      setNotice(templateForm.id ? 'Template updated.' : 'Template created.');
    }
  }

  async function toggleTemplate(row: Template) {
    const ok = await act(`/patient-engage/templates/${row.id}/active`, `tpl-${row.id}`, { isActive: !row.isActive }, 'PATCH');
    if (ok) setNotice(`Template ${!row.isActive ? 'enabled' : 'disabled'}.`);
  }

  async function savePreference() {
    const ok = await act(
      '/patient-engage/preferences',
      'pref',
      {
        patientId: prefForm.patientId,
        preferredLanguage: prefForm.preferredLanguage,
        preferredChannel: prefForm.preferredChannel,
        whatsappOptIn: prefForm.whatsappOptIn,
        smsOptIn: prefForm.smsOptIn,
        ivrOptIn: prefForm.ivrOptIn,
        dnd: prefForm.dnd,
      },
      'PUT',
    );
    if (ok) setNotice('Preference saved.');
  }

  async function createCampaign() {
    const patientIds = campaignForm.patientIds
      .split(',')
      .map((id) => id.trim())
      .filter(Boolean);
    const ok = await act('/patient-engage/campaigns', 'campaign', {
      name: campaignForm.name,
      channel: campaignForm.channel,
      category: campaignForm.category,
      templateKey: campaignForm.templateKey,
      targetFilter: patientIds.length > 0 ? { patientIds } : {},
      scheduledAt: campaignForm.scheduledAt ? new Date(campaignForm.scheduledAt).toISOString() : null,
      notes: campaignForm.notes || null,
    });
    if (ok) {
      setCampaignForm(emptyCampaignForm);
      setNotice('Campaign created.');
    }
  }

  async function runCampaign(row: Campaign) {
    const ok = await act(`/patient-engage/campaigns/${row.id}/run`, `camp-${row.id}`);
    if (ok) setNotice('Campaign run completed.');
  }

  async function sendMessage() {
    let variables: Record<string, unknown> = {};
    try {
      variables = msgForm.variables.trim() ? (JSON.parse(msgForm.variables) as Record<string, unknown>) : {};
    } catch {
      setError('Variables must be a valid JSON object.');
      return;
    }
    const ok = await act('/patient-engage/messages/send', 'send', {
      patientId: msgForm.patientId,
      channel: msgForm.channel || null,
      templateKey: msgForm.templateKey,
      languageCode: msgForm.languageCode || null,
      variables,
    });
    if (ok) setNotice('Message sent.');
  }

  async function updateDelivery(row: Message, status: string) {
    const ok = await act(`/patient-engage/messages/${row.id}/delivery`, `msg-${row.id}`, { status });
    if (ok) setNotice(`Message marked ${status}.`);
  }

  async function createFeedback() {
    const ok = await act('/patient-engage/feedback', 'feedback', {
      patientId: fbForm.patientId || null,
      npsScore: fbForm.npsScore ? Number(fbForm.npsScore) : null,
      rating: fbForm.rating ? Number(fbForm.rating) : null,
      category: fbForm.category || null,
      comments: fbForm.comments || null,
    });
    if (ok) {
      setFbForm(emptyFeedbackForm);
      setNotice('Feedback recorded.');
    }
  }

  async function updateFeedbackStatus(row: Feedback, status: string) {
    const ok = await act(`/patient-engage/feedback/${row.id}/status`, `fb-${row.id}`, { status }, 'PATCH');
    if (ok) setNotice(`Feedback ${status.toLowerCase()}.`);
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Patient engagement hub')}
        description="India patient communication: DLT-ready templates, multilingual preferences, campaigns, outbound messages and feedback."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        {summary ? (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))', gap: 10 }}>
            {summaryCards(summary).map((card) => (
              <ContentPanel key={card.label}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{card.label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{card.value}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="templates">Templates</TabsTrigger>
            <TabsTrigger value="preferences">Preferences</TabsTrigger>
            <TabsTrigger value="campaigns">Campaigns</TabsTrigger>
            <TabsTrigger value="messages">Messages</TabsTrigger>
            <TabsTrigger value="feedback">Feedback</TabsTrigger>
          </TabsList>

          <TabsContent value="templates">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Key</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Channel</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>DLT ID</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {templates.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No templates configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {templates.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.templateKey}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.channel}</TableCell>
                        <TableCell>{row.category}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>{row.dltTemplateId ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={row.isActive ? 'success' : 'neutral'}>{row.isActive ? 'ACTIVE' : 'INACTIVE'}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="patientengage:write:campaign">
                            <div style={{ display: 'flex', gap: 6 }}>
                              <Button
                                size="sm"
                                variant="outline"
                                onClick={() =>
                                  setTemplateForm({
                                    id: row.id,
                                    templateKey: row.templateKey,
                                    name: row.name,
                                    channel: row.channel,
                                    category: row.category,
                                    languageCode: row.languageCode,
                                    dltTemplateId: row.dltTemplateId ?? '',
                                    body: row.body,
                                  })
                                }
                              >
                                Edit
                              </Button>
                              <Button size="sm" disabled={busy === `tpl-${row.id}`} onClick={() => void toggleTemplate(row)}>
                                {row.isActive ? 'Disable' : 'Enable'}
                              </Button>
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="patientengage:write:campaign">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{templateForm.id ? 'Edit template' : 'New template'}</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Template key"
                        value={templateForm.templateKey}
                        onChange={(e) => setTemplateForm({ ...templateForm, templateKey: e.target.value })}
                      />
                      <Input label="Name" value={templateForm.name} onChange={(e) => setTemplateForm({ ...templateForm, name: e.target.value })} />
                      <Select
                        label="Channel"
                        value={templateForm.channel}
                        onChange={(e) => setTemplateForm({ ...templateForm, channel: e.target.value })}
                      >
                        {CHANNELS.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Select
                        label="Category"
                        value={templateForm.category}
                        onChange={(e) => setTemplateForm({ ...templateForm, category: e.target.value })}
                      >
                        {CATEGORIES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Language"
                        value={templateForm.languageCode}
                        onChange={(e) => setTemplateForm({ ...templateForm, languageCode: e.target.value })}
                      />
                      <Input
                        label="DLT template ID"
                        value={templateForm.dltTemplateId}
                        onChange={(e) => setTemplateForm({ ...templateForm, dltTemplateId: e.target.value })}
                      />
                    </div>
                    <Textarea
                      aria-label="Template body"
                      rows={3}
                      value={templateForm.body}
                      onChange={(e) => setTemplateForm({ ...templateForm, body: e.target.value })}
                    />
                    <div style={{ display: 'flex', gap: 8 }}>
                      <Button
                        disabled={busy === 'template' || !templateForm.templateKey.trim() || !templateForm.name.trim() || !templateForm.body.trim()}
                        onClick={() => void saveTemplate()}
                      >
                        {templateForm.id ? 'Update template' : 'Create template'}
                      </Button>
                      {templateForm.id ? (
                        <Button variant="outline" onClick={() => setTemplateForm(emptyTemplateForm)}>
                          Cancel
                        </Button>
                      ) : null}
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="preferences">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Channel</TableHead>
                      <TableHead>WhatsApp</TableHead>
                      <TableHead>SMS</TableHead>
                      <TableHead>IVR</TableHead>
                      <TableHead>DND</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {preferences.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No preferences recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {preferences.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.preferredLanguage}</TableCell>
                        <TableCell>{row.preferredChannel}</TableCell>
                        <TableCell>{row.whatsappOptIn ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.smsOptIn ? 'Yes' : 'No'}</TableCell>
                        <TableCell>{row.ivrOptIn ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={row.dnd ? 'critical' : 'success'}>{row.dnd ? 'DND' : 'ALLOWED'}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="patientengage:write:campaign">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Upsert preference</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <PatientPicker
                      apiFetch={apiFetch}
                      value={prefForm.patientId}
                      onChange={(patientId) => setPrefForm({ ...prefForm, patientId })}
                    />
                    <Input
                      label="Preferred language"
                      value={prefForm.preferredLanguage}
                      onChange={(e) => setPrefForm({ ...prefForm, preferredLanguage: e.target.value })}
                    />
                    <Select
                      label="Preferred channel"
                      value={prefForm.preferredChannel}
                      onChange={(e) => setPrefForm({ ...prefForm, preferredChannel: e.target.value })}
                    >
                      {CHANNELS.map((c) => (
                        <option key={c} value={c}>
                          {c}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap', margin: '10px 0' }}>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input
                        type="checkbox"
                        checked={prefForm.whatsappOptIn}
                        onChange={(e) => setPrefForm({ ...prefForm, whatsappOptIn: e.target.checked })}
                      />
                      WhatsApp opt-in
                    </label>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input type="checkbox" checked={prefForm.smsOptIn} onChange={(e) => setPrefForm({ ...prefForm, smsOptIn: e.target.checked })} />
                      SMS opt-in
                    </label>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input type="checkbox" checked={prefForm.ivrOptIn} onChange={(e) => setPrefForm({ ...prefForm, ivrOptIn: e.target.checked })} />
                      IVR opt-in
                    </label>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input type="checkbox" checked={prefForm.dnd} onChange={(e) => setPrefForm({ ...prefForm, dnd: e.target.checked })} />
                      Do not disturb
                    </label>
                  </div>
                  <Button disabled={busy === 'pref' || !prefForm.patientId.trim()} onClick={() => void savePreference()}>
                    Save preference
                  </Button>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="campaigns">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Name</TableHead>
                      <TableHead>Channel</TableHead>
                      <TableHead>Template</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Recipients</TableHead>
                      <TableHead>Sent</TableHead>
                      <TableHead>Failed</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {campaigns.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No campaigns yet.</TableCell>
                      </TableRow>
                    ) : null}
                    {campaigns.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.channel}</TableCell>
                        <TableCell>{row.templateKey}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.totalRecipients}</TableCell>
                        <TableCell>{row.sentCount}</TableCell>
                        <TableCell>{row.failedCount}</TableCell>
                        <TableCell>
                          <Can anyOf="patientengage:send:message">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {['DRAFT', 'SCHEDULED'].includes(row.status) ? (
                                <Button size="sm" disabled={busy === `camp-${row.id}`} onClick={() => void runCampaign(row)}>
                                  Run
                                </Button>
                              ) : null}
                              {['DRAFT', 'SCHEDULED'].includes(row.status) ? (
                                <Can anyOf="patientengage:write:campaign">
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `camp-${row.id}`}
                                    onClick={() => void act(`/patient-engage/campaigns/${row.id}/status`, `camp-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
                                    Cancel
                                  </Button>
                                </Can>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="patientengage:write:campaign">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New campaign</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Campaign name" value={campaignForm.name} onChange={(e) => setCampaignForm({ ...campaignForm, name: e.target.value })} />
                      <Select
                        label="Campaign channel"
                        value={campaignForm.channel}
                        onChange={(e) => setCampaignForm({ ...campaignForm, channel: e.target.value })}
                      >
                        {CHANNELS.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Select
                        label="Campaign category"
                        value={campaignForm.category}
                        onChange={(e) => setCampaignForm({ ...campaignForm, category: e.target.value })}
                      >
                        {CATEGORIES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Campaign template key"
                        value={campaignForm.templateKey}
                        onChange={(e) => setCampaignForm({ ...campaignForm, templateKey: e.target.value })}
                      />
                      <Input
                        label="Patient IDs (comma separated, blank = all)"
                        value={campaignForm.patientIds}
                        onChange={(e) => setCampaignForm({ ...campaignForm, patientIds: e.target.value })}
                      />
                      <Input
                        label="Scheduled at"
                        type="datetime-local"
                        value={campaignForm.scheduledAt}
                        onChange={(e) => setCampaignForm({ ...campaignForm, scheduledAt: e.target.value })}
                      />
                    </div>
                    <Input label="Campaign notes" value={campaignForm.notes} onChange={(e) => setCampaignForm({ ...campaignForm, notes: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'campaign' || !campaignForm.name.trim() || !campaignForm.templateKey.trim()}
                        onClick={() => void createCampaign()}
                      >
                        Create campaign
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="messages">
            <Stack gap={16}>
              <Can anyOf="patientengage:send:message">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Send message</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPicker
                        apiFetch={apiFetch}
                        value={msgForm.patientId}
                        onChange={(patientId) => setMsgForm({ ...msgForm, patientId })}
                      />
                      <Input
                        label="Message template key"
                        value={msgForm.templateKey}
                        onChange={(e) => setMsgForm({ ...msgForm, templateKey: e.target.value })}
                      />
                      <Select
                        label="Message channel"
                        value={msgForm.channel}
                        onChange={(e) => setMsgForm({ ...msgForm, channel: e.target.value })}
                      >
                        {CHANNELS.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Message language"
                        value={msgForm.languageCode}
                        onChange={(e) => setMsgForm({ ...msgForm, languageCode: e.target.value })}
                      />
                    </div>
                    <Textarea
                      aria-label="Message variables JSON"
                      rows={2}
                      value={msgForm.variables}
                      onChange={(e) => setMsgForm({ ...msgForm, variables: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'send' || !msgForm.patientId.trim() || !msgForm.templateKey.trim()}
                        onClick={() => void sendMessage()}
                      >
                        Send message
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>

              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Channel</TableHead>
                      <TableHead>Recipient</TableHead>
                      <TableHead>Template</TableHead>
                      <TableHead>Body</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Provider ref</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {messages.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No messages sent yet.</TableCell>
                      </TableRow>
                    ) : null}
                    {messages.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.channel}</TableCell>
                        <TableCell>{row.recipientAddress ?? '-'}</TableCell>
                        <TableCell>{row.templateKey ?? '-'}</TableCell>
                        <TableCell>{row.body}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.providerReference ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="patientengage:send:message">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'SENT' ? (
                                <Button size="sm" variant="outline" disabled={busy === `msg-${row.id}`} onClick={() => void updateDelivery(row, 'DELIVERED')}>
                                  Delivered
                                </Button>
                              ) : null}
                              {row.status === 'DELIVERED' ? (
                                <Button size="sm" variant="outline" disabled={busy === `msg-${row.id}`} onClick={() => void updateDelivery(row, 'READ')}>
                                  Read
                                </Button>
                              ) : null}
                              {['QUEUED', 'SENT'].includes(row.status) ? (
                                <Button size="sm" variant="outline" disabled={busy === `msg-${row.id}`} onClick={() => void updateDelivery(row, 'FAILED')}>
                                  Failed
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>

          <TabsContent value="feedback">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>NPS</TableHead>
                      <TableHead>Rating</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Comments</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {feedback.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No feedback recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {feedback.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.npsScore ?? '-'}</TableCell>
                        <TableCell>{row.rating ?? '-'}</TableCell>
                        <TableCell>{row.category ?? '-'}</TableCell>
                        <TableCell>{row.comments ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="patientengage:write:campaign">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'NEW' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `fb-${row.id}`}
                                  onClick={() => void updateFeedbackStatus(row, 'ACKNOWLEDGED')}
                                >
                                  Acknowledge
                                </Button>
                              ) : null}
                              {row.status !== 'CLOSED' ? (
                                <Button size="sm" disabled={busy === `fb-${row.id}`} onClick={() => void updateFeedbackStatus(row, 'CLOSED')}>
                                  Close
                                </Button>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="patientengage:write:campaign">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record feedback</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <PatientPicker
                        apiFetch={apiFetch}
                        value={fbForm.patientId}
                        onChange={(patientId) => setFbForm({ ...fbForm, patientId })}
                      />
                      <Input label="NPS score (0-10)" value={fbForm.npsScore} onChange={(e) => setFbForm({ ...fbForm, npsScore: e.target.value })} />
                      <Input label="Rating (1-5)" value={fbForm.rating} onChange={(e) => setFbForm({ ...fbForm, rating: e.target.value })} />
                      <Input label="Feedback category" value={fbForm.category} onChange={(e) => setFbForm({ ...fbForm, category: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Feedback comments"
                      rows={2}
                      value={fbForm.comments}
                      onChange={(e) => setFbForm({ ...fbForm, comments: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'feedback' || (!fbForm.npsScore && !fbForm.rating && !fbForm.comments.trim())}
                        onClick={() => void createFeedback()}
                      >
                        Record feedback
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
