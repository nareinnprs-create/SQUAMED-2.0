'use client';

import { useCallback, useEffect, useState } from 'react';
import { Button, ContentPanel, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { DataTable } from '@/components/data-table';

type Row = Record<string, unknown>;

export function GroupDepthPanel({
  apiFetch,
  groupId,
  hospitals,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  groupId: string;
  hospitals: Row[];
}) {
  const [finance, setFinance] = useState<Row[]>([]);
  const [procurement, setProcurement] = useState<Row[]>([]);
  const [formulary, setFormulary] = useState<Row[]>([]);
  const [sharedServices, setSharedServices] = useState<Row[]>([]);
  const [credentials, setCredentials] = useState<Row[]>([]);
  const [transfers, setTransfers] = useState<Row[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [serviceForm, setServiceForm] = useState({ name: '', serviceType: 'CLINICAL', leadHospitalId: '', slaHours: '', description: '' });
  const [credentialForm, setCredentialForm] = useState({ staffName: '', credentialType: 'MEDICAL_REGISTRATION', registrationNo: '', issuingBody: '', expiresOn: '', privileges: '', hospitalId: '' });
  const [transferForm, setTransferForm] = useState({ patientId: '', fromHospitalId: '', toHospitalId: '', transferType: 'IPD', reason: '', clinicalSummary: '' });

  const load = useCallback(async () => {
    if (!groupId) return;
    try {
      const [fin, proc, form, svc, cred, tr] = await Promise.all([
        apiFetch<Row[]>(`/group/groups/${groupId}/consolidated-finance`).catch(() => [] as Row[]),
        apiFetch<Row[]>(`/group/groups/${groupId}/consolidated-procurement`).catch(() => [] as Row[]),
        apiFetch<Row[]>(`/group/groups/${groupId}/consolidated-formulary`).catch(() => [] as Row[]),
        apiFetch<Row[]>(`/group/groups/${groupId}/shared-services`).catch(() => [] as Row[]),
        apiFetch<Row[]>(`/group/groups/${groupId}/credentials`).catch(() => [] as Row[]),
        apiFetch<Row[]>(`/group/groups/${groupId}/transfers`).catch(() => [] as Row[]),
      ]);
      setFinance(Array.isArray(fin) ? fin : []);
      setProcurement(Array.isArray(proc) ? proc : []);
      setFormulary(Array.isArray(form) ? form : []);
      setSharedServices(Array.isArray(svc) ? svc : []);
      setCredentials(Array.isArray(cred) ? cred : []);
      setTransfers(Array.isArray(tr) ? tr : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load group network data');
    }
  }, [apiFetch, groupId]);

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

  async function createSharedService() {
    if (!groupId) return;
    await act(
      () =>
        apiFetch(`/group/groups/${groupId}/shared-services`, {
          method: 'POST',
          body: JSON.stringify({
            name: serviceForm.name.trim(),
            serviceType: serviceForm.serviceType,
            leadHospitalId: serviceForm.leadHospitalId || undefined,
            slaHours: serviceForm.slaHours ? Number(serviceForm.slaHours) : undefined,
            description: serviceForm.description.trim() || undefined,
          }),
        }),
      'Shared service added',
    );
    setServiceForm({ name: '', serviceType: 'CLINICAL', leadHospitalId: '', slaHours: '', description: '' });
  }

  async function createCredential() {
    if (!groupId) return;
    await act(
      () =>
        apiFetch(`/group/groups/${groupId}/credentials`, {
          method: 'POST',
          body: JSON.stringify({
            staffName: credentialForm.staffName.trim(),
            credentialType: credentialForm.credentialType,
            registrationNo: credentialForm.registrationNo.trim() || undefined,
            issuingBody: credentialForm.issuingBody.trim() || undefined,
            expiresOn: credentialForm.expiresOn || undefined,
            privileges: credentialForm.privileges.trim() || undefined,
            hospitalId: credentialForm.hospitalId || undefined,
          }),
        }),
      'Credential recorded',
    );
    setCredentialForm({ staffName: '', credentialType: 'MEDICAL_REGISTRATION', registrationNo: '', issuingBody: '', expiresOn: '', privileges: '', hospitalId: '' });
  }

  async function updateCredential(row: Row, body: Record<string, unknown>) {
    if (!groupId) return;
    await act(() => apiFetch(`/group/groups/${groupId}/credentials/${String(row.id)}`, { method: 'PATCH', body: JSON.stringify(body) }), 'Credential updated');
  }

  async function createTransfer() {
    if (!groupId) return;
    await act(
      () =>
        apiFetch(`/group/groups/${groupId}/transfers`, {
          method: 'POST',
          body: JSON.stringify({
            patientId: transferForm.patientId.trim(),
            fromHospitalId: transferForm.fromHospitalId,
            toHospitalId: transferForm.toHospitalId,
            transferType: transferForm.transferType,
            reason: transferForm.reason.trim(),
            clinicalSummary: transferForm.clinicalSummary.trim() || undefined,
          }),
        }),
      'Inter-hospital transfer requested',
    );
    setTransferForm({ patientId: '', fromHospitalId: '', toHospitalId: '', transferType: 'IPD', reason: '', clinicalSummary: '' });
  }

  async function updateTransfer(row: Row, status: string) {
    if (!groupId) return;
    await act(
      () => apiFetch(`/group/groups/${groupId}/transfers/${String(row.id)}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
      `Transfer ${status.toLowerCase()}`,
    );
  }

  const hospitalOptions = hospitals.map((h) => ({ id: String(h.id ?? ''), label: String(h.name ?? h.code ?? h.id) }));

  return (
    <Stack gap={16}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Can anyOf="group:read:network">
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Group network depth (finance, procurement, formulary)</h2>
          <div style={{ marginBottom: 12 }}>
            <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Consolidated finance by hospital</h3>
            <DataTable rows={finance} empty="No billing data for group hospitals." />
          </div>
          <div style={{ marginBottom: 12 }}>
            <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Consolidated procurement (current month)</h3>
            <DataTable rows={procurement} empty="No purchase orders for group hospitals." />
          </div>
          <div>
            <h3 style={{ margin: '0 0 6px', fontSize: 14 }}>Consolidated formulary</h3>
            <DataTable rows={formulary} empty="No formulary entries across the group." />
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Shared services</h2>
          <Can anyOf="group:manage:network">
            <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
              <div style={{ width: 180 }}>
                <Input label="Service name" value={serviceForm.name} onChange={(e) => setServiceForm({ ...serviceForm, name: e.target.value })} />
              </div>
              <div style={{ width: 160 }}>
                <Select label="Service type" value={serviceForm.serviceType} onChange={(e) => setServiceForm({ ...serviceForm, serviceType: e.target.value })}>
                  {['CLINICAL', 'DIAGNOSTIC', 'TELE_ICU', 'RADIOLOGY', 'LAB', 'BILLING', 'CSSD', 'PROCUREMENT', 'IT'].map((t) => (
                    <option key={t} value={t}>
                      {t}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 200 }}>
                <Select label="Lead hospital" value={serviceForm.leadHospitalId} onChange={(e) => setServiceForm({ ...serviceForm, leadHospitalId: e.target.value })}>
                  <option value="">None</option>
                  {hospitalOptions.map((h) => (
                    <option key={h.id} value={h.id}>
                      {h.label}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 100 }}>
                <Input label="SLA hours" value={serviceForm.slaHours} onChange={(e) => setServiceForm({ ...serviceForm, slaHours: e.target.value })} />
              </div>
              <div style={{ flex: 1, minWidth: 180 }}>
                <Input label="Description" value={serviceForm.description} onChange={(e) => setServiceForm({ ...serviceForm, description: e.target.value })} />
              </div>
              <Button loading={busy} disabled={!groupId || !serviceForm.name.trim()} onClick={() => void createSharedService()}>
                Add shared service
              </Button>
            </Stack>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Name</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Lead hospital</TableHead>
                <TableHead>SLA hours</TableHead>
                <TableHead>Status</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {sharedServices.length === 0 ? (
                <TableRow>
                  <TableCell>No shared services.</TableCell>
                </TableRow>
              ) : (
                sharedServices.map((row) => (
                  <TableRow key={String(row.id)}>
                    <TableCell>{String(row.name ?? '')}</TableCell>
                    <TableCell>{String(row.serviceType ?? '')}</TableCell>
                    <TableCell>{String(row.leadHospitalId ?? '-')}</TableCell>
                    <TableCell>{String(row.slaHours ?? '-')}</TableCell>
                    <TableCell>{String(row.status ?? '')}</TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Group credentialing</h2>
          <Can anyOf="group:manage:network">
            <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
              <div style={{ width: 180 }}>
                <Input label="Staff name" value={credentialForm.staffName} onChange={(e) => setCredentialForm({ ...credentialForm, staffName: e.target.value })} />
              </div>
              <div style={{ width: 180 }}>
                <Select label="Credential type" value={credentialForm.credentialType} onChange={(e) => setCredentialForm({ ...credentialForm, credentialType: e.target.value })}>
                  {['MEDICAL_REGISTRATION', 'SPECIALTY_FELLOWSHIP', 'NURSING_LICENCE', 'PRIVILEGE', 'BLS', 'ACLS'].map((t) => (
                    <option key={t} value={t}>
                      {t}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 160 }}>
                <Input label="Registration no." value={credentialForm.registrationNo} onChange={(e) => setCredentialForm({ ...credentialForm, registrationNo: e.target.value })} />
              </div>
              <div style={{ width: 180 }}>
                <Input label="Issuing body" value={credentialForm.issuingBody} onChange={(e) => setCredentialForm({ ...credentialForm, issuingBody: e.target.value })} />
              </div>
              <div style={{ width: 150 }}>
                <Input label="Expires on" type="date" value={credentialForm.expiresOn} onChange={(e) => setCredentialForm({ ...credentialForm, expiresOn: e.target.value })} />
              </div>
              <div style={{ width: 200 }}>
                <Select label="Hospital" value={credentialForm.hospitalId} onChange={(e) => setCredentialForm({ ...credentialForm, hospitalId: e.target.value })}>
                  <option value="">Group-wide</option>
                  {hospitalOptions.map((h) => (
                    <option key={h.id} value={h.id}>
                      {h.label}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ flex: 1, minWidth: 160 }}>
                <Input label="Privileges" value={credentialForm.privileges} onChange={(e) => setCredentialForm({ ...credentialForm, privileges: e.target.value })} />
              </div>
              <Button loading={busy} disabled={!groupId || !credentialForm.staffName.trim()} onClick={() => void createCredential()}>
                Add credential
              </Button>
            </Stack>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Staff</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Registration</TableHead>
                <TableHead>Expires</TableHead>
                <TableHead>Privileges</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {credentials.length === 0 ? (
                <TableRow>
                  <TableCell>No credentials.</TableCell>
                </TableRow>
              ) : (
                credentials.map((row) => (
                  <TableRow key={String(row.id)}>
                    <TableCell>{String(row.staffName ?? '')}</TableCell>
                    <TableCell>{String(row.credentialType ?? '')}</TableCell>
                    <TableCell>{String(row.registrationNo ?? '-')}</TableCell>
                    <TableCell>{String(row.expiresOn ?? '-')}</TableCell>
                    <TableCell>{String(row.privileges ?? '-')}</TableCell>
                    <TableCell>{String(row.status ?? '')}</TableCell>
                    <TableCell>
                      <Can anyOf="group:manage:network">
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          {!row.verifiedAt ? (
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void updateCredential(row, { verify: true })}>
                              Verify
                            </Button>
                          ) : null}
                          {row.status === 'ACTIVE' ? (
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void updateCredential(row, { status: 'SUSPENDED' })}>
                              Suspend
                            </Button>
                          ) : (
                            <Button size="sm" variant="outline" loading={busy} onClick={() => void updateCredential(row, { status: 'ACTIVE' })}>
                              Activate
                            </Button>
                          )}
                        </div>
                      </Can>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Inter-hospital transfers</h2>
          <Can anyOf="group:manage:network">
            <Stack direction="row" gap={8} align="flex-end" wrap style={{ marginBottom: 12 }}>
              <div style={{ width: 240 }}>
                <Input label="Patient id" value={transferForm.patientId} onChange={(e) => setTransferForm({ ...transferForm, patientId: e.target.value })} />
              </div>
              <div style={{ width: 190 }}>
                <Select label="From hospital" value={transferForm.fromHospitalId} onChange={(e) => setTransferForm({ ...transferForm, fromHospitalId: e.target.value })}>
                  <option value="">Select</option>
                  {hospitalOptions.map((h) => (
                    <option key={h.id} value={h.id}>
                      {h.label}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 190 }}>
                <Select label="To hospital" value={transferForm.toHospitalId} onChange={(e) => setTransferForm({ ...transferForm, toHospitalId: e.target.value })}>
                  <option value="">Select</option>
                  {hospitalOptions.map((h) => (
                    <option key={h.id} value={h.id}>
                      {h.label}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ width: 130 }}>
                <Select label="Type" value={transferForm.transferType} onChange={(e) => setTransferForm({ ...transferForm, transferType: e.target.value })}>
                  {['OPD', 'IPD', 'EMERGENCY', 'DIAGNOSTIC', 'REHAB'].map((t) => (
                    <option key={t} value={t}>
                      {t}
                    </option>
                  ))}
                </Select>
              </div>
              <div style={{ flex: 1, minWidth: 160 }}>
                <Input label="Transfer reason" value={transferForm.reason} onChange={(e) => setTransferForm({ ...transferForm, reason: e.target.value })} />
              </div>
              <div style={{ flex: 1, minWidth: 160 }}>
                <Input label="Clinical summary" value={transferForm.clinicalSummary} onChange={(e) => setTransferForm({ ...transferForm, clinicalSummary: e.target.value })} />
              </div>
              <Button
                loading={busy}
                disabled={!groupId || !transferForm.patientId.trim() || !transferForm.fromHospitalId || !transferForm.toHospitalId || !transferForm.reason.trim()}
                onClick={() => void createTransfer()}
              >
                Request transfer
              </Button>
            </Stack>
          </Can>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Patient</TableHead>
                <TableHead>From</TableHead>
                <TableHead>To</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Reason</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {transfers.length === 0 ? (
                <TableRow>
                  <TableCell>No inter-hospital transfers.</TableCell>
                </TableRow>
              ) : (
                transfers.map((row) => {
                  const status = String(row.status ?? '');
                  const nextStatuses = status === 'REQUESTED' ? ['ACCEPTED', 'CANCELLED'] : status === 'ACCEPTED' ? ['IN_TRANSIT', 'COMPLETED', 'CANCELLED'] : status === 'IN_TRANSIT' ? ['COMPLETED', 'CANCELLED'] : [];
                  return (
                    <TableRow key={String(row.id)}>
                      <TableCell>{String(row.patientId ?? '').slice(0, 8)}</TableCell>
                      <TableCell>{String(row.fromHospitalId ?? '').slice(0, 8)}</TableCell>
                      <TableCell>{String(row.toHospitalId ?? '').slice(0, 8)}</TableCell>
                      <TableCell>{String(row.transferType ?? '')}</TableCell>
                      <TableCell>{String(row.reason ?? '')}</TableCell>
                      <TableCell>{status}</TableCell>
                      <TableCell>
                        <Can anyOf="group:manage:network">
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {nextStatuses.map((next) => (
                              <Button key={next} size="sm" variant="outline" loading={busy} onClick={() => void updateTransfer(row, next)}>
                                {next}
                              </Button>
                            ))}
                          </div>
                        </Can>
                      </TableCell>
                    </TableRow>
                  );
                })
              )}
            </TableBody>
          </Table>
        </ContentPanel>
      </Can>
    </Stack>
  );
}
