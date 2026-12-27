'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Field,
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
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  Textarea,
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { useOptionalAuth } from '@squamed/auth';
import { Can } from '@/components/can';
import { EntityPicker } from '@/components/ux/entity-picker';
import type { PickerOption } from '@/components/pickers/types';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface Donor {
  id: string;
  donorCode: string;
  name: string;
  phone?: string | null;
  bloodGroup: string;
  rhFactor: string;
  dateOfBirth?: string | null;
  gender?: string | null;
  lastDonationDate?: string | null;
  status: string;
  notes?: string | null;
}

interface Donation {
  id: string;
  donorId?: string | null;
  donationNumber: string;
  bloodGroup: string;
  componentType: string;
  collectionDate: string;
  expiryDate: string;
  status: string;
  screeningResults?: string | null;
  notes?: string | null;
}

interface ComponentUnit {
  id: string;
  donationId: string;
  unitNumber: string;
  componentType: string;
  bloodGroup: string;
  rhFactor: string;
  expiryDate: string;
  status: string;
  storageLocation?: string | null;
  notes?: string | null;
}

interface CrossmatchRequest {
  id: string;
  patientId: string;
  encounterId?: string | null;
  componentUnitId?: string | null;
  requestedBy?: string | null;
  urgency: string;
  status: string;
  crossmatchResult: string;
  requestedAt: string;
  issuedAt?: string | null;
  notes?: string | null;
}

interface TransfusionReaction {
  id: string;
  patientId: string;
  componentUnitId?: string | null;
  reactionType: string;
  severity: string;
  symptoms?: string | null;
  actionTaken?: string | null;
  reportedAt: string;
  status: string;
  notes?: string | null;
}

