'use client';

import { ContentPanel, PageHeader, StatusIndicator, t } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { OtOpsWorkspace } from './workspace';

export default function OtOpsPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader
          title={t('OT & CSSD')}
          description={t('Pre-op checklists, anesthesia records, implant billing, recovery and CSSD cycles.')}
        />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading OT operations..." />
        </ContentPanel>
      </div>
    );
  }

  return <OtOpsWorkspace apiFetch={apiFetch} />;
}
