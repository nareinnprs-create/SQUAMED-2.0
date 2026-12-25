'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { GroupOpsWorkspace } from './workspace';

export default function GroupOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Group operations')}
          description={t('Inter-branch transfers, central contracts, shared services and benchmarks.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading group operations..." />
        </ContentPanel>
      </div>
    );
  }

  return <GroupOpsWorkspace apiFetch={apiFetch} />;
}
