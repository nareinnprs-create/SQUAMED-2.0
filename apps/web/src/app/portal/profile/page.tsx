'use client';

import { useEffect, useState } from 'react';
import { Button, ContentPanel, Input, PageHeader, Select, StatusIndicator, setLocale, useI18n } from '@squamed/ui';
import type { Locale } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { useShellStore } from '@/lib/shell-store';

interface Me {
  accountId?: string | null;
  patientId: string;
  hospitalId: string;
  mrn: string;
  name: string;
  abhaNumber?: string | null;
  abhaAddress?: string | null;
  phone?: string | null;
  email?: string | null;
  alternatePhone?: string | null;
  addressLine1?: string | null;
  city?: string | null;
  postalCode?: string | null;
  languagePreference?: string;
  communicationPreference?: string;
}

interface ProfileForm {
  phone: string;
  alternatePhone: string;
  email: string;
  addressLine1: string;
  city: string;
  postalCode: string;
  languagePreference: string;
  communicationPreference: string;
  abhaNumber: string;
  abhaAddress: string;
}

function formFromMe(me: Me): ProfileForm {
  return {
    phone: me.phone ?? '',
    alternatePhone: me.alternatePhone ?? '',
    email: me.email ?? '',
    addressLine1: me.addressLine1 ?? '',
    city: me.city ?? '',
    postalCode: me.postalCode ?? '',
    languagePreference: me.languagePreference ?? 'en',
    communicationPreference: me.communicationPreference ?? 'phone',
    abhaNumber: me.abhaNumber ?? '',
    abhaAddress: me.abhaAddress ?? '',
  };
}

export default function PortalProfile() {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const setStoreLocale = useShellStore((state) => state.setLocale);
  const [me, setMe] = useState<Me | null>(null);
  const [form, setForm] = useState<ProfileForm | null>(null);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  useEffect(() => {
    if (!isReady) return;
    void (async () => {
      try {
        const profile = await apiFetch<Me>('/portal/me');
        setMe(profile);
        setForm(formFromMe(profile));
        setError(null);
      } catch (e) {
        setError(e instanceof Error ? e.message : t('Could not load your profile'));
      }
    })();
  }, [apiFetch, isReady, t]);

  async function save() {
    if (!form) return;
    setSaving(true);
    setError(null);
    setNotice(null);
    try {
      const updated = await apiFetch<Me>('/portal/profile', {
        method: 'PUT',
        body: JSON.stringify({
          phone: form.phone,
          alternatePhone: form.alternatePhone,
          email: form.email,
          addressLine1: form.addressLine1,
          city: form.city,
          postalCode: form.postalCode,
          languagePreference: form.languagePreference,
          communicationPreference: form.communicationPreference,
          abhaNumber: form.abhaNumber,
          abhaAddress: form.abhaAddress,
        }),
      });
      setMe(updated);
      setForm(formFromMe(updated));
      if (['en', 'hi', 'ta', 'mr', 'bn', 'te', 'kn', 'ml', 'gu'].includes(form.languagePreference)) {
        const next = form.languagePreference as Locale;
        setLocale(next);
        setStoreLocale(next);
      }
      setNotice(t('Profile updated.'));
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Could not save your profile'));
    } finally {
      setSaving(false);
    }
  }

  return (
    <div style={{ display: 'grid', gap: 18 }}>
      <PageHeader title={t('Profile')} description={t('The identity your portal account is linked to.')} />
      {error && <StatusIndicator tone="critical" label={error} />}
      {notice && <StatusIndicator tone="success" label={notice} />}

      <ContentPanel bordered>
        {!me && !error && <p style={{ margin: 0, color: 'var(--sq-fg-muted)' }}>{t('Loading...')}</p>}
        {me && (
          <dl style={{ margin: 0, display: 'grid', gridTemplateColumns: 'max-content 1fr', gap: '10px 24px' }}>
            <dt style={{ color: 'var(--sq-fg-muted)', fontSize: 13 }}>{t('Name')}</dt>
            <dd style={{ margin: 0 }}>{me.name}</dd>
            <dt style={{ color: 'var(--sq-fg-muted)', fontSize: 13 }}>{t('Medical record number')}</dt>
            <dd style={{ margin: 0 }}>{me.mrn}</dd>
            <dt style={{ color: 'var(--sq-fg-muted)', fontSize: 13 }}>{t('ABHA number')}</dt>
            <dd style={{ margin: 0 }}>{me.abhaNumber ?? '-'}</dd>
            <dt style={{ color: 'var(--sq-fg-muted)', fontSize: 13 }}>{t('ABHA address')}</dt>
            <dd style={{ margin: 0 }}>{me.abhaAddress ?? '-'}</dd>
            <dt style={{ color: 'var(--sq-fg-muted)', fontSize: 13 }}>{t('Linked account')}</dt>
            <dd style={{ margin: 0 }}>{me.accountId ? t('Yes') : t('No')}</dd>
          </dl>
        )}
      </ContentPanel>

      {form ? (
        <ContentPanel bordered>
          <h2 style={{ margin: '0 0 12px', fontSize: 17 }}>{t('Contact details & preferences')}</h2>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12 }}>
            <Input label={t('Phone')} value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            <Input
              label={t('Alternate phone')}
              value={form.alternatePhone}
              onChange={(e) => setForm({ ...form, alternatePhone: e.target.value })}
            />
            <Input label={t('Email')} value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            <Input
              label={t('Address')}
              value={form.addressLine1}
              onChange={(e) => setForm({ ...form, addressLine1: e.target.value })}
            />
            <Input label={t('City')} value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} />
            <Input label={t('Postal code')} value={form.postalCode} onChange={(e) => setForm({ ...form, postalCode: e.target.value })} />
            <Select
              label={t('Preferred contact channel')}
              value={form.communicationPreference}
              onChange={(e) => setForm({ ...form, communicationPreference: e.target.value })}
            >
              <option value="phone">{t('Phone call')}</option>
              <option value="sms">{t('SMS')}</option>
              <option value="whatsapp">{t('WhatsApp')}</option>
              <option value="email">{t('Email')}</option>
            </Select>
            <Select
              label={t('Language')}
              value={form.languagePreference}
              onChange={(e) => setForm({ ...form, languagePreference: e.target.value })}
            >
                            <option value="en">English</option>
              <option value="hi">हिन्दी</option>
              <option value="ta">தமிழ்</option>
              <option value="mr">मराठी</option>
              <option value="bn">বাংলা</option>
              <option value="te">తెలుగు</option>
              <option value="kn">ಕನ್ನಡ</option>
              <option value="ml">മലയാളം</option>
              <option value="gu">ગુજરાતી</option>
            </Select>
            <Input
              label={t('ABHA number (profile)')}
              value={form.abhaNumber}
              placeholder="12-3456-7890-1234"
              onChange={(e) => setForm({ ...form, abhaNumber: e.target.value })}
            />
            <Input
              label={t('ABHA address (profile)')}
              value={form.abhaAddress}
              placeholder="name@abdm"
              onChange={(e) => setForm({ ...form, abhaAddress: e.target.value })}
            />
          </div>
          <div style={{ marginTop: 14 }}>
            <Button loading={saving} onClick={() => void save()}>
              {t('Save profile')}
            </Button>
          </div>
        </ContentPanel>
      ) : null}
    </div>
  );
}
