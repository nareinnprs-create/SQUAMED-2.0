'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { LicenceOpsWorkspace } from './workspace';

export default function LicenceOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Licence & inspection readiness')}
          description={t('Statutory licences, inspections, corrective actions and compliance evidence.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading licence operations..." />
        </ContentPanel>
      </div>
    );
  }

  return <LicenceOpsWorkspace apiFetch={apiFetch} />;
}
