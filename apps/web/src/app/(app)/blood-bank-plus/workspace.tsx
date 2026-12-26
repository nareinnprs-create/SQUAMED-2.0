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

const BASE = '/blood-bank-plus';
const BLOOD_GROUPS = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'];
const COMPONENT_TYPES = ['PRBC', 'FFP', 'PLATELETS', 'CRYO'];
const NAT_TEST_TYPES = ['HIV', 'HBV', 'HCV', 'MALARIA', 'SYPHILIS'];
const NAT_RESULTS = ['NON_REACTIVE', 'REACTIVE'];
const NAT_STATUSES = ['PENDING', 'NON_REACTIVE', 'REACTIVE'];
const COMPATIBILITY = ['COMPATIBLE', 'INCOMPATIBLE'];

interface Camp {
  id: string;
  campName: string;
  location: string | null;
  campDate: string;
  organizer: string | null;
  targetUnits: number | null;
  collectedUnits: number;
  status: string;
}

interface Appointment {
  id: string;
  campId: string | null;
  donorName: string;
  bloodGroup: string;
  phone: string | null;
  appointmentAt: string;
  status: string;
}

interface Component {
  id: string;
  componentCode: string;
  bloodGroup: string;
  componentType: string;
  expiryDate: string;
  storageLocation: string | null;
  status: string;
}

interface NatTest {
  id: string;
  componentId: string | null;
  testType: string;
  result: string;
  status: string;
  testedAt: string | null;
}

interface Crossmatch {
  id: string;
  patientId: string | null;
  componentId: string | null;
  compatibility: string;
  status: string;
  performedBy: string | null;
  performedAt: string | null;
}

interface Issue {
  id: string;
  patientId: string | null;
  componentId: string | null;
  crossmatchId: string | null;
  issuedBy: string | null;
  issuedAt: string;
  status: string;
}

interface BloodReturn {
  id: string;
  issueId: string | null;
  reason: string | null;
  status: string;
  receivedAt: string | null;
}

interface Reaction {
  id: string;
  patientId: string | null;
  issueId: string | null;
  reactionType: string | null;
  severity: string;
  description: string | null;
  status: string;
  reviewedBy: string | null;
  reviewedAt: string | null;
}

interface Hemovigilance {
  id: string;
  reactionId: string | null;
  authorityRef: string | null;
  status: string;
  submittedAt: string | null;
}

interface Eraktkosh {
  id: string;
  submissionType: string;
  period: string;
  unitsCount: number;
  status: string;
  submittedAt: string | null;
}

interface Licence {
  id: string;
  licenceNo: string;
  validUntil: string;
  status: string;
}

interface Summary {
  activeCamps: number;
  bookedAppointments: number;
  availableComponents: number;
  pendingNatTests: number;
  pendingCrossmatches: number;
  openIssues: number;
  pendingReturns: number;
  openReactions: number;
  pendingHemovigilance: number;
  pendingEraktkosh: number;
  validLicences: number;
}

const emptyCampForm = { campName: '', location: '', campDate: '', organizer: '', targetUnits: '' };
const emptyApptForm = { campId: '', donorName: '', bloodGroup: 'O+', phone: '', appointmentAt: '' };
const emptyComponentForm = {
  componentCode: '',
  bloodGroup: 'O+',
  componentType: 'PRBC',
  expiryDate: '',
  storageLocation: '',
};
const emptyNatForm = { componentId: '', testType: 'HIV', result: 'NON_REACTIVE', status: 'PENDING' };
const emptyCrossmatchForm = { patientId: '', componentId: '', compatibility: 'COMPATIBLE' };
const emptyIssueForm = { patientId: '', componentId: '', crossmatchId: '' };
const emptyReturnForm = { issueId: '', reason: '' };
const emptyReactionForm = { patientId: '', issueId: '', reactionType: '', severity: 'MILD', description: '' };
const emptyHemovigilanceForm = { reactionId: '', authorityRef: '' };
const emptyEraktkoshForm = { submissionType: 'MONTHLY_RETURN', period: '', unitsCount: '' };
const emptyLicenceForm = { licenceNo: '', validUntil: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (
    [
      'ACTIVE',
      'COMPLETED',
      'DONATED',
      'AVAILABLE',
      'NON_REACTIVE',
      'COMPATIBLE',
      'TRANSFUSED',
      'ACCEPTED',
      'CLOSED',
      'SUBMITTED',
      'VALID',
    ].includes(upper)
  ) {
    return 'success';
  }
  if (
    [
      'CANCELLED',
      'NO_SHOW',
      'INCOMPATIBLE',
      'REACTIVE',
      'DISCARDED',
      'EXPIRED',
      'REJECTED',
      'RETURNED',
    ].includes(upper)
  ) {
    return 'critical';
  }
  if (['PLANNED', 'BOOKED', 'PENDING', 'REQUESTED', 'REPORTED', 'DRAFT', 'EXPIRING', 'RESERVED'].includes(upper)) {
    return 'warning';
  }
  if (['ISSUED', 'UNDER_REVIEW'].includes(upper)) return 'information';
  return 'neutral';
}

