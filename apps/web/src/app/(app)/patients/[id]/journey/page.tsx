'use client';

import { useCallback, useEffect, useState } from 'react';
import { useParams } from 'next/navigation';
import { Badge, ContentPanel, PageHeader, Stack, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '../../../../../lib/use-api';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';

interface TimelineEntry {
  at: string;
  flow: string;
  type: string;
  title: string;
  detail?: string | null;
  status?: string | null;
}

const FLOW_TONE: Record<string, 'success' | 'information' | 'warning' | 'critical' | 'neutral'> = {
  OPD: 'information',
  ED: 'critical',
  IPD: 'success',
  LAB: 'warning',
  RADIOLOGY: 'warning',
  PHARMACY: 'neutral',
};

/**
 * The unified journey: every flow for one patient on one screen, newest first, refreshed by the
 * same realtime events the boards use.
 */
export default function PatientJourneyPage() {
  const params = useParams<{ id: string }>();
  const patientId = params?.id ?? '';
  const { apiFetch, isReady } = useApi();
  const [entries, setEntries] = useState<TimelineEntry[]>([]);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!isReady || !patientId) return;
    try {
      const data = await apiFetch<TimelineEntry[]>(`/patients/${patientId}/timeline`);
      setEntries(Array.isArray(data) ? data : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load the journey');
    }
  }, [apiFetch, isReady, patientId]);

  useEffect(() => {
    void load();
  }, [load]);

  useRealtimeRefresh(
    ['patient', 'encounter', 'emergency', 'admission', 'lab', 'radiology', 'queue', 'prescription'],
    load,
  );

  return (
    <div style={{ padding: 24 }}>
      <PageHeader title={t('Patient journey')} description={t('Registration, emergency, consultation, admission, diagnostics and pharmacy — one timeline.')} />
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {entries.length === 0 ? (
        <ContentPanel>
          <div style={{ color: 'var(--sq-fg-muted)' }}>No activity yet for this patient.</div>
        </ContentPanel>
      ) : (
        <ContentPanel>
          <Stack direction="column" gap={10}>
            {entries.map((entry) => (
              <div
                key={`${entry.type}-${entry.at}-${entry.title}`}
                style={{ display: 'flex', gap: 12, alignItems: 'flex-start' }}
              >
                <div style={{ width: 150, fontSize: 12, color: 'var(--sq-fg-muted)' }}>
                  {new Date(entry.at).toLocaleString()}
                </div>
                <Badge variant={FLOW_TONE[entry.flow] ?? 'neutral'}>{entry.flow}</Badge>
                <div style={{ flex: 1 }}>
                  <div style={{ fontSize: 14, fontWeight: 600 }}>{entry.title}</div>
                  {entry.detail ? (
                    <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{entry.detail}</div>
                  ) : null}
                </div>
                {entry.status ? <Badge variant="neutral">{entry.status}</Badge> : null}
              </div>
            ))}
          </Stack>
        </ContentPanel>
      )}
    </div>
  );
}
