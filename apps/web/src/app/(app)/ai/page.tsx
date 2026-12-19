'use client';

import { ContentPanel, PageHeader, StatusIndicator,
  t,
} from '@squamed/ui';
import { useAuth, usePermission } from '@squamed/auth';
import { useApi } from '../../../lib/use-api';
import { AiWorkspace } from './workspace';

export default function AiPage() {
  const { apiFetch, apiFetchRaw, isReady } = useApi();
  const { user } = useAuth();
  const canGovern = user?.permissions?.includes('ai:governance:read') ?? false;
  const canReadExternalAgents = usePermission('agent-sdk:read:agent');
  const canReadRegistry = usePermission('ai:read:registry');
  const canManageRegistry = usePermission('ai:manage:registry');
  const canApprove = usePermission('ai:approve:agent');
  const canReadAgent = usePermission('ai:read:agent');
  const canManageAgent = usePermission('ai:manage:agent');
  const canRunWorkflow = usePermission('ai:run:workflow');
  const canReadOutput = usePermission('ai:read:output');
  const canReviewOutput = usePermission('ai:review:output');
  const canManageEvidence = usePermission('ai:manage:evidence');

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('AI')} description={t('Assistant, approvals and governance.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  return (
    <AiWorkspace
      apiFetch={apiFetch}
      apiFetchRaw={apiFetchRaw}
      canGovern={canGovern}
      canReadExternalAgents={canReadExternalAgents}
      canReadRegistry={canReadRegistry}
      canManageRegistry={canManageRegistry}
      canApprove={canApprove}
      canReadAgent={canReadAgent}
      canManageAgent={canManageAgent}
      canRunWorkflow={canRunWorkflow}
      canReadOutput={canReadOutput}
      canReviewOutput={canReviewOutput}
      canManageEvidence={canManageEvidence}
    />
  );
}
