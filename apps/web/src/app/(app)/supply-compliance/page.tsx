'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { SupplyComplianceWorkspace } from './workspace';

export default function SupplyCompliancePage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Supply chain compliance')}
          description={t('Vendor licences, GeM tenders, cold-chain excursions and consignment implants.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading supply chain compliance..." />
        </ContentPanel>
      </div>
    );
  }

  return <SupplyComplianceWorkspace apiFetch={apiFetch} />;
}
