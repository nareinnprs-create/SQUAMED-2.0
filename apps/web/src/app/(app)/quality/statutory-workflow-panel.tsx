'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';

type Row = Record<string, unknown>;
type ApiFetch = <T>(p: string, o?: RequestInit) => Promise<T>;
type ApiFetchRaw = (p: string, o?: RequestInit) => Promise<Response>;

const LICENCE_TYPES = ['CLINICAL_ESTABLISHMENT', 'FIRE_NOC', 'AERB', 'DRUG_LICENCE', 'PCPNDT_REGISTRATION', 'BMW_AUTHORISATION'];
const BIN_COLORS = ['YELLOW', 'RED', 'WHITE', 'BLUE'];
const ORGAN_STATUSES = ['NOTIFIED', 'CONSENTED', 'RETRIEVED', 'TRANSPLANTED', 'DECLINED', 'CLOSED'];

function triggerDownload(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  link.click();
  URL.revokeObjectURL(url);
}

async function openHtml(response: Response) {
  const blob = await response.blob();
  const url = URL.createObjectURL(blob);
  const win = window.open(url, '_blank');
  if (!win) triggerDownload(blob, 'print.html');
}

export function StatutoryWorkflowPanel({ apiFetch, apiFetchRaw }: { apiFetch: ApiFetch; apiFetchRaw?: ApiFetchRaw }) {
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [licences, setLicences] = useState<Row[]>([]);
  const [alerts, setAlerts] = useState<Row[]>([]);
  const [pack, setPack] = useState<Row | null>(null);
  const [licenceForm, setLicenceForm] = useState({
    licenceType: 'CLINICAL_ESTABLISHMENT',
    licenceNumber: '',
    authority: '',
    holderName: '',
    issuedOn: '',
    validUntil: '',
    reminderDaysBefore: '60',
    documentRef: '',
    notes: '',
  });

  const [bins, setBins] = useState<Row[]>([]);
  const [collections, setCollections] = useState<Row[]>([]);
  const [manifests, setManifests] = useState<Row[]>([]);
  const [transports, setTransports] = useState<Row[]>([]);
  const [annualReturn, setAnnualReturn] = useState<Row | null>(null);
  const [binForm, setBinForm] = useState({ binCode: '', color: 'YELLOW', category: '', department: '', location: '', capacityKg: '' });
  const [collectionForm, setCollectionForm] = useState({ binId: '', weightKg: '', collectedBy: '', barcode: '', manifestId: '', notes: '' });
  const [manifestForm, setManifestForm] = useState({ manifestNumber: '', cbwtfName: '', cbwtfAuthorizationNo: '', periodFrom: '', periodTo: '', notes: '' });
  const [transportForm, setTransportForm] = useState({ manifestId: '', vehicleNumber: '', driverName: '', transporterName: '', destinationCbwtf: '', notes: '' });

  const [transplantLicences, setTransplantLicences] = useState<Row[]>([]);
  const [coordinators, setCoordinators] = useState<Row[]>([]);
  const [organRows, setOrganRows] = useState<Row[]>([]);
  const [tLicenceForm, setTLicenceForm] = useState({ licenceNumber: '', licenceType: 'TRANSPLANT_CENTRE', authority: '', validFrom: '', validUntil: '', notes: '' });
  const [coordinatorForm, setCoordinatorForm] = useState({
    fullName: '',
    role: 'TRANSPLANT_COORDINATOR',
    registrationNo: '',
    contactPhone: '',
    email: '',
    trainingCompletedOn: '',
    appointmentOrderNo: '',
    validUntil: '',
  });
  const [organForm, setOrganForm] = useState({
    organId: '',
    status: 'NOTIFIED',
    recipientRef: '',
    consentRef: '',
    transplantLicenceId: '',
    coordinatorId: '',
    authorizationNo: '',
    certifiedBy: '',
    notes: '',
  });

  const [submissions, setSubmissions] = useState<Row[]>([]);

  const load = useCallback(async () => {
    const [lic, al, pk, bn, col, man, tr, ar, tl, co, og, sub] = await Promise.all([
      apiFetch<Row[]>('/statutory/licences').catch(() => [] as Row[]),
      apiFetch<Row[]>('/statutory/licences/alerts').catch(() => [] as Row[]),
      apiFetch<Row>('/statutory/inspection-evidence-pack').catch(() => null),
      apiFetch<Row[]>('/statutory/bmw/bins').catch(() => [] as Row[]),
      apiFetch<Row[]>('/statutory/bmw/collections').catch(() => [] as Row[]),
      apiFetch<Row[]>('/statutory/bmw/manifests').catch(() => [] as Row[]),
      apiFetch<Row[]>('/statutory/bmw/transports').catch(() => [] as Row[]),
      apiFetch<Row>('/statutory/bmw/annual-return').catch(() => null),
      apiFetch<Row[]>('/statutory/transplant/licences').catch(() => [] as Row[]),
      apiFetch<Row[]>('/statutory/transplant/coordinators').catch(() => [] as Row[]),
      apiFetch<Row[]>('/statutory/organ-donation').catch(() => [] as Row[]),
      apiFetch<Row[]>('/statutory/portal/submissions').catch(() => [] as Row[]),
    ]);
    setLicences(Array.isArray(lic) ? lic : []);
    setAlerts(Array.isArray(al) ? al : []);
    setPack(pk);
    setBins(Array.isArray(bn) ? bn : []);
    setCollections(Array.isArray(col) ? col : []);
    setManifests(Array.isArray(man) ? man : []);
    setTransports(Array.isArray(tr) ? tr : []);
    setAnnualReturn(ar);
    setTransplantLicences(Array.isArray(tl) ? tl : []);
    setCoordinators(Array.isArray(co) ? co : []);
    setOrganRows(Array.isArray(og) ? og : []);
    setSubmissions(Array.isArray(sub) ? sub : []);
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function act(action: () => Promise<unknown>, message: string) {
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

  async function createLicence() {
    await act(
      () =>
        apiFetch('/statutory/licences', {
          method: 'POST',
          body: JSON.stringify({
            licenceType: licenceForm.licenceType,
            licenceNumber: licenceForm.licenceNumber.trim(),
            authority: licenceForm.authority.trim() || undefined,
            holderName: licenceForm.holderName.trim() || undefined,
            issuedOn: licenceForm.issuedOn || undefined,
            validUntil: licenceForm.validUntil || undefined,
            reminderDaysBefore: Number(licenceForm.reminderDaysBefore || 60),
            documentRef: licenceForm.documentRef.trim() || undefined,
            notes: licenceForm.notes.trim() || undefined,
          }),
        }),
      'Statutory licence saved and expiry alerts evaluated',
    );
    setLicenceForm({ ...licenceForm, licenceNumber: '', authority: '', holderName: '', issuedOn: '', validUntil: '', documentRef: '', notes: '' });
  }

  async function updateLicenceStatus(row: Row, status: string) {
    await act(() => apiFetch(`/statutory/licences/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify({ status }) }), `Licence marked ${status}`);
  }

  async function renewLicence(row: Row) {
    const validUntil = window.prompt('New validity date (yyyy-MM-dd)?') ?? '';
    if (!/^\d{4}-\d{2}-\d{2}$/.test(validUntil)) {
      setError('Enter a valid date in yyyy-MM-dd format.');
      return;
    }
    await act(
      () =>
        apiFetch(`/statutory/licences/${String(row.id)}`, {
          method: 'PATCH',
          body: JSON.stringify({ validUntil, status: 'ACTIVE' }),
        }),
      'Licence renewed and alerts re-evaluated',
    );
  }

  async function createBin() {
    await act(
      () =>
        apiFetch('/statutory/bmw/bins', {
          method: 'POST',
          body: JSON.stringify({
            binCode: binForm.binCode.trim(),
            color: binForm.color,
            category: binForm.category.trim(),
            department: binForm.department.trim() || undefined,
            location: binForm.location.trim() || undefined,
            capacityKg: binForm.capacityKg ? Number(binForm.capacityKg) : undefined,
          }),
        }),
      'BMW colour bin added',
    );
    setBinForm({ ...binForm, binCode: '', category: '', location: '', capacityKg: '' });
  }

  async function logCollection() {
    await act(
      () =>
        apiFetch('/statutory/bmw/collections', {
          method: 'POST',
          body: JSON.stringify({
            binId: collectionForm.binId || undefined,
            weightKg: Number(collectionForm.weightKg),
            collectedBy: collectionForm.collectedBy.trim() || undefined,
            barcode: collectionForm.barcode.trim() || undefined,
            manifestId: collectionForm.manifestId || undefined,
            notes: collectionForm.notes.trim() || undefined,
          }),
        }),
      'BMW collection logged',
    );
    setCollectionForm({ ...collectionForm, weightKg: '', barcode: '', notes: '' });
  }

  async function createManifest() {
    await act(
      () =>
        apiFetch('/statutory/bmw/manifests', {
          method: 'POST',
          body: JSON.stringify({
            manifestNumber: manifestForm.manifestNumber.trim() || undefined,
            cbwtfName: manifestForm.cbwtfName.trim(),
            cbwtfAuthorizationNo: manifestForm.cbwtfAuthorizationNo.trim() || undefined,
            periodFrom: manifestForm.periodFrom || undefined,
            periodTo: manifestForm.periodTo || undefined,
            notes: manifestForm.notes.trim() || undefined,
          }),
        }),
      'BMW manifest created',
    );
    setManifestForm({ manifestNumber: '', cbwtfName: '', cbwtfAuthorizationNo: '', periodFrom: '', periodTo: '', notes: '' });
  }

  async function assignCollection(manifestId: string, collectionId: string) {
    await act(() => apiFetch(`/statutory/bmw/manifests/${manifestId}/collections/${collectionId}`, { method: 'POST', body: '{}' }), 'Collection assigned to manifest');
  }

  async function startTransport() {
    await act(
      () =>
        apiFetch('/statutory/bmw/transports', {
          method: 'POST',
          body: JSON.stringify({
            manifestId: transportForm.manifestId,
            vehicleNumber: transportForm.vehicleNumber.trim(),
            driverName: transportForm.driverName.trim() || undefined,
            transporterName: transportForm.transporterName.trim() || undefined,
            destinationCbwtf: transportForm.destinationCbwtf.trim() || undefined,
            notes: transportForm.notes.trim() || undefined,
          }),
        }),
      'BMW transport trip started',
    );
    setTransportForm({ ...transportForm, vehicleNumber: '', driverName: '', destinationCbwtf: '', notes: '' });
  }

  async function completeTransport(id: string) {
    const receivedBy = window.prompt('CBWTF representative receiving the waste?') ?? '';
    await act(() => apiFetch(`/statutory/bmw/transports/${id}/complete`, { method: 'POST', body: JSON.stringify({ receivedBy: receivedBy || undefined }) }), 'Transport delivered and manifest handed over');
  }

  async function printManifest(id: string) {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      await openHtml(await apiFetchRaw(`/statutory/bmw/manifests/${id}/print`));
      setNotice('BMW manifest generated for printing.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to print manifest');
    } finally {
      setBusy(false);
    }
  }

  async function printAnnualReturn() {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      await openHtml(await apiFetchRaw('/statutory/bmw/annual-return/html'));
      setNotice('BMW annual return generated for printing.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to print annual return');
    } finally {
      setBusy(false);
    }
  }

  async function printInspectionPack() {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      await openHtml(await apiFetchRaw('/statutory/inspection-evidence-pack/html'));
      setNotice('Inspection evidence pack generated for printing.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to print evidence pack');
    } finally {
      setBusy(false);
    }
  }

  async function downloadCsv(path: string, filename: string) {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      triggerDownload(await (await apiFetchRaw(path)).blob(), filename);
      setNotice(`Exported ${filename}`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to export');
    } finally {
      setBusy(false);
    }
  }

  async function createTransplantLicence() {
    await act(
      () =>
        apiFetch('/statutory/transplant/licences', {
          method: 'POST',
          body: JSON.stringify({
            licenceNumber: tLicenceForm.licenceNumber.trim(),
            licenceType: tLicenceForm.licenceType,
            authority: tLicenceForm.authority.trim() || undefined,
            validFrom: tLicenceForm.validFrom || undefined,
            validUntil: tLicenceForm.validUntil || undefined,
            notes: tLicenceForm.notes.trim() || undefined,
          }),
        }),
      'Transplant licence recorded',
    );
    setTLicenceForm({ ...tLicenceForm, licenceNumber: '', authority: '', validFrom: '', validUntil: '', notes: '' });
  }

  async function createCoordinator() {
    await act(
      () =>
        apiFetch('/statutory/transplant/coordinators', {
          method: 'POST',
          body: JSON.stringify({
            fullName: coordinatorForm.fullName.trim(),
            role: coordinatorForm.role,
            registrationNo: coordinatorForm.registrationNo.trim() || undefined,
            contactPhone: coordinatorForm.contactPhone.trim() || undefined,
            email: coordinatorForm.email.trim() || undefined,
            trainingCompletedOn: coordinatorForm.trainingCompletedOn || undefined,
            appointmentOrderNo: coordinatorForm.appointmentOrderNo.trim() || undefined,
            validUntil: coordinatorForm.validUntil || undefined,
          }),
        }),
      'Transplant coordinator recorded',
    );
    setCoordinatorForm({ ...coordinatorForm, fullName: '', registrationNo: '', contactPhone: '', email: '', appointmentOrderNo: '' });
  }

  async function advanceOrgan() {
    if (!organForm.organId) return;
    await act(
      () =>
        apiFetch(`/statutory/organ-donation/${organForm.organId}/workflow`, {
          method: 'POST',
          body: JSON.stringify({
            status: organForm.status,
            recipientRef: organForm.recipientRef.trim() || undefined,
            consentRef: organForm.consentRef.trim() || undefined,
            transplantLicenceId: organForm.transplantLicenceId || undefined,
            coordinatorId: organForm.coordinatorId || undefined,
            authorizationNo: organForm.authorizationNo.trim() || undefined,
            certifiedBy: organForm.certifiedBy.trim() || undefined,
            notes: organForm.notes.trim() || undefined,
          }),
        }),
      `Organ workflow advanced to ${organForm.status}`,
    );
    setOrganForm({ ...organForm, recipientRef: '', consentRef: '', authorizationNo: '', certifiedBy: '', notes: '' });
  }

  async function printOrgan(id: string) {
    if (!apiFetchRaw) return;
    setBusy(true);
    setError(null);
    try {
      await openHtml(await apiFetchRaw(`/statutory/organ-donation/${id}/print`));
      setNotice('Organ donation authorisation generated for printing.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to print organ record');
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <ContentPanel>
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap', alignItems: 'center', marginBottom: 10 }}>
          <h2 style={{ margin: 0, fontSize: 16 }}>Statutory licences &amp; expiry alerting</h2>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Can anyOf="statutory:read:licence">
              {apiFetchRaw ? (
                <>
                  <Button size="sm" variant="outline" loading={busy} onClick={() => void printInspectionPack()}>
                    Print inspection evidence pack
                  </Button>
                  <Button size="sm" variant="outline" loading={busy} onClick={() => void downloadCsv('/statutory/licences/export', 'licences.csv')}>
                    Export licences CSV
                  </Button>
                </>
              ) : null}
            </Can>
            <Button size="sm" variant="outline" loading={busy} onClick={() => void load()}>
              Refresh
            </Button>
          </div>
        </div>
        <Can anyOf="statutory:manage:licence">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 190 }}>
              <Select label="Licence type" value={licenceForm.licenceType} onChange={(e) => setLicenceForm({ ...licenceForm, licenceType: e.target.value })}>
                {LICENCE_TYPES.map((type) => (
                  <option key={type} value={type}>
                    {type}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 170 }}>
              <Input label="Licence number" value={licenceForm.licenceNumber} onChange={(e) => setLicenceForm({ ...licenceForm, licenceNumber: e.target.value })} />
            </div>
            <div style={{ width: 170 }}>
              <Input label="Authority" value={licenceForm.authority} onChange={(e) => setLicenceForm({ ...licenceForm, authority: e.target.value })} />
            </div>
            <div style={{ width: 170 }}>
              <Input label="Holder" value={licenceForm.holderName} onChange={(e) => setLicenceForm({ ...licenceForm, holderName: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Issued on" type="date" value={licenceForm.issuedOn} onChange={(e) => setLicenceForm({ ...licenceForm, issuedOn: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Valid until" type="date" value={licenceForm.validUntil} onChange={(e) => setLicenceForm({ ...licenceForm, validUntil: e.target.value })} />
            </div>
            <div style={{ width: 110 }}>
              <Input label="Remind days" value={licenceForm.reminderDaysBefore} onChange={(e) => setLicenceForm({ ...licenceForm, reminderDaysBefore: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!licenceForm.licenceNumber.trim()} onClick={() => void createLicence()}>
              Add licence
            </Button>
          </Stack>
        </Can>
        {alerts.length > 0 ? (
          <Stack gap={6} style={{ marginBottom: 12 }}>
            {alerts.map((alert) => (
              <div key={String(alert.id)} style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                <StatusIndicator tone={String(alert.alertType) === 'EXPIRED' ? 'critical' : 'warning'} label={`${String(alert.alertType)}: ${String(alert.message)}`} />
                <Can anyOf="statutory:manage:licence">
                  {!alert.acknowledged ? (
                    <Button
                      size="sm"
                      variant="outline"
                      loading={busy}
                      onClick={() => void act(() => apiFetch(`/statutory/licences/alerts/${String(alert.id)}/acknowledge`, { method: 'POST', body: '{}' }), 'Expiry alert acknowledged')}
                    >
                      Acknowledge
                    </Button>
                  ) : null}
                </Can>
              </div>
            ))}
          </Stack>
        ) : null}
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Type</TableHead>
              <TableHead>Number</TableHead>
              <TableHead>Authority</TableHead>
              <TableHead>Valid until</TableHead>
              <TableHead>Remind days</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {licences.length === 0 ? (
              <TableRow>
                <TableCell>No statutory licences recorded yet.</TableCell>
              </TableRow>
            ) : (
              licences.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.licenceType ?? '')}</TableCell>
                  <TableCell>{String(row.licenceNumber ?? '')}</TableCell>
                  <TableCell>{String(row.authority ?? '-')}</TableCell>
                  <TableCell>{String(row.validUntil ?? '-')}</TableCell>
                  <TableCell>{String(row.reminderDaysBefore ?? '')}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>
                    <Can anyOf="statutory:manage:licence">
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <Button size="sm" variant="outline" loading={busy} onClick={() => void renewLicence(row)}>
                          Renew
                        </Button>
                        {row.status !== 'ACTIVE' ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void updateLicenceStatus(row, 'ACTIVE')}>
                            Mark active
                          </Button>
                        ) : null}
                        {row.status === 'ACTIVE' ? (
                          <Button size="sm" variant="outline" loading={busy} onClick={() => void updateLicenceStatus(row, 'RENEWAL_DUE')}>
                            Renewal due
                          </Button>
                        ) : null}
                      </div>
                    </Can>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        {pack ? (
          <div style={{ marginTop: 10, fontSize: 13 }}>
            Inspection evidence pack: <strong>{String(pack.ready ?? 0)}</strong> ready, <strong>{String(pack.gaps ?? 0)}</strong> gap(s)/partial.
            {(Array.isArray(pack.checklist) ? (pack.checklist as Row[]) : [])
              .filter((item) => String(item.status) !== 'READY')
              .slice(0, 6)
              .map((item) => (
                <div key={String(item.item)} style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                  {String(item.status)}: {String(item.item)}
                </div>
              ))}
          </div>
        ) : null}
      </ContentPanel>

      <ContentPanel>
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>BMW colour-bin, collection, transport &amp; manifest workflow</h2>
        <Can anyOf="statutory:manage:bmw">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 130 }}>
              <Input label="Bin code" value={binForm.binCode} onChange={(e) => setBinForm({ ...binForm, binCode: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Select label="Colour" value={binForm.color} onChange={(e) => setBinForm({ ...binForm, color: e.target.value })}>
                {BIN_COLORS.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 170 }}>
              <Input label="Category" value={binForm.category} onChange={(e) => setBinForm({ ...binForm, category: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Department" value={binForm.department} onChange={(e) => setBinForm({ ...binForm, department: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Input label="Capacity kg" value={binForm.capacityKg} onChange={(e) => setBinForm({ ...binForm, capacityKg: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!binForm.binCode.trim() || !binForm.category.trim()} onClick={() => void createBin()}>
              Add bin
            </Button>
          </Stack>
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 220 }}>
              <Select label="Collection from bin" value={collectionForm.binId} onChange={(e) => setCollectionForm({ ...collectionForm, binId: e.target.value })}>
                <option value="">Select bin (or use colour/category)</option>
                {bins.map((b) => (
                  <option key={String(b.id)} value={String(b.id)}>
                    {String(b.binCode)} · {String(b.color)} · {String(b.category)}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 110 }}>
              <Input label="Weight kg" value={collectionForm.weightKg} onChange={(e) => setCollectionForm({ ...collectionForm, weightKg: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Collected by" value={collectionForm.collectedBy} onChange={(e) => setCollectionForm({ ...collectionForm, collectedBy: e.target.value })} />
            </div>
            <div style={{ width: 170 }}>
              <Select label="Manifest (optional)" value={collectionForm.manifestId} onChange={(e) => setCollectionForm({ ...collectionForm, manifestId: e.target.value })}>
                <option value="">No manifest yet</option>
                {manifests.map((m) => (
                  <option key={String(m.id)} value={String(m.id)}>
                    {String(m.manifestNumber)} ({String(m.status)})
                  </option>
                ))}
              </Select>
            </div>
            <Button loading={busy} disabled={!collectionForm.binId || !collectionForm.weightKg} onClick={() => void logCollection()}>
              Log collection
            </Button>
          </Stack>
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 170 }}>
              <Input label="Manifest no. (optional)" value={manifestForm.manifestNumber} onChange={(e) => setManifestForm({ ...manifestForm, manifestNumber: e.target.value })} />
            </div>
            <div style={{ width: 200 }}>
              <Input label="CBWTF name" value={manifestForm.cbwtfName} onChange={(e) => setManifestForm({ ...manifestForm, cbwtfName: e.target.value })} />
            </div>
            <div style={{ width: 180 }}>
              <Input label="CBWTF authorisation no." value={manifestForm.cbwtfAuthorizationNo} onChange={(e) => setManifestForm({ ...manifestForm, cbwtfAuthorizationNo: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Period from" type="date" value={manifestForm.periodFrom} onChange={(e) => setManifestForm({ ...manifestForm, periodFrom: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Period to" type="date" value={manifestForm.periodTo} onChange={(e) => setManifestForm({ ...manifestForm, periodTo: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!manifestForm.cbwtfName.trim()} onClick={() => void createManifest()}>
              Create manifest
            </Button>
          </Stack>
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 220 }}>
              <Select label="Transport manifest" value={transportForm.manifestId} onChange={(e) => setTransportForm({ ...transportForm, manifestId: e.target.value })}>
                <option value="">Select manifest</option>
                {manifests.filter((m) => String(m.status) !== 'HANDED_OVER').map((m) => (
                  <option key={String(m.id)} value={String(m.id)}>
                    {String(m.manifestNumber)} ({String(m.status)})
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 140 }}>
              <Input label="Vehicle no." value={transportForm.vehicleNumber} onChange={(e) => setTransportForm({ ...transportForm, vehicleNumber: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Driver" value={transportForm.driverName} onChange={(e) => setTransportForm({ ...transportForm, driverName: e.target.value })} />
            </div>
            <div style={{ width: 170 }}>
              <Input label="Transporter" value={transportForm.transporterName} onChange={(e) => setTransportForm({ ...transportForm, transporterName: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!transportForm.manifestId || !transportForm.vehicleNumber.trim()} onClick={() => void startTransport()}>
              Start transport
            </Button>
          </Stack>
        </Can>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
          {apiFetchRaw ? (
            <>
              <Button size="sm" variant="outline" loading={busy} onClick={() => void printAnnualReturn()}>
                Print BMW annual return
              </Button>
              <Button size="sm" variant="outline" loading={busy} onClick={() => void downloadCsv('/statutory/bmw/annual-return/export', 'bmw-annual-return.csv')}>
                Export BMW annual return CSV
              </Button>
            </>
          ) : null}
        </div>
        {annualReturn ? (
          <div style={{ fontSize: 13, marginBottom: 10 }}>
            Annual return {String(annualReturn.year)}: {String(annualReturn.totalCollections ?? 0)} collection(s), {String(annualReturn.totalWeightKg ?? 0)} kg, {String(annualReturn.manifests ?? 0)} manifest(s), {String(annualReturn.transportTrips ?? 0)} trip(s).
          </div>
        ) : null}
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Bin</TableHead>
              <TableHead>Colour</TableHead>
              <TableHead>Category</TableHead>
              <TableHead>Department</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Last collected</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {bins.length === 0 ? (
              <TableRow>
                <TableCell>No BMW bins.</TableCell>
              </TableRow>
            ) : (
              bins.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.binCode ?? '')}</TableCell>
                  <TableCell>{String(row.color ?? '')}</TableCell>
                  <TableCell>{String(row.category ?? '')}</TableCell>
                  <TableCell>{String(row.department ?? '-')}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>{row.lastCollectedAt ? new Date(String(row.lastCollectedAt)).toLocaleString() : '-'}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        <h3 style={{ margin: '14px 0 6px', fontSize: 14 }}>Collections</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>When</TableHead>
              <TableHead>Bin</TableHead>
              <TableHead>Colour / category</TableHead>
              <TableHead>Weight kg</TableHead>
              <TableHead>Barcode</TableHead>
              <TableHead>Manifest</TableHead>
              <TableHead>Assign</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {collections.length === 0 ? (
              <TableRow>
                <TableCell>No collections.</TableCell>
              </TableRow>
            ) : (
              collections.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{row.collectedAt ? new Date(String(row.collectedAt)).toLocaleString() : '-'}</TableCell>
                  <TableCell>{String(row.binCode ?? '-')}</TableCell>
                  <TableCell>
                    {String(row.color ?? '')} / {String(row.category ?? '')}
                  </TableCell>
                  <TableCell>{String(row.weightKg ?? '')}</TableCell>
                  <TableCell>{String(row.barcode ?? '')}</TableCell>
                  <TableCell>{row.manifestId ? String(row.manifestId).slice(0, 8) : '-'}</TableCell>
                  <TableCell>
                    <Can anyOf="statutory:manage:bmw">
                      {!row.manifestId && manifests.length > 0 ? (
                        <Select
                          aria-label="Assign collection to manifest"
                          value=""
                          onChange={(e) => {
                            if (e.target.value) void assignCollection(e.target.value, String(row.id));
                          }}
                        >
                          <option value="">Assign to manifest...</option>
                          {manifests.filter((m) => String(m.status) !== 'HANDED_OVER').map((m) => (
                            <option key={String(m.id)} value={String(m.id)}>
                              {String(m.manifestNumber)}
                            </option>
                          ))}
                        </Select>
                      ) : (
                        '-'
                      )}
                    </Can>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        <h3 style={{ margin: '14px 0 6px', fontSize: 14 }}>Manifests &amp; transport</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Manifest</TableHead>
              <TableHead>CBWTF</TableHead>
              <TableHead>Period</TableHead>
              <TableHead>Weight kg</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {manifests.length === 0 ? (
              <TableRow>
                <TableCell>No manifests.</TableCell>
              </TableRow>
            ) : (
              manifests.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.manifestNumber ?? '')}</TableCell>
                  <TableCell>{String(row.cbwtfName ?? '')}</TableCell>
                  <TableCell>
                    {String(row.periodFrom ?? '-')} to {String(row.periodTo ?? '-')}
                  </TableCell>
                  <TableCell>{String(row.totalWeightKg ?? '')}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      {apiFetchRaw ? (
                        <Button size="sm" variant="outline" loading={busy} onClick={() => void printManifest(String(row.id))}>
                          Print
                        </Button>
                      ) : null}
                      <Can anyOf="statutory:manage:portal">
                        <Button
                          size="sm"
                          variant="outline"
                          loading={busy}
                          onClick={() =>
                            void act(
                              () =>
                                apiFetch('/statutory/portal/submissions', {
                                  method: 'POST',
                                  body: JSON.stringify({ registerType: 'BMW', recordId: String(row.id) }),
                                }),
                              'BMW manifest submitted to portal hook',
                            )
                          }
                        >
                          Submit portal
                        </Button>
                      </Can>
                    </div>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Vehicle</TableHead>
              <TableHead>Manifest</TableHead>
              <TableHead>Driver / transporter</TableHead>
              <TableHead>Started</TableHead>
              <TableHead>Reached</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {transports.length === 0 ? (
              <TableRow>
                <TableCell>No transport trips.</TableCell>
              </TableRow>
            ) : (
              transports.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.vehicleNumber ?? '')}</TableCell>
                  <TableCell>{String(row.manifestId ?? '').slice(0, 8)}</TableCell>
                  <TableCell>
                    {String(row.driverName ?? '-')} / {String(row.transporterName ?? '-')}
                  </TableCell>
                  <TableCell>{row.startedAt ? new Date(String(row.startedAt)).toLocaleString() : '-'}</TableCell>
                  <TableCell>{row.reachedAt ? new Date(String(row.reachedAt)).toLocaleString() : '-'}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>
                    <Can anyOf="statutory:manage:bmw">
                      {row.status !== 'DELIVERED' ? (
                        <Button size="sm" variant="outline" loading={busy} onClick={() => void completeTransport(String(row.id))}>
                          Mark delivered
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
        <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Organ transplant coordinator &amp; licence workflow</h2>
        <Can anyOf="statutory:manage:transplant">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 150 }}>
              <Input label="Transplant licence no." value={tLicenceForm.licenceNumber} onChange={(e) => setTLicenceForm({ ...tLicenceForm, licenceNumber: e.target.value })} />
            </div>
            <div style={{ width: 170 }}>
              <Input label="Authority" value={tLicenceForm.authority} onChange={(e) => setTLicenceForm({ ...tLicenceForm, authority: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Valid from" type="date" value={tLicenceForm.validFrom} onChange={(e) => setTLicenceForm({ ...tLicenceForm, validFrom: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Valid until" type="date" value={tLicenceForm.validUntil} onChange={(e) => setTLicenceForm({ ...tLicenceForm, validUntil: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!tLicenceForm.licenceNumber.trim()} onClick={() => void createTransplantLicence()}>
              Add transplant licence
            </Button>
          </Stack>
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 180 }}>
              <Input label="Coordinator name" value={coordinatorForm.fullName} onChange={(e) => setCoordinatorForm({ ...coordinatorForm, fullName: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Registration no." value={coordinatorForm.registrationNo} onChange={(e) => setCoordinatorForm({ ...coordinatorForm, registrationNo: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Phone" value={coordinatorForm.contactPhone} onChange={(e) => setCoordinatorForm({ ...coordinatorForm, contactPhone: e.target.value })} />
            </div>
            <div style={{ width: 170 }}>
              <Input label="Email" value={coordinatorForm.email} onChange={(e) => setCoordinatorForm({ ...coordinatorForm, email: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Input label="Training on" type="date" value={coordinatorForm.trainingCompletedOn} onChange={(e) => setCoordinatorForm({ ...coordinatorForm, trainingCompletedOn: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Valid until" type="date" value={coordinatorForm.validUntil} onChange={(e) => setCoordinatorForm({ ...coordinatorForm, validUntil: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!coordinatorForm.fullName.trim()} onClick={() => void createCoordinator()}>
              Add coordinator
            </Button>
          </Stack>
        </Can>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: 12, marginBottom: 12 }}>
          <div>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginBottom: 4 }}>Transplant licences</div>
            {transplantLicences.length === 0 ? <span style={{ fontSize: 13 }}>None recorded.</span> : transplantLicences.map((l) => (
              <div key={String(l.id)} style={{ fontSize: 13 }}>
                {String(l.licenceNumber)} · {String(l.status)} · valid till {String(l.validUntil ?? '-')}
              </div>
            ))}
          </div>
          <div>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginBottom: 4 }}>Coordinators</div>
            {coordinators.length === 0 ? <span style={{ fontSize: 13 }}>None recorded.</span> : coordinators.map((c) => (
              <div key={String(c.id)} style={{ fontSize: 13 }}>
                {String(c.fullName)} · {String(c.role)} · {String(c.status)}
              </div>
            ))}
          </div>
        </div>
        <Can anyOf="statutory:manage:transplant">
          <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
            <div style={{ width: 220 }}>
              <Select label="Organ record" value={organForm.organId} onChange={(e) => setOrganForm({ ...organForm, organId: e.target.value })}>
                <option value="">Select organ record</option>
                {organRows.map((o) => (
                  <option key={String(o.id)} value={String(o.id)}>
                    {String(o.organ)} · {String(o.donorName ?? o.donorPatientId ?? '')} ({String(o.workflowStatus ?? o.status ?? '')})
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 150 }}>
              <Select label="Advance to" value={organForm.status} onChange={(e) => setOrganForm({ ...organForm, status: e.target.value })}>
                {ORGAN_STATUSES.map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 180 }}>
              <Input label="Consent reference" value={organForm.consentRef} onChange={(e) => setOrganForm({ ...organForm, consentRef: e.target.value })} />
            </div>
            <div style={{ width: 220 }}>
              <Select label="Transplant licence" value={organForm.transplantLicenceId} onChange={(e) => setOrganForm({ ...organForm, transplantLicenceId: e.target.value })}>
                <option value="">Select licence</option>
                {transplantLicences.map((l) => (
                  <option key={String(l.id)} value={String(l.id)}>
                    {String(l.licenceNumber)} ({String(l.status)})
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 220 }}>
              <Select label="Coordinator" value={organForm.coordinatorId} onChange={(e) => setOrganForm({ ...organForm, coordinatorId: e.target.value })}>
                <option value="">Select coordinator</option>
                {coordinators.map((c) => (
                  <option key={String(c.id)} value={String(c.id)}>
                    {String(c.fullName)} ({String(c.status)})
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 160 }}>
              <Input label="Authorisation no." value={organForm.authorizationNo} onChange={(e) => setOrganForm({ ...organForm, authorizationNo: e.target.value })} />
            </div>
            <div style={{ width: 160 }}>
              <Input label="Certified by" value={organForm.certifiedBy} onChange={(e) => setOrganForm({ ...organForm, certifiedBy: e.target.value })} />
            </div>
            <Button loading={busy} disabled={!organForm.organId} onClick={() => void advanceOrgan()}>
              Advance workflow
            </Button>
          </Stack>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Donor</TableHead>
              <TableHead>Organ</TableHead>
              <TableHead>Workflow</TableHead>
              <TableHead>Consent ref</TableHead>
              <TableHead>Authorisation</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {organRows.length === 0 ? (
              <TableRow>
                <TableCell>No organ donation records.</TableCell>
              </TableRow>
            ) : (
              organRows.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.donorName ?? row.donorPatientId ?? '-')}</TableCell>
                  <TableCell>{String(row.organ ?? '')}</TableCell>
                  <TableCell>{String(row.workflowStatus ?? row.status ?? '')}</TableCell>
                  <TableCell>{String(row.consentRef ?? '-')}</TableCell>
                  <TableCell>{String(row.authorizationNo ?? '-')}</TableCell>
                  <TableCell>
                    {apiFetchRaw ? (
                      <Button size="sm" variant="outline" loading={busy} onClick={() => void printOrgan(String(row.id))}>
                        Print
                      </Button>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
          <h2 style={{ margin: 0, fontSize: 16 }}>Government portal submission log</h2>
          {apiFetchRaw ? (
            <Can anyOf="statutory:read:licence">
              <Button size="sm" variant="outline" loading={busy} onClick={() => void downloadCsv('/statutory/portal/submissions/export', 'portal-submissions.csv')}>
                Export portal log CSV
              </Button>
            </Can>
          ) : null}
        </div>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Register</TableHead>
              <TableHead>Portal</TableHead>
              <TableHead>Record</TableHead>
              <TableHead>Mode</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Acknowledgement</TableHead>
              <TableHead>Submitted</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {submissions.length === 0 ? (
              <TableRow>
                <TableCell>No portal submissions yet.</TableCell>
              </TableRow>
            ) : (
              submissions.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.registerType ?? '')}</TableCell>
                  <TableCell>{String(row.portalName ?? '')}</TableCell>
                  <TableCell>{row.recordId ? String(row.recordId).slice(0, 8) : '-'}</TableCell>
                  <TableCell>{String(row.mode ?? '')}</TableCell>
                  <TableCell>{String(row.status ?? '')}</TableCell>
                  <TableCell>{String(row.acknowledgementNo ?? '-')}</TableCell>
                  <TableCell>{row.submittedAt ? new Date(String(row.submittedAt)).toLocaleString() : '-'}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </ContentPanel>
    </Stack>
  );
}
