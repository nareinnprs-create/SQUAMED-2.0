'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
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
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface Unit {
  id: string;
  unitNumber: string;
  bloodGroup: string;
  component: string;
  expiryDate: string | null;
  status: string;
  screeningStatus: string;
}

interface Donor {
  id: string;
  donorNumber: string | null;
  fullName: string;
  bloodGroup: string;
  phone: string | null;
  status: string;
}

interface Crossmatch {
  id: string;
  patientId: string;
  unitId: string;
  technique: string;
  compatibility: string;
}

interface Issue {
  id: string;
  patientId: string;
  unitId: string;
  status: string;
  issuedAt: string | null;
}

interface Transfusion {
  id: string;
  patientId: string;
  unitId: string;
  startedAt: string | null;
  volumeMl: number | null;
  status?: string;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const GROUPS = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'];
const COMPONENTS = ['whole_blood', 'prbc', 'platelets', 'ffp', 'cryoprecipitate'];

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

function unitTone(status: string): BadgeVariant {
  if (status === 'available') return 'success';
  if (status === 'issued' || status === 'transfused') return 'information';
  if (status === 'expired' || status === 'discarded') return 'critical';
  return 'neutral';
}

/** Blood bank: stock, donors, crossmatch, issue with the bedside check, and transfusion reactions. */
export function BloodBankWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [units, setUnits] = useState<Unit[]>([]);
  const [donors, setDonors] = useState<Donor[]>([]);
  const [crossmatches, setCrossmatches] = useState<Crossmatch[]>([]);
  const [issues, setIssues] = useState<Issue[]>([]);
  const [transfusions, setTransfusions] = useState<Transfusion[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [mrns, setMrns] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [unitList, donorList, crossmatchList, issueList, transfusionList] = await Promise.all([
        apiFetch<Unit[]>('/blood-bank/units').catch(() => [] as Unit[]),
        apiFetch<Donor[]>('/blood-bank/donors').catch(() => [] as Donor[]),
        apiFetch<Crossmatch[]>('/blood-bank/crossmatch').catch(() => [] as Crossmatch[]),
        apiFetch<Issue[]>('/blood-bank/issues').catch(() => [] as Issue[]),
        apiFetch<Transfusion[]>('/blood-bank/transfusions').catch(() => [] as Transfusion[]),
      ]);
      setUnits(unitList ?? []);
      setDonors(donorList ?? []);
      setCrossmatches(crossmatchList ?? []);
      setIssues(issueList ?? []);
      setTransfusions(transfusionList ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the blood bank');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 20000);
    return () => clearInterval(timer);
  }, [load]);

  // Realtime: another seat's write repaints this board without waiting for the poll.
  useRealtimeRefresh(['bloodbank'], load);

