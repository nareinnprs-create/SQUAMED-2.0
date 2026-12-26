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

const CONSENT_TYPES = ['PROCEDURE', 'TELEMEDICINE', 'DPDP', 'RESEARCH', 'BLOOD_TRANSFUSION', 'ANAESTHESIA'];
const RELATIONSHIPS = ['SELF', 'SURROGATE', 'WITNESS', 'MINOR'];
const EVIDENCE_TYPES = ['AUDIO', 'VIDEO', 'OTP', 'SIGNATURE', 'PAPER_SCAN'];

interface ConsentTemplate {
  id: string;
  templateCode: string;
  title: string;
  procedureOrPurpose: string | null;
  languageCode: string;
  body: string | null;
  version: string | null;
  status: string;
}

interface ConsentRecord {
  id: string;
  patientId: string;
  templateId: string | null;
  consentType: string;
  languageCode: string;
  status: string;
  signedBy: string | null;
  relationship: string;
  witnessName: string | null;
  interpreterName: string | null;
  signedAt: string | null;
  expiresAt: string | null;
}

interface ConsentEvidence {
  id: string;
  consentId: string | null;
  evidenceType: string;
  evidenceRef: string | null;
  otpCode: string | null;
  status: string;
  capturedAt: string | null;
}

interface ConsentWithdrawal {
  id: string;
  consentId: string | null;
  patientId: string | null;
  reason: string | null;
  status: string;
  processedBy: string | null;
  processedAt: string | null;
}

interface ConsentRequirement {
  id: string;
  procedureOrPurpose: string;
  consentType: string;
  templateCode: string | null;
  mandatory: boolean;
  status: string;
}

interface AuditLog {
  id: string;
  consentId: string | null;
  action: string;
  actorId: string | null;
  notes: string | null;
  occurredAt: string | null;
}

interface Summary {
  activeTemplates: number;
  pendingConsents: number;
  signedConsents: number;
  withdrawnConsents: number;
  verifiedEvidence: number;
  pendingWithdrawals: number;
  activeRequirements: number;
}

const emptyTemplateForm = {
  templateCode: '',
  title: '',
  procedureOrPurpose: '',
  languageCode: 'en',
  version: '',
  body: '',
};
const emptyConsentForm = {
  patientId: '',
  consentType: 'PROCEDURE',
  languageCode: 'en',
  relationship: 'SELF',
  witnessName: '',
  interpreterName: '',
};
const emptyEvidenceForm = { consentId: '', evidenceType: 'OTP', evidenceRef: '', otpCode: '' };
const emptyWithdrawalForm = { consentId: '', patientId: '', reason: '' };
const emptyRequirementForm = { procedureOrPurpose: '', consentType: 'PROCEDURE', templateCode: '', mandatory: true };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'SIGNED', 'VERIFIED', 'PROCESSED'].includes(upper)) return 'success';
  if (['RETIRED', 'EXPIRED', 'FAILED', 'WITHDRAWN', 'REJECTED', 'INACTIVE'].includes(upper)) return 'critical';
  if (['DRAFT', 'PENDING', 'REQUESTED', 'CAPTURED'].includes(upper)) return 'warning';
  return 'neutral';
}

