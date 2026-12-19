'use client';

import { useState } from 'react';
import { Button, Checkbox, Input, Select, Stack, StatusIndicator } from '@squamed/ui';
import { DepartmentPicker, DoctorPicker, PatientSearchPicker, type PickerOption } from '@/components/pickers';
import type { ApiFetch } from '@/components/pickers/types';

interface VisitCreateResult {
  visit?: { visitNumber?: string | null };
  queueEntry?: { tokenNumber?: string | null } | null;
}

/** Front-desk quick visit registration using searchable pickers instead of raw UUIDs. */
export function QuickVisitForm({ apiFetch, onCreated }: { apiFetch: ApiFetch; onCreated?: () => void }) {
  const [patient, setPatient] = useState<PickerOption | null>(null);
  const [department, setDepartment] = useState<PickerOption | null>(null);
  const [doctor, setDoctor] = useState<PickerOption | null>(null);
  const [visitType, setVisitType] = useState('outpatient');
  const [priority, setPriority] = useState('routine');
  const [reason, setReason] = useState('');
  const [addToQueue, setAddToQueue] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  async function submit() {
    if (!patient) {
      setError('Select a patient first.');
      return;
    }
    setSubmitting(true);
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<VisitCreateResult>('/reception/visits', {
        method: 'POST',
        body: JSON.stringify({
          patientId: patient.id,
          visitType,
          departmentId: department?.id || undefined,
          doctorId: doctor?.id || undefined,
          priority,
          reason: reason.trim() || undefined,
          addToQueue,
          queueType: addToQueue ? (visitType === 'emergency' ? 'emergency' : 'consult') : undefined,
        }),
      });
      const visitNo = result?.visit?.visitNumber;
      const token = result?.queueEntry?.tokenNumber;
      setNotice(`Visit ${visitNo ?? 'registered'}${token ? ` | token ${token}` : ''}`);
      setPatient(null);
      setDepartment(null);
      setDoctor(null);
      setReason('');
      onCreated?.();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to register the visit');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Stack gap={12}>
      <div>
        <strong style={{ fontSize: 14 }}>Quick visit registration</strong>
        <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
          Scan or search the patient, choose department and doctor, then queue the token.
        </div>
      </div>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <PatientSearchPicker apiFetch={apiFetch} value={patient} onChange={setPatient} />
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12 }}>
        <DepartmentPicker apiFetch={apiFetch} value={department} onChange={setDepartment} />
        <DoctorPicker apiFetch={apiFetch} value={doctor} onChange={setDoctor} />
      </div>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
        <Select label="Visit type" value={visitType} onChange={(e) => setVisitType(e.target.value)}>
          <option value="outpatient">Outpatient</option>
          <option value="follow-up">Follow-up</option>
          <option value="emergency">Emergency</option>
        </Select>
        <Select label="Priority" value={priority} onChange={(e) => setPriority(e.target.value)}>
          <option value="routine">Routine</option>
          <option value="urgent">Urgent</option>
          <option value="emergency">Emergency</option>
        </Select>
      </div>
      <Input label="Reason / complaint" value={reason} onChange={(e) => setReason(e.target.value)} />
      <Checkbox checked={addToQueue} onCheckedChange={setAddToQueue} label="Add to queue and issue token" />
      <div>
        <Button loading={submitting} onClick={() => void submit()}>
          Register visit
        </Button>
      </div>
    </Stack>
  );
}
