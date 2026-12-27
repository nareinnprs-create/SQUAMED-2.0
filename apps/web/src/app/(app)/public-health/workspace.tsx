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
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { EntityPicker } from '@/components/ux/entity-picker';
import type { PickerOption } from '@/components/pickers/types';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { statusLabel } from '@/lib/labels';
import { formatIndianDate, formatIndianDateTime } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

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

const TABS = ['Notifiable cases', 'Outbreaks', 'National programs'];
const CASE_STATUSES = ['REPORTED', 'NOTIFIED', 'CONFIRMED', 'DISCARDED', 'CLOSED'];
const ENROLLMENT_STATUSES = ['ACTIVE', 'ON_HOLD', 'COMPLETED', 'DISCONTINUED'];
const SEVERITIES = ['MILD', 'MODERATE', 'SEVERE', 'CRITICAL'];

const asArray = <T,>(v: unknown): T[] => (Array.isArray(v) ? (v as T[]) : []);

interface DiseaseMaster {
  code: string;
  name: string;
  category?: string | null;
  authority?: string | null;
}

interface ProgramMaster {
  code: string;
  name: string;
  authority?: string | null;
  description?: string | null;
}

interface CaseSummary {
  total: number;
  byDiseaseCode: Record<string, number>;
  byStatus: Record<string, number>;
  byNotificationStatus: Record<string, number>;
}

interface CaseRow {
  id: string;
  patientId: string;
  encounterId?: string | null;
  diseaseCode: string;
  diseaseName: string;
  severity?: string | null;
  status: string;
  notificationStatus: string;
  notifiedAt?: string | null;
  authority?: string | null;
  idspReference?: string | null;
  ihihpReference?: string | null;
  outcome?: string | null;
  notes?: string | null;
  createdAt?: string | null;
}

interface OutbreakRow {
  id: string;
  diseaseCode: string;
  title: string;
  area?: string | null;
  casesCount: number;
  status: string;
  detectedAt?: string | null;
  closedAt?: string | null;
  notes?: string | null;
}

interface EnrollmentRow {
  id: string;
  patientId: string;
  programCode: string;
  programName: string;
  enrollmentNumber?: string | null;
  status: string;
  startDate?: string | null;
  nextReviewDate?: string | null;
  notes?: string | null;
}

function statusTone(status: string): BadgeVariant {
  if (status === 'CONFIRMED' || status === 'CLOSED' || status === 'COMPLETED') return 'success';
  if (status === 'DISCARDED' || status === 'DISCONTINUED') return 'neutral';
  if (status === 'NOTIFIED' || status === 'ACTIVE') return 'information';
  if (status === 'REPORTED' || status === 'OPEN' || status === 'ON_HOLD') return 'warning';
  return 'neutral';
}

function SummaryCard({ label, value }: { label: string; value: number }) {
  return (
    <div
      style={{
        border: '1px solid var(--sq-border)',
        borderRadius: 8,
        padding: '10px 14px',
        minWidth: 130,
        flex: '1 1 130px',
        background: 'var(--sq-surface)',
      }}
    >
      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{label}</div>
      <div style={{ fontSize: 22, fontWeight: 700 }}>{value}</div>
    </div>
  );
}

