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
  Textarea,
  t,
} from '@squamed/ui';
import type { BadgeVariant } from '@squamed/ui';
import { Can } from '@/components/can';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;
type TabKey = 'camps' | 'screenings' | 'homecare' | 'partners' | 'referrals';

interface Summary {
  plannedCamps: number;
  ongoingCamps: number;
  screeningsTotal: number;
  highRiskReferred: number;
  homeVisitsScheduled: number;
  activePartners: number;
  openReferrals: number;
}

interface Camp {
  id: string;
  campCode: string;
  title: string;
  campType: string;
  location: string | null;
  villageOrWard: string | null;
  plannedDate: string | null;
  status: string;
  expectedBeneficiaries: number | null;
  actualBeneficiaries: number | null;
  notes: string | null;
}

interface Screening {
  id: string;
  campId: string | null;
  patientId: string | null;
  name: string;
  age: number | null;
  gender: string | null;
  phone: string | null;
  screeningType: string;
  findings: string | null;
  riskLevel: string;
  referred: boolean;
  referralId: string | null;
  screenedAt: string;
  notes: string | null;
}

interface HomeVisit {
  id: string;
  patientId: string;
  visitDate: string;
  careType: string;
  caregiverName: string | null;
  vitals: unknown;
  servicesProvided: string | null;
  status: string;
  notes: string | null;
}

interface Partner {
  id: string;
  name: string;
  partnerType: string;
  contactPerson: string | null;
  phone: string | null;
  address: string | null;
  city: string | null;
  status: string;
  notes: string | null;
}

interface Referral {
  id: string;
  patientId: string;
  partnerId: string | null;
  direction: string;
  reason: string | null;
  status: string;
  referredAt: string;
  acceptedAt: string | null;
  completedAt: string | null;
  notes: string | null;
}

interface PatientSummary {
  id: string;
  firstName: string | null;
  lastName: string | null;
  mrn: string | null;
}

const TABS: { key: TabKey; label: string }[] = [
  { key: 'camps', label: 'Camps' },
  { key: 'screenings', label: 'Screenings' },
  { key: 'homecare', label: 'Home care' },
  { key: 'partners', label: 'Referral partners' },
  { key: 'referrals', label: 'Referral tracking' },
];

const WRITE_PERM = 'communityops:write:case';
const PARTNER_PERM = 'communityops:manage:partner';

const num = (value: string) => (value.trim() ? Number(value) : undefined);

const fullName = (p: PatientSummary | null | undefined) =>
  p ? [p.firstName, p.lastName].filter(Boolean).join(' ') || p.mrn || p.id : '';

function statusTone(status: string): BadgeVariant {
  if (['COMPLETED', 'ACTIVE', 'ACCEPTED'].includes(status)) return 'success';
  if (['CANCELLED', 'INACTIVE', 'HIGH'].includes(status)) return 'critical';
  if (['ONGOING', 'MEDIUM', 'SENT'].includes(status)) return 'warning';
  return 'information';
}

const emptyCamp = {
  title: '',
  campType: 'SCREENING',
  location: '',
  villageOrWard: '',
  plannedDate: '',
  expectedBeneficiaries: '',
  notes: '',
};

const emptyScreening = {
  campId: '',
  name: '',
  age: '',
  gender: '',
  phone: '',
  screeningType: 'BP',
  riskLevel: 'LOW',
  referred: false,
  findings: '',
  notes: '',
};

const emptyHomeVisit = {
  patientId: '',
  visitDate: '',
  careType: 'NURSING',
  caregiverName: '',
  servicesProvided: '',
  notes: '',
};

const emptyPartner = {
  name: '',
  partnerType: 'CLINIC',
  contactPerson: '',
  phone: '',
  address: '',
  city: '',
  notes: '',
};

const emptyReferral = {
  patientId: '',
  partnerId: '',
  direction: 'OUTBOUND',
  reason: '',
  notes: '',
};

/**
 * India Community & Outreach / Referral Network (IND-22): outreach camps, community screenings,
 * home care visits, referral partners and referral tracking.
 */
