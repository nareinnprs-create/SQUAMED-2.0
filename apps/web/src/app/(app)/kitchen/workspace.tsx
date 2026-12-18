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
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { humanizeLabel } from '@/lib/labels';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { localDate } from '@/lib/format-inr';

interface MenuItem {
  id: string;
  dietType: string;
  meal: string;
  name: string;
  allergens: string | null;
}

interface Production {
  id: string;
  meal: string;
  productionDate: string;
  dietType?: string;
  plannedCount?: number | null;
  status: string;
  portions?: number | null;
}

interface Tray {
  id: string;
  dietOrderId: string | null;
  patientId?: string;
  patientName?: string | null;
  meal: string;
  status: string;
  deliveredAt?: string | null;
}

interface DietRow {
  admissionId: string;
  patientId?: string;
  dietOrderId?: string | null;
  patientName: string;
  dietType: string;
  restrictions: string | null;
}

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

function productionTone(status: string): BadgeVariant {
  const s = status.toLowerCase();
  if (s === 'ready' || s === 'delivered') return 'success';
  if (s === 'in_prep' || s === 'in_progress' || s === 'started') return 'warning';
  return 'neutral';
}

function trayTone(status: string): BadgeVariant {
  return status.toUpperCase() === 'DELIVERED' ? 'success' : 'warning';
}

const MEALS = ['breakfast', 'lunch', 'dinner'];

