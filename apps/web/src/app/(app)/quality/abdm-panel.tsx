'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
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
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';

type ApiFetch = <T>(p: string, o?: RequestInit) => Promise<T>;
type Row = Record<string, unknown>;

interface AbdmStatus {
  mode: string;
  configuredMode: string;
  liveReady: boolean;
  baseUrlConfigured: boolean;
  clientCredentialsConfigured: boolean;
  hipIdConfigured: boolean;
  hipId: string | null;
  defaultHiuUrl: string | null;
  echoReceiverUrl: string;
}

interface AbhaVerifyView {
  verified: boolean;
  mode: string;
  abhaNumber: string | null;
  abhaAddress: string | null;
  displayName: string | null;
  message: string;
}

interface AbhaLink {
  id: string;
  patientId: string;
  abhaNumber: string | null;
  abhaAddress: string | null;
  displayName: string | null;
  status: string;
  mode: string;
  verifiedAt: string | null;
  createdAt: string | null;
}

interface Consent {
  id: string;
  hospitalId: string;
  patientId: string;
  requestId: string;
  requester: string;
  purpose: string;
  hiTypes: string[];
  dateFrom: string;
  dateTo: string;
  status: string;
  decidedAt: string | null;
  expiresAt: string | null;
  decisionNote: string | null;
  createdAt: string | null;
  requesterUrl: string | null;
  consentArtefactId: string | null;
}

interface Push {
  id: string;
  consentId: string;
  targetUrl: string;
  httpStatus: number | null;
  ok: boolean;
  detail: string | null;
  createdAt: string | null;
}

const PURPOSES = ['CAREMGT', 'BREAKGLASS', 'PUBHLTH', 'HPAYMT', 'DSRCH', 'PATRQT', 'PATRMED'];
const HI_TYPES = 'Encounter,Condition,Observation,MedicationRequest,DiagnosticReport';
const CALLBACK_STATUSES = ['GRANTED', 'DENIED', 'REVOKED', 'EXPIRED'];

