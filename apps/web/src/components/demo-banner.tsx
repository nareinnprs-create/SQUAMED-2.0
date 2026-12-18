'use client';

/**
 * A hosted demo must say what it is. Shown only when the build sets NEXT_PUBLIC_DEMO_BANNER=1, so a
 * real deployment never carries the notice.
 */
import { useI18n } from '@squamed/ui';

export function DemoBanner() {
  const { t } = useI18n();
  if (process.env.NEXT_PUBLIC_DEMO_BANNER !== '1') return null;
  return (
    <div
      role="note"
      style={{
        background: '#1f2937',
        color: '#f9fafb',
        fontSize: 12,
        lineHeight: 1.4,
        padding: '6px 12px',
        textAlign: 'center',
      }}
    >
      <strong>{t('Demo environment.')}</strong> {t('Synthetic data only — do not enter real patient information.')}
    </div>
  );
}
