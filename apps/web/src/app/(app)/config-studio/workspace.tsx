'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  Modal,
  PageHeader,
  Select,
  Spinner,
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
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';

export interface ConfigTemplate {
  id: string;
  hospitalId?: string;
  templateKey: string;
  name: string;
  category: string;
  version: number;
  status: string;
  definition: Record<string, unknown>;
  description?: string | null;
  publishedAt?: string | null;
  publishedBy?: string | null;
  createdAt?: string | null;
  updatedAt?: string | null;
}

const CATEGORIES = ['FORM', 'ORDER_SET', 'RULE', 'PRINT', 'WORKFLOW'] as const;
const STATUSES = ['DRAFT', 'PUBLISHED', 'ARCHIVED'] as const;

const statusVariants: Record<string, BadgeVariant> = {
  DRAFT: 'neutral',
  PUBLISHED: 'success',
  ARCHIVED: 'warning',
};

const emptyCreateForm = {
  templateKey: '',
  name: '',
  category: 'FORM',
  description: '',
  definition: '{}',
};

const emptyEditForm = {
  name: '',
  description: '',
  definition: '{}',
};

function parseDefinition(raw: string): Record<string, unknown> {
  const trimmed = raw.trim();
  const parsed: unknown = trimmed ? JSON.parse(trimmed) : {};
  if (parsed === null || typeof parsed !== 'object' || Array.isArray(parsed)) {
    throw new Error('Definition must be a JSON object');
  }
  return parsed as Record<string, unknown>;
}

function formatDateTime(value: string | null | undefined): string {
  if (!value) return '-';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return '-';
  return d.toLocaleString(undefined, {
    month: 'short',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  });
}

