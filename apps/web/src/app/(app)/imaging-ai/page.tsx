'use client';

import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { ImagingAiWorkspace } from './workspace';

export default function Page() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title="Imaging AI" description="Routes, dispatches and findings." />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading..." />
        </ContentPanel>
      </div>
    );
  }

  return <ImagingAiWorkspace apiFetch={apiFetch} />;
}
