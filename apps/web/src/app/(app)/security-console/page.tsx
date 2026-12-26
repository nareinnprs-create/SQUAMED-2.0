'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { SecurityConsoleWorkspace } from './workspace';

export default function SecurityConsolePage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Security Console')} description={t('Loading...')} />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading...')} />
        </ContentPanel>
      </div>
    );
  }

  return <SecurityConsoleWorkspace apiFetch={apiFetch} />;
}
