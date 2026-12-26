'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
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
import { DicomCanvasViewer, type DicomViewerAnnotation, type DicomViewerImage } from '@/components/imaging/dicom-canvas-viewer';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const ANNOTATION_TYPES = ['ARROW', 'CIRCLE', 'TEXT', 'MEASUREMENT'];

interface Series {
  id: string;
  patientId: string | null;
  studyUid: string;
  seriesUid: string;
  modality: string | null;
  bodyPart: string | null;
  imageCount: number;
  status: string;
  createdAt: string | null;
}

interface Instance {
  id: string;
  seriesId: string | null;
  sopInstanceUid: string;
  instanceNumber: number;
  imageUrl: string | null;
  thumbnailUrl: string | null;
  status: string;
  createdAt: string | null;
}

interface Preset {
  id: string;
  presetCode: string;
  name: string;
  windowWidth: number;
  windowLevel: number;
  status: string;
}

interface Annotation {
  id: string;
  seriesId: string | null;
  patientId: string | null;
  annotationType: string;
  coordinates: string | null;
  note: string | null;
  status: string;
  createdAt: string | null;
}

interface Layout {
  id: string;
  layoutCode: string;
  name: string;
  rows: number;
  cols: number;
  status: string;
}

interface SessionEvent {
  id: string;
  sessionId: string | null;
  eventType: string;
  detail: string | null;
  occurredAt: string;
}

interface Summary {
  loadedSeries: number;
  failedSeries: number;
  availableInstances: number;
  missingInstances: number;
  activePresets: number;
  activeAnnotations: number;
  activeLayouts: number;
  sessionEvents: number;
}

const emptySeriesForm = { patientId: '', studyUid: '', seriesUid: '', modality: '', bodyPart: '', imageCount: '0' };
const emptyInstanceForm = { seriesId: '', sopInstanceUid: '', instanceNumber: '1', imageUrl: '', thumbnailUrl: '' };
const emptyPresetForm = { presetCode: '', name: '', windowWidth: '400', windowLevel: '40' };
const emptyAnnotationForm = { seriesId: '', patientId: '', annotationType: 'ARROW', coordinates: '', note: '' };
const emptyLayoutForm = { layoutCode: '', name: '', rows: '2', cols: '2' };
const emptyEventForm = { sessionId: '', eventType: '', detail: '' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['LOADED', 'AVAILABLE', 'ACTIVE'].includes(upper)) return 'success';
  if (['FAILED', 'MISSING', 'ARCHIVED'].includes(upper)) return 'critical';
  if (['INACTIVE'].includes(upper)) return 'warning';
  return 'neutral';
}

