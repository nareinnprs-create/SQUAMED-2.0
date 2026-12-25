'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { MigrationOpsWorkspace } from './workspace';

export default function MigrationOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Legacy migration & dual-run workbench')}
          description={t('Source mappings, migration batches, row errors, dual-run reconciliation, cutover and rollback readiness.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading migration operations..." />
        </ContentPanel>
      </div>
    );
  }

  return <MigrationOpsWorkspace apiFetch={apiFetch} />;
}
