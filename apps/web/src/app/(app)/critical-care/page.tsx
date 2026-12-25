'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { CriticalCareWorkspace } from './workspace';

export default function CriticalCarePage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Critical Care')} description={t('ICU flowsheets, ventilation, infusions, NEWS/MEWS and code blue.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading critical care..." />
        </ContentPanel>
      </div>
    );
  }

  return <CriticalCareWorkspace apiFetch={apiFetch} />;
}