export function PublicHealthWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('Notifiable cases');
  const [diseases, setDiseases] = useState<DiseaseMaster[]>([]);
  const [programs, setPrograms] = useState<ProgramMaster[]>([]);
  const [summary, setSummary] = useState<CaseSummary | null>(null);
  const [cases, setCases] = useState<CaseRow[]>([]);
  const [outbreaks, setOutbreaks] = useState<OutbreakRow[]>([]);
  const [enrollments, setEnrollments] = useState<EnrollmentRow[]>([]);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [caseForm, setCaseForm] = useState({
    patientId: '',
    encounterId: '',
    diseaseCode: '',
    severity: '',
    notes: '',
  });
  const [notifyCaseId, setNotifyCaseId] = useState<string | null>(null);
  const [notifyForm, setNotifyForm] = useState({
    idspReference: '',
    ihihpReference: '',
    authority: '',
    notes: '',
  });

  const [outbreakForm, setOutbreakForm] = useState({
    diseaseCode: '',
    title: '',
    area: '',
    casesCount: '',
    notes: '',
  });

  const [enrollForm, setEnrollForm] = useState({
    patientId: '',
    programCode: '',
    enrollmentNumber: '',
    startDate: '',
    nextReviewDate: '',
    notes: '',
  });

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [diseaseRes, summaryRes, caseRes, outbreakRes, programRes, enrollmentRes] = await Promise.all([
        apiFetch<DiseaseMaster[]>('/public-health/diseases'),
        apiFetch<CaseSummary>('/public-health/cases/summary'),
        apiFetch<CaseRow[]>('/public-health/cases'),
        apiFetch<OutbreakRow[]>('/public-health/outbreaks'),
        apiFetch<ProgramMaster[]>('/public-health/programs'),
        apiFetch<EnrollmentRow[]>('/public-health/enrollments'),
      ]);
      const diseaseRows = asArray<DiseaseMaster>(diseaseRes);
      const programRows = asArray<ProgramMaster>(programRes);
      setDiseases(diseaseRows);
      setSummary(summaryRes && typeof summaryRes === 'object' ? summaryRes : null);
      setCases(asArray<CaseRow>(caseRes));
      setOutbreaks(asArray<OutbreakRow>(outbreakRes));
      setPrograms(programRows);
      setEnrollments(asArray<EnrollmentRow>(enrollmentRes));
      setCaseForm((prev) => (prev.diseaseCode ? prev : { ...prev, diseaseCode: diseaseRows[0]?.code ?? '' }));
      setOutbreakForm((prev) => (prev.diseaseCode ? prev : { ...prev, diseaseCode: diseaseRows[0]?.code ?? '' }));
      setEnrollForm((prev) => (prev.programCode ? prev : { ...prev, programCode: programRows[0]?.code ?? '' }));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load public health data');
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['publichealth'], () => {
    void load();
  });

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

  async function submitCase() {
    if (!caseForm.patientId.trim() || !caseForm.diseaseCode) {
      setError('Patient ID and disease are required.');
      return;
    }
    await run(async () => {
      await apiFetch('/public-health/cases', {
        method: 'POST',
        body: JSON.stringify({
          patientId: caseForm.patientId.trim(),
          encounterId: caseForm.encounterId.trim() || undefined,
          diseaseCode: caseForm.diseaseCode,
          severity: caseForm.severity || undefined,
          notes: caseForm.notes.trim() || undefined,
        }),
      });
      setCaseForm((prev) => ({ ...prev, patientId: '', encounterId: '', severity: '', notes: '' }));
    }, 'Notifiable case reported.');
  }

  function openNotify(row: CaseRow) {
    setNotifyCaseId(row.id);
    setNotifyForm({
      idspReference: row.idspReference ?? '',
      ihihpReference: row.ihihpReference ?? '',
      authority: row.authority ?? '',
      notes: row.notes ?? '',
    });
    setError(null);
    setNotice(null);
  }

  async function submitNotify() {
    if (!notifyCaseId) return;
    await run(async () => {
      await apiFetch(`/public-health/cases/${encodeURIComponent(notifyCaseId)}/notify`, {
        method: 'PATCH',
        body: JSON.stringify({
          idspReference: notifyForm.idspReference.trim() || undefined,
          ihihpReference: notifyForm.ihihpReference.trim() || undefined,
          authority: notifyForm.authority.trim() || undefined,
          notes: notifyForm.notes.trim() || undefined,
        }),
      });
      setNotifyCaseId(null);
    }, 'Case marked as notified.');
  }

  async function updateCaseStatus(id: string, status: string) {
    await run(
      () =>
        apiFetch(`/public-health/cases/${encodeURIComponent(id)}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status }),
        }),
      `Case status updated to ${statusLabel(status)}.`,
    );
  }

  async function submitOutbreak() {
    if (!outbreakForm.diseaseCode || !outbreakForm.title.trim()) {
      setError('Disease and title are required for an outbreak alert.');
      return;
    }
    await run(async () => {
      await apiFetch('/public-health/outbreaks', {
        method: 'POST',
        body: JSON.stringify({
          diseaseCode: outbreakForm.diseaseCode,
          title: outbreakForm.title.trim(),
          area: outbreakForm.area.trim() || undefined,
          casesCount: outbreakForm.casesCount.trim() === '' ? undefined : Number(outbreakForm.casesCount),
          notes: outbreakForm.notes.trim() || undefined,
        }),
      });
      setOutbreakForm((prev) => ({ ...prev, title: '', area: '', casesCount: '', notes: '' }));
    }, 'Outbreak alert created.');
  }

  async function closeOutbreak(id: string) {
    await run(
      () => apiFetch(`/public-health/outbreaks/${encodeURIComponent(id)}/close`, { method: 'POST', body: JSON.stringify({}) }),
      'Outbreak alert closed.',
    );
  }

  async function submitEnrollment() {
    if (!enrollForm.patientId.trim() || !enrollForm.programCode) {
      setError('Patient ID and program are required.');
      return;
    }
    await run(async () => {
      await apiFetch('/public-health/enrollments', {
        method: 'POST',
        body: JSON.stringify({
          patientId: enrollForm.patientId.trim(),
          programCode: enrollForm.programCode,
          enrollmentNumber: enrollForm.enrollmentNumber.trim() || undefined,
          startDate: enrollForm.startDate || undefined,
          nextReviewDate: enrollForm.nextReviewDate || undefined,
          notes: enrollForm.notes.trim() || undefined,
        }),
      });
      setEnrollForm((prev) => ({ ...prev, patientId: '', enrollmentNumber: '', startDate: '', nextReviewDate: '', notes: '' }));
    }, 'Patient enrolled in national program.');
  }

  async function updateEnrollmentStatus(id: string, status: string) {
    await run(
      () =>
        apiFetch(`/public-health/enrollments/${encodeURIComponent(id)}/status`, {
          method: 'PATCH',
          body: JSON.stringify({ status }),
        }),
      `Enrollment status updated to ${statusLabel(status)}.`,
    );
  }

  const selectedCase = cases.find((c) => c.id === notifyCaseId) ?? null;
  const byStatus = summary?.byStatus ?? {};
  const byNotification = summary?.byNotificationStatus ?? {};

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Public health & national programs')}
        description="Notifiable disease reporting (IDSP/IHIHP), outbreak alerts and national health program enrollments."
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack direction="row" gap={10} wrap style={{ marginTop: 12 }}>
        <SummaryCard label="Total cases" value={summary?.total ?? cases.length} />
        <SummaryCard label="Reported" value={byStatus.REPORTED ?? 0} />
        <SummaryCard label="Notified" value={byStatus.NOTIFIED ?? 0} />
        <SummaryCard label="Confirmed" value={byStatus.CONFIRMED ?? 0} />
        <SummaryCard label="Closed" value={byStatus.CLOSED ?? 0} />
        <SummaryCard label="Pending notification" value={byNotification.PENDING ?? 0} />
      </Stack>

      <div style={{ height: 16 }} />

      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
        {TABS.map((name) => (
          <button
            key={name}
            type="button"
            onClick={() => setTab(name)}
            style={{
              padding: '7px 14px',
              border: '1px solid var(--sq-border)',
              borderRadius: 8,
              background: tab === name ? 'var(--sq-primary-soft)' : 'var(--sq-surface)',
              color: 'var(--sq-fg)',
              fontWeight: 600,
              fontSize: 13,
              fontFamily: 'inherit',
              cursor: 'pointer',
            }}
          >
            {name}
          </button>
        ))}
      </div>

      <div style={{ height: 16 }} />

      {loading ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Loading public health data...</span> : null}

      {tab === 'Notifiable cases' ? (
        <Stack gap={12}>
          <Can anyOf={['publichealth:write:case']}>
            <ContentPanel>
              <Stack gap={8}>
                <div style={{ fontWeight: 600 }}>Report notifiable case</div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                  <div style={{ width: 180 }}>
                    <PatientPicker
                      apiFetch={apiFetch}
                      value={caseForm.patientId}
                      onChange={(patientId) => setCaseForm({ ...caseForm, patientId })}
                    />
                  </div>
                  <div style={{ width: 180 }}>
                    <Input
                      label="Encounter ID (optional)"
                      value={caseForm.encounterId}
                      onChange={(e) => setCaseForm({ ...caseForm, encounterId: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 220 }}>
                    <Select
                      label="Disease"
                      value={caseForm.diseaseCode}
                      onChange={(e) => setCaseForm({ ...caseForm, diseaseCode: e.target.value })}
                    >
                      <option value="">Select disease</option>
                      {diseases.map((d) => (
                        <option key={d.code} value={d.code}>
                          {d.name} ({d.code})
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 150 }}>
                    <Select
                      label="Severity"
                      value={caseForm.severity}
                      onChange={(e) => setCaseForm({ ...caseForm, severity: e.target.value })}
                    >
                      <option value="">Not specified</option>
                      {SEVERITIES.map((s) => (
                        <option key={s} value={s}>
                          {statusLabel(s)}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 220 }}>
                    <Input
                      label="Case notes"
                      value={caseForm.notes}
                      onChange={(e) => setCaseForm({ ...caseForm, notes: e.target.value })}
                    />
                  </div>
                  <Button size="sm" loading={busy} onClick={() => void submitCase()}>
                    Report case
                  </Button>
                </div>
              </Stack>
            </ContentPanel>
          </Can>

          {selectedCase ? (
            <ContentPanel>
              <Stack gap={8}>
                <div style={{ fontWeight: 600 }}>
                  Notify case: {selectedCase.diseaseName} - patient {selectedCase.patientId}
                </div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                  <div style={{ width: 180 }}>
                    <Input
                      label="IDSP reference"
                      value={notifyForm.idspReference}
                      onChange={(e) => setNotifyForm({ ...notifyForm, idspReference: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 180 }}>
                    <Input
                      label="IHIHP reference"
                      value={notifyForm.ihihpReference}
                      onChange={(e) => setNotifyForm({ ...notifyForm, ihihpReference: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 200 }}>
                    <Input
                      label="Notifying authority"
                      value={notifyForm.authority}
                      onChange={(e) => setNotifyForm({ ...notifyForm, authority: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 220 }}>
                    <Input
                      label="Notification notes"
                      value={notifyForm.notes}
                      onChange={(e) => setNotifyForm({ ...notifyForm, notes: e.target.value })}
                    />
                  </div>
                  <Button size="sm" loading={busy} onClick={() => void submitNotify()}>
                    Submit notification
                  </Button>
                  <Button size="sm" variant="outline" onClick={() => setNotifyCaseId(null)}>
                    Cancel
                  </Button>
                </div>
              </Stack>
            </ContentPanel>
          ) : null}

          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Disease</TableHead>
                  <TableHead>Patient</TableHead>
                  <TableHead>Severity</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Notification</TableHead>
                  <TableHead>Authority</TableHead>
                  <TableHead>Reported</TableHead>
                  <TableHead>Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {cases.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={8}>No notifiable cases reported.</TableCell>
                  </TableRow>
                ) : null}
                {cases.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>
                      <strong>{row.diseaseName}</strong>
                      <span style={{ marginLeft: 6, fontSize: 12, color: 'var(--sq-fg-muted)' }}>{row.diseaseCode}</span>
                    </TableCell>
                    <TableCell>
                      {row.patientId}
                      {row.encounterId ? (
                        <span style={{ display: 'block', fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                          Encounter {row.encounterId}
                        </span>
                      ) : null}
                    </TableCell>
                    <TableCell>{row.severity ? statusLabel(row.severity) : '-'}</TableCell>
                    <TableCell>
                      <Badge size="sm" variant={statusTone(row.status)}>
                        {statusLabel(row.status)}
                      </Badge>
                    </TableCell>
                    <TableCell>
                      <Badge size="sm" variant={row.notificationStatus === 'NOTIFIED' ? 'success' : 'warning'}>
                        {statusLabel(row.notificationStatus)}
                      </Badge>
                      {row.notifiedAt ? (
                        <span style={{ display: 'block', fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                          {formatIndianDateTime(row.notifiedAt)}
                        </span>
                      ) : null}
                      {row.idspReference ? (
                        <span style={{ display: 'block', fontSize: 12 }}>IDSP: {row.idspReference}</span>
                      ) : null}
                      {row.ihihpReference ? (
                        <span style={{ display: 'block', fontSize: 12 }}>IHIHP: {row.ihihpReference}</span>
                      ) : null}
                    </TableCell>
                    <TableCell>{row.authority ?? '-'}</TableCell>
                    <TableCell>{row.createdAt ? formatIndianDateTime(row.createdAt) : '-'}</TableCell>
                    <TableCell>
                      <Can anyOf={['publichealth:write:case']}>
                        <Stack direction="row" gap={6} align="center" wrap>
                          <Button size="sm" variant="outline" onClick={() => openNotify(row)}>
                            Notify
                          </Button>
                          <div style={{ width: 140 }}>
                            <Select
                              label="Case status"
                              value={row.status}
                              onChange={(e) => void updateCaseStatus(row.id, e.target.value)}
                            >
                              {CASE_STATUSES.map((s) => (
                                <option key={s} value={s}>
                                  {statusLabel(s)}
                                </option>
                              ))}
                            </Select>
                          </div>
                        </Stack>
                      </Can>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Outbreaks' ? (
        <Stack gap={12}>
          <Can anyOf={['publichealth:write:case']}>
            <ContentPanel>
              <Stack gap={8}>
                <div style={{ fontWeight: 600 }}>Report outbreak alert</div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                  <div style={{ width: 220 }}>
                    <Select
                      label="Outbreak disease"
                      value={outbreakForm.diseaseCode}
                      onChange={(e) => setOutbreakForm({ ...outbreakForm, diseaseCode: e.target.value })}
                    >
                      <option value="">Select disease</option>
                      {diseases.map((d) => (
                        <option key={d.code} value={d.code}>
                          {d.name} ({d.code})
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 220 }}>
                    <Input
                      label="Outbreak title"
                      value={outbreakForm.title}
                      onChange={(e) => setOutbreakForm({ ...outbreakForm, title: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 180 }}>
                    <Input
                      label="Outbreak area"
                      value={outbreakForm.area}
                      onChange={(e) => setOutbreakForm({ ...outbreakForm, area: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 120 }}>
                    <Input
                      label="Outbreak cases"
                      type="number"
                      value={outbreakForm.casesCount}
                      onChange={(e) => setOutbreakForm({ ...outbreakForm, casesCount: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 200 }}>
                    <Input
                      label="Outbreak notes"
                      value={outbreakForm.notes}
                      onChange={(e) => setOutbreakForm({ ...outbreakForm, notes: e.target.value })}
                    />
                  </div>
                  <Button size="sm" loading={busy} onClick={() => void submitOutbreak()}>
                    Report outbreak
                  </Button>
                </div>
              </Stack>
            </ContentPanel>
          </Can>

          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Title</TableHead>
                  <TableHead>Disease</TableHead>
                  <TableHead>Area</TableHead>
                  <TableHead>Cases</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Detected</TableHead>
                  <TableHead>Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {outbreaks.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>No outbreak alerts.</TableCell>
                  </TableRow>
                ) : null}
                {outbreaks.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>
                      <strong>{row.title}</strong>
                    </TableCell>
                    <TableCell>{row.diseaseCode}</TableCell>
                    <TableCell>{row.area ?? '-'}</TableCell>
                    <TableCell>{row.casesCount}</TableCell>
                    <TableCell>
                      <Badge size="sm" variant={statusTone(row.status)}>
                        {statusLabel(row.status)}
                      </Badge>
                    </TableCell>
                    <TableCell>{row.detectedAt ? formatIndianDateTime(row.detectedAt) : '-'}</TableCell>
                    <TableCell>
                      {row.status !== 'CLOSED' ? (
                        <Can anyOf={['publichealth:write:case']}>
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void closeOutbreak(row.id)}>
                            Close outbreak
                          </Button>
                        </Can>
                      ) : (
                        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                          Closed {row.closedAt ? formatIndianDate(row.closedAt) : ''}
                        </span>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'National programs' ? (
        <Stack gap={12}>
          <Can anyOf={['publichealth:manage:program']}>
            <ContentPanel>
              <Stack gap={8}>
                <div style={{ fontWeight: 600 }}>Enroll patient in national program</div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                  <div style={{ width: 180 }}>
                    <PatientPicker
                      apiFetch={apiFetch}
                      value={enrollForm.patientId}
                      onChange={(patientId) => setEnrollForm({ ...enrollForm, patientId })}
                    />
                  </div>
                  <div style={{ width: 260 }}>
                    <Select
                      label="Program"
                      value={enrollForm.programCode}
                      onChange={(e) => setEnrollForm({ ...enrollForm, programCode: e.target.value })}
                    >
                      <option value="">Select program</option>
                      {programs.map((p) => (
                        <option key={p.code} value={p.code}>
                          {p.name} ({p.code})
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ width: 180 }}>
                    <Input
                      label="Enrollment number (optional)"
                      value={enrollForm.enrollmentNumber}
                      onChange={(e) => setEnrollForm({ ...enrollForm, enrollmentNumber: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 150 }}>
                    <Input
                      label="Start date"
                      type="date"
                      value={enrollForm.startDate}
                      onChange={(e) => setEnrollForm({ ...enrollForm, startDate: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 160 }}>
                    <Input
                      label="Next review date"
                      type="date"
                      value={enrollForm.nextReviewDate}
                      onChange={(e) => setEnrollForm({ ...enrollForm, nextReviewDate: e.target.value })}
                    />
                  </div>
                  <div style={{ width: 200 }}>
                    <Input
                      label="Enrollment notes"
                      value={enrollForm.notes}
                      onChange={(e) => setEnrollForm({ ...enrollForm, notes: e.target.value })}
                    />
                  </div>
                  <Button size="sm" loading={busy} onClick={() => void submitEnrollment()}>
                    Enroll patient
                  </Button>
                </div>
              </Stack>
            </ContentPanel>
          </Can>

          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Program</TableHead>
                  <TableHead>Patient</TableHead>
                  <TableHead>Enrollment no.</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Start date</TableHead>
                  <TableHead>Next review</TableHead>
                  <TableHead>Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {enrollments.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>No program enrollments.</TableCell>
                  </TableRow>
                ) : null}
                {enrollments.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell>
                      <strong>{row.programName}</strong>
                      <span style={{ marginLeft: 6, fontSize: 12, color: 'var(--sq-fg-muted)' }}>{row.programCode}</span>
                    </TableCell>
                    <TableCell>{row.patientId}</TableCell>
                    <TableCell>{row.enrollmentNumber ?? '-'}</TableCell>
                    <TableCell>
                      <Badge size="sm" variant={statusTone(row.status)}>
                        {statusLabel(row.status)}
                      </Badge>
                    </TableCell>
                    <TableCell>{row.startDate ? formatIndianDate(row.startDate) : '-'}</TableCell>
                    <TableCell>{row.nextReviewDate ? formatIndianDate(row.nextReviewDate) : '-'}</TableCell>
                    <TableCell>
                      <Can anyOf={['publichealth:manage:program']}>
                        <div style={{ width: 160 }}>
                          <Select
                            label="Enrollment status"
                            value={row.status}
                            onChange={(e) => void updateEnrollmentStatus(row.id, e.target.value)}
                          >
                            {ENROLLMENT_STATUSES.map((s) => (
                              <option key={s} value={s}>
                                {statusLabel(s)}
                              </option>
                            ))}
                          </Select>
                        </div>
                      </Can>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}
    </div>
  );
}
