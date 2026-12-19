'use client';

import { useCallback, useEffect, useRef, useState, type PointerEvent as ReactPointerEvent } from 'react';
import { Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';

type Row = Record<string, unknown>;

const CONSENT_TYPES = ['procedure', 'anesthesia', 'blood', 'telemedicine', 'ai'];
const LANGUAGES = ['en', 'hi', 'ta', 'te', 'kn', 'ml', 'mr', 'bn'];

function SignaturePad({ onChange }: { onChange: (dataUrl: string) => void }) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const drawing = useRef(false);

  function point(e: ReactPointerEvent<HTMLCanvasElement>) {
    const canvas = canvasRef.current;
    if (!canvas) return null;
    const rect = canvas.getBoundingClientRect();
    return { x: e.clientX - rect.left, y: e.clientY - rect.top };
  }

  function start(e: ReactPointerEvent<HTMLCanvasElement>) {
    const canvas = canvasRef.current;
    const p = point(e);
    if (!canvas || !p) return;
    drawing.current = true;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    ctx.beginPath();
    ctx.moveTo(p.x, p.y);
    canvas.setPointerCapture(e.pointerId);
  }

  function move(e: ReactPointerEvent<HTMLCanvasElement>) {
    if (!drawing.current) return;
    const canvas = canvasRef.current;
    const p = point(e);
    if (!canvas || !p) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    ctx.lineWidth = 2;
    ctx.lineCap = 'round';
    ctx.strokeStyle = '#111';
    ctx.lineTo(p.x, p.y);
    ctx.stroke();
  }

  function end() {
    if (!drawing.current) return;
    drawing.current = false;
    const canvas = canvasRef.current;
    if (canvas) onChange(canvas.toDataURL('image/png'));
  }

  function clear() {
    const canvas = canvasRef.current;
    const ctx = canvas?.getContext('2d');
    if (canvas && ctx) ctx.clearRect(0, 0, canvas.width, canvas.height);
    onChange('');
  }

  return (
    <div>
      <canvas
        ref={canvasRef}
        width={320}
        height={100}
        aria-label="Patient signature pad"
        onPointerDown={start}
        onPointerMove={move}
        onPointerUp={end}
        onPointerLeave={end}
        style={{ border: '1px solid var(--sq-border)', borderRadius: 8, background: '#fff', touchAction: 'none', display: 'block' }}
      />
      <Button size="sm" variant="outline" type="button" onClick={clear} style={{ marginTop: 4 }}>
        Clear signature
      </Button>
    </div>
  );
}

