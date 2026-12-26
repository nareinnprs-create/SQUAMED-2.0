'use client';

import { useCallback, useEffect, useRef, useState, type DragEvent, type MouseEvent } from 'react';
import { Button, ContentPanel, Input, Select, StatusIndicator, t } from '@squamed/ui';
import { Can } from '@/components/can';

export const DESIGNER_NODE_TYPES = ['QUESTION', 'SECTION', 'RULE', 'PRINT_BLOCK', 'APPROVAL', 'STEP'] as const;

export interface DesignerNode {
  nodeKey: string;
  nodeType: string;
  label: string;
  configJson: string;
  x: number;
  y: number;
  status: string;
}

export interface DesignerEdge {
  sourceKey: string;
  targetKey: string;
  conditionJson: string;
  status: string;
}

interface DesignerSnapshotRow {
  id: string;
  projectId: string | null;
  snapshotJson: string | null;
  version: number;
  status: string;
  createdAt: string | null;
}

interface ApiLike {
  <T>(path: string, options?: RequestInit): Promise<T>;
}

const NODE_WIDTH = 140;
const NODE_HEIGHT = 48;

function buildExport(projectId: string | null, nodes: DesignerNode[], edges: DesignerEdge[]) {
  return JSON.stringify({ projectId, nodes, edges }, null, 2);
}

