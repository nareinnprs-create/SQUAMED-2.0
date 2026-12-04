'use client';

import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { KitchenWorkspace } from './workspace';

export default function KitchenPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title="Kitchen" description="Menu, production, trays and the diet manifest." />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading..." />
        </ContentPanel>
      </div>
    );
  }

  return <KitchenWorkspace apiFetch={apiFetch} />;
}
