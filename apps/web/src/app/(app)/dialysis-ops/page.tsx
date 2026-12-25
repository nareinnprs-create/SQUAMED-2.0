'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { DialysisOpsWorkspace } from './workspace';

export default function DialysisOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Dialysis Operations')}
          description={t('Dialysis sessions, prescriptions, water quality, vascular access and labs.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading dialysis operations..." />
        </ContentPanel>
      </div>
    );
  }

  return <DialysisOpsWorkspace apiFetch={apiFetch} />;
}
