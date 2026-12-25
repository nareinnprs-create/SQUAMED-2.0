'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { CommunityOpsWorkspace } from './workspace';

export default function CommunityOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Community & Outreach')}
          description={t('Outreach camps, community screenings, home care visits, referral partners and referral tracking.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading community operations..." />
        </ContentPanel>
      </div>
    );
  }

  return <CommunityOpsWorkspace apiFetch={apiFetch} />;
}
