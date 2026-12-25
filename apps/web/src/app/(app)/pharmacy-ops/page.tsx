'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { PharmacyOpsWorkspace } from './workspace';

export default function PharmacyOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Pharmacy Operations & Compliance')} description={t('ADR/PvPI, recalls, expiry quarantine, controlled audits, substitutions and cold chain.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading pharmacy operations..." />
        </ContentPanel>
      </div>
    );
  }

  return <PharmacyOpsWorkspace apiFetch={apiFetch} />;
}
