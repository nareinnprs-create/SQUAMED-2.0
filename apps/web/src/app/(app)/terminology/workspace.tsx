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
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const EQUIVALENCES = ['EQUIVALENT', 'RELATED', 'NARROWER', 'BROADER', 'UNMATCHED'];
const FHIR_RESOURCE_TYPES = ['Patient', 'Encounter', 'Observation', 'DiagnosticReport', 'MedicationRequest', 'Claim'];
const HL7_MESSAGE_TYPES = ['ADT^A01', 'ORU^R01', 'ORM^O01'];
const HL7_DIRECTIONS = ['INBOUND', 'OUTBOUND'];

interface CodeSystem {
  id: string;
  code: string;
  name: string;
  version: string | null;
  status: string;
}

interface ConceptMap {
  id: string;
  sourceSystem: string;
  sourceCode: string;
  targetSystem: string;
  targetCode: string;
  equivalence: string;
  status: string;
}

interface FhirResource {
  id: string;
  patientId: string | null;
  resourceType: string;
  resourceId: string;
  fhirVersion: string;
  status: string;
  validatedAt: string | null;
}

interface Hl7Message {
  id: string;
  messageType: string;
  direction: string;
  messageControlId: string;
  status: string;
  processedAt: string | null;
}

interface DicomStudy {
  id: string;
  patientId: string | null;
  studyUid: string;
  modality: string | null;
  accessionNo: string | null;
  pacsUrl: string | null;
  status: string;
}

interface IheDocument {
  id: string;
  patientId: string | null;
  documentType: string;
  documentUid: string;
  repositoryUrl: string | null;
  status: string;
}

interface NamasteMapping {
  id: string;
  diagnosisCode: string;
  namasteCode: string;
  description: string | null;
  status: string;
}

interface Summary {
  activeCodeSystems: number;
  activeConceptMaps: number;
  validFhirResources: number;
  processedHl7Messages: number;
  availableDicomStudies: number;
  acceptedIheDocuments: number;
  activeNamasteMappings: number;
  totalRecords: number;
}

const emptyCodeSystemForm = { code: '', name: '', version: '' };
const emptyConceptMapForm = {
  sourceSystem: '',
  sourceCode: '',
  targetSystem: '',
  targetCode: '',
  equivalence: 'EQUIVALENT',
};
const emptyFhirForm = {
  patientId: '',
  resourceType: 'Observation',
  resourceId: '',
  fhirVersion: 'R4',
  payload: '',
};
const emptyHl7Form = {
  messageType: 'ADT^A01',
  direction: 'INBOUND',
  messageControlId: '',
  payload: '',
};
const emptyDicomForm = { patientId: '', studyUid: '', modality: '', accessionNo: '', pacsUrl: '' };
const emptyIheForm = { patientId: '', documentType: '', documentUid: '', repositoryUrl: '' };
const emptyNamasteForm = { diagnosisCode: '', namasteCode: '', description: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'VALID', 'PROCESSED', 'AVAILABLE', 'REGISTERED', 'ACCEPTED', 'SUBMITTED'].includes(upper)) return 'success';
  if (['INACTIVE', 'DEPRECATED', 'INVALID', 'FAILED', 'REJECTED', 'ARCHIVED'].includes(upper)) return 'critical';
  if (['RECEIVED'].includes(upper)) return 'warning';
  return 'neutral';
}

