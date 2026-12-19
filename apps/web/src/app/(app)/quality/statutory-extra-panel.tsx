'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { PatientPicker, type PatientOption } from '@/components/patient-picker';

type Row = Record<string, unknown>;
type ApiFetch = <T>(p: string, o?: RequestInit) => Promise<T>;
type ApiFetchRaw = (p: string, o?: RequestInit) => Promise<Response>;

type RegisterConfig = {
  path: string;
  label: string;
  columns: Array<[string, string]>;
  fields: Array<[string, string, string?]>;
  printPath?: (row: Row) => string;
  printLabel?: string;
  portalType?: string;
  note?: string;
};

const CONFIG: Record<string, RegisterConfig> = {
  pcpndt: {
    path: '/statutory/pcpndt',
    label: 'PCPNDT register',
    columns: [
      ['formType', 'Form'],
      ['registrationNumber', 'Registration'],
      ['procedureName', 'Procedure'],
      ['indication', 'Indication'],
      ['referringDoctor', 'Referred by'],
      ['gestationalWeeks', 'Gestational weeks'],
      ['auditStatus', 'Audit'],
    ],
    fields: [
      ['patientId', 'Patient'],
      ['patientName', 'Patient name'],
      ['patientAge', 'Patient age', 'number'],
      ['spouseName', 'Spouse / father name'],
      ['address', 'Address'],
      ['registrationNumber', 'Registration no.'],
      ['clinicRegistration', 'Clinic registration no.'],
      ['procedureName', 'Procedure'],
      ['indication', 'Indication for procedure'],
      ['referringDoctor', 'Referring doctor'],
      ['referredDoctorRegistration', 'Referring doctor registration'],
      ['formType', 'Form (FORM_F/FORM_III/FORM_C)'],
      ['gestationalWeeks', 'Gestational weeks', 'number'],
      ['declaredBy', 'Declared by'],
      ['notes', 'Notes'],
    ],
    printPath: (row) => `/statutory/pcpndt/${String(row.id)}/form-f`,
    printLabel: 'Form F',
    portalType: 'PCPNDT',
    note: 'Form F / Form III declarations; indication and referring doctor are mandatory safeguards.',
  },
  radiation: {
    path: '/statutory/radiation',
    label: 'AERB / radiation register',
    columns: [
      ['equipmentName', 'Equipment'],
      ['licenseNo', 'AERB licence'],
      ['modality', 'Modality'],
      ['exposureDate', 'Exposure date'],
      ['doseValue', 'Dose'],
      ['doseUnit', 'Unit'],
      ['qaStatus', 'QA status'],
    ],
    fields: [
      ['patientId', 'Patient (optional)'],
      ['equipmentName', 'Equipment'],
      ['licenseNo', 'AERB licence no.'],
      ['registrationNumber', 'AERB registration no.'],
      ['equipmentSerial', 'Equipment serial no.'],
      ['modality', 'Modality (XRAY/CT/MRI/... )'],
      ['roomNo', 'Room / installation'],
      ['operatorName', 'Operator'],
      ['installationDate', 'Installation date', 'date'],
      ['exposureDate', 'Exposure date', 'date'],
      ['lastQaDate', 'Last QA date', 'date'],
      ['nextQaDue', 'Next QA due', 'date'],
      ['qaStatus', 'QA status (PASS/FAIL/DUE)'],
      ['doseValue', 'Dose value', 'number'],
      ['doseUnit', 'Dose unit'],
    ],
    printPath: (row) => `/statutory/radiation/${String(row.id)}/aerb-form`,
    printLabel: 'AERB form',
    portalType: 'AERB',
  },
  'clinical-establishment': {
    path: '/statutory/clinical-establishment',
    label: 'Clinical Establishments Act register',
    columns: [
      ['registerType', 'Type'],
      ['title', 'Entry'],
      ['referenceNo', 'Reference'],
      ['validUntil', 'Valid until'],
      ['status', 'Status'],
    ],
    fields: [
      ['registerType', 'Register type (LICENCE/STAFF/EQUIPMENT/SERVICE)'],
      ['title', 'Entry title'],
      ['referenceNo', 'Reference no.'],
      ['authority', 'Authority'],
      ['entryDate', 'Entry date', 'date'],
      ['validUntil', 'Valid until', 'date'],
      ['status', 'Status'],
    ],
  },
  ndps: {
    path: '/statutory/ndps',
    label: 'NDPS register',
    columns: [
      ['drugName', 'Drug'],
      ['transactionType', 'Type'],
      ['quantityIn', 'In'],
      ['quantityOut', 'Out'],
      ['balance', 'Balance'],
      ['witnessName', 'Witness'],
    ],
    fields: [
      ['patientId', 'Patient (optional)'],
      ['drugName', 'Drug name'],
      ['batchNumber', 'Batch no.'],
      ['transactionType', 'Type (RECEIPT/DISPENSING/DESTRUCTION/TRANSFER)'],
      ['quantityIn', 'Quantity in', 'number'],
      ['quantityOut', 'Quantity out', 'number'],
      ['prescriptionNo', 'Prescription no.'],
      ['patientName', 'Patient name'],
      ['prescriber', 'Prescriber'],
      ['witnessName', 'Witness'],
      ['witnessDesignation', 'Witness designation'],
      ['disposalMethod', 'Disposal method'],
    ],
    portalType: 'NDPS',
  },
  'fire-safety': {
    path: '/statutory/fire-safety',
    label: 'Fire safety register',
    columns: [
      ['checkType', 'Check type'],
      ['performedOn', 'Performed on'],
      ['status', 'Status'],
      ['nextDueOn', 'Next due'],
      ['nocNumber', 'NOC no.'],
      ['performedBy', 'Performed by'],
    ],
    fields: [
      ['checkType', 'Check type (INSPECTION/DRILL/EXTINGUISHER/HYDRANT)'],
      ['performedOn', 'Performed on', 'date'],
      ['nextDueOn', 'Next due', 'date'],
      ['performedBy', 'Performed by'],
      ['agency', 'Agency'],
      ['nocNumber', 'Fire NOC no.'],
      ['nocValidUntil', 'Fire NOC valid until', 'date'],
      ['status', 'Status (COMPLIANT/NON_COMPLIANT)'],
      ['observations', 'Observations'],
    ],
  },
  'organ-donation': {
    path: '/statutory/organ-donation',
    label: 'Organ donation register',
    columns: [
      ['organ', 'Organ'],
      ['workflowStatus', 'Workflow'],
      ['donorName', 'Donor'],
      ['recipientRef', 'Recipient ref'],
      ['authorizationNo', 'Authorisation no.'],
      ['authorizedBy', 'Authorized by'],
    ],
    fields: [
      ['donorPatientId', 'Donor patient (optional)'],
      ['organ', 'Organ'],
      ['donorName', 'Donor name'],
      ['donorAge', 'Donor age', 'number'],
      ['donorSex', 'Donor sex'],
      ['nextOfKin', 'Next of kin'],
      ['nextOfKinRelation', 'Next of kin relation'],
      ['recipientRef', 'Recipient ref'],
      ['consentRef', 'Consent ref'],
      ['authorizationNo', 'Authorisation no.'],
      ['authorizedBy', 'Authorized by'],
      ['notes', 'Notes'],
    ],
    printPath: (row) => `/statutory/organ-donation/${String(row.id)}/print`,
    printLabel: 'Print',
  },
};

