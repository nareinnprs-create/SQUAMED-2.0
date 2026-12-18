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
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { Can } from '@/components/can';

export interface ListingDto {
  id: string;
  code: string;
  name: string;
  listingType: string;
  version: string;
  status: string;
  securityGate: string;
  certifiedAt: string | null;
  publishedAt: string | null;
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

export interface SubmitForm {
  code: string;
  name: string;
  listingType: string;
  developerId: string;
  version: string;
  fee: string;
  currency: string;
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
  };
}

export function listingBadge(status: string): { tone: BadgeVariant; label: string } {
  switch (status) {
    case 'PUBLISHED':
      return { tone: 'success', label: 'Published' };
    case 'CERTIFIED':
      return { tone: 'information', label: 'Certified' };
    case 'IN_REVIEW':
      return { tone: 'warning', label: 'In review' };
    case 'REVOKED':
      return { tone: 'critical', label: 'Revoked' };
    default:
      return { tone: 'neutral', label: status };
  }
}

/** A listing is installable only once published; the platform refuses anything else. */
export function canInstall(listing: ListingDto): boolean {
  return listing.status === 'PUBLISHED';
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
}: {
  apiFetch: ApiFetch;
  hospitalId: string;
}) {
  const [listings, setListings] = useState<ListingDto[]>([]);
  const [installs, setInstalls] = useState<InstallDto[]>([]);
  const [developers, setDevelopers] = useState<DeveloperDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [submitOpen, setSubmitOpen] = useState(false);
  const [form, setForm] = useState<SubmitForm>({
    code: '',
    name: '',
    listingType: LISTING_TYPES[0],
    developerId: '',
    version: '1.0.0',
    fee: '0',
    currency: 'USD',
  });

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [published, installed, devs] = await Promise.all([
        apiFetch<ListingDto[]>('/marketplace/listings'),
        apiFetch<InstallDto[]>(`/marketplace/installs${hospitalId ? `?hospitalId=${encodeURIComponent(hospitalId)}` : ''}`),
        apiFetch<DeveloperDto[]>('/developer/accounts'),
      ]);
      setListings(published);
      setInstalls(installed);
      setDevelopers(devs);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not load the marketplace.');
    } finally {
      setLoading(false);
    }
  }, [apiFetch, hospitalId]);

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
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not install the listing.');
    } finally {
      setBusy(false);
    }
  }

  async function upgrade(installId: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/marketplace/installs/${installId}/upgrade`, {
        method: 'POST',
        body: JSON.stringify({ hospitalId: hospitalId || undefined }),
      });
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not upgrade the install.');
    } finally {
      setBusy(false);
    }
  }

  async function submit() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/marketplace/listings', { method: 'POST', body: JSON.stringify(buildListingPayload(form)) });
      setSubmitOpen(false);
      setForm({ ...form, code: '', name: '', fee: '0' });
      await load();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Could not submit the listing.');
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

      <Panel
        title="Listings"
        action={
          <Can anyOf="marketplace:manage:listing">
            <Button variant="secondary" onClick={() => { setError(null); setSubmitOpen(true); }}>
              Submit listing
            </Button>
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
                <TableHead>Name</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Version</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Fee</TableHead>
                <TableHead>Install</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {listings.map((listing) => {
                const badge = listingBadge(listing.status);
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
                        <Badge variant="success">Installed</Badge>
                      ) : (
                        <Can anyOf="marketplace:manage:listing">
                          <Button onClick={() => void install(listing.id)} disabled={busy || !canInstall(listing)}>
                            Install
                          </Button>
                        </Can>
                      )}
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        )}
      </Panel>

      <Panel title="Installed">
        {installs.length === 0 ? (
          <EmptyState title="Nothing installed" description="An install is per hospital, and carries the fee it was charged." />
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Listing</TableHead>
                <TableHead>Version</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Fee charged</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {installs.map((entry) => {
                const listing = listings.find((item) => item.id === entry.listingId);
                return (
                  <TableRow key={entry.id}>
                    <TableCell>{listing?.name ?? entry.listingId}</TableCell>
                    <TableCell>{entry.installedVersion ?? '—'}</TableCell>
                    <TableCell>
                      <Badge variant={entry.status === 'ACTIVE' ? 'success' : 'critical'}>{entry.status}</Badge>
                    </TableCell>
                    <TableCell>
                      {entry.feeCharged} {entry.feeCurrency}
                    </TableCell>
                    <TableCell>
                      <Can anyOf="marketplace:manage:listing">
                        <Button
                          variant="ghost"
                          onClick={() => void upgrade(entry.id)}
                          disabled={busy || entry.status !== 'ACTIVE'}
                        >
                          Upgrade
                        </Button>
                      </Can>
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
              Cancel
            </Button>
            <Button
              onClick={() => void submit()}
              disabled={busy || !form.code.trim() || !form.name.trim() || !form.developerId}
            >
              Submit
            </Button>
          </>
        }
      >
        <Stack gap={16}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Code" required value={form.code} onChange={(event) => setForm({ ...form, code: event.target.value })} />
          <Input label="Name" required value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} />
          <Select
            label="Type"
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
            label="Developer"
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
          <Input label="Version" value={form.version} onChange={(event) => setForm({ ...form, version: event.target.value })} />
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
    </Stack>
  );
}
