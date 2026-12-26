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
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const PROVIDER_TYPES = ['LOCAL', 'OPENAI', 'ON_PREM', 'EDGE'];
const RUN_TYPES = ['PROMPT', 'RAG', 'ASR', 'EMBEDDING'];

interface Provider {
  id: string;
  providerCode: string;
  providerType: string;
  endpointUrl: string | null;
  modelName: string | null;
  status: string;
}

interface Run {
  id: string;
  providerId: string | null;
  runType: string;
  inputRef: string | null;
  inputText: string | null;
  outputText: string | null;
  status: string;
  latencyMs: number | null;
  tokens: number | null;
}

interface RagDocument {
  id: string;
  docCode: string;
  title: string;
  sourceRef: string | null;
  status: string;
}

interface RagChunk {
  id: string;
  documentId: string | null;
  chunkNo: number;
  chunkText: string | null;
  tokenCount: number | null;
  status: string;
}

interface Retrieval {
  id: string;
  runId: string | null;
  chunkId: string | null;
  score: number;
  status: string;
}

interface AsrJob {
  id: string;
  runId: string | null;
  patientId: string | null;
  languageCode: string;
  audioRef: string | null;
  transcript: string | null;
  status: string;
}

interface AuditEntry {
  id: string;
  runId: string | null;
  action: string;
  actorId: string | null;
  detail: string | null;
  occurredAt: string | null;
}

interface Summary {
  providers: number;
  activeProviders: number;
  runs: number;
  completedRuns: number;
  failedRuns: number;
  indexedDocuments: number;
  indexedChunks: number;
  retrievals: number;
  asrJobs: number;
  transcribedAsr: number;
  auditEvents: number;
}

const emptyProviderForm = { providerCode: '', providerType: 'LOCAL', endpointUrl: '', modelName: '', credentialRef: '' };
const emptyRunForm = { runType: 'PROMPT', inputRef: '', inputText: '' };
const emptyDocForm = { docCode: '', title: '', sourceRef: '', content: '' };
const emptyChunkForm = { documentId: '', chunkNo: '1', chunkText: '', tokenCount: '' };
const emptyRetrievalForm = { runId: '', chunkId: '', queryText: '' };
const emptyAsrForm = { patientId: '', languageCode: 'en', audioRef: '', inputText: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'COMPLETED', 'INDEXED', 'RETRIEVED', 'TRANSCRIBED'].includes(upper)) return 'success';
  if (['FAILED', 'INACTIVE', 'REJECTED', 'ARCHIVED'].includes(upper)) return 'critical';
  if (['QUEUED', 'DRAFT', 'RUNNING'].includes(upper)) return 'warning';
  return 'neutral';
}

