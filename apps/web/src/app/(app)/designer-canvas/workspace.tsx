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
  t,
} from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

const ARTIFACT_TYPES = ['FORM', 'RULE', 'PRINT', 'WORKFLOW'];
const NODE_TYPES = ['QUESTION', 'SECTION', 'RULE', 'PRINT_BLOCK', 'APPROVAL', 'STEP'];

interface CanvasProject {
  id: string;
  projectCode: string;
  name: string;
  artifactType: string;
  status: string;
}

interface CanvasNode {
  id: string;
  projectId: string | null;
  nodeKey: string;
  nodeType: string;
  label: string;
  configJson: string | null;
  x: number;
  y: number;
  status: string;
}

interface CanvasEdge {
  id: string;
  projectId: string | null;
  sourceKey: string;
  targetKey: string;
  conditionJson: string | null;
  status: string;
}

interface CanvasValidation {
  id: string;
  projectId: string | null;
  result: string;
  errorsJson: string | null;
  status: string;
  ranAt: string | null;
}

interface CanvasSnapshot {
  id: string;
  projectId: string | null;
  snapshotJson: string | null;
  version: number;
  status: string;
  createdBy: string | null;
  createdAt: string | null;
}

interface CanvasPublish {
  id: string;
  projectId: string | null;
  version: number;
  status: string;
  publishedBy: string | null;
  publishedAt: string | null;
}

interface CanvasSummary {
  projects: number;
  activeProjects: number;
  publishedProjects: number;
  nodes: number;
  activeNodes: number;
  edges: number;
  activeEdges: number;
  validations: number;
  failedValidations: number;
  snapshots: number;
  publishes: number;
  publishedReleases: number;
}

const emptyProjectForm = { projectCode: '', name: '', artifactType: 'FORM' };
const emptyNodeForm = { projectId: '', nodeKey: '', nodeType: 'QUESTION', label: '', configJson: '', x: '0', y: '0' };
const emptyEdgeForm = { projectId: '', sourceKey: '', targetKey: '', conditionJson: '' };
const emptyValidationForm = { projectId: '', result: 'PASS', errorsJson: '' };
const emptySnapshotForm = { projectId: '', snapshotJson: '', version: '1' };
const emptyPublishForm = { projectId: '', version: '1' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'PUBLISHED', 'COMPLETED', 'PASS', 'CREATED'].includes(upper)) return 'success';
  if (['FAILED', 'FAIL', 'RETIRED', 'INACTIVE', 'ROLLED_BACK'].includes(upper)) return 'critical';
  if (['DRAFT', 'RESTORED'].includes(upper)) return 'warning';
  return 'neutral';
}

