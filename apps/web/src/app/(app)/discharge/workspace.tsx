'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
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

interface DischargePlan {
  id: string;
  patientId: string;
  admissionId: string | null;
  plannedDate: string;
  dischargeType: string;
  summary: string | null;
  medications: string | null;
  followUpDate: string | null;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
}

interface DischargeSummary {
  id: string;
  patientId: string;
  admissionId: string | null;
  diagnosis: string | null;
  course: string | null;
  dischargeCondition: string | null;
  languageCode: string;
  status: string;
  finalizedBy: string | null;
  finalizedAt: string | null;
}

interface TtoItem {
  id: string;
  dischargePlanId: string;
  drugName: string;
  dose: string;
  frequency: string;
  durationDays: number;
  instructions: string | null;
}

const emptyPlanForm = {
  patientId: '',
  admissionId: '',
  plannedDate: '',
  dischargeType: 'ROUTINE',
  summary: '',
  followUpDate: '',
};
const emptySummaryForm = {
  patientId: '',
  admissionId: '',
  diagnosis: '',
  course: '',
  dischargeCondition: '',
  languageCode: 'en',
};
const emptyTtoForm = {
  dischargePlanId: '',
  drugName: '',
  dose: '',
  frequency: '',
  durationDays: '5',
  instructions: '',
};

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['APPROVED', 'COMPLETED', 'FINALIZED'].includes(upper)) return 'success';
  if (['CANCELLED'].includes(upper)) return 'critical';
  if (['DRAFT', 'PENDING'].includes(upper)) return 'warning';
  if (['IN_PROGRESS'].includes(upper)) return 'information';
  return 'neutral';
}

