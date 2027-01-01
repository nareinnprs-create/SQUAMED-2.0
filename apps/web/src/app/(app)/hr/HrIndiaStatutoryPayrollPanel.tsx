'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, Checkbox, Input, Select, Stack, StatusIndicator, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@squamed/ui';
import { Can } from '@/components/can';
import { statusLabel } from '@/lib/labels';
import { asArray, staffOptions, type HrApiFetch, type HrRow } from './HrShared';

const PT_STATES = ['MAHARASHTRA', 'KARNATAKA', 'TAMIL_NADU', 'WEST_BENGAL', 'DELHI', 'DEFAULT'];
const RETURN_TYPES = ['PF', 'ESI', 'PT', 'TDS'];

function defaultPeriod() {
  const now = new Date();
  return { month: String(now.getMonth() + 1), year: String(now.getFullYear()) };
}

export function HrIndiaStatutoryPayrollPanel({ apiFetch, employees }: { apiFetch: HrApiFetch; employees: HrRow[] }) {
  const [runs, setRuns] = useState<HrRow[]>([]);
  const [returns, setReturns] = useState<HrRow[]>([]);
  const [result, setResult] = useState<HrRow | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [filingRef, setFilingRef] = useState('');

  const initialPeriod = defaultPeriod();
  const [calcForm, setCalcForm] = useState({
    periodMonth: initialPeriod.month,
    periodYear: initialPeriod.year,
    employeeId: '',
    employeeName: '',
    basicInr: '',
    daInr: '',
    hraInr: '',
    allowancesInr: '',
    overtimeInr: '',
    bonusInr: '',
    pfApplicable: true,
    esiApplicable: true,
    ptState: 'MAHARASHTRA',
  });
  const [returnForm, setReturnForm] = useState({
    returnType: 'PF',
    periodMonth: initialPeriod.month,
    periodYear: initialPeriod.year,
  });

  const load = useCallback(async () => {
    try {
      const [r, s] = await Promise.all([
        apiFetch<HrRow[]>('/hr/statutory/payroll').catch(() => [] as HrRow[]),
        apiFetch<HrRow[]>('/hr/statutory/returns').catch(() => [] as HrRow[]),
      ]);
      setRuns(asArray(r));
      setReturns(asArray(s));
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load statutory payroll data');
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

  function calculate() {
    const body = {
      periodMonth: Number(calcForm.periodMonth) || 0,
      periodYear: Number(calcForm.periodYear) || 0,
      ...(calcForm.employeeId ? { employeeId: calcForm.employeeId } : {}),
      ...(calcForm.employeeName.trim() ? { employeeName: calcForm.employeeName.trim() } : {}),
      basicInr: Number(calcForm.basicInr) || 0,
      daInr: Number(calcForm.daInr) || 0,
      hraInr: Number(calcForm.hraInr) || 0,
      allowancesInr: Number(calcForm.allowancesInr) || 0,
      overtimeInr: Number(calcForm.overtimeInr) || 0,
      bonusInr: Number(calcForm.bonusInr) || 0,
      pfApplicable: calcForm.pfApplicable,
      esiApplicable: calcForm.esiApplicable,
      ptState: calcForm.ptState,
      regime: 'NEW',
    };
    void run(async () => {
      const saved = await apiFetch<HrRow>('/hr/statutory/payroll/calculate', {
        method: 'POST',
        body: JSON.stringify(body),
      });
      setResult(saved && typeof saved === 'object' ? saved : null);
    }, 'Statutory payroll calculated');
  }

  function generateReturn() {
    const body = {
      returnType: returnForm.returnType,
      periodMonth: Number(returnForm.periodMonth) || 0,
      periodYear: Number(returnForm.periodYear) || 0,
    };
    void run(
      () =>
        apiFetch('/hr/statutory/returns/generate', {
          method: 'POST',
          body: JSON.stringify(body),
        }),
      `${returnForm.returnType} return generated`,
    );
  }

  function markFiled(id: string) {
    void run(
      () =>
        apiFetch(`/hr/statutory/returns/${id}/file`, {
          method: 'PATCH',
          body: JSON.stringify({ fileReference: filingRef.trim() }),
        }),
      'Statutory return marked filed',
    );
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
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>India statutory payroll calculator (PF / ESI / PT / TDS / gratuity)</h3>
        <Can anyOf="hr:write:statutory">
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end' }}>
            <div style={{ width: 120 }}>
              <Input label="Period month" type="number" value={calcForm.periodMonth} onChange={(e) => setCalcForm({ ...calcForm, periodMonth: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Input label="Period year" type="number" value={calcForm.periodYear} onChange={(e) => setCalcForm({ ...calcForm, periodYear: e.target.value })} />
            </div>
            <div style={{ width: 220 }}>
              <Select
                label="Employee (optional)"
                value={calcForm.employeeId}
                onChange={(e) => {
                  const employeeId = e.target.value;
                  const employee = employees.find((entry) => String(entry.id) === employeeId);
                  setCalcForm({
                    ...calcForm,
                    employeeId,
                    employeeName: employee ? String(employee.name ?? employee.code ?? '') : calcForm.employeeName,
                  });
                }}
              >
                <option value="">Ad-hoc / no employee link</option>
                {staffOptions(employees).map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label}
                    {option.hint ? ` - ${option.hint}` : ''}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 190 }}>
              <Input label="Employee name" value={calcForm.employeeName} onChange={(e) => setCalcForm({ ...calcForm, employeeName: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Input label="Basic (INR)" type="number" value={calcForm.basicInr} onChange={(e) => setCalcForm({ ...calcForm, basicInr: e.target.value })} />
            </div>
            <div style={{ width: 110 }}>
              <Input label="DA (INR)" type="number" value={calcForm.daInr} onChange={(e) => setCalcForm({ ...calcForm, daInr: e.target.value })} />
            </div>
            <div style={{ width: 110 }}>
              <Input label="HRA (INR)" type="number" value={calcForm.hraInr} onChange={(e) => setCalcForm({ ...calcForm, hraInr: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Input label="Allowances (INR)" type="number" value={calcForm.allowancesInr} onChange={(e) => setCalcForm({ ...calcForm, allowancesInr: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Input label="Overtime (INR)" type="number" value={calcForm.overtimeInr} onChange={(e) => setCalcForm({ ...calcForm, overtimeInr: e.target.value })} />
            </div>
            <div style={{ width: 120 }}>
              <Input label="Bonus (INR)" type="number" value={calcForm.bonusInr} onChange={(e) => setCalcForm({ ...calcForm, bonusInr: e.target.value })} />
            </div>
            <div style={{ width: 150 }}>
              <Select label="PT state" value={calcForm.ptState} onChange={(e) => setCalcForm({ ...calcForm, ptState: e.target.value })}>
                {PT_STATES.map((state) => (
                  <option key={state} value={state}>
                    {state}
                  </option>
                ))}
              </Select>
            </div>
            <Checkbox label="PF applicable" checked={calcForm.pfApplicable} onCheckedChange={(checked) => setCalcForm({ ...calcForm, pfApplicable: checked })} />
            <Checkbox label="ESI applicable" checked={calcForm.esiApplicable} onCheckedChange={(checked) => setCalcForm({ ...calcForm, esiApplicable: checked })} />
            <Button loading={busy} onClick={calculate}>
              Calculate payroll
            </Button>
          </div>
        </Can>

        {result ? (
          <div style={{ marginTop: 10, padding: 10, border: '1px solid var(--sq-border)', borderRadius: 6, fontSize: 13 }}>
            <strong>{String(result.employeeName ?? 'Ad-hoc employee')}</strong> - {String(result.periodMonth ?? '')}/{String(result.periodYear ?? '')} ({String(result.status ?? '')})
            <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap', marginTop: 6 }}>
              <span>Gross: {String(result.grossInr ?? '0')}</span>
              <span>PF wages: {String(result.pfWagesInr ?? '0')}</span>
              <span>PF employee: {String(result.pfEmployeeInr ?? '0')}</span>
              <span>PF employer: {String(result.pfEmployerInr ?? '0')}</span>
              <span>ESI employee: {String(result.esiEmployeeInr ?? '0')}</span>
              <span>ESI employer: {String(result.esiEmployerInr ?? '0')}</span>
              <span>PT: {String(result.ptInr ?? '0')}</span>
              <span>TDS: {String(result.tdsInr ?? '0')}</span>
              <span>Gratuity provision: {String(result.gratuityProvisionInr ?? '0')}</span>
              <span>Bonus: {String(result.bonusInr ?? '0')}</span>
              <strong>Net pay: {String(result.netPayInr ?? '0')}</strong>
            </div>
            {result.notes ? <div style={{ marginTop: 6, color: 'var(--sq-fg-muted)' }}>{String(result.notes)}</div> : null}
          </div>
        ) : null}
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Statutory payroll runs</h3>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Employee</TableHead>
              <TableHead>Period</TableHead>
              <TableHead>Gross</TableHead>
              <TableHead>PF</TableHead>
              <TableHead>ESI</TableHead>
              <TableHead>PT</TableHead>
              <TableHead>TDS</TableHead>
              <TableHead>Gratuity provision</TableHead>
              <TableHead>Net pay</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {runs.length === 0 ? (
              <TableRow>
                <TableCell colSpan={11}>No statutory payroll runs yet.</TableCell>
              </TableRow>
            ) : (
              runs.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>{String(row.employeeName ?? row.employeeId ?? 'Ad-hoc')}</TableCell>
                  <TableCell>
                    {String(row.periodMonth ?? '')}/{String(row.periodYear ?? '')}
                  </TableCell>
                  <TableCell>{String(row.grossInr ?? '')}</TableCell>
                  <TableCell>
                    {String(row.pfEmployeeInr ?? '')} / {String(row.pfEmployerInr ?? '')}
                  </TableCell>
                  <TableCell>
                    {String(row.esiEmployeeInr ?? '')} / {String(row.esiEmployerInr ?? '')}
                  </TableCell>
                  <TableCell>{String(row.ptInr ?? '')}</TableCell>
                  <TableCell>{String(row.tdsInr ?? '')}</TableCell>
                  <TableCell>{String(row.gratuityProvisionInr ?? '')}</TableCell>
                  <TableCell>{String(row.netPayInr ?? '')}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'FINALIZED' ? 'success' : 'information'}>{statusLabel(String(row.status ?? ''))}</Badge>
                  </TableCell>
                  <TableCell>
                    {row.status === 'DRAFT' ? (
                      <Can anyOf="hr:write:statutory">
                        <Button
                          size="sm"
                          variant="outline"
                          loading={busy}
                          onClick={() =>
                            void run(
                              () => apiFetch(`/hr/statutory/payroll/${String(row.id)}/finalize`, { method: 'POST', body: '{}' }),
                              'Payroll run finalized',
                            )
                          }
                        >
                          Finalize
                        </Button>
                      </Can>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </div>

      <div style={{ border: '1px solid var(--sq-border)', borderRadius: 8, padding: 12 }}>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>Statutory returns (PF / ESI / PT / TDS)</h3>
        <Can anyOf="hr:write:statutory">
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 8 }}>
            <div style={{ width: 140 }}>
              <Select label="Return type" value={returnForm.returnType} onChange={(e) => setReturnForm({ ...returnForm, returnType: e.target.value })}>
                {RETURN_TYPES.map((type) => (
                  <option key={type} value={type}>
                    {type}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ width: 130 }}>
              <Input label="Return month" type="number" value={returnForm.periodMonth} onChange={(e) => setReturnForm({ ...returnForm, periodMonth: e.target.value })} />
            </div>
            <div style={{ width: 130 }}>
              <Input label="Return year" type="number" value={returnForm.periodYear} onChange={(e) => setReturnForm({ ...returnForm, periodYear: e.target.value })} />
            </div>
            <Button loading={busy} onClick={generateReturn}>
              Generate return
            </Button>
          </div>
        </Can>
        <Can anyOf="hr:file:statutory">
          <div style={{ width: 260, marginBottom: 8 }}>
            <Input label="Filing reference" value={filingRef} onChange={(e) => setFilingRef(e.target.value)} />
          </div>
        </Can>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Type</TableHead>
              <TableHead>Period</TableHead>
              <TableHead>Employees</TableHead>
              <TableHead>Employee INR</TableHead>
              <TableHead>Employer INR</TableHead>
              <TableHead>Tax INR</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>File reference</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {returns.length === 0 ? (
              <TableRow>
                <TableCell colSpan={9}>No statutory returns generated yet.</TableCell>
              </TableRow>
            ) : (
              returns.map((row) => (
                <TableRow key={String(row.id)}>
                  <TableCell>
                    <Badge variant="information">{String(row.returnType ?? '')}</Badge>
                  </TableCell>
                  <TableCell>
                    {String(row.periodMonth ?? '')}/{String(row.periodYear ?? '')}
                  </TableCell>
                  <TableCell>{String(row.employeeCount ?? 0)}</TableCell>
                  <TableCell>{String(row.totalEmployeeInr ?? '')}</TableCell>
                  <TableCell>{String(row.totalEmployerInr ?? '')}</TableCell>
                  <TableCell>{String(row.totalTaxInr ?? '')}</TableCell>
                  <TableCell>
                    <Badge variant={row.status === 'FILED' ? 'success' : 'warning'}>{statusLabel(String(row.status ?? ''))}</Badge>
                  </TableCell>
                  <TableCell>{String(row.fileReference ?? '-')}</TableCell>
                  <TableCell>
                    {row.status === 'GENERATED' ? (
                      <Can anyOf="hr:file:statutory">
                        <Button size="sm" variant="outline" loading={busy} onClick={() => markFiled(String(row.id))}>
                          Mark filed
                        </Button>
                      </Can>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </div>
    </Stack>
  );
}
