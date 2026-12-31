'use client';

import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, ContentPanel, PageHeader, StatusIndicator, useI18n } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { humanizeStatus } from '../portal-display';

interface PortalNotification {
  id: string;
  type: string;
  title: string;
  body?: string | null;
  readAt?: string | null;
  createdAt?: string | null;
}

interface PushStatus {
  configured: boolean;
  subscriptions: number;
  vapidPublicKey?: string | null;
}

interface PushSubscriptionRow {
  id: string;
  endpoint: string;
  createdAt: string | null;
}

interface PreferenceRow {
  id: string;
  category: string;
  channel: string;
  enabled: boolean;
}

interface MobileMeta {
  installable?: boolean;
  offlineRoutes?: string[];
  lowBandwidth?: Record<string, unknown>;
}

interface BeforeInstallPromptEvent extends Event {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed' }>;
}

const CATEGORIES = ['all', 'appointments', 'results', 'billing', 'campaign_reminder'];
const CHANNELS = ['sms', 'whatsapp', 'email', 'push', 'in_app'];

function urlBase64ToUint8Array(base64String: string): Uint8Array {
  const padding = '='.repeat((4 - (base64String.length % 4)) % 4);
  const base64 = (base64String + padding).replace(/-/g, '+').replace(/_/g, '/');
  const rawData = window.atob(base64);
  const outputArray = new Uint8Array(rawData.length);
  for (let i = 0; i < rawData.length; ++i) outputArray[i] = rawData.charCodeAt(i);
  return outputArray;
}

