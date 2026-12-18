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
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { Can } from '@/components/can';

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
  meal: string;
  status: string;
}

interface DietRow {
  admissionId: string;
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

const MEALS = ['breakfast', 'lunch', 'dinner'];

/** Kitchen: menu, production and trays for a meal, plus the ward diet manifest. */
export function KitchenWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const today = new Date().toISOString().slice(0, 10);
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

  async function post(path: string, body: unknown, done: string) {
    setBusy(path);
    setError(null);
    try {
      await apiFetch(path, { method: 'POST', body: JSON.stringify(body) });
      setNotice(done);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : done);
    } finally {
      setBusy(null);
    }
  }

  const [itemForm, setItemForm] = useState({ dietType: 'regular', name: '', allergens: '' });
  const [planning, setPlanning] = useState(false);

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Kitchen"
        description="Menu, production and trays for a meal, and the ward diet manifest."
        actions={
          <Button variant="outline" onClick={() => void load()}>
            Refresh
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <div style={{ display: 'flex', gap: 12, alignItems: 'flex-end', flexWrap: 'wrap' }}>
            <Input label="Production date" type="date" value={date} onChange={(e) => setDate(e.target.value)} />
            <div style={{ width: 180 }}>
              <Select label="Meal" value={meal} onChange={(e) => setMeal(e.target.value)}>
                {MEALS.map((entry) => (
                  <option key={entry} value={entry}>
                    {entry}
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
                Plan production
              </Button>
            </Can>
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Production</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Date</TableHeader>
                <TableHeader>Meal</TableHeader>
                <TableHeader>Portions</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader />
              </TableRow>
            </TableHead>
            <TableBody>
              {production.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No production planned.</TableCell>
                </TableRow>
              ) : null}
              {production.map((plan) => (
                <TableRow key={plan.id}>
                  <TableCell>{plan.productionDate}</TableCell>
                  <TableCell>{plan.meal}</TableCell>
                  <TableCell>{plan.plannedCount ?? plan.portions ?? '—'}</TableCell>
                  <TableCell>
                    <Badge variant={productionTone(plan.status)}>{plan.status}</Badge>
                  </TableCell>
                  <TableCell>
                    <Can anyOf="kitchen:write:kitchen">
                      <div style={{ display: 'flex', gap: 6 }}>
                        {plan.status.toUpperCase() === 'PLANNED' ? (
                          <Button size="sm" variant="outline" disabled={busy === plan.id} onClick={() => void post(`/kitchen/production/${plan.id}/start`, {}, 'Production started')}>
                            Start
                          </Button>
                        ) : null}
                        {plan.status.toUpperCase() === 'IN_PREP' ? (
                          <Button size="sm" variant="outline" disabled={busy === plan.id} onClick={() => void post(`/kitchen/production/${plan.id}/ready`, {}, 'Production ready')}>
                            Ready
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
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Menu</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Diet</TableHeader>
                <TableHeader>Meal</TableHeader>
                <TableHeader>Item</TableHeader>
                <TableHeader>Allergens</TableHeader>
              </TableRow>
            </TableHead>
            <TableBody>
              {menu.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>No menu items for this meal.</TableCell>
                </TableRow>
              ) : null}
              {menu.map((item) => (
                <TableRow key={item.id}>
                  <TableCell>{item.dietType}</TableCell>
                  <TableCell>{item.meal}</TableCell>
                  <TableCell>{item.name}</TableCell>
                  <TableCell>{item.allergens ?? '—'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', marginTop: 12, flexWrap: 'wrap' }}>
            <div style={{ width: 160 }}>
              <Select label="Diet" value={itemForm.dietType} onChange={(e) => setItemForm({ ...itemForm, dietType: e.target.value })}>
                <option value="regular">Regular</option>
                <option value="diabetic">Diabetic</option>
                <option value="renal">Renal</option>
                <option value="soft">Soft</option>
              </Select>
            </div>
            <div style={{ flex: 1, minWidth: 180 }}>
              <Input label="Item" value={itemForm.name} onChange={(e) => setItemForm({ ...itemForm, name: e.target.value })} />
            </div>
            <div style={{ width: 180 }}>
              <Input label="Allergens" value={itemForm.allergens} onChange={(e) => setItemForm({ ...itemForm, allergens: e.target.value })} />
            </div>
            <Can anyOf="kitchen:write:kitchen">
              <Button
                variant="outline"
                disabled={!itemForm.name || Boolean(busy)}
                onClick={() => {
                  void post('/kitchen/menu-items', { dietType: itemForm.dietType, meal, name: itemForm.name, allergens: itemForm.allergens || undefined }, 'Menu item added');
                  setItemForm({ ...itemForm, name: '', allergens: '' });
                }}
              >
                Add item
              </Button>
            </Can>
          </div>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Trays</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Meal</TableHeader>
                <TableHeader>Diet order</TableHeader>
                <TableHeader>Status</TableHeader>
                <TableHeader />
              </TableRow>
            </TableHead>
            <TableBody>
              {trays.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>No trays for this meal.</TableCell>
                </TableRow>
              ) : null}
              {trays.map((tray) => (
                <TableRow key={tray.id}>
                  <TableCell>{tray.meal}</TableCell>
                  <TableCell>{tray.dietOrderId ? tray.dietOrderId.slice(0, 8) : '—'}</TableCell>
                  <TableCell>{tray.status}</TableCell>
                  <TableCell>
                    <Can anyOf="kitchen:write:kitchen">
                      {tray.status.toUpperCase() !== 'DELIVERED' ? (
                        <Button size="sm" variant="outline" disabled={busy === tray.id} onClick={() => void post(`/kitchen/trays/${tray.id}/deliver`, {}, 'Tray delivered')}>
                          Deliver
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
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Diet manifest</h2>
          <Table>
            <TableHead>
              <TableRow>
                <TableHeader>Patient</TableHeader>
                <TableHeader>Diet</TableHeader>
                <TableHeader>Restrictions</TableHeader>
              </TableRow>
            </TableHead>
            <TableBody>
              {manifest.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={3}>No active diet orders.</TableCell>
                </TableRow>
              ) : null}
              {manifest.map((row) => (
                <TableRow key={row.admissionId}>
                  <TableCell>{row.patientName}</TableCell>
                  <TableCell>{row.dietType}</TableCell>
                  <TableCell>{row.restrictions ?? '—'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>
    </div>
  );
}
