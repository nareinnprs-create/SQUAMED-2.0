'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { PublicHealthWorkspace } from './workspace';

export default function PublicHealthPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Public health & national programs')}
          description={t('Notifiable disease reporting, outbreak alerts and national program enrollments.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading public health registers..." />
        </ContentPanel>
      </div>
    );
  }

  return <PublicHealthWorkspace apiFetch={apiFetch} />;
}