export function DesignerCanvasWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('projects');
  const [projects, setProjects] = useState<CanvasProject[]>([]);
  const [nodes, setNodes] = useState<CanvasNode[]>([]);
  const [edges, setEdges] = useState<CanvasEdge[]>([]);
  const [validations, setValidations] = useState<CanvasValidation[]>([]);
  const [snapshots, setSnapshots] = useState<CanvasSnapshot[]>([]);
  const [publishes, setPublishes] = useState<CanvasPublish[]>([]);
  const [summary, setSummary] = useState<CanvasSummary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [projectForm, setProjectForm] = useState(emptyProjectForm);
  const [nodeForm, setNodeForm] = useState(emptyNodeForm);
  const [edgeForm, setEdgeForm] = useState(emptyEdgeForm);
  const [validationForm, setValidationForm] = useState(emptyValidationForm);
  const [snapshotForm, setSnapshotForm] = useState(emptySnapshotForm);
  const [publishForm, setPublishForm] = useState(emptyPublishForm);

  const load = useCallback(async () => {
    try {
      const [pr, nd, ed, va, sn, pu, sum] = await Promise.all([
        apiFetch<CanvasProject[]>('/designer-canvas/projects').catch(() => [] as CanvasProject[]),
        apiFetch<CanvasNode[]>('/designer-canvas/nodes').catch(() => [] as CanvasNode[]),
        apiFetch<CanvasEdge[]>('/designer-canvas/edges').catch(() => [] as CanvasEdge[]),
        apiFetch<CanvasValidation[]>('/designer-canvas/validations').catch(() => [] as CanvasValidation[]),
        apiFetch<CanvasSnapshot[]>('/designer-canvas/snapshots').catch(() => [] as CanvasSnapshot[]),
        apiFetch<CanvasPublish[]>('/designer-canvas/publishes').catch(() => [] as CanvasPublish[]),
        apiFetch<CanvasSummary>('/designer-canvas/summary').catch(() => null),
      ]);
      setProjects(Array.isArray(pr) ? pr : []);
      setNodes(Array.isArray(nd) ? nd : []);
      setEdges(Array.isArray(ed) ? ed : []);
      setValidations(Array.isArray(va) ? va : []);
      setSnapshots(Array.isArray(sn) ? sn : []);
      setPublishes(Array.isArray(pu) ? pu : []);
      setSummary(sum);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load visual designer canvas');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['canvasdesign'], load);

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

  async function createProject() {
    const ok = await act('/designer-canvas/projects', 'project', {
      projectCode: projectForm.projectCode,
      name: projectForm.name,
      artifactType: projectForm.artifactType,
    });
    if (ok) {
      setProjectForm(emptyProjectForm);
      setNotice('Project created.');
    }
  }

  async function createNode() {
    const ok = await act('/designer-canvas/nodes', 'node', {
      projectId: nodeForm.projectId || null,
      nodeKey: nodeForm.nodeKey,
      nodeType: nodeForm.nodeType,
      label: nodeForm.label,
      configJson: nodeForm.configJson || null,
      x: Number(nodeForm.x) || 0,
      y: Number(nodeForm.y) || 0,
    });
    if (ok) {
      setNodeForm(emptyNodeForm);
      setNotice('Node created.');
    }
  }

  async function createEdge() {
    const ok = await act('/designer-canvas/edges', 'edge', {
      projectId: edgeForm.projectId || null,
      sourceKey: edgeForm.sourceKey,
      targetKey: edgeForm.targetKey,
      conditionJson: edgeForm.conditionJson || null,
    });
    if (ok) {
      setEdgeForm(emptyEdgeForm);
      setNotice('Edge created.');
    }
  }

  async function createValidation() {
    const ok = await act('/designer-canvas/validations', 'validation', {
      projectId: validationForm.projectId || null,
      result: validationForm.result,
      errorsJson: validationForm.errorsJson || null,
    });
    if (ok) {
      setValidationForm(emptyValidationForm);
      setNotice('Validation recorded.');
    }
  }

  async function createSnapshot() {
    const ok = await act('/designer-canvas/snapshots', 'snapshot', {
      projectId: snapshotForm.projectId || null,
      snapshotJson: snapshotForm.snapshotJson || null,
      version: Number(snapshotForm.version) || 1,
    });
    if (ok) {
      setSnapshotForm(emptySnapshotForm);
      setNotice('Snapshot saved.');
    }
  }

  async function restoreSnapshot(row: CanvasSnapshot) {
    const ok = await act('/designer-canvas/snapshots', `snapshot-${row.id}`, {
      projectId: row.projectId,
      snapshotJson: row.snapshotJson,
      version: row.version,
      status: 'RESTORED',
    });
    if (ok) setNotice('Snapshot restored.');
  }

  async function createPublish() {
    const ok = await act('/designer-canvas/publishes', 'publish', {
      projectId: publishForm.projectId || null,
      version: Number(publishForm.version) || 1,
    });
    if (ok) setNotice('Project published.');
  }

  async function rollbackPublish(row: CanvasPublish) {
    const ok = await act('/designer-canvas/publishes', `publish-${row.id}`, {
      projectId: row.projectId,
      version: row.version,
      status: 'ROLLED_BACK',
    });
    if (ok) setNotice('Publish rolled back.');
  }

  const cards = summary
    ? [
        { label: 'Projects', value: String(summary.projects ?? 0) },
        { label: 'Active projects', value: String(summary.activeProjects ?? 0) },
        { label: 'Published projects', value: String(summary.publishedProjects ?? 0) },
        { label: 'Nodes', value: String(summary.nodes ?? 0) },
        { label: 'Edges', value: String(summary.edges ?? 0) },
        { label: 'Validations', value: String(summary.validations ?? 0) },
        { label: 'Failed validations', value: String(summary.failedValidations ?? 0) },
        { label: 'Snapshots', value: String(summary.snapshots ?? 0) },
        { label: 'Publishes', value: String(summary.publishes ?? 0) },
      ]
    : [];

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Visual Designer Canvas')}
        description="No-code visual designer: projects, nodes, edges, validations, snapshots and publishes."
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
            <TabsTrigger value="projects">Projects</TabsTrigger>
            <TabsTrigger value="nodes">Nodes</TabsTrigger>
            <TabsTrigger value="edges">Edges</TabsTrigger>
            <TabsTrigger value="validations">Validations</TabsTrigger>
            <TabsTrigger value="snapshots">Snapshots</TabsTrigger>
            <TabsTrigger value="publishes">Publishes</TabsTrigger>
          </TabsList>

          <TabsContent value="projects">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Artifact type</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {projects.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No canvas projects recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {projects.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.projectCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.artifactType}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="canvasdesign:write:canvas">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status !== 'ACTIVE' ? (
                                <Button
                                  size="sm"
                                  disabled={busy === `project-${row.id}`}
                                  onClick={() =>
                                    void act(`/designer-canvas/projects/${row.id}/status`, `project-${row.id}`, { status: 'ACTIVE' }, 'PATCH')
                                  }
                                >
                                  Activate
                                </Button>
                              ) : null}
                              {row.status !== 'PUBLISHED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `project-${row.id}`}
                                  onClick={() =>
                                    void act(`/designer-canvas/projects/${row.id}/status`, `project-${row.id}`, { status: 'PUBLISHED' }, 'PATCH')
                                  }
                                >
                                  Mark published
                                </Button>
                              ) : null}
                              {row.status !== 'RETIRED' ? (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={busy === `project-${row.id}`}
                                  onClick={() =>
                                    void act(`/designer-canvas/projects/${row.id}/status`, `project-${row.id}`, { status: 'RETIRED' }, 'PATCH')
                                  }
                                >
                                  Retire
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

              <Can anyOf="canvasdesign:write:canvas">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create project</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Project code"
                        value={projectForm.projectCode}
                        onChange={(e) => setProjectForm({ ...projectForm, projectCode: e.target.value })}
                      />
                      <Input
                        label="Project name"
                        value={projectForm.name}
                        onChange={(e) => setProjectForm({ ...projectForm, name: e.target.value })}
                      />
                      <Select
                        label="Artifact type"
                        value={projectForm.artifactType}
                        onChange={(e) => setProjectForm({ ...projectForm, artifactType: e.target.value })}
                      >
                        {ARTIFACT_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'project' || !projectForm.projectCode.trim() || !projectForm.name.trim()}
                        onClick={() => void createProject()}
                      >
                        Create project
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="nodes">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Node key</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Label</TableHead>
                      <TableHead>Position</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {nodes.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No canvas nodes recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {nodes.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.nodeKey}</TableCell>
                        <TableCell>{row.nodeType}</TableCell>
                        <TableCell>{row.label}</TableCell>
                        <TableCell>
                          {row.x}, {row.y}
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="canvasdesign:write:canvas">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `node-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/designer-canvas/nodes/${row.id}/status`,
                                  `node-${row.id}`,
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

              <Can anyOf="canvasdesign:write:canvas">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create node</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Node project ID"
                        value={nodeForm.projectId}
                        onChange={(e) => setNodeForm({ ...nodeForm, projectId: e.target.value })}
                      />
                      <Input
                        label="Node key"
                        value={nodeForm.nodeKey}
                        onChange={(e) => setNodeForm({ ...nodeForm, nodeKey: e.target.value })}
                      />
                      <Select
                        label="Node type"
                        value={nodeForm.nodeType}
                        onChange={(e) => setNodeForm({ ...nodeForm, nodeType: e.target.value })}
                      >
                        {NODE_TYPES.map((type) => (
                          <option key={type} value={type}>
                            {type}
                          </option>
                        ))}
                      </Select>
                      <Input
                        label="Node label"
                        value={nodeForm.label}
                        onChange={(e) => setNodeForm({ ...nodeForm, label: e.target.value })}
                      />
                      <Input
                        label="Node config JSON"
                        value={nodeForm.configJson}
                        onChange={(e) => setNodeForm({ ...nodeForm, configJson: e.target.value })}
                      />
                      <Input
                        label="Node x"
                        value={nodeForm.x}
                        onChange={(e) => setNodeForm({ ...nodeForm, x: e.target.value })}
                      />
                      <Input
                        label="Node y"
                        value={nodeForm.y}
                        onChange={(e) => setNodeForm({ ...nodeForm, y: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'node' || !nodeForm.nodeKey.trim() || !nodeForm.label.trim()}
                        onClick={() => void createNode()}
                      >
                        Create node
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="edges">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Source</TableHead>
                      <TableHead>Target</TableHead>
                      <TableHead>Condition</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {edges.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No canvas edges recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {edges.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.sourceKey}</TableCell>
                        <TableCell>{row.targetKey}</TableCell>
                        <TableCell>{row.conditionJson ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="canvasdesign:write:canvas">
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={busy === `edge-${row.id}`}
                              onClick={() =>
                                void act(
                                  `/designer-canvas/edges/${row.id}/status`,
                                  `edge-${row.id}`,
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

              <Can anyOf="canvasdesign:write:canvas">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create edge</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Edge project ID"
                        value={edgeForm.projectId}
                        onChange={(e) => setEdgeForm({ ...edgeForm, projectId: e.target.value })}
                      />
                      <Input
                        label="Edge source key"
                        value={edgeForm.sourceKey}
                        onChange={(e) => setEdgeForm({ ...edgeForm, sourceKey: e.target.value })}
                      />
                      <Input
                        label="Edge target key"
                        value={edgeForm.targetKey}
                        onChange={(e) => setEdgeForm({ ...edgeForm, targetKey: e.target.value })}
                      />
                      <Input
                        label="Edge condition JSON"
                        value={edgeForm.conditionJson}
                        onChange={(e) => setEdgeForm({ ...edgeForm, conditionJson: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button
                        disabled={busy === 'edge' || !edgeForm.sourceKey.trim() || !edgeForm.targetKey.trim()}
                        onClick={() => void createEdge()}
                      >
                        Create edge
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="validations">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Result</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Errors</TableHead>
                      <TableHead>Ran at</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {validations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={4}>No validations recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {validations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>
                          <Badge variant={statusTone(row.result)}>{row.result}</Badge>
                        </TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.errorsJson ?? '-'}</TableCell>
                        <TableCell>{row.ranAt ?? '-'}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="canvasdesign:write:canvas">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Run validation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Validation project ID"
                        value={validationForm.projectId}
                        onChange={(e) => setValidationForm({ ...validationForm, projectId: e.target.value })}
                      />
                      <Select
                        label="Validation result"
                        value={validationForm.result}
                        onChange={(e) => setValidationForm({ ...validationForm, result: e.target.value })}
                      >
                        <option value="PASS">PASS</option>
                        <option value="FAIL">FAIL</option>
                      </Select>
                      <Input
                        label="Validation errors JSON"
                        value={validationForm.errorsJson}
                        onChange={(e) => setValidationForm({ ...validationForm, errorsJson: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button disabled={busy === 'validation'} onClick={() => void createValidation()}>
                        Record validation
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="snapshots">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Version</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Snapshot JSON</TableHead>
                      <TableHead>Created at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {snapshots.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No snapshots recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {snapshots.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>v{row.version}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.snapshotJson ?? '-'}</TableCell>
                        <TableCell>{row.createdAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="canvasdesign:write:canvas">
                            {row.status !== 'RESTORED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `snapshot-${row.id}`}
                                onClick={() => void restoreSnapshot(row)}
                              >
                                Restore snapshot
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="canvasdesign:write:canvas">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Create snapshot</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Snapshot project ID"
                        value={snapshotForm.projectId}
                        onChange={(e) => setSnapshotForm({ ...snapshotForm, projectId: e.target.value })}
                      />
                      <Input
                        label="Snapshot JSON"
                        value={snapshotForm.snapshotJson}
                        onChange={(e) => setSnapshotForm({ ...snapshotForm, snapshotJson: e.target.value })}
                      />
                      <Input
                        label="Snapshot version"
                        value={snapshotForm.version}
                        onChange={(e) => setSnapshotForm({ ...snapshotForm, version: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button disabled={busy === 'snapshot'} onClick={() => void createSnapshot()}>
                        Save snapshot
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="publishes">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Version</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Published by</TableHead>
                      <TableHead>Published at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {publishes.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No publishes recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {publishes.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>v{row.version}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.publishedBy ?? '-'}</TableCell>
                        <TableCell>{row.publishedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="canvasdesign:publish:canvas">
                            {row.status === 'PUBLISHED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={busy === `publish-${row.id}`}
                                onClick={() => void rollbackPublish(row)}
                              >
                                Roll back
                              </Button>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="canvasdesign:publish:canvas">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Publish project</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input
                        label="Publish project ID"
                        value={publishForm.projectId}
                        onChange={(e) => setPublishForm({ ...publishForm, projectId: e.target.value })}
                      />
                      <Input
                        label="Publish version"
                        value={publishForm.version}
                        onChange={(e) => setPublishForm({ ...publishForm, version: e.target.value })}
                      />
                    </div>
                    <div>
                      <Button disabled={busy === 'publish'} onClick={() => void createPublish()}>
                        Publish project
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
