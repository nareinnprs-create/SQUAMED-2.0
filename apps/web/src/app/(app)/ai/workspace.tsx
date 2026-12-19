'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Modal,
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
import { statusLabel } from '@/lib/labels';
import { DataTable } from '@/components/data-table';
import { AiProductionPanel } from './production-panel';
import { AiExpansionPanel } from './expansion-panel';
import { AiWorkflowsPanel } from './workflows-panel';
import { AiEvidencePanel } from './evidence-panel';

type Row = Record<string, unknown>;

interface Message {
  role: 'user' | 'assistant';
  content: string;
}

interface Reply {
  reply: string;
  modelName: string;
  intent: string;
  tokensUsed: number | null;
  redacted: boolean;
}

interface SpeechRecognitionLike {
  lang: string;
  interimResults: boolean;
  onresult: ((event: { results: { 0: { 0: { transcript: string } } } }) => void) | null;
  onend: (() => void) | null;
  onerror: (() => void) | null;
  start: () => void;
}
const TABS = ['Chat', 'Approvals', 'Agents', 'Voice', 'Workflows', 'Production', 'Evidence', 'Expansion', 'Governance'] as const;
type Tab = (typeof TABS)[number];

/** The AI workspace: talk to the assistant, approve what it drafts, run agents, and review governance. */
export function AiWorkspace({
  apiFetch,
  apiFetchRaw,
  canGovern = false,
  canReadExternalAgents = false,
  canReadRegistry = false,
  canManageRegistry = false,
  canApprove = false,
  canReadAgent = false,
  canManageAgent = false,
  canRunWorkflow = false,
  canReadOutput = false,
  canReviewOutput = false,
  canManageEvidence = false,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  apiFetchRaw?: (p: string, o?: RequestInit) => Promise<Response>;
  // Governance is admin-only; everyone else gets the assistant, approvals, agents and voice.
  canGovern?: boolean;
  canReadExternalAgents?: boolean;
  canReadRegistry?: boolean;
  canManageRegistry?: boolean;
  canApprove?: boolean;
  canReadAgent?: boolean;
  canManageAgent?: boolean;
  canRunWorkflow?: boolean;
  canReadOutput?: boolean;
  canReviewOutput?: boolean;
  canManageEvidence?: boolean;
}) {
  // Governance is admin-only; production/expansion/workflow tabs follow their own permission gates.
  const tabs = TABS.filter((entry) => {
    if (entry === 'Governance') return canGovern;
    if (entry === 'Production') return canReadRegistry;
    if (entry === 'Expansion') return canReadAgent;
    if (entry === 'Workflows') return canReadOutput || canRunWorkflow;
    if (entry === 'Evidence') return canReadOutput || canReadRegistry;
    return true;
  });
  const [tab, setTab] = useState<Tab>('Chat');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  // --- chat -----------------------------------------------------------------
  const [messages, setMessages] = useState<Message[]>([]);
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const [agentCode, setAgentCode] = useState('');
  // H3.1: en | hi | ta - steers the reply and the speech recogniser.
  const [language, setLanguage] = useState('en');

  async function send() {
    const text = input.trim();
    if (!text) return;
    setSending(true);
    setError(null);
    const next: Message[] = [...messages, { role: 'user', content: text }];
    setMessages(next);
    setInput('');
    try {
      const reply = await apiFetch<Reply>('/ai/chat', {
        method: 'POST',
        body: JSON.stringify({
          agentCode: agentCode || undefined,
          locale: language,
          messages: next.map((m) => ({ role: m.role, content: m.content })),
        }),
      });
      setMessages([...next, { role: 'assistant', content: reply?.reply ?? '(no reply)' }]);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'The assistant did not answer');
    } finally {
      setSending(false);
    }
  }

  // --- approvals ------------------------------------------------------------
  const [actions, setActions] = useState<Row[]>([]);
  const [busy, setBusy] = useState<string | null>(null);

  const loadActions = useCallback(async () => {
    try {
      setActions((await apiFetch<Row[]>('/ai/actions')) ?? []);
    } catch {
      setActions([]);
    }
  }, [apiFetch]);

  async function decide(action: Row, decision: 'approve' | 'reject') {
    const id = String(action.id);
    setBusy(id);
    try {
      await apiFetch(`/ai/actions/${id}/${decision}`, { method: 'POST', body: '{}' });
      setNotice(`Action ${decision}d`);
      await loadActions();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to ${decision}`);
    } finally {
      setBusy(null);
    }
  }

  // --- agents ---------------------------------------------------------------
  const [agents, setAgents] = useState<Row[]>([]);
  const [personas, setPersonas] = useState<Row[]>([]);

  const loadAgents = useCallback(async () => {
    const [external, builtIn] = await Promise.all([
      canReadExternalAgents ? apiFetch<Row[]>('/agent-sdk/agents').catch(() => [] as Row[]) : Promise.resolve([] as Row[]),
      apiFetch<Row[]>('/ai/agents').catch(() => [] as Row[]),
    ]);
    setAgents(Array.isArray(external) ? external : []);
    setPersonas(Array.isArray(builtIn) ? builtIn : []);
  }, [apiFetch, canReadExternalAgents]);

  const [suspendTarget, setSuspendTarget] = useState<Row | null>(null);
  const [suspendReason, setSuspendReason] = useState('');
  const [suspendError, setSuspendError] = useState<string | null>(null);

  async function agentAction(agent: Row, action: 'activate') {
    const id = String(agent.id);
    setBusy(id);
    try {
      await apiFetch(`/agent-sdk/agents/${id}/${action}`, { method: 'POST', body: '{}' });
      setNotice('Agent activated');
      await loadAgents();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to ${action}`);
    } finally {
      setBusy(null);
    }
  }

  async function confirmSuspend() {
    if (!suspendTarget) return;
    if (!suspendReason.trim()) {
      setSuspendError('Enter a reason for suspending this agent.');
      return;
    }
    const id = String(suspendTarget.id);
    setBusy(id);
    setSuspendError(null);
    try {
      await apiFetch(`/agent-sdk/agents/${id}/suspend`, {
        method: 'POST',
        body: JSON.stringify({ reason: suspendReason.trim() }),
      });
      setSuspendTarget(null);
      setSuspendReason('');
      setNotice('Agent suspended');
      await loadAgents();
    } catch (e) {
      setSuspendError(e instanceof Error ? e.message : 'Failed to suspend the agent');
    } finally {
      setBusy(null);
    }
  }

  // --- voice ----------------------------------------------------------------
  const [voice, setVoice] = useState<Row[]>([]);
  const [voiceText, setVoiceText] = useState('');
  const [listening, setListening] = useState(false);

  const loadVoice = useCallback(async () => {
    try {
      setVoice((await apiFetch<Row[]>('/ai/voice/commands')) ?? []);
    } catch {
      setVoice([]);
    }
  }, [apiFetch]);

  function startListening() {
    const win = window as unknown as {
      SpeechRecognition?: new () => SpeechRecognitionLike;
      webkitSpeechRecognition?: new () => SpeechRecognitionLike;
    };
    const Ctor = win.SpeechRecognition ?? win.webkitSpeechRecognition;
    if (!Ctor) {
      setError('This browser has no speech recognition — type the command instead.');
      return;
    }
    const recognition = new Ctor();
    recognition.lang = language === 'hi' ? 'hi-IN' : language === 'ta' ? 'ta-IN' : 'en-IN';
    recognition.interimResults = false;
    recognition.onresult = (event) => setVoiceText(event.results[0][0].transcript);
    recognition.onend = () => setListening(false);
    recognition.onerror = () => setListening(false);
    recognition.start();
    setListening(true);
  }
  async function createVoiceCommand() {    const text = voiceText.trim();
    if (!text) return;
    setBusy('voice-create');
    setError(null);
    try {
      await apiFetch('/ai/voice/commands', {
        method: 'POST',
        body: JSON.stringify({ transcript: text, locale: language }),
      });
      setVoiceText('');
      setNotice('Command recorded — approve it to run');
      await loadVoice();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record the command');
    } finally {
      setBusy(null);
    }
  }

  async function voiceDecide(command: Row, decision: 'approve' | 'reject') {
    const id = String(command.id);
    setBusy(id);
    try {
      await apiFetch(`/ai/voice/commands/${id}/${decision}`, { method: 'POST', body: '{}' });
      setNotice(`Voice command ${decision}d`);
      await loadVoice();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to ${decision}`);
    } finally {
      setBusy(null);
    }
  }

  // --- governance -----------------------------------------------------------
  const [costs, setCosts] = useState<Row | null>(null);
  const [incidents, setIncidents] = useState<Row[]>([]);
  const [evals, setEvals] = useState<Row[]>([]);
  const [rail, setRail] = useState<Row[]>([]);
  const [logs, setLogs] = useState<Row[]>([]);
  const [policies, setPolicies] = useState<Row[]>([]);
  const [usage, setUsage] = useState<Row[]>([]);
  const [evalDatasets, setEvalDatasets] = useState<Row[]>([]);
  const [evalGates, setEvalGates] = useState<Row[]>([]);
  const [capEdits, setCapEdits] = useState<Record<string, string>>({});

  const loadGovernance = useCallback(async () => {
    const [c, i, e, r, l, p, u, d, g] = await Promise.all([
      apiFetch<Row>('/ai/governance/costs').catch(() => null),
      apiFetch<Row[]>('/ai/governance/incidents').catch(() => [] as Row[]),
      apiFetch<Row[]>('/ai/governance/evals').catch(() => [] as Row[]),
      apiFetch<Row[]>('/ai/rail/items').catch(() => [] as Row[]),
      apiFetch<Row[]>('/ai/logs').catch(() => [] as Row[]),
      apiFetch<Row[]>('/ai/governance/policies').catch(() => [] as Row[]),
      apiFetch<Row[]>('/ai/governance/usage').catch(() => [] as Row[]),
      apiFetch<Row[]>('/ai/evals/datasets').catch(() => [] as Row[]),
      apiFetch<Row[]>('/ai/evals/gates').catch(() => [] as Row[]),
    ]);
    setCosts(c);
    setIncidents(i ?? []);
    setEvals(e ?? []);
    setRail(r ?? []);
    setLogs(l ?? []);
    setPolicies(Array.isArray(p) ? p : []);
    setUsage(Array.isArray(u) ? u : []);
    setEvalDatasets(Array.isArray(d) ? d : []);
    setEvalGates(Array.isArray(g) ? g : []);
  }, [apiFetch]);

  async function togglePolicy(policy: Row) {
    const capability = String(policy.capability ?? '');
    if (!capability) return;
    setBusy(`policy:${capability}`);
    try {
      const enabled = !Boolean(policy.enabled);
      await apiFetch(`/ai/governance/policies/${capability}`, {
        method: 'PUT',
        body: JSON.stringify({ enabled }),
      });
      setNotice(`${capability} ${enabled ? 'enabled' : 'disabled'}`);
      await loadGovernance();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the AI policy');
    } finally {
      setBusy(null);
    }
  }

  async function saveTokenCap(policy: Row) {
    const capability = String(policy.capability ?? '');
    const raw = capEdits[capability];
    if (!capability || raw === undefined || raw.trim() === '') return;
    const cap = Number(raw);
    if (!Number.isFinite(cap) || cap < 0) {
      setError('Token cap must be a non-negative number.');
      return;
    }
    setBusy(`cap:${capability}`);
    try {
      await apiFetch(`/ai/governance/policies/${capability}`, {
        method: 'PUT',
        body: JSON.stringify({ dailyTokenCap: Math.trunc(cap) }),
      });
      setNotice(`${capability} daily token cap saved`);
      await loadGovernance();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the token cap');
    } finally {
      setBusy(null);
    }
  }

  async function runEvalDataset(dataset: Row) {
    const code = String(dataset.code ?? '');
    if (!code) return;
    setBusy(`eval:${code}`);
    try {
      const result = await apiFetch<Row>(`/ai/evals/datasets/${code}/run?k=1`, { method: 'POST', body: '{}' });
      setNotice(
        `Eval ${code}: ${String(result.verdict ?? 'DONE')} (${String(result.casesPassed ?? 0)}/${String(result.casesTotal ?? 0)}, gate ${result.gatePassed ? 'passed' : 'failed'})`,
      );
      await loadGovernance();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to run the eval dataset');
    } finally {
      setBusy(null);
    }
  }

  useEffect(() => {
    // H1.13: the copilot picker needs the personas on the Chat tab too.
    if (tab === 'Chat') void loadAgents();
    if (tab === 'Approvals') void loadActions();
    if (tab === 'Agents') void loadAgents();
    if (tab === 'Voice') void loadVoice();
    if (tab === 'Governance') void loadGovernance();
  }, [tab, loadActions, loadAgents, loadVoice, loadGovernance]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['ai'], loadActions);

  return (
    <div style={{ padding: 24 }}>
      <PageHeader title={t('AI')} description={t('Ask the assistant, approve what it drafts, and review how it behaves.')} />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <div style={{ display: 'flex', gap: 8, margin: '12px 0 16px', flexWrap: 'wrap', alignItems: 'center' }}>
        {tabs.map((entry) => (
          <Button key={entry} variant={tab === entry ? 'primary' : 'outline'} size="sm" onClick={() => setTab(entry)}>
            {entry}
          </Button>
        ))}
        {/* H3.1: the assistant answers, and the microphone listens, in the chosen language. */}
        <div style={{ marginLeft: 'auto', width: 180 }}>
          <Select label={t('Language')} value={language} onChange={(e) => setLanguage(e.target.value)}>
            <option value="en">English</option>
            <option value="hi">हिन्दी</option>
            <option value="ta">தமிழ்</option>
          </Select>
        </div>
      </div>

      {tab === 'Chat' ? (
        <ContentPanel>
          <div style={{ display: 'grid', gap: 12, maxHeight: 460, overflowY: 'auto', marginBottom: 12 }}>
            {messages.length === 0 ? (
              <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                Ask about a patient, a ward, a bill, or say what you need to do.
              </span>
            ) : null}
            {messages.map((message, index) => (
              <div
                key={index}
                style={{
                  alignSelf: message.role === 'user' ? 'flex-end' : 'flex-start',
                  background: message.role === 'user' ? 'var(--sq-primary-soft)' : 'var(--sq-secondary)',
                  borderRadius: 8,
                  padding: '8px 12px',
                  maxWidth: '80%',
                  whiteSpace: 'pre-wrap',
                }}
              >
                {message.content}
              </div>
            ))}
          </div>
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ flex: 1 }}>
              <Input label={t('Message')} value={input} onChange={(e) => setInput(e.target.value)} placeholder="Ask SQUAMED…" />
            </div>
            <Button loading={sending} disabled={!input.trim()} onClick={() => void send()}>
              {t('Send')}
            </Button>
          </div>
          {/* H1.13: the seat's own copilot. Default is the general assistant. */}
          <div style={{ marginTop: 10 }}>
            <label style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
              Copilot
              <select
                value={agentCode}
                onChange={(e) => setAgentCode(e.target.value)}
                style={{ display: 'block', marginTop: 4, padding: 6, borderRadius: 6 }}
              >
                <option value="">General assistant</option>
                {personas.map((persona) => (
                  <option key={String(persona.code)} value={String(persona.code)}>
                    {String(persona.name ?? persona.code)}
                  </option>
                ))}
              </select>
            </label>
          </div>
        </ContentPanel>
      ) : null}

      {tab === 'Approvals' ? (
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Type')}</TableHead>
                <TableHead>Summary</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {actions.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>Nothing waiting for approval.</TableCell>
                </TableRow>
              ) : null}
              {actions.map((action) => (
                <TableRow key={String(action.id)}>
                  <TableCell>{String(action.actionType ?? '—')}</TableCell>
                  <TableCell>{String(action.summary ?? '—')}</TableCell>
                  <TableCell>
                    <Badge variant={String(action.status).toUpperCase() === 'APPROVED' ? 'success' : String(action.status).toUpperCase() === 'REJECTED' ? 'critical' : 'warning'}>
                      {statusLabel(String(action.status ?? 'draft'))}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    {['DRAFT', 'PROPOSED'].includes(String(action.status).toUpperCase()) ? (
                      <div style={{ display: 'flex', gap: 6 }}>
                        <Button size="sm" disabled={busy === String(action.id)} onClick={() => void decide(action, 'approve')}>
                          {t('Approve')}
                        </Button>
                        <Button size="sm" variant="outline" disabled={busy === String(action.id)} onClick={() => void decide(action, 'reject')}>
                          {t('Reject')}
                        </Button>
                      </div>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      ) : null}

      {tab === 'Agents' ? (
        <>
          <ContentPanel>
            <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>
              Built-in personas — each one carries its own system prompt and permission scopes.
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Name')}</TableHead>
                  <TableHead>{t('Description')}</TableHead>
                  <TableHead>{t('Scopes')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {personas.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={4}>No personas available.</TableCell>
                  </TableRow>
                ) : null}
                {personas.map((persona) => (
                  <TableRow key={String(persona.id)}>
                    <TableCell>{String(persona.code ?? '-')}</TableCell>
                    <TableCell>{String(persona.name ?? '-')}</TableCell>
                    <TableCell>{String(persona.description ?? '-')}</TableCell>
                    <TableCell>{String(persona.scopes ?? '-')}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>

          <div style={{ height: 16 }} />

          <ContentPanel>
            <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)', marginBottom: 8 }}>
              Registered external agents (Agent SDK).
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Name')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead />
                </TableRow>
              </TableHeader>
              <TableBody>
                {agents.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={4}>No external agents registered.</TableCell>
                  </TableRow>
                ) : null}
                {agents.map((agent) => (
                  <TableRow key={String(agent.id)}>
                    <TableCell>{String(agent.code ?? '-')}</TableCell>
                    <TableCell>{String(agent.name ?? '-')}</TableCell>
                    <TableCell>
                      <Badge variant={String(agent.status).toUpperCase() === 'ACTIVE' ? 'success' : 'neutral'}>
                        {statusLabel(String(agent.status ?? '-'))}
                      </Badge>
                    </TableCell>
                    <TableCell>
                      <div style={{ display: 'flex', gap: 6 }}>
                        {String(agent.status).toUpperCase() === 'ACTIVE' ? (
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy === String(agent.id)}
                            onClick={() => {
                              setSuspendTarget(agent);
                              setSuspendReason('');
                              setSuspendError(null);
                            }}
                          >
                            {t('Suspend')}
                          </Button>
                        ) : (
                          <Button size="sm" variant="outline" disabled={busy === String(agent.id)} onClick={() => void agentAction(agent, 'activate')}>
                            {t('Activate')}
                          </Button>
                        )}
                      </div>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        </>
      ) : null}

      {tab === 'Voice' ? (
        <>
          <ContentPanel>
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
              <div style={{ flex: 1 }}>
                <Input
                  label="Spoken command"
                  value={voiceText}
                  onChange={(e) => setVoiceText(e.target.value)}
                  placeholder="call the next patient in OPD"
                />
              </div>
              <Button loading={busy === 'voice-create'} disabled={!voiceText.trim()} onClick={() => void createVoiceCommand()}>
                Send command
              </Button>
              <Button variant="outline" onClick={startListening}>
                {listening ? 'Listening…' : 'Speak'}
              </Button>
            </div>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 6 }}>
              The browser has no microphone in this demo: type what the clinician said. Each command waits for a human
              approval before it runs.
            </div>
          </ContentPanel>

          <div style={{ height: 16 }} />

          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Transcript</TableHead>
                  <TableHead>Intent</TableHead>
                  <TableHead>{t('Risk')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>Response</TableHead>
                  <TableHead />
                </TableRow>
              </TableHeader>
              <TableBody>
                {voice.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={6}>No voice commands.</TableCell>
                  </TableRow>
                ) : null}
                {voice.map((command) => (
                  <TableRow key={String(command.id)}>
                    <TableCell>{String(command.transcript ?? '-')}</TableCell>
                    <TableCell>{String(command.intent ?? '-')}</TableCell>
                    <TableCell>
                      <Badge
                        size="sm"
                        variant={
                          String(command.riskClass).toUpperCase() === 'HIGH'
                            ? 'critical'
                            : String(command.riskClass).toUpperCase() === 'LOW'
                              ? 'success'
                              : 'warning'
                        }
                      >
                        {String(command.riskClass ?? 'UNKNOWN')}
                      </Badge>
                    </TableCell>
                    <TableCell>{statusLabel(String(command.status ?? '-'))}</TableCell>
                    <TableCell>
                      {String(command.response ?? command.escalatedReason ?? '-')}
                      {command.escalatedReason && command.response ? (
                        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{String(command.escalatedReason)}</div>
                      ) : null}
                    </TableCell>
                    <TableCell>
                      {String(command.status).toUpperCase() === 'PENDING_APPROVAL' ? (
                        <div style={{ display: 'flex', gap: 6 }}>
                          {command.voiceApprovalAllowed !== false ? (
                            <Button size="sm" disabled={busy === String(command.id)} onClick={() => void voiceDecide(command, 'approve')}>
                              {t('Approve')}
                            </Button>
                          ) : null}
                          <Button size="sm" variant="outline" disabled={busy === String(command.id)} onClick={() => void voiceDecide(command, 'reject')}>
                            {t('Reject')}
                          </Button>
                        </div>
                      ) : null}
                    </TableCell>
                  </TableRow>
                ))}
            </TableBody>
          </Table>
          </ContentPanel>
        </>
      ) : null}

      <Modal
        open={Boolean(suspendTarget)}
        onClose={() => setSuspendTarget(null)}
        title="Suspend agent"
        description={suspendTarget ? `Suspend ${String(suspendTarget.code ?? suspendTarget.name ?? '')}. The kill switch takes effect on the next call.` : undefined}
        footer={
          <>
            <Button variant="outline" onClick={() => setSuspendTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button
              variant="danger"
              loading={busy === String(suspendTarget?.id)}
              disabled={!suspendReason.trim()}
              onClick={() => void confirmSuspend()}
            >
              {t('Suspend')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {suspendError ? <StatusIndicator tone="critical" label={suspendError} /> : null}
          <Input
            label={t('Reason')}
            required
            value={suspendReason}
            onChange={(e) => setSuspendReason(e.target.value)}
          />
        </Stack>
      </Modal>

      {tab === 'Workflows' ? (
        <AiWorkflowsPanel
          apiFetch={apiFetch}
          apiFetchRaw={apiFetchRaw}
          canRun={canRunWorkflow}
          canReview={canReviewOutput}
        />
      ) : null}

      {tab === 'Production' ? (
        <AiProductionPanel apiFetch={apiFetch} canManageRegistry={canManageRegistry} canApprove={canApprove} canReadAgent={canReadAgent} />
      ) : null}

      {tab === 'Evidence' ? (
        <AiEvidencePanel
          apiFetch={apiFetch}
          apiFetchRaw={apiFetchRaw}
          canManageEvidence={canManageEvidence}
        />
      ) : null}

      {tab === 'Expansion' ? <AiExpansionPanel apiFetch={apiFetch} canManage={canManageAgent} /> : null}

      {tab === 'Governance' ? (
        <Stack gap={16}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Policies (kill switch &amp; token caps)</h2>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Capability')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>Daily token cap</TableHead>
                  <TableHead />
                </TableRow>
              </TableHeader>
              <TableBody>
                {policies.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={4}>No policies loaded.</TableCell>
                  </TableRow>
                ) : null}
                {policies.map((policy) => {
                  const capability = String(policy.capability ?? '');
                  const enabled = Boolean(policy.enabled);
                  return (
                    <TableRow key={capability}>
                      <TableCell>{capability}</TableCell>
                      <TableCell>
                        <Badge variant={enabled ? 'success' : 'critical'}>{enabled ? 'ENABLED' : 'DISABLED'}</Badge>
                      </TableCell>
                      <TableCell>
                        <div style={{ display: 'flex', gap: 6, alignItems: 'flex-end' }}>
                          <div style={{ width: 150 }}>
                            <Input
                              label={`Cap ${capability}`}
                              value={capEdits[capability] ?? String(policy.dailyTokenCap ?? '')}
                              onChange={(e) => setCapEdits({ ...capEdits, [capability]: e.target.value })}
                            />
                          </div>
                          <Button size="sm" variant="outline" loading={busy === `cap:${capability}`} onClick={() => void saveTokenCap(policy)}>
                            Save cap
                          </Button>
                        </div>
                      </TableCell>
                      <TableCell>
                        <Button size="sm" variant="outline" loading={busy === `policy:${capability}`} onClick={() => void togglePolicy(policy)}>
                          {enabled ? 'Disable' : 'Enable'}
                        </Button>
                      </TableCell>
                    </TableRow>
                  );
                })}
              </TableBody>
            </Table>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Today&apos;s usage</h2>
            <DataTable rows={usage} empty="No usage data." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Eval datasets</h2>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Capability')}</TableHead>
                  <TableHead>{t('Version')}</TableHead>
                  <TableHead>Cases</TableHead>
                  <TableHead>{t('Source')}</TableHead>
                  <TableHead />
                </TableRow>
              </TableHeader>
              <TableBody>
                {evalDatasets.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={6}>No eval datasets yet.</TableCell>
                  </TableRow>
                ) : null}
                {evalDatasets.map((dataset) => {
                  const code = String(dataset.code ?? '');
                  return (
                    <TableRow key={`${code}-${String(dataset.datasetVersion ?? '')}`}>
                      <TableCell>{code}</TableCell>
                      <TableCell>{String(dataset.capability ?? '-')}</TableCell>
                      <TableCell>v{String(dataset.datasetVersion ?? 1)}</TableCell>
                      <TableCell>
                        {String(dataset.caseCount ?? 0)} ({String(dataset.criticalCases ?? 0)} critical)
                      </TableCell>
                      <TableCell>{String(dataset.source ?? '-')}</TableCell>
                      <TableCell>
                        <Button size="sm" variant="outline" loading={busy === `eval:${code}`} onClick={() => void runEvalDataset(dataset)}>
                          Run eval
                        </Button>
                      </TableCell>
                    </TableRow>
                  );
                })}
              </TableBody>
            </Table>
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Eval gates</h2>
            <DataTable rows={evalGates} empty="No gates." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Costs</h2>
            <DataTable rows={costs} empty="No cost data." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Incidents</h2>
            <DataTable rows={incidents} empty="No incidents." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Eval runs</h2>
            <DataTable rows={evals} empty="No evals." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Rail</h2>
            <DataTable rows={rail} empty="Nothing on the rail." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Recent interactions</h2>
            <DataTable rows={logs.slice(0, 10)} empty="No interactions." />
          </ContentPanel>
        </Stack>
      ) : null}
    </div>
  );
}
