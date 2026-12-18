'use client';

import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useAuth, usePermission } from '@squamed/auth';
import { useApi } from '../../../lib/use-api';
import { AiWorkspace } from './workspace';

export default function AiPage() {
  const { apiFetch, isReady } = useApi();
  const { user } = useAuth();
  const canGovern = user?.permissions?.includes('ai:governance:read') ?? false;
  const canReadExternalAgents = usePermission('agent-sdk:read:agent');

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title="AI" description="Assistant, approvals and governance." />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading..." />
        </ContentPanel>
      </div>
    );
  }

  return <AiWorkspace apiFetch={apiFetch} canGovern={canGovern} canReadExternalAgents={canReadExternalAgents} />;
}
