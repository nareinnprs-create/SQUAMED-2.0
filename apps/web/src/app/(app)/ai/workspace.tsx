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
} from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';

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
const TABS = ['Chat', 'Approvals', 'Agents', 'Voice', 'Governance'] as const;
type Tab = (typeof TABS)[number];

/** The AI workspace: talk to the assistant, approve what it drafts, run agents, and review governance. */
export function AiWorkspace({
  apiFetch,
  canGovern = false,
  canReadExternalAgents = false,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  // Governance is admin-only; everyone else gets the assistant, approvals, agents and voice.
  canGovern?: boolean;
  canReadExternalAgents?: boolean;
}) {
  // Governance is admin-only; everyone else gets the assistant, approvals, agents and voice.
  const tabs = canGovern ? TABS : TABS.filter((entry) => entry !== 'Governance');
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

  async function agentAction(agent: Row, action: 'activate' | 'suspend') {
    const id = String(agent.id);
    setBusy(id);
    try {
      await apiFetch(`/agent-sdk/agents/${id}/${action}`, {
        method: 'POST',
        body: JSON.stringify(action === 'suspend' ? { reason: 'Suspended from AI workspace' } : {}),
      });
      setNotice(`Agent ${action}d`);
      await loadAgents();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to ${action}`);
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

  const loadGovernance = useCallback(async () => {
    const [c, i, e, r, l] = await Promise.all([
      apiFetch<Row>('/ai/governance/costs').catch(() => null),
      apiFetch<Row[]>('/ai/governance/incidents').catch(() => [] as Row[]),
      apiFetch<Row[]>('/ai/governance/evals').catch(() => [] as Row[]),
      apiFetch<Row[]>('/ai/rail/items').catch(() => [] as Row[]),
      apiFetch<Row[]>('/ai/logs').catch(() => [] as Row[]),
    ]);
    setCosts(c);
    setIncidents(i ?? []);
    setEvals(e ?? []);
    setRail(r ?? []);
    setLogs(l ?? []);
  }, [apiFetch]);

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
      <PageHeader title="AI" description="Ask the assistant, approve what it drafts, and review how it behaves." />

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
          <Select label="Language" value={language} onChange={(e) => setLanguage(e.target.value)}>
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
              <Input label="Message" value={input} onChange={(e) => setInput(e.target.value)} placeholder="Ask SQUAMED…" />
            </div>
            <Button loading={sending} disabled={!input.trim()} onClick={() => void send()}>
              Send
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
            <TableHead>
              <TableRow>
                <TableHeader>Type</TableHeader>
                <TableHeader>Summary</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader />
              </TableRow>
            </TableHead>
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
                      {String(action.status ?? 'draft')}
                    </Badge>
                  </TableCell>
                  <TableCell>
                    {['DRAFT', 'PROPOSED'].includes(String(action.status).toUpperCase()) ? (
                      <div style={{ display: 'flex', gap: 6 }}>
                        <Button size="sm" disabled={busy === String(action.id)} onClick={() => void decide(action, 'approve')}>
                          Approve
                        </Button>
                        <Button size="sm" variant="outline" disabled={busy === String(action.id)} onClick={() => void decide(action, 'reject')}>
                          Reject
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
              <TableHead>
                <TableRow>
                  <TableHeader>Code</TableHeader>
                  <TableHeader>Name</TableHeader>
                  <TableHeader>Description</TableHeader>
                </TableRow>
              </TableHead>
              <TableBody>
                {personas.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={3}>No personas available.</TableCell>
                  </TableRow>
                ) : null}
                {personas.map((persona) => (
                  <TableRow key={String(persona.id)}>
                    <TableCell>{String(persona.code ?? '-')}</TableCell>
                    <TableCell>{String(persona.name ?? '-')}</TableCell>
                    <TableCell>{String(persona.description ?? '-')}</TableCell>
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
              <TableHead>
                <TableRow>
                  <TableHeader>Code</TableHeader>
                  <TableHeader>Name</TableHeader>
                  <TableHeader>Status</TableHeader>
                  <TableHeader />
                </TableRow>
              </TableHead>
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
                      <Badge variant={String(agent.status).toUpperCase() === 'ACTIVE' ? 'success' : 'neutral'}>{String(agent.status ?? '-')}</Badge>
                    </TableCell>
                    <TableCell>
                      <div style={{ display: 'flex', gap: 6 }}>
                        {String(agent.status).toUpperCase() === 'ACTIVE' ? (
                          <Button size="sm" variant="outline" disabled={busy === String(agent.id)} onClick={() => void agentAction(agent, 'suspend')}>
                            Suspend
                          </Button>
                        ) : (
                          <Button size="sm" variant="outline" disabled={busy === String(agent.id)} onClick={() => void agentAction(agent, 'activate')}>
                            Activate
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
              <TableHead>
                <TableRow>
                  <TableHeader>Transcript</TableHeader>
                  <TableHeader>Status</TableHeader>
                  <TableHeader />
                </TableRow>
              </TableHead>
              <TableBody>
                {voice.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={3}>No voice commands.</TableCell>
                  </TableRow>
                ) : null}
                {voice.map((command) => (
                  <TableRow key={String(command.id)}>
                    <TableCell>{String(command.transcript ?? '-')}</TableCell>
                    <TableCell>{String(command.status ?? '-')}</TableCell>
                    <TableCell>
                      {String(command.status).toUpperCase() === 'PENDING_APPROVAL' ? (
                        <div style={{ display: 'flex', gap: 6 }}>
                          {command.voiceApprovalAllowed !== false ? (
                            <Button size="sm" disabled={busy === String(command.id)} onClick={() => void voiceDecide(command, 'approve')}>
                              Approve
                            </Button>
                          ) : null}
                          <Button size="sm" variant="outline" disabled={busy === String(command.id)} onClick={() => void voiceDecide(command, 'reject')}>
                            Reject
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

      {tab === 'Governance' ? (
        <Stack gap={16}>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Costs</h2>
            <DataTable rows={costs} empty="No cost data." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Incidents</h2>
            <DataTable rows={incidents} empty="No incidents." />
          </ContentPanel>
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Evals</h2>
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
