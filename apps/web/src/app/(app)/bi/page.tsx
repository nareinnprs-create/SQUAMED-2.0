'use client';

import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { BiWorkspace } from './workspace';

export default function Page() {
  const { apiFetch, apiFetchRaw, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title="Executive view" description="Loading..." />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading..." />
        </ContentPanel>
      </div>
    );
  }

  return <BiWorkspace apiFetch={apiFetch} apiFetchRaw={apiFetchRaw} />;
}
