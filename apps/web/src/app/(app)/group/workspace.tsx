'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
import { Button, ContentPanel, Input, PageHeader, Select, Stack, StatusIndicator,
  t,
} from '@squamed/ui';
import { useOptionalAuth } from '@squamed/auth';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { DataTable } from '@/components/data-table';
import { GroupDepthPanel } from './group-depth-panel';
import { formatInr, localDate, localMonth } from '@/lib/format-inr';

type Row = Record<string, unknown>;

interface PatientSummary {
  id: string;
  mrn: string | null;
  firstName: string | null;
  lastName: string | null;
}

const CONFIG_TYPES = ['working-hours', 'holidays', 'shifts', 'workflow', 'queue', 'approval', 'task-sla', 'dnd-hours', 'scheduling'];

const CONFIG_TEMPLATES: Record<string, string> = {
  'working-hours': '{\n  "timezone": "Asia/Kolkata",\n  "days": [{ "day": "mon", "open": "09:00", "close": "17:00" }]\n}',
  holidays: '{\n  "year": 2026,\n  "holidays": [{ "date": "2026-01-26", "name": "Republic Day" }]\n}',
  shifts: '{\n  "shifts": [{ "name": "Morning", "start": "08:00", "end": "16:00" }]\n}',
  workflow: '{\n  "workflows": [{ "code": "OPD", "name": "OPD Flow", "steps": [{ "name": "Triage", "order": 1 }] }]\n}',
  queue: '{\n  "queues": [{ "code": "OPD", "name": "OPD Queue", "strategy": "fifo" }]\n}',
  approval: '{\n  "rules": [{ "code": "DISCOUNT", "appliesTo": "invoice.discount", "approverRole": "BILLING_SUPERVISOR" }]\n}',
  'task-sla': '{\n  "rules": [{ "priority": "high", "slaHours": 4, "escalateToRole": "HOSPITAL_ADMIN" }]\n}',
  'dnd-hours': '{\n  "enabled": true,\n  "startHour": 22,\n  "endHour": 7,\n  "emergencyBypass": true\n}',
  scheduling: '{\n  "overbookFactor": 1.0,\n  "noShowWindowDays": 7,\n  "noShowLimit": 3\n}',
};

function fullName(patient: PatientSummary | null): string {
  if (!patient) return '';
  return [patient.firstName, patient.lastName].filter(Boolean).join(' ') || patient.mrn || patient.id;
}

function asRows(value: unknown): Row[] {
  return Array.isArray(value) ? (value as Row[]) : [];
}

