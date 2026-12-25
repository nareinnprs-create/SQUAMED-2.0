'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { InfectionOpsWorkspace } from './workspace';

export default function InfectionOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Infection Control & AMR / BMW')}
          description={t('HAI surveillance, isolation, AMR stewardship, biomedical waste, needle-stick and disinfection audits.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading infection operations..." />
        </ContentPanel>
      </div>
    );
  }

  return <InfectionOpsWorkspace apiFetch={apiFetch} />;
}
