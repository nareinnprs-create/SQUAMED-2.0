'use client';

import { useState } from 'react';
import { Button, Input, Select, Stack, StatusIndicator } from '@squamed/ui';
import { EncounterPicker, PatientSearchPicker, type PickerOption } from '@/components/pickers';
import type { ApiFetch } from '@/components/pickers/types';

/** Clinician admission request using patient and encounter pickers instead of raw UUIDs. */
export function AdmissionRequestForm({ apiFetch, onDone }: { apiFetch: ApiFetch; onDone?: () => void }) {
  const [patient, setPatient] = useState<PickerOption | null>(null);
  const [encounter, setEncounter] = useState<PickerOption | null>(null);
  const [reason, setReason] = useState('');
  const [priority, setPriority] = useState('routine');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  async function submit() {
    if (!patient) {
      setError('Select a patient first.');
      return;
    }
    if (!reason.trim()) {
      setError('Enter a reason for admission.');
      return;
    }
    setSubmitting(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/admissions/requests', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          encounterId: encounter?.id || undefined,
          reason: reason.trim(),
          priority,
        }),
      });
      setNotice(`Admission request raised for ${patient.label}.`);
      setPatient(null);
      setEncounter(null);
      setReason('');
      onDone?.();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to raise the admission request');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Stack gap={10}>
      <div>
        <strong style={{ fontSize: 14 }}>Request admission</strong>
        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
          Reception or administration completes the request by allocating a bed.
        </div>
      </div>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12 }}>
        <PatientSearchPicker apiFetch={apiFetch} value={patient} onChange={setPatient} />
        <EncounterPicker apiFetch={apiFetch} value={encounter} onChange={setEncounter} patientId={patient?.id} />
      </div>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
        <Input label="Reason for admission" value={reason} onChange={(e) => setReason(e.target.value)} />
        <Select label="Priority" value={priority} onChange={(e) => setPriority(e.target.value)}>
          <option value="routine">Routine</option>
          <option value="urgent">Urgent</option>
          <option value="emergency">Emergency</option>
        </Select>
      </div>
      <div>
        <Button loading={submitting} onClick={() => void submit()}>
          Raise admission request
        </Button>
      </div>
    </Stack>
  );
}
