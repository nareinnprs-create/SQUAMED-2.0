'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { SecurityOpsWorkspace } from './workspace';

export default function SecurityOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Security, resilience & India residency assurance')}
          description={t('Vulnerabilities, security incidents, access reviews, key rotations, DR drills and data-residency attestations.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading security operations..." />
        </ContentPanel>
      </div>
    );
  }

  return <SecurityOpsWorkspace apiFetch={apiFetch} />;
}
