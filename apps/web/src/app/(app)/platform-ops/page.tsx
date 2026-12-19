'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { PlatformOpsWorkspace } from './workspace';

export default function PlatformOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Platform operations')}
          description={t('Observability, tenant lifecycle, security controls, HA/DR, commercial readiness, developer platform and data platform.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading platform operations..." />
        </ContentPanel>
      </div>
    );
  }

  return <PlatformOpsWorkspace apiFetch={apiFetch} />;
}
