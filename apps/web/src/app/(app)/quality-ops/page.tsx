'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { QualityOpsWorkspace } from './workspace';

export default function QualityOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Continuous Quality & Clinical Audit')}
          description={t('NABH/JCI quality indicators, clinical audits, CAPA, mock surveys and patient safety events.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading quality operations..." />
        </ContentPanel>
      </div>
    );
  }

  return <QualityOpsWorkspace apiFetch={apiFetch} />;
}
