'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { TransfusionWorkspace } from './workspace';

export default function TransfusionPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Transfusion & Hemovigilance')} description={t('Donors, donations, component inventory, crossmatch, issue and transfusion reactions.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the transfusion registry..." />
        </ContentPanel>
      </div>
    );
  }

  return <TransfusionWorkspace apiFetch={apiFetch} />;
}
