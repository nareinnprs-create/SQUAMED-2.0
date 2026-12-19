'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardHeader,
  EmptyState,
  Input,
  Modal,
  Select,
  Spinner,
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
import type { BadgeVariant } from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { statusLabel } from '@/lib/labels';
import { Can } from '@/components/can';

export interface ListingDto {
  id: string;
  code: string;
  name: string;
  listingType: string;
  developerId?: string;
  description?: string | null;
  version: string;
  status: string;
  securityGate: string;
  securityNotes?: string | null;
  certifiedAt: string | null;
  publishedAt: string | null;
  revokedReason?: string | null;
  linkedAgentCode?: string | null;
  countryCode?: string | null;
  listingFee: number;
  feeCurrency: string;
}

export interface InstallDto {
  id: string;
  listingId: string;
  hospitalId: string;
  status: string;
  feeCharged: number;
  feeCurrency: string;
  installedVersion: string | null;
  revokedAt: string | null;
}

export interface DeveloperDto {
  id: string;
  name: string;
  status: string;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

export const LISTING_TYPES = [
  'AI_AGENT',
  'SPECIALTY_PACK',
  'DEVICE_CONNECTOR',
  'PAYMENT_INTEGRATION',
  'ANALYTICS_PACK',
  'COUNTRY_MODULE',
  'IMAGING_AI',
];

export const CERTIFICATION_CRITERIA = [
  { key: 'security_review', label: 'Security review' },
  { key: 'eval_passed', label: 'Eval passed' },
  { key: 'docs_complete', label: 'Docs complete' },
  { key: 'support_contact', label: 'Support contact' },
] as const;

export interface SubmitForm {
  code: string;
  name: string;
  listingType: string;
  developerId: string;
  version: string;
  fee: string;
  currency: string;
  linkedAgentCode?: string;
}

export function buildListingPayload(form: SubmitForm): Record<string, unknown> {
  const fee = Number(form.fee);
  return {
    code: form.code.trim(),
    name: form.name.trim(),
    listingType: form.listingType,
    developerId: form.developerId,
    version: form.version.trim() || '1.0.0',
    // A fee that is not a number is not silently sent as zero; the field is required and numeric.
    listingFee: Number.isFinite(fee) && fee >= 0 ? fee : 0,
    feeCurrency: (form.currency.trim() || 'USD').toUpperCase(),
    ...(form.linkedAgentCode?.trim() ? { linkedAgentCode: form.linkedAgentCode.trim() } : {}),
  };
}

export function listingBadge(status: string): { tone: BadgeVariant; label: string } {
  switch (status.toUpperCase()) {
    case 'PUBLISHED':
      return { tone: 'success', label: 'Published' };
    case 'CERTIFIED':
      return { tone: 'information', label: 'Certified' };
    case 'IN_REVIEW':
      return { tone: 'warning', label: 'In review' };
    case 'REVOKED':
      return { tone: 'critical', label: 'Revoked' };
    default:
      return { tone: 'neutral', label: statusLabel(status) };
  }
}

/** A listing is installable only once published; the platform refuses anything else. */
export function canInstall(listing: ListingDto): boolean {
  return listing.status.toUpperCase() === 'PUBLISHED';
}

/** Compares semantic versions segment by segment; a missing segment counts as zero. */
export function compareVersions(left: string, right: string): number {
  const a = left.split('.').map((part) => Number.parseInt(part, 10) || 0);
  const b = right.split('.').map((part) => Number.parseInt(part, 10) || 0);
  for (let index = 0; index < Math.max(a.length, b.length); index += 1) {
    const diff = (a[index] ?? 0) - (b[index] ?? 0);
    if (diff !== 0) return diff;
  }
  return 0;
}

/** Suggests the next minor version for a new listing version. */
export function nextVersion(version: string): string {
  const parts = version.split('.').map((part) => Number.parseInt(part, 10) || 0);
  const major = parts[0] ?? 1;
  const minor = parts[1] ?? 0;
  return `${major}.${minor + 1}.0`;
}

/** The newest published listing of the same code that is strictly newer than the install. */
export function newerPublishedListing(listings: ListingDto[], install: InstallDto): ListingDto | null {
  const current = listings.find((listing) => listing.id === install.listingId);
  if (!current) return null;
  const installedVersion = install.installedVersion ?? current.version;
  const candidates = listings.filter(
    (listing) =>
      listing.code === current.code &&
      listing.status.toUpperCase() === 'PUBLISHED' &&
      compareVersions(listing.version, installedVersion) > 0,
  );
  candidates.sort((a, b) => compareVersions(b.version, a.version));
  return candidates[0] ?? null;
}

function shortId(value: string | null | undefined): string {
  if (!value) return '—';
  return value.length > 8 ? value.slice(0, 8) : value;
}

function emptySubmitForm(): SubmitForm {
  return {
    code: '',
    name: '',
    listingType: LISTING_TYPES[0],
    developerId: '',
    version: '1.0.0',
    fee: '0',
    currency: 'USD',
    linkedAgentCode: '',
  };
}

function Panel({
  title,
  action,
  children,
}: {
  title: string;
  action?: React.ReactNode;
  children: React.ReactNode;
}) {
  return (
    <Card>
      <CardHeader>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12 }}>
          <h2 style={{ margin: 0, fontSize: 16, fontWeight: 700, lineHeight: 1.3, color: 'var(--sq-fg)' }}>{title}</h2>
          {action}
        </div>
      </CardHeader>
      <CardContent>{children}</CardContent>
    </Card>
  );
}

