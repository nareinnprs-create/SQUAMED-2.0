'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Button,
  ContentPanel,
  Input,
  PageHeader,
  Select,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';

interface Appointment {
  id: string;
  scheduledStart?: string | null;
  status: string;
  appointmentType?: string | null;
}
interface Doctor {
  id: string;
  name: string;
}
interface Slot {
  id: string;
  slotDate: string;
  startTime: string;
  status: string;
}

export default function PortalAppointments() {
  const { apiFetch, isReady } = useApi();
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [doctors, setDoctors] = useState<Doctor[]>([]);
  const [doctorId, setDoctorId] = useState('');
  const [slots, setSlots] = useState<Slot[]>([]);
  const [appointmentType, setAppointmentType] = useState('consultation');
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [appts, docs] = await Promise.all([
        apiFetch<Appointment[]>('/portal/appointments'),
        apiFetch<Doctor[]>('/portal/doctors'),
      ]);
      setAppointments(appts ?? []);
      setDoctors(docs ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not load appointments');
    }
  }, [apiFetch]);

  useEffect(() => {
    if (isReady) void load();
  }, [isReady, load]);

  useEffect(() => {
    if (!isReady || !doctorId) {
      setSlots([]);
      return;
    }
    void (async () => {
      try {
        const list = await apiFetch<Slot[]>(`/portal/slots?doctorId=${doctorId}`);
        setSlots(list ?? []);
      } catch {
        setSlots([]);
      }
    })();
  }, [apiFetch, isReady, doctorId]);

  async function book(slot: Slot) {
    setBusy(true);
    setMessage(null);
    setError(null);
    try {
      await apiFetch('/portal/appointments', {
        method: 'POST',
        body: JSON.stringify({ slotId: slot.id, appointmentType, reason: reason || null }),
      });
      setMessage(`Booked for ${slot.slotDate} at ${slot.startTime.slice(0, 5)}.`);
      setReason('');
      await load();
      setSlots((current) => current.filter((s) => s.id !== slot.id));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Booking failed');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title="Appointments" description="Your bookings, and the slots you can still take." />
      {error && <StatusIndicator tone="critical" label={error} />}
      {message && <StatusIndicator tone="success" label={message} />}

      <ContentPanel bordered>
        <Table>
          <TableHead>
            <TableRow>
              <TableHeader>When</TableHeader>
              <TableHeader>Type</TableHeader>
              <TableHeader>Status</TableHeader>
            </TableRow>
          </TableHead>
          <TableBody>
            {appointments.length === 0 && (
              <TableRow>
                <TableCell colSpan={3}>No appointments yet.</TableCell>
              </TableRow>
            )}
            {appointments.map((a) => (
              <TableRow key={a.id}>
                <TableCell>{a.scheduledStart ? new Date(a.scheduledStart).toLocaleString() : '—'}</TableCell>
                <TableCell>{a.appointmentType ?? 'Consultation'}</TableCell>
                <TableCell>{a.status}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>Book an appointment</h2>
        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap', alignItems: 'flex-end' }}>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            Doctor
            <Select aria-label="Doctor" value={doctorId} onChange={(e) => setDoctorId(e.target.value)} style={{ minWidth: 240 }}>
              <option value="">Choose a doctor</option>
              {doctors.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                </option>
              ))}
            </Select>
          </label>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            Type
            <Select aria-label="Appointment type" value={appointmentType} onChange={(e) => setAppointmentType(e.target.value)}>
              <option value="consultation">Consultation</option>
              <option value="follow_up">Follow-up</option>
            </Select>
          </label>
          <label style={{ display: 'grid', gap: 4, fontSize: 13, flex: 1, minWidth: 220 }}>
            Reason (optional)
            <Input value={reason} onChange={(e) => setReason(e.target.value)} placeholder="What is this visit about?" />
          </label>
        </div>

        <div style={{ marginTop: 14, display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {doctorId && slots.length === 0 && (
            <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>No open slots in the next two weeks.</span>
          )}
          {slots.map((slot) => (
            <Button key={slot.id} disabled={busy} onClick={() => void book(slot)}>
              {slot.slotDate} {slot.startTime.slice(0, 5)}
            </Button>
          ))}
        </div>
      </ContentPanel>
    </div>
  );
}
