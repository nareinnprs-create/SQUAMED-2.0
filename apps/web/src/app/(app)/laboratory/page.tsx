'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { LaboratoryWorkspace } from './workspace';

export default function LaboratoryPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Laboratory')} description={t('Orders, specimen workflow, results and reference ranges.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading laboratory..." />
        </ContentPanel>
      </div>
    );
  }

  return <LaboratoryWorkspace apiFetch={apiFetch} />;
}