interface TransfusionSummary {
  donorsActive: number;
  availableUnits: number;
  pendingCrossmatch: number;
  reactionsOpen: number;
  expiringWithin7Days: number;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type TabKey = 'donors' | 'donations' | 'components' | 'crossmatch' | 'reactions';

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

const BLOOD_GROUPS = ['A', 'B', 'AB', 'O'];
const RH_FACTORS = ['POSITIVE', 'NEGATIVE'];
const COMPONENT_TYPES = ['WHOLE_BLOOD', 'PRBC', 'FFP', 'PLATELETS', 'CRYO'];
const DONOR_STATUSES = ['ACTIVE', 'DEFERRED', 'INACTIVE'];
const DONATION_STATUSES = ['COLLECTED', 'TESTED', 'QUARANTINED', 'DISCARDED'];
const COMPONENT_EDIT_STATUSES = ['AVAILABLE', 'RESERVED', 'EXPIRED', 'DISCARDED'];
const URGENCIES = ['ROUTINE', 'URGENT', 'EMERGENCY'];
const CROSSMATCH_RESULTS = ['PENDING', 'COMPATIBLE', 'INCOMPATIBLE'];
const REACTION_TYPES = ['FEBRILE', 'ALLERGIC', 'HEMOLYTIC', 'TACO', 'TRALI', 'OTHER'];
const SEVERITIES = ['MILD', 'MODERATE', 'SEVERE'];
const REACTION_STATUSES = ['OPEN', 'REVIEWED', 'CLOSED'];

function hasPermission(permissions: string[], required: string): boolean {
  if (permissions.length === 0) return true;
  const requiredParts = required.split(':');
  return permissions.some((granted) => {
    if (granted === required) return true;
    const grantedParts = granted.split(':');
    if (grantedParts.length < 2 || requiredParts.length < 2) return false;
    if (grantedParts[0] !== '*' && grantedParts[0] !== requiredParts[0]) return false;
    if (grantedParts[1] !== '*' && grantedParts[1] !== requiredParts[1]) return false;
    if (
      grantedParts.length > 2 &&
      requiredParts.length > 2 &&
      grantedParts[2] !== '*' &&
      grantedParts[2] !== requiredParts[2]
    ) {
      return false;
    }
    return true;
  });
}

function statusTone(status: string): BadgeVariant {
  switch (status) {
    case 'ACTIVE':
    case 'AVAILABLE':
    case 'ISSUED':
    case 'MATCHED':
    case 'CLOSED':
      return 'success';
    case 'DEFERRED':
    case 'QUARANTINED':
    case 'RESERVED':
    case 'URGENT':
    case 'EMERGENCY':
    case 'REVIEWED':
      return 'warning';
    case 'INACTIVE':
    case 'DISCARDED':
    case 'EXPIRED':
    case 'CANCELLED':
    case 'SEVERE':
      return 'critical';
    default:
      return 'neutral';
  }
}

function isoDatePlusDays(days: number): string {
  const d = new Date();
  d.setDate(d.getDate() + days);
  const pad = (v: number) => String(v).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

const emptyDonorForm = {
  name: '',
  phone: '',
  bloodGroup: 'A',
  rhFactor: 'POSITIVE',
  gender: '',
  dateOfBirth: '',
  notes: '',
};

const emptyDonationForm = {
  donorId: '',
  componentType: 'WHOLE_BLOOD',
  bloodGroup: 'A',
  collectionDate: isoDatePlusDays(0),
  expiryDate: isoDatePlusDays(35),
  screeningResults: '',
  notes: '',
};

const emptyComponentForm = {
  donationId: '',
  componentType: 'WHOLE_BLOOD',
  bloodGroup: 'A',
  rhFactor: 'POSITIVE',
  expiryDate: isoDatePlusDays(35),
  storageLocation: '',
  notes: '',
};

const emptyCrossmatchForm = {
  patientId: '',
  encounterId: '',
  componentUnitId: '',
  urgency: 'ROUTINE',
  notes: '',
};

const emptyReactionForm = {
  patientId: '',
  componentUnitId: '',
  reactionType: 'FEBRILE',
  severity: 'MILD',
  symptoms: '',
  actionTaken: '',
  notes: '',
};

export function TransfusionWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const auth = useOptionalAuth();
  const permissions = auth?.user?.permissions ?? [];
  const canWriteCase = hasPermission(permissions, 'transfusion:write:case');
  const canManageInventory = hasPermission(permissions, 'transfusion:manage:inventory');

  const [tab, setTab] = useState<TabKey>('donors');
  const [summary, setSummary] = useState<TransfusionSummary | null>(null);
  const [donors, setDonors] = useState<Donor[]>([]);
  const [donations, setDonations] = useState<Donation[]>([]);
  const [components, setComponents] = useState<ComponentUnit[]>([]);
  const [crossmatches, setCrossmatches] = useState<CrossmatchRequest[]>([]);
  const [reactions, setReactions] = useState<TransfusionReaction[]>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [donorModalOpen, setDonorModalOpen] = useState(false);
  const [donorForm, setDonorForm] = useState(emptyDonorForm);
  const [donationModalOpen, setDonationModalOpen] = useState(false);
  const [donationForm, setDonationForm] = useState(emptyDonationForm);
  const [componentModalOpen, setComponentModalOpen] = useState(false);
  const [componentForm, setComponentForm] = useState(emptyComponentForm);
  const [crossmatchModalOpen, setCrossmatchModalOpen] = useState(false);
  const [crossmatchForm, setCrossmatchForm] = useState(emptyCrossmatchForm);
  const [reactionModalOpen, setReactionModalOpen] = useState(false);
  const [reactionForm, setReactionForm] = useState(emptyReactionForm);

  const load = useCallback(async () => {
    try {
      const [s, d, dn, c, x, r] = await Promise.all([
        apiFetch<TransfusionSummary>('/transfusion/summary'),
        apiFetch<Donor[]>('/transfusion/donors'),
        apiFetch<Donation[]>('/transfusion/donations'),
        apiFetch<ComponentUnit[]>('/transfusion/components'),
        apiFetch<CrossmatchRequest[]>('/transfusion/crossmatch'),
        apiFetch<TransfusionReaction[]>('/transfusion/reactions'),
      ]);
      setSummary(s ?? null);
      setDonors(Array.isArray(d) ? d : []);
      setDonations(Array.isArray(dn) ? dn : []);
      setComponents(Array.isArray(c) ? c : []);
      setCrossmatches(Array.isArray(x) ? x : []);
      setReactions(Array.isArray(r) ? r : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load transfusion registry');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['transfusion'], load);

  async function run(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await action();
      setNotice(message);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Action failed');
    } finally {
      setBusy(false);
    }
  }

  const donorName = (id?: string | null) => (id ? donors.find((d) => d.id === id)?.name ?? id : '-');
  const unitLabel = (id?: string | null) => {
    if (!id) return '-';
    const unit = components.find((c) => c.id === id);
    return unit ? `${unit.unitNumber} (${unit.bloodGroup} ${unit.rhFactor})` : id;
  };
  const donationLabel = (id?: string | null) => (id ? donations.find((d) => d.id === id)?.donationNumber ?? id : '-');
  const availableComponents = components.filter((c) => c.status === 'AVAILABLE');

  function openDonorModal() {
    setDonorForm(emptyDonorForm);
    setDonorModalOpen(true);
  }

  function submitDonor() {
    const body = {
      name: donorForm.name.trim(),
      bloodGroup: donorForm.bloodGroup,
      rhFactor: donorForm.rhFactor,
      ...(donorForm.phone.trim() ? { phone: donorForm.phone.trim() } : {}),
      ...(donorForm.gender.trim() ? { gender: donorForm.gender.trim() } : {}),
      ...(donorForm.dateOfBirth ? { dateOfBirth: donorForm.dateOfBirth } : {}),
      ...(donorForm.notes.trim() ? { notes: donorForm.notes.trim() } : {}),
    };
    void run(async () => {
      await apiFetch('/transfusion/donors', { method: 'POST', body: JSON.stringify(body) });
      setDonorModalOpen(false);
    }, 'Donor registered');
  }

  function updateDonorStatus(id: string, status: string) {
    void run(
      () => apiFetch(`/transfusion/donors/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
      `Donor status updated to ${status}`,
    );
  }

  function openDonationModal() {
    setDonationForm({ ...emptyDonationForm, collectionDate: isoDatePlusDays(0), expiryDate: isoDatePlusDays(35) });
    setDonationModalOpen(true);
  }

  function submitDonation() {
    const body = {
      componentType: donationForm.componentType,
      bloodGroup: donationForm.bloodGroup,
      collectionDate: donationForm.collectionDate,
      expiryDate: donationForm.expiryDate,
      ...(donationForm.donorId ? { donorId: donationForm.donorId } : {}),
      ...(donationForm.screeningResults.trim() ? { screeningResults: donationForm.screeningResults.trim() } : {}),
      ...(donationForm.notes.trim() ? { notes: donationForm.notes.trim() } : {}),
    };
    void run(async () => {
      await apiFetch('/transfusion/donations', { method: 'POST', body: JSON.stringify(body) });
      setDonationModalOpen(false);
    }, 'Donation recorded');
  }

  function updateDonationStatus(id: string, status: string) {
    void run(
      () => apiFetch(`/transfusion/donations/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
      `Donation status updated to ${status}`,
    );
  }

  function openComponentModal() {
    setComponentForm({ ...emptyComponentForm, donationId: donations[0]?.id ?? '' });
    setComponentModalOpen(true);
  }

  function submitComponent() {
    const body = {
      donationId: componentForm.donationId,
      componentType: componentForm.componentType,
      bloodGroup: componentForm.bloodGroup,
      rhFactor: componentForm.rhFactor,
      expiryDate: componentForm.expiryDate,
      ...(componentForm.storageLocation.trim() ? { storageLocation: componentForm.storageLocation.trim() } : {}),
      ...(componentForm.notes.trim() ? { notes: componentForm.notes.trim() } : {}),
    };
    void run(async () => {
      await apiFetch('/transfusion/components', { method: 'POST', body: JSON.stringify(body) });
      setComponentModalOpen(false);
    }, 'Component unit added');
  }

  function updateComponentStatus(id: string, status: string) {
    void run(
      () => apiFetch(`/transfusion/components/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
      `Component status updated to ${status}`,
    );
  }

  function openCrossmatchModal() {
    setCrossmatchForm(emptyCrossmatchForm);
    setCrossmatchModalOpen(true);
  }

  function submitCrossmatch() {
    const body = {
      patientId: crossmatchForm.patientId.trim(),
      urgency: crossmatchForm.urgency,
      ...(crossmatchForm.encounterId.trim() ? { encounterId: crossmatchForm.encounterId.trim() } : {}),
      ...(crossmatchForm.componentUnitId ? { componentUnitId: crossmatchForm.componentUnitId } : {}),
      ...(crossmatchForm.notes.trim() ? { notes: crossmatchForm.notes.trim() } : {}),
    };
    void run(async () => {
      await apiFetch('/transfusion/crossmatch', { method: 'POST', body: JSON.stringify(body) });
      setCrossmatchModalOpen(false);
    }, 'Crossmatch requested');
  }

  function updateCrossmatchResult(id: string, crossmatchResult: string) {
    void run(
      () =>
        apiFetch(`/transfusion/crossmatch/${id}/result`, {
          method: 'PATCH',
          body: JSON.stringify({ crossmatchResult }),
        }),
      `Crossmatch result set to ${crossmatchResult}`,
    );
  }

  function issueCrossmatch(id: string) {
    void run(() => apiFetch(`/transfusion/crossmatch/${id}/issue`, { method: 'POST' }), 'Component issued');
  }

  function openReactionModal() {
    setReactionForm(emptyReactionForm);
    setReactionModalOpen(true);
  }

  function submitReaction() {
    const body = {
      patientId: reactionForm.patientId.trim(),
      reactionType: reactionForm.reactionType,
      severity: reactionForm.severity,
      ...(reactionForm.componentUnitId ? { componentUnitId: reactionForm.componentUnitId } : {}),
      ...(reactionForm.symptoms.trim() ? { symptoms: reactionForm.symptoms.trim() } : {}),
      ...(reactionForm.actionTaken.trim() ? { actionTaken: reactionForm.actionTaken.trim() } : {}),
      ...(reactionForm.notes.trim() ? { notes: reactionForm.notes.trim() } : {}),
    };
    void run(async () => {
      await apiFetch('/transfusion/reactions', { method: 'POST', body: JSON.stringify(body) });
      setReactionModalOpen(false);
    }, 'Transfusion reaction reported');
  }

  function updateReactionStatus(id: string, status: string) {
    void run(
      () => apiFetch(`/transfusion/reactions/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
      `Reaction status updated to ${status}`,
    );
  }

  const componentOptions = (
    <>
      <option value="">No component</option>
      {availableComponents.map((c) => (
        <option key={c.id} value={c.id}>
          {c.unitNumber} ({c.bloodGroup} {c.rhFactor})
        </option>
      ))}
    </>
  );

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Transfusion & Hemovigilance')}
        description="Donors, donations, component inventory, crossmatch and issue, and transfusion reaction surveillance."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 12 }}>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Active donors</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.donorsActive ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Available units</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.availableUnits ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Pending crossmatch</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.pendingCrossmatch ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Open reactions</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.reactionsOpen ?? 0}</div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Expiring in 7 days</div>
              <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.expiringWithin7Days ?? 0}</div>
            </div>
          </div>
        </ContentPanel>

        <Tabs value={tab} onValueChange={(v) => setTab(v as TabKey)}>
          <TabsList>
            <TabsTrigger value="donors">Donors</TabsTrigger>
            <TabsTrigger value="donations">Donations</TabsTrigger>
            <TabsTrigger value="components">Components</TabsTrigger>
            <TabsTrigger value="crossmatch">Crossmatch &amp; issue</TabsTrigger>
            <TabsTrigger value="reactions">Reactions</TabsTrigger>
          </TabsList>

          <TabsContent value="donors" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <Can anyOf="transfusion:write:case">
                  <Button size="sm" onClick={openDonorModal}>
                    New donor
                  </Button>
                </Can>
              </div>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Blood group</TableHead>
                      <TableHead>Rh</TableHead>
                      <TableHead>Phone</TableHead>
                      <TableHead>Last donation</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {donors.length === 0 ? (
                      <TableRow>
                        <TableCell>No donors registered yet.</TableCell>
                      </TableRow>
                    ) : (
                      donors.map((d) => (
                        <TableRow key={d.id}>
                          <TableCell style={{ fontWeight: 600 }}>{d.donorCode}</TableCell>
                          <TableCell>{d.name}</TableCell>
                          <TableCell>
                            <Badge variant="information">{d.bloodGroup}</Badge>
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>{d.rhFactor}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{d.phone || '-'}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{d.lastDonationDate || '-'}</TableCell>
                          <TableCell>
                            {canWriteCase ? (
                              <Can anyOf="transfusion:write:case">
                                <Select
                                  aria-label={`Status for ${d.donorCode}`}
                                  value={d.status}
                                  disabled={busy}
                                  onChange={(e) => updateDonorStatus(d.id, e.target.value)}
                                >
                                  {DONOR_STATUSES.map((s) => (
                                    <option key={s} value={s}>
                                      {s}
                                    </option>
                                  ))}
                                </Select>
                              </Can>
                            ) : (
                              <Badge variant={statusTone(d.status)}>{d.status}</Badge>
                            )}
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>

          <TabsContent value="donations" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <Can anyOf="transfusion:write:case">
                  <Button size="sm" onClick={openDonationModal}>
                    New donation
                  </Button>
                </Can>
              </div>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Donation</TableHead>
                      <TableHead>Donor</TableHead>
                      <TableHead>Component</TableHead>
                      <TableHead>Blood group</TableHead>
                      <TableHead>Collection</TableHead>
                      <TableHead>Expiry</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {donations.length === 0 ? (
                      <TableRow>
                        <TableCell>No donations recorded yet.</TableCell>
                      </TableRow>
                    ) : (
                      donations.map((d) => (
                        <TableRow key={d.id}>
                          <TableCell style={{ fontWeight: 600 }}>{d.donationNumber}</TableCell>
                          <TableCell>{donorName(d.donorId)}</TableCell>
                          <TableCell>
                            <Badge variant="information">{d.componentType}</Badge>
                          </TableCell>
                          <TableCell>{d.bloodGroup}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{d.collectionDate}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{d.expiryDate}</TableCell>
                          <TableCell>
                            {canWriteCase ? (
                              <Can anyOf="transfusion:write:case">
                                <Select
                                  aria-label={`Status for ${d.donationNumber}`}
                                  value={d.status}
                                  disabled={busy}
                                  onChange={(e) => updateDonationStatus(d.id, e.target.value)}
                                >
                                  {DONATION_STATUSES.map((s) => (
                                    <option key={s} value={s}>
                                      {s}
                                    </option>
                                  ))}
                                </Select>
                              </Can>
                            ) : (
                              <Badge variant={statusTone(d.status)}>{d.status}</Badge>
                            )}
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>

          <TabsContent value="components" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <Can anyOf="transfusion:manage:inventory">
                  <Button size="sm" onClick={openComponentModal}>
                    New component
                  </Button>
                </Can>
              </div>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Unit</TableHead>
                      <TableHead>Donation</TableHead>
                      <TableHead>Component</TableHead>
                      <TableHead>Blood group</TableHead>
                      <TableHead>Rh</TableHead>
                      <TableHead>Expiry</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {components.length === 0 ? (
                      <TableRow>
                        <TableCell>No component units in inventory.</TableCell>
                      </TableRow>
                    ) : (
                      components.map((c) => (
                        <TableRow key={c.id}>
                          <TableCell style={{ fontWeight: 600 }}>{c.unitNumber}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{donationLabel(c.donationId)}</TableCell>
                          <TableCell>
                            <Badge variant="information">{c.componentType}</Badge>
                          </TableCell>
                          <TableCell>{c.bloodGroup}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{c.rhFactor}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{c.expiryDate}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{c.storageLocation || '-'}</TableCell>
                          <TableCell>
                            {c.status === 'ISSUED' ? (
                              <Badge variant="success">ISSUED</Badge>
                            ) : canManageInventory ? (
                              <Can anyOf="transfusion:manage:inventory">
                                <Select
                                  aria-label={`Status for ${c.unitNumber}`}
                                  value={c.status}
                                  disabled={busy}
                                  onChange={(e) => updateComponentStatus(c.id, e.target.value)}
                                >
                                  {COMPONENT_EDIT_STATUSES.map((s) => (
                                    <option key={s} value={s}>
                                      {s}
                                    </option>
                                  ))}
                                </Select>
                              </Can>
                            ) : (
                              <Badge variant={statusTone(c.status)}>{c.status}</Badge>
                            )}
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>

          <TabsContent value="crossmatch" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <Can anyOf="transfusion:write:case">
                  <Button size="sm" onClick={openCrossmatchModal}>
                    New crossmatch
                  </Button>
                </Can>
              </div>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Component</TableHead>
                      <TableHead>Urgency</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Issued</TableHead>
                      <TableHead>Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {crossmatches.length === 0 ? (
                      <TableRow>
                        <TableCell>No crossmatch requests yet.</TableCell>
                      </TableRow>
                    ) : (
                      crossmatches.map((x) => (
                        <TableRow key={x.id}>
                          <TableCell style={{ fontSize: 12 }}>{x.patientId}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{unitLabel(x.componentUnitId)}</TableCell>
                          <TableCell>
                            <Badge variant={statusTone(x.urgency)}>{x.urgency}</Badge>
                          </TableCell>
                          <TableCell>
                            {x.status === 'PENDING' && canWriteCase ? (
                              <Can anyOf="transfusion:write:case">
                                <Select
                                  aria-label={`Result for ${x.id}`}
                                  value={x.crossmatchResult}
                                  disabled={busy}
                                  onChange={(e) => updateCrossmatchResult(x.id, e.target.value)}
                                >
                                  {CROSSMATCH_RESULTS.map((r) => (
                                    <option key={r} value={r}>
                                      {r}
                                    </option>
                                  ))}
                                </Select>
                              </Can>
                            ) : (
                              <Badge variant={x.crossmatchResult === 'COMPATIBLE' ? 'success' : x.crossmatchResult === 'INCOMPATIBLE' ? 'critical' : 'neutral'}>
                                {x.crossmatchResult}
                              </Badge>
                            )}
                          </TableCell>
                          <TableCell>
                            <Badge variant={statusTone(x.status)}>{x.status}</Badge>
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>{x.issuedAt ? new Date(x.issuedAt).toLocaleString() : '-'}</TableCell>
                          <TableCell>
                            {x.status === 'MATCHED' && x.crossmatchResult === 'COMPATIBLE' ? (
                              <Can anyOf="transfusion:manage:inventory">
                                <Button variant="outline" size="sm" disabled={busy} onClick={() => issueCrossmatch(x.id)}>
                                  Issue
                                </Button>
                              </Can>
                            ) : (
                              '-'
                            )}
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>

          <TabsContent value="reactions" style={{ paddingTop: 16 }}>
            <Stack gap={12}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <Can anyOf="transfusion:write:case">
                  <Button size="sm" onClick={openReactionModal}>
                    New reaction
                  </Button>
                </Can>
              </div>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Component</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Symptoms</TableHead>
                      <TableHead>Reported</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reactions.length === 0 ? (
                      <TableRow>
                        <TableCell>No transfusion reactions reported.</TableCell>
                      </TableRow>
                    ) : (
                      reactions.map((r) => (
                        <TableRow key={r.id}>
                          <TableCell style={{ fontSize: 12 }}>{r.patientId}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{unitLabel(r.componentUnitId)}</TableCell>
                          <TableCell>
                            <Badge variant="information">{r.reactionType}</Badge>
                          </TableCell>
                          <TableCell>
                            <Badge variant={statusTone(r.severity)}>{r.severity}</Badge>
                          </TableCell>
                          <TableCell style={{ fontSize: 12 }}>{r.symptoms || '-'}</TableCell>
                          <TableCell style={{ fontSize: 12 }}>{new Date(r.reportedAt).toLocaleString()}</TableCell>
                          <TableCell>
                            {canWriteCase ? (
                              <Can anyOf="transfusion:write:case">
                                <Select
                                  aria-label={`Status for reaction ${r.id}`}
                                  value={r.status}
                                  disabled={busy}
                                  onChange={(e) => updateReactionStatus(r.id, e.target.value)}
                                >
                                  {REACTION_STATUSES.map((s) => (
                                    <option key={s} value={s}>
                                      {s}
                                    </option>
                                  ))}
                                </Select>
                              </Can>
                            ) : (
                              <Badge variant={statusTone(r.status)}>{r.status}</Badge>
                            )}
                          </TableCell>
                        </TableRow>
                      ))
                    )}
                  </TableBody>
                </Table>
              </ContentPanel>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>

      <Modal
        open={donorModalOpen}
        onClose={() => setDonorModalOpen(false)}
        title="New donor"
        footer={
          <>
            <Button variant="outline" onClick={() => setDonorModalOpen(false)}>
              Cancel
            </Button>
            <Button disabled={busy || !donorForm.name.trim()} onClick={submitDonor}>
              Create donor
            </Button>
          </>
        }
      >
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
          <Field label="Name">
            <Input value={donorForm.name} onChange={(e) => setDonorForm({ ...donorForm, name: e.target.value })} />
          </Field>
          <Field label="Phone">
            <Input value={donorForm.phone} onChange={(e) => setDonorForm({ ...donorForm, phone: e.target.value })} />
          </Field>
          <Field label="Blood group">
            <Select aria-label="Donor blood group" value={donorForm.bloodGroup} onChange={(e) => setDonorForm({ ...donorForm, bloodGroup: e.target.value })}>
              {BLOOD_GROUPS.map((g) => (
                <option key={g} value={g}>
                  {g}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Rh factor">
            <Select aria-label="Donor Rh factor" value={donorForm.rhFactor} onChange={(e) => setDonorForm({ ...donorForm, rhFactor: e.target.value })}>
              {RH_FACTORS.map((r) => (
                <option key={r} value={r}>
                  {r}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Gender">
            <Input value={donorForm.gender} onChange={(e) => setDonorForm({ ...donorForm, gender: e.target.value })} />
          </Field>
          <Field label="Date of birth">
            <Input type="date" value={donorForm.dateOfBirth} onChange={(e) => setDonorForm({ ...donorForm, dateOfBirth: e.target.value })} />
          </Field>
          <Field label="Notes">
            <Textarea rows={2} value={donorForm.notes} onChange={(e) => setDonorForm({ ...donorForm, notes: e.target.value })} />
          </Field>
        </div>
      </Modal>

      <Modal
        open={donationModalOpen}
        onClose={() => setDonationModalOpen(false)}
        title="New donation"
        footer={
          <>
            <Button variant="outline" onClick={() => setDonationModalOpen(false)}>
              Cancel
            </Button>
            <Button disabled={busy || !donationForm.expiryDate} onClick={submitDonation}>
              Record donation
            </Button>
          </>
        }
      >
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
          <Field label="Donor">
            <Select aria-label="Donation donor" value={donationForm.donorId} onChange={(e) => setDonationForm({ ...donationForm, donorId: e.target.value })}>
              <option value="">No donor</option>
              {donors.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.donorCode} - {d.name}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Component type">
            <Select aria-label="Donation component type" value={donationForm.componentType} onChange={(e) => setDonationForm({ ...donationForm, componentType: e.target.value })}>
              {COMPONENT_TYPES.map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Blood group">
            <Select aria-label="Donation blood group" value={donationForm.bloodGroup} onChange={(e) => setDonationForm({ ...donationForm, bloodGroup: e.target.value })}>
              {BLOOD_GROUPS.map((g) => (
                <option key={g} value={g}>
                  {g}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Collection date">
            <Input type="date" value={donationForm.collectionDate} onChange={(e) => setDonationForm({ ...donationForm, collectionDate: e.target.value })} />
          </Field>
          <Field label="Expiry date">
            <Input type="date" value={donationForm.expiryDate} onChange={(e) => setDonationForm({ ...donationForm, expiryDate: e.target.value })} />
          </Field>
          <Field label="Screening results">
            <Input value={donationForm.screeningResults} onChange={(e) => setDonationForm({ ...donationForm, screeningResults: e.target.value })} />
          </Field>
          <Field label="Notes">
            <Textarea rows={2} value={donationForm.notes} onChange={(e) => setDonationForm({ ...donationForm, notes: e.target.value })} />
          </Field>
        </div>
      </Modal>

      <Modal
        open={componentModalOpen}
        onClose={() => setComponentModalOpen(false)}
        title="New component unit"
        footer={
          <>
            <Button variant="outline" onClick={() => setComponentModalOpen(false)}>
              Cancel
            </Button>
            <Button disabled={busy || !componentForm.donationId || !componentForm.expiryDate} onClick={submitComponent}>
              Add component
            </Button>
          </>
        }
      >
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
          <Field label="Donation">
            <Select aria-label="Component donation" value={componentForm.donationId} onChange={(e) => setComponentForm({ ...componentForm, donationId: e.target.value })}>
              <option value="">Select donation</option>
              {donations.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.donationNumber}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Component type">
            <Select aria-label="Component type" value={componentForm.componentType} onChange={(e) => setComponentForm({ ...componentForm, componentType: e.target.value })}>
              {COMPONENT_TYPES.map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Blood group">
            <Select aria-label="Component blood group" value={componentForm.bloodGroup} onChange={(e) => setComponentForm({ ...componentForm, bloodGroup: e.target.value })}>
              {BLOOD_GROUPS.map((g) => (
                <option key={g} value={g}>
                  {g}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Rh factor">
            <Select aria-label="Component Rh factor" value={componentForm.rhFactor} onChange={(e) => setComponentForm({ ...componentForm, rhFactor: e.target.value })}>
              {RH_FACTORS.map((r) => (
                <option key={r} value={r}>
                  {r}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Expiry date">
            <Input type="date" value={componentForm.expiryDate} onChange={(e) => setComponentForm({ ...componentForm, expiryDate: e.target.value })} />
          </Field>
          <Field label="Storage location">
            <Input value={componentForm.storageLocation} onChange={(e) => setComponentForm({ ...componentForm, storageLocation: e.target.value })} />
          </Field>
          <Field label="Notes">
            <Textarea rows={2} value={componentForm.notes} onChange={(e) => setComponentForm({ ...componentForm, notes: e.target.value })} />
          </Field>
        </div>
      </Modal>

      <Modal
        open={crossmatchModalOpen}
        onClose={() => setCrossmatchModalOpen(false)}
        title="New crossmatch request"
        footer={
          <>
            <Button variant="outline" onClick={() => setCrossmatchModalOpen(false)}>
              Cancel
            </Button>
            <Button disabled={busy || !crossmatchForm.patientId.trim()} onClick={submitCrossmatch}>
              Create crossmatch
            </Button>
          </>
        }
      >
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
          <PatientPicker
            apiFetch={apiFetch}
            value={crossmatchForm.patientId}
            onChange={(patientId) => setCrossmatchForm({ ...crossmatchForm, patientId })}
          />
          <Field label="Encounter ID">
            <Input value={crossmatchForm.encounterId} onChange={(e) => setCrossmatchForm({ ...crossmatchForm, encounterId: e.target.value })} />
          </Field>
          <Field label="Component unit">
            <Select aria-label="Crossmatch component" value={crossmatchForm.componentUnitId} onChange={(e) => setCrossmatchForm({ ...crossmatchForm, componentUnitId: e.target.value })}>
              {componentOptions}
            </Select>
          </Field>
          <Field label="Urgency">
            <Select aria-label="Crossmatch urgency" value={crossmatchForm.urgency} onChange={(e) => setCrossmatchForm({ ...crossmatchForm, urgency: e.target.value })}>
              {URGENCIES.map((u) => (
                <option key={u} value={u}>
                  {u}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Notes">
            <Textarea rows={2} value={crossmatchForm.notes} onChange={(e) => setCrossmatchForm({ ...crossmatchForm, notes: e.target.value })} />
          </Field>
        </div>
      </Modal>

      <Modal
        open={reactionModalOpen}
        onClose={() => setReactionModalOpen(false)}
        title="Report transfusion reaction"
        footer={
          <>
            <Button variant="outline" onClick={() => setReactionModalOpen(false)}>
              Cancel
            </Button>
            <Button disabled={busy || !reactionForm.patientId.trim()} onClick={submitReaction}>
              Report reaction
            </Button>
          </>
        }
      >
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
          <PatientPicker
            apiFetch={apiFetch}
            value={reactionForm.patientId}
            onChange={(patientId) => setReactionForm({ ...reactionForm, patientId })}
          />
          <Field label="Component unit">
            <Select aria-label="Reaction component" value={reactionForm.componentUnitId} onChange={(e) => setReactionForm({ ...reactionForm, componentUnitId: e.target.value })}>
              {componentOptions}
            </Select>
          </Field>
          <Field label="Reaction type">
            <Select aria-label="Reaction type" value={reactionForm.reactionType} onChange={(e) => setReactionForm({ ...reactionForm, reactionType: e.target.value })}>
              {REACTION_TYPES.map((r) => (
                <option key={r} value={r}>
                  {r}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Severity">
            <Select aria-label="Reaction severity" value={reactionForm.severity} onChange={(e) => setReactionForm({ ...reactionForm, severity: e.target.value })}>
              {SEVERITIES.map((s) => (
                <option key={s} value={s}>
                  {s}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Symptoms">
            <Textarea rows={2} value={reactionForm.symptoms} onChange={(e) => setReactionForm({ ...reactionForm, symptoms: e.target.value })} />
          </Field>
          <Field label="Action taken">
            <Textarea rows={2} value={reactionForm.actionTaken} onChange={(e) => setReactionForm({ ...reactionForm, actionTaken: e.target.value })} />
          </Field>
          <Field label="Notes">
            <Textarea rows={2} value={reactionForm.notes} onChange={(e) => setReactionForm({ ...reactionForm, notes: e.target.value })} />
          </Field>
        </div>
      </Modal>
    </div>
  );
}