export function TerminologyWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('code-systems');
  const [codeSystems, setCodeSystems] = useState<CodeSystem[]>([]);
  const [conceptMaps, setConceptMaps] = useState<ConceptMap[]>([]);
  const [fhirResources, setFhirResources] = useState<FhirResource[]>([]);
  const [hl7Messages, setHl7Messages] = useState<Hl7Message[]>([]);
  const [dicomStudies, setDicomStudies] = useState<DicomStudy[]>([]);
  const [iheDocuments, setIheDocuments] = useState<IheDocument[]>([]);
  const [namasteMappings, setNamasteMappings] = useState<NamasteMapping[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [codeSystemForm, setCodeSystemForm] = useState(emptyCodeSystemForm);
  const [conceptMapForm, setConceptMapForm] = useState(emptyConceptMapForm);
  const [fhirForm, setFhirForm] = useState(emptyFhirForm);
  const [hl7Form, setHl7Form] = useState(emptyHl7Form);
  const [dicomForm, setDicomForm] = useState(emptyDicomForm);
  const [iheForm, setIheForm] = useState(emptyIheForm);
  const [namasteForm, setNamasteForm] = useState(emptyNamasteForm);

  const load = useCallback(async () => {
    try {
      const [cs, cm, fh, hl, di, ih, nm, sum] = await Promise.all([
        apiFetch<CodeSystem[]>('/terminology/code-systems').catch(() => [] as CodeSystem[]),
        apiFetch<ConceptMap[]>('/terminology/concept-maps').catch(() => [] as ConceptMap[]),
        apiFetch<FhirResource[]>('/terminology/fhir-resources').catch(() => [] as FhirResource[]),
        apiFetch<Hl7Message[]>('/terminology/hl7-messages').catch(() => [] as Hl7Message[]),
        apiFetch<DicomStudy[]>('/terminology/dicom-studies').catch(() => [] as DicomStudy[]),
        apiFetch<IheDocument[]>('/terminology/ihe-documents').catch(() => [] as IheDocument[]),
        apiFetch<NamasteMapping[]>('/terminology/namaste-mappings').catch(() => [] as NamasteMapping[]),
        apiFetch<Summary>('/terminology/summary').catch(() => null),
      ]);
      setCodeSystems(Array.isArray(cs) ? cs : []);
      setConceptMaps(Array.isArray(cm) ? cm : []);
      setFhirResources(Array.isArray(fh) ? fh : []);
      setHl7Messages(Array.isArray(hl) ? hl : []);
      setDicomStudies(Array.isArray(di) ? di : []);
      setIheDocuments(Array.isArray(ih) ? ih : []);
      setNamasteMappings(Array.isArray(nm) ? nm : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load terminology registry');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['terminology'], load);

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

  async function createCodeSystem() {
    const ok = await act('/terminology/code-systems', 'code-system', {
      code: codeSystemForm.code,
      name: codeSystemForm.name,
      version: codeSystemForm.version || null,
    });
    if (ok) {
      setCodeSystemForm(emptyCodeSystemForm);
      setNotice('Code system saved.');
    }
  }

  async function createConceptMap() {
    const ok = await act('/terminology/concept-maps', 'concept-map', {
      sourceSystem: conceptMapForm.sourceSystem,
      sourceCode: conceptMapForm.sourceCode,
      targetSystem: conceptMapForm.targetSystem,
      targetCode: conceptMapForm.targetCode,
      equivalence: conceptMapForm.equivalence,
    });
    if (ok) {
      setConceptMapForm(emptyConceptMapForm);
      setNotice('Concept map saved.');
    }
  }

  async function createFhirResource() {
    const ok = await act('/terminology/fhir-resources', 'fhir', {
      patientId: fhirForm.patientId || null,
      resourceType: fhirForm.resourceType,
      resourceId: fhirForm.resourceId,
      fhirVersion: fhirForm.fhirVersion || 'R4',
      payload: fhirForm.payload || null,
    });
    if (ok) {
      setFhirForm(emptyFhirForm);
      setNotice('FHIR resource recorded.');
    }
  }

  async function createHl7Message() {
    const ok = await act('/terminology/hl7-messages', 'hl7', {
      messageType: hl7Form.messageType,
      direction: hl7Form.direction,
      messageControlId: hl7Form.messageControlId,
      payload: hl7Form.payload || null,
    });
    if (ok) {
      setHl7Form(emptyHl7Form);
      setNotice('HL7 message logged.');
    }
  }

  async function createDicomStudy() {
    const ok = await act('/terminology/dicom-studies', 'dicom', {
      patientId: dicomForm.patientId || null,
      studyUid: dicomForm.studyUid,
      modality: dicomForm.modality || null,
      accessionNo: dicomForm.accessionNo || null,
      pacsUrl: dicomForm.pacsUrl || null,
    });
    if (ok) {
      setDicomForm(emptyDicomForm);
      setNotice('DICOM study registered.');
    }
  }

  async function createIheDocument() {
    const ok = await act('/terminology/ihe-documents', 'ihe', {
      patientId: iheForm.patientId || null,
      documentType: iheForm.documentType,
      documentUid: iheForm.documentUid,
      repositoryUrl: iheForm.repositoryUrl || null,
    });
    if (ok) {
      setIheForm(emptyIheForm);
      setNotice('IHE document submitted.');
    }
  }

  async function createNamasteMapping() {
    const ok = await act('/terminology/namaste-mappings', 'namaste', {
      diagnosisCode: namasteForm.diagnosisCode,
      namasteCode: namasteForm.namasteCode,
      description: namasteForm.description || null,
    });
    if (ok) {
      setNamasteForm(emptyNamasteForm);
      setNotice('NAMASTE mapping saved.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active code systems', value: String(summary.activeCodeSystems ?? 0) },
        { label: 'Active concept maps', value: String(summary.activeConceptMaps ?? 0) },
        { label: 'Valid FHIR resources', value: String(summary.validFhirResources ?? 0) },
        { label: 'Processed HL7 messages', value: String(summary.processedHl7Messages ?? 0) },
        { label: 'DICOM studies', value: String(summary.availableDicomStudies ?? 0) },
        { label: 'IHE documents', value: String(summary.acceptedIheDocuments ?? 0) },
        { label: 'Active NAMASTE mappings', value: String(summary.activeNamasteMappings ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Terminology & Interop Registry')}
        description="Code systems, concept maps, FHIR resources, HL7 messages, DICOM studies, IHE documents and NAMASTE mappings."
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
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(150px, 1fr))', gap: 10 }}>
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
            <TabsTrigger value="code-systems">Code systems</TabsTrigger>
            <TabsTrigger value="concept-maps">Concept maps</TabsTrigger>
            <TabsTrigger value="fhir">FHIR</TabsTrigger>
            <TabsTrigger value="hl7">HL7</TabsTrigger>
            <TabsTrigger value="dicom">DICOM</TabsTrigger>
            <TabsTrigger value="ihe">IHE</TabsTrigger>
            <TabsTrigger value="namaste">NAMASTE</TabsTrigger>
          </TabsList>

          <TabsContent value="code-systems">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Version</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {codeSystems.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No code systems registered.</TableCell>
                      </TableRow>
                    ) : null}
                    {codeSystems.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.code}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.version ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="terminology:write:registry">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `cs-${row.id}`}
                                  onClick={() => void act(`/terminology/code-systems/${row.id}/status`, `cs-${row.id}`, { status: 'ACTIVE' }, 'PATCH')}
                                >
                                  Activate
                                </Button>
                              ) : (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `cs-${row.id}`}
                                  onClick={() => void act(`/terminology/code-systems/${row.id}/status`, `cs-${row.id}`, { status: 'INACTIVE' }, 'PATCH')}
                                >
                                  Deactivate
                                </Button>
                              )}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="terminology:write:registry">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add code system</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Code system code" value={codeSystemForm.code} onChange={(e) => setCodeSystemForm({ ...codeSystemForm, code: e.target.value })} />
                    <Input label="Code system name" value={codeSystemForm.name} onChange={(e) => setCodeSystemForm({ ...codeSystemForm, name: e.target.value })} />
                    <Input label="Code system version" value={codeSystemForm.version} onChange={(e) => setCodeSystemForm({ ...codeSystemForm, version: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={busy === 'code-system' || !codeSystemForm.code.trim() || !codeSystemForm.name.trim()}
                      onClick={() => void createCodeSystem()}
                    >
                      Create code system
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="concept-maps">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Source system</TableHead>
                      <TableHead>Source code</TableHead>
                      <TableHead>Target system</TableHead>
                      <TableHead>Target code</TableHead>
                      <TableHead>Equivalence</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {conceptMaps.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No concept maps defined.</TableCell>
                      </TableRow>
                    ) : null}
                    {conceptMaps.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.sourceSystem}</TableCell>
                        <TableCell>{row.sourceCode}</TableCell>
                        <TableCell>{row.targetSystem}</TableCell>
                        <TableCell>{row.targetCode}</TableCell>
                        <TableCell>{row.equivalence}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="terminology:manage:map">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `cm-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/terminology/concept-maps/${row.id}/status`,
                                  `cm-${row.id}`,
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

              <Can anyOf="terminology:manage:map">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add concept map</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="Concept map source system" value={conceptMapForm.sourceSystem} onChange={(e) => setConceptMapForm({ ...conceptMapForm, sourceSystem: e.target.value })} />
                    <Input label="Concept map source code" value={conceptMapForm.sourceCode} onChange={(e) => setConceptMapForm({ ...conceptMapForm, sourceCode: e.target.value })} />
                    <Input label="Concept map target system" value={conceptMapForm.targetSystem} onChange={(e) => setConceptMapForm({ ...conceptMapForm, targetSystem: e.target.value })} />
                    <Input label="Concept map target code" value={conceptMapForm.targetCode} onChange={(e) => setConceptMapForm({ ...conceptMapForm, targetCode: e.target.value })} />
                    <Select label="Equivalence" value={conceptMapForm.equivalence} onChange={(e) => setConceptMapForm({ ...conceptMapForm, equivalence: e.target.value })}>
                      {EQUIVALENCES.map((eq) => (
                        <option key={eq} value={eq}>
                          {eq}
                        </option>
                      ))}
                    </Select>
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button
                      disabled={
                        busy === 'concept-map' ||
                        !conceptMapForm.sourceSystem.trim() ||
                        !conceptMapForm.sourceCode.trim() ||
                        !conceptMapForm.targetSystem.trim() ||
                        !conceptMapForm.targetCode.trim()
                      }
                      onClick={() => void createConceptMap()}
                    >
                      Create concept map
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="fhir">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Resource type</TableHead>
                      <TableHead>Resource ID</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>FHIR version</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Validated at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {fhirResources.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No FHIR resources recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {fhirResources.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.resourceType}</TableCell>
                        <TableCell>{row.resourceId}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.fhirVersion}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.validatedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="terminology:write:registry">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'VALID' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `fh-${row.id}`}
                                  onClick={() => void act(`/terminology/fhir-resources/${row.id}/status`, `fh-${row.id}`, { status: 'VALID' }, 'PATCH')}
                                >
                                  Validate
                                </Button>
                              ) : null}
                              {row.status !== 'ARCHIVED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `fh-${row.id}`}
                                  onClick={() => void act(`/terminology/fhir-resources/${row.id}/status`, `fh-${row.id}`, { status: 'ARCHIVED' }, 'PATCH')}
                                >
                                  Archive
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

              <Can anyOf="terminology:write:registry">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record FHIR resource</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Select label="FHIR resource type" value={fhirForm.resourceType} onChange={(e) => setFhirForm({ ...fhirForm, resourceType: e.target.value })}>
                      {FHIR_RESOURCE_TYPES.map((rt) => (
                        <option key={rt} value={rt}>
                          {rt}
                        </option>
                      ))}
                    </Select>
                    <Input label="FHIR resource ID" value={fhirForm.resourceId} onChange={(e) => setFhirForm({ ...fhirForm, resourceId: e.target.value })} />
                    <Input label="FHIR patient ID" value={fhirForm.patientId} onChange={(e) => setFhirForm({ ...fhirForm, patientId: e.target.value })} />
                    <Input label="FHIR version" value={fhirForm.fhirVersion} onChange={(e) => setFhirForm({ ...fhirForm, fhirVersion: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Textarea aria-label="FHIR payload" rows={2} value={fhirForm.payload} onChange={(e) => setFhirForm({ ...fhirForm, payload: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'fhir' || !fhirForm.resourceId.trim()} onClick={() => void createFhirResource()}>
                      Record FHIR resource
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="hl7">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Message type</TableHead>
                      <TableHead>Direction</TableHead>
                      <TableHead>Control ID</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Processed at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {hl7Messages.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No HL7 messages logged.</TableCell>
                      </TableRow>
                    ) : null}
                    {hl7Messages.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.messageType}</TableCell>
                        <TableCell>{row.direction}</TableCell>
                        <TableCell>{row.messageControlId}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.processedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="terminology:write:registry">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'RECEIVED' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `hl-${row.id}`}
                                  onClick={() => void act(`/terminology/hl7-messages/${row.id}/status`, `hl-${row.id}`, { status: 'PROCESSED' }, 'PATCH')}
                                >
                                  Mark processed
                                </Button>
                              ) : null}
                              {row.status === 'RECEIVED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `hl-${row.id}`}
                                  onClick={() => void act(`/terminology/hl7-messages/${row.id}/status`, `hl-${row.id}`, { status: 'FAILED' }, 'PATCH')}
                                >
                                  Mark failed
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

              <Can anyOf="terminology:write:registry">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Log HL7 message</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Select label="HL7 message type" value={hl7Form.messageType} onChange={(e) => setHl7Form({ ...hl7Form, messageType: e.target.value })}>
                      {HL7_MESSAGE_TYPES.map((mt) => (
                        <option key={mt} value={mt}>
                          {mt}
                        </option>
                      ))}
                    </Select>
                    <Select label="HL7 direction" value={hl7Form.direction} onChange={(e) => setHl7Form({ ...hl7Form, direction: e.target.value })}>
                      {HL7_DIRECTIONS.map((d) => (
                        <option key={d} value={d}>
                          {d}
                        </option>
                      ))}
                    </Select>
                    <Input label="Message control ID" value={hl7Form.messageControlId} onChange={(e) => setHl7Form({ ...hl7Form, messageControlId: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Textarea aria-label="HL7 payload" rows={2} value={hl7Form.payload} onChange={(e) => setHl7Form({ ...hl7Form, payload: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'hl7' || !hl7Form.messageControlId.trim()} onClick={() => void createHl7Message()}>
                      Log HL7 message
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="dicom">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Study UID</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Modality</TableHead>
                      <TableHead>Accession no</TableHead>
                      <TableHead>PACS URL</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {dicomStudies.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No DICOM studies registered.</TableCell>
                      </TableRow>
                    ) : null}
                    {dicomStudies.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.studyUid}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.modality ?? '-'}</TableCell>
                        <TableCell>{row.accessionNo ?? '-'}</TableCell>
                        <TableCell>{row.pacsUrl ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="terminology:write:registry">
                            {row.status !== 'AVAILABLE' ? (
                              <Button
                                size="sm"
                                disabled={busy === `di-${row.id}`}
                                onClick={() => void act(`/terminology/dicom-studies/${row.id}/status`, `di-${row.id}`, { status: 'AVAILABLE' }, 'PATCH')}
                              >
                                Mark available
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="terminology:write:registry">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register DICOM study</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="DICOM study UID" value={dicomForm.studyUid} onChange={(e) => setDicomForm({ ...dicomForm, studyUid: e.target.value })} />
                    <Input label="DICOM patient ID" value={dicomForm.patientId} onChange={(e) => setDicomForm({ ...dicomForm, patientId: e.target.value })} />
                    <Input label="Modality" value={dicomForm.modality} onChange={(e) => setDicomForm({ ...dicomForm, modality: e.target.value })} />
                    <Input label="Accession number" value={dicomForm.accessionNo} onChange={(e) => setDicomForm({ ...dicomForm, accessionNo: e.target.value })} />
                    <Input label="PACS URL" value={dicomForm.pacsUrl} onChange={(e) => setDicomForm({ ...dicomForm, pacsUrl: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'dicom' || !dicomForm.studyUid.trim()} onClick={() => void createDicomStudy()}>
                      Register DICOM study
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="ihe">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Document type</TableHead>
                      <TableHead>Document UID</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Repository URL</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {iheDocuments.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No IHE documents submitted.</TableCell>
                      </TableRow>
                    ) : null}
                    {iheDocuments.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.documentType}</TableCell>
                        <TableCell>{row.documentUid}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.repositoryUrl ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="terminology:write:registry">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'SUBMITTED' ? (
                                <>
                                  <Button
                                    size="sm"
                                    disabled={busy === `ih-${row.id}`}
                                    onClick={() => void act(`/terminology/ihe-documents/${row.id}/status`, `ih-${row.id}`, { status: 'ACCEPTED' }, 'PATCH')}
                                  >
                                    Accept
                                  </Button>
                                  <Button
                                    size="sm"
                                    variant="outline"
                                    disabled={busy === `ih-${row.id}`}
                                    onClick={() => void act(`/terminology/ihe-documents/${row.id}/status`, `ih-${row.id}`, { status: 'REJECTED' }, 'PATCH')}
                                  >
                                    Reject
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

              <Can anyOf="terminology:write:registry">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Submit IHE document</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="IHE document type" value={iheForm.documentType} onChange={(e) => setIheForm({ ...iheForm, documentType: e.target.value })} />
                    <Input label="IHE document UID" value={iheForm.documentUid} onChange={(e) => setIheForm({ ...iheForm, documentUid: e.target.value })} />
                    <Input label="IHE patient ID" value={iheForm.patientId} onChange={(e) => setIheForm({ ...iheForm, patientId: e.target.value })} />
                    <Input label="Repository URL" value={iheForm.repositoryUrl} onChange={(e) => setIheForm({ ...iheForm, repositoryUrl: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'ihe' || !iheForm.documentType.trim() || !iheForm.documentUid.trim()} onClick={() => void createIheDocument()}>
                      Submit IHE document
                    </Button>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="namaste">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Diagnosis code</TableHead>
                      <TableHead>NAMASTE code</TableHead>
                      <TableHead>Description</TableHead>
                      <TableHead>Status</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {namasteMappings.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No NAMASTE mappings defined.</TableCell>
                      </TableRow>
                    ) : null}
                    {namasteMappings.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.diagnosisCode}</TableCell>
                        <TableCell>{row.namasteCode}</TableCell>
                        <TableCell>{row.description ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="terminology:manage:map">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Add NAMASTE mapping</h2>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                    <Input label="NAMASTE diagnosis code" value={namasteForm.diagnosisCode} onChange={(e) => setNamasteForm({ ...namasteForm, diagnosisCode: e.target.value })} />
                    <Input label="NAMASTE code" value={namasteForm.namasteCode} onChange={(e) => setNamasteForm({ ...namasteForm, namasteCode: e.target.value })} />
                    <Input label="NAMASTE description" value={namasteForm.description} onChange={(e) => setNamasteForm({ ...namasteForm, description: e.target.value })} />
                  </div>
                  <div style={{ marginTop: 10 }}>
                    <Button disabled={busy === 'namaste' || !namasteForm.diagnosisCode.trim() || !namasteForm.namasteCode.trim()} onClick={() => void createNamasteMapping()}>
                      Create NAMASTE mapping
                    </Button>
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

