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
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { statusLabel } from '@/lib/labels';
import { Can } from '@/components/can';

interface RouteDto {
  id?: string;
  hospitalId?: string;
  listingId: string;
  modality: string;
  destinationAe: string;
  destinationHost: string;
  destinationPort: number;
  active: boolean;
}

interface DispatchDto {
  id: string;
  hospitalId?: string;
  radOrderId: string;
  routeId?: string;
  status: string;
  priority?: string | null;
  detail?: string | null;
  destinationAe?: string | null;
}

interface Finding {
  id: string;
  summary: string;
  confidence: number | null;
  critical: boolean;
}

interface ListingDto {
  id: string;
  code?: string;
  name: string;
  listingType?: string;
  version?: string;
  status: string;
}

interface InstallDto {
  id: string;
  listingId: string;
  status: string;
}

interface RadOrder {
  id: string;
  accession?: string;
  modality: string;
  bodyPart?: string;
  priority?: string;
  status?: string;
}

interface ConnectorStatus {
  routeId?: string;
  listingId: string;
  listingName: string | null;
  listingVersion: string | null;
  listingStatus: string | null;
  installStatus: string | null;
  modality: string;
  destinationAe: string;
  destinationHost: string;
  destinationPort: number;
  active: boolean;
  status: string;
  issues: string[];
  queued: number;
  sent: number;
  failed: number;
  lastDispatchAt: string | null;
  lastFindingAt: string | null;
}

const MODALITIES = ['CT', 'MR', 'DX', 'CR', 'US', 'MG', 'NM', 'PT', 'XA', 'RF', 'OT'];

function shortId(value: string | null | undefined): string {
  if (!value) return '—';
  return value.length > 8 ? value.slice(0, 8) : value;
}