export function DicomViewerWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('series');
  const [series, setSeries] = useState<Series[]>([]);
  const [instances, setInstances] = useState<Instance[]>([]);
  const [presets, setPresets] = useState<Preset[]>([]);
  const [annotations, setAnnotations] = useState<Annotation[]>([]);
  const [layouts, setLayouts] = useState<Layout[]>([]);
  const [events, setEvents] = useState<SessionEvent[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [seriesForm, setSeriesForm] = useState(emptySeriesForm);
  const [instanceForm, setInstanceForm] = useState(emptyInstanceForm);
  const [presetForm, setPresetForm] = useState(emptyPresetForm);
  const [annotationForm, setAnnotationForm] = useState(emptyAnnotationForm);
  const [layoutForm, setLayoutForm] = useState(emptyLayoutForm);
  const [eventForm, setEventForm] = useState(emptyEventForm);

  const load = useCallback(async () => {
    try {
      const [se, ins, pre, ann, lay, evt, sum] = await Promise.all([
        apiFetch<Series[]>('/dicom-viewer/series').catch(() => [] as Series[]),
        apiFetch<Instance[]>('/dicom-viewer/instances').catch(() => [] as Instance[]),
        apiFetch<Preset[]>('/dicom-viewer/presets').catch(() => [] as Preset[]),
        apiFetch<Annotation[]>('/dicom-viewer/annotations').catch(() => [] as Annotation[]),
        apiFetch<Layout[]>('/dicom-viewer/layouts').catch(() => [] as Layout[]),
        apiFetch<SessionEvent[]>('/dicom-viewer/session-events').catch(() => [] as SessionEvent[]),
        apiFetch<Summary>('/dicom-viewer/summary').catch(() => null),
      ]);
      setSeries(Array.isArray(se) ? se : []);
      setInstances(Array.isArray(ins) ? ins : []);
      setPresets(Array.isArray(pre) ? pre : []);
      setAnnotations(Array.isArray(ann) ? ann : []);
      setLayouts(Array.isArray(lay) ? lay : []);
      setEvents(Array.isArray(evt) ? evt : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load DICOM viewer workspace');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['dicomview'], load);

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

  async function createSeries() {
    const ok = await act('/dicom-viewer/series', 'series', {
      patientId: seriesForm.patientId.trim() || null,
      studyUid: seriesForm.studyUid,
      seriesUid: seriesForm.seriesUid,
      modality: seriesForm.modality || null,
      bodyPart: seriesForm.bodyPart || null,
      imageCount: Number(seriesForm.imageCount || 0),
    });
    if (ok) {
      setSeriesForm(emptySeriesForm);
      setNotice('DICOM series registered.');
    }
  }

  async function createInstance() {
    const ok = await act('/dicom-viewer/instances', 'instance', {
      seriesId: instanceForm.seriesId.trim() || null,
      sopInstanceUid: instanceForm.sopInstanceUid,
      instanceNumber: Number(instanceForm.instanceNumber || 1),
      imageUrl: instanceForm.imageUrl || null,
      thumbnailUrl: instanceForm.thumbnailUrl || null,
    });
    if (ok) {
      setInstanceForm(emptyInstanceForm);
      setNotice('DICOM instance registered.');
    }
  }

  async function createPreset() {
    const ok = await act('/dicom-viewer/presets', 'preset', {
      presetCode: presetForm.presetCode,
      name: presetForm.name,
      windowWidth: Number(presetForm.windowWidth),
      windowLevel: Number(presetForm.windowLevel),
    });
    if (ok) {
      setPresetForm(emptyPresetForm);
      setNotice('Window preset created.');
    }
  }

  async function createAnnotation() {
    const ok = await act('/dicom-viewer/annotations', 'annotation', {
      seriesId: annotationForm.seriesId.trim() || null,
      patientId: annotationForm.patientId.trim() || null,
      annotationType: annotationForm.annotationType,
      coordinates: annotationForm.coordinates || null,
      note: annotationForm.note || null,
    });
    if (ok) {
      setAnnotationForm(emptyAnnotationForm);
      setNotice('Annotation saved.');
    }
  }

  async function createLayout() {
    const ok = await act('/dicom-viewer/layouts', 'layout', {
      layoutCode: layoutForm.layoutCode,
      name: layoutForm.name,
      rows: Number(layoutForm.rows),
      cols: Number(layoutForm.cols),
    });
    if (ok) {
      setLayoutForm(emptyLayoutForm);
      setNotice('Viewer layout created.');
    }
  }

  async function createEvent() {
    const ok = await act('/dicom-viewer/session-events', 'event', {
      sessionId: eventForm.sessionId.trim() || null,
      eventType: eventForm.eventType,
      detail: eventForm.detail || null,
    });
    if (ok) {
      setEventForm(emptyEventForm);
      setNotice('Session event recorded.');
    }
  }

  const viewerImages: DicomViewerImage[] = useMemo(
    () =>
      instances
        .filter((row) => row.status === 'AVAILABLE')
        .map((row) => ({
          id: row.id,
          label: `Instance ${row.instanceNumber}`,
          imageUrl: row.imageUrl,
          thumbnailUrl: row.thumbnailUrl,
        })),
    [instances],
  );

  const viewerAnnotations: DicomViewerAnnotation[] = useMemo(
    () =>
      annotations
        .filter((row) => row.status === 'ACTIVE')
        .map((row) => ({
          id: row.id,
          annotationType: row.annotationType,
          coordinates: row.coordinates,
          note: row.note,
        })),
    [annotations],
  );

  const activeLayout = useMemo(() => layouts.find((row) => row.status === 'ACTIVE') ?? null, [layouts]);
  const viewerLayout = useMemo(
    () => (activeLayout ? { rows: activeLayout.rows, cols: activeLayout.cols } : { rows: 1, cols: 1 }),
    [activeLayout],
  );

  const cards = summary
    ? [
        { label: 'Loaded series', value: String(summary.loadedSeries ?? 0) },
        { label: 'Failed series', value: String(summary.failedSeries ?? 0) },
        { label: 'Available instances', value: String(summary.availableInstances ?? 0) },
        { label: 'Missing instances', value: String(summary.missingInstances ?? 0) },
        { label: 'Active presets', value: String(summary.activePresets ?? 0) },
        { label: 'Active annotations', value: String(summary.activeAnnotations ?? 0) },
        { label: 'Active layouts', value: String(summary.activeLayouts ?? 0) },
        { label: 'Session events', value: String(summary.sessionEvents ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('DICOM Viewer & Image Rendering')}
        description="DICOM series and instances, window presets, image annotations, multi-pane layouts and viewer session telemetry."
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
            <TabsTrigger value="series">Series</TabsTrigger>
            <TabsTrigger value="instances">Instances</TabsTrigger>
            <TabsTrigger value="presets">Window presets</TabsTrigger>
            <TabsTrigger value="annotations">Annotations</TabsTrigger>
            <TabsTrigger value="layouts">Layouts</TabsTrigger>
            <TabsTrigger value="events">Session events</TabsTrigger>
          </TabsList>

          <TabsContent value="series">
            <Stack gap={16}>
              <ContentPanel>
                <DicomCanvasViewer
                  title="Series viewer"
                  images={viewerImages}
                  annotations={viewerAnnotations}
                  layout={viewerLayout}
                />
              </ContentPanel>

              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Study UID</TableHead>
                      <TableHead>Series UID</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Modality</TableHead>
                      <TableHead>Body part</TableHead>
                      <TableHead>Images</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {series.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No DICOM series registered.</TableCell>
                      </TableRow>
                    ) : null}
                    {series.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.studyUid}</TableCell>
                        <TableCell>{row.seriesUid}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.modality ?? '-'}</TableCell>
                        <TableCell>{row.bodyPart ?? '-'}</TableCell>
                        <TableCell>{row.imageCount}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="dicomview:write:viewer">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `series-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/dicom-viewer/series/${row.id}/status`,
                                  `series-${row.id}`,
                                  { status: row.status === 'LOADED' ? 'FAILED' : 'LOADED' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'LOADED' ? 'Mark failed' : 'Mark loaded'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="dicomview:write:viewer">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register series</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Series patient ID" value={seriesForm.patientId} onChange={(e) => setSeriesForm({ ...seriesForm, patientId: e.target.value })} />
                      <Input label="Study UID" value={seriesForm.studyUid} onChange={(e) => setSeriesForm({ ...seriesForm, studyUid: e.target.value })} />
                      <Input label="Series UID" value={seriesForm.seriesUid} onChange={(e) => setSeriesForm({ ...seriesForm, seriesUid: e.target.value })} />
                      <Input label="Modality" value={seriesForm.modality} onChange={(e) => setSeriesForm({ ...seriesForm, modality: e.target.value })} />
                      <Input label="Body part" value={seriesForm.bodyPart} onChange={(e) => setSeriesForm({ ...seriesForm, bodyPart: e.target.value })} />
                      <Input label="Image count" value={seriesForm.imageCount} onChange={(e) => setSeriesForm({ ...seriesForm, imageCount: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'series' || !seriesForm.studyUid.trim() || !seriesForm.seriesUid.trim()}
                        onClick={() => void createSeries()}
                      >
                        Create series
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="instances">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>SOP Instance UID</TableHead>
                      <TableHead>Series</TableHead>
                      <TableHead>Number</TableHead>
                      <TableHead>Image URL</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {instances.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No DICOM instances registered.</TableCell>
                      </TableRow>
                    ) : null}
                    {instances.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.sopInstanceUid}</TableCell>
                        <TableCell>{row.seriesId ? row.seriesId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.instanceNumber}</TableCell>
                        <TableCell>{row.imageUrl ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="dicomview:write:viewer">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `instance-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/dicom-viewer/instances/${row.id}/status`,
                                  `instance-${row.id}`,
                                  { status: row.status === 'AVAILABLE' ? 'MISSING' : 'AVAILABLE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'AVAILABLE' ? 'Mark missing' : 'Mark available'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="dicomview:write:viewer">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Register instance</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Instance series ID" value={instanceForm.seriesId} onChange={(e) => setInstanceForm({ ...instanceForm, seriesId: e.target.value })} />
                      <Input label="SOP instance UID" value={instanceForm.sopInstanceUid} onChange={(e) => setInstanceForm({ ...instanceForm, sopInstanceUid: e.target.value })} />
                      <Input label="Instance number" value={instanceForm.instanceNumber} onChange={(e) => setInstanceForm({ ...instanceForm, instanceNumber: e.target.value })} />
                      <Input label="Image URL" value={instanceForm.imageUrl} onChange={(e) => setInstanceForm({ ...instanceForm, imageUrl: e.target.value })} />
                      <Input label="Thumbnail URL" value={instanceForm.thumbnailUrl} onChange={(e) => setInstanceForm({ ...instanceForm, thumbnailUrl: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'instance' || !instanceForm.sopInstanceUid.trim()}
                        onClick={() => void createInstance()}
                      >
                        Create instance
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="presets">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Window width</TableHead>
                      <TableHead>Window level</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {presets.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No window presets configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {presets.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.presetCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.windowWidth}</TableCell>
                        <TableCell>{row.windowLevel}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="dicomview:manage:preset">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `preset-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/dicom-viewer/presets/${row.id}/status`,
                                  `preset-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate preset' : 'Activate preset'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="dicomview:manage:preset">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create window preset</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Preset code" value={presetForm.presetCode} onChange={(e) => setPresetForm({ ...presetForm, presetCode: e.target.value })} />
                      <Input label="Preset name" value={presetForm.name} onChange={(e) => setPresetForm({ ...presetForm, name: e.target.value })} />
                      <Input label="Preset window width" value={presetForm.windowWidth} onChange={(e) => setPresetForm({ ...presetForm, windowWidth: e.target.value })} />
                      <Input label="Preset window level" value={presetForm.windowLevel} onChange={(e) => setPresetForm({ ...presetForm, windowLevel: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'preset' || !presetForm.presetCode.trim() || !presetForm.name.trim()}
                        onClick={() => void createPreset()}
                      >
                        Create preset
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="annotations">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Type</TableHead>
                      <TableHead>Series</TableHead>
                      <TableHead>Patient</TableHead>
                      <TableHead>Coordinates</TableHead>
                      <TableHead>Note</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {annotations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No annotations recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {annotations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.annotationType}</TableCell>
                        <TableCell>{row.seriesId ? row.seriesId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.patientId ? row.patientId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.coordinates ?? '-'}</TableCell>
                        <TableCell>{row.note ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="dicomview:write:viewer">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `annotation-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/dicom-viewer/annotations/${row.id}/status`,
                                  `annotation-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'ARCHIVED' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Archive annotation' : 'Reactivate annotation'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="dicomview:write:viewer">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create annotation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Annotation series ID" value={annotationForm.seriesId} onChange={(e) => setAnnotationForm({ ...annotationForm, seriesId: e.target.value })} />
                      <Input label="Annotation patient ID" value={annotationForm.patientId} onChange={(e) => setAnnotationForm({ ...annotationForm, patientId: e.target.value })} />
                      <Select
                        label="Annotation type"
                        value={annotationForm.annotationType}
                        onChange={(e) => setAnnotationForm({ ...annotationForm, annotationType: e.target.value })}
                      >
                        {ANNOTATION_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                      <Input label="Annotation coordinates" value={annotationForm.coordinates} onChange={(e) => setAnnotationForm({ ...annotationForm, coordinates: e.target.value })} />
                    </div>
                    <Textarea
                      aria-label="Annotation note"
                      rows={2}
                      value={annotationForm.note}
                      onChange={(e) => setAnnotationForm({ ...annotationForm, note: e.target.value })}
                    />
                    <div>
                      <Button disabled={busy === 'annotation'} onClick={() => void createAnnotation()}>
                        Create annotation
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="layouts">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Grid</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {layouts.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No viewer layouts configured.</TableCell>
                      </TableRow>
                    ) : null}
                    {layouts.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.layoutCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>
                          {row.rows} x {row.cols}
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="dicomview:write:viewer">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `layout-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/dicom-viewer/layouts/${row.id}/status`,
                                  `layout-${row.id}`,
                                  { status: row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' },
                                  'PATCH',
                                )
                              }
                            >
                              {row.status === 'ACTIVE' ? 'Deactivate layout' : 'Activate layout'}
                            </Button>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="dicomview:write:viewer">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create layout</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Layout code" value={layoutForm.layoutCode} onChange={(e) => setLayoutForm({ ...layoutForm, layoutCode: e.target.value })} />
                      <Input label="Layout name" value={layoutForm.name} onChange={(e) => setLayoutForm({ ...layoutForm, name: e.target.value })} />
                      <Input label="Layout rows" value={layoutForm.rows} onChange={(e) => setLayoutForm({ ...layoutForm, rows: e.target.value })} />
                      <Input label="Layout cols" value={layoutForm.cols} onChange={(e) => setLayoutForm({ ...layoutForm, cols: e.target.value })} />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'layout' || !layoutForm.layoutCode.trim() || !layoutForm.name.trim()}
                        onClick={() => void createLayout()}
                      >
                        Create layout
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="events">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Event type</TableHead>
                      <TableHead>Session</TableHead>
                      <TableHead>Detail</TableHead>
                      <TableHead>Occurred at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {events.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No viewer session events recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {events.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.eventType}</TableCell>
                        <TableCell>{row.sessionId ? row.sessionId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.detail ?? '-'}</TableCell>
                        <TableCell>{row.occurredAt}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="dicomview:write:viewer">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Record session event</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Session ID" value={eventForm.sessionId} onChange={(e) => setEventForm({ ...eventForm, sessionId: e.target.value })} />
                      <Input label="Event type" value={eventForm.eventType} onChange={(e) => setEventForm({ ...eventForm, eventType: e.target.value })} />
                      <Input label="Event detail" value={eventForm.detail} onChange={(e) => setEventForm({ ...eventForm, detail: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'event' || !eventForm.eventType.trim()} onClick={() => void createEvent()}>
                        Record event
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
