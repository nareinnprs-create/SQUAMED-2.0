'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { InfectionControlWorkspace } from './workspace';

export default function InfectionControlPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Infection Control')} description={t('HAI surveillance, isolation management and antibiotic stewardship.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading infection control data..." />
        </ContentPanel>
      </div>
    );
  }

  return <InfectionControlWorkspace apiFetch={apiFetch} />;
}
