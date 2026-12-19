'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { WorklistsWorkspace } from '@/components/worklists/worklists-workspace';
import { useApi } from '@/lib/use-api';

export default function WorklistsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Worklists')} description={t('Role-specific task lists and counters.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading your worklists..." />
        </ContentPanel>
      </div>
    );
  }

  return <WorklistsWorkspace apiFetch={apiFetch} />;
}
