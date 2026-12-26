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

const CONTENT_TYPES = ['GUIDELINE', 'ORDER_PACK', 'NOTE_TEMPLATE', 'DISCHARGE_TEMPLATE', 'EDUCATION_ASSET', 'TRANSLATION'];
const ORDER_TYPES = ['MEDICATION', 'LAB', 'IMAGING', 'PROCEDURE', 'NURSING'];

interface Guideline {
  id: string;
  guidelineCode: string;
  title: string;
  sourceAuthority: string | null;
  specialty: string | null;
  languageCode: string;
  summary: string | null;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
}

interface OrderPack {
  id: string;
  packCode: string;
  name: string;
  specialty: string | null;
  status: string;
}

interface PackItem {
  id: string;
  packId: string | null;
  orderType: string;
  itemName: string;
  dose: string | null;
  route: string | null;
  frequency: string | null;
  status: string;
}

interface NoteTemplate {
  id: string;
  templateCode: string;
  name: string;
  specialty: string | null;
  languageCode: string;
  body: string | null;
  status: string;
}

interface DischargeTemplate {
  id: string;
  templateCode: string;
  title: string;
  languageCode: string;
  body: string | null;
  status: string;
}

interface EducationAsset {
  id: string;
  assetCode: string;
  title: string;
  languageCode: string;
  content: string | null;
  status: string;
}

interface Translation {
  id: string;
  contentType: string;
  contentCode: string;
  localeCode: string;
  translatedText: string | null;
  status: string;
}

interface Approval {
  id: string;
  contentType: string;
  contentCode: string;
  version: string | null;
  status: string;
  approvedBy: string | null;
  approvedAt: string | null;
}

interface Summary {
  activeGuidelines: number;
  activeOrderPacks: number;
  activePackItems: number;
  activeNoteTemplates: number;
  activeDischargeTemplates: number;
  publishedEducationAssets: number;
  activeTranslations: number;
  pendingApprovals: number;
}

const emptyGuidelineForm = { guidelineCode: '', title: '', sourceAuthority: '', specialty: '', languageCode: 'en', summary: '' };
const emptyPackForm = { packCode: '', name: '', specialty: '' };
const emptyPackItemForm = { packId: '', orderType: 'MEDICATION', itemName: '', dose: '', route: '', frequency: '' };
const emptyNoteForm = { templateCode: '', name: '', specialty: '', languageCode: 'en', body: '' };
const emptyDischargeForm = { templateCode: '', title: '', languageCode: 'en', body: '' };
const emptyEducationForm = { assetCode: '', title: '', languageCode: 'en', content: '' };
const emptyTranslationForm = { contentType: 'GUIDELINE', contentCode: '', localeCode: 'hi', translatedText: '' };
const emptyApprovalForm = { contentType: 'GUIDELINE', contentCode: '', version: '1' };

function statusTone(status: string): 'success' | 'critical' | 'warning' | 'information' | 'neutral' {
  const upper = status.toUpperCase();
  if (['ACTIVE', 'PUBLISHED', 'APPROVED'].includes(upper)) return 'success';
  if (['RETIRED', 'REJECTED', 'INACTIVE'].includes(upper)) return 'critical';
  if (['PENDING', 'DRAFT'].includes(upper)) return 'warning';
  return 'neutral';
}

function orNull(value: string): string | null {
  return value.trim() ? value.trim() : null;
}