export function DesignerCanvas({
  apiFetch,
  projectId = null,
}: {
  apiFetch: ApiLike;
  projectId?: string | null;
}) {
  const [nodes, setNodes] = useState<DesignerNode[]>([]);
  const [edges, setEdges] = useState<DesignerEdge[]>([]);
  const [snapshots, setSnapshots] = useState<DesignerSnapshotRow[]>([]);
  const [selectedKey, setSelectedKey] = useState<string | null>(null);
  const [edgeSource, setEdgeSource] = useState('');
  const [edgeTarget, setEdgeTarget] = useState('');
  const [exportedJson, setExportedJson] = useState('');
  const [version, setVersion] = useState('1');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const counter = useRef(0);
  const drag = useRef<{ key: string; startX: number; startY: number; origX: number; origY: number } | null>(null);

  const query = projectId ? `?projectId=${encodeURIComponent(projectId)}` : '';

  const load = useCallback(async () => {
    try {
      const [nd, ed, sn] = await Promise.all([
        apiFetch<Array<Record<string, unknown>>>('/designer-canvas/nodes' + query).catch(() => []),
        apiFetch<Array<Record<string, unknown>>>('/designer-canvas/edges' + query).catch(() => []),
        apiFetch<DesignerSnapshotRow[]>('/designer-canvas/snapshots' + query).catch(() => []),
      ]);
      const loadedNodes = (Array.isArray(nd) ? nd : []).map((row) => ({
        nodeKey: String(row.nodeKey ?? ''),
        nodeType: String(row.nodeType ?? 'QUESTION'),
        label: String(row.label ?? ''),
        configJson: String(row.configJson ?? ''),
        x: Number(row.x ?? 0),
        y: Number(row.y ?? 0),
        status: String(row.status ?? 'ACTIVE'),
      }));
      const loadedEdges = (Array.isArray(ed) ? ed : []).map((row) => ({
        sourceKey: String(row.sourceKey ?? ''),
        targetKey: String(row.targetKey ?? ''),
        conditionJson: String(row.conditionJson ?? ''),
        status: String(row.status ?? 'ACTIVE'),
      }));
      setNodes(loadedNodes);
      setEdges(loadedEdges);
      setSnapshots(Array.isArray(sn) ? sn : []);
      counter.current = loadedNodes.length;
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load designer canvas');
    }
  }, [apiFetch, query]);

  useEffect(() => {
    void load();
  }, [load]);

  function addNode(nodeType: string, x?: number, y?: number) {
    const index = ++counter.current;
    const nodeKey = `${nodeType.toLowerCase()}-${index}`;
    const node: DesignerNode = {
      nodeKey,
      nodeType,
      label: `${nodeType} ${index}`,
      configJson: '',
      x: x ?? 40 + ((index - 1) % 4) * (NODE_WIDTH + 30),
      y: y ?? 40 + Math.floor((index - 1) / 4) * (NODE_HEIGHT + 40),
      status: 'ACTIVE',
    };
    setNodes((prev) => [...prev, node]);
    setSelectedKey(nodeKey);
    setEdgeSource((prev) => prev || nodeKey);
  }

  function handleDrop(event: DragEvent<HTMLDivElement>) {
    event.preventDefault();
    const type =
      event.dataTransfer?.getData('application/x-canvas-node-type') ||
      event.dataTransfer?.getData('text/plain') ||
      '';
    if (!(DESIGNER_NODE_TYPES as readonly string[]).includes(type)) return;
    const rect = event.currentTarget.getBoundingClientRect();
    const x = Math.max(0, Math.round(event.clientX - rect.left - NODE_WIDTH / 2));
    const y = Math.max(0, Math.round(event.clientY - rect.top - NODE_HEIGHT / 2));
    addNode(type, x, y);
  }

  function startDrag(node: DesignerNode, event: MouseEvent<HTMLDivElement>) {
    event.stopPropagation();
    setSelectedKey(node.nodeKey);
    drag.current = { key: node.nodeKey, startX: event.clientX, startY: event.clientY, origX: node.x, origY: node.y };
  }

  function moveDrag(event: MouseEvent<HTMLDivElement>) {
    const active = drag.current;
    if (!active) return;
    const dx = event.clientX - active.startX;
    const dy = event.clientY - active.startY;
    setNodes((prev) =>
      prev.map((node) =>
        node.nodeKey === active.key
          ? { ...node, x: Math.max(0, active.origX + dx), y: Math.max(0, active.origY + dy) }
          : node,
      ),
    );
  }

  function endDrag() {
    drag.current = null;
  }

  function connectEdge() {
    if (!edgeSource || !edgeTarget) {
      setError('Select both source and target nodes to connect.');
      return;
    }
    if (edgeSource === edgeTarget) {
      setError('An edge must connect two different nodes.');
      return;
    }
    if (!nodes.some((n) => n.nodeKey === edgeSource) || !nodes.some((n) => n.nodeKey === edgeTarget)) {
      setError('Edge endpoints must be existing nodes.');
      return;
    }
    setEdges((prev) => [...prev, { sourceKey: edgeSource, targetKey: edgeTarget, conditionJson: '', status: 'ACTIVE' }]);
    setError(null);
    setNotice(`Edge ${edgeSource} -> ${edgeTarget} connected.`);
  }

  function updateSelected(patch: Partial<DesignerNode>) {
    if (!selectedKey) return;
    setNodes((prev) => prev.map((node) => (node.nodeKey === selectedKey ? { ...node, ...patch } : node)));
  }

  function exportJson() {
    setExportedJson(buildExport(projectId, nodes, edges));
  }

  function computeValidation() {
    const errors: string[] = [];
    if (nodes.length === 0) errors.push('Canvas has no nodes.');
    const keys = new Set(nodes.map((n) => n.nodeKey));
    edges.forEach((edge) => {
      if (!keys.has(edge.sourceKey)) errors.push(`Edge source ${edge.sourceKey} does not exist.`);
      if (!keys.has(edge.targetKey)) errors.push(`Edge target ${edge.targetKey} does not exist.`);
    });
    return errors;
  }

  async function runAction(key: string, fn: () => Promise<void>) {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await fn();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed');
    } finally {
      setBusy(null);
    }
  }

  async function validate() {
    await runAction('validate', async () => {
      const errors = computeValidation();
      const result = errors.length === 0 ? 'PASS' : 'FAIL';
      await apiFetch('/designer-canvas/validations', {
        method: 'POST',
        body: JSON.stringify({
          projectId,
          result,
          errorsJson: errors.length ? JSON.stringify(errors) : null,
        }),
      });
      setNotice(`Validation ${result}`);
    });
  }

  async function publish() {
    await runAction('publish', async () => {
      await apiFetch('/designer-canvas/publishes', {
        method: 'POST',
        body: JSON.stringify({ projectId, version: Number(version) || 1 }),
      });
      setNotice('Project published.');
    });
  }

  async function refreshSnapshots() {
    const sn = await apiFetch<DesignerSnapshotRow[]>('/designer-canvas/snapshots' + query).catch(() => []);
    setSnapshots(Array.isArray(sn) ? sn : []);
  }

  async function saveSnapshot() {
    await runAction('snapshot', async () => {
      await apiFetch('/designer-canvas/snapshots', {
        method: 'POST',
        body: JSON.stringify({
          projectId,
          snapshotJson: buildExport(projectId, nodes, edges),
          version: Number(version) || 1,
        }),
      });
      await refreshSnapshots();
      setNotice('Snapshot saved.');
    });
  }

  async function restoreSnapshot(row: DesignerSnapshotRow) {
    await runAction(`restore-${row.id}`, async () => {
      let restoredNodes: DesignerNode[] = [];
      let restoredEdges: DesignerEdge[] = [];
      try {
        const parsed = JSON.parse(row.snapshotJson ?? '{}') as { nodes?: DesignerNode[]; edges?: DesignerEdge[] };
        restoredNodes = Array.isArray(parsed.nodes) ? parsed.nodes : [];
        restoredEdges = Array.isArray(parsed.edges) ? parsed.edges : [];
      } catch {
        throw new Error('Snapshot JSON is invalid.');
      }
      setNodes(restoredNodes);
      setEdges(restoredEdges);
      setSelectedKey(null);
      setVersion(String(row.version));
      await apiFetch('/designer-canvas/snapshots', {
        method: 'POST',
        body: JSON.stringify({
          projectId,
          snapshotJson: row.snapshotJson,
          version: row.version,
          status: 'RESTORED',
        }),
      });
      await refreshSnapshots();
      setNotice(`Snapshot v${row.version} restored.`);
    });
  }

  const selectedNode = nodes.find((n) => n.nodeKey === selectedKey) ?? null;
  const nodeByKey = new Map(nodes.map((n) => [n.nodeKey, n]));

  return (
    <div style={{ display: 'grid', gap: 16 }}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <div style={{ display: 'grid', gridTemplateColumns: 'minmax(180px, 220px) minmax(320px, 1fr) minmax(200px, 260px)', gap: 12 }}>
        <ContentPanel>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>{t('Node palette')}</h3>
          <div style={{ display: 'grid', gap: 6 }}>
            {DESIGNER_NODE_TYPES.map((type) => (
              <button
                key={type}
                type="button"
                draggable
                onDragStart={(e) => {
                  e.dataTransfer?.setData('application/x-canvas-node-type', type);
                  e.dataTransfer?.setData('text/plain', type);
                }}
                onClick={() => addNode(type)}
                style={{ textAlign: 'left', padding: '6px 8px', border: '1px solid var(--sq-border)', borderRadius: 6, cursor: 'grab', background: 'var(--sq-bg)' }}
              >
                {type}
              </button>
            ))}
          </div>
        </ContentPanel>

        <ContentPanel>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, marginBottom: 8 }}>
            <Select label="Edge source" value={edgeSource} onChange={(e) => setEdgeSource(e.target.value)}>
              <option value="">Select source</option>
              {nodes.map((node) => (
                <option key={node.nodeKey} value={node.nodeKey}>
                  {node.label} ({node.nodeKey})
                </option>
              ))}
            </Select>
            <Select label="Edge target" value={edgeTarget} onChange={(e) => setEdgeTarget(e.target.value)}>
              <option value="">Select target</option>
              {nodes.map((node) => (
                <option key={node.nodeKey} value={node.nodeKey}>
                  {node.label} ({node.nodeKey})
                </option>
              ))}
            </Select>
            <Can anyOf="canvasdesign:write:canvas">
              <Button size="sm" onClick={connectEdge}>
                Connect edge
              </Button>
            </Can>
          </div>

          <div
            data-testid="designer-canvas-surface"
            onDragOver={(e) => e.preventDefault()}
            onDrop={handleDrop}
            onMouseMove={moveDrag}
            onMouseUp={endDrag}
            onMouseLeave={endDrag}
            style={{
              position: 'relative',
              minHeight: 380,
              overflow: 'hidden',
              border: '1px dashed var(--sq-border)',
              borderRadius: 8,
              backgroundImage: 'radial-gradient(circle, var(--sq-border) 1px, transparent 1px)',
              backgroundSize: '20px 20px',
            }}
          >
            <svg width="100%" height="100%" style={{ position: 'absolute', inset: 0, pointerEvents: 'none' }}>
              {edges.map((edge, index) => {
                const from = nodeByKey.get(edge.sourceKey);
                const to = nodeByKey.get(edge.targetKey);
                if (!from || !to) return null;
                return (
                  <line
                    key={`${edge.sourceKey}-${edge.targetKey}-${index}`}
                    x1={from.x + NODE_WIDTH / 2}
                    y1={from.y + NODE_HEIGHT / 2}
                    x2={to.x + NODE_WIDTH / 2}
                    y2={to.y + NODE_HEIGHT / 2}
                    stroke="var(--sq-accent, #2563eb)"
                    strokeWidth={2}
                  />
                );
              })}
            </svg>

            {nodes.length === 0 ? (
              <div style={{ position: 'absolute', inset: 0, display: 'grid', placeItems: 'center', color: 'var(--sq-fg-muted)', fontSize: 13 }}>
                Drag a node type from the palette or click one to add it to the canvas.
              </div>
            ) : null}

            {nodes.map((node) => (
              <div
                key={node.nodeKey}
                data-node-key={node.nodeKey}
                onMouseDown={(e) => startDrag(node, e)}
                onClick={(e) => {
                  e.stopPropagation();
                  setSelectedKey(node.nodeKey);
                }}
                style={{
                  position: 'absolute',
                  left: node.x,
                  top: node.y,
                  width: NODE_WIDTH,
                  minHeight: NODE_HEIGHT,
                  padding: '6px 8px',
                  boxSizing: 'border-box',
                  borderRadius: 8,
                  border: selectedKey === node.nodeKey ? '2px solid var(--sq-accent, #2563eb)' : '1px solid var(--sq-border)',
                  background: 'var(--sq-bg, #fff)',
                  cursor: 'move',
                  userSelect: 'none',
                }}
              >
                <div style={{ fontSize: 10, color: 'var(--sq-fg-muted)' }}>{node.nodeType}</div>
                <div style={{ fontSize: 13, fontWeight: 600 }}>{node.label}</div>
                <div style={{ fontSize: 10, color: 'var(--sq-fg-muted)' }}>{node.nodeKey}</div>
              </div>
            ))}
          </div>
        </ContentPanel>

        <ContentPanel>
          <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>{t('Properties')}</h3>
          {selectedNode ? (
            <div style={{ display: 'grid', gap: 8 }}>
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{selectedNode.nodeKey}</div>
              <Input label="Node label" value={selectedNode.label} onChange={(e) => updateSelected({ label: e.target.value })} />
              <Select label="Node status" value={selectedNode.status} onChange={(e) => updateSelected({ status: e.target.value })}>
                <option value="ACTIVE">ACTIVE</option>
                <option value="INACTIVE">INACTIVE</option>
              </Select>
              <Input label="Node config" value={selectedNode.configJson} onChange={(e) => updateSelected({ configJson: e.target.value })} />
              <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                x: {selectedNode.x}, y: {selectedNode.y}
              </div>
            </div>
          ) : (
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Select a node to edit its properties.</div>
          )}
        </ContentPanel>
      </div>

      <ContentPanel>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, alignItems: 'end' }}>
          <Input label="Canvas version" value={version} onChange={(e) => setVersion(e.target.value)} />
          <Button size="sm" variant="outline" onClick={exportJson}>
            Export JSON
          </Button>
          <Can anyOf="canvasdesign:write:canvas">
            <Button size="sm" disabled={busy === 'validate'} onClick={() => void validate()}>
              Validate
            </Button>
            <Button size="sm" variant="outline" disabled={busy === 'snapshot'} onClick={() => void saveSnapshot()}>
              Save snapshot
            </Button>
          </Can>
          <Can anyOf="canvasdesign:publish:canvas">
            <Button size="sm" disabled={busy === 'publish'} onClick={() => void publish()}>
              Publish
            </Button>
          </Can>
        </div>
        {exportedJson ? (
          <pre data-testid="designer-json-export" style={{ marginTop: 10, fontSize: 12, overflow: 'auto', maxHeight: 220 }}>
            {exportedJson}
          </pre>
        ) : null}
      </ContentPanel>

      <ContentPanel>
        <h3 style={{ margin: '0 0 8px', fontSize: 14 }}>{t('Snapshots')}</h3>
        {snapshots.length === 0 ? (
          <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>No snapshots saved.</div>
        ) : (
          <div style={{ display: 'grid', gap: 6 }}>
            {snapshots.map((row) => (
              <div key={row.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                <span style={{ fontSize: 12 }}>
                  v{row.version} · {row.status} · {row.createdAt ?? '-'}
                </span>
                <Can anyOf="canvasdesign:write:canvas">
                  <Button size="sm" variant="outline" disabled={busy === `restore-${row.id}`} onClick={() => void restoreSnapshot(row)}>
                    Restore snapshot v{row.version}
                  </Button>
                </Can>
              </div>
            ))}
          </div>
        )}
      </ContentPanel>
    </div>
  );
}
