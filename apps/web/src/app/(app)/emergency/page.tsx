'use client';

import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { EmergencyWorkspace } from './workspace';

export default function EmergencyPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title="Emergency" description="Arrivals, triage and the ED board." />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the emergency board..." />
        </ContentPanel>
      </div>
    );
  }

  return <EmergencyWorkspace apiFetch={apiFetch} />;
}
