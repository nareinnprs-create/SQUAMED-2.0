'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { ConfigStudioWorkspace } from './workspace';

export default function ConfigStudioPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('Configuration Studio')}
          description={t('Versioned configuration templates for forms, order sets, rules, print and workflows.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading configuration studio..." />
        </ContentPanel>
      </div>
    );
  }

  return <ConfigStudioWorkspace apiFetch={apiFetch} />;
}
