'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { Card, CardContent, StatusIndicator, useI18n } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { formatInr, formatIndianDateTime } from '@/lib/format-inr';
import { humanizeStatus } from './portal-display';

interface Me {
  mrn: string;
  name: string;
  hospitalId: string;
}
interface Appointment {
  id: string;
  scheduledStart?: string | null;
  status: string;
  appointmentType?: string | null;
}
interface Bill {
  id: string;
  invoiceNumber: string;
  totalInr: number;
  amountDueInr: number;
  status: string;
}
interface Notification {
  id: string;
  title: string;
  body?: string | null;
  readAt?: string | null;
  createdAt?: string | null;
}

const money = formatInr;

export default function PortalHome() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [me, setMe] = useState<Me | null>(null);
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [bills, setBills] = useState<Bill[]>([]);
  const [notifications, setNotifications] = useState<Notification[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!isReady) return;
    void (async () => {
      try {
        setLoading(true);
        const [profile, appts, billList, notes] = await Promise.all([
          apiFetch<Me>('/portal/me'),
          apiFetch<Appointment[]>('/portal/appointments'),
          apiFetch<Bill[]>('/portal/bills'),
          apiFetch<Notification[]>('/portal/notifications'),
        ]);
        setMe(profile);
        setAppointments(appts ?? []);
        setBills(billList ?? []);
        setNotifications(notes ?? []);
        setError(null);
      } catch (e) {
        setError(e instanceof Error ? e.message : t('Could not load your portal'));
      } finally {
        setLoading(false);
      }
    })();
  }, [apiFetch, isReady, t]);

  const now = Date.now();
  const upcoming = appointments
    .filter((a) => a.scheduledStart && new Date(a.scheduledStart).getTime() >= now && a.status !== 'cancelled')
    .sort((a, b) => (a.scheduledStart ?? '').localeCompare(b.scheduledStart ?? ''))[0];
  const outstanding = bills.reduce((sum, b) => sum + Number(b.amountDueInr ?? 0), 0);
  const unread = notifications.filter((n) => !n.readAt).length;

  return (
    <div style={{ display: 'grid', gap: 20 }}>
      <div>
        <h1 style={{ margin: 0, fontSize: 24 }}>{me ? `${t('Welcome back')}, ${me.name}` : t('Welcome back')}</h1>
        <p style={{ margin: '6px 0 0', color: 'var(--sq-fg-muted)', fontSize: 14 }}>
          {me ? `${t('Medical record number')} ${me.mrn}` : t('Loading your record…')}
        </p>
      </div>

      {error && <StatusIndicator tone="critical" label={error} />}
      {loading && <StatusIndicator tone="information" label={t('Loading...')} />}

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))', gap: 16 }}>
        <Card>
          <CardContent>
            <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('Next appointment')}</div>
            {upcoming ? (
              <>
                <div style={{ fontSize: 18, marginTop: 6 }}>
                  {formatIndianDateTime(upcoming.scheduledStart as string)}
                </div>
                <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)', marginTop: 4 }}>
                  {t(humanizeStatus(upcoming.appointmentType))} · {t(humanizeStatus(upcoming.status))}
                </div>
              </>
            ) : (
              <div style={{ fontSize: 15, marginTop: 6 }}>{t('Nothing booked')}</div>
            )}
            <Link href="/portal/appointments" style={{ display: 'inline-block', marginTop: 10, fontSize: 13 }}>
              {t('Book or review appointments →')}
            </Link>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('Outstanding balance')}</div>
            <div style={{ fontSize: 24, marginTop: 6 }}>{money(outstanding)}</div>
            <Link href="/portal/bills" style={{ display: 'inline-block', marginTop: 10, fontSize: 13 }}>
              {t('View and pay bills →')}
            </Link>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>{t('Unread messages')}</div>
            <div style={{ fontSize: 24, marginTop: 6 }}>{unread}</div>
            <Link href="/portal/notifications" style={{ display: 'inline-block', marginTop: 10, fontSize: 13 }}>
              {t('Read notifications →')}
            </Link>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardContent>
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)', marginBottom: 10 }}>{t('Your results and records')}</div>
          <div style={{ display: 'flex', gap: 18, flexWrap: 'wrap', fontSize: 14 }}>
            <Link href="/portal/reports">{t('Lab and imaging results')}</Link>
            <Link href="/portal/prescriptions">{t('Prescriptions')}</Link>
            <Link href="/portal/records">{t('Discharge summaries and care plans')}</Link>
            <Link href="/portal/consents">{t('Consents')}</Link>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