/** Kitchen: menu, production and trays for a meal, plus the ward diet manifest. */
export function KitchenWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const today = localDate();
  const [date, setDate] = useState(today);
  const [meal, setMeal] = useState('lunch');
  const [menu, setMenu] = useState<MenuItem[]>([]);
  const [production, setProduction] = useState<Production[]>([]);
  const [trays, setTrays] = useState<Tray[]>([]);
  const [manifest, setManifest] = useState<DietRow[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [menuList, productionList, trayList, dietList] = await Promise.all([
        apiFetch<MenuItem[]>(`/kitchen/menu-items?meal=${meal}`).catch(() => [] as MenuItem[]),
        apiFetch<Production[]>(`/kitchen/production?productionDate=${date}&meal=${meal}`).catch(() => [] as Production[]),
        apiFetch<Tray[]>(`/kitchen/trays?productionDate=${date}&meal=${meal}`).catch(() => [] as Tray[]),
        apiFetch<DietRow[]>('/beds/dietary/manifest').catch(() => [] as DietRow[]),
      ]);
      setMenu(menuList ?? []);
      setProduction(productionList ?? []);
      setTrays(trayList ?? []);
      setManifest(dietList ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the kitchen');
    }
  }, [apiFetch, date, meal]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['ops', 'admission', 'patient'], load);

  async function post(path: string, body: unknown, done: string, key = path): Promise<boolean> {
    setBusy(key);
    setError(null);
    try {
      await apiFetch(path, { method: 'POST', body: JSON.stringify(body) });
      setNotice(done);
      await load();
      return true;
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
      return false;
    } finally {
      setBusy(null);
    }
  }

  const [itemForm, setItemForm] = useState({ dietType: 'regular', meal, name: '', allergens: '' });
  const [planning, setPlanning] = useState(false);

  // --- trays ----------------------------------------------------------------
  const [trayOpen, setTrayOpen] = useState(false);
  const [trayForm, setTrayForm] = useState({ dietOrderId: '', productionDate: today, meal: 'lunch' });

  function openTray(dietOrderId = '') {
    setError(null);
    setTrayForm({ dietOrderId, productionDate: date, meal });
    setTrayOpen(true);
  }

  async function createTray() {
    if (!trayForm.dietOrderId) return;
    setBusy('tray-new');
    setError(null);
    try {
      await apiFetch('/kitchen/trays', {
        method: 'POST',
        body: JSON.stringify({
          dietOrderId: trayForm.dietOrderId,
          productionDate: trayForm.productionDate,
          meal: trayForm.meal,
        }),
      });
      setTrayOpen(false);
      setNotice('Tray prepared');
      const dateChanged = trayForm.productionDate !== date;
      const mealChanged = trayForm.meal !== meal;
      setDate(trayForm.productionDate);
      setMeal(trayForm.meal);
      if (!dateChanged && !mealChanged) await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to prepare the tray');
    } finally {
      setBusy(null);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Kitchen')}
        description={t('Menu, production and trays for a meal, and the ward diet manifest.')}
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="kitchen:write:kitchen">
              <Button onClick={() => openTray()}>{t('New tray')}</Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <div style={{ display: 'flex', gap: 12, alignItems: 'flex-end', flexWrap: 'wrap' }}>
            <Input label={t('Production date')} type="date" value={date} onChange={(e) => setDate(e.target.value)} />
            <div style={{ width: 180 }}>
              <Select label={t('Meal')} value={meal} onChange={(e) => setMeal(e.target.value)}>
                {MEALS.map((entry) => (
                  <option key={entry} value={entry}>
                    {humanizeLabel(entry)}
                  </option>
                ))}
              </Select>
            </div>
            <Can anyOf="kitchen:write:kitchen">
              <Button
                variant="outline"
                loading={planning}
                onClick={() => {
                  setPlanning(true);
                  void post('/kitchen/production/plan', { productionDate: date, meal }, 'Production plan created').finally(() =>
                    setPlanning(false),
                  );
                }}
              >
                {t('Plan production')}
              </Button>
            </Can>
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Production')}</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Date')}</TableHead>
                <TableHead>{t('Meal')}</TableHead>
                <TableHead>{t('Diet')}</TableHead>
                <TableHead>{t('Portions')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {production.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>{t('No production planned.')}</TableCell>
                </TableRow>
              ) : null}
              {production.map((plan) => (
                <TableRow key={plan.id}>
                  <TableCell>{plan.productionDate}</TableCell>
                  <TableCell>{humanizeLabel(plan.meal)}</TableCell>
                  <TableCell>{plan.dietType ?? '—'}</TableCell>
                  <TableCell>{plan.plannedCount ?? plan.portions ?? '—'}</TableCell>
                  <TableCell>
                    <Badge variant={productionTone(plan.status)}>{humanizeLabel(plan.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="kitchen:write:kitchen">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {plan.status.toUpperCase() === 'PLANNED' ? (
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy === plan.id}
                            onClick={() => void post(`/kitchen/production/${plan.id}/start`, {}, 'Production started', plan.id)}
                          >
                            {t('Start')}
                          </Button>
                        ) : null}
                        {plan.status.toUpperCase() === 'IN_PREP' ? (
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy === plan.id}
                            onClick={() => void post(`/kitchen/production/${plan.id}/ready`, {}, 'Production ready', plan.id)}
                          >
                            {t('Ready')}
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

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Menu')}</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Diet')}</TableHead>
                <TableHead>{t('Meal')}</TableHead>
                <TableHead>{t('Item')}</TableHead>
                <TableHead>{t('Allergens')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {menu.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>{t('No menu items for this meal.')}</TableCell>
                </TableRow>
              ) : null}
              {menu.map((item) => (
                <TableRow key={item.id}>
                  <TableCell>{item.dietType}</TableCell>
                  <TableCell>{humanizeLabel(item.meal)}</TableCell>
                  <TableCell>{item.name}</TableCell>
                  <TableCell>{item.allergens ?? '—'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
            <div style={{ width: 160 }}>
              <Select label={t('Diet')} value={itemForm.dietType} onChange={(e) => setItemForm({ ...itemForm, dietType: e.target.value })}>
                <option value="regular">{t('Regular')}</option>
                <option value="diabetic">{t('Diabetic')}</option>
                <option value="renal">{t('Renal')}</option>
                <option value="soft">Soft</option>
              </Select>
            </div>
            <div style={{ width: 150 }}>
              <Select
                label="Meal for new item"
                value={itemForm.meal}
                onChange={(e) => setItemForm({ ...itemForm, meal: e.target.value })}
              >
                {MEALS.map((entry) => (
                  <option key={entry} value={entry}>
                    {humanizeLabel(entry)}
                  </option>
                ))}
              </Select>
            </div>
            <div style={{ flex: 1, minWidth: 180 }}>
              <Input label={t('Item')} value={itemForm.name} onChange={(e) => setItemForm({ ...itemForm, name: e.target.value })} />
            </div>
            <div style={{ width: 180 }}>
              <Input label={t('Allergens')} value={itemForm.allergens} onChange={(e) => setItemForm({ ...itemForm, allergens: e.target.value })} />
            </div>
            <Can anyOf="kitchen:write:kitchen">
              <Button
                variant="outline"
                disabled={!itemForm.name || Boolean(busy)}
                onClick={() => {
                  const payload = {
                    dietType: itemForm.dietType,
                    meal: itemForm.meal,
                    name: itemForm.name,
                    allergens: itemForm.allergens || undefined,
                  };
                  void post('/kitchen/menu-items', payload, 'Menu item added', 'menu-item').then((ok) => {
                    if (ok) setItemForm((current) => ({ ...current, name: '', allergens: '' }));
                  });
                }}
              >
                {t('Add item')}
              </Button>
            </Can>
          </div>
        </ContentPanel>

        <ContentPanel>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
            <h2 style={{ margin: 0, fontSize: 16 }}>{t('Trays')}</h2>
            <Can anyOf="kitchen:write:kitchen">
              <Button size="sm" variant="outline" onClick={() => openTray()}>
                {t('Create tray')}
              </Button>
            </Can>
          </div>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Diet order')}</TableHead>
                <TableHead>{t('Meal')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {trays.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>{t('No trays for this meal.')}</TableCell>
                </TableRow>
              ) : null}
              {trays.map((tray) => (
                <TableRow key={tray.id}>
                  <TableCell>
                    {tray.patientName ??
                      manifest.find((row) => row.patientId && row.patientId === tray.patientId)?.patientName ??
                      (tray.patientId ? tray.patientId.slice(0, 8) : '-')}
                  </TableCell>
                  <TableCell>{tray.dietOrderId ? tray.dietOrderId.slice(0, 8) : '—'}</TableCell>
                  <TableCell>{humanizeLabel(tray.meal)}</TableCell>
                  <TableCell>
                    <Badge variant={trayTone(tray.status)}>{humanizeLabel(tray.status)}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="kitchen:write:kitchen">
                      {tray.status.toUpperCase() !== 'DELIVERED' ? (
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={busy === tray.id}
                          onClick={() => void post(`/kitchen/trays/${tray.id}/deliver`, {}, 'Tray delivered', tray.id)}
                        >
                          {t('Deliver')}
                        </Button>
                      ) : null}
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Diet manifest')}</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Patient')}</TableHead>
                <TableHead>{t('Diet')}</TableHead>
                <TableHead>Restrictions</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {manifest.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>{t('No active diet orders.')}</TableCell>
                </TableRow>
              ) : null}
              {manifest.map((row) => (
                <TableRow key={row.admissionId}>
                  <TableCell>{row.patientName}</TableCell>
                  <TableCell>{row.dietType}</TableCell>
                  <TableCell>{row.restrictions ?? '—'}</TableCell>
                  <TableCell>
                    <Can anyOf="kitchen:write:kitchen">
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={!row.dietOrderId || Boolean(busy)}
                        onClick={() => openTray(row.dietOrderId ?? '')}
                      >
                        {t('Prepare tray')}
                      </Button>
                    </Can>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>

      <Modal
        open={trayOpen}
        onClose={() => setTrayOpen(false)}
        title="Prepare a tray"
        description="Assign an active diet order to a meal tray."
        footer={
          <>
            <Button variant="outline" onClick={() => setTrayOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === 'tray-new'} disabled={!trayForm.dietOrderId} onClick={() => void createTray()}>
              {t('Save tray')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Select label={t('Diet order')} value={trayForm.dietOrderId} onChange={(e) => setTrayForm({ ...trayForm, dietOrderId: e.target.value })}>
            <option value="">Choose a diet order</option>
            {manifest
              .filter((row) => Boolean(row.dietOrderId))
              .map((row) => (
                <option key={row.dietOrderId ?? row.admissionId} value={row.dietOrderId ?? ''}>
                  {row.patientName} · {row.dietType}
                  {row.restrictions ? ` (${row.restrictions})` : ''}
                </option>
              ))}
          </Select>
          <Input
            label={t('Production date')}
            type="date"
            value={trayForm.productionDate}
            onChange={(e) => setTrayForm({ ...trayForm, productionDate: e.target.value })}
          />
          <Select label={t('Meal')} value={trayForm.meal} onChange={(e) => setTrayForm({ ...trayForm, meal: e.target.value })}>
            {MEALS.map((entry) => (
              <option key={entry} value={entry}>
                {humanizeLabel(entry)}
              </option>
            ))}
          </Select>
        </Stack>
      </Modal>
    </div>
  );
}