export function GroupWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const canManageGroup = permissions.length === 0 || permissions.includes('group:manage:group');
  const [groups, setGroups] = useState<Row[]>([]);
  const [groupId, setGroupId] = useState('');
  const [from, setFrom] = useState(() => `${localMonth()}-01`);
  const [to, setTo] = useState(() => localDate(new Date()));
  const [consolidation, setConsolidation] = useState<Row | null>(null);
  const [hospitals, setHospitals] = useState<Row[]>([]);
  const [intercompany, setIntercompany] = useState<Row[]>([]);
  const [referrals, setReferrals] = useState<Row[]>([]);
  const [directory, setDirectory] = useState<Row[]>([]);
  const [intelligence, setIntelligence] = useState<Row | null>(null);
  const [benchmarks, setBenchmarks] = useState<Row | null>(null);
  const [transferRecs, setTransferRecs] = useState<Row[]>([]);
  const [allHospitals, setAllHospitals] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [groupForm, setGroupForm] = useState({ code: '', name: '' });
  const [attachHospitalId, setAttachHospitalId] = useState('');

  const [configType, setConfigType] = useState('working-hours');
  const [configHospitalId, setConfigHospitalId] = useState('');
  const [configContent, setConfigContent] = useState(CONFIG_TEMPLATES['working-hours']);
  const [configResolved, setConfigResolved] = useState<Row | null>(null);

  const [referralBox, setReferralBox] = useState('inbox');
  const [referralStatusFilter, setReferralStatusFilter] = useState('');
  const [referralPatient, setReferralPatient] = useState<PatientSummary | null>(null);
  const [referralToHospitalId, setReferralToHospitalId] = useState('');
  const [referralReason, setReferralReason] = useState('');
  const [referralNotes, setReferralNotes] = useState('');

  const [patientQuery, setPatientQuery] = useState('');
  const [patientResults, setPatientResults] = useState<PatientSummary[]>([]);
  const [sharePatient, setSharePatient] = useState<PatientSummary | null>(null);
  const [shareToHospitalId, setShareToHospitalId] = useState('');
  const [shareCandidates, setShareCandidates] = useState<Row[]>([]);
  const [consents, setConsents] = useState<Row[]>([]);
  const [consentId, setConsentId] = useState('');
  const [consentSigner, setConsentSigner] = useState('Patient');
  const [shares, setShares] = useState<Row[]>([]);

  const selectedGroup = useMemo(() => groups.find((g) => String(g.id) === groupId) ?? null, [groups, groupId]);
  const groupHospitals = useMemo(() => asRows(selectedGroup?.hospitals), [selectedGroup]);

  const loadGroups = useCallback(async () => {
    try {
      const list = asRows(await apiFetch<Row[]>('/group/groups'));
      setGroups(list);
      setGroupId((current) => {
        if (current && list.some((g) => String(g.id) === current)) return current;
        return list.length > 0 ? String(list[0].id ?? '') : '';
      });
      if (canManageGroup) {
        const groupDirectory = await apiFetch<Row[]>('/group/hospitals').catch(() => [] as Row[]);
        const all = asRows(groupDirectory);
        if (all.length > 0) {
          setAllHospitals(all);
        } else {
          const fallback = await apiFetch<Row[]>('/hospital-config/hospitals').catch(() => [] as Row[]);
          setAllHospitals(asRows(fallback));
        }
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load groups');
    }
  }, [apiFetch, canManageGroup]);

  useEffect(() => {
    void loadGroups();
  }, [loadGroups]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['billing', 'admission', 'patient'], loadGroups);

  const loadGroup = useCallback(async () => {
    if (!groupId) return;
    setBusy(true);
    try {
      const statusQuery = referralStatusFilter ? `&status=${encodeURIComponent(referralStatusFilter)}` : '';
      const [cons, inter, refs, dir, intel, bench, recs] = await Promise.all([
        apiFetch<Row>(`/group/${groupId}/consolidation?from=${from}&to=${to}&currency=INR`).catch(() => null),
        apiFetch<Row[]>(`/group/${groupId}/intercompany`).catch(() => [] as Row[]),
        apiFetch<Row[]>(`/group/referrals?box=${encodeURIComponent(referralBox)}${statusQuery}`).catch(() => [] as Row[]),
        apiFetch<Row[]>(`/group/groups/${groupId}/directory`).catch(() => [] as Row[]),
        apiFetch<Row>(`/group/groups/${groupId}/intelligence`).catch(() => null),
        apiFetch<Row>(`/group/groups/${groupId}/benchmarks?metric=OCCUPANCY`).catch(() => null),
        apiFetch<Row[]>(`/group/groups/${groupId}/transfer-recommendations`).catch(() => [] as Row[]),
      ]);
      setConsolidation(cons);
      setHospitals(Array.isArray(cons?.hospitals) ? (cons.hospitals as Row[]) : []);
      setIntercompany(asRows(inter));
      setReferrals(asRows(refs));
      setDirectory(asRows(dir));
      setIntelligence(intel);
      setBenchmarks(bench);
      setTransferRecs(asRows(recs));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the group');
    } finally {
      setBusy(false);
    }
  }, [apiFetch, groupId, from, to, referralBox, referralStatusFilter]);

  useEffect(() => {
    void loadGroup();
  }, [loadGroup]);

  async function post(path: string, body: unknown, done: string, method = 'POST') {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>(path, { method, body: JSON.stringify(body) });
      setNotice(done);
      return result;
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
      return null;
    } finally {
      setBusy(false);
    }
  }

  async function createGroup() {
    const created = await post('/group/groups', { code: groupForm.code.trim(), name: groupForm.name.trim() }, 'Group created');
    if (created) {
      setGroupForm({ code: '', name: '' });
      await loadGroups();
      if (created.id) setGroupId(String(created.id));
    }
  }

  async function attachHospital() {
    if (!groupId || !attachHospitalId) return;
    const updated = await post(`/group/groups/${groupId}/hospitals/${attachHospitalId}`, {}, 'Hospital attached');
    if (updated) {
      setAttachHospitalId('');
      await loadGroups();
      await loadGroup();
    }
  }

  async function publishConfig() {
    if (!groupId) return;
    let content: unknown;
    try {
      content = JSON.parse(configContent);
    } catch {
      setError('Config content must be valid JSON.');
      return;
    }
    const result = await post(`/group/groups/${groupId}/config`, { type: configType, content }, 'Group config published', 'PUT');
    if (result) {
      setConfigResolved(result);
    }
  }

  async function resolveConfig() {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const query = configHospitalId ? `?hospitalId=${encodeURIComponent(configHospitalId)}` : '';
      const result = await apiFetch<Row>(`/group/config/${encodeURIComponent(configType)}${query}`);
      setConfigResolved(result);
      setNotice(`Resolved ${configType} from ${String(result.source ?? 'unknown')}`);
    } catch (e) {
      setConfigResolved(null);
      setError(e instanceof Error ? e.message : 'Failed to resolve config');
    } finally {
      setBusy(false);
    }
  }

  async function searchPatients() {
    const term = patientQuery.trim();
    if (!term) return;
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(term)}`);
      setPatientResults(Array.isArray(data) ? data : []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to search patients');
      setPatientResults([]);
    } finally {
      setBusy(false);
    }
  }

  async function loadPatientContext(patient: PatientSummary) {
    setSharePatient(patient);
    setConsentId('');
    setShares([]);
    try {
      const consentList = await apiFetch<Row[]>(`/consents?patientId=${encodeURIComponent(patient.id)}`).catch(() => [] as Row[]);
      setConsents(asRows(consentList));
      if (shareToHospitalId) {
        const candidates = await apiFetch<Row[]>(
          `/group/patients/${encodeURIComponent(patient.id)}/share-candidates?toHospitalId=${encodeURIComponent(shareToHospitalId)}`,
        ).catch(() => [] as Row[]);
        setShareCandidates(asRows(candidates));
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load patient sharing context');
    }
  }

  async function loadCandidatesFor(patientId: string, toHospitalId: string) {
    if (!patientId || !toHospitalId) {
      setShareCandidates([]);
      return;
    }
    try {
      const candidates = await apiFetch<Row[]>(
        `/group/patients/${encodeURIComponent(patientId)}/share-candidates?toHospitalId=${encodeURIComponent(toHospitalId)}`,
      );
      setShareCandidates(asRows(candidates));
    } catch (e) {
      setShareCandidates([]);
      setError(e instanceof Error ? e.message : 'Failed to load share candidates');
    }
  }

  async function grantConsent() {
    if (!sharePatient) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const created = await apiFetch<Row>('/consents', {
        method: 'POST',
        body: JSON.stringify({
          patientId: sharePatient.id,
          purpose: 'data_sharing',
          scope: 'cross_hospital',
          signedByName: consentSigner.trim() || 'Patient',
        }),
      });
      const consentList = await apiFetch<Row[]>(`/consents?patientId=${encodeURIComponent(sharePatient.id)}`).catch(() => [] as Row[]);
      setConsents(asRows(consentList));
      if (created?.id) setConsentId(String(created.id));
      setNotice('Data-sharing consent recorded');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to record consent');
    } finally {
      setBusy(false);
    }
  }

  async function shareRecord() {
    if (!sharePatient || !shareToHospitalId || !consentId) return;
    const result = await post(
      `/group/patients/${encodeURIComponent(sharePatient.id)}/share`,
      { toHospitalId: shareToHospitalId, consentId },
      'Patient record shared',
    );
    if (result) {
      setShares((current) => [result, ...current.filter((row) => String(row.id) !== String(result.id))]);
    }
  }

  async function revokeShare(shareId: string) {
    const result = await post(`/group/shares/${encodeURIComponent(shareId)}/revoke`, {}, 'Share revoked');
    if (result) {
      setShares((current) => current.map((row) => (String(row.id) === shareId ? result : row)));
    }
  }

  async function createReferral() {
    if (!referralPatient || !referralToHospitalId || !referralReason.trim()) return;
    const result = await post(
      '/group/referrals',
      {
        patientId: referralPatient.id,
        toHospitalId: referralToHospitalId,
        reason: referralReason.trim(),
        notes: referralNotes.trim() || undefined,
      },
      'Referral created',
    );
    if (result) {
      setReferralReason('');
      setReferralNotes('');
      await loadGroup();
    }
  }

  async function decideReferral(id: string, status: string) {
    const result = await post(`/group/referrals/${encodeURIComponent(id)}/status`, { status }, `Referral ${status.toLowerCase()}`, 'PATCH');
    if (result) await loadGroup();
  }

  const money = (value: unknown) => (typeof value === 'number' ? formatInr(value) : '—');

  const hospitalOptions = (allHospitals.length > 0 ? allHospitals : groupHospitals).map((h) => ({
    id: String(h.id ?? ''),
    label: `${String(h.name ?? h.code ?? h.id)}${h.code ? ` (${String(h.code)})` : ''}`,
  }));

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Group')}
        description={t('Hospitals, consolidation, intercompany, sharing, referrals and group config.')}
        actions={
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
            <div style={{ width: 220 }}>
              <Select label={t('Group')} value={groupId} onChange={(e) => setGroupId(e.target.value)}>
                {groups.map((group) => (
                  <option key={String(group.id)} value={String(group.id)}>
                    {String(group.name ?? group.code ?? group.id)}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 150 }}>
              <Input label={t('From')} type="date" value={from} onChange={(e) => setFrom(e.target.value)} />
            </div>
            <div style={{ width: 150 }}>
              <Input label={t('To')} type="date" value={to} onChange={(e) => setTo(e.target.value)} />
            </div>
            <Button variant="outline" loading={busy} onClick={() => void loadGroup()}>
              {t('Refresh')}
            </Button>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <Can anyOf="group:manage:group">
          <ContentPanel>
            <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Group administration</h2>
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <div style={{ width: 140 }}>
                <Input label="Group code" value={groupForm.code} onChange={(e) => setGroupForm({ ...groupForm, code: e.target.value })} />
              </div>
              <div style={{ flex: 1, minWidth: 200 }}>
                <Input label="Group name" value={groupForm.name} onChange={(e) => setGroupForm({ ...groupForm, name: e.target.value })} />
              </div>
              <Button
                variant="outline"
                loading={busy}
                disabled={!groupForm.code.trim() || !groupForm.name.trim()}
                onClick={() => void createGroup()}
              >
                Create group
              </Button>
            </Stack>
            <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
              <div style={{ width: 320 }}>
                <Select label="Hospital to attach" value={attachHospitalId} onChange={(e) => setAttachHospitalId(e.target.value)}>
                  <option value="">{t('Select hospital')}</option>
                  {hospitalOptions.map((h) => (
                    <option key={h.id} value={h.id}>
                      {h.label}
                    </option>
                  ))}
                </Select>
              </div>
              <Button
                variant="outline"
                loading={busy}
                disabled={!groupId || !attachHospitalId}
                onClick={() => void attachHospital()}
              >
                Attach hospital
              </Button>
              <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                {selectedGroup ? `${String(selectedGroup.name ?? '')} — ${groupHospitals.length} hospital(s)` : 'No group selected'}
              </span>
            </Stack>
          </ContentPanel>
        </Can>

        {/* H4.1 / H4.2: what the group knows about capacity, and where a patient should go next. */}
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Capacity &amp; transfer</h2>
          <DataTable
            rows={Array.isArray(intelligence?.hospitals) ? (intelligence.hospitals as Row[]) : []}
            empty="No capacity data for this group."
          />
          <div style={{ marginTop: 12 }}>
            <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Transfer recommendations</h3>
            <DataTable rows={transferRecs} empty="No transfer recommendations." />
          </div>
          <div style={{ marginTop: 12 }}>
            <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Benchmarks (opt-in, anonymised)</h3>
            <DataTable rows={Array.isArray(benchmarks?.rows) ? (benchmarks.rows as Row[]) : []} empty="No hospital has opted in yet." />
          </div>
        </ContentPanel>

        <GroupDepthPanel apiFetch={apiFetch} groupId={groupId} hospitals={groupHospitals} />

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
          {[
            ['Revenue', consolidation?.totalRevenue],
            ['Expenses', consolidation?.totalExpenses],
            ['Net', consolidation?.totalNet],
            ['Intercompany eliminated', consolidation?.totalIntercompanyEliminated],
          ].map(([label, value]) => (
            <ContentPanel key={String(label)}>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{String(label)}</div>
              <div style={{ fontSize: 20 }}>{money(value)}</div>
            </ContentPanel>
          ))}
        </div>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Hospitals</h2>
          <DataTable rows={hospitals} empty="No hospitals in this consolidation." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Intercompany</h2>
          <DataTable rows={intercompany} empty="No intercompany transactions." />
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Group config</h2>
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <div style={{ width: 180 }}>
              <Select
                label="Config type"
                value={configType}
                onChange={(e) => {
                  const next = e.target.value;
                  setConfigType(next);
                  setConfigContent(CONFIG_TEMPLATES[next] ?? '{}');
                  setConfigResolved(null);
                }}
              >
                {CONFIG_TYPES.map((type) => (
                  <option key={type} value={type}>
                    {type}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 240 }}>
              <Select label="Hospital for resolve" value={configHospitalId} onChange={(e) => setConfigHospitalId(e.target.value)}>
                <option value="">Current hospital</option>
                {groupHospitals.map((h) => (
                  <option key={String(h.id)} value={String(h.id)}>
                    {String(h.name ?? h.code ?? h.id)}
                  </option>
                ))}
              </Select>
            </div>
            <Button variant="outline" loading={busy} onClick={() => void resolveConfig()}>
              Resolve config
            </Button>
          </Stack>
          <Can anyOf="group:manage:group">
            <div style={{ marginTop: 12 }}>
              <label htmlFor="group-config-content" style={{ display: 'block', fontSize: 13, marginBottom: 4 }}>
                Config JSON
              </label>
              <textarea
                id="group-config-content"
                value={configContent}
                onChange={(e) => setConfigContent(e.target.value)}
                rows={7}
                style={{
                  width: '100%',
                  fontFamily: 'monospace',
                  fontSize: 12,
                  padding: 8,
                  border: '1px solid var(--sq-border)',
                  borderRadius: 8,
                  background: 'var(--sq-surface)',
                  color: 'var(--sq-fg)',
                }}
              />
              <div style={{ marginTop: 8 }}>
                <Button loading={busy} disabled={!groupId} onClick={() => void publishConfig()}>
                  Publish group config
                </Button>
              </div>
            </div>
          </Can>
          {configResolved ? (
            <div style={{ marginTop: 12 }}>
              <StatusIndicator
                tone="information"
                label={`${String(configResolved.type ?? configType)} v${String(configResolved.documentVersion ?? '')} from ${String(configResolved.source ?? '')}`}
              />
              <pre style={{ fontSize: 12, overflow: 'auto', padding: 8, border: '1px solid var(--sq-border)', borderRadius: 8 }}>
                {JSON.stringify(configResolved.content ?? {}, null, 2)}
              </pre>
            </div>
          ) : null}
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record sharing (consent-gated)</h2>
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <div style={{ flex: 1, minWidth: 220 }}>
              <Input
                label={t('Find patient')}
                placeholder={t('Name, MRN, phone...')}
                value={patientQuery}
                onChange={(e) => setPatientQuery(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') void searchPatients();
                }}
              />
            </div>
            <Button variant="outline" loading={busy} onClick={() => void searchPatients()}>
              Search patient
            </Button>
            <div style={{ width: 240 }}>
              <Select
                label="Share to hospital"
                value={shareToHospitalId}
                onChange={(e) => {
                  const next = e.target.value;
                  setShareToHospitalId(next);
                  if (sharePatient) void loadCandidatesFor(sharePatient.id, next);
                }}
              >
                <option value="">{t('Select hospital')}</option>
                {groupHospitals.map((h) => (
                  <option key={String(h.id)} value={String(h.id)}>
                    {String(h.name ?? h.code ?? h.id)}
                  </option>
                ))}
              </Select>
            </div>
          </Stack>
          {patientResults.length > 0 ? (
            <Stack gap={4} style={{ marginTop: 8 }}>
              {patientResults.map((patient) => (
                <button
                  key={patient.id}
                  type="button"
                  onClick={() => void loadPatientContext(patient)}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    gap: 12,
                    width: '100%',
                    padding: '8px 10px',
                    border: '1px solid var(--sq-border)',
                    borderRadius: 8,
                    background: 'var(--sq-surface)',
                    color: 'var(--sq-fg)',
                    textAlign: 'left',
                    fontFamily: 'inherit',
                    fontSize: 14,
                    cursor: 'pointer',
                  }}
                >
                  <strong>{fullName(patient)}</strong>
                  <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>MRN {patient.mrn ?? '—'}</span>
                </button>
              ))}
            </Stack>
          ) : null}
          {sharePatient ? (
            <div style={{ marginTop: 10 }}>
              <StatusIndicator tone="success" label={`Patient: ${fullName(sharePatient)} (MRN ${sharePatient.mrn ?? '—'})`} />
              <Can anyOf="group:share:record">
                <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 8 }}>
                  <div style={{ width: 260 }}>
                    <Select label={t('Consent')} value={consentId} onChange={(e) => setConsentId(e.target.value)}>
                      <option value="">Select data-sharing consent</option>
                      {consents
                        .filter((c) => c.purpose === 'data_sharing' && c.status === 'granted')
                        .map((c) => (
                          <option key={String(c.id)} value={String(c.id)}>
                            {String(c.id)} ({String(c.scope ?? 'scope')})
                          </option>
                        ))}
                    </Select>
                  </div>
                  <div style={{ width: 180 }}>
                    <Input label="Consent signer" value={consentSigner} onChange={(e) => setConsentSigner(e.target.value)} />
                  </div>
                  <Button variant="outline" loading={busy} onClick={() => void grantConsent()}>
                    {t('Record consent')}
                  </Button>
                  <Button
                    loading={busy}
                    disabled={!shareToHospitalId || !consentId}
                    onClick={() => void shareRecord()}
                  >
                    Share record
                  </Button>
                </Stack>
              </Can>
              <div style={{ marginTop: 12 }}>
                <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Share candidates in the group</h3>
                <DataTable rows={shareCandidates} empty="No matching records in the group." />
              </div>
              {shares.length > 0 ? (
                <div style={{ marginTop: 12 }}>
                  <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Shares created</h3>
                  <Stack gap={6}>
                    {shares.map((share) => (
                      <div key={String(share.id)} style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
                        <span style={{ fontSize: 13 }}>
                          {String(share.id)} — {String(share.status)}
                        </span>
                        {share.status === 'ACTIVE' ? (
                          <Can anyOf="group:share:record">
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void revokeShare(String(share.id))}>
                              Revoke
                            </Button>
                          </Can>
                        ) : null}
                      </div>
                    ))}
                  </Stack>
                </div>
              ) : null}
            </div>
          ) : null}
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Referrals')}</h2>
          <Can anyOf="group:create:referral">
            <Stack direction="row" gap={8} align="flex-end" wrap>
              <div style={{ width: 240 }}>
                <Select
                  label="Referral patient"
                  value={referralPatient?.id ?? ''}
                  onChange={(e) => {
                    const found = patientResults.find((p) => p.id === e.target.value);
                    if (found) setReferralPatient(found);
                  }}
                >
                  <option value="">{referralPatient ? fullName(referralPatient) : 'Search patient below'}</option>
                  {patientResults.map((p) => (
                    <option key={p.id} value={p.id}>
                      {fullName(p)} ({p.mrn ?? p.id})
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 220 }}>
                <Select label="Refer to hospital" value={referralToHospitalId} onChange={(e) => setReferralToHospitalId(e.target.value)}>
                  <option value="">{t('Select hospital')}</option>
                  {groupHospitals.map((h) => (
                    <option key={String(h.id)} value={String(h.id)}>
                      {String(h.name ?? h.code ?? h.id)}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ flex: 1, minWidth: 180 }}>
                <Input label={t('Reason')} value={referralReason} onChange={(e) => setReferralReason(e.target.value)} />
              </div>
              <div style={{ flex: 1, minWidth: 180 }}>
                <Input label={t('Notes')} value={referralNotes} onChange={(e) => setReferralNotes(e.target.value)} />
              </div>
              <Button
                loading={busy}
                disabled={!referralPatient || !referralToHospitalId || !referralReason.trim()}
                onClick={() => void createReferral()}
              >
                {t('Create referral')}
              </Button>
            </Stack>
            <div style={{ marginTop: 8, fontSize: 12, color: 'var(--sq-fg-muted)' }}>
              Search a patient in the record-sharing panel above to pick a referral patient.
            </div>
          </Can>
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginTop: 12 }}>
            <div style={{ width: 160 }}>
              <Select label="Referral box" value={referralBox} onChange={(e) => setReferralBox(e.target.value)}>
                <option value="inbox">Inbox</option>
                <option value="sent">Sent</option>
              </Select>
            </div>
            <div style={{ width: 180 }}>
              <Select label={t('Status filter')} value={referralStatusFilter} onChange={(e) => setReferralStatusFilter(e.target.value)}>
                <option value="">{t('All')}</option>
                <option value="PENDING">{t('Pending')}</option>
                <option value="ACCEPTED">Accepted</option>
                <option value="COMPLETED">{t('Completed')}</option>
                <option value="CANCELLED">{t('Cancelled')}</option>
              </Select>
            </div>
          </Stack>
          <DataTable rows={referrals} empty="No referrals." />
          <div style={{ marginTop: 10 }}>
            <Stack gap={6}>
              {referrals.map((referral) => {
                const status = String(referral.status ?? '');
                const nextStatuses =
                  status === 'PENDING' ? ['ACCEPTED', 'CANCELLED'] : status === 'ACCEPTED' ? ['COMPLETED', 'CANCELLED'] : [];
                if (nextStatuses.length === 0) return null;
                return (
                  <div key={String(referral.id)} style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                    <span style={{ fontSize: 13 }}>
                      Referral {String(referral.id)} ({status})
                    </span>
                    <Can anyOf="group:decide:referral">
                      {nextStatuses.map((next) => (
                        <Button
                          key={next}
                          size="sm"
                          variant="outline"
                          loading={busy}
                          onClick={() => void decideReferral(String(referral.id), next)}
                        >
                          {next === 'ACCEPTED' ? 'Accept' : next === 'COMPLETED' ? 'Complete' : 'Cancel'}
                        </Button>
                      ))}
                    </Can>
                  </div>
                );
              })}
            </Stack>
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Directory</h2>
          <DataTable rows={directory} empty="No directory entries." />
        </ContentPanel>
      </Stack>
    </div>
  );
}
