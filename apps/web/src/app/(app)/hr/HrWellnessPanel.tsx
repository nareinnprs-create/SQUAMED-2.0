'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { HrPrintSheet } from './HrPrintSheet';
import { HrSearchSelect } from './HrSearchSelect';
import { asArray, cleanBody, dayOffset, staffOptions, type HrApiFetch, type HrRow } from './HrShared';

export function HrWellnessPanel({ apiFetch, employees }: { apiFetch: HrApiFetch; employees: HrRow[] }) {
  const [healthChecks, setHealthChecks] = useState<HrRow[]>([]);
  const [immunizations, setImmunizations] = useState<HrRow[]>([]);
  const [policies, setPolicies] = useState<HrRow[]>([]);
  const [clearances, setClearances] = useState<HrRow[]>([]);
  const [selectedClearanceId, setSelectedClearanceId] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [printCertificate, setPrintCertificate] = useState<HrRow | null>(null);

  const [healthForm, setHealthForm] = useState({
    employeeId: '',
    checkType: 'ANNUAL_MEDICAL',
    checkedOn: dayOffset(0),
    validUntil: dayOffset(365),
    fitnessStatus: 'FIT',
    findings: '',
    doctorName: '',
    facility: '',
    certificateRef: '',
    notes: '',
  });
  const [immunizationForm, setImmunizationForm] = useState({
    employeeId: '',
    vaccineName: 'Hepatitis B',
    doseNumber: '1',
    administeredOn: dayOffset(0),
    nextDueOn: dayOffset(180),
    batchNumber: '',
    administeredBy: '',
    facility: '',
    certificateRef: '',
    notes: '',
  });
  const [policyForm, setPolicyForm] = useState({
    employeeId: '',
    policyNumber: '',
    insurer: '',
    policyType: 'PROFESSIONAL_INDEMNITY',
    sumInsured: '5000000',
    premiumAmount: '',
    coverageStart: dayOffset(0),
    coverageEnd: dayOffset(365),
    certificateRef: '',
    notes: '',
  });
  const [exitForm, setExitForm] = useState({
    employeeId: '',
    resignationDate: dayOffset(0),
    lastWorkingDate: dayOffset(30),
    reason: '',
    notes: '',
  });
  const [completeForm, setCompleteForm] = useState({ fullAndFinalAmount: '0', notes: '' });

  const load = useCallback(async () => {
    try {
      const [h, i, p, e] = await Promise.all([
        apiFetch<HrRow[]>('/hr/staff-health/checks').catch(() => [] as HrRow[]),
        apiFetch<HrRow[]>('/hr/staff-health/immunizations').catch(() => [] as HrRow[]),
        apiFetch<HrRow[]>('/hr/indemnity-insurance').catch(() => [] as HrRow[]),
        apiFetch<HrRow[]>('/hr/exit-clearances').catch(() => [] as HrRow[]),
      ]);
      setHealthChecks(asArray(h));
      setImmunizations(asArray(i));
      setPolicies(asArray(p));
      setClearances(asArray(e));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load staff wellness data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function run(action: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError(null);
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

  const selectedClearance = clearances.find((c) => String(c.id) === selectedClearanceId) ?? null;

  async function openCertificate(clearanceId: string) {
    setError(null);
    try {
      const certificate = await apiFetch<HrRow>(`/hr/exit-clearances/${clearanceId}/certificate`);
      setPrintCertificate(certificate);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load exit certificate');
    }
  }

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'flex', gap: 8 }}>
        <Button variant="outline" loading={busy} onClick={() => void load()}>
          Refresh
        </Button>
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Staff health check & fitness</h3>
        <Can anyOf="hr:write:hr">
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
            <div style={{ width: 240 }}>
              <HrSearchSelect label="Staff (health)" value={healthForm.employeeId} onChange={(value) => setHealthForm({ ...healthForm, employeeId: value })} options={staffOptions(employees)} />
            </div>
            <div style={{ width: 170 }}>
              <Select label="Check type" value={healthForm.checkType} onChange={(e) => setHealthForm({ ...healthForm, checkType: e.target.value })}>
                <option value="ANNUAL_MEDICAL">ANNUAL_MEDICAL</option>
                <option value="PRE_EMPLOYMENT">PRE_EMPLOYMENT</option>
                <option value="FOOD_HANDLER">FOOD_HANDLER</option>
                <option value="RADIATION_FITNESS">RADIATION_FITNESS</option>
                <option value="RETURN_TO_WORK">RETURN_TO_WORK</option>
              </Select>
            </div>
            <div style={{ width: 150 }}>
              <Input label="Checked on" type="date" value={healthForm.checkedOn} onChange={(e) => setHealthForm({ ...healthForm, checkedOn: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Valid until" type="date" value={healthForm.validUntil} onChange={(e) => setHealthForm({ ...healthForm, validUntil: e.target.value })} />
            </div>
            <div style={{ width: 140 }}>
              <Select label="Fitness status" value={healthForm.fitnessStatus} onChange={(e) => setHealthForm({ ...healthForm, fitnessStatus: e.target.value })}>
                <option value="FIT">FIT</option>
                <option value="FIT_WITH_RESTRICTIONS">FIT_WITH_RESTRICTIONS</option>
                <option value="TEMPORARILY_UNFIT">TEMPORARILY_UNFIT</option>
                <option value="UNFIT">UNFIT</option>
              </Select>
            </div>
            <div style={{ width: 200 }}>
              <Input label="Findings" value={healthForm.findings} onChange={(e) => setHealthForm({ ...healthForm, findings: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Doctor" value={healthForm.doctorName} onChange={(e) => setHealthForm({ ...healthForm, doctorName: e.target.value })} />
            </div>
            <div style={{ width: 160 }}>
              <Input label="Facility" value={healthForm.facility} onChange={(e) => setHealthForm({ ...healthForm, facility: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Certificate ref" value={healthForm.certificateRef} onChange={(e) => setHealthForm({ ...healthForm, certificateRef: e.target.value })} />
            </div>
            <Button
              loading={busy}
              disabled={!healthForm.employeeId}
              onClick={() =>
                void run(
                  () => apiFetch('/hr/staff-health/checks', { method: 'POST', body: JSON.stringify(cleanBody(healthForm)) }),
                  'Health check recorded',
                )
              }
            >
              Save health check
            </Button>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Staff</TableHead>
              <TableHead>Type</TableHead>
              <TableHead>Checked on</TableHead>
              <TableHead>Valid until</TableHead>
              <TableHead>Fitness</TableHead>
              <TableHead>Findings</TableHead>
              <TableHead>Certificate</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {healthChecks.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7}>No staff health checks recorded.</TableCell>
              </TableRow>
            ) : (
              healthChecks.map((h) => (
                <TableRow key={String(h.id)}>
                  <TableCell>{String(h.employeeName ?? '')}</TableCell>
                  <TableCell>{String(h.checkType ?? '')}</TableCell>
                  <TableCell>{String(h.checkedOn ?? '')}</TableCell>
                  <TableCell>{String(h.validUntil ?? '-')}</TableCell>
                  <TableCell>
                    <Badge variant={h.fitnessStatus === 'FIT' ? 'success' : h.fitnessStatus === 'UNFIT' ? 'critical' : 'warning'}>
                      {String(h.fitnessStatus ?? '')}
                    </Badge>
                  </TableCell>
                  <TableCell>{String(h.findings ?? '-')}</TableCell>
                  <TableCell>{String(h.certificateRef ?? '-')}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Staff immunisation</h3>
        <Can anyOf="hr:write:hr">
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
            <div style={{ width: 240 }}>
              <HrSearchSelect label="Staff (immunisation)" value={immunizationForm.employeeId} onChange={(value) => setImmunizationForm({ ...immunizationForm, employeeId: value })} options={staffOptions(employees)} />
            </div>
            <div style={{ width: 160 }}>
              <Select label="Vaccine" value={immunizationForm.vaccineName} onChange={(e) => setImmunizationForm({ ...immunizationForm, vaccineName: e.target.value })}>
                {['Hepatitis B', 'Tetanus / Td', 'MMR', 'Varicella', 'Influenza', 'COVID-19', 'Rabies', 'Typhoid'].map((v) => (
                  <option key={v} value={v}>
                    {v}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 90 }}>
              <Input label="Dose" type="number" value={immunizationForm.doseNumber} onChange={(e) => setImmunizationForm({ ...immunizationForm, doseNumber: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Administered on" type="date" value={immunizationForm.administeredOn} onChange={(e) => setImmunizationForm({ ...immunizationForm, administeredOn: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Next due on" type="date" value={immunizationForm.nextDueOn} onChange={(e) => setImmunizationForm({ ...immunizationForm, nextDueOn: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Input label="Batch number" value={immunizationForm.batchNumber} onChange={(e) => setImmunizationForm({ ...immunizationForm, batchNumber: e.target.value })} />
            </div>
            <div style={{ width: 160 }}>
              <Input label="Administered by" value={immunizationForm.administeredBy} onChange={(e) => setImmunizationForm({ ...immunizationForm, administeredBy: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Facility" value={immunizationForm.facility} onChange={(e) => setImmunizationForm({ ...immunizationForm, facility: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Certificate ref" value={immunizationForm.certificateRef} onChange={(e) => setImmunizationForm({ ...immunizationForm, certificateRef: e.target.value })} />
            </div>
            <Button
              loading={busy}
              disabled={!immunizationForm.employeeId}
              onClick={() =>
                void run(
                  () =>
                    apiFetch('/hr/staff-health/immunizations', {
                      method: 'POST',
                      body: JSON.stringify(
                        cleanBody({
                          ...immunizationForm,
                          doseNumber: Number(immunizationForm.doseNumber) || 1,
                        }),
                      ),
                    }),
                  'Immunisation recorded',
                )
              }
            >
              Save immunisation
            </Button>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Staff</TableHead>
              <TableHead>Vaccine</TableHead>
              <TableHead>Dose</TableHead>
              <TableHead>Administered</TableHead>
              <TableHead>Next due</TableHead>
              <TableHead>Batch</TableHead>
              <TableHead>Certificate</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {immunizations.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7}>No immunisation records yet.</TableCell>
              </TableRow>
            ) : (
              immunizations.map((i) => (
                <TableRow key={String(i.id)}>
                  <TableCell>{String(i.employeeName ?? '')}</TableCell>
                  <TableCell>{String(i.vaccineName ?? '')}</TableCell>
                  <TableCell>{String(i.doseNumber ?? '')}</TableCell>
                  <TableCell>{String(i.administeredOn ?? '')}</TableCell>
                  <TableCell>
                    {String(i.nextDueOn ?? '-')}
                    {i.daysToNextDue != null ? ` (${String(i.daysToNextDue)} days)` : ''}
                  </TableCell>
                  <TableCell>{String(i.batchNumber ?? '-')}</TableCell>
                  <TableCell>{String(i.certificateRef ?? '-')}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Indemnity insurance</h3>
        <Can anyOf="hr:write:hr">
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
            <div style={{ width: 240 }}>
              <HrSearchSelect label="Staff (indemnity)" value={policyForm.employeeId} onChange={(value) => setPolicyForm({ ...policyForm, employeeId: value })} options={staffOptions(employees)} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Policy number" value={policyForm.policyNumber} onChange={(e) => setPolicyForm({ ...policyForm, policyNumber: e.target.value })} />
            </div>
            <div style={{ width: 190 }}>
              <Input label="Insurer" value={policyForm.insurer} onChange={(e) => setPolicyForm({ ...policyForm, insurer: e.target.value })} />
            </div>
            <div style={{ width: 180 }}>
              <Select label="Policy type" value={policyForm.policyType} onChange={(e) => setPolicyForm({ ...policyForm, policyType: e.target.value })}>
                <option value="PROFESSIONAL_INDEMNITY">PROFESSIONAL_INDEMNITY</option>
                <option value="GROUP_PERSONAL_ACCIDENT">GROUP_PERSONAL_ACCIDENT</option>
                <option value="WORKMEN_COMPENSATION">WORKMEN_COMPENSATION</option>
              </Select>
            </div>
            <div style={{ width: 140 }}>
              <Input label="Sum insured" type="number" value={policyForm.sumInsured} onChange={(e) => setPolicyForm({ ...policyForm, sumInsured: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Input label="Premium" type="number" value={policyForm.premiumAmount} onChange={(e) => setPolicyForm({ ...policyForm, premiumAmount: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Coverage start" type="date" value={policyForm.coverageStart} onChange={(e) => setPolicyForm({ ...policyForm, coverageStart: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Coverage end" type="date" value={policyForm.coverageEnd} onChange={(e) => setPolicyForm({ ...policyForm, coverageEnd: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Certificate ref" value={policyForm.certificateRef} onChange={(e) => setPolicyForm({ ...policyForm, certificateRef: e.target.value })} />
            </div>
            <Button
              loading={busy}
              disabled={!policyForm.employeeId || !policyForm.policyNumber.trim() || !policyForm.insurer.trim()}
              onClick={() =>
                void run(
                  () =>
                    apiFetch('/hr/indemnity-insurance', {
                      method: 'POST',
                      body: JSON.stringify(
                        cleanBody({
                          ...policyForm,
                          sumInsured: Number(policyForm.sumInsured) || 0,
                          premiumAmount: Number(policyForm.premiumAmount) || 0,
                        }),
                      ),
                    }),
                  'Indemnity policy recorded',
                )
              }
            >
              Save policy
            </Button>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Staff</TableHead>
              <TableHead>Policy / insurer</TableHead>
              <TableHead>Type</TableHead>
              <TableHead>Sum insured</TableHead>
              <TableHead>Coverage</TableHead>
              <TableHead>Days to expiry</TableHead>
              <TableHead>Status</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {policies.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7}>No indemnity policies recorded.</TableCell>
              </TableRow>
            ) : (
              policies.map((p) => (
                <TableRow key={String(p.id)}>
                  <TableCell>{String(p.employeeName ?? '')}</TableCell>
                  <TableCell>
                    {String(p.policyNumber ?? '')} / {String(p.insurer ?? '')}
                  </TableCell>
                  <TableCell>{String(p.policyType ?? '')}</TableCell>
                  <TableCell>{String(p.sumInsured ?? '')}</TableCell>
                  <TableCell>
                    {String(p.coverageStart ?? '')} to {String(p.coverageEnd ?? '')}
                  </TableCell>
                  <TableCell>{String(p.daysToExpiry ?? '')}</TableCell>
                  <TableCell>
                    <Badge variant={p.effectiveStatus === 'ACTIVE' ? 'success' : p.effectiveStatus === 'EXPIRING' ? 'warning' : 'critical'}>
                      {String(p.effectiveStatus ?? p.status ?? '')}
                    </Badge>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Exit clearance</h3>
        <Can anyOf="hr:write:hr">
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
            <div style={{ width: 240 }}>
              <HrSearchSelect label="Staff (exit)" value={exitForm.employeeId} onChange={(value) => setExitForm({ ...exitForm, employeeId: value })} options={staffOptions(employees)} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Resignation date" type="date" value={exitForm.resignationDate} onChange={(e) => setExitForm({ ...exitForm, resignationDate: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Last working date" type="date" value={exitForm.lastWorkingDate} onChange={(e) => setExitForm({ ...exitForm, lastWorkingDate: e.target.value })} />
            </div>
            <div style={{ width: 200 }}>
              <Input label="Reason" value={exitForm.reason} onChange={(e) => setExitForm({ ...exitForm, reason: e.target.value })} />
            </div>
            <div style={{ width: 200 }}>
              <Input label="Exit notes" value={exitForm.notes} onChange={(e) => setExitForm({ ...exitForm, notes: e.target.value })} />
            </div>
            <Button
              loading={busy}
              disabled={!exitForm.employeeId}
              onClick={() =>
                void run(
                  () => apiFetch('/hr/exit-clearances', { method: 'POST', body: JSON.stringify(cleanBody(exitForm)) }),
                  'Exit clearance initiated',
                )
              }
            >
              Initiate exit clearance
            </Button>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Staff</TableHead>
              <TableHead>Resignation / last day</TableHead>
              <TableHead>Reason</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Items cleared</TableHead>
              <TableHead>Full & final</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {clearances.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7}>No exit clearances recorded.</TableCell>
              </TableRow>
            ) : (
              clearances.map((c) => {
                const items = Array.isArray(c.items) ? (c.items as HrRow[]) : [];
                const cleared = items.filter((i) => i.cleared).length;
                return (
                  <TableRow key={String(c.id)}>
                    <TableCell>
                      {String(c.employeeName ?? '')} ({String(c.employeeCode ?? '')})
                    </TableCell>
                    <TableCell>
                      {String(c.resignationDate ?? '-')} / {String(c.lastWorkingDate ?? '-')}
                    </TableCell>
                    <TableCell>{String(c.reason ?? '-')}</TableCell>
                    <TableCell>
                      <Badge variant={c.status === 'COMPLETED' ? 'success' : c.status === 'CLEARED' ? 'information' : 'warning'}>
                        {String(c.status ?? '')}
                      </Badge>
                    </TableCell>
                    <TableCell>
                      {cleared} / {items.length}
                    </TableCell>
                    <TableCell>{String(c.fullAndFinalAmount ?? 0)}</TableCell>
                    <TableCell>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <Button size="sm" variant="outline" onClick={() => setSelectedClearanceId(String(c.id))}>
                          Manage
                        </Button>
                        <Button size="sm" variant="outline" onClick={() => void openCertificate(String(c.id))}>
                          Print certificate
                        </Button>
                      </div>
                    </TableCell>
                  </TableRow>
                );
              })
            )}
          </TableBody>
        </Table>

        {selectedClearance ? (
          <div style={{ marginTop: 12, borderTop: '1px solid var(--sq-border)', paddingTop: 12 }}>
            <h4 style={{ margin: '0 0 6px', fontSize: 13 }}>
              Clearance items for {String(selectedClearance.employeeName ?? '')}
            </h4>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Department</TableHead>
                  <TableHead>Item</TableHead>
                  <TableHead>Mandatory</TableHead>
                  <TableHead>Cleared</TableHead>
                  <TableHead>Remarks</TableHead>
                  <TableHead>Action</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {(selectedClearance.items ?? []).map((item: HrRow) => (
                  <TableRow key={String(item.id)}>
                    <TableCell>{String(item.department ?? '')}</TableCell>
                    <TableCell>{String(item.itemName ?? '')}</TableCell>
                    <TableCell>{item.mandatory ? 'Yes' : 'No'}</TableCell>
                    <TableCell>
                      <Badge variant={item.cleared ? 'success' : 'warning'}>{item.cleared ? 'CLEARED' : 'PENDING'}</Badge>
                    </TableCell>
                    <TableCell>{String(item.remarks ?? '-')}</TableCell>
                    <TableCell>
                      <Can anyOf="hr:write:hr">
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={busy || selectedClearance.status === 'COMPLETED'}
                          onClick={() =>
                            void run(
                              () =>
                                apiFetch(`/hr/exit-clearances/${String(selectedClearance.id)}/items/${String(item.id)}`, {
                                  method: 'PATCH',
                                  body: JSON.stringify({ cleared: !item.cleared, remarks: item.remarks || undefined }),
                                }),
                              'Exit clearance item updated',
                            )
                          }
                        >
                          {item.cleared ? 'Reopen' : 'Clear'}
                        </Button>
                      </Can>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
            <Can anyOf="hr:write:hr">
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginTop: 8 }}>
                <div style={{ width: 160 }}>
                  <Input label="Full & final amount" type="number" value={completeForm.fullAndFinalAmount} onChange={(e) => setCompleteForm({ ...completeForm, fullAndFinalAmount: e.target.value })} />
                </div>
                <div style={{ width: 220 }}>
                  <Input label="Completion notes" value={completeForm.notes} onChange={(e) => setCompleteForm({ ...completeForm, notes: e.target.value })} />
                </div>
                <Button
                  loading={busy}
                  disabled={selectedClearance.status === 'COMPLETED'}
                  onClick={() =>
                    void run(
                      () =>
                        apiFetch(`/hr/exit-clearances/${String(selectedClearance.id)}/complete`, {
                          method: 'POST',
                          body: JSON.stringify({
                            fullAndFinalAmount: Number(completeForm.fullAndFinalAmount) || 0,
                            notes: completeForm.notes || undefined,
                          }),
                        }),
                      'Exit clearance completed',
                    )
                  }
                >
                  Complete exit clearance
                </Button>
              </div>
            </Can>
          </div>
        ) : null}
      </div>

      {printCertificate ? (
        <HrPrintSheet title="Exit clearance certificate" onClose={() => setPrintCertificate(null)}>
          <h2 style={{ marginTop: 0 }}>{String(printCertificate.hospitalName ?? 'Hospital')}</h2>
          <h3>Exit Clearance Certificate</h3>
          <p>
            This is to certify that <strong>{String(printCertificate.clearance?.employeeName ?? '')}</strong> (
            {String(printCertificate.clearance?.employeeCode ?? '')}), {String(printCertificate.clearance?.designation ?? '')} in{' '}
            {String(printCertificate.clearance?.department ?? '')}, has completed the exit clearance process.
          </p>
          <p>
            <strong>Resignation date:</strong> {String(printCertificate.clearance?.resignationDate ?? '-')}
            <br />
            <strong>Last working date:</strong> {String(printCertificate.clearance?.lastWorkingDate ?? '-')}
            <br />
            <strong>Status:</strong> {String(printCertificate.clearance?.status ?? '')}
            <br />
            <strong>Full & final settlement:</strong> {String(printCertificate.clearance?.fullAndFinalAmount ?? 0)}
          </p>
          <table style={{ width: '100%', borderCollapse: 'collapse' }}>
            <thead>
              <tr>
                <th style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>Department</th>
                <th style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>Item</th>
                <th style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>Cleared</th>
                <th style={{ border: '1px solid #999', padding: 4, textAlign: 'left' }}>Remarks</th>
              </tr>
            </thead>
            <tbody>
              {(printCertificate.clearance?.items ?? []).map((item: HrRow) => (
                <tr key={String(item.id)}>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(item.department ?? '')}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(item.itemName ?? '')}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{item.cleared ? 'Yes' : 'No'}</td>
                  <td style={{ border: '1px solid #999', padding: 4 }}>{String(item.remarks ?? '')}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <p>Generated on {String(printCertificate.generatedOn ?? dayOffset(0))}</p>
        </HrPrintSheet>
      ) : null}
    </Stack>
  );
}
