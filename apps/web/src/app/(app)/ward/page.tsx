'use client';

import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { WardWorkspace } from './workspace';

export default function WardPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title="Ward" description="Bed board, admissions, transfers and discharge." />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the ward..." />
        </ContentPanel>
      </div>
    );
  }

  return <WardWorkspace apiFetch={apiFetch} />;
}
