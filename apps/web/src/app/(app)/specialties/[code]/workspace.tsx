'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  ContentPanel,
  PageHeader,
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

interface ClinicPage {
  id: string;
  specialtyCode: string;
  title: string;
  description: string | null;
  sections: string | null;
  active: boolean;
  status: string;
}

interface Visit {
  id: string;
  patientId: string;
  specialtyCode: string;
  clinicCode: string | null;
  visitDate: string;
  chiefComplaint: string | null;
  assessment: string | null;
  plan: string | null;
  followUpDate: string | null;
  status: string;
}

interface Score {
  id: string;
  patientId: string;
  specialtyCode: string;
  scoreType: string;
  scoreValue: number;
  riskLevel: string | null;
  status: string;
  recordedAt: string | null;
}

interface Screening {
  id: string;
  patientId: string;
  specialtyCode: string;
  screeningType: string;
  result: string | null;
  status: string;
  screenedAt: string | null;
}

export function SpecialtyDeepLinkWorkspace({
  code,
  apiFetch,
}: {
  code: string;
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
}) {
  const specialtyCode = decodeURIComponent(code).trim().toLowerCase();
  const [pages, setPages] = useState<ClinicPage[]>([]);
  const [visits, setVisits] = useState<Visit[]>([]);
  const [scores, setScores] = useState<Score[]>([]);
  const [screenings, setScreenings] = useState<Screening[]>([]);
  const [loaded, setLoaded] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const query = encodeURIComponent(specialtyCode);
      const [pg, vi, sc, sn] = await Promise.all([
        apiFetch<ClinicPage[]>('/specialty-clinics/pages').catch(() => [] as ClinicPage[]),
        apiFetch<Visit[]>(`/specialty-clinics/visits?specialtyCode=${query}`).catch(() => [] as Visit[]),
        apiFetch<Score[]>(`/specialty-clinics/scores?specialtyCode=${query}`).catch(() => [] as Score[]),
        apiFetch<Screening[]>(`/specialty-clinics/screenings?specialtyCode=${query}`).catch(() => [] as Screening[]),
      ]);
      setPages(Array.isArray(pg) ? pg : []);
      setVisits(Array.isArray(vi) ? vi : []);
      setScores(Array.isArray(sc) ? sc : []);
      setScreenings(Array.isArray(sn) ? sn : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load specialty page');
    } finally {
      setLoaded(true);
    }
  }, [apiFetch, specialtyCode]);

  useEffect(() => {
    void load();
  }, [load]);

  const page = pages.find((entry) => entry.specialtyCode.toLowerCase() === specialtyCode);

  if (!loaded) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Specialty Clinic')} description={t('Loading...')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  if (!page) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={specialtyCode || 'Specialty'} description="Specialty clinic page" />
        <Stack gap={16}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <ContentPanel>
            <StatusIndicator
              tone="warning"
              label={`No specialty clinic page is configured for "${specialtyCode}".`}
            />
            <div style={{ marginTop: 12 }}>
              <a href="/specialty-clinics">Back to specialty clinics</a>
            </div>
          </ContentPanel>
        </Stack>
      </div>
    );
  }

  const sections = (page.sections ?? '')
    .split(/[|,]/)
    .map((section) => section.trim())
    .filter(Boolean);

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={page.title}
        description={page.description ?? 'Specialty clinic page'}
        actions={
          <a href="/specialty-clinics" style={{ fontSize: 13 }}>
            Back to specialty clinics
          </a>
        }
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}

      <Stack gap={16}>
        {sections.length > 0 ? (
          <ContentPanel>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
              {sections.map((section) => (
                <Badge key={section} variant="information">
                  {section}
                </Badge>
              ))}
            </div>
          </ContentPanel>
        ) : null}

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Visits</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Patient</TableHead>
                <TableHead>Visit date</TableHead>
                <TableHead>Clinic</TableHead>
                <TableHead>Complaint</TableHead>
                <TableHead>Assessment</TableHead>
                <TableHead>Status</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {visits.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No specialty visits recorded.</TableCell>
                </TableRow>
              ) : null}
              {visits.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{row.visitDate}</TableCell>
                  <TableCell>{row.clinicCode ?? '-'}</TableCell>
                  <TableCell>{row.chiefComplaint ?? '-'}</TableCell>
                  <TableCell>{row.assessment ?? '-'}</TableCell>
                  <TableCell>
                    <Badge variant="neutral">{row.status}</Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Scores</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Patient</TableHead>
                <TableHead>Score type</TableHead>
                <TableHead>Value</TableHead>
                <TableHead>Risk</TableHead>
                <TableHead>Recorded</TableHead>
                <TableHead>Status</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {scores.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>No specialty scores recorded.</TableCell>
                </TableRow>
              ) : null}
              {scores.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{row.scoreType}</TableCell>
                  <TableCell>{row.scoreValue}</TableCell>
                  <TableCell>{row.riskLevel ?? '-'}</TableCell>
                  <TableCell>{row.recordedAt ? row.recordedAt.slice(0, 10) : '-'}</TableCell>
                  <TableCell>
                    <Badge variant="neutral">{row.status}</Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>

        <ContentPanel>
          <h2 style={{ margin: '0 0 10px', fontSize: 16 }}>Screenings</h2>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Patient</TableHead>
                <TableHead>Screening type</TableHead>
                <TableHead>Result</TableHead>
                <TableHead>Screened</TableHead>
                <TableHead>Status</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {screenings.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={5}>No specialty screenings recorded.</TableCell>
                </TableRow>
              ) : null}
              {screenings.map((row) => (
                <TableRow key={row.id}>
                  <TableCell>{row.patientId.slice(0, 8)}</TableCell>
                  <TableCell>{row.screeningType}</TableCell>
                  <TableCell>{row.result ?? '-'}</TableCell>
                  <TableCell>{row.screenedAt ? row.screenedAt.slice(0, 10) : '-'}</TableCell>
                  <TableCell>
                    <Badge variant="neutral">{row.status}</Badge>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </ContentPanel>
      </Stack>
    </div>
  );
}
