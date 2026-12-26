'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { TelehealthWorkspace } from './workspace';

export default function TelehealthPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Telehealth Video, Telephony & Remote Monitoring')} description={t('Loading...')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  return <TelehealthWorkspace apiFetch={apiFetch} />;
}
