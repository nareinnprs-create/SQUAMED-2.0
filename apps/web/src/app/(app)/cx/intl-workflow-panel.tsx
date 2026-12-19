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
  Textarea,
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

interface IntlCaseRow {
  id: string;
  patientId: string;
  country: string;
  language: string;
  interpreterNeeded: boolean;
  status: string;
  notes: string | null;
  visaSupportNeeded: boolean;
  visaStatus: string;
  visaNotes: string | null;
  translatorLanguage: string | null;
  translatorAssigned: string | null;
  translatorContact: string | null;
  airportPickupRequired: boolean;
  airportPickupAt: string | null;
  airportPickupDetails: string | null;
  packageEstimateNeeded: boolean;
  packageEstimateInr: number | null;
  packageNotes: string | null;
  recordsRequested: string | null;
  recordsStatus: string;
  recordsSharedAt: string | null;
  createdAt: string | null;
}

interface WorkflowForm {
  status: string;
  visaSupportNeeded: boolean;
  visaStatus: string;
  visaNotes: string;
  translatorLanguage: string;
  translatorAssigned: string;
  translatorContact: string;
  airportPickupRequired: boolean;
  airportPickupAt: string;
  airportPickupDetails: string;
  packageEstimateNeeded: boolean;
  packageEstimateInr: string;
  packageNotes: string;
  recordsRequested: string;
  recordsStatus: string;
  notes: string;
}

function toLocalInput(value: string | null): string {
  if (!value) return '';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '';
  const offset = date.getTimezoneOffset() * 60000;
  return new Date(date.getTime() - offset).toISOString().slice(0, 16);
}

function formFrom(row: IntlCaseRow): WorkflowForm {
  return {
    status: row.status,
    visaSupportNeeded: row.visaSupportNeeded,
    visaStatus: row.visaStatus,
    visaNotes: row.visaNotes ?? '',
    translatorLanguage: row.translatorLanguage ?? '',
    translatorAssigned: row.translatorAssigned ?? '',
    translatorContact: row.translatorContact ?? '',
    airportPickupRequired: row.airportPickupRequired,
    airportPickupAt: toLocalInput(row.airportPickupAt),
    airportPickupDetails: row.airportPickupDetails ?? '',
    packageEstimateNeeded: row.packageEstimateNeeded,
    packageEstimateInr: row.packageEstimateInr == null ? '' : String(row.packageEstimateInr),
    packageNotes: row.packageNotes ?? '',
    recordsRequested: row.recordsRequested ?? '',
    recordsStatus: row.recordsStatus,
    notes: row.notes ?? '',
  };
}

