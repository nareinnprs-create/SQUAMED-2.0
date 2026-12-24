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
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { formatInr, formatIndianDate, formatIndianDateTime } from '@/lib/format-inr';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

const TABS = ['Vendor licences', 'GeM tenders', 'Cold chain', 'Consignment implants'];
const LICENCE_TYPES = ['DRUG_LICENCE', 'GSTIN', 'FSSAI', 'CDSCO', 'OTHER'];
const BID_STATUSES = ['SUBMITTED', 'TECHNICALLY_QUALIFIED'];

interface Licence {
  id: string;
  vendorName: string;
  licenceType: string;
  licenceNumber: string;
  issuingAuthority?: string | null;
  validFrom?: string | null;
  validUntil?: string | null;
  status: string;
  verifiedAt?: string | null;
  notes?: string | null;
}

interface Bid {
  id: string;
  vendorName: string;
  bidAmountInr: number;
  gstin?: string | null;
  drugLicenceNumber?: string | null;
  technicalScore?: number | null;
  status: string;
}

interface Tender {
  id: string;
  tenderNumber: string;
  title: string;
  department?: string | null;
  itemCategory?: string | null;
  estimatedValueInr: number;
  status: string;
  closingAt?: string | null;
  awardedVendorName?: string | null;
  awardedValueInr?: number | null;
  bids: Bid[];
}

interface Excursion {
  id: string;
  locationCode: string;
  equipmentName: string;
  itemName: string;
  batchNumber?: string | null;
  minTempC?: number | null;
  maxTempC?: number | null;
  observedTempC: number;
  startedAt?: string | null;
  durationMinutes?: number | null;
  status: string;
  actionTaken?: string | null;
}

interface Implant {
  id: string;
  vendorName?: string | null;
  itemCode: string;
  itemName: string;
  batchNumber?: string | null;
  serialNumber?: string | null;
  patientId?: string | null;
  status: string;
  billed: boolean;
  chargeId?: string | null;
  unitPriceInr: number;
  gstRate: number;
}

interface Summary {
  validLicences: number;
  expiringLicences: number;
  expiredLicences: number;
  openTenders: number;
  openColdChainExcursions: number;
  unbilledIssuedImplantsValueInr: number;
}

function statusVariant(status: string): BadgeVariant {
  if (['VALID', 'AWARDED', 'CLOSED', 'BILLED'].includes(status)) return 'success';
  if (['EXPIRING', 'OPEN', 'UNDER_REVIEW', 'ISSUED', 'PUBLISHED', 'EVALUATION'].includes(status)) return 'warning';
  if (['EXPIRED', 'REJECTED', 'CANCELLED', 'SUSPENDED'].includes(status)) return 'critical';
  return 'neutral';
}

function label(value: string | null | undefined): string {
  if (!value) return '-';
  return value.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
}

function SummaryCard({ label: cardLabel, value }: { label: string; value: string | number }) {
  return (
    <div
      style={{
        border: '1px solid var(--sq-border)',
        borderRadius: 8,
        padding: '10px 14px',
        minWidth: 140,
        flex: '1 1 140px',
        background: 'var(--sq-surface)',
      }}
    >
      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{cardLabel}</div>
      <div style={{ fontSize: 20, fontWeight: 700 }}>{value}</div>
    </div>
  );
}