  useEffect(() => {
    const ids = [
      ...new Set([
        ...crossmatches.map((c) => c.patientId),
        ...issues.map((i) => i.patientId),
        ...transfusions.map((t) => t.patientId),
      ]),
    ].filter((id) => id && !names[id]);
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 20).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p), p.mrn ?? ''] as const)
          .catch(() => [id, id.slice(0, 8), ''] as const),
      ),
    ).then((rows) => {
      if (cancelled) return;
      setNames((current) => ({ ...current, ...Object.fromEntries(rows.map((r) => [r[0], r[1]])) }));
      setMrns((current) => ({ ...current, ...Object.fromEntries(rows.map((r) => [r[0], r[2]])) }));
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, crossmatches, issues, transfusions, names]);

  const availableUnits = units.filter((u) => u.status === 'available');

  // --- add unit / donor -----------------------------------------------------
  const [unitOpen, setUnitOpen] = useState(false);
  const [unitForm, setUnitForm] = useState({ unitNumber: '', bloodGroup: 'O+', component: 'prbc', expiryDate: '', volumeMl: '450' });

  async function addUnit() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/blood-bank/units', {
        method: 'POST',
        body: JSON.stringify({
          unitNumber: unitForm.unitNumber,
          bloodGroup: unitForm.bloodGroup,
          component: unitForm.component,
          expiryDate: unitForm.expiryDate || undefined,
          volumeMl: unitForm.volumeMl ? Number(unitForm.volumeMl) : undefined,
        }),
      });
      setUnitOpen(false);
      setUnitForm({ unitNumber: '', bloodGroup: 'O+', component: 'prbc', expiryDate: '', volumeMl: '450' });
      setNotice('Unit added to stock');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add the unit');
    } finally {
      setBusy(false);
    }
  }

  const [donorOpen, setDonorOpen] = useState(false);
  const [donorForm, setDonorForm] = useState({ donorNumber: '', fullName: '', bloodGroup: 'O+', phone: '' });

  async function addDonor() {
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/blood-bank/donors', {
        method: 'POST',
        body: JSON.stringify({
          donorNumber: donorForm.donorNumber || undefined,
          fullName: donorForm.fullName,
          bloodGroup: donorForm.bloodGroup,
          phone: donorForm.phone || undefined,
        }),
      });
      setDonorOpen(false);
      setDonorForm({ donorNumber: '', fullName: '', bloodGroup: 'O+', phone: '' });
      setNotice('Donor registered');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to register the donor');
    } finally {
      setBusy(false);
    }
  }

  // --- crossmatch / issue / transfusion ------------------------------------
  const [patientQuery, setPatientQuery] = useState('');
  const [patientResults, setPatientResults] = useState<PatientSummary[]>([]);
  const [patient, setPatient] = useState<PatientSummary | null>(null);

  async function searchPatients() {
    if (patientQuery.trim().length < 2) return setPatientResults([]);
    try {
      setPatientResults((await apiFetch<PatientSummary[]>(`/patients?query=${encodeURIComponent(patientQuery.trim())}&size=8`)) ?? []);
    } catch {
      setPatientResults([]);
    }
  }

  const [crossOpen, setCrossOpen] = useState(false);
  const [crossUnit, setCrossUnit] = useState('');
  const [crossTechnique, setCrossTechnique] = useState('gel');

  async function createCrossmatch() {
    if (!patient || !crossUnit) return;
    setBusy(true);
    try {
      await apiFetch('/blood-bank/crossmatch', {
        method: 'POST',
        body: JSON.stringify({ patientId: patient.id, unitId: crossUnit, technique: crossTechnique }),
      });
      setCrossOpen(false);
      setCrossUnit('');
      setNotice('Crossmatch requested');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to request the crossmatch');
    } finally {
      setBusy(false);
    }
  }

  const [issueOpen, setIssueOpen] = useState(false);
  const [issueUnit, setIssueUnit] = useState('');
  const [issueBarcode, setIssueBarcode] = useState('');
  const [issueName, setIssueName] = useState('');

  async function issueUnitAction() {
    if (!patient || !issueUnit) return;
    setBusy(true);
    try {
      await apiFetch('/blood-bank/issues', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          unitId: issueUnit,
          patientBarcode: issueBarcode || undefined,
          confirmPatientName: issueName || undefined,
        }),
      });
      setIssueOpen(false);
      setIssueUnit('');
      setIssueBarcode('');
      setIssueName('');
      setNotice('Unit issued');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to issue the unit');
    } finally {
      setBusy(false);
    }
  }

  const [transfuseTarget, setTransfuseTarget] = useState<Issue | null>(null);
  const [transfuseRate, setTransfuseRate] = useState('100');
  const [transfuseVolume, setTransfuseVolume] = useState('');

  async function startTransfusion() {
    if (!transfuseTarget) return;
    setBusy(true);
    try {
      await apiFetch('/blood-bank/transfusions', {
        method: 'POST',
        body: JSON.stringify({
          patientId: transfuseTarget.patientId,
          unitId: transfuseTarget.unitId,
          startRateMlPerHour: transfuseRate ? Number(transfuseRate) : undefined,
          volumeMl: transfuseVolume ? Number(transfuseVolume) : undefined,
        }),
      });
      setTransfuseTarget(null);
      setNotice('Transfusion started');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to start the transfusion');
    } finally {
      setBusy(false);
    }
  }

  const [reactionTarget, setReactionTarget] = useState<Transfusion | null>(null);
  const [reactionType, setReactionType] = useState('febrile');
  const [reactionSeverity, setReactionSeverity] = useState('mild');
  const [reactionSymptoms, setReactionSymptoms] = useState('');

  async function reportReaction() {
    if (!reactionTarget) return;
    setBusy(true);
    try {
      await apiFetch(`/blood-bank/transfusions/${reactionTarget.id}/reactions`, {
        method: 'POST',
        body: JSON.stringify({ reactionType, severity: reactionSeverity, symptoms: reactionSymptoms || undefined }),
      });
      setReactionTarget(null);
      setReactionSymptoms('');
      setNotice('Reaction reported');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to report the reaction');
    } finally {
      setBusy(false);
    }
  }

  const patientPicker = (
    <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
      <div style={{ flex: 1, minWidth: 200 }}>
        <Input label="Patient search" value={patientQuery} onChange={(e) => setPatientQuery(e.target.value)} placeholder="Name, MRN or phone" />
      </div>
      <Button variant="outline" onClick={() => void searchPatients()}>
        Search
      </Button>
      {patient ? <Badge variant="information">{fullName(patient)}</Badge> : null}
    </div>
  );

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Blood bank"
        description="Stock, donors, crossmatch, issue and transfusion."
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              Refresh
            </Button>
            <Can anyOf="bloodbank:write:bloodbank">
              <Button variant="outline" onClick={() => setDonorOpen(true)}>
                Register donor
              </Button>
              <Button onClick={() => setUnitOpen(true)}>Add unit</Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Stock</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Unit</TableHeader>
                <TableHeader>Group</TableHeader>
                <TableHeader>Component</TableHeader>
                <TableHeader>Expiry</TableHeader>
                <TableHeader>Screening</TableHeader>
                <TableHeader>Status</TableHeader>
              </TableRow>
            </TableHead>
            <TableBody>
              {units.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No units in stock.</TableCell>
                </TableRow>
              ) : null}
              {units.map((unit) => (
                <TableRow key={unit.id}>
                  <TableCell>{unit.unitNumber}</TableCell>
                  <TableCell>{unit.bloodGroup}</TableCell>
                  <TableCell>{unit.component}</TableCell>
                  <TableCell>{unit.expiryDate ?? '—'}</TableCell>
                  <TableCell>{unit.screeningStatus}</TableCell>
                  <TableCell>
                    <Badge variant={unitTone(unit.status)}>{unit.status}</Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Donors</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Donor</TableHeader>
                <TableHeader>Group</TableHeader>
                <TableHeader>Phone</TableHeader>
                <TableHeader>Status</TableHeader>
              </TableRow>
            </TableHead>
            <TableBody>
              {donors.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>No donors.</TableCell>
                </TableRow>
              ) : null}
              {donors.map((donor) => (
                <TableRow key={donor.id}>
                  <TableCell>{donor.fullName}</TableCell>
                  <TableCell>{donor.bloodGroup}</TableCell>
                  <TableCell>{donor.phone ?? '—'}</TableCell>
                  <TableCell>{donor.status}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>Crossmatch</h2>
            <Can anyOf="bloodbank:write:bloodbank">
              <Button size="sm" variant="outline" onClick={() => setCrossOpen(true)}>
                Request crossmatch
              </Button>
            </Can>
          </div>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Patient</TableHeader>
                <TableHeader>Unit</TableHeader>
                <TableHeader>Technique</TableHeader>
                <TableHeader>Compatibility</TableHeader>
              </TableRow>
            </TableHead>
            <TableBody>
              {crossmatches.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>No crossmatches.</TableCell>
                </TableRow>
              ) : null}
              {crossmatches.map((crossmatch) => (
                <TableRow key={crossmatch.id}>
                  <TableCell>{names[crossmatch.patientId] ?? crossmatch.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{units.find((u) => u.id === crossmatch.unitId)?.unitNumber ?? crossmatch.unitId.slice(0, 8)}</TableCell>
                  <TableCell>{crossmatch.technique}</TableCell>
                  <TableCell>{crossmatch.compatibility}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>Issued units</h2>
            <Can anyOf="bloodbank:write:bloodbank">
              <Button size="sm" variant="outline" onClick={() => setIssueOpen(true)}>
                Issue a unit
              </Button>
            </Can>
          </div>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Patient</TableHeader>
                <TableHeader>Unit</TableHeader>
                <TableHeader>Issued</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader />
              </TableRow>
            </TableHead>
            <TableBody>
              {issues.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No units issued.</TableCell>
                </TableRow>
              ) : null}
              {issues.map((issue) => (
                <TableRow key={issue.id}>
                  <TableCell>{names[issue.patientId] ?? issue.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{units.find((u) => u.id === issue.unitId)?.unitNumber ?? issue.unitId.slice(0, 8)}</TableCell>
                  <TableCell>{issue.issuedAt ? new Date(issue.issuedAt).toLocaleString() : '—'}</TableCell>
                  <TableCell>{issue.status}</TableCell>
                  <TableCell>
                    <Can anyOf="bloodbank:write:bloodbank">
                      <Button size="sm" disabled={busy} onClick={() => setTransfuseTarget(issue)}>
                        Transfuse
                      </Button>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Transfusions</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Patient</TableHeader>
                <TableHeader>Unit</TableHeader>
                <TableHeader>Started</TableHeader>
                <TableHeader>Volume</TableHeader>
                <TableHeader />
              </TableRow>
            </TableHead>
            <TableBody>
              {transfusions.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No transfusions.</TableCell>
                </TableRow>
              ) : null}
              {transfusions.map((transfusion) => (
                <TableRow key={transfusion.id}>
                  <TableCell>{names[transfusion.patientId] ?? transfusion.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{units.find((u) => u.id === transfusion.unitId)?.unitNumber ?? transfusion.unitId.slice(0, 8)}</TableCell>
                  <TableCell>{transfusion.startedAt ? new Date(transfusion.startedAt).toLocaleString() : '—'}</TableCell>
                  <TableCell>{transfusion.volumeMl ?? '—'}</TableCell>
                  <TableCell>
                    <Can anyOf="bloodbank:write:bloodbank">
                      <Button size="sm" variant="outline" disabled={busy} onClick={() => setReactionTarget(transfusion)}>
                        Reaction
                      </Button>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>

      <Modal
        open={unitOpen}
        onClose={() => setUnitOpen(false)}
        title="Add a unit"
        footer={
          <>
            <Button variant="outline" onClick={() => setUnitOpen(false)}>
              Cancel
            </Button>
            <Button loading={busy} disabled={!unitForm.unitNumber || !unitForm.expiryDate} onClick={() => void addUnit()}>
              Add
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Unit number" value={unitForm.unitNumber} onChange={(e) => setUnitForm({ ...unitForm, unitNumber: e.target.value })} />
          <Select label="Blood group" value={unitForm.bloodGroup} onChange={(e) => setUnitForm({ ...unitForm, bloodGroup: e.target.value })}>
            {GROUPS.map((group) => (
              <option key={group} value={group}>
                {group}
              </option>
            ))}
          </Select>
          <Select label="Component" value={unitForm.component} onChange={(e) => setUnitForm({ ...unitForm, component: e.target.value })}>
            {COMPONENTS.map((component) => (
              <option key={component} value={component}>
                {component}
              </option>
            ))}
          </Select>
          <Input label="Expiry" type="date" value={unitForm.expiryDate} onChange={(e) => setUnitForm({ ...unitForm, expiryDate: e.target.value })} />
          <Input label="Volume ml" type="number" value={unitForm.volumeMl} onChange={(e) => setUnitForm({ ...unitForm, volumeMl: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={donorOpen}
        onClose={() => setDonorOpen(false)}
        title="Register donor"
        footer={
          <>
            <Button variant="outline" onClick={() => setDonorOpen(false)}>
              Cancel
            </Button>
            <Button loading={busy} disabled={!donorForm.fullName} onClick={() => void addDonor()}>
              Register
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Donor number" value={donorForm.donorNumber} onChange={(e) => setDonorForm({ ...donorForm, donorNumber: e.target.value })} />
          <Input label="Full name" value={donorForm.fullName} onChange={(e) => setDonorForm({ ...donorForm, fullName: e.target.value })} />
          <Select label="Blood group" value={donorForm.bloodGroup} onChange={(e) => setDonorForm({ ...donorForm, bloodGroup: e.target.value })}>
            {GROUPS.map((group) => (
              <option key={group} value={group}>
                {group}
              </option>
            ))}
          </Select>
          <Input label="Phone" value={donorForm.phone} onChange={(e) => setDonorForm({ ...donorForm, phone: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={crossOpen}
        onClose={() => setCrossOpen(false)}
        title="Request crossmatch"
        footer={
          <>
            <Button variant="outline" onClick={() => setCrossOpen(false)}>
              Cancel
            </Button>
            <Button loading={busy} disabled={!patient || !crossUnit} onClick={() => void createCrossmatch()}>
              Request
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          {patientPicker}
          {patientResults.length > 0 ? (
            <div style={{ display: 'grid', gap: 6 }}>
              {patientResults.map((p) => (
                <Button key={p.id} variant={patient?.id === p.id ? 'primary' : 'outline'} onClick={() => setPatient(p)}>
                  {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                </Button>
              ))}
            </div>
          ) : null}
          <Select label="Unit" value={crossUnit} onChange={(e) => setCrossUnit(e.target.value)}>
            <option value="">Choose a unit</option>
            {availableUnits.map((unit) => (
              <option key={unit.id} value={unit.id}>
                {unit.unitNumber} · {unit.bloodGroup} {unit.component}
              </option>
            ))}
          </Select>
          <Select label="Technique" value={crossTechnique} onChange={(e) => setCrossTechnique(e.target.value)}>
            <option value="gel">Gel</option>
            <option value="saline">Saline</option>
            <option value="antiglobulin">Antiglobulin</option>
          </Select>
        </Stack>
      </Modal>

      <Modal
        open={issueOpen}
        onClose={() => setIssueOpen(false)}
        title="Issue a unit"
        description="Bedside two-identifier check: patient barcode and name."
        footer={
          <>
            <Button variant="outline" onClick={() => setIssueOpen(false)}>
              Cancel
            </Button>
            <Button
              loading={busy}
              disabled={!patient || !issueUnit || !issueBarcode.trim() || !issueName.trim()}
              onClick={() => void issueUnitAction()}
            >
              Issue
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          {patientPicker}
          {patientResults.length > 0 ? (
            <div style={{ display: 'grid', gap: 6 }}>
              {patientResults.map((p) => (
                <Button key={p.id} variant={patient?.id === p.id ? 'primary' : 'outline'} onClick={() => setPatient(p)}>
                  {fullName(p)} · {p.mrn ?? p.id.slice(0, 8)}
                </Button>
              ))}
            </div>
          ) : null}
          <Select label="Unit" value={issueUnit} onChange={(e) => setIssueUnit(e.target.value)}>
            <option value="">Choose a unit</option>
            {availableUnits.map((unit) => (
              <option key={unit.id} value={unit.id}>
                {unit.unitNumber} · {unit.bloodGroup} {unit.component}
              </option>
            ))}
          </Select>
          <Input label="Patient barcode (MRN)" value={issueBarcode} onChange={(e) => setIssueBarcode(e.target.value)} />
          <Input label="Confirm patient name" value={issueName} onChange={(e) => setIssueName(e.target.value)} />
          <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            Demo aid — patient MRN: {patient ? mrns[patient.id] || patient.mrn || 'loading…' : ''} · name: {patient ? fullName(patient) : ''}
          </span>
        </Stack>
      </Modal>

      <Modal
        open={Boolean(transfuseTarget)}
        onClose={() => setTransfuseTarget(null)}
        title="Start transfusion"
        footer={
          <>
            <Button variant="outline" onClick={() => setTransfuseTarget(null)}>
              Cancel
            </Button>
            <Button loading={busy} onClick={() => void startTransfusion()}>
              Start
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label="Start rate ml/h" type="number" value={transfuseRate} onChange={(e) => setTransfuseRate(e.target.value)} />
          <Input label="Volume ml" type="number" value={transfuseVolume} onChange={(e) => setTransfuseVolume(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(reactionTarget)}
        onClose={() => setReactionTarget(null)}
        title="Report transfusion reaction"
        footer={
          <>
            <Button variant="outline" onClick={() => setReactionTarget(null)}>
              Cancel
            </Button>
            <Button loading={busy} onClick={() => void reportReaction()}>
              Report
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label="Reaction" value={reactionType} onChange={(e) => setReactionType(e.target.value)}>
            <option value="febrile">Febrile</option>
            <option value="allergic">Allergic</option>
            <option value="hemolytic">Hemolytic</option>
            <option value="tac">TAC</option>
            <option value="taco">TACO</option>
            <option value="other">Other</option>
          </Select>
          <Select label="Severity" value={reactionSeverity} onChange={(e) => setReactionSeverity(e.target.value)}>
            <option value="mild">Mild</option>
            <option value="moderate">Moderate</option>
            <option value="severe">Severe</option>
          </Select>
          <Input label="Symptoms" value={reactionSymptoms} onChange={(e) => setReactionSymptoms(e.target.value)} />
        </Stack>
      </Modal>
    </div>
  );
}
