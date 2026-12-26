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

const RECORD_TYPES = ['BIRTH', 'DEATH'];

interface Admission {
  id: string;
  patientId: string;
  encounterId: string | null;
  admissionType: string;
  ward: string | null;
  bedCode: string | null;
  admittingDoctor: string | null;
  reason: string | null;
  status: string;
  admittedAt: string | null;
  expectedDischargeAt: string | null;
  dischargedAt: string | null;
}

interface Transfer {
  id: string;
  patientId: string;
  fromWard: string;
  fromBed: string;
  toWard: string;
  toBed: string;
  reason: string | null;
  status: string;
  requestedAt: string | null;
  completedAt: string | null;
}

interface BirthDeathRecord {
  id: string;
  patientId: string | null;
  recordType: string;
  eventAt: string;
  certificateNo: string | null;
  informant: string | null;
  municipalReported: boolean;
  status: string;
}

interface Summary {
  activeAdmissions: number;
  activeReservations: number;
  pendingTransfers: number;
  pendingDischargePlans: number;
  draftSummaries: number;
  pendingBirthDeath: number;
}

const emptyAdmissionForm = {
  patientId: '',
  admissionType: 'ELECTIVE',
  ward: '',
  bedCode: '',
  admittingDoctor: '',
  reason: '',
};
const emptyTransferForm = { patientId: '', fromWard: '', fromBed: '', toWard: '', toBed: '', reason: '' };
const emptyBirthDeathForm = {
  patientId: '',
  recordType: 'BIRTH',
  eventAt: '',
  certificateNo: '',
  informant: '',
  municipalReported: false,
};

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ADMITTED', 'TRANSFERRED', 'COMPLETED', 'REPORTED', 'CERTIFIED'].includes(upper)) return 'success';
  if (['DISCHARGED', 'ABSCONDED', 'CANCELLED'].includes(upper)) return 'critical';
  if (['PENDING', 'REQUESTED'].includes(upper)) return 'warning';
  if (['IN_PROGRESS'].includes(upper)) return 'information';
  return 'neutral';
}

