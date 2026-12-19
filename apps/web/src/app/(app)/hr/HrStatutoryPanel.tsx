'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { HrPrintSheet } from './HrPrintSheet';
import { HrSearchSelect } from './HrSearchSelect';
import { asArray, cleanBody, dayOffset, downloadText, staffOptions, type HrApiFetch, type HrRow } from './HrShared';

const INDIAN_STATES = [
  'MAHARASHTRA',
  'KARNATAKA',
  'TAMIL_NADU',
  'TELANGANA',
  'ANDHRA_PRADESH',
  'GUJARAT',
  'WEST_BENGAL',
  'KERALA',
  'DELHI',
  'MADHYA_PRADESH',
  'ODISHA',
  'PUNJAB',
  'HARYANA',
  'RAJASTHAN',
  'ASSAM',
  'BIHAR',
  'DEFAULT',
];

export function HrStatutoryPanel({ apiFetch, employees }: { apiFetch: HrApiFetch; employees: HrRow[] }) {
  const [profiles, setProfiles] = useState<HrRow[]>([]);
  const [slabs, setSlabs] = useState<HrRow[]>([]);
  const [runs, setRuns] = useState<HrRow[]>([]);
  const [filings, setFilings] = useState<HrRow[]>([]);
  const [selectedRunId, setSelectedRunId] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [printDoc, setPrintDoc] = useState<{ title: string; lines: string[] } | null>(null);

  const [profileForm, setProfileForm] = useState({
    employeeId: '',
    state: 'MAHARASHTRA',
    pfUan: '',
    pfMember: 'yes',
    pfExempt: 'no',
    esiIpNumber: '',
    esiEligible: 'yes',
    pan: '',
    aadhaarLast4: '',
    bankAccountNumber: '',
    bankIfsc: '',
    bankName: '',
    accountHolderName: '',
    tds194jApplicable: 'no',
    tdsRate: '10',
    biometricId: '',
    dateOfJoining: '',
    exitDate: '',
  });
  const [slabForm, setSlabForm] = useState({
    state: 'MAHARASHTRA',
    gender: 'ALL',
    minAmount: '0',
    maxAmount: '',
    monthlyPt: '200',
    effectiveFrom: '2026-04-01',
    notes: '',
  });

  const load = useCallback(async () => {
    try {
      const [p, s, r, f] = await Promise.all([
        apiFetch<HrRow[]>('/hr/statutory/profiles').catch(() => [] as HrRow[]),
        apiFetch<HrRow[]>('/hr/statutory/pt-slabs').catch(() => [] as HrRow[]),
        apiFetch<HrRow[]>('/hr/payroll/runs').catch(() => [] as HrRow[]),
        apiFetch<HrRow[]>('/hr/statutory/filings').catch(() => [] as HrRow[]),
      ]);
      setProfiles(asArray(p));
      setSlabs(asArray(s));
      setRuns(asArray(r));
      setFilings(asArray(f));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load statutory data');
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

  const selectedRun = runs.find((r) => String(r.id) === selectedRunId) ?? null;

  function showFiling(filing: HrRow) {
    setPrintDoc({
      title: String(filing.fileName ?? filing.filingType ?? 'Statutory filing'),
      lines: String(filing.content ?? '').split(/\r?\n/),
    });
  }

  async function openPayslip(lineId: string) {
    if (!selectedRun) return;
    setError(null);
    try {
      const slip = await apiFetch<HrRow>(`/hr/payroll/lines/${lineId}/payslip?runId=${String(selectedRun.id)}`);
      const lines = [
        `${String(slip.hospitalName ?? 'Hospital')}`,
        `${String(slip.hospitalAddress ?? '')} ${String(slip.hospitalCity ?? '')} ${String(slip.hospitalRegion ?? '')}`,
        `Phone: ${String(slip.hospitalPhone ?? '-')} | Email: ${String(slip.hospitalEmail ?? '-')} | Licence: ${String(slip.hospitalLicense ?? '-')}`,
        '',
        `Payslip: ${String(slip.periodStart ?? '')} to ${String(slip.periodEnd ?? '')} (${String(slip.runStatus ?? '')})`,
        `Employee: ${String(slip.employeeName ?? '')} (${String(slip.employeeCode ?? '')})`,
        `Designation: ${String(slip.designation ?? '-')} | Department: ${String(slip.department ?? '-')}`,
        `Date of joining: ${String(slip.dateOfJoining ?? '-')} | PAN: ${String(slip.pan ?? '-')} | UAN: ${String(slip.uan ?? '-')} | ESI IP: ${String(slip.esiIpNumber ?? '-')}`,
        `Bank: ${String(slip.bankName ?? '-')} ${String(slip.bankAccountMasked ?? '')} IFSC ${String(slip.bankIfsc ?? '-')}`,
        `Days present: ${String(slip.daysPresent ?? 0)} | Days absent: ${String(slip.daysAbsent ?? 0)}`,
        '',
        `Basic: ${String(slip.basic ?? '')}`,
        `Allowances: ${String(slip.allowances ?? '')}`,
        `Gross: ${String(slip.gross ?? '')}`,
        `PF employee: ${String(slip.pfEmployee ?? '')} | PF employer: ${String(slip.pfEmployer ?? '')}`,
        `ESI employee: ${String(slip.esiEmployee ?? '')} | ESI employer: ${String(slip.esiEmployer ?? '')}`,
        `Professional tax: ${String(slip.professionalTax ?? '')} | TDS 194J: ${String(slip.tds ?? '')} | Other deductions: ${String(slip.otherDeductions ?? '')}`,
        `Total deductions: ${String(slip.totalDeductions ?? '')}`,
        `Net pay: ${String(slip.netPay ?? '')}`,
        '',
        `Generated on ${String(slip.generatedOn ?? dayOffset(0))}`,
      ];
      setPrintDoc({ title: `Payslip - ${String(slip.employeeName ?? '')}`, lines });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load payslip');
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
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Employee statutory profile (PF / ESI / PT state / bank / 194J)</h3>
        <Can anyOf="hr:write:hr">
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
            <div style={{ width: 240 }}>
              <HrSearchSelect
                label="Staff"
                value={profileForm.employeeId}
                onChange={(value) => setProfileForm({ ...profileForm, employeeId: value })}
                options={staffOptions(employees)}
              />
            </div>
            <div style={{ width: 160 }}>
              <Select label="State" value={profileForm.state} onChange={(e) => setProfileForm({ ...profileForm, state: e.target.value })}>
                {INDIAN_STATES.map((state) => (
                  <option key={state} value={state}>
                    {state}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 150 }}>
              <Input label="PF UAN" value={profileForm.pfUan} onChange={(e) => setProfileForm({ ...profileForm, pfUan: e.target.value })} />
            </div>
            <div style={{ width: 110 }}>
              <Select label="PF member" value={profileForm.pfMember} onChange={(e) => setProfileForm({ ...profileForm, pfMember: e.target.value })}>
                <option value="yes">Yes</option>
                <option value="no">No</option>
              </Select>
            </div>
            <div style={{ width: 110 }}>
              <Select label="PF exempt" value={profileForm.pfExempt} onChange={(e) => setProfileForm({ ...profileForm, pfExempt: e.target.value })}>
                <option value="no">No</option>
                <option value="yes">Yes</option>
              </Select>
            </div>
            <div style={{ width: 150 }}>
              <Input label="ESI IP number" value={profileForm.esiIpNumber} onChange={(e) => setProfileForm({ ...profileForm, esiIpNumber: e.target.value })} />
            </div>
            <div style={{ width: 110 }}>
              <Select label="ESI eligible" value={profileForm.esiEligible} onChange={(e) => setProfileForm({ ...profileForm, esiEligible: e.target.value })}>
                <option value="yes">Yes</option>
                <option value="no">No</option>
              </Select>
            </div>
            <div style={{ width: 150 }}>
              <Input label="PAN" value={profileForm.pan} onChange={(e) => setProfileForm({ ...profileForm, pan: e.target.value })} />
            </div>
            <div style={{ width: 110 }}>
              <Input label="Aadhaar last 4" value={profileForm.aadhaarLast4} onChange={(e) => setProfileForm({ ...profileForm, aadhaarLast4: e.target.value })} />
            </div>
            <div style={{ width: 180 }}>
              <Input label="Bank account" value={profileForm.bankAccountNumber} onChange={(e) => setProfileForm({ ...profileForm, bankAccountNumber: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Input label="IFSC" value={profileForm.bankIfsc} onChange={(e) => setProfileForm({ ...profileForm, bankIfsc: e.target.value })} />
            </div>
            <div style={{ width: 170 }}>
              <Input label="Bank name" value={profileForm.bankName} onChange={(e) => setProfileForm({ ...profileForm, bankName: e.target.value })} />
            </div>
            <div style={{ width: 190 }}>
              <Input label="Account holder" value={profileForm.accountHolderName} onChange={(e) => setProfileForm({ ...profileForm, accountHolderName: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Select label="TDS 194J" value={profileForm.tds194jApplicable} onChange={(e) => setProfileForm({ ...profileForm, tds194jApplicable: e.target.value })}>
                <option value="no">No</option>
                <option value="yes">Yes</option>
              </Select>
            </div>
            <div style={{ width: 100 }}>
              <Input label="TDS rate %" type="number" value={profileForm.tdsRate} onChange={(e) => setProfileForm({ ...profileForm, tdsRate: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Biometric ID" value={profileForm.biometricId} onChange={(e) => setProfileForm({ ...profileForm, biometricId: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Date of joining" type="date" value={profileForm.dateOfJoining} onChange={(e) => setProfileForm({ ...profileForm, dateOfJoining: e.target.value })} />
            </div>
            <Button
              loading={busy}
              disabled={!profileForm.employeeId}
              onClick={() =>
                void run(
                  () =>
                    apiFetch('/hr/statutory/profiles', {
                      method: 'POST',
                      body: JSON.stringify(
                        cleanBody({
                          ...profileForm,
                          pfMember: profileForm.pfMember === 'yes',
                          pfExempt: profileForm.pfExempt === 'yes',
                          esiEligible: profileForm.esiEligible === 'yes',
                          tds194jApplicable: profileForm.tds194jApplicable === 'yes',
                          tdsRate: Number(profileForm.tdsRate) || 10,
                        }),
                      ),
                    }),
                  'Statutory profile saved',
                )
              }
            >
              Save profile
            </Button>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Staff</TableHead>
              <TableHead>State</TableHead>
              <TableHead>PF UAN / member</TableHead>
              <TableHead>ESI IP / eligible</TableHead>
              <TableHead>PAN</TableHead>
              <TableHead>Bank / IFSC</TableHead>
              <TableHead>TDS 194J</TableHead>
              <TableHead>Biometric ID</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {profiles.length === 0 ? (
              <TableRow>
                <TableCell colSpan={8}>No statutory profiles yet.</TableCell>
              </TableRow>
            ) : (
              profiles.map((p) => (
                <TableRow key={String(p.id)}>
                  <TableCell>
                    {String(p.employeeName ?? '')} ({String(p.employeeCode ?? '')})
                  </TableCell>
                  <TableCell>{String(p.state ?? '')}</TableCell>
                  <TableCell>
                    {String(p.pfUan ?? '-')} / {p.pfExempt ? 'Exempt' : p.pfMember ? 'Member' : 'Not member'}
                  </TableCell>
                  <TableCell>
                    {String(p.esiIpNumber ?? '-')} / {p.esiEligible ? 'Yes' : 'No'}
                  </TableCell>
                  <TableCell>{String(p.pan ?? '-')}</TableCell>
                  <TableCell>
                    {String(p.bankAccountNumber ?? '-')} / {String(p.bankIfsc ?? '-')}
                  </TableCell>
                  <TableCell>
                    {p.tds194jApplicable ? `${String(p.tdsRate ?? 10)}%` : 'No'}
                  </TableCell>
                  <TableCell>{String(p.biometricId ?? '-')}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>State-wise professional tax slabs</h3>
        <Can anyOf="hr:write:hr">
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
            <div style={{ width: 160 }}>
              <Select label="Slab state" value={slabForm.state} onChange={(e) => setSlabForm({ ...slabForm, state: e.target.value })}>
                {INDIAN_STATES.map((state) => (
                  <option key={state} value={state}>
                    {state}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 110 }}>
              <Select label="Gender" value={slabForm.gender} onChange={(e) => setSlabForm({ ...slabForm, gender: e.target.value })}>
                <option value="ALL">ALL</option>
                <option value="MALE">MALE</option>
                <option value="FEMALE">FEMALE</option>
              </Select>
            </div>
            <div style={{ width: 120 }}>
              <Input label="Min amount" type="number" value={slabForm.minAmount} onChange={(e) => setSlabForm({ ...slabForm, minAmount: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Input label="Max amount" type="number" value={slabForm.maxAmount} onChange={(e) => setSlabForm({ ...slabForm, maxAmount: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Input label="Monthly PT" type="number" value={slabForm.monthlyPt} onChange={(e) => setSlabForm({ ...slabForm, monthlyPt: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Input label="Effective from" type="date" value={slabForm.effectiveFrom} onChange={(e) => setSlabForm({ ...slabForm, effectiveFrom: e.target.value })} />
            </div>
            <div style={{ width: 200 }}>
              <Input label="Notes" value={slabForm.notes} onChange={(e) => setSlabForm({ ...slabForm, notes: e.target.value })} />
            </div>
            <Button
              loading={busy}
              onClick={() =>
                void run(
                  () =>
                    apiFetch('/hr/statutory/pt-slabs', {
                      method: 'POST',
                      body: JSON.stringify(
                        cleanBody({
                          ...slabForm,
                          minAmount: Number(slabForm.minAmount) || 0,
                          maxAmount: slabForm.maxAmount ? Number(slabForm.maxAmount) : undefined,
                          monthlyPt: Number(slabForm.monthlyPt) || 0,
                        }),
                      ),
                    }),
                  'Professional tax slab saved',
                )
              }
            >
              Add slab
            </Button>
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>State</TableHead>
              <TableHead>Scope</TableHead>
              <TableHead>Gender</TableHead>
              <TableHead>Income range</TableHead>
              <TableHead>Monthly PT</TableHead>
              <TableHead>Effective from</TableHead>
              <TableHead>Notes</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {slabs.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7}>No professional tax slabs configured.</TableCell>
              </TableRow>
            ) : (
              slabs.map((s) => (
                <TableRow key={String(s.id)}>
                  <TableCell>{String(s.state ?? '')}</TableCell>
                  <TableCell>{s.hospitalId ? 'Hospital custom' : 'Statutory default'}</TableCell>
                  <TableCell>{String(s.gender ?? '')}</TableCell>
                  <TableCell>
                    {String(s.minAmount ?? 0)} to {s.maxAmount != null ? String(s.maxAmount) : 'above'}
                  </TableCell>
                  <TableCell>{String(s.monthlyPt ?? 0)}</TableCell>
                  <TableCell>{String(s.effectiveFrom ?? '')}</TableCell>
                  <TableCell>{String(s.notes ?? '')}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Payroll statutory outputs, bank file & payslips</h3>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
          <div style={{ width: 320 }}>
            <HrSearchSelect
              label="Payroll run"
              value={selectedRunId}
              onChange={setSelectedRunId}
              options={runs.map((r) => ({
                value: String(r.id ?? ''),
                label: `${String(r.periodStart ?? '')} to ${String(r.periodEnd ?? '')}`,
                hint: `${String(r.status ?? '')} / net ${String(r.totalNet ?? '')}`,
              }))}
            />
          </div>
          <Can anyOf="hr:write:hr">
            <Button
              variant="outline"
              loading={busy}
              disabled={!selectedRunId}
              onClick={() =>
                void run(async () => {
                  const file = await apiFetch<HrRow>(`/hr/payroll/runs/${selectedRunId}/bank-transfer-file`, { method: 'POST', body: '{}' });
                  downloadText(String(file.fileName ?? 'bank-transfer.csv'), String(file.content ?? ''));
                  setPrintDoc({ title: String(file.fileName ?? 'Bank transfer file'), lines: String(file.content ?? '').split(/\r?\n/) });
                }, 'Bank transfer file generated')
              }
            >
              Bank transfer file
            </Button>
            {['PF_CHALLAN', 'ESI_CHALLAN', 'PT_RETURN', 'TDS_194J'].map((type) => (
              <Button
                key={type}
                variant="outline"
                loading={busy}
                disabled={!selectedRunId}
                onClick={() =>
                  void run(async () => {
                    const filing = await apiFetch<HrRow>(`/hr/payroll/runs/${selectedRunId}/filings/${type}`, { method: 'POST', body: '{}' });
                    setPrintDoc({ title: String(filing.fileName ?? type), lines: String(filing.content ?? '').split(/\r?\n/) });
                  }, `${type} generated`)
                }
              >
                {type}
              </Button>
            ))}
          </Can>
        </div>

        {selectedRun ? (
          <>
            <div style={{ fontSize: 13, marginBottom: 6 }}>
              <strong>
                Payslips {String(selectedRun.periodStart)} to {String(selectedRun.periodEnd)}
              </strong>{' '}
              - gross {String(selectedRun.totalGross)} / net {String(selectedRun.totalNet)} ({String(selectedRun.status)})
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Employee</TableHead>
                  <TableHead>Basic</TableHead>
                  <TableHead>Gross</TableHead>
                  <TableHead>PF</TableHead>
                  <TableHead>ESI</TableHead>
                  <TableHead>PT</TableHead>
                  <TableHead>TDS</TableHead>
                  <TableHead>Net</TableHead>
                  <TableHead>Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {(selectedRun.lines ?? []).map((line: HrRow) => (
                  <TableRow key={String(line.id)}>
                    <TableCell>{String(line.employeeName ?? line.employeeId ?? '')}</TableCell>
                    <TableCell>{String(line.basic ?? '')}</TableCell>
                    <TableCell>{String(line.gross ?? '')}</TableCell>
                    <TableCell>{String(line.pfEmployee ?? '')}</TableCell>
                    <TableCell>{String(line.esiEmployee ?? '')}</TableCell>
                    <TableCell>{String(line.professionalTax ?? '')}</TableCell>
                    <TableCell>{String(line.tds ?? '')}</TableCell>
                    <TableCell>{String(line.netPay ?? '')}</TableCell>
                    <TableCell>
                      <Button size="sm" variant="outline" onClick={() => void openPayslip(String(line.id))}>
                        Print payslip
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </>
        ) : null}

        <h4 style={{ margin: '12px 0 6px', fontSize: 13 }}>Generated statutory filings</h4>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Type</TableHead>
              <TableHead>Period</TableHead>
              <TableHead>File</TableHead>
              <TableHead>Employees</TableHead>
              <TableHead>Total</TableHead>
              <TableHead>Generated</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {filings.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7}>No statutory filings generated yet.</TableCell>
              </TableRow>
            ) : (
              filings.map((f) => (
                <TableRow key={String(f.id)}>
                  <TableCell>
                    <Badge variant="information">{String(f.filingType ?? '')}</Badge>
                  </TableCell>
                  <TableCell>
                    {String(f.periodFrom ?? '')} to {String(f.periodTo ?? '')}
                  </TableCell>
                  <TableCell>{String(f.fileName ?? '')}</TableCell>
                  <TableCell>{String(f.employeeCount ?? '')}</TableCell>
                  <TableCell>{String(f.totalAmount ?? '')}</TableCell>
                  <TableCell>{f.generatedAt ? new Date(String(f.generatedAt)).toLocaleString() : '-'}</TableCell>
                  <TableCell>
                    <div style={{ display: 'flex', gap: 6 }}>
                      <Button size="sm" variant="outline" onClick={() => showFiling(f)}>
                        Preview / print
                      </Button>
                      <Button size="sm" variant="outline" onClick={() => downloadText(String(f.fileName ?? 'filing.csv'), String(f.content ?? ''))}>
                        Download
                      </Button>
                    </div>
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </div>

      {printDoc ? (
        <HrPrintSheet title={printDoc.title} onClose={() => setPrintDoc(null)}>
          <h3 style={{ marginTop: 0 }}>{printDoc.title}</h3>
          <pre style={{ whiteSpace: 'pre-wrap', fontFamily: 'monospace', fontSize: 12 }}>{printDoc.lines.join('\n')}</pre>
        </HrPrintSheet>
      ) : null}
    </Stack>
  );
}
