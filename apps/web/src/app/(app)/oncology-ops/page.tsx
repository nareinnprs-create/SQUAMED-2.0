'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { OncologyOpsWorkspace } from './workspace';

export default function OncologyOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Oncology Operations')}
          description={t('Chemo protocols, cycle tracking, extravasation, tumour board, cancer registry (HBCR/NCRP) and palliative care.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading oncology operations..." />
        </ContentPanel>
      </div>
    );
  }

  return <OncologyOpsWorkspace apiFetch={apiFetch} />;
}