export function SupplyComplianceWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState('Vendor licences');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [licences, setLicences] = useState<Licence[]>([]);
  const [tenders, setTenders] = useState<Tender[]>([]);
  const [excursions, setExcursions] = useState<Excursion[]>([]);
  const [implants, setImplants] = useState<Implant[]>([]);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [sum, lic, ten, cold, imp] = await Promise.all([
        apiFetch<Summary>('/supply-compliance/summary').catch(() => null),
        apiFetch<Licence[]>('/supply-compliance/licences').catch(() => [] as Licence[]),
        apiFetch<Tender[]>('/supply-compliance/tenders').catch(() => [] as Tender[]),
        apiFetch<Excursion[]>('/supply-compliance/cold-chain').catch(() => [] as Excursion[]),
        apiFetch<Implant[]>('/supply-compliance/implants').catch(() => [] as Implant[]),
      ]);
      setSummary(sum);
      setLicences(Array.isArray(lic) ? lic : []);
      setTenders(Array.isArray(ten) ? ten : []);
      setExcursions(Array.isArray(cold) ? cold : []);
      setImplants(Array.isArray(imp) ? imp : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load compliance data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(['supply'], load);

  async function send(path: string, method: string, body: unknown, key: string, done: string): Promise<boolean> {
    setBusy(key);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(path, { method, body: body === undefined ? undefined : JSON.stringify(body) });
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

  const [licOpen, setLicOpen] = useState(false);
  const [licForm, setLicForm] = useState({
    vendorName: '',
    licenceType: 'DRUG_LICENCE',
    licenceNumber: '',
    issuingAuthority: '',
    validFrom: '',
    validUntil: '',
    documentReference: '',
    notes: '',
  });

  async function createLicence() {
    if (!licForm.vendorName.trim() || !licForm.licenceNumber.trim() || !licForm.validUntil) {
      setError('Vendor name, licence number and valid until are required.');
      return;
    }
    const ok = await send(
      '/supply-compliance/licences',
      'POST',
      {
        vendorName: licForm.vendorName.trim(),
        licenceType: licForm.licenceType,
        licenceNumber: licForm.licenceNumber.trim(),
        issuingAuthority: licForm.issuingAuthority.trim() || undefined,
        validFrom: licForm.validFrom || undefined,
        validUntil: licForm.validUntil,
        documentReference: licForm.documentReference.trim() || undefined,
        notes: licForm.notes.trim() || undefined,
      },
      'licence',
      'Licence saved',
    );
    if (ok) {
      setLicOpen(false);
      setLicForm({
        vendorName: '',
        licenceType: 'DRUG_LICENCE',
        licenceNumber: '',
        issuingAuthority: '',
        validFrom: '',
        validUntil: '',
        documentReference: '',
        notes: '',
      });
    }
  }

  const [tenderOpen, setTenderOpen] = useState(false);
  const [tenderForm, setTenderForm] = useState({
    tenderNumber: '',
    title: '',
    department: '',
    itemCategory: '',
    estimatedValueInr: '',
    closingAt: '',
    notes: '',
  });

  async function createTender() {
    if (!tenderForm.tenderNumber.trim() || !tenderForm.title.trim()) {
      setError('Tender number and title are required.');
      return;
    }
    const ok = await send(
      '/supply-compliance/tenders',
      'POST',
      {
        tenderNumber: tenderForm.tenderNumber.trim(),
        title: tenderForm.title.trim(),
        department: tenderForm.department.trim() || undefined,
        itemCategory: tenderForm.itemCategory.trim() || undefined,
        estimatedValueInr: Number(tenderForm.estimatedValueInr || '0'),
        closingAt: tenderForm.closingAt ? new Date(tenderForm.closingAt).toISOString() : undefined,
        notes: tenderForm.notes.trim() || undefined,
      },
      'tender',
      'Tender created',
    );
    if (ok) {
      setTenderOpen(false);
      setTenderForm({ tenderNumber: '', title: '', department: '', itemCategory: '', estimatedValueInr: '', closingAt: '', notes: '' });
    }
  }

  const [bidTender, setBidTender] = useState<Tender | null>(null);
  const [bidForm, setBidForm] = useState({
    vendorName: '',
    bidAmountInr: '',
    gstin: '',
    drugLicenceNumber: '',
    technicalScore: '',
    status: 'SUBMITTED',
  });

  async function addBid() {
    if (!bidTender) return;
    if (!bidForm.vendorName.trim() || !bidForm.bidAmountInr) {
      setError('Vendor name and bid amount are required.');
      return;
    }
    const ok = await send(
      `/supply-compliance/tenders/${bidTender.id}/bids`,
      'POST',
      {
        vendorName: bidForm.vendorName.trim(),
        bidAmountInr: Number(bidForm.bidAmountInr),
        gstin: bidForm.gstin.trim() || undefined,
        drugLicenceNumber: bidForm.drugLicenceNumber.trim() || undefined,
        technicalScore: bidForm.technicalScore ? Number(bidForm.technicalScore) : undefined,
        status: bidForm.status,
      },
      `bid-${bidTender.id}`,
      'Bid added',
    );
    if (ok) {
      setBidTender(null);
      setBidForm({ vendorName: '', bidAmountInr: '', gstin: '', drugLicenceNumber: '', technicalScore: '', status: 'SUBMITTED' });
    }
  }

  const [coldOpen, setColdOpen] = useState(false);
  const [coldForm, setColdForm] = useState({
    locationCode: '',
    equipmentName: '',
    itemName: '',
    batchNumber: '',
    minTempC: '',
    maxTempC: '',
    observedTempC: '',
    notes: '',
  });

  async function createExcursion() {
    if (!coldForm.locationCode.trim() || !coldForm.equipmentName.trim() || !coldForm.itemName.trim() || coldForm.observedTempC === '') {
      setError('Location, equipment, item and observed temperature are required.');
      return;
    }
    const ok = await send(
      '/supply-compliance/cold-chain',
      'POST',
      {
        locationCode: coldForm.locationCode.trim(),
        equipmentName: coldForm.equipmentName.trim(),
        itemName: coldForm.itemName.trim(),
        batchNumber: coldForm.batchNumber.trim() || undefined,
        minTempC: coldForm.minTempC === '' ? undefined : Number(coldForm.minTempC),
        maxTempC: coldForm.maxTempC === '' ? undefined : Number(coldForm.maxTempC),
        observedTempC: Number(coldForm.observedTempC),
        notes: coldForm.notes.trim() || undefined,
      },
      'cold',
      'Excursion recorded',
    );
    if (ok) {
      setColdOpen(false);
      setColdForm({ locationCode: '', equipmentName: '', itemName: '', batchNumber: '', minTempC: '', maxTempC: '', observedTempC: '', notes: '' });
    }
  }

  const [closeExcursion, setCloseExcursion] = useState<Excursion | null>(null);
  const [closeAction, setCloseAction] = useState('');

  async function closeCold() {
    if (!closeExcursion) return;
    if (!closeAction.trim()) {
      setError('Action taken is required.');
      return;
    }
    const ok = await send(
      `/supply-compliance/cold-chain/${closeExcursion.id}/close`,
      'PATCH',
      { actionTaken: closeAction.trim() },
      `cold-${closeExcursion.id}`,
      'Excursion closed',
    );
    if (ok) {
      setCloseExcursion(null);
      setCloseAction('');
    }
  }

  const [implantOpen, setImplantOpen] = useState(false);
  const [implantForm, setImplantForm] = useState({
    vendorName: '',
    itemCode: '',
    itemName: '',
    batchNumber: '',
    serialNumber: '',
    unitPriceInr: '',
    gstRate: '5',
  });

  async function createImplant() {
    if (!implantForm.itemCode.trim() || !implantForm.itemName.trim()) {
      setError('Item code and item name are required.');
      return;
    }
    const ok = await send(
      '/supply-compliance/implants',
      'POST',
      {
        vendorName: implantForm.vendorName.trim() || undefined,
        itemCode: implantForm.itemCode.trim(),
        itemName: implantForm.itemName.trim(),
        batchNumber: implantForm.batchNumber.trim() || undefined,
        serialNumber: implantForm.serialNumber.trim() || undefined,
        unitPriceInr: Number(implantForm.unitPriceInr || '0'),
        gstRate: Number(implantForm.gstRate || '5'),
      },
      'implant',
      'Implant recorded',
    );
    if (ok) {
      setImplantOpen(false);
      setImplantForm({ vendorName: '', itemCode: '', itemName: '', batchNumber: '', serialNumber: '', unitPriceInr: '', gstRate: '5' });
    }
  }

  const [issueImplant, setIssueImplant] = useState<Implant | null>(null);
  const [issueForm, setIssueForm] = useState({ patientId: '', encounterId: '' });

  async function submitIssue() {
    if (!issueImplant) return;
    if (!issueForm.patientId.trim()) {
      setError('Patient ID is required.');
      return;
    }
    const ok = await send(
      `/supply-compliance/implants/${issueImplant.id}/issue`,
      'POST',
      { patientId: issueForm.patientId.trim(), encounterId: issueForm.encounterId.trim() || undefined },
      `implant-${issueImplant.id}`,
      'Implant issued',
    );
    if (ok) {
      setIssueImplant(null);
      setIssueForm({ patientId: '', encounterId: '' });
    }
  }

  return (
    <div>
      <PageHeader
        title={t('Supply chain compliance')}
        description={t('Vendor licences, GeM tenders, cold-chain excursions and consignment implants.')}
      />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack direction="row" gap={10} wrap style={{ marginBottom: 14 }}>
        <SummaryCard label={t('Valid licences')} value={summary?.validLicences ?? 0} />
        <SummaryCard label={t('Expiring licences')} value={summary?.expiringLicences ?? 0} />
        <SummaryCard label={t('Expired licences')} value={summary?.expiredLicences ?? 0} />
        <SummaryCard label={t('Open tenders')} value={summary?.openTenders ?? 0} />
        <SummaryCard label={t('Open cold-chain excursions')} value={summary?.openColdChainExcursions ?? 0} />
        <SummaryCard
          label={t('Unbilled issued implants')}
          value={formatInr(summary?.unbilledIssuedImplantsValueInr ?? 0)}
        />
      </Stack>

      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        {TABS.map((name) => (
          <button
            key={name}
            type="button"
            onClick={() => setTab(name)}
            style={{
              padding: '7px 14px',
              border: '1px solid var(--sq-border)',
              borderRadius: 8,
              background: tab === name ? 'var(--sq-primary-soft)' : 'var(--sq-surface)',
              color: 'var(--sq-fg)',
              fontWeight: 600,
              fontSize: 13,
              fontFamily: 'inherit',
              cursor: 'pointer',
            }}
          >
            {name}
          </button>
        ))}
      </div>

      <div style={{ height: 16 }} />

      {tab === 'Vendor licences' ? (
        <Stack gap={12}>
          <Can anyOf="supply:write:compliance">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setLicOpen(true)}>
                {t('New licence')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Vendor')}</TableHead>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Licence number')}</TableHead>
                  <TableHead>{t('Valid until')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Verified')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {licences.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No vendor licences recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  licences.map((licence) => (
                    <TableRow key={licence.id}>
                      <TableCell>
                        <strong>{licence.vendorName}</strong>
                      </TableCell>
                      <TableCell>{label(licence.licenceType)}</TableCell>
                      <TableCell>{licence.licenceNumber}</TableCell>
                      <TableCell>{formatIndianDate(licence.validUntil)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(licence.status)}>{label(licence.status)}</Badge>
                      </TableCell>
                      <TableCell>{licence.verifiedAt ? formatIndianDateTime(licence.verifiedAt) : '-'}</TableCell>
                      <TableCell>
                        <Can anyOf="supply:write:compliance">
                          <Button
                            size="sm"
                            loading={busy === `verify-${licence.id}`}
                            onClick={() => void send(`/supply-compliance/licences/${licence.id}/verify`, 'PATCH', undefined, `verify-${licence.id}`, 'Licence verified')}
                          >
                            {t('Verify')}
                          </Button>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'GeM tenders' ? (
        <Stack gap={12}>
          <Can anyOf="supply:write:compliance">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setTenderOpen(true)}>
                {t('New tender')}
              </Button>
            </div>
          </Can>
          {tenders.length === 0 ? (
            <ContentPanel>
              <StatusIndicator tone="information" label={t('No GeM tenders recorded.')} />
            </ContentPanel>
          ) : (
            tenders.map((tender) => (
              <ContentPanel key={tender.id}>
                <Stack gap={10}>
                  <Stack direction="row" gap={8} wrap style={{ alignItems: 'center', justifyContent: 'space-between' }}>
                    <div>
                      <strong>{tender.tenderNumber}</strong> - {tender.title}
                      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                        {[tender.department, tender.itemCategory].filter(Boolean).join(' / ') || '-'} |{' '}
                        {t('Estimated')} {formatInr(tender.estimatedValueInr)}
                        {tender.closingAt ? ` | ${t('Closes')} ${formatIndianDateTime(tender.closingAt)}` : ''}
                      </div>
                    </div>
                    <Badge variant={statusVariant(tender.status)}>{label(tender.status)}</Badge>
                  </Stack>
                  {tender.status === 'AWARDED' ? (
                    <StatusIndicator
                      tone="success"
                      label={`Awarded to ${tender.awardedVendorName ?? '-'} at ${formatInr(tender.awardedValueInr ?? 0)}`}
                    />
                  ) : null}
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>{t('Bidder')}</TableHead>
                        <TableHead>{t('Bid amount')}</TableHead>
                        <TableHead>GSTIN</TableHead>
                        <TableHead>{t('Technical score')}</TableHead>
                        <TableHead>{t('Status')}</TableHead>
                        <TableHead>{t('Actions')}</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {(tender.bids ?? []).length === 0 ? (
                        <TableRow>
                          <TableCell>{t('No bids yet.')}</TableCell>
                        </TableRow>
                      ) : (
                        (tender.bids ?? []).map((bid) => (
                          <TableRow key={bid.id}>
                            <TableCell>{bid.vendorName}</TableCell>
                            <TableCell>{formatInr(bid.bidAmountInr)}</TableCell>
                            <TableCell>{bid.gstin ?? '-'}</TableCell>
                            <TableCell>{bid.technicalScore ?? '-'}</TableCell>
                            <TableCell>
                              <Badge variant={statusVariant(bid.status)}>{label(bid.status)}</Badge>
                            </TableCell>
                            <TableCell>
                              <Can anyOf="supply:approve:tender">
                                {['DRAFT', 'PUBLISHED', 'EVALUATION'].includes(tender.status) && bid.status !== 'REJECTED' && bid.status !== 'AWARDED' ? (
                                  <Button
                                    size="sm"
                                    loading={busy === `award-${bid.id}`}
                                    onClick={() =>
                                      void send(`/supply-compliance/tenders/${tender.id}/award`, 'POST', { bidId: bid.id }, `award-${bid.id}`, 'Tender awarded')
                                    }
                                  >
                                    {t('Award')}
                                  </Button>
                                ) : null}
                              </Can>
                            </TableCell>
                          </TableRow>
                        ))
                      )}
                    </TableBody>
                  </Table>
                  <Can anyOf="supply:write:compliance">
                    <Stack direction="row" gap={8} wrap>
                      {tender.status === 'DRAFT' ? (
                        <Button
                          size="sm"
                          loading={busy === `tender-${tender.id}-PUBLISHED`}
                          onClick={() =>
                            void send(`/supply-compliance/tenders/${tender.id}/status`, 'PATCH', { status: 'PUBLISHED' }, `tender-${tender.id}-PUBLISHED`, 'Tender published')
                          }
                        >
                          {t('Publish')}
                        </Button>
                      ) : null}
                      {tender.status === 'PUBLISHED' ? (
                        <Button
                          size="sm"
                          variant="outline"
                          loading={busy === `tender-${tender.id}-EVALUATION`}
                          onClick={() =>
                            void send(`/supply-compliance/tenders/${tender.id}/status`, 'PATCH', { status: 'EVALUATION' }, `tender-${tender.id}-EVALUATION`, 'Tender moved to evaluation')
                          }
                        >
                          {t('Start evaluation')}
                        </Button>
                      ) : null}
                      {['DRAFT', 'PUBLISHED', 'EVALUATION'].includes(tender.status) ? (
                        <Button
                          size="sm"
                          variant="outline"
                          loading={busy === `tender-${tender.id}-CANCELLED`}
                          onClick={() =>
                            void send(`/supply-compliance/tenders/${tender.id}/status`, 'PATCH', { status: 'CANCELLED' }, `tender-${tender.id}-CANCELLED`, 'Tender cancelled')
                          }
                        >
                          {t('Cancel')}
                        </Button>
                      ) : null}
                      {['DRAFT', 'PUBLISHED', 'EVALUATION'].includes(tender.status) ? (
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={() => {
                            setBidTender(tender);
                            setBidForm({ vendorName: '', bidAmountInr: '', gstin: '', drugLicenceNumber: '', technicalScore: '', status: 'SUBMITTED' });
                          }}
                        >
                          {t('Add bid')}
                        </Button>
                      ) : null}
                    </Stack>
                  </Can>
                  <Can anyOf="supply:approve:tender">
                    {['DRAFT', 'PUBLISHED', 'EVALUATION'].includes(tender.status) && (tender.bids ?? []).length > 0 ? (
                      <div>
                        <Button
                          size="sm"
                          loading={busy === `award-tender-${tender.id}`}
                          onClick={() =>
                            void send(`/supply-compliance/tenders/${tender.id}/award`, 'POST', {}, `award-tender-${tender.id}`, 'Tender awarded')
                          }
                        >
                          {t('Award lowest qualified bid')}
                        </Button>
                      </div>
                    ) : null}
                  </Can>
                </Stack>
              </ContentPanel>
            ))
          )}
        </Stack>
      ) : null}

      {tab === 'Cold chain' ? (
        <Stack gap={12}>
          <Can anyOf="supply:write:compliance">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setColdOpen(true)}>
                {t('New excursion')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Location')}</TableHead>
                  <TableHead>{t('Equipment')}</TableHead>
                  <TableHead>{t('Item')}</TableHead>
                  <TableHead>{t('Observed temp')}</TableHead>
                  <TableHead>{t('Started')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {excursions.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No cold-chain excursions recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  excursions.map((excursion) => (
                    <TableRow key={excursion.id}>
                      <TableCell>{excursion.locationCode}</TableCell>
                      <TableCell>{excursion.equipmentName}</TableCell>
                      <TableCell>
                        {excursion.itemName}
                        {excursion.batchNumber ? ` (${excursion.batchNumber})` : ''}
                      </TableCell>
                      <TableCell>{excursion.observedTempC} C</TableCell>
                      <TableCell>{formatIndianDateTime(excursion.startedAt)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(excursion.status)}>{label(excursion.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        {excursion.status !== 'CLOSED' ? (
                          <Can anyOf="supply:write:compliance">
                            <Button
                              size="sm"
                              onClick={() => {
                                setCloseExcursion(excursion);
                                setCloseAction('');
                              }}
                            >
                              {t('Close')}
                            </Button>
                          </Can>
                        ) : (
                          excursion.actionTaken ?? '-'
                        )}
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      {tab === 'Consignment implants' ? (
        <Stack gap={12}>
          <Can anyOf="supply:write:compliance">
            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <Button size="sm" onClick={() => setImplantOpen(true)}>
                {t('New implant')}
              </Button>
            </div>
          </Can>
          <ContentPanel>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Item')}</TableHead>
                  <TableHead>{t('Vendor')}</TableHead>
                  <TableHead>{t('Batch / serial')}</TableHead>
                  <TableHead>{t('Patient')}</TableHead>
                  <TableHead>{t('Price')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                  <TableHead>{t('Actions')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {implants.length === 0 ? (
                  <TableRow>
                    <TableCell>{t('No consignment implants recorded.')}</TableCell>
                  </TableRow>
                ) : (
                  implants.map((implant) => (
                    <TableRow key={implant.id}>
                      <TableCell>
                        <strong>{implant.itemName}</strong> ({implant.itemCode})
                      </TableCell>
                      <TableCell>{implant.vendorName ?? '-'}</TableCell>
                      <TableCell>{[implant.batchNumber, implant.serialNumber].filter(Boolean).join(' / ') || '-'}</TableCell>
                      <TableCell>{implant.patientId ?? '-'}</TableCell>
                      <TableCell>{formatInr(implant.unitPriceInr)}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant(implant.status)}>{label(implant.status)}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf="supply:write:compliance">
                          <Stack direction="row" gap={6} wrap>
                            {implant.status === 'CONSIGNMENT' ? (
                              <Button
                                size="sm"
                                onClick={() => {
                                  setIssueImplant(implant);
                                  setIssueForm({ patientId: '', encounterId: '' });
                                }}
                              >
                                {t('Issue')}
                              </Button>
                            ) : null}
                            {implant.status === 'ISSUED' && !implant.billed ? (
                              <Button
                                size="sm"
                                loading={busy === `bill-${implant.id}`}
                                onClick={() => void send(`/supply-compliance/implants/${implant.id}/bill`, 'POST', undefined, `bill-${implant.id}`, 'Implant billed')}
                              >
                                {t('Bill')}
                              </Button>
                            ) : null}
                            {implant.status !== 'RETURNED' ? (
                              <Button
                                size="sm"
                                variant="outline"
                                loading={busy === `return-${implant.id}`}
                                onClick={() => void send(`/supply-compliance/implants/${implant.id}/return`, 'POST', undefined, `return-${implant.id}`, 'Implant returned')}
                              >
                                {t('Return')}
                              </Button>
                            ) : null}
                          </Stack>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        </Stack>
      ) : null}

      <Modal
        open={licOpen}
        onClose={() => setLicOpen(false)}
        title={t('New vendor licence')}
        footer={
          <>
            <Button variant="outline" onClick={() => setLicOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === 'licence'} onClick={() => void createLicence()}>
              {t('Save licence')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          <Input label={t('Vendor name')} value={licForm.vendorName} onChange={(e) => setLicForm({ ...licForm, vendorName: e.target.value })} />
          <Select label={t('Licence type')} value={licForm.licenceType} onChange={(e) => setLicForm({ ...licForm, licenceType: e.target.value })}>
            {LICENCE_TYPES.map((type) => (
              <option key={type} value={type}>
                {label(type)}
              </option>
            ))}
          </Select>
          <Input label={t('Licence number')} value={licForm.licenceNumber} onChange={(e) => setLicForm({ ...licForm, licenceNumber: e.target.value })} />
          <Input label={t('Issuing authority')} value={licForm.issuingAuthority} onChange={(e) => setLicForm({ ...licForm, issuingAuthority: e.target.value })} />
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label={t('Valid from')} type="date" value={licForm.validFrom} onChange={(e) => setLicForm({ ...licForm, validFrom: e.target.value })} />
            </div>
            <div style={{ flex: 1 }}>
              <Input label={t('Valid until')} type="date" value={licForm.validUntil} onChange={(e) => setLicForm({ ...licForm, validUntil: e.target.value })} />
            </div>
          </Stack>
          <Input label={t('Document reference')} value={licForm.documentReference} onChange={(e) => setLicForm({ ...licForm, documentReference: e.target.value })} />
          <Input label={t('Notes')} value={licForm.notes} onChange={(e) => setLicForm({ ...licForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={tenderOpen}
        onClose={() => setTenderOpen(false)}
        title={t('New GeM tender')}
        footer={
          <>
            <Button variant="outline" onClick={() => setTenderOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === 'tender'} onClick={() => void createTender()}>
              {t('Save tender')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          <Input label={t('Tender number')} value={tenderForm.tenderNumber} onChange={(e) => setTenderForm({ ...tenderForm, tenderNumber: e.target.value })} />
          <Input label={t('Title')} value={tenderForm.title} onChange={(e) => setTenderForm({ ...tenderForm, title: e.target.value })} />
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label={t('Department')} value={tenderForm.department} onChange={(e) => setTenderForm({ ...tenderForm, department: e.target.value })} />
            </div>
            <div style={{ flex: 1 }}>
              <Input label={t('Item category')} value={tenderForm.itemCategory} onChange={(e) => setTenderForm({ ...tenderForm, itemCategory: e.target.value })} />
            </div>
          </Stack>
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input
                label={t('Estimated value (INR)')}
                type="number"
                value={tenderForm.estimatedValueInr}
                onChange={(e) => setTenderForm({ ...tenderForm, estimatedValueInr: e.target.value })}
              />
            </div>
            <div style={{ flex: 1 }}>
              <Input
                label={t('Closing at')}
                type="datetime-local"
                value={tenderForm.closingAt}
                onChange={(e) => setTenderForm({ ...tenderForm, closingAt: e.target.value })}
              />
            </div>
          </Stack>
          <Input label={t('Notes')} value={tenderForm.notes} onChange={(e) => setTenderForm({ ...tenderForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={bidTender !== null}
        onClose={() => setBidTender(null)}
        title={t('Add bid')}
        footer={
          <>
            <Button variant="outline" onClick={() => setBidTender(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === `bid-${bidTender?.id}`} onClick={() => void addBid()}>
              {t('Save bid')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          <Input label={t('Vendor name')} value={bidForm.vendorName} onChange={(e) => setBidForm({ ...bidForm, vendorName: e.target.value })} />
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label={t('Bid amount (INR)')} type="number" value={bidForm.bidAmountInr} onChange={(e) => setBidForm({ ...bidForm, bidAmountInr: e.target.value })} />
            </div>
            <div style={{ flex: 1 }}>
              <Input label="GSTIN" value={bidForm.gstin} onChange={(e) => setBidForm({ ...bidForm, gstin: e.target.value })} />
            </div>
          </Stack>
          <Input label={t('Drug licence number')} value={bidForm.drugLicenceNumber} onChange={(e) => setBidForm({ ...bidForm, drugLicenceNumber: e.target.value })} />
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label={t('Technical score')} type="number" value={bidForm.technicalScore} onChange={(e) => setBidForm({ ...bidForm, technicalScore: e.target.value })} />
            </div>
            <div style={{ flex: 1 }}>
              <Select label={t('Bid status')} value={bidForm.status} onChange={(e) => setBidForm({ ...bidForm, status: e.target.value })}>
                {BID_STATUSES.map((status) => (
                  <option key={status} value={status}>
                    {label(status)}
                  </option>
                ))}
              </Select>
            </div>
          </Stack>
        </Stack>
      </Modal>

      <Modal
        open={coldOpen}
        onClose={() => setColdOpen(false)}
        title={t('New cold-chain excursion')}
        footer={
          <>
            <Button variant="outline" onClick={() => setColdOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === 'cold'} onClick={() => void createExcursion()}>
              {t('Save excursion')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label={t('Location code')} value={coldForm.locationCode} onChange={(e) => setColdForm({ ...coldForm, locationCode: e.target.value })} />
            </div>
            <div style={{ flex: 1 }}>
              <Input label={t('Equipment name')} value={coldForm.equipmentName} onChange={(e) => setColdForm({ ...coldForm, equipmentName: e.target.value })} />
            </div>
          </Stack>
          <Input label={t('Item name')} value={coldForm.itemName} onChange={(e) => setColdForm({ ...coldForm, itemName: e.target.value })} />
          <Input label={t('Batch number')} value={coldForm.batchNumber} onChange={(e) => setColdForm({ ...coldForm, batchNumber: e.target.value })} />
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label={t('Min temp (C)')} type="number" value={coldForm.minTempC} onChange={(e) => setColdForm({ ...coldForm, minTempC: e.target.value })} />
            </div>
            <div style={{ flex: 1 }}>
              <Input label={t('Max temp (C)')} type="number" value={coldForm.maxTempC} onChange={(e) => setColdForm({ ...coldForm, maxTempC: e.target.value })} />
            </div>
            <div style={{ flex: 1 }}>
              <Input label={t('Observed temp (C)')} type="number" value={coldForm.observedTempC} onChange={(e) => setColdForm({ ...coldForm, observedTempC: e.target.value })} />
            </div>
          </Stack>
          <Input label={t('Notes')} value={coldForm.notes} onChange={(e) => setColdForm({ ...coldForm, notes: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={closeExcursion !== null}
        onClose={() => setCloseExcursion(null)}
        title={t('Close cold-chain excursion')}
        footer={
          <>
            <Button variant="outline" onClick={() => setCloseExcursion(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === `cold-${closeExcursion?.id}`} onClick={() => void closeCold()}>
              {t('Save action')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          <Input label={t('Action taken')} value={closeAction} onChange={(e) => setCloseAction(e.target.value)} />
        </Stack>
      </Modal>

      <Modal
        open={implantOpen}
        onClose={() => setImplantOpen(false)}
        title={t('New consignment implant')}
        footer={
          <>
            <Button variant="outline" onClick={() => setImplantOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === 'implant'} onClick={() => void createImplant()}>
              {t('Save implant')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          <Input label={t('Vendor name')} value={implantForm.vendorName} onChange={(e) => setImplantForm({ ...implantForm, vendorName: e.target.value })} />
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label={t('Item code')} value={implantForm.itemCode} onChange={(e) => setImplantForm({ ...implantForm, itemCode: e.target.value })} />
            </div>
            <div style={{ flex: 2 }}>
              <Input label={t('Item name')} value={implantForm.itemName} onChange={(e) => setImplantForm({ ...implantForm, itemName: e.target.value })} />
            </div>
          </Stack>
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label={t('Batch number')} value={implantForm.batchNumber} onChange={(e) => setImplantForm({ ...implantForm, batchNumber: e.target.value })} />
            </div>
            <div style={{ flex: 1 }}>
              <Input label={t('Serial number')} value={implantForm.serialNumber} onChange={(e) => setImplantForm({ ...implantForm, serialNumber: e.target.value })} />
            </div>
          </Stack>
          <Stack direction="row" gap={8}>
            <div style={{ flex: 1 }}>
              <Input label={t('Unit price (INR)')} type="number" value={implantForm.unitPriceInr} onChange={(e) => setImplantForm({ ...implantForm, unitPriceInr: e.target.value })} />
            </div>
            <div style={{ flex: 1 }}>
              <Input label={t('GST rate')} type="number" value={implantForm.gstRate} onChange={(e) => setImplantForm({ ...implantForm, gstRate: e.target.value })} />
            </div>
          </Stack>
        </Stack>
      </Modal>

      <Modal
        open={issueImplant !== null}
        onClose={() => setIssueImplant(null)}
        title={t('Issue implant')}
        footer={
          <>
            <Button variant="outline" onClick={() => setIssueImplant(null)}>
              {t('Cancel')}
            </Button>
            <Button loading={busy === `implant-${issueImplant?.id}`} onClick={() => void submitIssue()}>
              {t('Save issue')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          <Input label={t('Patient ID')} value={issueForm.patientId} onChange={(e) => setIssueForm({ ...issueForm, patientId: e.target.value })} />
          <Input label={t('Encounter ID')} value={issueForm.encounterId} onChange={(e) => setIssueForm({ ...issueForm, encounterId: e.target.value })} />
        </Stack>
      </Modal>
    </div>
  );
}
