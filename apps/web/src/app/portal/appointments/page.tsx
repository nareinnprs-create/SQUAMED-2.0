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
  useI18n,
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { humanizeStatus } from '../portal-display';

interface Appointment {
  id: string;
  scheduledStart?: string | null;
  status: string;
  appointmentType?: string | null;
  doctorId?: string | null;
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
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [doctors, setDoctors] = useState<Doctor[]>([]);
  const [doctorId, setDoctorId] = useState('');
  const [slots, setSlots] = useState<Slot[]>([]);
  const [appointmentType, setAppointmentType] = useState('consultation');
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);
  const [cancelling, setCancelling] = useState<string | null>(null);
  const [reschedulingId, setReschedulingId] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const [appts, docs] = await Promise.all([
        apiFetch<Appointment[]>('/portal/appointments'),
        apiFetch<Doctor[]>('/portal/doctors'),
      ]);
      setAppointments(appts ?? []);
      setDoctors(docs ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load appointments'));
    } finally {
      setLoading(false);
    }
  }, [apiFetch, t]);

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

  async function cancel(appointment: Appointment) {
    setCancelling(appointment.id);
    setMessage(null);
    setError(null);
    try {
      await apiFetch(`/portal/appointments/${appointment.id}/cancel`, { method: 'POST', body: '{}' });
      setMessage(t('Appointment cancelled.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Cancellation failed'));
    } finally {
      setCancelling(null);
    }
  }

  async function book(slot: Slot) {
    setBusy(true);
    setMessage(null);
    setError(null);
    try {
      if (reschedulingId) {
        await apiFetch(`/portal/appointments/${reschedulingId}/reschedule`, {
          method: 'POST',
          body: JSON.stringify({ slotId: slot.id }),
        });
        setMessage(`${t('Rescheduled for')} ${slot.slotDate} ${t('at')} ${slot.startTime.slice(0, 5)}.`);
        setReschedulingId(null);
      } else {
        await apiFetch('/portal/appointments', {
          method: 'POST',
          body: JSON.stringify({ slotId: slot.id, appointmentType, reason: reason || null }),
        });
        setMessage(`${t('Booked for')} ${slot.slotDate} ${t('at')} ${slot.startTime.slice(0, 5)}.`);
        setReason('');
      }
      await load();
      setSlots((current) => current.filter((s) => s.id !== slot.id));
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Booking failed'));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title={t('Appointments')} description={t('Your bookings, and the slots you can still take.')} />
      {error && <StatusIndicator tone="critical" label={error} />}
      {message && <StatusIndicator tone="success" label={message} />}
      {loading && <StatusIndicator tone="information" label={t('Loading...')} />}

      <ContentPanel bordered>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('When')}</TableHead>
              <TableHead>{t('Type')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead />
            </TableRow>
          </TableHeader>
          <TableBody>
            {!loading && appointments.length === 0 && (
              <TableRow>
                <TableCell colSpan={4}>{t('No appointments yet.')}</TableCell>
              </TableRow>
            )}
            {appointments.map((a) => (
              <TableRow key={a.id}>
                <TableCell>{a.scheduledStart ? new Date(a.scheduledStart).toLocaleString() : '-'}</TableCell>
                <TableCell>{a.appointmentType ? t(humanizeStatus(a.appointmentType)) : t('Consultation')}</TableCell>
                <TableCell>{t(humanizeStatus(a.status))}</TableCell>
                <TableCell>
                  {!['cancelled', 'completed', 'no-show'].includes(String(a.status).toLowerCase()) && (
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <Button
                        size="sm"
                        variant="outline"
                        onClick={() => {
                          setReschedulingId(a.id);
                          if (a.doctorId) setDoctorId(a.doctorId);
                          setMessage(t('Pick a new slot below to reschedule.'));
                        }}
                      >
                        {t('Reschedule')}
                      </Button>
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={cancelling === a.id}
                        onClick={() => void cancel(a)}
                      >
                        {cancelling === a.id ? t('Cancelling.') : t('Cancel')}
                      </Button>
                    </div>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>
          {reschedulingId ? t('Reschedule appointment') : t('Book an appointment')}
        </h2>
        {reschedulingId && (
          <div style={{ marginBottom: 10 }}>
            <Button size="sm" variant="outline" onClick={() => setReschedulingId(null)}>
              {t('Stop rescheduling')}
            </Button>
          </div>
        )}
        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap', alignItems: 'flex-end' }}>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Doctor')}
            <Select aria-label={t('Doctor')} value={doctorId} onChange={(e) => setDoctorId(e.target.value)} style={{ minWidth: 240 }}>
              <option value="">{t('Choose a doctor')}</option>
              {doctors.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                </option>
              ))}
            </Select>
          </label>
          <label style={{ display: 'grid', gap: 4, fontSize: 13 }}>
            {t('Type')}
            <Select aria-label={t('Appointment type')} value={appointmentType} onChange={(e) => setAppointmentType(e.target.value)}>
              <option value="consultation">{t('Consultation')}</option>
              <option value="follow_up">{t('Follow-up')}</option>
            </Select>
          </label>
          <label style={{ display: 'grid', gap: 4, fontSize: 13, flex: 1, minWidth: 220 }}>
            {t('Reason (optional)')}
            <Input value={reason} onChange={(e) => setReason(e.target.value)} placeholder={t('What is this visit about?')} />
          </label>
        </div>

        <div style={{ marginTop: 14, display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {doctorId && slots.length === 0 && (
            <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('No open slots in the next two weeks.')}</span>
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