export function ConsentCenterWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('templates');
  const [templates, setTemplates] = useState<ConsentTemplate[]>([]);
  const [consents, setConsents] = useState<ConsentRecord[]>([]);
  const [evidence, setEvidence] = useState<ConsentEvidence[]>([]);
  const [withdrawals, setWithdrawals] = useState<ConsentWithdrawal[]>([]);
  const [requirements, setRequirements] = useState<ConsentRequirement[]>([]);
  const [audit, setAudit] = useState<AuditLog[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [templateForm, setTemplateForm] = useState(emptyTemplateForm);
  const [consentForm, setConsentForm] = useState(emptyConsentForm);
  const [signerName, setSignerName] = useState('');
  const [evidenceForm, setEvidenceForm] = useState(emptyEvidenceForm);
  const [withdrawalForm, setWithdrawalForm] = useState(emptyWithdrawalForm);
  const [requirementForm, setRequirementForm] = useState(emptyRequirementForm);

  const load = useCallback(async () => {
    try {
      const [tpl, con, ev, wd, req, aud, sum] = await Promise.all([
        apiFetch<ConsentTemplate[]>('/consent-center/templates').catch(() => [] as ConsentTemplate[]),
        apiFetch<ConsentRecord[]>('/consent-center/consents').catch(() => [] as ConsentRecord[]),
        apiFetch<ConsentEvidence[]>('/consent-center/evidence').catch(() => [] as ConsentEvidence[]),
        apiFetch<ConsentWithdrawal[]>('/consent-center/withdrawals').catch(() => [] as ConsentWithdrawal[]),
        apiFetch<ConsentRequirement[]>('/consent-center/requirements').catch(() => [] as ConsentRequirement[]),
        apiFetch<AuditLog[]>('/consent-center/audit').catch(() => [] as AuditLog[]),
        apiFetch<Summary>('/consent-center/summary').catch(() => null),
      ]);
      setTemplates(Array.isArray(tpl) ? tpl : []);
      setConsents(Array.isArray(con) ? con : []);
      setEvidence(Array.isArray(ev) ? ev : []);
      setWithdrawals(Array.isArray(wd) ? wd : []);
      setRequirements(Array.isArray(req) ? req : []);
      setAudit(Array.isArray(aud) ? aud : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load consent center');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['consentcenter'], load);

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

  async function createTemplate() {
    const ok = await act('/consent-center/templates', 'template', {
      templateCode: templateForm.templateCode,
      title: templateForm.title,
      procedureOrPurpose: templateForm.procedureOrPurpose || null,
      languageCode: templateForm.languageCode || 'en',
      version: templateForm.version || null,
      body: templateForm.body || null,
    });
    if (ok) {
      setTemplateForm(emptyTemplateForm);
      setNotice('Template created.');
    }
  }

  async function createConsent() {
    const ok = await act('/consent-center/consents', 'consent', {
      patientId: consentForm.patientId,
      consentType: consentForm.consentType,
      languageCode: consentForm.languageCode || 'en',
      relationship: consentForm.relationship,
      witnessName: consentForm.witnessName || null,
      interpreterName: consentForm.interpreterName || null,
    });
    if (ok) {
      setConsentForm(emptyConsentForm);
      setNotice('Consent recorded.');
    }
  }

  async function signConsent(id: string) {
    const ok = await act(`/consent-center/consents/${id}/status`, `consent-${id}`, { status: 'SIGNED', signedBy: signerName }, 'PATCH');
    if (ok) setNotice('Consent signed.');
  }

  async function createEvidence() {
    const ok = await act('/consent-center/evidence', 'evidence', {
      consentId: evidenceForm.consentId || null,
      evidenceType: evidenceForm.evidenceType,
      evidenceRef: evidenceForm.evidenceRef || null,
      otpCode: evidenceForm.otpCode || null,
    });
    if (ok) {
      setEvidenceForm(emptyEvidenceForm);
      setNotice('Evidence captured.');
    }
  }

  async function createWithdrawal() {
    const ok = await act('/consent-center/withdrawals', 'withdrawal', {
      consentId: withdrawalForm.consentId || null,
      patientId: withdrawalForm.patientId || null,
      reason: withdrawalForm.reason || null,
    });
    if (ok) {
      setWithdrawalForm(emptyWithdrawalForm);
      setNotice('Withdrawal requested.');
    }
  }

  async function createRequirement() {
    const ok = await act('/consent-center/requirements', 'requirement', {
      procedureOrPurpose: requirementForm.procedureOrPurpose,
      consentType: requirementForm.consentType,
      templateCode: requirementForm.templateCode || null,
      mandatory: requirementForm.mandatory,
    });
    if (ok) {
      setRequirementForm(emptyRequirementForm);
      setNotice('Requirement saved.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active templates', value: String(summary.activeTemplates ?? 0) },
        { label: 'Pending consents', value: String(summary.pendingConsents ?? 0) },
        { label: 'Signed consents', value: String(summary.signedConsents ?? 0) },
        { label: 'Withdrawn consents', value: String(summary.withdrawnConsents ?? 0) },
        { label: 'Verified evidence', value: String(summary.verifiedEvidence ?? 0) },
        { label: 'Pending withdrawals', value: String(summary.pendingWithdrawals ?? 0) },
        { label: 'Active requirements', value: String(summary.activeRequirements ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Consent Center & Evidence')}
        description="Consent templates, signed consent records, evidence capture, withdrawals, procedure requirements and audit trail."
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
            <TabsTrigger value="templates">Templates</TabsTrigger>
            <TabsTrigger value="consents">Consents</TabsTrigger>
            <TabsTrigger value="evidence">Evidence</TabsTrigger>
            <TabsTrigger value="withdrawals">Withdrawals</TabsTrigger>
            <TabsTrigger value="requirements">Requirements</TabsTrigger>
            <TabsTrigger value="audit">Audit</TabsTrigger>
          </TabsList>

          <TabsContent value="templates">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Purpose</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Version</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {templates.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No consent templates.</TableCell>
                      </TableRow>
                    ) : null}
                    {templates.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.templateCode}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.procedureOrPurpose ?? '-'}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>{row.version ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="consentcenter:manage:template">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `tpl-${row.id}`}
                                  onClick={() => void act(`/consent-center/templates/${row.id}/status`, `tpl-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
                                </Button>
                              ) : null}
                              {row.status !== 'RETIRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `tpl-${row.id}`}
                                  onClick={() => void act(`/consent-center/templates/${row.id}/status`, `tpl-${row.id}`, { status: 'RETIRED' }, 'PATCH')}
                                >
                                  Retire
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

              <Can anyOf="consentcenter:manage:template">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New consent template</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Template code" value={templateForm.templateCode} onChange={(e) => setTemplateForm({ ...templateForm, templateCode: e.target.value })} />
                      <Input label="Template title" value={templateForm.title} onChange={(e) => setTemplateForm({ ...templateForm, title: e.target.value })} />
                      <Input label="Template procedure or purpose" value={templateForm.procedureOrPurpose} onChange={(e) => setTemplateForm({ ...templateForm, procedureOrPurpose: e.target.value })} />
                      <Input label="Template language" value={templateForm.languageCode} onChange={(e) => setTemplateForm({ ...templateForm, languageCode: e.target.value })} />
                      <Input label="Template version" value={templateForm.version} onChange={(e) => setTemplateForm({ ...templateForm, version: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Template body"
                      rows={2}
                      value={templateForm.body}
                      onChange={(e) => setTemplateForm({ ...templateForm, body: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'template' || !templateForm.templateCode.trim() || !templateForm.title.trim()}
                        onClick={() => void createTemplate()}
                      >
                        Create template
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="consents">
            <Stack gap={16}>
              <ContentPanel>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10, marginBottom: 10 }}>
                  <Input label="Signer name" value={signerName} onChange={(e) => setSignerName(e.target.value)} />
                </div>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Relationship</TableHead>
                      <TableHead>Signed by</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {consents.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No consent records.</TableCell>
                      </TableRow>
                    ) : null}
                    {consents.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.consentType}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>{row.relationship}</TableCell>
                        <TableCell>{row.signedBy ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="consentcenter:write:consent">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `consent-${row.id}` || !signerName.trim()}
                                    onClick={() => void signConsent(row.id)}
                                  >
                                    Mark signed
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `consent-${row.id}`}
                                    onClick={() => void act(`/consent-center/consents/${row.id}/status`, `consent-${row.id}`, { status: 'WITHDRAWN' }, 'PATCH')}
                                  >
                                    Withdraw
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `consent-${row.id}`}
                                    onClick={() => void act(`/consent-center/consents/${row.id}/status`, `consent-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
                                  >
                                    Expire
                                  </Button>
                                </>
                              ) : null}
                              {row.status === 'SIGNED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `consent-${row.id}`}
                                    onClick={() => void act(`/consent-center/consents/${row.id}/status`, `consent-${row.id}`, { status: 'WITHDRAWN' }, 'PATCH')}
                                  >
                                    Withdraw
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `consent-${row.id}`}
                                    onClick={() => void act(`/consent-center/consents/${row.id}/status`, `consent-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
                                  >
                                    Expire
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="consentcenter:write:consent">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New consent record</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Consent patient ID" value={consentForm.patientId} onChange={(e) => setConsentForm({ ...consentForm, patientId: e.target.value })} />
                      <Select label="Consent type" value={consentForm.consentType} onChange={(e) => setConsentForm({ ...consentForm, consentType: e.target.value })}>
                        {CONSENT_TYPES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input label="Consent language" value={consentForm.languageCode} onChange={(e) => setConsentForm({ ...consentForm, languageCode: e.target.value })} />
                      <Select label="Relationship" value={consentForm.relationship} onChange={(e) => setConsentForm({ ...consentForm, relationship: e.target.value })}>
                        {RELATIONSHIPS.map((r) => (
                          <option key={r} value={r}>
                            {r}
                          </option>
                        ))}
                      </Select>
                      <Input label="Witness name" value={consentForm.witnessName} onChange={(e) => setConsentForm({ ...consentForm, witnessName: e.target.value })} />
                      <Input label="Interpreter name" value={consentForm.interpreterName} onChange={(e) => setConsentForm({ ...consentForm, interpreterName: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'consent' || !consentForm.patientId.trim()}
                        onClick={() => void createConsent()}
                      >
                        Create consent
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="evidence">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Consent</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Reference</TableHead>
                      <TableHead>OTP</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Captured at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {evidence.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No evidence captured.</TableCell>
                      </TableRow>
                    ) : null}
                    {evidence.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.consentId ? row.consentId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.evidenceType}</TableCell>
                        <TableCell>{row.evidenceRef ?? '-'}</TableCell>
                        <TableCell>{row.otpCode ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.capturedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="consentcenter:write:consent">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'CAPTURED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `ev-${row.id}`}
                                    onClick={() => void act(`/consent-center/evidence/${row.id}/status`, `ev-${row.id}`, { status: 'VERIFIED' }, 'PATCH')}
                                  >
                                    Verify
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `ev-${row.id}`}
                                    onClick={() => void act(`/consent-center/evidence/${row.id}/status`, `ev-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                  >
                                    Fail
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="consentcenter:write:consent">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Capture evidence</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Evidence consent ID" value={evidenceForm.consentId} onChange={(e) => setEvidenceForm({ ...evidenceForm, consentId: e.target.value })} />
                      <Select label="Evidence type" value={evidenceForm.evidenceType} onChange={(e) => setEvidenceForm({ ...evidenceForm, evidenceType: e.target.value })}>
                        {EVIDENCE_TYPES.map((ty) => (
                          <option key={ty} value={ty}>
                            {ty}
                          </option>
                        ))}
                      </Select>
                      <Input label="Evidence reference" value={evidenceForm.evidenceRef} onChange={(e) => setEvidenceForm({ ...evidenceForm, evidenceRef: e.target.value })} />
                      <Input label="OTP code" value={evidenceForm.otpCode} onChange={(e) => setEvidenceForm({ ...evidenceForm, otpCode: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'evidence' || (!evidenceForm.evidenceRef.trim() && !evidenceForm.otpCode.trim())}
                        onClick={() => void createEvidence()}
                      >
                        Capture evidence
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="withdrawals">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Consent</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Processed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {withdrawals.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No withdrawal requests.</TableCell>
                      </TableRow>
                    ) : null}
                    {withdrawals.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.consentId ? row.consentId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.processedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="consentcenter:write:consent">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `wd-${row.id}`}
                                    onClick={() => void act(`/consent-center/withdrawals/${row.id}/status`, `wd-${row.id}`, { status: 'PROCESSED' }, 'PATCH')}
                                  >
                                    Process
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `wd-${row.id}`}
                                    onClick={() => void act(`/consent-center/withdrawals/${row.id}/status`, `wd-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
                                  </Button>
                                </>
                              ) : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="consentcenter:write:consent">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request withdrawal</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Withdrawal consent ID" value={withdrawalForm.consentId} onChange={(e) => setWithdrawalForm({ ...withdrawalForm, consentId: e.target.value })} />
                      <Input label="Withdrawal patient ID" value={withdrawalForm.patientId} onChange={(e) => setWithdrawalForm({ ...withdrawalForm, patientId: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Withdrawal reason"
                      rows={2}
                      value={withdrawalForm.reason}
                      onChange={(e) => setWithdrawalForm({ ...withdrawalForm, reason: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'withdrawal' || (!withdrawalForm.consentId.trim() && !withdrawalForm.patientId.trim())}
                        onClick={() => void createWithdrawal()}
                      >
                        Request withdrawal
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="requirements">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Procedure / purpose</TableHead>
                      <TableHead>Consent type</TableHead>
                      <TableHead>Template code</TableHead>
                      <TableHead>Mandatory</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {requirements.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No consent requirements configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {requirements.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.procedureOrPurpose}</TableCell>
                        <TableCell>{row.consentType}</TableCell>
                        <TableCell>{row.templateCode ?? '-'}</TableCell>
                        <TableCell>{row.mandatory ? 'Yes' : 'No'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="consentcenter:write:consent">
                            {row.status === 'ACTIVE' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `req-${row.id}`}
                                onClick={() => void act(`/consent-center/requirements/${row.id}/status`, `req-${row.id}`, { status: 'INACTIVE' }, 'PATCH')}
                              >
                                Deactivate
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                disabled={busy === `req-${row.id}`}
                                onClick={() => void act(`/consent-center/requirements/${row.id}/status`, `req-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                              >
                                Activate requirement
                              </Button>
                            )}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="consentcenter:write:consent">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New consent requirement</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Procedure or purpose" value={requirementForm.procedureOrPurpose} onChange={(e) => setRequirementForm({ ...requirementForm, procedureOrPurpose: e.target.value })} />
                      <Select label="Requirement consent type" value={requirementForm.consentType} onChange={(e) => setRequirementForm({ ...requirementForm, consentType: e.target.value })}>
                        {CONSENT_TYPES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input label="Requirement template code" value={requirementForm.templateCode} onChange={(e) => setRequirementForm({ ...requirementForm, templateCode: e.target.value })} />
                    </div>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input
                        type="checkbox"
                        checked={requirementForm.mandatory}
                        onChange={(e) => setRequirementForm({ ...requirementForm, mandatory: e.target.checked })}
                      />
                      Mandatory
                    </label>
                    <div>
                      <Button
                        disabled={busy === 'requirement' || !requirementForm.procedureOrPurpose.trim()}
                        onClick={() => void createRequirement()}
                      >
                        Add requirement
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
                    <TableHead>Occurred at</TableHead>
                    <TableHead>Action</TableHead>
                    <TableHead>Consent</TableHead>
                    <TableHead>Actor</TableHead>
                    <TableHead>Notes</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {audit.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={5}>No audit entries.</TableCell>
                    </TableRow>
                  ) : null}
                  {audit.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.occurredAt ?? '-'}</TableCell>
                      <TableCell>{row.action}</TableCell>
                      <TableCell>{row.consentId ? row.consentId.slice(0, 8) : '-'}</TableCell>
                      <TableCell>{row.actorId ? row.actorId.slice(0, 8) : '-'}</TableCell>
                      <TableCell>{row.notes ?? '-'}</TableCell>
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
