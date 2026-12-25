'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { RcmWorkbenchWorkspace } from './workspace';

export default function RcmWorkbenchPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('RCM & denial/AR workbench')}
          description={t('India payer/scheme preauth, claims, denials/appeals and AR follow-up.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label={t('Loading RCM workbench...')} />
        </ContentPanel>
      </div>
    );
  }

  return <RcmWorkbenchWorkspace apiFetch={apiFetch} />;
}
