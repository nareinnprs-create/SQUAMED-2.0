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
import { SmartForm, type SmartFormField } from '@/components/ux/smart-form';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const RULE_TYPES = ['REQUIRED', 'REGEX', 'MIN', 'MAX', 'DATE_RANGE'];
const GUARD_ACTIONS = ['NAVIGATION_BLOCKED', 'UNLOAD_BLOCKED', 'DISCARD_CONFIRMED'];

interface Draft {
  id: string;
  userId: string | null;
  formCode: string;
  entityRef: string | null;
  payloadJson: string | null;
  status: string;
  updatedAt: string | null;
}

interface ValidationRule {
  id: string;
  formCode: string;
  fieldKey: string;
  ruleType: string;
  ruleValue: string | null;
  message: string | null;
  status: string;
}

interface WizardDefinition {
  id: string;
  wizardCode: string;
  name: string;
  stepsJson: string | null;
  status: string;
}

interface WizardRun {
  id: string;
  wizardCode: string;
  userId: string | null;
  entityRef: string | null;
  currentStep: number;
  status: string;
  payloadJson: string | null;
  startedAt: string | null;
  completedAt: string | null;
}

interface PickerRegistry {
  id: string;
  pickerCode: string;
  label: string;
  sourceUrl: string | null;
  searchFields: string | null;
  status: string;
}

interface UnsavedGuardLog {
  id: string;
  userId: string | null;
  formCode: string;
  action: string;
  occurredAt: string | null;
  status: string;
}

interface Summary {
  activeDrafts: number;
  submittedDrafts: number;
  activeRules: number;
  activeWizards: number;
  inProgressRuns: number;
  completedRuns: number;
  activePickers: number;
  unsavedGuardEvents: number;
}

const DRAFT_FIELDS: readonly SmartFormField[] = [
  { key: 'formCode', label: 'Form code', required: true, placeholder: 'e.g. OPD_INTAKE' },
  { key: 'entityRef', label: 'Entity ref', placeholder: 'Optional patient/visit reference' },
  { key: 'payloadJson', label: 'Payload JSON', type: 'textarea', rows: 2 },
];
const DRAFT_INITIAL = { formCode: '', entityRef: '', payloadJson: '' };

const emptyRuleForm = { formCode: '', fieldKey: '', ruleType: 'REQUIRED', ruleValue: '', message: '' };
const emptyWizardForm = { wizardCode: '', name: '', stepsJson: '' };
const emptyRunForm = { wizardCode: '', entityRef: '', payloadJson: '' };
const emptyPickerForm = { pickerCode: '', label: '', sourceUrl: '', searchFields: '' };
const emptyGuardForm = { formCode: '', action: 'NAVIGATION_BLOCKED' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['SUBMITTED', 'COMPLETED', 'ACTIVE', 'LOGGED'].includes(upper)) return 'success';
  if (['ABANDONED', 'INACTIVE'].includes(upper)) return 'critical';
  if (['DRAFT'].includes(upper)) return 'warning';
  if (['IN_PROGRESS'].includes(upper)) return 'information';
  return 'neutral';
}

