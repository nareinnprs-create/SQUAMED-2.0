'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { CathLabWorkspace } from './workspace';

export default function CathLabPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title={t('Cath Lab')} description={t('Cath lab cases, contrast consents, consumables and protocols.')} />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the cath lab board..." />
        </ContentPanel>
      </div>
    );
  }

  return <CathLabWorkspace apiFetch={apiFetch} />;
}
