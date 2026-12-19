'use client';

import { useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  ContentPanel,
  Input,
  PageHeader,
  Stack,
  StatusIndicator,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  setLocale,
  useI18n,
  type BadgeVariant,
  type Locale,
} from '@squamed/ui';
import { useRealtimeRefresh } from '@/lib/use-realtime-refresh';
import { useShellStore } from '@/lib/shell-store';
import { Can } from '@/components/can';
import { IdentityAdminPanel } from './identity-admin';

const LANGUAGES: Array<{ value: Locale; label: string }> = [
  { value: 'en', label: 'English' },
  { value: 'hi', label: 'हिन्दी' },
  { value: 'ta', label: 'தமிழ்' },
];

export interface UserSummaryDto {
  userId: string;
  email: string;
  displayName: string;
  roles: string[];
  permissions: string[];
  themePreference: string;
  languagePreference?: string;
}

export interface MfaSetupDto {
  otpAuthUrl: string;
  secret: string;
}

export interface NotificationDto {
  id: string | null;
  channel: string;
  type: string;
  title: string;
  body: string | null;
  readAt: string | null;
  deliveredAt: string | null;
  createdAt: string | null;
}

function formatDateTime(value: string | null | undefined): string {
  if (!value) return '—';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

export function notificationStatusVariant(notification: NotificationDto): BadgeVariant {
  return notification.readAt === null ? 'warning' : 'success';
}

export function notificationStatusLabel(notification: NotificationDto): string {
  return notification.readAt === null ? 'Unread' : 'Read';
}

export type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

export interface MfaSetupPanelProps {
  apiFetch: ApiFetch;
}

export function MfaSetupPanel({ apiFetch }: MfaSetupPanelProps) {
  const { t } = useI18n();
  const [setup, setSetup] = useState<MfaSetupDto | null>(null);
  const [code, setCode] = useState('');
  const [starting, setStarting] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const [enabled, setEnabled] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function startSetup() {
    setStarting(true);
    setError(null);
    try {
      const data = await apiFetch<MfaSetupDto>('/auth/mfa/setup');
      setSetup(data);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to start MFA setup');
    } finally {
      setStarting(false);
    }
  }

  async function confirmSetup() {
    if (code.trim().length !== 6) {
      setError('Enter the 6-digit code from your authenticator app.');
      return;
    }
    setConfirming(true);
    setError(null);
    try {
      await apiFetch('/auth/mfa/setup', {
        method: 'POST',
        body: JSON.stringify({ verificationCode: code.trim() }),
      });
      setEnabled(true);
      setSetup(null);
      setCode('');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to enable MFA');
    } finally {
      setConfirming(false);
    }
  }

  return (
    <Stack gap={12}>
      {enabled ? <StatusIndicator tone="success" label={t('Multi-factor authentication is enabled.')} /> : null}
      {error ? <StatusIndicator tone="critical" label={error} /> : null}

      {setup === null && !enabled ? (
        <Stack direction="row" gap={8} align="center">
          <Button loading={starting} onClick={() => void startSetup()}>
            {t('Start MFA setup')}
          </Button>
          <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
            Adds a time-based one-time password as a second factor for sign-in.
          </span>
        </Stack>
      ) : null}

      {setup ? (
        <Stack gap={12}>
          <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
            Add this secret to your authenticator app, then enter the current 6-digit code to confirm.
          </div>
          <code
            style={{
              display: 'inline-block',
              padding: '8px 12px',
              borderRadius: 8,
              border: '1px solid var(--sq-border)',
              background: 'var(--sq-surface)',
              fontFamily: 'monospace',
              fontSize: 14,
              letterSpacing: 1,
            }}
          >
            {setup.secret}
          </code>
          <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)', wordBreak: 'break-all' }}>{setup.otpAuthUrl}</div>
          <Stack direction="row" gap={8} align="flex-end" wrap>
            <div style={{ width: 200 }}>
              <Input
                label={t('6-digit verification code')}
                value={code}
                onChange={(e) => setCode(e.target.value)}
                inputMode="numeric"
                autoFocus
              />
            </div>
            <Button loading={confirming} onClick={() => void confirmSetup()}>
              {t('Confirm and enable')}
            </Button>
            <Button variant="ghost" onClick={() => { setSetup(null); setError(null); }}>
              {t('Cancel')}
            </Button>
          </Stack>
        </Stack>
      ) : null}
    </Stack>
  );
}

