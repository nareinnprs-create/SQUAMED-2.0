'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { TransplantWorkspace } from './workspace';

export default function TransplantPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Transplant & Organ Donation')} description={t('Transplant cases, donor workup, immunosuppression and follow-up.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the transplant registry..." />
        </ContentPanel>
      </div>
    );
  }

  return <TransplantWorkspace apiFetch={apiFetch} />;
}
