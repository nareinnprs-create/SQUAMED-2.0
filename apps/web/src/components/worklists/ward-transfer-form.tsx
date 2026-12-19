'use client';

import { useState } from 'react';
import { Button, Input, Stack, StatusIndicator } from '@squamed/ui';
import { AdmissionPicker, BedPicker, type PickerOption } from '@/components/pickers';
import type { ApiFetch } from '@/components/pickers/types';

/** Ward transfer form using searchable admission and available-bed pickers. */
export function WardTransferForm({ apiFetch, onDone }: { apiFetch: ApiFetch; onDone?: () => void }) {
  const [admission, setAdmission] = useState<PickerOption | null>(null);
  const [bed, setBed] = useState<PickerOption | null>(null);
  const [reason, setReason] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  async function submit() {
    if (!admission || !bed) {
      setError('Select an admission and a destination bed.');
      return;
    }
    setSubmitting(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/admissions/${admission.id}/transfer`, {
        method: 'POST',
        body: JSON.stringify({ toBedId: bed.id, reason: reason.trim() || undefined }),
      });
      setNotice(`${admission.label} transferred to ${bed.label}.`);
      setAdmission(null);
      setBed(null);
      setReason('');
      onDone?.();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to transfer the patient');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Stack gap={10}>
      <div>
        <strong style={{ fontSize: 14 }}>Ward transfer</strong>
        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Move an admitted patient to an available bed.</div>
      </div>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12 }}>
        <AdmissionPicker apiFetch={apiFetch} value={admission} onChange={setAdmission} />
        <BedPicker apiFetch={apiFetch} value={bed} onChange={setBed} onlyAvailable />
      </div>
      <Input label="Transfer reason" value={reason} onChange={(e) => setReason(e.target.value)} />
      <div>
        <Button loading={submitting} onClick={() => void submit()}>
          Transfer patient
        </Button>
      </div>
    </Stack>
  );
}