export function StatutoryExtraPanel({
  apiFetch,
  apiFetchRaw,
  register,
}: {
  apiFetch: ApiFetch;
  apiFetchRaw?: ApiFetchRaw;
  register: string;
}) {
  const cfg = CONFIG[register];
  const [rows, setRows] = useState<Row[]>([]);
  const [form, setForm] = useState<Record<string, string>>({});
  const [pickedPatients, setPickedPatients] = useState<Record<string, PatientOption | null>>({});
  const [auditNotes, setAuditNotes] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    if (!cfg) return;
    try {
      const list = await apiFetch<Row[]>(cfg.path);
      setRows(Array.isArray(list) ? list : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to load ${cfg.label}`);
    }
  }, [apiFetch, cfg]);

  useEffect(() => {
    setForm({});
    setPickedPatients({});
    setAuditNotes({});
    setNotice(null);
    void load();
  }, [load]);

  if (!cfg) return <StatusIndicator tone="critical" label={`Unknown statutory register: ${register}`} />;

  async function submit() {
    if (register === 'pcpndt' && (!form.indication?.trim() || !form.referringDoctor?.trim())) {
      setError('PCPNDT safeguard: indication and referring doctor are required.');
      return;
    }
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const body: Record<string, unknown> = {};
      for (const [key, , type] of cfg.fields) {
        const value = (form[key] ?? '').trim();
        if (!value) continue;
        body[key] = type === 'number' ? Number(value) : value;
      }
      await apiFetch(cfg.path, { method: 'POST', body: JSON.stringify(body) });
      setNotice(`${cfg.label} entry filed`);
      setForm({});
      setPickedPatients({});
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : `Failed to file ${cfg.label} entry`);
    } finally {
      setBusy(false);
    }
  }

  async function exportCsv() {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      const response = await apiFetchRaw(`${cfg.path}/export`);
      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = `${register}.csv`;
      link.click();
      URL.revokeObjectURL(url);
      setNotice(`${cfg.label} exported`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to export CSV');
    } finally {
      setBusy(false);
    }
  }

  async function printRow(row: Row, path?: string) {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      const response = await apiFetchRaw(path ?? cfg.printPath?.(row) ?? '');
      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const win = window.open(url, '_blank');
      if (!win) {
        const link = document.createElement('a');
        link.href = url;
        link.download = `${register}-${String(row.id)}.html`;
        link.click();
      }
      setNotice('Printable form generated.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to generate printable form');
    } finally {
      setBusy(false);
    }
  }

  async function printRegisterForm(path: string, label: string) {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      const blob = await (await apiFetchRaw(path)).blob();
      const url = URL.createObjectURL(blob);
      const win = window.open(url, '_blank');
      if (!win) {
        const link = document.createElement('a');
        link.href = url;
        link.download = `${label}.html`;
        link.click();
      }
      setNotice(`${label} generated.`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to generate printable form');
    } finally {
      setBusy(false);
    }
  }

  async function submitPortal(row: Row) {
    if (!cfg.portalType) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<Row>('/statutory/portal/submissions', {
        method: 'POST',
        body: JSON.stringify({ registerType: cfg.portalType, recordId: String(row.id) }),
      });
      setNotice(`${cfg.portalType} portal hook: ${String(result.status ?? '')} (${String(result.acknowledgementNo ?? '')})`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Portal submission failed');
    } finally {
      setBusy(false);
    }
  }

  async function auditPcpndt(row: Row, status: string) {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/statutory/pcpndt/${String(row.id)}/audit`, {
        method: 'POST',
        body: JSON.stringify({ auditStatus: status, auditNotes: auditNotes[String(row.id)] ?? undefined }),
      });
      setNotice(`PCPNDT record audited: ${status}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'PCPNDT audit failed');
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <ContentPanel>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
          <h2 style={{ margin: 0, fontSize: 16 }}>{cfg.label}</h2>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            {apiFetchRaw ? (
              <>
                {register === 'ndps' ? (
                  <Button size="sm" variant="outline" loading={busy} onClick={() => void printRegisterForm('/statutory/ndps/register/html', 'ndps-register')}>
                    Print NDPS register
                  </Button>
                ) : null}
                <Button variant="outline" loading={busy} onClick={() => void exportCsv()}>
                  Export CSV
                </Button>
              </>
            ) : null}
          </div>
        </div>
        {cfg.note ? <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginBottom: 10 }}>{cfg.note}</div> : null}
        <Can anyOf="qms:write:qms">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            {cfg.fields.map(([key, label, type]) => (
              <div key={key} style={{ width: 220 }}>
                {key.endsWith('PatientId') ? (
                  <PatientPicker
                    apiFetch={apiFetch}
                    label={label}
                    value={pickedPatients[key] ?? null}
                    onSelect={(patient) => {
                      setPickedPatients({ ...pickedPatients, [key]: patient });
                      setForm({ ...form, [key]: patient.id });
                    }}
                    onClear={() => {
                      setPickedPatients({ ...pickedPatients, [key]: null });
                      setForm({ ...form, [key]: '' });
                    }}
                  />
                ) : (
                  <Input
                    label={label}
                    type={type ?? 'text'}
                    value={form[key] ?? ''}
                    onChange={(e) => setForm({ ...form, [key]: e.target.value })}
                  />
                )}
              </div>
            ))}
            <Button loading={busy} onClick={() => void submit()}>
              File entry
            </Button>
          </Stack>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              {cfg.columns.map(([key, label]) => (
                <TableHead key={key}>{label}</TableHead>
              ))}
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows.length === 0 ? (
              <TableRow>
                <TableCell>No entries yet.</TableCell>
              </TableRow>
            ) : (
              rows.map((row, index) => (
                <TableRow key={String(row.id ?? index)}>
                  {cfg.columns.map(([key]) => (
                    <TableCell key={key}>{row[key] === null || row[key] === undefined ? '-' : String(row[key])}</TableCell>
                  ))}
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
                      {apiFetchRaw && cfg.printPath ? (
                        <Button size="sm" variant="outline" loading={busy} onClick={() => void printRow(row)}>
                          {cfg.printLabel ?? 'Print'}
                        </Button>
                      ) : null}
                      {register === 'pcpndt' && apiFetchRaw ? (
                        <Button size="sm" variant="outline" loading={busy} onClick={() => void printRow(row, `/statutory/pcpndt/${String(row.id)}/form-iii`)}>
                          Form III
                        </Button>
                      ) : null}
                      {register === 'pcpndt' ? (
                        <Can anyOf="qms:write:qms">
                          <div style={{ display: 'flex', gap: 6, alignItems: 'center', flexWrap: 'wrap' }}>
                            <div style={{ width: 160 }}>
                              <Input
                                label="Audit notes"
                                value={auditNotes[String(row.id)] ?? ''}
                                onChange={(e) => setAuditNotes({ ...auditNotes, [String(row.id)]: e.target.value })}
                              />
                            </div>
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void auditPcpndt(row, 'PASS')}>
                              Audit pass
                            </Button>
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void auditPcpndt(row, 'FLAGGED')}>
                              Flag
                            </Button>
                          </div>
                        </Can>
                      ) : null}
                      {cfg.portalType ? (
                        <Can anyOf="statutory:manage:portal">
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void submitPortal(row)}>
                            Submit portal
                          </Button>
                        </Can>
                      ) : null}
                    </div>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        {register === 'pcpndt' && apiFetchRaw ? (
          <div style={{ marginTop: 10, display: 'flex', gap: 8 }}>
            <Button size="sm" variant="outline" loading={busy} onClick={() => void printRegisterForm('/statutory/pcpndt/audit/export', 'pcpndt-audit-export')}>
              Export audit CSV
            </Button>
          </div>
        ) : null}
      </ContentPanel>
    </Stack>
  );
}
