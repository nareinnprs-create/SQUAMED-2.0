'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { AiOpsWorkspace } from './workspace';

export default function AiOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('AI Operations & Revenue Agents')}
          description={t('Deterministic rule-based denial, no-show, capacity, inventory, collection and coding insights.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading AI operations agents...')} />
        </ContentPanel>
      </div>
    );
  }

  return <AiOpsWorkspace apiFetch={apiFetch} />;
}