export default function PortalNotifications() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [rows, setRows] = useState<PortalNotification[]>([]);
  const [preferences, setPreferences] = useState<PreferenceRow[]>([]);
  const [pushStatus, setPushStatus] = useState<PushStatus | null>(null);
  const [subscriptions, setSubscriptions] = useState<PushSubscriptionRow[]>([]);
  const [mobileMeta, setMobileMeta] = useState<MobileMeta | null>(null);
  const [installEvent, setInstallEvent] = useState<BeforeInstallPromptEvent | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      setLoading(true);
      const [notifications, prefs, status, subs, meta] = await Promise.all([
        apiFetch<PortalNotification[]>('/portal/notifications'),
        apiFetch<PreferenceRow[]>('/portal/notification-preferences').catch(() => []),
        apiFetch<PushStatus>('/portal/push/status').catch(() => null),
        apiFetch<PushSubscriptionRow[]>('/portal/push/subscriptions').catch(() => []),
        apiFetch<MobileMeta>('/portal/mobile/meta').catch(() => null),
      ]);
      setRows(notifications ?? []);
      setPreferences(prefs ?? []);
      setPushStatus(status);
      setSubscriptions(subs ?? []);
      setMobileMeta(meta);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not load notifications'));
    } finally {
      setLoading(false);
    }
  }, [apiFetch, t]);

  useEffect(() => {
    if (isReady) void load();
  }, [isReady, load]);

  useEffect(() => {
    const handler = (event: Event) => {
      event.preventDefault();
      setInstallEvent(event as BeforeInstallPromptEvent);
    };
    window.addEventListener('beforeinstallprompt', handler);
    return () => window.removeEventListener('beforeinstallprompt', handler);
  }, []);

  async function installApp() {
    if (!installEvent) return;
    await installEvent.prompt();
    await installEvent.userChoice.catch(() => undefined);
    setInstallEvent(null);
  }

  async function markRead(id: string) {
    try {
      await apiFetch(`/portal/notifications/${id}/read`, { method: 'POST', body: '{}' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not mark it read'));
    }
  }

  function preferenceFor(category: string, channel: string): boolean {
    return preferences.find((p) => p.category === category && p.channel === channel)?.enabled ?? true;
  }

  async function togglePreference(category: string, channel: string) {
    const next = !preferenceFor(category, channel);
    setBusy(`${category}:${channel}`);
    setError(null);
    setNotice(null);
    try {
      await apiFetch('/portal/notification-preferences', {
        method: 'PUT',
        body: JSON.stringify({ category, channel, enabled: next }),
      });
      setNotice(t('Notification preference saved.'));
      const prefs = await apiFetch<PreferenceRow[]>('/portal/notification-preferences');
      setPreferences(prefs ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not save preference'));
    } finally {
      setBusy(null);
    }
  }

  async function subscribePush() {
    setBusy('push');
    setError(null);
    setNotice(null);
    try {
      if (!pushStatus?.configured || !pushStatus.vapidPublicKey) {
        throw new Error(t('Push notifications are not configured for this hospital yet.'));
      }
      if (typeof window === 'undefined' || !('serviceWorker' in navigator) || !('PushManager' in window)) {
        throw new Error(t('This browser does not support push notifications.'));
      }
      const permission = await window.Notification.requestPermission();
      if (permission !== 'granted') throw new Error(t('Notification permission was not granted.'));
      const registration = await navigator.serviceWorker.register('/sw.js');
      const existing = await registration.pushManager.getSubscription();
      const subscription =
        existing ??
        (await registration.pushManager.subscribe({
          userVisibleOnly: true,
          applicationServerKey: urlBase64ToUint8Array(pushStatus.vapidPublicKey) as unknown as BufferSource,
        }));
      const json = subscription.toJSON();
      const standalone = window.matchMedia?.('(display-mode: standalone)').matches ?? false;
      await apiFetch('/portal/push/subscribe', {
        method: 'POST',
        body: JSON.stringify({
          endpoint: json.endpoint,
          p256dh: json.keys?.p256dh ?? '',
          auth: json.keys?.auth ?? '',
          platform: standalone ? 'pwa' : 'web',
          deviceName: navigator.userAgent.slice(0, 120),
          userAgent: navigator.userAgent.slice(0, 300),
        }),
      });
      setNotice(t('Push notifications enabled on this device.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not enable push notifications'));
    } finally {
      setBusy(null);
    }
  }

  async function unsubscribePush(id: string) {
    setBusy(id);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/portal/push/subscriptions/${id}`, { method: 'DELETE' });
      setNotice(t('Push subscription removed.'));
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not remove subscription'));
    } finally {
      setBusy(null);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title={t('Notifications')} description={t('Appointment reminders, results and messages.')} />
      {error && <StatusIndicator tone="critical" label={error} />}
      {notice && <StatusIndicator tone="success" label={notice} />}
      {loading && <StatusIndicator tone="information" label={t('Loading...')} />}

      <ContentPanel bordered>
        {!loading && rows.length === 0 && <p style={{ margin: 0, color: 'var(--sq-fg-muted)' }}>{t('Nothing to read.')}</p>}
        <div style={{ display: 'grid', gap: 12 }}>
          {rows.map((n) => (
            <div
              key={n.id}
              style={{
                borderTop: '1px solid var(--sq-border)',
                paddingTop: 12,
                display: 'flex',
                gap: 12,
                alignItems: 'flex-start',
                flexWrap: 'wrap',
                opacity: n.readAt ? 0.65 : 1,
              }}
            >
              <div style={{ flex: 1, minWidth: 220 }}>
                <div style={{ fontWeight: n.readAt ? 400 : 600 }}>{n.title}</div>
                {n.body && <p style={{ margin: '4px 0 0', fontSize: 14 }}>{n.body}</p>}
                <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', marginTop: 4 }}>
                  {t(humanizeStatus(n.type))}
                  {n.createdAt ? ` · ${new Date(n.createdAt).toLocaleString()}` : ''}
                </div>
              </div>
              {!n.readAt && <Button onClick={() => void markRead(n.id)}>{t('Mark read')}</Button>}
            </div>
          ))}
        </div>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 6px', fontSize: 17 }}>{t('Notification preferences')}</h2>
        <p style={{ margin: '0 0 12px', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
          {t('Choose how we may contact you. Critical safety messages are always delivered.')}
        </p>
        <div style={{ overflowX: 'auto' }}>
          <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 13 }}>
            <thead>
              <tr>
                <th scope="col" style={{ textAlign: 'left', padding: '8px 6px' }}>
                  {t('Category')}
                </th>
                {CHANNELS.map((channel) => (
                  <th scope="col" key={channel} style={{ padding: '8px 6px', textTransform: 'uppercase' }}>
                    {channel}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {CATEGORIES.map((category) => (
                <tr key={category}>
                  <th scope="row" style={{ textAlign: 'left', padding: '8px 6px', fontWeight: 500 }}>
                    {t(humanizeStatus(category))}
                  </th>
                  {CHANNELS.map((channel) => {
                    const on = preferenceFor(category, channel);
                    return (
                      <td key={channel} style={{ textAlign: 'center', padding: '6px' }}>
                        <Button
                          size="sm"
                          variant={on ? 'primary' : 'outline'}
                          aria-pressed={on}
                          aria-label={`${t(category)} ${channel} ${on ? t('enabled') : t('disabled')}`}
                          disabled={busy === `${category}:${channel}`}
                          onClick={() => void togglePreference(category, channel)}
                        >
                          {on ? t('On') : t('Off')}
                        </Button>
                      </td>
                    );
                  })}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ContentPanel>

      <ContentPanel bordered>
        <h2 style={{ margin: '0 0 6px', fontSize: 17 }}>{t('Mobile app & push notifications')}</h2>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center', marginBottom: 10 }}>
          <Badge variant={mobileMeta?.installable ? 'success' : 'neutral'}>
            {mobileMeta?.installable ? t('Installable PWA') : t('Browser only')}
          </Badge>
          <Badge variant="information">{t('Offline ready')}</Badge>
          <Badge variant="neutral">{t('Low bandwidth mode')}</Badge>
        </div>
        <p style={{ margin: '0 0 10px', fontSize: 13, color: 'var(--sq-fg-muted)' }}>
          {pushStatus?.configured
            ? t('Enable push notifications to receive appointment and result alerts on this device.')
            : t('Push notifications are not configured for this hospital yet.')}
        </p>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <Button disabled={busy === 'push' || !pushStatus?.configured} onClick={() => void subscribePush()}>
            {busy === 'push' ? t('Enabling.') : t('Enable push on this device')}
          </Button>
          {installEvent && (
            <Button variant="outline" onClick={() => void installApp()}>
              {t('Install app')}
            </Button>
          )}
        </div>
        {mobileMeta?.offlineRoutes && mobileMeta.offlineRoutes.length > 0 && (
          <p style={{ margin: '10px 0 0', fontSize: 12, color: 'var(--sq-fg-muted)' }}>
            {t('Available offline')}: {mobileMeta.offlineRoutes.join(', ')}
          </p>
        )}
        {subscriptions.length > 0 && (
          <div style={{ marginTop: 12, display: 'grid', gap: 8 }}>
            {subscriptions.map((sub) => (
              <div key={sub.id} style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center', fontSize: 13, flexWrap: 'wrap' }}>
                <span style={{ overflowWrap: 'anywhere' }}>{sub.endpoint.slice(0, 60)}…</span>
                <Button size="sm" variant="outline" disabled={busy === sub.id} onClick={() => void unsubscribePush(sub.id)}>
                  {t('Remove')}
                </Button>
              </div>
            ))}
          </div>
        )}
      </ContentPanel>
    </div>
  );
}