export function ConfigStudioWorkspace({
  apiFetch,
}: {
  apiFetch: <T>(path: string, options?: RequestInit) => Promise<T>;
}) {
  const [category, setCategory] = useState('ALL');
  const [status, setStatus] = useState('ALL');
  const [templates, setTemplates] = useState<ConfigTemplate[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [createOpen, setCreateOpen] = useState(false);
  const [createForm, setCreateForm] = useState(emptyCreateForm);
  const [creating, setCreating] = useState(false);
  const [createError, setCreateError] = useState<string | null>(null);

  const [editing, setEditing] = useState<ConfigTemplate | null>(null);
  const [editForm, setEditForm] = useState(emptyEditForm);
  const [saving, setSaving] = useState(false);
  const [editError, setEditError] = useState<string | null>(null);

  const [historyKey, setHistoryKey] = useState<string | null>(null);
  const [history, setHistory] = useState<ConfigTemplate[]>([]);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [historyError, setHistoryError] = useState<string | null>(null);

  const [busyId, setBusyId] = useState<string | null>(null);

  const loadTemplates = useCallback(
    async (nextCategory: string, nextStatus: string) => {
      setLoading(true);
      try {
        const params = new URLSearchParams();
        if (nextCategory !== 'ALL') params.set('category', nextCategory);
        if (nextStatus !== 'ALL') params.set('status', nextStatus);
        const query = params.toString();
        const result = await apiFetch<ConfigTemplate[]>(`/config-studio/templates${query ? `?${query}` : ''}`);
        setTemplates(Array.isArray(result) ? result : []);
        setError(null);
      } catch (e) {
        setError(e instanceof Error ? e.message : 'Failed to load templates');
      } finally {
        setLoading(false);
      }
    },
    [apiFetch],
  );

  useEffect(() => {
    void loadTemplates(category, status);
  }, [category, loadTemplates, status]);

  const loadHistory = useCallback(
    async (key: string) => {
      setHistoryKey(key);
      setHistoryLoading(true);
      setHistoryError(null);
      try {
        const result = await apiFetch<ConfigTemplate[]>(`/config-studio/templates/${encodeURIComponent(key)}/history`);
        setHistory(Array.isArray(result) ? result : []);
      } catch (e) {
        setHistoryError(e instanceof Error ? e.message : 'Failed to load history');
      } finally {
        setHistoryLoading(false);
      }
    },
    [apiFetch],
  );

  async function createTemplate() {
    setCreating(true);
    setCreateError(null);
    setNotice(null);
    let definition: Record<string, unknown>;
    try {
      definition = parseDefinition(createForm.definition);
    } catch (e) {
      setCreateError(e instanceof Error ? e.message : 'Definition must be valid JSON object');
      setCreating(false);
      return;
    }
    try {
      await apiFetch<ConfigTemplate>('/config-studio/templates', {
        method: 'POST',
        body: JSON.stringify({
          templateKey: createForm.templateKey.trim(),
          name: createForm.name.trim(),
          category: createForm.category,
          description: createForm.description.trim() || undefined,
          definition,
        }),
      });
      setCreateOpen(false);
      setCreateForm(emptyCreateForm);
      setNotice('Template draft created.');
      await loadTemplates(category, status);
    } catch (e) {
      setCreateError(e instanceof Error ? e.message : 'Failed to create template');
    } finally {
      setCreating(false);
    }
  }

  function openEdit(template: ConfigTemplate) {
    setEditing(template);
    setEditError(null);
    setEditForm({
      name: template.name,
      description: template.description ?? '',
      definition: JSON.stringify(template.definition ?? {}, null, 2),
    });
  }

  async function saveEdit() {
    if (!editing) return;
    setSaving(true);
    setEditError(null);
    let definition: Record<string, unknown>;
    try {
      definition = parseDefinition(editForm.definition);
    } catch (e) {
      setEditError(e instanceof Error ? e.message : 'Definition must be valid JSON object');
      setSaving(false);
      return;
    }
    try {
      await apiFetch<ConfigTemplate>(`/config-studio/templates/${editing.id}`, {
        method: 'PUT',
        body: JSON.stringify({
          name: editForm.name.trim(),
          description: editForm.description.trim() || undefined,
          definition,
        }),
      });
      setEditing(null);
      setNotice('Draft updated.');
      await loadTemplates(category, status);
    } catch (e) {
      setEditError(e instanceof Error ? e.message : 'Failed to update draft');
    } finally {
      setSaving(false);
    }
  }

  async function publishTemplate(template: ConfigTemplate) {
    setBusyId(template.id);
    setNotice(null);
    try {
      await apiFetch<ConfigTemplate>(`/config-studio/templates/${template.id}/publish`, { method: 'POST' });
      setNotice(`Published ${template.templateKey} v${template.version}.`);
      await loadTemplates(category, status);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to publish template');
    } finally {
      setBusyId(null);
    }
  }

  async function cloneTemplate(template: ConfigTemplate) {
    setBusyId(template.id);
    setNotice(null);
    try {
      const cloned = await apiFetch<ConfigTemplate>(`/config-studio/templates/${template.id}/clone`, { method: 'POST' });
      setNotice(`Cloned ${template.templateKey} into draft v${cloned.version}.`);
      await loadTemplates(category, status);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to clone template');
    } finally {
      setBusyId(null);
    }
  }

  async function deleteTemplate(template: ConfigTemplate) {
    setBusyId(template.id);
    setNotice(null);
    try {
      await apiFetch<unknown>(`/config-studio/templates/${template.id}`, { method: 'DELETE' });
      setNotice(`Deleted draft ${template.templateKey} v${template.version}.`);
      await loadTemplates(category, status);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to delete draft');
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Configuration Studio')}
        description="Versioned configuration templates for forms, order sets, rules, print and workflows."
        actions={
          <Can anyOf="config:write:studio">
            <Button
              size="sm"
              onClick={() => {
                setCreateError(null);
                setCreateOpen(true);
              }}
            >
              {t('New template')}
            </Button>
          </Can>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Tabs value={category} onValueChange={setCategory}>
        <TabsList style={{ marginBottom: 16 }}>
          <TabsTrigger value="ALL">{t('All')}</TabsTrigger>
          {CATEGORIES.map((entry) => (
            <TabsTrigger key={entry} value={entry}>
              {entry}
            </TabsTrigger>
          ))}
        </TabsList>

        <TabsContent value={category}>
          <ContentPanel>
            <div
              style={{
                display: 'flex',
                alignItems: 'flex-end',
                justifyContent: 'space-between',
                gap: 12,
                marginBottom: 12,
              }}
            >
              <strong style={{ fontSize: 14 }}>{t('Templates')}</strong>
              <Stack direction="row" gap={8} align="flex-end">
                <div style={{ width: 200 }}>
                  <Select label={t('Status')} value={status} onChange={(e) => setStatus(e.target.value)}>
                    <option value="ALL">{t('All')}</option>
                    {STATUSES.map((entry) => (
                      <option key={entry} value={entry}>
                        {entry}
                      </option>
                    ))}
                  </Select>
                </div>
                <Button size="sm" variant="outline" onClick={() => void loadTemplates(category, status)}>
                  {t('Refresh')}
                </Button>
              </Stack>
            </div>

            {loading ? (
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, padding: '16px 0' }}>
                <Spinner size="sm" />
                <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Loading templates.</span>
              </div>
            ) : templates.length === 0 ? (
              <div style={{ padding: '28px 16px', textAlign: 'center', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                No configuration templates yet.
              </div>
            ) : (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Key')}</TableHead>
                    <TableHead>{t('Name')}</TableHead>
                    <TableHead>{t('Category')}</TableHead>
                    <TableHead>{t('Version')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead>{t('Published')}</TableHead>
                    <TableHead>{t('Actions')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {templates.map((template) => (
                    <TableRow key={template.id}>
                      <TableCell>
                        <code style={{ fontSize: 12 }}>{template.templateKey}</code>
                      </TableCell>
                      <TableCell>
                        <strong>{template.name}</strong>
                        {template.description ? (
                          <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 2 }}>
                            {template.description}
                          </div>
                        ) : null}
                      </TableCell>
                      <TableCell>
                        <Badge variant="information" size="sm">
                          {template.category}
                        </Badge>
                      </TableCell>
                      <TableCell>v{template.version}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariants[template.status] ?? 'neutral'} size="sm">
                          {template.status}
                        </Badge>
                      </TableCell>
                      <TableCell>{formatDateTime(template.publishedAt)}</TableCell>
                      <TableCell>
                        <Stack direction="row" gap={6} align="center" wrap>
                          <Button size="sm" variant="ghost" onClick={() => void loadHistory(template.templateKey)}>
                            History
                          </Button>
                          <Can anyOf="config:write:studio">
                            {template.status === 'DRAFT' ? (
                              <Button size="sm" variant="outline" onClick={() => openEdit(template)}>
                                Edit
                              </Button>
                            ) : null}
                            <Button
                              size="sm"
                              variant="outline"
                              loading={busyId === template.id}
                              onClick={() => void cloneTemplate(template)}
                            >
                              Clone
                            </Button>
                            {template.status === 'DRAFT' ? (
                              <Button
                                size="sm"
                                variant="danger"
                                loading={busyId === template.id}
                                onClick={() => void deleteTemplate(template)}
                              >
                                Delete
                              </Button>
                            ) : null}
                          </Can>
                          <Can anyOf="config:publish:studio">
                            {template.status === 'DRAFT' ? (
                              <Button
                                size="sm"
                                variant="success"
                                loading={busyId === template.id}
                                onClick={() => void publishTemplate(template)}
                              >
                                Publish
                              </Button>
                            ) : null}
                          </Can>
                        </Stack>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </ContentPanel>
        </TabsContent>
      </Tabs>

      <Modal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        size="lg"
        title={t('New configuration template')}
        description="Creates the next DRAFT version for this key."
        footer={
          <>
            <Button variant="outline" onClick={() => setCreateOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button
              loading={creating}
              disabled={!createForm.templateKey.trim() || !createForm.name.trim()}
              onClick={() => void createTemplate()}
            >
              {t('Create')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {createError ? <StatusIndicator tone="critical" label={createError} /> : null}
          <Input
            label={t('Template key')}
            required
            value={createForm.templateKey}
            onChange={(e) => setCreateForm({ ...createForm, templateKey: e.target.value })}
          />
          <Input
            label={t('Name')}
            required
            value={createForm.name}
            onChange={(e) => setCreateForm({ ...createForm, name: e.target.value })}
          />
          <Select
            label={t('Category')}
            value={createForm.category}
            onChange={(e) => setCreateForm({ ...createForm, category: e.target.value })}
          >
            {CATEGORIES.map((entry) => (
              <option key={entry} value={entry}>
                {entry}
              </option>
            ))}
          </Select>
          <Input
            label={t('Description')}
            value={createForm.description}
            onChange={(e) => setCreateForm({ ...createForm, description: e.target.value })}
          />
          <Textarea
            label="Definition (JSON)"
            value={createForm.definition}
            onChange={(e) => setCreateForm({ ...createForm, definition: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={editing !== null}
        onClose={() => setEditing(null)}
        size="lg"
        title={editing ? `Edit ${editing.templateKey} v${editing.version}` : 'Edit draft'}
        description="Only DRAFT versions can be edited."
        footer={
          <>
            <Button variant="outline" onClick={() => setEditing(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={saving} disabled={!editForm.name.trim()} onClick={() => void saveEdit()}>
              {t('Save')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {editError ? <StatusIndicator tone="critical" label={editError} /> : null}
          <Input
            label={t('Name')}
            required
            value={editForm.name}
            onChange={(e) => setEditForm({ ...editForm, name: e.target.value })}
          />
          <Input
            label={t('Description')}
            value={editForm.description}
            onChange={(e) => setEditForm({ ...editForm, description: e.target.value })}
          />
          <Textarea
            label="Definition (JSON)"
            value={editForm.definition}
            onChange={(e) => setEditForm({ ...editForm, definition: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={historyKey !== null}
        onClose={() => setHistoryKey(null)}
        size="lg"
        title={historyKey ? `History: ${historyKey}` : 'History'}
        description="All versions for this template key."
        footer={
          <Button variant="outline" onClick={() => setHistoryKey(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {historyError ? <StatusIndicator tone="critical" label={historyError} /> : null}
          {historyLoading ? (
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <Spinner size="sm" />
              <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Loading history.</span>
            </div>
          ) : history.length === 0 ? (
            <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No versions found.</div>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Version')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Name')}</TableHead>
                  <TableHead>{t('Published')}</TableHead>
                  <TableHead>{t('Created')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {history.map((entry) => (
                  <TableRow key={entry.id}>
                    <TableCell>v{entry.version}</TableCell>
                    <TableCell>
                      <Badge variant={statusVariants[entry.status] ?? 'neutral'} size="sm">
                        {entry.status}
                      </Badge>
                    </TableCell>
                    <TableCell>{entry.name}</TableCell>
                    <TableCell>{formatDateTime(entry.publishedAt)}</TableCell>
                    <TableCell>{formatDateTime(entry.createdAt)}</TableCell>
                    <TableCell>
                      <Can anyOf="config:write:studio">
                        <Button
                          size="sm"
                          variant="outline"
                          loading={busyId === entry.id}
                          onClick={() => void cloneTemplate(entry)}
                        >
                          Clone as draft
                        </Button>
                      </Can>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </Stack>
      </Modal>
    </div>
  );
}