export function ImagingAiWorkspace({
  apiFetch,
  hospitalId = '',
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  hospitalId?: string;
}) {
  const withHospital = (path: string) =>
    hospitalId ? `${path}${path.includes('?') ? '&' : '?'}hospitalId=${encodeURIComponent(hospitalId)}` : path;
  const [routes, setRoutes] = useState<RouteDto[]>([]);
  const [dispatches, setDispatches] = useState<DispatchDto[]>([]);
  const [listings, setListings] = useState<ListingDto[]>([]);
  const [installs, setInstalls] = useState<InstallDto[] | null>(null);
  const [orders, setOrders] = useState<RadOrder[]>([]);
  const [connectorStatuses, setConnectorStatuses] = useState<ConnectorStatus[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [routeList, dispatchList, listingList, orderList, installList, statusList] = await Promise.all([
        apiFetch<RouteDto[]>(withHospital('/imaging/ai/routes')).catch(() => [] as RouteDto[]),
        apiFetch<DispatchDto[]>(withHospital('/imaging/ai/dispatches')).catch(() => [] as DispatchDto[]),
        apiFetch<ListingDto[]>('/marketplace/listings?type=IMAGING_AI').catch(() => [] as ListingDto[]),
        apiFetch<RadOrder[]>('/radiology/worklist').catch(() => [] as RadOrder[]),
        hospitalId
          ? apiFetch<InstallDto[]>(`/marketplace/installs?hospitalId=${encodeURIComponent(hospitalId)}`).catch(
              () => null as InstallDto[] | null,
            )
          : Promise.resolve(null as InstallDto[] | null),
        apiFetch<ConnectorStatus[]>(withHospital('/imaging/ai/connectors/status')).catch(() => [] as ConnectorStatus[]),
      ]);
      setRoutes(Array.isArray(routeList) ? routeList : []);
      setDispatches(Array.isArray(dispatchList) ? dispatchList : []);
      setListings(Array.isArray(listingList) ? listingList : []);
      setOrders(Array.isArray(orderList) ? orderList : []);
      setInstalls(Array.isArray(installList) ? installList : null);
      setConnectorStatuses(Array.isArray(statusList) ? statusList : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load imaging AI');
    }
  }, [apiFetch, hospitalId]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['imaging', 'radiology'], load);

  const availableListings = listings.filter(
    (listing) =>
      (!listing.listingType || listing.listingType === 'IMAGING_AI') &&
      listing.status === 'PUBLISHED' &&
      (!installs || installs.some((install) => install.listingId === listing.id && install.status === 'ACTIVE')),
  );

  function listingName(listingId: string): string {
    const listing = listings.find((entry) => entry.id === listingId);
    return listing ? `${listing.name}${listing.version ? ` v${listing.version}` : ''}` : shortId(listingId);
  }

  // --- routes ---------------------------------------------------------------
  const [routeOpen, setRouteOpen] = useState(false);
  const [routeForm, setRouteForm] = useState({
    listingId: '',
    modality: 'CT',
    destinationAe: '',
    destinationHost: '',
    destinationPort: '11112',
  });
  const [routeError, setRouteError] = useState<string | null>(null);
  const [routeBusy, setRouteBusy] = useState(false);

  function openRoute() {
    setRouteForm({
      listingId: availableListings.length === 1 ? availableListings[0].id : '',
      modality: 'CT',
      destinationAe: '',
      destinationHost: '',
      destinationPort: '11112',
    });
    setRouteError(null);
    setRouteOpen(true);
  }

  async function submitRoute() {
    const port = Number(routeForm.destinationPort);
    if (
      !routeForm.listingId ||
      !routeForm.modality.trim() ||
      !routeForm.destinationAe.trim() ||
      !routeForm.destinationHost.trim() ||
      !Number.isInteger(port) ||
      port < 1 ||
      port > 65535
    ) {
      setRouteError('Select an organization and modality, and enter a target AE, host and port.');
      return;
    }
    setRouteBusy(true);
    setRouteError(null);
    try {
      await apiFetch(withHospital('/imaging/ai/routes'), {
        method: 'POST',
        body: JSON.stringify({
          listingId: routeForm.listingId,
          modality: routeForm.modality.trim().toUpperCase(),
          destinationAe: routeForm.destinationAe.trim(),
          destinationHost: routeForm.destinationHost.trim(),
          destinationPort: port,
        }),
      });
      setRouteOpen(false);
      setNotice('Route configured');
      await load();
    } catch (e) {
      const message = e instanceof Error ? e.message : 'Failed to configure the route';
      setRouteError(
        message.includes('IMAGING_AI_ROUTE_EXISTS')
          ? 'A route for this modality and organization already exists.'
          : message,
      );
    } finally {
      setRouteBusy(false);
    }
  }

  // --- dispatches -----------------------------------------------------------
  const [dispatchOpen, setDispatchOpen] = useState(false);
  const [radOrderId, setRadOrderId] = useState('');
  const [dispatchError, setDispatchError] = useState<string | null>(null);
  const [dispatchBusy, setDispatchBusy] = useState(false);

  function openDispatch() {
    setRadOrderId('');
    setDispatchError(null);
    setDispatchOpen(true);
  }

  async function createDispatch() {
    if (!radOrderId) {
      setDispatchError('Select a radiology order.');
      return;
    }
    setDispatchBusy(true);
    setDispatchError(null);
    try {
      await apiFetch(withHospital('/imaging/ai/dispatches'), { method: 'POST', body: JSON.stringify({ radOrderId }) });
      setDispatchOpen(false);
      setRadOrderId('');
      setNotice('Study dispatched to AI');
      await load();
    } catch (e) {
      setDispatchError(e instanceof Error ? e.message : 'Failed to dispatch the study');
    } finally {
      setDispatchBusy(false);
    }
  }

  // --- connector result -----------------------------------------------------
  const [resultTarget, setResultTarget] = useState<DispatchDto | null>(null);
  const [resultForm, setResultForm] = useState({ status: 'SENT', detail: '' });
  const [resultError, setResultError] = useState<string | null>(null);
  const [resultBusy, setResultBusy] = useState(false);

  function openResult(dispatch: DispatchDto) {
    setResultTarget(dispatch);
    setResultForm({ status: 'SENT', detail: '' });
    setResultError(null);
  }

  async function submitResult() {
    if (!resultTarget) return;
    setResultBusy(true);
    setResultError(null);
    try {
      await apiFetch(withHospital(`/imaging/ai/dispatches/${encodeURIComponent(resultTarget.id)}/result`), {
        method: 'POST',
        body: JSON.stringify({
          status: resultForm.status,
          ...(resultForm.detail.trim() ? { detail: resultForm.detail.trim() } : {}),
        }),
      });
      setResultTarget(null);
      setNotice(`Connector result recorded: ${statusLabel(resultForm.status)}`);
      await load();
    } catch (e) {
      setResultError(e instanceof Error ? e.message : 'Failed to record the connector result');
    } finally {
      setResultBusy(false);
    }
  }

  // --- findings -------------------------------------------------------------
  const [findingsTarget, setFindingsTarget] = useState<DispatchDto | null>(null);
  const [findings, setFindings] = useState<Finding[]>([]);
  const [summary, setSummary] = useState('');
  const [confidence, setConfidence] = useState('');
  const [critical, setCritical] = useState(false);
  const [findingsError, setFindingsError] = useState<string | null>(null);
  const [findingBusy, setFindingBusy] = useState(false);

  async function openFindings(dispatch: DispatchDto) {
    setFindingsTarget(dispatch);
    setFindings([]);
    setSummary('');
    setConfidence('');
    setCritical(false);
    setFindingsError(null);
    try {
      const result = await apiFetch<Finding[]>(withHospital(`/imaging/ai/dispatches/${encodeURIComponent(dispatch.id)}/findings`));
      setFindings(Array.isArray(result) ? result : []);
    } catch (e) {
      setFindings([]);
      setFindingsError(e instanceof Error ? e.message : 'Failed to load findings');
    }
  }

  async function addFinding() {
    if (!findingsTarget) return;
    if (!summary.trim()) {
      setFindingsError('Enter a finding summary.');
      return;
    }
    let parsedConfidence: number | undefined;
    if (confidence.trim()) {
      parsedConfidence = Number(confidence);
      if (!Number.isFinite(parsedConfidence) || parsedConfidence < 0 || parsedConfidence > 1) {
        setFindingsError('Confidence must be a number between 0 and 1.');
        return;
      }
    }
    setFindingBusy(true);
    setFindingsError(null);
    try {
      await apiFetch(withHospital(`/imaging/ai/dispatches/${encodeURIComponent(findingsTarget.id)}/findings`), {
        method: 'POST',
        body: JSON.stringify({
          summary: summary.trim(),
          critical,
          ...(parsedConfidence !== undefined ? { confidence: parsedConfidence } : {}),
        }),
      });
      const refreshed = await apiFetch<Finding[]>(
        withHospital(`/imaging/ai/dispatches/${encodeURIComponent(findingsTarget.id)}/findings`),
      );
      setFindings(Array.isArray(refreshed) ? refreshed : []);
      setSummary('');
      setConfidence('');
      setCritical(false);
      setNotice('Finding recorded');
    } catch (e) {
      setFindingsError(e instanceof Error ? e.message : 'Failed to record the finding');
    } finally {
      setFindingBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Imaging AI')}
        description="Routes, dispatches and AI findings."
        actions={
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="outline" onClick={() => void load()}>
              {t('Refresh')}
            </Button>
            <Can anyOf="imaging:manage:ai">
              <Button variant="outline" onClick={() => openRoute()}>
                Configure route
              </Button>
              <Button onClick={() => openDispatch()}>Dispatch a study</Button>
            </Can>
          </div>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Connector status</h2>
          {connectorStatuses.length === 0 ? (
            <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No connector routes configured.</span>
          ) : (
            <Stack gap={8}>
              {connectorStatuses.map((connector) => (
                <div
                  key={connector.routeId ?? `${connector.listingId}-${connector.modality}`}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    gap: 12,
                    flexWrap: 'wrap',
                    alignItems: 'center',
                    padding: '8px 10px',
                    border: '1px solid var(--sq-border)',
                    borderRadius: 8,
                  }}
                >
                  <div style={{ fontSize: 14 }}>
                    <strong>{connector.modality}</strong>{' '}
                    {connector.listingName ? `${connector.listingName}${connector.listingVersion ? ` v${connector.listingVersion}` : ''}` : shortId(connector.listingId)}
                    <span style={{ marginLeft: 8, fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                      {`${connector.destinationAe} @ ${connector.destinationHost}:${connector.destinationPort}`}
                    </span>
                  </div>
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                    <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                      {`Queued ${connector.queued} · Sent ${connector.sent} · Failed ${connector.failed}`}
                    </span>
                    <Badge
                      variant={
                        connector.status === 'READY'
                          ? 'success'
                          : connector.status === 'WARNING'
                            ? 'warning'
                            : connector.status === 'ERROR'
                              ? 'critical'
                              : 'neutral'
                      }
                    >
                      {statusLabel(connector.status)}
                    </Badge>
                  </div>
                  {connector.issues.length > 0 ? (
                    <div style={{ width: '100%', fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                      Validation: {connector.issues.join(', ')}
                    </div>
                  ) : null}
                </div>
              ))}
            </Stack>
          )}
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Routes</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Organization')}</TableHead>
                <TableHead>{t('Modality')}</TableHead>
                <TableHead>{t('Target')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {routes.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>No AI routes configured.</TableCell>
                </TableRow>
              ) : null}
              {routes.map((route, index) => (
                <TableRow key={route.id ?? `${route.listingId}-${route.modality}-${index}`}>
                  <TableCell>{listingName(route.listingId)}</TableCell>
                  <TableCell>{route.modality}</TableCell>
                  <TableCell>{`${route.destinationAe} @ ${route.destinationHost}:${route.destinationPort}`}</TableCell>
                  <TableCell>
                    <Badge variant={route.active ? 'success' : 'neutral'}>
                      {statusLabel(route.active ? 'ACTIVE' : 'INACTIVE')}
                    </Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Dispatches</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Study</TableHead>
                <TableHead>{t('Priority')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
                <TableHead>{t('Detail')}</TableHead>
                <TableHead />
              </TableRow>
            </TableHeader>
            <TableBody>
              {dispatches.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No studies dispatched.</TableCell>
                </TableRow>
              ) : null}
              {dispatches.map((dispatch) => {
                const status = String(dispatch.status ?? '').toUpperCase();
                return (
                  <TableRow key={String(dispatch.id)}>
                    <TableCell>{shortId(dispatch.radOrderId ?? dispatch.id)}</TableCell>
                    <TableCell>{statusLabel(dispatch.priority ?? 'routine')}</TableCell>
                    <TableCell>
                      <Badge variant={status === 'SENT' ? 'success' : status === 'FAILED' ? 'critical' : 'warning'}>
                        {statusLabel(dispatch.status)}
                      </Badge>
                    </TableCell>
                    <TableCell>{dispatch.detail ?? '—'}</TableCell>
                    <TableCell>
                      <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                        <Button size="sm" variant="outline" onClick={() => void openFindings(dispatch)}>
                          {t('Findings')}
                        </Button>
                        {status === 'QUEUED' ? (
                          <Can anyOf="imaging:manage:ai">
                            <Button size="sm" onClick={() => openResult(dispatch)}>
                              {t('Record result')}
                            </Button>
                          </Can>
                        ) : null}
                      </div>
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>

      <Modal
        open={routeOpen}
        onClose={() => setRouteOpen(false)}
        title="Configure AI route"
        description="Send studies of one modality to an installed imaging-AI organization."
        footer={
          <>
            <Button variant="outline" onClick={() => setRouteOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button
              loading={routeBusy}
              disabled={
                !routeForm.listingId ||
                !routeForm.modality.trim() ||
                !routeForm.destinationAe.trim() ||
                !routeForm.destinationHost.trim()
              }
              onClick={() => void submitRoute()}
            >
              Save route
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {routeError ? <StatusIndicator tone="critical" label={routeError} /> : null}
          <Select
            label={t('Modality')}
            required
            value={routeForm.modality}
            onChange={(e) => setRouteForm({ ...routeForm, modality: e.target.value })}
          >
            {MODALITIES.map((modality) => (
              <option key={modality} value={modality}>
                {modality}
              </option>
            ))}
          </Select>
          <Select
            label={t('Organization')}
            required
            hint={
              availableListings.length === 0
                ? 'Install a published imaging-AI listing from the marketplace first.'
                : 'Only published listings installed for this hospital are listed.'
            }
            value={routeForm.listingId}
            onChange={(e) => setRouteForm({ ...routeForm, listingId: e.target.value })}
          >
            <option value="">Select an organization</option>
            {availableListings.map((listing) => (
              <option key={listing.id} value={listing.id}>
                {`${listing.name}${listing.version ? ` v${listing.version}` : ''}`}
              </option>
            ))}
          </Select>
          <Input
            label="Destination AE title"
            required
            value={routeForm.destinationAe}
            onChange={(e) => setRouteForm({ ...routeForm, destinationAe: e.target.value })}
          />
          <Input
            label="Destination host"
            required
            value={routeForm.destinationHost}
            onChange={(e) => setRouteForm({ ...routeForm, destinationHost: e.target.value })}
          />
          <Input
            label="Destination port"
            type="number"
            required
            value={routeForm.destinationPort}
            onChange={(e) => setRouteForm({ ...routeForm, destinationPort: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={dispatchOpen}
        onClose={() => setDispatchOpen(false)}
        title="Dispatch a study to AI"
        footer={
          <>
            <Button variant="outline" onClick={() => setDispatchOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={dispatchBusy} disabled={!radOrderId} onClick={() => void createDispatch()}>
              Dispatch
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {dispatchError ? <StatusIndicator tone="critical" label={dispatchError} /> : null}
          <Select
            label="Radiology order"
            required
            hint={orders.length === 0 ? 'No radiology orders on the worklist.' : 'Select the study to hand to the AI connector.'}
            value={radOrderId}
            onChange={(e) => setRadOrderId(e.target.value)}
          >
            <option value="">Select an order</option>
            {orders.map((order) => (
              <option key={order.id} value={order.id}>
                {`${order.accession ?? shortId(order.id)} · ${order.modality}${order.bodyPart ? ` ${order.bodyPart}` : ''}`}
              </option>
            ))}
          </Select>
        </Stack>
      </Modal>

      <Modal
        open={Boolean(resultTarget)}
        onClose={() => setResultTarget(null)}
        title="Record connector result"
        description={
          resultTarget ? `Study ${shortId(resultTarget.radOrderId)} — what the connector reported back.` : undefined
        }
        footer={
          <>
            <Button variant="outline" onClick={() => setResultTarget(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={resultBusy} onClick={() => void submitResult()}>
              Save result
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {resultError ? <StatusIndicator tone="critical" label={resultError} /> : null}
          <Select
            label={t('Status')}
            required
            value={resultForm.status}
            onChange={(e) => setResultForm({ ...resultForm, status: e.target.value })}
          >
            <option value="SENT">Sent</option>
            <option value="FAILED">{t('Failed')}</option>
          </Select>
          <Input
            label={t('Detail')}
            hint="Optional connector message, e.g. C-STORE accepted."
            value={resultForm.detail}
            onChange={(e) => setResultForm({ ...resultForm, detail: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={Boolean(findingsTarget)}
        onClose={() => setFindingsTarget(null)}
        title="AI findings"
        footer={
          <Button variant="outline" onClick={() => setFindingsTarget(null)}>
            {t('Close')}
          </Button>
        }
      >
        <Stack gap={12}>
          {findingsError ? <StatusIndicator tone="critical" label={findingsError} /> : null}
          {findings.length === 0 ? <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No findings yet.</span> : null}
          {findings.map((finding) => (
            <div key={finding.id} style={{ fontSize: 14 }}>
              {finding.critical ? <Badge variant="critical">{t('Critical')}</Badge> : null} {finding.summary}
              {finding.confidence !== null && finding.confidence !== undefined ? (
                <span style={{ marginLeft: 8, fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                  confidence {finding.confidence}
                </span>
              ) : null}
            </div>
          ))}
          <Can anyOf="imaging:manage:ai">
            {String(findingsTarget?.status ?? '').toUpperCase() === 'SENT' ? (
              <>
                <Input label={t('Finding')} value={summary} onChange={(e) => setSummary(e.target.value)} />
                <Input
                  label="Confidence (0-1)"
                  type="number"
                  value={confidence}
                  onChange={(e) => setConfidence(e.target.value)}
                />
                <label style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 14 }}>
                  <input type="checkbox" checked={critical} onChange={(e) => setCritical(e.target.checked)} />
                  Critical finding
                </label>
                <Button loading={findingBusy} disabled={!summary.trim()} onClick={() => void addFinding()}>
                  Add finding
                </Button>
              </>
            ) : (
              <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                Record the connector result as Sent before adding findings.
              </span>
            )}
          </Can>
        </Stack>
      </Modal>
    </div>
  );
}