function toIso(value: string): string | null {
  if (!value) return null;
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toISOString();
}

export function BloodBankPlusWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('camps');
  const [camps, setCamps] = useState<Camp[]>([]);
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [components, setComponents] = useState<Component[]>([]);
  const [natTests, setNatTests] = useState<NatTest[]>([]);
  const [crossmatches, setCrossmatches] = useState<Crossmatch[]>([]);
  const [issues, setIssues] = useState<Issue[]>([]);
  const [returns, setReturns] = useState<BloodReturn[]>([]);
  const [reactions, setReactions] = useState<Reaction[]>([]);
  const [hemovigilance, setHemovigilance] = useState<Hemovigilance[]>([]);
  const [eraktkosh, setEraktkosh] = useState<Eraktkosh[]>([]);
  const [licences, setLicences] = useState<Licence[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [campForm, setCampForm] = useState(emptyCampForm);
  const [apptForm, setApptForm] = useState(emptyApptForm);
  const [componentForm, setComponentForm] = useState(emptyComponentForm);
  const [natForm, setNatForm] = useState(emptyNatForm);
  const [crossmatchForm, setCrossmatchForm] = useState(emptyCrossmatchForm);
  const [issueForm, setIssueForm] = useState(emptyIssueForm);
  const [returnForm, setReturnForm] = useState(emptyReturnForm);
  const [reactionForm, setReactionForm] = useState(emptyReactionForm);
  const [hemovigilanceForm, setHemovigilanceForm] = useState(emptyHemovigilanceForm);
  const [eraktkoshForm, setEraktkoshForm] = useState(emptyEraktkoshForm);
  const [licenceForm, setLicenceForm] = useState(emptyLicenceForm);

  const load = useCallback(async () => {
    try {
      const [c, a, comp, nat, cm, iss, ret, reac, hemo, erak, lic, sum] = await Promise.all([
        apiFetch<Camp[]>(`${BASE}/camps`).catch(() => [] as Camp[]),
        apiFetch<Appointment[]>(`${BASE}/donor-appointments`).catch(() => [] as Appointment[]),
        apiFetch<Component[]>(`${BASE}/components`).catch(() => [] as Component[]),
        apiFetch<NatTest[]>(`${BASE}/nat-tests`).catch(() => [] as NatTest[]),
        apiFetch<Crossmatch[]>(`${BASE}/crossmatches`).catch(() => [] as Crossmatch[]),
        apiFetch<Issue[]>(`${BASE}/issues`).catch(() => [] as Issue[]),
        apiFetch<BloodReturn[]>(`${BASE}/returns`).catch(() => [] as BloodReturn[]),
        apiFetch<Reaction[]>(`${BASE}/reactions`).catch(() => [] as Reaction[]),
        apiFetch<Hemovigilance[]>(`${BASE}/hemovigilance`).catch(() => [] as Hemovigilance[]),
        apiFetch<Eraktkosh[]>(`${BASE}/eraktkosh`).catch(() => [] as Eraktkosh[]),
        apiFetch<Licence[]>(`${BASE}/licence-register`).catch(() => [] as Licence[]),
        apiFetch<Summary>(`${BASE}/summary`).catch(() => null),
      ]);
      setCamps(Array.isArray(c) ? c : []);
      setAppointments(Array.isArray(a) ? a : []);
      setComponents(Array.isArray(comp) ? comp : []);
      setNatTests(Array.isArray(nat) ? nat : []);
      setCrossmatches(Array.isArray(cm) ? cm : []);
      setIssues(Array.isArray(iss) ? iss : []);
      setReturns(Array.isArray(ret) ? ret : []);
      setReactions(Array.isArray(reac) ? reac : []);
      setHemovigilance(Array.isArray(hemo) ? hemo : []);
      setEraktkosh(Array.isArray(erak) ? erak : []);
      setLicences(Array.isArray(lic) ? lic : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load blood bank workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['bloodbankplus'], load);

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

  async function createCamp() {
    const ok = await act(`${BASE}/camps`, 'camp', {
      campName: campForm.campName,
      location: campForm.location || null,
      campDate: campForm.campDate,
      organizer: campForm.organizer || null,
      targetUnits: campForm.targetUnits ? Number(campForm.targetUnits) : null,
    });
    if (ok) {
      setCampForm(emptyCampForm);
      setNotice('Donor camp created.');
    }
  }

  async function createAppointment() {
    const ok = await act(`${BASE}/donor-appointments`, 'appt', {
      campId: apptForm.campId || null,
      donorName: apptForm.donorName,
      bloodGroup: apptForm.bloodGroup,
      phone: apptForm.phone || null,
      appointmentAt: toIso(apptForm.appointmentAt),
    });
    if (ok) {
      setApptForm(emptyApptForm);
      setNotice('Donor appointment booked.');
    }
  }

  async function createComponent() {
    const ok = await act(`${BASE}/components`, 'component', {
      componentCode: componentForm.componentCode,
      bloodGroup: componentForm.bloodGroup,
      componentType: componentForm.componentType,
      expiryDate: componentForm.expiryDate,
      storageLocation: componentForm.storageLocation || null,
    });
    if (ok) {
      setComponentForm(emptyComponentForm);
      setNotice('Blood component added.');
    }
  }

  async function createNatTest() {
    const ok = await act(`${BASE}/nat-tests`, 'nat', {
      componentId: natForm.componentId || null,
      testType: natForm.testType,
      result: natForm.result,
      status: natForm.status,
    });
    if (ok) {
      setNatForm(emptyNatForm);
      setNotice('NAT test recorded.');
    }
  }

  async function createCrossmatch() {
    const ok = await act(`${BASE}/crossmatches`, 'crossmatch', {
      patientId: crossmatchForm.patientId || null,
      componentId: crossmatchForm.componentId || null,
      compatibility: crossmatchForm.compatibility,
    });
    if (ok) {
      setCrossmatchForm(emptyCrossmatchForm);
      setNotice('Crossmatch recorded.');
    }
  }

  async function createIssue() {
    const ok = await act(`${BASE}/issues`, 'issue', {
      patientId: issueForm.patientId || null,
      componentId: issueForm.componentId || null,
      crossmatchId: issueForm.crossmatchId || null,
    });
    if (ok) {
      setIssueForm(emptyIssueForm);
      setNotice('Blood component issued.');
    }
  }

  async function createReturn() {
    const ok = await act(`${BASE}/returns`, 'return', {
      issueId: returnForm.issueId || null,
      reason: returnForm.reason || null,
    });
    if (ok) {
      setReturnForm(emptyReturnForm);
      setNotice('Blood return requested.');
    }
  }

  async function createReaction() {
    const ok = await act(`${BASE}/reactions`, 'reaction', {
      patientId: reactionForm.patientId || null,
      issueId: reactionForm.issueId || null,
      reactionType: reactionForm.reactionType || null,
      severity: reactionForm.severity,
      description: reactionForm.description || null,
    });
    if (ok) {
      setReactionForm(emptyReactionForm);
      setNotice('Transfusion reaction reported.');
    }
  }

  async function createHemovigilance() {
    const ok = await act(`${BASE}/hemovigilance`, 'hemovigilance', {
      reactionId: hemovigilanceForm.reactionId || null,
      authorityRef: hemovigilanceForm.authorityRef || null,
    });
    if (ok) {
      setHemovigilanceForm(emptyHemovigilanceForm);
      setNotice('Hemovigilance report created.');
    }
  }

  async function createEraktkosh() {
    const ok = await act(`${BASE}/eraktkosh`, 'eraktkosh', {
      submissionType: eraktkoshForm.submissionType,
      period: eraktkoshForm.period,
      unitsCount: eraktkoshForm.unitsCount ? Number(eraktkoshForm.unitsCount) : 0,
    });
    if (ok) {
      setEraktkoshForm(emptyEraktkoshForm);
      setNotice('e-RaktKosh submission queued.');
    }
  }

  async function createLicence() {
    const ok = await act(`${BASE}/licence-register`, 'licence', {
      licenceNo: licenceForm.licenceNo,
      validUntil: licenceForm.validUntil,
    });
    if (ok) {
      setLicenceForm(emptyLicenceForm);
      setNotice('Blood bank licence saved.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active camps', value: String(summary.activeCamps ?? 0) },
        { label: 'Booked donors', value: String(summary.bookedAppointments ?? 0) },
        { label: 'Available components', value: String(summary.availableComponents ?? 0) },
        { label: 'Pending NAT tests', value: String(summary.pendingNatTests ?? 0) },
        { label: 'Pending crossmatches', value: String(summary.pendingCrossmatches ?? 0) },
        { label: 'Open issues', value: String(summary.openIssues ?? 0) },
        { label: 'Pending returns', value: String(summary.pendingReturns ?? 0) },
        { label: 'Open reactions', value: String(summary.openReactions ?? 0) },
        { label: 'Pending hemovigilance', value: String(summary.pendingHemovigilance ?? 0) },
        { label: 'Pending e-RaktKosh', value: String(summary.pendingEraktkosh ?? 0) },
        { label: 'Valid licences', value: String(summary.validLicences ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Blood Bank & Transfusion Plus')}
        description="Donor camps, blood components, NAT, crossmatch, issue, returns, hemovigilance, e-RaktKosh and licence register."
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
            <TabsTrigger value="camps">Camps</TabsTrigger>
            <TabsTrigger value="donors">Donors</TabsTrigger>
            <TabsTrigger value="components">Components</TabsTrigger>
            <TabsTrigger value="nat">NAT</TabsTrigger>
            <TabsTrigger value="crossmatch">Crossmatch</TabsTrigger>
            <TabsTrigger value="issues">Issues</TabsTrigger>
            <TabsTrigger value="returns">Returns</TabsTrigger>
            <TabsTrigger value="reactions">Reactions</TabsTrigger>
            <TabsTrigger value="hemovigilance">Hemovigilance</TabsTrigger>
            <TabsTrigger value="eraktkosh">e-RaktKosh</TabsTrigger>
            <TabsTrigger value="licence">Licence register</TabsTrigger>
          </TabsList>

          <TabsContent value="camps">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Camp</TableHead>
                      <TableHead>Date</TableHead>
                      <TableHead>Location</TableHead>
                      <TableHead>Organizer</TableHead>
                      <TableHead>Collected / target</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {camps.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No donor camps planned.</TableCell>
                      </TableRow>
                    ) : null}
                    {camps.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.campName}</TableCell>
                        <TableCell>{row.campDate}</TableCell>
                        <TableCell>{row.location ?? '-'}</TableCell>
                        <TableCell>{row.organizer ?? '-'}</TableCell>
                        <TableCell>
                          {row.collectedUnits} / {row.targetUnits ?? '-'}
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="bloodbankplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PLANNED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `camp-${row.id}`}
                                  onClick={() => void act(`${BASE}/camps/${row.id}/status`, `camp-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
                                </Button>
                              ) : null}
                              {row.status === 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `camp-${row.id}`}
                                  onClick={() => void act(`${BASE}/camps/${row.id}/status`, `camp-${row.id}`, { status: 'COMPLETED' }, 'PATCH')}
                                >
                                  Complete
                                </Button>
                              ) : null}
                              {['PLANNED', 'ACTIVE'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `camp-${row.id}`}
                                  onClick={() => void act(`${BASE}/camps/${row.id}/status`, `camp-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                >
                                  Cancel camp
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

              <Can anyOf="bloodbankplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New donor camp</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Camp name" value={campForm.campName} onChange={(e) => setCampForm({ ...campForm, campName: e.target.value })} />
                      <Input label="Camp date" type="date" value={campForm.campDate} onChange={(e) => setCampForm({ ...campForm, campDate: e.target.value })} />
                      <Input label="Camp location" value={campForm.location} onChange={(e) => setCampForm({ ...campForm, location: e.target.value })} />
                      <Input label="Camp organizer" value={campForm.organizer} onChange={(e) => setCampForm({ ...campForm, organizer: e.target.value })} />
                      <Input label="Target units" value={campForm.targetUnits} onChange={(e) => setCampForm({ ...campForm, targetUnits: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'camp' || !campForm.campName.trim() || !campForm.campDate}
                        onClick={() => void createCamp()}
                      >
                        Create camp
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="donors">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Donor</TableHead>
                      <TableHead>Blood group</TableHead>
                      <TableHead>Phone</TableHead>
                      <TableHead>Appointment</TableHead>
                      <TableHead>Camp</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {appointments.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No donor appointments booked.</TableCell>
                      </TableRow>
                    ) : null}
                    {appointments.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.donorName}</TableCell>
                        <TableCell>{row.bloodGroup}</TableCell>
                        <TableCell>{row.phone ?? '-'}</TableCell>
                        <TableCell>{row.appointmentAt}</TableCell>
                        <TableCell>{row.campId ? row.campId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="bloodbankplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'BOOKED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `appt-${row.id}`}
                                    onClick={() => void act(`${BASE}/donor-appointments/${row.id}/status`, `appt-${row.id}`, { status: 'DONATED' }, 'PATCH')}
                                  >
                                    Mark donated
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `appt-${row.id}`}
                                    onClick={() => void act(`${BASE}/donor-appointments/${row.id}/status`, `appt-${row.id}`, { status: 'NO_SHOW' }, 'PATCH')}
                                  >
                                    No show
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `appt-${row.id}`}
                                    onClick={() => void act(`${BASE}/donor-appointments/${row.id}/status`, `appt-${row.id}`, { status: 'CANCELLED' }, 'PATCH')}
                                  >
                                    Cancel donor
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

              <Can anyOf="bloodbankplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Book donor appointment</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Donor name" value={apptForm.donorName} onChange={(e) => setApptForm({ ...apptForm, donorName: e.target.value })} />
                      <Select label="Donor blood group" value={apptForm.bloodGroup} onChange={(e) => setApptForm({ ...apptForm, bloodGroup: e.target.value })}>
                        {BLOOD_GROUPS.map((g) => (
                          <option key={g} value={g}>
                            {g}
                          </option>
                        ))}
                      </Select>
                      <Input label="Donor phone" value={apptForm.phone} onChange={(e) => setApptForm({ ...apptForm, phone: e.target.value })} />
                      <Input
                        label="Appointment at"
                        type="datetime-local"
                        value={apptForm.appointmentAt}
                        onChange={(e) => setApptForm({ ...apptForm, appointmentAt: e.target.value })}
                      />
                      <Input label="Donor camp ID" value={apptForm.campId} onChange={(e) => setApptForm({ ...apptForm, campId: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'appt' || !apptForm.donorName.trim() || !apptForm.appointmentAt}
                        onClick={() => void createAppointment()}
                      >
                        Book donor
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="components">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Group</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Expiry</TableHead>
                      <TableHead>Storage</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {components.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No blood components in inventory.</TableCell>
                      </TableRow>
                    ) : null}
                    {components.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.componentCode}</TableCell>
                        <TableCell>{row.bloodGroup}</TableCell>
                        <TableCell>{row.componentType}</TableCell>
                        <TableCell>{row.expiryDate}</TableCell>
                        <TableCell>{row.storageLocation ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="bloodbankplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'AVAILABLE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `comp-${row.id}`}
                                  onClick={() => void act(`${BASE}/components/${row.id}/status`, `comp-${row.id}`, { status: 'RESERVED' }, 'PATCH')}
                                >
                                  Reserve
                                </Button>
                              ) : null}
                              {row.status === 'RESERVED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `comp-${row.id}`}
                                  onClick={() => void act(`${BASE}/components/${row.id}/status`, `comp-${row.id}`, { status: 'AVAILABLE' }, 'PATCH')}
                                >
                                  Release
                                </Button>
                              ) : null}
                              {['AVAILABLE', 'RESERVED'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `comp-${row.id}`}
                                    onClick={() => void act(`${BASE}/components/${row.id}/status`, `comp-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
                                  >
                                    Expire
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `comp-${row.id}`}
                                    onClick={() => void act(`${BASE}/components/${row.id}/status`, `comp-${row.id}`, { status: 'DISCARDED' }, 'PATCH')}
                                  >
                                    Discard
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

              <Can anyOf="bloodbankplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add blood component</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Component code" value={componentForm.componentCode} onChange={(e) => setComponentForm({ ...componentForm, componentCode: e.target.value })} />
                      <Select label="Component blood group" value={componentForm.bloodGroup} onChange={(e) => setComponentForm({ ...componentForm, bloodGroup: e.target.value })}>
                        {BLOOD_GROUPS.map((g) => (
                          <option key={g} value={g}>
                            {g}
                          </option>
                        ))}
                      </Select>
                      <Select label="Component type" value={componentForm.componentType} onChange={(e) => setComponentForm({ ...componentForm, componentType: e.target.value })}>
                        {COMPONENT_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                      <Input label="Expiry date" type="date" value={componentForm.expiryDate} onChange={(e) => setComponentForm({ ...componentForm, expiryDate: e.target.value })} />
                      <Input label="Storage location" value={componentForm.storageLocation} onChange={(e) => setComponentForm({ ...componentForm, storageLocation: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'component' || !componentForm.componentCode.trim() || !componentForm.expiryDate}
                        onClick={() => void createComponent()}
                      >
                        Add component
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="nat">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Component</TableHead>
                      <TableHead>Test</TableHead>
                      <TableHead>Result</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Tested at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {natTests.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No NAT tests recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {natTests.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.componentId ? row.componentId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.testType}</TableCell>
                        <TableCell>{row.result}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.testedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="bloodbankplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `nat-${row.id}`}
                                  onClick={() => void act(`${BASE}/nat-tests/${row.id}/status`, `nat-${row.id}`, { status: 'NON_REACTIVE', result: 'NON_REACTIVE' }, 'PATCH')}
                                >
                                  Non-reactive
                                </Button>
                              ) : null}
                              {row.status !== 'REACTIVE' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `nat-${row.id}`}
                                  onClick={() => void act(`${BASE}/nat-tests/${row.id}/status`, `nat-${row.id}`, { status: 'REACTIVE', result: 'REACTIVE' }, 'PATCH')}
                                >
                                  Reactive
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

              <Can anyOf="bloodbankplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record NAT test</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="NAT component ID" value={natForm.componentId} onChange={(e) => setNatForm({ ...natForm, componentId: e.target.value })} />
                      <Select label="NAT test type" value={natForm.testType} onChange={(e) => setNatForm({ ...natForm, testType: e.target.value })}>
                        {NAT_TEST_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                      <Select label="NAT result" value={natForm.result} onChange={(e) => setNatForm({ ...natForm, result: e.target.value })}>
                        {NAT_RESULTS.map((r) => (
                          <option key={r} value={r}>
                            {r}
                          </option>
                        ))}
                      </Select>
                      <Select label="NAT status" value={natForm.status} onChange={(e) => setNatForm({ ...natForm, status: e.target.value })}>
                        {NAT_STATUSES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'nat'} onClick={() => void createNatTest()}>
                        Save NAT test
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="crossmatch">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Component</TableHead>
                      <TableHead>Compatibility</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Performed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {crossmatches.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No crossmatches recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {crossmatches.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.componentId ? row.componentId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.compatibility}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.performedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="bloodbankplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `cm-${row.id}`}
                                    onClick={() => void act(`${BASE}/crossmatches/${row.id}/status`, `cm-${row.id}`, { status: 'COMPATIBLE', compatibility: 'COMPATIBLE' }, 'PATCH')}
                                  >
                                    Compatible
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `cm-${row.id}`}
                                    onClick={() => void act(`${BASE}/crossmatches/${row.id}/status`, `cm-${row.id}`, { status: 'INCOMPATIBLE', compatibility: 'INCOMPATIBLE' }, 'PATCH')}
                                  >
                                    Incompatible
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

              <Can anyOf="bloodbankplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record crossmatch</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Crossmatch patient ID" value={crossmatchForm.patientId} onChange={(e) => setCrossmatchForm({ ...crossmatchForm, patientId: e.target.value })} />
                      <Input label="Crossmatch component ID" value={crossmatchForm.componentId} onChange={(e) => setCrossmatchForm({ ...crossmatchForm, componentId: e.target.value })} />
                      <Select label="Crossmatch compatibility" value={crossmatchForm.compatibility} onChange={(e) => setCrossmatchForm({ ...crossmatchForm, compatibility: e.target.value })}>
                        {COMPATIBILITY.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'crossmatch'} onClick={() => void createCrossmatch()}>
                        Save crossmatch
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="issues">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Component</TableHead>
                      <TableHead>Crossmatch</TableHead>
                      <TableHead>Issued at</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {issues.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No blood components issued.</TableCell>
                      </TableRow>
                    ) : null}
                    {issues.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.componentId ? row.componentId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.crossmatchId ? row.crossmatchId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.issuedAt}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="bloodbankplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'ISSUED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `issue-${row.id}`}
                                    onClick={() => void act(`${BASE}/issues/${row.id}/status`, `issue-${row.id}`, { status: 'TRANSFUSED' }, 'PATCH')}
                                  >
                                    Mark transfused
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `issue-${row.id}`}
                                    onClick={() => void act(`${BASE}/issues/${row.id}/status`, `issue-${row.id}`, { status: 'RETURNED' }, 'PATCH')}
                                  >
                                    Mark returned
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

              <Can anyOf="bloodbankplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Issue blood component</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Issue patient ID" value={issueForm.patientId} onChange={(e) => setIssueForm({ ...issueForm, patientId: e.target.value })} />
                      <Input label="Issue component ID" value={issueForm.componentId} onChange={(e) => setIssueForm({ ...issueForm, componentId: e.target.value })} />
                      <Input label="Issue crossmatch ID" value={issueForm.crossmatchId} onChange={(e) => setIssueForm({ ...issueForm, crossmatchId: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'issue'} onClick={() => void createIssue()}>
                        Issue component
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="returns">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Issue</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Received at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {returns.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No blood returns requested.</TableCell>
                      </TableRow>
                    ) : null}
                    {returns.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.issueId ? row.issueId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.receivedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="bloodbankplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `ret-${row.id}`}
                                    onClick={() => void act(`${BASE}/returns/${row.id}/status`, `ret-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                                  >
                                    Accept return
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `ret-${row.id}`}
                                    onClick={() => void act(`${BASE}/returns/${row.id}/status`, `ret-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject return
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

              <Can anyOf="bloodbankplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Request blood return</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Return issue ID" value={returnForm.issueId} onChange={(e) => setReturnForm({ ...returnForm, issueId: e.target.value })} />
                      <Input label="Return reason" value={returnForm.reason} onChange={(e) => setReturnForm({ ...returnForm, reason: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'return'} onClick={() => void createReturn()}>
                        Request return
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="reactions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Issue</TableHead>
                      <TableHead>Reaction</TableHead>
                      <TableHead>Severity</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Reviewed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reactions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No transfusion reactions reported.</TableCell>
                      </TableRow>
                    ) : null}
                    {reactions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.issueId ? row.issueId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.reactionType ?? '-'}</TableCell>
                        <TableCell>{row.severity}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.reviewedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="bloodbankplus:manage:hemovigilance">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REPORTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `reac-${row.id}`}
                                  onClick={() => void act(`${BASE}/reactions/${row.id}/status`, `reac-${row.id}`, { status: 'UNDER_REVIEW' }, 'PATCH')}
                                >
                                  Start review
                                </Button>
                              ) : null}
                              {['REPORTED', 'UNDER_REVIEW'].includes(row.status) ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `reac-${row.id}`}
                                  onClick={() => void act(`${BASE}/reactions/${row.id}/status`, `reac-${row.id}`, { status: 'CLOSED' }, 'PATCH')}
                                >
                                  Close reaction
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

              <Can anyOf="bloodbankplus:manage:hemovigilance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Report transfusion reaction</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Reaction patient ID" value={reactionForm.patientId} onChange={(e) => setReactionForm({ ...reactionForm, patientId: e.target.value })} />
                      <Input label="Reaction issue ID" value={reactionForm.issueId} onChange={(e) => setReactionForm({ ...reactionForm, issueId: e.target.value })} />
                      <Input label="Reaction type" value={reactionForm.reactionType} onChange={(e) => setReactionForm({ ...reactionForm, reactionType: e.target.value })} />
                      <Select label="Reaction severity" value={reactionForm.severity} onChange={(e) => setReactionForm({ ...reactionForm, severity: e.target.value })}>
                        {['MILD', 'MODERATE', 'SEVERE', 'FATAL'].map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <Textarea
                      aria-label="Reaction description"
                      rows={2}
                      value={reactionForm.description}
                      onChange={(e) => setReactionForm({ ...reactionForm, description: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'reaction'} onClick={() => void createReaction()}>
                        Report reaction
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="hemovigilance">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Reaction</TableHead>
                      <TableHead>Authority ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Submitted at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {hemovigilance.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No hemovigilance reports.</TableCell>
                      </TableRow>
                    ) : null}
                    {hemovigilance.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.reactionId ? row.reactionId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.authorityRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.submittedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="bloodbankplus:manage:hemovigilance">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `hemo-${row.id}`}
                                  onClick={() => void act(`${BASE}/hemovigilance/${row.id}/status`, `hemo-${row.id}`, { status: 'SUBMITTED' }, 'PATCH')}
                                >
                                  Submit report
                                </Button>
                              ) : null}
                              {row.status === 'SUBMITTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `hemo-${row.id}`}
                                  onClick={() => void act(`${BASE}/hemovigilance/${row.id}/status`, `hemo-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                                >
                                  Mark accepted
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

              <Can anyOf="bloodbankplus:manage:hemovigilance">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create hemovigilance report</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Hemovigilance reaction ID" value={hemovigilanceForm.reactionId} onChange={(e) => setHemovigilanceForm({ ...hemovigilanceForm, reactionId: e.target.value })} />
                      <Input label="Authority reference" value={hemovigilanceForm.authorityRef} onChange={(e) => setHemovigilanceForm({ ...hemovigilanceForm, authorityRef: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'hemovigilance'} onClick={() => void createHemovigilance()}>
                        Create report
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="eraktkosh">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Type</TableHead>
                      <TableHead>Period</TableHead>
                      <TableHead>Units</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Submitted at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {eraktkosh.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No e-RaktKosh submissions.</TableCell>
                      </TableRow>
                    ) : null}
                    {eraktkosh.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.submissionType}</TableCell>
                        <TableCell>{row.period}</TableCell>
                        <TableCell>{row.unitsCount}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.submittedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="bloodbankplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `erak-${row.id}`}
                                  onClick={() => void act(`${BASE}/eraktkosh/${row.id}/status`, `erak-${row.id}`, { status: 'SUBMITTED' }, 'PATCH')}
                                >
                                  Mark submitted
                                </Button>
                              ) : null}
                              {row.status === 'SUBMITTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `erak-${row.id}`}
                                  onClick={() => void act(`${BASE}/eraktkosh/${row.id}/status`, `erak-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                                >
                                  Mark accepted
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

              <Can anyOf="bloodbankplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New e-RaktKosh submission</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Submission type" value={eraktkoshForm.submissionType} onChange={(e) => setEraktkoshForm({ ...eraktkoshForm, submissionType: e.target.value })} />
                      <Input label="Submission period" value={eraktkoshForm.period} onChange={(e) => setEraktkoshForm({ ...eraktkoshForm, period: e.target.value })} />
                      <Input label="Units count" value={eraktkoshForm.unitsCount} onChange={(e) => setEraktkoshForm({ ...eraktkoshForm, unitsCount: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'eraktkosh' || !eraktkoshForm.period.trim()} onClick={() => void createEraktkosh()}>
                        Queue submission
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="licence">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Licence no</TableHead>
                      <TableHead>Valid until</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {licences.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No blood bank licences recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {licences.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.licenceNo}</TableCell>
                        <TableCell>{row.validUntil}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="bloodbankplus:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'VALID' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `lic-${row.id}`}
                                  onClick={() => void act(`${BASE}/licence-register/${row.id}/status`, `lic-${row.id}`, { status: 'EXPIRING' }, 'PATCH')}
                                >
                                  Mark expiring
                                </Button>
                              ) : null}
                              {row.status === 'EXPIRING' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `lic-${row.id}`}
                                  onClick={() => void act(`${BASE}/licence-register/${row.id}/status`, `lic-${row.id}`, { status: 'VALID' }, 'PATCH')}
                                >
                                  Renew licence
                                </Button>
                              ) : null}
                              {row.status !== 'EXPIRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `lic-${row.id}`}
                                  onClick={() => void act(`${BASE}/licence-register/${row.id}/status`, `lic-${row.id}`, { status: 'EXPIRED' }, 'PATCH')}
                                >
                                  Mark expired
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

              <Can anyOf="bloodbankplus:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add blood bank licence</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Licence number" value={licenceForm.licenceNo} onChange={(e) => setLicenceForm({ ...licenceForm, licenceNo: e.target.value })} />
                      <Input label="Licence valid until" type="date" value={licenceForm.validUntil} onChange={(e) => setLicenceForm({ ...licenceForm, validUntil: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'licence' || !licenceForm.licenceNo.trim() || !licenceForm.validUntil}
                        onClick={() => void createLicence()}
                      >
                        Save licence
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>
        </Tabs>
      </Stack>
    </div>
  );
}
