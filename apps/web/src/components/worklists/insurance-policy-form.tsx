'use client';

import { useState } from 'react';
import { Button, Input, Stack, StatusIndicator } from '@squamed/ui';
import { PatientSearchPicker, PayerPicker, type PickerOption } from '@/components/pickers';
import type { ApiFetch } from '@/components/pickers/types';
import { localDate } from '@/lib/format-inr';

/** TPA desk policy capture using patient and payer pickers. */
export function InsurancePolicyForm({ apiFetch, onDone }: { apiFetch: ApiFetch; onDone?: () => void }) {
  const [patient, setPatient] = useState<PickerOption | null>(null);
  const [payer, setPayer] = useState<PickerOption | null>(null);
  const [policyNumber, setPolicyNumber] = useState('');
  const [validFrom, setValidFrom] = useState(localDate(new Date()));
  const [validTo, setValidTo] = useState('');
  const [coverageLimit, setCoverageLimit] = useState('50000');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  async function submit() {
    if (!patient || !payer) {
      setError('Select a patient and a payer.');
      return;
    }
    if (!policyNumber.trim()) {
      setError('Enter the policy number.');
      return;
    }
    const limit = Number(coverageLimit);
    if (!Number.isFinite(limit) || limit <= 0) {
      setError('Enter a coverage limit greater than zero.');
      return;
    }
    setSubmitting(true);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/insurance/policies', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          payerId: payer.id,
          policyNumber: policyNumber.trim(),
          validFrom,
          validTo: validTo || undefined,
          coverageLimit: limit,
        }),
      });
      setNotice(`Policy ${policyNumber.trim()} captured for ${patient.label}.`);
      setPatient(null);
      setPayer(null);
      setPolicyNumber('');
      setValidTo('');
      onDone?.();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to capture the policy');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Stack gap={10}>
      <div>
        <strong style={{ fontSize: 14 }}>Capture insurance policy</strong>
        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
          Attach a patient policy to a TPA or scheme payer before pre-authorisation.
        </div>
      </div>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12 }}>
        <PatientSearchPicker apiFetch={apiFetch} value={patient} onChange={setPatient} />
        <PayerPicker apiFetch={apiFetch} value={payer} onChange={setPayer} />
      </div>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))', gap: 12 }}>
        <Input label="Policy number" value={policyNumber} onChange={(e) => setPolicyNumber(e.target.value)} />
        <Input label="Coverage limit (INR)" value={coverageLimit} onChange={(e) => setCoverageLimit(e.target.value)} inputMode="decimal" />
        <Input label="Valid from" type="date" value={validFrom} onChange={(e) => setValidFrom(e.target.value)} />
        <Input label="Valid to" type="date" value={validTo} onChange={(e) => setValidTo(e.target.value)} />
      </div>
      <div>
        <Button loading={submitting} onClick={() => void submit()}>
          Capture policy
        </Button>
      </div>
    </Stack>
  );
}
