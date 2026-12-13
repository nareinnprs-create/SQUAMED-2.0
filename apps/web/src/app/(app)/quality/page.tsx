'use client';

import { ContentPanel, PageHeader, StatusIndicator } from '@squamed/ui';
import { useApi } from '../../../lib/use-api';
import { QualityWorkspace } from './workspace';

export default function QualityPage() {
  const { apiFetch, isReady } = useApi();

  if (!isReady) {
    return (
      <div style={{ padding: 24 }}>
        <PageHeader title="Quality & statutory registers" description="MLC, births, deaths, BMW, IDSP and Schedule H." />
        <ContentPanel>
          <StatusIndicator tone="information" label="Loading the registers..." />
        </ContentPanel>
      </div>
    );
  }

  return <QualityWorkspace apiFetch={apiFetch} />;
}