export function ClinicalContentWorkspace({ apiFetch }: { apiFetch: <T>(p: string, o?: RequestInit) => Promise<T> }) {
  const [tab, setTab] = useState('guidelines');
  const [guidelines, setGuidelines] = useState<Guideline[]>([]);
  const [orderPacks, setOrderPacks] = useState<OrderPack[]>([]);
  const [packItems, setPackItems] = useState<PackItem[]>([]);
  const [noteTemplates, setNoteTemplates] = useState<NoteTemplate[]>([]);
  const [dischargeTemplates, setDischargeTemplates] = useState<DischargeTemplate[]>([]);
  const [educationAssets, setEducationAssets] = useState<EducationAsset[]>([]);
  const [translations, setTranslations] = useState<Translation[]>([]);
  const [approvals, setApprovals] = useState<Approval[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [guidelineForm, setGuidelineForm] = useState(emptyGuidelineForm);
  const [packForm, setPackForm] = useState(emptyPackForm);
  const [packItemForm, setPackItemForm] = useState(emptyPackItemForm);
  const [noteForm, setNoteForm] = useState(emptyNoteForm);
  const [dischargeForm, setDischargeForm] = useState(emptyDischargeForm);
  const [educationForm, setEducationForm] = useState(emptyEducationForm);
  const [translationForm, setTranslationForm] = useState(emptyTranslationForm);
  const [approvalForm, setApprovalForm] = useState(emptyApprovalForm);

  const load = useCallback(async () => {
    try {
      const [gl, op, oi, nt, dt, ea, tr, ap, sum] = await Promise.all([
        apiFetch<Guideline[]>('/clinical-content/guidelines').catch(() => [] as Guideline[]),
        apiFetch<OrderPack[]>('/clinical-content/order-packs').catch(() => [] as OrderPack[]),
        apiFetch<PackItem[]>('/clinical-content/order-pack-items').catch(() => [] as PackItem[]),
        apiFetch<NoteTemplate[]>('/clinical-content/note-templates').catch(() => [] as NoteTemplate[]),
        apiFetch<DischargeTemplate[]>('/clinical-content/discharge-templates').catch(() => [] as DischargeTemplate[]),
        apiFetch<EducationAsset[]>('/clinical-content/education-assets').catch(() => [] as EducationAsset[]),
        apiFetch<Translation[]>('/clinical-content/translations').catch(() => [] as Translation[]),
        apiFetch<Approval[]>('/clinical-content/approvals').catch(() => [] as Approval[]),
        apiFetch<Summary>('/clinical-content/summary').catch(() => null),
      ]);
      setGuidelines(Array.isArray(gl) ? gl : []);
      setOrderPacks(Array.isArray(op) ? op : []);
      setPackItems(Array.isArray(oi) ? oi : []);
      setNoteTemplates(Array.isArray(nt) ? nt : []);
      setDischargeTemplates(Array.isArray(dt) ? dt : []);
      setEducationAssets(Array.isArray(ea) ? ea : []);
      setTranslations(Array.isArray(tr) ? tr : []);
      setApprovals(Array.isArray(ap) ? ap : []);
      setSummary(sum);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load clinical content library');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['clincontent'], load);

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

  async function createGuideline() {
    const ok = await act('/clinical-content/guidelines', 'guideline', {
      guidelineCode: guidelineForm.guidelineCode,
      title: guidelineForm.title,
      sourceAuthority: orNull(guidelineForm.sourceAuthority),
      specialty: orNull(guidelineForm.specialty),
      languageCode: guidelineForm.languageCode,
      summary: orNull(guidelineForm.summary),
    });
    if (ok) {
      setGuidelineForm(emptyGuidelineForm);
      setNotice('Guideline created.');
    }
  }

  async function createOrderPack() {
    const ok = await act('/clinical-content/order-packs', 'pack', {
      packCode: packForm.packCode,
      name: packForm.name,
      specialty: orNull(packForm.specialty),
    });
    if (ok) {
      setPackForm(emptyPackForm);
      setNotice('Order pack created.');
    }
  }

  async function createPackItem() {
    const ok = await act('/clinical-content/order-pack-items', 'pack-item', {
      packId: orNull(packItemForm.packId),
      orderType: packItemForm.orderType,
      itemName: packItemForm.itemName,
      dose: orNull(packItemForm.dose),
      route: orNull(packItemForm.route),
      frequency: orNull(packItemForm.frequency),
    });
    if (ok) {
      setPackItemForm(emptyPackItemForm);
      setNotice('Order pack item created.');
    }
  }

  async function createNoteTemplate() {
    const ok = await act('/clinical-content/note-templates', 'note-template', {
      templateCode: noteForm.templateCode,
      name: noteForm.name,
      specialty: orNull(noteForm.specialty),
      languageCode: noteForm.languageCode,
      body: orNull(noteForm.body),
    });
    if (ok) {
      setNoteForm(emptyNoteForm);
      setNotice('Note template created.');
    }
  }

  async function createDischargeTemplate() {
    const ok = await act('/clinical-content/discharge-templates', 'discharge-template', {
      templateCode: dischargeForm.templateCode,
      title: dischargeForm.title,
      languageCode: dischargeForm.languageCode,
      body: orNull(dischargeForm.body),
    });
    if (ok) {
      setDischargeForm(emptyDischargeForm);
      setNotice('Discharge template created.');
    }
  }

  async function createEducationAsset() {
    const ok = await act('/clinical-content/education-assets', 'education-asset', {
      assetCode: educationForm.assetCode,
      title: educationForm.title,
      languageCode: educationForm.languageCode,
      content: orNull(educationForm.content),
    });
    if (ok) {
      setEducationForm(emptyEducationForm);
      setNotice('Education asset created.');
    }
  }

  async function createTranslation() {
    const ok = await act('/clinical-content/translations', 'translation', {
      contentType: translationForm.contentType,
      contentCode: translationForm.contentCode,
      localeCode: translationForm.localeCode,
      translatedText: orNull(translationForm.translatedText),
    });
    if (ok) {
      setTranslationForm(emptyTranslationForm);
      setNotice('Translation created.');
    }
  }

  async function createApproval() {
    const ok = await act('/clinical-content/approvals', 'approval', {
      contentType: approvalForm.contentType,
      contentCode: approvalForm.contentCode,
      version: orNull(approvalForm.version),
    });
    if (ok) {
      setApprovalForm(emptyApprovalForm);
      setNotice('Approval request created.');
    }
  }

  const cards = summary
    ? [
        { label: 'Active guidelines', value: String(summary.activeGuidelines ?? 0) },
        { label: 'Active order packs', value: String(summary.activeOrderPacks ?? 0) },
        { label: 'Active pack items', value: String(summary.activePackItems ?? 0) },
        { label: 'Active note templates', value: String(summary.activeNoteTemplates ?? 0) },
        { label: 'Active discharge templates', value: String(summary.activeDischargeTemplates ?? 0) },
        { label: 'Published education assets', value: String(summary.publishedEducationAssets ?? 0) },
        { label: 'Active translations', value: String(summary.activeTranslations ?? 0) },
        { label: 'Pending approvals', value: String(summary.pendingApprovals ?? 0) },
      ]
    : [];

  const statusButton = (path: string, key: string, label: string, nextStatus: string, variant: 'primary' | 'outline' = 'primary') => (
    <Button
      key={label}
      size="sm"
      variant={variant}
      disabled={busy === key}
      onClick={() => void act(path, key, { status: nextStatus }, 'PATCH')}
    >
      {label}
    </Button>
  );

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Clinical Content Library')}
        description="Guidelines, order packs, note and discharge templates, patient education, translations and content approvals."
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
            <TabsTrigger value="guidelines">Guidelines</TabsTrigger>
            <TabsTrigger value="order-packs">Order packs</TabsTrigger>
            <TabsTrigger value="pack-items">Pack items</TabsTrigger>
            <TabsTrigger value="note-templates">Note templates</TabsTrigger>
            <TabsTrigger value="discharge-templates">Discharge templates</TabsTrigger>
            <TabsTrigger value="education-assets">Education assets</TabsTrigger>
            <TabsTrigger value="translations">Translations</TabsTrigger>
            <TabsTrigger value="approvals">Approvals</TabsTrigger>
          </TabsList>

          <TabsContent value="guidelines">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Authority</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {guidelines.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={7}>No guidelines recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {guidelines.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.guidelineCode}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.sourceAuthority ?? '-'}</TableCell>
                        <TableCell>{row.specialty ?? '-'}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="clincontent:write:content">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? statusButton(`/clinical-content/guidelines/${row.id}/status`, `gl-${row.id}`, 'Activate guideline', 'ACTIVE') : null}
                              {row.status === 'ACTIVE' ? statusButton(`/clinical-content/guidelines/${row.id}/status`, `gl-${row.id}`, 'Retire guideline', 'RETIRED', 'outline') : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clincontent:write:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New guideline</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Guideline code" value={guidelineForm.guidelineCode} onChange={(e) => setGuidelineForm({ ...guidelineForm, guidelineCode: e.target.value })} />
                      <Input label="Guideline title" value={guidelineForm.title} onChange={(e) => setGuidelineForm({ ...guidelineForm, title: e.target.value })} />
                      <Input label="Source authority" value={guidelineForm.sourceAuthority} onChange={(e) => setGuidelineForm({ ...guidelineForm, sourceAuthority: e.target.value })} />
                      <Input label="Guideline specialty" value={guidelineForm.specialty} onChange={(e) => setGuidelineForm({ ...guidelineForm, specialty: e.target.value })} />
                      <Input label="Guideline language" value={guidelineForm.languageCode} onChange={(e) => setGuidelineForm({ ...guidelineForm, languageCode: e.target.value })} />
                    </div>
                    <Textarea label="Guideline summary" value={guidelineForm.summary} onChange={(e) => setGuidelineForm({ ...guidelineForm, summary: e.target.value })} />
                    <div>
                      <Button
                        disabled={busy === 'guideline' || !guidelineForm.guidelineCode.trim() || !guidelineForm.title.trim()}
                        onClick={() => void createGuideline()}
                      >
                        Create guideline
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="order-packs">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {orderPacks.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No order packs recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {orderPacks.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.packCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.specialty ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="clincontent:write:content">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? statusButton(`/clinical-content/order-packs/${row.id}/status`, `op-${row.id}`, 'Activate pack', 'ACTIVE') : null}
                              {row.status === 'ACTIVE' ? statusButton(`/clinical-content/order-packs/${row.id}/status`, `op-${row.id}`, 'Retire pack', 'RETIRED', 'outline') : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clincontent:write:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New order pack</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Pack code" value={packForm.packCode} onChange={(e) => setPackForm({ ...packForm, packCode: e.target.value })} />
                      <Input label="Pack name" value={packForm.name} onChange={(e) => setPackForm({ ...packForm, name: e.target.value })} />
                      <Input label="Pack specialty" value={packForm.specialty} onChange={(e) => setPackForm({ ...packForm, specialty: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'pack' || !packForm.packCode.trim() || !packForm.name.trim()} onClick={() => void createOrderPack()}>
                        Create order pack
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="pack-items">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Pack</TableHead>
                      <TableHead>Type</TableHead>
                      <TableHead>Item</TableHead>
                      <TableHead>Dose</TableHead>
                      <TableHead>Route</TableHead>
                      <TableHead>Frequency</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {packItems.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={8}>No order pack items recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {packItems.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.packId ? row.packId.slice(0, 8) : '-'}</TableCell>
                        <TableCell>{row.orderType}</TableCell>
                        <TableCell>{row.itemName}</TableCell>
                        <TableCell>{row.dose ?? '-'}</TableCell>
                        <TableCell>{row.route ?? '-'}</TableCell>
                        <TableCell>{row.frequency ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="clincontent:write:content">
                            {row.status === 'ACTIVE'
                              ? statusButton(`/clinical-content/order-pack-items/${row.id}/status`, `pi-${row.id}`, 'Deactivate item', 'INACTIVE', 'outline')
                              : statusButton(`/clinical-content/order-pack-items/${row.id}/status`, `pi-${row.id}`, 'Activate item', 'ACTIVE')}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clincontent:write:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New pack item</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Pack ID" value={packItemForm.packId} onChange={(e) => setPackItemForm({ ...packItemForm, packId: e.target.value })} />
                      <Select label="Order type" value={packItemForm.orderType} onChange={(e) => setPackItemForm({ ...packItemForm, orderType: e.target.value })}>
                        {ORDER_TYPES.map((o) => (
                          <option key={o} value={o}>
                            {o}
                          </option>
                        ))}
                      </Select>
                      <Input label="Item name" value={packItemForm.itemName} onChange={(e) => setPackItemForm({ ...packItemForm, itemName: e.target.value })} />
                      <Input label="Dose" value={packItemForm.dose} onChange={(e) => setPackItemForm({ ...packItemForm, dose: e.target.value })} />
                      <Input label="Route" value={packItemForm.route} onChange={(e) => setPackItemForm({ ...packItemForm, route: e.target.value })} />
                      <Input label="Frequency" value={packItemForm.frequency} onChange={(e) => setPackItemForm({ ...packItemForm, frequency: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'pack-item' || !packItemForm.itemName.trim()} onClick={() => void createPackItem()}>
                        Create pack item
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="note-templates">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Name</TableHead>
                      <TableHead>Specialty</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {noteTemplates.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No note templates recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {noteTemplates.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.templateCode}</TableCell>
                        <TableCell>{row.name}</TableCell>
                        <TableCell>{row.specialty ?? '-'}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="clincontent:write:content">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? statusButton(`/clinical-content/note-templates/${row.id}/status`, `nt-${row.id}`, 'Activate note template', 'ACTIVE') : null}
                              {row.status === 'ACTIVE' ? statusButton(`/clinical-content/note-templates/${row.id}/status`, `nt-${row.id}`, 'Retire note template', 'RETIRED', 'outline') : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clincontent:write:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New note template</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Note template code" value={noteForm.templateCode} onChange={(e) => setNoteForm({ ...noteForm, templateCode: e.target.value })} />
                      <Input label="Note template name" value={noteForm.name} onChange={(e) => setNoteForm({ ...noteForm, name: e.target.value })} />
                      <Input label="Note specialty" value={noteForm.specialty} onChange={(e) => setNoteForm({ ...noteForm, specialty: e.target.value })} />
                      <Input label="Note language" value={noteForm.languageCode} onChange={(e) => setNoteForm({ ...noteForm, languageCode: e.target.value })} />
                    </div>
                    <Textarea label="Note body" value={noteForm.body} onChange={(e) => setNoteForm({ ...noteForm, body: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'note-template' || !noteForm.templateCode.trim() || !noteForm.name.trim()} onClick={() => void createNoteTemplate()}>
                        Create note template
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="discharge-templates">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {dischargeTemplates.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No discharge templates recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {dischargeTemplates.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.templateCode}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="clincontent:write:content">
                            <div style={{ display: 'flex', gap: 6 }}>
                              {row.status === 'DRAFT' ? statusButton(`/clinical-content/discharge-templates/${row.id}/status`, `dt-${row.id}`, 'Activate discharge template', 'ACTIVE') : null}
                              {row.status === 'ACTIVE' ? statusButton(`/clinical-content/discharge-templates/${row.id}/status`, `dt-${row.id}`, 'Retire discharge template', 'RETIRED', 'outline') : null}
                            </div>
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clincontent:write:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New discharge template</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Discharge template code" value={dischargeForm.templateCode} onChange={(e) => setDischargeForm({ ...dischargeForm, templateCode: e.target.value })} />
                      <Input label="Discharge template title" value={dischargeForm.title} onChange={(e) => setDischargeForm({ ...dischargeForm, title: e.target.value })} />
                      <Input label="Discharge language" value={dischargeForm.languageCode} onChange={(e) => setDischargeForm({ ...dischargeForm, languageCode: e.target.value })} />
                    </div>
                    <Textarea label="Discharge body" value={dischargeForm.body} onChange={(e) => setDischargeForm({ ...dischargeForm, body: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'discharge-template' || !dischargeForm.templateCode.trim() || !dischargeForm.title.trim()} onClick={() => void createDischargeTemplate()}>
                        Create discharge template
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="education-assets">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Code</TableHead>
                      <TableHead>Title</TableHead>
                      <TableHead>Language</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {educationAssets.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No education assets recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {educationAssets.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.assetCode}</TableCell>
                        <TableCell>{row.title}</TableCell>
                        <TableCell>{row.languageCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="clincontent:write:content">
                            {row.status === 'DRAFT'
                              ? statusButton(`/clinical-content/education-assets/${row.id}/status`, `ea-${row.id}`, 'Publish asset', 'PUBLISHED')
                              : statusButton(`/clinical-content/education-assets/${row.id}/status`, `ea-${row.id}`, 'Unpublish asset', 'DRAFT', 'outline')}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clincontent:write:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New education asset</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Input label="Asset code" value={educationForm.assetCode} onChange={(e) => setEducationForm({ ...educationForm, assetCode: e.target.value })} />
                      <Input label="Asset title" value={educationForm.title} onChange={(e) => setEducationForm({ ...educationForm, title: e.target.value })} />
                      <Input label="Asset language" value={educationForm.languageCode} onChange={(e) => setEducationForm({ ...educationForm, languageCode: e.target.value })} />
                    </div>
                    <Textarea label="Asset content" value={educationForm.content} onChange={(e) => setEducationForm({ ...educationForm, content: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'education-asset' || !educationForm.assetCode.trim() || !educationForm.title.trim()} onClick={() => void createEducationAsset()}>
                        Create education asset
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="translations">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Content type</TableHead>
                      <TableHead>Content code</TableHead>
                      <TableHead>Locale</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {translations.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={5}>No translations recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {translations.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.contentType}</TableCell>
                        <TableCell>{row.contentCode}</TableCell>
                        <TableCell>{row.localeCode}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>
                          <Can anyOf="clincontent:write:content">
                            {row.status === 'DRAFT'
                              ? statusButton(`/clinical-content/translations/${row.id}/status`, `tr-${row.id}`, 'Activate translation', 'ACTIVE')
                              : statusButton(`/clinical-content/translations/${row.id}/status`, `tr-${row.id}`, 'Draft translation', 'DRAFT', 'outline')}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clincontent:write:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New translation</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select label="Translation content type" value={translationForm.contentType} onChange={(e) => setTranslationForm({ ...translationForm, contentType: e.target.value })}>
                        {CONTENT_TYPES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input label="Translation content code" value={translationForm.contentCode} onChange={(e) => setTranslationForm({ ...translationForm, contentCode: e.target.value })} />
                      <Input label="Locale code" value={translationForm.localeCode} onChange={(e) => setTranslationForm({ ...translationForm, localeCode: e.target.value })} />
                    </div>
                    <Textarea label="Translated text" value={translationForm.translatedText} onChange={(e) => setTranslationForm({ ...translationForm, translatedText: e.target.value })} />
                    <div>
                      <Button disabled={busy === 'translation' || !translationForm.contentCode.trim() || !translationForm.localeCode.trim()} onClick={() => void createTranslation()}>
                        Create translation
                      </Button>
                    </div>
                  </div>
                </ContentPanel>
              </Can>
            </Stack>
          </TabsContent>

          <TabsContent value="approvals">
            <Stack gap={16}>
              <ContentPanel>
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Content type</TableHead>
                      <TableHead>Content code</TableHead>
                      <TableHead>Version</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead>Approved at</TableHead>
                      <TableHead />
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {approvals.length === 0 ? (
                      <TableRow>
                        <TableCell colSpan={6}>No approvals recorded.</TableCell>
                      </TableRow>
                    ) : null}
                    {approvals.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>{row.contentType}</TableCell>
                        <TableCell>{row.contentCode}</TableCell>
                        <TableCell>{row.version ?? '-'}</TableCell>
                        <TableCell>
                          <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                        </TableCell>
                        <TableCell>{row.approvedAt ?? '-'}</TableCell>
                        <TableCell>
                          <Can anyOf="clincontent:approve:content">
                            {row.status === 'PENDING' ? (
                              <div style={{ display: 'flex', gap: 6 }}>
                                {statusButton(`/clinical-content/approvals/${row.id}/status`, `ap-${row.id}`, 'Approve content', 'APPROVED')}
                                {statusButton(`/clinical-content/approvals/${row.id}/status`, `ap-${row.id}`, 'Reject content', 'REJECTED', 'outline')}
                              </div>
                            ) : null}
                          </Can>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </ContentPanel>

              <Can anyOf="clincontent:approve:content">
                <ContentPanel>
                  <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>New approval request</h2>
                  <div style={{ display: 'grid', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 }}>
                      <Select label="Approval content type" value={approvalForm.contentType} onChange={(e) => setApprovalForm({ ...approvalForm, contentType: e.target.value })}>
                        {CONTENT_TYPES.map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </Select>
                      <Input label="Approval content code" value={approvalForm.contentCode} onChange={(e) => setApprovalForm({ ...approvalForm, contentCode: e.target.value })} />
                      <Input label="Approval version" value={approvalForm.version} onChange={(e) => setApprovalForm({ ...approvalForm, version: e.target.value })} />
                    </div>
                    <div>
                      <Button disabled={busy === 'approval' || !approvalForm.contentCode.trim()} onClick={() => void createApproval()}>
                        Create approval request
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
