'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { AiGovernanceWorkspace } from './workspace';

export default function AiGovernancePage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('AI Governance & Model Operations')}
          description={t('Model registry, evaluations, bias checks, incidents, consent policies, kill switches and cost caps.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading AI governance...')} />
        </ContentPanel>
      </div>
    );
  }

  return <AiGovernanceWorkspace apiFetch={apiFetch} />;
}