export function IntlWorkflowPanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const [rows, setRows] = useState<IntlCaseRow[]>([]);
  const [selected, setSelected] = useState<IntlCaseRow | null>(null);
  const [form, setForm] = useState<WorkflowForm | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const data = await apiFetch<IntlCaseRow[]>('/cx/intl-cases/workflow');
      const list = Array.isArray(data) ? data : [];
      setRows(list);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not load international cases');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  function pick(row: IntlCaseRow) {
    setSelected(row);
    setForm(formFrom(row));
    setNotice(null);
  }

  async function save() {
    if (!selected || !form) return;
    setBusy('save');
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/cx/intl-cases/${selected.id}/workflow`, {
        method: 'PUT',
        body: JSON.stringify({
          status: form.status,
          visaSupportNeeded: form.visaSupportNeeded,
          visaStatus: form.visaStatus,
          visaNotes: form.visaNotes || null,
          translatorLanguage: form.translatorLanguage || null,
          translatorAssigned: form.translatorAssigned || null,
          translatorContact: form.translatorContact || null,
          airportPickupRequired: form.airportPickupRequired,
          airportPickupAt: form.airportPickupAt ? new Date(form.airportPickupAt).toISOString() : null,
          airportPickupDetails: form.airportPickupDetails || null,
          packageEstimateNeeded: form.packageEstimateNeeded,
          packageEstimateInr: form.packageEstimateInr.trim() === '' ? null : Number(form.packageEstimateInr),
          packageNotes: form.packageNotes || null,
          recordsRequested: form.recordsRequested || null,
          recordsStatus: form.recordsStatus,
          notes: form.notes || null,
        }),
      });
      setNotice('International desk workflow updated.');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not update international case');
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
          <h2 style={{ margin: 0, fontSize: 16 }}>International patient desk workflow</h2>
          <Button size="sm" variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Patient</TableHead>
              <TableHead>Country / language</TableHead>
              <TableHead>Visa</TableHead>
              <TableHead>Translator</TableHead>
              <TableHead>Airport pickup</TableHead>
              <TableHead>Package estimate</TableHead>
              <TableHead>Records</TableHead>
              <TableHead>Status</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows.length === 0 ? (
              <TableRow>
                <TableCell colSpan={9}>No international cases.</TableCell>
              </TableRow>
            ) : null}
            {rows.map((row) => (
              <TableRow key={row.id}>
                <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                <TableCell>
                  {row.country} - {row.language}
                  {row.interpreterNeeded ? <div style={{ fontSize: 11, color: 'var(--sq-fg-muted)' }}>Interpreter needed</div> : null}
                </TableCell>
                <TableCell>{row.visaSupportNeeded ? row.visaStatus : 'Not required'}</TableCell>
                <TableCell>{row.translatorLanguage ? `${row.translatorAssigned ?? 'Unassigned'} (${row.translatorLanguage})` : '-'}</TableCell>
                <TableCell>{row.airportPickupRequired ? (row.airportPickupAt ? new Date(row.airportPickupAt).toLocaleString() : 'Requested') : '-'}</TableCell>
                <TableCell>{row.packageEstimateInr != null ? `INR ${Number(row.packageEstimateInr).toFixed(2)}` : row.packageEstimateNeeded ? 'Requested' : '-'}</TableCell>
                <TableCell>{row.recordsStatus}</TableCell>
                <TableCell>
                  <Badge variant={row.status === 'CLOSED' ? 'success' : row.status === 'IN_PROGRESS' ? 'information' : 'warning'}>{row.status}</Badge>
                </TableCell>
                <TableCell>
                  <Button size="sm" variant="outline" onClick={() => pick(row)}>
                    Edit
                  </Button>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      {selected && form ? (
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Case workflow - {selected.country} ({selected.patientId.slice(0, 8)})</h2>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12 }}>
            <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
              Case status
              <Select aria-label="Case status" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
                <option value="OPEN">OPEN</option>
                <option value="IN_PROGRESS">IN_PROGRESS</option>
                <option value="CLOSED">CLOSED</option>
              </Select>
            </label>
            <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
              Visa status
              <Select aria-label="Visa status" value={form.visaStatus} onChange={(e) => setForm({ ...form, visaStatus: e.target.value })}>
                <option value="NOT_REQUIRED">NOT_REQUIRED</option>
                <option value="REQUESTED">REQUESTED</option>
                <option value="IN_PROGRESS">IN_PROGRESS</option>
                <option value="APPROVED">APPROVED</option>
                <option value="REJECTED">REJECTED</option>
              </Select>
            </label>
            <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 13, paddingTop: 22 }}>
              <input type="checkbox" checked={form.visaSupportNeeded} onChange={(e) => setForm({ ...form, visaSupportNeeded: e.target.checked })} />
              Visa support needed
            </label>
            <Input label="Translator language" value={form.translatorLanguage} onChange={(e) => setForm({ ...form, translatorLanguage: e.target.value })} />
            <Input label="Translator assigned" value={form.translatorAssigned} onChange={(e) => setForm({ ...form, translatorAssigned: e.target.value })} />
            <Input label="Translator contact" value={form.translatorContact} onChange={(e) => setForm({ ...form, translatorContact: e.target.value })} />
            <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 13, paddingTop: 22 }}>
              <input type="checkbox" checked={form.airportPickupRequired} onChange={(e) => setForm({ ...form, airportPickupRequired: e.target.checked })} />
              Airport pickup required
            </label>
            <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
              Airport pickup date/time
              <Input type="datetime-local" value={form.airportPickupAt} onChange={(e) => setForm({ ...form, airportPickupAt: e.target.value })} />
            </label>
            <Input label="Airport / flight details" value={form.airportPickupDetails} onChange={(e) => setForm({ ...form, airportPickupDetails: e.target.value })} />
            <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 13, paddingTop: 22 }}>
              <input type="checkbox" checked={form.packageEstimateNeeded} onChange={(e) => setForm({ ...form, packageEstimateNeeded: e.target.checked })} />
              Package estimate needed
            </label>
            <Input label="Package estimate (INR)" type="number" value={form.packageEstimateInr} onChange={(e) => setForm({ ...form, packageEstimateInr: e.target.value })} />
            <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
              Records status
              <Select aria-label="Records status" value={form.recordsStatus} onChange={(e) => setForm({ ...form, recordsStatus: e.target.value })}>
                <option value="NOT_REQUESTED">NOT_REQUESTED</option>
                <option value="REQUESTED">REQUESTED</option>
                <option value="IN_PROGRESS">IN_PROGRESS</option>
                <option value="SHARED">SHARED</option>
              </Select>
            </label>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: 12, marginTop: 12 }}>
            <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
              Visa notes
              <Textarea rows={2} aria-label="Visa notes" value={form.visaNotes} onChange={(e) => setForm({ ...form, visaNotes: e.target.value })} />
            </label>
            <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
              Package notes
              <Textarea rows={2} aria-label="Package notes" value={form.packageNotes} onChange={(e) => setForm({ ...form, packageNotes: e.target.value })} />
            </label>
            <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
              Records requested / shared
              <Textarea rows={2} aria-label="Records requested" value={form.recordsRequested} onChange={(e) => setForm({ ...form, recordsRequested: e.target.value })} />
            </label>
            <label style={{ display: 'grid', gap: 4, fontSize: 12 }}>
              General notes
              <Textarea rows={2} aria-label="General notes" value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} />
            </label>
          </div>
          <Can anyOf="cx:write:cx">
            <div style={{ marginTop: 12 }}>
              <Button loading={busy === 'save'} onClick={() => void save()}>
                Save workflow
              </Button>
            </div>
          </Can>
        </ContentPanel>
      ) : null}
    </Stack>
  );
}
