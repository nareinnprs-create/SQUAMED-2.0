'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { MrdOpsWorkspace } from './workspace';

export default function MrdOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Consent & MRD / Medico-Legal')}
          description={t('Medical record charts, record release, medical certificates, court summons and consent capture.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the MRD operations board..." />
        </ContentPanel>
      </div>
    );
  }

  return <MrdOpsWorkspace apiFetch={apiFetch} />;
}
