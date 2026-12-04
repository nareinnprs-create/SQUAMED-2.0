'use client';

import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { InsuranceWorkspace } from './workspace';

export default function InsurancePage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title="Insurance" description="Loading..." />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading..." />
        </ContentPanel>
      </div>
    );
  }

  return <InsuranceWorkspace apiFetch={apiFetch} />;
}