export function ConsentPanel({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [templates, setTemplates] = useState<Row[]>([]);
  const [consents, setConsents] = useState<Row[]>([]);
  const [history, setHistory] = useState<Row[]>([]);
  const [historyFor, setHistoryFor] = useState('');
  const [patient, setPatient] = useState<PatientOption | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [templateForm, setTemplateForm] = useState({
    code: '',
    name: '',
    consentType: 'procedure',
    language: 'en',
    templateVersion: '',
    title: '',
    body: '',
    requiresWitness: 'true',
  });

  const [form, setForm] = useState({
    templateId: '',
    purpose: 'treatment',
    language: 'en',
    scope: '',
    encounterId: '',
    signedByName: '',
    witnessName: '',
    witnessRelation: '',
    expiresOn: '',
  });
  const [signatureData, setSignatureData] = useState('');

  const loadTemplates = useCallback(async () => {
    try {
      const rows = await apiFetch<Row[]>('/consents/templates?activeOnly=true');
      setTemplates(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load consent templates');
    }
  }, [apiFetch]);

  const loadConsents = useCallback(async () => {
    if (!patient) {
      setConsents([]);
      return;
    }
    try {
      const rows = await apiFetch<Row[]>(`/consents?patientId=${encodeURIComponent(patient.id)}`);
      setConsents(Array.isArray(rows) ? rows : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load patient consents');
    }
  }, [apiFetch, patient]);

  useEffect(() => {
    void loadTemplates();
  }, [loadTemplates]);

  useEffect(() => {
    void loadConsents();
  }, [loadConsents]);

  async function createTemplate() {
    setBusy(true);
    setError(null);
    try {
      const body: Record<string, unknown> = {
        code: templateForm.code.trim(),
        name: templateForm.name.trim(),
        consentType: templateForm.consentType,
        language: templateForm.language,
        title: templateForm.title.trim(),
        body: templateForm.body.trim(),
        requiresWitness: templateForm.requiresWitness === 'true',
        requiresSignature: true,
      };
      if (templateForm.templateVersion.trim()) body.templateVersion = Number(templateForm.templateVersion);
      const created = await apiFetch<Row>('/consents/templates', { method: 'POST', body: JSON.stringify(body) });
      setNotice(`Template ${String(created.code ?? '')} v${String(created.templateVersion ?? '')} (${String(created.language ?? '')}) created`);
      setTemplateForm({ ...templateForm, code: '', name: '', title: '', body: '', templateVersion: '' });
      await loadTemplates();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create consent template');
    } finally {
      setBusy(false);
    }
  }

  async function captureConsent() {
    if (!patient) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const body: Record<string, unknown> = {
        patientId: patient.id,
        purpose: form.purpose,
        language: form.language,
        scope: form.scope.trim() || undefined,
        encounterId: form.encounterId.trim() || undefined,
        templateId: form.templateId || undefined,
        signedByName: form.signedByName.trim() || undefined,
        witnessName: form.witnessName.trim() || undefined,
        witnessRelation: form.witnessRelation.trim() || undefined,
        signatureData: signatureData || undefined,
        expiresAt: form.expiresOn ? new Date(`${form.expiresOn}T23:59:59`).toISOString() : undefined,
      };
      const created = await apiFetch<Row>('/consents', { method: 'POST', body: JSON.stringify(body) });
      setNotice(`Consent recorded (${String(created.status ?? '')})`);
      setSignatureData('');
      await loadConsents();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to capture consent');
    } finally {
      setBusy(false);
    }
  }

  async function signConsent(row: Row) {
    if (!signatureData) {
      setError('Draw a signature in the signature pad first.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/consents/${String(row.id)}/sign`, {
        method: 'POST',
        body: JSON.stringify({
          signatureData,
          signedByName: form.signedByName.trim() || undefined,
          signatureMethod: 'canvas',
        }),
      });
      setNotice('Consent e-signed');
      setSignatureData('');
      await loadConsents();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to sign consent');
    } finally {
      setBusy(false);
    }
  }

  async function witnessConsent(row: Row) {
    if (!form.witnessName.trim()) {
      setError('Enter the witness name first.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/consents/${String(row.id)}/witness`, {
        method: 'POST',
        body: JSON.stringify({ witnessName: form.witnessName.trim(), witnessRelation: form.witnessRelation.trim() || undefined }),
      });
      setNotice('Witness recorded');
      await loadConsents();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record witness');
    } finally {
      setBusy(false);
    }
  }

  async function revokeConsent(row: Row) {
    const reason = window.prompt('Reason for revoking this consent?') ?? '';
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/consents/${String(row.id)}/revoke`, { method: 'POST', body: JSON.stringify({ reason }) });
      setNotice('Consent revoked');
      await loadConsents();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to revoke consent');
    } finally {
      setBusy(false);
    }
  }

  async function loadHistory(row: Row) {
    setBusy(true);
    setError(null);
    try {
      const rows = await apiFetch<Row[]>(`/consents/${String(row.id)}/history`);
      setHistory(Array.isArray(rows) ? rows : []);
      setHistoryFor(String(row.id));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load consent history');
    } finally {
      setBusy(false);
    }
  }

  const selectedTemplate = templates.find((tpl) => String(tpl.id) === form.templateId) ?? null;

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>E-consent capture (procedure, anesthesia, blood, telemedicine, AI)</h2>
        <Stack direction="row" gap={8} align="flex-end" wrap>
          <div style={{ width: 300 }}>
            <PatientPicker
              apiFetch={apiFetch}
              label="Patient"
              value={patient}
              onSelect={(p) => setPatient(p)}
              onClear={() => setPatient(null)}
            />
          </div>
          <div style={{ width: 240 }}>
            <Select
              label="Template"
              value={form.templateId}
              onChange={(e) => {
                const id = e.target.value;
                const tpl = templates.find((t) => String(t.id) === id);
                setForm({
                  ...form,
                  templateId: id,
                  language: tpl ? String(tpl.language ?? 'en') : form.language,
                  purpose: tpl ? (String(tpl.consentType) === 'telemedicine' ? 'communications' : 'treatment') : form.purpose,
                });
              }}
            >
              <option value="">No template (manual)</option>
              {templates.map((tpl) => (
                <option key={String(tpl.id)} value={String(tpl.id)}>
                  {String(tpl.name ?? tpl.code)} v{String(tpl.templateVersion ?? '')} [{String(tpl.language ?? '')}]
                </option>
              ))}
            </Select>
          </div>
          <div style={{ width: 140 }}>
            <Select label="Purpose" value={form.purpose} onChange={(e) => setForm({ ...form, purpose: e.target.value })}>
              <option value="treatment">treatment</option>
              <option value="data_sharing">data_sharing</option>
              <option value="communications">communications</option>
            </Select>
          </div>
          <div style={{ width: 100 }}>
            <Select label="Language" value={form.language} onChange={(e) => setForm({ ...form, language: e.target.value })}>
              {LANGUAGES.map((lang) => (
                <option key={lang} value={lang}>
                  {lang}
                </option>
              ))}
            </Select>
          </div>
          <div style={{ width: 180 }}>
            <Input label="Encounter id" value={form.encounterId} onChange={(e) => setForm({ ...form, encounterId: e.target.value })} />
          </div>
          <div style={{ width: 200 }}>
            <Input label="Scope" value={form.scope} onChange={(e) => setForm({ ...form, scope: e.target.value })} />
          </div>
          <div style={{ width: 180 }}>
            <Input label="Expires on" type="date" value={form.expiresOn} onChange={(e) => setForm({ ...form, expiresOn: e.target.value })} />
          </div>
        </Stack>

        {selectedTemplate ? (
          <div style={{ marginTop: 10, padding: 10, border: '1px solid var(--sq-border)', borderRadius: 8, fontSize: 13 }}>
            <strong>{String(selectedTemplate.title ?? '')}</strong>
            <div style={{ marginTop: 4, whiteSpace: 'pre-wrap' }}>{String(selectedTemplate.body ?? '')}</div>
            <div style={{ marginTop: 4, color: 'var(--sq-fg-muted)' }}>
              Witness required: {selectedTemplate.requiresWitness ? 'yes' : 'no'} · Signature required: {selectedTemplate.requiresSignature ? 'yes' : 'no'}
            </div>
          </div>
        ) : null}

        <Stack direction="row" gap={12} align="flex-end" wrap style={{ marginTop: 12 }}>
          <div style={{ width: 200 }}>
            <Input label="Signed by (name)" value={form.signedByName} onChange={(e) => setForm({ ...form, signedByName: e.target.value })} />
          </div>
          <div style={{ width: 200 }}>
            <Input label="Witness name" value={form.witnessName} onChange={(e) => setForm({ ...form, witnessName: e.target.value })} />
          </div>
          <div style={{ width: 160 }}>
            <Input label="Witness relation" value={form.witnessRelation} onChange={(e) => setForm({ ...form, witnessRelation: e.target.value })} />
          </div>
          <div>
            <div style={{ fontSize: 13, marginBottom: 4 }}>E-signature</div>
            <SignaturePad onChange={setSignatureData} />
          </div>
          <Can anyOf="consent:manage:consent">
            <Button loading={busy} disabled={!patient} onClick={() => void captureConsent()}>
              Capture consent
            </Button>
          </Can>
        </Stack>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Patient consents</h2>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Type</TableHead>
              <TableHead>Purpose</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Language</TableHead>
              <TableHead>Signature</TableHead>
              <TableHead>Witness</TableHead>
              <TableHead>Expires</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {consents.length === 0 ? (
              <TableRow>
                <TableCell>Select a patient to see consents.</TableCell>
              </TableRow>
            ) : (
              consents.map((row) => {
                const status = String(row.status ?? '');
                return (
                  <TableRow key={String(row.id)}>
                    <TableCell>{String(row.consentType ?? 'general')}</TableCell>
                    <TableCell>{String(row.purpose ?? '')}</TableCell>
                    <TableCell>{status}</TableCell>
                    <TableCell>{String(row.language ?? '')}</TableCell>
                    <TableCell>{row.signaturePresent ? 'Signed' : 'Missing'}</TableCell>
                    <TableCell>{row.witnessName ? String(row.witnessName) : '-'}</TableCell>
                    <TableCell>{row.expiresAt ? new Date(String(row.expiresAt)).toLocaleDateString() : '-'}</TableCell>
                    <TableCell>
                      <Can anyOf="consent:manage:consent">
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          {status === 'pending' || status === 'pending_witness' ? (
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void signConsent(row)}>
                              Sign
                            </Button>
                          ) : null}
                          {status === 'pending_witness' || (selectedTemplate?.requiresWitness && status === 'granted' && !row.witnessName) ? (
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void witnessConsent(row)}>
                              Witness
                            </Button>
                          ) : null}
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void loadHistory(row)}>
                            History
                          </Button>
                          {status !== 'revoked' && status !== 'withdrawn' ? (
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void revokeConsent(row)}>
                              Revoke
                            </Button>
                          ) : null}
                        </div>
                      </Can>
                    </TableCell>
                  </TableRow>
                );
              })
            )}
          </TableBody>
        </Table>

        {historyFor ? (
          <div style={{ marginTop: 12 }}>
            <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Consent history {historyFor}</h3>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Version</TableHead>
                  <TableHead>Event</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Witness</TableHead>
                  <TableHead>Note</TableHead>
                  <TableHead>At</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {history.length === 0 ? (
                  <TableRow>
                    <TableCell>No history entries.</TableCell>
                  </TableRow>
                ) : (
                  history.map((row) => (
                    <TableRow key={String(row.id)}>
                      <TableCell>{String(row.versionNo ?? '')}</TableCell>
                      <TableCell>{String(row.eventType ?? '')}</TableCell>
                      <TableCell>{String(row.status ?? '')}</TableCell>
                      <TableCell>{row.witnessName ? String(row.witnessName) : '-'}</TableCell>
                      <TableCell>{row.note ? String(row.note) : '-'}</TableCell>
                      <TableCell>{row.occurredAt ? new Date(String(row.occurredAt)).toLocaleString() : '-'}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </div>
        ) : null}
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Consent templates (versioned, multilingual)</h2>
        <Can anyOf="consent:manage:template">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 140 }}>
              <Input label="Code" value={templateForm.code} onChange={(e) => setTemplateForm({ ...templateForm, code: e.target.value })} />
            </div>
            <div style={{ width: 200 }}>
              <Input label="Name" value={templateForm.name} onChange={(e) => setTemplateForm({ ...templateForm, name: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Select label="Type" value={templateForm.consentType} onChange={(e) => setTemplateForm({ ...templateForm, consentType: e.target.value })}>
                {CONSENT_TYPES.map((type) => (
                  <option key={type} value={type}>
                    {type}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 90 }}>
              <Select label="Language" value={templateForm.language} onChange={(e) => setTemplateForm({ ...templateForm, language: e.target.value })}>
                {LANGUAGES.map((lang) => (
                  <option key={lang} value={lang}>
                    {lang}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 90 }}>
              <Input label="Version" value={templateForm.templateVersion} onChange={(e) => setTemplateForm({ ...templateForm, templateVersion: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Select label="Witness" value={templateForm.requiresWitness} onChange={(e) => setTemplateForm({ ...templateForm, requiresWitness: e.target.value })}>
                <option value="true">Required</option>
                <option value="false">Not required</option>
              </Select>
            </div>
            <div style={{ width: 220 }}>
              <Input label="Title" value={templateForm.title} onChange={(e) => setTemplateForm({ ...templateForm, title: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 240 }}>
              <Input label="Body" value={templateForm.body} onChange={(e) => setTemplateForm({ ...templateForm, body: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!templateForm.code.trim() || !templateForm.name.trim() || !templateForm.title.trim() || !templateForm.body.trim()} onClick={() => void createTemplate()}>
              Create template version
            </Button>
          </Stack>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Code</TableHead>
              <TableHead>Name</TableHead>
              <TableHead>Type</TableHead>
              <TableHead>Version</TableHead>
              <TableHead>Language</TableHead>
              <TableHead>Witness</TableHead>
              <TableHead>Signature</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {templates.length === 0 ? (
              <TableRow>
                <TableCell>No templates.</TableCell>
              </TableRow>
            ) : (
              templates.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.code ?? '')}</TableCell>
                  <TableCell>{String(row.name ?? '')}</TableCell>
                  <TableCell>{String(row.consentType ?? '')}</TableCell>
                  <TableCell>{String(row.templateVersion ?? '')}</TableCell>
                  <TableCell>{String(row.language ?? '')}</TableCell>
                  <TableCell>{row.requiresWitness ? 'Yes' : 'No'}</TableCell>
                  <TableCell>{row.requiresSignature ? 'Yes' : 'No'}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}
