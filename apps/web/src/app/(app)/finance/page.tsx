'use client';

import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { FinanceWorkspace } from './workspace';

export default function FinancePage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title="Finance" description="Loading..." />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading..." />
        </ContentPanel>
      </div>
    );
  }

  return <FinanceWorkspace apiFetch={apiFetch} />;
}