function formatDateTime(value: string | null | undefined): string {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

function consentVariant(status: string): 'success' | 'critical' | 'warning' | 'neutral' | 'information' {
  if (status === 'GRANTED') return 'success';
  if (status === 'DENIED' || status === 'REVOKED' || status === 'EXPIRED') return 'critical';
  if (status === 'REQUESTED') return 'warning';
  return 'neutral';
}

/**
 * ABDM sandbox console: ABHA verify/link, consent request/grant/revoke/callback, care-context
 * bundle preview, HIU push and the echo receiver URL. Live mode switches automatically when the
 * gateway env is configured; the panel never claims external onboarding.
 */
export function AbdmPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [status, setStatus] = useState<AbdmStatus | null>(null);
  const [links, setLinks] = useState<AbhaLink[]>([]);
  const [consents, setConsents] = useState<Consent[]>([]);
  const [pushes, setPushes] = useState<Push[]>([]);
  const [onboarding, setOnboarding] = useState<Row[]>([]);
  const [onboardingStatus, setOnboardingStatus] = useState<Row | null>(null);
  const [careLinks, setCareLinks] = useState<Row[]>([]);
  const [exchanges, setExchanges] = useState<Row[]>([]);
  const [onboardingForm, setOnboardingForm] = useState({ facilityName: '', hipId: '', notes: '' });
  const [carePatient, setCarePatient] = useState<PatientOption | null>(null);
  const [careEncounters, setCareEncounters] = useState<Array<{ id: string; label: string }>>([]);
  const [careForm, setCareForm] = useState({ encounterId: '', linkType: 'OPD', display: '' });
  const [bundle, setBundle] = useState<string | null>(null);
  const [verifyResult, setVerifyResult] = useState<AbhaVerifyView | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [abhaForm, setAbhaForm] = useState({ patientId: '', abhaNumber: '', abhaAddress: '', otp: '' });
  const [abhaPatient, setAbhaPatient] = useState<PatientOption | null>(null);
  const [consentPatient, setConsentPatient] = useState<PatientOption | null>(null);
  const [consentForm, setConsentForm] = useState({
    patientId: '',
    requester: '',
    purpose: 'CAREMGT',
    hiTypes: HI_TYPES,
    requesterUrl: '',
  });
  const [callbackForm, setCallbackForm] = useState({
    requestId: '',
    status: 'GRANTED',
    consentArtefactId: '',
    note: '',
  });

  const load = useCallback(async () => {
    try {
      const [statusRow, linkRows, consentRows, pushRows, onbRows, onbStatus, ccRows, exRows] = await Promise.all([
        apiFetch<AbdmStatus>('/abdm/status').catch(() => null),
        apiFetch<AbhaLink[]>('/abdm/abha/links').catch(() => [] as AbhaLink[]),
        apiFetch<Consent[]>('/abdm/consents').catch(() => [] as Consent[]),
        apiFetch<Push[]>('/abdm/pushes').catch(() => [] as Push[]),
        apiFetch<Row[]>('/abdm/onboarding').catch(() => [] as Row[]),
        apiFetch<Row>('/abdm/onboarding/status').catch(() => null),
        apiFetch<Row[]>('/abdm/care-context-links').catch(() => [] as Row[]),
        apiFetch<Row[]>('/abdm/exchanges').catch(() => [] as Row[]),
      ]);
      setStatus(statusRow);
      setLinks(Array.isArray(linkRows) ? linkRows : []);
      setConsents(Array.isArray(consentRows) ? consentRows : []);
      setPushes(Array.isArray(pushRows) ? pushRows : []);
      setOnboarding(Array.isArray(onbRows) ? onbRows : []);
      setOnboardingStatus(onbStatus);
      setCareLinks(Array.isArray(ccRows) ? ccRows : []);
      setExchanges(Array.isArray(exRows) ? exRows : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load ABDM data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(key: string, action: () => Promise<void>) {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await action();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'ABDM action failed');
    } finally {
      setBusy(null);
    }
  }

  async function verifyAbha() {
    await run('verify', async () => {
      const result = await apiFetch<AbhaVerifyView>('/abdm/abha/verify', {
        method: 'POST',
        body: JSON.stringify({
          patientId: abhaForm.patientId.trim() || undefined,
          abhaNumber: abhaForm.abhaNumber.trim() || undefined,
          abhaAddress: abhaForm.abhaAddress.trim() || undefined,
        }),
      });
      setVerifyResult(result);
      setNotice(`ABHA verify: ${result.verified ? 'verified' : 'not verified'} (${result.mode}).`);
    });
  }

  async function linkAbha() {
    await run('link', async () => {
      if (!abhaForm.patientId.trim()) throw new Error('Patient id is required to link ABHA.');
      await apiFetch<AbhaLink>('/abdm/abha/link', {
        method: 'POST',
        body: JSON.stringify({
          patientId: abhaForm.patientId.trim(),
          abhaNumber: abhaForm.abhaNumber.trim() || undefined,
          abhaAddress: abhaForm.abhaAddress.trim() || undefined,
          otp: abhaForm.otp.trim() || undefined,
        }),
      });
      setNotice('ABHA linked.');
      await load();
    });
  }

  async function unlinkAbha(id: string) {
    await run(`unlink:${id}`, async () => {
      await apiFetch<AbhaLink>(`/abdm/abha/links/${id}/unlink`, { method: 'POST', body: '{}' });
      setNotice('ABHA link removed.');
      await load();
    });
  }

  async function requestConsent() {
    await run('request-consent', async () => {
      if (!consentForm.patientId.trim()) throw new Error('Patient id is required to request consent.');
      await apiFetch<Consent>('/abdm/consents', {
        method: 'POST',
        body: JSON.stringify({
          patientId: consentForm.patientId.trim(),
          requester: consentForm.requester.trim() || undefined,
          purpose: consentForm.purpose,
          hiTypes: consentForm.hiTypes,
          requesterUrl: consentForm.requesterUrl.trim() || undefined,
        }),
      });
      setNotice('Consent request recorded.');
      await load();
    });
  }

  async function consentAction(id: string, action: 'grant' | 'deny' | 'revoke' | 'push') {
    await run(`${action}:${id}`, async () => {
      const result = await apiFetch<Consent | Push>(`/abdm/consents/${id}/${action}`, {
        method: 'POST',
        body: '{}',
      });
      if (action === 'push') {
        const push = result as Push;
        setNotice(`HIU push ${push.ok ? 'accepted' : 'failed'} (${push.httpStatus ?? '-'}): ${push.detail ?? ''}`);
      } else {
        setNotice(`Consent ${(result as Consent).status}.`);
      }
      await load();
    });
  }

  async function loadCareContext(id: string) {
    await run(`context:${id}`, async () => {
      const result = await apiFetch<Record<string, unknown>>(`/abdm/care-context/${id}`);
      setBundle(JSON.stringify(result, null, 2));
      setNotice('Care-context FHIR bundle loaded.');
    });
  }

  async function createOnboarding() {
    await run('onboarding-create', async () => {
      await apiFetch('/abdm/onboarding', {
        method: 'POST',
        body: JSON.stringify({
          facilityName: onboardingForm.facilityName.trim(),
          hipId: onboardingForm.hipId.trim() || undefined,
          notes: onboardingForm.notes.trim() || undefined,
        }),
      });
      setOnboardingForm({ facilityName: '', hipId: '', notes: '' });
      setNotice('ABDM facility onboarding draft created.');
      await load();
    });
  }

  async function submitOnboarding(id: string) {
    await run(`onboarding-submit:${id}`, async () => {
      const result = await apiFetch<Row>(`/abdm/onboarding/${id}/submit`, { method: 'POST', body: '{}' });
      setNotice(`ABDM onboarding ${String(result.status ?? '')} - HFR ${String(result.hfrFacilityId ?? '-')}`);
      await load();
    });
  }

  async function selectCarePatient(patient: PatientOption | null) {
    setCarePatient(patient);
    setCareForm((current) => ({ ...current, encounterId: '' }));
    setCareEncounters([]);
    if (!patient) return;
    try {
      const context = await apiFetch<Row>(`/encounters/patient-context/${encodeURIComponent(patient.id)}`);
      if (context?.openEncounterId) {
        setCareEncounters([{ id: String(context.openEncounterId), label: `Open ${String(context.openEncounterType ?? 'encounter')}` }]);
      }
    } catch {
      setCareEncounters([]);
    }
  }

  async function linkCareContext() {
    await run('care-link', async () => {
      if (!carePatient) throw new Error('Select a patient first.');
      await apiFetch('/abdm/care-context-links', {
        method: 'POST',
        body: JSON.stringify({
          patientId: carePatient.id,
          encounterId: careForm.encounterId || undefined,
          linkType: careForm.linkType,
          display: careForm.display.trim() || undefined,
        }),
      });
      setNotice('Care context linked.');
      setCareForm({ ...careForm, encounterId: '', display: '' });
      await load();
    });
  }

  async function unlinkCareContext(id: string) {
    await run(`care-unlink:${id}`, async () => {
      await apiFetch(`/abdm/care-context-links/${id}/unlink`, { method: 'POST', body: '{}' });
      setNotice('Care context unlinked.');
      await load();
    });
  }

  async function retryExchange(id: string) {
    await run(`exchange-retry:${id}`, async () => {
      const result = await apiFetch<Row>(`/abdm/exchanges/${id}/retry`, { method: 'POST', body: '{}' });
      setNotice(`Exchange retry: ${String(result.status ?? '')}`);
      await load();
    });
  }

  async function sendCallback() {
    await run('callback', async () => {
      if (!callbackForm.requestId.trim()) throw new Error('Request id is required for the callback.');
      const result = await apiFetch<{ requestId: string; status: string; applied: boolean }>('/abdm/hip/consent-callback', {
        method: 'POST',
        body: JSON.stringify({
          requestId: callbackForm.requestId.trim(),
          status: callbackForm.status,
          consentArtefactId: callbackForm.consentArtefactId.trim() || undefined,
          note: callbackForm.note.trim() || undefined,
        }),
      });
      setNotice(`Callback ${result.status}${result.applied ? ' applied' : ' already in that state'}.`);
      await load();
    });
  }

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap', marginBottom: 8 }}>
          <h2 style={{ margin: 0, fontSize: 16 }}>ABDM gateway (ABHA &amp; consent)</h2>
          <Badge variant={status?.mode === 'LIVE' ? 'success' : 'warning'}>{status?.mode ?? 'SANDBOX'}</Badge>
          {status?.hipId ? <Badge variant="neutral" size="sm">HIP {status.hipId}</Badge> : null}
          <Button size="sm" variant="outline" onClick={() => void load()}>
            Refresh ABDM
          </Button>
        </div>
        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginBottom: 12 }}>
          Base URL configured: {status?.baseUrlConfigured ? 'yes' : 'no'} - client credentials configured:{' '}
          {status?.clientCredentialsConfigured ? 'yes' : 'no'} - echo receiver: {status?.echoReceiverUrl ?? '/api/v1/interop/echo'}
          {status?.defaultHiuUrl ? ` - default HIU: ${status.defaultHiuUrl}` : ''}. Sandbox simulates verification and pushes;
          live mode requires ABDM_MODE=live plus credentials.
        </div>

        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>ABHA verify &amp; link</h3>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 10 }}>
          <div style={{ width: 280 }}>
            <PatientPicker
              apiFetch={apiFetch}
              label={t('Patient')}
              value={abhaPatient}
              onSelect={(patient) => {
                setAbhaPatient(patient);
                setAbhaForm({ ...abhaForm, patientId: patient.id });
              }}
              onClear={() => {
                setAbhaPatient(null);
                setAbhaForm({ ...abhaForm, patientId: '' });
              }}
            />
          </div>
          <div style={{ width: 200 }}>
            <Input
              label={t('ABHA number')}
              value={abhaForm.abhaNumber}
              placeholder="12-3456-7890-1234"
              onChange={(e) => setAbhaForm({ ...abhaForm, abhaNumber: e.target.value })}
            />
          </div>
          <div style={{ width: 210 }}>
            <Input
              label={t('ABHA address')}
              value={abhaForm.abhaAddress}
              placeholder="name@abdm"
              onChange={(e) => setAbhaForm({ ...abhaForm, abhaAddress: e.target.value })}
            />
          </div>
          <div style={{ width: 130 }}>
            <Input label="OTP (sandbox)" value={abhaForm.otp} onChange={(e) => setAbhaForm({ ...abhaForm, otp: e.target.value })} />
          </div>
          <Can anyOf="abdm:write:abdm">
            <Button variant="outline" loading={busy === 'verify'} onClick={() => void verifyAbha()}>
              Verify ABHA
            </Button>
            <Button loading={busy === 'link'} onClick={() => void linkAbha()}>
              Link ABHA
            </Button>
          </Can>
        </div>
        {verifyResult ? (
          <div style={{ fontSize: 13, marginBottom: 10 }}>
            <Badge variant={verifyResult.verified ? 'success' : 'critical'} size="sm">
              {verifyResult.verified ? 'VERIFIED' : 'FAILED'}
            </Badge>{' '}
            {verifyResult.message} {verifyResult.displayName ? `- ${verifyResult.displayName}` : ''}
          </div>
        ) : null}
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Patient')}</TableHead>
              <TableHead>{t('ABHA number')}</TableHead>
              <TableHead>{t('ABHA address')}</TableHead>
              <TableHead>{t('Name')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead>{t('Mode')}</TableHead>
              <TableHead>Verified</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {links.length === 0 ? (
              <TableRow>
                <TableCell colSpan={8}>No ABHA links yet.</TableCell>
              </TableRow>
            ) : (
              links.map((link) => (
                <TableRow key={link.id}>
                  <TableCell>{link.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{link.abhaNumber ?? '-'}</TableCell>
                  <TableCell>{link.abhaAddress ?? '-'}</TableCell>
                  <TableCell>{link.displayName ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={link.status === 'LINKED' ? 'success' : 'neutral'} size="sm">
                      {link.status}
                    </Badge>
                  </TableCell>
                  <TableCell>{link.mode}</TableCell>
                  <TableCell>{formatDateTime(link.verifiedAt)}</TableCell>
                  <TableCell>
                    {link.status === 'LINKED' ? (
                      <Can anyOf="abdm:write:abdm">
                        <Button size="sm" variant="outline" loading={busy === `unlink:${link.id}`} onClick={() => void unlinkAbha(link.id)}>
                          Unlink
                        </Button>
                      </Can>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Consent lifecycle</h2>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
          <div style={{ width: 280 }}>
            <PatientPicker
              apiFetch={apiFetch}
              label={t('Patient')}
              value={consentPatient}
              onSelect={(patient) => {
                setConsentPatient(patient);
                setConsentForm({ ...consentForm, patientId: patient.id });
              }}
              onClear={() => {
                setConsentPatient(null);
                setConsentForm({ ...consentForm, patientId: '' });
              }}
            />
          </div>
          <div style={{ width: 190 }}>
            <Input
              label="Requester"
              value={consentForm.requester}
              onChange={(e) => setConsentForm({ ...consentForm, requester: e.target.value })}
            />
          </div>
          <div style={{ width: 150 }}>
            <Select
              label={t('Purpose')}
              value={consentForm.purpose}
              onChange={(e) => setConsentForm({ ...consentForm, purpose: e.target.value })}
            >
              {PURPOSES.map((purpose) => (
                <option key={purpose} value={purpose}>
                  {purpose}
                </option>
              ))}
            </Select>
          </div>
          <div style={{ width: 260 }}>
            <Input
              label="HI types"
              value={consentForm.hiTypes}
              onChange={(e) => setConsentForm({ ...consentForm, hiTypes: e.target.value })}
            />
          </div>
          <div style={{ width: 240 }}>
            <Input
              label="Requester HIU URL"
              value={consentForm.requesterUrl}
              placeholder="optional - echo receiver URL"
              onChange={(e) => setConsentForm({ ...consentForm, requesterUrl: e.target.value })}
            />
          </div>
          <Can anyOf="abdm:write:abdm">
            <Button loading={busy === 'request-consent'} onClick={() => void requestConsent()}>
              Request consent
            </Button>
          </Can>
        </div>

        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Request')}</TableHead>
              <TableHead>{t('Patient')}</TableHead>
              <TableHead>Requester</TableHead>
              <TableHead>{t('Purpose')}</TableHead>
              <TableHead>HI types</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead>{t('Expires')}</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {consents.length === 0 ? (
              <TableRow>
                <TableCell colSpan={8}>No consent requests yet.</TableCell>
              </TableRow>
            ) : (
              consents.map((consent) => (
                <TableRow key={consent.id}>
                  <TableCell>{consent.requestId}</TableCell>
                  <TableCell>{consent.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{consent.requester}</TableCell>
                  <TableCell>{consent.purpose}</TableCell>
                  <TableCell>{consent.hiTypes.join(', ')}</TableCell>
                  <TableCell>
                    <Badge variant={consentVariant(consent.status)} size="sm">
                      {consent.status}
                    </Badge>
                  </TableCell>
                  <TableCell>{formatDateTime(consent.expiresAt)}</TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <Can anyOf="abdm:write:abdm">
                        {consent.status === 'REQUESTED' ? (
                          <>
                            <Button size="sm" loading={busy === `grant:${consent.id}`} onClick={() => void consentAction(consent.id, 'grant')}>
                              Grant
                            </Button>
                            <Button
                              size="sm"
                              variant="outline"
                              loading={busy === `deny:${consent.id}`}
                              onClick={() => void consentAction(consent.id, 'deny')}
                            >
                              Deny
                            </Button>
                          </>
                        ) : null}
                        {consent.status === 'GRANTED' ? (
                          <>
                            <Button size="sm" loading={busy === `push:${consent.id}`} onClick={() => void consentAction(consent.id, 'push')}>
                              Push to HIU
                            </Button>
                            <Button
                              size="sm"
                              variant="outline"
                              loading={busy === `revoke:${consent.id}`}
                              onClick={() => void consentAction(consent.id, 'revoke')}
                            >
                              Revoke
                            </Button>
                          </>
                        ) : null}
                      </Can>
                      {consent.status === 'GRANTED' ? (
                        <Button size="sm" variant="outline" loading={busy === `context:${consent.id}`} onClick={() => void loadCareContext(consent.id)}>
                          Care context
                        </Button>
                      ) : null}
                    </div>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>

        <h3 style={{ margin: '14px 0 8px', fontSize: 14 }}>Gateway callback simulation</h3>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
          <div style={{ width: 200 }}>
            <Input
              label="Callback request id"
              value={callbackForm.requestId}
              onChange={(e) => setCallbackForm({ ...callbackForm, requestId: e.target.value })}
            />
          </div>
          <div style={{ width: 140 }}>
            <Select
              label="Callback status"
              value={callbackForm.status}
              onChange={(e) => setCallbackForm({ ...callbackForm, status: e.target.value })}
            >
              {CALLBACK_STATUSES.map((entry) => (
                <option key={entry} value={entry}>
                  {entry}
                </option>
              ))}
            </Select>
          </div>
          <div style={{ width: 200 }}>
            <Input
              label="Consent artefact id"
              value={callbackForm.consentArtefactId}
              onChange={(e) => setCallbackForm({ ...callbackForm, consentArtefactId: e.target.value })}
            />
          </div>
          <div style={{ flex: 1, minWidth: 200 }}>
            <Input
              label="Callback note"
              value={callbackForm.note}
              onChange={(e) => setCallbackForm({ ...callbackForm, note: e.target.value })}
            />
          </div>
          <Can anyOf="abdm:write:abdm">
            <Button variant="outline" loading={busy === 'callback'} onClick={() => void sendCallback()}>
              Send callback
            </Button>
          </Can>
        </div>
      </ContentPanel>

      {bundle ? (
        <ContentPanel>
          <h2 style={{ margin: '0 0 8px', fontSize: 16 }}>Care-context FHIR bundle</h2>
          <pre style={{ margin: 0, maxHeight: 320, overflow: 'auto', fontSize: 12 }}>{bundle}</pre>
        </ContentPanel>
      ) : null}

      <ContentPanel>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
          <h2 style={{ margin: 0, fontSize: 16 }}>ABDM production onboarding (HFR / HIP)</h2>
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            {onboardingStatus ? `onboarding ready: ${Boolean(onboardingStatus.onboardingReady) ? 'yes' : 'no'} · endpoint: ${String(onboardingStatus.onboardingEndpoint ?? 'sandbox')}` : 'status unavailable'}
          </span>
        </div>
        <Can anyOf="abdm:manage:onboarding">
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
            <div style={{ width: 240 }}>
              <Input label="Facility name" value={onboardingForm.facilityName} onChange={(e) => setOnboardingForm({ ...onboardingForm, facilityName: e.target.value })} />
            </div>
            <div style={{ width: 180 }}>
              <Input label="HIP ID (optional)" value={onboardingForm.hipId} onChange={(e) => setOnboardingForm({ ...onboardingForm, hipId: e.target.value })} />
            </div>
            <div style={{ flex: 1, minWidth: 200 }}>
              <Input label="Notes" value={onboardingForm.notes} onChange={(e) => setOnboardingForm({ ...onboardingForm, notes: e.target.value })} />
            </div>
            <Button loading={busy === 'onboarding-create'} disabled={!onboardingForm.facilityName.trim()} onClick={() => void createOnboarding()}>
              Create onboarding draft
            </Button>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Facility</TableHead>
              <TableHead>HFR facility ID</TableHead>
              <TableHead>HIP ID</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Mode</TableHead>
              <TableHead>Registration</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {onboarding.length === 0 ? (
              <TableRow>
                <TableCell>No onboarding records yet.</TableCell>
              </TableRow>
            ) : (
              onboarding.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.facilityName ?? '')}</TableCell>
                  <TableCell>{String(row.hfrFacilityId ?? '-')}</TableCell>
                  <TableCell>{String(row.hipId ?? '-')}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>{String(row.mode ?? '')}</TableCell>
                  <TableCell>{String(row.registrationNo ?? '-')}</TableCell>
                  <TableCell>
                    <Can anyOf="abdm:manage:onboarding">
                      {row.status !== 'REGISTERED' ? (
                        <Button size="sm" loading={busy === `onboarding-submit:${String(row.id)}`} onClick={() => void submitOnboarding(String(row.id))}>
                          Submit onboarding
                        </Button>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Care-context linking</h2>
        <Can anyOf="abdm:write:abdm">
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 12 }}>
            <div style={{ width: 280 }}>
              <PatientPicker apiFetch={apiFetch} label={t('Patient')} value={carePatient} onSelect={(p) => void selectCarePatient(p)} onClear={() => void selectCarePatient(null)} />
            </div>
            <div style={{ width: 220 }}>
              <Select label="Encounter" value={careForm.encounterId} onChange={(e) => setCareForm({ ...careForm, encounterId: e.target.value })}>
                <option value="">No encounter linked</option>
                {careEncounters.map((enc) => (
                  <option key={enc.id} value={enc.id}>
                    {enc.label}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 150 }}>
              <Select label="Link type" value={careForm.linkType} onChange={(e) => setCareForm({ ...careForm, linkType: e.target.value })}>
                {['OPD', 'IPD', 'ED', 'LAB', 'DIAGNOSTIC', 'DISCHARGE', 'TELEMEDICINE', 'WELLNESS'].map((type) => (
                  <option key={type} value={type}>
                    {type}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 220 }}>
              <Input label="Display label" value={careForm.display} onChange={(e) => setCareForm({ ...careForm, display: e.target.value })} />
            </div>
            <Button loading={busy === 'care-link'} disabled={!carePatient} onClick={() => void linkCareContext()}>
              Link care context
            </Button>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Care context ID</TableHead>
              <TableHead>Patient</TableHead>
              <TableHead>Display</TableHead>
              <TableHead>Type</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Mode</TableHead>
              <TableHead>Linked</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {careLinks.length === 0 ? (
              <TableRow>
                <TableCell>No care contexts linked yet.</TableCell>
              </TableRow>
            ) : (
              careLinks.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.careContextId ?? '')}</TableCell>
                  <TableCell>{String(row.patientId ?? '').slice(0, 8)}</TableCell>
                  <TableCell>{String(row.display ?? '')}</TableCell>
                  <TableCell>{String(row.linkType ?? '')}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>{String(row.mode ?? '')}</TableCell>
                  <TableCell>{row.linkedAt ? new Date(String(row.linkedAt)).toLocaleString() : '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="abdm:write:abdm">
                      {row.status === 'LINKED' ? (
                        <Button size="sm" variant="outline" loading={busy === `care-unlink:${String(row.id)}`} onClick={() => void unlinkCareContext(String(row.id))}>
                          Unlink
                        </Button>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Consent exchange connector log</h2>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>When</TableHead>
              <TableHead>Direction</TableHead>
              <TableHead>Action</TableHead>
              <TableHead>Consent</TableHead>
              <TableHead>Mode</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>HTTP</TableHead>
              <TableHead>Detail</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {exchanges.length === 0 ? (
              <TableRow>
                <TableCell>No consent exchange records yet.</TableCell>
              </TableRow>
            ) : (
              exchanges.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{row.occurredAt ? new Date(String(row.occurredAt)).toLocaleString() : '-'}</TableCell>
                  <TableCell>{String(row.direction ?? '')}</TableCell>
                  <TableCell>{String(row.action ?? '')}</TableCell>
                  <TableCell>{row.artefactId ? String(row.artefactId).slice(0, 8) : '-'}</TableCell>
                  <TableCell>{String(row.mode ?? '')}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>{row.httpStatus != null ? String(row.httpStatus) : '-'}</TableCell>
                  <TableCell>{String(row.responseDetail ?? '-')}</TableCell>
                  <TableCell>
                    <Can anyOf="abdm:write:abdm">
                      {row.status === 'FAILED' ? (
                        <Button size="sm" variant="outline" loading={busy === `exchange-retry:${String(row.id)}`} onClick={() => void retryExchange(String(row.id))}>
                          Retry
                        </Button>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>HIU push log</h2>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Consent')}</TableHead>
              <TableHead>{t('Target')}</TableHead>
              <TableHead>HTTP</TableHead>
              <TableHead>Accepted</TableHead>
              <TableHead>{t('Detail')}</TableHead>
              <TableHead>{t('When')}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {pushes.length === 0 ? (
              <TableRow>
                <TableCell colSpan={6}>No pushes yet.</TableCell>
              </TableRow>
            ) : (
              pushes.map((push) => (
                <TableRow key={push.id}>
                  <TableCell>{push.consentId.slice(0, 8)}</TableCell>
                  <TableCell>{push.targetUrl}</TableCell>
                  <TableCell>{push.httpStatus ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant={push.ok ? 'success' : 'critical'} size="sm">
                      {push.ok ? 'YES' : 'NO'}
                    </Badge>
                  </TableCell>
                  <TableCell>{push.detail ?? '-'}</TableCell>
                  <TableCell>{formatDateTime(push.createdAt)}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}