export function FormKitWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('drafts');
  const [drafts, setDrafts] = useState<Draft[]>([]);
  const [rules, setRules] = useState<ValidationRule[]>([]);
  const [wizards, setWizards] = useState<WizardDefinition[]>([]);
  const [runs, setRuns] = useState<WizardRun[]>([]);
  const [pickers, setPickers] = useState<PickerRegistry[]>([]);
  const [guardLogs, setGuardLogs] = useState<UnsavedGuardLog[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [ruleForm, setRuleForm] = useState(emptyRuleForm);
  const [wizardForm, setWizardForm] = useState(emptyWizardForm);
  const [runForm, setRunForm] = useState(emptyRunForm);
  const [pickerForm, setPickerForm] = useState(emptyPickerForm);
  const [guardForm, setGuardForm] = useState(emptyGuardForm);

  const load = useCallback(async () => {
    try {
      const [dr, ru, wi, wr, pk, gl, sum] = await Promise.all([
        apiFetch<Draft[]>('/form-kit/drafts').catch(() => [] as Draft[]),
        apiFetch<ValidationRule[]>('/form-kit/validation-rules').catch(() => [] as ValidationRule[]),
        apiFetch<WizardDefinition[]>('/form-kit/wizards').catch(() => [] as WizardDefinition[]),
        apiFetch<WizardRun[]>('/form-kit/wizard-runs').catch(() => [] as WizardRun[]),
        apiFetch<PickerRegistry[]>('/form-kit/pickers').catch(() => [] as PickerRegistry[]),
        apiFetch<UnsavedGuardLog[]>('/form-kit/unsaved-guard').catch(() => [] as UnsavedGuardLog[]),
        apiFetch<Summary>('/form-kit/summary').catch(() => null),
      ]);
      setDrafts(Array.isArray(dr) ? dr : []);
      setRules(Array.isArray(ru) ? ru : []);
      setWizards(Array.isArray(wi) ? wi : []);
      setRuns(Array.isArray(wr) ? wr : []);
      setPickers(Array.isArray(pk) ? pk : []);
      setGuardLogs(Array.isArray(gl) ? gl : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load form kit workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['formkit'], load);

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

  async function createDraft(values: Record<string, string>) {
    await apiFetch('/form-kit/drafts', {
      method: 'POST',
      body: JSON.stringify({
        formCode: values.formCode,
        entityRef: values.entityRef || null,
        payloadJson: values.payloadJson || null,
      }),
    });
    await load();
    setNotice('Draft saved.');
  }

  async function createRule() {
    const ok = await act('/form-kit/validation-rules', 'rule', {
      formCode: ruleForm.formCode,
      fieldKey: ruleForm.fieldKey,
      ruleType: ruleForm.ruleType,
      ruleValue: ruleForm.ruleType === 'REQUIRED' ? null : ruleForm.ruleValue || null,
      message: ruleForm.message || null,
    });
    if (ok) {
      setRuleForm(emptyRuleForm);
      setNotice('Validation rule added.');
    }
  }

  async function createWizard() {
    const ok = await act('/form-kit/wizards', 'wizard', {
      wizardCode: wizardForm.wizardCode,
      name: wizardForm.name,
      stepsJson: wizardForm.stepsJson || null,
    });
    if (ok) {
      setWizardForm(emptyWizardForm);
      setNotice('Wizard created.');
    }
  }

  async function createRun() {
    const ok = await act('/form-kit/wizard-runs', 'run', {
      wizardCode: runForm.wizardCode,
      entityRef: runForm.entityRef || null,
      payloadJson: runForm.payloadJson || null,
    });
    if (ok) {
      setRunForm(emptyRunForm);
      setNotice('Wizard run started.');
    }
  }

  async function createPicker() {
    const ok = await act('/form-kit/pickers', 'picker', {
      pickerCode: pickerForm.pickerCode,
      label: pickerForm.label,
      sourceUrl: pickerForm.sourceUrl || null,
      searchFields: pickerForm.searchFields || null,
    });
    if (ok) {
      setPickerForm(emptyPickerForm);
      setNotice('Picker registered.');
    }
  }

  async function createGuardLog() {
    const ok = await act('/form-kit/unsaved-guard', 'guard', {
      formCode: guardForm.formCode,
      action: guardForm.action,
    });
    if (ok) {
      setGuardForm(emptyGuardForm);
      setNotice('Unsaved-guard event logged.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active drafts', value: String(summary.activeDrafts ?? 0) },
        { label: 'Submitted drafts', value: String(summary.submittedDrafts ?? 0) },
        { label: 'Active rules', value: String(summary.activeRules ?? 0) },
        { label: 'Active wizards', value: String(summary.activeWizards ?? 0) },
        { label: 'In-progress runs', value: String(summary.inProgressRuns ?? 0) },
        { label: 'Completed runs', value: String(summary.completedRuns ?? 0) },
        { label: 'Active pickers', value: String(summary.activePickers ?? 0) },
        { label: 'Guard events', value: String(summary.unsavedGuardEvents ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Form Kit & Wizards')}
        description="Shared form building blocks: drafts, validation rules, wizard definitions and runs, picker registry and unsaved-changes guard logs."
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
            <TabsTrigger value="drafts">Drafts</TabsTrigger>
            <TabsTrigger value="rules">Validation rules</TabsTrigger>
            <TabsTrigger value="wizards">Wizards</TabsTrigger>
            <TabsTrigger value="runs">Wizard runs</TabsTrigger>
            <TabsTrigger value="pickers">Pickers</TabsTrigger>
            <TabsTrigger value="guard">Unsaved guard</TabsTrigger>
          </TabsList>

          <TabsContent value="drafts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Form</TableHead>
                      <TableHead>Entity ref</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Updated</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {drafts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No drafts saved.</TableCell>
                      </TableRow>
                    ) : null}
                    {drafts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.formCode}</TableCell>
                        <TableCell>{row.entityRef ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.updatedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="formkit:write:form">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `draft-${row.id}`}
                                    onClick={() =>
                                      void act(`/form-kit/drafts/${row.id}/status`, `draft-${row.id}`, { status: 'SUBMITTED' }, 'PATCH')
                                    }
                                  >
                                    Submit
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `draft-${row.id}`}
                                    onClick={() =>
                                      void act(`/form-kit/drafts/${row.id}/status`, `draft-${row.id}`, { status: 'ABANDONED' }, 'PATCH')
                                    }
                                  >
                                    Abandon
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

              <Can anyOf="formkit:write:form">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New draft</h2>
                  <SmartForm
                    fields={DRAFT_FIELDS}
                    initialValues={DRAFT_INITIAL}
                    submitLabel="Save draft"
                    onSubmit={createDraft}
                  />
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="rules">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Form</TableHead>
                      <TableHead>Field</TableHead>
                      <TableHead>Rule</TableHead>
                      <TableHead>Value</TableHead>
                      <TableHead>Message</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {rules.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No validation rules configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {rules.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.formCode}</TableCell>
                        <TableCell>{row.fieldKey}</TableCell>
                        <TableCell>{row.ruleType}</TableCell>
                        <TableCell>{row.ruleValue ?? '-'}</TableCell>
                        <TableCell>{row.message ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="formkit:write:form">
                            <Button
                              size="sm"
                              variant={row.status === 'ACTIVE' ? 'outline' : 'primary'}
                              disabled={busy === `rule-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/form-kit/validation-rules/${row.id}/status`,
                                  `rule-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="formkit:write:form">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add validation rule</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Rule form code" value={ruleForm.formCode} onChange={(e) => setRuleForm({ ...ruleForm, formCode: e.target.value })} />
                      <Input label="Rule field key" value={ruleForm.fieldKey} onChange={(e) => setRuleForm({ ...ruleForm, fieldKey: e.target.value })} />
                      <Select label="Rule type" value={ruleForm.ruleType} onChange={(e) => setRuleForm({ ...ruleForm, ruleType: e.target.value })}>
                        {RULE_TYPES.map((r) => (
                          <option key={r} value={r}>
                            {r}
                          </option>
                        ))}
                      </Select>
                      <Input label="Rule value" value={ruleForm.ruleValue} onChange={(e) => setRuleForm({ ...ruleForm, ruleValue: e.target.value })} />
                      <Input label="Rule message" value={ruleForm.message} onChange={(e) => setRuleForm({ ...ruleForm, message: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'rule' || !ruleForm.formCode.trim() || !ruleForm.fieldKey.trim()}
                        onClick={() => void createRule()}
                      >
                        Add rule
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="wizards">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Steps</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {wizards.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No wizards defined.</TableCell>
                      </TableRow>
                    ) : null}
                    {wizards.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.wizardCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.stepsJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="formkit:manage:wizard">
                            <Button
                              size="sm"
                              variant={row.status === 'ACTIVE' ? 'outline' : 'primary'}
                              disabled={busy === `wizard-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/form-kit/wizards/${row.id}/status`,
                                  `wizard-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="formkit:manage:wizard">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New wizard</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Wizard code" value={wizardForm.wizardCode} onChange={(e) => setWizardForm({ ...wizardForm, wizardCode: e.target.value })} />
                      <Input label="Wizard name" value={wizardForm.name} onChange={(e) => setWizardForm({ ...wizardForm, name: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Wizard steps JSON"
                      rows={2}
                      value={wizardForm.stepsJson}
                      onChange={(e) => setWizardForm({ ...wizardForm, stepsJson: e.target.value })}
                    />
                    <div>
                      <Button
                        disabled={busy === 'wizard' || !wizardForm.wizardCode.trim() || !wizardForm.name.trim()}
                        onClick={() => void createWizard()}
                      >
                        Create wizard
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="runs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Wizard</TableHead>
                      <TableHead>Entity ref</TableHead>
                      <TableHead>Step</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Started</TableHead>
                      <TableHead>Completed</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {runs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No wizard runs started.</TableCell>
                      </TableRow>
                    ) : null}
                    {runs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.wizardCode}</TableCell>
                        <TableCell>{row.entityRef ?? '-'}</TableCell>
                        <TableCell>{row.currentStep}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.startedAt ?? '-'}</TableCell>
                        <TableCell>{row.completedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="formkit:write:form">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'IN_PROGRESS' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `run-${row.id}`}
                                    onClick={() =>
                                      void act(`/form-kit/wizard-runs/${row.id}/status`, `run-${row.id}`, { status: 'COMPLETED' }, 'PATCH')
                                    }
                                  >
                                    Complete
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `run-${row.id}`}
                                    onClick={() =>
                                      void act(`/form-kit/wizard-runs/${row.id}/status`, `run-${row.id}`, { status: 'ABANDONED' }, 'PATCH')
                                    }
                                  >
                                    Abandon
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

              <Can anyOf="formkit:write:form">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Start wizard run</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Run wizard code" value={runForm.wizardCode} onChange={(e) => setRunForm({ ...runForm, wizardCode: e.target.value })} />
                      <Input label="Run entity ref" value={runForm.entityRef} onChange={(e) => setRunForm({ ...runForm, entityRef: e.target.value })} />
                      <Input label="Run payload JSON" value={runForm.payloadJson} onChange={(e) => setRunForm({ ...runForm, payloadJson: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'run' || !runForm.wizardCode.trim()} onClick={() => void createRun()}>
                        Start wizard run
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="pickers">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Label</TableHead>
                      <TableHead>Source URL</TableHead>
                      <TableHead>Search fields</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {pickers.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No pickers registered.</TableCell>
                      </TableRow>
                    ) : null}
                    {pickers.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.pickerCode}</TableCell>
                        <TableCell>{row.label}</TableCell>
                        <TableCell>{row.sourceUrl ?? '-'}</TableCell>
                        <TableCell>{row.searchFields ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="formkit:write:form">
                            <Button
                              size="sm"
                              variant={row.status === 'ACTIVE' ? 'outline' : 'primary'}
                              disabled={busy === `picker-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/form-kit/pickers/${row.id}/status`,
                                  `picker-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="formkit:write:form">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register picker</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Picker code" value={pickerForm.pickerCode} onChange={(e) => setPickerForm({ ...pickerForm, pickerCode: e.target.value })} />
                      <Input label="Picker label" value={pickerForm.label} onChange={(e) => setPickerForm({ ...pickerForm, label: e.target.value })} />
                      <Input label="Picker source URL" value={pickerForm.sourceUrl} onChange={(e) => setPickerForm({ ...pickerForm, sourceUrl: e.target.value })} />
                      <Input label="Picker search fields" value={pickerForm.searchFields} onChange={(e) => setPickerForm({ ...pickerForm, searchFields: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'picker' || !pickerForm.pickerCode.trim() || !pickerForm.label.trim()}
                        onClick={() => void createPicker()}
                      >
                        Add picker
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="guard">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Form</TableHead>
                      <TableHead>Action</TableHead>
                      <TableHead>Occurred at</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {guardLogs.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No unsaved-guard events logged.</TableCell>
                      </TableRow>
                    ) : null}
                    {guardLogs.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.formCode}</TableCell>
                        <TableCell>{row.action}</TableCell>
                        <TableCell>{row.occurredAt ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="formkit:write:form">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Log unsaved-guard event</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Guard form code" value={guardForm.formCode} onChange={(e) => setGuardForm({ ...guardForm, formCode: e.target.value })} />
                      <Select label="Guard action" value={guardForm.action} onChange={(e) => setGuardForm({ ...guardForm, action: e.target.value })}>
                        {GUARD_ACTIONS.map((a) => (
                          <option key={a} value={a}>
                            {a}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button disabled={busy === 'guard' || !guardForm.formCode.trim()} onClick={() => void createGuardLog()}>
                        Log guard event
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
