'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { CommandCentreWorkspace } from './workspace';

export default function CommandCentrePage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Hospital Command Centre')}
          description={t('Real-time hospital digital twin across beds, ED, OT, handoffs, pharmacy, billing and quality.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the command centre..." />
        </ContentPanel>
      </div>
    );
  }

  return <CommandCentreWorkspace apiFetch={apiFetch} />;
}