export function CommunityOpsWorkspace({ apiFetch }: { apiFetch: ApiFetch }) {
  const [tab, setTab] = useState<TabKey>('camps');
  const [summary, setSummary] = useState<Summary | null>(null);
  const [camps, setCamps] = useState<Camp[]>([]);
  const [screenings, setScreenings] = useState<Screening[]>([]);
  const [homeVisits, setHomeVisits] = useState<HomeVisit[]>([]);
  const [partners, setPartners] = useState<Partner[]>([]);
  const [referrals, setReferrals] = useState<Referral[]>([]);
  const [names, setNames] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [campForm, setCampForm] = useState(emptyCamp);
  const [screeningForm, setScreeningForm] = useState(emptyScreening);
  const [homeVisitForm, setHomeVisitForm] = useState(emptyHomeVisit);
  const [partnerForm, setPartnerForm] = useState(emptyPartner);
  const [referralForm, setReferralForm] = useState(emptyReferral);

  const load = useCallback(async () => {
    try {
      const [summaryView, campList, screeningList, visitList, partnerList, referralList] = await Promise.all([
        apiFetch<Summary>('/community-ops/summary').catch(() => null),
        apiFetch<Camp[]>('/community-ops/camps').catch(() => [] as Camp[]),
        apiFetch<Screening[]>('/community-ops/screenings').catch(() => [] as Screening[]),
        apiFetch<HomeVisit[]>('/community-ops/home-visits').catch(() => [] as HomeVisit[]),
        apiFetch<Partner[]>('/community-ops/partners').catch(() => [] as Partner[]),
        apiFetch<Referral[]>('/community-ops/referrals').catch(() => [] as Referral[]),
      ]);
      setSummary(summaryView ?? null);
      setCamps(campList ?? []);
      setScreenings(screeningList ?? []);
      setHomeVisits(visitList ?? []);
      setPartners(partnerList ?? []);
      setReferrals(referralList ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load community operations data');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
    const timer = setInterval(() => void load(), 15000);
    return () => clearInterval(timer);
  }, [load]);

  useRealtimeRefresh(['communityops'], load);

  useEffect(() => {
    const ids = [
      ...new Set([
        ...homeVisits.map((r) => r.patientId),
        ...referrals.map((r) => r.patientId),
        ...screenings.map((r) => r.patientId).filter((id): id is string => Boolean(id)),
      ]),
    ].filter((id) => id && names[id] === undefined);
    if (ids.length === 0) return;
    let cancelled = false;
    void Promise.all(
      ids.slice(0, 25).map((id) =>
        apiFetch<PatientSummary>(`/patients/${id}`)
          .then((p) => [id, fullName(p) || id.slice(0, 8)] as const)
          .catch(() => [id, id.slice(0, 8)] as const),
      ),
    ).then((pairs) => {
      if (!cancelled) setNames((current) => ({ ...current, ...Object.fromEntries(pairs) }));
    });
    return () => {
      cancelled = true;
    };
  }, [apiFetch, homeVisits, referrals, screenings, names]);

  const patientLabel = (patientId: string | null) => (patientId ? names[patientId] ?? patientId.slice(0, 8) : '-');
  const campLabel = (campId: string | null) => {
    if (!campId) return '-';
    const camp = camps.find((c) => c.id === campId);
    return camp ? `${camp.campCode} · ${camp.title}` : campId.slice(0, 8);
  };
  const partnerLabel = (partnerId: string | null) => {
    if (!partnerId) return '-';
    return partners.find((p) => p.id === partnerId)?.name ?? partnerId.slice(0, 8);
  };

  async function saveCamp() {
    if (!campForm.title.trim()) return setError('Camp title is required.');
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/community-ops/camps', {
        method: 'POST',
        body: JSON.stringify({
          title: campForm.title.trim(),
          campType: campForm.campType,
          location: campForm.location.trim() || undefined,
          villageOrWard: campForm.villageOrWard.trim() || undefined,
          plannedDate: campForm.plannedDate || undefined,
          expectedBeneficiaries: num(campForm.expectedBeneficiaries),
          notes: campForm.notes.trim() || undefined,
        }),
      });
      setCampForm(emptyCamp);
      setNotice('Outreach camp planned');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to plan the outreach camp');
    } finally {
      setBusy(false);
    }
  }

  async function updateCampStatus(row: Camp, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/community-ops/camps/${row.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`Camp ${row.campCode} marked ${status}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the outreach camp');
    } finally {
      setBusy(false);
    }
  }

  async function saveScreening() {
    if (!screeningForm.name.trim()) return setError('Name is required.');
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/community-ops/screenings', {
        method: 'POST',
        body: JSON.stringify({
          campId: screeningForm.campId || undefined,
          name: screeningForm.name.trim(),
          age: num(screeningForm.age),
          gender: screeningForm.gender.trim() || undefined,
          phone: screeningForm.phone.trim() || undefined,
          screeningType: screeningForm.screeningType,
          riskLevel: screeningForm.riskLevel,
          referred: screeningForm.referred,
          findings: screeningForm.findings.trim() || undefined,
          notes: screeningForm.notes.trim() || undefined,
        }),
      });
      setScreeningForm(emptyScreening);
      setNotice('Screening record saved');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save the screening record');
    } finally {
      setBusy(false);
    }
  }

  async function saveHomeVisit() {
    if (!homeVisitForm.patientId.trim()) return setError('Patient ID is required.');
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/community-ops/home-visits', {
        method: 'POST',
        body: JSON.stringify({
          patientId: homeVisitForm.patientId.trim(),
          visitDate: homeVisitForm.visitDate || undefined,
          careType: homeVisitForm.careType,
          caregiverName: homeVisitForm.caregiverName.trim() || undefined,
          servicesProvided: homeVisitForm.servicesProvided.trim() || undefined,
          notes: homeVisitForm.notes.trim() || undefined,
        }),
      });
      setHomeVisitForm(emptyHomeVisit);
      setNotice('Home care visit scheduled');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to schedule the home care visit');
    } finally {
      setBusy(false);
    }
  }

  async function updateHomeVisitStatus(row: HomeVisit, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/community-ops/home-visits/${row.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`Home care visit marked ${status}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the home care visit');
    } finally {
      setBusy(false);
    }
  }

  async function savePartner() {
    if (!partnerForm.name.trim()) return setError('Partner name is required.');
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/community-ops/partners', {
        method: 'POST',
        body: JSON.stringify({
          name: partnerForm.name.trim(),
          partnerType: partnerForm.partnerType,
          contactPerson: partnerForm.contactPerson.trim() || undefined,
          phone: partnerForm.phone.trim() || undefined,
          address: partnerForm.address.trim() || undefined,
          city: partnerForm.city.trim() || undefined,
          notes: partnerForm.notes.trim() || undefined,
        }),
      });
      setPartnerForm(emptyPartner);
      setNotice('Referral partner added');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to add the referral partner');
    } finally {
      setBusy(false);
    }
  }

  async function updatePartnerStatus(row: Partner, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/community-ops/partners/${row.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`Partner ${row.name} marked ${status}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the referral partner');
    } finally {
      setBusy(false);
    }
  }

  async function saveReferral() {
    if (!referralForm.patientId.trim()) return setError('Patient ID is required.');
    setBusy(true);
    setError(null);
    try {
      await apiFetch('/community-ops/referrals', {
        method: 'POST',
        body: JSON.stringify({
          patientId: referralForm.patientId.trim(),
          partnerId: referralForm.partnerId || undefined,
          direction: referralForm.direction,
          reason: referralForm.reason.trim() || undefined,
          notes: referralForm.notes.trim() || undefined,
        }),
      });
      setReferralForm(emptyReferral);
      setNotice('Referral created');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create the referral');
    } finally {
      setBusy(false);
    }
  }

  async function updateReferralStatus(row: Referral, status: string) {
    setBusy(true);
    setError(null);
    try {
      await apiFetch(`/community-ops/referrals/${row.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      });
      setNotice(`Referral marked ${status}`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to update the referral');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Community & Outreach')}
        description={t('Outreach camps, community screenings, home care visits, referral partners and referral tracking.')}
        actions={
          <Button variant="outline" onClick={() => void load()}>
            {t('Refresh')}
          </Button>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}

      <Stack gap={16}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 12 }}>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Planned camps')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.plannedCamps ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Ongoing camps')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.ongoingCamps ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Screenings')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.screeningsTotal ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('High-risk referred')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.highRiskReferred ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Home visits scheduled')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.homeVisitsScheduled ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Active partners')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.activePartners ?? 0}</div>
          </ContentPanel>
          <ContentPanel>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{t('Open referrals')}</div>
            <div style={{ fontSize: 22, fontWeight: 700 }}>{summary?.openReferrals ?? 0}</div>
          </ContentPanel>
        </div>

        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {TABS.map((entry) => (
            <Button
              key={entry.key}
              size="sm"
              variant={tab === entry.key ? 'primary' : 'outline'}
              onClick={() => setTab(entry.key)}
            >
              {t(entry.label)}
            </Button>
          ))}
        </div>

        {tab === 'camps' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Plan outreach camp')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Camp title')} value={campForm.title} onChange={(e) => setCampForm({ ...campForm, title: e.target.value })} />
                  <Select label={t('Camp type')} value={campForm.campType} onChange={(e) => setCampForm({ ...campForm, campType: e.target.value })}>
                    <option value="SCREENING">SCREENING</option>
                    <option value="HEALTH_CAMP">HEALTH_CAMP</option>
                    <option value="VACCINATION">VACCINATION</option>
                    <option value="SCHOOL">SCHOOL</option>
                    <option value="EMPLOYEE">EMPLOYEE</option>
                    <option value="AWARENESS">AWARENESS</option>
                  </Select>
                  <Input label={t('Location')} value={campForm.location} onChange={(e) => setCampForm({ ...campForm, location: e.target.value })} />
                  <Input label={t('Village or ward')} value={campForm.villageOrWard} onChange={(e) => setCampForm({ ...campForm, villageOrWard: e.target.value })} />
                  <Input label={t('Planned date')} type="date" value={campForm.plannedDate} onChange={(e) => setCampForm({ ...campForm, plannedDate: e.target.value })} />
                  <Input
                    label={t('Expected beneficiaries')}
                    type="number"
                    value={campForm.expectedBeneficiaries}
                    onChange={(e) => setCampForm({ ...campForm, expectedBeneficiaries: e.target.value })}
                  />
                  <Input label={t('Notes')} value={campForm.notes} onChange={(e) => setCampForm({ ...campForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveCamp()}>
                    {t('Create camp')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Outreach camps')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Camp')}</TableHead>
                    <TableHead>{t('Type')}</TableHead>
                    <TableHead>{t('Location')}</TableHead>
                    <TableHead>{t('Planned date')}</TableHead>
                    <TableHead>{t('Beneficiaries')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {camps.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No outreach camps planned.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {camps.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>
                        <div style={{ fontWeight: 600 }}>{row.title}</div>
                        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{row.campCode}</div>
                      </TableCell>
                      <TableCell>{row.campType}</TableCell>
                      <TableCell>
                        {row.location ?? '-'}
                        {row.villageOrWard ? ` · ${row.villageOrWard}` : ''}
                      </TableCell>
                      <TableCell>{row.plannedDate ?? '-'}</TableCell>
                      <TableCell>
                        {row.actualBeneficiaries ?? '-'} / {row.expectedBeneficiaries ?? '-'}
                      </TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.status === 'PLANNED' || row.status === 'ONGOING' ? (
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {row.status === 'PLANNED' ? (
                                <Button size="sm" disabled={busy} onClick={() => void updateCampStatus(row, 'ONGOING')}>
                                  {t('Start')}
                                </Button>
                              ) : null}
                              <Button size="sm" disabled={busy} onClick={() => void updateCampStatus(row, 'COMPLETED')}>
                                {t('Complete')}
                              </Button>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateCampStatus(row, 'CANCELLED')}>
                                {t('Cancel')}
                              </Button>
                            </div>
                          </Can>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'screenings' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Record screening')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Select label={t('Camp')} value={screeningForm.campId} onChange={(e) => setScreeningForm({ ...screeningForm, campId: e.target.value })}>
                    <option value="">{t('Walk-in / no camp')}</option>
                    {camps.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.campCode} · {c.title}
                      </option>
                    ))}
                  </Select>
                  <Input label={t('Name')} value={screeningForm.name} onChange={(e) => setScreeningForm({ ...screeningForm, name: e.target.value })} />
                  <Input label={t('Age')} type="number" value={screeningForm.age} onChange={(e) => setScreeningForm({ ...screeningForm, age: e.target.value })} />
                  <Input label={t('Gender')} value={screeningForm.gender} onChange={(e) => setScreeningForm({ ...screeningForm, gender: e.target.value })} />
                  <Input label={t('Phone')} value={screeningForm.phone} onChange={(e) => setScreeningForm({ ...screeningForm, phone: e.target.value })} />
                  <Select label={t('Screening type')} value={screeningForm.screeningType} onChange={(e) => setScreeningForm({ ...screeningForm, screeningType: e.target.value })}>
                    <option value="BP">BP</option>
                    <option value="DIABETES">DIABETES</option>
                    <option value="CANCER">CANCER</option>
                    <option value="TB">TB</option>
                    <option value="EYE">EYE</option>
                    <option value="OTHER">OTHER</option>
                  </Select>
                  <Select label={t('Risk level')} value={screeningForm.riskLevel} onChange={(e) => setScreeningForm({ ...screeningForm, riskLevel: e.target.value })}>
                    <option value="LOW">LOW</option>
                    <option value="MEDIUM">MEDIUM</option>
                    <option value="HIGH">HIGH</option>
                  </Select>
                  <label style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 13 }}>
                    <input
                      type="checkbox"
                      checked={screeningForm.referred}
                      onChange={(e) => setScreeningForm({ ...screeningForm, referred: e.target.checked })}
                    />
                    {t('Referred')}
                  </label>
                  <Input label={t('Findings')} value={screeningForm.findings} onChange={(e) => setScreeningForm({ ...screeningForm, findings: e.target.value })} />
                  <Input label={t('Notes')} value={screeningForm.notes} onChange={(e) => setScreeningForm({ ...screeningForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveScreening()}>
                    {t('Save screening')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Screening records')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Screened')}</TableHead>
                    <TableHead>{t('Name')}</TableHead>
                    <TableHead>{t('Camp')}</TableHead>
                    <TableHead>{t('Type')}</TableHead>
                    <TableHead>{t('Findings')}</TableHead>
                    <TableHead>{t('Risk')}</TableHead>
                    <TableHead>{t('Referred')}</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {screenings.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No screening records.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {screenings.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{new Date(row.screenedAt).toLocaleDateString()}</TableCell>
                      <TableCell>
                        <div>{row.name}</div>
                        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                          {[row.age ? `${row.age}y` : null, row.gender, row.phone].filter(Boolean).join(' · ') || '-'}
                        </div>
                      </TableCell>
                      <TableCell>{campLabel(row.campId)}</TableCell>
                      <TableCell>{row.screeningType}</TableCell>
                      <TableCell>{row.findings ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.riskLevel)}>{row.riskLevel}</Badge>
                      </TableCell>
                      <TableCell>
                        <Badge variant={row.referred ? 'warning' : 'neutral'}>{row.referred ? t('Yes') : t('No')}</Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'homecare' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Schedule home care visit')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={homeVisitForm.patientId} onChange={(e) => setHomeVisitForm({ ...homeVisitForm, patientId: e.target.value })} />
                  <Input label={t('Visit date')} type="date" value={homeVisitForm.visitDate} onChange={(e) => setHomeVisitForm({ ...homeVisitForm, visitDate: e.target.value })} />
                  <Select label={t('Care type')} value={homeVisitForm.careType} onChange={(e) => setHomeVisitForm({ ...homeVisitForm, careType: e.target.value })}>
                    <option value="NURSING">NURSING</option>
                    <option value="PHYSIO">PHYSIO</option>
                    <option value="PALLIATIVE">PALLIATIVE</option>
                    <option value="POST_OP">POST_OP</option>
                    <option value="MATERNAL">MATERNAL</option>
                    <option value="OTHER">OTHER</option>
                  </Select>
                  <Input label={t('Caregiver name')} value={homeVisitForm.caregiverName} onChange={(e) => setHomeVisitForm({ ...homeVisitForm, caregiverName: e.target.value })} />
                  <Textarea
                    label={t('Services provided')}
                    value={homeVisitForm.servicesProvided}
                    onChange={(e) => setHomeVisitForm({ ...homeVisitForm, servicesProvided: e.target.value })}
                  />
                  <Input label={t('Notes')} value={homeVisitForm.notes} onChange={(e) => setHomeVisitForm({ ...homeVisitForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveHomeVisit()}>
                    {t('Schedule visit')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Home care visits')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Visit date')}</TableHead>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Care type')}</TableHead>
                    <TableHead>{t('Caregiver')}</TableHead>
                    <TableHead>{t('Services provided')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {homeVisits.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No home care visits.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {homeVisits.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.visitDate}</TableCell>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>{row.careType}</TableCell>
                      <TableCell>{row.caregiverName ?? '-'}</TableCell>
                      <TableCell>{row.servicesProvided ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.status === 'SCHEDULED' ? (
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              <Button size="sm" disabled={busy} onClick={() => void updateHomeVisitStatus(row, 'COMPLETED')}>
                                {t('Complete')}
                              </Button>
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateHomeVisitStatus(row, 'CANCELLED')}>
                                {t('Cancel')}
                              </Button>
                            </div>
                          </Can>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'partners' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Add referral partner')}</h2>
              <Can anyOf={PARTNER_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Partner name')} value={partnerForm.name} onChange={(e) => setPartnerForm({ ...partnerForm, name: e.target.value })} />
                  <Select label={t('Partner type')} value={partnerForm.partnerType} onChange={(e) => setPartnerForm({ ...partnerForm, partnerType: e.target.value })}>
                    <option value="HOSPITAL">HOSPITAL</option>
                    <option value="CLINIC">CLINIC</option>
                    <option value="DIAGNOSTIC">DIAGNOSTIC</option>
                    <option value="AMBULANCE">AMBULANCE</option>
                    <option value="ASHA">ASHA</option>
                    <option value="PHC">PHC</option>
                    <option value="CHC">CHC</option>
                  </Select>
                  <Input label={t('Contact person')} value={partnerForm.contactPerson} onChange={(e) => setPartnerForm({ ...partnerForm, contactPerson: e.target.value })} />
                  <Input label={t('Phone')} value={partnerForm.phone} onChange={(e) => setPartnerForm({ ...partnerForm, phone: e.target.value })} />
                  <Input label={t('Address')} value={partnerForm.address} onChange={(e) => setPartnerForm({ ...partnerForm, address: e.target.value })} />
                  <Input label={t('City')} value={partnerForm.city} onChange={(e) => setPartnerForm({ ...partnerForm, city: e.target.value })} />
                  <Input label={t('Notes')} value={partnerForm.notes} onChange={(e) => setPartnerForm({ ...partnerForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void savePartner()}>
                    {t('Add partner')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Referral partners')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Name')}</TableHead>
                    <TableHead>{t('Type')}</TableHead>
                    <TableHead>{t('Contact')}</TableHead>
                    <TableHead>{t('City')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {partners.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={6}>{t('No referral partners.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {partners.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{row.name}</TableCell>
                      <TableCell>
                        <Badge variant="information">{row.partnerType}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.contactPerson ?? '-'}
                        {row.phone ? ` · ${row.phone}` : ''}
                      </TableCell>
                      <TableCell>{row.city ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        <Can anyOf={PARTNER_PERM}>
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={busy}
                            onClick={() => void updatePartnerStatus(row, row.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE')}
                          >
                            {row.status === 'ACTIVE' ? t('Deactivate') : t('Activate')}
                          </Button>
                        </Can>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}

        {tab === 'referrals' ? (
          <>
            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Create referral')}</h2>
              <Can anyOf={WRITE_PERM}>
                <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end', flexWrap: 'wrap' }}>
                  <Input label={t('Patient ID')} value={referralForm.patientId} onChange={(e) => setReferralForm({ ...referralForm, patientId: e.target.value })} />
                  <Select label={t('Partner')} value={referralForm.partnerId} onChange={(e) => setReferralForm({ ...referralForm, partnerId: e.target.value })}>
                    <option value="">{t('No partner selected')}</option>
                    {partners.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.name} · {p.partnerType}
                      </option>
                    ))}
                  </Select>
                  <Select label={t('Direction')} value={referralForm.direction} onChange={(e) => setReferralForm({ ...referralForm, direction: e.target.value })}>
                    <option value="OUTBOUND">OUTBOUND</option>
                    <option value="INBOUND">INBOUND</option>
                  </Select>
                  <Input label={t('Reason')} value={referralForm.reason} onChange={(e) => setReferralForm({ ...referralForm, reason: e.target.value })} />
                  <Input label={t('Notes')} value={referralForm.notes} onChange={(e) => setReferralForm({ ...referralForm, notes: e.target.value })} />
                  <Button loading={busy} onClick={() => void saveReferral()}>
                    {t('Create referral')}
                  </Button>
                </div>
              </Can>
            </ContentPanel>

            <ContentPanel>
              <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>{t('Referral tracking')}</h2>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>{t('Referred')}</TableHead>
                    <TableHead>{t('Patient')}</TableHead>
                    <TableHead>{t('Partner')}</TableHead>
                    <TableHead>{t('Direction')}</TableHead>
                    <TableHead>{t('Reason')}</TableHead>
                    <TableHead>{t('Status')}</TableHead>
                    <TableHead />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {referrals.length === 0 ? (
                    <TableRow>
                      <TableCell colSpan={7}>{t('No referrals.')}</TableCell>
                    </TableRow>
                  ) : null}
                  {referrals.map((row) => (
                    <TableRow key={row.id}>
                      <TableCell>{new Date(row.referredAt).toLocaleDateString()}</TableCell>
                      <TableCell>{patientLabel(row.patientId)}</TableCell>
                      <TableCell>{partnerLabel(row.partnerId)}</TableCell>
                      <TableCell>
                        <Badge variant="information">{row.direction}</Badge>
                      </TableCell>
                      <TableCell>{row.reason ?? '-'}</TableCell>
                      <TableCell>
                        <Badge variant={statusTone(row.status)}>{row.status}</Badge>
                      </TableCell>
                      <TableCell>
                        {row.status !== 'COMPLETED' && row.status !== 'CANCELLED' ? (
                          <Can anyOf={WRITE_PERM}>
                            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                              {row.status === 'CREATED' ? (
                                <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateReferralStatus(row, 'SENT')}>
                                  {t('Mark sent')}
                                </Button>
                              ) : null}
                              {row.status === 'SENT' ? (
                                <Button size="sm" disabled={busy} onClick={() => void updateReferralStatus(row, 'ACCEPTED')}>
                                  {t('Accept')}
                                </Button>
                              ) : null}
                              {row.status === 'ACCEPTED' ? (
                                <Button size="sm" disabled={busy} onClick={() => void updateReferralStatus(row, 'COMPLETED')}>
                                  {t('Complete')}
                                </Button>
                              ) : null}
                              <Button size="sm" variant="outline" disabled={busy} onClick={() => void updateReferralStatus(row, 'CANCELLED')}>
                                {t('Cancel')}
                              </Button>
                            </div>
                          </Can>
                        ) : null}
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </ContentPanel>
          </>
        ) : null}
      </Stack>
    </div>
  );
}
