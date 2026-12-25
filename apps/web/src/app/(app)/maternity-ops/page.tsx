'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { MaternityOpsWorkspace } from './workspace';

export default function MaternityOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Maternity / L&D / NICU')}
          description={t('High-risk pregnancy, partogram, deliveries, MTP/PCPNDT and NICU/SNCU operations.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the maternity operations board..." />
        </ContentPanel>
      </div>
    );
  }

  return <MaternityOpsWorkspace apiFetch={apiFetch} />;
}