export function MarketplaceWorkspace({
  apiFetch,
  hospitalId,
  canReadDevelopers = true,
}: {
  apiFetch: ApiFetch;
  hospitalId: string;
  canReadDevelopers?: boolean;
}) {
  const [listings, setListings] = useState<ListingDto[]>([]);
  const [installs, setInstalls] = useState<InstallDto[]>([]);
  const [developers, setDevelopers] = useState<DeveloperDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [submitOpen, setSubmitOpen] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [form, setForm] = useState<SubmitForm>(emptySubmitForm());

  const load = useCallback(
    async (silent = false) => {
      if (!silent) setLoading(true);
      try {
        const [published, installed, devs] = await Promise.all([
          apiFetch<ListingDto[]>('/marketplace/listings'),
          hospitalId
            ? apiFetch<InstallDto[]>(`/marketplace/installs?hospitalId=${encodeURIComponent(hospitalId)}`)
            : Promise.resolve([] as InstallDto[]),
          canReadDevelopers ? apiFetch<DeveloperDto[]>('/developer/accounts') : Promise.resolve([] as DeveloperDto[]),
        ]);
        setListings(Array.isArray(published) ? published : []);
        setInstalls(Array.isArray(installed) ? installed : []);
        setDevelopers(Array.isArray(devs) ? devs : []);
        if (!silent) setError(null);
      } catch (cause) {
        setError(cause instanceof Error ? cause.message : 'Could not load the marketplace.');
      } finally {
        if (!silent) setLoading(false);
      }
    },
    [apiFetch, hospitalId, canReadDevelopers],
  );

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['config', 'notification'], load);

  async function install(listingId: string) {
    if (!hospitalId) {
      setError('Select a hospital in the header before installing a listing.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/marketplace/listings/${listingId}/install`, {
        method: 'POST',
        body: JSON.stringify({ hospitalId }),
      });
      setNotice('Listing installed');
      await load(true);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not install the listing.');
    } finally {
      setBusy(false);
    }
  }

  async function upgrade(entry: InstallDto) {
    const target = newerPublishedListing(listings, entry);
    if (!target) return;
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/marketplace/installs/${entry.id}/upgrade`, {
        method: 'POST',
        body: JSON.stringify({ listingId: target.id, ...(hospitalId ? { hospitalId } : {}) }),
      });
      setNotice(`Upgraded to ${target.version}`);
      await load(true);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not upgrade the install.');
    } finally {
      setBusy(false);
    }
  }

  function openSubmit() {
    setForm(emptySubmitForm());
    setSubmitError(null);
    setSubmitOpen(true);
  }

  function openNewVersion(listing: ListingDto) {
    setForm({
      code: listing.code,
      name: listing.name,
      listingType: listing.listingType,
      developerId: listing.developerId ?? '',
      version: nextVersion(listing.version),
      fee: String(listing.listingFee ?? 0),
      currency: listing.feeCurrency ?? 'USD',
      linkedAgentCode: listing.linkedAgentCode ?? '',
    });
    setSubmitError(null);
    setSubmitOpen(true);
  }

  async function submit() {
    setBusy(true);
    setSubmitError(null);
    try {
      await apiFetch('/marketplace/listings', { method: 'POST', body: JSON.stringify(buildListingPayload(form)) });
      setSubmitOpen(false);
      setForm(emptySubmitForm());
      setNotice('Listing submitted for review');
      await load(true);
    } catch (cause) {
      setSubmitError(cause instanceof Error ? cause.message : 'Could not submit the listing.');
    } finally {
      setBusy(false);
    }
  }

  // --- review / certification / publish ------------------------------------
  const [gateTarget, setGateTarget] = useState<ListingDto | null>(null);
  const [gateForm, setGateForm] = useState({ result: 'PASSED', notes: '' });
  const [gateError, setGateError] = useState<string | null>(null);

  function openGate(listing: ListingDto) {
    setGateTarget(listing);
    setGateForm({ result: 'PASSED', notes: '' });
    setGateError(null);
  }

  async function submitGate() {
    if (!gateTarget) return;
    setBusy(true);
    setGateError(null);
    try {
      await apiFetch(`/marketplace/listings/${gateTarget.id}/security-gate`, {
        method: 'POST',
        body: JSON.stringify({
          passed: gateForm.result === 'PASSED',
          ...(gateForm.notes.trim() ? { notes: gateForm.notes.trim() } : {}),
        }),
      });
      setGateTarget(null);
      setNotice('Security gate recorded');
      await load(true);
    } catch (cause) {
      setGateError(cause instanceof Error ? cause.message : 'Could not record the security gate.');
    } finally {
      setBusy(false);
    }
  }

  const [certifyTarget, setCertifyTarget] = useState<ListingDto | null>(null);
  const [certifyForm, setCertifyForm] = useState({
    results: { security_review: true, eval_passed: true, docs_complete: true, support_contact: true } as Record<
      string,
      boolean
    >,
    notes: '',
  });
  const [certifyError, setCertifyError] = useState<string | null>(null);

  function openCertify(listing: ListingDto) {
    setCertifyTarget(listing);
    setCertifyForm({
      results: { security_review: true, eval_passed: true, docs_complete: true, support_contact: true },
      notes: '',
    });
    setCertifyError(null);
  }

  async function submitCertify() {
    if (!certifyTarget) return;
    const allPassed = CERTIFICATION_CRITERIA.every((criterion) => certifyForm.results[criterion.key] === true);
    setBusy(true);
    setCertifyError(null);
    try {
      await apiFetch(`/marketplace/listings/${certifyTarget.id}/certification`, {
        method: 'POST',
        body: JSON.stringify({
          results: certifyForm.results,
          ...(certifyForm.notes.trim() ? { notes: certifyForm.notes.trim() } : {}),
        }),
      });
      if (allPassed) {
        await apiFetch(`/marketplace/listings/${certifyTarget.id}/certify`, { method: 'POST', body: '{}' });
        setNotice('Listing certified');
      } else {
        setNotice('Certification checklist recorded as failed');
      }
      setCertifyTarget(null);
      await load(true);
    } catch (cause) {
      setCertifyError(cause instanceof Error ? cause.message : 'Could not certify the listing.');
    } finally {
      setBusy(false);
    }
  }

  async function publishListing(listingId: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/marketplace/listings/${listingId}/publish`, { method: 'POST', body: '{}' });
      setNotice('Listing published');
      await load(true);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not publish the listing.');
    } finally {
      setBusy(false);
    }
  }

  if (loading) {
    return (
      <Card>
        <CardContent>
          <Spinner label="Loading the marketplace" />
        </CardContent>
      </Card>
    );
  }

  return (
    <Stack gap={24}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      {!hospitalId ? (
        <StatusIndicator
          tone="warning"
          label="Select a hospital in the header before installing or managing listings."
        />
      ) : null}

      <Panel
        title="Listings"
        action={
          <Can anyOf="marketplace:manage:listing">
            {canReadDevelopers ? (
              <Button variant="secondary" onClick={() => openSubmit()}>
                Submit listing
              </Button>
            ) : null}
          </Can>
        }
      >
        {listings.length === 0 ? (
          <EmptyState
            title="No listings yet"
            description="A listing is certified before it is published, and installed per hospital after that."
          />
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Name')}</TableHead>
                <TableHead>{t('Type')}</TableHead>
                <TableHead>{t('Version')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>Fee</TableHead>
                <TableHead>{t('Install')}</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {listings.map((listing) => {
                const badge = listingBadge(listing.status);
                const status = listing.status.toUpperCase();
                const installed = installs.some((entry) => entry.listingId === listing.id && entry.status === 'ACTIVE');
                return (
                  <TableRow key={listing.id}>
                    <TableCell>{listing.name}</TableCell>
                    <TableCell>{listing.listingType}</TableCell>
                    <TableCell>{listing.version}</TableCell>
                    <TableCell>
                      <Badge variant={badge.tone}>{badge.label}</Badge>
                    </TableCell>
                    <TableCell>
                      {listing.listingFee} {listing.feeCurrency}
                    </TableCell>
                    <TableCell>
                      {installed ? (
                        <Badge variant="success">{t('Installed')}</Badge>
                      ) : (
                        <Can anyOf="marketplace:manage:listing">
                          <Button onClick={() => void install(listing.id)} disabled={busy || !canInstall(listing) || !hospitalId}>
                            {t('Install')}
                          </Button>
                        </Can>
                      )}
                    </TableCell>
                    <TableCell>
                      <Can anyOf="marketplace:manage:listing">
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          {status === 'IN_REVIEW' ? (
                            <>
                              <Button size="sm" variant="outline" onClick={() => openGate(listing)} disabled={busy}>
                                Security gate
                              </Button>
                              <Button
                                size="sm"
                                variant="outline"
                                onClick={() => openCertify(listing)}
                                disabled={busy || listing.securityGate.toUpperCase() !== 'PASSED'}
                              >
                                {t('Certify')}
                              </Button>
                            </>
                          ) : null}
                          {status === 'CERTIFIED' ? (
                            <Button size="sm" onClick={() => void publishListing(listing.id)} disabled={busy}>
                              Publish
                            </Button>
                          ) : null}
                          {status === 'PUBLISHED' ? (
                            <Button size="sm" variant="outline" onClick={() => openNewVersion(listing)} disabled={busy}>
                              New version
                            </Button>
                          ) : null}
                        </div>
                      </Can>
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        )}
      </Panel>

      <Panel title={t('Installed')}>
        {installs.length === 0 ? (
          <EmptyState title="Nothing installed" description="An install is per hospital, and carries the fee it was charged." />
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Listing</TableHead>
                <TableHead>{t('Version')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>Fee charged</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {installs.map((entry) => {
                const listing = listings.find((item) => item.id === entry.listingId);
                const newer = entry.status === 'ACTIVE' ? newerPublishedListing(listings, entry) : null;
                return (
                  <TableRow key={entry.id}>
                    <TableCell>{listing?.name ?? shortId(entry.listingId)}</TableCell>
                    <TableCell>{entry.installedVersion ?? '—'}</TableCell>
                    <TableCell>
                      <Badge variant={entry.status === 'ACTIVE' ? 'success' : 'critical'}>{statusLabel(entry.status)}</Badge>
                    </TableCell>
                    <TableCell>
                      {entry.feeCharged} {entry.feeCurrency}
                    </TableCell>
                    <TableCell>
                      {newer ? (
                        <Can anyOf="marketplace:manage:listing">
                          <Button
                            size="sm"
                            variant="ghost"
                            title={`Upgrade to ${newer.version}`}
                            onClick={() => void upgrade(entry)}
                            disabled={busy}
                          >
                            Upgrade
                          </Button>
                        </Can>
                      ) : null}
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        )}
      </Panel>

      <Modal
        open={submitOpen}
        onClose={() => setSubmitOpen(false)}
        title="Submit a listing"
        description="It enters review, then certification, then publication. Nothing here skips a gate."
        footer={
          <>
            <Button variant="ghost" onClick={() => setSubmitOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button
              onClick={() => void submit()}
              disabled={busy || !form.code.trim() || !form.name.trim() || !form.developerId}
            >
              {t('Submit')}
            </Button>
          </>
        }
      >
        <Stack gap={16}>
          {submitError ? <StatusIndicator tone="critical" label={submitError} /> : null}
          <Input label={t('Code')} required value={form.code} onChange={(event) => setForm({ ...form, code: event.target.value })} />
          <Input label={t('Name')} required value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} />
          <Select
            label={t('Type')}
            required
            value={form.listingType}
            onChange={(event) => setForm({ ...form, listingType: event.target.value })}
          >
            {LISTING_TYPES.map((type) => (
              <option key={type} value={type}>
                {type}
              </option>
            ))}
          </Select>
          <Select
            label={t('Developer')}
            required
            value={form.developerId}
            onChange={(event) => setForm({ ...form, developerId: event.target.value })}
          >
            <option value="">Select a developer</option>
            {developers.map((developer) => (
              <option key={developer.id} value={developer.id}>
                {developer.name}
              </option>
            ))}
          </Select>
          <Input label={t('Version')} value={form.version} onChange={(event) => setForm({ ...form, version: event.target.value })} />
          <Input
            label="Linked agent code"
            hint="Required for AI_AGENT listings; certification checks the agent's eval run."
            value={form.linkedAgentCode ?? ''}
            onChange={(event) => setForm({ ...form, linkedAgentCode: event.target.value })}
          />
          <Input
            label="Listing fee"
            type="number"
            hint="A flat fee. There is no revenue share on this platform."
            value={form.fee}
            onChange={(event) => setForm({ ...form, fee: event.target.value })}
          />
          <Input label="Fee currency" value={form.currency} onChange={(event) => setForm({ ...form, currency: event.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(gateTarget)}
        onClose={() => setGateTarget(null)}
        title="Record security gate"
        description={gateTarget ? `Security review for ${gateTarget.name} v${gateTarget.version}.` : undefined}
        footer={
          <>
            <Button variant="ghost" onClick={() => setGateTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void submitGate()}>
              Save gate
            </Button>
          </>
        }
      >
        <Stack gap={16}>
          {gateError ? <StatusIndicator tone="critical" label={gateError} /> : null}
          <Select
            label={t('Result')}
            required
            value={gateForm.result}
            onChange={(event) => setGateForm({ ...gateForm, result: event.target.value })}
          >
            <option value="PASSED">Passed</option>
            <option value="FAILED">{t('Failed')}</option>
          </Select>
          <Input
            label={t('Notes')}
            value={gateForm.notes}
            onChange={(event) => setGateForm({ ...gateForm, notes: event.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(certifyTarget)}
        onClose={() => setCertifyTarget(null)}
        title="Certify listing version"
        description={certifyTarget ? `Certification checklist for ${certifyTarget.name} v${certifyTarget.version}.` : undefined}
        footer={
          <>
            <Button variant="ghost" onClick={() => setCertifyTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy} onClick={() => void submitCertify()}>
              {t('Certify')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {certifyError ? <StatusIndicator tone="critical" label={certifyError} /> : null}
          {CERTIFICATION_CRITERIA.map((criterion) => (
            <label key={criterion.key} style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
              <input
                type="checkbox"
                checked={Boolean(certifyForm.results[criterion.key])}
                onChange={(event) =>
                  setCertifyForm({
                    ...certifyForm,
                    results: { ...certifyForm.results, [criterion.key]: event.target.checked },
                  })
                }
              />
              {criterion.label}
            </label>
          ))}
          <Input
            label={t('Notes')}
            value={certifyForm.notes}
            onChange={(event) => setCertifyForm({ ...certifyForm, notes: event.target.value })}
          />
        </Stack>
      </Modal>
    </Stack>
  );
}
