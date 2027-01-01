'use client';

import { useCallback, useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import {
  Badge,
  Button,
  Checkbox,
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
import { useApi } from '../../../lib/use-api';
import {
  buildRegistrationPayload,
  PREFERRED_LANGUAGES,
  registrationRequired,
  type RegistrationForm,
} from './register-payload';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { Can } from '@/components/can';
import { PageSkeleton } from '@/components/ux/page-skeleton';
import { PatientCardModal } from './PatientCardModal';
import { formatGender } from './patient-display';

interface PatientSummary {
  id: string;
  mrn: string;
  firstName: string;
  lastName: string;
  dateOfBirth: string;
  gender: string;
  phone?: string | null;
  email?: string | null;
  isUnknown?: boolean;
}

interface DuplicateMatch {
  patientId: string;
  mrn: string;
  name: string;
  score: number;
  matchedOn: string;
}

interface RegisterResponse {
  patient: PatientSummary;
  matches: DuplicateMatch[];
}

const emptyForm: RegistrationForm = {
  firstName: '',
  lastName: '',
  dateOfBirth: '',
  ageYears: '',
  fatherName: '',
  spouseName: '',
  gender: '',
  phone: '',
  email: '',
  nationality: '',
  city: '',
  state: '',
  preferredLanguage: 'en',
  aadhaar: '',
  pmjayId: '',
  emergencyContactName: '',
  emergencyContactPhone: '',
  caregiverName: '',
  caregiverPhone: '',
};

export default function PatientsPage() {
  const router = useRouter();
  const { apiFetch, isReady } = useApi();
  const [patients, setPatients] = useState<PatientSummary[]>([]);
  const [query, setQuery] = useState('');
  const [registerOpen, setRegisterOpen] = useState(false);
  const [form, setForm] = useState(emptyForm);
  const [unknownPatient, setUnknownPatient] = useState(false);
  const [idType, setIdType] = useState('ABHA');
  const [idValue, setIdValue] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [matches, setMatches] = useState<DuplicateMatch[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState(0);
  const [cardPatientId, setCardPatientId] = useState<string | null>(null);

  const loadPatients = useCallback(
    async (search: string, nextPage = 0) => {
      setLoading(true);
      try {
        const data = await apiFetch<PatientSummary[]>(
          `/patients?query=${encodeURIComponent(search)}&page=${nextPage}&size=20`,
        );
        setPatients(data ?? []);
        setPage(nextPage);
        setError(null);
      } catch (e) {
        setError(e instanceof Error ? e.message : 'Failed to load patients');
      } finally {
        setLoading(false);
      }
    },
    [apiFetch],
  );

  useEffect(() => {
    if (isReady) void loadPatients('');
  }, [isReady, loadPatients]);

  // Realtime: a registration or admission anywhere repaints the registry.
  useRealtimeRefresh(['patient', 'admission', 'encounter'], () => void loadPatients(''));

  function updateForm(key: keyof RegistrationForm, value: string) {
    setForm((prev) => ({ ...prev, [key]: value }));
  }

  const requiredPresent = registrationRequired(form, unknownPatient);

  async function registerPatient() {
    if (!requiredPresent || submitting) return;
    setSubmitting(true);
    setError(null);
    setNotice(null);
    try {
      const data = await apiFetch<RegisterResponse>('/patients', {
        method: 'POST',
        body: JSON.stringify(buildRegistrationPayload(form, unknownPatient, idType, idValue)),
      });
      const found = data.matches ?? [];
      setMatches(found);
      // V164: the patient is created - close the form and show the list; matches are informational.
      const mrn = data.patient?.mrn ?? '';
      setNotice(
        found.length === 0
          ? `Patient registered${mrn ? ` (${mrn})` : ''}`
          : `Patient registered${mrn ? ` (${mrn})` : ''} - ${found.length} possible duplicate(s) flagged for EMPI review`,
      );
      setRegisterOpen(false);
      setForm(emptyForm);
      setUnknownPatient(false);
      setIdValue('');
      await loadPatients('', 0);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to register patient');
    } finally {
      setSubmitting(false);
    }
  }

  if (loading && patients.length === 0) {
    return (
      <div style={{ padding: 24 }}>
        <PageSkeleton />
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Patients')}
        description="Search the patient registry and register new patients."
        actions={
        <Can anyOf="patient:write:patient">
          <Button
            onClick={() => {
              setMatches([]);
              setError(null);
              setRegisterOpen(true);
            }}
          >
            {t('Register patient')}
          </Button>
        </Can>
      }
      />

      {error ? (
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginBottom: 8 }}>
          <StatusIndicator tone="critical" label={error} />
          <Button size="sm" variant="outline" onClick={() => void loadPatients(query, page)}>
            {t('Retry')}
          </Button>
        </div>
      ) : null}
      {notice ? <StatusIndicator tone={notice.includes('duplicate') ? 'warning' : 'success'} label={notice} /> : null}

      <Stack gap={16}>
        <Stack direction="row" gap={8}>
          <div style={{ flex: 1, maxWidth: 480 }}>
            <Input
              placeholder="Search patients"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
          </div>
          <Button loading={loading} onClick={() => void loadPatients(query)}>{t('Search')}</Button>
        </Stack>

        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('MRN')}</TableHead>
                <TableHead>{t('Name')}</TableHead>
                <TableHead>Date of Birth</TableHead>
                <TableHead>{t('Gender')}</TableHead>
                <TableHead>{t('Phone')}</TableHead>
                <TableHead>{t('Actions')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {patients.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>{t('No patients found.')}</TableCell>
                </TableRow>
              ) : (
                patients.map((patient) => (
                  <TableRow key={patient.id}>
                    <TableCell>{patient.mrn}</TableCell>
                    <TableCell>
                      <Stack direction="row" gap={8} align="center" wrap>
                        <span>
                          {patient.firstName} {patient.lastName}
                        </span>
                        {patient.isUnknown ? <Badge variant="warning">{t('Unknown')}</Badge> : null}
                      </Stack>
                    </TableCell>
                    <TableCell>{patient.dateOfBirth}</TableCell>
                    <TableCell>{formatGender(patient.gender)}</TableCell>
                    <TableCell>{patient.phone ?? '-'}</TableCell>
                    <TableCell>
                      <Stack direction="row" gap={6}>
                        <Button variant="outline" size="sm" onClick={() => router.push(`/patients/${patient.id}`)}>
                          {t('Open')}
                        </Button>
                        <Can anyOf="patient:print:card">
                          <Button variant="ghost" size="sm" onClick={() => setCardPatientId(patient.id)}>
                            Card
                          </Button>
                        </Can>
                      </Stack>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
          {/* V164: the registry is paged; 20 per page, so older patients stay reachable. */}
          <Stack direction="row" gap={8} align="center" style={{ marginTop: 12 }}>
            <Button
              variant="outline"
              size="sm"
              disabled={page === 0}
              onClick={() => void loadPatients(query, Math.max(0, page - 1))}
            >
              {t('Previous')}
            </Button>
            <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>Page {page + 1}</span>
            <Button
              variant="outline"
              size="sm"
              disabled={patients.length < 20}
              onClick={() => void loadPatients(query, page + 1)}
            >
              {t('Next')}
            </Button>
          </Stack>
        </ContentPanel>
      </Stack>

      <Modal
        open={registerOpen}
        onClose={() => setRegisterOpen(false)}
        title={t('Register patient')}
        description="Create a new patient record. Required fields are marked."
        footer={
          <>
            <Button variant="outline" onClick={() => setRegisterOpen(false)}>
              {t('Cancel')}
            </Button>
            <Button onClick={() => void registerPatient()} loading={submitting} disabled={!requiredPresent}>
              {t('Register')}
            </Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Checkbox
            checked={unknownPatient}
            onCheckedChange={setUnknownPatient}
            label="Unknown patient — register a temporary record (identity to be captured later)"
          />
          {!unknownPatient ? (
            <>
              <Stack direction="row" gap={12}>
                <Input
                  label="First name"
                  required
                  value={form.firstName}
                  onChange={(e) => updateForm('firstName', e.target.value)}
                />
                <Input
                  label="Last name"
                  required
                  value={form.lastName}
                  onChange={(e) => updateForm('lastName', e.target.value)}
                />
              </Stack>
              <Stack direction="row" gap={12}>
                <Input
                  label="Date of birth"
                  type="date"
                  value={form.dateOfBirth}
                  onChange={(e) => updateForm('dateOfBirth', e.target.value)}
                  hint="Leave blank if only the age is known"
                />
                <Input
                  label="Age (years)"
                  type="number"
                  value={form.ageYears}
                  onChange={(e) => updateForm('ageYears', e.target.value)}
                  hint="Used when the date of birth is unknown"
                />
                <Select
                  label={t('Gender')}
                  required
                  value={form.gender}
                  onChange={(e) => updateForm('gender', e.target.value)}
                >
                  <option value="" disabled>
                    Select gender
                  </option>
                  <option value="female">female</option>
                  <option value="male">male</option>
                  <option value="other">other</option>
                </Select>
              </Stack>
              <Stack direction="row" gap={12}>
                <Input
                  label="Father's name"
                  value={form.fatherName}
                  onChange={(e) => updateForm('fatherName', e.target.value)}
                />
                <Input
                  label="Spouse's name"
                  value={form.spouseName}
                  onChange={(e) => updateForm('spouseName', e.target.value)}
                />
              </Stack>
            </>
          ) : null}
          <Stack direction="row" gap={12}>
            <Input label={t('Phone')} value={form.phone} onChange={(e) => updateForm('phone', e.target.value)} />
            <Select
              label="Preferred language"
              value={form.preferredLanguage}
              onChange={(e) => updateForm('preferredLanguage', e.target.value)}
            >
              {PREFERRED_LANGUAGES.map((language) => (
                <option key={language.code} value={language.code}>
                  {language.label}
                </option>
              ))}
            </Select>
          </Stack>
          <Stack direction="row" gap={12}>
            <Select
              label="ABHA type"
              value={idType}
              onChange={(e) => {
                setIdType(e.target.value);
                setIdValue('');
              }}
            >
              <option value="ABHA">ABHA number (14 digits)</option>
              <option value="ABHA_ADDRESS">{t('ABHA address')}</option>
            </Select>
            <Input
              label={idType === 'ABHA' ? 'ABHA number' : 'ABHA address'}
              value={idValue}
              onChange={(e) => setIdValue(e.target.value)}
            />
          </Stack>
          <Stack direction="row" gap={12}>
            <Input
              label="Aadhaar number"
              value={form.aadhaar}
              onChange={(e) => updateForm('aadhaar', e.target.value)}
              hint="Spaces are ignored; stored as an AADHAAR identifier"
            />
            <Input
              label="PM-JAY / Ayushman beneficiary ID"
              value={form.pmjayId}
              onChange={(e) => updateForm('pmjayId', e.target.value)}
            />
          </Stack>
          <Stack direction="row" gap={12}>
            <Input label={t('Email')} value={form.email} onChange={(e) => updateForm('email', e.target.value)} />
            <Input
              label="Nationality"
              value={form.nationality}
              onChange={(e) => updateForm('nationality', e.target.value)}
            />
          </Stack>
          <Stack direction="row" gap={12}>
            <Input label={t('City')} value={form.city} onChange={(e) => updateForm('city', e.target.value)} />
            <Input label="State" value={form.state} onChange={(e) => updateForm('state', e.target.value)} />
          </Stack>
          <Stack direction="row" gap={12}>
            <Input
              label="Emergency contact name"
              value={form.emergencyContactName}
              onChange={(e) => updateForm('emergencyContactName', e.target.value)}
            />
            <Input
              label="Emergency contact phone"
              value={form.emergencyContactPhone}
              onChange={(e) => updateForm('emergencyContactPhone', e.target.value)}
            />
          </Stack>
          <Stack direction="row" gap={12}>
            <Input
              label="Caregiver name"
              value={form.caregiverName}
              onChange={(e) => updateForm('caregiverName', e.target.value)}
            />
            <Input
              label="Caregiver phone"
              value={form.caregiverPhone}
              onChange={(e) => updateForm('caregiverPhone', e.target.value)}
            />
          </Stack>
          {matches.length > 0 ? (
            <Stack gap={8}>
              <StatusIndicator
                tone="critical"
                label={`${matches.length} possible duplicate(s) detected — review separately.`}
              />
              {matches.map((match) => (
                <div key={match.patientId} style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                  {match.name} ({match.mrn}) — score {match.score} on {match.matchedOn}
                </div>
              ))}
            </Stack>
          ) : null}
        </Stack>
      </Modal>

      <PatientCardModal apiFetch={apiFetch} patientId={cardPatientId} onClose={() => setCardPatientId(null)} />
    </div>
  );
}