export function AdmissionsWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('admissions');
  const [admissions, setAdmissions] = useState<Admission[]>([]);
  const [transfers, setTransfers] = useState<Transfer[]>([]);
  const [records, setRecords] = useState<BirthDeathRecord[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [admissionForm, setAdmissionForm] = useState(emptyAdmissionForm);
  const [transferForm, setTransferForm] = useState(emptyTransferForm);
  const [birthDeathForm, setBirthDeathForm] = useState(emptyBirthDeathForm);

  const load = useCallback(async () => {
    try {
      const [ad, tr, bd, sum] = await Promise.all([
        apiFetch<Admission[]>('/adt-ops/admissions').catch(() => [] as Admission[]),
        apiFetch<Transfer[]>('/adt-ops/transfers').catch(() => [] as Transfer[]),
        apiFetch<BirthDeathRecord[]>('/adt-ops/birth-death').catch(() => [] as BirthDeathRecord[]),
        apiFetch<Summary>('/adt-ops/summary').catch(() => null),
      ]);
      setAdmissions(Array.isArray(ad) ? ad : []);
      setTransfers(Array.isArray(tr) ? tr : []);
      setRecords(Array.isArray(bd) ? bd : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load admissions workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['adtops'], load);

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

  async function createAdmission() {
    const ok = await act('/adt-ops/admissions', 'admission', {
      patientId: admissionForm.patientId,
      admissionType: admissionForm.admissionType,
      ward: admissionForm.ward || null,
      bedCode: admissionForm.bedCode || null,
      admittingDoctor: admissionForm.admittingDoctor || null,
      reason: admissionForm.reason || null,
    });
    if (ok) {
      setAdmissionForm(emptyAdmissionForm);
      setNotice('Admission created.');
    }
  }

  async function createTransfer() {
    const ok = await act('/adt-ops/transfers', 'transfer', {
      patientId: transferForm.patientId,
      fromWard: transferForm.fromWard,
      fromBed: transferForm.fromBed,
      toWard: transferForm.toWard,
      toBed: transferForm.toBed,
      reason: transferForm.reason || null,
    });
    if (ok) {
      setTransferForm(emptyTransferForm);
      setNotice('Transfer requested.');
    }
  }

  async function createBirthDeath() {
    const ok = await act('/adt-ops/birth-death', 'birthDeath', {
      patientId: birthDeathForm.patientId || null,
      recordType: birthDeathForm.recordType,
      eventAt: birthDeathForm.eventAt ? new Date(birthDeathForm.eventAt).toISOString() : null,
      certificateNo: birthDeathForm.certificateNo || null,
      informant: birthDeathForm.informant || null,
      municipalReported: birthDeathForm.municipalReported,
    });
    if (ok) {
      setBirthDeathForm(emptyBirthDeathForm);
      setNotice('Birth/death record saved.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active admissions', value: String(summary.activeAdmissions ?? 0) },
        { label: 'Active reservations', value: String(summary.activeReservations ?? 0) },
        { label: 'Pending transfers', value: String(summary.pendingTransfers ?? 0) },
        { label: 'Pending birth/death', value: String(summary.pendingBirthDeath ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('ADT admissions & transfers')}
        description="Admissions, ward transfers and birth/death records."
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
            <TabsTrigger value="admissions">Admissions</TabsTrigger>
            <TabsTrigger value="transfers">Transfers</TabsTrigger>
            <TabsTrigger value="birth-death">Birth/Death</TabsTrigger>
          </TabsList>

          <TabsContent value="admissions">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Ward</TableHead>
                      <TableHead>Bed</TableHead>
                      <TableHead>Doctor</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {admissions.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No admissions recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {admissions.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>{row.admissionType}</TableCell>
                        <TableCell>{row.ward ?? '-'}</TableCell>
                        <TableCell>{row.bedCode ?? '-'}</TableCell>
                        <TableCell>{row.admittingDoctor ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="adtops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {['ADMITTED', 'TRANSFERRED'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `adm-${row.id}`}
                                    onClick={() =>
                                      void act(`/adt-ops/admissions/${row.id}/status`, `adm-${row.id}`, { status: 'DISCHARGED' }, 'PATCH')
                                    }
                                  >
                                    Discharge
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `adm-${row.id}`}
                                    onClick={() =>
                                      void act(`/adt-ops/admissions/${row.id}/status`, `adm-${row.id}`, { status: 'ABSCONDED' }, 'PATCH')
                                    }
                                  >
                                    Absconded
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

              <Can anyOf="adtops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New admission</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Admission patient ID"
                        value={admissionForm.patientId}
                        onChange={(e) => setAdmissionForm({ ...admissionForm, patientId: e.target.value })}
                      />
                      <Input
                        label="Admission type"
                        value={admissionForm.admissionType}
                        onChange={(e) => setAdmissionForm({ ...admissionForm, admissionType: e.target.value })}
                      />
                      <Input
                        label="Admission ward"
                        value={admissionForm.ward}
                        onChange={(e) => setAdmissionForm({ ...admissionForm, ward: e.target.value })}
                      />
                      <Input
                        label="Admission bed code"
                        value={admissionForm.bedCode}
                        onChange={(e) => setAdmissionForm({ ...admissionForm, bedCode: e.target.value })}
                      />
                      <Input
                        label="Admitting doctor"
                        value={admissionForm.admittingDoctor}
                        onChange={(e) => setAdmissionForm({ ...admissionForm, admittingDoctor: e.target.value })}
                      />
                    </div>
                    <Input
                      label="Admission reason"
                      value={admissionForm.reason}
                      onChange={(e) => setAdmissionForm({ ...admissionForm, reason: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={
                          busy === 'admission' || !admissionForm.patientId.trim() || !admissionForm.admissionType.trim()
                        }
                        onClick={() => void createAdmission()}
                      >
                        Admit patient
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="transfers">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Patient</TableHead>
                      <TableHead>From</TableHead>
                      <TableHead>To</TableHead>
                      <TableHead>Reason</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {transfers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No transfer requests.</TableCell>
                      </TableRow>
                    ) : null}
                    {transfers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                        <TableCell>
                          {row.fromWard} / {row.fromBed}
                        </TableCell>
                        <TableCell>
                          {row.toWard} / {row.toBed}
                        </TableCell>
                        <TableCell>{row.reason ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="adtops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'REQUESTED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `tr-${row.id}`}
                                  onClick={() =>
                                    void act(`/adt-ops/transfers/${row.id}/status`, `tr-${row.id}`, { status: 'IN_PROGRESS' }, 'PATCH')
                                  }
                                >
                                  Start
                                </Button>
                              ) : null}
                              {['REQUESTED', 'IN_PROGRESS'].includes(row.status) ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `tr-${row.id}`}
                                    onClick={() =>
                                      void act(`/adt-ops/transfers/${row.id}/status`, `tr-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                    }
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `tr-${row.id}`}
                                    onClick={() =>
                                      void act(`/adt-ops/transfers/${row.id}/status`, `tr-${row.id}`, { status: 'CANCELLED' }, 'PATCH')
                                    }
                                  >
                                    Cancel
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

              <Can anyOf="adtops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New transfer request</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Transfer patient ID"
                        value={transferForm.patientId}
                        onChange={(e) => setTransferForm({ ...transferForm, patientId: e.target.value })}
                      />
                      <Input
                        label="From ward"
                        value={transferForm.fromWard}
                        onChange={(e) => setTransferForm({ ...transferForm, fromWard: e.target.value })}
                      />
                      <Input
                        label="From bed"
                        value={transferForm.fromBed}
                        onChange={(e) => setTransferForm({ ...transferForm, fromBed: e.target.value })}
                      />
                      <Input
                        label="To ward"
                        value={transferForm.toWard}
                        onChange={(e) => setTransferForm({ ...transferForm, toWard: e.target.value })}
                      />
                      <Input
                        label="To bed"
                        value={transferForm.toBed}
                        onChange={(e) => setTransferForm({ ...transferForm, toBed: e.target.value })}
                      />
                    </div>
                    <Textarea
                      aria-label="Transfer reason"
                      rows={2}
                      value={transferForm.reason}
                      onChange={(e) => setTransferForm({ ...transferForm, reason: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={
                          busy === 'transfer' ||
                          !transferForm.patientId.trim() ||
                          !transferForm.fromWard.trim() ||
                          !transferForm.fromBed.trim() ||
                          !transferForm.toWard.trim() ||
                          !transferForm.toBed.trim()
                        }
                        onClick={() => void createTransfer()}
                      >
                        Request transfer
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="birth-death">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Type</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Event at</TableHead>
                      <TableHead>Certificate</TableHead>
                      <TableHead>Informant</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {records.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No birth/death records.</TableCell>
                      </TableRow>
                    ) : null}
                    {records.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.recordType}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.eventAt}</TableCell>
                        <TableCell>{row.certificateNo ?? '-'}</TableCell>
                        <TableCell>{row.informant ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="adtops:write:case">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'PENDING' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `bd-${row.id}`}
                                  onClick={() =>
                                    void act(`/adt-ops/birth-death/${row.id}/status`, `bd-${row.id}`, { status: 'REPORTED' }, 'PATCH')
                                  }
                                >
                                  Mark reported
                                </Button>
                              ) : null}
                              {row.status !== 'CERTIFIED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `bd-${row.id}`}
                                  onClick={() =>
                                    void act(`/adt-ops/birth-death/${row.id}/status`, `bd-${row.id}`, { status: 'CERTIFIED' }, 'PATCH')
                                  }
                                >
                                  Certify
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

              <Can anyOf="adtops:write:case">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record birth/death</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Record patient ID"
                        value={birthDeathForm.patientId}
                        onChange={(e) => setBirthDeathForm({ ...birthDeathForm, patientId: e.target.value })}
                      />
                      <Select
                        label="Record type"
                        value={birthDeathForm.recordType}
                        onChange={(e) => setBirthDeathForm({ ...birthDeathForm, recordType: e.target.value })}
                      >
                        {RECORD_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Event at"
                        type="datetime-local"
                        value={birthDeathForm.eventAt}
                        onChange={(e) => setBirthDeathForm({ ...birthDeathForm, eventAt: e.target.value })}
                      />
                      <Input
                        label="Certificate number"
                        value={birthDeathForm.certificateNo}
                        onChange={(e) => setBirthDeathForm({ ...birthDeathForm, certificateNo: e.target.value })}
                      />
                      <Input
                        label="Informant"
                        value={birthDeathForm.informant}
                        onChange={(e) => setBirthDeathForm({ ...birthDeathForm, informant: e.target.value })}
                      />
                    </div>
                    <label style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input
                        type="checkbox"
                        checked={birthDeathForm.municipalReported}
                        onChange={(e) => setBirthDeathForm({ ...birthDeathForm, municipalReported: e.target.checked })}
                      />
                      Municipal reported
                    </label>
                    <div>
                      <Button
                        disabled={busy === 'birthDeath' || !birthDeathForm.eventAt}
                        onClick={() => void createBirthDeath()}
                      >
                        Save record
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