export function AiExecutionWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('providers');
  const [providers, setProviders] = useState<Provider[]>([]);
  const [runs, setRuns] = useState<Run[]>([]);
  const [documents, setDocuments] = useState<RagDocument[]>([]);
  const [chunks, setChunks] = useState<RagChunk[]>([]);
  const [retrievals, setRetrievals] = useState<Retrieval[]>([]);
  const [asrJobs, setAsrJobs] = useState<AsrJob[]>([]);
  const [audit, setAudit] = useState<AuditEntry[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [providerForm, setProviderForm] = useState(emptyProviderForm);
  const [runForm, setRunForm] = useState(emptyRunForm);
  const [docForm, setDocForm] = useState(emptyDocForm);
  const [chunkForm, setChunkForm] = useState(emptyChunkForm);
  const [retrievalForm, setRetrievalForm] = useState(emptyRetrievalForm);
  const [asrForm, setAsrForm] = useState(emptyAsrForm);

  const load = useCallback(async () => {
    try {
      const [pv, rn, dc, ck, rt, asr, au, sum] = await Promise.all([
        apiFetch<Provider[]>('/ai-execution/providers').catch(() => [] as Provider[]),
        apiFetch<Run[]>('/ai-execution/runs').catch(() => [] as Run[]),
        apiFetch<RagDocument[]>('/ai-execution/rag-documents').catch(() => [] as RagDocument[]),
        apiFetch<RagChunk[]>('/ai-execution/rag-chunks').catch(() => [] as RagChunk[]),
        apiFetch<Retrieval[]>('/ai-execution/retrievals').catch(() => [] as Retrieval[]),
        apiFetch<AsrJob[]>('/ai-execution/asr-jobs').catch(() => [] as AsrJob[]),
        apiFetch<AuditEntry[]>('/ai-execution/audit').catch(() => [] as AuditEntry[]),
        apiFetch<Summary>('/ai-execution/summary').catch(() => null),
      ]);
      setProviders(Array.isArray(pv) ? pv : []);
      setRuns(Array.isArray(rn) ? rn : []);
      setDocuments(Array.isArray(dc) ? dc : []);
      setChunks(Array.isArray(ck) ? ck : []);
      setRetrievals(Array.isArray(rt) ? rt : []);
      setAsrJobs(Array.isArray(asr) ? asr : []);
      setAudit(Array.isArray(au) ? au : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load AI execution workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['aiexec'], load);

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

  async function createProvider() {
    const ok = await act('/ai-execution/providers', 'provider', {
      providerCode: providerForm.providerCode,
      providerType: providerForm.providerType,
      endpointUrl: providerForm.endpointUrl || null,
      modelName: providerForm.modelName || null,
      credentialRef: providerForm.credentialRef || null,
    });
    if (ok) {
      setProviderForm(emptyProviderForm);
      setNotice('Provider saved.');
    }
  }

  async function createRun() {
    const ok = await act('/ai-execution/runs', 'run', {
      runType: runForm.runType,
      inputRef: runForm.inputRef || null,
      inputText: runForm.inputText || null,
    });
    if (ok) {
      setRunForm(emptyRunForm);
      setNotice('Execution run submitted.');
    }
  }

  async function createDocument() {
    const ok = await act('/ai-execution/rag-documents', 'doc', {
      docCode: docForm.docCode,
      title: docForm.title,
      sourceRef: docForm.sourceRef || null,
      content: docForm.content || null,
    });
    if (ok) {
      setDocForm(emptyDocForm);
      setNotice('RAG document saved.');
    }
  }

  async function createChunk() {
    const ok = await act('/ai-execution/rag-chunks', 'chunk', {
      documentId: chunkForm.documentId || null,
      chunkNo: Number(chunkForm.chunkNo),
      chunkText: chunkForm.chunkText || null,
      tokenCount: chunkForm.tokenCount.trim() ? Number(chunkForm.tokenCount) : null,
    });
    if (ok) {
      setChunkForm(emptyChunkForm);
      setNotice('RAG chunk saved.');
    }
  }

  async function createRetrieval() {
    const ok = await act('/ai-execution/retrievals', 'retrieval', {
      runId: retrievalForm.runId || null,
      chunkId: retrievalForm.chunkId || null,
      queryText: retrievalForm.queryText || null,
    });
    if (ok) {
      setRetrievalForm(emptyRetrievalForm);
      setNotice('Retrieval recorded.');
    }
  }

  async function createAsrJob() {
    const ok = await act('/ai-execution/asr-jobs', 'asr', {
      patientId: asrForm.patientId || null,
      languageCode: asrForm.languageCode,
      audioRef: asrForm.audioRef || null,
      inputText: asrForm.inputText || null,
    });
    if (ok) {
      setAsrForm(emptyAsrForm);
      setNotice('ASR job submitted.');
    }
  }

  const cards = summary
    ? [
        { label: 'Providers', value: String(summary.providers ?? 0) },
        { label: 'Active providers', value: String(summary.activeProviders ?? 0) },
        { label: 'Runs', value: String(summary.runs ?? 0) },
        { label: 'Completed runs', value: String(summary.completedRuns ?? 0) },
        { label: 'Failed runs', value: String(summary.failedRuns ?? 0) },
        { label: 'Indexed documents', value: String(summary.indexedDocuments ?? 0) },
        { label: 'Indexed chunks', value: String(summary.indexedChunks ?? 0) },
        { label: 'Retrievals', value: String(summary.retrievals ?? 0) },
        { label: 'ASR jobs', value: String(summary.asrJobs ?? 0) },
        { label: 'Transcribed ASR', value: String(summary.transcribedAsr ?? 0) },
        { label: 'Audit events', value: String(summary.auditEvents ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('AI Execution Runtime')}
        description="ASR jobs, RAG retrieval and prompt execution with provider routing, local deterministic fallback and execution audit."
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
            {cards.map((card) => (
              <ContentPanel key={card.label}>
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{card.label}</div>
                <div style={{ fontSize: 20, fontWeight: 600 }}>{card.value}</div>
              </ContentPanel>
            ))}
          </div>
        ) : null}

        <Tabs value={tab} onValueChange={setTab}>
          <TabsList>
            <TabsTrigger value="providers">Providers</TabsTrigger>
            <TabsTrigger value="runs">Runs</TabsTrigger>
            <TabsTrigger value="documents">RAG documents</TabsTrigger>
            <TabsTrigger value="chunks">RAG chunks</TabsTrigger>
            <TabsTrigger value="retrievals">Retrievals</TabsTrigger>
            <TabsTrigger value="asr">ASR jobs</TabsTrigger>
            <TabsTrigger value="audit">Audit</TabsTrigger>
          </TabsList>

          <TabsContent value="providers">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Endpoint</TableHead>
                      <TableHead>Model</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {providers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No AI providers configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {providers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.providerCode}</TableCell>
                        <TableCell>{row.providerType}</TableCell>
                        <TableCell>{row.endpointUrl ?? '-'}</TableCell>
                        <TableCell>{row.modelName ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="aiexec:manage:provider">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `pv-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/ai-execution/providers/${row.id}/status`,
                                  `pv-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="aiexec:manage:provider">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New provider</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Provider code" value={providerForm.providerCode} onChange={(e) => setProviderForm({ ...providerForm, providerCode: e.target.value })} />
                      <Select label="Provider type" value={providerForm.providerType} onChange={(e) => setProviderForm({ ...providerForm, providerType: e.target.value })}>
                        {PROVIDER_TYPES.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </Select>
                      <Input label="Endpoint URL" value={providerForm.endpointUrl} onChange={(e) => setProviderForm({ ...providerForm, endpointUrl: e.target.value })} />
                      <Input label="Model name" value={providerForm.modelName} onChange={(e) => setProviderForm({ ...providerForm, modelName: e.target.value })} />
                      <Input label="Credential ref" value={providerForm.credentialRef} onChange={(e) => setProviderForm({ ...providerForm, credentialRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'provider' || !providerForm.providerCode.trim()} onClick={() => void createProvider()}>
                        Create provider
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="runs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Type</TableHead>
                      <TableHead>Input ref</TableHead>
                      <TableHead>Output</TableHead>
                      <TableHead>Tokens</TableHead>
                      <TableHead>Latency (ms)</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {runs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No execution runs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {runs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.runType}</TableCell>
                        <TableCell>{row.inputRef ?? '-'}</TableCell>
                        <TableCell>{row.outputText ?? '-'}</TableCell>
                        <TableCell>{row.tokens ?? '-'}</TableCell>
                        <TableCell>{row.latencyMs ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="aiexec:write:execution">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {['QUEUED', 'RUNNING'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `run-${row.id}`}
                                  onClick={() => void act(`/ai-execution/runs/${row.id}/status`, `run-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete
                                </Button>
                              ) : null}
                              {['QUEUED', 'RUNNING'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `run-${row.id}`}
                                  onClick={() => void act(`/ai-execution/runs/${row.id}/status`, `run-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                >
                                  Fail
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

              <Can anyOf="aiexec:write:execution">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New run</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select label="Run type" value={runForm.runType} onChange={(e) => setRunForm({ ...runForm, runType: e.target.value })}>
                        {RUN_TYPES.map((r) => (
                          <option key={r} value={r}>
                            {r}
                          </option>
                        ))}
                      </Select>
                      <Input label="Run input ref" value={runForm.inputRef} onChange={(e) => setRunForm({ ...runForm, inputRef: e.target.value })} />
                      <Input label="Run input text" value={runForm.inputText} onChange={(e) => setRunForm({ ...runForm, inputText: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'run'} onClick={() => void createRun()}>
                        Create run
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="documents">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Source ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {documents.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No RAG documents indexed.</TableCell>
                      </TableRow>
                    ) : null}
                    {documents.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.docCode}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.sourceRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="aiexec:write:execution">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'INDEXED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `doc-${row.id}`}
                                  onClick={() => void act(`/ai-execution/rag-documents/${row.id}/status`, `doc-${row.id}`, { status: 'INDEXED' }, 'PATCH')}
                                >
                                  Index
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `doc-${row.id}`}
                                  onClick={() => void act(`/ai-execution/rag-documents/${row.id}/status`, `doc-${row.id}`, { status: 'ARCHIVED' }, 'PATCH')}
                                >
                                  Archive
                                </Button>
                              )}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="aiexec:write:execution">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New RAG document</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Document code" value={docForm.docCode} onChange={(e) => setDocForm({ ...docForm, docCode: e.target.value })} />
                      <Input label="Document title" value={docForm.title} onChange={(e) => setDocForm({ ...docForm, title: e.target.value })} />
                      <Input label="Document source ref" value={docForm.sourceRef} onChange={(e) => setDocForm({ ...docForm, sourceRef: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Document content"
                      rows={2}
                      value={docForm.content}
                      onChange={(e) => setDocForm({ ...docForm, content: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'doc' || !docForm.docCode.trim() || !docForm.title.trim()} onClick={() => void createDocument()}>
                        Create RAG document
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="chunks">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Document</TableHead>
                      <TableHead>Chunk no</TableHead>
                      <TableHead>Chunk text</TableHead>
                      <TableHead>Tokens</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {chunks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No RAG chunks indexed.</TableCell>
                      </TableRow>
                    ) : null}
                    {chunks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.documentId ? row.documentId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.chunkNo}</TableCell>
                        <TableCell>{row.chunkText ?? '-'}</TableCell>
                        <TableCell>{row.tokenCount ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="aiexec:write:execution">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New RAG chunk</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Chunk document ID" value={chunkForm.documentId} onChange={(e) => setChunkForm({ ...chunkForm, documentId: e.target.value })} />
                      <Input label="Chunk number" value={chunkForm.chunkNo} onChange={(e) => setChunkForm({ ...chunkForm, chunkNo: e.target.value })} />
                      <Input label="Chunk token count" value={chunkForm.tokenCount} onChange={(e) => setChunkForm({ ...chunkForm, tokenCount: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Chunk text"
                      rows={2}
                      value={chunkForm.chunkText}
                      onChange={(e) => setChunkForm({ ...chunkForm, chunkText: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'chunk'} onClick={() => void createChunk()}>
                        Create RAG chunk
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="retrievals">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Run</TableHead>
                      <TableHead>Chunk</TableHead>
                      <TableHead>Score</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {retrievals.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No retrievals recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {retrievals.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.runId ? row.runId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.chunkId ? row.chunkId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.score}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="aiexec:write:execution">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New retrieval</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Retrieval run ID" value={retrievalForm.runId} onChange={(e) => setRetrievalForm({ ...retrievalForm, runId: e.target.value })} />
                      <Input label="Retrieval chunk ID" value={retrievalForm.chunkId} onChange={(e) => setRetrievalForm({ ...retrievalForm, chunkId: e.target.value })} />
                      <Input label="Retrieval query text" value={retrievalForm.queryText} onChange={(e) => setRetrievalForm({ ...retrievalForm, queryText: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'retrieval'} onClick={() => void createRetrieval()}>
                        Create retrieval
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="asr">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Audio ref</TableHead>
                      <TableHead>Transcript</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {asrJobs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No ASR jobs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {asrJobs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>{row.audioRef ?? '-'}</TableCell>
                        <TableCell>{row.transcript ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="aiexec:write:execution">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'TRANSCRIBED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `asr-${row.id}`}
                                  onClick={() => void act(`/ai-execution/asr-jobs/${row.id}/status`, `asr-${row.id}`, { status: 'TRANSCRIBED' }, 'PATCH')}
                                >
                                  Mark transcribed
                                </Button>
                              ) : null}
                              {row.status !== 'FAILED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `asr-${row.id}`}
                                  onClick={() => void act(`/ai-execution/asr-jobs/${row.id}/status`, `asr-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                >
                                  Mark failed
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

              <Can anyOf="aiexec:write:execution">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New ASR job</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="ASR patient ID" value={asrForm.patientId} onChange={(e) => setAsrForm({ ...asrForm, patientId: e.target.value })} />
                      <Input label="ASR language code" value={asrForm.languageCode} onChange={(e) => setAsrForm({ ...asrForm, languageCode: e.target.value })} />
                      <Input label="ASR audio ref" value={asrForm.audioRef} onChange={(e) => setAsrForm({ ...asrForm, audioRef: e.target.value })} />
                      <Input label="ASR input text" value={asrForm.inputText} onChange={(e) => setAsrForm({ ...asrForm, inputText: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'asr'} onClick={() => void createAsrJob()}>
                        Create ASR job
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="audit">
            <ContentPanel>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Action</TableHead>
                    <TableHead>Run</TableHead>
                    <TableHead>Detail</TableHead>
                    <TableHead>Occurred at</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {audit.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={4}>No execution audit events.</TableCell>
                    </TableRow>
                  ) : null}
                  {audit.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.action}</TableCell>
                      <TableCell>{row.runId ? row.runId.slice(0, 8) : '-'}</TableCell>
                      <TableCell>{row.detail ?? '-'}</TableCell>
                      <TableCell>{row.occurredAt ?? '-'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
