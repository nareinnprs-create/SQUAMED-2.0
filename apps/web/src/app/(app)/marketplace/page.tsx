'use client';

import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useAuth } from '@squamed/auth';
import { useApi } from '@/lib/use-api';
import { useShellStore } from '@/lib/shell-store';
import { hospitalIdFromToken } from '@/components/shell/hospital-selector';
import { MarketplaceWorkspace } from './workspace';

export default function MarketplacePage() {
  const { apiFetch, isReady } = useApi();
  const { accessToken } = useAuth();
  const storeHospitalId = useShellStore((state) => state.hospitalId);
  const hospitalId = hospitalIdFromToken(accessToken) ?? storeHospitalId ?? '';

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title="Marketplace"
          description="Certified listings a hospital can install: agents, connectors, packs."
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the marketplace..." />
        </ContentPanel>
      </div>
    );
  }

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title="Marketplace"
        description="Certified listings a hospital can install: agents, connectors, packs."
      />
      <MarketplaceWorkspace apiFetch={apiFetch} hospitalId={hospitalId} />
    </div>
  );
}