export function MfaRecoveryCodesPanel({ apiFetch }: MfaSetupPanelProps) {
  const { t } = useI18n();
  const [remaining, setRemaining] = useState<number | null>(null);
  const [codes, setCodes] = useState<string[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const data = await apiFetch<{ remaining: number }>('/auth/mfa/recovery-codes');
      setRemaining(data.remaining);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load recovery codes');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function regenerate() {
    setBusy(true);
    setError(null);
    try {
      const data = await apiFetch<{ remaining: number; codes: string[] }>('/auth/mfa/recovery-codes', { method: 'POST', body: '{}' });
      setCodes(data.codes ?? []);
      setRemaining(data.remaining);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to regenerate recovery codes');
    } finally {
      setBusy(false);
    }
  }

  return (
    <Stack gap={10}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <div style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
        {remaining === null ? t('Loading recovery codes...') : `${remaining} ${t('unused recovery code(s) remaining.')}`}
      </div>
      <Stack direction="row" gap={8} align="center">
        <Button size="sm" loading={busy} onClick={() => void regenerate()}>
          {t('Generate new recovery codes')}
        </Button>
        {codes.length > 0 ? (
          <Button size="sm" variant="outline" onClick={() => window.print()}>
            {t('Print')}
          </Button>
        ) : null}
      </Stack>
      {codes.length > 0 ? (
        <div
          style={{
            display: 'grid',
            gridTemplateColumns: '1fr 1fr',
            gap: 6,
            fontFamily: 'monospace',
            padding: 10,
            border: '1px solid var(--sq-border)',
            borderRadius: 8,
          }}
        >
          {codes.map((code) => (
            <span key={code}>{code}</span>
          ))}
        </div>
      ) : null}
      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
        {t('Recovery codes are shown once; each code can be used one time to sign in if your authenticator is unavailable.')}
      </div>
    </Stack>
  );
}

interface SessionRow {
  id: string;
  ipAddress: string | null;
  userAgent: string | null;
  deviceId: string | null;
  hospitalId: string | null;
  createdAt: string | null;
  expiresAt: string;
  current: boolean;
}

