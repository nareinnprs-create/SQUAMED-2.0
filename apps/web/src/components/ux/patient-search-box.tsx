'use client';

import { useState } from 'react';
import { Badge, Button, ContentPanel, Input, Select, t } from '@squamed/ui';

export interface PatientSearchResult {
  id: string;
  mrn?: string | null;
  displayName?: string | null;
  firstName?: string | null;
  lastName?: string | null;
  phone?: string | null;
  abhaAddress?: string | null;
  gender?: string | null;
  ageYears?: number | null;
}

interface PatientRow {
  id?: string | null;
  mrn?: string | null;
  firstName?: string | null;
  lastName?: string | null;
  preferredName?: string | null;
  displayName?: string | null;
  phone?: string | null;
  abhaAddress?: string | null;
  gender?: string | null;
  ageYears?: number | null;
}

const QUERY_TYPES = ['PHONE', 'ABHA', 'NAME', 'MRN'] as const;
export type PatientQueryType = (typeof QUERY_TYPES)[number];

function toResult(row: PatientRow): PatientSearchResult | null {
  const id = row.id ? String(row.id) : '';
  if (!id) return null;
  const name =
    row.displayName ||
    row.preferredName ||
    [row.firstName, row.lastName].filter(Boolean).join(' ') ||
    row.mrn ||
    'Unnamed patient';
  return {
    id,
    mrn: row.mrn ?? null,
    displayName: name,
    phone: row.phone ?? null,
    abhaAddress: row.abhaAddress ?? null,
    gender: row.gender ?? null,
    ageYears: row.ageYears ?? null,
  };
}

export function PatientSearchBox({
  apiFetch,
  onSelect,
  onRegisterNew,
  onSearchLogged,
}: {
  apiFetch: <T>(p: string, o?: RequestInit) => Promise<T>;
  onSelect?: (patient: PatientSearchResult) => void;
  onRegisterNew?: (query: string) => void;
  onSearchLogged?: (entry: { queryText: string; queryType: PatientQueryType; resultCount: number }) => void;
}) {
  const [queryType, setQueryType] = useState<PatientQueryType>('PHONE');
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<PatientSearchResult[] | null>(null);
  const [searching, setSearching] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function search() {
    const term = query.trim();
    if (!term || searching) return;
    setSearching(true);
    setError(null);
    try {
      const data = await apiFetch<PatientRow[]>(`/patients?query=${encodeURIComponent(term)}&size=8`);
      const mapped = (Array.isArray(data) ? data : [])
        .map((row) => toResult(row))
        .filter((row): row is PatientSearchResult => row !== null);
      setResults(mapped);
      onSearchLogged?.({ queryText: term, queryType, resultCount: mapped.length });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Patient search failed');
      setResults([]);
    } finally {
      setSearching(false);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 10 }}>
      <div style={{ display: 'grid', gridTemplateColumns: '160px 1fr auto', gap: 10, alignItems: 'end' }}>
        <Select label="Search by" value={queryType} onChange={(e) => setQueryType(e.target.value as PatientQueryType)}>
          {QUERY_TYPES.map((type) => (
            <option key={type} value={type}>
              {type}
            </option>
          ))}
        </Select>
        <Input
          label="Patient search"
          value={query}
          placeholder="Phone, ABHA, name or MRN"
          onChange={(e) => setQuery(e.target.value)}
        />
        <Button disabled={searching || !query.trim()} onClick={() => void search()}>
          {searching ? t('Searching...') : t('Search')}
        </Button>
      </div>

      {error ? <div style={{ color: 'var(--sq-fg-critical)', fontSize: 13 }}>{error}</div> : null}

      {results !== null ? (
        results.length === 0 ? (
          <ContentPanel>
            <span>{t('No matching patients.')}</span>
          </ContentPanel>
        ) : (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 10 }}>
            {results.map((patient) => (
              <ContentPanel key={patient.id}>
                <div style={{ display: 'grid', gap: 4 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                    <strong>{patient.displayName}</strong>
                    {patient.mrn ? <Badge variant="neutral">{patient.mrn}</Badge> : null}
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
                    {[patient.phone, patient.abhaAddress, patient.gender, patient.ageYears != null ? `${patient.ageYears}y` : null]
                      .filter(Boolean)
                      .join(' | ') || 'No contact details'}
                  </div>
                  {onSelect ? (
                    <div>
                      <Button size="sm" onClick={() => onSelect(patient)}>
                        {t('Select patient')}
                      </Button>
                    </div>
                  ) : null}
                </div>
              </ContentPanel>
            ))}
          </div>
        )
      ) : null}

      {onRegisterNew ? (
        <div>
          <Button size="sm" variant="outline" onClick={() => onRegisterNew(query.trim())}>
            {t('Register new patient')}
          </Button>
        </div>
      ) : null}
    </div>
  );
}
