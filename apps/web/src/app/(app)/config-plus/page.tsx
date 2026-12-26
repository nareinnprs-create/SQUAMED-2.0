'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { ConfigPlusWorkspace } from './workspace';

export default function ConfigPlusPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Configuration, Implementation & Adoption')} description={t('Loading...')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  return <ConfigPlusWorkspace apiFetch={apiFetch} />;
}