export function SessionsPanel({ apiFetch }: MfaSetupPanelProps) {
  const { t } = useI18n();
  const [sessions, setSessions] = useState<SessionRow[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const data = await apiFetch<SessionRow[]>('/identity/security/sessions');
      setSessions(Array.isArray(data) ? data : []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load sessions');
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  async function revoke(id: string) {
    setBusy(id);
    setError(null);
    setNotice(null);
    try {
      await apiFetch(`/identity/security/sessions/${id}`, { method: 'DELETE' });
      setNotice('Session revoked.');
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to revoke session');
    } finally {
      setBusy(null);
    }
  }

  async function revokeOthers() {
    setBusy('others');
    setError(null);
    setNotice(null);
    try {
      const result = await apiFetch<{ revoked: number }>('/identity/security/sessions/revoke-others', { method: 'POST', body: '{}' });
      setNotice(`${result.revoked} other session(s) revoked.`);
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to revoke sessions');
    } finally {
      setBusy(null);
    }
  }

  return (
    <Stack gap={10}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      {notice ? <StatusIndicator tone="success" label={notice} /> : null}
      <Stack direction="row" gap={8} align="center">
        <Button size="sm" variant="outline" loading={busy === 'others'} onClick={() => void revokeOthers()}>
          {t('Sign out all other sessions')}
        </Button>
        <Button size="sm" variant="ghost" onClick={() => window.print()}>
          {t('Print')}
        </Button>
      </Stack>
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>{t('Device / browser')}</TableHead>
            <TableHead>{t('IP address')}</TableHead>
            <TableHead>{t('Created')}</TableHead>
            <TableHead>{t('Expires')}</TableHead>
            <TableHead>{t('Actions')}</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {sessions.length === 0 ? (
            <TableRow>
              <TableCell>{t('No active sessions.')}</TableCell>
            </TableRow>
          ) : (
            sessions.map((session) => (
              <TableRow key={session.id}>
                <TableCell>
                  {session.current ? <Badge variant="success" size="sm">{t('Current')}</Badge> : null}{' '}
                  <span style={{ fontSize: 12 }}>{session.userAgent?.slice(0, 80) ?? '-'}</span>
                </TableCell>
                <TableCell>{session.ipAddress ?? '-'}</TableCell>
                <TableCell>{formatDateTime(session.createdAt)}</TableCell>
                <TableCell>{formatDateTime(session.expiresAt)}</TableCell>
                <TableCell>
                  {!session.current ? (
                    <Button size="sm" variant="outline" loading={busy === session.id} onClick={() => void revoke(session.id)}>
                      {t('Revoke')}
                    </Button>
                  ) : null}
                </TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>
    </Stack>
  );
}

export interface NotificationsPanelProps {
  apiFetch: ApiFetch;
}

export function NotificationsPanel({ apiFetch }: NotificationsPanelProps) {
  const { t } = useI18n();
  const [notifications, setNotifications] = useState<NotificationDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [working, setWorking] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const data = await apiFetch<NotificationDto[]>('/notifications?unreadOnly=false');
      setNotifications(data ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load notifications');
      setNotifications([]);
    } finally {
      setLoading(false);
    }
  }, [apiFetch]);

  useEffect(() => {
    void load();
  }, [load]);

  // Realtime: another seat's write repaints this screen without waiting for a reload.
  useRealtimeRefresh(['config', 'notification'], load);

  async function markRead(id: string) {
    setWorking(id);
    setError(null);
    try {
      await apiFetch(`/notifications/${id}/read`, { method: 'POST', body: '{}' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to mark notification read');
    } finally {
      setWorking(null);
    }
  }

  async function markAllRead() {
    setWorking('all');
    setError(null);
    try {
      await apiFetch('/notifications/read-all', { method: 'POST', body: '{}' });
      await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to mark notifications read');
    } finally {
      setWorking(null);
    }
  }

  const unreadCount = notifications.filter((notification) => notification.readAt === null).length;

  return (
    <Stack gap={12}>
      {error ? <StatusIndicator tone="critical" label={error} /> : null}
      <Stack direction="row" gap={8} align="center">
        <span style={{ fontSize: 13, color: 'var(--sq-fg-muted)' }}>
          {unreadCount === 0 ? t('All notifications read.') : `${unreadCount} ${t('unread.')}`}
        </span>
        <div style={{ flex: 1 }} />
        <Button size="sm" variant="outline" loading={working === 'all'} disabled={unreadCount === 0} onClick={() => void markAllRead()}>
          {t('Mark all read')}
        </Button>
      </Stack>
      {loading && notifications.length === 0 ? (
        <StatusIndicator tone="information" label={t('Loading notifications...')} />
      ) : (
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('Notification')}</TableHead>
              <TableHead>{t('Type')}</TableHead>
              <TableHead>{t('Channel')}</TableHead>
              <TableHead>{t('Delivered')}</TableHead>
              <TableHead>{t('Status')}</TableHead>
              <TableHead>{t('Actions')}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {notifications.length === 0 ? (
              <TableRow>
                <TableCell>{t('No notifications yet.')}</TableCell>
              </TableRow>
            ) : (
              notifications.map((notification) => (
                <TableRow key={notification.id ?? `${notification.type}-${notification.createdAt}`}>
                  <TableCell>
                    <strong>{notification.title}</strong>
                    {notification.body ? (
                      <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>{notification.body}</div>
                    ) : null}
                  </TableCell>
                  <TableCell>{notification.type}</TableCell>
                  <TableCell>
                    <Badge size="sm" variant="neutral">
                      {notification.channel}
                    </Badge>
                  </TableCell>
                  <TableCell>{formatDateTime(notification.deliveredAt)}</TableCell>
                  <TableCell>
                    <Badge variant={notificationStatusVariant(notification)}>{notificationStatusLabel(notification)}</Badge>
                  </TableCell>
                  <TableCell>
                    {notification.readAt === null && notification.id !== null ? (
                      <Button size="sm" variant="outline" loading={working === notification.id} onClick={() => void markRead(notification.id as string)}>
                        {t('Mark read')}
                      </Button>
                    ) : null}
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      )}
    </Stack>
  );
}

function ProfilePanel({ apiFetch }: { apiFetch: ApiFetch }) {
  const { t } = useI18n();
  const locale = useShellStore((state) => state.locale);
  const setStoreLocale = useShellStore((state) => state.setLocale);
  const [profile, setProfile] = useState<UserSummaryDto | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [languageError, setLanguageError] = useState<string | null>(null);

  useEffect(() => {
    void (async () => {
      try {
        const data = await apiFetch<UserSummaryDto>('/auth/me');
        setProfile(data);
      } catch (e) {
        setError(e instanceof Error ? e.message : t('Failed to load profile'));
      }
    })();
  }, [apiFetch, t]);

  async function switchLanguage(next: Locale) {
    setLanguageError(null);
    setLocale(next);
    setStoreLocale(next);
    setProfile((current) => (current ? { ...current, languagePreference: next } : current));
    try {
      await apiFetch('/identity/profile/me', {
        method: 'PATCH',
        body: JSON.stringify({ languagePreference: next }),
      });
    } catch {
      setLanguageError(t('Unable to save language preference.'));
    }
  }

  if (error) return <StatusIndicator tone="critical" label={error} />;
  if (!profile) return <StatusIndicator tone="information" label={t('Loading profile...')} />;

  return (
    <Stack gap={10}>
      <Stack direction="row" gap={12} wrap>
        <div style={{ minWidth: 220 }}>
          <div style={{ fontSize: 12, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>{t('Display name')}</div>
          <div style={{ fontSize: 15 }}>{profile.displayName}</div>
        </div>
        <div style={{ minWidth: 220 }}>
          <div style={{ fontSize: 12, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>{t('Email')}</div>
          <div style={{ fontSize: 15 }}>{profile.email}</div>
        </div>
        <div style={{ minWidth: 180 }}>
          <div style={{ fontSize: 12, fontWeight: 600, color: 'var(--sq-fg-muted)' }}>{t('Theme')}</div>
          <div style={{ fontSize: 15 }}>{profile.themePreference}</div>
        </div>
      </Stack>
      <Stack direction="row" gap={8} align="center" wrap>
        <span style={{ fontSize: 13 }}>{t('Language preference')}</span>
        {LANGUAGES.map((language) => (
          <Button
            key={language.value}
            size="sm"
            variant={locale === language.value ? 'primary' : 'outline'}
            aria-pressed={locale === language.value}
            onClick={() => void switchLanguage(language.value)}
          >
            {language.label}
          </Button>
        ))}
      </Stack>
      {languageError ? <StatusIndicator tone="warning" label={languageError} /> : null}
      <Stack direction="row" gap={6} wrap>
        {profile.roles.map((role) => (
          <Badge key={role} variant="information">
            {role}
          </Badge>
        ))}
      </Stack>
    </Stack>
  );
}

export interface SettingsWorkspaceProps {
  apiFetch: ApiFetch;
}

export function SettingsWorkspace({ apiFetch }: SettingsWorkspaceProps) {
  const { t } = useI18n();
  return (
    <div style={{ padding: 24 }}>
      <PageHeader title={t('Settings')} description={t('Your account, security and notification history.')} />

      <div style={{ height: 16 }} />

      <Stack gap={16}>
        <ContentPanel>
          <Stack gap={12}>
            <div style={{ fontSize: 15, fontWeight: 600 }}>{t('Profile')}</div>
            <ProfilePanel apiFetch={apiFetch} />
          </Stack>
        </ContentPanel>

        <ContentPanel>
          <Stack gap={12}>
            <div style={{ fontSize: 15, fontWeight: 600 }}>{t('Security - multi-factor authentication')}</div>
            <MfaSetupPanel apiFetch={apiFetch} />
            <MfaRecoveryCodesPanel apiFetch={apiFetch} />
          </Stack>
        </ContentPanel>

        <ContentPanel>
          <Stack gap={12}>
            <div style={{ fontSize: 15, fontWeight: 600 }}>{t('Sessions and devices')}</div>
            <SessionsPanel apiFetch={apiFetch} />
          </Stack>
        </ContentPanel>

        <Can anyOf={['identity:read:sso', 'identity:read:security', 'identity:manage:scim']}>
          <ContentPanel>
            <Stack gap={12}>
              <div style={{ fontSize: 15, fontWeight: 600 }}>{t('SSO, SCIM and identity security administration')}</div>
              <IdentityAdminPanel apiFetch={apiFetch} />
            </Stack>
          </ContentPanel>
        </Can>

        <ContentPanel>
          <Stack gap={12}>
            <div style={{ fontSize: 15, fontWeight: 600 }}>{t('Notification history')}</div>
            <NotificationsPanel apiFetch={apiFetch} />
          </Stack>
        </ContentPanel>
      </Stack>
    </div>
  );
}