export function DischargeWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('plans');
  const [plans, setPlans] = useState<DischargePlan[]>([]);
  const [summaries, setSummaries] = useState<DischargeSummary[]>([]);
  const [ttoItems, setTtoItems] = useState<TtoItem[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [planForm, setPlanForm] = useState(emptyPlanForm);
  const [summaryForm, setSummaryForm] = useState(emptySummaryForm);
  const [ttoForm, setTtoForm] = useState(emptyTtoForm);

  const load = useCallback(async () => {
    try {
      const [pl, su, tt] = await Promise.all([
        apiFetch<DischargePlan[]>('/adt-ops/discharge-plans').catch(() => [] as DischargePlan[]),
        apiFetch<DischargeSummary[]>('/adt-ops/discharge-summaries').catch(() => [] as DischargeSummary[]),
        apiFetch<TtoItem[]>('/adt-ops/tto-items').catch(() => [] as TtoItem[]),
      ]);
      setPlans(Array.isArray(pl) ? pl : []);
      setSummaries(Array.isArray(su) ? su : []);
      setTtoItems(Array.isArray(tt) ? tt : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load discharge workspace');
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

  async function createPlan() {
    const ok = await act('/adt-ops/discharge-plans', 'plan', {
      patientId: planForm.patientId,
      admissionId: planForm.admissionId || null,
      plannedDate: planForm.plannedDate,
      dischargeType: planForm.dischargeType,
      summary: planForm.summary || null,
      followUpDate: planForm.followUpDate || null,
    });
    if (ok) {
      setPlanForm(emptyPlanForm);
      setNotice('Discharge plan created.');
    }
  }

  async function createSummary() {
    const ok = await act('/adt-ops/discharge-summaries', 'summary', {
      patientId: summaryForm.patientId,
      admissionId: summaryForm.admissionId || null,
      diagnosis: summaryForm.diagnosis || null,
      course: summaryForm.course || null,
      dischargeCondition: summaryForm.dischargeCondition || null,
      languageCode: summaryForm.languageCode,
    });
    if (ok) {
      setSummaryForm(emptySummaryForm);
      setNotice('Discharge summary saved.');
    }
  }

  async function createTtoItem() {
    const ok = await act('/adt-ops/tto-items', 'tto', {
      dischargePlanId: ttoForm.dischargePlanId,
      drugName: ttoForm.drugName,
      dose: ttoForm.dose,
      frequency: ttoForm.frequency,
      durationDays: Number(ttoForm.durationDays),
      instructions: ttoForm.instructions || null,
    });
    if (ok) {
      setTtoForm(emptyTtoForm);
      setNotice('TTO item added.');
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Discharge planning & summaries')}
        description="Discharge plans, summaries and take-home medications."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Tabs value={tab} onValueChange={setTab}>
        <TabsList>
          <TabsTrigger value="plans">Discharge plans</TabsTrigger>
          <TabsTrigger value="summaries">Summaries</TabsTrigger>
          <TabsTrigger value="tto">TTO</TabsTrigger>
        </TabsList>

        <TabsContent value="plans">
          <Stack gap={16}>
            <ContentPanel>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Patient</TableHead>
                    <TableHead>Planned date</TableHead>
                    <TableHead>Type</TableHead>
                    <TableHead>Follow up</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {plans.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={6}>No discharge plans.</TableCell>
                    </TableRow>
                  ) : null}
                  {plans.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.plannedDate}</TableCell>
                      <TableCell>{row.dischargeType}</TableCell>
                      <TableCell>{row.followUpDate ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="adtops:write:case">
                          <div style={{ display: 'flex', gap: 6 }}>
                            {row.status === 'DRAFT' ? (
                              <Button
                                size="sm"
                                disabled={busy === `plan-${row.id}`}
                                onClick={() =>
                                  void act(`/adt-ops/discharge-plans/${row.id}/status`, `plan-${row.id}`, { status: 'APPROVED' }, 'PATCH')
                                }
                              >
                                Approve
                              </Button>
                            ) : null}
                            {row.status === 'APPROVED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `plan-${row.id}`}
                                onClick={() =>
                                  void act(`/adt-ops/discharge-plans/${row.id}/status`, `plan-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                }
                              >
                                Complete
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
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New discharge plan</h2>
                <div style={{ display: 'grid', gap: 10 }}>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input
                      label="Plan patient ID"
                      value={planForm.patientId}
                      onChange={(e) => setPlanForm({ ...planForm, patientId: e.target.value })}
                    />
                    <Input
                      label="Plan admission ID"
                      value={planForm.admissionId}
                      onChange={(e) => setPlanForm({ ...planForm, admissionId: e.target.value })}
                    />
                    <Input
                      label="Planned date"
                      type="date"
                      value={planForm.plannedDate}
                      onChange={(e) => setPlanForm({ ...planForm, plannedDate: e.target.value })}
                    />
                    <Input
                      label="Discharge type"
                      value={planForm.dischargeType}
                      onChange={(e) => setPlanForm({ ...planForm, dischargeType: e.target.value })}
                    />
                    <Input
                      label="Follow up date"
                      type="date"
                      value={planForm.followUpDate}
                      onChange={(e) => setPlanForm({ ...planForm, followUpDate: e.target.value })}
                    />
                  </div>
                  <Textarea
                    aria-label="Discharge plan summary"
                    rows={2}
                    value={planForm.summary}
                    onChange={(e) => setPlanForm({ ...planForm, summary: e.target.value })}
                  />
                  <div>
                    <Button
                      disabled={
                        busy === 'plan' ||
                        !planForm.patientId.trim() ||
                        !planForm.plannedDate ||
                        !planForm.dischargeType.trim()
                      }
                      onClick={() => void createPlan()}
                    >
                      Create plan
                    </Button>
                  </div>
                </div>
              </ContentPanel>
            </Can>
          </Stack>
        </TabsContent>

        <TabsContent value="summaries">
          <Stack gap={16}>
            <ContentPanel>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Patient</TableHead>
                    <TableHead>Diagnosis</TableHead>
                    <TableHead>Condition</TableHead>
                    <TableHead>Language</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {summaries.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={6}>No discharge summaries.</TableCell>
                    </TableRow>
                  ) : null}
                  {summaries.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                      <TableCell>{row.diagnosis ?? '-'}</TableCell>
                      <TableCell>{row.dischargeCondition ?? '-'}</TableCell>
                      <TableCell>{row.languageCode}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="adtops:write:case">
                          {row.status === 'DRAFT' ? (
                            <Button
                              size="sm"
                              disabled={busy === `summary-${row.id}`}
                              onClick={() =>
                                void act(`/adt-ops/discharge-summaries/${row.id}/finalize`, `summary-${row.id}`, {}, 'PATCH')
                              }
                            >
                              Finalize
                            </Button>
                          ) : null}
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>

            <Can anyOf="adtops:write:case">
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New discharge summary</h2>
                <div style={{ display: 'grid', gap: 10 }}>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input
                      label="Summary patient ID"
                      value={summaryForm.patientId}
                      onChange={(e) => setSummaryForm({ ...summaryForm, patientId: e.target.value })}
                    />
                    <Input
                      label="Summary admission ID"
                      value={summaryForm.admissionId}
                      onChange={(e) => setSummaryForm({ ...summaryForm, admissionId: e.target.value })}
                    />
                    <Input
                      label="Summary diagnosis"
                      value={summaryForm.diagnosis}
                      onChange={(e) => setSummaryForm({ ...summaryForm, diagnosis: e.target.value })}
                    />
                    <Input
                      label="Discharge condition"
                      value={summaryForm.dischargeCondition}
                      onChange={(e) => setSummaryForm({ ...summaryForm, dischargeCondition: e.target.value })}
                    />
                    <Input
                      label="Summary language"
                      value={summaryForm.languageCode}
                      onChange={(e) => setSummaryForm({ ...summaryForm, languageCode: e.target.value })}
                    />
                  </div>
                  <Textarea
                    aria-label="Summary course"
                    rows={2}
                    value={summaryForm.course}
                    onChange={(e) => setSummaryForm({ ...summaryForm, course: e.target.value })}
                  />
                  <div>
                    <Button disabled={busy === 'summary' || !summaryForm.patientId.trim()} onClick={() => void createSummary()}>
                      Save summary
                    </Button>
                  </div>
                </div>
              </ContentPanel>
            </Can>
          </Stack>
        </TabsContent>

        <TabsContent value="tto">
          <Stack gap={16}>
            <ContentPanel>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Plan</TableHead>
                    <TableHead>Drug</TableHead>
                    <TableHead>Dose</TableHead>
                    <TableHead>Frequency</TableHead>
                    <TableHead>Days</TableHead>
                    <TableHead>Instructions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {ttoItems.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={6}>No TTO items.</TableCell>
                    </TableRow>
                  ) : null}
                  {ttoItems.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.dischargePlanId.slice(0, 8)}</TableCell>
                      <TableCell>{row.drugName}</TableCell>
                      <TableCell>{row.dose}</TableCell>
                      <TableCell>{row.frequency}</TableCell>
                      <TableCell>{row.durationDays}</TableCell>
                      <TableCell>{row.instructions ?? '-'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>

            <Can anyOf="adtops:write:case">
              <ContentPanel>
                <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add TTO item</h2>
                <div style={{ display: 'grid', gap: 10 }}>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input
                      label="TTO discharge plan ID"
                      value={ttoForm.dischargePlanId}
                      onChange={(e) => setTtoForm({ ...ttoForm, dischargePlanId: e.target.value })}
                    />
                    <Input
                      label="Drug name"
                      value={ttoForm.drugName}
                      onChange={(e) => setTtoForm({ ...ttoForm, drugName: e.target.value })}
                    />
                    <Input label="Dose" value={ttoForm.dose} onChange={(e) => setTtoForm({ ...ttoForm, dose: e.target.value })} />
                    <Input
                      label="Frequency"
                      value={ttoForm.frequency}
                      onChange={(e) => setTtoForm({ ...ttoForm, frequency: e.target.value })}
                    />
                    <Input
                      label="Duration days"
                      value={ttoForm.durationDays}
                      onChange={(e) => setTtoForm({ ...ttoForm, durationDays: e.target.value })}
                    />
                  </div>
                  <Textarea
                    aria-label="TTO instructions"
                    rows={2}
                    value={ttoForm.instructions}
                    onChange={(e) => setTtoForm({ ...ttoForm, instructions: e.target.value })}
                  />
                  <div>
                    <Button
                      disabled={
                        busy === 'tto' ||
                        !ttoForm.dischargePlanId.trim() ||
                        !ttoForm.drugName.trim() ||
                        !ttoForm.dose.trim() ||
                        !ttoForm.frequency.trim() ||
                        !ttoForm.durationDays.trim()
                      }
                      onClick={() => void createTtoItem()}
                    >
                      Add TTO item
                    </Button>
                  </div>
                </div>
              </ContentPanel>
            </Can>
          </Stack>
        </TabsContent>
      </Tabs>
    </div>
  );
}
