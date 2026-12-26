'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { SupportOpsWorkspace } from './workspace';

export default function SupportOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Biomedical & Support Services')}
          description={t('Biomedical assets, work orders, housekeeping, transport, mortuary and kitchen diet orders.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading support operations...')} />
        </ContentPanel>
      </div>
    );
  }

  return <SupportOpsWorkspace apiFetch={apiFetch} />;
}
